[English](DEPLOYMENT.md) | [Español](DEPLOYMENT.es.md)

# Deploy and test TunasGrid

Install **one main (central) server, Server Manager, one or more worker servers, and Chat Client**. Each component below has its own Linux and Windows instructions, including download, installation, configuration and start/stop. Read only the OS subsection relevant to each host; mixed Linux/Windows grids are supported.

**Edition:** reorganized on 2026-11-04 against current local source changes, before publication of their matching binaries. The guide requires the TLS wizard, two-token authentication, twenty-model catalog and hardware assessments. Use applications/documentation from the **same compatible release**. `0.1.5` in commands is an example: replace it with the compatible release actually downloaded.

The optional [Install Assistant](DOWNLOADS.md) detects hardware, recommends worker variants, and downloads selected components with SHA-256 verification. Its Installation tab also prepares Central Server, per-instance workers, Manager and Client, with configuration, TLS trust and start scripts. Download its Linux or Windows x64 archive from the release assets first.

Read [Global information](#1-global-information) first, then choose each host's OS below.

| Component | Linux instructions | Windows instructions |
| --- | --- | --- |
| [Main server](#2-main-server) | [2.1 Linux](#21-linux) | [2.2 Windows](#22-windows) |
| [Server Manager](#3-server-manager) | [3.1 Linux](#31-linux) | [3.2 Windows](#32-windows) |
| [Worker server](#4-worker-server) | [4.1 Linux](#41-linux) | [4.2 Windows](#42-windows) |
| [Chat Client](#5-chat-client) | [5.1 Linux](#51-linux) | [5.2 Windows](#52-windows) |

Then use [Model management](#6-model-management), [Verify the grid](#7-verify-the-grid), and [Routine operation/troubleshooting](#8-routine-operation-and-troubleshooting).

## 1. Global information

| Component | Responsibility | Install on |
| --- | --- | --- |
| `tunasgrid-server` | Accounts, sessions, central catalog, worker registration and request routing | Central host; no GPU required |
| `tunasgrid-model-server` | Downloads, verifies, loads and runs models; reports available hardware | Each inference host |
| `tunasgrid-server-manager` | Administrator desktop interface for the whole grid | Administrator's Linux/Windows desktop |
| `tunasgrid-client` | User login and conversations with loaded models | Each user's Linux/Windows desktop |

```mermaid
flowchart LR
    Manager["Server Manager<br/>administrator desktop"] -->|HTTPS administration| Central["Central server<br/>users · catalog · routing<br/>TCP 8080"]
    Client["Chat Client / API clients"] -->|HTTPS login and inference| Central
    Central <-->|"HTTPS control, inference and heartbeats"| W1["Worker 01 · CPU<br/>TCP 8081<br/>own model repository"]
    Central <-->|"HTTPS control, inference and heartbeats"| W2["Worker 02 · GPU<br/>TCP 8081<br/>own model repository"]
    W1 -->|HTTPS model downloads| HF[Hugging Face]
    W2 -->|HTTPS model downloads| HF
    Manager -->|HTTPS metadata and token checks| HF
```

Users connect **only to central**. Workers start with no models loaded. Each worker has its own model files, even when two workers run on the same machine. A grid has one central authority; this guide does not configure multiple central replicas.

Choose stable addresses. This guide uses:

| Instance | Example connection address | Data directory, relative to its installation root |
| --- | --- | --- |
| Central | `https://192.168.68.10:8080` | `data/server` |
| Worker 01 | `https://192.168.68.11:8081` | `data/worker-01` |
| Worker 02, optional | `https://192.168.68.12:8081` | `data/worker-02` |
| Manager | Connects to central | `data/manager` |
| Chat Client | Connects to central | `data/client` |

**Replace these example IPs with your addresses** in configuration files and certificate setup. For a one-machine installation, use `127.0.0.1` for central and workers. Workers sharing a machine need different ports, for example 8081 and 8082. `0.0.0.0` is a bind address, never a connection address.

### Host and network requirements

- Use Linux x86-64 or Windows x64 supported by the chosen package. Current Linux packages target Ubuntu 24.04 / compatible glibc 2.39+ systems; Alpine/musl and older glibc systems are unsupported. The legacy CPU worker relaxes CPU instruction requirements, not the Linux/glibc requirement.
- Manager and Chat Client need a graphical desktop; central and workers can be headless.
- Allow desktop → central TCP 8080, worker → central TCP 8080, and central → each worker's configured port. Restrict worker ports to the central host. Workers and Manager need outbound HTTPS to Hugging Face and its download hosts.
- Linux token generation needs OpenSSL (`sudo apt install openssl` on Ubuntu, if missing). The optional API check needs curl 7.76+; Windows token generation uses PowerShell/.NET.
- Keep host clocks correct. Allow disk space for application archives, selected model weights and temporary downloads. The central and worker packages bundle Java. Linux desktops need GTK 3 and the Client needs libmpv (`libmpv2` on Ubuntu 24.04). Windows desktops need the Microsoft Visual C++ runtime.
- For a CUDA worker, confirm `nvidia-smi` works. Use a CUDA-13-compatible NVIDIA GPU/driver. Current Linux and Windows CUDA packages include the required CUDA user-space libraries. Use CPU initially if GPU compatibility is uncertain.

### Shared installation rules

Download from [published TunasGrid releases](https://github.com/hcarralero-labs/tunasgrid-releases/releases), expand **Assets**, and select the application archive plus its `.sha256` file. GitHub's automatic Source code archives are not executable distributions. Drafts are not publicly downloadable. Install only the components needed on each host.

Each OS subsection creates/reuses the same per-host root:

```text
TunasGrid/
├── apps/         complete extracted application folders and bundled Java
├── config/       one .properties file per component/worker instance
├── data/         separate server, manager, worker-01 and client directories
├── certs/        exchanged public certificates
├── secrets/      two private token files per worker
└── downloads/    application archives and checksum sidecars
```

Run commands from this root: `$HOME/TunasGrid` on Linux or `%USERPROFILE%/TunasGrid` on Windows. The Start commands re-enter it for new terminals. Paths in `.properties` resolve against the **working directory**, not the config file's directory; they do not expand `~` or environment variables. If you choose another root, change all `cd`/`Set-Location` commands accordingly.

Keep every app's data directory separate. Remove conflicting `TUNASGRID_*` overrides from earlier setups: command line takes precedence over environment, then config. These steps describe a fresh deployment; back up existing data/credentials before an upgrade.

### Setup order and certificate exchange

1. Install/configure main server, create its TLS identity, export its public certificate, and start it.
2. Install/start Manager, trust central and initialize administrator/client accounts.
3. Install/configure each worker, generate its tokens and trust central. Send the worker's public certificate back to central.
4. **Stop central before running setup to import worker certificates, then restart it.** The data directory is locked during normal operation and running HTTP clients retain their original TLS trust. Log back into Manager after central restarts.
5. Start/register workers, download/load a model, then install/use Chat Client and complete the checks.

| Public certificate | Import into |
| --- | --- |
| Central `data/server/tls/identity/certificate.pem` | Each worker, Manager and Client; recipients save it as `certs/central.pem` |
| Worker `data/worker-01/tls/identity/certificate.pem` | Central; save as `certs/worker-01.pem` |

Confirm complete SHA-256 fingerprints through a trusted administrator channel. Exchange **public certificates only**, never private keystores or passwords. Generated certificates last 365 days; plan replacement before expiry. Setup commands exit without starting the app; normal commands omit `--tls-setup true`.

## 2. Main server

Choose the subsection matching the **central host**. This component needs no GPU.

The active file is the one selected by `--config` (or `TUNASGRID_CONFIG`); no other properties file is merged automatically. In an assistant installation, `start-central.sh`, `start-central.cmd` and `start-central.ps1` select `<installation-root>/config/server.properties`. Edit that file and restart central. Command-line options and environment variables still override its values.

Central packages keep a template in `examples/server.properties`. Its loopback address and default data directory are examples, so they can differ from the values chosen during installation. The live catalog defaults to `<dataDir>/models-catalog.json` (normally `<installation-root>/data/server/models-catalog.json` with the assistant). On first normal startup, central seeds a missing catalog from its JAR; subsequent starts retain the existing catalog. Manage it through Server Manager. The package does not need a separate catalog next to the template. A custom `catalog` setting changes the live path. Older packages may still contain `apps/tunasgrid-server/config/server.properties` and `apps/tunasgrid-server/config/models-catalog.json`; the generated launcher does not select them.

### 2.1 Linux

#### Download and install

Open the [release page](https://github.com/hcarralero-labs/tunasgrid-releases/releases) and download **`tunasgrid-server-VERSION-linux-x64.tar.gz`** and its matching **`.sha256`** file. Use the same compatible release as the other components. Prepare the directories:

```bash
export TNG_ROOT="$HOME/TunasGrid"
mkdir -p "$TNG_ROOT"/{apps,config,data,secrets,certs,downloads}
cd "$TNG_ROOT"
TNG_VERSION=0.1.5 # Replace with the release you downloaded
TNG_ARCHIVE="tunasgrid-server-${TNG_VERSION}-linux-x64.tar.gz"
```

Save both downloads in `downloads`, then verify and extract:

```bash
(
    set -e
    cd downloads
    sha256sum -c "$TNG_ARCHIVE.sha256"
    tar -xzf "$TNG_ARCHIVE" -C ../apps
)
```

Keep the complete extracted application folder, including its runtime and libraries.

#### Configuration

Use a text editor and save as UTF-8. Create **`config/server.properties`**:

```properties
host=0.0.0.0
port=8080
dataDir=data/server
modelId=qwen3-4b-q4-k-m
sessionIdleMinutes=15
```

All paths are relative to the `TunasGrid` working directory.

#### Create and distribute the TLS certificate

```bash
./apps/tunasgrid-server/tunasgrid-server --config config/server.properties --tls-setup true
```

At the wizard prompts:

1. Enter central's reachable names/IPs, for example `192.168.68.10,localhost,127.0.0.1`. Include exactly the address used by other components; do not enter a URL, port or `0.0.0.0`.
2. Leave the trust-import path blank for now. Setup creates the identity and exits without starting central.
3. Record central's displayed **SHA-256 fingerprint**. Send the public file **`data/server/tls/identity/certificate.pem`** to the other hosts. Each recipient saves it as **`certs/central.pem`** after creating its installation directories. Communicate the expected fingerprint through a trusted administrator channel.

On a single machine, copy the same public certificate locally into `certs/central.pem`. Keep `identity.p12` and its password on the central host. Do not put `tlsSetup=true` in normal configuration: it deliberately exits after setup.

#### Start, stop and restart

```bash
cd "$HOME/TunasGrid"
./apps/tunasgrid-server/tunasgrid-server --config config/server.properties
```

Keep the console running. Stop with **Ctrl+C** in that console and wait for exit. Restart with the same command and configuration. On first startup, open **`data/server/admin-initial-password.txt`** privately to obtain the initial `admin` password. Existing accounts/passwords are retained. Keep the same data directory to retain configuration/TLS state.

#### Trust worker certificates (Linux central)

**Run this subsection when the worker instructions direct you here**, after receiving `certs/worker-01.pem` and its expected fingerprint. Otherwise continue to Server Manager.

1. Finish active requests/file operations, then stop central with **Ctrl+C**. Its data directory is locked while it runs, so setup cannot update the same instance concurrently.
2. Run setup again; the existing central identity is reused:

```bash
./apps/tunasgrid-server/tunasgrid-server --config config/server.properties --tls-setup true
```

3. Enter `certs/worker-01.pem`, confirm that worker's complete SHA-256 fingerprint, then leave the next import path blank. Import each additional worker certificate in the same way.
4. Restart central normally:

```bash
./apps/tunasgrid-server/tunasgrid-server --config config/server.properties
```

5. Log back into Manager/Client after the central restart; previous sessions no longer exist. Continue the worker's Start/Registration instructions. Central restart retains users, catalog and registrations.

### 2.2 Windows

#### Download and install

Open the [release page](https://github.com/hcarralero-labs/tunasgrid-releases/releases) and download **`tunasgrid-server-VERSION-windows-x64.zip`** and its matching **`.sha256`** file. Use the same compatible release as the other components. Prepare the directories in PowerShell 7:

```powershell
$ErrorActionPreference = 'Stop'
$TngRoot = "$env:USERPROFILE/TunasGrid".Replace('\','/')
'apps','config','data','secrets','certs','downloads' | ForEach-Object {
    New-Item -ItemType Directory -Force "$TngRoot/$_" | Out-Null
}
Set-Location $TngRoot
$TngVersion = '0.1.5' # Replace with the release you downloaded
$TngArchive = "tunasgrid-server-$TngVersion-windows-x64.zip"
```

Save both downloads in `assistant`, then verify and extract:

```powershell
$expected = ((Get-Content "downloads/$TngArchive.sha256" -Raw).Trim() -split '\s+')[0]
if ((Get-FileHash "downloads/$TngArchive" -Algorithm SHA256).Hash -ine $expected) {
    throw "Checksum failed: $TngArchive"
}
Expand-Archive -LiteralPath "downloads/$TngArchive" -DestinationPath apps
```

Keep the complete extracted application folder, including its runtime and libraries.

#### Configuration

Use a text editor such as Notepad; save as UTF-8 and select **All files** to avoid adding `.txt`. Create **`config/server.properties`**:

```properties
host=0.0.0.0
port=8080
dataDir=data/server
modelId=qwen3-4b-q4-k-m
sessionIdleMinutes=15
```

All paths are relative to the `TunasGrid` working directory.

#### Create and distribute the TLS certificate

```powershell
& ./apps/tunasgrid-server/tunasgrid-server.exe --config config/server.properties --tls-setup true
```

At the wizard prompts:

1. Enter central's reachable names/IPs, for example `192.168.68.10,localhost,127.0.0.1`. Include exactly the address used by other components; do not enter a URL, port or `0.0.0.0`.
2. Leave the trust-import path blank for now. Setup creates the identity and exits without starting central.
3. Record central's displayed **SHA-256 fingerprint**. Send the public file **`data/server/tls/identity/certificate.pem`** to the other hosts. Each recipient saves it as **`certs/central.pem`** after creating its installation directories. Communicate the expected fingerprint through a trusted administrator channel.

On a single machine, copy the same public certificate locally into `certs/central.pem`. Keep `identity.p12` and its password on the central host. Do not put `tlsSetup=true` in normal configuration: it deliberately exits after setup.

#### Start, stop and restart

```powershell
Set-Location "$env:USERPROFILE/TunasGrid"
& ./apps/tunasgrid-server/tunasgrid-server.exe --config config/server.properties
```

Keep the console running. Stop with **Ctrl+C** in that console and wait for exit. Restart with the same command and configuration. On first startup, open **`data/server/admin-initial-password.txt`** privately to obtain the initial `admin` password. Existing accounts/passwords are retained. Keep the same data directory to retain configuration/TLS state.

#### Trust worker certificates (Windows central)

**Run this subsection when the worker instructions direct you here**, after receiving `certs/worker-01.pem` and its expected fingerprint. Otherwise continue to Server Manager.

1. Finish active requests/file operations, then stop central with **Ctrl+C**. Its data directory is locked while it runs, so setup cannot update the same instance concurrently.
2. Run setup again; the existing central identity is reused:

```powershell
& ./apps/tunasgrid-server/tunasgrid-server.exe --config config/server.properties --tls-setup true
```

3. Enter `certs/worker-01.pem`, confirm that worker's complete SHA-256 fingerprint, then leave the next import path blank. Import each additional worker certificate in the same way.
4. Restart central normally:

```powershell
& ./apps/tunasgrid-server/tunasgrid-server.exe --config config/server.properties
```

5. Log back into Manager/Client after the central restart; previous sessions no longer exist. Continue the worker's Start/Registration instructions. Central restart retains users, catalog and registrations.

## 3. Server Manager

Use the Server Manager archive for your desktop platform. Verify the accompanying SHA-256 file and keep the entire extracted directory under `apps/`.

### 3.1 Linux

Download `tunasgrid-server-manager-VERSION-linux-x64.tar.gz` and its `.sha256` file into `~/TunasGrid/downloads`. From the installation root, run the following commands with the version you downloaded.

```bash
cd "$HOME/TunasGrid"
TNG_VERSION=0.1.5
TNG_ARCHIVE="tunasgrid-server-manager-${TNG_VERSION}-linux-x64.tar.gz"
mkdir -p apps
(cd downloads && sha256sum -c "$TNG_ARCHIVE.sha256")
tar -xzf "downloads/$TNG_ARCHIVE" -C apps
./apps/tunasgrid-server-manager/tunasgrid-server-manager --server-url https://192.168.68.10:8080 --data-dir data/manager
```

### 3.2 Windows

Download `tunasgrid-server-manager-VERSION-windows-x64.zip` and its `.sha256` file into `$HOME/TunasGrid/downloads`. From the installation root, run these PowerShell commands with the version you downloaded.

```powershell
Set-Location "$HOME/TunasGrid"
$Version = '0.1.5'
$Archive = "downloads/tunasgrid-server-manager-$Version-windows-x64.zip"
$Expected = (Get-Content "$Archive.sha256" -Raw).Trim().Split()[0]
if ((Get-FileHash -Algorithm SHA256 $Archive).Hash -ine $Expected) { throw 'SHA-256 mismatch' }
Expand-Archive -Path $Archive -DestinationPath apps
& ./apps/tunasgrid-server-manager/tunasgrid_server_manager.exe --server-url https://192.168.68.10:8080 --data-dir data/manager
```

Replace the example URL with central's HTTPS address. For a private CA or a self-signed certificate, open **TLS certificates**, choose the public `certs/central.pem` file and confirm the administrator-supplied SHA-256 fingerprint before signing in. Log in as `admin` on first setup, then create user accounts under **Users**. Close the app window to exit. [Manager guide](manager/README.md)

## 4. Worker server

If you installed the worker with Install Assistant, use [Worker registration JSON](#worker-registration-json) to register its certificate and tokens together without restarting central. The platform instructions below also cover manual installation.

Worker packages keep their template in `examples/worker.properties`. It is not loaded automatically. In an assistant installation, `start-worker-01.sh`, `start-worker-01.cmd` and `start-worker-01.ps1` select `<installation-root>/config/workers/worker-01.properties`. Edit that instance file and restart the worker. Manual deployments can use another path selected with `--config`; command-line options override environment variables, which override that file. The example's ID, port and addresses can differ from your instance settings.

Without a data directory override, a worker uses `~/.tunasgrid/model-server`. The assistant explicitly uses `<installation-root>/data/workers/<workerId>`; downloaded models default to `<dataDir>/models`, and the local catalog cache defaults to `<dataDir>/models-catalog.json`. The central server administers the catalog and synchronizes the worker's cache. Each worker instance needs its own data/model directories, configuration, ID and two tokens. Workers sharing a machine also need separate listening ports. Older installations may retain `apps/workers/<workerId>/config/worker.properties`; the generated launcher does not select that example.

Choose the subsection matching the **inference host**. Central and Manager should already be configured. Each worker owns its downloads and resident models.

### 4.1 Linux

#### Download and install

Open the [release page](https://github.com/hcarralero-labs/tunasgrid-releases/releases) and download **`tunasgrid-model-server-VERSION-linux-x64-cpu.tar.gz`** and its matching **`.sha256`** file. Use the same compatible release as the other components. Prepare the directories:

```bash
export TNG_ROOT="$HOME/TunasGrid"
mkdir -p "$TNG_ROOT"/{apps,config,data,secrets,certs,downloads}
cd "$TNG_ROOT"
TNG_VERSION=0.1.5 # Replace with the release you downloaded
TNG_ARCHIVE="tunasgrid-model-server-${TNG_VERSION}-linux-x64-cpu.tar.gz"
```

For an older CPU, use the `-cpu-legacy.tar.gz` variant. For a supported NVIDIA GPU, use `-cuda.tar.gz`. Set `TNG_ARCHIVE` to the chosen filename. Linux CUDA packages bundle user-space runtimes; the compatible NVIDIA driver comes from the host. For AMD/Intel/NVIDIA Vulkan, select `-vulkan.tar.gz` and install a Vulkan 1.2+ capable GPU driver. For Intel SYCL, select `-sycl.tar.gz`, install the supported Intel GPU compute driver. The Linux SYCL package bundles the matching oneAPI runtime, adapters and loaders; launch it directly.

Save both downloads in `assistant`, then verify and extract:

```bash
(
    set -e
    cd downloads
    sha256sum -c "$TNG_ARCHIVE.sha256"
    tar -xzf "$TNG_ARCHIVE" -C ../apps
)
```

Keep the complete extracted application folder, including its runtime and libraries. Choose one backend per application directory; different backend binaries need separate installation roots.

#### Configuration

Use a text editor and save as UTF-8. Create **`config/worker-01.properties`**:

```properties
host=0.0.0.0
port=8081
dataDir=data/worker-01
modelsDir=data/worker-01/models
workerId=worker-01
centralUrl=https://192.168.68.10:8080
centralTokenFile=secrets/worker-01-central.token
workerTokenFile=secrets/worker-01-worker.token
modelId=qwen3-4b-q4-k-m
contextTokens=2048
gpuLayers=0
maxModels=2
```

Replace central's example IP with its actual DNS name/IP. All paths are relative to the `TunasGrid` working directory.

Use `gpuLayers=0` for the initial CPU test. Manager can request positive GPU layers on a CUDA worker later. `maxModels=2` is the resident-model limit, not a guarantee that two arbitrary models fit.

#### Generate the two worker tokens

Run once in this host's installation root. Existing token files are preserved; do not regenerate them during routine restarts.

```bash
umask 077
for direction in central worker; do
    file="secrets/worker-01-$direction.token"
    if [ ! -e "$file" ]; then openssl rand -hex 32 > "$file"; fi
    chmod 600 "$file"
done
```

Each file must contain a different 64-character hexadecimal token. `worker-01-central.token` authorizes **central → worker** operations; `worker-01-worker.token` authorizes **worker → central** heartbeats. Transfer these values only to the administrator who registers the worker, not to chat users.

#### Configure TLS in both directions

Save central's public certificate as `certs/central.pem` and obtain its expected fingerprint. Run:

```bash
./apps/tunasgrid-model-server/tunasgrid-model-server --config config/worker-01.properties --tls-setup true
```

1. Enter this worker's actual reachable names/IPs, for example `192.168.68.11,localhost,127.0.0.1`.
2. Enter `certs/central.pem` at the import prompt and confirm central's full expected SHA-256 fingerprint. Leave the next import path blank to finish.
3. Record the worker's displayed fingerprint. Send **`data/worker-01/tls/identity/certificate.pem`** to the central host as **`certs/worker-01.pem`**, with its fingerprint through your trusted administrator channel.
4. On the central host, follow **[Trust worker certificates (Linux central)](#trust-worker-certificates-linux-central)** or **[Trust worker certificates (Windows central)](#trust-worker-certificates-windows-central)** according to **central's OS**. That step stops central, imports the worker certificate and restarts central. A Linux worker can use a Windows central and vice versa.

Keep this worker's `identity.p12` and password on this host. Even on one machine, each JVM has separate trust/data and both directions must be approved.

#### Start, stop and restart

```bash
cd "$HOME/TunasGrid"
./apps/tunasgrid-model-server/tunasgrid-model-server --config config/worker-01.properties
```

Keep the console running. Stop with **Ctrl+C** in that console and wait for exit. Restart with the same command and configuration. A heartbeat warning is expected before administrator registration. The worker starts with no models loaded; load them through Manager after registration. Keep the same data directory to retain configuration/TLS state.

#### Register with main server through Manager

With central and this worker running, open Manager and log into central again if it restarted. Choose **Model servers → Register worker…**:

| Field | Worker 01 value |
| --- | --- |
| Worker ID | `worker-01`, exactly matching configuration |
| Model server URL | `https://192.168.68.11:8081`, or this worker's actual address |
| Central → Worker token | Contents of `secrets/worker-01-central.token` |
| Worker → Central token | Contents of `secrets/worker-01-worker.token` |

Wait about 15 seconds and **Refresh**. **Online=true** and **Capacity=2** confirm authenticated heartbeat, reverse health/identity checks and catalog synchronization. In **Catalog**, select `worker-01` in **Model server**: its repository and current hardware information should appear. Continue to [model management](#6-model-management).

To edit a registration, use **Model servers → Edit worker…**. The ID is fixed; blank token fields retain current values. A changed port/credential requires matching worker configuration and restart; a changed hostname/IP also needs a matching certificate. **Remove worker** stops new routing but does not stop its process or erase files; stop/rotate credentials when retiring it.

### 4.2 Windows

#### Download and install

Open the [release page](https://github.com/hcarralero-labs/tunasgrid-releases/releases) and download **`tunasgrid-model-server-VERSION-windows-x64-cpu.zip`** and its matching **`.sha256`** file. Use the same compatible release as the other components. Prepare the directories in PowerShell 7:

```powershell
$ErrorActionPreference = 'Stop'
$TngRoot = "$env:USERPROFILE/TunasGrid".Replace('\','/')
'apps','config','data','secrets','certs','downloads' | ForEach-Object {
    New-Item -ItemType Directory -Force "$TngRoot/$_" | Out-Null
}
Set-Location $TngRoot
$TngVersion = '0.1.5' # Replace with the release you downloaded
$TngArchive = "tunasgrid-model-server-$TngVersion-windows-x64-cpu.zip"
```

For an older x64 CPU missing Haswell instructions, use `-cpu-legacy.zip` and set `$TngArchive` to that filename. It includes a Windows x86-64/SSE2 JNI build and Java 21; supported Windows/Java requirements still apply. For a CUDA worker, download the `-cuda-windows.zip` variant and set `$TngArchive` to that filename. Install a CUDA-13-compatible NVIDIA driver. Current packages bundle the CUDA libraries beside the launcher. For Vulkan, choose `-vulkan-windows.zip` and install a compatible AMD/Intel/NVIDIA GPU driver with Vulkan 1.2+. For Intel SYCL choose `-sycl-windows.zip`, install the supported Intel GPU compute driver. Both packages include their runtime libraries and loaders beside the launcher, so separate Vulkan/oneAPI installation and manual PATH changes are unnecessary.

Save both downloads in `assistant`, then verify and extract:

```powershell
$expected = ((Get-Content "downloads/$TngArchive.sha256" -Raw).Trim() -split '\s+')[0]
if ((Get-FileHash "downloads/$TngArchive" -Algorithm SHA256).Hash -ine $expected) {
    throw "Checksum failed: $TngArchive"
}
Expand-Archive -LiteralPath "downloads/$TngArchive" -DestinationPath apps
```

Keep the complete extracted application folder, including its runtime and libraries. Choose one backend per application directory; different backend binaries need separate installation roots.

#### Configuration

Use a text editor such as Notepad; save as UTF-8 and select **All files** to avoid adding `.txt`. Create **`config/worker-01.properties`**:

```properties
host=0.0.0.0
port=8081
dataDir=data/worker-01
modelsDir=data/worker-01/models
workerId=worker-01
centralUrl=https://192.168.68.10:8080
centralTokenFile=secrets/worker-01-central.token
workerTokenFile=secrets/worker-01-worker.token
modelId=qwen3-4b-q4-k-m
contextTokens=2048
gpuLayers=0
maxModels=2
```

Replace central's example IP with its actual DNS name/IP. All paths are relative to the `TunasGrid` working directory.

Use `gpuLayers=0` for the initial CPU test. Manager can request positive GPU layers on a CUDA worker later. `maxModels=2` is the resident-model limit, not a guarantee that two arbitrary models fit.

#### Generate the two worker tokens

Run once in this host's installation root. Existing token files are preserved; do not regenerate them during routine restarts.

```powershell
$account = [System.Security.Principal.WindowsIdentity]::GetCurrent().Name
icacls secrets /inheritance:r /grant:r "${account}:(OI)(CI)F"
if ($LASTEXITCODE -ne 0) { throw 'Cannot protect secrets; use an NTFS folder you own.' }
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
try {
    'central','worker' | ForEach-Object {
        $file = "secrets/worker-01-$_.token"
        if (!(Test-Path $file)) {
            $bytes = New-Object byte[] 32
            $rng.GetBytes($bytes)
            $hex = [BitConverter]::ToString($bytes).Replace('-','').ToLowerInvariant()
            [IO.File]::WriteAllText((Join-Path (Get-Location).Path $file), $hex + "`n", [Text.Encoding]::ASCII)
        }
    }
} finally { $rng.Dispose(); Remove-Variable hex -ErrorAction SilentlyContinue }
```

Each file must contain a different 64-character hexadecimal token. `worker-01-central.token` authorizes **central → worker** operations; `worker-01-worker.token` authorizes **worker → central** heartbeats. Transfer these values only to the administrator who registers the worker, not to chat users.

#### Configure TLS in both directions

Save central's public certificate as `certs/central.pem` and obtain its expected fingerprint. Run:

```powershell
& ./apps/tunasgrid-model-server/tunasgrid-model-server.exe --config config/worker-01.properties --tls-setup true
```

1. Enter this worker's actual reachable names/IPs, for example `192.168.68.11,localhost,127.0.0.1`.
2. Enter `certs/central.pem` at the import prompt and confirm central's full expected SHA-256 fingerprint. Leave the next import path blank to finish.
3. Record the worker's displayed fingerprint. Send **`data/worker-01/tls/identity/certificate.pem`** to the central host as **`certs/worker-01.pem`**, with its fingerprint through your trusted administrator channel.
4. On the central host, follow **[Trust worker certificates (Linux central)](#trust-worker-certificates-linux-central)** or **[Trust worker certificates (Windows central)](#trust-worker-certificates-windows-central)** according to **central's OS**. That step stops central, imports the worker certificate and restarts central. A Linux worker can use a Windows central and vice versa.

Keep this worker's `identity.p12` and password on this host. Even on one machine, each JVM has separate trust/data and both directions must be approved.

#### Start, stop and restart

```powershell
Set-Location "$env:USERPROFILE/TunasGrid"
& ./apps/tunasgrid-model-server/tunasgrid-model-server.exe --config config/worker-01.properties
```

Keep the console running. Stop with **Ctrl+C** in that console and wait for exit. Restart with the same command and configuration. A heartbeat warning is expected before administrator registration. The worker starts with no models loaded; load them through Manager after registration. Keep the same data directory to retain configuration/TLS state.

#### Register with main server through Manager

With central and this worker running, open Manager and log into central again if it restarted. Choose **Model servers → Register worker…**:

| Field | Worker 01 value |
| --- | --- |
| Worker ID | `worker-01`, exactly matching configuration |
| Model server URL | `https://192.168.68.11:8081`, or this worker's actual address |
| Central → Worker token | Contents of `secrets/worker-01-central.token` |
| Worker → Central token | Contents of `secrets/worker-01-worker.token` |

Wait about 15 seconds and **Refresh**. **Online=true** and **Capacity=2** confirm authenticated heartbeat, reverse health/identity checks and catalog synchronization. In **Catalog**, select `worker-01` in **Model server**: its repository and current hardware information should appear. Continue to [model management](#6-model-management).

To edit a registration, use **Model servers → Edit worker…**. The ID is fixed; blank token fields retain current values. A changed port/credential requires matching worker configuration and restart; a changed hostname/IP also needs a matching certificate. **Remove worker** stops new routing but does not stop its process or erase files; stop/rotate credentials when retiring it.

### 4.3 Add another worker

Repeat the appropriate OS subsection for Worker 02, substituting these values in config paths, token generation, TLS export, Start commands and Manager registration:

| Setting | Worker 01 | Worker 02 |
| --- | --- | --- |
| Config file | `config/worker-01.properties` | `config/worker-02.properties` |
| `workerId` | `worker-01` | `worker-02` |
| `dataDir` | `data/worker-01` | `data/worker-02` |
| `modelsDir` | `data/worker-01/models` | `data/worker-02/models` |
| Central-token file | `secrets/worker-01-central.token` | `secrets/worker-02-central.token` |
| Worker-token file | `secrets/worker-01-worker.token` | `secrets/worker-02-worker.token` |
| Public certificate at central | `certs/worker-01.pem` | `certs/worker-02.pem` |
| Example URL on another host | `https://192.168.68.11:8081` | `https://192.168.68.12:8081` |
| Port when sharing one host | 8081 | 8082 |

Generate new distinct tokens for each worker. Include the worker's actual hostname/IP in its certificate. The same worker executable/backend can serve multiple instances with different data directories, model repositories, IDs and ports. Different backend binaries need separate application roots. Each worker imports central's certificate; central imports each worker certificate.

Manager and Client still use the same central URL. Select Worker 02 in Catalog to download/load models there. Loading the same model ID on both workers allows routing to either healthy worker. Workers do not pool RAM/VRAM or automatically replicate model files.

## 5. Chat Client

Use the Chat Client archive for your desktop platform. Verify the accompanying SHA-256 file and keep the entire extracted directory under `apps/`.

### 5.1 Linux

Download `tunasgrid-client-VERSION-linux-x64.tar.gz` and its `.sha256` file into `~/TunasGrid/downloads`. From the installation root, run the following commands with the version you downloaded.

```bash
cd "$HOME/TunasGrid"
TNG_VERSION=0.1.5
TNG_ARCHIVE="tunasgrid-client-${TNG_VERSION}-linux-x64.tar.gz"
mkdir -p apps
(cd downloads && sha256sum -c "$TNG_ARCHIVE.sha256")
tar -xzf "downloads/$TNG_ARCHIVE" -C apps
./apps/tunasgrid-client/tunasgrid_client --server-url https://192.168.68.10:8080 --data-dir data/client
```

### 5.2 Windows

Download `tunasgrid-client-VERSION-windows-x64.zip` and its `.sha256` file into `$HOME/TunasGrid/downloads`. From the installation root, run these PowerShell commands with the version you downloaded.

```powershell
Set-Location "$HOME/TunasGrid"
$Version = '0.1.5'
$Archive = "downloads/tunasgrid-client-$Version-windows-x64.zip"
$Expected = (Get-Content "$Archive.sha256" -Raw).Trim().Split()[0]
if ((Get-FileHash -Algorithm SHA256 $Archive).Hash -ine $Expected) { throw 'SHA-256 mismatch' }
Expand-Archive -Path $Archive -DestinationPath apps
& ./apps/tunasgrid-client/tunasgrid_client.exe --server-url https://192.168.68.10:8080 --data-dir data/client
```

Replace the example URL with central's HTTPS address. For a private CA or a self-signed certificate, select **Import TLS certificate** and confirm the fingerprint of `certs/central.pem`. Select **Connect**, sign in with a user account or API key, and choose a loaded model in **Chat**. Use **Refresh models** to update the list. Close the app window to exit. [Client guide](client/README.md)

## 6. Model management

The following Manager actions are the same on Linux and Windows. In **Catalog**, select the desired worker first.

**Resource fit** reflects that worker's current free resources: green = recommended estimate met, amber = minimum/tight or at capacity, red = insufficient assessed memory, gray = unknown/stale, blue = already loaded. Hover for separate CPU/GPU details. Missing GPU telemetry does not prevent CPU use, and an estimate does not guarantee allocation success.

Download and load the first model:

1. Select **Qwen3 4B**, ID **`qwen3-4b-q4-k-m`**, for the baseline test. It downloads approximately 2.5 GB. On a smaller worker, choose **Qwen3 1.7B**, ID **`qwen3-17b-q4-k-m`**; the historical ID denotes 1.7B, not 17B.
2. Click **Review license / terms** and read the upstream terms. **Repository / request access** opens the Hugging Face repository when access must be requested.
3. For a restricted model, sign into Hugging Face, accept its terms/request access and wait for approval. Click **Create token**, create a read token for the same approved account, paste it into **Hugging Face token**, then **Validate token**. Public repositories generally need no token. Local license confirmation does not grant Hugging Face access.
4. Click **Download selected**, check the license/terms confirmation, and confirm. The selected worker downloads directly from Hugging Face, not to the administrator's desktop. Wait for Installed/Verified to become true. Vision entries download both the main GGUF and matching projector.
5. Click **Verify selected on server** if you want an explicit size/SHA-256 recheck. Wait for completion before loading.
6. Click **Load selected**. For the first test choose **GPU layers = 0**, **mode = generation**. Wait for Loaded to become true. On a CUDA worker, use a positive layer count to enable offload; start conservatively if VRAM is limited.

The top Hugging Face token remains available during the Manager session and is cleared on logout/exit or **Clear token**. It is separate from user passwords and worker tokens.

The worker's `maxModels` limits resident models; Manager disables Load when that worker is full. Use **Unload selected** to free a slot/memory. Downloaded files remain installed. The configured default model is used only when an API request omits `model`; load `qwen3-4b-q4-k-m` if you intend to rely on that default.

### Catalog, accounts and sessions

- **Add from Hugging Face…:** enter `owner/name`, select a supported single GGUF, review the metadata and ID, and confirm. Then select a worker and Download. The importer does not infer hardware requirements or pair vision projectors automatically; use the supplied vision entries for this guide. Split-file imports are unsupported.
- **Remove catalog entry:** unload it and finish operations on every worker first. All workers must be reachable/synchronized. The configured default cannot be removed. Downloaded files are retained.
- **Users:** create client/administrator accounts, change roles/passwords and create/revoke API keys. The `admin` user cannot be deleted or demoted.
- **Active clients** shows authenticated desktop sessions. **Logs** selects central/worker logs. Catalog/users are central; download/verify/load/unload target the selected worker.

### Embeddings and vision

| Model type | Load mode | How to use it |
| --- | --- | --- |
| Text/chat | `generation` | Chat Client or `POST /v1/chat/completions` |
| Embeddings | `embedding`, preselected for embedding catalog entries | `POST /v1/embeddings`; embedding entries do not appear in Chat Client |
| Vision | `generation`; main GGUF and matching projector are required | Image attachments in Chat Client or image content through `POST /v1/chat/completions` |

An embedding request can use `{"model":"qwen3-embedding-06b-q8-0","input":"A short test sentence."}` and should return a numeric `data[0].embedding` vector. For vision, use a loaded vision model and a user `content` array with text and an `image_url` data URI containing real base64 image bytes. Keep the complete JSON request below 1 MiB. The current Responses translator does not preserve images; use Chat Completions for image requests.

## 7. Verify the grid

### 7.1 Acceptance checklist

Complete these checks after installing the components and loading a model:

| Check | Expected result |
| --- | --- |
| Manager logs in to central | Administrator access succeeds |
| All registered workers | Online=true, correct capacity and repository |
| Select different workers in Catalog | Hardware, Installed and Loaded reflect the selected worker |
| Download and Verify | Both succeed; SHA-256 verification covers required projector files |
| Load and Chat | Generated answer arrives through central |
| Active clients | Logged-in desktop session appears |
| Load/unload from another Manager session | Other Manager/Client views update on refresh/polling |
| Two workers with the same model loaded: stop Worker 01, wait up to about a minute, refresh and send a new message | Worker 01 is offline; the same model remains usable on Worker 02 |
| Restart Worker 01 | It becomes online again; load its models explicitly because resident models are not restored automatically |

An in-flight request on a stopped worker can fail; retry after state refresh. If a model exists on only one worker, stopping that worker makes the model unavailable, as expected.

### 7.2 API check on Linux or Windows

In Manager, open **Users**, select `demo`, then **API keys… → Create key**. Copy the displayed key once. On a machine with `curl`, use central's public certificate as `certs/central.pem`:

#### Linux API check

```bas
read -rsp 'TunasGrid API key: ' TNG_API_KEY; echo
printf 'header = "Authorization: Bearer %s"\n' "$TNG_API_KEY" |
  curl --fail-with-body --cacert certs/central.pem --config - \
    https://192.168.68.10:8080/v1/models
printf 'header = "Authorization: Bearer %s"\n' "$TNG_API_KEY" |
  curl --fail-with-body --cacert certs/central.pem --config - \
    -H 'Content-Type: application/json' \
    -d '{"model":"qwen3-4b-q4-k-m","messages":[{"role":"user","content":"Say hello."}],"max_tokens":256,"stream":false}' \
    https://192.168.68.10:8080/v1/chat/completions
unset TNG_API_KEY
```

#### Windows API check (PowerShell 7)

```powershell
$secureKey = Read-Host 'TunasGrid API key' -AsSecureString
$apiKey = [System.Net.NetworkCredential]::new('', $secureKey).Password
$authConfig = 'header = "Authorization: Bearer ' + $apiKey + '"'
$authConfig | curl.exe --fail-with-body --cacert certs/central.pem --config - https://192.168.68.10:8080/v1/models
'{"model":"qwen3-4b-q4-k-m","messages":[{"role":"user","content":"Say hello."}],"max_tokens":256,"stream":false}' |
    Set-Content -Encoding utf8 api-request.json
$authConfig | curl.exe --fail-with-body --cacert certs/central.pem --config - -H 'Content-Type: application/json' --data-binary '@api-request.json' https://192.168.68.10:8080/v1/chat/completions
Remove-Variable apiKey,authConfig,secureKey
Remove-Item api-request.json
```

Replace the IP and model ID if you used different values. `/v1/models` should list the loaded model; Chat Completions should return JSON with `choices`. The HTTP client must trust central; do not use `-k`/skip certificate verification. API keys authorize inference/discovery, not administration.

## 8. Routine operation and troubleshooting

**Stop order:** finish downloads/requests, logout/close desktop apps, stop workers, then stop central using the commands in their Linux/Windows sections. The packages are portable applications; they do not install OS services. Configure any later service manager to use the same installation root as its working directory.

**Restart:** run central's normal command, then each worker's normal command, then Manager/Client. Keep the same configuration and data directories. Do not regenerate tokens or TLS identities. Log in again after a central restart and explicitly reload desired models on restarted workers.

**Backup:** after stopping services, back up `config`, `secrets`, and central's `data/server` (users, catalog, worker registry, API-key hashes and TLS state). Back up each worker's TLS state and token files; retaining its `models` directory avoids downloads. Desktop trust lives in `data/manager` and `data/client`. Keep backups private: they contain operational credentials and private keys.

### Diagnose a failed checkpoint

| Symptom | Check/action |
| --- | --- |
| No downloadable assets | Expand Assets on a published release; drafts require maintainer access. Obtain matching binaries before following this source-edition guide. |
| No connection / connection refused | Service console still running; correct URL/port; `host=0.0.0.0` for LAN; correct firewall direction. A connection URL must never contain `0.0.0.0`. |
| Certificate trust or hostname error | Use **TLS certificates** in Manager or **Import TLS certificate** in Chat Client and confirm central's fingerprint. Also check the URL's DNS/IP is in certificate SANs and certificate/time are valid. |
| Worker stays offline | Both distinct token values and directions match; ID matches; central and worker trust each other; central can reach registered worker URL. Allow heartbeat/refresh time and inspect Model servers Status. |
| Login rejected | Use central's generated initial password only on first installation, or the current password afterward. Role must be administrator for Manager. |
| Download gets 401/403 | Complete upstream license/access approval, then use a read token for the same approved Hugging Face account. |
| Flickering in deprecated Java GUIs on NVIDIA/Wayland | Historical Java packages used JetBrains Runtime and `uiBackend=auto` for native Wayland. Current desktop releases use Flutter. For the old Java applications only: Startup logs should report `sun.awt.wl.WLToolkit`. `--ui-backend x11` forces XWayland for comparison; an Ubuntu on Xorg session is another workaround. The old software flags did not resolve the reported Wayland flicker. Worker GPU inference is independent. |
| Load button unavailable | Selected worker online; model installed/enabled; no file operation; resident model count below `maxModels`. |
| GPU information Unknown / no GPU use | Correct CUDA package/driver; working `nvidia-smi`; positive GPU layers when loading. Multiple GPU visibility can make estimates unknown; CPU packages always use the CPU backend. |
| Out of memory / loading failure | Unload another model, choose a smaller one, reduce GPU layers/context or use CPU. Catalog estimates are advisory. Check worker logs for architecture/backend errors. |
| Chat model missing | It must be loaded on a healthy synchronized worker; it must be a generation model. Refresh or log in again if the session expired. |
| Illegal instruction on Linux or Windows | Select the matching operating system’s legacy CPU worker for unsupported CPU instruction sets; host OS/glibc requirements still apply. |

Read **Manager → Logs**, or the owning host's `data/INSTANCE/logs/events.jsonl` and console. Central and worker logs share request IDs for routed requests. Keep credentials and private keys out of support reports.

### Repair a worker certificate with the wrong hostname/IP

A valid registration and a successful Worker → Central heartbeat do not prove the reverse connection works. Central must also verify the worker certificate at its registered HTTPS URL. For example, a certificate containing `192.168.68.40` cannot authenticate `https://192.168.68.140:8081`. Importing that certificate again does not correct its names. Manager shows the selected worker's connection error in the status bar and the **Offline** tooltip; **Download selected** explains its disabled state in its tooltip. Downloads require an online worker, but do not require a free loaded-model slot.

Use a connection URL covered by the certificate and reachable from central, or reissue the worker certificate for the correct address. The commands below repair an **application-generated self-signed identity** for `worker-01`, using `192.168.68.140`, `localhost` and `127.0.0.1`. Substitute your actual instance and addresses. For a CA-issued identity, obtain a corrected certificate from that CA instead.

#### Linux: correct the self-signed worker identity

Stop the worker and central in their consoles with **Ctrl+C** first. Keep their configuration, token files and model repository. From the installation root, back up the identity, reissue its certificate using the existing key, and export the corrected public certificate:

```bash
cd "$HOME/TunasGrid"
tlsBackup=$(mktemp -d data/worker-01/tls/identity-backup.XXXXXX)
cp -a data/worker-01/tls/identity/. "$tlsBackup/"
./apps/tunasgrid-model-server/runtime/bin/keytool -selfcert \
  -alias identity -keystore data/worker-01/tls/identity/identity.p12 \
  -storepass:file data/worker-01/tls/identity/password \
  -keypass:file data/worker-01/tls/identity/password \
  -sigalg SHA256withRSA -validity 365 \
  -ext SAN=ip:192.168.68.140,dns:localhost,ip:127.0.0.1 \
  -ext EKU=serverAuth -ext BC=ca:false
./apps/tunasgrid-model-server/runtime/bin/keytool -exportcert -rfc \
  -alias identity -keystore data/worker-01/tls/identity/identity.p12 \
  -storepass:file data/worker-01/tls/identity/password \
  -file data/worker-01/tls/identity/certificate.pem
cp data/worker-01/tls/identity/certificate.pem certs/worker-01.pem
./apps/tunasgrid-model-server/runtime/bin/keytool -printcert -file certs/worker-01.pem
./apps/tunasgrid-server/tunasgrid-server --config config/server.properties \
  --tls-trust-file certs/worker-01.pem --tls-setup true
```

Check the displayed Subject Alternative Names and approve the SHA-256 fingerprint from `-printcert` when central's setup asks for it. If the worker is on a different host, copy only its public `certificate.pem` to central's `certs/worker-01.pem` over a trusted channel, verify the fingerprint, and run central's setup command there. Never copy the worker's private keystore/password to central.

Setup exits after saving trust. Start central and the worker using their normal commands from their respective installation roots, then log in to Manager again and select `worker-01`. Within a heartbeat/refresh interval it should show **Online**. Select an enabled, undownloaded model; **Download selected** becomes available when no worker file operation is running.

#### Windows: correct the self-signed worker identity

Stop the worker and central in their consoles with **Ctrl+C** first. Run in PowerShell from the installation root:

```powershell
Set-Location "$HOME/TunasGrid"
$tlsBackup = 'data/worker-01/tls/identity-backup-' + (Get-Date -Format 'yyyyMMdd-HHmmss')
Copy-Item data/worker-01/tls/identity $tlsBackup -Recurse
& ./apps/tunasgrid-model-server/runtime/bin/keytool.exe -selfcert `
  -alias identity -keystore data/worker-01/tls/identity/identity.p12 `
  -storepass:file data/worker-01/tls/identity/password `
  -keypass:file data/worker-01/tls/identity/password `
  -sigalg SHA256withRSA -validity 365 `
  -ext SAN=ip:192.168.68.140,dns:localhost,ip:127.0.0.1 `
  -ext EKU=serverAuth -ext BC=ca:false
if ($LASTEXITCODE -ne 0) { throw 'Certificate reissue failed; stop and check the error.' }
& ./apps/tunasgrid-model-server/runtime/bin/keytool.exe -exportcert -rfc `
  -alias identity -keystore data/worker-01/tls/identity/identity.p12 `
  -storepass:file data/worker-01/tls/identity/password `
  -file data/worker-01/tls/identity/certificate.pem
if ($LASTEXITCODE -ne 0) { throw 'Certificate export failed; stop and check the error.' }
Copy-Item data/worker-01/tls/identity/certificate.pem certs/worker-01.pem
& ./apps/tunasgrid-model-server/runtime/bin/keytool.exe -printcert -file certs/worker-01.pem
& ./apps/tunasgrid-server/tunasgrid-server.exe --config config/server.properties `
  --tls-trust-file certs/worker-01.pem --tls-setup true
```

Verify the new names/fingerprint and approve it in central's setup. For separate machines, transfer only the public certificate to central and run its setup command on central, using central's installation root. After setup exits, start central and the worker normally and log in to Manager again. The same **Online** and download checks described above apply.

## Worker registration JSON

When installing a worker, Install Assistant generates `secrets/<workerId>/worker-registration.json`. The installation result includes its path. This private file contains `schemaVersion=1`, `kind=tunasgrid.worker-registration`, worker `id`, HTTPS `url`, `centralUrl`, `centralToken`, `workerToken`, `certificatePem` and `certificateSha256`. It contains both authentication tokens, but no TLS private key or keystore password. Linux permissions are 600 inside a 700 directory; Windows inherits the private token directory's ACL. Transfer it to the central administrator through a protected channel; do not commit it or share it publicly. Installation summaries copy only its path, never its contents.

1. Start central and the worker. The worker must already trust central's certificate, as configured during installation.
2. In Server Manager, sign in as administrator and open **Model servers → Register worker → Import registration JSON**.
3. Select the JSON. All registration fields remain visible and editable: worker ID, HTTPS origin, both tokens, PEM public certificate and expected SHA-256 fingerprint. Tokens remain hidden by default. The central URL recorded in the file is shown for review. Invalid files do not partially replace existing form values.
4. Verify the fingerprint with the worker administrator through a trusted channel. Check **I verified the certificate fingerprint through a trusted channel**, then **Save**. Importing a file alone does not register or trust anything.
5. Central validates the certificate, fingerprint and registration, stores the approved certificate with that worker, and uses it immediately for that worker's HTTPS connection. No central restart or separate TLS setup is needed for this registration. Hostname and certificate validity checks remain enabled. Saved registration survives central restarts.

The dialog also supports manual entry and selecting a PEM certificate. Blank certificate fields use central's existing public-CA/manual trust. When editing, blank tokens and certificate fields preserve their stored values; importing a file for another worker ID is rejected. To rotate a certificate, edit the worker, supply the new certificate/fingerprint and confirm it again. Removing a registration removes its associated certificate approval; other workers are unaffected. Previously imported global trust entries remain under manual TLS management.

Manual deployments can continue using the existing TLS setup commands. Changes to that global trust store still require restarting the connecting component. Worker → central trust remains a separate setup step; importing this JSON changes only central → this worker trust.
