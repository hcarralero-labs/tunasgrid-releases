[English](CONFIGURATION.md) | [Español](CONFIGURATION.es.md)

> **TLS en el primer inicio:** consulta [TLS-SETUP.md](TLS-SETUP.es.md). El asistente crea identidades y administra la confianza aprobada automáticamente; las opciones manuales de almacenes/JVM son alternativas.

<a id="configuration-files-and-worker-authentication"></a>

# Archivos de configuración y autenticación de workers

Cada aplicación acepta `--config FILE`, `--config=FILE` o la alternativa `TUNASGRID_CONFIG`. Se usa sintaxis Java `.properties` UTF-8. No se carga ningún archivo implícitamente. Inicia desde el proyecto correspondiente, por ejemplo:

```bash
./run.sh --config config/server.properties
./run.sh --config config/worker.properties --port 8082
./run.sh --config config/manager.properties
./run.sh --config config/client.properties
```

Cada proyecto incluye su ejemplo. Cópialo y edítalo por instancia. Prioridad: **línea de comandos → entorno → archivo → valor predeterminado**. Las preferencias de conexión de escritorio aportan URL/usuario si no se configuran explícitamente. Las rutas en archivos y opciones se resuelven desde el directorio de trabajo de arranque; usa rutas absolutas en despliegues. No se expanden `~` ni variables de entorno en valores `.properties`. Entrecomilla rutas con espacios en la terminal, no en el archivo.

Los paquetes del worker guardan su plantilla en `examples/worker.properties`. No se carga automáticamente. En una instalación del asistente, `start-worker-01.sh`, `start-worker-01.cmd` y `start-worker-01.ps1` seleccionan `<installation-root>/config/workers/worker-01.properties`. Edita ese archivo de instancia y reinicia el worker. Los despliegues manuales pueden elegir otra ruta con `--config`; las opciones de línea de comandos tienen prioridad sobre el entorno, y este sobre el archivo. El ID, puerto y direcciones del ejemplo pueden diferir de los valores de tu instancia.

Sin una ruta de datos personalizada, el worker utiliza `~/.tunasgrid/model-server`. El asistente define explícitamente `<installation-root>/data/workers/<workerId>`; los modelos descargados usan por defecto `<dataDir>/models` y la caché local del catálogo usa `<dataDir>/models-catalog.json`. El central administra el catálogo y sincroniza la caché del worker. Cada instancia necesita directorios de datos/modelos, configuración, ID y dos tokens propios. Los workers que comparten equipo también necesitan puertos de escucha distintos. Las instalaciones anteriores pueden conservar `apps/workers/<workerId>/config/worker.properties`; el archivo de arranque generado no selecciona ese ejemplo.

<a id="settings"></a>

## Opciones

La configuración usa camelCase y las opciones kebab-case: `dataDir` → `--data-dir`, `contextTokens` → `--context-tokens`. Se conservan las opciones y variables existentes. Se admite `--name value` y `--name=value`; todas requieren valor.

| Aplicación | Propiedades admitidas |
| --- | --- |
| Todas | `dataDir` |
| Central | `host`, `port`, `modelId`, `catalog`, `usersFile`, `sessionIdleMinutes`, `adminPasswordFile`, `tlsKeystore`, `tlsPasswordFile` |
| Worker | `host`, `port`, `modelId`, `modelsDir`, `catalog`, `gpuLayers`, `contextTokens`, `maxModels`, `centralTokenFile`, `workerTokenFile`, `tlsKeystore`, `tlsPasswordFile` |
| Manager/client Java obsoletos | `serverUrl`, `username`, `passwordFile`, `idleMinutes` |
| Identidad del worker | `centralUrl`, `workerId` |

Usa la variable de datos propia de cada aplicación o `TUNASGRID_DATA_DIR`. Las opciones normales usan su `TUNASGRID_*`: `TUNASGRID_CONTEXT_TOKENS`, `TUNASGRID_SERVER_URL`, `TUNASGRID_SESSION_IDLE_MINUTES`. Para workers: `TUNASGRID_CENTRAL_URL`, `TUNASGRID_WORKER_ID`, `TUNASGRID_CENTRAL_TOKEN_FILE` y `TUNASGRID_WORKER_TOKEN_FILE`.

Los secretos deben referenciarse mediante archivos en `.properties`; se rechazan tokens en texto directo. Cada archivo contiene el secreto literal y se elimina un salto de línea final. Protege con permisos de propietario, por ejemplo `chmod 600 /path/to/secret`. Siguen admitiéndose variables antiguas de secreto directo y sus `*_FILE`. Dentro de una fuente, el archivo prima sobre el secreto directo; entre fuentes, comandos > entorno > configuración. Evita secretos en la terminal: pueden aparecer en la lista de procesos. Los mensajes no imprimen valores de secretos resueltos.

<a id="worker-registration-and-authentication"></a>

## Registro y autenticación de workers

Consulta la [configuración con dos tokens](WORKER-SECURITY.es.md). El registro es exclusivo del administrador; se eliminó el registro automático.

<a id="log-management"></a>

## Gestión de registros

Los registros rotativos están en `<data-dir>/logs/`. Consulta [Gestión de registros](LOGGING.es.md) para retención, correlación de peticiones y la pestaña Logs del administrador.
