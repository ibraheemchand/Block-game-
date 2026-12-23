package io.github.ibraheemchand.slabwork.desktop;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import io.github.ibraheemchand.slabwork.SlabworkGame;
import io.github.ibraheemchand.slabwork.Platform;
import io.github.ibraheemchand.slabwork.engine.Dates;
import io.github.ibraheemchand.slabwork.engine.GameSession;
import io.github.ibraheemchand.slabwork.engine.Rng;
import io.github.ibraheemchand.slabwork.engine.Solver;
import io.github.ibraheemchand.slabwork.play.PlayScene;
import java.io.File;

/** Drives the real game through its touch input with a fixed clock. Base for tests and captures. */
abstract class Robot extends ApplicationAdapter {
    /** Ad service whose behaviour a script can switch. */
    static final class FakeAds implements Platform {
        boolean rewarded;
        boolean earns = true;
        boolean interstitial;
        int rewardedShown;
        int interstitialsShown;

        @Override public boolean rewardedReady() { return rewarded; }

        @Override public void showRewarded(RewardCallback cb) {
            rewardedShown++;
            cb.finished(earns);
        }

        @Override public boolean interstitialReady() { return interstitial; }

        @Override public void showInterstitial(Runnable done) {
            interstitialsShown++;
            done.run();
        }

        @Override public String version() { return "1.0.0"; }
    }

    final FakeAds ads = new FakeAds();
    final SlabworkGame game = new SlabworkGame(ads);
    private final Vector3 v = new Vector3();
    private boolean started;
    static int samples = 4;
    String out = "shots";

    static void clean(File f) {
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) clean(k);
        f.delete();
    }

    abstract void script();

    @Override public void create() {
        MathUtils.random.setSeed(77);
        game.fixedStep = 1 / 60f;
        game.fixedDay = Dates.epochDay(2026, 12, 23);
        game.create();
    }

    @Override public void render() {
        if (started) return;
        started = true;
        int code = 0;
        try {
            script();
        } catch (Throwable t) {
            t.printStackTrace();
            shot("failure");
            code = 1;
        }
        System.out.flush();
        Runtime.getRuntime().halt(code);
    }

    @Override public void resize(int w, int h) { game.resize(w, h); }

    /** Draws every 15th frame and the last one; the clock and the rules see all of them. */
    void run(float seconds) { for (int i = Math.max(1, Math.round(seconds * 60)); i > 0; i--) frame(i % 15 == 1); }

    private void frame(boolean draw) {
        game.skipDrawing = !draw;
        game.render();
        game.skipDrawing = false;
    }

    void shot(String name) {
        Pixmap p = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        // The window ignores alpha, so the picture has to as well.
        var px = p.getPixels();
        for (int i = 3; i < px.capacity(); i += 4) px.put(i, (byte) 255);
        PixmapIO.writePNG(new FileHandle(out + "/" + name + ".png"), p, 1, true);
        p.dispose();
    }

    PlayScene play() { return (PlayScene) game.scene(); }

    // ---- Touch --------------------------------------------------------------------------------

    private Label find(Group g, String text) {
        for (int i = g.getChildren().size - 1; i >= 0; i--) {
            Actor a = g.getChildren().get(i);
            if (a instanceof Label l && l.getText().toString().startsWith(text)) return l;
            if (a instanceof Group c) {
                Label l = find(c, text);
                if (l != null) return l;
            }
        }
        return null;
    }

    boolean visible(String text) { return find(game.ui.stage.getRoot(), text) != null; }

    /** Taps the control that carries the text. Fails if something else covers it. */
    void tap(String text) {
        Label l = find(game.ui.stage.getRoot(), text);
        if (l == null) throw new AssertionError("no control says '" + text + "' in " + game.scene().getClass().getSimpleName());
        Vector2 p = l.localToStageCoordinates(new Vector2(Math.min(l.getWidth(), l.getPrefWidth()) / 2, l.getHeight() / 2));
        game.ui.stage.stageToScreenCoordinates(p);
        tapAt(p.x, p.y);
    }

    void tapAt(float x, float y) {
        var in = Gdx.input.getInputProcessor();
        in.touchDown(Math.round(x), Math.round(y), 0, 0);
        game.render();
        in.touchUp(Math.round(x), Math.round(y), 0, 0);
        run(.9f);
    }

    void pick(int slot) {
        play().view().slotOnScreen(slot, v);
        Gdx.input.getInputProcessor().touchDown(Math.round(v.x), Math.round(v.y), 0, 0);
    }

    void hover(int slot, int c, int r, float seconds) {
        play().view().fingerFor(slot, c, r, v);
        float x = v.x, y = v.y;
        play().view().slotOnScreen(slot, v);
        int n = Math.max(2, Math.round(seconds * 60));
        for (int i = 1; i <= n; i++) {
            float k = i / (float) n;
            Gdx.input.getInputProcessor().touchDragged(Math.round(MathUtils.lerp(v.x, x, k)), Math.round(MathUtils.lerp(v.y, y, k)), 0);
            frame(i == n);
        }
    }

    void release(int slot, int c, int r) {
        play().view().fingerFor(slot, c, r, v);
        Gdx.input.getInputProcessor().touchUp(Math.round(v.x), Math.round(v.y), 0, 0);
    }

    /** Drags a piece onto the board and checks that exactly that placement happened. */
    void drag(int slot, int c, int r) {
        GameSession s = play().session();
        int before = s.piecesPlaced();
        long want = s.piece(slot).shape().maskAt(c, r);
        long occ = s.board().occupied() | want;
        long expected = occ & ~io.github.ibraheemchand.slabwork.engine.Board.completedMask(occ);
        pick(slot);
        hover(slot, c, r, .2f);
        run(.1f);
        release(slot, c, r);
        frame(false);
        if (s.piecesPlaced() != before + 1) throw new AssertionError("drag did not place piece " + slot + " at " + c + "," + r);
        if (s.board().occupied() != expected) throw new AssertionError("piece landed on the wrong cells");
    }

    /** Plays with touches until the run stops or the limit is reached. */
    int autoplay(int moves, double noise, float pause) {
        Rng rng = new Rng(moves);
        GameSession s = play().session();
        int n = 0;
        while (n < moves && s.status() == GameSession.Status.PLAYING) {
            int[] m = Solver.choose(s, rng, noise);
            drag(m[0], m[1], m[2]);
            run(pause);
            n++;
        }
        return n;
    }

    static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
        System.out.println("  ok  " + what);
    }
}
