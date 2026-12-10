package il.ozerishi.luach;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;

import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

/**
 * ייצוא חד-כיווני ליומן המערכת (CalendarContract): לוח מקומי משלנו בשם "לוח (עוזר אישי)",
 * שבכל ייצוא מתרוקן ומתמלא מחדש במופעים של השנתיים הקרובות. אירועים אחרים ביומן לא נוגעים.
 * צריך READ_CALENDAR + WRITE_CALENDAR (מתבקשות בזמן ריצה מאנדרואיד 6).
 */
final class SysCal {
    private SysCal() { }

    static final String ACCOUNT = "לוח";
    static final String NAME = "לוח (עוזר אישי)";
    private static final int MAX = 3000;

    private static Uri asSync(Uri u) {
        return u.buildUpon().appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
                .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_NAME, ACCOUNT)
                .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL).build();
    }

    /** מזהה הלוח שלנו, או -1. */
    static long find(ContentResolver cr) {
        Cursor c = cr.query(CalendarContract.Calendars.CONTENT_URI, new String[]{CalendarContract.Calendars._ID},
                CalendarContract.Calendars.ACCOUNT_NAME + "=? AND " + CalendarContract.Calendars.ACCOUNT_TYPE + "=?",
                new String[]{ACCOUNT, CalendarContract.ACCOUNT_TYPE_LOCAL}, null);
        if (c == null) return -1;
        try {
            return c.moveToFirst() ? c.getLong(0) : -1;
        } finally {
            c.close();
        }
    }

    private static long create(ContentResolver cr) {
        ContentValues v = new ContentValues();
        v.put(CalendarContract.Calendars.ACCOUNT_NAME, ACCOUNT);
        v.put(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL);
        v.put(CalendarContract.Calendars.NAME, NAME);
        v.put(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME, NAME);
        v.put(CalendarContract.Calendars.CALENDAR_COLOR, 0xFF2F5DA8);
        v.put(CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL, CalendarContract.Calendars.CAL_ACCESS_OWNER);
        v.put(CalendarContract.Calendars.OWNER_ACCOUNT, ACCOUNT);
        v.put(CalendarContract.Calendars.VISIBLE, 1);
        v.put(CalendarContract.Calendars.SYNC_EVENTS, 1);
        v.put(CalendarContract.Calendars.CALENDAR_TIME_ZONE, TimeZone.getDefault().getID());
        Uri u = cr.insert(asSync(CalendarContract.Calendars.CONTENT_URI), v);
        return u == null ? -1 : Long.parseLong(u.getLastPathSegment());
    }

    /** מייצא; מחזיר הודעה למשתמש. רץ בתהליכון רקע. */
    static String export(Context ctx) {
        ContentResolver cr = ctx.getContentResolver();
        try {
            long cal = find(cr);
            if (cal < 0) cal = create(cr);
            if (cal < 0) return "לא הצלחתי ליצור לוח ביומן המערכת. ייתכן שאין במכשיר ספק יומן.";
            cr.delete(asSync(CalendarContract.Events.CONTENT_URI), CalendarContract.Events.CALENDAR_ID + "=?",
                    new String[]{String.valueOf(cal)});
            long today = MainActivity.today();
            Rules.Settings s = Prefs.rules(ctx);
            int n = 0;
            for (Event e : Store.get(ctx).all()) {
                List<Long> occ = Rules.occurrences(e, today - 7, today + 730, s);
                for (long rd : occ) {
                    if (n >= MAX) break;
                    insert(cr, cal, e, rd);
                    n++;
                }
            }
            Prefs.setSysCalendar(ctx, cal);
            return "יוצאו " + n + " מופעים (שנתיים קדימה) ללוח \"" + NAME + "\" ביומן המערכת."
                    + (n >= MAX ? "\nהגעתי למגבלה של " + MAX + " מופעים." : "")
                    + "\nזה ייצוא חד-פעמי: אחרי שינויים - לייצא שוב.";
        } catch (SecurityException se) {
            return "אין הרשאה ליומן.";
        } catch (Throwable t) {
            Files.log("ייצוא ליומן: " + t);
            return "הייצוא ליומן נכשל: " + t.getMessage();
        }
    }

    private static void insert(ContentResolver cr, long cal, Event e, long rd) {
        ContentValues v = new ContentValues();
        v.put(CalendarContract.Events.CALENDAR_ID, cal);
        v.put(CalendarContract.Events.TITLE, Rules.label(e, rd));
        v.put(CalendarContract.Events.DESCRIPTION, HebDate.of(HebDate.toCalendar(rd)) + (e.note.length() > 0 ? "\n" + e.note : ""));
        if (e.time < 0) {
            // כל היום: חצות UTC
            Calendar c = HebDate.toCalendar(rd);
            Calendar u = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
            u.clear();
            u.set(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
            v.put(CalendarContract.Events.DTSTART, u.getTimeInMillis());
            v.put(CalendarContract.Events.DTEND, u.getTimeInMillis() + 24 * 3600 * 1000L);
            v.put(CalendarContract.Events.ALL_DAY, 1);
            v.put(CalendarContract.Events.EVENT_TIMEZONE, "UTC");
        } else {
            long start = Alarms.moment(rd, e.time);
            v.put(CalendarContract.Events.DTSTART, start);
            v.put(CalendarContract.Events.DTEND, start + 3600 * 1000L);
            v.put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().getID());
        }
        cr.insert(asSync(CalendarContract.Events.CONTENT_URI), v);
    }

    /** מחיקת הלוח שלנו מיומן המערכת. */
    static String remove(Context ctx) {
        try {
            ContentResolver cr = ctx.getContentResolver();
            long cal = find(cr);
            if (cal < 0) return "אין ייצוא ביומן המערכת.";
            cr.delete(asSync(CalendarContract.Calendars.CONTENT_URI), CalendarContract.Calendars._ID + "=?",
                    new String[]{String.valueOf(cal)});
            Prefs.setSysCalendar(ctx, -1);
            return "הלוח \"" + NAME + "\" הוסר מיומן המערכת.";
        } catch (Throwable t) {
            return "ההסרה נכשלה: " + t.getMessage();
        }
    }
}
