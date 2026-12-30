package name.abuchen.portfolio.rest.internal;

import java.util.HashMap;
import java.util.Map;

import name.abuchen.portfolio.model.Classification;
import name.abuchen.portfolio.model.Classification.Assignment;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Taxonomy;

/**
 * Maps each investment vehicle's UUID to the name of its top-level
 * classification in the first taxonomy - the "asset class" (e.g. "Equity",
 * "Bonds", "Cash"). A vehicle assigned to a sub-node is grouped under its
 * top-level ancestor, matching the desktop's statement-of-assets grouping.
 */
public final class AssetClasses
{
    private AssetClasses()
    {
    }

    public static Map<String, String> byVehicle(Client client)
    {
        var result = new HashMap<String, String>();

        for (var taxonomy : client.getTaxonomies())
        {
            for (var topLevel : taxonomy.getRoot().getChildren())
            {
                topLevel.accept(new Taxonomy.Visitor()
                {
                    @Override
                    public void visit(Classification classification, Assignment assignment)
                    {
                        result.put(assignment.getInvestmentVehicle().getUUID(), topLevel.getName());
                    }
                });
            }
            break; // use the first taxonomy only
        }

        return result;
    }
}
