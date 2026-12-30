# Getting Black Hole onto Google Play

Plan on four to six weeks from today, 29 December 2026. That's my estimate, and most of it is waiting. A new personal account has to run a 14-day test before the app can go public.

The only fee you have to pay Google up front is US$25, once. Your bank's rate and card charges decide the rupee amount.

Most new launchers earn very little. The paid ones by unknown makers that I found on Play India showed about 500 to 1,000 installs in total. Don't spend money you need back.

"Claude" marks the steps Claude can do on the laptop. The rest need you.

## 1. How it earns

Free to download, with one payment that unlocks the extra looks. About ₹49 in India and more in richer countries. No ads, no subscription. Play lets you set the price for each country.

The first upload doesn't need the payment part. A free app can get something to buy later, so this is the order:

1. Upload the app as it is now, as a free app, and start the 14-day test.
2. Claude adds the payment part during the test, when your account exists and it can really be tried. Google likes to see an update in that time anyway.
3. The unlock is in before the app goes public, so nobody loses a look they already had. Give your testers a free code.

Be careful: a free app can never become an app you pay for up front. An unlock inside it is always fine.

You still have to decide which looks are free. My suggestion: the whole home screen, both universes, the app list, Space, Black and White, your own photo, three colours and two fonts free. The other four wallpapers, five colours and six fonts in the unlock. Your own photo stays free because people get angry when a launcher locks their wallpaper (see `what-people-want.md`).

Two things change when the payment part goes in. Google's payment library can add internet access, so the lines "no internet permission" on the store page, in the app and in the privacy policy must be checked again. The Data safety form has to be checked again too.

### What it might bring in

These are odds for the first six months, worked out in `odds.mjs`. The installs (250 to 4,000) rest on real counts of small space launchers released in 2026. Two parts are guesses: how many people pay (0.5 to 3.3 in 100), and that clips that do well bring four times the installs.

| | $25 fee earned back | ₹5,000 or more | Middle result |
| :-- | :-- | :-- | :-- |
| India only, no promotion | 15% | 5% | ₹560 |
| Also sold abroad, no promotion | 28% | 12% | ₹1,060 |
| India only, a few clips do fairly well | 50% | 27% | ₹2,200 |
| Also sold abroad, a few clips do fairly well | 68% | 45% | ₹4,200 |

So two things matter most: short clips of apps falling into the hole, and selling abroad. Tax comes off these amounts.

## 2. Get the app ready (Claude)

Done on 29 December 2026:

- [x] The `.aab` file Play asks for, signed, version 1.0.
- [x] Music card says "Open your player".
- [x] The message when you turn the app off no longer talks about panels or a lock screen.
- [x] The app says it reads the list of installed apps, and nothing else about them.
- [x] Android backup is off, and the privacy policy says so.
- [x] The wallpapers were drawn by our own script, so the rights are ours.
- [x] The Endurance font is now called Pulsar.
- [x] The vibration permission is gone, and so is all lock screen and accessibility text.
- [x] Works on tablet and foldable shapes, with big text, in another language, and with second copies of apps (dual apps).
- [x] The full version ran on a Samsung with Android 17.
- [x] A phone that can't draw the hole gets a simple one with normal icons, not a black screen.
- [x] The app shows Xiaomi owners how to turn it on.

Still to do:

- [x] On 30 December: ran on pretend phones with Android 10, 16 and 17 and a pretend Android 11 tablet, on small, tall and folding screens, and on a tablet lying down. No crashes. Android 10 is now the oldest version it installs on.
- [x] App search, a page for work apps, and an app list without the hole.
- [ ] Run this exact version on one real newer phone. A tester's phone is fine.
- [ ] Put the support email in Send feedback, and the privacy policy link in the app. Needs the email and the link from you.
- [ ] The payment part, during the test, with one price, a look at everything before paying and "Restore purchase".

## 3. Open your developer account

Cost: US$25 once. Waiting time: often a few days for the identity check, and it can be longer.

1. Turn on 2-step verification for the Google account you'll use. Pick an account you'll keep for years.
2. Go to [play.google.com/console](https://play.google.com/console) and choose a personal account. You must be 18 or older.
3. Pay with a normal credit or debit card. Prepaid cards aren't accepted.
4. Give your legal name and address exactly as on your ID, then upload the ID.
5. Confirm your phone number and email.
6. Install the Play Console app on a real phone with Android 10 or later and sign in. The phone can't be rooted, so the Realme C11 with its custom system may fail. Use a normal phone.

Your legal name, country and developer email will be public. If you earn money from the app, Google shows your full address too. If you live at home and don't want that, sort it out before you turn on payments, because people report that it can't be hidden later.

Make a separate email for the app. It will be on the store page.

### Could you skip the 12 testers with a business account?

Maybe. Checked on 30 December 2026.

- Google's rule about 12 testers names personal accounts only. A volunteer expert on Google's forum says organization accounts don't need the test: [thread](https://support.google.com/googleplay/android-developer/thread/398243168).
- An organization account needs a D-U-N-S number. Google says it is free and can take up to 30 days. Don't pay anyone for it.
- Google's list for India accepts a Udyam certificate: [documents](https://support.google.com/googleplay/android-developer/answer/15633622?co=GENIE.CountryCode%3DIN). Udyam is free on [udyamregistration.gov.in](https://udyamregistration.gov.in/) and one person can register with Aadhaar and PAN.
- The catch: for a business of one person, the forum experts disagree. Two answers say to use a personal account, one says to use an organization account if the business is officially registered. Google itself hasn't answered.
- Google also asks for a business website and phone number, and the legal name and address become public.

Ask Google Play support before you register or pay the $25. Don't open both account types to see which one works.

## 4. Set up payments

Skip this only if the app will be free with nothing to buy.

1. In Play Console, create a payments profile. Choose Individual if you're selling as yourself.
2. Add your PAN. It must be linked to your Aadhaar. With a PAN, 0.1% income tax is held back from sales. Without one it's 5%.
3. Add your bank account. The check can take up to five days.
4. Sign up for the 15% service fee. You have to make an Account Group and accept the terms. Without this the fee is 30%.
5. To sell outside India you also have to pass a check by BillDesk, with documents, a live video call and a location check. The real emails come from onboarding@billdesk.com. You don't need it to sell in India, so leave it for later.

Prices shown in India include GST. Ask a CA whether you need to register for GST and how to declare the income. I can't settle that for you.

## 5. Put the privacy policy online

Cost: nothing. Time: about 15 minutes.

1. Fill in [DEVELOPER NAME], [CONTACT EMAIL] and [DATE] in `privacy-policy.html`.
2. Put it on a free host such as GitHub Pages. Your username there will be public.
3. Open the link on your phone in a private tab. It must open without signing in.
4. Save the link. You'll need it as [PRIVACY POLICY URL].

## 6. Create the app in Play Console

Time: about two hours.

1. Click Create app. Use the name from `store-page.md`.
2. Be careful with Free or Paid. For the free download with an unlock, choose Free. Free can't be undone.
3. Check that the package name says `op.blackhole`. It can never be changed or used again for another app.
4. Fill in the store page from `store-page.md` and the forms from `forms.md`.
5. Accept Play App Signing. Google then keeps the main key and we keep the upload key.
6. Back up our own key somewhere safe outside this laptop. Don't send it to anyone or paste it in a chat.

Friends who have the app from you directly may have to uninstall it before they can install it from Play, because the signature can be different. Their settings will be lost.

## 7. Try it with yourself first

Upload the `.aab` to Internal testing and add your own email. It's usually there within minutes, though the first link can take a few hours. Install it from the Play link and use it for a day.

This doesn't count towards the 14 days.

## 8. Run the 14-day test

Waiting time: 14 days, plus up to a week for Google's first check.

1. Create a Closed test and add your testers' Google emails.
2. Get at least 12 people to join through the link and stay in for 14 days in a row. Ask 18 to 20, because if you drop below 12 you lose time.
3. Ask them to install it, make it their home screen and use it on most days. Try to include Samsung, Xiaomi, Vivo, Oppo, Realme and Pixel phones.
4. Write down every comment, the phone it came from and what we fixed. Google asks about this.
5. Upload at least one update with real fixes during the test.

Don't pay for testers or use swap groups that never open the app. Google asks how people used it and can refuse the application.

## 9. Apply to go public

Waiting time: usually up to 7 days, sometimes longer.

1. On the Dashboard, click Apply for production and answer from your notes.
2. If Google says no, it gives a reason and you can test more and apply again.
3. Once accepted, make a Production release for India. The review of the release can take up to 7 days or more.
4. The first release goes to everyone in the countries you picked. Later updates can go to a small share of users first, which is safer.

## 10. After it's out

- Read the crash page and the reviews every day for the first two weeks.
- Answer refund requests. Google handles them in the first 48 hours, and after that they come to you.
- Keep the account active and your details up to date, or Google can close it.

## Dates to watch

| Date | What changes |
| :-- | :-- |
| 15 February 2027 | Google starts applying memory limits to apps. Ours needs measuring, because it draws a lot of pictures |
| April 2027 | Apps must fill the screen on foldables and tablets, or they can't be published or updated. Ours now keeps a phone's shape in the middle of a big screen, with the wallpaper at the sides. It may need more than that |
| August 2027 | New apps and updates must target Android 17 (API 37). Ours targets 16, which is right for now |

If everything goes well, you'd go public around early to mid February. Check the foldable rule again in March, because from April an app that breaks it can't be updated.

## What can get it rejected or removed

- The store page or pictures show something this version can't do, such as the lock screen.
- Other companies' logos in the screenshots or the feature graphic.
- Anything that looks connected to a film, or words like best, new, free or number one.
- A privacy policy that's missing, needs a login or doesn't match the app.
- A wrong answer in Data safety. This is the likely one if payments add internet access and nobody updates the form.
- Crashes, or a blank home screen on the reviewer's phone.
- Pushing people to make it their home screen, or making it hard to go back.
- Fewer than 12 testers for the full 14 days, or testers who never used it.
- Uploading the full version by mistake. It uses accessibility access, which has its own strict review.
- Pictures or fonts we can't show a licence for.

## Where the rules are

- [Opening an account](https://support.google.com/googleplay/android-developer/answer/6112435)
- [What's shown publicly about you](https://support.google.com/googleplay/android-developer/answer/13628312)
- [Checking your phone](https://support.google.com/googleplay/android-developer/answer/14316361)
- [12 testers for 14 days](https://support.google.com/googleplay/android-developer/answer/14151465)
- [Testing paid apps](https://support.google.com/googleplay/android-developer/answer/9845334)
- [Free can't become paid](https://support.google.com/googleplay/android-developer/answer/6334373)
- [15% fee](https://support.google.com/googleplay/android-developer/answer/10632485)
- [India tax details](https://support.google.com/paymentscenter/answer/15152449)
- [India identity check for selling abroad](https://support.google.com/paymentscenter/answer/7421525)
- [Android version rule](https://support.google.com/googleplay/android-developer/answer/11926878)
- [Foldable and tablet rule](https://developer.android.com/blog/posts/google-play-adaptive-quality-standards)
- [Memory rule](https://support.google.com/googleplay/android-developer/answer/19029379)
