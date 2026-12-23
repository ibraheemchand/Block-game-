package io.github.ibraheemchand.slabwork.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import io.github.ibraheemchand.slabwork.SlabworkGame;
import io.github.ibraheemchand.slabwork.engine.ThemeId;
import io.github.ibraheemchand.slabwork.gfx.BlockBatch;
import io.github.ibraheemchand.slabwork.gfx.QuadBatch;
import io.github.ibraheemchand.slabwork.gfx.Theme;
import io.github.ibraheemchand.slabwork.gfx.World;

/** Material picker with a live 3D sample. Locked materials can be looked at before they are earned. */
public final class ThemesScene extends Scene {
    private static final String[] SAMPLE = {"00.1", "0221", "3421", "3445", "3655"};
    private ThemeId shown;
    private float time;
    private float areaTop;
    private float areaBottom;

    public ThemesScene(SlabworkGame game) {
        super(game);
        shown = game.profile.theme;
    }

    @Override protected void build() {
        Theme t = ui.theme;
        Table all = new Table();
        all.setFillParent(true);
        all.top().padTop(ui.safeTop + 40).padBottom(ui.safeBottom + 40);
        Table head = new Table();
        head.add(ui.iconButton("back", this::back)).size(116);
        head.add(ui.label("Themes", Ui.Type.TITLE)).expandX().left().padLeft(34);
        all.add(head).width(ui.column()).row();
        all.add().expandY().row();

        boolean open = game.profile.isUnlocked(shown);
        Theme s = Theme.of(shown);
        all.add(ui.label(s.title, Ui.Type.TITLE)).row();
        all.add(ui.label(open ? s.blurb : "Reach level " + shown.unlockLevel + " to unlock (you are level " + game.profile.level() + ")",
                Ui.Type.BODY, t.dim)).padTop(4).padBottom(30).row();

        Table row = new Table();
        for (ThemeId id : ThemeId.values()) {
            Theme o = Theme.of(id);
            boolean unlocked = game.profile.isUnlocked(id);
            Table c = new Table();
            c.setBackground(id == shown ? ui.accentCard() : ui.card());
            Table sw = new Table();
            for (int i = 0; i < 4; i++) {
                Table dot = new Table();
                dot.setBackground(ui.pill(o.blocks[new int[]{0, 1, 4, 5}[i]]));
                sw.add(dot).size(48).pad(4);
                if (i == 1) sw.row();
            }
            c.add(sw).row();
            c.add(unlocked ? ui.icon("check", 44, id == game.profile.theme ? id == shown ? t.onAccent : t.accent : Ui.alpha(t.ink, 0))
                    : ui.icon("lock", 44, id == shown ? t.onAccent : t.dim)).size(44).padTop(12);
            ui.tappable(c, () -> preview(id));
            row.add(c).uniformX().growX().height(210).pad(7);
        }
        all.add(row).width(ui.column()).row();
        String action = !open ? "Locked" : shown == game.profile.theme ? "In use" : "Use this theme";
        Table b = ui.button(action, open ? "check" : "lock", open && shown != game.profile.theme, () -> {
            if (game.profile.isUnlocked(shown)) game.setTheme(shown);
        });
        all.add(b).width(ui.column()).height(148).padTop(28);
        root.addActor(all);

        areaTop = ui.height() - ui.safeTop - 40 - 116;
        areaBottom = ui.safeBottom + 40 + 148 + 28 + 210 + 14 + 30 + 60 + 90;
    }

    /** Shows a material without saving it as the player's choice. */
    private void preview(ThemeId id) {
        shown = id;
        Theme t = Theme.of(id);
        game.world.setTheme(t);
        ui.theme = t;
        time = 0;
        rebuild();
    }

    /** For scripted captures. */
    public void showForCapture(ThemeId id) { preview(id); }

    @Override public void back() {
        if (shown != game.profile.theme) {
            game.world.setTheme(Theme.of(game.profile.theme));
            ui.theme = game.world.theme();
        }
        super.back();
    }

    @Override public void update(float dt) { time += dt; }

    @Override public boolean animating() { return true; }

    @Override public void draw3d(World w) {
        float rows = SAMPLE.length, cols = SAMPLE[0].length();
        // The tray has to fit between the title and the text, on any screen.
        float free = (areaTop - areaBottom) / ui.height();
        float aspect = Gdx.graphics.getHeight() / (float) Gdx.graphics.getWidth();
        float width = Math.max(6.4f, (rows + 2.2f) / free / aspect);
        w.frame(width, 0);
        w.frame(width, -((areaTop + areaBottom) / 2 / ui.height() - .5f) * w.viewHeight());
        Theme t = w.theme();
        w.board(cols, rows, 1, 1);
        for (int pass = 0; pass < 3; pass++) {
            BlockBatch b = pass == 1 ? w.beginBlocks() : null;
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    char ch = SAMPLE[r].charAt(c);
                    if (ch == '.') continue;
                    float k = Math.min(1, Math.max(0, (time - (r + c) * .045f) * 3.2f));
                    float z = (1 - com.badlogic.gdx.math.Interpolation.bounceOut.apply(k)) * 2.5f;
                    float x = c - (cols - 1) / 2f, y = (rows - 1) / 2f - r;
                    var color = t.blocks[ch - '0'];
                    if (pass == 0) w.blockShadow(x, y, z, 1, 1);
                    else if (pass == 1) b.add(x, y, .21f + z, 1, color, 0, 0, c * w.texScale() + (ch - '0') * .37f, -r * w.texScale());
                    else if (t.halo > 0) w.quads.add(QuadBatch.GLOW, x, y, .4f + z, 2.6f, 2.6f, color.r, color.g, color.b, t.halo * .26f);
                }
            }
            if (pass == 0) w.flushShadows(); else if (pass == 1) w.endBlocks(); else w.flushLight(false);
        }
    }
}
