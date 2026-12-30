package name.abuchen.portfolio.rest.internal;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import com.google.gson.JsonElement;

import name.abuchen.portfolio.model.AccountTransaction;
import name.abuchen.portfolio.model.BuySellEntry;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.PortfolioTransaction;
import name.abuchen.portfolio.model.Transaction;

/**
 * The file's transactions - account and portfolio transactions merged, most
 * recent first. A read-only activity feed; the type is a lower-kebab wire value
 * (e.g. "buy", "deposit", "transfer-in"). Account transactions carry the owning
 * account's UUID so a client can list one account's activity.
 */
public final class TransactionsHandler
{
    private static final int DEFAULT_LIMIT = 100;
    private static final int MAX_LIMIT = 1000;

    /** a transaction plus the cash account it belongs to (null for portfolio transactions) */
    public record OwnedTransaction(Transaction transaction, String accountUuid)
    {
    }

    private TransactionsHandler()
    {
    }

    public static JsonElement list(Client client, String fromParam, String toParam, String limitParam)
    {
        var errors = new ArrayList<ApiException.FieldError>();
        var from = fromParam == null ? null : CalcParams.date("from", fromParam, errors); //$NON-NLS-1$
        var to = toParam == null ? null : CalcParams.date("to", toParam, errors); //$NON-NLS-1$
        var limit = parseLimit(limitParam, errors);

        if (!errors.isEmpty())
            throw ApiException.badRequest(errors);

        var transactions = new ArrayList<OwnedTransaction>();
        for (var account : client.getAccounts())
        {
            for (var transaction : account.getTransactions())
            {
                // the cash leg of a buy/sell is already represented by the
                // portfolio transaction; listing it too would double-count
                if (transaction.getCrossEntry() instanceof BuySellEntry)
                    continue;
                transactions.add(new OwnedTransaction(transaction, account.getUUID()));
            }
        }
        for (var portfolio : client.getPortfolios())
        {
            for (var transaction : portfolio.getTransactions())
                transactions.add(new OwnedTransaction(transaction, null));
        }

        transactions.sort(Comparator.comparing((OwnedTransaction o) -> o.transaction().getDateTime()).reversed());

        var filtered = new ArrayList<OwnedTransaction>();
        for (var owned : transactions)
        {
            var date = owned.transaction().getDateTime().toLocalDate();
            if (from != null && date.isBefore(from))
                continue;
            if (to != null && date.isAfter(to))
                continue;

            filtered.add(owned);
            if (filtered.size() >= limit)
                break;
        }

        return ExtendedEntityJson.transactions(filtered);
    }

    private static int parseLimit(String value, List<ApiException.FieldError> errors)
    {
        if (value == null)
            return DEFAULT_LIMIT;

        try
        {
            var limit = Integer.parseInt(value);
            if (limit < 1 || limit > MAX_LIMIT)
                throw new NumberFormatException();
            return limit;
        }
        catch (NumberFormatException e)
        {
            errors.add(new ApiException.FieldError("limit", "invalid-limit", //$NON-NLS-1$ //$NON-NLS-2$
                            "limit must be an integer between 1 and " + MAX_LIMIT)); //$NON-NLS-1$
            return DEFAULT_LIMIT;
        }
    }

    static String typeName(Transaction transaction)
    {
        if (transaction instanceof PortfolioTransaction portfolioTransaction)
            return wire(portfolioTransaction.getType().name());
        if (transaction instanceof AccountTransaction accountTransaction)
            return wire(accountTransaction.getType().name());
        return "unknown"; //$NON-NLS-1$
    }

    private static String wire(String enumName)
    {
        return enumName.toLowerCase(Locale.ROOT).replace('_', '-');
    }
}
