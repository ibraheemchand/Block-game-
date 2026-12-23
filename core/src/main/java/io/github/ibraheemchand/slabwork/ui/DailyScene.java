package io.github.ibraheemchand.slabwork.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import io.github.ibraheemchand.slabwork.SlabworkGame;
import io.github.ibraheemchand.slabwork.engine.DailyPuzzle;
import io.github.ibraheemchand.slabwork.engine.Dates;
import io.github.ibraheemchand.slabwork.engine.GameSession;
import io.github.ibraheemchand.slabwork.gfx.Theme;
import io.github.ibraheemchand.slabwork.play.PlayScene;

/** Month calendar of date-seeded puzzles. */
public final class DailyScene extends Scene {
    private static final String[] MONTHS = {"January", "February", "March", "April", "May", "June", "July", "August",
        "September", "October", "November", "December"};
    private int selected;

    public DailyScene(SlabworkGame game) {
        super(game);
        selected = game.today();
    }

    @Override protected void build() {
        Theme t = ui.theme;
        int today = game.today();
        int[] d = Dates.civil(selected);
        Table b = page("Daily puzzle");

        Table streak = new Table();
        streak.setBackground(ui.panel());
        streak.pad(34, 44, 40, 44);
        Table s1 = stat("flame", String.valueOf(game.profile.dailyStreak(today)), "Day streak");
        Table s2 = stat("crown", String.valueOf(game.profile.bestDailyStreak), "Best streak");
        Table s3 = stat("gem", String.valueOf(game.profile.dailyWins()), "Solved");
        streak.add(s1).uniformX().growX();
        streak.add(s2).uniformX().growX();
        streak.add(s3).uniformX().growX();
        b.add(streak).width(ui.column()).row();

        Table cal = new Table();
        cal.setBackground(ui.panel());
        cal.pad(36, 36, 44, 36);
        Table head = new Table();
        int first = Dates.epochDay(d[0], d[1], 1);
        head.add(ui.tappable(arrow(true, true), () -> select(first - 1))).size(96);
        head.add(ui.label(MONTHS[d[1] - 1] + " " + d[0], Ui.Type.STRONG)).expandX();
        int nextMonth = first + Dates.daysInMonth(d[0], d[1]);
        boolean canNext = nextMonth <= today;
        Table fwd = arrow(false, canNext);
        if (canNext) ui.tappable(fwd, () -> select(Math.min(today, nextMonth + Dates.daysInMonth(Dates.civil(nextMonth)[0], Dates.civil(nextMonth)[1]) - 1)));
        head.add(fwd).size(96);
        cal.add(head).growX().colspan(7).padBottom(14).row();
        for (String w : new String[]{"M", "T", "W", "T", "F", "S", "S"}) {
            cal.add(ui.label(w, Ui.Type.SMALL, t.dim)).uniformX().growX().padBottom(10).center();
        }
        cal.row();
        int lead = DailyPuzzle.weekday(first);
        for (int i = 0; i < lead; i++) cal.add();
        for (int i = 0; i < Dates.daysInMonth(d[0], d[1]); i++) {
            int day = first + i;
            boolean done = game.profile.isDailyDone(day);
            boolean future = day > today;
            boolean sel = day == selected;
            Table c = new Table();
            if (sel) c.setBackground(ui.accentCard());
            else if (day == today) c.setBackground(ui.card());
            Color ink = sel ? t.onAccent : future ? Ui.alpha(t.dim, .4f) : t.ink;
            if (done) c.add(ui.icon("gem", 52, sel ? t.onAccent : t.accent)).size(52);
            else c.add(ui.label(String.valueOf(i + 1), Ui.Type.BODY, ink));
            if (!future) ui.tappable(c, () -> select(day));
            cal.add(c).uniformX().growX().height(104).pad(3);
            if ((lead + i) % 7 == 6) cal.row();
        }
        b.add(cal).width(ui.column()).padTop(28).row();

        String when = selected == today ? "today’s puzzle" : MONTHS[d[1] - 1] + " " + d[2];
        boolean done = game.profile.isDailyDone(selected);
        b.add(ui.button((done ? "Replay " : "Play ") + when, "play", true,
                () -> game.go(new PlayScene(game, GameSession.daily(selected))))).width(ui.column()).height(152).padTop(34).row();
        var note = ui.wrapped("Free every gem by clearing its row or column. The same puzzle for everyone, and every one has been solved before you see it.",
                Ui.Type.SMALL, t.dim);
        note.setAlignment(com.badlogic.gdx.utils.Align.center);
        b.add(note).width(ui.column() - 60).padTop(28);
    }

    private Table arrow(boolean left, boolean on) {
        Table a = new Table();
        var i = ui.icon("back", 56, on ? ui.theme.ink : Ui.alpha(ui.theme.dim, .3f));
        i.setOrigin(28, 28);
        if (!left) i.setRotation(180);
        a.add(i).size(56);
        return a;
    }

    private void select(int day) {
        selected = day;
        rebuild();
    }

    private Table stat(String icon, String value, String name) {
        Table s = new Table();
        s.add(ui.icon(icon, 54, ui.theme.accent)).size(54).row();
        s.add(ui.label(value, Ui.Type.TITLE)).row();
        s.add(ui.label(name, Ui.Type.SMALL, ui.theme.dim));
        return s;
    }

    @Override public boolean animating() { return false; }
}
