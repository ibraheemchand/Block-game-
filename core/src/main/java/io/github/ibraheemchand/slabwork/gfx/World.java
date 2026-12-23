package io.github.ibraheemchand.slabwork.gfx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.Texture.TextureWrap;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.Ray;
import com.badlogic.gdx.utils.Disposable;

/**
 * The 3D side of the game: one camera above a board lying in the z = 0 plane, one unit per cell.
 * A frame is background, board, shadows, blocks, then light effects.
 */
public final class World implements Disposable {
    private static final float FOV = 30;
    private static final float TILT = 17;

    public final PerspectiveCamera camera = new PerspectiveCamera(FOV, 1, 1);
    public final QuadBatch quads = new QuadBatch();
    private final Mesh plane;
    private final ShaderProgram boardShader = Shaders.compile(Shaders.BOARD_VERT, Shaders.BOARD_FRAG, "");
    private final ShaderProgram backShader = Shaders.compile(Shaders.BACK_VERT, Shaders.BACK_FRAG, "");
    private final Texture env = repeat(new Texture(Gdx.files.internal("tex/env.png"), true), false);
    private final Texture fx = repeat(new Texture(Gdx.files.internal("tex/fx.png"), true), false);
    private final Texture grain = new Texture(Gdx.files.internal("tex/grain.png"));

    private Theme theme;
    private BlockBatch blocks;
    private Texture material;
    private float viewW = 10;
    private float viewH = 18;
    private float centerY;
    private float shakeX;
    private float shakeY;
    private final Vector3 tmp = new Vector3();

    public World(Theme theme) {
        plane = new Mesh(true, 4, 0, VertexAttribute.Position());
        grain.setWrap(TextureWrap.Repeat, TextureWrap.Repeat);
        setTheme(theme);
    }

    private static Texture repeat(Texture t, boolean repeat) {
        t.setFilter(TextureFilter.MipMapLinearLinear, TextureFilter.Linear);
        TextureWrap w = repeat ? TextureWrap.Repeat : TextureWrap.ClampToEdge;
        t.setWrap(w, w);
        return t;
    }

    public Theme theme() { return theme; }

    public void setTheme(Theme t) {
        if (blocks != null) blocks.dispose();
        if (material != null) material.dispose();
        theme = t;
        blocks = new BlockBatch(t);
        material = repeat(new Texture(Gdx.files.internal(t.texture()), true), true);
    }

    /**
     * Frames the scene.
     *
     * @param width world units that must be visible across the screen at the board plane
     * @param centerY board-space height shown at the middle of the screen
     */
    public void frame(float width, float centerY) {
        float aspect = (float) Gdx.graphics.getHeight() / Math.max(1, Gdx.graphics.getWidth());
        viewW = width;
        viewH = width * aspect;
        this.centerY = centerY;
        place();
    }

    public void shake(float x, float y) {
        shakeX = x;
        shakeY = y;
        place();
    }

    private void place() {
        camera.viewportWidth = Gdx.graphics.getWidth();
        camera.viewportHeight = Gdx.graphics.getHeight();
        float dist = viewH / 2 / (float) Math.tan(Math.toRadians(FOV / 2));
        float a = (float) Math.toRadians(TILT);
        float cy = centerY + shakeY;
        camera.position.set(shakeX, cy - dist * (float) Math.sin(a), dist * (float) Math.cos(a));
        camera.up.set(0, 1, 0);
        camera.near = dist * .4f;
        camera.far = dist * 2f;
        camera.direction.set(shakeX, cy, 0).sub(camera.position).nor();
        camera.up.set(0, camera.direction.z * -1, camera.direction.y).nor();
        camera.update();
    }

    public float viewWidth() { return viewW; }

    public float viewHeight() { return viewH; }

    /** Board-plane point (at height z) under a screen pixel. */
    public Vector3 unproject(float screenX, float screenY, float z, Vector3 out) {
        Ray ray = camera.getPickRay(screenX, screenY);
        float k = (z - ray.origin.z) / ray.direction.z;
        return out.set(ray.direction).scl(k).add(ray.origin);
    }

    /** Screen pixel (y up) of a world point. */
    public Vector3 project(float x, float y, float z, Vector3 out) { return camera.project(out.set(x, y, z)); }

    /** Where a point at height z appears to be on a plane at height target, seen from the camera. */
    public Vector3 dropAlongView(float x, float y, float z, float target, Vector3 out) {
        tmp.set(x, y, z).sub(camera.position);
        float k = (target - camera.position.z) / tmp.z;
        return out.set(tmp).scl(k).add(camera.position);
    }

    // ---- Drawing ------------------------------------------------------------------------------

    public void beginFrame() {
        GL20 gl = Gdx.gl;
        gl.glClearColor(theme.backOuter.r, theme.backOuter.g, theme.backOuter.b, 1);
        gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        gl.glEnable(GL20.GL_CULL_FACE);
        gl.glCullFace(GL20.GL_BACK);
        env.bind(1);
        fx.bind(2);
        grain.bind(3);
        material.bind(0);
        gl.glDisable(GL20.GL_DEPTH_TEST);
        gl.glDisable(GL20.GL_BLEND);
        backShader.bind();
        color(backShader, "u_inner", theme.backInner);
        color(backShader, "u_outer", theme.backOuter);
        backShader.setUniformf("u_size", viewW / 2, viewH / 2);
        backShader.setUniformf("u_pattern", theme.patternScale, theme.patternAmount, theme.gridAmount, 0);
        backShader.setUniformf("u_light", 0, -centerY + 1);
        backShader.setUniformi("u_mat", 0);
        backShader.setUniformi("u_grain", 3);
        rect(-1, -1, 1, 1);
        plane.render(backShader, GL20.GL_TRIANGLE_FAN);
        quads.begin(camera.combined);
    }

    private static void color(ShaderProgram s, String name, Color c) { s.setUniformf(name, c.r, c.g, c.b); }

    private final float[] corners = new float[12];

    private void rect(float x0, float y0, float x1, float y1) {
        float[] v = corners;
        v[0] = x0; v[1] = y0; v[3] = x1; v[4] = y0; v[6] = x1; v[7] = y1; v[9] = x0; v[10] = y1;
        plane.setVertices(v);
    }

    /** Recessed grid of cols x rows centred on the origin, with its frame and cast shadow. */
    public void board(float cols, float rows, float alpha, float dim) {
        float hx = cols / 2 + .42f;
        float hy = rows / 2 + .42f;
        softShadow(.16f, -.34f, hx + .75f, hy + .75f, theme.shadow * alpha);
        flushShadows();
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        ShaderProgram s = boardShader;
        s.bind();
        s.setUniformMatrix("u_pv", camera.combined);
        s.setUniformf("u_eye", camera.position);
        s.setUniformi("u_mat", 0);
        s.setUniformi("u_env", 1);
        color(s, "u_envTint", theme.envTint);
        color(s, "u_slab", theme.slab);
        color(s, "u_well", theme.well);
        color(s, "u_rim", theme.rim);
        s.setUniformf("u_look", theme.gloss, theme.boardBump, theme.vein, theme.emission);
        s.setUniformf("u_cells", cols / 2, rows / 2);
        s.setUniformf("u_alpha", alpha);
        s.setUniformf("u_dim", dim);
        rect(-hx, -hy, hx, hy);
        plane.render(s, GL20.GL_TRIANGLE_FAN);
    }

    /** Large rounded shadow assembled from stretched corners of the shadow tile. */
    private void softShadow(float x, float y, float hx, float hy, float a) {
        // One stretched tile is enough: its falloff is smooth and the board hides the centre.
        quads.add(QuadBatch.CONTACT, x, y, 0, hx * 2.12f, hy * 2.12f, 0, 0, 0, a);
    }

    /** Shadow of a block of the given scale floating at height z. */
    public void blockShadow(float x, float y, float z, float scale, float alpha) {
        float s = scale * (1.34f + z * .45f);
        quads.add(z < .4f ? QuadBatch.CONTACT : QuadBatch.SHADOW, x + .07f * scale + z * .30f, y - .09f * scale - z * .38f, .003f,
                s, s, 0, 0, 0, theme.shadow * alpha / (1 + z * .5f));
    }

    public void flushShadows() {
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        quads.flush();
    }

    public void flushLight(boolean depthTest) {
        if (depthTest) Gdx.gl.glEnable(GL20.GL_DEPTH_TEST); else Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDepthMask(false);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        quads.flush();
        Gdx.gl.glDepthMask(true);
    }

    public BlockBatch beginBlocks() {
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDepthFunc(GL20.GL_LEQUAL);
        Gdx.gl.glDepthMask(true);
        Gdx.gl.glDisable(GL20.GL_BLEND);
        material.bind(0);
        blocks.begin();
        ShaderProgram s = blocks.shader;
        s.setUniformMatrix("u_pv", camera.combined);
        s.setUniformf("u_eye", camera.position);
        s.setUniformf("u_texScale", theme.texScale);
        s.setUniformi("u_mat", 0);
        s.setUniformi("u_env", 1);
        color(s, "u_envTint", theme.envTint);
        return blocks;
    }

    public void endBlocks() { blocks.flush(); }

    public float texScale() { return theme.texScale; }

    public void endFrame() {
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDisable(GL20.GL_CULL_FACE);
        Gdx.gl.glActiveTexture(GL20.GL_TEXTURE0);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    @Override public void dispose() {
        plane.dispose();
        quads.dispose();
        blocks.dispose();
        material.dispose();
        boardShader.dispose();
        backShader.dispose();
        env.dispose();
        fx.dispose();
        grain.dispose();
    }
}
