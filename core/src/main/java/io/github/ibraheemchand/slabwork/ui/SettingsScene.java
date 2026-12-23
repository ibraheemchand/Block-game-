package io.github.ibraheemchand.slabwork.ui;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import io.github.ibraheemchand.slabwork.SlabworkGame;
import io.github.ibraheemchand.slabwork.engine.Profile;
import io.github.ibraheemchand.slabwork.play.TutorialScene;
import java.util.function.Consumer;

public final class SettingsScene extends Scene {
    public SettingsScene(SlabworkGame game) { super(game); }

    @Override protected void build() {
        Profile p = game.profile;
        Table b = page("Settings");
        Table t = section(b);
        toggle(t, "sound", "Sound effects", null, p.sound, on -> p.sound = on);
        toggle(t, "music", "Music", null, p.music, on -> p.music = on);
        toggle(t, "haptic", "Vibration", null, p.haptics, on -> p.haptics = on);
        t = section(b);
        toggle(t, "eye", "Reduce motion", "No screen shake or tilting", p.reduceMotion, on -> p.reduceMotion = on);
        String q = switch (p.quality) { case AUTO -> "Auto"; case HIGH -> "High"; case LOW -> "Battery saver"; };
        link(t, "gauge", "Graphics", q, () -> {
            p.quality = Profile.Quality.values()[(p.quality.ordinal() + 1) % 3];
            game.saveProfile();
            rebuild();
        });
        t = section(b);
        link(t, "help", "How to play", null, () -> game.go(new TutorialScene(game)));
        link(t, "shield", "Privacy", null, () -> game.go(new PrivacyScene(game)));
        if (game.platform.privacyOptionsRequired()) {
            link(t, "ad", "Ad consent choices", null, game.platform::showPrivacyOptions);
        }
        b.add(ui.label("Slabwork " + game.platform.version(), Ui.Type.SMALL, ui.theme.dim)).padTop(20);
    }

    private Table section(Table b) {
        Table t = new Table();
        t.setBackground(ui.panel());
        t.pad(14, 40, 20, 40);
        b.add(t).width(ui.column()).padBottom(28).row();
        return t;
    }

    private Table row(String icon, String title, String detail) {
        Table r = new Table();
        r.add(ui.icon(icon, 58, ui.theme.accent)).size(58).padRight(34);
        Table w = new Table();
        w.add(ui.label(title, Ui.Type.BODY)).left().row();
        if (detail != null) w.add(ui.label(detail, Ui.Type.SMALL, ui.theme.dim)).left();
        r.add(w).left().expandX();
        return r;
    }

    private void toggle(Table t, String icon, String title, String detail, boolean on, Consumer<Boolean> set) {
        Table r = row(icon, title, detail);
        Actor sw = ui.toggle(on, v -> {
            set.accept(v);
            game.saveProfile();
        });
        r.add(sw).size(132, 76);
        // The whole row is the target, not just the switch.
        ui.tappable(r, (Runnable) sw.getUserObject());
        t.add(r).growX().height(138).row();
    }

    private void link(Table t, String icon, String title, String value, Runnable go) {
        Table r = row(icon, title, null);
        if (value != null) r.add(ui.label(value, Ui.Type.BODY, ui.theme.dim)).padRight(18);
        var a = ui.icon("back", 44, ui.theme.dim);
        a.setOrigin(22, 22);
        a.setRotation(180);
        r.add(a).size(44);
        ui.tappable(r, go);
        t.add(r).growX().height(138).row();
    }

    @Override public boolean animating() { return false; }
}
