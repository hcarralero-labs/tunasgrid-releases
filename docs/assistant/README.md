[English](README.md) | [Español](README.es.md)

# TunasGrid Install Assistant

A desktop app for Linux and Windows x64 that detects local hardware, recommends a worker, and downloads and installs selected components from public [tunasgrid-releases](https://github.com/hcarralero-labs/tunasgrid-releases/releases).

## Usage

1. Download and extract `tunasgrid-install-assistant-VERSION-linux-x64.tar.gz` or `tunasgrid-install-assistant-VERSION-windows-x64.zip` from a public release's Assets.
2. Run `./tunasgrid_install_assistant` on Linux or open `tunasgrid_install_assistant.exe` on Windows.
3. Review the detected CPU, architecture, RAM, GPU and worker recommendation.
4. Choose a release and one of the eight computer usages below. Adjust enabled checkboxes for that usage, including multiple workers.
5. Choose the folder and press **Download selected**. Each file's SHA-256 is verified before it receives its final name. Downloads can be canceled and failures retried.
6. Open **Installation**, choose a component and configure its installation. Then follow the [deployment guide](https://github.com/hcarralero-labs/tunasgrid-releases/blob/main/docs/DEPLOYMENT.md).

Packages match the selected release and detected operating system. Empty releases show **Not published**; **Refresh** queries GitHub again. The app checks the latest twenty public releases and prioritizes stable versions. The public repository supplies every required file and hash.

An existing file with the correct hash is reused. Invalid or canceled downloads remove temporary files and preserve the previous file. Each download uses an independent temporary directory so multiple instances do not share partial files. The app saves the selected archives; grid settings and models are administered later through Server Manager. **Installation** supports Central Server, every worker variant, Server Manager and Client, and can be repeated for multiple components or workers.

## Language and component availability

The interface starts in English regardless of system language. **Language** can switch to **Español** or **Français** during use. Controls, recommendations, notices, errors and download states are translated; switching preserves selections and progress.

| Use of this computer | Enabled components when published |
| --- | --- |
| Only Central Server | Central server |
| Only Worker(s) | Worker variants |
| Only Server Manager | Server Manager |
| Only Client | Client |
| Server Manager & Client | Server Manager and Client |
| Central Server & Server Manager | Central server and Server Manager |
| Central Server, Server Manager & Client | Central server, Server Manager and Client |
| Complete environment | Central server, Server Manager, Client and worker variants |

Changing usage resets the recommended selection for that profile. Excluded options are gray, show a lock and explanation, and have disabled checkboxes. Unpublished assets or assets without SHA-256 are also disabled.

Translations are in `lib/l10n/app_en.arb`, `app_es.arb` and `app_fr.arb`. Flutter generates localization code during builds. Run `flutter gen-l10n` after editing an ARB if needed.

## Hardware recommendations

- Current packages are x64. Linux requires glibc 2.39 or later.
- Detection checks SSE4.2, AVX, AVX2, BMI2, FMA and F16C. Linux and Windows select their legacy CPU worker when any instruction is missing.
- CUDA 13 requires an NVIDIA GPU with compute capability 7.5+ and an R580+ driver, queried through `nvidia-smi`.
- Intel Arc, Iris Xe and Data Center Max/Flex are SYCL candidates and need Intel's compute driver.
- Other GPUs are offered Vulkan. If `vulkaninfo --summary` is available, detection checks for device version 1.2+. Insufficient information prompts users to confirm driver support.
- CPU workers suit compatible processors without a detected GPU. Displayed RAM helps with later model selection; a worker recommendation does not guarantee that a particular model fits.

Linux detection reads `/proc` and `/sys`, and queries `uname`, `getconf`, `lspci`, `nvidia-smi` and `vulkaninfo` when available. Windows queries CPUID/AVX state and RAM through the native runner, and GPUs through CIM and `nvidia-smi`. Queries have time/output limits, need no administrator privileges and keep hardware information local.

GPU runtimes are already bundled with worker packages. The target needs a compatible vendor driver. Detection recommends candidates; validate inference on the actual hardware.

Compatibility references: [CUDA 13](https://docs.nvidia.com/cuda/archive/13.0.0/cuda-toolkit-release-notes/index.html), [llama.cpp SYCL backend](https://github.com/ggml-org/llama.cpp/blob/master/docs/backend/SYCL.md).

## Build and run locally

Requires Flutter 3.47.2/Dart 3.13.2 and the platform's desktop tooling. Linux needs clang, CMake, Ninja, pkg-config and GTK 3 development files. Windows needs Visual Studio C++/Windows SDK, PowerShell 7 and Python 3.12+ for ZIP creation. The Windows script bundles Visual C++ redistributables with the app.

From this directory:

```bash
flutter pub get
flutter analyze
flutter test
flutter run -d linux
# Paquete Linux y checksum en dist/
bash build.sh -version=0.1.6
```

```powershell
flutter pub get
flutter analyze
flutter test
flutter run -d windows
# Paquete Windows y checksum en dist/
./build.ps1 -Version 0.1.6
```

From the repository root:

```bash
bash packaging/build-linux.sh -version=0.1.6 -package=assistant
```

```powershell
./packaging/build-windows.ps1 -version=0.1.6 -package=assistant
```

**Linux packages** and **Windows packages** include the app and its tests and remain manual-only. Both workflows accept `assistant` to build only this component. Complete releases contain nine packages for either Linux or Windows, plus hashes and documentation.

## Central Server installation

**Installation** prepares a new local central server installation. Downloads and selections persist across tabs.

1. Download **Central Server** on **Downloads**. Verification fills its path and SHA-256 in the installation form. You can also select an existing `.tar.gz` (Linux) or `.zip` (Windows); keep the matching `.sha256` beside it or paste the release's published hash.
2. Choose an absolute folder, defaulting to `~/TunasGrid` or `%USERPROFILE%\TunasGrid`. The assistant creates `apps/tunasgrid-server`, `config/server.properties`, `data/server` and `certs/central.pem`. Other components can share the root; an existing Central Server installation is not replaced.
3. Review the bind address, port and session inactivity timeout. `127.0.0.1` permits local connections; `0.0.0.0` listens on IPv4 network interfaces. Configure the system firewall for remote access.
4. Enter comma-separated certificate DNS names/IPs. The first address determines the displayed HTTPS URL. Include the real client connection address; `0.0.0.0` is a bind address and must not enter the certificate.
5. Press **Install Central Server**. SHA-256 is checked again, the app and Java are extracted to staging, and bundled TLS setup runs. The private identity remains in `data/server/tls/identity`; only the public certificate is copied to `certs/central.pem`.
6. On Linux, run `bash /ruta/TunasGrid/start-central.sh` in a terminal. On Windows, open `start-central.cmd` or run `& 'C:\ruta\TunasGrid\start-central.ps1'` in PowerShell. The installation result shows the exact copyable command.
7. First normal startup creates `data/server/admin-initial-password.txt`. Sign in to Server Manager as `admin` with that password and change it. Share only the public certificate and fingerprint over a trusted channel. Stop the server with **Ctrl+C** in its terminal.

The active file is the one selected by `--config` (or `TUNASGRID_CONFIG`); no other properties file is merged automatically. In an assistant installation, `start-central.sh`, `start-central.cmd` and `start-central.ps1` select `<installation-root>/config/server.properties`. Edit that file and restart central. Command-line options and environment variables still override its values.

Central packages keep a template in `examples/server.properties`. Its loopback address and default data directory are examples, so they can differ from the values chosen during installation. The live catalog defaults to `<dataDir>/models-catalog.json` (normally `<installation-root>/data/server/models-catalog.json` with the assistant). On first normal startup, central seeds a missing catalog from its JAR; subsequent starts retain the existing catalog. Manage it through Server Manager. The package does not need a separate catalog next to the template. A custom `catalog` setting changes the live path. Older packages may still contain `apps/tunasgrid-server/config/server.properties` and `apps/tunasgrid-server/config/models-catalog.json`; the generated launcher does not select them.

The assistant prepares new installations for the current user; it does not register system services, alter firewalls or start apps automatically. Existing installations are not upgraded or replaced. Worker registration and central→worker trust remain explicit administrative actions. Failed installations remove new destinations and preserve other components' existing files.

To test a real isolated Linux installation (generate certificates, start a server on a free port, verify login/HTTPS and remove it afterward):

```bash
TUNASGRID_INSTALL_SMOKE_ARCHIVE=/ruta/tunasgrid-server-VERSION-linux-x64.tar.gz \
  flutter test test/installer_smoke_test.dart
```

## Install Worker, Server Manager and Client

Choose **Component to install** under **Installation**. Verified downloads fill that component's package and SHA-256. A local package can also be selected; its filename identifies the component. All components can share an installation root. On completion, **Copy all** copies that installation's complete details and instructions. **Save summary…** saves the same summary as UTF-8 text at a chosen location. It includes certificate, credential and token paths without reading or exporting their private contents. Both actions stay visible beside **Install another component**, which returns to the form.

| Component | Configuration and data | Startup |
| --- | --- | --- |
| Central | `config/server.properties`, `data/server` | `start-central.sh`, `.cmd`, `.ps1` |
| Worker, ID `worker-01` | `config/workers/worker-01.properties`, `data/workers/worker-01/models` | `start-worker-01.sh`, `.cmd`, `.ps1` |
| Manager | `config/manager.properties`, `data/manager` | `start-manager.sh`, `.cmd`, `.ps1` |
| Client | URL and directory in the launcher; data in `data/client` | `start-client.sh`, `.cmd`, `.ps1` |

Linux generates `.sh`; Windows generates `.cmd` and `.ps1`. Launchers forward extra arguments. Results show the exact copyable command. Packages are extracted completely, including runtimes and libraries. Linux requires GTK 3; Client needs libmpv for media playback.

### Workers

Worker packages keep their template in `examples/worker.properties`. It is not loaded automatically. In an assistant installation, `start-worker-01.sh`, `start-worker-01.cmd` and `start-worker-01.ps1` select `<installation-root>/config/workers/worker-01.properties`. Edit that instance file and restart the worker. Manual deployments can use another path selected with `--config`; command-line options override environment variables, which override that file. The example's ID, port and addresses can differ from your instance settings.

Without a data directory override, a worker uses `~/.tunasgrid/model-server`. The assistant explicitly uses `<installation-root>/data/workers/<workerId>`; downloaded models default to `<dataDir>/models`, and the local catalog cache defaults to `<dataDir>/models-catalog.json`. The central server administers the catalog and synchronizes the worker's cache. Each worker instance needs its own data/model directories, configuration, ID and two tokens. Workers sharing a machine also need separate listening ports. Older installations may retain `apps/workers/<workerId>/config/worker.properties`; the generated launcher does not select that example.

1. Select CPU, legacy CPU (Linux or Windows), CUDA, SYCL or Vulkan to match the downloaded package. Set a unique ID, central HTTPS URL, bind address, port, certificate DNS/IPs, GPU layers, context and model limit. GPU layers default to 0; Manager controls model loading.
2. For a self-signed/private-CA central, choose its public PEM and enter the administrator-provided SHA-256 fingerprint. The fingerprint is checked before trust is approved. Installing central earlier in this session pre-fills these fields with its generated certificate. Leaving both blank preserves public-CA trust; private certificates must be approved before connecting.
3. Install the worker. Each ID gets `apps/workers/ID`, data/repository in `data/workers/ID`, and two 256-bit tokens in `secrets/ID/central.token` and `secrets/ID/worker.token`. The directory is private and files have owner permissions (Windows ACLs or Linux 700/600 modes). Tokens are not written to properties or launchers.
4. Deliver `secrets/ID/worker-registration.json` to the central administrator through a protected channel. This file includes both private tokens and the worker's public certificate; never publish it. Confirm its certificate fingerprint separately. Do not transfer the TLS private identity or password.
5. Start central and worker normally. In Server Manager, choose **Model servers → Register worker → Import registration JSON**, review the fields, verify the fingerprint, confirm approval and save. Central applies the worker certificate without restarting. The assistant does not store central passwords or register workers automatically.

6. For another worker on the same host, use a different ID and port. Applications, tokens and repositories stay separate. Select the corresponding worker in Server Manager's Catalog for model operations.

### Server Manager and Client

1. Select the component and central HTTPS URL. Manager also accepts an initial username and inactivity timeout. Passwords and API keys are neither requested nor stored.
2. Optionally import central's public certificate after verifying its SHA-256 fingerprint. It enters that app's certificate store; TLS hostname and validity checks remain enabled.
3. Install and use the displayed launcher. Sign in normally and close the window to exit. Manager administers users, workers and models; Client uses loaded models and saves conversations in its own directory.
4. To change the connection later, edit `config/manager.properties` or Client's launcher `--server-url` / `--data-dir` options.

The optional real-install test also accepts `TUNASGRID_INSTALL_SMOKE_WORKER`, `TUNASGRID_INSTALL_SMOKE_MANAGER` and `TUNASGRID_INSTALL_SMOKE_CLIENT` pointing to Linux packages. It installs everything in a temporary root, approves central's certificate and checks files without opening desktop apps.

## Worker registration JSON

When installing a worker, Install Assistant generates `secrets/<workerId>/worker-registration.json`. The installation result includes its path. This private file contains `schemaVersion=1`, `kind=tunasgrid.worker-registration`, worker `id`, HTTPS `url`, `centralUrl`, `centralToken`, `workerToken`, `certificatePem` and `certificateSha256`. It contains both authentication tokens, but no TLS private key or keystore password. Linux permissions are 600 inside a 700 directory; Windows inherits the private token directory's ACL. Transfer it to the central administrator through a protected channel; do not commit it or share it publicly. Installation summaries copy only its path, never its contents.

1. Start central and the worker. The worker must already trust central's certificate, as configured during installation.
2. In Server Manager, sign in as administrator and open **Model servers → Register worker → Import registration JSON**.
3. Select the JSON. All registration fields remain visible and editable: worker ID, HTTPS origin, both tokens, PEM public certificate and expected SHA-256 fingerprint. Tokens remain hidden by default. The central URL recorded in the file is shown for review. Invalid files do not partially replace existing form values.
4. Verify the fingerprint with the worker administrator through a trusted channel. Check **I verified the certificate fingerprint through a trusted channel**, then **Save**. Importing a file alone does not register or trust anything.
5. Central validates the certificate, fingerprint and registration, stores the approved certificate with that worker, and uses it immediately for that worker's HTTPS connection. No central restart or separate TLS setup is needed for this registration. Hostname and certificate validity checks remain enabled. Saved registration survives central restarts.

The dialog also supports manual entry and selecting a PEM certificate. Blank certificate fields use central's existing public-CA/manual trust. When editing, blank tokens and certificate fields preserve their stored values; importing a file for another worker ID is rejected. To rotate a certificate, edit the worker, supply the new certificate/fingerprint and confirm it again. Removing a registration removes its associated certificate approval; other workers are unaffected. Previously imported global trust entries remain under manual TLS management.

Manual deployments can continue using the existing TLS setup commands. Changes to that global trust store still require restarting the connecting component. Worker → central trust remains a separate setup step; importing this JSON changes only central → this worker trust.
