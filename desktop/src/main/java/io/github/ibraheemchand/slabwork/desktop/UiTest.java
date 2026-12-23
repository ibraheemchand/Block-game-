package io.github.ibraheemchand.slabwork.desktop;

import io.github.ibraheemchand.slabwork.engine.GameMode;
import io.github.ibraheemchand.slabwork.engine.GameSession;
import io.github.ibraheemchand.slabwork.engine.SaveCodec;
import io.github.ibraheemchand.slabwork.engine.ThemeId;
import io.github.ibraheemchand.slabwork.play.TutorialScene;
import io.github.ibraheemchand.slabwork.ui.DailyScene;
import io.github.ibraheemchand.slabwork.ui.MenuScene;
import io.github.ibraheemchand.slabwork.ui.ThemesScene;
import java.io.File;

/** End-to-end pass over every screen and rule-bearing dialog, using touches only. */
public final class UiTest extends Robot {
    public static void main(String[] a) {
        String[] size = System.getProperty("size", "540x1170").split("x");
        clean(new File("build/prefs-" + System.getProperty("size")));
        samples = 0; // smoothing costs most of the time on a software renderer
        UiTest t = new UiTest();
        t.out = "shots/" + System.getProperty("size", "540x1170");
        DesktopLauncher.start(t, Integer.parseInt(size[0]), Integer.parseInt(size[1]), "build/prefs-" + System.getProperty("size") + "/");
    }

    private void home() {
        game.scene().onBack();
        run(.8f);
        check(game.scene() instanceof MenuScene, "back returns to the menu");
    }

    @Override void script() {
        run(.7f);
        shot("00-intro");
        run(2.5f);
        shot("01-menu");

        // First launch leads through the tutorial
        tap("Play");
        check(game.scene() instanceof TutorialScene, "first play opens the tutorial");
        run(1.2f);
        shot("02-tutorial-1");
        drag(1, 0, 0);
        run(1.8f);
        check(game.scene() instanceof TutorialScene && play().session().piecesPlaced() == 0, "a wrong move repeats the step");
        drag(1, 5, 5);
        run(2.6f);
        shot("03-tutorial-2");
        drag(1, 4, 5);
        run(2);
        check(visible("Good to know"), "tutorial ends with the facts");
        shot("04-tutorial-3");
        tap("Start playing");
        check(play().session().mode() == GameMode.CLASSIC && game.profile.tutorialDone, "tutorial leads into Classic");

        // Classic with real drags, invalid drop, pause and resume
        int n = autoplay(24, 2, .1f);
        check(n == 24, "24 pieces placed by dragging");
        run(.6f);
        shot("05-classic");
        int before = play().session().piecesPlaced();
        pick(firstSlot());
        run(.1f);
        var in = com.badlogic.gdx.Gdx.input.getInputProcessor();
        in.touchDragged(20, 100, 0);
        run(.2f);
        in.touchUp(20, 100, 0, 0);
        run(.4f);
        check(play().session().piecesPlaced() == before, "dropping outside the board returns the piece");
        game.pause();
        game.resume();
        run(.5f);
        check(visible("Paused"), "leaving the app pauses the run");
        shot("06-pause");
        tap("Home");
        check(visible("Continue"), "the menu offers to continue");
        shot("07-menu-continue");
        String kept = SaveCodec.encode(game.saved);
        tap("Continue");
        check(SaveCodec.encode(play().session()).equals(kept), "the run resumes exactly");

        // Mallet
        int mallets = game.profile.mallets;
        autoplay(2, 2, .1f);
        run(.5f);
        long filled = play().session().board().filledCount();
        toggleMallet();
        shot("08-mallet");
        int[] cell = filledCell();
        tapCell(cell[0], cell[1]);
        check(game.profile.mallets == mallets - 1 && play().session().board().filledCount() < filled, "the mallet removes blocks and is used up");

        // Play badly until stuck, then every way out
        ads.rewarded = true;
        ads.earns = false;
        game.profile.mallets = 0;
        autoplay(2000, 60, .02f);
        run(2);
        check(visible("No piece fits"), "a stuck run offers a second chance");
        shot("09-second-chance");
        tap("Second chance");
        check(visible("No piece fits") && play().session().status() == GameSession.Status.STUCK, "a cancelled ad gives nothing and breaks nothing");
        ads.earns = true;
        tap("Second chance");
        check(play().session().status() == GameSession.Status.PLAYING && play().session().revived(), "a watched ad revives the run");
        run(1);
        autoplay(2000, 60, .02f);
        run(4);
        check(visible("Run complete") || visible("New best"), "the second loss goes straight to the results");
        check(game.saved == null, "a finished run is not resumable");
        shot("10-results");
        tap("Play again");
        check(play().session().score() == 0, "play again starts fresh");
        ads.rewarded = false;
        game.profile.mallets = 0;
        autoplay(2000, 60, .02f);
        run(4);
        check(visible("Run complete") || visible("New best"), "without ads or mallets the results come directly");
        tap("Home");
        check(ads.interstitialsShown == 0, "no interstitial during the first games");

        // Interstitial cadence through the real exit path
        ads.interstitial = true;
        tap("Timed");
        check(play().session().mode() == GameMode.TIMED, "timed mode starts");
        autoplay(12, 2, .1f);
        shot("11-timed");
        play().session().tick(play().session().timeLeft() - 1.0);
        run(5);
        check(visible("Time’s up") || visible("New best") || visible("Run complete"), "the clock ends the run");
        shot("12-timed-results");
        tap("Home");
        check(ads.interstitialsShown == 0, "short sessions stay free of interstitials");

        // Daily
        tap("Daily");
        check(game.scene() instanceof DailyScene, "daily opens the calendar");
        shot("13-daily");
        tap("Play today");
        run(1.5f);
        shot("14-daily-game");
        autoplay(400, 0, .05f);
        run(3);
        check(visible("Puzzle solved"), "today's puzzle can be solved by touch");
        shot("15-daily-won");
        tap("Calendar");
        check(game.profile.dailyStreak(game.today()) == 1, "the daily streak starts");
        home();

        // Gift
        int xp = (int) game.profile.xp;
        tapGift();
        check(visible("Collect"), "the daily gift opens");
        shot("16-gift");
        tap("Collect");
        check(game.profile.xp > xp && !game.profile.rewardAvailable(game.today()), "the gift is collected once");

        // Themes
        tap("Themes");
        shot("17-themes");
        ((ThemesScene) game.scene()).showForCapture(ThemeId.NEON);
        run(1.4f);
        shot("18-theme-locked");
        tap("Locked");
        check(game.profile.theme != ThemeId.NEON, "a locked theme cannot be used");
        home();
        check(game.world.theme().id == game.profile.theme, "leaving the preview restores the theme");
        game.profile.xp = 12000;
        tap("Themes");
        ((ThemesScene) game.scene()).showForCapture(ThemeId.CRYSTAL);
        run(1.4f);
        tap("Use this theme");
        check(game.profile.theme == ThemeId.CRYSTAL, "an unlocked theme can be used");
        home();

        tap("Awards");
        shot("19-awards");
        home();
        tap("Stats");
        shot("20-stats");
        home();
        tap("Settings");
        shot("21-settings");
        tap("Music");
        check(!game.profile.music, "switches change settings");
        tap("Graphics");
        tap("Graphics");
        check(game.lowQuality(), "battery saver is active");
        tap("Privacy");
        shot("22-privacy");
        game.scene().onBack();
        run(.8f);
        home();
        shot("23-menu-crystal-low");

        // A new process must find everything again
        game.pause();
        String profile = SaveCodec.encode(game.profile);
        game.create();
        game.fixedStep = 1 / 60f;
        run(1);
        check(SaveCodec.encode(game.profile).equals(profile), "progress survives a restart");
        System.out.println("UI test passed at " + com.badlogic.gdx.Gdx.graphics.getWidth() + "x" + com.badlogic.gdx.Gdx.graphics.getHeight());
    }


    private int firstSlot() {
        for (int i = 0; i < 3; i++) if (play().session().piece(i) != null) return i;
        throw new AssertionError("empty hand");
    }

    private int[] filledCell() {
        for (int i = 63; i >= 0; i--) if (play().session().board().isFilled(i % 8, i / 8)) return new int[]{i % 8, i / 8};
        throw new AssertionError("empty board");
    }

    private void tapCell(int c, int r) {
        var p = game.world.project(c - 3.5f, 3.5f - r, .3f, new com.badlogic.gdx.math.Vector3());
        tapAt(p.x, com.badlogic.gdx.Gdx.graphics.getHeight() - p.y);
    }

    private void toggleMallet() {
        float s = com.badlogic.gdx.Gdx.graphics.getWidth() / game.ui.width();
        tapAt((game.ui.width() - (game.ui.width() - game.ui.column()) / 2 - 58) * s, (game.ui.safeTop + 36 + 58) * s);
        check(play().view().malletMode(), "the mallet button arms the mallet");
    }

    private void tapGift() {
        float s = com.badlogic.gdx.Gdx.graphics.getWidth() / game.ui.width();
        tapAt((game.ui.width() - (game.ui.width() - game.ui.column()) / 2 - 68) * s, (game.ui.safeTop + 40 + 68) * s);
    }

}
