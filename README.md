# SilentNotificationUnlock

KernelSU/Magisk + **LSPosed** module that unlocks the stock Settings **Importance** control (Default ↔ Silent) for OEM/system-locked notification channels — e.g. **Android system → Important developer messages**.

No companion app list. You change Importance in Settings; Settings still calls `NotificationBackend.updateChannel`.

## Requirements

- Root (KernelSU / Magisk)
- LSPosed (Zygisk) — enable this module for **Settings** (`com.android.settings`) and **System Framework** (`system`), then reboot

## Install

1. Flash `SilentNotificationUnlock-v*.zip` in KernelSU/Magisk (installs the Xposed APK via `pm`).
2. Enable in LSPosed for Settings + System Framework, or run `scripts/enable-lsposed.sh`.
3. Reboot.
4. Open the locked channel → set **Silent**.

## How it works

Locked channels (e.g. `DEVELOPER_IMPORTANT`) have `mImportanceLockedDefaultApp=true` / non-blockable. Settings disables Importance via `NotificationPreferenceController.isChannelConfigurable`; NotificationManagerService rejects importance writes while the critical-device lock is set.

This module hooks:

- Settings: `isChannelConfigurable` → true; clears `AppRow.lockedImportance`
- system_server: `NotificationChannel.isImportanceLockedByCriticalDeviceFunction` / `isImportanceLockedByOEM` → false

## Local build

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
cd xposed && ./gradlew :app:assembleRelease && cd ..
OUT_DIR=./out ./scripts/pack-module.sh
```

## Release

1. Bump `version` / `versionCode` in `module.prop` (and Xposed `versionName` / `versionCode` if needed).
2. Add a Keep a Changelog section in `CHANGELOG.md`.
3. Push a tag matching `module.prop` `version` (e.g. `v0.1.0`), or run **Release module** via Actions.
4. After the release job, commit the CI-updated `update.json` on `main` if Magisk updater clients should see the new zip from `main`.

## Risk

Silencing system channels can hide developer / critical alerts you may want. Use at your own risk.
