#!/usr/bin/env bash
# Prepare a firmware package only; never connect to or flash a watch.
set -euo pipefail
ROOT=$(cd "$(dirname "$0")/.." && pwd)
SDK=$(cd "${1:?usage: build-keyboard.sh reviewed-toolkit stock-aza3.bin [output-directory]}" && pwd)
STOCK=$(realpath "${2:?stock firmware required}")
OUT=$(realpath -m "${3:-$ROOT/dist/keyboard}")
EXPECTED=25e692badec82afe111c517c19c5dbdb1d28c8558c2b027143c43f5c8d05998a
[[ -f "$STOCK" ]] || { echo 'Stock file missing' >&2; exit 1; }
[[ $(sha256sum "$STOCK" | cut -d' ' -f1) == "$EXPECTED" ]] || { echo 'Rejected: not the documented stock AZA3 package' >&2; exit 1; }
[[ -f "$SDK/src/build_firmware.py" ]] || { echo 'Toolkit builder missing' >&2; exit 1; }
mkdir -p "$OUT"
[[ ! -e "$OUT/nexus-aza3-keyboard.bin" ]] || { echo 'Output already exists' >&2; exit 1; }
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
cp -a "$SDK/." "$TMP/"
cd "$TMP"
python3 -I src/build_firmware.py "$STOCK" "$TMP/keyboard.bin" --reply-keyboard --kb-lang pt,en --no-bluetooth-patches
[[ -s "$TMP/keyboard.bin" ]]
python3 -I src/firmware/fwx.py list "$TMP/keyboard.bin" > "$TMP/package-list.txt"
cp "$TMP/keyboard.bin" "$OUT/nexus-aza3-keyboard.bin"
cp "$TMP/package-list.txt" "$OUT/package-list.txt"
(cd "$OUT" && sha256sum nexus-aza3-keyboard.bin > SHA256SUMS)
echo 'Package prepared, not flashed. Physical compatibility remains unverified.'
