# Python Pocket

An offline Android reader for learning Python and coding-interview patterns.
The lessons, quizzes and a full CPython 3.14 interpreter travel inside the APK,
so the app works with no network at all.

This is a personal study project. It is not affiliated with, endorsed by or
sponsored by the Python Software Foundation, Amazon, or any other company
mentioned in the lessons.

## What works

- Sixteen chapters: Python basics, collections, Big-O, thirteen algorithm
  patterns and a final cheat sheet.
- **Run** buttons on complete Python blocks, executed by the bundled CPython
  interpreter (~0.1–1 s per snippet, offline).
- **Edit** turns a block into an in-place editor; **Run** then executes what you
  typed and **Reset** restores the original. **Playground** copies the block
  into the full playground, a terminal plus a small editor with projects, stdin
  support and file commands.
- Inline quizzes rendered by `mdbook-quiz`, with answers cached locally.
- Search, themes, reading progress and text size.
- A settings sheet with runtime status, reading options, update check and
  licenses.

## Two builds

| Build | Contents | Use |
|---|---|---|
| **Lite** | book + quizzes, no interpreter | CI, quick UI checks |
| **Full** | book + quizzes + CPython | daily use, offline execution |

The toolchain archive is generated, not committed. Build it with:

```bash
toolchain/build-toolchain.sh
```

On Windows run that script from WSL. It downloads the pinned Termux packages
into `~/.cache/python-pocket-toolchain`, verifies their SHA-256, trims the
runtime and writes `app/src/main/assets/toolchain/toolchain.zip` (~10 MB,
~32 MB unpacked).

## Requirements

- JDK 21 (the Gradle wrapper is 8.11.1; JDK 25 is too new).
- Android SDK platform 35 and build-tools 34.0.0 or newer.
- `mdbook` 0.5.2 and `mdbook-quiz` 0.5.0:

  ```bash
  cargo install mdbook --version 0.5.2 --locked
  cargo install mdbook-quiz --version 0.5.0 --locked
  ```

- Python 3.11+ on the build machine for `scripts/check-content.py`.
- WSL, Linux or macOS for `toolchain/build-toolchain.sh`.

## Build

```powershell
# Windows
.\scripts\build-book.ps1
.\gradlew.bat :app:assembleDebug
```

```bash
# macOS / Linux
bash scripts/build-book.sh
bash gradlew :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Without the
toolchain archive it is the lite build: the book still works and the Run
buttons explain that the runtime is missing.

## How code execution works

mdBook only knows how to run Rust, so `book/pocket.js` gives every
`language-python` block its own toolbar and talks to the Android shell:

```
book JS  ->  pocket.js  ->  window.PythonPocket.runSnippet(id, {code})
                                |
                                v
                     LocalPythonExecutor
                  (bundled Termux CPython)
                                |
                                v
       window.__pocketResolve(id, {success, stdout, stderr})
```

The playground is a REPL, not a shell. `CommandParser` tokenises a line, the
registry allows a small command set, and `ProcessRunner` launches an explicit
argv with a curated environment. `PlaygroundPaths` canonicalises every path and
refuses anything that lands outside `filesDir/projects/`.

CPython is built by Termux with a prefix of `/data/data/com.termux/files/usr`.
The executor sets `PYTHONHOME` to the unpacked tree so the interpreter finds
`lib/python3.14` in the app's private storage.

## Why `targetSdk = 28`

Android 10+ refuses `execve()` on files an app wrote itself. Keeping the legacy
target preserves that behaviour, which is what lets the app unpack and run a
compiler/interpreter from its own storage. The same trade-off is documented in
[`rust-book-pocket`](https://github.com/EmitoDilaMorte/rust-book-pocket). The app
is distributed as an APK, never through Google Play.

## Project layout

```
book/                 mdBook config, JS/CSS bridge and lesson sources
  src/                chapters and SUMMARY.md
  quizzes/            mdbook-quiz TOML files
app/                  Android module (Compose shell + WebView)
  src/main/java/dev/pythonbook/pocket/
    book/             WebView setup, asset loading and the JS bridge
    runner/           snippet models, toolchain layout, installer, executor
    playground/       parser, path sandbox, processes, projects
    data/             DataStore preferences and reading progress
    ui/               reader, settings and playground screens
    update/           GitHub Releases check
scripts/              build the book bundle, validate content and drive a device
toolchain/            pinned Termux packages and the packaging script
docs/                 design notes
```

## Tests

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
python scripts/check-content.py
```

The JVM tests cover the command parser, the path sandbox and the registry,
including escape attempts. The content checker compiles every complete Python
block and validates the quiz TOMLs.

`scripts/device-inspect.py` drives a running install over the WebView DevTools
socket, which is how the on-device checks were made without tapping the screen:

```bash
adb forward tcp:9222 localabstract:webview_devtools_remote_<pid>
echo '{"code": "print(6 * 7)"}' | python scripts/device-inspect.py run
echo 'document.title' | python scripts/device-inspect.py eval
```

## Licensing

The app is released under the MIT or Apache-2.0 license, at your option. CPython
is distributed under the PSF License; the bundled Termux libraries keep their
own licenses. See the in-app licenses screen for the attribution text.
