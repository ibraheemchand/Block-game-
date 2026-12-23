package io.github.ibraheemchand.slabwork.engine;

/** Decides when an interstitial may appear between games. Never consulted during a run. */
public final class AdPolicy {
    /** New players finish this many games before the first interstitial. */
    public static final int GRACE_GAMES = 3;
    public static final int GAMES_BETWEEN = 2;
    public static final long MIN_GAP_MS = 4 * 60_000L;
    /** A run shorter than this never leads to an ad. */
    public static final double MIN_RUN_SECONDS = 60;

    private int gamesSinceAd;
    private long lastAdAt;

    public AdPolicy(long startedAt) { lastAdAt = startedAt; }

    public void gameFinished() { gamesSinceAd++; }

    /** Any full-screen ad, rewarded ones included, restarts the cool-down. */
    public void adShown(long now) {
        gamesSinceAd = 0;
        lastAdAt = now;
    }

    public boolean mayShowInterstitial(int lifetimeGames, double runSeconds, boolean celebration, long now) {
        return lifetimeGames > GRACE_GAMES
                && gamesSinceAd >= GAMES_BETWEEN
                && runSeconds >= MIN_RUN_SECONDS
                && !celebration
                && now - lastAdAt >= MIN_GAP_MS;
    }
}
