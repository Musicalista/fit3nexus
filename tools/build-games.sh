#!/usr/bin/env bash
# Build using a local, reviewed checkout of the upstream toolkit, without altering that checkout.
set -euo pipefail
ROOT=$(cd "$(dirname "$0")/.." && pwd)
SDK=$(cd "${1:?usage: build-games.sh /path/to/fit3-toolkit}" && pwd)
OUT="$ROOT/dist/games"
mkdir -p "$OUT"
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
cp -a "$SDK/." "$TMP/"
cd "$TMP"
test -f src/watch/ui.h && test -f src/f3x/build_f3x.py
cp "$ROOT/watch/games/logic.h" src/watch/apps/nexus_logic.h
cp "$ROOT/watch/games/nexus_ui.h" "$ROOT"/watch/games/nexus_*.c src/watch/apps/
for game in snake tiles tic pong; do
  case "$game" in snake) title=Snake;; tiles) title=2048;; tic) title=TicTacToe;; pong) title=Pong;; esac
  python3 -I src/f3x/build_f3x.py "src/watch/apps/nexus_$game.c" "$OUT/$game.f3x" --name "$title" --icon-kind counter
  python3 -I src/f3x/build_f3x.py --check "$OUT/$game.f3x"
done
(cd "$OUT" && sha256sum snake.f3x tiles.f3x tic.f3x pong.f3x > SHA256SUMS)
