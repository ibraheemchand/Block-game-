package io.github.ibraheemchand.slabwork.play;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.math.Vector3;
import io.github.ibraheemchand.slabwork.Platform;
import io.github.ibraheemchand.slabwork.Sfx;
import io.github.ibraheemchand.slabwork.engine.Board;
import io.github.ibraheemchand.slabwork.engine.GameSession;
import io.github.ibraheemchand.slabwork.engine.HandGenerator;
import io.github.ibraheemchand.slabwork.engine.MoveResult;
import io.github.ibraheemchand.slabwork.engine.Piece;
import io.github.ibraheemchand.slabwork.engine.Shape;
import io.github.ibraheemchand.slabwork.gfx.BlockBatch;
import io.github.ibraheemchand.slabwork.gfx.QuadBatch;
import io.github.ibraheemchand.slabwork.gfx.Theme;
import io.github.ibraheemchand.slabwork.gfx.World;

/**
 * Shows a session and turns touches into moves. Rules stay in {@link GameSession}; this class only
 * keeps positions, springs and timers.
 */
public final class BoardView {
    public interface Listener {
        /** A legal move was made. (x, y) is the board-space centre of the piece. */
        void moved(MoveResult r, float x, float y);

        void struck(MoveResult r);
    }

    private static final int N = Board.SIZE;
    private static final float REST = .21f;
    private static final float LIFT = 1.35f;
    private static final float TRAY_SCALE = .56f;
    private static final Color GREY = new Color(.42f, .42f, .44f, 1);

    private final World world;
    private final Sfx sfx;
    private final Platform platform;
    private final Listener listener;
    public final Effects effects = new Effects();
    private GameSession game;

    // Board cells
    private final int[] color = new int[Board.CELLS];
    private final boolean[] gem = new boolean[Board.CELLS];
    private final float[] ox = new float[Board.CELLS];
    private final float[] oy = new float[Board.CELLS];
    private final float[] oz = new float[Board.CELLS];
    private final float[] vz = new float[Board.CELLS];
    private final float[] flash = new float[Board.CELLS];
    private final float[] tu = new float[Board.CELLS];
    private final float[] tv = new float[Board.CELLS];
    private final float[] clearAt = new float[Board.CELLS];
    private final float[] grey = new float[Board.CELLS];
    private float greyWave = -1;

    // Tray
    private final Piece[] tray = new Piece[HandGenerator.HAND];
    private final float[] px = new float[3], py = new float[3], pz = new float[3], ps = new float[3];
    private final float[] pDelay = new float[3], pu = new float[3], pv = new float[3], pGrey = new float[3];
    public float trayY = -6.6f;

    // Drag
    private int drag = -1;
    private float fingerX, fingerY;
    private float tiltX, tiltY;
    private boolean valid;
    private int col, row;
    private long preview;
    private float time;
    private float shake;
    public boolean reduceMotion;
    public boolean locked;
    private boolean malletMode;
    private boolean malletDown;

    private final Vector3 v = new Vector3();
    private final Quaternion q = new Quaternion();
    private final Quaternion q2 = new Quaternion();
    private final Color tint = new Color();

    public BoardView(World world, Sfx sfx, Platform platform, Listener listener) {
        this.world = world;
        this.sfx = sfx;
        this.platform = platform;
        this.listener = listener;
    }

    /** Shows a session from scratch. */
    public void show(GameSession g, boolean dropIn) {
        game = g;
        drag = -1;
        malletMode = false;
        greyWave = -1;
        java.util.Arrays.fill(grey, 0);
        for (int i = 0; i < Board.CELLS; i++) {
            int c = i % N, r = i / N;
            color[i] = g.board().color(c, r);
            gem[i] = g.board().isGem(c, r);
            clearAt[i] = -1;
            ox[i] = oy[i] = vz[i] = flash[i] = 0;
            oz[i] = dropIn ? 2.5f + (c + r) * .35f : 0;
            tu[i] = c * world.texScale() + color[i] * .37f;
            tv[i] = -r * world.texScale() + color[i] * .61f;
        }
        for (int s = 0; s < 3; s++) {
            tray[s] = null;
            if (g.piece(s) != null) deal(s, .15f + s * .08f);
        }
    }

    private void deal(int s, float delay) {
        tray[s] = game.piece(s);
        px[s] = slotX(s);
        py[s] = trayY - 5;
        pz[s] = .3f;
        ps[s] = TRAY_SCALE;
        pDelay[s] = delay;
        pu[s] = MathUtils.random();
        pv[s] = MathUtils.random();
        pGrey[s] = 0;
    }

    /** Pieces spread over the board's width, however wide the screen is. */
    private static float slotX(int s) { return (s - 1) * 3.05f; }

    public static float cellX(int col) { return col - (N - 1) / 2f; }

    public static float cellY(int row) { return (N - 1) / 2f - row; }

    public boolean dragging() { return drag >= 0; }

    public boolean malletMode() { return malletMode; }

    public void setMalletMode(boolean on) {
        malletMode = on;
        malletDown = false;
    }

    /** True while something moves, so the screen has to be redrawn. */
    public boolean busy() {
        if (drag >= 0 || malletMode || effects.active() || shake > 0 || greyWave >= 0 && greyWave < 3) return true;
        for (int i = 0; i < Board.CELLS; i++) {
            if (clearAt[i] >= 0 || flash[i] > .01f || Math.abs(oz[i]) > .004f || Math.abs(vz[i]) > .02f) return true;
        }
        for (int s = 0; s < 3; s++) {
            if (tray[s] != null && (pDelay[s] > 0 || Math.abs(py[s] - trayY) > .01f || Math.abs(ps[s] - TRAY_SCALE) > .004f)) return true;
        }
        return false;
    }

    // ---- Touch --------------------------------------------------------------------------------

    public boolean down(float sx, float sy) {
        if (locked || game == null) return false;
        fingerX = sx;
        fingerY = sy;
        world.unproject(sx, sy, .3f, v);
        if (malletMode) {
            malletDown = Math.abs(v.x) < 4.6f && Math.abs(v.y) < 4.6f;
            aimMallet();
            return malletDown;
        }
        if (game.status() != GameSession.Status.PLAYING || v.y > -4.55f) return false;
        int best = -1;
        float bd = 1.9f;
        for (int s = 0; s < 3; s++) {
            float d = Math.abs(v.x - slotX(s));
            if (tray[s] != null && d < bd) {
                bd = d;
                best = s;
            }
        }
        if (best < 0) return false;
        drag = best;
        pDelay[best] = 0; // a quick player does not have to wait for the entrance
        tiltX = tiltY = 0;
        sfx.play("pick", .6f, 1);
        platform.haptic(Platform.Haptic.PICK);
        aim();
        return true;
    }

    public void move(float sx, float sy) {
        fingerX = sx;
        fingerY = sy;
        if (malletMode) aimMallet();
    }

    public void up() {
        if (malletMode) {
            if (malletDown && valid) strike();
            malletDown = false;
            return;
        }
        if (drag < 0) return;
        aim();
        int s = drag;
        drag = -1;
        preview = 0;
        if (valid) drop(s);
        else {
            sfx.play("back", .5f, 1);
            platform.haptic(Platform.Haptic.ERROR);
        }
    }

    public void cancel() {
        drag = -1;
        preview = 0;
        malletDown = false;
    }

    private void aimMallet() {
        world.unproject(fingerX, fingerY, .3f, v);
        col = MathUtils.clamp(Math.round(v.x + 3.5f), 0, N - 1);
        row = MathUtils.clamp(Math.round(3.5f - v.y), 0, N - 1);
        valid = (GameSession.malletMask(col, row) & game.board().occupied()) != 0;
    }

    /** Finds the legal placement closest to where the held piece appears to be. */
    private void aim() {
        Shape s = tray[drag].shape();
        targetPosition(s);
        world.dropAlongView(v.x, v.y, LIFT, .3f, v);
        float fc = v.x - s.width / 2f + N / 2f;
        float fr = N / 2f - (v.y + s.height / 2f);
        int c0 = Math.round(fc);
        int r0 = Math.round(fr);
        valid = false;
        float best = .85f * .85f;
        for (int r = r0 - 1; r <= r0 + 1; r++) {
            for (int c = c0 - 1; c <= c0 + 1; c++) {
                float d = (c - fc) * (c - fc) + (r - fr) * (r - fr);
                if (d < best && game.canPlace(drag, c, r)) {
                    best = d;
                    col = c;
                    row = r;
                    valid = true;
                }
            }
        }
        preview = valid ? game.previewClear(drag, col, row) : 0;
    }

    /** The piece floats above the finger so that the hand never hides it. */
    private void targetPosition(Shape s) {
        world.unproject(fingerX, fingerY, LIFT, v);
        v.y += 1.25f + s.height / 2f;
    }

    /** Screen pixel (y down) where the finger has to be so that a held piece sits over a placement. */
    public Vector3 fingerFor(int slot, int c, int r, Vector3 out) {
        Shape s = tray[slot].shape();
        world.dropAlongView(cellX(c) + (s.width - 1) / 2f, cellY(r) - (s.height - 1) / 2f, .3f, LIFT, out);
        world.project(out.x, out.y - 1.25f - s.height / 2f, LIFT, out);
        out.y = com.badlogic.gdx.Gdx.graphics.getHeight() - out.y;
        return out;
    }

    /** Screen pixel (y down) of a tray slot. */
    public Vector3 slotOnScreen(int slot, Vector3 out) {
        world.project(slotX(slot), trayY, .3f, out);
        out.y = com.badlogic.gdx.Gdx.graphics.getHeight() - out.y;
        return out;
    }

    private void drop(int s) {
        Piece p = tray[s];
        Shape shape = p.shape();
        MoveResult r = game.place(s, col, row);
        tray[s] = null;
        float cx = 0, cy = 0;
        for (int i = 0; i < shape.size; i++) {
            int c = col + shape.col(i), w = row + shape.row(i), k = w * N + c;
            if (clearAt[k] >= 0) {
                // A fast player can reuse a cell whose old block is still dissolving.
                clearAt[k] = -1;
                burst(k, world.theme());
            }
            color[k] = p.color();
            gem[k] = false;
            ox[k] = px[s] + shape.col(i) - (shape.width - 1) / 2f - cellX(c);
            oy[k] = py[s] - shape.row(i) + (shape.height - 1) / 2f - cellY(w);
            oz[k] = pz[s] - REST;
            vz[k] = -9;
            flash[k] = .28f;
            tu[k] = pu[s] + shape.col(i) * world.texScale();
            tv[k] = pv[s] - shape.row(i) * world.texScale();
            cx += cellX(c) / shape.size;
            cy += cellY(w) / shape.size;
        }
        Color pc = world.theme().blocks[p.color()];
        for (int i = 0; i < shape.size; i++) {
            float x = cellX(col + shape.col(i)), y = cellY(row + shape.row(i));
            effects.sprite(QuadBatch.OUTLINE, x, y, .06f, 0, 0, 0, 1.25f, 2.2f, .26f, pc.r, pc.g, pc.b, .5f);
        }
        sfx.place(shape.size);
        platform.haptic(Platform.Haptic.PLACE);
        if (r.lines() > 0) startClear(r, cx, cy);
        if (r.newHand()) for (int k = 0; k < 3; k++) deal(k, (r.lines() > 0 ? .22f : .06f) + k * .06f);
        listener.moved(r, cx, cy);
    }

    private void startClear(MoveResult r, float cx, float cy) {
        for (int i = 0; i < Board.CELLS; i++) {
            if ((r.clearedMask() >>> i & 1) == 0) continue;
            float dx = cellX(i % N) - cx, dy = cellY(i / N) - cy;
            clearAt[i] = .13f + (float) Math.sqrt(dx * dx + dy * dy) * .034f;
        }
        sfx.clear(r.lines(), r.streak());
        platform.haptic(r.lines() > 1 || r.streak() > 3 ? Platform.Haptic.BIG : Platform.Haptic.CLEAR);
        Color a = world.theme().light ? world.theme().gem : world.theme().accent;
        for (int i = 0; i < N; i++) {
            if ((r.clearedMask() & Board.rowMask(i)) == Board.rowMask(i)) beam(0, cellY(i), true, a);
            if ((r.clearedMask() & Board.colMask(i)) == Board.colMask(i)) beam(cellX(i), 0, false, a);
        }
        effects.ring(cx, cy, a, 1.6f + r.lines() * .8f);
        if (r.lines() >= 3 || r.streak() >= 5 || r.perfect()) shake = Math.min(1, .3f + r.lines() * .12f);
        if (r.perfect()) for (int i = 0; i < 26; i++) {
            effects.sparks(MathUtils.random(-4f, 4f), MathUtils.random(-4f, 4f), a, 5, 4);
        }
    }

    /** A sweep of light along a completed line, built from a few sprites. */
    private void beam(float x, float y, boolean horizontal, Color c) {
        for (int i = 0; i < N; i++) {
            float o = i - 3.5f;
            effects.sprite(QuadBatch.GLOW, horizontal ? o : x, horizontal ? y : o, .55f, 0, 0, 0, 1.5f, 1.4f,
                    .24f + Math.abs(o) * .035f, c.r, c.g, c.b, .42f);
        }
    }

    private void strike() {
        MoveResult r = game.mallet(col, row);
        malletMode = false;
        for (int i = 0; i < Board.CELLS; i++) if ((r.clearedMask() >>> i & 1) != 0) clearAt[i] = .02f + MathUtils.random(.1f);
        sfx.play("mallet");
        platform.haptic(Platform.Haptic.BIG);
        effects.ring(cellX(col), cellY(row), world.theme().gem, 2.4f);
        shake = .5f;
        listener.struck(r);
    }

    /** Animates a removal that did not come from a move, and shows the hand dealt with it. */
    public void revive(MoveResult r) {
        greyWave = -1;
        java.util.Arrays.fill(grey, 0);
        for (int i = 0; i < Board.CELLS; i++) {
            if ((r.clearedMask() >>> i & 1) != 0) clearAt[i] = .1f + (i % N + i / N) * .03f;
        }
        sfx.clear(4, 3);
        shake = .6f;
        for (int k = 0; k < 3; k++) deal(k, .5f + k * .08f);
    }

    /** The board loses its colour from the bottom row up. */
    public void fadeOut() { greyWave = 0; }

    // ---- Animation ----------------------------------------------------------------------------

    private static float approach(float a, float b, float rate, float dt) {
        return b + (a - b) * (float) Math.exp(-rate * dt);
    }

    public void update(float dt) {
        time += dt;
        Theme t = world.theme();
        if (greyWave >= 0) greyWave += dt;
        for (int i = 0; i < Board.CELLS; i++) {
            ox[i] = approach(ox[i], 0, 30, dt);
            oy[i] = approach(oy[i], 0, 30, dt);
            // Stiff, well damped spring: one small bounce on landing.
            vz[i] += (-520 * oz[i] - 30 * vz[i]) * dt;
            oz[i] += vz[i] * dt;
            flash[i] = approach(flash[i], 0, 14, dt);
            if (greyWave >= 0) grey[i] = MathUtils.clamp((greyWave - (N - 1 - i / N) * .06f) * 4, 0, .85f);
            if (clearAt[i] < 0) continue;
            clearAt[i] -= dt;
            if (clearAt[i] > 0) continue;
            clearAt[i] = -1;
            burst(i, t);
        }
        for (int s = 0; s < 3; s++) if (tray[s] != null) updatePiece(s, dt);
        effects.update(dt);
        shake = Math.max(0, shake - dt * 1.9f);
        float k = reduceMotion ? 0 : shake * shake * .22f;
        world.shake(MathUtils.sin(time * 71) * k, MathUtils.cos(time * 83) * k);
    }

    private void burst(int i, Theme t) {
        float x = cellX(i % N), y = cellY(i / N);
        Color c = color[i] >= 0 ? t.blocks[color[i]] : t.accent;
        effects.shatter(x, y, c, tu[i], tv[i], 0, 0);
        effects.sparks(x, y, c, 3, 3.2f);
        effects.sprite(QuadBatch.GLOW, x, y, .5f, 0, 0, 0, 1.4f, 2.2f, .3f, c.r, c.g, c.b, t.light ? .25f : .5f);
        if (gem[i]) {
            effects.sparks(x, y, t.gem, 12, 4.5f);
            effects.ring(x, y, t.gem, 1.2f);
            sfx.play("reward", .5f, 1.2f);
        }
        color[i] = -1;
        gem[i] = false;
    }

    private void updatePiece(int s, float dt) {
        if (pDelay[s] > 0) {
            pDelay[s] -= dt;
            return;
        }
        Shape shape = tray[s].shape();
        if (s == drag) {
            aim();
            targetPosition(shape);
            float lx = px[s], ly = py[s];
            px[s] = approach(px[s], v.x, 38, dt);
            py[s] = approach(py[s], v.y, 38, dt);
            pz[s] = approach(pz[s], LIFT, 20, dt);
            ps[s] = approach(ps[s], 1, 22, dt);
            float max = reduceMotion ? 0 : .30f;
            tiltX = approach(tiltX, MathUtils.clamp((py[s] - ly) / Math.max(dt, .001f) * -.018f, -max, max), 12, dt);
            tiltY = approach(tiltY, MathUtils.clamp((px[s] - lx) / Math.max(dt, .001f) * .018f, -max, max), 12, dt);
            pGrey[s] = 0;
        } else {
            px[s] = approach(px[s], slotX(s), 16, dt);
            py[s] = approach(py[s], trayY, 13, dt);
            pz[s] = approach(pz[s], .3f, 14, dt);
            ps[s] = approach(ps[s], TRAY_SCALE, 16, dt);
            boolean fits = game.status() != GameSession.Status.PLAYING ? greyWave < 0 && game.status() != GameSession.Status.STUCK
                    : game.board().fitsAnywhere(shape);
            pGrey[s] = approach(pGrey[s], fits ? 0 : .8f, 8, dt);
        }
    }

    // ---- Drawing ------------------------------------------------------------------------------

    private Color shade(Color c, float g) {
        if (g <= .01f) return c;
        float l = c.r * .3f + c.g * .59f + c.b * .11f;
        float k = .38f + .3f * l;
        return tint.set(MathUtils.lerp(c.r, GREY.r * k * 2, g), MathUtils.lerp(c.g, GREY.g * k * 2, g),
                MathUtils.lerp(c.b, GREY.b * k * 2, g), 1);
    }

    public void draw(boolean rich) {
        Theme t = world.theme();
        QuadBatch quads = world.quads;
        world.board(N, N, 1, 1);

        if (drag >= 0 && valid) {
            Shape s = tray[drag].shape();
            Color c = t.blocks[tray[drag].color()];
            for (int i = 0; i < s.size; i++) {
                float x = cellX(col + s.col(i)), y = cellY(row + s.row(i));
                quads.add(QuadBatch.CELL, x, y, .004f, 1.08f, 1.08f, c.r, c.g, c.b, .55f);
                quads.add(QuadBatch.OUTLINE, x, y, .005f, 1.38f, 1.38f, 1, 1, 1, .5f);
            }
        }
        for (int i = 0; i < Board.CELLS; i++) {
            if (color[i] >= 0) world.blockShadow(cellX(i % N) + ox[i], cellY(i / N) + oy[i], Math.max(0, oz[i]), 1, 1);
        }
        for (int s = 0; s < 3; s++) if (tray[s] != null && s != drag) pieceShadow(s);
        effects.shadows(world);
        world.flushShadows();

        BlockBatch b = world.beginBlocks();
        float pulse = .5f + .5f * MathUtils.sin(time * 9);
        long aimed = malletMode && malletDown && valid ? GameSession.malletMask(col, row) : 0;
        for (int i = 0; i < Board.CELLS; i++) {
            if (color[i] < 0) continue;
            float glow = 0, scale = 1, lift = 0;
            if ((preview >>> i & 1) != 0) {
                glow = .16f + .20f * pulse;
                lift = .05f;
            }
            if ((aimed >>> i & 1) != 0) {
                glow = .35f + .25f * pulse;
                lift = .1f;
            } else if (malletMode) lift = reduceMotion ? 0 : .015f * MathUtils.sin(time * 7 + i);
            if (clearAt[i] >= 0) {
                float k = MathUtils.clamp(1 - clearAt[i] / .16f, 0, 1);
                glow = Math.max(glow, k * .9f);
                scale = 1 + .10f * k;
                lift = .22f * k;
            }
            float x = cellX(i % N) + ox[i], y = cellY(i / N) + oy[i], z = REST + oz[i] + lift;
            b.add(x, y, z, scale, shade(t.blocks[color[i]], grey[i]), glow, flash[i], tu[i], tv[i]);
            if (gem[i]) {
                q.set(Vector3.Z, 45);
                b.add(x, y, z + .30f, .40f * scale, q, t.gem, .28f + .12f * MathUtils.sin(time * 3 + i), 0, .2f, .7f);
            }
        }
        for (int s = 0; s < 3; s++) if (tray[s] != null && s != drag) piece(b, s, false);
        effects.blocks(b);
        world.endBlocks();

        if (t.halo > 0 && rich) {
            for (int i = 0; i < Board.CELLS; i++) {
                if (color[i] >= 0 && grey[i] < .1f) halo(quads, cellX(i % N) + ox[i], cellY(i / N) + oy[i], .3f, 1, t.blocks[color[i]], t.halo);
            }
        }
        for (int i = 0; i < Board.CELLS; i++) {
            if (gem[i]) {
                float g = .35f + .25f * MathUtils.sin(time * 2.3f + i * 1.7f);
                quads.add(QuadBatch.GLINT, cellX(i % N) - .10f, cellY(i / N) + .16f, .75f, .8f, .8f, 1, .95f, .8f, g);
            }
        }
        if (aimed != 0) quads.add(QuadBatch.OUTLINE, cellX(col), cellY(row), .8f, 4.4f, 4.4f, t.gem.r, t.gem.g, t.gem.b, .7f);
        effects.light(quads);
        world.flushLight(false);

        if (drag >= 0) {
            pieceShadow(drag);
            world.flushShadows();
            b = world.beginBlocks();
            piece(b, drag, true);
            world.endBlocks();
            if (t.halo > 0 && rich) {
                Shape s = tray[drag].shape();
                for (int i = 0; i < s.size; i++) {
                    halo(quads, pieceX(drag, i), pieceY(drag, i), pz[drag], ps[drag], t.blocks[tray[drag].color()], t.halo);
                }
                world.flushLight(false);
            }
        }
    }

    private static void halo(QuadBatch b, float x, float y, float z, float s, Color c, float k) {
        b.add(QuadBatch.GLOW, x, y, z, 2.6f * s, 2.6f * s, c.r, c.g, c.b, k * .26f);
    }

    private float pieceX(int s, int i) {
        Shape p = tray[s].shape();
        return px[s] + (p.col(i) - (p.width - 1) / 2f) * ps[s];
    }

    private float pieceY(int s, int i) {
        Shape p = tray[s].shape();
        return py[s] - (p.row(i) - (p.height - 1) / 2f) * ps[s];
    }

    private void pieceShadow(int s) {
        float z = s == drag ? pz[s] : 0;
        for (int i = 0; i < tray[s].shape().size; i++) world.blockShadow(pieceX(s, i), pieceY(s, i), z, ps[s], .9f);
    }

    private void piece(BlockBatch b, int s, boolean held) {
        Shape p = tray[s].shape();
        Color c = shade(world.theme().blocks[tray[s].color()], pGrey[s]);
        if (held) q.set(Vector3.X, tiltX * 57.3f).mul(q2.set(Vector3.Y, tiltY * 57.3f));
        for (int i = 0; i < p.size; i++) {
            float dx = (p.col(i) - (p.width - 1) / 2f) * ps[s], dy = -(p.row(i) - (p.height - 1) / 2f) * ps[s];
            float u = pu[s] + p.col(i) * world.texScale(), w = pv[s] - p.row(i) * world.texScale();
            if (held) {
                // The whole piece banks as one rigid body.
                v.set(dx, dy, 0).mul(q);
                b.add(px[s] + v.x, py[s] + v.y, pz[s] + v.z, ps[s], q, c, 0, 0, u, w);
            } else {
                b.add(px[s] + dx, py[s] + dy, REST * ps[s] + .02f, ps[s], c, 0, 0, u, w);
            }
        }
    }
}
