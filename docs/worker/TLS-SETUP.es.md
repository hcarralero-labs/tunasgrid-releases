[English](TLS-SETUP.md) | [Español](TLS-SETUP.es.md)

<a id="first-run-tls-wizard"></a>

# Asistente TLS del primer inicio

La configuración TLS se ejecuta antes de conectar, iniciar sesión, notificar presencia o inicializar modelos. Central/worker usan terminal; Manager/Chat Client Java usan diálogos Swing. Cancelar detiene el arranque. Para servicios en segundo plano, completa primero la configuración interactiva o usa las opciones explícitas sin interacción siguientes.

<a id="recommended-order"></a>

## Orden recomendado

1. En el proyecto central ejecuta `./run.sh --config /absolute/path/server.properties --tls-setup true`. Introduce nombres/IP separados por comas para conectar (por ejemplo `central.example.com,192.168.68.140,localhost,127.0.0.1`). No uses URL, puertos ni direcciones comodín de escucha. Deja vacía por ahora la ruta de confianza. Finaliza sin iniciar el servidor.
2. El central imprime su huella SHA-256. Transfiere SOLO `<central-data-dir>/tls/identity/certificate.pem` a workers y escritorios por el canal administrativo de confianza.
3. Ejecuta el equivalente `--tls-setup true` por worker con su `--config` / `--data-dir`. Introduce sus nombres/IP accesibles. Importa el certificado público central e introduce la huella completa del administrador. El worker genera su identidad y exporta su certificado público.
4. Repite `--tls-setup true` en el central para importar cada certificado de worker y confirmar huellas. Se reutilizan identidades existentes, sin sobrescribirlas.
5. Configura ID, URL HTTPS central y dos archivos de tokens según WORKER-SECURITY.md. Inicia normalmente central y workers. Los puertos no cambian: central 8080 y worker 8081, ahora HTTPS.
6. Abre Manager/Chat Client. El primer diálogo acepta el certificado público central y exige confirmar SHA-256. Conecta mediante URL HTTPS coincidente. Registra desde Manager ID, URL HTTPS y dos tokens de cada worker.

Un certificado importado es un ancla de confianza, no desactiva la verificación de nombre. Solo importa certificados del administrador. Las CA públicas JVM siguen siendo de confianza para Hugging Face y otros HTTPS públicos. Nunca se descarga y acepta silenciosamente un certificado remoto desconocido. Si una CA pública ya confiable firma el certificado, deja vacía la ruta de importación para conservar solo esa confianza.

<a id="generated-files"></a>

## Archivos generados

Bajo los datos de cada aplicación:

- `tls/identity/identity.p12`: clave privada y certificado autofirmado, solo servidores.
- `tls/identity/password`: contraseña aleatoria del almacén, cargada automáticamente.
- `tls/identity/certificate.pem`: certificado público para exportar/aprobar.
- `tls/trusted.p12`: certificados aprobados sin claves privadas. La contraseña fija protege integridad, no autentica; los permisos protegen el archivo.
- `tls/configured`: marca de configuración terminada.

Los privados usan permisos POSIX de propietario o ACL Windows. Cada instancia necesita datos separados. No compartas identity.p12 ni su contraseña. Haz copias seguras; no incluyas TLS en Git.

<a id="existing-ca-issued-certificates"></a>

## Certificados existentes de una CA

`tlsKeystore` y `tlsPasswordFile` tienen prioridad. El asistente reutiliza esa identidad. Exporta el certificado público o CA emisora mediante tu proceso de certificados. Configura confianza con el mismo asistente; no se necesitan opciones personalizadas JVM de truststore.

<a id="unattended-setup"></a>

## Configuración sin interacción

Ejemplo; sustituye rutas, direcciones y huella:

```bash
./run.sh --data-dir /absolute/path/worker-a --tls-setup true \
  --tls-hosts worker-a.example.com,192.168.68.141 \
  --tls-trust-file /absolute/path/central.pem \
  --tls-trust-sha256 EXPECTED_SHA256_FINGERPRINT
```

Si no necesitas confiar en un certificado privado, usa `--tls-public-ca-only true` en lugar de las dos opciones de importación. Conserva aprobaciones previas y nunca acepta certificados desconocidos. Nombres/huellas no son secretos. `tlsHosts`, `tlsTrustFile`, `tlsTrustSha256`, `tlsPublicCaOnly`, `tlsSetup` también se admiten en propiedades y variables `TUNASGRID_TLS_*`. Quita `tlsSetup=true` del arranque normal, porque termina intencionalmente tras configurar.

Se usa keytool del runtime Java actual. Los nuevos paquetes Linux/Windows lo incluyen; para JAR usa un JDK 21 con keytool. Sustituye runtimes antiguos recortados o configura un almacén explícito.

<a id="later-changes-and-expiration"></a>

## Cambios posteriores y caducidad

Ejecuta `--tls-setup true` para añadir confianza y reinicia normalmente. Los clientes HTTP existentes nunca cambian a verificación insegura. Las identidades generadas duran 365 días; se avisa durante los últimos 30. Caducar impide iniciar. No hay renovación automática.

Prepara un almacén nuevo con SAN correctos, distribuye/aprueba el certificado nuevo antes de cambiar `tlsKeystore` / `tlsPasswordFile` y reinicia. Elimina confianza obsoleta con keytool (alias: SHA-256 minúsculo sin separadores; contraseña `tunasgrid-public-certificates`) y reinicia. Renueva identidades de CA mediante esa CA. Conserva aprobaciones hasta desplegar el reemplazo en todas las instancias afectadas.

Cambiar nombre/IP exige un certificado que incluya la nueva dirección. Aprobar certificados no sustituye tokens de worker ni autenticación de usuario.
