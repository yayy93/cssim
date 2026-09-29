#!/usr/bin/env bash
# Installs the prebuilt Unity escape run, so you do not need Unity to play it.
#
# The build is a 34 MB artifact and is not kept in Git. It is published as a release
# asset instead, and this script fetches it into place.
#
#   ./get-sim.sh          install the escape run
#
# No GitHub CLI? Download cssim-sim.zip from the releases page by hand and unzip it
# into src/main/resources/static/ - the result is the same.
set -euo pipefail

TAG="${1:-v0.1.0}"
REPO="yayy93/cssim"
DEST="src/main/resources/static"
ASSET="cssim-sim.zip"

cd "$(dirname "$0")"

if [ ! -f pom.xml ]; then
    echo "Run this from the project folder (the one containing pom.xml)." >&2
    exit 1
fi

if ! command -v gh >/dev/null 2>&1; then
    cat >&2 <<MSG
GitHub CLI (gh) is not installed, and this project is private, so the download
needs to be signed in.

Do it in the browser instead:

  1. Open https://github.com/$REPO/releases/tag/$TAG
  2. Download $ASSET
  3. Unzip it into $DEST
  4. Check that $DEST/sim/index.html exists
  5. Restart the app
MSG
    exit 1
fi

echo "Fetching the escape run ($TAG)..."
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

gh release download "$TAG" --repo "$REPO" --pattern "$ASSET" --dir "$TMP" --clobber

rm -rf "${DEST:?}/sim"
mkdir -p "$DEST"
unzip -q "$TMP/$ASSET" -d "$DEST"

if [ ! -f "$DEST/sim/index.html" ]; then
    echo "Something went wrong: $DEST/sim/index.html is missing." >&2
    exit 1
fi

echo "Installed into $DEST/sim ($(du -sh "$DEST/sim" | cut -f1))."
echo "Restart the app, then look for 'Play the escape run' on the Labs page."
