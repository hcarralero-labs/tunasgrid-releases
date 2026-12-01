[English](README.md) | [Español](README.es.md)

<a id="tunasgrid-server-manager"></a>

# TunasGrid Server Manager

Server Manager de las releases es una aplicación de escritorio nativa para Linux/Windows. Conecta al **central `tunasgrid-server`**, que autentica usuarios, administra catálogo, coordina workers e impone permisos. No necesita cambios de API. Swing permanece como referencia en `deprecated/`; las releases usan la aplicación de escritorio actual.

<a id="available-features"></a>

## Funciones disponibles

- Login/logout de administrador, inactividad local limitada por la sesión central y gestión de revocación/caducidad. El sondeo no prolonga actividad; teclado/puntero se informan aparte.
- Catálogo con selección por ID, búsqueda/ordenación, metadatos, estados instalado/verificado/cargado por worker, progreso y evaluación de recursos.
- Descarga/verificación en el worker elegido, carga/descarga de memoria con capas GPU. Capacidad bloquea cargas, no descargas nuevas. Workers desconectados/antiguos deshabilitan acciones.
- Tokens de lectura Hugging Face en memoria durante la sesión; validación, enlace para crear, licencia/acceso y consentimiento obligatorio. Los repositorios restringidos requieren aprobación en Hugging Face. La importación fija revisión, tamaño y SHA-256, con proyector opcional y modo embedding; no inventa estimaciones de hardware.
- Registrar/editar/eliminar workers por HTTPS con dos tokens. Importar el JSON del asistente para completar el diálogo y aprobar el certificado del worker sin reiniciar el central. Campos vacíos al editar conservan tokens.
- Sesiones activas, crear/editar/eliminar usuarios, confirmación/visualización de contraseña, `admin` protegido y creación/revocación de claves API. Secretos nuevos se muestran solo al crear.
- Logs central/worker bajo demanda con filtros de nivel/fecha/modelo/petición y registros locales limitados. Nunca contienen contraseñas, tokens, secretos API ni cuerpos.
- CA públicas y certificados PEM privados/autofirmados aprobados explícitamente. Aprobar huella no desactiva nombre ni validez. Hugging Face usa un cliente TLS separado con raíces del sistema.
- DejaVu Sans incluida y controles Material uniformes. About → View licenses muestra avisos de dependencias.

## Linux

Desarrollo: Flutter Linux, Python 3.12+, clang, CMake, Ninja, pkg-config y GTK 3 de desarrollo. Probado con **Flutter 3.47.2 / Dart 3.13.2**, Ubuntu 24.04. Usa el integrador GTK Linux del SDK; la interacción real NVIDIA/Wayland necesita comprobación de escritorio.

```bash
cd /home/hcarralero/projects/tunasgrid/tunasgrid-server-manager
./build.sh -version=0.1.5
./run.sh --config config/manager.properties
```

Cambia `serverUrl` por el central. Para un despliegue existente usa origen HTTPS y usuario y datos separados para esta app:

```bash
./run.sh --server-url https://192.168.68.140:8080 --username admin \
  --data-dir "$HOME/TunasGrid/data/manager"
```

`run.sh` inicia la versión release y conserva el directorio de trabajo. Para desarrollo/recarga:

```bash
flutter run -d linux --dart-entrypoint-args=--config \
  --dart-entrypoint-args=config/manager.properties
```

El script resuelve dependencias, analiza y prueba antes de compilar. Crea el bundle completo y tar.gz con SHA-256 en `dist/` del proyecto. Conserva toda la carpeta y ejecuta `tunasgrid-server-manager`. No requiere Java, JetBrains Runtime ni SDK Flutter para ejecutar. Sí escritorio Linux compatible GTK 3/OpenGL y glibc; no incluye controlador gráfico ni todas las bibliotecas GTK del sistema.

## Windows

Compila en Windows con Flutter, Python 3.12+ y Visual Studio **Desktop development with C++**. No se valida compilación Windows desde el equipo Linux.

```powershell
Set-Location C:/path/to/tunasgrid/tunasgrid-server-manager
./build.ps1 -Version 0.1.5
./run.ps1 -Config config/manager.properties
```

ZIP y SHA-256 se crean en `dist/` del proyecto. Mantén DLL, `data/` y ejecutable juntos. Desde la carpeta extraída ejecuta `tunasgrid_server_manager.exe --config config/manager.properties` o usa ruta absoluta. SDK Flutter y Visual Studio solo se necesitan para compilar; Windows desplegado necesita el runtime Visual C++ del runner.

<a id="first-connection-and-tls"></a>

## Primera conexión y TLS

1. Inicia central y workers registrados normalmente.
2. Introduce **origen HTTPS**, usuario y contraseña del central.
3. Para CA privada/autofirmado, en **TLS certificates** elige PEM público del administrador e introduce SHA-256 verificado independientemente. Se rechazan archivos que mezclen certificado y clave privada.
4. Usa cuenta de administrador. Se rechaza cuenta cliente y se revoca la sesión intentada.
5. En Catalog selecciona worker y modelo, completa licencia/acceso, aporta token de lectura si hace falta y descarga/verifica/carga en ese worker.
6. Administra en Active clients, Model servers, Users, Logs. Logout limpia token HF y estado mostrado. Se descartan resultados de sesiones/selecciones anteriores.

Server Manager tiene almacén propio y no importa silenciosamente el de Java. Solo se importan/eliminan certificados sin sesión iniciada. Secretos de sesión/API/HF no se guardan en preferencias ni logs. Logout intenta revocar; tras cierre forzado el central caducará la sesión.

<a id="configuration-and-data"></a>

## Configuración y datos

Opciones: `--config`, `--server-url`, `--username`, `--data-dir`, `--idle-minutes`, con `--name value` o `--name=value`. Configuración `.properties` UTF-8 estilo Java; ignora opciones exclusivas JVM. Rechaza propiedades de credenciales: introdúcelas en la interfaz.

Prioridad: CLI → entorno → configuración explícita → preferencias/predeterminado. Variables: `TUNASGRID_CONFIG`, `TUNASGRID_SERVER_URL`, `TUNASGRID_USERNAME`, `TUNASGRID_MANAGER_DATA`, `TUNASGRID_IDLE_MINUTES`. Rutas relativas desde directorio de arranque; no se expanden `~` ni variables dentro de propiedades.

Predeterminados:

- Linux: `~/.tunasgrid/server-manager`.
- Windows: `%LOCALAPPDATA%/TunasGrid/server-manager`.

Solo se guardan URL/usuario en `connection.json`. Certificados públicos aprobados en `certificates/`. `events.jsonl` rota a 5 MiB con cuatro copias; el visor conserva 500 entradas. No se guardan modelos ni secretos de worker localmente. Usa `--data-dir` diferentes para instancias independientes.

<a id="tests-and-release-status"></a>

## Pruebas y estado de release

```bash
flutter analyze
flutter test
```

Cubren roles/caducidad, respuestas antiguas y selección, capacidad/acciones, consentimiento de licencia, restricciones de origen/redirección y HTTPS local real con certificados desechables. No conectan a grids existentes ni usan credenciales reales. Las claves privadas de prueba son públicas intencionalmente y no se empaquetan.

Se compila Linux localmente. La compilación/interacción nativa Windows requiere validación en Windows. Las releases actuales usan este Manager.

## GitHub Actions

Ejecuta **Actions → Linux packages → Run workflow** o **Actions → Windows packages → Run workflow** en el repositorio privado. Selecciona versión sin publicar y `package=manager`, o `all` para toda la plataforma. Incluyen Client y asistente de instalación, fijan Flutter 3.47.2, ejecutan análisis/pruebas y los mismos `build.sh` / `build.ps1`. Windows usa `windows-2022` con Visual Studio 2022. Commit, push o tag no inician compilación.

Los seleccionados y SHA-256 se conservan 14 días como artifacts y se cargan a `vVERSION` borrador de `hcarralero-labs/tunasgrid-releases` con `TUNASGRID_RELEASES_TOKEN`. Los jobs de compilación no lo reciben. La documentación correspondiente es `tunasgrid-docs-VERSION-linux.zip` o `-windows.zip`. Se publica manualmente y no se sobrescriben releases publicadas.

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
