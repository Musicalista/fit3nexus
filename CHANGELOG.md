# Changelog

## 0.24
- Music > "Choose headphones for the watch Player" writes `/user/hub/headset.txt`.
- Player (`player.f3x`) is among the included apps: it plays the stored tracks in Bluetooth headphones on the Samsung software.

## 0.23
- Everything in English: interface, messages, comments and docs.
- New NuttX interface (step 5) with simpler touch: a tap is decided by where the finger went down and lifted.

## 0.22 — all together
- **Songs and podcasts on the watch** (from Fit3 Music): Music > "Send songs or podcasts to the watch". Converts on the phone
  (MediaCodec -> IMA ADPCM, F3S1 format) and writes only `/user/hub/s0..s7.f3s` and `/user/hub/musica.txt` over channel 29 of the
  Samsung software. They play in Bluetooth headphones from the Music app of the NuttX interface, without the phone. The Java encoder
  makes the same bytes as `tools/music/mkf3s.py` in nuttx-fit3.
- **NuttX interface** (step 5 of Fit3 Flash): NuttX page > installs the NuttX app (`nxboot.f3x`) and sends `/user/nx/step5.nxf3`.
  Runs from RAM only; restarting goes back to the Samsung software. Firmware flashing stays outside Nexus.
- **Active** (`assets/apps/active.f3x`, source in nuttx-fit3/tools/f3x/active.c): a clock with a sweeping second hand and shortcuts
  (date -> calendar, heart -> heart rate, favorite workout, steps), workouts with heart rate and steps, gestures (twist the wrist twice
  starts the workout; a flick pauses). 10/10 tests in the firmware emulator; not tested on the watch.
- Apps page: "Add included apps". Health page: installs Active.
- `tools/build-apk-nogradle.sh`: builds the APK without Gradle (aapt2, javac, d8, apksigner).
- **Watch faces on the watch**: Watch faces > "Install chosen face on the watch". The face file (OPPO v4, the same Galaxy Wearable
  installs; Nexus checks the format and CRCs first) goes to `/user/wf/f3nexus.bin`, and `00AT^WF_ADD=f3nexus.bin` makes the firmware
  check it, unpack it, add it to the face list and delete the file. Then `00AT^WF_SET=<id>,0=1` puts the face in use
  (answer `SET WF OK`). Read from the AZA3 firmware: AT command table at `0x2c2ecdcc`, WF_ADD at `0x2c1017b4`. Not tested on a watch.

## 0.21 — simpler install
The install looks for the first missing or empty slot by itself, stops on a read error and checks the slot again before
transferring. After writing, the whole file is read back and compared. 424 Java/C checks.

## 0.20 — simpler interface
Bigger buttons, technical details moved to Settings > Advanced options, short status lines that never claim a full connection
from BLE discovery alone.

## 0.16 – 0.19 — watch faces
Local watch face library (4 MiB limit, SHA-256 dedup), OPPO v4 validation, inspection and export of internal resources, offline
same-size resource edits with the CRC recomputed and the original kept. F3X inventory: reads the 16 slots, backs up valid files.

## 0.15 — F3X install
Install an F3X into an empty Hub slot over three authenticated RFCOMM sessions: slot read, upload with ACK and CRC32 per block,
full read-back. Occupied slots are refused. Protocol: https://github.com/yksen/fit3-toolkit/blob/master/docs/protocol.md

## 0.12 – 0.14 — keyboard
Keyboard preview on the phone (QWERTY and multi-tap), a script to prepare the upstream keyboard firmware for AZA3, and an
experimental native F3X keyboard that types ASCII on the watch (RAM only).

## 0.6 – 0.11 — music, interface
Experimental SAP music session forwarding play/pause/next/volume from the watch to the chosen phone player, later as a foreground
service with a limited reconnect budget (2, 5 and 15 s). Dark interface with cards, Canvas icons and bottom navigation; adaptive icon.

## 0.4 – 0.5 — SAP session and notifications
Paired BLE session: handshake, WatchInfo, battery, service 7 capability, notification send confirmed by the SAP ACK tied to the
notification's random ID. Outbound fragmentation within MTU/ATT limits; UTF-8 text cut without splitting characters.
