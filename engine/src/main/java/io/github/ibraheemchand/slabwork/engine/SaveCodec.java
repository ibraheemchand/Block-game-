package io.github.ibraheemchand.slabwork.engine;

import java.util.HashMap;
import java.util.Map;

/**
 * Text save format: key=value lines followed by a checksum. Any damage makes the decoder return
 * null, so a broken save can only ever cost the save, never crash the game.
 */
public final class SaveCodec {
    private static final int VERSION = 1;

    private SaveCodec() {}

    // ---- Session ------------------------------------------------------------------------------

    public static String encode(GameSession g) {
        Writer w = new Writer();
        w.put("mode", g.mode).put("day", g.day).put("rng", g.rng.state()).put("score", g.score)
                .put("streak", g.streak).put("since", g.movesSinceClear).put("bestStreak", g.bestStreak)
                .put("lines", g.linesCleared).put("pieces", g.piecesPlaced).put("biggest", g.biggestClear)
                .put("perfect", g.perfectClears).put("gemsTotal", g.gemsTotal).put("revived", g.revived)
                .put("mallets", g.malletsUsed).put("time", g.timeLeft).put("status", g.status);
        StringBuilder cells = new StringBuilder();
        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                int color = g.board.color(c, r);
                cells.append(color < 0 ? '.' : (char) ((g.board.isGem(c, r) ? 'A' : 'a') + color));
            }
        }
        w.put("board", cells);
        for (int i = 0; i < g.hand.length; i++) {
            Piece p = g.hand[i];
            w.put("hand" + i, p == null ? "-" : p.shape().id + ":" + p.color());
        }
        return w.finish();
    }

    public static GameSession decodeSession(String text) {
        Map<String, String> m = parse(text);
        if (m == null) return null;
        try {
            Board b = new Board();
            String cells = m.get("board");
            if (cells.length() != Board.CELLS) return null;
            for (int i = 0; i < Board.CELLS; i++) {
                char ch = cells.charAt(i);
                if (ch == '.') continue;
                boolean gem = ch < 'a';
                int color = ch - (gem ? 'A' : 'a');
                if (color < 0 || color >= GameSession.COLORS) return null;
                b.set(i % Board.SIZE, i / Board.SIZE, color, gem);
            }
            GameSession g = new GameSession(GameMode.valueOf(m.get("mode")), i(m, "day"), b,
                    new Rng(Long.parseLong(m.get("rng"))));
            g.score = i(m, "score");
            g.streak = i(m, "streak");
            g.movesSinceClear = i(m, "since");
            g.bestStreak = i(m, "bestStreak");
            g.linesCleared = i(m, "lines");
            g.piecesPlaced = i(m, "pieces");
            g.biggestClear = i(m, "biggest");
            g.perfectClears = i(m, "perfect");
            g.gemsTotal = i(m, "gemsTotal");
            g.revived = Boolean.parseBoolean(m.get("revived"));
            g.malletsUsed = i(m, "mallets");
            g.timeLeft = Double.parseDouble(m.get("time"));
            g.status = GameSession.Status.valueOf(m.get("status"));
            for (int k = 0; k < g.hand.length; k++) {
                String h = m.get("hand" + k);
                if (h.equals("-")) continue;
                String[] parts = h.split(":");
                g.hand[k] = new Piece(Shapes.byId(Integer.parseInt(parts[0])), Integer.parseInt(parts[1]));
            }
            return g;
        } catch (RuntimeException e) {
            return null;
        }
    }

    // ---- Profile ------------------------------------------------------------------------------

    public static String encode(Profile p) {
        Writer w = new Writer();
        w.put("xp", p.xp).put("totalScore", p.totalScore).put("totalLines", p.totalLines)
                .put("totalPieces", p.totalPieces).put("perfect", p.perfectClears).put("biggest", p.biggestClear)
                .put("bestStreak", p.bestStreak).put("play", p.playSeconds).put("mallets", p.mallets)
                .put("malletLines", p.malletLines).put("bestDaily", p.bestDailyStreak)
                .put("rewardStep", p.rewardStep).put("rewardDay", p.lastRewardDay).put("theme", p.theme)
                .put("tutorial", p.tutorialDone).put("sound", p.sound).put("music", p.music)
                .put("haptics", p.haptics).put("reduceMotion", p.reduceMotion).put("quality", p.quality);
        for (GameMode m : GameMode.values()) {
            w.put("best." + m, p.best[m.ordinal()]).put("games." + m, p.games[m.ordinal()]);
        }
        w.put("daily", join(p.dailyDone)).put("achievements", join(p.unlocked));
        return w.finish();
    }

    public static Profile decodeProfile(String text) {
        Map<String, String> m = parse(text);
        if (m == null) return null;
        try {
            Profile p = new Profile();
            p.xp = l(m, "xp");
            p.totalScore = l(m, "totalScore");
            p.totalLines = l(m, "totalLines");
            p.totalPieces = l(m, "totalPieces");
            p.perfectClears = l(m, "perfect");
            p.biggestClear = i(m, "biggest");
            p.bestStreak = i(m, "bestStreak");
            p.playSeconds = Double.parseDouble(m.get("play"));
            p.mallets = i(m, "mallets");
            p.malletLines = i(m, "malletLines");
            p.bestDailyStreak = i(m, "bestDaily");
            p.rewardStep = i(m, "rewardStep");
            p.lastRewardDay = i(m, "rewardDay");
            p.theme = ThemeId.valueOf(m.get("theme"));
            p.tutorialDone = Boolean.parseBoolean(m.get("tutorial"));
            p.sound = Boolean.parseBoolean(m.get("sound"));
            p.music = Boolean.parseBoolean(m.get("music"));
            p.haptics = Boolean.parseBoolean(m.get("haptics"));
            p.reduceMotion = Boolean.parseBoolean(m.get("reduceMotion"));
            p.quality = Profile.Quality.valueOf(m.get("quality"));
            for (GameMode g : GameMode.values()) {
                p.best[g.ordinal()] = l(m, "best." + g);
                p.games[g.ordinal()] = i(m, "games." + g);
            }
            for (String s : m.get("daily").split(",")) if (!s.isEmpty()) p.dailyDone.add(Integer.parseInt(s));
            for (String s : m.get("achievements").split(",")) if (!s.isEmpty()) p.unlocked.add(Achievement.valueOf(s));
            return p;
        } catch (RuntimeException e) {
            return null;
        }
    }

    // ---- Plumbing -----------------------------------------------------------------------------

    private static int i(Map<String, String> m, String k) { return Integer.parseInt(m.get(k)); }

    private static long l(Map<String, String> m, String k) { return Long.parseLong(m.get(k)); }

    private static String join(Iterable<?> items) {
        StringBuilder sb = new StringBuilder();
        for (Object o : items) sb.append(sb.length() == 0 ? "" : ",").append(o instanceof Enum<?> e ? e.name() : o);
        return sb.toString();
    }

    private static long checksum(String s) {
        long h = 0xcbf29ce484222325L;
        for (int i = 0; i < s.length(); i++) h = (h ^ s.charAt(i)) * 0x100000001b3L;
        return h;
    }

    private static Map<String, String> parse(String text) {
        if (text == null) return null;
        int cut = text.lastIndexOf("sum=");
        if (cut < 0 || !text.substring(cut + 4).trim().equals(Long.toHexString(checksum(text.substring(0, cut))))) {
            return null;
        }
        Map<String, String> m = new HashMap<>();
        for (String line : text.substring(0, cut).split("\n")) {
            int eq = line.indexOf('=');
            if (eq > 0) m.put(line.substring(0, eq), line.substring(eq + 1));
        }
        return String.valueOf(VERSION).equals(m.get("v")) ? m : null;
    }

    private static final class Writer {
        private final StringBuilder sb = new StringBuilder("v=" + VERSION + "\n");

        Writer put(String k, Object v) {
            sb.append(k).append('=').append(v).append('\n');
            return this;
        }

        String finish() { return sb + "sum=" + Long.toHexString(checksum(sb.toString())); }
    }
}
