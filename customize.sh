#!/system/bin/sh
# Install LSPosed companion APK to a Magisk-stable path.

ui_print "- SilentNotificationUnlock"

PERSIT_DIR="/data/adb/SilentNotificationUnlock"
mkdir -p "$PERSIT_DIR"

PKG=com.jon2g.silentnotificationunlock
APK="$MODPATH/xposed/SilentNotificationUnlock_xposed.apk"
STABLE_APK="/data/adb/modules/SilentNotificationUnlock/xposed/SilentNotificationUnlock_xposed.apk"

if [ -f "$APK" ]; then
    ui_print "- Installing LSPosed companion APK"
    pm install -r "$APK" >/dev/null 2>&1 || pm install -r --user 0 "$APK" >/dev/null 2>&1
    mkdir -p "$(dirname "$STABLE_APK")"
    cp "$APK" "$STABLE_APK"
    chmod 644 "$STABLE_APK"
    ui_print "- Enable in LSPosed → Settings + System Framework (or run scripts/enable-lsposed.sh), then reboot"
else
    ui_print "! Missing xposed APK in module zip"
fi

ui_print "- Reboot required"
set_perm_recursive "$MODPATH" 0 0 0755 0644
