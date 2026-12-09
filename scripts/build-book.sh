#!/usr/bin/env bash
#
# Builds the mobile-oriented mdBook bundle and copies it into the Android
# module's assets so the app can serve it offline through WebViewAssetLoader.
#
# Usage: scripts/build-book.sh [--clean] [--skip-checks]
set -euo pipefail

here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
repo_root="$(cd "$here/.." && pwd)"
cd "$repo_root"

dest="app/src/main/assets/book"
clean=0
checks=1

while [[ $# -gt 0 ]]; do
    case "$1" in
        --clean) clean=1; shift ;;
        --skip-checks) checks=0; shift ;;
        -h|--help) sed -n '2,9p' "${BASH_SOURCE[0]}"; exit 0 ;;
        *) echo "unknown argument: $1" >&2; exit 2 ;;
    esac
done

for tool in mdbook mdbook-quiz; do
    command -v "$tool" >/dev/null \
        || { echo "error: '$tool' is not on PATH. Install with: cargo install mdbook --version 0.5.2 --locked && cargo install mdbook-quiz --version 0.5.0 --locked" >&2; exit 1; }
done

if [[ $checks -eq 1 ]]; then
    if command -v python3 >/dev/null; then
        echo "==> Checking code blocks and quizzes"
        python3 scripts/check-content.py
    else
        echo "warning: python3 is not on PATH; skipping the content checks" >&2
    fi
fi

if [[ $clean -eq 1 ]]; then
    rm -rf build/book "$dest"
fi

echo "==> Building book (book/book.toml)"
mdbook build book

echo "==> Copying bundle into $dest"
rm -rf "$dest"
mkdir -p "$dest"
cp -R build/book/. "$dest"

[[ -f "$dest/index.html" ]] || { echo "error: the bundle has no index.html" >&2; exit 1; }

pages=$(find "$dest" -name '*.html' | wc -l)
size_mb=$(( $(du -sm "$dest" | cut -f1) ))
echo "==> Bundle ready: ${pages} HTML pages, ${size_mb} MB"
