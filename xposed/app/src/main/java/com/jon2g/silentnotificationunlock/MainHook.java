package com.jon2g.silentnotificationunlock;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * Re-enables Settings channel Importance (Default ↔ Silent) when Android locks it
 * (e.g. android / DEVELOPER_IMPORTANT: mImportanceLockedDefaultApp).
 *
 * Settings gate: {@code NotificationPreferenceController.isChannelConfigurable}
 * NMS gate: {@code NotificationChannel.isImportanceLockedByCriticalDeviceFunction}
 */
public class MainHook implements IXposedHookLoadPackage {
    private static final String TAG = "SilentNotificationUnlock";

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if ("com.android.settings".equals(lpparam.packageName)) {
            log("Hooking Settings for channel Importance unlock");
            hookIsChannelConfigurable(lpparam.classLoader);
            hookRecordCanBeBlocked(lpparam.classLoader);
            hookNotificationChannelLocks(lpparam.classLoader);
            log("Settings hooks installed");
            return;
        }
        if ("android".equals(lpparam.packageName)) {
            log("Hooking system_server for channel Importance unlock");
            hookNotificationChannelLocks(lpparam.classLoader);
            log("system_server hooks installed");
        }
    }

    /** Force Importance preference configurable in Settings. */
    private void hookIsChannelConfigurable(ClassLoader cl) {
        Class<?> clazz = XposedHelpers.findClassIfExists(
                "com.android.settings.notification.app.NotificationPreferenceController", cl);
        if (clazz == null) {
            log("NotificationPreferenceController not found");
            return;
        }
        try {
            XposedBridge.hookAllMethods(clazz, "isChannelConfigurable", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    param.setResult(true);
                }
            });
            log("hooked NotificationPreferenceController.isChannelConfigurable");
        } catch (Throwable t) {
            log("isChannelConfigurable hook failed: " + t);
        }
    }

    /** Clear AppRow.lockedImportance after NMS isImportanceLocked. */
    private void hookRecordCanBeBlocked(ClassLoader cl) {
        Class<?> clazz = XposedHelpers.findClassIfExists(
                "com.android.settings.notification.NotificationBackend", cl);
        if (clazz == null) {
            log("NotificationBackend not found");
            return;
        }
        try {
            XposedBridge.hookAllMethods(clazz, "recordCanBeBlocked", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    if (param.args.length < 2 || param.args[1] == null) {
                        return;
                    }
                    try {
                        XposedHelpers.setBooleanField(param.args[1], "lockedImportance", false);
                    } catch (Throwable ignored) {
                    }
                }
            });
            log("hooked NotificationBackend.recordCanBeBlocked");
        } catch (Throwable t) {
            log("recordCanBeBlocked hook failed: " + t);
        }
    }

    /**
     * Allow NMS (and Settings copies of the channel) to accept importance changes
     * for critical-device / OEM locked channels.
     */
    private void hookNotificationChannelLocks(ClassLoader cl) {
        Class<?> clazz = XposedHelpers.findClassIfExists("android.app.NotificationChannel", cl);
        if (clazz == null) {
            log("NotificationChannel not found");
            return;
        }
        hookBooleanFalse(clazz, "isImportanceLockedByCriticalDeviceFunction");
        hookBooleanFalse(clazz, "isImportanceLockedByOEM");
        // Do not force isBlockable — keeps "Show notifications" locked for
        // non-blockable system channels while still allowing Importance/Silent.
    }

    private void hookBooleanFalse(Class<?> clazz, String method) {
        try {
            XposedBridge.hookAllMethods(clazz, method, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    param.setResult(false);
                }
            });
            log("hooked NotificationChannel." + method + " → false");
        } catch (Throwable t) {
            log(method + " hook failed: " + t);
        }
    }

    private static void log(String msg) {
        XposedBridge.log(TAG + ": " + msg);
    }
}
