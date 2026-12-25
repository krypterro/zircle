# Local build, signing, and sideload notes (Zino MX fork)

These notes are specific to the ZinoMX build host (`/home/zino/Dev/squircle`,
Ubuntu VPS, no passwordless sudo). They supplement the README build
instructions.

## Toolchain

JDK, Android SDK, cmdline-tools and platform-tools live under
`~/Dev/toolchains/`:

```bash
export JAVA_HOME=/home/zino/Dev/toolchains/jdk-17
export ANDROID_HOME=/home/zino/Dev/toolchains/android-sdk
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/build-tools/36.0.0:$PATH"
```

Versions in use: Temurin 17.0.20, Gradle 8.13 wrapper, AGP 8.13.2,
Kotlin 2.3.0, platform android-36, build-tools 36.0.0, NDK 29.0.14206865.

## Building the release APK

Build the **foss** flavor (release, signed with the local keystore):

```bash
cd /home/zino/Dev/squircle
./gradlew :app:assembleFossRelease \
  -PtargetSdk=35 \
  -PappId=com.zino.zircle
```

Gradle property overrides (added to this fork — see
`app/build.gradle.kts` and `build-logic/convention/.../ApplicationModulePlugin.kt`):

- `-PtargetSdk=N` — override the target SDK (default 36; use **35** for sideloading).
- `-PappId=com.example.app` — override the application ID.

Output: `app/build/outputs/apk/foss/release/app-foss-release.apk`

## The package-name gotcha

On Android 15/16 devices, sideloading a build of this app under the original
package name `com.blacksquircle.ui` fails with a bare "App not installed" —
even with Play Protect, Samsung Auto Blocker and app protection all disabled.
Root cause: **Play Protect's app-impersonation protection**. The package name
matches a real app on the Play Store, and the sideload is signed with a
different key, so the install-time verifier rejects it. There is no toggle
that disables this on Android 16.

**Fix: build under a different application ID** (no Play Store counterpart),
e.g. `-PappId=com.zino.zircle`. Same app, same code, installs normally.
Keep the SAME keystore for future updates — updates must match both the
package name and the signing certificate.

## Re-sign with all signature schemes (v1+v2+v3)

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

## Pre-flight checks

```bash
apksigner verify --print-certs app-foss-release.apk   # valid cert, 2026-2053
zipalign -c -P 16 -v 4 app-foss-release.apk           # 16 KB page alignment OK
aapt2 dump badging app-foss-release.apk               # minSdk 24, targetSdk, ABI list
unzip -l app-foss-release.apk | grep "lib/"           # arm64-v8a + armeabi-v7a (+x86) present
sha256sum app-foss-release.apk                        # checksum for transfer verification
```

## Sending the APK to a phone (no PC involved)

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

## Headless runtime test (Waydroid on the VPS)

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

## Code folding unit tests

```bash
./gradlew :sora-editor:editor:testDebugUnitTest --tests "*CodeFoldManagerTest"
```

Known v1 limit: folding works in line-break mode; Word Wrap auto-unfolds.
