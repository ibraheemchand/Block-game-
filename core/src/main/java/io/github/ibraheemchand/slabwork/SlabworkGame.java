package io.github.ibraheemchand.slabwork;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.utils.TimeUtils;
import io.github.ibraheemchand.slabwork.engine.AdPolicy;
import io.github.ibraheemchand.slabwork.engine.Dates;
import io.github.ibraheemchand.slabwork.engine.GameSession;
import io.github.ibraheemchand.slabwork.engine.Profile;
import io.github.ibraheemchand.slabwork.engine.SaveCodec;
import io.github.ibraheemchand.slabwork.engine.ThemeId;
import io.github.ibraheemchand.slabwork.gfx.Theme;
import io.github.ibraheemchand.slabwork.gfx.World;
import io.github.ibraheemchand.slabwork.ui.MenuScene;
import io.github.ibraheemchand.slabwork.ui.Scene;
import io.github.ibraheemchand.slabwork.ui.Ui;
import java.util.TimeZone;

/** Application root: owns the services, the current scene and the save data. */
public final class SlabworkGame extends ApplicationAdapter {
    private static final float LOW_SCALE = .62f;

    public final Platform platform;
    public Profile profile;
    /** The unfinished classic or timed run, or null. */
    public GameSession saved;
    public World world;
    public Ui ui;
    public Sfx sfx;
    public AdPolicy ads;
    private Preferences prefs;
    private Scene scene;
    private Scene next;
    private float cover;
    private FrameBuffer lowBuffer;
    private boolean slow;
    private float slowTime;
    private float stillTime;
    /** Fixed step for scripted captures, 0 for real time. */
    public float fixedStep;
    /** Scripted runs may skip the picture on frames that nobody looks at. */
    public boolean skipDrawing;
    /** Overrides today's date in scripted captures. */
    public int fixedDay = Integer.MIN_VALUE;

    public SlabworkGame(Platform platform) { this.platform = platform; }

    @Override public void create() {
        prefs = Gdx.app.getPreferences("slabwork");
        profile = SaveCodec.decodeProfile(prefs.getString("profile", null));
        // The previous save is kept as a spare in case the newest one was damaged.
        if (profile == null) profile = SaveCodec.decodeProfile(prefs.getString("profile.bak", null));
        if (profile == null) profile = new Profile();
        if (!profile.isUnlocked(profile.theme)) profile.theme = ThemeId.WOOD;
        saved = SaveCodec.decodeSession(prefs.getString("session", null));
        ads = new AdPolicy(TimeUtils.millis());
        Theme theme = Theme.of(profile.theme);
        world = new World(theme);
        sfx = new Sfx(profile);
        sfx.setMaterial(profile.theme);
        ui = new Ui(theme, sfx);
        Gdx.input.setCatchKey(Input.Keys.BACK, true);
        Gdx.input.setInputProcessor(new InputMultiplexer(new InputAdapter() {
            @Override public boolean keyDown(int key) {
                if (key != Input.Keys.BACK && key != Input.Keys.ESCAPE) return false;
                if (next == null && scene != null) scene.onBack();
                return true;
            }

            @Override public boolean touchDown(int x, int y, int pointer, int button) {
                // One finger at a time, and nothing while a transition runs.
                return pointer > 0 || next != null;
            }
        }, ui.stage));
        show(new MenuScene(this, true));
    }

    /** Local calendar day. */
    public int today() {
        if (fixedDay != Integer.MIN_VALUE) return fixedDay;
        long now = TimeUtils.millis();
        return Dates.epochDay(now, TimeZone.getDefault().getOffset(now));
    }

    // ---- Navigation ---------------------------------------------------------------------------

    /** Cross-fades to another scene. */
    public void go(Scene s) {
        if (next != null) return;
        next = s;
        Gdx.graphics.setContinuousRendering(true);
    }

    private void show(Scene s) {
        if (scene != null) scene.root.remove();
        scene = s;
        ui.stage.setKeyboardFocus(null);
        s.rebuild();
        ui.stage.addActor(s.root);
    }

    public Scene scene() { return scene; }

    public void setTheme(ThemeId id) {
        profile.theme = id;
        Theme t = Theme.of(id);
        world.setTheme(t);
        ui.theme = t;
        sfx.setMaterial(id);
        saveProfile();
        if (scene != null) scene.rebuild();
    }

    // ---- Saving -------------------------------------------------------------------------------

    public void saveProfile() {
        String old = prefs.getString("profile", null);
        if (old != null && SaveCodec.decodeProfile(old) != null) prefs.putString("profile.bak", old);
        prefs.putString("profile", SaveCodec.encode(profile));
        prefs.flush();
    }

    public void saveSession(GameSession g) {
        saved = g;
        if (g == null) prefs.remove("session"); else prefs.putString("session", SaveCodec.encode(g));
        prefs.flush();
    }

    // ---- Loop ---------------------------------------------------------------------------------

    /** True when effects should be thinned out. */
    public boolean lowQuality() {
        return profile.quality == Profile.Quality.LOW || profile.quality == Profile.Quality.AUTO && slow;
    }

    private void measure(float dt) {
        // Two seconds below 45 frames per second, not counting hitches, means the device needs help.
        if (slow || dt > .2f || !Gdx.graphics.isContinuousRendering()) return;
        slowTime = Math.max(0, slowTime + (dt > 1 / 45f ? dt : -dt * .5f));
        if (slowTime > 2) slow = true;
    }

    @Override public void render() {
        float raw = Gdx.graphics.getDeltaTime();
        float dt = fixedStep > 0 ? fixedStep : Math.min(raw, 1 / 20f);
        if (fixedStep == 0) measure(raw);
        if (next != null) {
            cover += dt * 6.5f;
            if (cover >= 1) {
                cover = 1;
                Scene s = next;
                next = null;
                show(s);
            }
        } else {
            cover = Math.max(0, cover - dt * 5);
        }
        scene.update(dt);
        ui.stage.act(dt);
        if (skipDrawing) return;
        boolean low = lowQuality();
        if (low) beginLow();
        world.beginFrame();
        scene.draw3d(world);
        world.endFrame();
        if (low) endLow();
        ui.stage.getViewport().apply();
        ui.stage.draw();
        drawCover();
        sfx.updateMusic();
        rest(dt);
    }

    /** Stops drawing when nothing moves. Touches and requestRendering wake the loop. */
    private void rest(float dt) {
        boolean moving = next != null || cover > 0 || scene.animating() || Gdx.input.isTouched();
        stillTime = moving ? 0 : stillTime + dt;
        boolean run = stillTime < 1.2f || fixedStep > 0;
        if (Gdx.graphics.isContinuousRendering() != run) Gdx.graphics.setContinuousRendering(run);
    }

    private void beginLow() {
        int w = Math.max(1, Math.round(Gdx.graphics.getBackBufferWidth() * LOW_SCALE));
        int h = Math.max(1, Math.round(Gdx.graphics.getBackBufferHeight() * LOW_SCALE));
        if (lowBuffer == null || lowBuffer.getWidth() != w || lowBuffer.getHeight() != h) {
            if (lowBuffer != null) lowBuffer.dispose();
            lowBuffer = new FrameBuffer(Pixmap.Format.RGB888, w, h, true);
            lowBuffer.getColorBufferTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        }
        lowBuffer.begin();
    }

    private void endLow() {
        lowBuffer.end();
        ui.stage.getViewport().apply();
        var b = ui.stage.getBatch();
        b.setProjectionMatrix(ui.stage.getCamera().combined);
        b.disableBlending();
        b.begin();
        b.setColor(1, 1, 1, 1);
        b.draw(lowBuffer.getColorBufferTexture(), 0, 0, ui.width(), ui.height(), 0, 0, 1, 1);
        b.end();
        b.enableBlending();
    }

    private void drawCover() {
        if (cover <= 0) return;
        var b = ui.stage.getBatch();
        b.setProjectionMatrix(ui.stage.getCamera().combined);
        b.begin();
        b.setColor(ui.theme.cover().r, ui.theme.cover().g, ui.theme.cover().b, Math.min(1, cover));
        ui.fill(b, 0, 0, ui.width(), ui.height());
        b.setColor(1, 1, 1, 1);
        b.end();
    }

    @Override public void resize(int w, int h) {
        if (ui == null || w <= 0 || h <= 0) return;
        ui.resize(w, h);
        if (scene != null) scene.rebuild();
    }

    @Override public void pause() {
        if (scene != null) scene.suspend();
        if (sfx != null) sfx.suspend();
        if (profile != null) saveProfile();
    }

    @Override public void resume() { Gdx.graphics.setContinuousRendering(true); }

    @Override public void dispose() {
        world.dispose();
        ui.dispose();
        sfx.dispose();
        if (lowBuffer != null) lowBuffer.dispose();
    }
}
