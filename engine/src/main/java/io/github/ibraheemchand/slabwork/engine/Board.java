package io.github.ibraheemchand.slabwork.engine;

import java.util.Arrays;

/**
 * 8x8 board. Occupancy is a 64-bit mask (bit = row * 8 + col, row 0 at the top) so that the hand
 * generator can search thousands of placements per millisecond; colours and gems ride alongside.
 */
public final class Board {
    public static final int SIZE = 8;
    public static final int CELLS = SIZE * SIZE;
    private static final long ROW0 = 0xFFL;
    private static final long COL0 = 0x0101010101010101L;

    private long occupied;
    private long gems;
    private final byte[] colors = new byte[CELLS];

    public Board() { Arrays.fill(colors, (byte) -1); }

    public Board(Board other) {
        occupied = other.occupied;
        gems = other.gems;
        System.arraycopy(other.colors, 0, colors, 0, CELLS);
    }

    public static long bit(int col, int row) { return 1L << (row * SIZE + col); }

    public static long rowMask(int row) { return ROW0 << (row * SIZE); }

    public static long colMask(int col) { return COL0 << col; }

    public long occupied() { return occupied; }

    public long gems() { return gems; }

    public boolean isFilled(int col, int row) { return (occupied & bit(col, row)) != 0; }

    public boolean isGem(int col, int row) { return (gems & bit(col, row)) != 0; }

    /** Colour index, or -1 when empty. */
    public int color(int col, int row) { return colors[row * SIZE + col]; }

    public int filledCount() { return Long.bitCount(occupied); }

    public boolean isEmpty() { return occupied == 0; }

    public void set(int col, int row, int color, boolean gem) {
        occupied |= bit(col, row);
        colors[row * SIZE + col] = (byte) color;
        if (gem) gems |= bit(col, row); else gems &= ~bit(col, row);
    }

    public boolean canPlace(Shape s, int col, int row) {
        return s.inBounds(col, row) && (occupied & s.maskAt(col, row)) == 0;
    }

    public boolean fitsAnywhere(Shape s) { return fitsAnywhere(occupied, s); }

    public static boolean fitsAnywhere(long occ, Shape s) {
        for (int r = 0; r + s.height <= SIZE; r++) {
            for (int c = 0; c + s.width <= SIZE; c++) if ((occ & s.maskAt(c, r)) == 0) return true;
        }
        return false;
    }

    /** Cells belonging to complete rows and columns of the given occupancy. */
    public static long completedMask(long occ) {
        long m = 0;
        for (int i = 0; i < SIZE; i++) {
            if ((occ & rowMask(i)) == rowMask(i)) m |= rowMask(i);
            if ((occ & colMask(i)) == colMask(i)) m |= colMask(i);
        }
        return m;
    }

    /** Number of complete rows plus complete columns. */
    public static int completedLines(long occ) {
        int n = 0;
        for (int i = 0; i < SIZE; i++) {
            if ((occ & rowMask(i)) == rowMask(i)) n++;
            if ((occ & colMask(i)) == colMask(i)) n++;
        }
        return n;
    }

    /** Fills the shape's cells. Does not clear lines. */
    public void place(Shape s, int col, int row, int color) {
        if (!canPlace(s, col, row)) throw new IllegalArgumentException("illegal placement");
        for (int i = 0; i < s.size; i++) set(col + s.col(i), row + s.row(i), color, false);
    }

    /** Empties every cell in the mask and returns the mask of cells that were filled. */
    public long clear(long mask) {
        long hit = occupied & mask;
        occupied &= ~mask;
        gems &= ~mask;
        for (int i = 0; i < CELLS; i++) if ((mask >>> i & 1) != 0) colors[i] = -1;
        return hit;
    }
}
