# Black Hole

An Android home screen with a black hole in the middle. Your apps orbit it as planets, and when you tap one, the hole swallows it and the app opens. When you leave the app, it comes back to its orbit.

<p>
<img src="pictures/home.png" width="240" alt="Home screen: a clock, a black hole with apps orbiting it as planets, and a galaxy button">
<img src="pictures/fall.png" width="240" alt="An app falling into the black hole">
<img src="pictures/apps.png" width="240" alt="The list of all apps, with a search bar">
</p>
<p>
<img src="pictures/lock.png" width="240" alt="The lock screen">
<img src="pictures/notifications.png" width="240" alt="The notification panel">
<img src="pictures/quick-settings.png" width="240" alt="Quick settings with the brightness ring around the black hole">
</p>

This was a hobby project. I came up with the idea and the look and tested it on my Realme C11 2021, and AI (Claude) wrote the code. I thought about selling it, then decided to share it here instead. I'm not working on it any more.

## Try it

The [demo page](https://github.com/Adityarana002/black-hole-demo) has an APK with the home screen and app list, for Android 10 and newer.

## What's in it

- A black hole drawn live with OpenGL ES 3
- Planets coloured from each app's own icon, with its logo carved in
- A second universe with its own ring of apps, behind the hole
- An app list with search
- Colours, fonts, wallpapers and widgets to change the look

The full version also has its own lock screen, notification panel, quick settings and open apps screen. Those need accessibility and notification access, and they work best on LineageOS.

## Build it

It's plain Java with no Gradle and no outside libraries. You need Node.js, a JDK and the Android SDK.

1. Make a folder with `build-tools` (the contents of an SDK build-tools version) and `platform/android.jar` (API 36) inside.
2. Set `BLACKHOLE_SDK` to that folder.
3. Run one of these:

```
node build.mjs             # full version
node build.mjs --friends   # home screen and app list only
```

The APK ends up in `out/`. The first build makes its own signing key in `key/`, so it can't update a copy you installed from the demo page.

## Where things are

| Folder | What it is |
| :-- | :-- |
| `src/` | The app |
| `assets/` | Shaders, fonts and wallpapers |
| `res/` | Icons, animations and themes |
| `helper/` | A small extra app for LineageOS that closes apps and switches things like flight mode |
| `test/` | Checks for the app's logic |
| `play/` | Scripts that made the pictures |

The fonts are under the SIL Open Font License. Their names and the licence are in `assets/licences.txt`.
