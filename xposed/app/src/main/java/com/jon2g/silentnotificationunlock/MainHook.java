package com.jon2g.silentnotificationunlock;

import android.view.View;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * Unlocks Settings / shade Importance (Alert ↔ Silent) and package-level mute
 * (Show notifications / Turn off) for OEM/system-locked channels such as
 * Android system → Important developer messages.
 *
 * Settings: {@code isChannelConfigurable}, AppRow locks, channel blockable
 * NMS: importance locks + {@code isImportanceLocked} + {@code isBlockable}
 * Shade: SystemUI channel locks + guts Alert/Silent + Turn off
 */
public class MainHook implements IXposedHookLoadPackage {
    private static final String TAG = "SilentNotificationUnlock";
    private static final String SYSTEMUI = "com.android.systemui";

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if ("com.android.settings".equals(lpparam.packageName)) {
            log("Hooking Settings for Importance unlock + package mute");
            hookIsChannelConfigurable(lpparam.classLoader);
            hookRecordCanBeBlocked(lpparam.classLoader);
            hookNotificationChannelLocks(lpparam.classLoader);
            log("Settings hooks installed");
            return;
        }
        if ("android".equals(lpparam.packageName)) {
            log("Hooking system_server for Importance unlock + package mute");
            hookNotificationChannelLocks(lpparam.classLoader);
            hookIsImportanceLocked(lpparam.classLoader);
            log("system_server hooks installed");
            return;
        }
        if (SYSTEMUI.equals(lpparam.packageName)) {
            log("Hooking SystemUI for shade Alert/Silent + Turn off");
            hookNotificationChannelLocks(lpparam.classLoader);
            hookNotificationInfoGuts(lpparam.classLoader);
            log("SystemUI hooks installed");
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

    /**
     * Clear AppRow locks so {@code isAppBlockable} / Show notifications works.
     * NMS sets both {@code lockedImportance} and {@code systemApp} from
     * {@code isImportanceLocked}; either alone still blocks the package toggle.
     */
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
                    Object appRow = param.args[1];
                    try {
                        XposedHelpers.setBooleanField(appRow, "lockedImportance", false);
                    } catch (Throwable ignored) {
                    }
                    try {
                        XposedHelpers.setBooleanField(appRow, "systemApp", false);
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
     * Allow importance changes and treat channels as blockable so Settings /
     * SystemUI package mute UI is not stuck for critical-device channels.
     */
    private void hookNotificationChannelLocks(ClassLoader cl) {
        Class<?> clazz = XposedHelpers.findClassIfExists("android.app.NotificationChannel", cl);
        if (clazz == null) {
            log("NotificationChannel not found");
            return;
        }
        hookBooleanResult(clazz, "isImportanceLockedByCriticalDeviceFunction", false);
        hookBooleanResult(clazz, "isImportanceLockedByOEM", false);
        hookBooleanResult(clazz, "isBlockable", true);
    }

    /** Settings uses NMS.isImportanceLocked to mark systemApp / lockedImportance. */
    private void hookIsImportanceLocked(ClassLoader cl) {
        String[] candidates = {
                "com.android.server.notification.NotificationManagerService$INotificationManagerStub",
                "com.android.server.notification.NotificationManagerService",
                "com.android.server.notification.PreferencesHelper"
        };
        boolean hooked = false;
        for (String name : candidates) {
            Class<?> clazz = XposedHelpers.findClassIfExists(name, cl);
            if (clazz == null) {
                continue;
            }
            try {
                XposedBridge.hookAllMethods(clazz, "isImportanceLocked", new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        param.setResult(false);
                    }
                });
                log("hooked " + name + ".isImportanceLocked → false");
                hooked = true;
            } catch (Throwable t) {
                log(name + ".isImportanceLocked hook failed: " + t);
            }
        }
        if (!hooked) {
            log("isImportanceLocked: no target class found");
        }
    }

    /**
     * Shade long-press: show Alert/Silent and Turn off for formerly
     * non-blockable channels; allow saveImportance to write.
     */
    private void hookNotificationInfoGuts(ClassLoader cl) {
        Class<?> clazz = XposedHelpers.findClassIfExists(
                "com.android.systemui.statusbar.notification.row.NotificationInfo", cl);
        if (clazz == null) {
            log("NotificationInfo not found");
            return;
        }
        try {
            XposedBridge.hookAllMethods(clazz, "bindInlineControls", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    unlockGutsMenu(param.thisObject);
                }
            });
            log("hooked NotificationInfo.bindInlineControls");
        } catch (Throwable t) {
            log("bindInlineControls hook failed: " + t);
        }
        try {
            XposedBridge.hookAllMethods(clazz, "saveImportance", new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    try {
                        XposedHelpers.setBooleanField(param.thisObject, "mIsNonblockable", false);
                    } catch (Throwable t) {
                        log("saveImportance before failed: " + t);
                    }
                }
            });
            log("hooked NotificationInfo.saveImportance");
        } catch (Throwable t) {
            log("saveImportance hook failed: " + t);
        }
    }

    private void unlockGutsMenu(Object info) {
        try {
            if (!(info instanceof View)) {
                return;
            }
            boolean wasNonblockable = false;
            try {
                wasNonblockable = XposedHelpers.getBooleanField(info, "mIsNonblockable");
            } catch (Throwable ignored) {
            }
            XposedHelpers.setBooleanField(info, "mIsNonblockable", false);
            View root = (View) info;
            if (wasNonblockable) {
                setGone(root, "non_configurable_text");
                setGone(root, "non_configurable_call_text");
                setGone(root, "non_configurable_multichannel_text");
                setVisible(root, "interruptiveness_settings");
            }
            // Package mute: Turn off → ChannelEditorDialog → setNotificationsEnabledForPackage
            View turnOff = findChild(root, "turn_off_notifications");
            if (turnOff != null && turnOff.hasOnClickListeners()) {
                turnOff.setVisibility(View.VISIBLE);
            }
        } catch (Throwable t) {
            log("unlockGutsMenu failed: " + t);
        }
    }

    private static void setGone(View root, String idName) {
        setVisibility(root, idName, View.GONE);
    }

    private static void setVisible(View root, String idName) {
        setVisibility(root, idName, View.VISIBLE);
    }

    private static View findChild(View root, String idName) {
        int id = root.getResources().getIdentifier(idName, "id", SYSTEMUI);
        if (id == 0) {
            log("missing id " + idName);
            return null;
        }
        return root.findViewById(id);
    }

    private static void setVisibility(View root, String idName, int visibility) {
        View child = findChild(root, idName);
        if (child != null) {
            child.setVisibility(visibility);
        }
    }

    private void hookBooleanResult(Class<?> clazz, String method, boolean result) {
        try {
            XposedBridge.hookAllMethods(clazz, method, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    param.setResult(result);
                }
            });
            log("hooked " + clazz.getSimpleName() + "." + method + " → " + result);
        } catch (Throwable t) {
            log(method + " hook failed: " + t);
        }
    }

    private static void log(String msg) {
        XposedBridge.log(TAG + ": " + msg);
    }
}
