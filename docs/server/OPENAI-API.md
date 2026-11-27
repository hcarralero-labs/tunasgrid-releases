[English](OPENAI-API.md) | [Español](OPENAI-API.es.md)

# Embedded API route coverage

TunasGrid proxies every handler registered by the **llama-platform 5.1.0 OpenAiCompatServer** bundled with the worker. The route inventory was read from the installed dependency's source JAR. This does not imply support for endpoints absent from that version, such as audio or file APIs.

## OpenAI REST endpoints in version 5.1.0

| Method | Route | Purpose |
| --- | --- | --- |
| GET | `/v1/models` | List available loaded models |
| POST | `/v1/chat/completions` | Chat completion, including SSE streaming |
| POST | `/v1/completions` | Text completion, including SSE streaming |
| POST | `/v1/responses` | Create a response, including SSE streaming |
| POST | `/v1/embeddings` | Create embeddings with a compatible model loaded in embedding mode |

These endpoints are exposed through both central and worker routing. User applications should connect to central with their user API key. The embedded Responses handler translates requests to chat completion internally; it is not a complete implementation of OpenAI's hosted Responses service. Version 5.1.0 does not register response retrieval, deletion, cancellation, input-item listing, or conversation endpoints. TunasGrid does not advertise these unsupported operations.

`GET /v1/models/{id}` is a TunasGrid metadata extension. Reranking, infill, Anthropic Messages and Ollama routes below are additional compatibility APIs, not OpenAI REST endpoints.

Example (use a model ID returned by `GET /v1/models`):

```bash
curl "$TUNASGRID_URL/v1/responses" \
  -H "Authorization: Bearer $TUNASGRID_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{"model":"your-loaded-model-id","input":"Say hello","stream":true}'
```

## Complete embedded route inventory

| Method | Canonical route | Additional aliases |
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
| GET | `/metrics` | Administrator session required on central |
| GET | `/slots` | Administrator session required on central |
| GET | `/api/version` | Ollama-compatible version |
| GET | `/api/tags` | Ollama model discovery |
| POST | `/api/show` | Ollama model information |
| POST | `/api/chat` | Ollama chat |
| POST | `/api/generate` | Ollama generation |
| GET | `/health` | Existing authenticated grid/worker health |
| GET | `/inference/health` | Native embedded `/health` for the selected loaded model |

TunasGrid also retains `/v1/models/{id}` and the legacy `/v1/generate` adapter. No generic arbitrary-path proxy is enabled.

## Routing and authentication

Use central's HTTPS listener, default port 8080, with `Authorization: Bearer <user-api-key>` or a session token. API keys allow the inference, model discovery, props, version and health routes above, but never metrics, slots or administration. Metrics and slots require an administrator session. Worker HTTPS defaults to port 8081 and requires its Central → Worker token on every route. Authentication remains required even for routes that are public in the embedded server. Clients that send only `x-api-key` must be configured to send a Bearer header. Browser CORS is not enabled.

POST requests select a loaded model using the JSON `model` field, falling back to the configured default. Model-specific GET requests (`props`, `metrics`, `slots`, `api/version`, `inference/health`) accept `?model=CATALOG-ID`; without it the default must be loaded. Diagnostics represent one worker's selected model instance, not aggregated grid-wide statistics. Central selects a ready worker using its existing load balancing policy.

`/v1/models`, `/models` and `/api/tags` aggregate currently available models at central, and loaded models at a worker. Downloaded-only models are not advertised. Grid `/health` works without a loaded model; `/inference/health` preserves the native embedded health response. This separate path avoids breaking worker identity checks and existing clients.

JSON, SSE and Ollama NDJSON response bodies and content types are forwarded without conversion, except the existing legacy `/v1/generate` adapter. Endpoint capabilities and request validation remain those of the embedded server and the selected model. The request-size limit is 8 MiB for chat completions and 1 MiB for other requests.

Authenticated `GET /health` includes `chatMedia`, a map from loaded chat model IDs to supported input types (`image`, `audio` and `video`), and `maxChatRequestBytes`. The central server routes chat requests containing `image_url`, `input_audio` or `input_video` content parts to workers that can handle those inputs. Clients can use base64 data URLs for images and raw base64 data with a format field for audio and video.

## Embeddings and reranking

Load a compatible model explicitly with the appropriate mode. Server Manager's Load dialog offers `generation`, `embedding` and `reranking`. Alternatively, use an administrator session:

```json
{"worker":"worker-a","model":"your-embedding-model","gpuLayers":0,"mode":"embedding"}
```

POST this body to `/v1/models/load`. For reranking choose `"mode":"reranking"`; this enables embeddings with RANK pooling. `generation` is the default. Changing a loaded model's mode requires unloading first. These flags cannot turn a generation-only model into a compatible embedding/reranking model. Model weights must be present and enabled in the catalog. Workers start empty; modes are chosen each time models are loaded. Worker health reports modes for loaded models.

## Remote access

After TLS setup, launch central with `--host 0.0.0.0` or a specific reachable interface address if remote connections are needed. Connect using a certificate-matching hostname/IP, never `0.0.0.0`. Default binding remains loopback. Keep worker ports internal; only central needs to be reachable by users. TLS, user API keys, network/firewall configuration and backend model compatibility are still required. This update does not configure public DNS or launch services.
