package il.ozerishi.luach;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.Test;

/** חזרות של אירועים, כולל כללי אדר ויום ל' לפי ההגדרות. */
public class RulesTest {
    private static Rules.Settings set(int adar, int d30) {
        return new Rules.Settings(adar, adar, d30);
    }

    private static Event heb(int type, int kind, long base, int hm, int hd) {
        Event e = new Event();
        e.type = type;
        e.kind = kind;
        e.baseRd = base;
        e.hm = hm;
        e.hd = hd;
        return e;
    }

    private static List<Long> inYear(Event e, int y, Rules.Settings s) {
        return Rules.occurrences(e, HebDate.newYear(y), HebDate.newYear(y + 1) - 1, s);
    }

    @Test public void adarInLeapYearFollowsSetting() {
        assertTrue(HebDate.isLeap(5782));
        assertTrue(!HebDate.isLeap(5780));
        Event e = heb(Event.HEB_YEARLY, Event.YAHRZEIT, HebDate.rdOf(5780, 6, 10), 6, 10);
        assertEquals(Arrays.asList(HebDate.rdOf(5782, 6, 10)), inYear(e, 5782, set(Prefs.ADAR_I, Prefs.D30_BOTH)));
        assertEquals(Arrays.asList(HebDate.rdOf(5782, 7, 10)), inYear(e, 5782, set(Prefs.ADAR_II, Prefs.D30_BOTH)));
        assertEquals(Arrays.asList(HebDate.rdOf(5782, 6, 10), HebDate.rdOf(5782, 7, 10)),
                inYear(e, 5782, set(Prefs.ADAR_BOTH, Prefs.D30_BOTH)));
        assertEquals(Arrays.asList(HebDate.rdOf(5781, 6, 10)), inYear(e, 5781, set(Prefs.ADAR_BOTH, Prefs.D30_BOTH)));
        // יום זיכרון ושאר אירועים - הגדרות נפרדות
        Rules.Settings mixed = new Rules.Settings(Prefs.ADAR_I, Prefs.ADAR_II, Prefs.D30_BOTH);
        assertEquals(Arrays.asList(HebDate.rdOf(5782, 6, 10)), inYear(e, 5782, mixed));
        e.kind = Event.BIRTHDAY;
        assertEquals(Arrays.asList(HebDate.rdOf(5782, 7, 10)), inYear(e, 5782, mixed));
    }

    @Test public void adarIIandIStayOrBecomeAdar() {
        Event e2 = heb(Event.HEB_YEARLY, Event.BIRTHDAY, HebDate.rdOf(5782, 7, 5), 14, 5);
        assertEquals(Arrays.asList(HebDate.rdOf(5783, 6, 5)), inYear(e2, 5783, Rules.Settings.DEFAULT));
        assertEquals(Arrays.asList(HebDate.rdOf(5784, 7, 5)), inYear(e2, 5784, Rules.Settings.DEFAULT));
        Event e1 = heb(Event.HEB_YEARLY, Event.YAHRZEIT, HebDate.rdOf(5782, 6, 5), 13, 5);
        assertEquals(Arrays.asList(HebDate.rdOf(5784, 6, 5)), inYear(e1, 5784, Rules.Settings.DEFAULT));
        assertEquals(Arrays.asList(HebDate.rdOf(5783, 6, 5)), inYear(e1, 5783, Rules.Settings.DEFAULT));
    }

    @Test public void day30InShortMonth() {
        int found = 0;
        for (int y = 5781; y <= 5800; y++) {
            if (HebDate.daysInMonth(y, 2) != 29) continue;
            found++;
            Event e = heb(Event.HEB_YEARLY, Event.YAHRZEIT, HebDate.rdOf(5760, 2, 30), 2, 30);
            long d29 = HebDate.rdOf(y, 2, 29), d1 = HebDate.rdOf(y, 3, 1);
            assertEquals(Arrays.asList(d29), Rules.occurrences(e, d29 - 5, d1 + 5, set(Prefs.ADAR_BOTH, Prefs.D30_29)));
            assertEquals(Arrays.asList(d1), Rules.occurrences(e, d29 - 5, d1 + 5, set(Prefs.ADAR_BOTH, Prefs.D30_NEXT)));
            assertEquals(Arrays.asList(d29, d1), Rules.occurrences(e, d29 - 5, d1 + 5, set(Prefs.ADAR_BOTH, Prefs.D30_BOTH)));
        }
        assertTrue(found > 3);
    }

    @Test public void hebMonthly() {
        Event e = heb(Event.HEB_MONTHLY, Event.GENERAL, HebDate.rdOf(5787, 1, 1), 1, 12);
        List<Long> l = inYear(e, 5787, Rules.Settings.DEFAULT);
        assertEquals(13, l.size()); // תשפ"ז מעוברת - 13 חודשים
        for (long rd : l) assertEquals(12, HebDate.of(HebDate.toCalendar(rd)).day);
    }

    @Test public void weeklyAndOnce() {
        long base = HebDate.fixedFromGregorian(2026, 12, 9); // רביעי
        Event w = new Event();
        w.type = Event.WEEKLY;
        w.baseRd = base;
        List<Long> l = Rules.occurrences(w, base - 30, base + 30, Rules.Settings.DEFAULT);
        assertEquals(5, l.size());
        for (long rd : l) assertEquals(3, DayInfo.dow(rd));
        assertEquals(base, (long) l.get(0));
        Event o = new Event();
        o.baseRd = base;
        assertEquals(1, Rules.occurrences(o, base, base, Rules.Settings.DEFAULT).size());
        assertTrue(Rules.occurrences(o, base + 1, base + 100, Rules.Settings.DEFAULT).isEmpty());
        assertEquals(-1, Rules.next(o, base + 1, Rules.Settings.DEFAULT));
    }

    @Test public void gregorianEdges() {
        Event y = new Event();
        y.type = Event.GREG_YEARLY;
        y.baseRd = HebDate.fixedFromGregorian(2024, 2, 29);
        assertEquals(HebDate.fixedFromGregorian(2027, 2, 28), Rules.next(y, HebDate.fixedFromGregorian(2027, 1, 1), Rules.Settings.DEFAULT));
        assertEquals(HebDate.fixedFromGregorian(2028, 2, 29), Rules.next(y, HebDate.fixedFromGregorian(2028, 1, 1), Rules.Settings.DEFAULT));
        Event m = new Event();
        m.type = Event.GREG_MONTHLY;
        m.baseRd = HebDate.fixedFromGregorian(2027, 1, 31);
        assertEquals(HebDate.fixedFromGregorian(2027, 2, 28), Rules.next(m, HebDate.fixedFromGregorian(2027, 2, 1), Rules.Settings.DEFAULT));
    }

    @Test public void labelsAndYears() {
        Event b = heb(Event.HEB_YEARLY, Event.BIRTHDAY, HebDate.rdOf(5745, 3, 25), 3, 25);
        b.title = "יוסי";
        long occ = Rules.next(b, HebDate.fixedFromGregorian(2026, 12, 1), Rules.Settings.DEFAULT);
        assertEquals(HebDate.rdOf(5787, 3, 25), occ);
        assertEquals("יום הולדת - יוסי (42)", Rules.label(b, occ));
    }

    @Test public void eventMonthMapping() {
        assertEquals(13, Event.eventMonth(5787, 6));
        assertEquals(14, Event.eventMonth(5787, 7));
        assertEquals(7, Event.eventMonth(5787, 8)); // ניסן
        assertEquals(6, Event.eventMonth(5786, 6));
        assertEquals(7, Event.eventMonth(5786, 7));
    }
}
