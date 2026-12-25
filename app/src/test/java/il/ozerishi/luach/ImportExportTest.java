package il.ozerishi.luach;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

/** ייבוא שורות HebQin, ובניית ICS. */
public class ImportExportTest {

    @Test public void hebqinRows() {
        // שנתי עברי (6) עם תזכורת יום לפני (5)
        Event y = HebQin.fromRow(7, "אבא", "25-2-2026 00:00", 6, 5);
        assertEquals("hebqin-7", y.uid);
        assertEquals(Event.HEB_YEARLY, y.type);
        assertEquals(HebDate.fixedFromGregorian(2026, 2, 25), y.baseRd);
        assertEquals(-1, y.time);
        assertEquals(Event.R_EVENING, y.remind);
        HebDate h = HebDate.of(HebDate.toCalendar(y.baseRd));
        assertEquals(h.day, y.hd);
        assertEquals(Event.eventMonth(h.year, h.month), y.hm);
        // חודשי עברי (4), עם שעה, תזכורת שבוע לפני
        Event m = HebQin.fromRow(8, " פגישה ", "1-12-2026 18:30", 4, 6);
        assertEquals("פגישה", m.title);
        assertEquals(Event.HEB_MONTHLY, m.type);
        assertEquals(18 * 60 + 30, m.time);
        assertEquals(Event.R_WEEK, m.remind);
        // תזכורת בזמן/דקות -> בבוקר; קוד לא מוכר -> חד-פעמי
        assertEquals(Event.R_MORNING, HebQin.fromRow(9, "x", "1-1-2027 10:00", 99, 3).remind);
        assertEquals(Event.ONCE, HebQin.fromRow(9, "x", "1-1-2027 10:00", 99, 3).type);
        assertNull(HebQin.fromRow(10, "x", "31-2-2027 10:00", 0, 0));
        assertNull(HebQin.fromRow(10, "x", "שטויות", 0, 0));
        assertNull(HebQin.fromRow(10, "x", null, 0, 0));
        // תאריך בתבנית yyyy-MM-dd (עם שעה או בלי)
        Event iso = HebQin.fromRow(11, "y", "2026-12-01T18:30:00", 0, 0);
        assertEquals(18 * 60 + 30, iso.time);
        assertEquals(m.baseRd, iso.baseRd);
        assertEquals(-1, HebQin.fromRow(12, "z", "2026-12-01", 0, 0).time);
    }

    @Test public void icsBasics() {
        List<Event> l = new ArrayList<>();
        Event once = new Event();
        once.uid = "a";
        once.title = "חתונה, באולם; שמחה";
        once.baseRd = HebDate.fixedFromGregorian(2027, 3, 12);
        once.time = 19 * 60;
        l.add(once);
        Event y = new Event();
        y.uid = "b";
        y.title = "יום הולדת ארוך מאוד מאוד מאוד מאוד מאוד מאוד מאוד מאוד מאוד מאוד";
        y.type = Event.HEB_YEARLY;
        y.setBase(HebDate.rdOf(5785, 3, 25));
        l.add(y);
        long today = HebDate.fixedFromGregorian(2026, 12, 9);
        String s = Ics.build(l, today, Rules.Settings.DEFAULT);
        assertTrue(s.startsWith("BEGIN:VCALENDAR\r\n"));
        assertTrue(s.endsWith("END:VCALENDAR\r\n"));
        assertTrue(s.contains("DTSTART:20270312T190000\r\n"));
        assertTrue(s.contains("SUMMARY:חתונה\\, באולם\\; שמחה · 19:00\r\n"));
        // שנתי עברי - מופעים נפרדים, 10 שנים
        int n = s.split("UID:b-").length - 1;
        assertTrue("occurrences " + n, n >= 10 && n <= 11);
        assertTrue(s.contains("DTSTART;VALUE=DATE:" + Ics.date(HebDate.rdOf(5787, 3, 25)) + "\r\n"));
        // אף שורה לא עוברת 75 בתים
        for (String line : s.split("\r\n")) {
            assertTrue(line, line.getBytes(java.nio.charset.Charset.forName("UTF-8")).length <= 75);
        }
    }
}
