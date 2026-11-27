[English](LOGGING.md) | [Español](LOGGING.es.md)

<a id="tunasgrid-log-management"></a>

# Gestión de registros de TunasGrid

<a id="locations-and-retention"></a>

## Ubicaciones y retención

Cada aplicación escribe JSON Lines estructurado UTF-8 en `<data-dir>/logs/events.jsonl`. Los anteriores son `events.1.jsonl`, `events.2.jsonl`, etc. Valores predeterminados:

- Central: `~/.tunasgrid/server/logs/`.
- Worker: `~/.tunasgrid/model-server/logs/`, o su `--data-dir`.
- Manager Java obsoleto: `~/.tunasgrid/server-manager/logs/`.
- Cliente Java obsoleto: `~/.tunasgrid/chat-client/logs/`.

El registro se inicia automáticamente; reinicia las aplicaciones actualizadas para habilitarlo. No se importa la consola previa. Un bloqueo del directorio impide rotación simultánea: usa `--data-dir` distintos para instancias concurrentes, incluso varios clientes o Managers en un equipo. Los archivos nuevos tienen lectura/escritura solo del propietario.

Predeterminado: nivel mínimo INFO, 5 MiB por archivo, cinco archivos incluido el activo y 14 días. También se rota en la primera escritura tras cambiar la fecha UTC. El límite de archivos puede conservar menos de 14 días. Se eliminan los archivos cuya última escritura supera la retención al iniciar, escribir o leer, sin colector en segundo plano. Si la app está detenida, espera al próximo inicio. Los errores de disco producen avisos en consola sin abortar peticiones; vigila el espacio.

Configura cada instancia mediante propiedades, opciones o entorno:

```properties
logLevel=INFO
logMaxBytes=5242880
logFiles=5
logRetentionDays=14
```

Opciones: `--log-level`, `--log-max-bytes`, `--log-files`, `--log-retention-days`. Entorno: `TUNASGRID_LOG_LEVEL`, `TUNASGRID_LOG_MAX_BYTES`, `TUNASGRID_LOG_FILES`, `TUNASGRID_LOG_RETENTION_DAYS`. Prioridad normal: comandos > entorno > configuración > predeterminado. Rangos: 64 KiB–10 MiB, 1–10 archivos, 1–3650 días y niveles DEBUG/INFO/WARN/ERROR. DEBUG incluye consultas periódicas de salud/presencia; INFO omite ese ruido. WARN/ERROR omiten auditoría de menor nivel: conserva INFO para el seguimiento administrativo normal.

## Server Manager

Después de iniciar sesión como administrador, abre **Logs**:

1. Selecciona **Central server**, un worker registrado o **This Manager**.
2. Elige nivel mínimo, fechas opcionales Since/Until UTC ISO 8601 (por ejemplo `2026-10-08T12:00:00Z`), ID exacto del modelo o UUID exacto de petición.
3. Pulsa **Fetch logs**. Se muestran primero los más recientes; selecciona una fila para todos sus metadatos.

Límite predeterminado 500, máximo 2000. Si hay truncamiento, reduce el intervalo o aumenta el límite. Solo se consultan entradas retenidas. La consulta es manual y limitada, no un colector remoto continuo. La lista de workers sigue el registro central. Los archivos de un worker desconectado permanecen localmente, pero la consulta remota exige que responda. El cliente conserva sus logs locales y no expone servidor de registros. Cerrar sesión limpia la vista y rechaza consultas antiguas.

<a id="events-and-correlation"></a>

## Eventos y correlación

El central registra resultados de login/logout y administración, destino de encaminamiento, resultado HTTP, duración, transiciones de disponibilidad de workers, sincronización del catálogo y estados observados de descarga/verificación. Los cambios de usuarios/workers incluyen actor y destino cuando están disponibles. La expiración por inactividad provoca fallos de autenticación en peticiones posteriores.

Los workers registran carga/descarga de memoria, capas GPU, progreso de archivos en incrementos aproximados del 10 %, finalización/fallo, resultados de peticiones y tipos seguros de excepción y ubicaciones Java. Los archivos permanecen locales sin conexión. El central también registra cambios de jobs observados al consultar workers, pero no conserva una reproducción duradera de todo lo sucedido sin conexión.

El central asigna un UUID en `X-TunasGrid-Request-Id`, lo reenvía al worker y los eventos/jobs de archivos lo conservan. El escritorio incluye ese ID si la respuesta lo aporta. Filtra Request ID en cada fuente para seguir una petición. Se incluyen worker, modelo, usuario, componente, instancia, estado y duración cuando corresponden. Los callbacks nativos pueden estar fuera del hilo de petición y correlacionarse solo por instancia.

Los avisos/errores llama.cpp se capturan como MEMORY_ALLOCATION, GPU_BACKEND, MODEL_ARCHITECTURE y TOKEN_METADATA. No se guardan mensajes nativos en bruto, porque pueden contener prompts o tokens. Es diagnóstico operativo seguro, no traza nativa literal. También se excluyen mensajes de excepción y cuerpos HTTP.

Los escritores estructurados no registran contraseñas, tokens de sesión, claves de servicio, tokens HF, cabeceras Authorization, prompts ni respuestas generadas. No hay opción para registrar cuerpos. Sí hay identidades operativas y rutas de ubicaciones Java: trata los logs como información administrativa. Son diagnósticos locales rotativos, no un archivo de cumplimiento inalterable.

<a id="http-api"></a>

## API HTTP

- Sesión de administrador: `GET /admin/logs` para registros centrales.
- Sesión de administrador: `GET /admin/logs?worker=worker-a` consulta el worker por proxy.
- Ruta interna del worker: `GET /internal/logs`, autenticada con clave de servicio.

Parámetros opcionales: `level` (ALL o mínimo), `since`, `until`, `model`, `requestId`, `limit`. La respuesta incluye `entries`, `truncated`, `limit`. No se aceptan nombres ni rutas de archivos. El central exige rol administrador para logs locales/remotos; el worker exige su clave privada de servicio. Los clientes ordinarios no acceden a logs del servidor. Usa HTTPS existente para acceso remoto.
