package name.abuchen.portfolio.rest.internal;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonElement;

import name.abuchen.portfolio.model.Account;
import name.abuchen.portfolio.model.Classification;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Portfolio;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.money.CurrencyConverterImpl;
import name.abuchen.portfolio.money.ExchangeRateProviderFactory;
import name.abuchen.portfolio.snapshot.PerformanceIndex;
import name.abuchen.portfolio.util.Interval;

/**
 * The performance chart: one or more series over the same interval, so a chart
 * can draw several instruments, portfolios or classification groups at once.
 * A series descriptor is one of:
 * <ul>
 * <li>{@code client} - the whole portfolio</li>
 * <li>{@code security:<uuid>}</li>
 * <li>{@code portfolio:<uuid>}</li>
 * <li>{@code account:<uuid>}</li>
 * <li>{@code classification:<taxonomyId>:<classificationId>}</li>
 * </ul>
 * Without a {@code series} parameter the endpoint answers the whole portfolio,
 * like {@code /performance/series}.
 */
public final class PerformanceChartHandler
{
    private PerformanceChartHandler()
    {
    }

    record Series(String id, String label, PerformanceIndex index)
    {
    }

    public static JsonElement list(Client client, ExchangeRateProviderFactory factory, String seriesParam,
                    String openingDateParam, String closingDateParam, String currencyParam)
    {
        var errors = new ArrayList<ApiException.FieldError>();
        var openingDate = CalcParams.openingDate(openingDateParam, errors);
        var closingDate = CalcParams.closingDate(closingDateParam, errors);
        var currency = CalcParams.reportingCurrency(client, currencyParam, errors);
        CalcParams.requireRange(openingDate, closingDate, errors);

        var descriptors = descriptors(seriesParam);

        if (!errors.isEmpty())
            throw ApiException.badRequest(errors);

        var converter = new CurrencyConverterImpl(factory, currency);
        var interval = Interval.of(openingDate, closingDate);
        var warnings = new ArrayList<Exception>();

        var series = new ArrayList<Series>();
        for (var descriptor : descriptors)
            series.add(build(client, converter, interval, warnings, descriptor, errors));

        if (!errors.isEmpty())
            throw ApiException.badRequest(errors);

        return ExtendedEntityJson.performanceChart(series, currency);
    }

    private static List<String> descriptors(String seriesParam)
    {
        var result = new ArrayList<String>();
        if (seriesParam == null || seriesParam.isBlank())
        {
            result.add("client"); //$NON-NLS-1$
            return result;
        }
        for (var token : seriesParam.split(",")) //$NON-NLS-1$
        {
            var trimmed = token.trim();
            if (!trimmed.isEmpty())
                result.add(trimmed);
        }
        return result;
    }

    private static Series build(Client client, CurrencyConverterImpl converter, Interval interval,
                    List<Exception> warnings, String descriptor, List<ApiException.FieldError> errors)
    {
        var colon = descriptor.indexOf(':');
        var kind = colon < 0 ? descriptor : descriptor.substring(0, colon);
        var arg = colon < 0 ? null : descriptor.substring(colon + 1);

        switch (kind)
        {
            case "client": //$NON-NLS-1$
                return new Series(descriptor, "Entire portfolio", //$NON-NLS-1$
                                PerformanceIndex.forClient(client, converter, interval, warnings));

            case "security": //$NON-NLS-1$
                return securitySeries(client, converter, interval, warnings, descriptor, arg, errors);

            case "portfolio": //$NON-NLS-1$
                return portfolioSeries(client, converter, interval, warnings, descriptor, arg, errors);

            case "account": //$NON-NLS-1$
                return accountSeries(client, converter, interval, warnings, descriptor, arg, errors);

            case "classification": //$NON-NLS-1$
                return classificationSeries(client, converter, interval, warnings, descriptor, arg, errors);

            default:
                errors.add(new ApiException.FieldError("series", "unknown-series", //$NON-NLS-1$ //$NON-NLS-2$
                                "unknown series descriptor: " + descriptor)); //$NON-NLS-1$
                return null;
        }
    }

    private static Series securitySeries(Client client, CurrencyConverterImpl converter, Interval interval,
                    List<Exception> warnings, String descriptor, String arg, List<ApiException.FieldError> errors)
    {
        var security = findByUuid(client.getSecurities(), arg, Security::getUUID, descriptor, errors);
        return security == null ? null
                        : new Series(descriptor, security.getName(),
                                        PerformanceIndex.forInvestment(client, converter, security, interval, warnings));
    }

    private static Series portfolioSeries(Client client, CurrencyConverterImpl converter, Interval interval,
                    List<Exception> warnings, String descriptor, String arg, List<ApiException.FieldError> errors)
    {
        var portfolio = findByUuid(client.getPortfolios(), arg, Portfolio::getUUID, descriptor, errors);
        return portfolio == null ? null
                        : new Series(descriptor, portfolio.getName(),
                                        PerformanceIndex.forPortfolio(client, converter, portfolio, interval, warnings));
    }

    private static Series accountSeries(Client client, CurrencyConverterImpl converter, Interval interval,
                    List<Exception> warnings, String descriptor, String arg, List<ApiException.FieldError> errors)
    {
        var account = findByUuid(client.getAccounts(), arg, Account::getUUID, descriptor, errors);
        return account == null ? null
                        : new Series(descriptor, account.getName(),
                                        PerformanceIndex.forAccount(client, converter, account, interval, warnings));
    }

    private static Series classificationSeries(Client client, CurrencyConverterImpl converter, Interval interval,
                    List<Exception> warnings, String descriptor, String arg, List<ApiException.FieldError> errors)
    {
        var parts = arg == null ? new String[0] : arg.split(":"); //$NON-NLS-1$
        if (parts.length != 2)
        {
            errors.add(new ApiException.FieldError("series", "invalid-series", //$NON-NLS-1$ //$NON-NLS-2$
                            "classification series must be classification:<taxonomyId>:<classificationId>")); //$NON-NLS-1$
            return null;
        }
        var classification = resolveClassification(client, parts[0], parts[1]);
        if (classification == null)
        {
            errors.add(new ApiException.FieldError("series", "unknown-classification", //$NON-NLS-1$ //$NON-NLS-2$
                            "no such taxonomy or classification")); //$NON-NLS-1$
            return null;
        }
        return new Series(descriptor, classification.getName(),
                        PerformanceIndex.forClassification(client, converter, classification, interval, warnings));
    }

    private static <T> T findByUuid(List<T> entities, String uuid, java.util.function.Function<T, String> extractor,
                    String descriptor, List<ApiException.FieldError> errors)
    {
        var match = entities.stream().filter(e -> extractor.apply(e).equals(uuid)).findFirst();
        if (match.isEmpty())
        {
            errors.add(new ApiException.FieldError("series", "unknown-series", //$NON-NLS-1$ //$NON-NLS-2$
                            "no entity for series " + descriptor)); //$NON-NLS-1$
            return null;
        }
        return match.get();
    }

    private static Classification resolveClassification(Client client, String taxonomyId, String classificationId)
    {
        for (var taxonomy : client.getTaxonomies())
        {
            if (taxonomy.getId().equals(taxonomyId))
                return taxonomy.getClassificationById(classificationId);
        }
        return null;
    }
}
