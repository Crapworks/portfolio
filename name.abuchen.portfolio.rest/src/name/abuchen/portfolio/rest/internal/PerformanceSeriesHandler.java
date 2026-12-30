package name.abuchen.portfolio.rest.internal;

import java.util.ArrayList;

import com.google.gson.JsonElement;

import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.money.CurrencyConverterImpl;
import name.abuchen.portfolio.money.ExchangeRateProviderFactory;
import name.abuchen.portfolio.snapshot.PerformanceIndex;
import name.abuchen.portfolio.util.Interval;

/**
 * The portfolio's daily performance series: the valuation dates, the
 * accumulated time-weighted return and the total value at each date, as three
 * parallel arrays a chart can draw directly.
 */
public final class PerformanceSeriesHandler
{
    private PerformanceSeriesHandler()
    {
    }

    public static JsonElement list(Client client, ExchangeRateProviderFactory factory, String openingDateParam,
                    String closingDateParam, String currencyParam)
    {
        var errors = new ArrayList<ApiException.FieldError>();

        var openingDate = CalcParams.openingDate(openingDateParam, errors);
        var closingDate = CalcParams.closingDate(closingDateParam, errors);
        var currency = CalcParams.reportingCurrency(client, currencyParam, errors);
        CalcParams.requireRange(openingDate, closingDate, errors);

        if (!errors.isEmpty())
            throw ApiException.badRequest(errors);

        var converter = new CurrencyConverterImpl(factory, currency);
        var interval = Interval.of(openingDate, closingDate);

        var index = PerformanceIndex.forClient(client, converter, interval, new ArrayList<>());

        return ExtendedEntityJson.performanceSeries(index, currency);
    }
}
