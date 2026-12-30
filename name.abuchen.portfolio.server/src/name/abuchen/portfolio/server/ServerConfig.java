package name.abuchen.portfolio.server;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * The server's configuration: the portfolio files to serve, the port, a static
 * bearer token and the data directory. Read from a JSON file (see
 * config.example.json). The server binds loopback only; reach it over the
 * network through a reverse proxy.
 */
public final class ServerConfig
{
    /** a portfolio file to serve, addressed by its absolute path (and an optional alias) */
    public record FileSpec(Path path, String alias)
    {
    }

    private final List<FileSpec> files;
    private final int port;
    private final String token;
    private final Path dataDirectory;

    private ServerConfig(List<FileSpec> files, int port, String token, Path dataDirectory)
    {
        this.files = files;
        this.port = port;
        this.token = token;
        this.dataDirectory = dataDirectory;
    }

    public List<FileSpec> getFiles()
    {
        return files;
    }

    public int getPort()
    {
        return port;
    }

    public String getToken()
    {
        return token;
    }

    public Path getDataDirectory()
    {
        return dataDirectory;
    }

    public static ServerConfig fromJson(Path file) throws Exception
    {
        JsonObject root;
        try (Reader reader = Files.newBufferedReader(file))
        {
            root = JsonParser.parseReader(reader).getAsJsonObject();
        }

        var files = new ArrayList<FileSpec>();
        if (root.has("files"))
        {
            for (var element : root.getAsJsonArray("files"))
            {
                var object = element.getAsJsonObject();
                var path = Path.of(object.get("path").getAsString());
                var alias = object.has("alias") ? object.get("alias").getAsString() : null;
                files.add(new FileSpec(path, alias));
            }
        }

        var port = root.has("port") ? root.get("port").getAsInt() : 5712;
        var token = root.has("token") ? root.get("token").getAsString() : null;

        // a PP_TOKEN environment variable overrides the config file, so a
        // container can set the token once and share it with the web UI
        var envToken = System.getenv("PP_TOKEN");
        if (envToken != null && !envToken.isBlank())
            token = envToken;

        var dataDirectory = root.has("dataDirectory") ? Path.of(root.get("dataDirectory").getAsString())
                        : Path.of("data");

        return new ServerConfig(files, port, token, dataDirectory);
    }
}
