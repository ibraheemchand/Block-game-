package io.github.ibraheemchand.slabwork.engine;

/**
 * Seven-step reward cycle. Missing a day never resets it: the next claim simply continues.
 */
public record DailyReward(int mallets, int xp) {
    private static final DailyReward[] CYCLE = {
        new DailyReward(0, 30), new DailyReward(1, 0), new DailyReward(0, 50), new DailyReward(1, 20),
        new DailyReward(0, 80), new DailyReward(1, 40), new DailyReward(3, 120),
    };
    public static final int DAYS = CYCLE.length;

    public static DailyReward of(int step) { return CYCLE[Math.floorMod(step, DAYS)]; }
}
