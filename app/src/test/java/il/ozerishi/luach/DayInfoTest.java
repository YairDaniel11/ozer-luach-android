package il.ozerishi.luach;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** סימוני היום (DayInfo) - נגזרים מ-Holidays/Parasha שכבר נבדקו מול hebcal; כאן בודקים את התרגום לתוויות. */
public class DayInfoTest {

    private static Holidays.Holiday h(String name) {
        for (Holidays.Holiday x : Holidays.ALL) if (x.name.equals(name)) return x;
        throw new AssertionError(name);
    }

    @Test public void dayOfWeek() {
        assertEquals(3, DayInfo.dow(HebDate.fixedFromGregorian(2026, 12, 9))); // רביעי
        assertEquals(6, DayInfo.dow(HebDate.fixedFromGregorian(2026, 12, 12))); // שבת
        assertEquals(0, DayInfo.dow(HebDate.fixedFromGregorian(2026, 12, 13))); // ראשון
    }

    @Test public void pesachAndChol() {
        for (int y = 5780; y <= 5800; y++) {
            long s = Holidays.start(h("פסח"), y);
            DayInfo d = DayInfo.of(s);
            assertTrue(d.labels.contains("פסח"));
            assertTrue(d.yomTov && d.holy);
            assertTrue(DayInfo.of(s + 1).labels.contains("חול המועד פסח"));
            assertFalse(DayInfo.of(s + 1).yomTov);
            assertTrue(DayInfo.of(s + 6).labels.contains("שביעי של פסח"));
            assertTrue(DayInfo.of(s - 1).labels.contains("ערב פסח"));
            assertTrue(DayInfo.candlesToday(s - 1) || DayInfo.of(s - 1).shabbat);
        }
    }

    @Test public void roshHashanaAndRoshChodesh() {
        for (int y = 5780; y <= 5800; y++) {
            long rh = HebDate.newYear(y);
            assertTrue(DayInfo.of(rh).labels.contains("ראש השנה א'"));
            assertTrue(DayInfo.of(rh + 1).labels.contains("ראש השנה ב'"));
            assertFalse(DayInfo.of(rh).roshChodesh);
            assertTrue(DayInfo.of(rh - 1).labels.contains("ערב ראש השנה"));
            // א' בכסלו תמיד ראש חודש; ל' בחשוון - רק כשחשוון מלא
            assertTrue(DayInfo.of(HebDate.rdOf(y, 3, 1)).labels.contains("ראש חודש כסלו"));
            boolean full = HebDate.daysInMonth(y, 2) == 30;
            assertEquals(full, DayInfo.of(HebDate.rdOf(y, 3, 1) - 1).roshChodesh);
        }
    }

    @Test public void chanukahAndFasts() {
        for (int y = 5780; y <= 5800; y++) {
            long s = Holidays.start(h("חנוכה"), y);
            assertTrue(DayInfo.of(s).labels.contains("א' דחנוכה"));
            assertTrue(DayInfo.of(s + 7).labels.contains("ח' דחנוכה"));
            assertTrue(DayInfo.of(Holidays.start(h("תשעה באב"), y)).fast);
            assertTrue(DayInfo.of(Holidays.start(h("עשרה בטבת"), y)).fast);
            assertTrue(DayInfo.of(HebDate.rdOf(y, 1, 10)).fast); // יום כיפור
        }
    }

    @Test public void bereshitAfterSimchatTorah() {
        for (int y = 5780; y <= 5800; y++) {
            long st = HebDate.rdOf(y, 1, 22);
            long s = st + 1;
            while (DayInfo.dow(s) != 6) s++;
            assertEquals("בראשית", DayInfo.of(s).parasha);
            assertTrue(DayInfo.of(s).holy);
        }
    }
}
