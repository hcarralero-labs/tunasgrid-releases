[English](HARDWARE.md) | [Español](HARDWARE.es.md)

<a id="worker-hardware-and-model-resource-estimates"></a>

# Hardware del worker y estimación de recursos de modelos

Catalog de Server Manager evalúa cada modelo frente al worker seleccionado. El worker muestrea recursos en segundo plano aproximadamente cada cinco segundos. Carga, descarga de memoria y operaciones de archivos solicitan otra muestra; los cambios de asignación invalidan muestras anteriores. Las peticiones leen datos en caché y nunca esperan un comando GPU.

<a id="information-shown"></a>

## Información mostrada

Se informa de sistema, arquitectura, CPU lógicas disponibles para JVM, RAM física total/disponible, backend nativo del paquete, contexto y dispositivos NVIDIA con VRAM total/libre. Manager muestra RAM y VRAM libres/totales junto al selector. Al pasar el cursor se ven dispositivos, CPU, fuente de memoria y backend.

`/admin/status` autenticado del worker incluye `hardware` y una `assessment` por modelo. El central reenvía la evaluación del worker seleccionado e incluye hardware en su inventario administrativo. TLS y tokens de servicio protegen los campos; los clientes no conectan directamente a workers.

<a id="resource-fit-column"></a>

## Columna Resource fit

| Aspecto | Significado |
| --- | --- |
| Verde, estimación CPU/GPU | Alguna ruta evaluada satisface la memoria recomendada del catálogo |
| Ámbar, ajustado | Satisface el mínimo estimado, pero no la recomendación |
| Rojo, Low memory | Ninguna ruta evaluada satisface el mínimo; la aceleración no disponible no ofrece alternativa |
| Gris, Unknown | Telemetría/requisitos ausentes o antiguos, backend desconocido o GPU ambigua |
| Azul, Loaded | Ya está en memoria; la memoria libre excluye sus asignaciones |
| Ámbar, At capacity / File operation | No hay slot libre o una operación de archivos impide la carga |
| Gris, Disabled | Entrada deshabilitada del catálogo |

Al pasar el cursor se separan CPU/GPU, memoria disponible y umbrales mínimos/recomendados. Hay etiquetas además de colores y se admite ordenar. Cambiar de worker o perder conexión elimina las estimaciones anteriores inmediatamente.

Las evaluaciones son orientativas y no bloquean la carga por memoria. Siguen aplicándose archivos instalados, slots, autorización y asignación nativa. Selecciona capas GPU en Load para activar la aceleración; la estimación no cambia las opciones del worker.

<a id="memory-interpretation"></a>

## Interpretación de memoria

Linux usa `MemAvailable`, incluida memoria recuperable, y aplica límites/uso cgroup v1/v2 legibles, incluidos ancestros. Otros sistemas usan la interfaz de memoria del sistema operativo de Java. Las mediciones no admitidas quedan desconocidas. Los modelos y otras aplicaciones ya se reflejan en memoria disponible: no se restan otra vez. No se considera swap como RAM utilizable.

Los requisitos vienen de `hardware` en cada modelo. Se admiten GiB/MiB y GB/MB decimales. Los tamaños de modelo y proyector añaden un mínimo para CPU o descarga completa a GPU. Un contexto mayor al recomendado convierte un resultado favorable en desconocido, porque no se ha modelado la memoria KV/caché adicional.

Se supone un modelo/petición adicional y RAM suficiente para inferencia GPU. Dimensiones de imágenes, lotes, concurrencia, fragmentación y compatibilidad de modelo/backend pueden impedir cargar. No se estima reparto parcial CPU/GPU. Un resultado rojo de descarga completa no descarta un ajuste manual de descarga parcial.

<a id="gpu-support"></a>

## Compatibilidad GPU

Se consulta VRAM NVIDIA con `nvidia-smi` en Linux/Windows, con dos segundos de espera y salida limitada. Debe estar en PATH o en una ubicación estándar del controlador Windows. No se administran ni modifican controladores. Un fallo, valor no admitido o herramienta ausente deja telemetría desconocida.

El perfil Maven CPU/CUDA/SYCL/Vulkan registra el backend en `native-backend.properties`. Detectar una GPU no habilita carga GPU en paquetes CPU. Los workers SYCL/Vulkan indican backend y memoria GPU desconocida, conservando la carga GPU manual. No usan lecturas NVIDIA para estimar otro backend. No se evalúa telemetría AMD/Intel/Apple ni cambios de backend externos al perfil.

Solo se evalúa una NVIDIA visible inequívoca; nunca se suma VRAM de varias tarjetas. En equipos con varias GPU, un UUID único en `CUDA_VISIBLE_DEVICES` identifica el dispositivo para worker y evaluación. Los índices numéricos CUDA pueden tener otro orden que `nvidia-smi` y quedan desconocidos. El tooltip muestra todos los dispositivos detectados. Una estimación desconocida no deshabilita la carga multigpu nativa.

El worker calcula antigüedad con reloj monotónico. El central suma la edad de su caché al reenviar, sin depender de relojes sincronizados. Muestras mayores de 15 segundos y evaluaciones de workers desconectados no se muestran como actuales.

<a id="deployment-and-checks"></a>

## Despliegue y comprobaciones

Recompila/reinicia juntos worker, central y Manager. Los workers antiguos siguen administrables con evaluación Unknown. Compila variantes GPU con `cuda`, `sycl` o `vulkan` en Linux y `cuda-windows`, `sycl-windows` o `vulkan-windows` en Windows. SYCL Linux usa acumulación FP16. Consulta requisitos de runtime/controlador en las guías de plataforma.

Tras compilar el worker CPU y Manager, ejecuta las comprobaciones locales:

```bash
JAVA_HOME=/path/to/jdk-21 bash checks/hardware.sh
```

Cubren umbrales, telemetría ausente/antigua, visibilidad GPU, paquetes CPU en equipos GPU, límites de contenedor, proyector, contexto y renderizado/ordenación Swing. No cargan modelos ni certifican inferencia nativa Windows/CUDA.

Referencias: [Interfaz del sistema operativo Java](https://docs.oracle.com/en/java/javase/21/docs/api/jdk.management/com/sun/management/OperatingSystemMXBean.html), [consultas NVIDIA](https://docs.nvidia.com/deploy/nvidia-smi/index.html), [cgroup v2 Linux](https://docs.kernel.org/admin-guide/cgroup-v2.html).
