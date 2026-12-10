#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
OUT=$(mktemp -d)
trap 'rm -rf "$OUT"' EXIT
P=app/src/main/java/org/fit3/nexus
javac -d "$OUT" "$P/F3x.java" "$P/Fit3Protocol.java" "$P/SapFrame.java" "$P/SapSession.java" "$P/SapNotification.java" "$P/NotificationExchange.java" "$P/SapOutbound.java" "$P/SapMedia.java" "$P/MediaPolicy.java" "$P/ReconnectPolicy.java" "$P/DiagnosticReport.java" tests/DiagnosticTests.java tests/ReconnectTests.java tests/MediaPolicyTests.java tests/BridgeTests.java tests/CoreTests.java tests/SapTests.java tests/SessionTests.java
java -cp "$OUT" org.fit3.nexus.CoreTests

java -cp "$OUT" org.fit3.nexus.SapTests
java -cp "$OUT" org.fit3.nexus.SessionTests
java -cp "$OUT" org.fit3.nexus.BridgeTests
java -cp "$OUT" org.fit3.nexus.MediaPolicyTests
java -cp "$OUT" org.fit3.nexus.ReconnectTests
java -cp "$OUT" org.fit3.nexus.DiagnosticTests
cc -std=c11 -Wall -Wextra -Werror -fsanitize=undefined -o "$OUT/games" tests/games.c
"$OUT/games"
javac -d "$OUT" "$P/KeyboardDraft.java" tests/KeyboardTests.java
java -cp "$OUT" org.fit3.nexus.KeyboardTests
cc -std=c11 -Wall -Wextra -Werror -fsanitize=undefined -o "$OUT/keyboard_native" tests/keyboard_native.c
"$OUT/keyboard_native"
javac -cp "$OUT" -d "$OUT" tests/InstallTests.java
java -cp "$OUT" org.fit3.nexus.InstallTests
javac -d "$OUT" "$P/FaceLibrary.java" tests/FaceTests.java
java -cp "$OUT" org.fit3.nexus.FaceTests
javac -cp "$OUT" -d "$OUT" "$P/FaceFormat.java" tests/FaceFormatTests.java
java -cp "$OUT" org.fit3.nexus.FaceFormatTests
javac -cp "$OUT" -d "$OUT" "$P/FaceResources.java" tests/FaceResourcesTests.java
java -cp "$OUT" org.fit3.nexus.FaceResourcesTests
javac -cp "$OUT" -d "$OUT" "$P/FaceEdit.java" tests/FaceEditTests.java
java -cp "$OUT" org.fit3.nexus.FaceEditTests
javac -d "$OUT" "$P/SimpleStatus.java" tests/SimpleStatusTests.java
java -cp "$OUT" org.fit3.nexus.SimpleStatusTests
javac -cp "$OUT" -d "$OUT" tests/AutoInstallTests.java
java -cp "$OUT" org.fit3.nexus.AutoInstallTests
