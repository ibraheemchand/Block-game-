package io.github.ibraheemchand.slabwork.gfx;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.utils.Disposable;

/** Draws blocks in groups of 24 through uniform arrays: instancing that works on OpenGL ES 2. */
public final class BlockBatch implements Disposable {
    static final int INSTANCES = 24;
    private static final Quaternion NONE = new Quaternion();

    final ShaderProgram shader;
    private final Mesh mesh;
    private final int indices;
    private final float[] pos = new float[INSTANCES * 4];
    private final float[] rot = new float[INSTANCES * 4];
    private final float[] col = new float[INSTANCES * 4];
    private final float[] var = new float[INSTANCES * 4];
    private final int locPos;
    private final int locRot;
    private final int locCol;
    private final int locVar;
    private int n;
    /** Blocks drawn since the last reset, for the performance overlay. */
    int drawn;

    BlockBatch(Theme t) {
        int seg = t.faceted ? 1 : 2;
        mesh = BlockMesh.build(t.bevel, seg, t.faceted, INSTANCES);
        indices = mesh.getNumIndices() / INSTANCES;
        shader = Shaders.compile(Shaders.BLOCK_VERT, Shaders.BLOCK_FRAG,
                "#define INSTANCES " + INSTANCES + "\n#define " + t.id.name() + "\n#define BUMP " + t.bump + "\n#define DOME " + t.dome
                        + "\n#define TABLE " + (BlockMesh.HALF - t.bevel) + "\n");
        locPos = array("u_pos");
        locRot = array("u_rot");
        locCol = array("u_col");
        locVar = array("u_var");
    }

    private int array(String name) {
        int l = shader.fetchUniformLocation(name + "[0]", false);
        return l >= 0 ? l : shader.fetchUniformLocation(name, false);
    }

    void begin() {
        shader.bind();
        shader.setUniformf("u_half", BlockMesh.HALF_Z);
        n = 0;
    }

    public void add(float x, float y, float z, float scale, Color c, float glow, float flash, float u, float v) {
        add(x, y, z, scale, NONE, c, glow, flash, u, v);
    }

    public void add(float x, float y, float z, float scale, Quaternion q, Color c, float glow, float flash,
                    float u, float v) {
        if (n == INSTANCES) flush();
        int i = n++ * 4;
        pos[i] = x;
        pos[i + 1] = y;
        pos[i + 2] = z;
        pos[i + 3] = scale;
        rot[i] = q.x;
        rot[i + 1] = q.y;
        rot[i + 2] = q.z;
        rot[i + 3] = q.w;
        col[i] = c.r;
        col[i + 1] = c.g;
        col[i + 2] = c.b;
        col[i + 3] = glow;
        var[i] = u;
        var[i + 1] = v;
        var[i + 2] = flash;
    }

    void flush() {
        if (n == 0) return;
        shader.setUniform4fv(locPos, pos, 0, n * 4);
        shader.setUniform4fv(locRot, rot, 0, n * 4);
        shader.setUniform4fv(locCol, col, 0, n * 4);
        shader.setUniform4fv(locVar, var, 0, n * 4);
        mesh.render(shader, GL20.GL_TRIANGLES, 0, indices * n);
        drawn += n;
        n = 0;
    }

    @Override public void dispose() {
        mesh.dispose();
        shader.dispose();
    }
}
