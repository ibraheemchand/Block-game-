package io.github.ibraheemchand.slabwork.desktop;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import io.github.ibraheemchand.slabwork.engine.ThemeId;
import io.github.ibraheemchand.slabwork.gfx.BlockBatch;
import io.github.ibraheemchand.slabwork.gfx.QuadBatch;
import io.github.ibraheemchand.slabwork.gfx.Theme;
import io.github.ibraheemchand.slabwork.gfx.World;

/** Renders icon layers and the feature graphic with the game's own materials. See tools/make_art.sh. */
public final class Artwork extends ApplicationAdapter {
    /** x, y, theme, colour */
    private record Tile(float x, float y, ThemeId theme, int color) {}

    private static final Tile[] ICON = {
        new Tile(-.5f, .5f, ThemeId.WOOD, 1), new Tile(.5f, .5f, ThemeId.CRYSTAL, 0),
        new Tile(-.5f, -.5f, ThemeId.CRYSTAL, 5), new Tile(.5f, -.5f, ThemeId.MARBLE, 3),
    };
    private static final String[] WORD = {
        "000.1...222.33..4...4.000.11..2.2",
        "0...1...2.2.3.3.4...4.0.0.1.1.2.2",
        "000.1...222.33..4.4.4.0.0.11..22.",
        "..0.1...2.2.3.3.44444.0.0.1.1.2.2",
        "000.111.2.2.33...4.4..000.1.1.2.2",
    };
    private static final ThemeId[] LETTER = {ThemeId.WOOD, ThemeId.METAL, ThemeId.CRYSTAL, ThemeId.MARBLE, ThemeId.NEON};
    private static final int[] LETTER_COLOR = {0, 0, 0, 0, 1};

    private final boolean feature;

    private Artwork(boolean feature) { this.feature = feature; }

    public static void main(String[] a) {
        boolean f = a.length > 0 && a[0].equals("feature");
        Robot.samples = 4;
        DesktopLauncher.start(new Artwork(f), f ? 2048 : 1296, f ? 1000 : 1296, "build/prefs-art/");
    }

    @Override public void render() {
        World w = new World(Theme.of(ThemeId.WOOD));
        java.util.List<Tile> tiles = new java.util.ArrayList<>(java.util.List.of(ICON));
        if (feature) {
            tiles.clear();
            for (int r = 0; r < 5; r++) {
                for (int c = 0; c < WORD[r].length(); c++) {
                    char ch = WORD[r].charAt(c);
                    if (ch != '.') tiles.add(new Tile(c - 16, 2 - r + 1.6f, LETTER[ch - '0'], LETTER_COLOR[ch - '0']));
                }
            }
            w.frame(37, .15f);
            w.beginFrame();
            w.board(48, 28, 1, 1);
        } else {
            // The outer third of an adaptive icon can be cropped, so the grid bleeds off every edge.
            w.frame(3.95f, .10f);
            w.beginFrame();
            w.board(8, 8, 1, 1);
        }
        for (Tile t : tiles) w.blockShadow(t.x, t.y, .1f, 1, 1.2f);
        w.flushShadows();
        if (!feature) {
            save("background", false);
            Gdx.gl.glClearColor(0, 0, 0, 0);
            Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        }
        for (ThemeId id : ThemeId.values()) {
            if (tiles.stream().noneMatch(t -> t.theme == id)) continue;
            w.setTheme(Theme.of(id));
            BlockBatch b = w.beginBlocks();
            // Marble is shifted to a part of the slab with visible veins.
            float u = id == ThemeId.MARBLE ? .49f : .1f, v = id == ThemeId.MARBLE ? .81f : .23f;
            for (Tile t : tiles) {
                if (t.theme == id) b.add(t.x, t.y, .28f, 1, w.theme().blocks[t.color], 0, 0, t.x * w.texScale() + u, t.y * w.texScale() + v);
            }
            w.endBlocks();
        }
        if (feature) {
            for (Tile t : tiles) {
                if (t.theme != ThemeId.NEON) continue;
                var c = Theme.of(t.theme).blocks[t.color];
                w.quads.add(QuadBatch.GLOW, t.x, t.y, .4f, 2.8f, 2.8f, c.r, c.g, c.b, .22f);
            }
            w.flushLight(false);
        }
        save(feature ? "feature" : "foreground", !feature);
        System.out.flush();
        Runtime.getRuntime().halt(0);
    }

    private static void save(String name, boolean alpha) {
        Pixmap p = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        if (!alpha) for (int i = 3; i < p.getPixels().capacity(); i += 4) p.getPixels().put(i, (byte) 255);
        PixmapIO.writePNG(new FileHandle("shots/art/" + name + ".png"), p, 6, true);
    }
}
