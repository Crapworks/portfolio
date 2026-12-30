package name.abuchen.portfolio.rest.internal;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;

import org.junit.Test;

import name.abuchen.portfolio.junit.AccountBuilder;
import name.abuchen.portfolio.junit.PortfolioBuilder;
import name.abuchen.portfolio.junit.SecurityBuilder;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.money.Values;

@SuppressWarnings("nls")
public class TransactionsHandlerTest
{
    @Test
    public void testBuyAndDepositAreListed()
    {
        var client = new Client();

        var security = new SecurityBuilder() //
                        .addPrice("2026-01-15", Values.Quote.factorize(100)) //
                        .addTo(client);

        var account = new AccountBuilder() //
                        .deposit_("2026-01-01", Values.Amount.factorize(1500)) //
                        .addTo(client);

        new PortfolioBuilder(account) //
                        .buy(security, "2026-01-15", Values.Share.factorize(10), Values.Amount.factorize(1000)) //
                        .addTo(client);

        var items = TransactionsHandler.list(client, null, null, null).getAsJsonObject().get("items").getAsJsonArray();

        assertThat(items.size(), is(2));

        // most recent first: the buy (2026-01-15) precedes the deposit (2026-01-01)
        var buy = items.get(0).getAsJsonObject();
        assertThat(buy.get("type").getAsString(), is("buy"));
        assertThat(buy.get("instrumentUuid").getAsString(), is(security.getUUID()));
        assertThat(buy.get("shares").getAsDouble(), is(10d));

        var deposit = items.get(1).getAsJsonObject();
        assertThat(deposit.get("type").getAsString(), is("deposit"));
        assertThat(deposit.has("instrumentUuid"), is(false));
    }
}
