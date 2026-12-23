package io.github.ibraheemchand.slabwork.ui;

import com.badlogic.gdx.scenes.scene2d.ui.Table;
import io.github.ibraheemchand.slabwork.SlabworkGame;
import io.github.ibraheemchand.slabwork.engine.GameMode;
import io.github.ibraheemchand.slabwork.engine.Profile;

/** Lifetime numbers. */
public final class StatsScene extends Scene {
    public StatsScene(SlabworkGame game) { super(game); }

    @Override protected void build() {
        Profile p = game.profile;
        Table b = page("Statistics");
        group(b, "Records", new String[][]{
            {"Classic best", Ui.number(p.best(GameMode.CLASSIC))},
            {"Timed best", Ui.number(p.best(GameMode.TIMED))},
            {"Longest streak", "×" + p.bestStreak},
            {"Most lines in one move", String.valueOf(p.biggestClear)},
            {"Clean slates", Ui.number(p.perfectClears)}});
        group(b, "Totals", new String[][]{
            {"Games played", Ui.number(p.totalGames())},
            {"Points scored", Ui.number(p.totalScore)},
            {"Lines cleared", Ui.number(p.totalLines)},
            {"Pieces placed", Ui.number(p.totalPieces)},
            {"Average score", Ui.number(p.totalGames() == 0 ? 0 : p.totalScore / p.totalGames())},
            {"Time played", time(p.playSeconds)}});
        group(b, "Daily puzzle", new String[][]{
            {"Solved", String.valueOf(p.dailyWins())},
            {"Current streak", String.valueOf(p.dailyStreak(game.today()))},
            {"Best streak", String.valueOf(p.bestDailyStreak)}});
    }

    private static String time(double seconds) {
        long m = (long) (seconds / 60);
        return m < 60 ? m + " min" : m / 60 + " h " + m % 60 + " min";
    }

    private void group(Table b, String title, String[][] rows) {
        b.add(ui.label(title, Ui.Type.STRONG, ui.theme.accent)).width(ui.column()).left().padTop(12).padBottom(16).row();
        Table t = new Table();
        t.setBackground(ui.panel());
        t.pad(18, 44, 26, 44);
        for (String[] r : rows) {
            t.add(ui.label(r[0], Ui.Type.BODY, ui.theme.dim)).left().expandX().height(82);
            t.add(ui.label(r[1], Ui.Type.STRONG)).right().row();
        }
        b.add(t).width(ui.column()).padBottom(24).row();
    }

    @Override public boolean animating() { return false; }
}
