[English](CONFIGURATION.md) | [Español](CONFIGURATION.es.md)

> **First-run TLS setup:** See [TLS-SETUP.md](TLS-SETUP.md). The wizard creates server identities and manages approved trust automatically; manual keystore/JVM settings below are optional alternatives.

# Configuration files and worker authentication

Every app accepts `--config FILE` or `--config=FILE`; `TUNASGRID_CONFIG` is an alternative.
Files use UTF-8 Java `.properties` syntax. No config file is loaded implicitly.
Launch from the relevant project, for example:

```bash
./run.sh --config config/server.properties
./run.sh --config config/worker.properties --port 8082
./run.sh --config config/manager.properties
./run.sh --config config/client.properties
```

Each project includes its corresponding example. Copy and edit it for each instance.
Order: **command line → environment → config file → default**. Desktop connection
preferences supply fallback URL/username when none is explicitly configured.
Paths in both config files and flags resolve against the launch working directory;
use absolute paths for deployments. `~` and environment variables inside properties
values are not expanded. Quote paths with spaces on the command line, not inside
the properties file.

The active file is the one selected by `--config` (or `TUNASGRID_CONFIG`); no other properties file is merged automatically. In an assistant installation, `start-central.sh`, `start-central.cmd` and `start-central.ps1` select `<installation-root>/config/server.properties`. Edit that file and restart central. Command-line options and environment variables still override its values.

Central packages keep a template in `examples/server.properties`. Its loopback address and default data directory are examples, so they can differ from the values chosen during installation. The live catalog defaults to `<dataDir>/models-catalog.json` (normally `<installation-root>/data/server/models-catalog.json` with the assistant). On first normal startup, central seeds a missing catalog from its JAR; subsequent starts retain the existing catalog. Manage it through Server Manager. The package does not need a separate catalog next to the template. A custom `catalog` setting changes the live path. Older packages may still contain `apps/tunasgrid-server/config/server.properties` and `apps/tunasgrid-server/config/models-catalog.json`; the generated launcher does not select them.

## Settings

Config uses camelCase; flags use kebab-case. Examples: `dataDir` → `--data-dir`,
`contextTokens` → `--context-tokens`. Existing flags and environment variables still
work. Both `--name value` and `--name=value` are accepted; options require a value.

| App | Supported configuration properties |
| --- | --- |
| All | `dataDir` |
| Central | `host`, `port`, `modelId`, `catalog`, `usersFile`, `sessionIdleMinutes`, `adminPasswordFile`, `tlsKeystore`, `tlsPasswordFile` |
| Worker | `host`, `port`, `modelId`, `modelsDir`, `catalog`, `gpuLayers`, `contextTokens`, `maxModels`, `centralTokenFile`, `workerTokenFile`, `tlsKeystore`, `tlsPasswordFile` |
| Manager/client (deprecated Java) | `serverUrl`, `username`, `passwordFile`, `idleMinutes` |
| Worker identity | `centralUrl`, `workerId` |

Use each app's existing data environment variable, or `TUNASGRID_DATA_DIR`. Ordinary
settings use their corresponding `TUNASGRID_*` environment variable, e.g.
`TUNASGRID_CONTEXT_TOKENS`, `TUNASGRID_SERVER_URL`, `TUNASGRID_SESSION_IDLE_MINUTES`.
Worker variables are `TUNASGRID_CENTRAL_URL`, `TUNASGRID_WORKER_ID`, `TUNASGRID_CENTRAL_TOKEN_FILE`, and `TUNASGRID_WORKER_TOKEN_FILE`.

Secrets must be referenced by file in properties files. Plain token properties are rejected.
Secret files contain the literal secret (one trailing newline is removed).
Protect them with owner-only permissions, for example `chmod 600 /path/to/secret`.
The old direct-secret environment variables remain supported, as do corresponding
`*_FILE` variables. Within one source, a file reference wins over a direct secret;
command-line settings win over environment settings, which win over config settings.
Avoid direct secrets on the command line because process listings can expose them.
Configuration and startup messages never print resolved secret values.

## Worker registration and authentication

See [two-token worker setup](WORKER-SECURITY.md). Registration is administrator-only; auto-registration has been removed.

## Log management

Rotating logs are stored in `<data-dir>/logs/`. See [log management](LOGGING.md) for retention settings, request correlation, and the administrator Logs tab.

## Worker registration JSON

When installing a worker, Install Assistant generates `secrets/<workerId>/worker-registration.json`. The installation result includes its path. This private file contains `schemaVersion=1`, `kind=tunasgrid.worker-registration`, worker `id`, HTTPS `url`, `centralUrl`, `centralToken`, `workerToken`, `certificatePem` and `certificateSha256`. It contains both authentication tokens, but no TLS private key or keystore password. Linux permissions are 600 inside a 700 directory; Windows inherits the private token directory's ACL. Transfer it to the central administrator through a protected channel; do not commit it or share it publicly. Installation summaries copy only its path, never its contents.

1. Start central and the worker. The worker must already trust central's certificate, as configured during installation.
2. In Server Manager, sign in as administrator and open **Model servers → Register worker → Import registration JSON**.
3. Select the JSON. All registration fields remain visible and editable: worker ID, HTTPS origin, both tokens, PEM public certificate and expected SHA-256 fingerprint. Tokens remain hidden by default. The central URL recorded in the file is shown for review. Invalid files do not partially replace existing form values.
4. Verify the fingerprint with the worker administrator through a trusted channel. Check **I verified the certificate fingerprint through a trusted channel**, then **Save**. Importing a file alone does not register or trust anything.
5. Central validates the certificate, fingerprint and registration, stores the approved certificate with that worker, and uses it immediately for that worker's HTTPS connection. No central restart or separate TLS setup is needed for this registration. Hostname and certificate validity checks remain enabled. Saved registration survives central restarts.

The dialog also supports manual entry and selecting a PEM certificate. Blank certificate fields use central's existing public-CA/manual trust. When editing, blank tokens and certificate fields preserve their stored values; importing a file for another worker ID is rejected. To rotate a certificate, edit the worker, supply the new certificate/fingerprint and confirm it again. Removing a registration removes its associated certificate approval; other workers are unaffected. Previously imported global trust entries remain under manual TLS management.

Manual deployments can continue using the existing TLS setup commands. Changes to that global trust store still require restarting the connecting component. Worker → central trust remains a separate setup step; importing this JSON changes only central → this worker trust.
