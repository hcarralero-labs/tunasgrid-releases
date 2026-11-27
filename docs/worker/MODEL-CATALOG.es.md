[English](MODEL-CATALOG.md) | [Español](MODEL-CATALOG.es.md)

<a id="model-catalog"></a>

# Catálogo de modelos

La versión incluida es `2026.11.03.1`: veinte modelos de generación de texto, visión y embeddings. El central administra el catálogo; cada worker conserva sus descargas e instancias cargadas. Solo se descarga cuando un administrador solicita la operación para un worker.

<a id="entries"></a>

## Entradas

| ID del catálogo | Modelo | Uso | Descarga total (GiB) |
| --- | --- | --- | ---: |
| `qwen3-17b-q4-k-m` | [Qwen3 1.7B](https://huggingface.co/bartowski/Qwen_Qwen3-1.7B-GGUF) | Generación de texto | 1.19 |
| `qwen3-4b-q4-k-m` | [Qwen3 4B](https://huggingface.co/bartowski/Qwen_Qwen3-4B-GGUF) | Generación de texto | 2.33 |
| `qwen3-8b-q4-k-m` | [Qwen3 8B](https://huggingface.co/Qwen/Qwen3-8B-GGUF) | Generación de texto | 4.68 |
| `phi4-14b-q4-k-m` | [Phi-4 14B](https://huggingface.co/bartowski/phi-4-GGUF) | Generación de texto | 8.43 |
| `gemma3-27b-it-q4-k-m` | [Gemma 3 27B IT](https://huggingface.co/ggml-org/gemma-3-27b-it-GGUF) | Texto + imágenes | 16.21 |
| `qwen3-30b-a3b-q4-k-m` | [Qwen3 30B-A3B](https://huggingface.co/Qwen/Qwen3-30B-A3B-GGUF) | Generación de texto | 17.28 |
| `qwen3-coder-30b-a3b-instruct-q4-k-m` | [Qwen3-Coder 30B-A3B Instruct](https://huggingface.co/ggml-org/Qwen3-Coder-30B-A3B-Instruct-GGUF) | Generación de texto | 16.75 |
| `qwen3-32b-q4-k-m` | [Qwen3 32B](https://huggingface.co/Qwen/Qwen3-32B-GGUF) | Generación de texto | 18.40 |
| `llama33-70b-instruct-q4-k-m` | [Llama 3.3 70B Instruct](https://huggingface.co/unsloth/Llama-3.3-70B-Instruct-GGUF) | Generación de texto | 39.60 |
| `qwen3-embedding-06b-q8-0` | [Qwen3 Embedding 0.6B](https://huggingface.co/Qwen/Qwen3-Embedding-0.6B-GGUF) | Embeddings | 0.60 |
| `smolvlm2-22b-instruct-q4-k-m` | [SmolVLM2 2.2B Instruct](https://huggingface.co/ggml-org/SmolVLM2-2.2B-Instruct-GGUF) | Texto + imágenes | 1.85 |
| `qwen25-vl-3b-instruct-q4-k-m` | [Qwen2.5-VL 3B Instruct](https://huggingface.co/ggml-org/Qwen2.5-VL-3B-Instruct-GGUF) | Texto + imágenes | 3.04 |
| `qwen25-vl-7b-instruct-q4-k-m` | [Qwen2.5-VL 7B Instruct](https://huggingface.co/ggml-org/Qwen2.5-VL-7B-Instruct-GGUF) | Texto + imágenes | 5.62 |
| `gemma3-4b-it-q4-k-m` | [Gemma 3 4B IT](https://huggingface.co/ggml-org/gemma-3-4b-it-GGUF) | Texto + imágenes | 3.11 |
| `gemma3-12b-it-q4-k-m` | [Gemma 3 12B IT](https://huggingface.co/ggml-org/gemma-3-12b-it-GGUF) | Texto + imágenes | 7.59 |
| `qwen3-14b-q4-k-m` | [Qwen3 14B](https://huggingface.co/Qwen/Qwen3-14B-GGUF) | Generación de texto | 8.38 |
| `qwen25-coder-7b-instruct-q4-k-m` | [Qwen2.5 Coder 7B Instruct](https://huggingface.co/bartowski/Qwen2.5-Coder-7B-Instruct-GGUF) | Generación de texto | 4.36 |
| `qwen25-coder-32b-instruct-q4-k-m` | [Qwen2.5 Coder 32B Instruct](https://huggingface.co/bartowski/Qwen2.5-Coder-32B-Instruct-GGUF) | Generación de texto | 18.49 |
| `qwen3-embedding-4b-q8-0` | [Qwen3 Embedding 4B](https://huggingface.co/Qwen/Qwen3-Embedding-4B-GGUF) | Embeddings | 3.99 |
| `qwen3-embedding-8b-q8-0` | [Qwen3 Embedding 8B](https://huggingface.co/Qwen/Qwen3-Embedding-8B-GGUF) | Embeddings | 7.49 |


<a id="format-and-compatibility"></a>

## Formato y compatibilidad

El esquema 2 conserva los campos principales (`repoId`, `revision`, `fileName`, `sizeBytes`, `sha256`, `downloadUrl`). Los modelos de visión añaden `projector` con los mismos metadatos fijados. `totalSizeBytes` incluye ambos archivos. Las revisiones son commits inmutables y los SHA-256 provienen de metadatos LFS de Hugging Face. Las URL se derivan del repositorio/revisión/nombre; una URL suministrada no puede redirigir credenciales a otro host.

Las aplicaciones actualizadas admiten esquema 1. Actualiza juntos central, worker, administrador y cliente antes del esquema 2: las versiones anteriores no entienden proyectores ni selección de embeddings.

Cada modelo tiene `loadMode` (`generation` o `embedding`). Embeddings usa `pooling: last`; sus dimensiones son informativas. Las estimaciones de hardware suponen un modelo y una petición con contexto de 4096 tokens; son planificación, no mínimos medidos ni límites impuestos. GPU supone descarga completa de modelo/proyector y CPU supone inferencia solo CPU. Imágenes, contexto y concurrencia alteran la memoria. El catálogo no cambia opciones GPU/contexto del worker.

Se conservan los ID y archivos fijados de Qwen3 1.7B, Qwen3 4B y Qwen2.5 Coder 7B. El ID histórico `qwen3-17b-q4-k-m` significa **1.7B**, no 17B. Otras entradas del catálogo anterior específico del escritorio quedan fuera de los veinte aprobados; sus descargas no se eliminan automáticamente.

<a id="existing-installations"></a>

## Instalaciones existentes

El recurso incluido inicializa directorios nuevos. No sobrescribe el catálogo central que ya administra el usuario.

1. Termina operaciones y peticiones y detén central y workers.
2. Respalda el catálogo seleccionado mediante `--catalog` / `catalog`; por defecto `<central-data-dir>/models-catalog.json`.
3. Combina las entradas personalizadas o reemplaza el archivo por `tunasgrid-server/src/main/resources/models-catalog.json` del código fuente. Los paquetes contienen el mismo archivo en `config/models-catalog.json`. Cópialo al directorio de datos central antes de editar.
4. Reinicia central y workers. Los workers reciben el catálogo automáticamente. Conserva repositorios separados y no reemplaces manualmente sus cachés de catálogo.

No sobrescribas un catálogo personalizado sin respaldo. Conservar `qwen3-4b-q4-k-m` mantiene la configuración del modelo predeterminado.

<a id="vision-and-embeddings"></a>

## Visión y embeddings

Descarga/verificación de visión procesa juntos GGUF y proyector. El estado instalado exige ambos archivos con tamaños previstos; Verify comprueba ambos SHA-256. Se preparan y validan los archivos antes de publicarlos. El worker entrega el proyector al runtime al cargar.

Usa partes de contenido de imagen en `/v1/chat/completions`. Valida la visión en el hardware de destino. El traductor Responses 5.1.0 no conserva imágenes: usa Chat Completions. El cuerpo admite 1 MiB, incluido base64; el cliente Swing solo acepta texto.

Manager preselecciona el modo del catálogo. Embeddings usa ese modo y pooling del último token para `/v1/embeddings`. El chat muestra modelos de generación cargados; embeddings sigue disponible por API. Para consultas Qwen con instrucciones, sigue el formato de la ficha del modelo original.

Un repositorio público de cuantización no elimina obligaciones de la licencia original. Revisa `licenseUrl`; se necesita token Hugging Face si hay restricciones. `gated` describe el acceso al repositorio de descarga elegido.

La validación cubre metadatos y archivos, no certifica calidad, memoria medida ni carga correcta de todos los modelos. Los paquetes no incluyen pesos.

Consulta [hardware del worker y estimaciones](HARDWARE.es.md) para los indicadores de Catalog.
