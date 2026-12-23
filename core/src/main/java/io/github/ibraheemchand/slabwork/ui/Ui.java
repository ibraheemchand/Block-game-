package io.github.ibraheemchand.slabwork.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.Scaling;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import io.github.ibraheemchand.slabwork.Sfx;
import io.github.ibraheemchand.slabwork.gfx.Theme;
import java.util.List;
import java.util.Locale;

/** Fonts, surfaces and widget builders. Layout uses a virtual canvas at least 1080 units wide. */
public final class Ui implements Disposable {
    public static final float WIDTH = 1080;
    private static final float MIN_HEIGHT = 1840;
    private static final String CHARS = FreeTypeFontGenerator.DEFAULT_CHARS + "–—’•×…";
    private static final List<String> ICONS = List.of("play", "pause", "settings", "trophy", "chart", "palette",
            "calendar", "gift", "lock", "back", "sound", "music", "haptic", "restart", "home", "star", "check", "timer",
            "mallet", "info", "gem", "shield", "close", "sparkles", "flame", "infinity", "help", "gauge", "eye", "ad",
            "crown", "grid");

    public enum Type {
        SMALL(34, false), BODY(42, false), STRONG(46, true), TITLE(64, true), SCORE(132, true);

        final int size;
        final boolean bold;

        Type(int size, boolean bold) {
            this.size = size;
            this.bold = bold;
        }
    }

    public final Stage stage;
    private final BitmapFont[] fonts = new BitmapFont[Type.values().length];
    private final Texture sheet;
    private final Texture iconSheet;
    private final Sfx sfx;
    private float scale = -1;
    public Theme theme;
    /** Insets of cut-outs and system bars, in virtual units. */
    public float safeTop;
    public float safeBottom;

    public Ui(Theme theme, Sfx sfx) {
        this.theme = theme;
        this.sfx = sfx;
        sheet = texture("tex/ui.png");
        iconSheet = texture("tex/icons.png");
        ScreenViewport vp = new ScreenViewport();
        stage = new Stage(vp);
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    private static Texture texture(String path) {
        Texture t = new Texture(Gdx.files.internal(path), true);
        t.setFilter(TextureFilter.MipMapLinearLinear, TextureFilter.Linear);
        return t;
    }

    public void resize(int w, int h) {
        if (w <= 0 || h <= 0) return;
        float s = Math.min(w / WIDTH, h / MIN_HEIGHT);
        ((ScreenViewport) stage.getViewport()).setUnitsPerPixel(1 / s);
        stage.getViewport().update(w, h, true);
        safeTop = Gdx.graphics.getSafeInsetTop() / s;
        safeBottom = Gdx.graphics.getSafeInsetBottom() / s;
        if (Math.abs(s - scale) < .001f) return;
        scale = s;
        FreeTypeFontGenerator semi = new FreeTypeFontGenerator(Gdx.files.internal("font/outfit-semibold.ttf"));
        FreeTypeFontGenerator bold = new FreeTypeFontGenerator(Gdx.files.internal("font/outfit-extrabold.ttf"));
        for (Type t : Type.values()) {
            FreeTypeFontGenerator.FreeTypeFontParameter p = new FreeTypeFontGenerator.FreeTypeFontParameter();
            p.size = Math.max(8, Math.round(t.size * s));
            p.characters = t == Type.SCORE ? "0123456789,+-:x " : CHARS;
            p.minFilter = TextureFilter.Linear;
            p.magFilter = TextureFilter.Linear;
            p.kerning = true;
            BitmapFont f = (t.bold ? bold : semi).generateFont(p);
            f.setUseIntegerPositions(false);
            f.getData().setScale(1 / s);
            BitmapFont old = fonts[t.ordinal()];
            fonts[t.ordinal()] = f;
            if (old != null) old.dispose();
        }
        semi.dispose();
        bold.dispose();
    }

    public float width() { return stage.getWidth(); }

    public float height() { return stage.getHeight(); }

    /** Width available to a column of content. */
    public float column() { return Math.min(stage.getWidth(), WIDTH + 60) - 96; }

    // ---- Surfaces -----------------------------------------------------------------------------

    private NinePatch nine(int tile, int corner) {
        return new NinePatch(new TextureRegion(sheet, tile % 4 * 128, tile / 4 * 128, 128, 128), corner, corner, corner, corner);
    }

    /** A raised plate: soft shadow, fill, light along the top edge and shade along the bottom. */
    private final class Plate extends BaseDrawable {
        private final NinePatch shadow = nine(2, 60);
        private final NinePatch fill;
        private final NinePatch sheen;
        private final NinePatch shade;
        private final Color color;
        private final float shadowAlpha;
        private final float relief;

        Plate(Color color, boolean large, float shadowAlpha, float relief) {
            this.color = color;
            this.shadowAlpha = shadowAlpha;
            this.relief = relief;
            int c = large ? 56 : 32;
            fill = nine(large ? 0 : 1, c);
            sheen = nine(large ? 4 : 5, c);
            shade = nine(large ? 6 : 7, c);
        }

        @Override public void draw(Batch b, float x, float y, float w, float h) {
            Color bc = b.getColor();
            float r = bc.r, g = bc.g, bl = bc.b, a = bc.a;
            if (shadowAlpha > 0) {
                b.setColor(0, 0, 0, a * shadowAlpha);
                shadow.draw(b, x - 24, y - 36, w + 48, h + 48);
            }
            b.setColor(color.r, color.g, color.b, color.a * a);
            fill.draw(b, x, y, w, h);
            if (relief > 0) {
                b.setColor(0, 0, 0, a * .26f * relief);
                shade.draw(b, x, y, w, h);
                b.setColor(1, 1, 1, a * (theme.light ? .75f : .24f) * relief);
                sheen.draw(b, x, y, w, h);
            }
            b.setColor(r, g, bl, a);
        }
    }

    public Drawable panel() { return new Plate(theme.panel, true, .45f, .6f); }

    public Drawable card() { return new Plate(theme.raised, false, 0, .55f); }

    public Drawable accentCard() { return new Plate(theme.accent, false, 0, .8f); }

    public Drawable primaryPlate() { return new Plate(theme.accent, true, .4f, 1); }

    public Drawable flat(Color c) { return new Plate(c, false, 0, 0); }

    /** Fully rounded shape in one colour. */
    public Drawable pill(Color c) {
        return new BaseDrawable() {
            @Override public void draw(Batch b, float x, float y, float w, float h) {
                Color bc = b.getColor();
                float r = bc.r, g = bc.g, bl = bc.b, a = bc.a;
                Ui.this.pill(b, x, y, w, h / 2, c, a);
                b.setColor(r, g, bl, a);
            }
        };
    }

    public static Color alpha(Color c, float a) { return new Color(c.r, c.g, c.b, a); }

    // ---- Widgets ------------------------------------------------------------------------------

    public Label label(String text, Type type, Color color) {
        Label l = new Label(text, new Label.LabelStyle(fonts[type.ordinal()], color));
        l.setTouchable(Touchable.disabled);
        return l;
    }

    public Label label(String text, Type type) { return label(text, type, theme.ink); }

    public Label wrapped(String text, Type type, Color color) {
        Label l = label(text, type, color);
        l.setWrap(true);
        return l;
    }

    public Image icon(String name, float size, Color color) {
        int i = ICONS.indexOf(name);
        if (i < 0) throw new IllegalArgumentException("icon " + name);
        Image img = new Image(new TextureRegion(iconSheet, i % 8 * 128, i / 8 * 128, 128, 128));
        img.setScaling(Scaling.fit);
        img.setColor(color);
        img.setSize(size, size);
        img.setTouchable(Touchable.disabled);
        return img;
    }

    /** Adds the pressed feel and the action to any actor. */
    public <T extends Table> T tappable(T t, Runnable action) {
        t.setTransform(true);
        t.setTouchable(Touchable.enabled);
        t.addListener(new ClickListener() {
            @Override public boolean touchDown(InputEvent e, float x, float y, int pointer, int button) {
                if (!super.touchDown(e, x, y, pointer, button)) return false;
                t.setOrigin(Align.center);
                t.addAction(Actions.scaleTo(.95f, .95f, .06f));
                return true;
            }

            @Override public void touchUp(InputEvent e, float x, float y, int pointer, int button) {
                t.addAction(Actions.scaleTo(1, 1, .28f, Interpolation.swingOut));
                super.touchUp(e, x, y, pointer, button);
            }

            @Override public void clicked(InputEvent e, float x, float y) {
                sfx.play("ui", .7f, 1);
                action.run();
            }
        });
        return t;
    }

    public Table button(String text, String icon, boolean primary, Runnable action) {
        Color fill = primary ? theme.accent : theme.raised;
        Color ink = primary ? theme.onAccent : theme.ink;
        Table t = new Table();
        t.setBackground(new Plate(fill, true, primary ? .35f : 0, 1));
        t.pad(0, 48, 6, 48);
        if (icon != null) t.add(icon(icon, 58, ink)).size(58).padRight(22);
        t.add(label(text, Type.STRONG, ink));
        return tappable(t, action);
    }

    public Table iconButton(String icon, Runnable action) {
        Table t = new Table();
        t.setBackground(new Plate(theme.raised, true, .25f, .9f));
        t.add(icon(icon, 56, theme.ink)).size(56).padBottom(4);
        return tappable(t, action);
    }

    /** Progress bar whose fill can be animated. */
    public final class Bar extends Actor {
        public float value;
        private float shown = -1;
        private final Color back = alpha(theme.light ? Color.BLACK : Color.WHITE, .13f);
        private final Color fill;

        public Bar(float value, Color fill) {
            this.value = value;
            this.fill = fill;
        }

        /** Shows a value at once instead of moving to it. */
        public void snap(float v) { value = shown = v; }

        @Override public void act(float dt) {
            super.act(dt);
            if (shown < 0) shown = value;
            shown += (value - shown) * Math.min(1, dt * 5);
        }

        @Override public void draw(Batch b, float parentAlpha) {
            float r = getHeight() / 2;
            pill(b, getX(), getY(), getWidth(), r, back, parentAlpha);
            float w = getWidth() * Math.max(0, Math.min(1, shown));
            if (w > 1) pill(b, getX(), getY(), Math.max(w, r * 2), r, fill, parentAlpha);
        }
    }

    private void pill(Batch b, float x, float y, float w, float r, Color c, float alpha) {
        b.setColor(c.r, c.g, c.b, c.a * alpha);
        float d = r * 2;
        b.draw(sheet, x, y, r, d, 0, 256, 64, 128, false, false);
        if (w > d) b.draw(sheet, x + r, y, w - d, d, 60, 256, 8, 128, false, false);
        b.draw(sheet, x + w - r, y, r, d, 64, 256, 64, 128, false, false);
        b.setColor(Color.WHITE);
    }

    /** Solid rectangle in the batch colour. */
    public void fill(Batch b, float x, float y, float w, float h) { b.draw(sheet, x, y, w, h, 60, 60, 8, 8, false, false); }

    public Bar bar(float value) { return new Bar(value, theme.accent); }

    /** Switch with a sliding knob. */
    public Actor toggle(boolean on, java.util.function.Consumer<Boolean> change) {
        final boolean[] state = {on};
        Actor a = new Actor() {
            float k = on ? 1 : 0;

            @Override public void act(float dt) {
                super.act(dt);
                k += ((state[0] ? 1 : 0) - k) * Math.min(1, dt * 16);
            }

            @Override public void draw(Batch b, float pa) {
                Color off = alpha(theme.dim, .45f);
                Color track = new Color(off).lerp(theme.accent, k);
                float h = getHeight();
                pill(b, getX(), getY(), getWidth(), h / 2, track, pa);
                float d = h - 14;
                Color knob = new Color(theme.light ? theme.panel : theme.ink).lerp(theme.onAccent, k);
                pill(b, getX() + 7 + (getWidth() - h) * k, getY() + 7, d, d / 2, knob, pa);
            }
        };
        a.setSize(132, 76);
        a.setUserObject((Runnable) () -> {
            state[0] = !state[0];
            change.accept(state[0]);
        });
        return a;
    }

    public static String number(long n) { return String.format(Locale.US, "%,d", n); }

    @Override public void dispose() {
        stage.dispose();
        sheet.dispose();
        iconSheet.dispose();
        for (BitmapFont f : fonts) if (f != null) f.dispose();
    }
}
