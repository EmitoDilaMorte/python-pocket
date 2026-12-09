#!/usr/bin/env pwsh
#
# Builds the mobile-oriented mdBook bundle and copies it into the Android
# module's assets so the app can serve it offline through WebViewAssetLoader.
#
# Usage: scripts/build-book.ps1 [-Clean] [-SkipChecks]
[CmdletBinding()]
param(
    [switch]$Clean,
    [switch]$SkipChecks
)

$ErrorActionPreference = 'Stop'

$repoRoot = Resolve-Path (Join-Path $PSScriptRoot '..')
Push-Location $repoRoot
try {
    $dest = 'app/src/main/assets/book'

    foreach ($tool in @('mdbook', 'mdbook-quiz')) {
        if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) {
            throw "'$tool' is not on PATH. Install with: cargo install mdbook --version 0.5.2 --locked && cargo install mdbook-quiz --version 0.5.0 --locked"
        }
    }

    if (-not $SkipChecks) {
        if (Get-Command python -ErrorAction SilentlyContinue) {
            Write-Host '==> Checking code blocks and quizzes'
            & python 'scripts/check-content.py'
            if ($LASTEXITCODE -ne 0) { throw "content checks failed with exit code $LASTEXITCODE" }
        } else {
            Write-Warning 'python is not on PATH; skipping the content checks'
        }
    }

    if ($Clean) {
        Remove-Item -Recurse -Force 'build/book', $dest -ErrorAction SilentlyContinue
    }

    Write-Host '==> Building book (book/book.toml)'
    # PowerShell 5.1 turns a native program's stderr into terminating errors
    # while $ErrorActionPreference is 'Stop', and mdBook logs its progress to
    # stderr. Relax it for the call and check the exit code instead.
    $previous = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    & mdbook build book
    $exit = $LASTEXITCODE
    $ErrorActionPreference = $previous
    if ($exit -ne 0) { throw "mdbook build failed with exit code $exit" }

    Write-Host "==> Copying bundle into $dest"
    Remove-Item -Recurse -Force $dest -ErrorAction SilentlyContinue
    New-Item -ItemType Directory -Force -Path $dest | Out-Null
    Copy-Item -Recurse -Force 'build/book/*' $dest

    if (-not (Test-Path (Join-Path $dest 'index.html'))) {
        throw 'The bundle has no index.html'
    }

    $pages = (Get-ChildItem -Recurse -Filter '*.html' $dest | Measure-Object).Count
    $sizeMb = [math]::Round(((Get-ChildItem -Recurse -File $dest | Measure-Object Length -Sum).Sum / 1MB), 1)
    Write-Host "==> Bundle ready: $pages HTML pages, $sizeMb MB"
}
finally {
    Pop-Location
}
