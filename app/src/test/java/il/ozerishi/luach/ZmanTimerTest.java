package il.ozerishi.luach;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/** טיימר עד אחד מזמני היום: מתי אפשר, הטקסטים, וההתראה על צלצול בשבת ובחג. */
public class ZmanTimerTest {
    private static final long MIN = 60000L, NOW = 1800000000000L;

    @Test public void state() {
        assertEquals(ZmanTimer.PASSED, ZmanTimer.state(NOW - 1, NOW));
        assertEquals(ZmanTimer.PASSED, ZmanTimer.state(NOW, NOW));
        assertEquals(ZmanTimer.READY, ZmanTimer.state(NOW + 1000, NOW));
        assertEquals(ZmanTimer.READY, ZmanTimer.state(NOW + 1440 * MIN, NOW));
        assertEquals(ZmanTimer.FAR, ZmanTimer.state(NOW + 1440 * MIN + 1, NOW));
    }

    @Test public void left() {
        assertEquals("דקה", ZmanTimer.left(1));
        assertEquals("דקה", ZmanTimer.left(MIN));
        assertEquals("2 דקות", ZmanTimer.left(MIN + 1));
        assertEquals("שעה", ZmanTimer.left(60 * MIN));
        assertEquals("שעה ודקה", ZmanTimer.left(61 * MIN));
        assertEquals("שעה ו-12 דקות", ZmanTimer.left(72 * MIN));
        assertEquals("שעתיים", ZmanTimer.left(120 * MIN));
        assertEquals("5 שעות ו-30 דקות", ZmanTimer.left(330 * MIN));
    }

    /** הטיימר לא מסתיים לפני הזמן, ולכל היותר שנייה אחריו. */
    @Test public void seconds() {
        for (int ms = 1; ms < 3000; ms += 7) {
            long end = NOW + ZmanTimer.seconds(NOW + ms, NOW) * 1000L;
            assertEquals(true, end >= NOW + ms && end < NOW + ms + 1000);
        }
        assertEquals(60, ZmanTimer.seconds(NOW + MIN, NOW));
    }

    @Test public void label() {
        assertEquals("הדלקת נרות", ZmanTimer.label("הדלקת נרות (40 דקות)"));
        assertEquals("צאת הכוכבים - ר\"ת", ZmanTimer.label("צאת הכוכבים - ר\"ת (72 דקות)"));
        assertEquals("חצות היום", ZmanTimer.label("חצות היום"));
        for (String n : Zmanim.NAMES) assertEquals(-1, ZmanTimer.label(n).indexOf('('));
    }

    private static String rest(long rd, int minutes) {
        return ZmanTimer.restDay(DayInfo.of(rd), DayInfo.of(rd + 1), minutes, 1000, 1040);
    }

    @Test public void restDay() {
        long friday = HebDate.fixedFromGregorian(2027, 1, 1);
        assertNull(rest(friday, 960)); // הדלקת נרות
        assertEquals("שבת", rest(friday, 1000));
        assertEquals("שבת", rest(friday + 1, 400));
        assertNull(rest(friday + 1, 1040)); // צאת השבת
        assertNull(rest(friday + 2, 1000));
        // שביעי של פסח תשפ"ז: יום רביעי 28.4.2027
        long pesach7 = HebDate.fixedFromGregorian(2027, 4, 28);
        assertEquals("חג", rest(pesach7 - 1, 1100));
        assertEquals("חג", rest(pesach7, 700));
        assertNull(rest(pesach7, 1100));
    }

    /** חצות הלילה נספר מעבר ל-24:00: הרגע שלו הוא בתאריך של מחר. */
    @Test public void pastMidnight() {
        long rd = HebDate.fixedFromGregorian(2026, 12, 27);
        assertEquals(Alarms.moment(rd + 1, 5), Alarms.moment(rd, 1445));
    }
}
