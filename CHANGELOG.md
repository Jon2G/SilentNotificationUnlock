# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.2.0] - 2026-12-08

### Added
- Completely mute Android System: Settings **Show notifications** and shade **Turn off notifications** for formerly non-blockable system channels
- Shade long-press on a locked channel shows Alert / Silent and saves the choice

### Fixed
- LSPosed **Module recommended** includes System Framework and Android System (legacy `xposedscope` lists both `android` and `system`; the manager swaps those names)

### Notes
- Muting Android System can hide developer / critical alerts. Use at your own risk.

## [0.1.0] - 2026-12-07

First public Magisk/KernelSU + LSPosed release. Unlocks the stock Settings **Importance** control (Default ↔ Silent) for OEM/system-locked notification channels — e.g. Android system → Important developer messages.

### Added
- LSPosed hooks in Settings (`isChannelConfigurable`, clear `AppRow.lockedImportance`) and system_server (`isImportanceLockedByCriticalDeviceFunction` / `isImportanceLockedByOEM`)
- Flashable Magisk/KSU zip that installs the Xposed APK
- Module icon and WebUI stub
- GitHub Actions release workflow and Magisk `updateJson`

### Notes
- Validated on Pixel 11 Pro XL (Android 17): Important developer messages Silent/Default round-trips; Silent survives reboot
- Does not force channel blockability (“Show notifications” stays locked for non-blockable system channels)
- Silencing system channels can hide developer / critical alerts

[Unreleased]: https://github.com/Jon2G/SilentNotificationUnlock/compare/v0.2.0...HEAD
[0.2.0]: https://github.com/Jon2G/SilentNotificationUnlock/releases/tag/v0.2.0
[0.1.0]: https://github.com/Jon2G/SilentNotificationUnlock/releases/tag/v0.1.0
