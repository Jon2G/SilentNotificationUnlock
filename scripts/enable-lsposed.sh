#!/usr/bin/env bash
# Register the LSPosed module with Settings + System Framework + SystemUI scope.
# Prefer PackageManager /data/app path (Magisk-only apk_path often fails to inject).
set -euo pipefail
SERIAL="${1:-$(adb get-serialno)}"
PKG=com.jon2g.silentnotificationunlock
STABLE=/data/adb/modules/SilentNotificationUnlock/xposed/SilentNotificationUnlock_xposed.apk
DEV_TMP="${HOME}/dev/tmp/SilentNotificationUnlock"
mkdir -p "$DEV_TMP"
OUT="$DEV_TMP/lspd_modules_config.db"

APK_PATH="$(adb -s "$SERIAL" shell pm path "$PKG" 2>/dev/null | head -1 | tr -d '\r' | sed 's/^package://')"
if [ -z "$APK_PATH" ]; then
  adb -s "$SERIAL" shell "su -c \"test -f $STABLE\"" || {
    echo "Missing installed $PKG and $STABLE — flash the Magisk/KSU module first" >&2
    exit 1
  }
  APK_PATH="$STABLE"
fi

adb -s "$SERIAL" shell 'su -c "cp /data/adb/lspd/config/modules_config.db /data/local/tmp/modules_config.db; chmod 644 /data/local/tmp/modules_config.db"'
adb -s "$SERIAL" pull /data/local/tmp/modules_config.db "$OUT" >/dev/null
sqlite3 "$OUT" "INSERT OR REPLACE INTO modules(module_pkg_name, apk_path) VALUES ('$PKG', '$APK_PATH');"
sqlite3 "$OUT" "INSERT OR REPLACE INTO modules_state(module_pkg_name, user_id, enabled, scope_request_blocked) VALUES ('$PKG', 0, 1, 0);"
sqlite3 "$OUT" "DELETE FROM scope WHERE module_pkg_name='$PKG';"
sqlite3 "$OUT" "INSERT OR REPLACE INTO scope(module_pkg_name, app_pkg_name, user_id) VALUES ('$PKG', 'com.android.settings', 0);"
# Scope DB: "system" is System Framework, "android" is Android System.
# APK xposedscope lists the opposite names; LSPosed swaps them for the recommended list.
sqlite3 "$OUT" "INSERT OR REPLACE INTO scope(module_pkg_name, app_pkg_name, user_id) VALUES ('$PKG', 'system', 0);"
sqlite3 "$OUT" "INSERT OR REPLACE INTO scope(module_pkg_name, app_pkg_name, user_id) VALUES ('$PKG', 'android', 0);"
sqlite3 "$OUT" "INSERT OR REPLACE INTO scope(module_pkg_name, app_pkg_name, user_id) VALUES ('$PKG', 'com.android.systemui', 0);"
adb -s "$SERIAL" push "$OUT" /data/local/tmp/modules_config.db >/dev/null
adb -s "$SERIAL" shell 'su -c "cp /data/local/tmp/modules_config.db /data/adb/lspd/config/modules_config.db; rm -f /data/adb/lspd/config/modules_config.db-wal /data/adb/lspd/config/modules_config.db-shm; chmod 666 /data/adb/lspd/config/modules_config.db"'
echo "Enabled $PKG → $APK_PATH (System Framework + Android System + Settings + SystemUI) on $SERIAL — reboot required"
