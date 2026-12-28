# Block this picker

Lets the user block a notification the built-in voicemail rule does not recognise, for example on
phones where the dialer app posts voicemail. Open it with **Pick a notification to block**
(blocking must be on).

- Lists notifications showing now. Phone and dialer notifications come first.
- **Block** asks for confirmation, then hides the notification and later ones with the same key.
- **Blocked by you** lists the picks, each with **Unblock**.
- Group summaries and foreground service notifications are not listed.

## What a pick matches

`UserRule` matches the exact notification key (user, app, ID, tag, app UID) **and** its channel.
It never matches the whole app. If the app reuses the ID in another channel, that alert is shown
after the next sync.

## Groups

Android can snooze other notifications of a group when one of them is snoozed. The service handles
this as follows:

- `notificationsToHide` hides a summary only when all its remaining children are hidden.
- It waits 1.5 seconds before hiding a summary, because apps post summaries and children separately.
- `restoreCollateral` brings back notifications of the group that were snoozed along.
- It never snoozes the same key twice, because that made Android hide a visible sibling.

The `held` table records the keys this app snoozed, so snoozes made by the user are left alone.

## Limits

- Apps that use a new key for every notification cannot be blocked with a pick. The next one shows.
- Reinstalling the other app changes its key, so it has to be picked again.
- The first summary of a group can show briefly before it is hidden.

## Verification

Unit tests cover the matching and group decisions. On an Android 17 emulator with a stand-in app:
upgrade from database version 1, pick, repeat, reused ID, groups, bursts, a user snooze, unblock,
reboot and turning blocking off.
