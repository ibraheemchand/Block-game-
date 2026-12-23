package io.github.ibraheemchand.slabwork.engine;

/** All score arithmetic in one place. */
public final class Scoring {
    /** A streak survives this many placements in a row without a clear. */
    public static final int STREAK_GRACE = 2;
    public static final int MAX_STREAK_BONUS = 9;
    public static final int PERFECT_CLEAR = 300;

    private Scoring() {}

    public static int placement(Shape s) { return s.size; }

    /** 1 line = 10, 2 = 30, 3 = 60, 4 = 100: simultaneous lines are worth more than separate ones. */
    public static int lines(int count) { return 5 * count * (count + 1); }

    /** Streak 1 is x1, then +0.5 for each further clearing move, up to x5.5. */
    public static int clear(int lines, int streak) {
        int bonus = Math.min(Math.max(streak - 1, 0), MAX_STREAK_BONUS);
        return lines(lines) * (2 + bonus) / 2;
    }
}
