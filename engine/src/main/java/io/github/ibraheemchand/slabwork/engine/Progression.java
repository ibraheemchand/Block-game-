package io.github.ibraheemchand.slabwork.engine;

/** Experience curve. Experience only comes from playing, daily rewards and achievements. */
public final class Progression {
    private Progression() {}

    /** Experience needed to go from the given level to the next. */
    public static int xpForNext(int level) { return 120 + 60 * (level - 1); }

    public static int level(long xp) {
        int level = 1;
        while (xp >= xpForNext(level)) xp -= xpForNext(level++);
        return level;
    }

    /** Experience gathered inside the current level. */
    public static int xpIntoLevel(long xp) {
        int level = 1;
        while (xp >= xpForNext(level)) xp -= xpForNext(level++);
        return (int) xp;
    }

    /** Experience for a finished run. Pieces placed count, so a poor run is still progress. */
    public static int xpForRun(GameSession g) {
        int xp = g.piecesPlaced() / 2 + g.linesCleared() * 2 + g.perfectClears() * 20;
        if (g.status() == GameSession.Status.WON) xp += 60;
        return xp;
    }
}
