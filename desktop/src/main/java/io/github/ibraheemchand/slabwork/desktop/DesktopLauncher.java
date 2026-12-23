package io.github.ibraheemchand.slabwork.desktop;

import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import io.github.ibraheemchand.slabwork.SlabworkGame;
import io.github.ibraheemchand.slabwork.Platform;

/** Runs the game in a phone-shaped window for development. */
public final class DesktopLauncher {
    private DesktopLauncher() {}

    public static void main(String[] args) { start(new SlabworkGame(new Platform() {}), 486, 1008, "build/prefs"); }

    static void start(ApplicationListener app, int w, int h, String prefs) {
        Lwjgl3ApplicationConfiguration c = new Lwjgl3ApplicationConfiguration();
        c.setTitle("Slabwork");
        c.setWindowedMode(w, h);
        c.setDecorated(app instanceof SlabworkGame);
        c.setBackBufferConfig(8, 8, 8, 8, 24, 0, app instanceof SlabworkGame ? 4 : Robot.samples);
        c.setPreferencesConfig(prefs, Files.FileType.Local);
        c.disableAudio(System.getenv("NO_AUDIO") != null);
        new Lwjgl3Application(app, c);
    }
}
