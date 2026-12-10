#!/usr/bin/env bash
set -euo pipefail
ROOT=$(cd "$(dirname "$0")/.." && pwd)
SDK=$(cd "${1:?reviewed toolkit checkout required}" && pwd)
TMP=$(mktemp -d); trap 'rm -rf "$TMP"' EXIT
cp -a "$SDK/." "$TMP/"; cd "$TMP"
mkdir -p "$ROOT/dist/keyboard"
cp "$ROOT"/watch/keyboard/nexus_* src/watch/apps/
python3 -I src/f3x/build_f3x.py src/watch/apps/nexus_keyboard.c "$ROOT/dist/keyboard/draft.f3x" --name Keyboard --icon-kind counter
python3 -I src/f3x/build_f3x.py --check "$ROOT/dist/keyboard/draft.f3x"
