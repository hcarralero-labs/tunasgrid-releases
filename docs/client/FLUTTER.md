[English](FLUTTER.md) | [Español](FLUTTER.es.md)

# TunasGrid Flutter Client

A Linux and Windows desktop client for the TunasGrid central server. The Chat tab uses your loaded generation models. The API workbench sends JSON requests and lets you use locally configured programs and library functions in a follow-up.

## Build and launch

Use Flutter 3.38 or newer with desktop tooling for your platform. On Linux, install Clang, CMake, Ninja, pkg-config, the GTK 3 development headers, `libmpv-dev` and `libepoxy-dev`. Linux playback uses the system libmpv library (`libmpv2` on Ubuntu 24.04). On Windows, install Visual Studio with the **Desktop development with C++** workload. Run these commands from this directory.

Linux

```bash
flutter pub get
flutter build linux --release
./build/linux/x64/release/bundle/tunasgrid_client --server-url https://grid.example:8080
```

Windows (PowerShell, x64)

```powershell
flutter pub get
flutter build windows --release
.\build\windows\x64\runner\Release\tunasgrid_client.exe --server-url https://grid.example:8080
```

Keep the executable with the other files in its build output directory. For development, use `flutter run -d linux` or `flutter run -d windows`.

## Connect and chat

1. Open **Connect**, enter the HTTPS URL of the central server, and sign in with a TunasGrid account or API key. For a private CA or a self-signed certificate, use **Import TLS certificate** first. Select the public PEM file and confirm its SHA-256 fingerprint with your administrator. Use the hostname or IP listed on the certificate in the URL.
2. Select a loaded chat model. You can change it mid-conversation. The next request sends the existing conversation to the newly selected model. Each answer shows which model generated it. Use **Refresh models** to pick up changes on the server.
3. Completed exchanges save automatically. **Save locally** saves the current conversation on demand. Select a saved conversation in the left sidebar to reopen it, including while offline.
4. If the worker reaches a generation limit, the chat marks the answer as incomplete. **Continue response** asks the same model to resume using an excerpt of the question and the end of the answer so the new request has room to generate. The saved conversation retains the full text.

Conversations are plain JSON under `~/.tunasgrid/client-flutter/conversations` on Linux or `%LOCALAPPDATA%\TunasGrid\client-flutter\conversations` on Windows. Use `--data-dir <directory>` to choose another location. The app keeps account credentials and API keys in memory.

## Read replies and preview media

Replies render GitHub Flavored Markdown with selectable text, headings, tables, lists and code blocks. Web links open in the browser when clicked. To display a remote HTTPS image referenced in a reply, select **Load image**.

Images saved in a conversation have a thumbnail you can click to enlarge and zoom. Select **Play** on a saved audio or video file to open the player. Use the playback and seek controls in the dialog.

## Attach media

The chat shows **Attach image**, **Attach audio** and **Attach video** according to the capabilities reported by the loaded model. Use updated central and worker builds and load the matching multimodal projector. Video also requires a video-capable native runtime and `ffmpeg` and `ffprobe` on the worker’s PATH. Short video clips can still require a larger worker context.

Choose PNG or JPEG images, WAV, MP3 or FLAC audio, or MP4, WebM, MKV or MOV video. The chat request can contain up to 8 MiB of JSON including the encoded files and conversation history. Saved conversations include attachments. If you switch to a model that cannot read an earlier attachment, the chat skips that file when sending the history.

## API workbench

1. Choose a loaded model and endpoint, edit the request JSON, then select **Send request**. The workbench displays a complete JSON response for inspection. The model selector supplies the `model` field and the client requests non-streaming output.
2. Choose **Run local function…** to use the response in a configured tool. A declared `response` argument of type `object` is prefilled with the model response. Edit the arguments as needed and approve the executable and inputs. The result appears in the workbench.
3. Select a chat model and choose **Send result for final processing…**. The review shows the destination and the request, response and local output being sent. Approve the follow-up to receive the final answer.

For native function calling, use `/v1/chat/completions` and enable **Model tool calls** before sending. Use a model with a compatible tool-calling chat template. For TunasGrid workers hosting that model, set `jinja=true` in the worker properties (or launch with `--jinja true`) and restart the worker. The workbench advertises configured tools, asks you to approve each proposed invocation and separately asks whether to send its output back with the tool-call ID.

## Local functions

Open **Local functions** and paste or edit the JSON registry, then select **Validate and save**. The registry lives in `tools.json` under the client data directory. [Example registry](examples/tools.json) contains one entry for each tool type. Replace example paths with absolute paths on your machine.

| Kind | Configuration |
| --- | --- |
| `command` | Set `executable` and an `arguments` array. A whole argument such as `${text}` becomes the value of that declared parameter. Set `jsonStdin: true` to pass the full argument object on stdin. On Windows point to an `.exe`. |
| `javascript` | Set `executable` to Node.js, `module` to a local ESM file, and `export` to a named function. It receives the arguments as an object and returns a JSON-serializable value or promise. See [format.mjs](examples/format.mjs). |
| `java` | Set `executable` to a JDK 17 or later Java launcher, `classpath` to a JAR or compiled-class directory, and `class` and `method` to the target. The method signature is `public static String method(String json)`. Compile [TextFunctions.java](examples/TextFunctions.java) with `javac -d <classes-directory> examples/TextFunctions.java` to try the example. |

Declare argument names and types in `properties`. All declared arguments are required by default. Provide a `required` array for optional arguments. You can also set an absolute `workingDirectory` and `timeoutSeconds` from 1 to 120. Tool responses include exit status, stdout, stderr and timeout/truncation flags. Each output stream is capped at 8 KiB.

Tools run with your operating-system permissions. Configure trusted programs and libraries, and review the invocation and output before accepting either action. Command arguments are passed directly to the configured executable. When using a shell or interpreter, keep scripts fixed and pass model-controlled values as data.

## Verification

Run `flutter analyze` and `flutter test` from this directory. Set `TUNASGRID_TEST_NODE` and `TUNASGRID_TEST_JAVA` to absolute paths to enable the bridge integration tests.


## Versioned local packages

From the repository root, build this Flutter client with the same builder used by GitHub Actions:

```bash
bash packaging/build-linux.sh -version=0.1.6 -package=client
```

```powershell
./packaging/build-windows.ps1 -version=0.1.6 -package=client
```

Individual client builds require Flutter desktop tooling and Python, and do not require Java/Maven. Windows packages also include the Visual C++ runtime DLLs. Outputs and SHA-256 sidecars are copied to the repository `dist/` folder.
