package name.abuchen.portfolio.server;

import java.nio.file.Path;

import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.money.ExchangeRateProviderFactory;
import name.abuchen.portfolio.rest.spi.OpenFile;

/**
 * An {@link OpenFile} for the headless server: a portfolio loaded from a path.
 * Owns the file's exchange-rate factory, whose lifecycle follows the file.
 */
public final class OpenPortfolioFile implements OpenFile
{
    private final String path;
    private final Client client;
    private final ExchangeRateProviderFactory factory;

    public OpenPortfolioFile(String path, Client client)
    {
        this.path = path;
        this.client = client;
        this.factory = new ExchangeRateProviderFactory(client);
    }

    @Override
    public String getPath()
    {
        return path;
    }

    @Override
    public String getLabel()
    {
        var name = Path.of(path).getFileName();
        return name != null ? name.toString() : path;
    }

    @Override
    public Client getClient()
    {
        return client;
    }

    @Override
    public ExchangeRateProviderFactory getExchangeRateProviderFactory()
    {
        return factory;
    }
}
