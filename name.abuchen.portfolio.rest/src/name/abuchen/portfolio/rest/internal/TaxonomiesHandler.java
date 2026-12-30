package name.abuchen.portfolio.rest.internal;

import com.google.gson.JsonElement;

import name.abuchen.portfolio.model.Client;

/**
 * The file's taxonomies (asset-class trees) and their classifications, so a
 * client can offer grouping by classification without knowing the taxonomy
 * model. Each taxonomy carries a flat list of its non-root classifications.
 */
public final class TaxonomiesHandler
{
    private TaxonomiesHandler()
    {
    }

    public static JsonElement list(Client client)
    {
        return ExtendedEntityJson.taxonomies(client);
    }
}
