package io.github.ibraheemchand.slabwork.ui;

import com.badlogic.gdx.scenes.scene2d.ui.Table;
import io.github.ibraheemchand.slabwork.SlabworkGame;

/** Plain-language summary of PRIVACY_POLICY.md. Keep the two in step. */
public final class PrivacyScene extends Scene {
    private static final String[][] TEXT = {
        {"What stays on your phone", "Scores, progress, settings and unfinished games are stored only on this device. There is no account and we run no server. If Android backup is on, Google keeps a copy with your other app backups."},
        {"Ads", "Slabwork shows ads through Google AdMob. To do that, Google may process your device’s advertising ID, IP address, approximate location derived from it, and ad interactions."},
        {"Your choice", "Where the law requires it, you are asked before personalised ads are used, and you can change the answer in Settings. You can also delete your advertising ID in Android’s settings."},
        {"Playing offline", "Everything in the game works without a connection. Ads are never needed to play."},
        {"Deleting your data", "Clearing the app’s storage or uninstalling it removes everything Slabwork has saved."},
    };

    public PrivacyScene(SlabworkGame game) { super(game); }

    @Override protected void build() {
        Table b = page("Privacy");
        for (String[] s : TEXT) {
            Table t = new Table();
            t.setBackground(ui.panel());
            t.pad(38, 46, 46, 46);
            t.add(ui.label(s[0], Ui.Type.STRONG)).left().row();
            t.add(ui.wrapped(s[1], Ui.Type.BODY, ui.theme.dim)).growX().padTop(10);
            b.add(t).width(ui.column()).padBottom(24).row();
        }
    }

    @Override public void back() { game.go(new SettingsScene(game)); }

    @Override public boolean animating() { return false; }
}
