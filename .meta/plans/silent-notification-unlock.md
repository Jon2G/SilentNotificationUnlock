# SilentNotificationUnlock — design plan

Decided by Jonathan, Nov 29, 2026. Name and objective defined. Repo Jon2G/SilentNotificationUnlock created Nov 29, 2026 (main initialized with README + Android .gitignore); plan placed at `.meta/plans/silent-notification-unlock.md` on branch `meta`.

## Decisions

- **Name:** SilentNotificationUnlock.
- **Form: LSPosed module.** (Not a Magisk module — this one hooks at the framework level, per Jonathan's original idea.)
- **Focus: system notifications.** The ones Android does not let you silence natively — persistent / non-dismissible system notifications.
- **Selection: per app and per channel.** The user picks which apps/channels to silence; everything else untouched.

## Objective

Let Jonathan silence system notifications that Android exposes no toggle for, choosing them app by app and channel by channel, without silencing notifications he wants to keep.

## Proposed approach (to verify in Cursor before building)

- Hook the notification path used to rank / post system notifications, so a selected app+channel is delivered silently (no sound, no vibration, no heads-up) rather than blocked outright — the notification itself should still exist, just quiet.
- Persist selections (app + channel) in the module's own storage so they survive reboots and app updates; re-apply on boot.
- Companion UI: list installed apps, expand to their notification channels, per-channel silence toggle. (Scope of the UI — in-module app vs. LSPosed manager UI — is an open question below.)

## Open questions (Jonathan to confirm in Cursor)

1. Which system apps/channels are the actual annoyance? A concrete list decides the first hook target and the test case.
2. Silence vs. hide: should a silenced notification still show in the shade silently, or be suppressed entirely?
3. Hook target: confirm which service/method carries the silence decision on the Pixel 11's Android version before coding (do not assume the pre-Android-14 path).
4. UI home: standalone companion app, or settings inside the LSPosed module UI?

## Next steps

1. Repo + plan done (Nov 29, 2026): Jon2G/SilentNotificationUnlock, branch `meta`, plan at `.meta/plans/silent-notification-unlock.md`.
2. Battery-saver module (AllowBatterySaverWhileCharging, named Nov 29, 2026): repo + plan next.
3. Prototype first: silence one system notification channel on the Pixel 11 before building the full per-channel UI.
