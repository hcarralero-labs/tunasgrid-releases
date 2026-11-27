[English](MODEL-CATALOG.md) | [Español](MODEL-CATALOG.es.md)

# Model catalog

The bundled catalog version is `2026.11.03.1`: 20 models covering text generation, vision and embeddings. Central administers the catalog; each worker owns its downloaded files and loaded instances. Models are downloaded only when an administrator requests a download for a worker.

## Entries

| Catalog ID | Model | Use | Total download (GiB) |
| --- | --- | --- | ---: |
| `qwen3-17b-q4-k-m` | [Qwen3 1.7B](https://huggingface.co/bartowski/Qwen_Qwen3-1.7B-GGUF) | Text generation | 1.19 |
| `qwen3-4b-q4-k-m` | [Qwen3 4B](https://huggingface.co/bartowski/Qwen_Qwen3-4B-GGUF) | Text generation | 2.33 |
| `qwen3-8b-q4-k-m` | [Qwen3 8B](https://huggingface.co/Qwen/Qwen3-8B-GGUF) | Text generation | 4.68 |
| `phi4-14b-q4-k-m` | [Phi-4 14B](https://huggingface.co/bartowski/phi-4-GGUF) | Text generation | 8.43 |
| `gemma3-27b-it-q4-k-m` | [Gemma 3 27B IT](https://huggingface.co/ggml-org/gemma-3-27b-it-GGUF) | Text + images | 16.21 |
| `qwen3-30b-a3b-q4-k-m` | [Qwen3 30B-A3B](https://huggingface.co/Qwen/Qwen3-30B-A3B-GGUF) | Text generation | 17.28 |
| `qwen3-coder-30b-a3b-instruct-q4-k-m` | [Qwen3-Coder 30B-A3B Instruct](https://huggingface.co/ggml-org/Qwen3-Coder-30B-A3B-Instruct-GGUF) | Text generation | 16.75 |
| `qwen3-32b-q4-k-m` | [Qwen3 32B](https://huggingface.co/Qwen/Qwen3-32B-GGUF) | Text generation | 18.40 |
| `llama33-70b-instruct-q4-k-m` | [Llama 3.3 70B Instruct](https://huggingface.co/unsloth/Llama-3.3-70B-Instruct-GGUF) | Text generation | 39.60 |
| `qwen3-embedding-06b-q8-0` | [Qwen3 Embedding 0.6B](https://huggingface.co/Qwen/Qwen3-Embedding-0.6B-GGUF) | Embeddings | 0.60 |
| `smolvlm2-22b-instruct-q4-k-m` | [SmolVLM2 2.2B Instruct](https://huggingface.co/ggml-org/SmolVLM2-2.2B-Instruct-GGUF) | Text + images | 1.85 |
| `qwen25-vl-3b-instruct-q4-k-m` | [Qwen2.5-VL 3B Instruct](https://huggingface.co/ggml-org/Qwen2.5-VL-3B-Instruct-GGUF) | Text + images | 3.04 |
| `qwen25-vl-7b-instruct-q4-k-m` | [Qwen2.5-VL 7B Instruct](https://huggingface.co/ggml-org/Qwen2.5-VL-7B-Instruct-GGUF) | Text + images | 5.62 |
| `gemma3-4b-it-q4-k-m` | [Gemma 3 4B IT](https://huggingface.co/ggml-org/gemma-3-4b-it-GGUF) | Text + images | 3.11 |
| `gemma3-12b-it-q4-k-m` | [Gemma 3 12B IT](https://huggingface.co/ggml-org/gemma-3-12b-it-GGUF) | Text + images | 7.59 |
| `qwen3-14b-q4-k-m` | [Qwen3 14B](https://huggingface.co/Qwen/Qwen3-14B-GGUF) | Text generation | 8.38 |
| `qwen25-coder-7b-instruct-q4-k-m` | [Qwen2.5 Coder 7B Instruct](https://huggingface.co/bartowski/Qwen2.5-Coder-7B-Instruct-GGUF) | Text generation | 4.36 |
| `qwen25-coder-32b-instruct-q4-k-m` | [Qwen2.5 Coder 32B Instruct](https://huggingface.co/bartowski/Qwen2.5-Coder-32B-Instruct-GGUF) | Text generation | 18.49 |
| `qwen3-embedding-4b-q8-0` | [Qwen3 Embedding 4B](https://huggingface.co/Qwen/Qwen3-Embedding-4B-GGUF) | Embeddings | 3.99 |
| `qwen3-embedding-8b-q8-0` | [Qwen3 Embedding 8B](https://huggingface.co/Qwen/Qwen3-Embedding-8B-GGUF) | Embeddings | 7.49 |

## Format and compatibility

Schema 2 retains the existing top-level main-file fields (`repoId`, `revision`, `fileName`, `sizeBytes`, `sha256`, `downloadUrl`). Vision models also have a `projector` object with the same pinned artifact metadata. `totalSizeBytes` includes both artifacts. Revisions are immutable commit IDs and SHA-256 values come from Hugging Face LFS metadata. Download URLs are derived from repository/revision/filename; a supplied URL cannot redirect credentials to another host.

The updated applications accept schema 1 catalogs. Deploy the updated central, worker, manager and client together before using schema 2: older applications do not understand projector dependencies or embedding selection.

Each model has `loadMode` (`generation` or `embedding`). Embeddings use `pooling: last`; embedding dimensions are informational model metadata. Hardware estimates describe one model and one request at a 4096-token context. They are planning estimates, not measured minimums or enforced limits. GPU values assume full model/projector offloading; CPU values describe CPU-only inference. Images, context length and concurrency change memory use. Catalog recommendations do not override worker GPU/context settings.

The existing Qwen3 1.7B, Qwen3 4B and Qwen2.5 Coder 7B IDs and main-file pins are preserved. The historical `qwen3-17b-q4-k-m` ID denotes **1.7B**, not 17B. Other entries from the earlier desktop-specific catalog are not in the approved twenty-model selection; their downloaded files are not automatically deleted.

## Existing installations

The bundled resource initializes a new data directory. It does not overwrite a central catalog that an administrator already maintains.

1. Stop central and workers after finishing file operations and requests.
2. Back up the central catalog selected by `--catalog` / `catalog` in its configuration. The default is `<central-data-dir>/models-catalog.json`.
3. Merge your custom entries with the new catalog, or replace that file with `tunasgrid-server/src/main/resources/models-catalog.json` from the source tree. Release packages include the same file as `config/models-catalog.json`. Copy it into the central data directory before editing it.
4. Restart central and workers. Workers receive the central catalog automatically. Keep worker repositories separate; do not manually replace worker catalog caches.

Do not overwrite a customized catalog without keeping its backup. Keeping the default `qwen3-4b-q4-k-m` ID preserves the default-model configuration.

## Vision and embeddings

Downloading/verifying a vision entry handles its main GGUF and matching projector together. Installed status requires both files with their expected sizes; Verify checks both SHA-256 values. Downloads stage and validate new artifacts before publishing them. The worker supplies the projector to the native runtime when loading.

Use image content parts with `/v1/chat/completions` for vision. Vision support still requires runtime validation on the deployment hardware. The 5.1.0 Responses translator does not preserve image content, so use Chat Completions for image requests. The current request body limit is 1 MiB, including base64 data; the Swing chat client currently accepts text only.

Server Manager preselects the catalog's load mode. Embedding entries default to embedding mode and last-token pooling, then serve `/v1/embeddings`. The chat client displays loaded generation models; embeddings remain available through the API. For instruction-aware Qwen embeddings, format queries using the upstream model card's instructions.

Public access to a quantization repository does not remove the original model's license obligations. Review `licenseUrl` before downloading; a Hugging Face token is needed if access restrictions require it. The catalog's `gated` flag describes access to the selected download repository.

Validation covers catalog metadata and artifact handling; it does not certify inference quality, measured memory requirements, or successful loading of every model. No model weights are included in application packages.

See [worker hardware reporting and resource-fit estimates](HARDWARE.md) for the Catalog table indicators.
