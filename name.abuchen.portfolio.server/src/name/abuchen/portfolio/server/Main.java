package name.abuchen.portfolio.server;

import java.io.IOException;
import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.concurrent.CountDownLatch;
import java.util.function.Predicate;

import org.eclipse.core.runtime.NullProgressMonitor;

import name.abuchen.portfolio.PortfolioLog;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.ClientFactory;
import name.abuchen.portfolio.money.ExchangeRateProviderFactory;
import name.abuchen.portfolio.rest.ApiRoutes;
import name.abuchen.portfolio.rest.ClientStore;
import name.abuchen.portfolio.rest.FileAccessRegistry;
import name.abuchen.portfolio.rest.PairingService;
import name.abuchen.portfolio.rest.RestApiServer;
import name.abuchen.portfolio.rest.spi.OpenFile;

/**
 * Entry point: loads the configured portfolio files and serves the REST API
 * headlessly - no SWT, no display, no OSGi container. Usage:
 * <code>java -cp ... name.abuchen.portfolio.server.Main [--config config.json]</code>.
 */
public final class Main
{
    private Main()
    {
    }

    public static void main(String[] args) throws Exception
    {
        var config = ServerConfig.fromJson(configPath(args));

        var registry = new FileAccessRegistry(new MemoryPreferences());
        var openFiles = new ArrayList<OpenFile>();
        var clients = new ArrayList<Client>();

        for (var spec : config.getFiles())
        {
            var client = ClientFactory.load(spec.path().toFile(), null, new NullProgressMonitor());
            var path = spec.path().toAbsolutePath().toString();
            registry.setEnabled(path, true);
            if (spec.alias() != null)
                registry.setAlias(path, spec.alias());
            clients.add(client);
            openFiles.add(new OpenPortfolioFile(path, client));
        }

        if (openFiles.isEmpty())
            throw new IllegalArgumentException("no files configured; add at least one entry to \"files\"");

        // fetch exchange rates (e.g. ECB) so that positions are converted into
        // the base currency correctly - the desktop app does the same on start
        updateExchangeRates();

        // refresh the latest quotes in the background so the served values stay
        // current without writing to the file
        var quoteUpdater = new Thread(() -> {
            for (var client : clients)
                QuoteUpdater.update(client);
        }, "quote-updater"); //$NON-NLS-1$
        quoteUpdater.setDaemon(true);
        quoteUpdater.start();

        var host = new HeadlessHost(openFiles);
        Files.createDirectories(config.getDataDirectory());
        var store = new ClientStore(config.getDataDirectory());

        Predicate<String> validator = token -> (config.getToken() != null && config.getToken().equals(token))
                        || store.authenticate(token).isPresent();

        var bindAddress = InetAddress.getByName(config.getBind());
        var server = new RestApiServer(config.getPort(), validator, ApiRoutes.create(registry, host, new PairingService(store, host)),
                        bindAddress, new HashSet<>(config.getAllowedHosts()), new HashSet<>(config.getAllowedOrigins()));

        server.start();

        Runtime.getRuntime().addShutdownHook(new Thread(server::stop));

        System.out.println("Portfolio Performance REST server"); //$NON-NLS-1$
        System.out.println("  bind   " + config.getBind() + ":" + server.getPort()); //$NON-NLS-1$ //$NON-NLS-2$
        for (var spec : config.getFiles())
            System.out.println("  file   " + spec.path()); //$NON-NLS-1$
        if (config.getToken() != null)
            System.out.println("  token  " + config.getToken()); //$NON-NLS-1$

        new CountDownLatch(1).await();
    }

    private static void updateExchangeRates()
    {
        for (var provider : ExchangeRateProviderFactory.getProviders())
        {
            try
            {
                provider.update(new NullProgressMonitor());
            }
            catch (IOException e)
            {
                PortfolioLog.warning("failed to update exchange rates from " + provider.getName() + ": " + e.getMessage()); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }
    }

    private static Path configPath(String[] args)
    {
        for (var index = 0; index < args.length; index++)
        {
            if ("--config".equals(args[index]) && index + 1 < args.length) //$NON-NLS-1$
                return Path.of(args[index + 1]);
        }
        return Path.of("config.json"); //$NON-NLS-1$
    }
}
