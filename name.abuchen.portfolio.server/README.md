# Portfolio Performance Headless Server

Runs Portfolio Performance's own model and REST API **headlessly** — no SWT, no
display, no OSGi container — so a web UI (or any HTTP client) can read a
portfolio file from a machine that runs the desktop app only rarely, or not at
all.

## Run

Build the surrounding project once (see the repository root), then launch:

```
java -cp <classpath> name.abuchen.portfolio.server.Main --config config.json
```

The classpath is the compiled model + rest + server bundles and their resolved
dependencies. In a deployment this is packaged as a container; see the Docker
image.

## Configuration (`config.json`)

Copy `config.example.json` and edit it:

| Key              | Type      | Default       | Meaning |
|------------------|-----------|---------------|---------|
| `bind`           | string    | `127.0.0.1`   | Address to bind. Loopback only accepts literal loopback hosts. Non-loopback requires `allowedHosts`. |
| `port`           | number    | `5712`        | Port to listen on. |
| `token`          | string    | —             | Static bearer token. Clients send `Authorization: Bearer <token>`. Optional; pairing via the desktop app is not available headlessly. |
| `dataDirectory`  | string    | `data`        | Where client tokens are stored. |
| `allowedHosts`   | string[]  | `[]`          | Host authorities accepted when bound non-loopback (e.g. `portfolio.example.com`). |
| `allowedOrigins` | string[]  | `[]`          | Browser `Origin` values accepted. Same-origin requests send no Origin. |
| `files`          | object[]  | —             | The portfolio files to serve. |
| `files[].path`   | string    | —             | Absolute path to the `.xml` file. |
| `files[].alias`  | string    | —             | Optional short name to address the file by (`/v1/files/<alias>/…`). |

The server is **read-only**: it serves the existing read endpoints (files,
instruments, cash and investment accounts, holdings, performance and its
time-series, trades, prices, transactions). Writes are not persisted.
