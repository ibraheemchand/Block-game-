package io.github.ibraheemchand.slabwork;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.utils.Disposable;
import io.github.ibraheemchand.slabwork.engine.Profile;
import io.github.ibraheemchand.slabwork.engine.ThemeId;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Plays effects and the music loop, honouring the player's switches. */
public final class Sfx implements Disposable {
    /** Major pentatonic steps, so that a growing streak climbs a scale. */
    private static final int[] SCALE = {0, 2, 4, 7, 9, 12};
    private final Profile profile;
    private final Map<String, Sound> sounds = new HashMap<>();
    private Music music;
    private String material = "wood";

    Sfx(Profile profile) {
        this.profile = profile;
        for (String n : new String[]{"pick", "back", "ui", "chime", "perfect", "levelup", "reward", "gameover", "tick", "mallet"}) {
            load(n);
        }
    }

    private void load(String name) {
        sounds.put(name, Gdx.audio.newSound(Gdx.files.internal("audio/" + name + ".ogg")));
    }

    /** Loads the two sounds of a material and drops those of the previous one. */
    void setMaterial(ThemeId id) {
        String next = id.name().toLowerCase(Locale.ROOT);
        if (sounds.containsKey(next + "_place")) return;
        for (String n : new String[]{"_place", "_clear"}) {
            Sound old = sounds.remove(material + n);
            if (old != null) old.dispose();
            load(next + n);
        }
        material = next;
    }

    public void play(String name, float volume, float pitch) {
        if (!profile.sound) return;
        Sound s = sounds.get(name);
        if (s != null) s.play(volume, pitch, 0);
    }

    public void play(String name) { play(name, 1, 1); }

    public void place(int cells) {
        play(material + "_place", .75f, 1.14f - cells * .025f + (float) Math.random() * .05f);
    }

    public void clear(int lines, int streak) {
        play(material + "_clear", Math.min(1, .7f + lines * .1f), .94f + lines * .04f);
        int step = SCALE[Math.min(Math.max(streak, 1), SCALE.length) - 1];
        play("chime", .8f, (float) Math.pow(2, step / 12f));
    }

    public void updateMusic() {
        if (profile.music) {
            if (music == null) {
                music = Gdx.audio.newMusic(Gdx.files.internal("audio/music.ogg"));
                music.setLooping(true);
                music.setVolume(.42f);
            }
            if (!music.isPlaying()) music.play();
        } else if (music != null && music.isPlaying()) {
            music.pause();
        }
    }

    void suspend() { if (music != null) music.pause(); }

    @Override public void dispose() {
        for (Sound s : sounds.values()) s.dispose();
        if (music != null) music.dispose();
    }
}
