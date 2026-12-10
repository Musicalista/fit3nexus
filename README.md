# Fit3 Nexus

An Android companion for the Samsung Galaxy Fit3 (SM-R390, firmware R390XXU0AZA3), written in plain Java with no
Gradle needed. It talks to the watch over the Samsung software's own Bluetooth channels and never flashes firmware.

## What it does

| Page | What |
|---|---|
| Apps / Games | install `.f3x` apps into a free Application Hub slot, with read-back check; back up the installed apps |
| Watch faces | keep a local face library, check OPPO v4 files, install a face on the watch (`AT^WF_ADD`, `AT^WF_SET`) |
| Music | choose the headphones and send songs or podcasts to the watch (F3S1, played by the Player app or the NuttX interface); control the phone player from the watch |
| Health | install Active (live heart rate, workouts, steps, a sweeping clock) |
| NuttX | install the NuttX app and send the NuttX interface (runs from RAM only) |
| Replies / Keyboard | quick replies and a keyboard preview |
| Settings | Bluetooth and notification access, test notifications, advanced diagnosis |

Status lines never claim more than what was confirmed. Everything that writes to the watch writes only under `/user`.

## Build

Without Gradle (Android `android.jar` and build-tools):

```sh
ANDROID_JAR=/path/android-30/android.jar BT=/path/build-tools sh tools/build-apk-nogradle.sh
```

With Gradle: JDK 17, Gradle 8.9, Android SDK 35, `gradle assembleDebug`.

The watch binaries in `app/src/main/assets` are not stored in this repository. Build them from
[nuttx-fit3](https://github.com/Musicalista/nuttx-fit3) and copy them in:

| Asset | From nuttx-fit3 |
|---|---|
| `assets/apps/active.f3x` | `tools/f3x/active.c` built with fit3-toolkit's `build_f3x.py` |
| `assets/apps/nxboot.f3x` | `tools/f3x/nxboot.c` (+ `tools/chainload/fit3_chainload.c`) |
| `assets/apps/player.f3x` | `tools/f3x/player.c` (+ `sbcenc.h`) |
| `assets/nuttx/step5.nxf3` | `sh tools/build_nuttx.sh <nuttx> <nuttx-apps> ui` -> `build/nuttx-ui.nxf3` |

A signing key is not included: create your own `debug.keystore` (password `android`) with `keytool`.

## Tests

```sh
bash tests/run.sh
```

JVM and C tests on synthetic data: F3X parsing, the install protocol, SAP framing and sessions, notifications, media policy,
reconnect policy, watch faces, keyboard and games. They do not cover Android itself or a real watch.

## Safety

- No firmware is written by this app; the Samsung software stays in place.
- Writes go only to `/user/hub`, `/user/nx`, `/user/wf` (watch faces) on the watch.
- `.f3x` files run native code: a valid structure does not mean the code is safe. Install only apps you trust.

## References

- Fit3Bridge protocol notes: https://github.com/GokulArumugam/Fit3Bridge/blob/main/docs/PROTOCOL.md
- fit3-toolkit: https://github.com/yksen/fit3-toolkit
- Fit3-App media codec (GPL-3.0, not included): https://github.com/yuriyurin/Fit3-App

No Samsung firmware or third-party source files are included. History: `CHANGELOG.md`. License: Apache-2.0 (`LICENSE`).
