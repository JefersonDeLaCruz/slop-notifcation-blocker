# Block log

`MainActivity` shows the blocking switch, a button to grant notification access and the history of
blocked notifications, newest first. `FirewallDatabase` keeps the history in a local SQLite database.
Nothing leaves the device, and app backup is disabled.

Each entry shows the title, text, time and SIM (or app name for picked
notifications), plus one of:

- **Blocked before it appeared**: Android diverted it before posting.
- **Already visible when blocked**: it was posted first, so it may have been seen or heard.

## Limits

Android does not tell the app when it diverts a snoozed notification. The service reads the snoozed
list about every 5 minutes while the phone is awake, and whenever the app is opened. Android keeps
only the latest notification per SIM, so several voicemails between two reads appear as one entry.
