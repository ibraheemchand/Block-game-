package io.github.ibraheemchand.slabwork.gfx;

import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;

/** Flat decals and sprites in the board's space: shadows, glows and particles. */
public final class QuadBatch implements Disposable {
    public static final int SHADOW = 0, GLOW = 1, GLINT = 2, RING = 3, OUTLINE = 4, CELL = 5, DUST = 6, BEAM = 7,
            DOT = 8, CONTACT = 9;
    private static final int MAX = 400;
    private static final int STRIDE = 6;

    private final Mesh mesh;
    private final ShaderProgram shader;
    private final float[] v = new float[MAX * 4 * STRIDE];
    private int o;

    QuadBatch() {
        mesh = new Mesh(false, MAX * 4, MAX * 6, VertexAttribute.Position(), VertexAttribute.ColorPacked(),
                VertexAttribute.TexCoords(0));
        short[] ix = new short[MAX * 6];
        for (int q = 0, i = 0; q < MAX; q++) {
            short b = (short) (q * 4);
            ix[i++] = b;
            ix[i++] = (short) (b + 1);
            ix[i++] = (short) (b + 2);
            ix[i++] = b;
            ix[i++] = (short) (b + 2);
            ix[i++] = (short) (b + 3);
        }
        mesh.setIndices(ix);
        shader = Shaders.compile(Shaders.QUAD_VERT, Shaders.QUAD_FRAG, "");
    }

    private Matrix4 pv;

    void begin(Matrix4 pv) {
        this.pv = pv;
        o = 0;
    }

    public void add(int tile, float x, float y, float z, float w, float h, float r, float g, float b, float a) {
        add(tile, x, y, z, w, h, 1, 0, r, g, b, a);
    }

    /** w and h are full sizes; (cos, sin) rotates in the board plane. */
    public void add(int tile, float x, float y, float z, float w, float h, float cos, float sin,
                    float r, float g, float b, float a) {
        if (a <= 0.003f) return;
        if (o == v.length) flush();
        float c = packed(r, g, b, a);
        float u0 = (tile % 4) / 4f;
        float v0 = (tile / 4) / 4f;
        float hx = w / 2;
        float hy = h / 2;
        put(x - hx * cos + hy * sin, y - hx * sin - hy * cos, z, c, u0, v0 + .25f);
        put(x + hx * cos + hy * sin, y + hx * sin - hy * cos, z, c, u0 + .25f, v0 + .25f);
        put(x + hx * cos - hy * sin, y + hx * sin + hy * cos, z, c, u0 + .25f, v0);
        put(x - hx * cos - hy * sin, y - hx * sin + hy * cos, z, c, u0, v0);
    }

    private static float packed(float r, float g, float b, float a) {
        return com.badlogic.gdx.graphics.Color.toFloatBits(Math.min(1, r), Math.min(1, g), Math.min(1, b), Math.min(1, a));
    }

    private void put(float x, float y, float z, float c, float u, float w) {
        v[o] = x;
        v[o + 1] = y;
        v[o + 2] = z;
        v[o + 3] = c;
        v[o + 4] = u;
        v[o + 5] = w;
        o += STRIDE;
    }

    void flush() {
        if (o == 0) return;
        shader.bind();
        shader.setUniformMatrix("u_pv", pv);
        shader.setUniformi("u_tex", 2);
        mesh.setVertices(v, 0, o);
        mesh.render(shader, GL20.GL_TRIANGLES, 0, o / STRIDE / 4 * 6);
        o = 0;
    }

    @Override public void dispose() {
        mesh.dispose();
        shader.dispose();
    }
}
