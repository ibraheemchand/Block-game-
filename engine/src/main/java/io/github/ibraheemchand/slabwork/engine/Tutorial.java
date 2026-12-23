package io.github.ibraheemchand.slabwork.engine;

/** Two prepared positions that teach clearing. Each has exactly one piece and one clearing move. */
public final class Tutorial {
    public static final int STEPS = 2;
    private static final String[][] BOARDS = {
        {"........", "........", "........", "........", "........", "aaabb...", "........", "........"},
        {"......c.", "......c.", "......c.", "......c.", "......c.", "aadd....", "......f.", "......f."},
    };
    /** Top-left corner of the intended placement, {col, row}. */
    private static final int[][] TARGET = {{5, 5}, {4, 5}};

    private Tutorial() {}

    public static GameSession step(int i) {
        Board b = new Board();
        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                char ch = BOARDS[i][r].charAt(c);
                if (ch != '.') b.set(c, r, ch - 'a', false);
            }
        }
        GameSession g = new GameSession(GameMode.CLASSIC, 0, b, new Rng(i));
        for (Shape s : Shapes.ALL) if (s.height == 1 && s.width == 3 + i) g.hand[1] = new Piece(s, i == 0 ? 4 : 1);
        return g;
    }

    public static int[] target(int i) { return TARGET[i].clone(); }
}
