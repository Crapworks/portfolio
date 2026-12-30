package name.abuchen.portfolio.server;

import name.abuchen.portfolio.PortfolioLog;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.online.Factory;
import name.abuchen.portfolio.online.QuoteFeed;

/**
 * Fetches the latest quotes for the securities of a portfolio, like the desktop
 * application's price-update job. The results are applied to the in-memory
 * client only - the file on disk is never written.
 */
public final class QuoteUpdater
{
    private QuoteUpdater()
    {
    }

    public static void update(Client client)
    {
        for (var security : client.getSecurities())
        {
            var feed = feedFor(security);
            if (feed == null)
                continue;

            try
            {
                var latest = feed.getLatestQuote(security);
                if (latest.isPresent())
                    security.setLatest(latest.get());
            }
            catch (Exception e)
            {
                PortfolioLog.warning("failed to update quote for " + security.getName() + ": " + e.getMessage()); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }
    }

    private static QuoteFeed feedFor(Security security)
    {
        var feedId = security.getLatestFeed();
        if (feedId == null)
            feedId = security.getFeed();

        if (feedId == null || QuoteFeed.MANUAL.equals(feedId))
            return null;

        return Factory.getQuoteFeedProvider(feedId);
    }
}
