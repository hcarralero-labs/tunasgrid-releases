[English](README.md) | [Español](README.es.md)

# TunasGrid releases

Run AI models on your own machines, coordinated by a central server.

## Downloads

[**Download Linux and Windows packages**](https://github.com/hcarralero-labs/tunasgrid-releases/releases)

Use Install Assistant to detect hardware and download/install the components you need. Central Server and model workers include Java; Server Manager, Client and Install Assistant use Flutter with their desktop runtimes. Extract complete archives and verify their SHA-256 checksums. Workers support CPU, legacy CPU (Linux and Windows), CUDA, Intel SYCL and Vulkan; GPU variants require compatible vendor drivers. Model weights download separately from Hugging Face and have their own license and access conditions.

The Java Swing Server Manager and Java Chat Client are **deprecated**. Current desktop packages use their Flutter replacements.

## Documentation

All guides are available in **English and Spanish**. Use the language links at the top of each page.

- [**Documentation index**](docs/README.md) · [**Índice en español**](docs/README.es.md)
- [Download and install with the assistant](docs/DOWNLOADS.md)
- [Deploy and test a complete environment](docs/DEPLOYMENT.md)
- [Quick start](docs/QUICKSTART.md)
- [TLS certificates and trust](docs/server/TLS-SETUP.md)
- [Worker registration and two-token authentication](docs/server/WORKER-SECURITY.md)
- [Flutter Server Manager](docs/manager/FLUTTER.md)
- [Flutter Client](docs/client/FLUTTER.md)
- [API keys](docs/server/API-KEYS.md) and [compatible API routes](docs/server/OPENAI-API.md)
- [Troubleshooting](docs/TROUBLESHOOTING.md)

Repository guides track a development snapshot and can describe newer features than a published binary. Use the documentation included with your installed version or the matching `tunasgrid-docs-VERSION-PLATFORM.zip` in release Assets. New documentation bundles and application builds include both languages.

Application source code is private. These guides are public and require no access to the source repository.
