# The playground

Status: **implemented, JVM-tested and verified on a Xiaomi 2602EPTC0G (Android 16).**

The playground is a **REPL, not a shell**. The app never executes
`/system/bin/sh` with user input. A command line is tokenised, checked against
a whitelist of argument shapes, and either handled in Kotlin or launched as an
explicit `argv` with a curated environment.

## Layout

```
filesDir/
  projects/            the only writable root; the prompt starts here
    hello/
      main.py
  toolchain/           unpacked from the APK (read-only in practice)
    bin/python3
    lib/python3.14/
```

Every path the reader types is resolved by `PlaygroundPaths.resolve`, which
canonicalises the result (following symlinks) and rejects anything that lands
outside `projects/`. `~` means the playground root, never the process home.

## Reading page

Every complete code block in the book has a toolbar:

- `Run` sends the block to the bundled interpreter and prints the output below
  it.
- `Edit` replaces the block with a textarea in place, so a one-line tweak does
  not need the playground. `Run` then executes the edited text, `Done` leaves
  the editor, and `Reset` restores the original block. `Ctrl`/`Cmd`+`Enter`
  runs from the keyboard.
- `Playground` copies the current text into the full editor below.

The book toolbar never writes files: each run is a fresh temporary directory
that is deleted afterwards.

## Split editor

The playground is two panes: an editor above, the terminal below, separated by
a draggable handle. `code <file>` opens the file in the top pane, and the
terminal keeps its scrollback, so the loop is "edit, run, read the traceback,
edit again" without leaving the page.

- The top bar has `Files`, `Projects`, and `Cancel`.
- The editor header shows the path, a dot when the buffer is dirty, `Save`,
  `Run`, and `Close`.
- `Run` saves first, then executes `python3 <file>` in the file's directory.
- There is no syntax highlighting: it is a text field, not a language server.

## Commands

| Group | Commands |
|---|---|
| Files | `ls`, `cd`, `pwd`, `cat`, `mkdir`, `touch`, `rm [-r]`, `cp`, `mv` |
| Python | `python`, `python3` (`<file>`, `-c "..."`, or bare for a REPL) |
| Editor | `code <file>` |
| Terminal | `help`, `clear` |

`pip` and `pip3` are recognised and refused: the runtime is offline and ships
only the standard library. Interpreter flags other than `-c` are refused too,
so the terminal does not pretend to be a full Python launcher.

## Syntax the parser accepts

```
python3 main.py
python3 -c "print(2 + 3)"
python3 main.py one two
cat "my file.txt"
rm -r demo
code demo/main.py
```

Pipes, `;`, `&&`, globbing, `$VAR` and backticks are rejected with a message
that says so.

## Process handling

`ProcessRunner` streams stdout and stderr line by line and keeps stdin open, so
`input()` can be answered. Each command has a 300 s wall-clock budget and a
256 KB output cap. Cancelling kills the direct child and, on API 33+, its
descendants.

`ProcessBuilder` starts with an empty environment; only the curated variables
(`PATH`, `LD_LIBRARY_PATH`, `PYTHONHOME`, `PYTHONPATH`, `TERM`, `HOME`,
`TMPDIR`) are set.

## Tests

`./gradlew :app:testDebugUnitTest` covers the parser, the path sandbox and the
registry, including:

`cd ../../..`, `cd /etc`, `cat /etc/hosts`, `rm -r ~`, `python3 /sdcard/x.py`,
`python3 ../../evil.py`, `pip install`, `ls | grep x`, `python3 a.py; b.py`,
`ls *`, and a symlink planted inside `projects/` that points outside.

## Known limits

- No pipes, `&&`, globbing or shell variables.
- No third-party packages (`pip` is refused).
- `cp` and `mv` do not recurse into directories yet.
- The editor has no syntax highlighting and no undo history beyond the
  platform's.
