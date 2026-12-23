package io.github.ibraheemchand.slabwork.ui;

import com.badlogic.gdx.scenes.scene2d.ui.Table;
import io.github.ibraheemchand.slabwork.SlabworkGame;
import io.github.ibraheemchand.slabwork.engine.Achievement;
import io.github.ibraheemchand.slabwork.gfx.Theme;

/** Achievements with live progress. */
public final class AwardsScene extends Scene {
    public AwardsScene(SlabworkGame game) { super(game); }

    @Override protected void build() {
        Theme t = ui.theme;
        Table b = page("Awards");
        b.add(ui.label(game.profile.achievementCount() + " of " + Achievement.values().length + " earned", Ui.Type.BODY, t.dim)).left().width(ui.column()).padBottom(18).row();
        for (int pass = 0; pass < 2; pass++) {
            for (Achievement a : Achievement.values()) {
                boolean has = game.profile.has(a);
                if (has != (pass == 0)) continue;
                Table r = new Table();
                r.setBackground(ui.panel());
                r.pad(30, 36, 34, 40);
                Table medal = new Table();
                medal.setBackground(ui.pill(has ? t.accent : t.raised));
                medal.add(ui.icon(has ? "trophy" : "lock", 52, has ? t.onAccent : t.dim)).size(52);
                r.add(medal).size(108).padRight(32);
                Table w = new Table();
                w.add(ui.label(a.title, Ui.Type.STRONG)).left().expandX();
                w.add(ui.label("+" + a.xp + " XP", Ui.Type.SMALL, has ? t.accent : t.dim)).right().row();
                w.add(ui.label(a.detail, Ui.Type.SMALL, t.dim)).left().colspan(2).row();
                if (!has && a.goal > 1) {
                    long v = a.progress(game.profile);
                    Table p = new Table();
                    Ui.Bar bar = ui.bar(0);
                    bar.snap(v / (float) a.goal);
                    p.add(bar).growX().height(14);
                    p.add(ui.label(Ui.number(v) + " / " + Ui.number(a.goal), Ui.Type.SMALL, t.dim)).padLeft(22);
                    w.add(p).growX().colspan(2).padTop(10);
                }
                r.add(w).growX();
                b.add(r).width(ui.column()).padBottom(20).row();
            }
        }
    }

    @Override public boolean animating() { return false; }
}
