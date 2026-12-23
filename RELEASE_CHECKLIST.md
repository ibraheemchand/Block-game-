# Release checklist

Everything here needs the owner's accounts, money, judgement or phone.

## Where this was left (23 December 2026)

Paused by the owner. Nothing has been uploaded to Google Play yet.

- Done: game built and tested, app ID chosen, upload key created, `slabwork-1.0.0.aab` signed by the owner
- Next, in this order:
  1. Put the privacy policy online (GitHub Pages, `/docs` folder)
  2. Open the Play Console account and pass the identity check
  3. Ask 15 to 18 people with Android phones to be testers
  4. Internal test, and check there that a test ad plays
  5. AdMob account and IDs, then a new build with a higher `slabwork.versionCode`
- The signed file has test ads: for testing only.
- The upload key and its password must never be put in this repository. It is public.

## Decide first

- [ ] **Name.** Checked in December 2026: a Google Play search (US, English) and a web search showed no
      app or game called "Slabwork". The App Store could not be checked, and this is not a trademark
      search. Look in the App Store and the EUIPO, USPTO and WIPO registers.
- [ ] **Package identifier.** `com.chandcostudio.slabwork` in `gradle.properties`, chosen by the owner. Permanent after
      the first upload.
- [ ] **Repository visibility.** This repository is public, so anyone can read the source.
- [ ] **Is it worth releasing as is?** Read "Commercial outlook" in [PROGRESS.md](PROGRESS.md).

## Test on real phones

None of this could be done where the game was built.

- [ ] Play each mode on a mid-range phone and a cheap old one. Watch for dropped frames, heat, touch lag.
- [ ] **Listen.** All sound was synthesised and measured, but nobody has heard it. Check loudness
      balance and whether the music grates after ten minutes.
- [ ] Feel the vibration on two brands of phone. They differ a lot.
- [ ] Rewarded ad: earn a second chance; close one early and confirm nothing is given.
- [ ] Interstitial after a game, and none in the first three.
- [ ] Consent form, using a debug geography or a VPN in Europe, and reopening it from Settings.
- [ ] Phone call, notification shade, split screen, screen off in the middle of a drag.

## Accounts and set-up

- [ ] Google Play developer account (one-off fee, identity check). New **personal** accounts (created
      after 13 November 2023) must first run a closed test with at least 12 testers for 14 days in a
      row ([rule](https://support.google.com/googleplay/android-developer/answer/14151465)).
- [ ] AdMob account, ad units, consent message, `admob.properties` ([BUILD.md](BUILD.md))
- [ ] Upload key, `keystore.properties`, and a backup of both
- [ ] Privacy policy: check the date in `PRIVACY_POLICY.md` (after a change, run
      `tools/make_privacy_page.py`), and host `docs/privacy.html` at a public address
- [ ] `app-ads.txt` on your website

## Build and upload

- [ ] Raise `slabwork.versionCode` if this is not the first upload
- [ ] Build:

```bash
./gradlew clean :engine:test :android:lintRelease :android:bundleRelease
```

- [ ] The build prints **no** "TEST ads" and **no** "unsigned" warning
- [ ] Play Console → Create app → Testing → Internal testing → upload
      `android/build/outputs/bundle/release/android-release.aab`
- [ ] Fill in the listing, data safety, content rating, ads and audience from
      [PLAY_STORE_LISTING.md](PLAY_STORE_LISTING.md)
- [ ] Install from the internal test link and play once with production ad units, on a registered test device
- [ ] Look at the pre-launch report
- [ ] Closed test, then a staged rollout: 10 %, watch crashes and ANRs, then more
