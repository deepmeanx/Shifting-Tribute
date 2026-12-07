# Shifting Tribute

Root-assisted Android minimal-mode manager. This repository is an intentionally conservative MVP.

## Current MVP

- Checks whether a root shell is available through libsu (KernelSU/Magisk-compatible root shell).
- Backs up the three global Android animation scale settings.
- Sets those animation scales to `0` in Minimal mode.
- Restores the exact backed-up values in Restore mode.
- Does not change boot images, system partitions, packages, radios, sensors, VPN state, telephony, or kernel parameters.

The app does **not** yet implement Bluetooth/GPS/NFC controls, background-app restrictions, or VPN keep-alive management. Those require per-device/API compatibility checks and explicit state handling. VPN and cellular connectivity are deliberately untouched.

## Build with GitHub Actions

1. Create a GitHub repository and push this project to `main`.
2. Open **Actions** and run **Android CI**, or push a commit.
3. Download the `shifting-tribute-debug` artifact from the workflow run.
4. Install the APK and grant root when prompted.

The workflow uses Gradle installed by `gradle/actions/setup-gradle`; no wrapper is included in this starter.

## Local build

Requires JDK 17 and Gradle 8.9+:

```bash
gradle assembleDebug
```

## Safety notes

- The backup is written before settings are changed.
- Restore refuses to run if the backup is incomplete or contains unexpected values.
- If the app is uninstalled before restoration, Android animation scales can be reset manually in Developer options or with `settings put global <key> 1` from a root shell.
- This is a prototype, not a guarantee of compatibility with every Android skin.
