package io.github.ibraheemchand.slabwork.engine;

/** Calendar arithmetic without java.time, which old Android versions lack. */
public final class Dates {
    private static final long DAY_MS = 86_400_000L;

    private Dates() {}

    public static int epochDay(long utcMillis, int zoneOffsetMillis) {
        return (int) Math.floorDiv(utcMillis + zoneOffsetMillis, DAY_MS);
    }

    /** {year, month 1-12, day 1-31}, proleptic Gregorian (Hinnant's algorithm). */
    public static int[] civil(int epochDay) {
        int z = epochDay + 719468;
        int era = Math.floorDiv(z, 146097);
        int doe = z - era * 146097;
        int yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365;
        int doy = doe - (365 * yoe + yoe / 4 - yoe / 100);
        int mp = (5 * doy + 2) / 153;
        int d = doy - (153 * mp + 2) / 5 + 1;
        int m = mp < 10 ? mp + 3 : mp - 9;
        return new int[]{yoe + era * 400 + (m <= 2 ? 1 : 0), m, d};
    }

    public static int epochDay(int year, int month, int day) {
        int y = month <= 2 ? year - 1 : year;
        int era = Math.floorDiv(y, 400);
        int yoe = y - era * 400;
        int doy = (153 * (month > 2 ? month - 3 : month + 9) + 2) / 5 + day - 1;
        int doe = yoe * 365 + yoe / 4 - yoe / 100 + doy;
        return era * 146097 + doe - 719468;
    }

    public static int daysInMonth(int year, int month) {
        return (month == 12 ? epochDay(year + 1, 1, 1) : epochDay(year, month + 1, 1)) - epochDay(year, month, 1);
    }
}
