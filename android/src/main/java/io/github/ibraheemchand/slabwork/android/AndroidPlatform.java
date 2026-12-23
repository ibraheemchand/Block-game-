package io.github.ibraheemchand.slabwork.android;

import android.app.Activity;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.HapticFeedbackConstants;
import android.view.View;
import com.badlogic.gdx.backends.android.AndroidApplication;
import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.RequestConfiguration;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback;
import com.google.android.ump.ConsentInformation;
import com.google.android.ump.ConsentRequestParameters;
import com.google.android.ump.UserMessagingPlatform;
import io.github.ibraheemchand.slabwork.SlabworkGame;
import io.github.ibraheemchand.slabwork.Platform;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Haptics and AdMob. Every failure (no network, no consent, no fill, SDK error) ends in the same
 * place: no ad is ready, and the game carries on without one.
 */
final class AndroidPlatform implements Platform {
    private static final String TAG = "SlabworkAds";
    /** AdMob ads expire after an hour. */
    private static final long MAX_AGE_MS = 55 * 60_000L;
    private static final long FIRST_RETRY_MS = 30_000;
    private static final long LAST_RETRY_MS = 15 * 60_000;

    private final AndroidApplication app;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final AtomicBoolean adsStarted = new AtomicBoolean();
    private SlabworkGame game;
    private ConsentInformation consent;

    // Written on the main thread, read on the render thread.
    private volatile InterstitialAd interstitial;
    private volatile RewardedAd rewarded;
    private volatile long interstitialAt;
    private volatile long rewardedAt;
    private volatile boolean optionsRequired;
    private long interstitialRetry = FIRST_RETRY_MS;
    private long rewardedRetry = FIRST_RETRY_MS;

    AndroidPlatform(AndroidApplication app) { this.app = app; }

    void attach(SlabworkGame game) { this.game = game; }

    @Override public String version() { return BuildConfig.VERSION_NAME; }

    // ---- Haptics: the system's own effects, which need no permission --------------------------

    @Override public void haptic(Haptic kind) {
        if (game.profile == null || !game.profile.haptics) return;
        int effect = switch (kind) {
            case PICK -> HapticFeedbackConstants.CLOCK_TICK;
            case PLACE -> HapticFeedbackConstants.VIRTUAL_KEY;
            case CLEAR -> HapticFeedbackConstants.KEYBOARD_TAP;
            case BIG -> Build.VERSION.SDK_INT >= 30 ? HapticFeedbackConstants.CONFIRM : HapticFeedbackConstants.LONG_PRESS;
            case ERROR -> Build.VERSION.SDK_INT >= 30 ? HapticFeedbackConstants.REJECT : HapticFeedbackConstants.CLOCK_TICK;
        };
        main.post(() -> {
            View v = app.getWindow().getDecorView();
            v.performHapticFeedback(effect);
        });
    }

    // ---- Consent, then start-up ---------------------------------------------------------------

    void start() {
        try {
            consent = UserMessagingPlatform.getConsentInformation(app);
            consent.requestConsentInfoUpdate(app, new ConsentRequestParameters.Builder().build(),
                    () -> UserMessagingPlatform.loadAndShowConsentFormIfRequired(app, error -> {
                        if (error != null) Log.w(TAG, "consent form: " + error.getMessage());
                        consentChanged();
                    }),
                    error -> {
                        Log.w(TAG, "consent update: " + error.getMessage());
                        consentChanged();
                    });
            // An answer from an earlier session is enough to begin.
            consentChanged();
        } catch (RuntimeException e) {
            Log.w(TAG, "ads unavailable", e);
        }
    }

    private void consentChanged() {
        optionsRequired = consent.getPrivacyOptionsRequirementStatus()
                == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED;
        if (!consent.canRequestAds() || !adsStarted.compareAndSet(false, true)) return;
        MobileAds.setRequestConfiguration(new RequestConfiguration.Builder()
                .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_PG).build());
        new Thread(() -> MobileAds.initialize(app, status -> main.post(() -> {
            loadInterstitial();
            loadRewarded();
        })), "ads-init").start();
    }

    @Override public boolean privacyOptionsRequired() { return optionsRequired; }

    @Override public void showPrivacyOptions() {
        main.post(() -> UserMessagingPlatform.showPrivacyOptionsForm(app, error -> {
            if (error != null) Log.w(TAG, "privacy options: " + error.getMessage());
            consentChanged();
        }));
    }

    private boolean gone() {
        Activity a = app;
        return a.isFinishing() || a.isDestroyed();
    }

    private static boolean fresh(long loadedAt) { return SystemClock.elapsedRealtime() - loadedAt < MAX_AGE_MS; }

    // ---- Interstitial -------------------------------------------------------------------------

    private void loadInterstitial() {
        if (gone() || !consent.canRequestAds()) return;
        InterstitialAd.load(app, BuildConfig.AD_INTERSTITIAL, new AdRequest.Builder().build(), new InterstitialAdLoadCallback() {
            @Override public void onAdLoaded(InterstitialAd ad) {
                interstitial = ad;
                interstitialAt = SystemClock.elapsedRealtime();
                interstitialRetry = FIRST_RETRY_MS;
            }

            @Override public void onAdFailedToLoad(LoadAdError e) {
                interstitial = null;
                main.postDelayed(AndroidPlatform.this::loadInterstitial, interstitialRetry);
                interstitialRetry = Math.min(LAST_RETRY_MS, interstitialRetry * 2);
            }
        });
    }

    @Override public boolean interstitialReady() {
        if (interstitial == null) return false;
        if (fresh(interstitialAt)) return true;
        interstitial = null;
        main.post(this::loadInterstitial);
        return false;
    }

    @Override public void showInterstitial(Runnable done) {
        AtomicBoolean once = new AtomicBoolean();
        Runnable finish = () -> {
            if (!once.compareAndSet(false, true)) return;
            app.postRunnable(done);
            main.post(this::loadInterstitial);
        };
        main.post(() -> {
            InterstitialAd ad = interstitial;
            interstitial = null;
            if (ad == null || gone()) {
                finish.run();
                return;
            }
            ad.setFullScreenContentCallback(new FullScreenContentCallback() {
                @Override public void onAdDismissedFullScreenContent() { finish.run(); }

                @Override public void onAdFailedToShowFullScreenContent(AdError e) { finish.run(); }
            });
            ad.show(app);
        });
    }

    // ---- Rewarded -----------------------------------------------------------------------------

    private void loadRewarded() {
        if (gone() || !consent.canRequestAds()) return;
        RewardedAd.load(app, BuildConfig.AD_REWARDED, new AdRequest.Builder().build(), new RewardedAdLoadCallback() {
            @Override public void onAdLoaded(RewardedAd ad) {
                rewarded = ad;
                rewardedAt = SystemClock.elapsedRealtime();
                rewardedRetry = FIRST_RETRY_MS;
            }

            @Override public void onAdFailedToLoad(LoadAdError e) {
                rewarded = null;
                main.postDelayed(AndroidPlatform.this::loadRewarded, rewardedRetry);
                rewardedRetry = Math.min(LAST_RETRY_MS, rewardedRetry * 2);
            }
        });
    }

    @Override public boolean rewardedReady() {
        if (rewarded == null) return false;
        if (fresh(rewardedAt)) return true;
        rewarded = null;
        main.post(this::loadRewarded);
        return false;
    }

    @Override public void showRewarded(RewardCallback callback) {
        AtomicBoolean earned = new AtomicBoolean();
        AtomicBoolean once = new AtomicBoolean();
        Runnable finish = () -> {
            if (!once.compareAndSet(false, true)) return;
            app.postRunnable(() -> callback.finished(earned.get()));
            main.post(this::loadRewarded);
        };
        main.post(() -> {
            RewardedAd ad = rewarded;
            rewarded = null;
            if (ad == null || gone()) {
                finish.run();
                return;
            }
            ad.setFullScreenContentCallback(new FullScreenContentCallback() {
                @Override public void onAdDismissedFullScreenContent() { finish.run(); }

                @Override public void onAdFailedToShowFullScreenContent(AdError e) { finish.run(); }
            });
            ad.show(app, item -> earned.set(true));
        });
    }
}
