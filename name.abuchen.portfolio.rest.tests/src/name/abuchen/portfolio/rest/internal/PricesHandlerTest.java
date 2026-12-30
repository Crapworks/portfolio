package name.abuchen.portfolio.rest.internal;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;

import org.junit.Test;

import name.abuchen.portfolio.junit.SecurityBuilder;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.money.Values;

@SuppressWarnings("nls")
public class PricesHandlerTest
{
    @Test
    public void testPricesAreListedAscending()
    {
        var client = new Client();
        var security = new SecurityBuilder() //
                        .addPrice("2026-01-02", Values.Quote.factorize(112)) //
                        .addPrice("2026-01-01", Values.Quote.factorize(110)) //
                        .addTo(client);

        var items = PricesHandler.list(client, security.getUUID()).getAsJsonObject().get("items").getAsJsonArray();

        assertThat(items.size(), is(2));

        var first = items.get(0).getAsJsonObject();
        assertThat(first.get("date").getAsString(), is("2026-01-01"));
        assertThat(first.get("value").getAsDouble(), is(110d));
        assertThat(first.get("currency").getAsString(), is("EUR"));

        var second = items.get(1).getAsJsonObject();
        assertThat(second.get("date").getAsString(), is("2026-01-02"));
        assertThat(second.get("value").getAsDouble(), is(112d));
    }
}
