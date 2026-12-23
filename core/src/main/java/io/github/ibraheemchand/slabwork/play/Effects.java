package io.github.ibraheemchand.slabwork.play;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Quaternion;
import io.github.ibraheemchand.slabwork.gfx.BlockBatch;
import io.github.ibraheemchand.slabwork.gfx.QuadBatch;
import io.github.ibraheemchand.slabwork.gfx.World;

/** Debris made of real blocks plus light sprites. Everything lives in fixed arrays: no garbage. */
public final class Effects {
    private static final int DEBRIS = 220;
    private static final int SPRITES = 260;
    private static final int D = 14;
    private static final int S = 14;
    private final float[][] debris = new float[DEBRIS][D];
    private final Color[] debrisColor = new Color[DEBRIS];
    private final float[][] sprites = new float[SPRITES][S];
    private final int[] tile = new int[SPRITES];
    private final Quaternion q = new Quaternion();
    private int nextDebris;
    private int nextSprite;
    private int live;
    /** 1 for full effects, lower to thin them out. */
    public float amount = 1;

    public boolean active() { return live > 0; }

    private static float rnd(float a, float b) { return MathUtils.random(a, b); }

    /** Breaks one block into tumbling pieces. */
    public void shatter(float x, float y, Color c, float u, float v, float pushX, float pushY) {
        int n = Math.max(2, Math.round(7 * amount));
        for (int i = 0; i < n; i++) {
            float[] d = debris[nextDebris];
            debrisColor[nextDebris] = c;
            nextDebris = (nextDebris + 1) % DEBRIS;
            float a = rnd(0, MathUtils.PI2);
            float s = rnd(.8f, 3.6f);
            d[0] = x + rnd(-.3f, .3f);
            d[1] = y + rnd(-.3f, .3f);
            d[2] = rnd(.2f, .5f);
            d[3] = MathUtils.cos(a) * s + pushX;
            d[4] = MathUtils.sin(a) * s + pushY + 1.6f;
            d[5] = rnd(3, 8.5f);
            d[6] = rnd(.14f, .36f);
            d[7] = d[8] = rnd(.55f, .95f);
            float ax = rnd(-1, 1), ay = rnd(-1, 1), az = rnd(-1, 1);
            float l = (float) Math.sqrt(ax * ax + ay * ay + az * az) + .001f;
            d[9] = ax / l;
            d[10] = ay / l;
            d[11] = az / l;
            d[12] = rnd(-9, 9);
            d[13] = u + rnd(0, .3f);
        }
    }

    public void sprite(int kind, float x, float y, float z, float vx, float vy, float vz, float size, float grow,
                       float life, float r, float g, float b, float a) {
        float[] s = sprites[nextSprite];
        tile[nextSprite] = kind;
        nextSprite = (nextSprite + 1) % SPRITES;
        s[0] = x; s[1] = y; s[2] = z; s[3] = vx; s[4] = vy; s[5] = vz; s[6] = size; s[7] = grow;
        s[8] = s[9] = life; s[10] = r; s[11] = g; s[12] = b; s[13] = a;
    }

    public void sparks(float x, float y, Color c, int count, float speed) {
        for (int i = Math.round(count * amount); i > 0; i--) {
            float a = rnd(0, MathUtils.PI2);
            float s = rnd(.3f, 1) * speed;
            float w = rnd(.2f, .7f);
            sprite(MathUtils.randomBoolean(.4f) ? QuadBatch.GLINT : QuadBatch.GLOW, x, y, .6f, MathUtils.cos(a) * s,
                    MathUtils.sin(a) * s + 1, rnd(0, 2), rnd(.2f, .55f), -.3f, rnd(.35f, .8f),
                    c.r + (1 - c.r) * w, c.g + (1 - c.g) * w, c.b + (1 - c.b) * w, .9f);
        }
    }

    public void ring(float x, float y, Color c, float size) {
        sprite(QuadBatch.RING, x, y, .5f, 0, 0, 0, size * .4f, size * 2.4f, .5f, c.r, c.g, c.b, .55f);
    }

    public void update(float dt) {
        live = 0;
        for (float[] d : debris) {
            if (d[7] <= 0) continue;
            live++;
            d[7] -= dt;
            d[5] -= 17 * dt;
            d[4] -= 5.5f * dt;
            d[0] += d[3] * dt;
            d[1] += d[4] * dt;
            d[2] += d[5] * dt;
            if (d[2] < .1f && d[5] < 0) {
                d[2] = .1f;
                d[5] *= -.42f;
                d[3] *= .7f;
                d[4] *= .7f;
                d[12] *= .7f;
            }
        }
        for (float[] s : sprites) {
            if (s[8] <= 0) continue;
            live++;
            s[8] -= dt;
            s[0] += s[3] * dt;
            s[1] += s[4] * dt;
            s[2] += s[5] * dt;
            s[3] -= s[3] * 2.2f * dt;
            s[4] -= s[4] * 2.2f * dt;
            s[6] = Math.max(0, s[6] + s[7] * dt);
        }
    }

    private static float debrisScale(float[] d) { return d[6] * Math.min(1, d[7] / d[8] * 2.6f); }

    void shadows(World w) {
        for (float[] d : debris) if (d[7] > 0) w.blockShadow(d[0], d[1], d[2], debrisScale(d), .7f);
    }

    void blocks(BlockBatch b) {
        for (int i = 0; i < DEBRIS; i++) {
            float[] d = debris[i];
            if (d[7] <= 0) continue;
            float a = d[12] * d[7];
            float s = MathUtils.sin(a / 2);
            q.set(d[9] * s, d[10] * s, d[11] * s, MathUtils.cos(a / 2));
            b.add(d[0], d[1], d[2], debrisScale(d), q, debrisColor[i], .10f, 0, d[13], d[13]);
        }
    }

    void light(QuadBatch b) {
        for (int i = 0; i < SPRITES; i++) {
            float[] s = sprites[i];
            if (s[8] <= 0) continue;
            float k = s[8] / s[9];
            b.add(tile[i], s[0], s[1], s[2], s[6], s[6], s[10], s[11], s[12], s[13] * Math.min(1, k * 1.8f));
        }
    }
}
