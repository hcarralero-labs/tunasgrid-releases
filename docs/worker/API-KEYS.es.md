[English](API-KEYS.md) | [Español](API-KEYS.es.md)

<a id="api-key-authentication"></a>

# Autenticación mediante claves API

Las claves API autentican clientes externos ante el central por HTTPS. Cada clave pertenece a un usuario. Consulta el [inventario de rutas](OPENAI-API.es.md) para las rutas y alias compatibles de OpenAI, Anthropic, Ollama e inferencia/descubrimiento nativos.

Las claves no administran usuarios, workers, modelos, otras claves, sesiones ni catálogo, y no acceden a métricas ni slots, aunque su propietario sea administrador. No se admiten peticiones con origen de navegador. El modelo debe admitir la operación solicitada.

<a id="create-a-key-in-server-manager"></a>

## Crear una clave en Server Manager

Inicia sesión como administrador. Abre **Users**, selecciona al propietario y pulsa **API keys…**. En **Create key**, introduce un nombre descriptivo y una caducidad de 1–365 días (90 por defecto). Copia y guarda la clave de forma segura: solo se muestra una vez. **Revoke selected** revoca una clave. La lista solo contiene metadatos; no se puede recuperar un secreto existente.

El prefijo es `tng_`. No lo confundas con un token de worker ni de sesión.

<a id="configure-an-integration"></a>

## Configurar una integración

- URL base: `https://YOUR-CENTRAL-HOST:PORT/v1`.
- Clave API: la nueva clave TunasGrid.
- Modelo: ID devuelto por `/v1/models`, ya cargado en un worker utilizable.

Ejemplo con la clave en una variable de entorno; nunca guardes credenciales reales en scripts ni Git:

```bash
curl --cacert /path/to/central.pem \
  https://YOUR-CENTRAL-HOST:PORT/v1/models \
  -H "Authorization: Bearer $TUNASGRID_API_KEY"

curl --cacert /path/to/central.pem \
  https://YOUR-CENTRAL-HOST:PORT/v1/chat/completions \
  -H "Authorization: Bearer $TUNASGRID_API_KEY" \
  -H 'Content-Type: application/json' \
  -d '{"model":"YOUR-LOADED-MODEL-ID","messages":[{"role":"user","content":"Hello"}],"stream":false}'
```

Omite `--cacert` si el cliente HTTP ya confía en el certificado. Nunca desactives la verificación. Se admite streaming reenviando la respuesta del worker. La inactividad no caduca claves API, pero sí se aplica su fecha de expiración. Se conserva la autenticación por token de sesión.

<a id="self-service-rest-endpoints"></a>

## Rutas REST de autoservicio

El usuario administra sus claves después de `POST /auth/login` con autenticación Basic de usuario/contraseña. Usa el **token de sesión**, no una clave API:

| Método | Ruta | Cuerpo |
| --- | --- | --- |
| GET | `/auth/api-keys` | Sin cuerpo; metadatos de las claves del usuario actual |
| POST | `/auth/api-keys` | `{"name":"My integration","expiresInDays":90}` |
| POST | `/auth/api-keys/revoke` | `{"id":"KEY-ID"}` |

La creación devuelve metadatos y el secreto una vez en `key`. El listado devuelve `keys`; los tiempos son milisegundos Unix. El autoservicio siempre usa al propietario autenticado e ignora cualquier usuario solicitado.

Los administradores pueden listar con `/admin/api-keys?username=alice`, crear con POST `/admin/api-keys` y `username`, `name`, `expiresInDays`, y revocar con POST `/admin/api-keys/revoke`, `username` e `id`. Exige sesión de administrador y HTTPS.

<a id="storage-and-revocation"></a>

## Almacenamiento y revocación

El central solo almacena hashes SHA-256 de secretos aleatorios de 256 bits en `<server-data-dir>/api-keys.json`, restringido al propietario. Inclúyelo en copias seguras; se excluye de Git. Los secretos no aparecen en listados ni logs. Hay un límite de 100 claves almacenadas por usuario y 10.000 totales; revoca las caducadas o sin uso para liberar espacio.

Cada petición comprueba caducidad y credenciales del propietario. Revocar, eliminar o deshabilitar al usuario, o cambiar su contraseña impide la autenticación posterior. Recrear un usuario eliminado no reactiva sus claves. Tras cambiar la contraseña, emite claves nuevas. Las peticiones ya aceptadas/en curso no se cancelan retroactivamente.

No hay restricciones de modelo por clave ni nuevas cuotas de uso/facturación. Una clave accede a cualquier modelo del catálogo disponible en el central. Siguen vigentes los límites de peticiones/workers. El tráfico se registra bajo su propietario y no crea ni aparece como sesión de escritorio en Active clients.
