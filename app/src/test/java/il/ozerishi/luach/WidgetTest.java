package il.ozerishi.luach;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

/** שורת האירוע הקרוב בווידג'ט: לפי המרחק מהאירוע והבחירה בהגדרות. */
public class WidgetTest {
    private static final long X = HebDate.fixedFromGregorian(2027, 1, 20);

    private static Event event(String title, long rd) {
        Event e = new Event();
        e.title = title;
        e.setBase(rd);
        return e;
    }

    private static String at(long today, int show, Event... l) {
        return Widget.nextText(Arrays.asList(l), today, Rules.Settings.DEFAULT, show);
    }

    @Test public void byDistance() {
        Event e = event("בדיקה", X);
        // {ימים לפני, יום האירוע בלבד, ויום לפניו, תמיד}
        Object[][] rows = {
                {14, "", "", "בעוד 14 ימים: בדיקה"},
                {2, "", "", "בעוד 2 ימים: בדיקה"},
                {1, "", "מחר: בדיקה", "מחר: בדיקה"},
                {0, "היום: בדיקה", "היום: בדיקה", "היום: בדיקה"},
                {-1, "", "", ""}};
        for (Object[] r : rows) {
            long today = X - (Integer) r[0];
            assertEquals(r[1], at(today, Prefs.NEXT_DAY, e));
            assertEquals(r[2], at(today, Prefs.NEXT_DAY_BEFORE, e));
            assertEquals(r[3], at(today, Prefs.NEXT_ALWAYS, e));
            assertEquals("", at(today, Prefs.NEXT_HIDDEN, e));
        }
    }

    @Test public void nearestAndRepeating() {
        Event far = event("רחוק", X + 14), near = event("קרוב", X + 1);
        assertEquals("מחר: קרוב", at(X, Prefs.NEXT_DAY_BEFORE, far, near));
        assertEquals("", at(X, Prefs.NEXT_DAY, far, near));
        assertEquals("", at(X + 2, Prefs.NEXT_DAY_BEFORE, far, near));
        Event yearly = event("שנתי", HebDate.rdOf(5780, 5, 10));
        yearly.type = Event.HEB_YEARLY;
        long occ = Rules.next(yearly, X, Rules.Settings.DEFAULT);
        assertEquals("", at(occ - 2, Prefs.NEXT_DAY_BEFORE, yearly));
        assertEquals("מחר: שנתי", at(occ - 1, Prefs.NEXT_DAY_BEFORE, yearly));
        assertEquals("היום: שנתי", at(occ, Prefs.NEXT_DAY, yearly));
        assertEquals("", at(occ + 1, Prefs.NEXT_DAY_BEFORE, yearly));
    }

    @Test public void noEvents() {
        List<Event> none = Collections.emptyList();
        assertEquals("", Widget.nextText(none, X, Rules.Settings.DEFAULT, Prefs.NEXT_ALWAYS));
    }
}
