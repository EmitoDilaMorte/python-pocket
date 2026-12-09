# Running Python on the device

Status: **packaged, audited and verified on a Xiaomi 2602EPTC0G (Android 16).**

## The pieces

| Piece | Where |
|---|---|
| Pinned Termux packages + SHA-256 | `toolchain/toolchain-packages.txt` |
| Packaging script | `toolchain/build-toolchain.sh` |
| Archive built by the script | `app/src/main/assets/toolchain/toolchain.zip` |
| Version stamped into the APK | `app/src/main/assets/toolchain/version.txt` |
| Unpacker | `runner/ToolchainInstaller.kt` |
| Layout on the device | `runner/PythonToolchain.kt` |
| Book-block executor | `runner/LocalPythonExecutor.kt` |

The archive is stored uncompressed inside the APK (`noCompress += "zip"`) and
unpacked once per version into `filesDir/toolchain/`. The installer leaves a
`.version` marker so later launches skip the work; a repackaged archive always
replaces the installed copy.

## What the archive contains

CPython 3.14.10 from Termux plus its dependency closure:

```
toolchain/
  .version
  bin/python3.14, python3, python
  lib/libpython3.14.so
  lib/libandroid-support.so, libffi.so, libexpat.so.1, libcrypto.so.3,
      libssl.so.3, libsqlite3.so, libz.so.1, libbz2.so.1.0, liblzma.so.5,
      libzstd.so.1, libgdbm.so, libgdbm_compat.so, libreadline.so.8,
      libncursesw.so.6, libpanelw.so.6, libandroid-posix-semaphore.so
  lib/python3.14/            standard library + lib-dynload
```

Current sizes: **~10 MB** compressed, **~32 MB** unpacked, 724 entries.

`build-toolchain.sh` follows symlinks while staging because Android's zip
extractor turns a symlink into a file whose content is the link text. It then
keeps only the library names that the ELF loader actually asks for, which
removes the unversioned and intermediate duplicates Termux ships.

## Relocation

Termux builds CPython with `--prefix=/data/data/com.termux/files/usr`. The
interpreter finds its standard library through `PYTHONHOME`, so the executor
sets:

```
PYTHONHOME=<filesDir>/toolchain
PYTHONPATH=<filesDir>/toolchain/lib/python3.14
LD_LIBRARY_PATH=<filesDir>/toolchain/lib
PATH=<filesDir>/toolchain/bin:/system/bin
PYTHONDONTWRITEBYTECODE=1
PYTHONUNBUFFERED=1
```

A device check should confirm:

```
python3 -c "import sys; print(sys.prefix); print(sys.path[:3])"
python3 -c "import collections, heapq, bisect, itertools, functools, json, typing"
```

## `targetSdk = 28`

Android 10+ refuses `execve()` on files in the app's data directory. Keeping
the legacy target preserves the old behaviour, exactly like Termux and like
`rust-book-pocket`. The app is distributed as an APK, so the Play Store rule
that requires a recent target does not apply.

## Verification (device run)

Recorded on a Xiaomi 2602EPTC0G, Android 16, arm64:

- [x] `python3 --version` prints `Python 3.14.10`.
- [x] `sys.prefix` is the app's `filesDir/toolchain`.
- [x] `import collections, heapq, bisect, itertools, functools, math, json, typing` succeeds.
- [x] A book snippet prints the expected output.
- [x] `input()` can be answered from the terminal prompt.
- [x] The app works in airplane mode.
- [x] Snippets finish in 0.1-1 s; the toolchain unpacks once per version.

## Known limits

- Standard library only. `pip` is refused; there is no package index and no
  wheel cache.
- Snippet runs have no stdin (they see EOF); interactive programs belong in the
  playground.
- The archive is arm64 only. An x86_64 build would need a second pinned package
  set for emulator testing.
