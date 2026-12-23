package io.github.ibraheemchand.slabwork.gfx;

import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.FloatArray;
import com.badlogic.gdx.utils.ShortArray;

/** Builds a bevelled block, repeated once per instance slot so that a batch is one draw call. */
final class BlockMesh {
    static final float HALF = 0.482f;
    static final float HALF_Z = 0.29f;

    private BlockMesh() {}

    /** @param faceted flat chamfers like a cut stone; otherwise edges are smoothly rounded */
    static Mesh build(float bevel, int segments, boolean faceted, int copies) {
        FloatArray one = new FloatArray();
        ShortArray index = new ShortArray();
        for (int axis = 0; axis < 3; axis++) {
            for (int sign = -1; sign <= 1; sign += 2) face(one, index, axis, sign, bevel, segments, faceted);
        }
        int floats = 6;
        int verts = one.size / floats;
        float[] v = new float[verts * 7 * copies];
        short[] ix = new short[index.size * copies];
        int o = 0;
        int k = 0;
        for (int c = 0; c < copies; c++) {
            for (int i = 0; i < verts; i++) {
                for (int f = 0; f < floats; f++) v[o++] = one.get(i * floats + f);
                v[o++] = c;
            }
            for (int i = 0; i < index.size; i++) ix[k++] = (short) (index.get(i) + c * verts);
        }
        Mesh m = new Mesh(true, verts * copies, ix.length,
                new VertexAttribute(Usage.Position, 3, "a_position"),
                new VertexAttribute(Usage.Normal, 3, "a_normal"),
                new VertexAttribute(Usage.Generic, 1, "a_index"));
        m.setVertices(v);
        m.setIndices(ix);
        return m;
    }

    private static float half(int axis) { return axis == 2 ? HALF_Z : HALF; }

    private static float[] steps(float half, float bevel, int segments) {
        float[] s = new float[segments * 2 + 2];
        for (int i = 0; i <= segments; i++) {
            float a = bevel * (1 - (float) Math.tan(Math.PI / 4 * (segments - i) / segments));
            s[i] = -half + a;
            s[s.length - 1 - i] = half - a;
        }
        return s;
    }

    private static void face(FloatArray out, ShortArray index, int axis, int sign, float bevel, int seg, boolean flat) {
        int ua = (axis + 1) % 3;
        int va = (axis + 2) % 3;
        float[] us = steps(half(ua), bevel, seg);
        float[] vs = steps(half(va), bevel, seg);
        Vector3[][] pos = new Vector3[us.length][vs.length];
        Vector3[][] nor = new Vector3[us.length][vs.length];
        for (int i = 0; i < us.length; i++) {
            for (int j = 0; j < vs.length; j++) {
                float[] p = new float[3];
                p[axis] = sign * half(axis);
                p[ua] = us[i];
                p[va] = vs[j];
                float[] in = new float[3];
                for (int a = 0; a < 3; a++) {
                    float lim = half(a) - bevel;
                    in[a] = Math.max(-lim, Math.min(lim, p[a]));
                }
                Vector3 n = new Vector3(p[0] - in[0], p[1] - in[1], p[2] - in[2]).nor();
                pos[i][j] = new Vector3(in[0], in[1], in[2]).mulAdd(n, bevel);
                nor[i][j] = n;
            }
        }
        for (int i = 0; i + 1 < us.length; i++) {
            for (int j = 0; j + 1 < vs.length; j++) {
                Vector3[] q = {pos[i][j], pos[i + 1][j], pos[i + 1][j + 1], pos[i][j + 1]};
                Vector3[] n = {nor[i][j], nor[i + 1][j], nor[i + 1][j + 1], nor[i][j + 1]};
                if (flat) {
                    Vector3 f = new Vector3(q[2]).sub(q[0]).crs(new Vector3(q[3]).sub(q[1])).nor().scl(sign);
                    n = new Vector3[]{f, f, f, f};
                }
                int base = out.size / 6;
                for (int k = 0; k < 4; k++) out.addAll(q[k].x, q[k].y, q[k].z, n[k].x, n[k].y, n[k].z);
                int[] order = sign > 0 ? new int[]{0, 1, 2, 0, 2, 3} : new int[]{0, 2, 1, 0, 3, 2};
                for (int k : order) index.add(base + k);
            }
        }
    }
}
