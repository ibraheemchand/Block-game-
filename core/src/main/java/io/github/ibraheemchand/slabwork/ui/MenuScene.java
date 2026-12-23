package io.github.ibraheemchand.slabwork.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import io.github.ibraheemchand.slabwork.SlabworkGame;
import io.github.ibraheemchand.slabwork.engine.DailyReward;
import io.github.ibraheemchand.slabwork.engine.GameMode;
import io.github.ibraheemchand.slabwork.engine.GameSession;
import io.github.ibraheemchand.slabwork.engine.Progression;
import io.github.ibraheemchand.slabwork.engine.Rng;
import io.github.ibraheemchand.slabwork.engine.Shape;
import io.github.ibraheemchand.slabwork.engine.Shapes;
import io.github.ibraheemchand.slabwork.gfx.BlockBatch;
import io.github.ibraheemchand.slabwork.gfx.QuadBatch;
import io.github.ibraheemchand.slabwork.gfx.Theme;
import io.github.ibraheemchand.slabwork.gfx.World;
import io.github.ibraheemchand.slabwork.play.PlayScene;
import io.github.ibraheemchand.slabwork.play.TutorialScene;

/** Title and mode selection. The name is set in blocks of the current material. */
public final class MenuScene extends Scene {
    /** One digit per letter. */
    private static final String[] LOGO = {
        ".000.1...222.33..",
        ".0...1...2.2.3.3.",
        ".000.1...222.33..",
        "...0.1...2.2.3.3.",
        ".000.111.2.2.33..",
        ".................",
        "3...3.444.00..1.1",
        "3...3.4.4.0.0.1.1",
        "3.3.3.4.4.00..11.",
        "33333.4.4.0.0.1.1",
        ".3.3..444.0.0.1.1",
    };
    private static final int[] TINT = {0, 1, 4, 2, 5};
    private static final int COLS = LOGO[0].length();

    private float time;
    private float logoY;
    private final Color tint = new Color();
    private float width;
    private int rows = LOGO.length + 2;
    /** Colour per cell of the title board, -1 where empty. */
    private int[][] cells = {};

    /** Sets the word in the middle and lays loose pieces around it, denser towards the bottom. */
    private void compose() {
        int cols = COLS + 2;
        cells = new int[rows][cols];
        for (int[] r : cells) java.util.Arrays.fill(r, -1);
        int top = (rows - LOGO.length) / 2;
        for (int r = 0; r < LOGO.length; r++) {
            for (int c = 0; c < COLS; c++) if (LOGO[r].charAt(c) != '.') cells[top + r][c + 1] = TINT[LOGO[r].charAt(c) - '0'];
        }
        Rng rng = new Rng(29);
        for (int i = 0; i < 900; i++) {
            Shape s = Shapes.ALL.get(rng.nextInt(Shapes.ALL.size()));
            int c = rng.nextInt(cols - s.width + 1), r = rng.nextInt(Math.max(1, rows - s.height + 1));
            boolean above = r + s.height < top, below = r > top + LOGO.length;
            if (!above && !below) continue;
            // Chance falls with the distance from the nearer edge.
            float edge = above ? r / (float) top : (rows - r - s.height) / (float) top;
            if (rng.nextDouble() < edge * 1.25) continue;
            boolean free = true;
            for (int k = 0; k < s.size; k++) free &= cells[r + s.row(k)][c + s.col(k)] < 0;
            if (!free) continue;
            int color = rng.nextInt(7);
            for (int k = 0; k < s.size; k++) cells[r + s.row(k)][c + s.col(k)] = color;
        }
    }


    public MenuScene(SlabworkGame game, boolean intro) {
        super(game);
        time = intro ? 0 : 5;
    }

    @Override protected void build() {
        var p = game.profile;
        Theme t = ui.theme;
        int today = game.today();

        Table all = new Table();
        all.setFillParent(true);
        all.padTop(ui.safeTop + 40).padBottom(ui.safeBottom + 44);
        root.addActor(all);

        // Level and daily gift
        Table top = new Table();
        Table level = new Table();
        level.setBackground(ui.card());
        level.pad(18, 34, 24, 34);
        level.add(ui.label("Level " + p.level(), Ui.Type.BODY)).left().expandX();
        level.add(ui.label(Progression.xpIntoLevel(p.xp) + " / " + Progression.xpForNext(p.level()) + " XP", Ui.Type.SMALL, t.dim)).right().row();
        level.add(ui.bar(Progression.xpIntoLevel(p.xp) / (float) Progression.xpForNext(p.level()))).height(16).growX().colspan(2).padTop(10);
        top.add(level).growX().height(136);
        Stack giftBox = new Stack();
        Table gift = ui.iconButton("gift", this::showReward);
        giftBox.add(gift);
        if (p.rewardAvailable(today)) {
            Table dot = new Table();
            dot.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.disabled);
            dot.top().right();
            var g = ui.icon("sparkles", 52, t.accent);
            dot.add(g).size(52).pad(-6);
            g.setOrigin(26, 26);
            g.addAction(Actions.forever(Actions.sequence(Actions.scaleTo(1.25f, 1.25f, .6f, Interpolation.sine), Actions.scaleTo(1, 1, .6f, Interpolation.sine))));
            giftBox.add(dot);
        }
        top.add(giftBox).size(136).padLeft(24);
        all.add(top).width(ui.column()).top().row();

        all.add().expandY().row();

        // Modes
        GameSession s = game.saved;
        boolean resumeClassic = s != null && s.mode() == GameMode.CLASSIC;
        Table play = new Table();
        play.setBackground(ui.primaryPlate());
        play.pad(20, 56, 32, 48);
        Table words = new Table();
        words.left();
        words.add(ui.label(resumeClassic ? "Continue" : "Play", Ui.Type.TITLE, t.onAccent)).left().row();
        String sub = resumeClassic ? "Classic, " + Ui.number(s.score()) + " points so far"
                : p.best(GameMode.CLASSIC) > 0 ? "Classic, best " + Ui.number(p.best(GameMode.CLASSIC)) : "Classic, no time limit";
        words.add(ui.label(sub, Ui.Type.SMALL, Ui.alpha(t.onAccent, .78f))).left().padTop(2);
        play.add(words).expandX().left();
        play.add(ui.icon("play", 84, t.onAccent)).size(84);
        ui.tappable(play, () -> startClassic(resumeClassic));
        all.add(play).width(ui.column()).height(214).row();

        Table modes = new Table();
        boolean resumeTimed = s != null && s.mode() == GameMode.TIMED;
        modes.add(mode("timer", "Timed", resumeTimed ? "Continue, " + (int) s.timeLeft() + " s left"
                : p.best(GameMode.TIMED) > 0 ? "Best " + Ui.number(p.best(GameMode.TIMED)) : "Two minutes", () -> game.go(new PlayScene(game,
                resumeTimed ? s : GameSession.timed(MathUtils.random.nextLong()))))).uniformX().grow().padRight(24);
        int streak = p.dailyStreak(today);
        modes.add(mode("gem", "Daily", p.isDailyDone(today) ? "Solved today" : streak > 0 ? streak + "-day streak" : "New puzzle",
                () -> game.go(new DailyScene(game)))).uniformX().grow();
        all.add(modes).width(ui.column()).height(228).padTop(24).row();

        Table nav = new Table();
        String[][] items = {{"palette", "Themes"}, {"trophy", "Awards"}, {"chart", "Stats"}, {"settings", "Settings"}};
        for (String[] it : items) {
            Table b = new Table();
            b.add(ui.icon(it[0], 62, t.ink)).size(62).row();
            b.add(ui.label(it[1], Ui.Type.SMALL, t.dim)).padTop(10);
            ui.tappable(b, () -> game.go(switch (it[1]) {
                case "Themes" -> new ThemesScene(game);
                case "Awards" -> new AwardsScene(game);
                case "Stats" -> new StatsScene(game);
                default -> new SettingsScene(game);
            }));
            nav.add(b).uniformX().growX().height(170);
        }
        all.add(nav).width(ui.column()).padTop(16);

        if (time < 1) {
            for (var a : new Table[]{top, play, modes, nav}) {
                a.getColor().a = 0;
                a.addAction(Actions.delay(1.15f, Actions.fadeIn(.45f)));
            }
        }
        // The logo sits in the middle of the free space between the top row and the buttons.
        float freeTop = ui.height() - ui.safeTop - 40 - 136;
        float freeBottom = ui.safeBottom + 44 + 170 + 16 + 228 + 24 + 214;
        logoY = ((freeTop + freeBottom) / 2 / ui.height() - .5f);
        width = Math.max(COLS + 4.8f, 34f * ui.width() / ui.height());
        // As many whole rows as fit, always odd so that the word stays centred.
        float units = (freeTop - freeBottom) / ui.width() * width - 3.2f;
        rows = MathUtils.clamp((int) units / 2 * 2 + 1, LOGO.length + 2, 23);
        compose();
    }

    private Table mode(String icon, String title, String sub, Runnable go) {
        Table m = new Table();
        m.setBackground(ui.panel());
        m.pad(28, 36, 32, 30);
        m.left();
        m.add(ui.icon(icon, 66, ui.theme.accent)).size(66).left().padBottom(14).row();
        m.add(ui.label(title, Ui.Type.STRONG)).left().row();
        m.add(ui.label(sub, Ui.Type.SMALL, ui.theme.dim)).left();
        return ui.tappable(m, go);
    }

    private void startClassic(boolean resume) {
        if (!game.profile.tutorialDone) game.go(new TutorialScene(game));
        else game.go(new PlayScene(game, resume ? game.saved : GameSession.classic(MathUtils.random.nextLong())));
    }

    private void showReward() {
        var p = game.profile;
        Theme t = ui.theme;
        int today = game.today();
        boolean open = p.rewardAvailable(today);
        Table d = openDialog(this::closeDialog);
        d.add(ui.label("Daily gift", Ui.Type.TITLE)).row();
        d.add(ui.wrapped(open ? "Day " + (p.rewardStep + 1) + " of 7. Miss a day and you simply carry on here."
                : "Collected. The next gift opens tomorrow.", Ui.Type.SMALL, t.dim)).growX().padTop(8).padBottom(30).row();
        ((com.badlogic.gdx.scenes.scene2d.ui.Label) d.getChildren().peek()).setAlignment(com.badlogic.gdx.utils.Align.center);
        Table grid = new Table();
        for (int i = 0; i < DailyReward.DAYS; i++) {
            DailyReward r = DailyReward.of(i);
            boolean taken = i < p.rewardStep || !open && p.rewardStep == 0;
            boolean now = open && i == p.rewardStep;
            Table c = new Table();
            c.setBackground(now ? ui.accentCard() : ui.card());
            var ink = now ? t.onAccent : t.ink;
            c.add(ui.icon(taken ? "check" : r.mallets() > 0 ? "mallet" : "star", 58, taken ? t.dim : ink)).size(58).row();
            c.add(ui.label(r.mallets() > 0 ? "×" + r.mallets() : "+" + r.xp() + " XP", Ui.Type.SMALL, taken ? t.dim : ink)).padTop(6);
            boolean last = i == DailyReward.DAYS - 1;
            if (i == 4) grid.row();
            grid.add(c).growX().uniformX().height(168).pad(8).colspan(last ? 2 : 1);
        }
        d.add(grid).growX().row();
        d.add(ui.button(open ? "Collect" : "Close", null, true, () -> {
            if (open) {
                p.claimReward(today);
                game.sfx.play("reward");
                game.saveProfile();
                rebuild();
            } else {
                closeDialog();
            }
        })).growX().height(140).padTop(30);
        present(d);
    }

    @Override public void back() { Gdx.app.exit(); }

    @Override public void update(float dt) {
        float before = time;
        time += dt;
        for (int c = 0; c < COLS; c++) {
            float land = landing(c, rows / 2);
            if (before < land && time >= land && c % 3 == 0) game.sfx.play("pick", .45f, .85f + c * .025f);
        }
    }

    private float landing(int col, int row) { return .2f + col * .03f + (rows - row) * .028f; }

    @Override public void draw3d(World w) {
        w.frame(width, 0);
        w.frame(width, -logoY * w.viewHeight());
        Theme t = w.theme();
        int cols = COLS + 2;
        w.board(cols, rows, 1, 1);
        boolean rich = !game.lowQuality();
        int top = (rows - LOGO.length) / 2;
        for (int pass = 0; pass < 3; pass++) {
            if (pass == 2 && (t.halo == 0 || !rich)) break;
            BlockBatch b = pass == 1 ? w.beginBlocks() : null;
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    int ch = cells[r][c];
                    if (ch < 0) continue;
                    float k = MathUtils.clamp((time - landing(c, r)) / .34f, 0, 1);
                    if (k <= 0) continue;
                    float x = c - (cols - 1) / 2f, y = (rows - 1) / 2f - r;
                    float z = (1 - Interpolation.bounceOut.apply(k)) * 7;
                    boolean word = r >= top && r < top + LOGO.length;
                    // A slow ripple runs through the letters every few seconds.
                    float wave = time % 6 * 9 - 8 - c - (r - top) * .5f;
                    float up = !word || game.profile.reduceMotion ? 0 : (float) Math.exp(-wave * wave * .35f);
                    z += up * .45f + (word ? .10f : 0);
                    // Loose pieces sink into the board's own colour so that the word stands out.
                    var color = word ? t.blocks[ch] : tint.set(t.blocks[ch]).lerp(t.board(), .62f);
                    if (pass == 0) w.blockShadow(x, y, z, 1, 1);
                    else if (pass == 1) b.add(x, y, .21f + z, 1, color, up * .10f, 0, c * w.texScale() + ch * .3f, -r * w.texScale());
                    else w.quads.add(QuadBatch.GLOW, x, y, .4f + z, 2.8f, 2.8f, color.r, color.g, color.b, t.halo * (word ? .24f + up * .2f : .07f));
                }
            }
            if (pass == 0) w.flushShadows(); else if (pass == 1) w.endBlocks(); else w.flushLight(false);
        }
    }
}
