# Progress and test results

## Status

Version 1.0.0 is complete as code. It is **not** ready to publish until the owner has done the steps
in [RELEASE_CHECKLIST.md](RELEASE_CHECKLIST.md).

## Done

- Rules engine: 8×8 board, 39 shapes, row/column/multi clears, streaks, perfect clear, game-over detection
- Classic, Timed and Daily modes; unfinished games survive a restart
- Hands guaranteed placeable; daily puzzles guaranteed solvable
- Interactive tutorial, second chance, mallet
- Five materials with their own shading, textures, debris and sounds
- Levels, theme unlocks, 18 achievements, daily reward, statistics
- 21 synthesised sounds including one music loop; haptics through Android's own effects
- Consent (UMP) and AdMob, on test IDs, with frequency limits and silent failure
- High, low and automatic quality; rendering stops when nothing moves
- Adaptive and themed icon, store graphics, screenshots, listing, privacy and data-safety drafts

## Not done

- Online leaderboards, cloud saves, in-app purchases, translations (English only), tablet screenshots
- Animated 3D for the smaller menus: they use flat panels over the 3D scene

## Tests

| Check | Result |
|---|---|
| Engine unit tests (39) | Pass. 6,071 dealt hands all placeable; 1,825 of 1,825 daily puzzles solved |
| UI robot, 39 checks at each of 540×1170, 540×960, 810×1080 | Pass, here and on GitHub |
| Android lint, debug APK, shrunk release APK, release bundle | Build, no lint errors |
| Native libraries and APK aligned for 16 KB pages | Yes |
| Android emulator, Android 7 (API 24) and 15 (API 35), debug and shrunk release | Pass: start, drag, back, home and return, kill and restart; no crash, no blank screen |
| Memory on those emulators, release build | 59 MB (Android 7), 82 MB (Android 15) |
| Cold start on those emulators, release build | 1.1 to 4.0 s. Emulators are not phones; treat as a rough upper hint |

## Not verified

- **One real phone only.** The owner installed the release APK and reported that it works fine (model not
  recorded). Frame rate and heat are unmeasured, and no low-end phone has been tried.
- **Sound quality.** The owner did not mention it; no detailed listening check is recorded.
- **No ad has ever been seen loading.** In the emulator runs every consent request failed for lack of a
  connection, and the network did not demonstrably come back afterwards (the ping check read "off"
  both times). That shows the game runs without ads, not that ads work.
- The emulator check looks for crashes and blank screens. It does not confirm that the drag placed a piece;
  the desktop UI robot covers that.
- Consent form and ads with a real AdMob account.

## Design decisions that differ from the genre

- **Fair deals.** Before dealing, the generator proves that some order of the three pieces fits.
  Players of rival games complain mostly about rigged pieces and about ads
  ([The Star, October 2026](https://www.thestar.com.my/tech/tech-news/2026/10/28/is-block-blast-rigged-a-developer-decompiled-the-viral-game-to-find-out),
  [ComplaintsBoard](https://www.complaintsboard.com/woodoku-wood-block-puzzles-b149599)).
- **Fewer ads.** At most one between games per four minutes and per two games. This gives up revenue
  for retention. Whether that trade pays is untested. The numbers are in `AdPolicy.java`.
- **Daily streaks** need a finished puzzle, but daily rewards never reset.

## Commercial outlook

*Verdict: weak opportunity as a business; reasonable as a portfolio piece or learning release.*

- FACT: the genre leader has several hundred million downloads. ESTIMATE by a third party: about 870 M,
  with ad revenue around $584 K a day ([Udonis](https://www.blog.udonis.co/statistics/block-blast)).
- FACT: a Play search for almost any craft or block word returns several near-identical games.
- Fair deals and better looks can be copied in weeks, and a player cannot see fairness in a screenshot.
- Rivals buy their players. With no advertising budget, expect very few installs from search alone.

The three assumptions that decide it, and the cheapest test of each:

| Assumption | Evidence | Test |
|---|---|---|
| Players come back | None yet | 50–100 people from the closed test. Below about 30 % returning next day (rule of thumb, not a sourced benchmark): stop |
| Someone will install it unprompted | Against: crowded search results | Unpaid listing for a month, count store visits and installs |
| It earns more than a new player costs | None yet | Only if the first two pass: a small capped ad campaign |

Spend nothing on growth before the first test passes.
