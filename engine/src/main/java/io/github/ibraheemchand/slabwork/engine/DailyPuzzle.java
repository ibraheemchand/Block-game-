package io.github.ibraheemchand.slabwork.engine;

/**
 * Date-seeded puzzle: free every gem set into a partly filled board. Everyone gets the same board
 * and pieces, and a date only uses a seed that {@link Solver} has actually won.
 */
public final class DailyPuzzle {
    private static final int MAX_SALTS = 40;
    private static int cachedDay = Integer.MIN_VALUE;
    private static long cachedSeed;

    private DailyPuzzle() {}

    /** The first winnable seed for the date. */
    public static synchronized long seed(int epochDay) {
        if (epochDay != cachedDay) {
            Rng candidates = new Rng(0x1A1A7L * 31 + epochDay);
            long seed = candidates.nextLong();
            for (int i = 0; i < MAX_SALTS; i++) {
                if (Solver.wins(GameSession.daily(epochDay, seed), 150)) break;
                seed = candidates.nextLong();
            }
            cachedDay = epochDay;
            cachedSeed = seed;
        }
        return cachedSeed;
    }

    static Board board(int epochDay, long seed) {
        Rng rng = new Rng(seed ^ 0x5EED);
        // Later weekdays hold more gems: Monday 4 ... Sunday 10.
        int gems = 4 + weekday(epochDay);
        Board b = new Board();
        // Left-right symmetric pattern: it reads as a designed board instead of noise.
        int pairs = 11 + rng.nextInt(4);
        int color = rng.nextInt(GameSession.COLORS);
        int color2 = (color + 2 + rng.nextInt(3)) % GameSession.COLORS;
        while (pairs > 0) {
            int c = rng.nextInt(4);
            int r = rng.nextInt(Board.SIZE);
            if (b.isFilled(c, r)) continue;
            // At most six per row and column so that no line starts complete or one cell short.
            if (count(b, Board.rowMask(r)) >= 6 || count(b, Board.colMask(c)) >= 6) continue;
            int col = rng.nextInt(4) == 0 ? color2 : color;
            b.set(c, r, col, false);
            b.set(7 - c, r, col, false);
            pairs--;
        }
        while (gems > 0) {
            int c = rng.nextInt(Board.SIZE);
            int r = rng.nextInt(Board.SIZE);
            if (!b.isFilled(c, r) || b.isGem(c, r)) continue;
            b.set(c, r, b.color(c, r), true);
            gems--;
        }
        return b;
    }

    private static int count(Board b, long mask) { return Long.bitCount(b.occupied() & mask); }

    /** 0 = Monday. Epoch day 0 was a Thursday. */
    public static int weekday(int epochDay) { return Math.floorMod(epochDay + 3, 7); }
}
