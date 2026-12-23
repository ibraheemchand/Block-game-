package io.github.ibraheemchand.slabwork.desktop;

import io.github.ibraheemchand.slabwork.engine.GameSession;
import io.github.ibraheemchand.slabwork.engine.Rng;
import io.github.ibraheemchand.slabwork.engine.Solver;
import io.github.ibraheemchand.slabwork.engine.ThemeId;
import io.github.ibraheemchand.slabwork.play.PlayScene;
import io.github.ibraheemchand.slabwork.ui.MenuScene;
import java.io.File;

/** Takes unretouched pictures of real play for the store listing: one theme per process. */
public final class Capture extends Robot {
    public static void main(String[] a) {
        String[] size = System.getProperty("size", "1080x1920").split("x");
        String theme = System.getProperty("theme", "WOOD");
        String prefs = "build/prefs-capture-" + theme;
        clean(new File(prefs));
        Capture c = new Capture();
        c.out = System.getProperty("out", "shots/capture");
        DesktopLauncher.start(c, Integer.parseInt(size[0]), Integer.parseInt(size[1]), prefs + "/");
    }

    @Override void script() {
        ThemeId id = ThemeId.valueOf(System.getProperty("theme", "WOOD"));
        String n = id.name().toLowerCase(java.util.Locale.ROOT);
        game.profile.tutorialDone = true;
        game.profile.xp = 9000;
        game.setTheme(id);
        game.go(new MenuScene(game, false));
        run(1.5f);
        shot(n + "-menu");
        // Look for a seed whose play leads to a crowded board with a multi-line clear.
        for (long seed = 1; ; seed++) {
            GameSession g = GameSession.classic(seed * 31 + id.ordinal());
            Rng r = new Rng(seed);
            for (int i = 0; i < 70 && g.status() == GameSession.Status.PLAYING; i++) {
                int[] m = Solver.choose(g, r, 14);
                long occ = g.board().occupied() | g.piece(m[0]).shape().maskAt(m[1], m[2]);
                int lines = io.github.ibraheemchand.slabwork.engine.Board.completedLines(occ);
                if (i > 12 && g.board().filledCount() > 30 && lines >= 2 && g.streak() >= 2) {
                    game.go(new PlayScene(game, g));
                    run(2.5f);
                    pick(m[0]);
                    hover(m[0], m[1], m[2], .4f);
                    run(.4f);
                    shot(n + "-hold");
                    release(m[0], m[1], m[2]);
                    run(.40f);
                    shot(n + "-clear");
                    run(1.6f);
                    shot(n + "-play");
                    return;
                }
                g.place(m[0], m[1], m[2]);
            }
        }
    }
}
