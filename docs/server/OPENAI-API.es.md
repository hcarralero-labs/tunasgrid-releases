[English](OPENAI-API.md) | [Español](OPENAI-API.es.md)

<a id="embedded-api-route-coverage"></a>

# Rutas de la API integrada

TunasGrid reenvía todos los handlers registrados por **llama-platform 5.1.0 OpenAiCompatServer** incluido en el worker. El inventario procede del JAR de fuentes instalado. No implica compatibilidad con rutas ausentes de esa versión, como audio o archivos.

<a id="openai-rest-endpoints-in-version-510"></a>

## Rutas REST OpenAI en 5.1.0

| Método | Ruta | Finalidad |
| --- | --- | --- |
| GET | `/v1/models` | Modelos cargados disponibles |
| POST | `/v1/chat/completions` | Chat, incluido streaming SSE |
| POST | `/v1/completions` | Completado de texto, incluido SSE |
| POST | `/v1/responses` | Crear respuesta, incluido SSE |
| POST | `/v1/embeddings` | Embeddings con un modelo compatible en modo embedding |

Se exponen en el central y worker. Las aplicaciones de usuario deben conectar al central con su clave API. Responses traduce a chat internamente y no implementa todo el servicio Responses alojado de OpenAI. 5.1.0 no registra consulta, eliminación, cancelación o listado de entradas de respuestas ni rutas de conversaciones. TunasGrid no anuncia esas operaciones.

`GET /v1/models/{id}` es una extensión de metadatos de TunasGrid. Reranking, infill, Anthropic Messages y Ollama son API adicionales, no rutas REST OpenAI.

Ejemplo con un ID de `GET /v1/models`:

```bash
curl "$TUNASGRID_URL/v1/responses" \
  -H "Authorization: Bearer $TUNASGRID_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{"model":"your-loaded-model-id","input":"Say hello","stream":true}'
```

<a id="complete-embedded-route-inventory"></a>

## Inventario completo integrado

| Método | Ruta canónica | Alias adicionales |
| --- | --- | --- |
| POST | `/v1/chat/completions` | `/chat/completions` |
| POST | `/v1/completions` | `/completions` |
| POST | `/v1/responses` | `/responses` |
| POST | `/v1/embeddings` | `/embeddings` |
| POST | `/v1/rerank` | `/rerank`, `/reranking` |
| POST | `/infill` | `/v1/infill` |
| POST | `/v1/messages` | `/messages` (Anthropic Messages) |
| GET | `/v1/models` | `/models` |
| GET | `/props` | — |
| GET | `/metrics` | Exige sesión de administrador en el central |
| GET | `/slots` | Exige sesión de administrador en el central |
| GET | `/api/version` | Versión compatible con Ollama |
| GET | `/api/tags` | Descubrimiento de modelos Ollama |
| POST | `/api/show` | Información de modelo Ollama |
| POST | `/api/chat` | Chat Ollama |
| POST | `/api/generate` | Generación Ollama |
| GET | `/health` | Salud autenticada existente del grid/worker |
| GET | `/inference/health` | `/health` nativo para el modelo cargado seleccionado |

También se conservan `/v1/models/{id}` y el adaptador anterior `/v1/generate`. No hay proxy genérico de rutas arbitrarias.

<a id="routing-and-authentication"></a>

## Encaminamiento y autenticación

Usa HTTPS del central, puerto predeterminado 8080, con `Authorization: Bearer <user-api-key>` o token de sesión. Las claves API permiten inferencia, descubrimiento, props, versión y salud, nunca métricas, slots ni administración. Métricas/slots exigen sesión de administrador. El worker usa HTTPS 8081 y exige su token Central → Worker en todas las rutas, incluso las públicas del servidor integrado. Los clientes que solo envían `x-api-key` deben enviar Bearer. No se habilita CORS.

POST selecciona modelo cargado mediante `model` JSON o el predeterminado. GET específicos (`props`, `metrics`, `slots`, `api/version`, `inference/health`) aceptan `?model=CATALOG-ID`; sin él debe estar cargado el predeterminado. El diagnóstico corresponde a una instancia seleccionada, no agrega todo el grid. El central elige un worker listo con su política existente.

`/v1/models`, `/models`, `/api/tags` agregan modelos disponibles en el central y cargados en el worker. No anuncian modelos solo descargados. `/health` del grid funciona sin modelo cargado; `/inference/health` conserva la respuesta nativa. Separarlas mantiene comprobaciones de identidad y clientes existentes.

JSON, SSE y NDJSON Ollama se reenvían con sus tipos de contenido sin conversión, salvo el adaptador `/v1/generate`. Las capacidades/validación son las del servidor integrado y modelo seleccionado. El límite es 8 MiB para chat completions y 1 MiB para otras peticiones.

`GET /health` autenticado incluye `chatMedia`, que relaciona ID de modelos de chat cargados con entradas admitidas (`image`, `audio`, `video`), y `maxChatRequestBytes`. El central encamina contenido `image_url`, `input_audio`, `input_video` a workers compatibles. Los clientes pueden enviar imágenes como URL de datos base64 y audio/vídeo como base64 con campo de formato.

<a id="embeddings-and-reranking"></a>

## Embeddings y reranking

Carga explícitamente un modelo compatible en su modo. Load de Manager ofrece `generation`, `embedding`, `reranking`. También puedes usar una sesión de administrador:

```json
{"worker":"worker-a","model":"your-embedding-model","gpuLayers":0,"mode":"embedding"}
```

Envía el cuerpo a `/v1/models/load`. Para reranking elige `"mode":"reranking"`, que habilita embeddings con pooling RANK. `generation` es el predeterminado. Descarga de memoria antes de cambiar modo. Las opciones no convierten un modelo solo de generación en compatible. Los pesos deben existir y estar habilitados en el catálogo. Los workers inician vacíos y el modo se elige en cada carga; su salud informa de los modos cargados.

<a id="remote-access"></a>

## Acceso remoto

Después de TLS, inicia el central con `--host 0.0.0.0` o una interfaz accesible si necesitas acceso remoto. Conecta por nombre/IP coincidente con el certificado, nunca `0.0.0.0`. Loopback sigue siendo predeterminado. Mantén privados los puertos de workers; solo el central necesita acceso de usuarios. Se requieren TLS, claves API, red/firewall y modelo/backend compatibles. Esto no configura DNS público ni inicia servicios.
