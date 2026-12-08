# SilentNotificationUnlock

KernelSU/Magisk + **LSPosed** module that unlocks stock notification controls for OEM/system-locked channels — e.g. **Android system → Important developer messages**:

- Settings **Importance** (Default / Alert ↔ Silent)
- Settings **Show notifications** (mute the whole Android System package)
- Shade long-press **Alert / Silent** and **Turn off notifications**

No companion app list. Changes go through the normal Settings / SystemUI → `NotificationBackend` / `INotificationManager` paths.

## Requirements

- Root (KernelSU / Magisk)
- LSPosed (Zygisk) — enable this module for **System Framework**, **Android System**, **Settings** (`com.android.settings`), and **SystemUI** (`com.android.systemui`), then reboot. Those four are on **Module recommended**. LSPosed swaps the legacy names: `android` in `xposedscope` is System Framework, `system` is Android System.

## Install

1. Flash `SilentNotificationUnlock-v*.zip` in KernelSU/Magisk (installs the Xposed APK via `pm`).
2. Enable in LSPosed for System Framework + Android System + Settings + SystemUI, or run `scripts/enable-lsposed.sh`.
3. Reboot.
4. Open a locked channel → set **Silent**, or turn **Show notifications** off for Android system. Long-press a notification in the shade for Alert / Silent / Turn off.

## How it works

Locked channels (e.g. `DEVELOPER_IMPORTANT`) have `mImportanceLockedDefaultApp=true` / non-blockable. Settings disables Importance and the package mute switch via `AppRow.lockedImportance` / `systemApp`; shade guts show a non-configurable message when `mIsNonblockable` is set.

This module hooks:

- Settings: `isChannelConfigurable` → true; clears `AppRow.lockedImportance` and `systemApp`
- system_server: channel importance locks / `isBlockable`; `isImportanceLocked` → false
- SystemUI: same channel hooks; shade long-press shows Alert / Silent and **Turn off notifications**

## Local build

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
cd xposed && ./gradlew :app:assembleRelease && cd ..
OUT_DIR=./out ./scripts/pack-module.sh
# → out/SilentNotificationUnlock-v0.2.0.zip
```

## Release

1. Bump `version` / `versionCode` in `module.prop` (and Xposed `versionName` / `versionCode` if needed).
2. Add a Keep a Changelog section in `CHANGELOG.md`.
3. Push a tag matching `module.prop` `version` (e.g. `v0.2.0`), or run **Release module** via Actions.
4. After the release job, commit the CI-updated `update.json` on `main` if Magisk updater clients should see the new zip from `main`.

## Risk

Silencing or fully muting Android System can hide developer / critical alerts you may want. Use at your own risk.
