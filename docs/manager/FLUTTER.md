[English](FLUTTER.md) | [Español](FLUTTER.es.md)

# TunasGrid Server Manager — Flutter desktop

The release Server Manager is a native Flutter app for Linux and Windows. It connects to the existing **central `tunasgrid-server`**, which continues to authenticate users, administer the catalog, coordinate workers and enforce permissions. No server API changes are needed. The legacy Swing source remains available for reference; current release workflows package the Flutter app.

## Available features

- Administrator login/logout, local inactivity logout bounded by central's session lifetime, and revocation/expiry handling. Polling does not extend inactivity; real keyboard/pointer activity is reported separately.
- Catalog with selection tracked by model ID, search/sorting, model metadata, per-worker installed/verified/loaded flags, download progress and hardware resource assessment.
- Downloads and verification on the selected worker; load/unload with GPU layers. Capacity blocks loads but permits new downloads. Offline/stale workers disable worker actions.
- Hugging Face read tokens kept in memory for the session; token validation, create-token link, license/access link and mandatory download consent. Gated repositories still require approval on Hugging Face. Model imports pin the repository revision, size and SHA-256, with optional vision projector and embedding mode. Hardware estimates are not invented for imports.
- Register/edit/unregister workers using the existing two-token protocol over HTTPS. Blank tokens when editing preserve their values.
- Active central sessions; create/edit/delete users; password confirmation/show controls; protected `admin` account; per-user API-key creation/revocation. New API secrets are displayed only at creation.
- On-demand central/per-worker logs with severity/time/model/request filters, plus bounded local event logs. Log records never contain passwords, tokens, API secrets or request bodies.
- Public-CA TLS plus explicitly approved private/self-signed PEM certificates. Fingerprint approval never disables hostname or certificate validity checks. The Hugging Face connection uses a separate system-root TLS client.
- Bundled DejaVu Sans fonts and Material controls for consistent Linux/Windows presentation. About → View licenses exposes dependency notices.

## Linux

Development requires Flutter with Linux desktop support, clang, CMake, Ninja, pkg-config and GTK 3 development headers. Tested with Flutter **3.38.1 / Dart 3.10.0** on Ubuntu 24.04. The application uses the SDK's Linux GTK embedder; actual interaction and graphics behavior on NVIDIA/Wayland still need a desktop smoke test.

```bash
cd /home/hcarralero/projects/tunasgrid/tunasgrid-server-manager-flutter
./build.sh -version=0.1.5
./run.sh --config config/manager.properties
```

Change `serverUrl` to your central server. For an existing deployment, use its HTTPS origin and username; keep this app's data directory separate:

```bash
./run.sh --server-url https://192.168.68.140:8080 --username admin \
  --data-dir "$HOME/TunasGrid/data/manager-flutter"
```

`run.sh` starts the release executable and preserves your working directory. For development/hot reload:

```bash
flutter run -d linux --dart-entrypoint-args=--config \
  --dart-entrypoint-args=config/manager.properties
```

The build script runs dependency resolution, analysis and tests before compiling. It creates a complete Flutter bundle and a tar.gz with SHA-256 sidecar in this project's `dist/`. Keep the whole extracted folder. Run its `tunasgrid-server-manager-flutter` launcher. No Java, JetBrains Runtime or Flutter SDK is needed to run the bundle. A compatible Linux desktop with GTK 3/OpenGL and compatible glibc is required; the package does not bundle the OS graphics driver or all system GTK libraries.

## Windows

Build on Windows with Flutter and Visual Studio's **Desktop development with C++** workload. Windows compilation cannot be validated on the Linux development host.

```powershell
Set-Location C:/path/to/tunasgrid/tunasgrid-server-manager-flutter
./build.ps1 -Version 0.1.5
./run.ps1 -Config config/manager.properties
```

The ZIP and SHA-256 sidecar are created in this project's `dist/`. Keep all DLLs, `data/` and the executable together. Launch `tunasgrid_server_manager.exe --config config/manager.properties` from the extracted app folder, or supply an absolute config path. The Flutter SDK and Visual Studio are build dependencies only; deployed Windows systems need the Microsoft Visual C++ runtime required by Flutter's Windows runner.

## First connection and TLS

1. Start central and the registered workers normally.
2. In Flutter Manager, enter central's **HTTPS origin**, username and password.
3. For a private CA/self-signed certificate, choose **TLS certificates**, select the administrator-supplied public PEM certificate and enter its independently verified SHA-256 fingerprint. Public certificates only; combined certificate/private-key files are rejected.
4. Log in with an administrator account. A client account is rejected and the attempted session is revoked.
5. In Catalog, select a worker, then a model. Complete its upstream license/access approval, provide a read token if needed, and download/verify/load on that worker.
6. Use Active clients, Model servers, Users and Logs for administration. Logout clears the HF token and displayed grid state. Background results from old sessions/worker selections are discarded.

The Flutter Manager has its own certificate store; it does not silently import the Swing Manager's Java truststore. Certificates can be imported or removed while logged out. Session/API/HF secrets are never written to preferences or logs. Explicit logout attempts session revocation; after a crash or forced close, central eventually expires the session.

## Configuration and data

Supported CLI options: `--config`, `--server-url`, `--username`, `--data-dir`, `--idle-minutes`, using either `--name value` or `--name=value`. Config is UTF-8 Java-style `.properties`; existing JVM-only options are ignored. Credential properties are rejected; enter credentials in the UI.

Order: CLI → environment → explicitly selected config file → saved connection preferences/default. Environment variables: `TUNASGRID_CONFIG`, `TUNASGRID_SERVER_URL`, `TUNASGRID_USERNAME`, `TUNASGRID_MANAGER_FLUTTER_DATA`, `TUNASGRID_IDLE_MINUTES`. Relative paths resolve against the launch working directory. `~`/environment variables are not expanded within properties files.

Defaults:

- Linux: `~/.tunasgrid/server-manager-flutter`.
- Windows: `%LOCALAPPDATA%/TunasGrid/server-manager-flutter`.

Only server URL/username are saved in `connection.json`. Approved public certificates live in `certificates/`. Local `events.jsonl` logs rotate at 5 MiB, retaining four backups; the viewer keeps 500 recent entries. No models or worker secrets are stored locally. Use separate `--data-dir` values for independent local instances.

## Tests and release status

```bash
flutter analyze
flutter test
```

Tests cover session roles/expiry, stale refreshes and selection, capacity/action availability, license-consent buttons, transport origin/redirect restrictions and real local HTTPS verification with disposable certificate fixtures. Tests never connect to an existing grid or use production credentials. Fixture private keys are intentionally public and are excluded from application assets.

The Linux executable is built locally. Windows compilation/native UI interaction still need validation on Windows. Current release builds use this Flutter Manager.

## GitHub Actions

Run **Actions → Linux packages → Run workflow** or **Actions → Windows packages → Run workflow** in the private source repository. Choose an unpublished version and `package=manager` to build this app, or `all` for the complete platform release. Both workflows also support the Flutter Client and Install Assistant. They pin Flutter 3.38.1, run analysis/tests, and invoke the same `build.sh` / `build.ps1` used locally. Windows desktop jobs use `windows-2022` with Visual Studio 2022. No build starts on a commit, push or tag.

Selected packages and SHA-256 files are retained as workflow artifacts for 14 days and uploaded to draft `vVERSION` in `hcarralero-labs/tunasgrid-releases`, using `TUNASGRID_RELEASES_TOKEN`. Build jobs do not receive the token. Matching documentation is in `tunasgrid-docs-VERSION-linux.zip` or `-windows.zip`. The release remains a draft until published manually; existing published releases cannot be overwritten.
