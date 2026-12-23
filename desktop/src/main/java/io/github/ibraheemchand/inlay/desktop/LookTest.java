package io.github.ibraheemchand.inlay.desktop;

import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.*;
import io.github.ibraheemchand.inlay.engine.*;
import io.github.ibraheemchand.inlay.gfx.*;

/** Renders one still per material for lighting work: gradle :desktop:look */
public final class LookTest extends ApplicationAdapter {
    public static void main(String[] a) {
        Lwjgl3ApplicationConfiguration c = new Lwjgl3ApplicationConfiguration();
        c.setWindowedMode(720, 1280);
        c.setBackBufferConfig(8, 8, 8, 8, 24, 0, 4);
        c.disableAudio(true);
        new Lwjgl3Application(new LookTest(), c);
    }

    @Override public void render() {
        World w = null;
        for (ThemeId id : ThemeId.values()) {
            Theme t = Theme.of(id);
            if (w == null) w = new World(t); else w.setTheme(t);
            w.frame(9.6f, -1.2f);
            w.beginFrame();
            w.board(8, 8, 1, 1);
            Board b = new Board();
            Rng r = new Rng(1234567);
            for (int k = 0; k < 40; k++) {
                Shape s = Shapes.ALL.get(r.nextInt(Shapes.ALL.size()));
                int c = r.nextInt(8), y = r.nextInt(8);
                if (b.canPlace(s, c, y)) b.place(s, c, y, r.nextInt(7));
            }
            for (int i = 0; i < 64; i++) if (b.isFilled(i % 8, i / 8)) w.blockShadow(i % 8 - 3.5f, 3.5f - i / 8, 0, 1, 1);
            w.flushShadows();
            BlockBatch bb = w.beginBlocks();
            for (int i = 0; i < 64; i++) if (b.isFilled(i % 8, i / 8)) {
                int col = b.color(i % 8, i / 8);
                bb.add(i % 8 - 3.5f, 3.5f - i / 8, .2f, 1, t.blocks[col], 0, 0, (i % 8) * w.texScale() + col * .37f, -(i / 8) * w.texScale() + col * .61f);
            }
            w.endBlocks();
            if (t.halo > 0) {
                for (int i = 0; i < 64; i++) if (b.isFilled(i % 8, i / 8)) {
                    Color c = t.blocks[b.color(i % 8, i / 8)];
                    w.quads.add(QuadBatch.GLOW, i % 8 - 3.5f, 3.5f - i / 8, .3f, 2.6f, 2.6f, c.r, c.g, c.b, t.halo * .3f);
                }
                w.flushLight(false);
            }
            w.endFrame();
            Pixmap p = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
            PixmapIO.writePNG(new FileHandle("shots/look-" + id + ".png"), p, -1, true);
        }
        Gdx.app.exit();
    }
}
