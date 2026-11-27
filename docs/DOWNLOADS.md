[English](DOWNLOADS.md) | [Español](DOWNLOADS.es.md)

# Download and install TunasGrid components

The **TunasGrid Install Assistant** detects your local hardware, suggests a model worker, and downloads the components you select from the public release repository.

## Start the assistant

Open [TunasGrid releases](https://github.com/hcarralero-labs/tunasgrid-releases/releases) and choose a release containing the assistant under **Assets**.

| System | Download | Start after extracting the entire archive |
| --- | --- | --- |
| Linux x64 desktop | `tunasgrid-install-assistant-VERSION-linux-x64.tar.gz` | `./tunasgrid_install_assistant` |
| Windows x64 desktop | `tunasgrid-install-assistant-VERSION-windows-x64.zip` | `tunasgrid_install_assistant.exe` |

The assistant includes its Flutter desktop runtime. It uses a Linux desktop with GTK 3 or Windows with the bundled Microsoft C++ runtime libraries.

## Select and download

1. Review the detected CPU, RAM, GPU and worker recommendation.
2. Choose the public release version. Every component comes from that version.
3. Choose one of the eight profiles below under **Use of this computer**.
4. Adjust the enabled checkboxes as needed. Worker variants can be selected in **Only Worker(s)** or **Complete environment**. Excluded components have a gray background, a lock and a reason, and their checkboxes are disabled. Changing the usage resets the recommended selection for that profile.
5. Choose a destination folder with **Destination folder**, then press **Download selected**.
6. Wait for **Downloaded and verified** for each selected component. The assistant verifies SHA-256 before committing the downloaded file. **Cancel** stops the current download and remaining queue. Downloaded files with a matching hash are reused on retry.
7. Continue in the **Installation** tab to install selected components, then follow the [deployment guide](DEPLOYMENT.md) for grid administration.

The UI starts in English. The **Language** selector switches between English, Español and Français, including recommendations, error messages and download progress. Changing the language preserves the current selection. A component marked **Not published** has no matching package in that release for this operating system. Press **Refresh** after new assets have been published. A component needs a published SHA-256 digest or checksum file to become downloadable.

## Profiles

| Use of this computer | Enabled components when published |
| --- | --- |
| Only Central Server | Central server |
| Only Worker(s) | Worker variants |
| Only Server Manager | Server Manager |
| Only Client | Client |
| Server Manager & Client | Server Manager and client |
| Central Server & Server Manager | Central server and Server Manager |
| Central Server, Server Manager & Client | Central server, Server Manager and client |
| Complete environment | Central server, Server Manager, client and worker variants |

The worker profiles preselect the hardware recommendation and allow additional worker variants to be checked manually.

## Hardware recommendations

Worker packages currently target Linux and Windows x64. Linux packages require glibc 2.39 or later. CPU instruction checks identify machines that need the matching Linux or Windows legacy variant. The CUDA candidate requires a compatible NVIDIA GPU and driver. Intel Arc/Iris Xe/Data Center GPU families may use SYCL. Vulkan is suggested for other GPUs with a reminder to confirm driver support if device capabilities could not be queried.

Recommendations identify an appropriate worker variant. Models must also fit the machine's memory and be supported by the backend. Install the GPU manufacturer's compatible driver; the worker packages include their redistributable runtimes. Configure workers and models through Server Manager after downloading and deploying the grid.


## Install components

The **Installation** tab prepares Central Server, workers (CPU/legacy/CUDA/SYCL/Vulkan), Flutter Server Manager and Flutter Client on the current Linux or Windows computer. Select the component, install it, then use **Install another component** to repeat the flow. Windows offers its own `-cpu-legacy.zip` worker; Linux uses `-cpu-legacy.tar.gz`. Legacy does not relax operating-system requirements. It retains the Downloads selections when switching tabs.

### Central Server

1. Download Central Server in **Downloads**. Its verified package path and SHA-256 are carried into the installation form. Alternatively choose a local server archive with its `.sha256` file beside it, or paste the release hash.
2. Choose an absolute installation folder, defaulting to your home directory’s `TunasGrid` folder. The assistant creates `apps/tunasgrid-server`, `config/server.properties`, `data/server`, and `certs/central.pem`. Existing Central Server files are preserved; this first version does not upgrade existing installations.
3. Set the listen address, HTTPS port and session timeout. The default `127.0.0.1` accepts local connections. For IPv4 LAN access, use `0.0.0.0` and allow the chosen port in the operating system firewall.
4. Enter comma-separated certificate DNS names/IPs, with the main connection address first. Include the actual LAN address or hostname for remote access; wildcard bind addresses are not certificate identities.
5. Press **Install Central Server**. The assistant verifies SHA-256 again, extracts the complete bundled Java/application into staging, writes configuration and runs the package’s HTTPS setup. The private identity remains in `data/server/tls/identity`. Only the public certificate is copied to `certs/central.pem`.
6. Copy and run the displayed start command. Linux uses `start-central.sh`; Windows provides `start-central.cmd` and `start-central.ps1`. The server runs in that terminal; stop it with **Ctrl+C** and restart with the same command.
7. First normal startup creates `data/server/admin-initial-password.txt`. Sign into Server Manager as `admin`, change that password, and approve the public certificate using the fingerprint shown by the installer. Share only the public certificate and fingerprint through a trusted administrator channel.

The assistant does not register a system service, modify firewall rules, or start the server automatically. Continue with the [deployment guide](DEPLOYMENT.md) to set up Manager, workers and Client, including mutual certificate trust and worker registration.


### Worker installation

Select a worker variant and supply a unique instance ID, central HTTPS URL, bind address, port and certificate hostnames. Configure default GPU layers, context and model capacity. Each instance uses `apps/workers/ID`, `config/workers/ID.properties` and `data/workers/ID/models`, so several workers can share a host without sharing their repositories.

Two distinct random 256-bit tokens are written into the owner-restricted directory `secrets/ID/` as `central.token` and `worker.token`. Properties refer to those files; the installer never writes token values in configuration or launch arguments. The public worker certificate is exported to `certs/workers/ID.pem`.

For private/self-signed central certificates, select the central public PEM and supply its administrator-provided SHA-256 fingerprint. The installer validates and approves it. Stop central to import the worker’s public certificate using its TLS setup, then restart central. In Server Manager, register the worker ID, HTTPS URL and both generated tokens. Only authenticated heartbeats and central checks make the worker available. Registration is never automatic.

### Manager and Client installation

Choose the component, enter central’s HTTPS URL and optionally approve its public PEM using the expected fingerprint. Manager also accepts an initial username and idle timeout. Login credentials and API keys are not stored by the installer. Each app gets a separate data directory and certificate store.

Use `start-manager` or `start-client` (`.sh` on Linux, `.cmd`/`.ps1` on Windows). Manager settings are in `config/manager.properties`; Client uses `--server-url` and `--data-dir` in its generated launcher. Close the app window to exit. Linux needs GTK 3; Client playback also needs libmpv.

The generated server launchers forward extra arguments, including TLS setup flags. Installation remains non-destructive: existing component targets or repeated worker IDs are rejected. The installer does not start services, install system dependencies or alter firewall rules. Manual deployment examples may use other folder names; when using the assistant, follow its generated configuration and start commands.
