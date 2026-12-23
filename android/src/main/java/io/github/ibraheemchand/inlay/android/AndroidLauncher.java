package io.github.ibraheemchand.inlay.android;

import android.os.Bundle;
import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import io.github.ibraheemchand.inlay.InlayGame;

public final class AndroidLauncher extends AndroidApplication {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        AndroidApplicationConfiguration c = new AndroidApplicationConfiguration();
        c.r = c.g = c.b = 8;
        c.a = 0;
        c.depth = 24;
        c.numSamples = 2;
        c.useImmersiveMode = true;
        c.useAccelerometer = false;
        c.useCompass = false;
        c.useGyroscope = false;
        AndroidPlatform platform = new AndroidPlatform(this);
        InlayGame game = new InlayGame(platform);
        platform.attach(game);
        initialize(game, c);
        platform.start();
    }
}
