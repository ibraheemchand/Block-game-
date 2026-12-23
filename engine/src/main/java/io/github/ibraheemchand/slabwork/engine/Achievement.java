package io.github.ibraheemchand.slabwork.engine;

import java.util.function.ToLongFunction;

public enum Achievement {
    FIRST_LINE("First Fit", "Clear your first line", 1, 20, p -> p.totalLines),
    LINES_100("Joiner", "Clear 100 lines", 100, 60, p -> p.totalLines),
    LINES_1000("Cabinetmaker", "Clear 1,000 lines", 1000, 250, p -> p.totalLines),
    LINES_5000("Master of the Bench", "Clear 5,000 lines", 5000, 800, p -> p.totalLines),
    TRIPLE("Triple Joint", "Clear 3 lines in one move", 3, 50, p -> p.biggestClear),
    QUAD("Four Square", "Clear 4 lines in one move", 4, 100, p -> p.biggestClear),
    STREAK_5("In the Groove", "Reach a 5x streak", 5, 50, p -> p.bestStreak),
    STREAK_10("Unbroken Grain", "Reach a 10x streak", 10, 120, p -> p.bestStreak),
    STREAK_20("Seamless", "Reach a 20x streak", 20, 300, p -> p.bestStreak),
    PERFECT("Clean Slate", "Empty the whole board", 1, 100, p -> p.perfectClears),
    SCORE_1000("Apprentice", "Score 1,000 in Classic", 1000, 50, p -> p.best(GameMode.CLASSIC)),
    SCORE_5000("Journeyman", "Score 5,000 in Classic", 5000, 150, p -> p.best(GameMode.CLASSIC)),
    SCORE_20000("Grandmaster", "Score 20,000 in Classic", 20000, 500, p -> p.best(GameMode.CLASSIC)),
    TIMED_1000("Against the Clock", "Score 1,000 in Timed", 1000, 100, p -> p.best(GameMode.TIMED)),
    DAILY_1("Gem Setter", "Finish a daily puzzle", 1, 40, p -> p.dailyWins()),
    DAILY_STREAK_7("Seven Settings", "Finish 7 daily puzzles in a row", 7, 200, p -> p.bestDailyStreak),
    DAILY_30("Collector", "Finish 30 daily puzzles", 30, 400, p -> p.dailyWins()),
    PIECES_5000("Steady Hands", "Place 5,000 pieces", 5000, 300, p -> p.totalPieces);

    public final String title;
    public final String detail;
    public final long goal;
    public final int xp;
    private final ToLongFunction<Profile> value;

    Achievement(String title, String detail, long goal, int xp, ToLongFunction<Profile> value) {
        this.title = title;
        this.detail = detail;
        this.goal = goal;
        this.xp = xp;
        this.value = value;
    }

    public long progress(Profile p) { return Math.min(goal, value.applyAsLong(p)); }
}
