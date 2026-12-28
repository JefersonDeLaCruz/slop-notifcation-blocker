# Signed release

`./gradlew :app:assembleRelease` writes `app/build/outputs/apk/release/app-release.apk`. The copy to
share is kept in `dist/`, which git ignores.

## Signing key

The key and its password are in `~/keystores/notifirewall/`, outside the repository:

- `release.jks`: the key.
- `keystore.properties`: its location, alias and passwords, read by `app/build.gradle.kts`.

Back up that folder privately and never share it. Android only accepts an update signed with the
same key. Without the folder, release builds are unsigned.

## Publishing an update

Raise `versionCode` and `versionName` in `app/build.gradle.kts` before building.

## Moving from a debug build

The two builds have different signatures, so the debug build must be uninstalled first. Turn
blocking off before that, because the snoozes belong to Android and outlive the app. The log is lost.
