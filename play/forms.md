# Play Console forms and what to answer

These answers are for the Home-only version, checked against the source and the built `black-hole-friends.apk` (0.11) on 29 December 2026. Google changes the wording of its forms, so match the meaning if a question looks different.

Check the answers again if the app gains payments, the internet permission, a library from another company, or any part of the full version. Wrong answers here can get the app removed, and you're the one responsible for them.

Most forms are under Policy and programs, then App content.

## Create app

| Question | Answer | Why |
| :-- | :-- | :-- |
| App name | Black Hole: Space Launcher | See `store-page.md` |
| Default language | English (India) or English (United States) | All text in the app is English |
| App or game | App | It's a home screen |
| Free or paid | Decide first. See `checklist.md`, step 1 | A free app can never be made paid later |
| Declarations (policies, US export laws) | Read them, then tick them yourself | These are legal promises from you |

## Privacy policy

Answer: [PRIVACY POLICY URL]

It's needed even though nothing is collected. The page must be public, open without signing in, and not be a PDF. Google also wants the policy linked or shown inside the app. `Hub.privacy()` shows a short version today, and it should get the link too.

## Sign-in details (App access)

Answer: everything works without special access or a login.

Why: there's no account, login or payment screen anywhere in the source.

Paste this for the reviewer if there's a box for notes:

```
Black Hole is a home screen app. Open it, turn on the switch at the top, tap Open, and choose Black Hole on the settings page. Press Home to see it. To go back, turn the same switch off and choose the previous home app. No login is needed.
```

## Ads

Answer: No, my app does not contain ads.

Why: there's no ad library. The app is only its own Java code, fonts and pictures.

## Advertising ID

Answer: No.

Why: the built app doesn't have the `AD_ID` permission, and nothing in the source reads an advertising ID.

## Data safety

| Question | Answer | Why it's true |
| :-- | :-- | :-- |
| Does your app collect or share any of the required user data types? | No | "Collect" means sending data off the phone. The app has no `INTERNET` permission, no network code and no outside libraries |
| Is data encrypted in transit? | Not asked after No | Nothing is sent |
| Can users ask for deletion? | Not asked after No | We hold nothing |
| Account creation | The app doesn't let users create an account | There's no account code |
| Independent security review, UPI badge | Leave out | Neither applies |

Things a reviewer could ask about:

- Installed apps. `Apps.java` reads the list through Android's `LauncherApps` to show and open them. It stays on the phone, so it isn't "collected".
- Send feedback. `Custom.java` opens Android's share sheet with text the user can see and edit. Google doesn't count data the user knowingly sends as sharing.
- Android backup. It's turned off (`allowBackup="false"`), so Android doesn't copy the app's files to the user's Google account.
- Crash notes. `Crash.java` writes only to a file in the app's own folder.

If you add Google's payments, you don't declare the card details Google handles itself. Check whether the payment library sends anything else before you answer No again.

## Content rating

Enter [CONTACT EMAIL], and pick the category for apps that aren't games, social or communication apps (it has been called "All other app types").

| Topic | Answer | Why |
| :-- | :-- | :-- |
| Violence, blood, scary content | No | It shows a black hole, planets, a clock and icons |
| Sex or nudity | No | None in the app |
| Bad language | No | None in the app's text |
| Drugs, alcohol, tobacco | No | None |
| Gambling, real or pretend | No | None |
| Users can talk to each other or share content | No | There's no chat and no internet |
| Shares the user's location with others | No | No location permission |
| Digital purchases | No today. Yes if an in-app unlock is added | There's no payment code now |
| Web browser or search engine | No | The Search card opens the user's own browser |

I expect the lowest rating (3+ in India), but the rating body decides. Apps without a rating are removed.

## Target audience

Answer: 13–15, 16–17, and 18 and over. Leave every younger group unticked.

If it asks whether the store page could appeal to children by accident, answer No, and keep cartoon art out of the pictures.

Why: ticking an age under 13 brings in Google's Families rules. The app is a phone tool with nothing aimed at children.

## Other declarations

| Form | Answer | Why |
| :-- | :-- | :-- |
| News app | No | It shows no news |
| Government app | No | It isn't made by or for a government |
| Financial features | My app doesn't provide any financial features | No money, loans, trading or wallets in it. Everyone has to fill this in |
| Health | My app doesn't have any health features | It reads no health data. The heat ring is the battery's temperature. Everyone has to fill this in |

## Permissions

The built app asks for four, all granted without a prompt. None of them has a declaration form.

| Permission | What it's for |
| :-- | :-- |
| `SET_ALARM` | Opening the phone's alarm page from the clock or the Alarm card. The app never sets an alarm |
| `EXPAND_STATUS_BAR` | Swiping down on Home asks the phone to open its own panels |
| `REQUEST_DELETE_PACKAGES` | "Uninstall" opens Android's own box, and the user confirms there |

Forms you shouldn't see:

- Seeing all installed apps (`QUERY_ALL_PACKAGES`): not used. The manifest asks only for apps that have a launcher icon. If Google asks, the reason is that a home screen has to show and open the user's apps.
- Photos and videos: not used. The user picks one photo in Android's picker.
- Accessibility: not in this version. If the form appears, the full version was uploaded by mistake, so stop there.
- Exact alarms, foreground services, full-screen alerts, SMS, calls, location: none are used.

## Store settings and pricing

| Question | Answer |
| :-- | :-- |
| App category | App, Personalization |
| Contact email (public) | [CONTACT EMAIL] |
| Phone number | Optional. It would be public, so leave it empty |
| Website | [PRIVACY POLICY URL] or empty |
| Countries | India first. Selling outside India needs an extra identity check (`checklist.md`, step 4) |
| Price | See `checklist.md`, step 1 |

## Applying for production

New personal accounts get these questions after the 14-day test. Answer with what really happened, so keep notes during the test.

- How easy was it to find testers, and how much did they use the app?
- Did they use it the way normal users would? A good answer covers whether they kept it as their home screen, for how many days and on which phones.
- What feedback came in, and how was it collected?
- Who is it for? Suggested: "People aged 13 and over who like changing how their Android phone looks, mainly space fans."
- What does it offer? Suggested: "A home screen drawn live in 3D, with the user's apps as planets around a black hole. It has no ads and no internet access."
- How many installs in the first year? Choose a low range. This isn't shown to the public.
- What did you change after the test, and how did you decide it was ready? List real fixes with dates.

## Where the rules are

- [Data safety](https://support.google.com/googleplay/android-developer/answer/10787469)
- [Privacy policy and user data](https://support.google.com/googleplay/android-developer/answer/10144311)
- [Preparing an app for review](https://support.google.com/googleplay/android-developer/answer/9859455)
- [Content rating](https://support.google.com/googleplay/android-developer/answer/9859655)
- [Target audience](https://support.google.com/googleplay/android-developer/answer/9867159)
- [Financial features](https://support.google.com/googleplay/android-developer/answer/13849271)
- [Health](https://support.google.com/googleplay/android-developer/answer/14738291)
- [Government apps](https://support.google.com/googleplay/android-developer/answer/9514050)
- [Advertising ID](https://support.google.com/googleplay/android-developer/answer/6048248)
- [Seeing installed apps](https://support.google.com/googleplay/android-developer/answer/10158779)
- [Testing rule for new personal accounts](https://support.google.com/googleplay/android-developer/answer/14151465)
