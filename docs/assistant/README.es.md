[English](README.md) | [Español](README.es.md)

# TunasGrid Install Assistant

App Flutter para Linux y Windows x64 que detecta el hardware local, recomienda un worker, descarga e instala los componentes elegidos desde las versiones públicas de [tunasgrid-releases](https://github.com/hcarralero-labs/tunasgrid-releases/releases).

<a id="usage"></a>

## Uso

1. Descarga y extrae el paquete `tunasgrid-install-assistant-VERSION-linux-x64.tar.gz` o `tunasgrid-install-assistant-VERSION-windows-x64.zip` desde Assets de una versión pública.
2. En Linux ejecuta `./tunasgrid_install_assistant`. En Windows abre `tunasgrid_install_assistant.exe`.
3. Revisa CPU, arquitectura, RAM y GPU detectadas y la recomendación del worker.
4. Elige una versión y uno de los ocho usos de este equipo que aparecen en la tabla siguiente. Puedes cambiar las casillas habilitadas para ese uso, incluyendo elegir varios workers.
5. Elige la carpeta y pulsa **Download selected**. Cada archivo se verifica con SHA-256 antes de guardarse con su nombre definitivo. Puedes cancelar y repetir una descarga fallida.
6. Entra en **Installation**, selecciona el componente y configura su instalación. Después continúa con la [guía de despliegue](https://github.com/hcarralero-labs/tunasgrid-releases/blob/main/docs/DEPLOYMENT.es.md).

Los paquetes disponibles pertenecen a la versión elegida y al sistema operativo detectado. Las versiones vacías muestran **Not published**; Refresh vuelve a consultar GitHub. La app consulta las últimas veinte versiones públicas y prioriza las estables. El repositorio público proporciona todos los archivos y hashes necesarios.

Un archivo existente con el hash correcto se reutiliza. Una descarga inválida o cancelada elimina sus temporales y conserva el archivo anterior. Cada descarga usa un directorio temporal independiente para permitir varias instancias sin compartir archivos parciales. La app guarda los archivos comprimidos elegidos. La configuración del grid y los modelos se administran después desde Server Manager. La pestaña **Installation** instala Central Server, todas las variantes de Worker, Server Manager y Client; permite repetir el flujo para varios componentes o workers.

<a id="language-and-component-availability"></a>

## Idioma y disponibilidad de componentes

La interfaz inicia en inglés, independientemente del idioma del sistema. El selector **Language** permite cambiar a **Español** o **Français** durante el uso de la app. Se traducen controles, recomendaciones, avisos, errores y estados de descarga; cambiar de idioma conserva la selección y el progreso.

| Uso de este equipo | Componentes habilitados cuando están publicados |
| --- | --- |
| Only Central Server | Servidor central |
| Only Worker(s) | Variantes del worker |
| Only Server Manager | Server Manager |
| Only Client | Cliente |
| Server Manager & Client | Server Manager y cliente |
| Central Server & Server Manager | Servidor central y Server Manager |
| Central Server, Server Manager & Client | Servidor central, Server Manager y cliente |
| Complete environment | Servidor central, Server Manager, cliente y variantes del worker |

Al cambiar de uso se restablece la selección recomendada para ese perfil. Las opciones excluidas aparecen en gris, con un candado y el motivo; sus casillas están deshabilitadas. Los archivos sin publicar o sin SHA-256 también se muestran deshabilitados.

Las traducciones están en `lib/l10n/app_en.arb`, `app_es.arb` y `app_fr.arb`. Flutter genera el código de localización durante la compilación. Después de editar un ARB se puede ejecutar `flutter gen-l10n`.

<a id="hardware-recommendations"></a>

## Recomendaciones de hardware

- Los paquetes actuales son x64. Los de Linux requieren glibc 2.39 o posterior.
- Se comprueban SSE4.2, AVX, AVX2, BMI2, FMA y F16C. Linux y Windows seleccionan su worker CPU legacy si falta alguna instrucción.
- CUDA 13 requiere GPU NVIDIA con capacidad de cómputo 7.5 o posterior y controlador R580 o posterior. Se consultan con `nvidia-smi`.
- Intel Arc, Iris Xe y Data Center Max/Flex son candidatos a SYCL; necesitan el controlador de cómputo Intel.
- Para otras GPU se propone Vulkan. Si `vulkaninfo --summary` está disponible, se verifica una versión de dispositivo 1.2+. Con información insuficiente se pide confirmar el soporte del controlador.
- El worker CPU es la opción para procesadores compatibles sin una GPU detectada. La RAM se muestra para ayudar a elegir los modelos después; la recomendación del worker no garantiza la capacidad de cargar un modelo concreto.

La detección en Linux lee `/proc`, `/sys` y usa consultas de `uname`, `getconf`, `lspci`, `nvidia-smi` y `vulkaninfo` cuando están disponibles. En Windows consulta CPUID/estado AVX y RAM mediante el runner nativo y las GPU mediante CIM y `nvidia-smi`. Las consultas tienen tiempo y tamaño de salida limitados, funcionan sin privilegios administrativos y la información de hardware se mantiene local.

Los runtimes de GPU ya forman parte de los paquetes del worker. El equipo necesita el controlador compatible del fabricante. La detección recomienda candidatos; valida la inferencia en el hardware concreto.

Referencias de compatibilidad: [CUDA 13](https://docs.nvidia.com/cuda/archive/13.0.0/cuda-toolkit-release-notes/index.html), [backend SYCL de llama.cpp](https://github.com/ggml-org/llama.cpp/blob/master/docs/backend/SYCL.md).

<a id="build-and-run-locally"></a>

## Compilar y ejecutar localmente

Requiere Flutter 3.47.2/Dart 3.13.2 y las herramientas de escritorio de la plataforma. Linux necesita clang, CMake, Ninja, pkg-config y GTK 3 de desarrollo. Windows necesita Visual Studio C++/Windows SDK, PowerShell 7 y Python 3.12+ para crear el ZIP. El script de Windows incluye los redistribuibles de Visual C++ junto con la app.

Desde este directorio:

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

Desde la raíz del repositorio:

```bash
bash packaging/build-linux.sh -version=0.1.6 -package=assistant
```

```powershell
./packaging/build-windows.ps1 -version=0.1.6 -package=assistant
```

Los workflows **Linux packages** y **Windows packages** incluyen la app y sus pruebas. Continúan siendo manuales. Ambos workflows permiten elegir `assistant` para construir solamente este componente. Las publicaciones normales incluyen nueve paquetes por plataforma, Linux o Windows, más sus hashes y documentación.

<a id="central-server-installation"></a>

## Instalación del Central Server

La pestaña **Installation / Instalación** permite preparar una instalación local nueva del servidor central. Las descargas y sus selecciones se conservan al cambiar de pestaña.

1. Descarga el paquete del **Central Server** desde la pestaña **Downloads**. Al verificarse, su ruta y SHA-256 pasan al formulario de instalación. También puedes elegir un archivo `.tar.gz` (Linux) o `.zip` (Windows) ya descargado: conserva junto a él su archivo `.sha256` o pega el hash publicado en la versión.
2. Elige una carpeta absoluta, por defecto `~/TunasGrid` o `%USERPROFILE%\TunasGrid`. El asistente crea `apps/tunasgrid-server`, `config/server.properties`, `data/server` y `certs/central.pem`. Puede compartir la raíz con otros componentes; no reemplaza una instalación existente del Central Server.
3. Revisa la dirección de escucha, puerto e inactividad de sesión. `127.0.0.1` acepta conexiones locales; `0.0.0.0` permite conexiones por las interfaces de red IPv4. Para acceso remoto, configura también el firewall del sistema.
4. Indica los nombres DNS/IP del certificado, separados por comas. La primera dirección se usa para mostrar la URL HTTPS. Incluye la dirección real que usarán los clientes; `0.0.0.0` es solo una dirección de escucha y no pertenece al certificado.
5. Pulsa **Install Central Server**. Se vuelve a verificar SHA-256, se extraen aplicación y Java en un área temporal y se ejecuta el setup TLS incluido. La identidad privada queda en `data/server/tls/identity`; únicamente el certificado público se copia a `certs/central.pem`.
6. En Linux, ejecuta `bash /ruta/TunasGrid/start-central.sh` en una terminal. En Windows, abre `start-central.cmd` o ejecuta `& 'C:\ruta\TunasGrid\start-central.ps1'` desde PowerShell. El resultado de instalación muestra el comando exacto para copiar.
7. En el primer arranque normal se crea `data/server/admin-initial-password.txt`. Inicia sesión como `admin` con esa contraseña en Server Manager y cámbiala. Comparte únicamente el certificado público y su huella mediante un canal de confianza. Detén el servidor con **Ctrl+C** en su terminal.

El archivo activo es el seleccionado mediante `--config` (o `TUNASGRID_CONFIG`); no se combina automáticamente con otro archivo de propiedades. En una instalación del asistente, `start-central.sh`, `start-central.cmd` y `start-central.ps1` seleccionan `<installation-root>/config/server.properties`. Edita ese archivo y reinicia el central. Las opciones de línea de comandos y las variables de entorno siguen teniendo prioridad sobre sus valores.

Los paquetes del central guardan una plantilla en `examples/server.properties`. Su dirección de bucle local y directorio de datos predeterminado son ejemplos y pueden diferir de los valores elegidos durante la instalación. El catálogo activo usa por defecto `<dataDir>/models-catalog.json` (normalmente `<installation-root>/data/server/models-catalog.json` con el asistente). En el primer arranque normal, el central crea el catálogo que falte desde su JAR; los arranques posteriores conservan el existente. Adminístralo mediante Server Manager. El paquete no necesita otro catálogo junto a la plantilla. Una propiedad `catalog` personalizada cambia la ruta activa. Los paquetes anteriores pueden conservar `apps/tunasgrid-server/config/server.properties` y `apps/tunasgrid-server/config/models-catalog.json`; el archivo de arranque generado no los selecciona.

El asistente prepara instalaciones nuevas para el usuario actual; no registra servicios del sistema, no modifica el firewall ni inicia las apps automáticamente. Las instalaciones existentes no se actualizan ni se reemplazan. El registro de workers y la confianza central → worker siguen siendo acciones administrativas explícitas. Si la instalación falla, los destinos nuevos se retiran y se conservan los archivos previos de otros componentes.

Para probar una instalación real de Linux de forma aislada (genera certificados, inicia un servidor en un puerto libre, verifica login/HTTPS y lo elimina al terminar):

```bash
TUNASGRID_INSTALL_SMOKE_ARCHIVE=/ruta/tunasgrid-server-VERSION-linux-x64.tar.gz \
  flutter test test/installer_smoke_test.dart
```


<a id="install-worker-server-manager-and-client"></a>

## Instalar Worker, Server Manager y Client

En **Installation** elige **Component to install**. El paquete y su SHA-256 se completan desde las descargas verificadas de ese componente. También puedes elegir un paquete local; el formulario identifica el componente por su nombre. Todos los componentes se pueden instalar bajo la misma raíz. Al terminar, **Copy all / Copiar todo** copia todos los datos e instrucciones de esa instalación al portapapeles. **Save summary… / Guardar resumen…** permite elegir dónde guardar el mismo resumen como archivo de texto UTF-8. Incluye las rutas de certificados, credenciales y tokens, sin leer ni exportar su contenido privado. Ambas acciones permanecen visibles junto a **Install another component**, que vuelve al formulario.

| Componente | Configuración y datos | Arranque |
| --- | --- | --- |
| Central | `config/server.properties`, `data/server` | `start-central.sh`, `.cmd`, `.ps1` |
| Worker, ID `worker-01` | `config/workers/worker-01.properties`, `data/workers/worker-01/models` | `start-worker-01.sh`, `.cmd`, `.ps1` |
| Manager | `config/manager.properties`, `data/manager` | `start-manager.sh`, `.cmd`, `.ps1` |
| Client | URL y directorio en el archivo de arranque; datos en `data/client` | `start-client.sh`, `.cmd`, `.ps1` |

Linux genera `.sh`; Windows genera `.cmd` y `.ps1`. Los archivos de arranque aceptan argumentos adicionales. El resultado muestra el comando exacto para copiar. Los paquetes se extraen completos, incluyendo runtimes y bibliotecas. En Linux se requiere GTK 3 y Client necesita libmpv para reproducción multimedia.

### Workers

Los paquetes del worker guardan su plantilla en `examples/worker.properties`. No se carga automáticamente. En una instalación del asistente, `start-worker-01.sh`, `start-worker-01.cmd` y `start-worker-01.ps1` seleccionan `<installation-root>/config/workers/worker-01.properties`. Edita ese archivo de instancia y reinicia el worker. Los despliegues manuales pueden elegir otra ruta con `--config`; las opciones de línea de comandos tienen prioridad sobre el entorno, y este sobre el archivo. El ID, puerto y direcciones del ejemplo pueden diferir de los valores de tu instancia.

Sin una ruta de datos personalizada, el worker utiliza `~/.tunasgrid/model-server`. El asistente define explícitamente `<installation-root>/data/workers/<workerId>`; los modelos descargados usan por defecto `<dataDir>/models` y la caché local del catálogo usa `<dataDir>/models-catalog.json`. El central administra el catálogo y sincroniza la caché del worker. Cada instancia necesita directorios de datos/modelos, configuración, ID y dos tokens propios. Los workers que comparten equipo también necesitan puertos de escucha distintos. Las instalaciones anteriores pueden conservar `apps/workers/<workerId>/config/worker.properties`; el archivo de arranque generado no selecciona ese ejemplo.

1. Selecciona CPU, CPU legacy (Linux o Windows), CUDA, SYCL o Vulkan según el paquete descargado. Define un ID único, URL HTTPS del central, dirección de escucha, puerto, nombres/IP del certificado, capas GPU, contexto y máximo de modelos. Las capas GPU parten de 0; la carga de modelos sigue controlada desde Manager.
2. Para un central autofirmado o con CA privada, elige su certificado público PEM y escribe la huella SHA-256 recibida del administrador. La huella se comprueba antes de aprobar el certificado. Si instalaste el central en esta sesión, esos campos se completan con el certificado que acabas de generar. Con ambos campos vacíos se conserva la confianza en CA públicas; los certificados privados se deben aprobar antes de conectar.
3. Instala el worker. Cada ID tiene su aplicación en `apps/workers/ID`, datos y repositorio en `data/workers/ID`, y dos tokens de 256 bits en `secrets/ID/central.token` y `secrets/ID/worker.token`. La carpeta es privada y los archivos tienen permisos de propietario (ACL de Windows o modos 700/600 en Linux). No se guardan tokens en las propiedades ni en los scripts.
4. Entrega `secrets/ID/worker-registration.json` al administrador del central por un canal protegido. Incluye ambos tokens privados y el certificado público del worker; no lo publiques. Confirma la huella por separado. No transfieras la identidad TLS privada ni su contraseña.
5. Inicia central y worker normalmente. En Server Manager abre **Model servers → Register worker → Import registration JSON**, revisa los campos, verifica la huella, confirma su aprobación y guarda. El central aplica el certificado sin reiniciar. El asistente no almacena contraseñas del central ni registra workers automáticamente.

6. Para otro worker en el mismo equipo, usa otro ID y otro puerto. Se crean aplicaciones, tokens y repositorios separados. Para modelos, utiliza Catalog y selecciona el worker correspondiente en Server Manager.

<a id="server-manager-and-client"></a>

### Server Manager y Client

1. Elige el componente e indica la URL HTTPS del central. Manager permite además indicar el usuario inicial y el tiempo de inactividad. No se solicitan ni guardan contraseñas o claves API.
2. Opcionalmente importa el certificado público del central comprobando su huella SHA-256. Se instala en el almacén de certificados de esa app; la verificación de nombre y validez TLS sigue activa.
3. Instala y abre con el archivo de arranque mostrado. Inicia sesión normalmente. Cierra la ventana para salir. Manager administra usuarios, workers y modelos; Client usa los modelos cargados y guarda las conversaciones en su propio directorio.
4. Para cambiar después la conexión, edita `config/manager.properties` o las opciones `--server-url` / `--data-dir` del archivo de arranque de Client.

La prueba opcional de instalación real también acepta `TUNASGRID_INSTALL_SMOKE_WORKER`, `TUNASGRID_INSTALL_SMOKE_MANAGER` y `TUNASGRID_INSTALL_SMOKE_CLIENT`, apuntando a sus paquetes Linux. Instala todos bajo una raíz temporal, aprueba el certificado central y verifica sus archivos sin abrir las aplicaciones de escritorio.

<a id="worker-registration-json"></a>

## JSON de registro del worker

Al instalar un worker, Install Assistant genera `secrets/<workerId>/worker-registration.json`. El resultado muestra su ruta. Este archivo privado contiene `schemaVersion=1`, `kind=tunasgrid.worker-registration`, el `id` del worker, `url` HTTPS, `centralUrl`, `centralToken`, `workerToken`, `certificatePem` y `certificateSha256`. Incluye ambos tokens, pero ninguna clave privada TLS ni contraseña de keystore. En Linux usa permisos 600 dentro de una carpeta 700; en Windows hereda la ACL del directorio privado de tokens. Entrégalo al administrador del central por un canal protegido; no lo publiques ni lo incluyas en Git. Los resúmenes de instalación copian únicamente su ruta, nunca su contenido.

1. Inicia central y worker. El worker debe confiar previamente en el certificado del central, según lo configurado durante su instalación.
2. En Server Manager inicia sesión como administrador y abre **Model servers → Register worker → Import registration JSON**.
3. Selecciona el JSON. Se conservan visibles y editables todos los campos: ID, origen HTTPS, ambos tokens, certificado público PEM y huella SHA-256 esperada. Los tokens se ocultan por defecto. Se muestra la URL del central incluida en el archivo para revisarla. Los archivos inválidos no reemplazan parcialmente los valores del formulario.
4. Verifica la huella con el administrador del worker por un canal de confianza. Marca **I verified the certificate fingerprint through a trusted channel** y pulsa **Save**. Importar el archivo por sí solo no registra ni aprueba nada.
5. El central valida certificado, huella y registro, guarda el certificado aprobado junto al worker y lo utiliza inmediatamente para su conexión HTTPS. Este registro no necesita reiniciar el central ni ejecutar TLS setup por separado. Se mantienen las comprobaciones de nombre y validez del certificado. El registro se conserva tras reiniciar.

El diálogo también permite introducir datos manualmente y seleccionar un PEM. Los campos de certificado vacíos utilizan la confianza existente del central en CA públicas o importaciones manuales. Al editar, los tokens y campos de certificado vacíos conservan sus valores; se rechaza importar un archivo con otro ID. Para renovar un certificado, edita el worker, proporciona el nuevo certificado y huella y vuelve a confirmarlos. Eliminar el registro elimina su aprobación asociada; no afecta a otros workers. Las importaciones globales anteriores siguen bajo administración TLS manual.

Los despliegues manuales pueden seguir utilizando los comandos TLS setup existentes. Cambiar ese almacén global sigue requiriendo reiniciar el componente que conecta. La confianza worker → central continúa siendo un paso independiente; importar este JSON solo cambia central → ese worker.
