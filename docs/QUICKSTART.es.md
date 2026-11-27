[English](QUICKSTART.md) | [Español](QUICKSTART.es.md)

<a id="quick-start"></a>

# Inicio rápido

Para una instalación completa con comandos copiables, configuración TLS y comprobaciones de aceptación, sigue [Desplegar y probar TunasGrid](DEPLOYMENT.es.md).

<a id="choose-packages"></a>

## Elegir paquetes

Descarga el central, Server Manager Flutter, Chat Client Flutter y un worker por equipo de inferencia. Elige el sistema y backend correctos: CPU, CPU legacy para procesadores antiguos en Linux o Windows, CUDA para GPU/controlador NVIDIA compatibles, Intel SYCL o Vulkan para hardware compatible. El central y los workers incluyen Java; los modelos se descargan aparte de Hugging Face y tienen requisitos de acceso y licencia propios.

Verifica el SHA-256 adjunto y extrae cada archivo completo. Conserva juntos el runtime y sus bibliotecas. Consulta los nombres de ejecutables en la guía de despliegue. Usa `--config /absolute/path/app.properties` para configurar el central y los workers. Las aplicaciones Flutter aceptan `--server-url` o permiten introducir la URL HTTPS del central en la ventana.

<a id="configure-tls-before-starting-the-grid"></a>

## Configurar TLS antes de iniciar el grid

Para versiones con el asistente TLS:

1. Ejecuta el central con `--tls-setup true`. Introduce sus nombres DNS/IP accesibles y exporta el certificado público mostrado.
2. Ejecuta cada worker con `--tls-setup true` y su propio directorio de datos. Importa el certificado central y confirma su huella con la información del administrador.
3. Repite la configuración del central para importar el certificado público de cada worker y confirmar su huella.
4. Configura el ID, la URL HTTPS del central y dos archivos de tokens distintos por worker. Después de iniciar los servicios, registra el mismo ID, URL HTTPS y tokens desde Server Manager.
5. Importa el certificado público central mediante **TLS certificates** en Manager o **Import TLS certificate** en Chat Client.

Lee la [guía TLS completa](server/TLS-SETUP.es.md) antes de empezar. Mantén las claves privadas y los archivos de contraseñas en sus equipos propietarios. Solo se intercambian certificados públicos.

<a id="startup-order"></a>

## Orden de inicio

1. Inicia el central. En una instalación nueva, usa la credencial inicial del administrador según las instrucciones de inicio; protege `admin-initial-password.txt` en el directorio de datos.
2. Inicia los workers. Reintentan sus notificaciones autenticadas mientras esperan el registro.
3. Abre Server Manager, conecta a la URL HTTPS central, inicia sesión como administrador y registra los workers. Consulta [Registro de workers](server/WORKER-SECURITY.es.md).
4. Selecciona un worker en Catalog, descarga un modelo y cárgalo. Completa los requisitos de acceso/licencia de Hugging Face cuando correspondan.
5. Abre Chat Client, conecta al central, inicia sesión y elige un modelo cargado.

El cliente y Manager conectan al central, no directamente a los workers. El central encamina la inferencia y la administración. Cada worker tiene su repositorio de modelos; catálogo y usuarios se administran centralmente.

Puertos predeterminados: central 8080 y worker 8081. Varios workers en un equipo necesitan puertos, ID, tokens y directorios de datos distintos. Los servicios escuchan solo en loopback de forma predeterminada; configura una dirección accesible y el firewall para conexiones remotas. Nunca uses `0.0.0.0` como URL del cliente.

<a id="upgrade"></a>

## Actualizar

Respalda configuración, credenciales y datos. Detén las aplicaciones antes de sustituir binarios. Conserva el directorio de datos y el repositorio de modelos de cada instancia. Actualiza juntos central, workers, Manager y Client si cambia la autenticación. Los despliegues con una sola clave necesitan migración antes de usar las versiones con dos tokens.
