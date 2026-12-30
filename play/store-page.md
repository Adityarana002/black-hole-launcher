# Store page for Black Hole

This text describes the Home-only version. It leaves out the lock screen, notification panel, quick settings, open-apps screen and brightness dial, because that version doesn't have them.

Paste only what's inside the grey boxes. The counts were made by a script on 29 December 2026 from the text in those boxes.

## App name

Limit 30. This is 26 characters.

```name
Black Hole: Space Launcher
```

On 29 December 2026 I found no app on Play India with this exact name, but plenty of games called "Black Hole" and a few "Space Launcher" apps. People may have to type the full name to find it. This was a store search, not a trademark check.

## Short description

Limit 80. This is 78 characters.

```short
A home screen where your apps are planets orbiting a live, animated black hole
```

## Full description

Limit 4,000. This is 2,416 characters.

```full
Black Hole replaces your phone's home screen with a 3D black hole. Your apps become planets on a ring around it, each one coloured from its own icon.

Tap an app and it falls into the hole as it opens. When you come back, the hole throws it out again.

Getting around
• Swipe around the ring to spin it. Six apps show at a time and the rest follow.
• Swipe up, or tap the galaxy, to see all your apps from A to Z, and search them by name.
• If your phone has work apps, they get their own page behind a briefcase button.
• Hold an app to put it on the ring, take it off, see its App info or uninstall it.
• Drag an app from the list to the exact place you want on the ring.
• Tap the black hole to fly through to a second universe with its own ring of apps. In the Auto colour, that one is blue.
• Hold the black hole to see storage, memory, battery and heat as rings.

Make it yours
Hold an empty spot on the home screen to change:
• Colour: eight choices, including Auto, which follows your wallpaper.
• Font: eight styles for the clock and the text.
• Wallpaper: space, sky, white, black, bubbles, nebula, dusk or a photo of your own.
• Cards under the clock: up to two, such as the date, your next alarm, web search or battery. You can use a widget from another app instead.

Battery and movement
The black hole is drawn live by your phone's graphics chip, so it uses more power than a still wallpaper. It slows down when you aren't touching the screen, and the slow drift stops in battery saver. You can also turn the drift off, or choose a calmer speed. If you've turned off animations in Android, you get a still picture.

Privacy
The app has no ads, no tracking and no account. It doesn't have the internet permission, so it can't send your data anywhere itself. It reads the list of apps on your phone to show and open them. That list isn't sent to us or anyone else.

Good to know before you install
• Needs Android 10 or later and OpenGL ES 3.0.
• Made for phones held upright. On a tablet it keeps a phone's shape in the middle.
• The app's own text is in English.
• It has no folders, icon packs, or notification dots.

Setting it up and going back
Open Black Hole, turn it on, and choose it as your home app on the page that opens. To go back, turn it off the same way and choose the home app you had before. To uninstall it, turn it off first. On some Xiaomi, Redmi and POCO phones, swipe gestures change to three buttons while another home app is on. That comes from the phone, not from Black Hole.

Found a problem? Use Send feedback in the app, or write to the address on this page. It helps if you say which phone you have.
```

If some looks end up behind a payment, Google wants the description to say so ([source](https://support.google.com/googleplay/android-developer/answer/9858738)). Add this above the Privacy part, and change it to match what's really locked:

```extra
What's included
The home screen, the ring, the app list and some of the looks work without paying. The other colours, fonts and wallpapers need a one-time purchase in the app. It isn't a subscription.
```

With that added, the description is 2,618 characters. The privacy lines have to be checked again too, because Google's payment library can add the internet permission.

## Category and tags

App type: App. Category: Personalization.

You can choose up to five tags from Google's own list in Play Console. I couldn't see that list from outside, so look for the closest matches to these: Launcher, Home screen, Customization, Wallpaper, Widgets. Skip any that aren't there.

## What's new

Limit 500. This is 305 characters.

```news
First release.

• A 3D black hole home screen with your apps as planets around it
• A second universe with its own apps
• Eight colours, eight fonts, seven wallpapers and your own photo
• Cards for the date, next alarm, web search and battery

Please tell us which phone you have if something looks wrong.
```

## Screenshots

Done. Upload the eight pictures from `pictures/screens` in this order. They're 1080 x 1920, taken on the Realme C11 with made-up apps, so there are no real company logos in them.

| File | Alt text |
| :-- | :-- |
| 01-home | Home screen with a glowing black hole and six app planets on a ring around it |
| 02-fall | An app planet stretching towards the black hole as it opens |
| 03-apps | All apps from A to Z as small planets under a search bar |
| 04-second | A blue black hole with a different set of apps on its ring |
| 05-font | The Customize panel with eight clock fonts to choose from |
| 06-light | A pink and blue sky wallpaper with date and battery cards under the clock |
| 07-dusk | A dusk wallpaper with a violet black hole and clock |
| 08-rings | Four rings showing storage, memory, battery and heat around the black hole |

Icon: `pictures/icon-512.png`. Banner: `pictures/feature-1024x500.png`, alt text "A glowing orange black hole with six planets in orbit, beside the name Black Hole and the words Your apps, in orbit."

To make new ones: `demo/build.mjs` and `demo/shots-build.mjs`, then the `demo/shoot*.sh` scripts on the phone, then `pictures/frame.mjs`. `pictures/clip-fall.mp4` is the film of apps falling in, ready to cut into a Short.

Keep captions short and in the top fifth of the picture. Google allows text on at most 20% of it.

What must not be in the pictures:

- Other companies' logos. Planets carry the real app icons, so a normal phone would put WhatsApp or YouTube on your store page. Take the pictures on a clean emulator with a few empty test apps that have made-up names and home-drawn icons.
- Your name, photos, messages, carrier name or notification icons. The status bar should show full battery and full signal.
- Words such as best, top, new, free, sale or install now.
- The Music card. In this version it only opens your player, it can't show the song.
- Any planet with moons. Moons mean notifications, and this version can't show them.

From April 2027 Google also wants three foldable screenshots: one square (1:1), one 4:3 landscape and one 10:16 portrait, each side 960 to 3,840 px ([source](https://developer.android.com/blog/posts/google-play-adaptive-quality-standards)). The app is locked upright today, so the landscape one can't be made honestly until that's changed.

## App icon

512 x 512 PNG, 32-bit, up to 1,024 KB. Use the app's own black hole icon, drawn at full size. Fill the whole square, because Google rounds the corners itself. Don't put words on it.

## Feature graphic

1024 x 500, JPEG or PNG without transparency.

- Black hole in the middle, with its bright ring running left to right.
- Four or five plain planets around it, with no logos on them.
- Deep violet and blue background with some colour in it. Google warns that pure black, white and dark grey blend into the store page.
- Keep the edges to stars only, since Play crops them in some places. About 15% on each side is a safe margin.
- Text is optional. If you want some, put "Your apps, in orbit" near the centre in the Horizon font.
- Don't include a phone, a hand, a store badge, a price or a copy of the app icon.
- Don't use stills, names or lettering from any space film.

Alt text: 85 characters, limit 140.

```alt
Black hole with a bright orange ring and coloured planets circling it on a violet sky
```
