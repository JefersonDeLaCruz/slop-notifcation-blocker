# App icon

White angular "SWAG" lettering on black, drawn as a vector adaptive icon.

- `drawable/ic_launcher_foreground.xml`: lettering, inside the 66dp adaptive icon safe zone.
- `drawable/ic_launcher_background.xml`: solid black.
- `mipmap-anydpi/ic_launcher*.xml`: combines both. The lettering is also the `monochrome` layer.

With themed icons on (Android 13 or later, if the launcher supports them), the launcher recolours the
icon from the wallpaper palette. Otherwise it stays white on black.
