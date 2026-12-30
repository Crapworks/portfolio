package name.abuchen.portfolio.server;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * The server's configuration: the portfolio files to serve, the bind address
 * and port, a static bearer token, and the reverse-proxy allow-lists. Read from
 * a JSON file (see config.example.json).
 */
public final class ServerConfig
{
    /** a portfolio file to serve, addressed by its absolute path (and an optional alias) */
    public record FileSpec(Path path, String alias)
    {
    }

    private final List<FileSpec> files;
    private final String bind;
    private final int port;
    private final String token;
    private final Path dataDirectory;
    private final List<String> allowedHosts;
    private final List<String> allowedOrigins;

    private ServerConfig(List<FileSpec> files, String bind, int port, String token, Path dataDirectory,
                    List<String> allowedHosts, List<String> allowedOrigins)
    {
        this.files = files;
        this.bind = bind;
        this.port = port;
        this.token = token;
        this.dataDirectory = dataDirectory;
        this.allowedHosts = allowedHosts;
        this.allowedOrigins = allowedOrigins;
    }

    public List<FileSpec> getFiles()
    {
        return files;
    }

    public String getBind()
    {
        return bind;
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

    public List<String> getAllowedHosts()
    {
        return allowedHosts;
    }

    public List<String> getAllowedOrigins()
    {
        return allowedOrigins;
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

        var bind = root.has("bind") ? root.get("bind").getAsString() : "127.0.0.1";
        var port = root.has("port") ? root.get("port").getAsInt() : 5712;
        var token = root.has("token") ? root.get("token").getAsString() : null;

        // a PP_TOKEN environment variable overrides the config file, so a
        // container can set the token once and share it with the web UI
        var envToken = System.getenv("PP_TOKEN");
        if (envToken != null && !envToken.isBlank())
            token = envToken;
        var dataDirectory = root.has("dataDirectory") ? Path.of(root.get("dataDirectory").getAsString())
                        : Path.of("data");

        return new ServerConfig(files, bind, port, token, dataDirectory, stringList(root, "allowedHosts"),
                        stringList(root, "allowedOrigins"));
    }

    private static List<String> stringList(JsonObject root, String name)
    {
        var list = new ArrayList<String>();
        if (root.has(name))
        {
            for (var element : root.getAsJsonArray(name))
                list.add(element.getAsString());
        }
        return list;
    }
}
