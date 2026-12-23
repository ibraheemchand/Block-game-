package io.github.ibraheemchand.slabwork.engine;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class EngineTest {
    private static Shape shape(int w, int h, int size) {
        return Shapes.ALL.stream().filter(s -> s.width == w && s.height == h && s.size == size).findFirst().orElseThrow();
    }

    private static final Shape DOT = Shapes.DOT;
    private static final Shape H5 = shape(5, 1, 5);
    private static final Shape SQ3 = shape(3, 3, 9);

    private static GameSession withHand(Board b, Shape... shapes) {
        GameSession g = new GameSession(GameMode.CLASSIC, 0, b, new Rng(7));
        for (int i = 0; i < shapes.length; i++) if (shapes[i] != null) g.hand[i] = new Piece(shapes[i], i);
        return g;
    }

    private static Board rows(String... art) {
        Board b = new Board();
        for (int r = 0; r < art.length; r++) for (int c = 0; c < 8; c++) {
            if (art[r].charAt(c) != '.') b.set(c, r, 1, art[r].charAt(c) == 'G');
        }
        return b;
    }

    // ---- Shapes and placement -----------------------------------------------------------------

    @Test void catalogueHasNoDuplicatesAndStableSize() {
        Set<Long> masks = new HashSet<>();
        for (Shape s : Shapes.ALL) assertTrue(masks.add(s.maskAt(0, 0)), "duplicate shape " + s.id);
        // Saved games refer to ids: changing this number needs a save migration.
        assertEquals(39, Shapes.ALL.size());
    }

    @Test void placementRespectsEveryEdge() {
        Board b = new Board();
        for (Shape s : Shapes.ALL) {
            assertTrue(b.canPlace(s, 8 - s.width, 8 - s.height));
            assertFalse(b.canPlace(s, 8 - s.width + 1, 0));
            assertFalse(b.canPlace(s, 0, 8 - s.height + 1));
            assertFalse(b.canPlace(s, -1, 0));
            assertFalse(b.canPlace(s, 0, -1));
            assertEquals(s.size, Long.bitCount(s.maskAt(8 - s.width, 8 - s.height)));
        }
    }

    @Test void overlapIsRejected() {
        Board b = new Board();
        b.set(2, 2, 0, false);
        assertFalse(b.canPlace(SQ3, 0, 0));
        assertTrue(b.canPlace(SQ3, 3, 0));
        assertThrows(IllegalArgumentException.class, () -> b.place(SQ3, 0, 0, 1));
    }

    @Test void placingFillsExactlyTheShape() {
        for (Shape s : Shapes.ALL) {
            Board b = new Board();
            b.place(s, 1, 2, 4);
            assertEquals(s.maskAt(1, 2), b.occupied());
            for (int i = 0; i < s.size; i++) assertEquals(4, b.color(1 + s.col(i), 2 + s.row(i)));
        }
    }

    // ---- Clearing -----------------------------------------------------------------------------

    @Test void clearsARow() {
        GameSession g = withHand(rows("#######.", "#......."), DOT, DOT, DOT);
        MoveResult m = g.place(0, 7, 0);
        assertEquals(1, m.lines());
        assertEquals(8, Long.bitCount(m.clearedMask()));
        assertEquals(Board.bit(0, 1), g.board().occupied());
        assertEquals(1 + 10, m.points());
    }

    @Test void clearsRowAndColumnTogether() {
        Board b = new Board();
        for (int i = 0; i < 8; i++) if (i != 3) { b.set(i, 5, 2, false); b.set(3, i == 5 ? 3 : i, 2, false); }
        b.set(3, 3, 2, false);
        b.clear(Board.bit(3, 5));
        b.set(0, 0, 6, false);
        GameSession g = withHand(b, DOT, DOT, DOT);
        MoveResult m = g.place(0, 3, 5);
        assertEquals(2, m.lines());
        assertEquals(15, Long.bitCount(m.clearedMask()), "the crossing cell is counted once");
        assertEquals(1 + 30, m.points());
        assertEquals(6, g.board().color(0, 0));
        assertEquals(1, g.board().filledCount());
    }

    @Test void clearsThreeRowsWithOnePiece() {
        GameSession g = withHand(rows("#####...", "#####...", "#####...", "#......."), SQ3, DOT, DOT);
        MoveResult m = g.place(0, 5, 0);
        assertEquals(3, m.lines());
        assertEquals(9 + 60, m.points());
        assertEquals(3, g.biggestClear());
    }

    @Test void perfectClearPaysBonus() {
        GameSession g = withHand(rows("###....."), H5, DOT, DOT);
        MoveResult m = g.place(0, 3, 0);
        assertTrue(m.perfect());
        assertEquals(5 + 10 + 300, m.points());
        assertEquals(1, g.perfectClears());
    }

    @Test void clearedColoursAreReported() {
        GameSession g = withHand(rows("#######."), DOT, DOT, DOT);
        g.hand[0] = new Piece(DOT, 5);
        MoveResult m = g.place(0, 7, 0);
        assertEquals(1, m.clearedColors()[0]);
        assertEquals(5, m.clearedColors()[7]);
        assertEquals(-1, m.clearedColors()[8]);
    }

    @Test void previewMatchesOutcome() {
        GameSession g = withHand(rows("#######."), DOT, DOT, DOT);
        assertEquals(Board.rowMask(0), g.previewClear(0, 7, 0));
        assertEquals(0, g.previewClear(0, 7, 1));
        assertEquals(0, g.previewClear(0, 0, 0), "occupied cell");
    }

    // ---- Score and streak ---------------------------------------------------------------------

    @Test void lineScoreTable() {
        int[] want = {0, 10, 30, 60, 100, 150, 210};
        for (int i = 0; i < want.length; i++) assertEquals(want[i], Scoring.lines(i));
    }

    @Test void streakMultiplierGrowsAndCaps() {
        assertEquals(10, Scoring.clear(1, 1));
        assertEquals(15, Scoring.clear(1, 2));
        assertEquals(20, Scoring.clear(1, 3));
        assertEquals(55, Scoring.clear(1, 10));
        assertEquals(55, Scoring.clear(1, 500));
    }

    @Test void streakSurvivesTwoDryMovesAndDiesOnTheThird() {
        GameSession g = withHand(rows("#######.", "........", "........", "#......."), DOT, DOT, DOT);
        assertEquals(1, g.place(0, 7, 0).streak());
        assertEquals(3, g.streakMovesLeft());
        assertEquals(1, g.place(1, 5, 5).streak());
        assertEquals(1, g.place(2, 1, 6).streak());
        assertEquals(1, g.streakMovesLeft());
        g.hand[0] = new Piece(DOT, 0);
        assertEquals(0, g.place(0, 3, 6).streak());
    }

    // ---- Dealing ------------------------------------------------------------------------------

    @Test void sameSeedSameGame() {
        GameSession a = GameSession.classic(42), b = GameSession.classic(42);
        Rng ra = new Rng(1), rb = new Rng(1);
        for (int i = 0; i < 200; i++) {
            boolean ma = Solver.move(a, ra, 2), mb = Solver.move(b, rb, 2);
            assertEquals(ma, mb);
            assertEquals(SaveCodec.encode(a), SaveCodec.encode(b));
            if (!ma) break;
        }
    }

    @Test void everyDealtHandIsSolvableOnRealBoards() {
        int hands = 0;
        for (int seed = 0; seed < 150; seed++) {
            GameSession g = GameSession.classic(seed);
            Rng rng = new Rng(seed);
            for (int i = 0; i < 600; i++) {
                if (g.piece(0) != null && g.piece(1) != null && g.piece(2) != null) {
                    hands++;
                    assertTrue(HandGenerator.isSolvable(g.board().occupied(),
                            g.piece(0).shape(), g.piece(1).shape(), g.piece(2).shape()));
                }
                if (!Solver.move(g, rng, 6)) break;
            }
        }
        System.out.println("Fairness check: " + hands + " dealt hands, all solvable");
        assertTrue(hands > 2000);
    }

    @Test void solvableEvenOnNearlyFullBoards() {
        Rng rng = new Rng(99);
        for (int n = 0; n < 3000; n++) {
            // One to two gaps per row, no complete column: the tightest boards that can exist.
            long occ = -1L;
            for (int r = 0; r < 8; r++) occ &= ~Board.bit((r * 3 + n) % 8, r);
            for (int k = rng.nextInt(12); k > 0; k--) occ &= ~Board.bit(rng.nextInt(8), rng.nextInt(8));
            assertEquals(0, Board.completedLines(occ));
            Shape[] h = HandGenerator.deal(occ, rng.nextDouble(), rng);
            assertTrue(HandGenerator.isSolvable(occ, h), "board " + Long.toHexString(occ));
        }
    }

    @Test void solverCountsClearsBetweenPieces() {
        // Only row 7 is open for five cells; the second bar fits because the first completes the row.
        Board b = rows("#.######", ".#######", "##.#####", "###.####", "####.###", "#####.##", "######.#", "###.....");
        assertTrue(HandGenerator.isSolvable(b.occupied(), H5, H5, DOT));
        assertFalse(HandGenerator.isSolvable(b.occupied(), SQ3));
    }

    @Test void difficultyShiftsTowardAwkwardShapes() {
        assertTrue(HandGenerator.weight(SQ3, 1) > HandGenerator.weight(SQ3, 0));
        assertTrue(HandGenerator.weight(DOT, 1) < HandGenerator.weight(DOT, 0));
        assertEquals(0, HandGenerator.difficulty(0), 1e-9);
        assertTrue(HandGenerator.difficulty(1000) <= 1);
    }

    @Test void handColoursAreDistinct() {
        for (int s = 0; s < 300; s++) {
            GameSession g = GameSession.classic(s);
            assertEquals(3, new HashSet<>(Arrays.asList(g.piece(0).color(), g.piece(1).color(), g.piece(2).color())).size());
        }
    }

    // ---- End of game --------------------------------------------------------------------------

    private static final String[] TIGHT = {"#.######", ".#######", "##.#####", "###.####", "####.###", "#####.##", "######.#", "#######."};

    @Test void stuckOnlyWhenNoRemainingPieceFits() {
        Board b = rows(TIGHT);
        b.clear(Board.bit(0, 0));
        GameSession g = withHand(b, shape(2, 1, 2), SQ3, DOT);
        g.place(0, 0, 0);
        // Row 0 completed and left, so column gaps opened.
        assertEquals(GameSession.Status.PLAYING, g.status(), "the dot still fits");
        g.place(2, 7, 7);
        assertEquals(GameSession.Status.STUCK, g.status());
        assertFalse(g.hasLegalMove());
        assertThrows(IllegalStateException.class, () -> g.place(1, 0, 0));
    }

    private static GameSession stuck() {
        GameSession g = withHand(rows(TIGHT), SQ3, SQ3, null);
        assertFalse(g.hasLegalMove());
        g.status = GameSession.Status.STUCK;
        return g;
    }

    @Test void reviveWorksOnceAndDealsPlayableHand() {
        GameSession g = stuck();
        MoveResult m = g.revive();
        assertTrue(Long.bitCount(m.clearedMask()) >= 20);
        assertEquals(GameSession.Status.PLAYING, g.status());
        assertTrue(HandGenerator.isSolvable(g.board().occupied(), g.piece(0).shape(), g.piece(1).shape(), g.piece(2).shape()));
        g.status = GameSession.Status.STUCK;
        assertFalse(g.canRevive());
        assertThrows(IllegalStateException.class, g::revive);
    }

    @Test void malletFreesAreaAndCanRescue() {
        GameSession g = stuck();
        int score = g.score();
        g.mallet(4, 4);
        assertEquals(GameSession.Status.PLAYING, g.status());
        assertTrue(g.canPlace(0, 3, 3));
        assertEquals(score, g.score());
        assertEquals(4, Long.bitCount(GameSession.malletMask(0, 0)));
        assertThrows(IllegalStateException.class, () -> g.mallet(4, 4));
    }

    // ---- Timed --------------------------------------------------------------------------------

    @Test void timedRunsOutAndClearsAddCappedTime() {
        GameSession g = GameSession.timed(3);
        assertFalse(g.tick(100));
        for (int c = 0; c < 7; c++) g.board.set(c, 0, 0, false);
        g.hand[0] = new Piece(DOT, 0);
        assertEquals(3, g.place(0, 7, 0).secondsGained(), 1e-9);
        assertEquals(23, g.timeLeft(), 1e-9);
        g.timeLeft = 119;
        for (int c = 0; c < 7; c++) g.board.set(c, 0, 0, false);
        g.hand[1] = new Piece(DOT, 0);
        assertEquals(1, g.place(1, 7, 0).secondsGained(), 1e-9);
        assertTrue(g.tick(121));
        assertEquals(GameSession.Status.OVER, g.status());
        assertFalse(g.malletAllowed());
    }

    // ---- Daily --------------------------------------------------------------------------------

    @Test void dailyIsDeterministicAndDiffersByDay() {
        int day = Dates.epochDay(2026, 12, 23);
        assertEquals(SaveCodec.encode(GameSession.daily(day)), SaveCodec.encode(GameSession.daily(day)));
        Set<Long> boards = new HashSet<>();
        for (int d = 0; d < 365; d++) boards.add(GameSession.daily(day + d).board().occupied());
        assertEquals(365, boards.size());
    }

    @Test void everyDailyForFiveYearsIsValidAndWinnable() {
        int start = Dates.epochDay(2026, 12, 1);
        int days = 5 * 365;
        int wins = 0;
        long worst = 0;
        for (int d = start; d < start + days; d++) {
            long t = System.nanoTime();
            GameSession g = GameSession.daily(d);
            worst = Math.max(worst, System.nanoTime() - t);
            assertEquals(0, Board.completedLines(g.board().occupied()));
            assertEquals(4 + DailyPuzzle.weekday(d), g.gemsTotal());
            assertTrue(Solver.wins(g, 150), "daily " + d + " has no known solution");
            GameSession casual = GameSession.daily(d);
            Rng rng = new Rng(d);
            while (casual.status() == GameSession.Status.PLAYING && casual.piecesPlaced() < 400) Solver.move(casual, rng, 8);
            if (casual.status() == GameSession.Status.WON) wins++;
        }
        System.out.println("Daily puzzles: " + days + " of " + days + " solved; careless play wins "
                + 100 * wins / days + "% first try; slowest generation " + worst / 1_000_000 + " ms");
    }

    @Test void gemsAreCollectedByClearing() {
        Board b = rows("G#####G.", "G.......");
        GameSession g = new GameSession(GameMode.DAILY, 5, b, new Rng(1));
        g.gemsTotal = 3;
        g.hand[0] = new Piece(DOT, 0);
        g.hand[1] = new Piece(H5, 0);
        MoveResult m = g.place(0, 7, 0);
        assertEquals(2, Long.bitCount(m.clearedGems()));
        assertEquals(1, g.gemsLeft());
        assertEquals(GameSession.Status.PLAYING, g.status());
        for (int c = 1; c < 7; c++) g.board.set(c, 1, 0, false);
        g.hand[1] = new Piece(DOT, 0);
        g.place(1, 7, 1);
        assertEquals(GameSession.Status.WON, g.status());
    }

    // ---- Dates --------------------------------------------------------------------------------

    @Test void datesMatchJavaTime() {
        for (int d = -1000; d < 40000; d += 7) {
            java.time.LocalDate l = java.time.LocalDate.ofEpochDay(d);
            assertArrayEquals(new int[]{l.getYear(), l.getMonthValue(), l.getDayOfMonth()}, Dates.civil(d));
            assertEquals(d, Dates.epochDay(l.getYear(), l.getMonthValue(), l.getDayOfMonth()));
            assertEquals(l.getDayOfWeek().getValue() - 1, DailyPuzzle.weekday(d));
            assertEquals(l.lengthOfMonth(), Dates.daysInMonth(l.getYear(), l.getMonthValue()));
        }
        assertEquals(0, Dates.epochDay(1000, 0));
        assertEquals(-1, Dates.epochDay(1000, -3_600_000));
    }

    @Test void tutorialStepsClearAtTheirTarget() {
        for (int i = 0; i < Tutorial.STEPS; i++) {
            GameSession g = Tutorial.step(i);
            int[] t = Tutorial.target(i);
            assertEquals(i + 1, g.place(1, t[0], t[1]).lines());
        }
    }

    // ---- Persistence --------------------------------------------------------------------------

    @Test void sessionRoundTripsMidGameAndContinuesIdentically() {
        for (GameSession g : new GameSession[]{GameSession.classic(11), GameSession.timed(12), GameSession.daily(20800)}) {
            Rng rng = new Rng(5);
            for (int i = 0; i < 25; i++) Solver.move(g, rng, 3);
            GameSession copy = SaveCodec.decodeSession(SaveCodec.encode(g));
            assertNotNull(copy);
            Rng r1 = new Rng(8), r2 = new Rng(8);
            for (int i = 0; i < 40; i++) { Solver.move(g, r1, 3); Solver.move(copy, r2, 3); }
            assertEquals(SaveCodec.encode(g), SaveCodec.encode(copy));
        }
    }

    @Test void damagedSavesAreRejectedNotThrown() {
        String good = SaveCodec.encode(GameSession.classic(1));
        assertNull(SaveCodec.decodeSession(null));
        assertNull(SaveCodec.decodeSession(""));
        assertNull(SaveCodec.decodeSession("garbage"));
        for (int i = 0; i < good.length(); i++) {
            assertNull(SaveCodec.decodeSession(good.substring(0, i)), "truncated at " + i);
            String flipped = good.substring(0, i) + (char) (good.charAt(i) ^ 1) + good.substring(i + 1);
            GameSession g = SaveCodec.decodeSession(flipped);
            assertNull(g, "corrupted at " + i);
        }
        assertNull(SaveCodec.decodeProfile(good), "wrong kind of save");
    }

    @Test void profileRoundTrips() {
        Profile p = new Profile();
        p.theme = ThemeId.CRYSTAL;
        p.music = false;
        p.quality = Profile.Quality.LOW;
        p.completeDaily(20000);
        p.completeDaily(20001);
        GameSession g = GameSession.classic(4);
        Rng rng = new Rng(4);
        while (Solver.move(g, rng, 1) && g.piecesPlaced() < 300) { }
        p.finishRun(g);
        assertTrue(p.achievementCount() > 0);
        assertEquals(SaveCodec.encode(p), SaveCodec.encode(SaveCodec.decodeProfile(SaveCodec.encode(p))));
    }

    // ---- Progression --------------------------------------------------------------------------

    @Test void levelsAreMonotonic() {
        int last = 1;
        for (long xp = 0; xp < 60000; xp += 13) {
            int l = Progression.level(xp);
            assertTrue(l >= last && l <= last + 1);
            assertTrue(Progression.xpIntoLevel(xp) < Progression.xpForNext(l));
            last = l;
        }
        assertEquals(1, Progression.level(119));
        assertEquals(2, Progression.level(120));
    }

    @Test void finishRunUpdatesBestAndUnlocksOnce() {
        Profile p = new Profile();
        GameSession g = withHand(rows("#######.", "#......."), DOT, DOT, DOT);
        g.place(0, 7, 0);
        g.finish();
        Profile.RunSummary s = p.finishRun(g);
        assertTrue(s.newBest());
        assertEquals(11, p.best(GameMode.CLASSIC));
        assertTrue(s.achievements().contains(Achievement.FIRST_LINE));
        Profile.RunSummary again = p.finishRun(g);
        assertFalse(again.newBest());
        assertFalse(again.achievements().contains(Achievement.FIRST_LINE));
    }

    @Test void themesUnlockByLevelOnly() {
        Profile p = new Profile();
        assertTrue(p.isUnlocked(ThemeId.WOOD));
        assertFalse(p.isUnlocked(ThemeId.MARBLE));
        while (p.level() < ThemeId.NEON.unlockLevel) p.xp += 50;
        for (ThemeId t : ThemeId.values()) assertTrue(p.isUnlocked(t));
    }

    @Test void dailyStreaks() {
        Profile p = new Profile();
        p.completeDaily(100);
        p.completeDaily(101);
        assertEquals(2, p.dailyStreak(101));
        assertEquals(2, p.dailyStreak(102), "today is still open");
        assertEquals(0, p.dailyStreak(103));
        p.completeDaily(103);
        assertEquals(1, p.dailyStreak(103));
        p.completeDaily(102);
        assertEquals(4, p.bestDailyStreak);
    }

    @Test void rewardOncePerDayAndClockRollbackSafe() {
        Profile p = new Profile();
        assertTrue(p.rewardAvailable(500));
        p.claimReward(500);
        assertFalse(p.rewardAvailable(500));
        assertFalse(p.rewardAvailable(499));
        assertTrue(p.rewardAvailable(510));
        assertThrows(IllegalStateException.class, () -> p.claimReward(500));
        p.claimReward(510);
        assertEquals(2, p.rewardStep, "a missed week does not reset the cycle");
    }

    @Test void malletStockIsBounded() {
        Profile p = new Profile();
        p.addMallets(50);
        assertEquals(Profile.MAX_MALLETS, p.mallets);
        while (p.useMallet()) { }
        assertEquals(0, p.mallets);
        assertFalse(p.useMallet());
    }

    // ---- Ads ----------------------------------------------------------------------------------

    @Test void interstitialsAreCapped() {
        AdPolicy a = new AdPolicy(0);
        long later = AdPolicy.MIN_GAP_MS + 1;
        a.gameFinished();
        a.gameFinished();
        assertFalse(a.mayShowInterstitial(3, 100, false, later), "new player grace");
        assertTrue(a.mayShowInterstitial(4, 100, false, later));
        assertFalse(a.mayShowInterstitial(4, 20, false, later), "short run");
        assertFalse(a.mayShowInterstitial(4, 100, true, later), "celebration");
        assertFalse(a.mayShowInterstitial(4, 100, false, 1000), "too soon");
        a.adShown(later);
        assertFalse(a.mayShowInterstitial(9, 100, false, later * 3), "needs more games");
        a.gameFinished();
        a.gameFinished();
        assertFalse(a.mayShowInterstitial(9, 100, false, later + 1000));
        assertTrue(a.mayShowInterstitial(9, 100, false, later * 3));
    }

    // ---- Balance report -----------------------------------------------------------------------

    @Test void balanceStaysInACasualRange() {
        for (double noise : new double[]{0, 6, 12, 20}) {
            int n = 200;
            int[] pieces = new int[n];
            int[] scores = new int[n];
            for (int s = 0; s < n; s++) {
                GameSession g = GameSession.classic(1000 + s);
                Rng rng = new Rng(s);
                while (g.piecesPlaced() < 3000 && Solver.move(g, rng, noise)) { }
                pieces[s] = g.piecesPlaced();
                scores[s] = g.score();
            }
            Arrays.sort(pieces);
            Arrays.sort(scores);
            System.out.printf("Balance noise %.0f: pieces p10 %d, median %d, p90 %d; score median %d, p90 %d%n",
                    noise, pieces[n / 10], pieces[n / 2], pieces[n * 9 / 10], scores[n / 2], scores[n * 9 / 10]);
            if (noise == 12) assertTrue(pieces[n / 2] >= 25 && pieces[n / 2] <= 400);
        }
    }
}
