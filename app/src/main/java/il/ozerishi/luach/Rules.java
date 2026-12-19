package il.ozerishi.luach;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

/**
 * חישוב המופעים של אירוע בטווח ימים (RD). פונקציות טהורות - RulesTest.
 * ההכרעות ההלכתיות (אדר בשנה מעוברת, יום ל' בחודש חסר) מגיעות מההגדרות (Settings) ולא קבועות כאן.
 */
final class Rules {
    private Rules() { }

    static final class Settings {
        /** כלל אדר לימי זיכרון ולשאר האירועים: Prefs.ADAR_I / ADAR_II / ADAR_BOTH. */
        final int adarYahrzeit, adarOther;
        /** יום ל' בחודש של 29: Prefs.D30_29 / D30_NEXT / D30_BOTH. */
        final int day30;

        Settings(int adarYahrzeit, int adarOther, int day30) {
            this.adarYahrzeit = adarYahrzeit;
            this.adarOther = adarOther;
            this.day30 = day30;
        }

        static final Settings DEFAULT = new Settings(Prefs.ADAR_BOTH, Prefs.ADAR_BOTH, Prefs.D30_BOTH);
    }

    /** החודשים (מספור מתשרי) בשנה y שבהם חל חודש האירוע hm. */
    static int[] months(int hm, int y, int adarRule) {
        boolean leap = HebDate.isLeap(y);
        if (hm <= 5) return new int[]{hm};
        if (hm >= 7 && hm <= 12) return new int[]{leap ? hm + 1 : hm};
        if (hm == 13) return new int[]{6};
        if (hm == 14) return new int[]{leap ? 7 : 6};
        // hm == 6: אדר סתם
        if (!leap) return new int[]{6};
        if (adarRule == Prefs.ADAR_I) return new int[]{6};
        if (adarRule == Prefs.ADAR_II) return new int[]{7};
        return new int[]{6, 7};
    }

    /** הימים (RD) של יום d בחודש m בשנה y, כולל כלל יום ל'. */
    static void dayIn(int y, int m, int d, int day30, List<Long> out) {
        int len = HebDate.daysInMonth(y, m);
        if (d <= len) {
            out.add(HebDate.rdOf(y, m, d));
            return;
        }
        // d == 30 בחודש של 29 ימים
        long last = HebDate.rdOf(y, m, len);
        if (day30 == Prefs.D30_29 || day30 == Prefs.D30_BOTH) out.add(last);
        if (day30 == Prefs.D30_NEXT || day30 == Prefs.D30_BOTH) out.add(last + 1);
    }

    /** המופעים בשנה העברית y של אירוע שנתי עברי. */
    static List<Long> hebYearly(Event e, int y, Settings s) {
        List<Long> out = new ArrayList<>();
        int rule = e.kind == Event.YAHRZEIT ? s.adarYahrzeit : s.adarOther;
        for (int m : months(e.hm, y, rule)) dayIn(y, m, e.hd, s.day30, out);
        return out;
    }

    private static int[] greg(long rd) {
        Calendar c = HebDate.toCalendar(rd);
        return new int[]{c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH)};
    }

    private static int gregLen(int y, int m) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(y, m - 1, 1);
        return c.getActualMaximum(Calendar.DAY_OF_MONTH);
    }

    /** כל המופעים בטווח [from, to] (כולל), ממוינים ובלי כפילויות. */
    static List<Long> occurrences(Event e, long from, long to, Settings s) {
        List<Long> out = new ArrayList<>();
        long lo = Math.max(from, e.baseRd);
        if (lo > to) return out;
        switch (e.type) {
            case Event.ONCE:
                out.add(e.baseRd);
                break;
            case Event.DAILY:
                for (long rd = lo; rd <= to; rd++) out.add(rd);
                break;
            case Event.WEEKLY: {
                long rd = lo + ((DayInfo.dow(e.baseRd) - DayInfo.dow(lo)) + 7) % 7;
                for (; rd <= to; rd += 7) out.add(rd);
                break;
            }
            case Event.GREG_MONTHLY: {
                int day = greg(e.baseRd)[2];
                int[] g = greg(lo);
                int y = g[0], m = g[1];
                while (true) {
                    long rd = HebDate.fixedFromGregorian(y, m, Math.min(day, gregLen(y, m)));
                    if (rd > to) break;
                    out.add(rd);
                    if (++m > 12) {
                        m = 1;
                        y++;
                    }
                }
                break;
            }
            case Event.GREG_YEARLY: {
                int[] b = greg(e.baseRd);
                for (int y = greg(lo)[0]; ; y++) {
                    // 29 בפברואר בשנה רגילה - 28 בפברואר
                    long rd = HebDate.fixedFromGregorian(y, b[1], Math.min(b[2], gregLen(y, b[1])));
                    if (rd > to) break;
                    out.add(rd);
                }
                break;
            }
            case Event.HEB_MONTHLY: {
                // מתחילים שנה אחת לפני (ל' באלול -> א' בתשרי של השנה הבאה)
                for (int y = HebDate.yearOf(lo) - 1; y <= HebDate.yearOf(to); y++) {
                    int months = HebDate.isLeap(y) ? 13 : 12;
                    for (int m = 1; m <= months; m++) dayIn(y, m, e.hd, s.day30, out);
                }
                break;
            }
            case Event.HEB_YEARLY: {
                for (int y = HebDate.yearOf(lo) - 1; y <= HebDate.yearOf(to); y++) out.addAll(hebYearly(e, y, s));
                break;
            }
            default:
                break;
        }
        List<Long> res = new ArrayList<>();
        Collections.sort(out);
        long last = Long.MIN_VALUE;
        for (long rd : out) {
            if (rd < lo || rd > to || rd == last) continue;
            res.add(rd);
            last = rd;
        }
        return res;
    }

    /** המופע הראשון מיום from והלאה (עד 3 שנים קדימה), או -1. */
    static long next(Event e, long from, Settings s) {
        // קודם חלון קצר (מהיר לאירועים תכופים), ואז עד 3 שנים
        List<Long> l = occurrences(e, from, from + 40, s);
        if (l.isEmpty()) l = occurrences(e, from, from + 3 * 385, s);
        return l.isEmpty() ? -1 : l.get(0);
    }

    /** כמה שנים עברו מהבסיס עד המופע (לימי הולדת וזיכרון), לפי השנה העברית או הלועזית. */
    static int years(Event e, long occ) {
        if (e.type == Event.HEB_YEARLY) {
            return HebDate.yearOf(occ) - HebDate.yearOf(e.baseRd);
        }
        if (e.type == Event.GREG_YEARLY) return greg(occ)[0] - greg(e.baseRd)[0];
        return 0;
    }

    /** הכותרת להצגה במופע: "יום הולדת - יוסי (40)". */
    static String label(Event e, long occ) {
        StringBuilder sb = new StringBuilder();
        if (e.kind != Event.GENERAL) sb.append(e.kindLabel()).append(" - ");
        sb.append(e.title);
        int n = years(e, occ);
        if (n > 0 && (e.kind == Event.BIRTHDAY || e.kind == Event.ANNIVERSARY)) sb.append(" (").append(n).append(")");
        else if (n > 0 && e.kind == Event.YAHRZEIT) sb.append(" (").append(n == 1 ? "שנה ראשונה" : n + " שנים").append(")");
        if (e.time >= 0) sb.append(" · ").append(Event.timeText(e.time));
        return sb.toString();
    }
}
