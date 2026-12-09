#!/usr/bin/env bash
#
# Builds the on-device CPython toolchain archive from pinned Termux packages.
#
# The app targets SDK 28, which keeps the legacy behaviour that lets an app
# execute files it wrote itself. The archive is a plain zip, unpacked at first
# launch into the app's files directory with its original file names and
# SONAMEs: no patching, no renaming.
#
# Output:
#   app/src/main/assets/toolchain/toolchain.zip
#   app/src/main/assets/toolchain/version.txt
#
# Usage:
#   toolchain/build-toolchain.sh [--clean] [--output DIR] [--cache DIR]
#
# Requirements: curl, sha256sum, tar, and either dpkg-deb or ar. zip is
# optional; python3 can write the archive instead. On Windows run it from WSL.
set -euo pipefail

here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
repo_root="$(cd "$here/.." && pwd)"
manifest="$here/toolchain-packages.txt"

mirror="${TERMUX_MIRROR:-https://packages.termux.dev/apt/termux-main}"
cache="${PYTHON_POCKET_TOOLCHAIN_CACHE:-${XDG_CACHE_HOME:-$HOME/.cache}/python-pocket-toolchain}"
work="$cache/work"
stage="$work/stage"
output="$repo_root/app/src/main/assets/toolchain"
clean=0

while [[ $# -gt 0 ]]; do
    case "$1" in
        --clean) clean=1; shift ;;
        --output) output="$2"; shift 2 ;;
        --cache) cache="$2"; work="$cache/work"; stage="$work/stage"; shift 2 ;;
        -h|--help) sed -n '2,22p' "${BASH_SOURCE[0]}"; exit 0 ;;
        *) echo "unknown argument: $1" >&2; exit 2 ;;
    esac
done

say() { printf '==> %s\n' "$*"; }
die() { printf 'error: %s\n' "$*" >&2; exit 1; }

for tool in curl sha256sum tar; do
    command -v "$tool" >/dev/null || die "'$tool' is required"
done

if ! command -v zip >/dev/null && ! command -v python3 >/dev/null; then
    die "need 'zip' or 'python3' to create the archive"
fi

if command -v dpkg-deb >/dev/null; then
    extract_deb() { dpkg-deb --extract "$1" "$2"; }
elif command -v ar >/dev/null; then
    extract_deb() {
        local deb="$1" dest="$2" tmp
        tmp="$(mktemp -d)"
        ( cd "$tmp" && ar x "$deb" )
        mkdir -p "$dest"
        local payload
        payload="$(find "$tmp" -maxdepth 1 -name 'data.tar.*' | head -1)"
        [[ -n "$payload" ]] || die "no data.tar in $deb"
        tar -xf "$payload" -C "$dest"
        rm -rf "$tmp"
    }
else
    die "need dpkg-deb (Debian/Ubuntu) or ar + tar"
fi

if [[ $clean -eq 1 ]]; then
    rm -rf "$work"
fi
mkdir -p "$cache/debs" "$stage/bin" "$stage/lib"

# ---------------------------------------------------------------------------
# 1. Fetch and verify
# ---------------------------------------------------------------------------

say "Verifying packages ($mirror)"

downloaded=0
while IFS='|' read -r name path sha; do
    [[ -z "$name" || "$name" == \#* ]] && continue

    file="$cache/debs/$(basename "$path")"
    if [[ -f "$file" ]] && echo "$sha  $file" | sha256sum -c --quiet - 2>/dev/null; then
        continue
    fi

    printf '    downloading %s\n' "$name"
    # The openssl filename and ca-certificates contain an escaped colon, which
    # curl leaves alone.
    curl -fsSL --retry 3 --retry-delay 2 -o "$file" "$mirror/$path" \
        || die "could not download $name from $mirror/$path"
    echo "$sha  $file" | sha256sum -c --quiet - \
        || die "checksum mismatch for $name (expected $sha)"
    downloaded=$((downloaded + 1))
done < "$manifest"

if [[ $downloaded -eq 0 ]]; then
    say "All packages already cached"
fi

# ---------------------------------------------------------------------------
# 2. Extract and merge
# ---------------------------------------------------------------------------

say "Extracting into the staging tree"
rm -rf "$stage"
mkdir -p "$stage/bin" "$stage/lib"

while IFS='|' read -r name path sha; do
    [[ -z "$name" || "$name" == \#* ]] && continue

    file="$cache/debs/$(basename "$path")"
    unpacked="$work/unpack/$name"
    if [[ ! -d "$unpacked" ]]; then
        mkdir -p "$unpacked"
        extract_deb "$file" "$unpacked"
    fi

    prefix="$unpacked/data/data/com.termux/files/usr"
    [[ -d "$prefix" ]] || die "unexpected layout in $name"

    # Copy bin/, lib/ and share/ payloads, following symlinks. Following them
    # is deliberate: Android's zip extraction turns a symlink into a file whose
    # content is the link text, which would break the interpreter and every
    # library.
    for sub in bin lib share; do
        [[ -d "$prefix/$sub" ]] || continue
        cp -rL "$prefix/$sub/." "$stage/$sub/" 2>/dev/null || true
    done
done < "$manifest"

# ---------------------------------------------------------------------------
# 3. Trim to what running a script actually needs
# ---------------------------------------------------------------------------

say "Trimming"

# The interpreter and its versioned aliases. Everything else (2to3, idle3,
# pydoc3, py3compile, python3-config) is a development convenience that the app
# never launches. Termux's python package ships no pip; third-party packages are
# out of scope, so `pip` is refused by the playground.
for bin in "$stage"/bin/*; do
    [[ -e "$bin" ]] || continue
    case "$(basename "$bin")" in
        python3.14|python3|python) ;;
        *) rm -f "$bin" ;;
    esac
done

# Headers, pkg-config files, man pages and OpenSSL build extras are not needed
# by a script runner.
rm -rf \
    "$stage/include" \
    "$stage/lib/pkgconfig" \
    "$stage/lib/cmake" \
    "$stage/lib/engines-3" \
    "$stage/lib/ossl-modules" \
    "$stage/share/man" \
    "$stage/share/doc" \
    "$stage/share/info" \
    "$stage/share/terminfo"

stdlib="$stage/lib/python3.14"
if [[ -d "$stdlib" ]]; then
    rm -rf \
        "$stdlib/test" \
        "$stdlib/idlelib" \
        "$stdlib/tkinter" \
        "$stdlib/turtledemo" \
        "$stdlib/ensurepip" \
        "$stdlib/lib2to3" \
        "$stdlib/site-packages" \
        "$stdlib/config-3.14"* \
        "$stdlib"/lib-dynload/_test*.so \
        "$stdlib"/lib-dynload/_ctypes_test*.so \
        2>/dev/null || true

    # Compiled caches are regenerated on demand and are pure duplication of the
    # .py sources. Dropping them keeps the download smaller.
    find "$stdlib" -type d -name __pycache__ -prune -exec rm -rf {} + 2>/dev/null || true
fi

# Termux's packages carry every symlink target as a separate copy because the
# staging step follows links. Keep exactly the names the ELF loader asks for:
# remove the unversioned and intermediate duplicates that nothing references.
needed="$(mktemp)"
for f in "$stage/bin/python3.14" "$stage/lib/libpython3.14.so" \
    "$stage"/lib/python3.14/lib-dynload/*.so "$stage"/lib/*.so*; do
    [[ -f "$f" ]] || continue
    readelf -d "$f" 2>/dev/null | awk -F'[][]' '/NEEDED/{print $2}'
done | sort -u > "$needed"

for lib in "$stage"/lib/*.so*; do
    [[ -f "$lib" ]] || continue
    base="$(basename "$lib")"
    if ! grep -qxF "$base" "$needed"; then
        rm -f "$lib"
    fi
done
rm -f "$needed"

# Shared libraries must stay readable, not executable; the interpreter needs
# the exec bit.
find "$stage/lib" -maxdepth 1 -type f \
    \( -name '*.so' -o -name '*.so.*' -o -name '*.a' \) \
    -print0 | xargs -0 -r chmod 0644 2>/dev/null || true
chmod 0755 "$stage/bin/python3.14" "$stage/bin/python3" "$stage/bin/python" 2>/dev/null || true

# ---------------------------------------------------------------------------
# 4. Inspect the result
# ---------------------------------------------------------------------------

say "Inspecting the interpreter"
if command -v readelf >/dev/null; then
    printf '    python3.14 needs: '
    readelf -d "$stage/bin/python3.14" 2>/dev/null \
        | awk -F'[][]' '/NEEDED/ {printf "%s ", $2}' || true
    printf '\n'
fi

[[ -f "$stage/lib/libpython3.14.so" ]] \
    || say "warning: libpython3.14.so is missing; the interpreter may not start"
[[ -d "$stage/lib/python3.14" ]] \
    || die "the standard library is missing (lib/python3.14)"

# ---------------------------------------------------------------------------
# 5. Package
# ---------------------------------------------------------------------------

payload_mb=$(du -sm "$stage" | cut -f1)
say "Staging tree: ${payload_mb} MB"

mkdir -p "$output"
rm -f "$output/toolchain.zip"

say "Writing $output/toolchain.zip"

# The app compares this version with the one it unpacked last time, so a
# repackaged toolchain always replaces the installed copy.
version="$(tr -d '[:space:]' < "$here/toolchain-version.txt")"
printf '%s\n' "$version" > "$stage/.version"
printf '%s\n' "$version" > "$output/version.txt"
say "Toolchain version: $version"

archive_entries="bin lib .version"

if command -v zip >/dev/null; then
    ( cd "$stage" && zip -r -q -X "$output/toolchain.zip" $archive_entries )
else
    # Some minimal environments have no `zip`; python3 is enough and produces
    # the same layout.
    ( cd "$stage" && python3 - "$output/toolchain.zip" <<'PY'
import os, sys, zipfile

out = sys.argv[1]
with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED, compresslevel=6) as zf:
    for root, dirs, files in os.walk("."):
        dirs.sort()
        for name in sorted(files):
            path = os.path.join(root, name)
            arc = os.path.relpath(path, ".")
            zf.write(path, arc)
PY
    )
fi

if command -v unzip >/dev/null; then
    unzip -tq "$output/toolchain.zip" >/dev/null || die "the archive is corrupt"
    entries=$(unzip -l "$output/toolchain.zip" | tail -1 | awk '{print $2}')
else
    entries=$(python3 -c "import zipfile,sys; print(len(zipfile.ZipFile(sys.argv[1]).namelist()))" "$output/toolchain.zip")
fi

zip_mb=$(( $(wc -c < "$output/toolchain.zip") / 1024 / 1024 ))
say "toolchain.zip: ${zip_mb} MB, ${entries} entries"
say "Unpacked on device: ~${payload_mb} MB"
say "next: rebuild the app; it unpacks automatically"
