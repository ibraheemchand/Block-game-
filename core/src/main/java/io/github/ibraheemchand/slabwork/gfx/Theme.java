package io.github.ibraheemchand.slabwork.gfx;

import com.badlogic.gdx.graphics.Color;
import io.github.ibraheemchand.slabwork.engine.ThemeId;

/** One material: geometry, colours and interface palette. */
public final class Theme {
    public final ThemeId id;
    public String title;
    public String blurb;
    /** Seven block colours. */
    public Color[] blocks;
    float bevel;
    float bump;
    float dome;
    float texScale;
    boolean faceted;
    Color slab, well, rim, envTint, backInner, backOuter;
    float gloss, boardBump, vein, emission;
    float patternScale, patternAmount, gridAmount;
    /** Strength of coloured light around blocks. */
    public float halo;
    public float shadow;
    /** Interface: text, secondary text, panel, raised surface, accent and text on the accent. */
    public Color ink, dim, panel, raised, accent, onAccent, gem;
    public boolean light;

    private Theme(ThemeId id) { this.id = id; }

    private static Color c(String hex) { return Color.valueOf(hex); }

    private static Color[] cs(String... hex) {
        Color[] out = new Color[hex.length];
        for (int i = 0; i < hex.length; i++) out[i] = c(hex[i]);
        return out;
    }

    public static Theme of(ThemeId id) {
        Theme t = new Theme(id);
        t.gem = c("FFE9A8");
        t.shadow = .62f;
        switch (id) {
            case WOOD -> {
                t.title = "Premium Wood";
                t.blurb = "Dyed veneers on a walnut board";
                t.blocks = cs("EBCFA0", "D08C46", "B4523A", "8A5A40", "5B938C", "839A58", "64799F");
                t.bevel = .075f; t.bump = .42f; t.dome = .10f; t.texScale = .30f;
                t.slab = c("7A4E33"); t.well = c("4A2E20"); t.rim = c("E2B871");
                t.envTint = c("FFF1DC"); t.gloss = 1.0f; t.boardBump = .35f;
                t.backInner = c("24463F"); t.backOuter = c("0B1A18");
                t.patternScale = .9f; t.patternAmount = .10f;
                t.ink = c("FBF3E4"); t.dim = c("A9BDB2"); t.panel = c("17302B"); t.raised = c("24453E");
                t.accent = c("E9B45F"); t.onAccent = c("2C1B0B");
            }
            case MARBLE -> {
                t.title = "Luxury Marble";
                t.blurb = "Polished stone with gold veins";
                t.blocks = cs("F6F2EC", "8C97A8", "B9574C", "3F8570", "D29E56", "4C68AC", "DDA6B0");
                t.bevel = .085f; t.bump = 0f; t.dome = .22f; t.texScale = .42f;
                t.slab = c("43524E"); t.well = c("232E2C"); t.rim = c("E0B25C");
                t.envTint = c("FFFFFF"); t.gloss = 1.6f; t.boardBump = 0; t.vein = .55f;
                t.backInner = c("EDE6DB"); t.backOuter = c("B9AD9C");
                t.patternScale = .05f; t.patternAmount = .22f;
                t.shadow = .50f; t.light = true;
                t.ink = c("2E2A2B"); t.dim = c("6E645B"); t.panel = c("FBF8F2"); t.raised = c("E9E1D4");
                t.accent = c("2F6B5B"); t.onAccent = c("FBF8F2"); t.gem = c("FFF6D8");
            }
            case METAL -> {
                t.title = "Dark Metallic";
                t.blurb = "Brushed alloys, machined edges";
                t.blocks = cs("F2C268", "E59A78", "D5DCE6", "6FA6E0", "A98BE0", "7FC2A0", "E0697A");
                t.bevel = .06f; t.bump = .55f; t.dome = .34f; t.texScale = .36f;
                t.slab = c("5A6270"); t.well = c("2B3038"); t.rim = c("F0A860");
                t.envTint = c("EAF1FF"); t.gloss = 2.6f; t.boardBump = .5f;
                t.backInner = c("2C323C"); t.backOuter = c("0E1014");
                t.patternScale = .10f; t.patternAmount = .5f;
                t.ink = c("F1F4F8"); t.dim = c("98A3B3"); t.panel = c("1D2129"); t.raised = c("2E343F");
                t.accent = c("F0A55A"); t.onAccent = c("241304");
            }
            case CRYSTAL -> {
                t.title = "Crystal Glass";
                t.blurb = "Cut gems that hold the light";
                t.blocks = cs("E8456B", "4C86F5", "2FC48D", "A35CF0", "F6B73C", "45CFE8", "F07FC8");
                t.bevel = .15f; t.bump = .22f; t.dome = .20f; t.texScale = .30f; t.faceted = true;
                t.slab = c("5B58A0"); t.well = c("2A2A63"); t.rim = c("C9D4FF");
                t.envTint = c("F4F6FF"); t.gloss = 2.6f; t.boardBump = .12f; t.vein = .10f;
                t.backInner = c("3A3788"); t.backOuter = c("0F0F33");
                t.patternScale = .07f; t.patternAmount = .30f;
                t.halo = .30f; t.shadow = .45f;
                t.ink = c("F5F4FF"); t.dim = c("ABABDC"); t.panel = c("201F55"); t.raised = c("34337C");
                t.accent = c("8FE3F5"); t.onAccent = c("0E1C40"); t.gem = c("FFFFFF");
            }
            case NEON -> {
                t.title = "Neon Cyber";
                t.blurb = "Smoked glass and live circuits";
                t.blocks = cs("FF3D7F", "20E3FF", "9BFF3C", "FFB020", "A35BFF", "3F7BFF", "FF6A3D");
                t.bevel = .095f; t.bump = .25f; t.dome = .12f; t.texScale = .5f;
                t.slab = c("1B1F33"); t.well = c("0B0D18"); t.rim = c("3E7BFF");
                t.envTint = c("BFD0FF"); t.gloss = 1.6f; t.boardBump = .1f; t.emission = .55f;
                t.backInner = c("131634"); t.backOuter = c("05060F");
                t.patternScale = .09f; t.patternAmount = .2f; t.gridAmount = .55f;
                t.halo = .75f; t.shadow = .35f;
                t.ink = c("EEF3FF"); t.dim = c("8590BE"); t.panel = c("10132A"); t.raised = c("1F2447");
                t.accent = c("26E0FF"); t.onAccent = c("03121C"); t.gem = c("FFFFFF");
            }
        }
        return t;
    }

    /** Main colour of the board. */
    public Color board() { return slab; }

    /** Colour that covers the screen between scenes. */
    public Color cover() { return backOuter; }

    String texture() { return "tex/" + id.name().toLowerCase(java.util.Locale.ROOT) + ".png"; }
}
