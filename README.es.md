[English](README.md) | [Español](README.es.md)

# Releases de TunasGrid

Ejecuta modelos de IA en tus equipos, coordinados por un servidor central.

<a id="downloads"></a>

## Descargas

[**Descargar paquetes Linux y Windows**](https://github.com/hcarralero-labs/tunasgrid-releases/releases)

Usa el asistente para detectar hardware y descargar/instalar componentes. El central y los workers incluyen Java; Manager, Client y el asistente usan Flutter con sus runtimes. Extrae todo y verifica SHA-256. Los workers admiten CPU, CPU legacy (Linux y Windows), CUDA, Intel SYCL y Vulkan; las variantes GPU necesitan controladores compatibles. Los pesos se descargan aparte de Hugging Face con sus condiciones de licencia/acceso.

Server Manager Swing Java y Chat Client Java están **obsoletos**. Las releases de escritorio actuales usan sus sustitutos Flutter.

<a id="documentation"></a>

## Documentación

Todas las guías están en **inglés y español**. Usa los enlaces de idioma al inicio de cada página.

- [**Índice de documentación**](docs/README.es.md) · [**English index**](docs/README.md)
- [Descargar e instalar con el asistente](docs/DOWNLOADS.es.md)
- [Desplegar y probar un entorno completo](docs/DEPLOYMENT.es.md)
- [Inicio rápido](docs/QUICKSTART.es.md)
- [Certificados y confianza TLS](docs/server/TLS-SETUP.es.md)
- [Registro con dos tokens](docs/server/WORKER-SECURITY.es.md)
- [Server Manager Flutter](docs/manager/FLUTTER.es.md)
- [Client Flutter](docs/client/FLUTTER.es.md)
- [Claves API](docs/server/API-KEYS.es.md) y [rutas compatibles](docs/server/OPENAI-API.es.md)
- [Solución de problemas](docs/TROUBLESHOOTING.es.md)

Las guías del repositorio reflejan una instantánea de desarrollo y pueden describir funciones posteriores a un binario publicado. Usa la documentación incluida en tu versión o `tunasgrid-docs-VERSION-PLATFORM.zip` correspondiente en Assets. Los nuevos paquetes de aplicaciones y documentación incluyen ambos idiomas.

El código es privado. Estas guías son públicas y no requieren acceso al repositorio de fuentes.
