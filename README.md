# Slabwork – 3D block puzzle for Android

Drag pieces on to an 8×8 board, complete rows and columns, keep the streak alive. Real-time 3D
blocks in five materials. Works fully offline. Written from scratch in Java with
[libGDX](https://libgdx.com).

![Feature graphic](store/feature-graphic-1024x500.png)

The working title, "Block Fusion 3D", was dropped: a "Block Fusion" is already on Google Play and a
"Block Fusion 3D: Dice Merge" is on the App Store. Read the name check in
[RELEASE_CHECKLIST.md](RELEASE_CHECKLIST.md) before publishing.

## What is in the game

| Area | Contents |
|---|---|
| Modes | Classic (endless) · Timed (2 minutes, lines add time) · Daily (one gem puzzle per date, same for everyone, works offline) |
| Rules | 39 shapes in fixed orientation, 3 per hand, simultaneous row and column clears, streaks up to ×5.5, perfect-clear bonus |
| Fair deals | Every hand is checked before it is dealt: some order of its three pieces always fits. Every daily puzzle has been solved by a solver first. |
| Help | One second chance per run and a 3×3 mallet. Both can be earned without paying. |
| Progress | Levels, five themes (levels 1, 3, 6, 9, 12), 18 achievements, 7-step daily reward that never resets, statistics |
| Screens | Splash, tutorial, menu with modes, play, pause, game over, daily calendar, themes, awards, stats, settings, privacy |
| Ads | Rewarded (always optional) and interstitials (between runs only, at most one per 4 minutes, none in the first 3 games). Test units until you supply your own. |

## Quick start

Needs a JDK 17 or newer.

```bash
./gradlew :desktop:run
```

```bash
./gradlew :engine:test
```

Android builds, signing and AdMob set-up are in [BUILD.md](BUILD.md).

## Layout

| Folder | What it holds |
|---|---|
| `engine/` | All rules in plain Java, with no graphics. Unit tested. |
| `core/` | Renderer, scenes, interface, sound |
| `android/` | Launcher, haptics, consent and AdMob |
| `desktop/` | Preview on a PC, the UI robot, and the tools that render store art |
| `assets/` | Textures, sounds, fonts, licence texts |
| `tools/` | Scripts that generate every texture, sound, icon and screenshot |
| `store/` | Play Store icon, feature graphic, screenshots |

## Documents

[Progress and test results](PROGRESS.md) · [Build](BUILD.md) · [Release checklist](RELEASE_CHECKLIST.md) ·
[Store listing and data safety](PLAY_STORE_LISTING.md) · [Privacy policy](PRIVACY_POLICY.md) ·
[Asset licences](ASSET_LICENSES.md) · [Changelog](CHANGELOG.md)
