package io.github.ibraheemchand.slabwork.engine;

/** An immutable polyomino in one fixed orientation. Row 0 is the top row. */
public final class Shape {
    public final int id;
    public final int width;
    public final int height;
    public final int size;
    /** Cell offsets as {col, row} pairs, reading order. */
    private final int[] cols;
    private final int[] rows;
    /** Mask with the shape in the top-left corner of the board. */
    private final long baseMask;
    /** How awkward the shape is to place, 0 (trivial) to 1. */
    public final double awkwardness;
    /** Relative frequency before difficulty is applied. */
    public final double weight;

    Shape(int id, double weight, double awkwardness, String... art) {
        this.id = id;
        this.weight = weight;
        this.awkwardness = awkwardness;
        this.height = art.length;
        this.width = art[0].length();
        int n = 0;
        for (String line : art) for (char c : line.toCharArray()) if (c == '#') n++;
        size = n;
        cols = new int[n];
        rows = new int[n];
        long mask = 0;
        int i = 0;
        for (int r = 0; r < height; r++) {
            for (int c = 0; c < width; c++) {
                if (art[r].charAt(c) != '#') continue;
                cols[i] = c;
                rows[i++] = r;
                mask |= Board.bit(c, r);
            }
        }
        baseMask = mask;
    }

    public int col(int i) { return cols[i]; }

    public int row(int i) { return rows[i]; }

    /** True if the shape lies entirely on the board when its top-left corner is at (col, row). */
    public boolean inBounds(int col, int row) {
        return col >= 0 && row >= 0 && col + width <= Board.SIZE && row + height <= Board.SIZE;
    }

    /** Occupancy mask with the top-left corner at (col, row). Caller checks bounds. */
    public long maskAt(int col, int row) { return baseMask << (row * Board.SIZE + col); }
}
