package name.abuchen.portfolio.rest.internal;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;

import org.junit.Test;

import name.abuchen.portfolio.junit.AccountBuilder;
import name.abuchen.portfolio.junit.PortfolioBuilder;
import name.abuchen.portfolio.junit.SecurityBuilder;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.money.ExchangeRateProviderFactory;
import name.abuchen.portfolio.money.Values;

@SuppressWarnings("nls")
public class PerformanceSeriesHandlerTest
{
    @Test
    public void testSeriesArraysAreParallel()
    {
        var client = new Client();

        var security = new SecurityBuilder() //
                        .addPrice("2026-01-15", Values.Quote.factorize(110)) //
                        .addTo(client);

        var account = new AccountBuilder() //
                        .deposit_("2026-01-01", Values.Amount.factorize(1500)) //
                        .addTo(client);

        new PortfolioBuilder(account) //
                        .buy(security, "2026-01-15", Values.Share.factorize(10), Values.Amount.factorize(1000)) //
                        .addTo(client);

        var series = PerformanceSeriesHandler.list(client, new ExchangeRateProviderFactory(client), "2026-01-01",
                        "2026-01-31", null).getAsJsonObject();

        var dates = series.get("dates").getAsJsonArray();
        var accumulated = series.get("accumulatedPercentage").getAsJsonArray();
        var totals = series.get("totals").getAsJsonArray();

        assertThat(dates.size() > 0, is(true));
        assertThat(accumulated.size(), is(dates.size()));
        assertThat(totals.size(), is(dates.size()));
    }
}
