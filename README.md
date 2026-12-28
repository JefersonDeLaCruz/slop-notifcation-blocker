# slop notification blocker

i made this app just to block one annoying notification that i could not get rid of: the carrier
voicemail one.

idgaf if there is an easier way to do it. it only cost me two prompts and a cup of coffee.

it's not meant for general use lolol

## what it does

- blocks the voicemail notification **before** it shows up. no sound, no flash, no icon
- lets you pick any other notification and block that one too
- keeps a little log of what it blocked, so you can feel powerful
- no root, no internet permission
- has a sick logo

## how

it snoozes the notification for 10 years. that's it, that's the trick.

android remembers the snooze and hides the next ones by itself. see you in 2036.

## does it work on my phone

works on my s24 ultra (android 17). needs android 8 or newer. anything else, good luck.

if your voicemail still shows up, use "Pick a notification to block" while it's on screen. if your
phone gives every voicemail a new id, you're cooked, sorry.

## build it

```
./gradlew :app:assembleDebug
```

install it, give it notification access, turn on the switch, done.

**turn the switch off before you uninstall.** android keeps the snooze even without the app, so your
voicemail notifications would stay hidden until 2036. funny, but don't.

## the serious stuff

it's in [docs](docs), written by someone more professional than me (the ai).

no support, no roadmap, no warranty. if it breaks, it breaks.
