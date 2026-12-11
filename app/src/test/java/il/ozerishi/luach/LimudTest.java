package il.ozerishi.luach;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/**
 * ירושלמי יומי (וילנא) ומשנה יומית. הערכים הצפויים לקוחים מהבדיקות של hebcal-learning
 * (test/yerushalmi.spec.js, test/mishnaYomi.spec.js), מתורגמים לשמות ולמספרים בעברית.
 */
public class LimudTest {

    private static long rd(int y, int m, int d) {
        return HebDate.fixedFromGregorian(y, m, d);
    }

    // ---------- ירושלמי ----------

    @Test public void yerushalmiTotal() {
        int sum = 0;
        for (int n : Limud.YER_DAPIM) sum += n;
        assertEquals(1554, sum);
        assertEquals(Limud.YER_TOTAL, sum);
        assertEquals(Limud.YER_NAMES.length, Limud.YER_DAPIM.length);
    }

    @Test public void yerushalmiKnownDates() {
        assertEquals("ברכות א'", Limud.yerushalmi(rd(1980, 2, 2)));   // תחילת מחזור 1
        assertEquals("ברכות א'", Limud.yerushalmi(rd(1997, 3, 14)));  // תחילת מחזור
        assertEquals("ברכות ב'", Limud.yerushalmi(rd(1997, 3, 15)));
        assertEquals("ברכות ס\"ח", Limud.yerushalmi(rd(1997, 5, 20))); // סוף ברכות
        assertEquals("פאה א'", Limud.yerushalmi(rd(1997, 5, 21)));
        assertEquals("יבמות מ\"ט", Limud.yerushalmi(rd(1999, 9, 21)));
        assertEquals("כתובות ס\"ו", Limud.yerushalmi(rd(2000, 1, 1)));
        assertEquals("נדה י\"ג", Limud.yerushalmi(rd(2001, 6, 22)));   // סיום הש"ס
        assertEquals("ברכות א'", Limud.yerushalmi(rd(2022, 11, 14))); // תחילת מחזור
        assertEquals("פאה א'", Limud.yerushalmi(rd(2023, 1, 21)));
    }

    @Test public void yerushalmiSkipsYomKippurAndTishaBav() {
        assertNull(Limud.yerushalmi(rd(1997, 8, 12)));   // ט' באב תשנ"ז
        assertEquals("כלאים י\"ב", Limud.yerushalmi(rd(1997, 8, 11)));
        assertEquals("כלאים י\"ג", Limud.yerushalmi(rd(1997, 8, 13)));
        assertNull(Limud.yerushalmi(rd(1997, 10, 11)));  // יום כיפור תשנ"ח
        assertEquals("שביעית כ\"ח", Limud.yerushalmi(rd(1997, 10, 12)));
        // ט' באב תשנ"ח חל בשבת - נלמד דף, והצום הנדחה (יום ראשון) מדולג
        assertEquals("עירובין י\"ט", Limud.yerushalmi(rd(1998, 8, 1)));
        assertNull(Limud.yerushalmi(rd(1998, 8, 2)));
        assertEquals("עירובין כ'", Limud.yerushalmi(rd(1998, 8, 3)));
        assertNull(Limud.yerushalmi(rd(1999, 9, 20)));   // יום כיפור תש"ס
        assertNull(Limud.yerushalmi(rd(2000, 8, 10)));   // ט' באב תש"ס
    }

    @Test public void yerushalmiBeforeStart() {
        assertNull(Limud.yerushalmi(rd(1980, 2, 1)));
    }

    /** לאורך כמה מחזורים: כל יום שאינו דילוג מתקדם בדיוק בדף אחד אחרי היום הלימודי הקודם. */
    @Test public void yerushalmiSequence() {
        int[] prev = null;
        for (long r = rd(1980, 2, 2); r < rd(2040, 1, 1); r++) {
            int[] cur = Limud.yerushalmiOf(r);
            if (cur == null) {
                assertEquals(true, Limud.yerSkip(r));
                continue;
            }
            if (prev != null) {
                boolean sameTractate = cur[0] == prev[0] && cur[1] == prev[1] + 1;
                boolean nextTractate = cur[1] == 1 && prev[1] == Limud.YER_DAPIM[prev[0]]
                        && cur[0] == (prev[0] + 1) % Limud.YER_DAPIM.length;
                assertEquals("rd " + r, true, sameTractate || nextTractate);
            }
            prev = cur;
        }
    }

    // ---------- משנה יומית ----------

    @Test public void mishnaTotal() {
        int sum = 0;
        for (int[] t : Limud.MISHNA_CHAPTERS) for (int n : t) sum += n;
        assertEquals(4192, sum);
        assertEquals(Limud.MISHNA_TOTAL, sum);
        assertEquals(63, Limud.MISHNA_NAMES.length);
        assertEquals(Limud.MISHNA_NAMES.length, Limud.MISHNA_CHAPTERS.length);
    }

    @Test public void mishnaFirstCycle() {
        assertEquals("ברכות א', א'-ב'", Limud.mishnaYomit(rd(1947, 5, 20)));
        assertEquals("ברכות ב', ח' - ג', א'", Limud.mishnaYomit(rd(1947, 5, 26)));
        assertEquals("ברכות ג', ו' - ד', א'", Limud.mishnaYomit(rd(1947, 5, 29)));
        assertNull(Limud.mishnaYomit(rd(1947, 5, 19)));
    }

    @Test public void mishnaKnownDates() {
        assertEquals("ברכות א', א'-ב'", Limud.mishnaYomit(rd(2021, 12, 25)));
        assertEquals("ברכות ג', ו' - ד', א'", Limud.mishnaYomit(rd(2022, 1, 3)));
        assertEquals("ברכות ט', ה' - פאה א', א'", Limud.mishnaYomit(rd(2022, 1, 22)));   // מעבר מסכת
        assertEquals("תרומות י\"א, ג'-ד'", Limud.mishnaYomit(rd(2022, 8, 1)));
        assertEquals("פסחים ג', ח' - ד', א'", Limud.mishnaYomit(rd(2023, 3, 26)));
        assertEquals("נדרים י\"א, י\"ב - נזיר א', א'", Limud.mishnaYomit(rd(2024, 4, 5))); // מעבר מסכת
        assertEquals("נזיר א', ו'-ז'", Limud.mishnaYomit(rd(2024, 4, 8)));
        assertEquals("בבא מציעא י', ה'-ו'", Limud.mishnaYomit(rd(2024, 11, 5)));
        assertEquals("עוקצים ג', י\"א-י\"ב", Limud.mishnaYomit(rd(2027, 9, 20)));       // סוף המחזור
    }

    @Test public void mishnaCycleStarts() {
        int[][] starts = {
                {1947, 5, 20}, {1953, 2, 13}, {1958, 11, 10}, {1964, 8, 6}, {1970, 5, 3},
                {1976, 1, 28}, {1981, 10, 24}, {1987, 7, 21}, {1993, 4, 16}, {1999, 1, 11},
                {2004, 10, 7}, {2010, 7, 4}, {2016, 3, 30}, {2021, 12, 25}, {2027, 9, 21},
                {2033, 6, 17}, {2039, 3, 14}, {2044, 12, 8}, {2050, 9, 4}, {2056, 5, 31}};
        for (int[] s : starts) {
            assertEquals(s[0] + "-" + s[1] + "-" + s[2], "ברכות א', א'-ב'",
                    Limud.mishnaYomit(rd(s[0], s[1], s[2])));
        }
    }

    @Test public void mishnaEveryDayDefined() {
        for (int d = 0; d < Limud.MISHNA_DAYS; d++) {
            assertNotNull(Limud.mishnaYomit(Limud.MISHNA_START + d));
        }
    }
}
