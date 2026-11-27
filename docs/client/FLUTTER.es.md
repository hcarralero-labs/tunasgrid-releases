[English](FLUTTER.md) | [Español](FLUTTER.es.md)

<a id="tunasgrid-flutter-client"></a>

# Cliente Flutter de TunasGrid

Cliente Linux/Windows para el central. Chat usa modelos de generación cargados. El banco de pruebas API envía JSON y permite utilizar programas y funciones locales en una petición posterior.

<a id="build-and-launch"></a>

## Compilar e iniciar

Usa Flutter 3.38+ y herramientas de escritorio de la plataforma. Linux necesita Clang, CMake, Ninja, pkg-config, cabeceras GTK 3, `libmpv-dev`, `libepoxy-dev`. La reproducción usa libmpv del sistema (`libmpv2` en Ubuntu 24.04). Windows necesita Visual Studio con **Desktop development with C++**. Desde este directorio:

Linux:

```bash
flutter pub get
flutter build linux --release
./build/linux/x64/release/bundle/tunasgrid_client --server-url https://grid.example:8080
```

Windows PowerShell x64:

```powershell
flutter pub get
flutter build windows --release
.\build\windows\x64\runner\Release\tunasgrid_client.exe --server-url https://grid.example:8080
```

Conserva juntos ejecutable y archivos de salida. Para desarrollar usa `flutter run -d linux` o `flutter run -d windows`.

<a id="connect-and-chat"></a>

## Conectar y conversar

1. En **Connect**, introduce URL HTTPS central e inicia sesión con cuenta TunasGrid o clave API. Para CA privada/autofirmado usa primero **Import TLS certificate**: elige PEM público y confirma SHA-256 con el administrador. La URL debe usar nombre/IP del certificado.
2. Elige un modelo de chat cargado. Puedes cambiarlo durante la conversación: la siguiente petición envía el historial al nuevo modelo. Cada respuesta identifica su modelo. **Refresh models** consulta cambios centrales.
3. Los intercambios terminados se guardan automáticamente. **Save locally** guarda bajo demanda. La barra izquierda reabre conversaciones guardadas, incluso sin conexión.
4. Si se alcanza el límite de generación, se marca la respuesta incompleta. **Continue response** pide continuar al mismo modelo con un extracto de la pregunta y el final de la respuesta para dejar espacio. La conversación guardada conserva el texto completo.

Los JSON de conversaciones están en `~/.tunasgrid/client-flutter/conversations` Linux o `%LOCALAPPDATA%\TunasGrid\client-flutter\conversations` Windows. `--data-dir <directory>` cambia ubicación. Credenciales y claves API permanecen en memoria.

<a id="read-replies-and-preview-media"></a>

## Leer respuestas y previsualizar medios

Se representa GitHub Flavored Markdown con texto seleccionable, títulos, tablas, listas y código. Los enlaces abren navegador. **Load image** carga una imagen HTTPS remota referenciada en una respuesta.

Las imágenes guardadas tienen miniatura ampliable con zoom. **Play** abre audio/vídeo guardado; el diálogo ofrece reproducción y desplazamiento temporal.

<a id="attach-media"></a>

## Adjuntar medios

**Attach image**, **Attach audio**, **Attach video** aparecen según las capacidades informadas por el modelo. Actualiza central/worker y carga el proyector multimodal correspondiente. Vídeo también requiere runtime nativo compatible y `ffmpeg`, `ffprobe` en PATH del worker. Clips cortos pueden necesitar más contexto.

Admite PNG/JPEG, WAV/MP3/FLAC y MP4/WebM/MKV/MOV. El JSON de chat admite 8 MiB incluyendo archivos codificados e historial. Los adjuntos se guardan en conversaciones. Al cambiar a un modelo incompatible se omite ese archivo al enviar el historial.

<a id="api-workbench"></a>

## Banco de pruebas API

1. Elige modelo cargado y ruta, edita JSON y pulsa **Send request**. Se muestra JSON completo para inspección. El selector proporciona `model` y se solicita salida sin streaming.
2. **Run local function…** usa la respuesta con una herramienta configurada. Un argumento `response` de tipo `object` se rellena con la respuesta. Edita argumentos y aprueba ejecutable/entradas; se muestra el resultado.
3. Elige modelo de chat y **Send result for final processing…**. La revisión muestra destino, petición, respuesta y salida local que se enviarán. Aprueba para recibir respuesta final.

Para llamadas nativas de herramientas usa `/v1/chat/completions` y habilita **Model tool calls**. El modelo necesita plantilla compatible. En workers TunasGrid configura `jinja=true` o `--jinja true` y reinicia. Se anuncian las herramientas; cada ejecución exige aprobación y enviar el resultado con su ID requiere otra aprobación.

<a id="local-functions"></a>

## Funciones locales

En **Local functions**, pega/edita el registro JSON y pulsa **Validate and save**. Se guarda en `tools.json` del directorio de datos. El [ejemplo](examples/tools.json) incluye los tres tipos; sustituye rutas por absolutas locales.

| Tipo | Configuración |
| --- | --- |
| `command` | `executable` y lista `arguments`. Un argumento entero `${text}` se sustituye por el parámetro declarado. `jsonStdin: true` envía el objeto completo por stdin. En Windows apunta a `.exe`. |
| `javascript` | `executable` Node.js, `module` ESM local y `export` función con nombre. Recibe argumentos como objeto y devuelve valor/promesa serializable JSON. Consulta [format.mjs](examples/format.mjs). |
| `java` | `executable` Java JDK 17+, `classpath` JAR/directorio de clases, `class`, `method`. Firma: `public static String method(String json)`. Compila [TextFunctions.java](examples/TextFunctions.java) con `javac -d <classes-directory> examples/TextFunctions.java`. |

Declara nombres/tipos en `properties`. Todos son obligatorios por defecto; `required` permite opcionales. Puedes indicar `workingDirectory` absoluto y `timeoutSeconds` 1–120. Las respuestas incluyen estado, stdout, stderr y marcas de timeout/truncamiento. Cada flujo se limita a 8 KiB.

Las herramientas usan tus permisos del sistema. Configura programas/bibliotecas confiables y revisa ejecución y salida antes de aprobar. Los argumentos van directamente al ejecutable. Si usas intérprete/shell, mantén scripts fijos y pasa valores del modelo como datos.

<a id="verification"></a>

## Verificación

Ejecuta `flutter analyze` y `flutter test`. `TUNASGRID_TEST_NODE` y `TUNASGRID_TEST_JAVA` con rutas absolutas habilitan pruebas de integración de puentes.

<a id="versioned-local-packages"></a>

## Paquetes locales versionados

Desde la raíz usa el mismo compilador de Actions:

```bash
bash packaging/build-linux.sh -version=0.1.6 -package=client
```

```powershell
./packaging/build-windows.ps1 -version=0.1.6 -package=client
```

La compilación individual requiere herramientas Flutter y Python, no Java/Maven. Windows incluye DLL de runtime Visual C++. Paquetes y SHA-256 se copian a `dist/` del repositorio.
