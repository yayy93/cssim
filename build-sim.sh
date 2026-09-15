#!/usr/bin/env bash
# Builds the Unity SOC console to src/main/resources/static/sim, where Spring Boot
# serves it at /sim/index.html.
#
# Requires: Unity 6000.4.3f1 with the Web (WebGL) build module, and a signed-in
# Unity licence. Check the licence with:
#   "/Applications/Unity Hub.app/Contents/Frameworks/UnityLicensingClient_V1.app/Contents/MacOS/Unity.Licensing.Client" --showEntitlements

set -euo pipefail

UNITY="${UNITY_PATH:-/Applications/Unity/Hub/Editor/6000.4.3f1/Unity.app/Contents/MacOS/Unity}"
PROJECT="$(cd "$(dirname "$0")" && pwd)/sim-unity"
OUTPUT="$(cd "$(dirname "$0")" && pwd)/src/main/resources/static/sim"
LOG="${PROJECT}/Logs/build.log"

if [ ! -x "$UNITY" ]; then
  echo "Unity editor not found at: $UNITY" >&2
  echo "Set UNITY_PATH to your editor binary." >&2
  exit 1
fi

mkdir -p "$(dirname "$LOG")"
echo "Building the SOC console (this takes several minutes on a first run)..."
echo "  project: $PROJECT"
echo "  output : $OUTPUT"
echo "  log    : $LOG"

set +e
"$UNITY" \
  -batchmode -quit -nographics \
  -projectPath "$PROJECT" \
  -buildTarget WebGL \
  -executeMethod Cssim.SimEditor.BuildSim.BuildWebGL \
  -buildOutput "$OUTPUT" \
  -logFile "$LOG"
STATUS=$?
set -e

if [ $STATUS -ne 0 ]; then
  echo
  echo "Build failed (exit $STATUS). Last lines of the log:" >&2
  tail -40 "$LOG" >&2
  if grep -q "No valid Unity Editor license" "$LOG" 2>/dev/null; then
    echo >&2
    echo "This is a licence problem, not a code problem: open Unity Hub, sign in," >&2
    echo "and make sure a Personal or Pro licence is active, then run this again." >&2
  fi
  exit $STATUS
fi

echo
echo "Build complete. Start the server and open http://localhost:8001/sim/index.html"
du -sh "$OUTPUT" 2>/dev/null || true
