package io.github.ibraheemchand.slabwork;

/** What the game needs from the device. Implementations must never throw and never block. */
public interface Platform {
    enum Haptic { PICK, PLACE, CLEAR, BIG, ERROR }

    interface RewardCallback {
        /** Called on the render thread exactly once. earned is false on dismissal or any failure. */
        void finished(boolean earned);
    }

    default void haptic(Haptic kind) {}

    default String version() { return "dev"; }

    // ---- Ads. The defaults describe a device without ads, which must stay fully playable. -----

    default boolean rewardedReady() { return false; }

    default void showRewarded(RewardCallback callback) { callback.finished(false); }

    default boolean interstitialReady() { return false; }

    /** Always calls done, on the render thread, whether or not an ad was shown. */
    default void showInterstitial(Runnable done) { done.run(); }

    /** True where the law requires a permanent way to change ad consent. */
    default boolean privacyOptionsRequired() { return false; }

    default void showPrivacyOptions() {}
}
