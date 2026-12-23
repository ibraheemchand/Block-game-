package io.github.ibraheemchand.slabwork.play;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.TimeUtils;
import io.github.ibraheemchand.slabwork.SlabworkGame;
import io.github.ibraheemchand.slabwork.engine.Achievement;
import io.github.ibraheemchand.slabwork.engine.GameMode;
import io.github.ibraheemchand.slabwork.engine.GameSession;
import io.github.ibraheemchand.slabwork.engine.GameSession.Status;
import io.github.ibraheemchand.slabwork.engine.MoveResult;
import io.github.ibraheemchand.slabwork.engine.Profile;
import io.github.ibraheemchand.slabwork.engine.Progression;
import io.github.ibraheemchand.slabwork.engine.ThemeId;
import io.github.ibraheemchand.slabwork.gfx.Theme;
import io.github.ibraheemchand.slabwork.gfx.World;
import io.github.ibraheemchand.slabwork.ui.DailyScene;
import io.github.ibraheemchand.slabwork.ui.MenuScene;
import io.github.ibraheemchand.slabwork.ui.Scene;
import io.github.ibraheemchand.slabwork.ui.Ui;

/** The game itself: heads-up display, pause, second chance and results. */
public class PlayScene extends Scene implements BoardView.Listener {
    protected static final float BOARD_TOP = 4.42f;
    protected GameSession session;
    protected final BoardView view;
    private float shownScore;
    private boolean paused;
    private float runSeconds;
    /** Counts down to the dialog that follows the end of a run. */
    private float endIn = -1;
    private Profile.RunSummary summary;
    private int lastTick;
    private boolean bestAnnounced;

    private Label scoreLabel;
    private Label subLabel;
    private Label malletCount;
    private Table malletButton;
    private Label hint;
    private Table streakPill;
    private Label streakLabel;
    private Table streakDots;
    private Ui.Bar timeBar;
    private final Vector3 v = new Vector3();

    public PlayScene(SlabworkGame game, GameSession session) {
        super(game);
        this.session = session;
        view = new BoardView(game.world, game.sfx, game.platform, this);
        view.show(session, true);
        shownScore = session.score();
    }

    public GameSession session() { return session; }

    public BoardView view() { return view; }

    // ---- Layout -------------------------------------------------------------------------------

    @Override protected void build() {
        frame();
        buildHud();
        Actor pad = new Actor();
        pad.setSize(ui.width(), ui.height());
        pad.addListener(new InputListener() {
            @Override public boolean touchDown(InputEvent e, float x, float y, int pointer, int button) {
                return !paused && view.down(px(x), py(y));
            }

            @Override public void touchDragged(InputEvent e, float x, float y, int pointer) { view.move(px(x), py(y)); }

            @Override public void touchUp(InputEvent e, float x, float y, int pointer, int button) {
                view.move(px(x), py(y));
                view.up();
                refresh();
            }

            private float px(float x) { return x / ui.width() * Gdx.graphics.getWidth(); }

            private float py(float y) { return (1 - y / ui.height()) * Gdx.graphics.getHeight(); }
        });
        root.addActorAt(0, pad);
        refresh();
        if (summary != null) showResults();
        else if (paused) showPause();
        else if (session.status() == Status.STUCK && endIn < 0) endIn = .6f;
    }

    /** Fits the heads-up display, the board and the tray into any portrait shape. */
    protected final void frame() {
        float aspect = Gdx.graphics.getHeight() / (float) Gdx.graphics.getWidth();
        float content = 17f;
        float width = Math.max(9.75f, content / aspect);
        float extra = width * aspect - content;
        float inset = ui.safeTop / ui.width() * width;
        float top = BOARD_TOP + 3.55f + inset * .6f + extra * .42f;
        view.trayY = -6.75f - Math.min(extra * .16f, .7f);
        game.world.frame(width, top - width * aspect / 2);
    }

    protected float screenY(float worldY) {
        return game.world.project(0, worldY, 0, v).y * ui.height() / Gdx.graphics.getHeight();
    }

    protected float screenX(float worldX, float worldY) {
        return game.world.project(worldX, worldY, 0, v).x * ui.width() / Gdx.graphics.getWidth();
    }

    protected void buildHud() {
        Theme t = ui.theme;
        float boardTop = screenY(BOARD_TOP);
        float topY = ui.height() - ui.safeTop - 36;

        Table pause = ui.iconButton("pause", this::showPause);
        pause.setBounds((ui.width() - ui.column()) / 2, topY - 116, 116, 116);
        root.addActor(pause);

        scoreLabel = ui.label(Ui.number(Math.round(shownScore)), Ui.Type.SCORE);
        scoreLabel.setAlignment(Align.center);
        float mid = (topY + boardTop) / 2 + 46;
        scoreLabel.setBounds(140, mid - 70, ui.width() - 280, 140);
        root.addActor(scoreLabel);
        subLabel = ui.label("", Ui.Type.BODY, t.dim);
        subLabel.setAlignment(Align.center);
        subLabel.setBounds(140, mid - 124, ui.width() - 280, 54);
        root.addActor(subLabel);

        malletButton = null;
        if (session.mode() == GameMode.CLASSIC) {
            malletButton = ui.iconButton("mallet", this::toggleMallet);
            malletButton.setBounds(ui.width() - (ui.width() - ui.column()) / 2 - 116, topY - 116, 116, 116);
            root.addActor(malletButton);
            Table badge = new Table();
            badge.setTouchable(Touchable.disabled);
            badge.setBackground(ui.pill(t.accent));
            malletCount = ui.label("", Ui.Type.SMALL, t.onAccent);
            badge.add(malletCount).padBottom(2);
            badge.setBounds(malletButton.getX() + 72, topY - 134, 58, 52);
            root.addActor(badge);
        }
        timeBar = null;
        if (session.mode() == GameMode.TIMED) {
            timeBar = ui.bar(1);
            timeBar.snap((float) (session.timeLeft() / GameSession.TIMED_SECONDS));
            timeBar.setBounds((ui.width() - ui.column()) / 2 + 20, boardTop + 26, ui.column() - 40, 18);
            root.addActor(timeBar);
        }

        streakPill = new Table();
        streakPill.setTouchable(Touchable.disabled);
        streakPill.setTransform(true);
        streakPill.setBackground(ui.pill(t.panel));
        streakPill.pad(6, 26, 8, 26);
        streakPill.add(ui.icon("flame", 38, t.accent)).size(38).padRight(10);
        streakLabel = ui.label("", Ui.Type.SMALL);
        streakPill.add(streakLabel);
        streakDots = new Table();
        streakPill.add(streakDots).padLeft(16);
        streakPill.getColor().a = 0;
        root.addActor(streakPill);

        hint = ui.label("", Ui.Type.BODY, t.ink);
        hint.setAlignment(Align.center);
        hint.setBounds(60, screenY(-BOARD_TOP) - 90, ui.width() - 120, 60);
        root.addActor(hint);
    }

    /** Brings every label in line with the session. */
    protected void refresh() {
        if (subLabel == null) return;
        long best = game.profile.best(session.mode());
        subLabel.setText(switch (session.mode()) {
            case CLASSIC -> best > session.score() ? "Best " + Ui.number(best) : best > 0 ? "New best" : "Classic";
            case TIMED -> clock();
            case DAILY -> session.gemsLeft() == 0 ? "All gems free" : session.gemsLeft() + " of " + session.gemsTotal() + " gems left";
        });
        if (malletCount != null) {
            malletCount.setText(game.profile.mallets);
            malletButton.getColor().a = game.profile.mallets > 0 || game.platform.rewardedReady() ? 1 : .45f;
        }
        hint.setText(view.malletMode() ? "Touch the board to remove a 3×3 area" : "");
        boolean on = session.streak() >= 2 && session.status() == Status.PLAYING;
        if (on) {
            streakLabel.setText("Streak " + session.streak());
            streakDots.clearChildren();
            for (int i = 0; i < 3; i++) {
                streakDots.add(ui.icon("star", 26, i < session.streakMovesLeft() ? ui.theme.accent : Ui.alpha(ui.theme.dim, .4f))).size(26).pad(2);
            }
            streakPill.pack();
            streakPill.setPosition((ui.width() - streakPill.getWidth()) / 2, screenY(BOARD_TOP) + (timeBar != null ? 56 : 14));
            streakPill.setOrigin(Align.center);
        }
        streakPill.addAction(Actions.alpha(on ? 1 : 0, .18f));
    }

    private String clock() {
        int s = (int) Math.ceil(session.timeLeft());
        return s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60;
    }

    // ---- Events from the board ----------------------------------------------------------------

    @Override public void moved(MoveResult r, float x, float y) {
        if (r.lines() > 0) {
            // Keep clear of the banner in the upper middle of the board.
            float py = y > .2f && y < 2.4f ? .2f - 1.4f : y;
            popup("+" + r.points(), x, py, Ui.Type.TITLE, ui.theme.light ? ui.theme.ink : Color.WHITE, .05f);
            String word = r.perfect() ? "Clean slate!" : switch (r.lines()) {
                case 1 -> r.streak() >= 3 ? "Streak ×" + r.streak() : null;
                case 2 -> "Double!";
                case 3 -> "Triple!";
                case 4 -> "Quadruple!";
                default -> "Masterpiece!";
            };
            if (word != null) banner(word);
            if (r.perfect()) game.sfx.play("perfect");
            if (r.secondsGained() >= 1) popup("+" + Math.round(r.secondsGained()) + " s", 3.4f, BOARD_TOP + .45f, Ui.Type.STRONG, ui.theme.accent, .2f);
            streakPill.clearActions();
            streakPill.setScale(1.18f);
            streakPill.addAction(Actions.scaleTo(1, 1, .35f, Interpolation.swingOut));
        }
        long best = game.profile.best(session.mode());
        if (!bestAnnounced && best > 0 && session.score() > best && session.mode() != GameMode.DAILY) {
            bestAnnounced = true;
            if (r.lines() < 2) banner("New best!");
        }
        afterMove();
    }

    @Override public void struck(MoveResult r) {
        game.profile.useMallet();
        game.saveProfile();
        afterMove();
    }

    protected void afterMove() {
        refresh();
        if (session.status() == Status.PLAYING) persist();
        else if (session.status() == Status.WON) endIn = 1.2f;
        else if (session.status() == Status.STUCK) {
            persist();
            endIn = 1.15f;
        }
    }

    private void persist() { if (session.mode() != GameMode.DAILY) game.saveSession(session); }

    private void popup(String text, float x, float y, Ui.Type type, Color c, float delay) {
        Label l = ui.label(text, type, c);
        l.pack();
        float sx = MathUtils.clamp(screenX(x, y) - l.getWidth() / 2, 30, ui.width() - l.getWidth() - 30);
        l.setPosition(sx, screenY(y));
        l.getColor().a = 0;
        l.addAction(Actions.sequence(Actions.delay(delay), Actions.parallel(Actions.alpha(1, .08f),
                Actions.moveBy(0, 120, .9f, Interpolation.pow3Out), Actions.delay(.55f, Actions.fadeOut(.35f))), Actions.removeActor()));
        root.addActor(l);
    }

    private void banner(String text) {
        Table t = new Table();
        t.setTouchable(Touchable.disabled);
        t.setTransform(true);
        t.setBackground(ui.primaryPlate());
        t.pad(14, 64, 26, 64);
        t.add(ui.label(text, Ui.Type.TITLE, ui.theme.onAccent));
        t.pack();
        t.setPosition((ui.width() - t.getWidth()) / 2, screenY(1.2f));
        t.setOrigin(Align.center);
        t.setScale(.4f);
        t.getColor().a = 0;
        t.addAction(Actions.sequence(Actions.delay(.16f), Actions.parallel(Actions.fadeIn(.1f), Actions.scaleTo(1, 1, .34f, Interpolation.swingOut)),
                Actions.delay(.5f), Actions.parallel(Actions.fadeOut(.25f), Actions.moveBy(0, 90, .25f, Interpolation.pow2In)), Actions.removeActor()));
        root.addActor(t);
    }

    private void toggleMallet() {
        if (session.status() != Status.PLAYING || paused) return;
        if (view.malletMode()) view.setMalletMode(false);
        else if (session.board().isEmpty()) return;
        else if (game.profile.mallets > 0) view.setMalletMode(true);
        else if (game.platform.rewardedReady()) offerMallet();
        refresh();
    }

    // ---- Loop ---------------------------------------------------------------------------------

    @Override public void update(float dt) {
        view.reduceMotion = game.profile.reduceMotion;
        view.effects.amount = game.lowQuality() ? .5f : 1;
        view.locked = paused || dialog != null;
        view.update(dt);
        float target = session.score();
        if (shownScore != target) {
            shownScore = Math.min(target, shownScore + Math.max(1, (target - shownScore) * Math.min(1, dt * 9)));
            scoreLabel.setText(Ui.number(Math.round(shownScore)));
        }
        if (paused) return;
        if (session.status() == Status.PLAYING) {
            runSeconds += dt;
            game.profile.playSeconds += dt;
        }
        if (session.mode() == GameMode.TIMED && session.status() == Status.PLAYING) tickClock(dt);
        if (endIn >= 0) {
            endIn -= dt;
            if (endIn < 0) ended();
        }
    }

    private void tickClock(float dt) {
        boolean over = session.tick(dt);
        timeBar.value = (float) (session.timeLeft() / GameSession.TIMED_SECONDS);
        subLabel.setText(clock());
        int s = (int) Math.ceil(session.timeLeft());
        if (s != lastTick && s <= 10 && s > 0) {
            game.sfx.play("tick", .8f, 1);
            subLabel.setColor(ui.theme.accent);
        }
        if (s > 10) subLabel.setColor(Color.WHITE);
        lastTick = s;
        if (over) {
            view.cancel();
            endIn = .9f;
            refresh();
        }
    }

    private void ended() {
        if (session.status() == Status.STUCK) {
            if (session.mode() == GameMode.CLASSIC && (game.profile.mallets > 0 || session.canRevive() && game.platform.rewardedReady())) {
                offerSecondChance();
            } else {
                finishRun();
            }
        } else {
            finishRun();
        }
    }

    @Override public void draw3d(World w) { view.draw(!game.lowQuality()); }

    @Override public boolean animating() {
        return !paused && session.mode() == GameMode.TIMED && session.status() == Status.PLAYING
                || view.busy() || endIn >= 0 || shownScore != session.score() || dialog != null && dialog.getActions().size > 0;
    }

    // ---- Dialogs ------------------------------------------------------------------------------

    @Override public void back() {
        if (view.malletMode()) toggleMallet(); else showPause();
    }

    @Override public void suspend() {
        view.cancel();
        if (summary == null && session.status() == Status.PLAYING && dialog == null && !(this instanceof TutorialMarker)) showPause();
        if (summary == null && session.status() != Status.OVER && session.status() != Status.WON && !(this instanceof TutorialMarker)) persist();
    }

    /** Marks scenes that are never saved. */
    protected interface TutorialMarker {}

    protected void showPause() {
        if (session.status() != Status.PLAYING && session.status() != Status.STUCK || summary != null) return;
        if (endIn >= 0) return;
        paused = true;
        view.cancel();
        view.setMalletMode(false);
        refresh();
        Table d = openDialog(this::resumePlay);
        d.add(ui.label("Paused", Ui.Type.TITLE)).padBottom(34).row();
        d.add(ui.button("Resume", "play", true, this::resumePlay)).growX().height(148).row();
        d.add(ui.button("Restart", "restart", false, () -> confirm("Restart this run?", "Your current score will be lost.", "Restart", this::restart))).growX().height(132).padTop(22).row();
        d.add(ui.button("Home", "home", false, this::leave)).growX().height(132).padTop(22).row();
        Table quick = new Table();
        quick.add(quick("sound", game.profile.sound, on -> game.profile.sound = on)).size(116).pad(14);
        quick.add(quick("music", game.profile.music, on -> game.profile.music = on)).size(116).pad(14);
        quick.add(quick("haptic", game.profile.haptics, on -> game.profile.haptics = on)).size(116).pad(14);
        d.add(quick).padTop(24);
        present(d);
    }

    private Table quick(String icon, boolean on, java.util.function.Consumer<Boolean> set) {
        Table[] holder = new Table[1];
        boolean[] state = {on};
        holder[0] = ui.iconButton(icon, () -> {
            state[0] = !state[0];
            set.accept(state[0]);
            holder[0].getChild(0).getColor().a = state[0] ? 1 : .3f;
        });
        holder[0].getChild(0).getColor().a = on ? 1 : .3f;
        return holder[0];
    }

    private void confirm(String title, String text, String yes, Runnable action) {
        Table d = openDialog(this::showPause);
        d.add(ui.label(title, Ui.Type.TITLE)).row();
        d.add(center(text)).growX().padTop(10).padBottom(34).row();
        d.add(ui.button(yes, null, true, action)).growX().height(140).row();
        d.add(ui.button("Keep playing", null, false, this::resumePlay)).growX().height(132).padTop(22);
        present(d);
    }

    protected Label center(String text) {
        Label l = ui.wrapped(text, Ui.Type.BODY, ui.theme.dim);
        l.setAlignment(Align.center);
        return l;
    }

    private void resumePlay() {
        paused = false;
        closeDialog();
    }

    private void restart() {
        if (session.mode() != GameMode.DAILY) game.saveSession(null);
        game.go(again());
    }

    private PlayScene again() {
        long seed = MathUtils.random.nextLong();
        return new PlayScene(game, switch (session.mode()) {
            case CLASSIC -> GameSession.classic(seed);
            case TIMED -> GameSession.timed(seed);
            case DAILY -> GameSession.daily(session.day());
        });
    }

    protected void leave() {
        persist();
        game.go(session.mode() == GameMode.DAILY ? new DailyScene(game) : new MenuScene(game, false));
    }

    private void offerMallet() {
        paused = true;
        Table d = openDialog(this::resumePlay);
        d.add(ui.icon("mallet", 120, ui.theme.accent)).size(120).row();
        d.add(ui.label("Out of mallets", Ui.Type.TITLE)).padTop(14).row();
        d.add(center("Watch a short ad for one more, or earn them by clearing lines and levelling up.")).growX().padTop(8).padBottom(34).row();
        d.add(ui.button("Watch ad", "ad", true, () -> rewarded(() -> {
            game.profile.addMallets(1);
            game.saveProfile();
            game.sfx.play("reward");
            resumePlay();
            refresh();
        }))).growX().height(140).row();
        d.add(ui.button("No thanks", null, false, this::resumePlay)).growX().height(132).padTop(22);
        present(d);
    }

    /** Runs the reward only if the ad was watched. Any failure leaves the dialog open. */
    private void rewarded(Runnable reward) {
        game.platform.showRewarded(earned -> {
            Gdx.graphics.requestRendering();
            if (!earned) return;
            game.ads.adShown(TimeUtils.millis());
            reward.run();
        });
    }

    private void offerSecondChance() {
        paused = true;
        Table d = openDialog(this::finishRun);
        d.add(ui.label("No piece fits", Ui.Type.TITLE)).row();
        d.add(center("The run ends at " + Ui.number(session.score()) + " points unless you make room.")).growX().padTop(8).padBottom(34).row();
        if (game.profile.mallets > 0) {
            d.add(ui.button("Use a mallet (" + game.profile.mallets + ")", "mallet", true, () -> {
                resumePlay();
                view.setMalletMode(true);
                refresh();
            })).growX().height(140).row();
        }
        if (session.canRevive() && game.platform.rewardedReady()) {
            d.add(ui.button("Second chance", "ad", game.profile.mallets == 0, () -> rewarded(() -> {
                resumePlay();
                view.revive(session.revive());
                persist();
                refresh();
            }))).growX().height(140).padTop(22).row();
        }
        d.add(ui.button("Finish run", null, false, this::finishRun)).growX().height(132).padTop(22);
        present(d);
    }

    // ---- Results ------------------------------------------------------------------------------

    private void finishRun() {
        if (summary != null) return;
        paused = true;
        closeDialog();
        boolean won = session.status() == Status.WON;
        session.finish();
        if (!won) view.fadeOut();
        summary = game.profile.finishRun(session);
        if (session.mode() != GameMode.DAILY) game.saveSession(null);
        game.saveProfile();
        game.ads.gameFinished();
        boolean cheer = won || summary.newBest() && summary.previousBest() > 0;
        game.sfx.play(cheer ? "levelup" : "gameover", .8f, 1);
        root.addAction(Actions.delay(won ? .1f : .75f, Actions.run(this::showResults)));
    }

    private void showResults() {
        Theme t = ui.theme;
        Profile p = game.profile;
        boolean won = session.status() == Status.WON;
        Table d = openDialog(() -> exit(new MenuScene(game, false)));
        boolean record = summary.newBest() && summary.previousBest() > 0;
        String title = session.mode() == GameMode.DAILY ? won ? "Puzzle solved" : "Not this time"
                : record ? "New best!" : session.mode() == GameMode.TIMED ? "Time’s up" : "Run complete";
        d.add(ui.label(title, Ui.Type.TITLE)).row();
        d.add(ui.label(Ui.number(session.score()), Ui.Type.SCORE, record || won ? t.accent : t.ink)).padTop(4).row();
        if (session.mode() == GameMode.DAILY) {
            int n = p.dailyStreak(game.today());
            d.add(center(won ? "Daily streak: " + n + (n == 1 ? " day" : " days")
                    : session.gemsLeft() + " gems left. This puzzle has been solved by our checker, so there is a way.")).growX().row();
        } else if (!record) {
            d.add(ui.label("Best " + Ui.number(p.best(session.mode())), Ui.Type.BODY, t.dim)).row();
        }

        Table facts = new Table();
        fact(facts, Ui.number(session.linesCleared()), "Lines");
        fact(facts, "×" + session.bestStreak(), "Best streak");
        fact(facts, Ui.number(session.piecesPlaced()), "Pieces");
        d.add(facts).growX().padTop(28).row();

        Table xp = new Table();
        xp.setBackground(ui.card());
        xp.pad(24, 34, 30, 34);
        Table line = new Table();
        line.add(ui.label("Level " + summary.levelAfter(), Ui.Type.BODY)).left().expandX();
        line.add(ui.label("+" + summary.xp() + " XP", Ui.Type.BODY, t.accent)).right();
        xp.add(line).growX().row();
        Ui.Bar bar = ui.bar(0);
        bar.snap(summary.levelAfter() > summary.levelBefore() ? 0
                : Math.max(0, Progression.xpIntoLevel(p.xp) - summary.xp()) / (float) Progression.xpForNext(p.level()));
        bar.addAction(Actions.delay(.45f, Actions.run(() -> bar.value = Progression.xpIntoLevel(p.xp) / (float) Progression.xpForNext(p.level()))));
        xp.add(bar).growX().height(18).padTop(14);
        d.add(xp).growX().padTop(26).row();

        int shown = 0;
        for (ThemeId id : summary.themes()) if (shown++ < 3) news(d, "palette", Theme.of(id).title + " unlocked");
        if (summary.mallets() > 0 && shown++ < 3) news(d, "mallet", "+" + summary.mallets() + (summary.mallets() == 1 ? " mallet" : " mallets"));
        for (Achievement a : summary.achievements()) if (shown++ < 3) news(d, "trophy", a.title + ": " + a.detail.toLowerCase(java.util.Locale.ROOT));

        boolean dailyDone = session.mode() == GameMode.DAILY && won;
        d.add(ui.button(dailyDone ? "Calendar" : session.mode() == GameMode.DAILY ? "Try again" : "Play again", dailyDone ? "calendar" : "restart", true,
                () -> exit(dailyDone ? new DailyScene(game) : again()))).growX().height(148).padTop(34).row();
        d.add(ui.button("Home", "home", false, () -> exit(new MenuScene(game, false)))).growX().height(132).padTop(22);
        present(d);
    }

    private void fact(Table row, String value, String name) {
        Table f = new Table();
        f.add(ui.label(value, Ui.Type.STRONG)).row();
        f.add(ui.label(name, Ui.Type.SMALL, ui.theme.dim));
        row.add(f).growX().uniformX();
    }

    private void news(Table d, String icon, String text) {
        Table n = new Table();
        n.add(ui.icon(icon, 46, ui.theme.accent)).size(46).padRight(20);
        n.add(ui.wrapped(text, Ui.Type.SMALL, ui.theme.ink)).growX();
        d.add(n).growX().padTop(18).row();
    }

    /** The only place an interstitial can appear: after the results, on the way out. */
    private void exit(Scene to) {
        long now = TimeUtils.millis();
        boolean celebrate = session.status() == Status.WON || summary.newBest() && summary.previousBest() > 0;
        if (game.ads.mayShowInterstitial(game.profile.totalGames(), runSeconds, celebrate, now) && game.platform.interstitialReady()) {
            game.ads.adShown(now);
            game.platform.showInterstitial(() -> {
                game.ads.adShown(TimeUtils.millis());
                game.go(to);
            });
        } else {
            game.go(to);
        }
    }
}
