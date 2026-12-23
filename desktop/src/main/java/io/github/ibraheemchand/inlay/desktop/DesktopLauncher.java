package io.github.ibraheemchand.inlay.desktop;

import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import io.github.ibraheemchand.inlay.InlayGame;
import io.github.ibraheemchand.inlay.Platform;

/** Runs the game in a phone-shaped window for development. */
public final class DesktopLauncher {
    private DesktopLauncher() {}

    public static void main(String[] args) { start(new InlayGame(new Platform() {}), 486, 1008, "build/prefs"); }

    static void start(ApplicationListener app, int w, int h, String prefs) {
        Lwjgl3ApplicationConfiguration c = new Lwjgl3ApplicationConfiguration();
        c.setTitle("Inlay");
        c.setWindowedMode(w, h);
        c.setDecorated(args(app));
        c.setBackBufferConfig(8, 8, 8, 8, 24, 0, 4);
        c.setPreferencesConfig(prefs, Files.FileType.Local);
        c.disableAudio(System.getenv("NO_AUDIO") != null);
        new Lwjgl3Application(app, c);
    }

    private static boolean args(ApplicationListener app) { return app instanceof InlayGame; }
}
