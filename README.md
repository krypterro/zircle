# Zircle

<img src="https://git.zino.mx/zinomx/zircle/raw/branch/master/.github/images/repository-icon.png" alt="Zircle" width="120" align="left">

<b>Zircle</b> is a fast and free multi-language code editor for Android.

This repository contains the complete source code and the build instructions for the project.  
You can contribute by reporting issues, suggesting features, or submitting pull requests.

[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](https://www.apache.org/licenses/LICENSE-2.0)

## Build instructions

### Prerequisites

* At least **1,11GB** of free disk space: **144,7MB** for source codes and around **965,3MB** for
  files generated after building all variants
* **4GB** of RAM
* **macOS** or **Linux**-based operating system. **Windows** platform is supported by
  using [Git Bash](https://gitforwindows.org/).

### Building

1. `$ git clone --recursive https://git.zino.mx/zinomx/zircle.git zircle`
   — clone **Zircle** with submodules
2. In case you forgot the `--recursive` flag, `cd` into `zircle` directory
   and: `$ git submodule init && git submodule update --init --recursive --depth=1`
3. Create `local.properties` file with the following properties:  
   `KEYSTORE_PATH`: absolute path to the keystore file  
   `KEYSTORE_PASSWORD`: password for the keystore  
   `KEY_ALIAS`: key alias that will be used to sign the app  
   `KEY_PASSWORD`: key password  
   **Warning**: keep this file safe and make sure nobody, except you, has access to it.
4. `$ cd zircle`
5. Now you can open the project using **[Android Studio](https://developer.android.com/studio/)** or
   build manually from the command line: `./gradlew assembleRelease`.

#### Available flavors

* `gms`: flavor that includes Google Play dependencies.
* `foss`: flavor without closed-source libraries. ZinoMX builds and releases this variant.

## Translations

Open an issue in this repository to propose a translation or correction.

## Screenshots

<img src="https://git.zino.mx/zinomx/zircle/raw/branch/master/.github/images/repository-screenshots.png">

## License

```
Copyright Squircle CE contributors.

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

   http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```

---

## Local build & sideload notes (Zino MX fork)

> Everything below is specific to this fork and the build machine
> (`/home/zino/Dev/squircle`, Vultr VPS, Ubuntu, no passwordless sudo).
> It supplements — not replaces — the upstream build instructions above.

### Toolchain (this machine)

JDK, Android SDK, cmdline-tools and platform-tools live under `~/Dev/toolchains/`:

```bash
export JAVA_HOME=/home/zino/Dev/toolchains/jdk-17
export ANDROID_HOME=/home/zino/Dev/toolchains/android-sdk
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/build-tools/36.0.0:$PATH"
```

Versions in use: Temurin 17.0.20, Gradle 8.13 wrapper, AGP 8.13.2,
Kotlin 2.3.0, platform android-36, build-tools 36.0.0, NDK 29.0.14206865.

### Building the release APK

Build the **foss** flavor (release, signed with the local keystore):

```bash
cd /home/zino/Dev/squircle
./gradlew :app:assembleFossRelease \
  -PtargetSdk=35 \
  -PappId=com.zino.zircle
```

Gradle property overrides (added to this fork — see
`app/build.gradle.kts` and `build-logic/convention/.../ApplicationModulePlugin.kt`):

* `-PtargetSdk=N` — override the target SDK (default 36; use **35** for sideloading).
* `-PappId=com.example.app` — override the application ID.

Output: `app/build/outputs/apk/foss/release/app-foss-release.apk`

### CRITICAL: the package-name gotcha (why `com.blacksquircle.ui` won't sideload)

On Android 15/16 devices, sideloading a build of this app under the original
package name **`com.blacksquircle.ui` fails with a bare "App not installed"** —
even with Play Protect, Samsung Auto Blocker and app protection all disabled.
Root cause: **Play Protect's app-impersonation protection**. The package name
matches a real app on the Play Store, and the sideload is signed with a
different key (ours), so the install-time verifier rejects it. There is no
toggle that disables this on Android 16. F-Droid's client (a package with no
Play Store counterpart) installs fine on the same phone — that is the control
that confirms the diagnosis.

**Fix: build under a different application ID** (no Play Store counterpart),
e.g. `-PappId=com.zino.zircle`. Same app, same code, installs normally.
Keep the SAME keystore for future updates — updates must match both the
package name and the signing certificate.

### Re-sign with all signature schemes (v1+v2+v3)

AGP signs release builds with v2/v3 only. Some installers are pickier; this
fork re-signs with v1+v2+v3 to match the profile of known-good sideloads
(e.g. F-Droid APKs). The keystore is `app/keystore.jks` (alias `squircle`,
`CN=Zircle, OU=ZinoMX`). Passwords are in `local.properties`
(`KEYSTORE_PATH` there is relative — resolve it as `app/keystore.jks`):

```bash
cd /home/zino/Dev/squircle
KP=$(grep KEYSTORE_PASSWORD local.properties | cut -d= -f2)
KA=$(grep KEY_ALIAS local.properties | cut -d= -f2)
KPA=$(grep KEY_PASSWORD local.properties | cut -d= -f2)

apksigner sign \
  --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
  --ks app/keystore.jks --ks-key-alias "$KA" \
  --ks-pass "pass:$KP" --key-pass "pass:$KPA" \
  --out Zircle-release-v1v2v3.apk \
  app/build/outputs/apk/foss/release/app-foss-release.apk
```

Note: `apksigner verify --verbose` reports "v1: false" for minSdk >= 24 even
when v1 is present (it only verifies v1 on older SDKs). Confirm v1 by listing
`META-INF/*.SF`/`*.RSA` inside the APK.

### Pre-flight checks that have already been run (and passed)

```bash
apksigner verify --print-certs app-foss-release.apk   # valid cert, 2026-2053
zipalign -c -P 16 -v 4 app-foss-release.apk           # 16 KB page alignment OK
aapt2 dump badging app-foss-release.apk               # minSdk 24, targetSdk, ABI list
unzip -l app-foss-release.apk | grep "lib/"           # arm64-v8a + armeabi-v7a (+x86) present
sha256sum app-foss-release.apk                        # checksum for transfer verification
```

### Sending the APK to a phone (no PC involved)

```bash
# stage + serve over HTTP
cp app-foss-release.apk /tmp/apk-share/
cd /tmp/apk-share && python3 -m http.server 8080 --bind 0.0.0.0 &

# HTTPS tunnel (avoids carrier/HTTP corruption; docker group membership is enough)
docker run --rm -d --name cf-tunnel --network host \
  cloudflare/cloudflared tunnel --url http://localhost:8080
docker logs cf-tunnel | grep -oE "https://[a-z0-9-]+\.trycloudflare\.com" | head -1
```

Always tell the phone-side user to verify the downloaded file size matches
`ls -l` exactly — truncated downloads have caused false "it still fails"
reports. Kill the tunnel/server when done.

### Headless runtime test (Waydroid on the VPS)

Waydroid container service runs as root via systemd. A Wayland compositor is
required but none exists headless, so run one:

```bash
Xvfb :99 -screen 0 1024x1600x24 &
DISPLAY=:99 weston --backend=x11-backend.so --socket=wayland-0 --idle-time=0 &
waydroid session start
waydroid app install <apk>            # or: waydroid app launch com.zino.zircle
```

adb access to the container (no root needed for the client side):

```bash
# authorize once: inject the host adb pubkey into the container's data as root via docker
docker run --rm -v /home/zino/.local/share/waydroid/data:/data \
  -v /home/zino/.android/adbkey.pub:/adbkey.pub:ro alpine sh -c \
  'mkdir -p /data/misc/adb && cat /adbkey.pub >> /data/misc/adb/adb_keys'
adb connect 192.168.240.112:5555     # then: adb shell, screencap, input tap, uiautomator dump
```

The container is Android 13 (x86_64) — good for install/launch sanity, NOT a
reproduction of Android 16 phone behavior (which is where the impersonation
block lives).

### Code folding feature (this fork)

This fork adds code folding to the editor. Changes live in the
`sora-editor` submodule (fold-aware layout/renderer/touch + `CodeFoldManager`)
and the app layer (Settings → Editor → Code Folding toggle, Edit menu
Fold All/Unfold All, shortcuts Ctrl+Shift+[ / Ctrl+Shift+]).
Unit tests: `:sora-editor:editor:testDebugUnitTest --tests "*CodeFoldManagerTest"`.
Known v1 limit: folding works in line-break mode; Word Wrap auto-unfolds.
