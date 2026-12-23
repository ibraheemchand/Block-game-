package io.github.ibraheemchand.slabwork.engine;

/** Materials in unlock order. */
public enum ThemeId {
    WOOD(1), MARBLE(3), METAL(6), CRYSTAL(9), NEON(12);

    public final int unlockLevel;

    ThemeId(int unlockLevel) { this.unlockLevel = unlockLevel; }
}
