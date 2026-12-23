package io.github.ibraheemchand.slabwork.engine;

/** SplitMix64. Small, serialisable as one long, and identical on every device. */
public final class Rng {
    private long state;

    public Rng(long seed) { state = seed; }

    public long state() { return state; }

    public long nextLong() {
        state += 0x9E3779B97F4A7C15L;
        long z = state;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    /** Uniform in [0, bound). The bias is below 2^-31 for the small bounds used here. */
    public int nextInt(int bound) {
        if (bound <= 0) throw new IllegalArgumentException("bound must be positive");
        return (int) ((nextLong() >>> 33) * bound >>> 31);
    }

    public double nextDouble() { return (nextLong() >>> 11) * 0x1.0p-53; }
}
