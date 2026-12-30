package name.abuchen.portfolio.rest.internal;

import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import name.abuchen.portfolio.model.Classification;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.PortfolioTransaction;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.snapshot.PerformanceIndex;

/**
 * Serializers for the endpoints added on top of the upstream REST API. Kept
 * separate from {@link EntityJson} so the additions do not touch the upstream
 * serializer.
 */
public final class ExtendedEntityJson
{
    private ExtendedEntityJson()
    {
    }

    /**
     * The instrument's stored price history as a list envelope, ascending by
     * date. Each point carries the date, the value in the quote currency and
     * that currency.
     */
    public static JsonObject prices(Security security)
    {
        var items = new JsonArray();
        for (var price : security.getPricesIncludingLatest())
        {
            var json = new JsonObject();
            json.addProperty("date", price.getDate().toString()); //$NON-NLS-1$
            json.add("value", EntityJson.decimal(price.getValue(), Values.Quote.precision())); //$NON-NLS-1$
            json.addProperty("currency", security.getCurrencyCode()); //$NON-NLS-1$
            items.add(json);
        }
        return EntityJson.envelope(items);
    }

    /**
     * The daily performance series as three parallel arrays: the valuation
     * dates, the accumulated time-weighted return (a ratio per date) and the
     * total value (money shape).
     */
    public static JsonObject performanceSeries(PerformanceIndex index, String reportingCurrency)
    {
        var json = new JsonObject();
        json.addProperty("reportingCurrency", reportingCurrency); //$NON-NLS-1$

        var dates = new JsonArray();
        for (var date : index.getDates())
            dates.add(date.toString());
        json.add("dates", dates); //$NON-NLS-1$

        var accumulated = new JsonArray();
        for (var value : index.getAccumulatedPercentage())
            accumulated.add(EntityJson.ratio(value));
        json.add("accumulatedPercentage", accumulated); //$NON-NLS-1$

        var totals = new JsonArray();
        for (var total : index.getTotals())
            totals.add(EntityJson.decimal(total, Values.Money.precision()));
        json.add("totals", totals); //$NON-NLS-1$

        return json;
    }

    /**
     * Transactions as a list envelope, most recent first. Each item carries the
     * date, the lower-kebab type, the amount (money shape), and - for portfolio
     * transactions - the instrument and share count.
     */
    public static JsonObject transactions(List<TransactionsHandler.OwnedTransaction> transactions)
    {
        var items = new JsonArray();
        for (var owned : transactions)
        {
            var transaction = owned.transaction();

            var json = new JsonObject();
            json.addProperty("date", transaction.getDateTime().toLocalDate().toString()); //$NON-NLS-1$
            json.addProperty("type", TransactionsHandler.typeName(transaction)); //$NON-NLS-1$

            var amount = new JsonObject();
            amount.add("value", EntityJson.decimal(transaction.getAmount(), Values.Money.precision())); //$NON-NLS-1$
            amount.addProperty("currency", transaction.getCurrencyCode()); //$NON-NLS-1$
            json.add("amount", amount); //$NON-NLS-1$

            if (transaction instanceof PortfolioTransaction portfolioTransaction)
            {
                json.addProperty("instrumentUuid", portfolioTransaction.getSecurity().getUUID()); //$NON-NLS-1$
                json.add("shares", EntityJson.decimal(portfolioTransaction.getShares(), Values.Share.precision())); //$NON-NLS-1$
            }

            if (owned.accountUuid() != null)
                json.addProperty("accountUuid", owned.accountUuid()); //$NON-NLS-1$

            if (transaction.getNote() != null)
                json.addProperty("note", transaction.getNote()); //$NON-NLS-1$

            items.add(json);
        }
        return EntityJson.envelope(items);
    }

    /**
     * The file's taxonomies as a list envelope. Each taxonomy carries a flat
     * list of its non-root classifications, each with an id, name and - for
     * non-top-level nodes - a parentId.
     */
    public static JsonObject taxonomies(Client client)
    {
        var items = new JsonArray();
        for (var taxonomy : client.getTaxonomies())
        {
            var json = new JsonObject();
            json.addProperty("id", taxonomy.getId()); //$NON-NLS-1$
            json.addProperty("name", taxonomy.getName()); //$NON-NLS-1$
            var classes = new JsonArray();
            for (var child : taxonomy.getRoot().getChildren())
                addClassification(classes, child);
            json.add("classifications", classes); //$NON-NLS-1$
            items.add(json);
        }
        return EntityJson.envelope(items);
    }

    private static void addClassification(JsonArray array, Classification classification)
    {
        var json = new JsonObject();
        json.addProperty("id", classification.getId()); //$NON-NLS-1$
        json.addProperty("name", classification.getName()); //$NON-NLS-1$

        // a top-level node's parent is the (unserialized) root, so its parentId
        // is omitted; deeper nodes name their immediate parent
        var parent = classification.getParent();
        if (parent != null && parent.getParent() != null)
            json.addProperty("parentId", parent.getId()); //$NON-NLS-1$

        array.add(json);
        for (var child : classification.getChildren())
            addClassification(array, child);
    }

    /**
     * One or more performance series over a shared interval, so a chart can
     * draw several instruments or groups at once.
     */
    public static JsonObject performanceChart(List<PerformanceChartHandler.Series> series, String reportingCurrency)
    {
        var json = new JsonObject();
        json.addProperty("reportingCurrency", reportingCurrency); //$NON-NLS-1$

        var items = new JsonArray();
        for (var s : series)
        {
            var item = new JsonObject();
            item.addProperty("id", s.id()); //$NON-NLS-1$
            item.addProperty("label", s.label()); //$NON-NLS-1$
            item.add("dates", datesOf(s.index())); //$NON-NLS-1$
            item.add("accumulatedPercentage", accumulatedOf(s.index())); //$NON-NLS-1$
            item.add("totals", totalsOf(s.index())); //$NON-NLS-1$
            items.add(item);
        }
        json.add("series", items); //$NON-NLS-1$
        return json;
    }

    private static JsonArray datesOf(PerformanceIndex index)
    {
        var dates = new JsonArray();
        for (var date : index.getDates())
            dates.add(date.toString());
        return dates;
    }

    private static JsonArray accumulatedOf(PerformanceIndex index)
    {
        var accumulated = new JsonArray();
        for (var value : index.getAccumulatedPercentage())
            accumulated.add(EntityJson.ratio(value));
        return accumulated;
    }

    private static JsonArray totalsOf(PerformanceIndex index)
    {
        var totals = new JsonArray();
        for (var total : index.getTotals())
            totals.add(EntityJson.decimal(total, Values.Money.precision()));
        return totals;
    }
}
