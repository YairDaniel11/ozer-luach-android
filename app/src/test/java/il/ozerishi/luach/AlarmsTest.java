package il.ozerishi.luach;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/** חישוב רגעי התזכורות (בלי AlarmManager). */
public class AlarmsTest {
    private TimeZone saved;

    @Before public void tz() {
        saved = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Jerusalem"));
    }

    @After public void restore() {
        TimeZone.setDefault(saved);
    }

    private static final long X = HebDate.fixedFromGregorian(2027, 1, 20);

    private static Event once(int remind) {
        Event e = new Event();
        e.id = 1;
        e.title = "בדיקה";
        e.baseRd = X;
        e.remind = remind;
        return e;
    }

    @Test public void fixedTimes() {
        Alarms.Times t = new Alarms.Times(480, 1080, Zmanim.CITIES[0]);
        List<Event> l = Arrays.asList(once(Event.R_MORNING | Event.R_EVENING | Event.R_WEEK));
        List<Alarms.Due> d = Alarms.due(l, Alarms.moment(X - 10, 0), Alarms.moment(X + 1, 0), Rules.Settings.DEFAULT, t);
        assertEquals(3, d.size());
        assertEquals(Alarms.moment(X - 7, 480), d.get(0).at);
        assertEquals(Alarms.moment(X - 1, 1080), d.get(1).at);
        assertEquals(Alarms.moment(X, 480), d.get(2).at);
        assertTrue(d.get(1).text().startsWith("מחר: "));
        assertEquals(Alarms.moment(X - 7, 480), Alarms.nextAt(l, Alarms.moment(X - 30, 0), Rules.Settings.DEFAULT, t));
        assertEquals(-1, Alarms.nextAt(l, Alarms.moment(X, 480), Rules.Settings.DEFAULT, t));
    }

    @Test public void eveningBeforeSunset() {
        Alarms.Times t = new Alarms.Times(480, -60, Zmanim.CITIES[0]);
        long at = Alarms.at(once(Event.R_EVENING), X, Event.R_EVENING, t);
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(at);
        assertEquals(X - 1, HebDate.rdOf(c));
        int h = c.get(Calendar.HOUR_OF_DAY);
        assertTrue("hour " + h, h >= 15 && h <= 16); // שקיעה בינואר בבני ברק ~17:00
    }

    @Test public void earlyEventMorningReminder() {
        Alarms.Times t = new Alarms.Times(480, 1080, Zmanim.CITIES[0]);
        Event e = once(Event.R_MORNING);
        e.time = 7 * 60;
        assertEquals(Alarms.moment(X, 360), Alarms.at(e, X, Event.R_MORNING, t));
    }

    /** שעת התראה שנבחרה לאירוע גוברת על שעות ההגדרות: ביום, יום לפני ושבוע לפני - באותה שעה. */
    @Test public void eventRemindTime() {
        Alarms.Times t = new Alarms.Times(480, 1080, Zmanim.CITIES[0]);
        Event e = once(Event.R_MORNING | Event.R_EVENING | Event.R_WEEK);
        e.remindMin = 20 * 60 + 30;
        assertEquals(Alarms.moment(X, 1230), Alarms.at(e, X, Event.R_MORNING, t));
        assertEquals(Alarms.moment(X - 1, 1230), Alarms.at(e, X, Event.R_EVENING, t));
        assertEquals(Alarms.moment(X - 7, 1230), Alarms.at(e, X, Event.R_WEEK, t));
    }

    /** סוג חופשי ושעת התראה עוברים בגיבוי. */
    @Test public void newFieldsInBackup() {
        Event e = once(Event.R_MORNING);
        e.kind = Event.OTHER;
        e.kindName = "חוג";
        e.remindMin = 7 * 60 + 5;
        Event b = Event.fromMap(e.toMap());
        assertEquals(Event.OTHER, b.kind);
        assertEquals("חוג", b.kindLabel());
        assertEquals(425, b.remindMin);
        Event c = once(Event.R_MORNING);
        assertEquals(-1, Event.fromMap(c.toMap()).remindMin);
        assertTrue(!c.annual());
    }
}
