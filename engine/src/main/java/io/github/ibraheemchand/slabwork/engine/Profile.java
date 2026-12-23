package io.github.ibraheemchand.slabwork.engine;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** Everything that outlives a run. Stored on the device only. */
public final class Profile {
    public static final int MAX_MALLETS = 9;
    public static final int LINES_PER_MALLET = 40;
    public enum Quality { AUTO, HIGH, LOW }

    public long xp;
    final long[] best = new long[GameMode.values().length];
    final int[] games = new int[GameMode.values().length];
    public long totalScore;
    public long totalLines;
    public long totalPieces;
    public long perfectClears;
    public int biggestClear;
    public int bestStreak;
    public double playSeconds;
    public int mallets = 2;
    int malletLines;
    final Set<Integer> dailyDone = new TreeSet<>();
    public int bestDailyStreak;
    public int rewardStep;
    public int lastRewardDay = Integer.MIN_VALUE;
    final EnumSet<Achievement> unlocked = EnumSet.noneOf(Achievement.class);

    public ThemeId theme = ThemeId.WOOD;
    public boolean tutorialDone;
    public boolean sound = true;
    public boolean music = true;
    public boolean haptics = true;
    public boolean reduceMotion;
    public Quality quality = Quality.AUTO;

    /** What a finished run changed, for the results screen. */
    public record RunSummary(int xp, int levelBefore, int levelAfter, boolean newBest, long previousBest,
                             List<Achievement> achievements, List<ThemeId> themes, int mallets) {}

    public int level() { return Progression.level(xp); }
    public long best(GameMode m) { return best[m.ordinal()]; }
    public int games(GameMode m) { return games[m.ordinal()]; }
    public int totalGames() { int n = 0; for (int g : games) n += g; return n; }
    public boolean has(Achievement a) { return unlocked.contains(a); }
    public int achievementCount() { return unlocked.size(); }
    public boolean isUnlocked(ThemeId t) { return level() >= t.unlockLevel; }

    public RunSummary finishRun(GameSession g) {
        int m = g.mode().ordinal();
        int before = level();
        long previous = best[m];
        int malletsBefore = mallets;
        boolean newBest = g.score() > previous;
        best[m] = Math.max(previous, g.score());
        games[m]++;
        totalScore += g.score();
        totalLines += g.linesCleared();
        totalPieces += g.piecesPlaced();
        perfectClears += g.perfectClears();
        biggestClear = Math.max(biggestClear, g.biggestClear());
        bestStreak = Math.max(bestStreak, g.bestStreak());
        if (g.status() == GameSession.Status.WON) completeDaily(g.day());
        malletLines += g.linesCleared();
        addMallets(malletLines / LINES_PER_MALLET);
        malletLines %= LINES_PER_MALLET;
        int gained = Progression.xpForRun(g);
        xp += gained;
        List<Achievement> got = collectAchievements();
        for (Achievement a : got) gained += a.xp;
        int after = level();
        addMallets(after - before);
        return new RunSummary(gained, before, after, newBest, previous, got, themesBetween(before, after),
                mallets - malletsBefore);
    }

    private List<Achievement> collectAchievements() {
        List<Achievement> got = new ArrayList<>();
        for (Achievement a : Achievement.values()) {
            if (!unlocked.contains(a) && a.progress(this) >= a.goal) {
                unlocked.add(a);
                xp += a.xp;
                got.add(a);
            }
        }
        return got;
    }

    private static List<ThemeId> themesBetween(int before, int after) {
        List<ThemeId> out = new ArrayList<>();
        for (ThemeId t : ThemeId.values()) if (t.unlockLevel > before && t.unlockLevel <= after) out.add(t);
        return out;
    }

    public void addMallets(int n) { mallets = Math.max(mallets, Math.min(MAX_MALLETS, mallets + n)); }

    public boolean useMallet() {
        if (mallets == 0) return false;
        mallets--;
        return true;
    }

    // ---- Daily puzzle -------------------------------------------------------------------------

    public boolean isDailyDone(int day) { return dailyDone.contains(day); }

    public int dailyWins() { return dailyDone.size(); }

    void completeDaily(int day) {
        dailyDone.add(day);
        int run = 1;
        while (dailyDone.contains(day - run)) run++;
        for (int next = day + 1; dailyDone.contains(next); next++) run++;
        bestDailyStreak = Math.max(bestDailyStreak, run);
    }

    /** Consecutive days up to today. Today still open does not break the streak. */
    public int dailyStreak(int today) {
        int day = dailyDone.contains(today) ? today : today - 1;
        int n = 0;
        while (dailyDone.contains(day - n)) n++;
        return n;
    }

    // ---- Daily reward -------------------------------------------------------------------------

    /** Turning the device clock back never opens a second reward. */
    public boolean rewardAvailable(int today) { return today > lastRewardDay; }

    public DailyReward claimReward(int today) {
        if (!rewardAvailable(today)) throw new IllegalStateException("already claimed");
        DailyReward r = DailyReward.of(rewardStep);
        int before = level();
        rewardStep = (rewardStep + 1) % DailyReward.DAYS;
        lastRewardDay = today;
        addMallets(r.mallets());
        xp += r.xp();
        addMallets(level() - before);
        return r;
    }
}
