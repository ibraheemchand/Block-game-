package io.github.ibraheemchand.slabwork.engine;

/**
 * Greedy one-move-ahead player. Used to prove that a daily puzzle can be won before it is served,
 * and by the tests to measure difficulty.
 */
public final class Solver {
    private Solver() {}

    /** Plays the session to its end with the best move found each time. */
    static boolean wins(GameSession g, int maxPieces) {
        Rng unused = new Rng(0);
        while (g.status() == GameSession.Status.PLAYING && g.piecesPlaced() < maxPieces) {
            if (!move(g, unused, 0)) break;
        }
        return g.status() == GameSession.Status.WON;
    }

    /** noise 0 always takes the best move found; larger values blunder more. */
    public static boolean move(GameSession g, Rng rng, double noise) {
        int[] m = choose(g, rng, noise);
        if (m == null) return false;
        g.place(m[0], m[1], m[2]);
        return true;
    }

    /** The move it would make as {slot, col, row}, or null when stuck. */
    public static int[] choose(GameSession g, Rng rng, double noise) {
        double best = Double.NEGATIVE_INFINITY;
        int bs = -1, bc = 0, br = 0;
        for (int s = 0; s < 3; s++) {
            if (g.piece(s) == null) continue;
            for (int r = 0; r < 8; r++) for (int c = 0; c < 8; c++) {
                if (!g.canPlace(s, c, r)) continue;
                double v = value(g, s, c, r) + noise * rng.nextDouble();
                if (v > best) { best = v; bs = s; bc = c; br = r; }
            }
        }
        return bs < 0 ? null : new int[]{bs, bc, br};
    }

    private static double value(GameSession g, int s, int c, int r) {
        long occ = g.board().occupied() | g.piece(s).shape().maskAt(c, r);
        int lines = Board.completedLines(occ);
        long done = Board.completedMask(occ);
        int gems = Long.bitCount(done & g.board().gems());
        occ &= ~done;
        // Count empty/filled borders: a smooth board has few of them.
        int edges = 0;
        for (int i = 0; i < 64; i++) {
            boolean f = (occ >>> i & 1) != 0;
            if (i % 8 < 7 && f != ((occ >>> (i + 1) & 1) != 0)) edges++;
            if (i < 56 && f != ((occ >>> (i + 8) & 1) != 0)) edges++;
            if (f && (i % 8 == 0 || i % 8 == 7)) edges--;
            if (f && (i < 8 || i >= 56)) edges--;
        }
        double focus = 0;
        long gemsLeft = g.board().gems() & occ;
        if (gemsLeft != 0) {
            // Work towards lines that hold gems, as any player of the daily puzzle would.
            for (int i = 0; i < 8; i++) {
                for (long line : new long[]{Board.rowMask(i), Board.colMask(i)}) {
                    int n = Long.bitCount(occ & line);
                    if ((gemsLeft & line) != 0) focus += n * n * 0.06;
                }
            }
        }
        return focus + lines * 12 + gems * 10 - edges;
    }
}
