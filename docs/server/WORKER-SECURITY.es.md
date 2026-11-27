[English](WORKER-SECURITY.md) | [Español](WORKER-SECURITY.es.md)

> **TLS en el primer inicio:** consulta [TLS-SETUP.md](TLS-SETUP.es.md). El asistente genera identidades y administra confianza; las opciones manuales JVM son alternativas.

<a id="worker-authentication-two-tokens-per-worker"></a>

# Autenticación de workers: dos tokens por worker

Solo el administrador registra workers mediante Server Manager. Los workers no conservan contraseñas administrativas del central ni se registran solos.

<a id="generate-credentials"></a>

## Generar credenciales

Ejecuta una vez por worker en un directorio privado. No sobrescribas tokens existentes en el inicio normal:

```bash
umask 077
mkdir -p "$HOME/.tunasgrid/secrets"
openssl rand -hex 32 > "$HOME/.tunasgrid/secrets/worker-a-central.token"
openssl rand -hex 32 > "$HOME/.tunasgrid/secrets/worker-a-worker.token"
```

Usa dos tokens distintos y exclusivos por worker. El central autoriza peticiones central→worker. El worker solo autoriza notificaciones worker→central, no API de usuarios/administración. Distinguen mayúsculas: cópialos exactamente.

<a id="configure-the-worker"></a>

## Configurar el worker

```properties
workerId=worker-a
centralUrl=https://central.example:8443
centralTokenFile=/absolute/path/secrets/worker-a-central.token
workerTokenFile=/absolute/path/secrets/worker-a-worker.token
tlsKeystore=/absolute/path/worker.p12
tlsPasswordFile=/absolute/path/secrets/tls-password
host=0.0.0.0
port=8444
```

Opciones: `--central-token-file`, `--worker-token-file`, `--worker-id`, `--central-url`. Entorno: `TUNASGRID_CENTRAL_TOKEN_FILE`, `TUNASGRID_WORKER_TOKEN_FILE`, `TUNASGRID_WORKER_ID`, `TUNASGRID_CENTRAL_URL`. Se admiten tokens directos en entorno, pero se prefieren archivos protegidos. Se rechazan propiedades con tokens directos.

HTTPS verificado es obligatorio entre servidores, incluso loopback, y para administrar workers. Configura también el almacén TLS central. Cada JVM debe confiar en el certificado remoto, mediante su almacén JVM (para CA privadas, `javax.net.ssl.trustStore` con certificados CA confiables). Deben coincidir nombre/IP. No desactives verificación. No se necesitan mTLS ni certificados de cliente. Los certificados TLS y tokens tienen funciones distintas.

<a id="register-and-activate"></a>

## Registrar y activar

Conecta Manager al central por HTTPS, inicia sesión como administrador y elige Model servers → Register worker. Introduce ID, URL HTTPS y ambos tokens coincidentes. El registro no está disponible hasta recibir una notificación autenticada y superar la comprobación de salud/identidad central→worker. Después el central sincroniza catálogo y habilita encaminamiento.

Las notificaciones se envían cada 10 segundos; se detiene el encaminamiento a los 45 segundos sin notificación autenticada o al fallar la frescura de salud. Una notificación no crea registros ni cambia URL. Se rechazan credenciales incorrectas, ausentes, eliminadas o intercambiadas. Los endpoints integrados de modelos solo escuchan en loopback.

Edit worker cambia URL/tokens; campos de token vacíos conservan valores. Reinicia el worker con archivos actualizados coincidentes. Editar reinicia disponibilidad hasta autenticar ambas direcciones. Eliminar el registro rechaza notificaciones y nuevo encaminamiento, pero no borra la credencial de entrada del worker. Detén el worker o rota su token central para revocarla. No se cancelan peticiones ya en curso.

El central guarda su token de salida en workers.json restringido al propietario y solo un hash SHA-256 del token de entrada. El hash es apropiado para secretos aleatorios de 256 bits. Estado público y logs no incluyen credenciales. Respalda estos archivos de forma segura.

<a id="existing-installations"></a>

## Instalaciones existentes

Actualiza juntos central, worker y Manager. Los registros antiguos se leen para migrar, pero permanecen no disponibles sin tokens y notificación nuevos. Configura HTTPS, genera dos tokens, actualiza el worker y edita el registro en Manager. Elimina `workerKeyFile`, `centralUsername`, `centralPasswordFile`, `workerUrl` antiguos: ya no registran workers. Se conservan modelos y usuarios existentes.
