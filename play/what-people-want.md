# What people want from a launcher

Checked on 29 December 2026.

People are angriest about ads, paywalls and launchers that break or lag. Black Hole has no ads and no subscription, so say that loudly. Its own weak spots are finding an app quickly, the short wait when you open an app or come back Home, and a plain black screen if a phone can't draw the hole.

## What I read

- **187 reviews of eight big launchers.** These are the newest 1, 2 and 3 star reviews on Google Play: Nova 32, Niagara 26, Smart Launcher 26, Microsoft 26, Olauncher 26, Action 20, Total Launcher 17, Hyperion 14.
- **26 of SmarterPhone**, a retro "look" launcher, and **25 more of Niagara** (the ones Google puts first).
- **72 of novelty launchers** and **16 of black hole wallpapers**, also low-star.
- **37 more of Animated Launcher**, mostly 5 star, to see what people love.
- Three Nova threads on Hacker News (475 comments by 308 people), GitHub issues, Niagara's public wish board and its help pages.

Low-star reviews only show what makes people angry. They don't show how common a problem is among all users. "x of 187" always means the first group. I sorted the reviews by hand and some fit two groups, so take the bigger counts as close, not exact.

## Top problems

"Has it?" comes from reading Black Hole's code. I didn't run the app.

| # | Problem | How often I saw it | Example, in my words | Does Black Hole have it? | Work |
| :-- | :-- | :-- | :-- | :-- | :-- |
| 1 | Crashes, freezes, lag, broken after an update | About 44 of 187 (13 were Action) | A Galaxy S20 FE stops reacting when going Home ([Olauncher](https://play.google.com/store/apps/details?id=app.olauncher)) | Partly safe. After a crash it restarts itself, so Android doesn't drop it as Home. Tested on few phones | Medium: test on more phones |
| 2 | Ads, pushed AI, upgrade or rating pop-ups | 32 of 187 (24 were Nova) | Someone who paid still gets ads and AI icons on Home ([Nova](https://play.google.com/store/apps/details?id=com.teslacoilsw.launcher)) | No | None. Keep it so |
| 3 | Price, or too much locked | 20 of 187, 9 of 26 SmarterPhone, 9 of 25 extra Niagara | Can't even change the wallpaper without paying ([Niagara](https://play.google.com/store/apps/details?id=bitpit.launcher)) | Not yet. It depends on what you lock | Small: choose well |
| 4 | Wallpaper wrong, changed or gone | 9 of 187 | The wallpaper keeps changing back ([Microsoft](https://play.google.com/store/apps/details?id=com.microsoft.launcher)) | Different. It uses its own wallpapers inside the app and leaves the phone's alone. "Blend busy wallpapers" is on at first and changes your photo | Small |
| 5 | Widgets break or vanish | 9 of 187 | Widgets stopped working after an update, 52 people agreed ([Action](https://play.google.com/store/apps/details?id=com.actionlauncher.playstore)) | Mostly no. It allows one widget and catches broken ones | None now |
| 6 | Can't find apps, or confusing | About 8 of 187 | Deleted within a minute because every app sat in one long list on Home ([Olauncher](https://play.google.com/store/apps/details?id=app.olauncher)) | **Yes.** 16 apps a page, no search, no jump to a letter. The ring also holds every app at first | Medium |
| 7 | Stuck for a moment when coming Home | About 6 of 187, plus Niagara's board | Home doesn't react for a few seconds ([Total Launcher](https://play.google.com/store/apps/details?id=com.ss.launcher2)) | **Yes, a little.** Touches are ignored for up to about 0.34 s after coming back | Small |
| 8 | Stops being the default Home | 1 of 187 (8 agreed), 1 of 25 extra Niagara, help pages | An update made Android drop it ([Smart Launcher](https://play.google.com/store/apps/details?id=ginlemon.flowerfree)) | **Yes.** The switch in the Black Hole app shows Off, but Home doesn't tell you | Small |
| 9 | Keeps asking to be default when it already is | 3 of 187, 1 of 25 extra Niagara | The notice won't go away ([Niagara](https://play.google.com/store/apps/details?id=bitpit.launcher)) | No. Remember this when fixing number 8 | None |
| 10 | Paid, then lost it or got charged wrongly | 4 to 5 of 187 | Lifetime purchase gone on a new phone ([Total Launcher](https://play.google.com/store/apps/details?id=com.ss.launcher2)) | No purchase yet | Small: check for old purchases by itself, add "Restore" |
| 11 | Can't hide apps, or hiding is broken or paid | 6 of 20 Action, 1 of 14 Hyperion | Can't unhide apps without paying ([Hyperion](https://play.google.com/store/apps/details?id=projekt.launcher)) | **Yes.** Hiding doesn't exist | Medium |
| 12 | Layout lost, no backup | Few reviews, 5 people on Hacker News, 13 votes at Fossify | Wants to save the layout to a file ([Fossify](https://github.com/FossifyOrg/Launcher/issues)) | **Yes.** No backup at all | Medium |
| 13 | Apps move by themselves | 1 Lens review (6 agreed), 1 Animated Launcher | Everything shifts when a new app is installed ([Lens](https://play.google.com/store/apps/details?id=nickrout.lenslauncher)) | Partly. New apps go to the end, which is good. But an app that vanishes for a moment loses its place on the ring | Small |
| 14 | Battery or a slow phone | 2 of 187, 2 of 25 Orbit Launcher, 4 of 13 Black Hole 3D wallpaper | Phone froze and battery drained ([Black Hole 3D](https://play.google.com/store/apps/details?id=com.aeroshark333.blackhole3d)) | Partly. It slows down when idle and stops when covered. No frame limit, no check for heat or low memory | Medium |
| 15 | Black screen, sees nothing | 1 of 187, 2 of 16 wallpaper | Only a black screen after setting it ([Black Hole 3D](https://play.google.com/store/apps/details?id=com.aeroshark333.blackhole3d)) | **Yes.** If a phone can't draw it, the screen goes black with no message, and the planets are missing | Small |
| 16 | Can't get rid of it | 2 of 26 SmarterPhone | The uninstall button was grey, or they were stuck for minutes ([SmarterPhone](https://play.google.com/store/apps/details?id=co.smarterphone.launcher)) | Partly. There's a clear Off switch, but the store text is too simple (see "Do before launch", 6) | Small |
| 17 | Hard to use with one hand | 2 of 25 extra Niagara | The alphabet is on the wrong side for left-handers ([Niagara](https://play.google.com/store/apps/details?id=bitpit.launcher)) | Mostly no. The ring is low and you can swipe anywhere | None |
| 18 | No folders, icon packs or dots | GitHub votes: icon packs 19 and folders 19 at Fossify, folder icons 31 at Lawnchair | Wants folders in the dock ([Fossify](https://github.com/FossifyOrg/Launcher/issues)) | Yes, on purpose | Large |

## Short answers

**What happened to Nova.** Branch bought it in 2022. Its maker left in September 2025. A Swedish company, Instabridge, bought it in January 2026, and ad and tracking code was found in the app soon after ([thread](https://news.ycombinator.com/item?id=46686655), [BGR](https://bgr.com/2176778/reasons-stop-using-nova-launcher-android-phone/)). About 37% of all its ratings are now 1 star. In the three Hacker News threads, people named Lawnchair most (42), then Octopi (20), the phone's own launcher (19), KISS (17) and Niagara (14). Those readers like open source and aren't your typical buyer.

**Why people go back to the old launcher.** Nine reviewers said they removed a launcher, or were about to, and gave a reason. Two couldn't get to their apps easily. Two had glitches or lock-ups. Two were sick of ads or AI. The other three: the wallpaper kept changing, it wouldn't stay the default, and a free feature got locked. News sites add two more: gestures feel worse, and phones' own launchers got better. I found no real numbers for the first or second day.

**What makes people pay.** They accept paying for extra looks. They call it a rip-off when basics are locked, when the price is high ($45 to $70 came up several times), when they can't try first, and when something free gets locked later. In the extra Niagara reviews, 3 of the 9 price complaints said a fair one-time price would be fine. For comparison, Animated Launcher asks about ₹59 in India.

**Battery.** I found no trustworthy test of how much a moving Home costs. Smart Launcher's makers say launchers use about as much as the phone's own ([source](https://www.smartlauncher.net/blog/understanding-battery-drain-on-android-the-real-culprits)), but they sell one. Wallpaper Engine draws only while visible and lets people pick quality and a frame limit ([source](https://wallpaperengine.io/android)). Black Hole already does the first part.

**Accessibility and age.** I found little. One person lost icon packs that helped them tell apps apart. Another wanted bigger text. For older people there are already many launchers: at least 12 of the first 16 Play results in India. Black Hole isn't a good fit there. For screen reader users, Black Hole names its planets and buttons, but they can't reach "App info", "Uninstall" or "Take off the orbit".

## Phone problems, and who can fix them

| Problem | Where | Who can fix it |
| :-- | :-- | :-- |
| Choosing another Home is blocked the normal way | Xiaomi HyperOS 2 and later ([Niagara help](https://help.niagaralauncher.app/article/182-cannot-set-niagara-launcher-as-default)) | Xiaomi. You can show the way round: Settings, Apps, Manage apps, three dots, Other settings, Default apps, Launcher, Reset to default. Then press Home and choose |
| Swipe gestures turn off, you get three buttons | Xiaomi ([Niagara help](https://help.niagaralauncher.app/article/7-gesture-navigation), [Beebom](https://beebom.com/trick-use-gestures-third-party-launchers-xiaomi-phones-hassle)) | Only Xiaomi. Warn people |
| About one second of delay when swiping Home | Oppo, some OnePlus ([report, 13 votes](https://niagaralauncher.featurebase.app/p/persistent-redraw-delayblank-screen-when-swiping-home-coloros)). [9to5Google](https://9to5google.com/2026/11/17/oppo-may-finally-be-fixing-broken-3rd-party-launchers-with-coloros-17/) adds Vivo and Honor, but says OnePlus is fine | Only the maker. ColorOS 17 may fix it. Don't add your own wait on top |
| Default Home resets | Samsung and Xiaomi ([help](https://help.niagaralauncher.app/article/102-launcher-not-staying-as-default)), one Vivo report ([board](https://niagaralauncher.featurebase.app/p/critical-stability-issues-on-vivo)) | The maker. An app can notice it and help |
| Freeze or wrong app after unlocking | Android 14 bug ([list](https://help.niagaralauncher.app/article/163-commonly-reported-bugs)) | Google |
| Blank screen after unlocking | Pixels, said to be fixed in April 2026 ([board](https://niagaralauncher.featurebase.app/p/blank-screen-after-unlocking-phone)) | Google |
| Recents looks odd, back animation broken | Several brands ([Google bug list](https://help.niagaralauncher.app/article/174-bug-reports-on-androids-issue-tracker)) | Google and makers |
| Double-tap to sleep | All | An app can, but it needs the accessibility service. Niagara limits it to one spot because it would slow down every tap ([source](https://help.niagaralauncher.app/article/19-double-tap-to-sleep)) |
| Private Space | Android 15 and later ([Google](https://developer.android.com/about/versions/15/behavior-changes-all)) | An app can. Black Hole doesn't, so private apps should simply not show |
| Apps closed for using too much memory | Android 17 ([Google](https://developer.android.com/about/versions/17/behavior-changes-all)) | The app, by staying light |

This matters in India. Vivo, Oppo, Xiaomi and Realme made up 61% of phones seen online there in November 2026 ([StatCounter](https://gs.statcounter.com/vendor-market-share/mobile/india)). My guess is that many of your buyers will meet at least one of these problems and blame the app.

## Do before launch

1. **Make apps quick to find.** Add a row of letters in the app list that jumps to the right page. Search can come later. This is the biggest gap I found. *Medium.*
2. **Never show an empty black screen.** If the phone can't draw the hole, show a plain wallpaper, normal icons and one line saying why. *Small.*
3. **Cut the waits.** By the code, an app starts about 0.28 s after the tap at the normal "Fast" setting. Start it at once and let the fall play while it opens. Accept touches as soon as Home is back. On Oppo-type phones your wait adds to theirs. *Small, but test the look on a phone.*
4. **Say when Black Hole is no longer Home.** Show one small note with a button when it's opened and isn't the default. Add the Xiaomi steps above. Never show it when it's already Home, because people hate that too. *Small.*
5. **Finish the welcome card.** It doesn't say that tapping the hole brings a second ring, or that holding it shows the phone's stats. Let people open the card again from the Black Hole app. *Small.*
6. **Fix the words, and what you plan to lock.** *Small.*
   - Fill in the feedback address and privacy link. Both are still empty in the code.
   - The store text says uninstalling brings back the old Home. Android won't uninstall an app while it's the current Home ([source](https://help.niagaralauncher.app/article/66-uninstall-niagara-launcher)). Say "turn it off first".
   - Tell Xiaomi owners that gestures may turn into buttons.
   - The checklist suggests locking "your own photo". I'd keep that free. A locked wallpaper is exactly what a Niagara reviewer complained about.

## Do in the first updates

- Hide apps. Keep hiding and unhiding free.
- Save the layout to a file and load it again.
- Limit drawing to 60 frames a second, and slow down when the phone is hot or low on memory. Android has a call for the frame limit ([source](https://developer.android.com/media/optimize/performance/frame-rate)).
- Let screen reader users open the app menu.
- Keep an app's place on the ring when it disappears for a moment.
- Let people start with only the apps they pick. Now every app is on the ring, which is close to what made one Olauncher user leave within a minute.
- A switch to turn the spin direction round. One Orbitra reviewer asked for that.
- When the unlock comes: one price, a preview before paying, and a "Restore purchase" button.
- **An idea nobody in space launchers seems to have: a small companion.** At least 5 of the 41 [Animated Launcher](https://play.google.com/store/apps/details?id=chat.dialex.launcher) reviews I read loved its little mascot, and one of them feels less alone with it. A tiny astronaut or comet that lives near the hole could do the same. That's my guess, not proof. It would also be a fair thing to sell.

## Don't do

- **Ads, a subscription or AI.** These are the main reasons Nova is hated now.
- **Pop-ups asking for a rating or payment.** At least 7 reviews complained about them.
- **Locking something later that was free.** Smart Launcher and Lens both got angry reviews for this.
- **Double-tap to sleep.** It needs the accessibility service, which the Play version avoids on purpose.
- **Trying to fix gestures or Recents.** Only the phone maker can.
- **Folders, icon packs and notification dots for now.** They're a lot of work, dots need notification access, and planets are the point of this app.
- **A Private Space area now.** Few people asked, and Google wants a separate locked area for it.
- **Paid basics, like changing the wallpaper or removing an app.**

## My guesses, not facts

- "No ads, no subscription, works offline" is your best store message after what happened to Nova.
- Shipments of phones under ₹20,000 in India fell 47% in the third quarter, and people are keeping phones longer ([Counterpoint](https://www.counterpointresearch.com/en/insights/india-smartphone-market-slumps-20-yoy-in-q3-sub-inr-20000-shipments-nearly-halve)). "Make your old phone feel new" could work well.
- A launcher sold on its look can be loved. SmarterPhone showed 1,552 five-star ratings and 52 one-star ones, even with many price complaints.

## What I couldn't check

- Reddit, XDA, Android Authority, PhoneArena and Yahoo block robots. I only saw short search summaries of the news sites.
- Google Play shows no reviews for Lawnchair. I didn't read Kvaesitso's Play reviews. The small space launchers have few or none.
- I found nothing solid about HyperOS 3, One UI 9 or Vivo's newest version with other launchers.
- I found no good source on Home being closed in the background, archived apps, themed icons or edge-to-edge problems in launchers. The code has nothing special for archived apps. Try one on a phone.
- Niagara's price in India. A search result said ₹420 for life, but the page I opened shows no amounts.
- The waiting times come from the code, not from a stopwatch.
- The project notes say a full day unplugged hasn't been proven yet. Do that before making any battery promise.
- I found no numbers on how many people remove a launcher in the first two days.
