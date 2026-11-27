[English](HARDWARE.md) | [Español](HARDWARE.es.md)

# Worker hardware and model resource estimates

Server Manager's Catalog tab assesses each model against the selected worker. The worker samples resources in the background approximately every five seconds. Load, unload and file operations request another sample; allocation changes invalidate older samples. Request threads read cached snapshots and never wait for a GPU command.

## Information shown

The worker reports operating system, architecture, JVM-available logical CPU count, physical RAM total/available, packaged native backend, configured context and detected NVIDIA devices with total/free VRAM. Server Manager shows free/total RAM and GPU VRAM beside the worker selector. Hover over that summary for device names, CPU count, memory source and backend information.

The worker's authenticated `/admin/status` includes `hardware` and an `assessment` per model. Central forwards the selected worker's assessment to Server Manager and includes hardware in its administrator worker inventory. Existing TLS and service-token authorization protect these fields; clients do not connect directly to workers.

## Resource fit column

| Appearance | Meaning |
| --- | --- |
| Green, CPU/GPU estimate | At least one assessed route meets the catalog's recommended memory estimate |
| Amber, tight | An assessed route meets its estimated minimum, but not its recommendation |
| Red, Low memory | Neither assessed route meets its minimum; unavailable acceleration cannot provide an alternative |
| Gray, Unknown | Missing/stale telemetry, missing requirements, unknown backend or ambiguous GPU selection |
| Blue, Loaded | Already resident; current free memory excludes this model's allocations |
| Amber, At capacity / File operation | A resident-model slot or a file operation currently prevents loading |
| Gray, Disabled | Disabled catalog entry |

Hover over Resource fit for CPU/GPU checks separately, available memory and minimum/recommended thresholds. Text labels accompany colors and the column supports sorting. Changing workers or losing the connection clears old estimates immediately.

These assessments are advisory. They do not hard-disable loading based on memory estimates. Existing installed-file, model-slot, authorization and native allocation checks still apply. Select GPU layers in the Load dialog to use GPU acceleration; a GPU estimate does not change the worker's settings automatically.

## Memory interpretation

Linux uses `MemAvailable`, including reclaimable memory, and applies readable cgroup v1/v2 limits and usage, including ancestor limits. Other systems use the Java operating-system memory interface. Unsupported measurements remain unknown. RAM and VRAM from existing models and other applications are already reflected in available memory; they are not subtracted twice. Swap is not counted as usable RAM.

Requirements come from each catalog entry's `hardware` object. Units GiB/MiB and decimal GB/MB are supported. Main model and projector sizes form an additional lower bound for CPU-only or full GPU offload. A context larger than the catalog's recommended context makes an otherwise passing estimate unknown, because additional KV/cache memory has not been modeled.

Estimates assume one additional model/request with sufficient host RAM for GPU inference. Image dimensions, batch sizes, concurrency, memory fragmentation and model/backend compatibility can still prevent loading. Partial CPU/GPU offload is not estimated. A red full-offload result does not rule out a manually tuned partial-offload configuration.

## GPU support

NVIDIA VRAM is queried with `nvidia-smi` on Linux and Windows, with a two-second timeout and bounded output. It must be available through PATH or a standard Windows driver location. No management commands or driver changes are made. A failed query, unsupported value or unavailable tool produces unknown telemetry.

The Maven CPU/CUDA/SYCL/Vulkan profile records the packaged backend in `native-backend.properties`. CPU packages do not advertise GPU loading merely because a graphics card was detected. SYCL/Vulkan workers report their backend with unknown GPU memory telemetry, preserving manual GPU loading. They do not use NVIDIA readings to estimate memory on a different backend. AMD/Intel/Apple GPU telemetry and backend overrides supplied outside the build profile are not assessed.

Only an unambiguous single visible NVIDIA GPU is assessed. VRAM from multiple cards is never added together. On a machine with multiple GPUs, a single GPU UUID in `CUDA_VISIBLE_DEVICES` identifies the device for both the worker and the assessment. Numeric CUDA indices on multi-GPU hosts can have a different order from `nvidia-smi`, so those selections remain unknown. All detected NVIDIA devices are still shown in the summary tooltip. Native multi-GPU loading is not disabled by an unknown estimate.

The worker uses a monotonic sample age. Central adds its own cache age before forwarding results, avoiding dependence on synchronized host clocks. Samples older than 15 seconds and offline-worker assessments are not displayed as current fits.

## Deployment and checks

Rebuild/restart the worker, central server and Server Manager together. Older workers remain manageable, with Unknown resource assessments. Build GPU workers with `cuda`, `sycl` or `vulkan` on Linux and `cuda-windows`, `sycl-windows` or `vulkan-windows` on Windows. SYCL uses FP16 accumulation on Linux. See the platform packaging guides for driver and runtime requirements.

Focused checks can be run locally after building the CPU worker and Server Manager:

```bash
JAVA_HOME=/path/to/jdk-21 bash checks/hardware.sh
```

They cover thresholds, missing/stale telemetry, GPU visibility, CPU packages on GPU hosts, container limits, projector memory, context changes and Swing rendering/sorting. They do not load model weights or certify native inference on Windows/CUDA hardware.

Telemetry references: [Java operating-system interface](https://docs.oracle.com/en/java/javase/21/docs/api/jdk.management/com/sun/management/OperatingSystemMXBean.html), [NVIDIA queries](https://docs.nvidia.com/deploy/nvidia-smi/index.html), [Linux cgroup v2](https://docs.kernel.org/admin-guide/cgroup-v2.html).
