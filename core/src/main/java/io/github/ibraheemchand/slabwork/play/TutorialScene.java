package io.github.ibraheemchand.slabwork.play;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import io.github.ibraheemchand.slabwork.SlabworkGame;
import io.github.ibraheemchand.slabwork.engine.GameSession;
import io.github.ibraheemchand.slabwork.engine.MoveResult;
import io.github.ibraheemchand.slabwork.engine.Tutorial;
import io.github.ibraheemchand.slabwork.gfx.QuadBatch;
import io.github.ibraheemchand.slabwork.gfx.World;
import io.github.ibraheemchand.slabwork.ui.Scene;
import io.github.ibraheemchand.slabwork.ui.Ui;

/** Interactive introduction: two real moves, then three facts. */
public final class TutorialScene extends PlayScene implements PlayScene.TutorialMarker {
    private int step;
    private float time;
    private float nextIn = -1;
    private boolean retry;

    public TutorialScene(SlabworkGame game) { super(game, Tutorial.step(0)); }

    @Override protected void buildHud() {
        super.buildHud();
        root.clearChildren();
        String[] title = {"Fill a line", "Lines count both ways"};
        String[] text = {"Drag the piece into the gap. A full row of eight clears.",
            "This piece completes a row and a column at once. Together they score more."};
        int i = Math.min(step, 1);
        float top = ui.height() - ui.safeTop - 36, bottom = screenY(BOARD_TOP);
        Table t = new Table();
        t.setBounds((ui.width() - ui.column()) / 2, bottom, ui.column(), top - bottom);
        t.add(ui.label(title[i], Ui.Type.TITLE)).row();
        Label l = ui.wrapped(text[i], Ui.Type.BODY, ui.theme.dim);
        l.setAlignment(Align.center);
        t.add(l).growX().padTop(10).row();
        root.addActor(t);
        Table skip = new Table();
        skip.add(ui.label("Skip", Ui.Type.BODY, ui.theme.dim)).pad(20, 40, 20, 40);
        ui.tappable(skip, this::finish);
        skip.pack();
        skip.setPosition((ui.width() - skip.getWidth()) / 2, ui.safeBottom + 14);
        root.addActor(skip);
    }

    @Override protected void refresh() {}

    @Override protected void afterMove() {}

    @Override public void moved(MoveResult r, float x, float y) {
        super.moved(r, x, y);
        retry = r.lines() <= step;
        nextIn = retry ? .45f : 1.25f;
        view.locked = true;
    }

    @Override public void update(float dt) {
        super.update(dt);
        time += dt;
        if (view.dragging()) time = 0;
        if (nextIn < 0) return;
        view.locked = true;
        nextIn -= dt;
        if (nextIn >= 0) return;
        if (!retry) step++;
        if (step >= Tutorial.STEPS) {
            facts();
            return;
        }
        session = Tutorial.step(step);
        view.show(session, !retry);
        time = -1;
        rebuild();
    }

    private void facts() {
        Table d = openDialog(this::finish);
        d.add(ui.label("Good to know", Ui.Type.TITLE)).padBottom(20).row();
        fact(d, "shield", "Always fair", "Every hand of three can be placed in full when it is dealt.");
        fact(d, "flame", "Streaks", "Clear again within three moves and each clear is worth more.");
        fact(d, "mallet", "Mallet", "Removes a 3×3 area. You earn more by playing.");
        d.add(ui.button("Start playing", "play", true, this::finish)).growX().height(148).padTop(36);
        present(d);
    }

    private void fact(Table d, String icon, String title, String text) {
        Table t = new Table();
        t.add(ui.icon(icon, 72, ui.theme.accent)).size(72).top().padRight(30).padTop(8);
        Table w = new Table();
        w.add(ui.label(title, Ui.Type.STRONG)).left().row();
        w.add(ui.wrapped(text, Ui.Type.BODY, ui.theme.dim)).growX().left();
        t.add(w).growX();
        d.add(t).growX().padTop(24).row();
    }

    private void finish() {
        boolean first = !game.profile.tutorialDone;
        game.profile.tutorialDone = true;
        game.saveProfile();
        Scene to = first ? new PlayScene(game, GameSession.classic(MathUtils.random.nextLong())) : new io.github.ibraheemchand.slabwork.ui.MenuScene(game, false);
        game.go(to);
    }

    @Override public void back() { game.go(new io.github.ibraheemchand.slabwork.ui.MenuScene(game, false)); }

    @Override public boolean animating() { return true; }

    @Override protected void showPause() {}

    /** Shows the drag as a moving light from the tray to the gap. */
    @Override public void draw3d(World w) {
        super.draw3d(w);
        if (time < .4f || view.dragging() || nextIn >= 0 || dialog != null || step >= Tutorial.STEPS) return;
        float k = (time - .4f) % 2.2f / 2.2f;
        float m = Interpolation.smoother.apply(MathUtils.clamp((k - .15f) / .55f, 0, 1));
        int[] t = Tutorial.target(step);
        var piece = session.piece(1);
        if (piece == null) return;
        float tx = BoardView.cellX(t[0]) + (piece.shape().width - 1) / 2f, ty = BoardView.cellY(t[1]);
        float x = tx * m, y = MathUtils.lerp(view.trayY, ty, m);
        float a = MathUtils.clamp(Math.min(k * 8, (1 - k) * 5), 0, 1);
        Color c = w.theme().light ? w.theme().accent : w.theme().gem;
        for (int i = 0; i < piece.shape().size; i++) {
            float ox = i - (piece.shape().size - 1) / 2f;
            float s = MathUtils.lerp(.6f, 1, m);
            w.quads.add(QuadBatch.CELL, x + ox * s, y, .7f, s, s, c.r, c.g, c.b, a * .35f);
        }
        w.quads.add(QuadBatch.RING, x, y - .1f, .8f, 1.3f, 1.3f, c.r, c.g, c.b, a);
        w.quads.add(QuadBatch.DOT, x, y - .1f, .8f, .9f, .9f, c.r, c.g, c.b, a * .8f);
        w.flushShadows();
    }
}
