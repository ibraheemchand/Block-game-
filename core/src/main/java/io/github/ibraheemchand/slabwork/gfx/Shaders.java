package io.github.ibraheemchand.slabwork.gfx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;

/** GLSL sources. Written for GLSL ES 1.00 so that they run on every Android GPU still in use. */
final class Shaders {
    static final String PRECISION = "#ifdef GL_ES\n#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n"
            + "#else\nprecision mediump float;\n#endif\n#endif\n";

    /** Colours are lit in linear light (gamma 2 is close enough) and compressed at the end. */
    private static final String COMMON = """
            const vec3 L = vec3(-0.451, 0.531, 0.717);
            float env(sampler2D m, vec3 r, float blur) {
                float e = texture2D(m, r.xy / (2.0 * sqrt(max(2.0 + 2.0 * r.z, 0.02))) * vec2(1.0, -1.0) + 0.5, blur).r;
                return e * e * 4.0;
            }
            vec3 film(vec3 c) {
                c *= 0.92;
                c = (c * (2.51 * c + 0.03)) / (c * (2.43 * c + 0.59) + 0.14);
                return sqrt(clamp(c, 0.0, 1.0));
            }
            """;

    static final String BLOCK_VERT = """
            attribute vec3 a_position;
            attribute vec3 a_normal;
            attribute float a_index;
            uniform mat4 u_pv;
            uniform vec4 u_pos[INSTANCES];
            uniform vec4 u_rot[INSTANCES];
            uniform vec4 u_col[INSTANCES];
            uniform vec4 u_var[INSTANCES];
            uniform float u_half;
            uniform float u_texScale;
            varying vec3 v_world;
            varying vec3 v_normal;
            varying vec3 v_local;
            varying vec2 v_uv;
            varying vec4 v_col;
            varying float v_flash;
            vec3 turn(vec4 q, vec3 v) { return v + 2.0 * cross(q.xyz, cross(q.xyz, v) + q.w * v); }
            void main() {
                int i = int(a_index + 0.5);
                vec4 p = u_pos[i];
                vec4 q = u_rot[i];
                vec4 var = u_var[i];
                v_local = a_position;
                v_world = p.xyz + turn(q, a_position * p.w);
                v_normal = turn(q, a_normal);
                v_uv = (a_position.xy + a_normal.xy * (u_half - a_position.z)) * u_texScale + var.xy;
                v_col = u_col[i];
                v_flash = var.z;
                gl_Position = u_pv * vec4(v_world, 1.0);
            }
            """;

    static final String BLOCK_FRAG = COMMON + """
            varying vec3 v_world;
            varying vec3 v_normal;
            varying vec3 v_local;
            varying vec2 v_uv;
            varying vec4 v_col;
            varying float v_flash;
            uniform vec3 u_eye;
            uniform sampler2D u_mat;
            uniform sampler2D u_env;
            uniform vec3 u_envTint;
            uniform float u_half;
            void main() {
                vec4 t = texture2D(u_mat, v_uv);
                vec3 n = normalize(v_normal);
                vec3 tx = normalize(cross(vec3(0.001, 1.0, 0.001), n) + vec3(0.0001, 0.0, 0.0));
                vec3 ty = cross(n, tx);
                vec2 b = (t.ba * 2.0 - 1.0) * BUMP;
                // Tops are very slightly domed, so that every block catches its own gradient of light.
                float topness = smoothstep(0.7, 1.0, n.z);
                n = normalize(n + tx * b.x + ty * b.y + vec3(v_local.xy * DOME * topness, 0.0));
                vec3 v = normalize(u_eye - v_world);
                float nv = max(dot(n, v), 0.0);
                float fres = pow(1.0 - nv, 5.0);
                vec3 r = reflect(-v, n);
                float diff = max(dot(n, L), 0.0);
                float sky = 0.5 + 0.5 * n.y * 0.6 + 0.2 * n.z;
                // Darken towards the board: neighbours and the well block the light there.
                float ao = mix(0.50, 1.0, smoothstep(-u_half, u_half * 0.6, v_local.z));
                float lift = clamp(v_world.z * 0.05, 0.0, 0.2);
                vec3 base = v_col.rgb * v_col.rgb;
                vec2 q = abs(v_local.xy);
                float d = max(q.x, q.y);
                vec3 c;
            #ifdef WOOD
                vec3 dark = base * (0.30 + 0.45 * v_col.rgb);
                c = mix(dark, base * 1.12, t.r);
                c *= 1.0 - 0.45 * t.g;
                c *= (diff * 1.05 + sky * 0.42) * ao;
                float g = env(u_env, r, 1.6);
                c += u_envTint * g * (0.055 + 0.16 * (1.0 - topness) + 0.55 * fres) * ao * (1.0 - 0.5 * t.g);
            #endif
            #ifdef MARBLE
                c = mix(base * 0.62, base * 1.12, smoothstep(0.45, 0.95, t.r));
                vec3 gold = vec3(0.90, 0.60, 0.22);
                float g = env(u_env, r, 0.4);
                c *= (diff * 0.90 + sky * 0.45) * ao;
                c = mix(c, gold * (0.25 + 0.75 * diff + g * 0.9) * ao, t.g * 0.92);
                c += u_envTint * g * (0.10 + 0.22 * (1.0 - topness) + 0.9 * fres) * ao;
            #endif
            #ifdef METAL
                float g = env(u_env, r, 2.0);
                float g2 = env(u_env, normalize(r + tx * 0.25), 3.2);
                vec3 f = base + (1.0 - base) * fres;
                float sweep = dot(v_local.xy, vec2(-0.55, 0.85));
                c = f * (g * 1.05 + g2 * 0.55 + diff * 0.16 + 0.10 + 0.34 * smoothstep(-0.45, 0.55, sweep)
                        + 0.30 * exp(-pow((sweep - 0.16) * 6.0, 2.0)) * topness) * (0.68 + 0.55 * t.r) * ao;
                c += f * t.g * 0.18 * diff;
                c += u_envTint * f * smoothstep(0.36, 0.44, d) * smoothstep(0.5, 0.46, d) * 0.10;
            #endif
            #ifdef CRYSTAL
                // Light enters at the lit side and pools at the far side, which is what sells glass.
                float far = 0.5 + dot(v_local.xy, vec2(0.62, -0.78));
                vec2 par = v.xy / max(v.z, 0.3) * 0.16;
                vec4 deep = texture2D(u_mat, v_uv * 1.35 - par);
                float facet = deep.r * deep.r;
                vec3 body = base * (0.10 + 0.62 * far * far + 0.62 * facet);
                body += sqrt(base) * pow(clamp(far, 0.0, 1.0), 5.0) * 0.55;
                float g = env(u_env, r, 0.0);
                float inner = env(u_env, normalize(r + vec3(deep.ba - 0.5, 0.0) * 2.4), 0.5);
                c = body * (0.55 + 0.65 * diff) * mix(0.65, 1.0, ao) + sqrt(base) * inner * 0.20;
                c += u_envTint * g * (0.13 + 0.30 * (1.0 - topness) + 0.9 * fres);
                // The rim of the table facet catches a hard line of light on the lit side.
                float rim = smoothstep(0.022, 0.0, abs(d - TABLE)) * topness;
                c += u_envTint * rim * (0.16 + 0.55 * smoothstep(0.1, -0.5, dot(v_local.xy, vec2(0.62, -0.78))));
            #endif
            #ifdef NEON
                float g = env(u_env, r, 0.6);
                float edge = smoothstep(0.335, 0.375, d) * smoothstep(0.445, 0.40, d);
                float top = smoothstep(0.2, 0.9, n.z);
                float core = exp(-dot(v_local.xy, v_local.xy) * 9.0);
                c = vec3(0.010, 0.012, 0.020) + base * 0.10 * (diff + 0.4);
                c += (base * 2.6 + 0.16) * edge * top + base * (0.0 + t.g * 0.42 * top + core * 0.16 * top);
                c += base * (1.0 - top) * 0.34 * ao;
                c += u_envTint * g * (0.05 + 0.7 * fres);
            #endif
                c += base * v_col.a * (0.55 + 0.45 * n.z) + vec3(v_col.a * 0.06);
                c = film(c * (1.0 + lift));
                c = mix(c, vec3(1.0), v_flash);
                gl_FragColor = vec4(c, 1.0);
            }
            """;

    static final String BOARD_VERT = """
            attribute vec3 a_position;
            uniform mat4 u_pv;
            varying vec2 v_p;
            void main() {
                v_p = a_position.xy;
                gl_Position = u_pv * vec4(a_position, 1.0);
            }
            """;

    static final String BOARD_FRAG = COMMON + """
            varying vec2 v_p;
            uniform vec3 u_eye;
            uniform sampler2D u_mat;
            uniform sampler2D u_env;
            uniform vec3 u_envTint;
            uniform vec3 u_slab;
            uniform vec3 u_well;
            uniform vec3 u_rim;
            uniform vec4 u_look;    // gloss, bump, vein, rim emission
            uniform vec2 u_cells;   // half extent of the recessed grid
            uniform float u_alpha;
            uniform float u_dim;
            float box(vec2 p, vec2 h, float r) {
                vec2 q = abs(p) - h + r;
                return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
            }
            void main() {
                vec2 size = u_cells + 0.42;
                float outer = box(v_p, size, 0.42);
                float inner = box(v_p, u_cells + 0.10, 0.16);
                float aa = 0.012;
                float cover = 1.0 - smoothstep(-aa, aa, outer);
                vec4 t = texture2D(u_mat, v_p * 0.17 + 0.31);
                vec2 b = (t.ba * 2.0 - 1.0) * u_look.y;
                vec3 n = vec3(b, 1.0);
                // Frame: round over at the outside, step down at the inside.
                float e = 0.02;
                vec2 go = vec2(box(v_p + vec2(e, 0.0), size, 0.42), box(v_p + vec2(0.0, e), size, 0.42)) - outer;
                vec2 gi = vec2(box(v_p + vec2(e, 0.0), u_cells + 0.10, 0.16), box(v_p + vec2(0.0, e), u_cells + 0.10, 0.16)) - inner;
                n.xy += go / e * smoothstep(-0.10, 0.0, outer) * 1.3;
                n.xy -= gi / e * smoothstep(0.055, 0.0, abs(inner - 0.03)) * 0.9;
                vec3 col = u_slab * u_slab;
                float frame = smoothstep(-0.01, 0.03, inner);
                float shade = mix(0.80, 1.0, frame);
                shade *= mix(1.0, 0.62, (1.0 - frame) * smoothstep(-0.30, 0.02, box(v_p - vec2(-0.12, 0.14), u_cells + 0.10, 0.16)));
                float gloss = u_look.x;
                float well = 0.0;
                if (inner < 0.0) {
                    vec2 p = fract(v_p + u_cells) - 0.5;
                    float w = box(p, vec2(0.462), 0.10);
                    float w2 = box(p - vec2(0.055, -0.065), vec2(0.462), 0.12);
                    vec2 gw = vec2(box(p + vec2(e, 0.0), vec2(0.462), 0.10), box(p + vec2(0.0, e), vec2(0.462), 0.10)) - w;
                    well = 1.0 - smoothstep(-aa, aa, w);
                    n.xy -= gw / e * smoothstep(-0.05, -0.01, w) * smoothstep(0.02, 0.0, w) * 1.1;
                    col = mix(col, u_well * u_well, well);
                    shade *= mix(1.0, mix(0.98, 0.34, smoothstep(-0.13, 0.02, w2)), well);
                    gloss *= mix(1.0, 0.45, well);
                }
                n = normalize(n);
                vec3 v = normalize(u_eye - vec3(v_p, 0.0));
                vec3 r = reflect(-v, n);
                float diff = max(dot(n, L), 0.0);
                col *= mix(0.55, 1.18, t.r);
                col = mix(col, u_rim * u_rim, t.g * u_look.z);
                float g = env(u_env, r, 1.2);
                vec3 c = col * (diff * 0.95 + 0.42) * shade;
                c += u_envTint * g * gloss * (0.05 + 0.5 * pow(1.0 - max(dot(n, v), 0.0), 5.0)) * shade;
                // Thin inlaid line around the grid.
                float line = smoothstep(0.026, 0.012, abs(inner - 0.155));
                c = mix(c, u_rim * u_rim * (0.35 + 0.6 * diff + g * 0.7), line);
                c += u_rim * u_rim * u_look.w * (line * 1.6 + exp(-abs(inner - 0.155) * 16.0) * 0.35
                        + (1.0 - well) * (1.0 - frame) * 0.20);
                gl_FragColor = vec4(film(c) * u_dim, cover * u_alpha);
            }
            """;

    static final String BACK_VERT = """
            attribute vec3 a_position;
            varying vec2 v_p;
            void main() {
                v_p = a_position.xy;
                gl_Position = vec4(a_position.xy, 0.999, 1.0);
            }
            """;

    static final String BACK_FRAG = """
            varying vec2 v_p;
            uniform vec3 u_inner;
            uniform vec3 u_outer;
            uniform vec2 u_size;    // in world units
            uniform vec4 u_pattern; // material scale, material amount, grid amount, unused
            uniform vec2 u_light;
            uniform sampler2D u_mat;
            uniform sampler2D u_grain;
            void main() {
                vec2 w = v_p * u_size;
                float d = length((w - u_light) * vec2(1.0, 0.72)) / 11.0;
                vec3 c = mix(u_inner, u_outer, smoothstep(0.0, 1.0, d));
                vec4 t = texture2D(u_mat, w * u_pattern.x);
                c *= 1.0 + (t.r - 0.6) * u_pattern.y;
                vec2 g = abs(fract(w) - 0.5);
                c += u_inner * u_pattern.z * smoothstep(0.485, 0.5, max(g.x, g.y)) * (1.0 - d);
                float n = texture2D(u_grain, gl_FragCoord.xy / 128.0).r - 0.5;
                gl_FragColor = vec4(c + n * 0.016, 1.0);
            }
            """;

    static final String QUAD_VERT = """
            attribute vec3 a_position;
            attribute vec4 a_color;
            attribute vec2 a_texCoord0;
            uniform mat4 u_pv;
            varying vec4 v_col;
            varying vec2 v_uv;
            void main() {
                v_col = a_color;
                v_uv = a_texCoord0;
                gl_Position = u_pv * vec4(a_position, 1.0);
            }
            """;

    static final String QUAD_FRAG = """
            varying vec4 v_col;
            varying vec2 v_uv;
            uniform sampler2D u_tex;
            void main() { gl_FragColor = vec4(v_col.rgb, v_col.a * texture2D(u_tex, v_uv).a); }
            """;

    private Shaders() {}

    static ShaderProgram compile(String vert, String frag, String defines) {
        ShaderProgram.pedantic = false;
        ShaderProgram p = new ShaderProgram(PRECISION.replace("mediump", "highp") + defines + vert, PRECISION + defines + frag);
        if (!p.isCompiled()) throw new IllegalStateException("shader: " + p.getLog());
        if (!p.getLog().isBlank()) Gdx.app.debug("shader", p.getLog());
        return p;
    }
}
