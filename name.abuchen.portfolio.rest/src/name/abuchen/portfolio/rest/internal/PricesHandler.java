package name.abuchen.portfolio.rest.internal;

import com.google.gson.JsonElement;

import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Security;

/**
 * The stored price history of an instrument: the quote series a price chart
 * draws. Each point carries the date, the value in the instrument's currency
 * and that currency.
 */
public final class PricesHandler
{
    private PricesHandler()
    {
    }

    public static JsonElement list(Client client, String uuid)
    {
        var security = Entities.byUuid(client.getSecurities(), Security::getUUID, uuid);
        return ExtendedEntityJson.prices(security);
    }
}
