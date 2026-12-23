package io.github.ibraheemchand.slabwork.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** The complete piece catalogue. Ids are stable because saved games refer to them. */
public final class Shapes {
    public static final List<Shape> ALL;
    public static final Shape DOT;

    static {
        List<Shape> out = new ArrayList<>();
        add(out, 2.0, 0.00, "#");
        add(out, 5.0, 0.05, "##");
        add(out, 6.0, 0.15, "###");
        add(out, 5.0, 0.35, "####");
        add(out, 3.4, 0.65, "#####");
        add(out, 5.0, 0.15, "##", "#.");
        add(out, 6.0, 0.20, "##", "##");
        add(out, 5.0, 0.45, "###", "###");
        add(out, 4.0, 0.95, "###", "###", "###");
        add(out, 7.0, 0.40, "###", "#..");
        add(out, 7.0, 0.40, "###", "..#");
        add(out, 5.0, 0.45, "###", ".#.");
        add(out, 3.0, 0.60, "##.", ".##");
        add(out, 3.0, 0.60, ".##", "##.");
        add(out, 5.0, 0.80, "###", "#..", "#..");
        add(out, 1.0, 0.70, "#.", ".#");
        ALL = Collections.unmodifiableList(out);
        DOT = ALL.get(0);
    }

    private Shapes() {}

    public static Shape byId(int id) {
        if (id < 0 || id >= ALL.size()) throw new IllegalArgumentException("unknown shape " + id);
        return ALL.get(id);
    }

    /** Adds every distinct rotation, sharing the family weight between them. */
    private static void add(List<Shape> out, double familyWeight, double awkward, String... art) {
        Set<List<String>> rotations = new LinkedHashSet<>();
        List<String> cur = List.of(art);
        for (int i = 0; i < 4; i++) {
            rotations.add(cur);
            cur = rotate(cur);
        }
        for (List<String> r : rotations) {
            out.add(new Shape(out.size(), familyWeight / rotations.size(), awkward, r.toArray(new String[0])));
        }
    }

    private static List<String> rotate(List<String> a) {
        List<String> out = new ArrayList<>();
        for (int c = 0; c < a.get(0).length(); c++) {
            StringBuilder sb = new StringBuilder();
            for (int r = a.size() - 1; r >= 0; r--) sb.append(a.get(r).charAt(c));
            out.add(sb.toString());
        }
        return List.copyOf(out);
    }
}
