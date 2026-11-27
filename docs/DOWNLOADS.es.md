[English](DOWNLOADS.md) | [Español](DOWNLOADS.es.md)

<a id="download-and-install-tunasgrid-components"></a>

# Descargar e instalar componentes de TunasGrid

El **asistente de instalación de TunasGrid** detecta hardware local, sugiere worker y descarga los componentes elegidos desde el repositorio público.

<a id="start-the-assistant"></a>

## Iniciar el asistente

Abre [Releases TunasGrid](https://github.com/hcarralero-labs/tunasgrid-releases/releases) y elige una versión con el asistente en **Assets**.

| Sistema | Descarga | Inicio tras extraer todo |
| --- | --- | --- |
| Linux x64 escritorio | `tunasgrid-install-assistant-VERSION-linux-x64.tar.gz` | `./tunasgrid_install_assistant` |
| Windows x64 escritorio | `tunasgrid-install-assistant-VERSION-windows-x64.zip` | `tunasgrid_install_assistant.exe` |

Incluye su runtime Flutter. Linux necesita escritorio GTK 3; Windows usa bibliotecas Microsoft C++ incluidas.

<a id="select-and-download"></a>

## Seleccionar y descargar

1. Revisa CPU, RAM, GPU y recomendación detectadas.
2. Elige versión pública; todos los componentes proceden de ella.
3. Elige uno de los ocho perfiles de **Use of this computer**.
4. Ajusta casillas habilitadas. Los workers se seleccionan en **Only Worker(s)** o **Complete environment**. Lo excluido aparece gris, con candado, motivo y casilla deshabilitada. Cambiar uso restablece la recomendación del perfil.
5. Elige carpeta con **Destination folder** y pulsa **Download selected**.
6. Espera **Downloaded and verified** por componente. Se verifica SHA-256 antes de confirmar el archivo. **Cancel** detiene descarga actual y cola. Se reutilizan archivos cuyo hash coincide al reintentar.
7. Continúa en **Installation** y luego sigue [Despliegue](DEPLOYMENT.es.md) para administrar el grid.

La interfaz empieza en inglés; **Language** cambia a English, Español o Français, incluidos avisos, progreso y recomendaciones, conservando selección. **Not published** significa que falta paquete de ese sistema en la release. Pulsa **Refresh** tras publicar archivos nuevos. Se necesita un digest SHA-256 publicado o archivo checksum para habilitar descarga.

<a id="profiles"></a>

## Perfiles

| Uso del equipo | Componentes habilitados si están publicados |
| --- | --- |
| Only Central Server | Servidor central |
| Only Worker(s) | Variantes de worker |
| Only Server Manager | Server Manager |
| Only Client | Cliente |
| Server Manager & Client | Manager y cliente |
| Central Server & Server Manager | Central y Manager |
| Central Server, Server Manager & Client | Central, Manager y cliente |
| Complete environment | Central, Manager, cliente y variantes de worker |

Los perfiles con worker preseleccionan la recomendación y permiten marcar variantes adicionales.

<a id="hardware-recommendations"></a>

## Recomendaciones de hardware

Los paquetes actuales son Linux/Windows x64; Linux requiere glibc 2.39+. Las instrucciones CPU identifican necesidad de la variante legacy correspondiente, Linux o Windows. CUDA exige NVIDIA/controlador compatibles. Intel Arc/Iris Xe/Data Center puede usar SYCL. Para otras GPU se sugiere Vulkan y confirmar controlador si no se pudieron consultar capacidades.

La recomendación elige variante, no garantiza memoria ni compatibilidad del modelo. Instala controlador compatible del fabricante; los paquetes incluyen runtimes redistribuibles. Administra workers/modelos con Manager después de desplegar.

<a id="install-components"></a>

## Instalar componentes

**Installation** prepara central, workers CPU/legacy/CUDA/SYCL/Vulkan, Manager y Client Flutter en el equipo Linux/Windows. Elige componente y repite con **Install another component**. Windows ofrece su worker `-cpu-legacy.zip`; Linux usa `-cpu-legacy.tar.gz`. Legacy no reduce los requisitos del sistema operativo. Se conservan selecciones de Downloads al cambiar pestaña.

### Central Server

1. Descarga Central Server en **Downloads**. Ruta y SHA-256 verificados pasan al formulario. También admite archivo local con `.sha256` adyacente o hash publicado pegado.
2. Elige carpeta absoluta; por defecto `TunasGrid` en tu directorio personal. Se crean `apps/tunasgrid-server`, `config/server.properties`, `data/server`, `certs/central.pem`. Se preserva el central existente: esta versión no actualiza instalaciones.
3. Configura escucha, puerto HTTPS e inactividad. `127.0.0.1` es local; para LAN IPv4 usa `0.0.0.0` y habilita el puerto en el firewall.
4. Introduce DNS/IP del certificado separados por comas, primero la dirección principal. Incluye nombre/IP real remoto, no comodines de escucha.
5. **Install Central Server** verifica otra vez, extrae Java/app en staging, escribe configuración y ejecuta HTTPS setup. La identidad privada queda en `data/server/tls/identity`; solo el público se copia a `certs/central.pem`.
6. Copia/ejecuta el comando mostrado: `start-central.sh` Linux o `start-central.cmd` / `start-central.ps1` Windows. Se ejecuta en terminal; detén con **Ctrl+C** y repite comando para reiniciar.
7. El primer inicio crea `data/server/admin-initial-password.txt`. Usa `admin` en Manager, cambia contraseña y aprueba el certificado con la huella del instalador. Comparte solo certificado público/huella por canal administrativo confiable.

No registra servicios, modifica firewall ni inicia servidor automáticamente. Sigue [Despliegue](DEPLOYMENT.es.md) para confianza mutua y registro de workers.

<a id="worker-installation"></a>

### Instalar workers

Elige variante, ID único, URL HTTPS central, escucha, puerto y nombres del certificado. Configura capas GPU, contexto y capacidad. Cada instancia usa `apps/workers/ID`, `config/workers/ID.properties`, `data/workers/ID/models`: pueden compartir equipo sin repositorios compartidos.

Se generan dos tokens distintos de 256 bits en `secrets/ID/central.token` y `worker.token`, restringidos al propietario. Las propiedades referencian archivos; no se escriben valores en configuración/argumentos. Se exporta el certificado público a `certs/workers/ID.pem`.

Para central privado/autofirmado, elige PEM y huella del administrador. El instalador verifica y aprueba. Detén central para importar el certificado del worker por TLS setup y reinícialo. En Manager registra ID, URL HTTPS y ambos tokens. Solo notificaciones autenticadas y comprobaciones centrales habilitan disponibilidad. Nunca hay registro automático.

<a id="manager-and-client-installation"></a>

### Instalar Manager y Client

Elige componente, URL HTTPS central y opcionalmente PEM aprobado por huella. Manager también admite usuario inicial e inactividad. El instalador no guarda credenciales ni claves API. Cada app tiene datos y certificados propios.

Usa `start-manager` / `start-client`: `.sh` Linux, `.cmd`/`.ps1` Windows. Manager usa `config/manager.properties`; Client usa `--server-url` / `--data-dir` en el lanzador. Cierra ventana para salir. Linux requiere GTK 3 y reproducción Client libmpv.

Los scripts reenvían argumentos, incluidas opciones TLS. No se destruyen datos: se rechazan destinos existentes e ID repetidos. No se inician servicios, instalan dependencias del sistema ni cambian firewalls. Los ejemplos manuales pueden usar otras carpetas; con el asistente usa sus propios comandos/configuración generados.
