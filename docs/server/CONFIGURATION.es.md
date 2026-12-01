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

El archivo activo es el seleccionado mediante `--config` (o `TUNASGRID_CONFIG`); no se combina automáticamente con otro archivo de propiedades. En una instalación del asistente, `start-central.sh`, `start-central.cmd` y `start-central.ps1` seleccionan `<installation-root>/config/server.properties`. Edita ese archivo y reinicia el central. Las opciones de línea de comandos y las variables de entorno siguen teniendo prioridad sobre sus valores.

Los paquetes del central guardan una plantilla en `examples/server.properties`. Su dirección de bucle local y directorio de datos predeterminado son ejemplos y pueden diferir de los valores elegidos durante la instalación. El catálogo activo usa por defecto `<dataDir>/models-catalog.json` (normalmente `<installation-root>/data/server/models-catalog.json` con el asistente). En el primer arranque normal, el central crea el catálogo que falte desde su JAR; los arranques posteriores conservan el existente. Adminístralo mediante Server Manager. El paquete no necesita otro catálogo junto a la plantilla. Una propiedad `catalog` personalizada cambia la ruta activa. Los paquetes anteriores pueden conservar `apps/tunasgrid-server/config/server.properties` y `apps/tunasgrid-server/config/models-catalog.json`; el archivo de arranque generado no los selecciona.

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
