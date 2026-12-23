package io.github.ibraheemchand.slabwork.engine;

/** One run of any mode. Contains every rule; the view only calls methods and reads state. */
public final class GameSession {
    public enum Status { PLAYING, STUCK, WON, OVER }

    public static final int COLORS = 7;
    public static final double TIMED_SECONDS = 120;
    public static final double SECONDS_PER_LINE = 3;

    final GameMode mode;
    /** Epoch day of a daily puzzle, 0 otherwise. */
    final int day;
    final Board board;
    final Piece[] hand = new Piece[HandGenerator.HAND];
    final Rng rng;
    int score;
    int streak;
    int movesSinceClear;
    int bestStreak;
    int linesCleared;
    int piecesPlaced;
    int biggestClear;
    int perfectClears;
    int gemsTotal;
    boolean revived;
    int malletsUsed;
    double timeLeft;
    Status status = Status.PLAYING;

    GameSession(GameMode mode, int day, Board board, Rng rng) {
        this.mode = mode;
        this.day = day;
        this.board = board;
        this.rng = rng;
    }

    public static GameSession classic(long seed) { return start(GameMode.CLASSIC, 0, new Board(), seed); }

    public static GameSession timed(long seed) {
        GameSession g = start(GameMode.TIMED, 0, new Board(), seed);
        g.timeLeft = TIMED_SECONDS;
        return g;
    }

    public static GameSession daily(int epochDay) { return daily(epochDay, DailyPuzzle.seed(epochDay)); }

    static GameSession daily(int epochDay, long seed) {
        GameSession g = start(GameMode.DAILY, epochDay, DailyPuzzle.board(epochDay, seed), seed);
        g.gemsTotal = Long.bitCount(g.board.gems());
        return g;
    }

    private static GameSession start(GameMode mode, int day, Board board, long seed) {
        GameSession g = new GameSession(mode, day, board, new Rng(seed));
        g.deal();
        return g;
    }

    private double difficulty() {
        return switch (mode) {
            case CLASSIC -> HandGenerator.difficulty(piecesPlaced);
            case TIMED -> 0.15;
            case DAILY -> 0.3;
        };
    }

    private void deal() {
        Shape[] shapes = HandGenerator.deal(board.occupied(), difficulty(), rng);
        int first = rng.nextInt(COLORS);
        int step = 1 + rng.nextInt(3);
        for (int i = 0; i < hand.length; i++) {
            // Distinct colours inside a hand keep the pieces easy to tell apart.
            hand[i] = new Piece(shapes[i], (first + i * step) % COLORS);
        }
    }

    public boolean canPlace(int slot, int col, int row) {
        return status == Status.PLAYING && hand[slot] != null && board.canPlace(hand[slot].shape(), col, row);
    }

    /** Cells that would clear if the piece were dropped here, for the drag preview. */
    public long previewClear(int slot, int col, int row) {
        if (!canPlace(slot, col, row)) return 0;
        return Board.completedMask(board.occupied() | hand[slot].shape().maskAt(col, row));
    }

    public MoveResult place(int slot, int col, int row) {
        if (!canPlace(slot, col, row)) throw new IllegalStateException("illegal move");
        Piece p = hand[slot];
        hand[slot] = null;
        long placed = p.shape().maskAt(col, row);
        board.place(p.shape(), col, row, p.color());
        piecesPlaced++;
        int points = Scoring.placement(p.shape());

        int lines = Board.completedLines(board.occupied());
        long mask = Board.completedMask(board.occupied());
        byte[] colors = colorsOf(mask);
        long gems = board.gems() & mask;
        boolean perfect = false;
        double gained = 0;
        if (lines > 0) {
            board.clear(mask);
            streak++;
            movesSinceClear = 0;
            bestStreak = Math.max(bestStreak, streak);
            linesCleared += lines;
            biggestClear = Math.max(biggestClear, lines);
            points += Scoring.clear(lines, streak);
            perfect = board.isEmpty();
            if (perfect) {
                points += Scoring.PERFECT_CLEAR;
                perfectClears++;
            }
            if (mode == GameMode.TIMED) {
                gained = Math.min(SECONDS_PER_LINE * lines, TIMED_SECONDS - timeLeft);
                timeLeft += gained;
            }
        } else if (++movesSinceClear > Scoring.STREAK_GRACE) {
            streak = 0;
        }
        score += points;

        boolean won = mode == GameMode.DAILY && board.gems() == 0;
        boolean newHand = !won && handEmpty();
        if (newHand) deal();
        if (won) status = Status.WON;
        else refreshStuck();
        return new MoveResult(points, lines, streak, placed, mask, colors, gems, perfect, newHand, gained);
    }

    private byte[] colorsOf(long mask) {
        byte[] out = new byte[Board.CELLS];
        for (int i = 0; i < Board.CELLS; i++) {
            out[i] = (mask >>> i & 1) != 0 ? (byte) board.color(i % Board.SIZE, i / Board.SIZE) : -1;
        }
        return out;
    }

    private boolean handEmpty() {
        for (Piece p : hand) if (p != null) return false;
        return true;
    }

    public boolean hasLegalMove() {
        for (Piece p : hand) if (p != null && board.fitsAnywhere(p.shape())) return true;
        return false;
    }

    private void refreshStuck() { status = hasLegalMove() ? Status.PLAYING : Status.STUCK; }

    /** Counts down a timed game. Returns true on the tick that ends it. */
    public boolean tick(double seconds) {
        if (mode != GameMode.TIMED || status != Status.PLAYING) return false;
        timeLeft = Math.max(0, timeLeft - seconds);
        if (timeLeft > 0) return false;
        status = Status.OVER;
        return true;
    }

    // ---- Mallet and second chance -------------------------------------------------------------

    public static long malletMask(int col, int row) {
        long m = 0;
        for (int r = Math.max(0, row - 1); r <= Math.min(Board.SIZE - 1, row + 1); r++) {
            for (int c = Math.max(0, col - 1); c <= Math.min(Board.SIZE - 1, col + 1); c++) m |= Board.bit(c, r);
        }
        return m;
    }

    public boolean malletAllowed() {
        return mode == GameMode.CLASSIC && (status == Status.PLAYING || status == Status.STUCK);
    }

    /** Removes a 3x3 area. Scores nothing, so it can rescue a run but never inflate it. */
    public MoveResult mallet(int col, int row) {
        long mask = malletMask(col, row) & board.occupied();
        if (!malletAllowed() || mask == 0) throw new IllegalStateException("nothing to mallet");
        malletsUsed++;
        return remove(mask);
    }

    public boolean canRevive() { return mode == GameMode.CLASSIC && status == Status.STUCK && !revived; }

    /** One second chance per run: opens the two fullest rows and columns and deals a new hand. */
    public MoveResult revive() {
        if (!canRevive()) throw new IllegalStateException("cannot revive");
        revived = true;
        long mask = 0;
        for (int k = 0; k < 2; k++) {
            mask |= fullest(true, mask) | fullest(false, mask);
        }
        mask &= board.occupied();
        MoveResult r = remove(mask);
        deal();
        status = Status.PLAYING;
        return new MoveResult(0, 0, r.streak(), 0, r.clearedMask(), r.clearedColors(), 0, false, true, 0);
    }

    private long fullest(boolean rows, long taken) {
        long best = 0;
        int most = -1;
        for (int i = 0; i < Board.SIZE; i++) {
            long line = rows ? Board.rowMask(i) : Board.colMask(i);
            if ((line & ~taken) == 0 || (taken & line) == line) continue;
            int n = Long.bitCount(board.occupied() & line & ~taken);
            if (n > most) {
                most = n;
                best = line;
            }
        }
        return best;
    }

    private MoveResult remove(long mask) {
        byte[] colors = colorsOf(mask);
        board.clear(mask);
        refreshStuck();
        return new MoveResult(0, 0, streak, 0, mask, colors, 0, false, false, 0);
    }

    /** Ends a run that is stuck, or that the player abandons. */
    public void finish() { if (status != Status.WON) status = Status.OVER; }

    // ---- Read access --------------------------------------------------------------------------

    public GameMode mode() { return mode; }
    public int day() { return day; }
    public Board board() { return board; }
    public Piece piece(int slot) { return hand[slot]; }
    public int score() { return score; }
    public int streak() { return streak; }
    /** Placements left before the streak lapses. */
    public int streakMovesLeft() { return streak == 0 ? 0 : Scoring.STREAK_GRACE + 1 - movesSinceClear; }
    public int bestStreak() { return bestStreak; }
    public int linesCleared() { return linesCleared; }
    public int piecesPlaced() { return piecesPlaced; }
    public int biggestClear() { return biggestClear; }
    public int perfectClears() { return perfectClears; }
    public int gemsTotal() { return gemsTotal; }
    public int gemsLeft() { return Long.bitCount(board.gems()); }
    public boolean revived() { return revived; }
    public int malletsUsed() { return malletsUsed; }
    public double timeLeft() { return timeLeft; }
    public Status status() { return status; }
}
