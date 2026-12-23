package io.github.ibraheemchand.slabwork.engine;

import java.util.List;

/**
 * Deals three pieces at a time.
 *
 * <p>Fairness contract: when a hand is dealt there is always at least one order and set of
 * positions in which all three pieces can be placed. Difficulty changes which shapes are likely
 * and how much help the dealer gives, never that contract. The generator only ever sees the board
 * and the difficulty: it is not told the high score, ad state or session length.
 */
public final class HandGenerator {
    public static final int HAND = 3;
    private static final int ATTEMPTS = 24;
    private static final int[][] ORDERS = {{0, 1, 2}, {0, 2, 1}, {1, 0, 2}, {1, 2, 0}, {2, 0, 1}, {2, 1, 0}};

    private HandGenerator() {}

    /** Difficulty from 0 to 1, rising with the number of pieces placed and levelling off. */
    public static double difficulty(int piecesPlaced) {
        return 1 - Math.exp(-piecesPlaced / 110.0);
    }

    public static Shape[] deal(long occupied, double difficulty, Rng rng) {
        Shape[] best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        // An easier deal looks at more valid hands and keeps the most helpful one.
        int wanted = difficulty < 0.25 ? 4 : difficulty < 0.6 ? 2 : 1;
        for (int a = 0; a < ATTEMPTS && wanted > 0; a++) {
            Shape[] hand = {pick(difficulty, rng), pick(difficulty, rng), pick(difficulty, rng)};
            if (hand[0] == hand[1] && hand[1] == hand[2]) continue;
            if (!isSolvable(occupied, hand)) continue;
            wanted--;
            double s = helpfulness(occupied, hand);
            if (s > bestScore) {
                bestScore = s;
                best = hand;
            }
        }
        return best != null ? best : fallback(occupied, rng);
    }

    /**
     * Crowded board: start from three single cells, which always fit (a board between turns has a
     * gap in all eight rows), then upgrade each slot while the hand stays solvable.
     */
    private static Shape[] fallback(long occupied, Rng rng) {
        Shape[] hand = {Shapes.DOT, Shapes.DOT, Shapes.DOT};
        List<Shape> all = Shapes.ALL;
        for (int slot = 0; slot < HAND; slot++) {
            int start = rng.nextInt(all.size());
            Shape keep = hand[slot];
            for (int i = 0; i < all.size(); i++) {
                Shape s = all.get((start + i) % all.size());
                if (s.size <= keep.size || s.size > 4) continue;
                hand[slot] = s;
                if (isSolvable(occupied, hand)) { keep = s; break; }
            }
            hand[slot] = keep;
        }
        return hand;
    }

    private static Shape pick(double difficulty, Rng rng) {
        double total = 0;
        for (Shape s : Shapes.ALL) total += weight(s, difficulty);
        double roll = rng.nextDouble() * total;
        for (Shape s : Shapes.ALL) {
            roll -= weight(s, difficulty);
            if (roll < 0) return s;
        }
        return Shapes.ALL.get(Shapes.ALL.size() - 1);
    }

    static double weight(Shape s, double difficulty) {
        double easy = 1.35 - 0.95 * s.awkwardness;
        double hard = 0.45 + 0.95 * s.awkwardness;
        return s.weight * (easy + (hard - easy) * difficulty);
    }

    /** Lines the hand could complete right away, a cheap proxy for how generous it feels. */
    private static double helpfulness(long occ, Shape[] hand) {
        double score = 0;
        for (Shape s : hand) {
            int best = 0;
            for (int r = 0; r + s.height <= Board.SIZE; r++) {
                for (int c = 0; c + s.width <= Board.SIZE; c++) {
                    long m = s.maskAt(c, r);
                    if ((occ & m) == 0) best = Math.max(best, Board.completedLines(occ | m));
                }
            }
            score += best;
        }
        return score;
    }

    /** True if some order of the hand can be placed completely, counting line clears on the way. */
    public static boolean isSolvable(long occ, Shape... hand) {
        if (hand.length == 3) {
            for (int[] o : ORDERS) if (search(occ, hand, o, 0)) return true;
            return false;
        }
        if (hand.length == 2) return search(occ, hand, new int[]{0, 1}, 0) || search(occ, hand, new int[]{1, 0}, 0);
        return hand.length == 0 || Board.fitsAnywhere(occ, hand[0]);
    }

    private static boolean search(long occ, Shape[] hand, int[] order, int depth) {
        Shape s = hand[order[depth]];
        if (depth == order.length - 1) return Board.fitsAnywhere(occ, s);
        for (int r = 0; r + s.height <= Board.SIZE; r++) {
            for (int c = 0; c + s.width <= Board.SIZE; c++) {
                long m = s.maskAt(c, r);
                if ((occ & m) != 0) continue;
                long next = occ | m;
                next &= ~Board.completedMask(next);
                if (search(next, hand, order, depth + 1)) return true;
            }
        }
        return false;
    }
}
