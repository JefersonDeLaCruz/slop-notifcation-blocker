# Voicemail blocking

Stops the carrier voicemail notification from appearing or making a sound. No root needed.

## How it works

`FirewallListenerService` snoozes the voicemail notification for 10 years instead of cancelling it.
Cancelling happens after Android has posted the notification, so it can still flash or make a sound.
Android remembers a snooze by notification key, including across reboots, and checks it before posting.

- Blocking is **off by default**. The user turns it on in the app.
- When it is turned on, voicemail notifications already showing are hidden too.
- When it is turned off, the hidden notifications come back if they are still pending.

## What is blocked

`VoicemailRule` requires the package `com.android.phone` and one of:

- group `VOICE_MAIL_GROUP_KEY` (Samsung)
- channel `voiceMail` (stock Android)

Captured on a Galaxy S24 Ultra (SM-S928B, Android 17):

| SIM | ID | Tag | Channel |
|---|---|---|---|
| 1 | 3 | none | `SIM 1` |
| 2 | 2 | none | `SIM 2[SEC_SIM2]` |

These channels are general SIM channels that Samsung locks, so they cannot be turned off in
Settings. The rule never matches on the channel name `SIM 1`/`SIM 2`, title or text.

Other notifications can be added with the [picker](../block-picker/README.md).

## Limits

- The first notification for each key can appear once. If one is already showing when blocking is
  turned on, that one is used and later ones are silent.
- If another phone alert reuses a blocked ID, it stays hidden until the next sync (about 5 minutes
  while the phone is awake, or when the app is opened). It is then released.
- Turn blocking off **before uninstalling**. The snooze belongs to Android and outlives the app.
- After a reboot, a key with no pending voicemail cannot be released immediately. With blocking off,
  the next voicemail is hidden at first and released at the next sync.

## Verification

- Unit tests: `./gradlew :app:testDebugUnitTest`
- Android 17 emulator, using a stand-in app that posted copies of the Samsung notifications: repeat
  posts, clear and repost, missed call on the same channel, reused ID, reboot and unblocking.
- On the S24 Ultra, Android diverted a voicemail notification for each SIM before posting it
  (2026-12-28 00:22). Both came at the same second, so they may be the phone refreshing its
  notifications rather than new voicemails.
