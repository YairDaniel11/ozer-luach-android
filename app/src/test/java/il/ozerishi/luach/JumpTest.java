package il.ozerishi.luach;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** "קפיצה לתאריך" - פענוח טקסט חופשי. */
public class JumpTest {
    private static final long TODAY = HebDate.fixedFromGregorian(2026, 12, 9); // כ"ט בכסלו תשפ"ז

    @Test public void gregorian() {
        assertEquals(HebDate.fixedFromGregorian(2027, 3, 12), Jump.parse("12.3.2027", TODAY));
        assertEquals(HebDate.fixedFromGregorian(2027, 3, 12), Jump.parse("12/3/27", TODAY));
    }

    @Test public void hebrewWithYear() {
        assertEquals(HebDate.rdOf(5788, 5, 10), Jump.parse("י' שבט תשפ\"ח", TODAY));
        assertEquals(HebDate.rdOf(5788, 5, 10), Jump.parse("י׳ שבט תשפ״ח", TODAY));
        assertEquals(HebDate.newYear(5788), Jump.parse("תשפ\"ח", TODAY));
        assertEquals(HebDate.newYear(5790), Jump.parse("5790", TODAY));
        // תשפ"ז מעוברת: "אדר" סתם = אדר א'
        assertEquals(HebDate.rdOf(5787, 6, 23), Jump.parse("כ\"ג אדר תשפ\"ז", TODAY));
        assertEquals(HebDate.rdOf(5787, 7, 23), Jump.parse("כ\"ג אדר ב' תשפ\"ז", TODAY));
    }

    @Test public void hebrewUpcoming() {
        assertEquals(HebDate.rdOf(5787, 5, 15), Jump.parse("ט\"ו בשבט", TODAY));
        assertEquals(HebDate.rdOf(5788, 3, 1), Jump.parse("א' כסלו", TODAY + 1));
    }

    @Test public void notUnderstood() {
        assertEquals(-1, Jump.parse("שטויות", TODAY));
        assertEquals(-1, Jump.parse("", TODAY));
        assertEquals(-1, Jump.parse(null, TODAY));
    }
}
