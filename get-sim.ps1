# Installs the prebuilt Unity escape run, so you do not need Unity to play it.
#
#   .\get-sim.ps1
#
# No GitHub CLI? Download cssim-sim.zip from the releases page by hand and unzip it
# into src\main\resources\static\ - the result is the same.
param([string]$Tag = "v0.1.0")

$ErrorActionPreference = "Stop"
$Repo  = "yayy93/cssim"
$Dest  = "src\main\resources\static"
$Asset = "cssim-sim.zip"

if (-not (Test-Path "pom.xml")) {
    Write-Error "Run this from the project folder (the one containing pom.xml)."
    exit 1
}

if (-not (Get-Command gh -ErrorAction SilentlyContinue)) {
    Write-Host @"
GitHub CLI (gh) is not installed, and this project is private, so the download
needs to be signed in.

Do it in the browser instead:

  1. Open https://github.com/$Repo/releases/tag/$Tag
  2. Download $Asset
  3. Unzip it into $Dest
  4. Check that $Dest\sim\index.html exists
  5. Restart the app
"@
    exit 1
}

Write-Host "Fetching the escape run ($Tag)..."
$Tmp = Join-Path $env:TEMP ("cssim-sim-" + [guid]::NewGuid())
New-Item -ItemType Directory -Path $Tmp | Out-Null

try {
    gh release download $Tag --repo $Repo --pattern $Asset --dir $Tmp --clobber

    if (Test-Path "$Dest\sim") { Remove-Item "$Dest\sim" -Recurse -Force }
    New-Item -ItemType Directory -Path $Dest -Force | Out-Null
    Expand-Archive -Path (Join-Path $Tmp $Asset) -DestinationPath $Dest -Force

    if (-not (Test-Path "$Dest\sim\index.html")) {
        Write-Error "Something went wrong: $Dest\sim\index.html is missing."
        exit 1
    }

    Write-Host "Installed into $Dest\sim."
    Write-Host "Restart the app, then look for 'Play the escape run' on the Labs page."
}
finally {
    Remove-Item $Tmp -Recurse -Force -ErrorAction SilentlyContinue
}
