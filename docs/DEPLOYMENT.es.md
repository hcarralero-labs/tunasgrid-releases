[English](DEPLOYMENT.md) | [Español](DEPLOYMENT.es.md)

<a id="deploy-and-test-tunasgrid"></a>

# Desplegar y probar TunasGrid

Instala **un servidor principal (central), Server Manager, uno o más workers y Chat Client**. Cada componente tiene instrucciones Linux/Windows de descarga, instalación, configuración e inicio/parada. Lee el sistema correspondiente a cada equipo; se admiten grids mixtos.

**Edición:** reorganizada el 2026-11-04 según cambios locales previos a publicar sus binarios. Requiere asistente TLS, dos tokens, catálogo de veinte modelos y evaluación de hardware. Usa aplicaciones/documentación de **una misma release compatible**. `0.1.5` es un ejemplo: sustituye por tu versión compatible descargada.

El [asistente de instalación](DOWNLOADS.es.md) opcional detecta hardware, recomienda workers, descarga con SHA-256 y prepara central, workers por instancia, Manager y Client, con configuración, confianza y scripts. Descarga primero su archivo Linux/Windows x64 de Assets.

Lee [Información global](#1-global-information) y elige sistema por equipo.

| Componente | Linux | Windows |
| --- | --- | --- |
| [Central](#2-main-server) | [2.1 Linux](#21-linux) | [2.2 Windows](#22-windows) |
| [Server Manager](#3-server-manager) | [3.1 Linux](#31-linux) | [3.2 Windows](#32-windows) |
| [Worker](#4-worker-server) | [4.1 Linux](#41-linux) | [4.2 Windows](#42-windows) |
| [Chat Client](#5-chat-client) | [5.1 Linux](#51-linux) | [5.2 Windows](#52-windows) |

Después: [Modelos](#6-model-management), [Verificar](#7-verify-the-grid) y [Operación/problemas](#8-routine-operation-and-troubleshooting).

<a id="1-global-information"></a>

## 1. Información global

| Componente | Función | Ubicación |
| --- | --- | --- |
| `tunasgrid-server` | Usuarios, sesiones, catálogo, registro y encaminamiento | Equipo central; sin GPU |
| `tunasgrid-model-server` | Descargar, verificar, cargar y ejecutar; informa hardware | Cada equipo de inferencia |
| `tunasgrid-server-manager` | Administración gráfica del grid | Escritorio Linux/Windows del administrador |
| `tunasgrid-client` | Login y conversaciones con modelos cargados | Escritorio Linux/Windows de cada usuario |

```mermaid
flowchart LR
    Manager["Server Manager<br/>escritorio del administrador"] -->|administración HTTPS| Central["Servidor central<br/>usuarios · catálogo · encaminamiento<br/>TCP 8080"]
    Client["Chat Client / clientes API"] -->|login e inferencia HTTPS| Central
    Central <-->|"control, inferencia y presencia HTTPS"| W1["Worker 01 · CPU<br/>TCP 8081<br/>repositorio de modelos propio"]
    Central <-->|"control, inferencia y presencia HTTPS"| W2["Worker 02 · GPU<br/>TCP 8081<br/>repositorio de modelos propio"]
    W1 -->|descargas de modelos HTTPS| HF[Hugging Face]
    W2 -->|descargas de modelos HTTPS| HF
    Manager -->|metadatos y validación de tokens HTTPS| HF
```

Los usuarios conectan **solo al central**. Los workers inician sin modelos cargados. Cada uno tiene sus archivos, incluso compartiendo equipo. El grid tiene una autoridad central; no se configuran réplicas.

Elige direcciones estables. Ejemplos de esta guía:

| Instancia | Dirección de conexión | Datos relativos a la raíz |
| --- | --- | --- |
| Central | `https://192.168.68.10:8080` | `data/server` |
| Worker 01 | `https://192.168.68.11:8081` | `data/worker-01` |
| Worker 02 opcional | `https://192.168.68.12:8081` | `data/worker-02` |
| Manager | Conecta al central | `data/manager` |
| Chat Client | Conecta al central | `data/client` |

**Sustituye las IP** en propiedades y certificados. En un equipo usa `127.0.0.1`; workers juntos necesitan puertos distintos, por ejemplo 8081/8082. `0.0.0.0` es escucha, nunca conexión.

<a id="host-and-network-requirements"></a>

### Requisitos del equipo y red

- Linux x86-64 o Windows x64 compatible con el paquete. Linux actual: Ubuntu 24.04/glibc 2.39+; no Alpine/musl ni glibc antigua. CPU legacy relaja instrucciones, no requisitos del sistema/glibc.
- Manager/Client necesitan escritorio gráfico; servidores pueden funcionar sin él.
- Permite escritorio→central TCP 8080, worker→central TCP 8080 y central→puerto de cada worker. Restringe workers al central. Workers y Manager necesitan HTTPS saliente a Hugging Face y sus hosts de descarga.
- Generar tokens Linux requiere OpenSSL (`sudo apt install openssl` si falta). La prueba API opcional usa curl 7.76+; Windows genera tokens con PowerShell/.NET.
- Mantén relojes correctos y espacio para aplicaciones, pesos y temporales. Servidores incluyen Java. Escritorio Linux requiere GTK 3 y Client libmpv (`libmpv2` Ubuntu 24.04); Windows requiere Visual C++.
- CUDA necesita `nvidia-smi` funcionando y GPU/controlador compatibles CUDA 13. Los paquetes Linux/Windows incluyen bibliotecas de usuario. Comienza con CPU si hay dudas.

<a id="shared-installation-rules"></a>

### Reglas de instalación compartidas

Descarga de [releases publicadas](https://github.com/hcarralero-labs/tunasgrid-releases/releases), abre **Assets** y elige archivo y `.sha256`. Source code automático de GitHub no es ejecutable; los borradores no son públicos. Instala solo componentes necesarios.

Cada apartado crea/reutiliza una raíz por equipo:

```text
TunasGrid/
├── apps/         complete extracted application folders and bundled Java
├── config/       one .properties file per component/worker instance
├── data/         separate server, manager, worker-01 and client directories
├── certs/        exchanged public certificates
├── secrets/      two private token files per worker
└── downloads/    application archives and checksum sidecars
```

Ejecuta desde `$HOME/TunasGrid` Linux o `%USERPROFILE%/TunasGrid` Windows. Los comandos de inicio vuelven a esa raíz. Las rutas `.properties` parten del **directorio de trabajo**, no del archivo; no expanden `~` ni variables. Si cambias raíz, adapta `cd`/`Set-Location`.

Separa datos de cada app. Quita overrides `TUNASGRID_*` anteriores en conflicto: comandos > entorno > archivo. Es instalación nueva; respalda datos/credenciales antes de actualizar.

<a id="setup-order-and-certificate-exchange"></a>

### Orden y certificados

1. Instala/configura central, crea identidad TLS, exporta certificado e inicia.
2. Instala Manager, confía en central e inicializa cuentas.
3. Instala/configura workers, genera tokens y aprueba central. Envía certificados públicos de workers al central.
4. **Detén central antes de importar certificados de workers mediante setup y reinícialo.** Los datos están bloqueados y los clientes HTTP conservan confianza original. Inicia sesión otra vez.
5. Inicia/registra workers, descarga/carga modelo, instala Client y completa pruebas.

| Certificado público | Importar en |
| --- | --- |
| Central `data/server/tls/identity/certificate.pem` | Workers, Manager, Client; guardar como `certs/central.pem` |
| Worker `data/worker-01/tls/identity/certificate.pem` | Central; guardar como `certs/worker-01.pem` |

Confirma SHA-256 completo por canal administrativo confiable. Intercambia **solo públicos**, nunca almacenes privados/contraseñas. Los generados duran 365 días: prevé sustitución. Setup termina sin iniciar; el arranque normal omite `--tls-setup true`.

<a id="2-main-server"></a>

## 2. Servidor principal

Elige sistema del **equipo central**. No requiere GPU.

El archivo activo es el seleccionado mediante `--config` (o `TUNASGRID_CONFIG`); no se combina automáticamente con otro archivo de propiedades. En una instalación del asistente, `start-central.sh`, `start-central.cmd` y `start-central.ps1` seleccionan `<installation-root>/config/server.properties`. Edita ese archivo y reinicia el central. Las opciones de línea de comandos y las variables de entorno siguen teniendo prioridad sobre sus valores.

Los paquetes del central guardan una plantilla en `examples/server.properties`. Su dirección de bucle local y directorio de datos predeterminado son ejemplos y pueden diferir de los valores elegidos durante la instalación. El catálogo activo usa por defecto `<dataDir>/models-catalog.json` (normalmente `<installation-root>/data/server/models-catalog.json` con el asistente). En el primer arranque normal, el central crea el catálogo que falte desde su JAR; los arranques posteriores conservan el existente. Adminístralo mediante Server Manager. El paquete no necesita otro catálogo junto a la plantilla. Una propiedad `catalog` personalizada cambia la ruta activa. Los paquetes anteriores pueden conservar `apps/tunasgrid-server/config/server.properties` y `apps/tunasgrid-server/config/models-catalog.json`; el archivo de arranque generado no los selecciona.

### 2.1 Linux

<a id="download-and-install"></a>

#### Descargar e instalar

En [Releases](https://github.com/hcarralero-labs/tunasgrid-releases/releases) descarga **`tunasgrid-server-VERSION-linux-x64.tar.gz`** y **`.sha256`** de la misma versión compatible. Prepara:

```bash
export TNG_ROOT="$HOME/TunasGrid"
mkdir -p "$TNG_ROOT"/{apps,config,data,secrets,certs,downloads}
cd "$TNG_ROOT"
TNG_VERSION=0.1.5 # Replace with the release you downloaded
TNG_ARCHIVE="tunasgrid-server-${TNG_VERSION}-linux-x64.tar.gz"
```

Guarda ambos en `downloads`, verifica y extrae:

```bash
(
    set -e
    cd downloads
    sha256sum -c "$TNG_ARCHIVE.sha256"
    tar -xzf "$TNG_ARCHIVE" -C ../apps
)
```

Conserva carpeta completa con runtime y bibliotecas.

<a id="configuration"></a>

#### Configuración

Con editor UTF-8 crea **`config/server.properties`**:

```properties
host=0.0.0.0
port=8080
dataDir=data/server
modelId=qwen3-4b-q4-k-m
sessionIdleMinutes=15
```

Las rutas son relativas al directorio de trabajo `TunasGrid`.

<a id="create-and-distribute-the-tls-certificate"></a>

#### Crear y distribuir el certificado TLS

```bash
./apps/tunasgrid-server/tunasgrid-server --config config/server.properties --tls-setup true
```

En el asistente:

1. Introduce nombres/IP accesibles, por ejemplo `192.168.68.10,localhost,127.0.0.1`, exactamente los usados por otras apps. No URL, puerto ni `0.0.0.0`.
2. Deja vacía la importación de confianza. Crea identidad y sale sin iniciar.
3. Anota **SHA-256** y envía **`data/server/tls/identity/certificate.pem`** a los demás equipos, que lo guardan como **`certs/central.pem`** tras crear sus directorios. Comunica huella por canal confiable.

En un equipo copia el público localmente a `certs/central.pem`. Conserva `identity.p12`/contraseña solo en central. No guardes `tlsSetup=true` para arranque normal: finaliza tras configurar.

<a id="start-stop-and-restart"></a>

#### Iniciar, detener y reiniciar

```bash
cd "$HOME/TunasGrid"
./apps/tunasgrid-server/tunasgrid-server --config config/server.properties
```

Mantén consola activa. Detén con **Ctrl+C** y espera; reinicia con el mismo comando/configuración. Primer inicio: lee privadamente **`data/server/admin-initial-password.txt`** para `admin`. Se conservan cuentas existentes. Mantén datos para conservar estado/TLS.

<a id="trust-worker-certificates-linux-central"></a>

#### Confiar en certificados de workers (central Linux)

**Hazlo cuando lo indiquen las instrucciones del worker**, tras recibir `certs/worker-01.pem` y su huella; si no, continúa con Manager.

1. Termina trabajos y detén central con **Ctrl+C**. El bloqueo impide configurar la misma instancia concurrentemente.
2. Repite setup; reutiliza identidad:

```bash
./apps/tunasgrid-server/tunasgrid-server --config config/server.properties --tls-setup true
```

3. Introduce `certs/worker-01.pem`, confirma huella completa y deja vacía la siguiente ruta. Repite para otros workers.
4. Inicia normalmente:

```bash
./apps/tunasgrid-server/tunasgrid-server --config config/server.properties
```

5. Vuelve a login Manager/Client; sesiones anteriores ya no existen. Continúa arranque/registro del worker. Se conservan usuarios, catálogo y registros.

### 2.2 Windows

<a id="download-and-install-1"></a>

#### Descargar e instalar

En [Releases](https://github.com/hcarralero-labs/tunasgrid-releases/releases) descarga **`tunasgrid-server-VERSION-windows-x64.zip`** y **`.sha256`** compatibles con los otros componentes. Prepara con PowerShell 7:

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

Guarda ambos en `assistant`, verifica y extrae:

```powershell
$expected = ((Get-Content "downloads/$TngArchive.sha256" -Raw).Trim() -split '\s+')[0]
if ((Get-FileHash "downloads/$TngArchive" -Algorithm SHA256).Hash -ine $expected) {
    throw "Checksum failed: $TngArchive"
}
Expand-Archive -LiteralPath "downloads/$TngArchive" -DestinationPath apps
```

Conserva carpeta completa con runtime y bibliotecas.

<a id="configuration-1"></a>

#### Configuración

Usa editor como Notepad, UTF-8 y **All files** para evitar `.txt`. Crea **`config/server.properties`**:

```properties
host=0.0.0.0
port=8080
dataDir=data/server
modelId=qwen3-4b-q4-k-m
sessionIdleMinutes=15
```

Las rutas son relativas al directorio de trabajo `TunasGrid`.

<a id="create-and-distribute-the-tls-certificate-1"></a>

#### Crear y distribuir el certificado TLS

```powershell
& ./apps/tunasgrid-server/tunasgrid-server.exe --config config/server.properties --tls-setup true
```

En el asistente:

1. Introduce nombres/IP accesibles, por ejemplo `192.168.68.10,localhost,127.0.0.1`, exactamente los usados por otras apps. No URL, puerto ni `0.0.0.0`.
2. Deja vacía la importación de confianza. Crea identidad y sale sin iniciar.
3. Anota **SHA-256** y envía **`data/server/tls/identity/certificate.pem`** a los demás equipos, que lo guardan como **`certs/central.pem`** tras crear sus directorios. Comunica huella por canal confiable.

En un equipo copia el público localmente a `certs/central.pem`. Conserva `identity.p12`/contraseña solo en central. No guardes `tlsSetup=true` para arranque normal: finaliza tras configurar.

<a id="start-stop-and-restart-1"></a>

#### Iniciar, detener y reiniciar

```powershell
Set-Location "$env:USERPROFILE/TunasGrid"
& ./apps/tunasgrid-server/tunasgrid-server.exe --config config/server.properties
```

Mantén consola activa. Detén con **Ctrl+C** y espera; reinicia con el mismo comando/configuración. Primer inicio: lee privadamente **`data/server/admin-initial-password.txt`** para `admin`. Se conservan cuentas existentes. Mantén datos para conservar estado/TLS.

<a id="trust-worker-certificates-windows-central"></a>

#### Confiar en certificados de workers (central Windows)

**Hazlo cuando lo indiquen las instrucciones del worker**, tras recibir `certs/worker-01.pem` y su huella; si no, continúa con Manager.

1. Termina trabajos y detén central con **Ctrl+C**. El bloqueo impide configurar la misma instancia concurrentemente.
2. Repite setup; reutiliza identidad:

```powershell
& ./apps/tunasgrid-server/tunasgrid-server.exe --config config/server.properties --tls-setup true
```

3. Introduce `certs/worker-01.pem`, confirma huella completa y deja vacía la siguiente ruta. Repite para otros workers.
4. Inicia normalmente:

```powershell
& ./apps/tunasgrid-server/tunasgrid-server.exe --config config/server.properties
```

5. Vuelve a login Manager/Client; sesiones anteriores ya no existen. Continúa arranque/registro del worker. Se conservan usuarios, catálogo y registros.

## 3. Server Manager

Usa el paquete de **Server Manager** para tu plataforma. Verifica SHA-256 y conserva toda la carpeta en `apps/`.

### 3.1 Linux

Descarga `tunasgrid-server-manager-VERSION-linux-x64.tar.gz` y `.sha256` a `~/TunasGrid/downloads`. Desde la raíz, con tu versión:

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

Descarga `tunasgrid-server-manager-VERSION-windows-x64.zip` y `.sha256` a `$HOME/TunasGrid/downloads`. Desde la raíz, PowerShell y tu versión:

```powershell
Set-Location "$HOME/TunasGrid"
$Version = '0.1.5'
$Archive = "downloads/tunasgrid-server-manager-$Version-windows-x64.zip"
$Expected = (Get-Content "$Archive.sha256" -Raw).Trim().Split()[0]
if ((Get-FileHash -Algorithm SHA256 $Archive).Hash -ine $Expected) { throw 'SHA-256 mismatch' }
Expand-Archive -Path $Archive -DestinationPath apps
& ./apps/tunasgrid-server-manager/tunasgrid_server_manager.exe --server-url https://192.168.68.10:8080 --data-dir data/manager
```

Sustituye URL por HTTPS central. Para CA privada/autofirmado abre **TLS certificates**, elige `certs/central.pem` y confirma huella del administrador antes de login. Primero usa `admin` y crea usuarios en **Users**. Cierra ventana para salir. [Guía Manager](manager/README.es.md).

<a id="4-worker-server"></a>

## 4. Worker de modelos

Si instalaste el worker con Install Assistant, utiliza el [JSON de registro del worker](#worker-registration-json) para registrar juntos su certificado y tokens sin reiniciar el central. Las instrucciones por sistema de esta sección también cubren instalaciones manuales.

Los paquetes del worker guardan su plantilla en `examples/worker.properties`. No se carga automáticamente. En una instalación del asistente, `start-worker-01.sh`, `start-worker-01.cmd` y `start-worker-01.ps1` seleccionan `<installation-root>/config/workers/worker-01.properties`. Edita ese archivo de instancia y reinicia el worker. Los despliegues manuales pueden elegir otra ruta con `--config`; las opciones de línea de comandos tienen prioridad sobre el entorno, y este sobre el archivo. El ID, puerto y direcciones del ejemplo pueden diferir de los valores de tu instancia.

Sin una ruta de datos personalizada, el worker utiliza `~/.tunasgrid/model-server`. El asistente define explícitamente `<installation-root>/data/workers/<workerId>`; los modelos descargados usan por defecto `<dataDir>/models` y la caché local del catálogo usa `<dataDir>/models-catalog.json`. El central administra el catálogo y sincroniza la caché del worker. Cada instancia necesita directorios de datos/modelos, configuración, ID y dos tokens propios. Los workers que comparten equipo también necesitan puertos de escucha distintos. Las instalaciones anteriores pueden conservar `apps/workers/<workerId>/config/worker.properties`; el archivo de arranque generado no selecciona ese ejemplo.

Elige sistema del **equipo de inferencia**. Central/Manager deben estar preparados. Cada worker posee descargas y modelos residentes.

### 4.1 Linux

<a id="download-and-install-2"></a>

#### Descargar e instalar

En [Releases](https://github.com/hcarralero-labs/tunasgrid-releases/releases) descarga **`tunasgrid-model-server-VERSION-linux-x64-cpu.tar.gz`** y **`.sha256`** compatibles. Prepara:

```bash
export TNG_ROOT="$HOME/TunasGrid"
mkdir -p "$TNG_ROOT"/{apps,config,data,secrets,certs,downloads}
cd "$TNG_ROOT"
TNG_VERSION=0.1.5 # Replace with the release you downloaded
TNG_ARCHIVE="tunasgrid-model-server-${TNG_VERSION}-linux-x64-cpu.tar.gz"
```

Para CPU antigua usa `-cpu-legacy.tar.gz`; para NVIDIA compatible `-cuda.tar.gz`. Ajusta `TNG_ARCHIVE`. CUDA incluye runtimes de usuario, el host aporta controlador. Vulkan AMD/Intel/NVIDIA usa `-vulkan.tar.gz` y controlador Vulkan 1.2+. Intel SYCL usa `-sycl.tar.gz` y controlador de cómputo Intel compatible; oneAPI, adaptadores y cargadores están incluidos para iniciar directamente.

Guarda ambos en `assistant`, verifica y extrae:

```bash
(
    set -e
    cd downloads
    sha256sum -c "$TNG_ARCHIVE.sha256"
    tar -xzf "$TNG_ARCHIVE" -C ../apps
)
```

Conserva todo. Un backend por carpeta; binarios de otro backend necesitan raíces separadas.

<a id="configuration-2"></a>

#### Configuración

Con editor UTF-8 crea **`config/worker-01.properties`**:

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

Sustituye IP central por DNS/IP real. Rutas relativas al directorio de trabajo `TunasGrid`.

Usa `gpuLayers=0` en prueba CPU inicial. Manager puede pedir capas positivas después en CUDA. `maxModels=2` limita residentes, no garantiza que quepan dos modelos arbitrarios.

<a id="generate-the-two-worker-tokens"></a>

#### Generar los dos tokens

Ejecuta una vez desde la raíz de este equipo. Se conservan archivos existentes; no regeneres en reinicios normales.

```bash
umask 077
for direction in central worker; do
    file="secrets/worker-01-$direction.token"
    if [ ! -e "$file" ]; then openssl rand -hex 32 > "$file"; fi
    chmod 600 "$file"
done
```

Cada archivo contiene token hexadecimal distinto de 64 caracteres. `worker-01-central.token` autoriza **central→worker**; `worker-01-worker.token` autoriza **worker→central** heartbeat. Entrégalos solo al administrador que registra, no a usuarios de chat.

<a id="configure-tls-in-both-directions"></a>

#### Configurar TLS en ambos sentidos

Guarda el certificado central en `certs/central.pem` y obtén su huella. Ejecuta:

```bash
./apps/tunasgrid-model-server/tunasgrid-model-server --config config/worker-01.properties --tls-setup true
```

1. Introduce nombres/IP reales del worker: por ejemplo `192.168.68.11,localhost,127.0.0.1`.
2. Importa `certs/central.pem`, confirma SHA-256 completo y deja vacía siguiente ruta.
3. Anota huella del worker. Envía **`data/worker-01/tls/identity/certificate.pem`** al central como **`certs/worker-01.pem`**, con huella por canal confiable.
4. En central sigue [Confiar en workers, Linux](#trust-worker-certificates-linux-central) o [Windows](#trust-worker-certificates-windows-central) según **SO del central**: detener, importar y reiniciar. Worker Linux admite central Windows y viceversa.

Conserva `identity.p12`/contraseña en el worker. Incluso en un equipo cada JVM necesita confianza/datos propios y ambas direcciones aprobadas.

<a id="start-stop-and-restart-2"></a>

#### Iniciar, detener y reiniciar

```bash
cd "$HOME/TunasGrid"
./apps/tunasgrid-model-server/tunasgrid-model-server --config config/worker-01.properties
```

Mantén consola activa, detén con **Ctrl+C**, espera y reinicia igual. Es normal un aviso heartbeat antes de registrar. Inicia sin modelos: cárgalos en Manager. Conserva datos para estado/TLS.

<a id="register-with-main-server-through-manager"></a>

#### Registrar en el central mediante Manager

Con central/worker activos, abre Manager y vuelve a login si reiniciaste central. **Model servers → Register worker…**:

| Campo | Worker 01 |
| --- | --- |
| Worker ID | `worker-01`, igual a configuración |
| Model server URL | `https://192.168.68.11:8081` o dirección real |
| Central → Worker token | Contenido `secrets/worker-01-central.token` |
| Worker → Central token | Contenido `secrets/worker-01-worker.token` |

Espera unos 15 segundos y **Refresh**. **Online=true**, **Capacity=2** confirman heartbeat, salud/identidad inversas y sincronización. En **Catalog → Model server**, elige `worker-01`: aparecen repositorio/hardware. Sigue [Modelos](#6-model-management).

**Model servers → Edit worker…** conserva ID; tokens vacíos mantienen valores. Cambiar puerto/credencial requiere config coincidente y reinicio; nombre/IP nuevo también certificado. **Remove worker** impide nuevo encaminamiento sin detener proceso ni borrar archivos; detén/rota credenciales al retirarlo.

### 4.2 Windows

<a id="download-and-install-3"></a>

#### Descargar e instalar

En [Releases](https://github.com/hcarralero-labs/tunasgrid-releases/releases) descarga **`tunasgrid-model-server-VERSION-windows-x64-cpu.zip`** y **`.sha256`** compatibles. Prepara con PowerShell 7:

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

Para CPU x64 antigua sin instrucciones Haswell usa `-cpu-legacy.zip` y ajusta `$TngArchive`. Incluye JNI Windows x86-64/SSE2 y Java 21; siguen vigentes los requisitos de Windows/Java. CUDA usa `-cuda-windows.zip`, ajusta `$TngArchive` e instala controlador NVIDIA CUDA 13 compatible. Sus bibliotecas están junto al ejecutable. Vulkan usa `-vulkan-windows.zip` y controlador AMD/Intel/NVIDIA Vulkan 1.2+. SYCL usa `-sycl-windows.zip` y controlador Intel compatible. Incluyen runtimes/cargadores, sin Vulkan/oneAPI separado ni ajustes manuales PATH.

Guarda ambos en `assistant`, verifica y extrae:

```powershell
$expected = ((Get-Content "downloads/$TngArchive.sha256" -Raw).Trim() -split '\s+')[0]
if ((Get-FileHash "downloads/$TngArchive" -Algorithm SHA256).Hash -ine $expected) {
    throw "Checksum failed: $TngArchive"
}
Expand-Archive -LiteralPath "downloads/$TngArchive" -DestinationPath apps
```

Conserva todo. Un backend por carpeta; binarios distintos necesitan raíces separadas.

<a id="configuration-3"></a>

#### Configuración

Con Notepad u otro editor guarda UTF-8 y **All files**, evitando `.txt`. Crea **`config/worker-01.properties`**:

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

Sustituye IP central por DNS/IP real. Rutas relativas al directorio de trabajo `TunasGrid`.

Usa `gpuLayers=0` en prueba CPU inicial. Manager puede pedir capas positivas después en CUDA. `maxModels=2` limita residentes, no garantiza que quepan dos modelos arbitrarios.

<a id="generate-the-two-worker-tokens-1"></a>

#### Generar los dos tokens

Ejecuta una vez desde la raíz. No regeneres tokens existentes durante reinicios normales.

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

Cada archivo contiene token hexadecimal distinto de 64 caracteres. `worker-01-central.token` autoriza **central→worker**; `worker-01-worker.token` autoriza **worker→central** heartbeat. Entrégalos solo al administrador que registra, no a usuarios de chat.

<a id="configure-tls-in-both-directions-1"></a>

#### Configurar TLS en ambos sentidos

Guarda certificado central en `certs/central.pem` y obtén su huella. Ejecuta:

```powershell
& ./apps/tunasgrid-model-server/tunasgrid-model-server.exe --config config/worker-01.properties --tls-setup true
```

1. Introduce nombres/IP reales del worker: por ejemplo `192.168.68.11,localhost,127.0.0.1`.
2. Importa `certs/central.pem`, confirma SHA-256 completo y deja vacía siguiente ruta.
3. Anota huella del worker. Envía **`data/worker-01/tls/identity/certificate.pem`** al central como **`certs/worker-01.pem`**, con huella por canal confiable.
4. En central sigue [Confiar en workers, Linux](#trust-worker-certificates-linux-central) o [Windows](#trust-worker-certificates-windows-central) según **SO del central**: detener, importar y reiniciar. Worker Linux admite central Windows y viceversa.

Conserva `identity.p12`/contraseña en el worker. Incluso en un equipo cada JVM necesita confianza/datos propios y ambas direcciones aprobadas.

<a id="start-stop-and-restart-3"></a>

#### Iniciar, detener y reiniciar

```powershell
Set-Location "$env:USERPROFILE/TunasGrid"
& ./apps/tunasgrid-model-server/tunasgrid-model-server.exe --config config/worker-01.properties
```

Mantén consola activa, detén con **Ctrl+C**, espera y reinicia igual. Es normal un aviso heartbeat antes de registrar. Inicia sin modelos: cárgalos en Manager. Conserva datos para estado/TLS.

<a id="register-with-main-server-through-manager-1"></a>

#### Registrar en el central mediante Manager

Con central/worker activos, abre Manager y vuelve a login si reiniciaste central. **Model servers → Register worker…**:

| Campo | Worker 01 |
| --- | --- |
| Worker ID | `worker-01`, igual a configuración |
| Model server URL | `https://192.168.68.11:8081` o dirección real |
| Central → Worker token | Contenido `secrets/worker-01-central.token` |
| Worker → Central token | Contenido `secrets/worker-01-worker.token` |

Espera unos 15 segundos y **Refresh**. **Online=true**, **Capacity=2** confirman heartbeat, salud/identidad inversas y sincronización. En **Catalog → Model server**, elige `worker-01`: aparecen repositorio/hardware. Sigue [Modelos](#6-model-management).

**Model servers → Edit worker…** conserva ID; tokens vacíos mantienen valores. Cambiar puerto/credencial requiere config coincidente y reinicio; nombre/IP nuevo también certificado. **Remove worker** impide nuevo encaminamiento sin detener proceso ni borrar archivos; detén/rota credenciales al retirarlo.

<a id="43-add-another-worker"></a>

### 4.3 Añadir otro worker

Repite el sistema correspondiente para Worker 02, sustituyendo configuración, tokens, exportación TLS, arranque y registro:

| Opción | Worker 01 | Worker 02 |
| --- | --- | --- |
| Archivo config | `config/worker-01.properties` | `config/worker-02.properties` |
| `workerId` | `worker-01` | `worker-02` |
| `dataDir` | `data/worker-01` | `data/worker-02` |
| `modelsDir` | `data/worker-01/models` | `data/worker-02/models` |
| Token central | `secrets/worker-01-central.token` | `secrets/worker-02-central.token` |
| Token worker | `secrets/worker-01-worker.token` | `secrets/worker-02-worker.token` |
| Certificado en central | `certs/worker-01.pem` | `certs/worker-02.pem` |
| URL en otro equipo | `https://192.168.68.11:8081` | `https://192.168.68.12:8081` |
| Puerto en un mismo equipo | 8081 | 8082 |

Genera tokens nuevos distintos. Incluye nombre/IP real en certificado. Un ejecutable/backend puede servir varias instancias con datos, repositorios, ID y puertos distintos; backends distintos requieren raíces de aplicación separadas. Cada worker importa central y el central cada worker.

Manager/Client conservan URL central. Selecciona Worker 02 en Catalog para descargar/cargar allí. El mismo modelo cargado en ambos permite elegir cualquiera saludable. No se suman RAM/VRAM ni replican archivos automáticamente.

## 5. Chat Client

Usa el paquete de **Client** para tu plataforma, verifica SHA-256 y conserva todo bajo `apps/`.

### 5.1 Linux

Descarga `tunasgrid-client-VERSION-linux-x64.tar.gz` y `.sha256` a `~/TunasGrid/downloads`. Desde la raíz y tu versión:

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

Descarga `tunasgrid-client-VERSION-windows-x64.zip` y `.sha256` a `$HOME/TunasGrid/downloads`. Desde la raíz con PowerShell y tu versión:

```powershell
Set-Location "$HOME/TunasGrid"
$Version = '0.1.5'
$Archive = "downloads/tunasgrid-client-$Version-windows-x64.zip"
$Expected = (Get-Content "$Archive.sha256" -Raw).Trim().Split()[0]
if ((Get-FileHash -Algorithm SHA256 $Archive).Hash -ine $Expected) { throw 'SHA-256 mismatch' }
Expand-Archive -Path $Archive -DestinationPath apps
& ./apps/tunasgrid-client/tunasgrid_client.exe --server-url https://192.168.68.10:8080 --data-dir data/client
```

Sustituye URL central. Con CA privada/autofirmado usa **Import TLS certificate** y confirma huella de `certs/central.pem`. **Connect** inicia sesión con usuario o API key. En **Chat** elige modelo cargado; **Refresh models** actualiza. Cierra ventana para salir. [Guía Client](client/README.es.md).

<a id="6-model-management"></a>

## 6. Gestión de modelos

Las acciones Manager son iguales en Linux/Windows. Primero elige worker en **Catalog**.

**Resource fit** refleja recursos libres: verde cumple recomendación, ámbar mínimo/ajustado/capacidad, rojo memoria insuficiente, gris desconocido/antiguo, azul cargado. El tooltip separa CPU/GPU. Telemetría GPU ausente no impide CPU; estimación no garantiza asignación.

Primer modelo:

1. **Qwen3 4B**, ID **`qwen3-4b-q4-k-m`**, prueba básica: unos 2,5 GB. Para equipos menores usa **Qwen3 1.7B**, ID **`qwen3-17b-q4-k-m`**; el ID histórico significa 1.7B, no 17B.
2. **Review license / terms** muestra condiciones. **Repository / request access** abre repositorio para solicitar acceso.
3. Si está restringido, acepta condiciones/solicita y espera aprobación en Hugging Face. **Create token** crea token de lectura de esa cuenta; pégalo en **Hugging Face token** y **Validate token**. Los públicos normalmente no requieren token. Confirmar licencia local no concede acceso remoto.
4. **Download selected**, confirma términos y acepta. Descarga directamente al worker, no al escritorio. Espera Installed/Verified. Visión descarga GGUF y proyector.
5. **Verify selected on server** vuelve a comprobar tamaño/SHA-256; espera a terminar.
6. **Load selected**, **GPU layers = 0**, **mode = generation** al principio. Espera Loaded. En CUDA usa capas positivas conservadoras si VRAM es limitada.

El token HF dura la sesión y se limpia por logout/salida o **Clear token**. Es independiente de contraseñas/tokens de worker.

`maxModels` limita residentes y Manager bloquea Load si está lleno. **Unload selected** libera memoria/slot y conserva archivos. El predeterminado solo se usa si la API omite `model`; carga `qwen3-4b-q4-k-m` si dependes de él.

<a id="catalog-accounts-and-sessions"></a>

### Catálogo, cuentas y sesiones

- **Add from Hugging Face…:** `owner/name`, GGUF único compatible, revisa metadatos/ID y confirma. Luego selecciona worker y descarga. No deduce hardware ni empareja proyectores automáticamente; usa entradas de visión suministradas. No se admiten archivos divididos.
- **Remove catalog entry:** descarga de memoria y termina operaciones en todos los workers, conectados/sincronizados. No se elimina el predeterminado. Los archivos permanecen.
- **Users:** crea cuentas cliente/administrador, cambia roles/contraseñas y crea/revoca API keys. `admin` no se elimina/degrada.
- **Active clients** muestra sesiones autenticadas; **Logs** consulta central/worker. Catálogo/usuarios son centrales y acciones de archivos/memoria por worker.

<a id="embeddings-and-vision"></a>

### Embeddings y visión

| Modelo | Modo | Uso |
| --- | --- | --- |
| Texto/chat | `generation` | Chat Client o `POST /v1/chat/completions` |
| Embeddings | `embedding`, preseleccionado | `POST /v1/embeddings`; no aparece en Chat Client |
| Visión | `generation`, GGUF y proyector coincidente | Adjuntos de imagen o contenido en `POST /v1/chat/completions` |

Embeddings: `{"model":"qwen3-embedding-06b-q8-0","input":"A short test sentence."}` devuelve vector numérico `data[0].embedding`. Para visión, modelo cargado y `content` de usuario con texto e `image_url` URI de datos con base64 real. Este ejemplo usa menos de 1 MiB de JSON. Responses no conserva imágenes: usa Chat Completions.

<a id="7-verify-the-grid"></a>

## 7. Verificar el grid

<a id="71-acceptance-checklist"></a>

### 7.1 Lista de aceptación

Después de instalar y cargar:

| Comprobación | Resultado |
| --- | --- |
| Login Manager | Acceso de administrador correcto |
| Workers registrados | Online=true, capacidad/repositorio correctos |
| Cambiar worker en Catalog | Hardware/Installed/Loaded del seleccionado |
| Download/Verify | Correctos; SHA-256 incluye proyectores |
| Load/Chat | Respuesta generada a través del central |
| Active clients | Aparece sesión de escritorio |
| Carga/descarga desde otro Manager | Se actualizan otras vistas al refrescar/sondear |
| Mismo modelo en dos workers: detén 01, espera hasta aproximadamente un minuto, refresca y envía | 01 offline; modelo utilizable en 02 |
| Reinicia 01 | Online otra vez; carga modelos explícitamente, no se restauran residentes |

Una petición en curso puede fallar al detener su worker; reintenta tras refrescar. Si el modelo solo existe allí, queda no disponible como corresponde.

<a id="72-api-check-on-linux-or-windows"></a>

### 7.2 Prueba API Linux/Windows

En Manager: **Users**, `demo`, **API keys… → Create key**. Copia una vez. Con curl usa certificado central `certs/central.pem`:

<a id="linux-api-check"></a>

#### Prueba API Linux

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

<a id="windows-api-check-powershell-7"></a>

#### Prueba API Windows (PowerShell 7)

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

Adapta IP/ID. `/v1/models` lista el cargado y Chat Completions devuelve JSON `choices`. El cliente debe confiar en central: nunca `-k` ni omitir verificación. Las claves API autorizan inferencia/descubrimiento, no administración.

<a id="8-routine-operation-and-troubleshooting"></a>

## 8. Operación habitual y solución de problemas

**Parada:** termina trabajos, cierra sesiones/apps, detén workers y después central con sus comandos. Son portables, sin servicios instalados. Si configuras un gestor de servicios, usa la misma raíz como directorio de trabajo.

**Reinicio:** comando normal central, después workers, Manager/Client. Conserva configuración/datos, no regeneres tokens/identidades. Tras reiniciar central vuelve a login y carga explícitamente en workers reiniciados.

**Respaldo:** detén servicios y copia `config`, `secrets`, `data/server` (usuarios, catálogo, registro, hashes API, TLS). Copia TLS/tokens de cada worker; conservar `models` evita descargas. La confianza de escritorio está en `data/manager`, `data/client`. Respaldo privado: contiene credenciales/claves.

<a id="diagnose-a-failed-checkpoint"></a>

### Diagnosticar una comprobación fallida

| Síntoma | Acción |
| --- | --- |
| Sin archivos descargables | Assets de release publicada; borradores necesitan mantenedor. Obtén binarios compatibles antes de esta guía de fuentes. |
| Sin conexión | Consola activa, URL/puerto, `host=0.0.0.0` LAN, firewall correcto. Nunca `0.0.0.0` en URL. |
| Confianza/nombre TLS | **TLS certificates** Manager o **Import TLS certificate** Client y huella central. Revisa DNS/IP SAN, reloj/validez. |
| Worker offline | Dos tokens distintos/direcciones e ID correctos, confianza mutua, URL alcanzable. Espera heartbeat/refresh y revisa Status. |
| Login rechazado | Contraseña inicial solo en instalación nueva; después la actual. Manager exige administrador. |
| Descarga 401/403 | Aprueba licencia/acceso y token de lectura de la misma cuenta HF. |
| Parpadeo NVIDIA/Wayland en Java antiguo | Consulta las notas históricas de Java: JBR y `uiBackend=auto` elegían `sun.awt.wl.WLToolkit`. `--ui-backend x11` / Xorg sirven de comparación. Las opciones software antiguas no lo resolvían. Las releases actuales usan Flutter; inferencia worker es independiente. |
| Load deshabilitado | Worker online, modelo instalado/habilitado, sin operación de archivos y residentes inferiores a `maxModels`. |
| GPU Unknown/sin uso | CUDA/controlador correctos, `nvidia-smi`, capas positivas. Varias GPU pueden dejar estimación desconocida; CPU usa backend CPU. |
| Sin memoria/fallo de carga | Descarga otros de memoria, reduce modelo/capas/contexto o usa CPU; estimaciones orientativas. Revisa errores de arquitectura/backend. |
| Modelo ausente del chat | Generación cargada en worker saludable/sincronizado; refresca o inicia sesión si caducó. |
| Instrucción ilegal Linux o Windows | CPU legacy del sistema correspondiente si faltan instrucciones; siguen aplicándose SO/glibc. |

Consulta **Manager → Logs**, `data/INSTANCE/logs/events.jsonl` y consola del propietario. Central/worker comparten ID de petición. No envíes secretos en reportes.

<a id="repair-a-worker-certificate-with-the-wrong-hostnameip"></a>

### Reparar un certificado de worker con nombre/IP incorrecto

Registro y heartbeat worker→central correctos no prueban el sentido inverso. El central verifica el certificado de la URL registrada. Uno para `192.168.68.40` no autentica `https://192.168.68.140:8081`; importarlo otra vez no cambia nombres. Manager muestra error junto al selector, barra y tooltip **Offline**. **Download selected** explica bloqueo; necesita online, no un slot libre.

Usa URL cubierta/accesible o reemite para la dirección correcta. Los siguientes comandos reparan una identidad **autofirmada generada por la app** de `worker-01` para `192.168.68.140`, `localhost`, `127.0.0.1`. Sustituye instancia/direcciones. Para CA solicita certificado corregido a esa CA.

<a id="linux-correct-the-self-signed-worker-identity"></a>

#### Linux: corregir identidad autofirmada

Detén worker y central con **Ctrl+C**. Conserva configuración, tokens, modelos. Desde la raíz respalda identidad, reemite con la misma clave y exporta público:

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

Comprueba SAN y aprueba SHA-256 mostrado por `-printcert` en setup central. Si está remoto, copia solo `certificate.pem` a `certs/worker-01.pem` por canal confiable y ejecuta setup allí. Nunca copies almacén/contraseña privada al central.

Setup termina tras guardar confianza. Inicia normalmente cada servicio desde su raíz y vuelve a Manager, `worker-01`. En un intervalo heartbeat/refresh debe mostrar **Online**. Un modelo habilitado sin descargar permite **Download selected** si no hay otra operación de archivos.

<a id="windows-correct-the-self-signed-worker-identity"></a>

#### Windows: corregir identidad autofirmada

Detén ambos con **Ctrl+C**. Desde la raíz en PowerShell:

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

Verifica nombres/huella y aprueba en setup central. En equipos distintos transfiere solo el público y ejecuta setup en central desde su raíz. Inicia servicios y login Manager. Se aplican las mismas comprobaciones Online/descarga.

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
