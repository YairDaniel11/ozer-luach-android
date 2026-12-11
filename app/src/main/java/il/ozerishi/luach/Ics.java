package il.ozerishi.luach;

import java.nio.charset.Charset;
import java.util.Calendar;
import java.util.List;

/**
 * ייצוא לקובץ ICS (iCalendar, RFC 5545). חזרה לועזית/שבועית/יומית - RRULE; חזרה לפי הלוח העברי
 * אין ב-ICS, ולכן מפרטים את המופעים (שנתי - 10 שנים, חודשי - 3 שנים). אירוע בלי שעה = כל היום.
 * הבנייה טהורה - IcsTest.
 */
final class Ics {
    private Ics() { }

    private static final Charset UTF8 = Charset.forName("UTF-8");

    static String build(List<Event> events, long today, Rules.Settings s) {
        StringBuilder sb = new StringBuilder();
        line(sb, "BEGIN:VCALENDAR");
        line(sb, "VERSION:2.0");
        line(sb, "PRODID:-//ozer-ishi//luach//HE");
        line(sb, "CALSCALE:GREGORIAN");
        line(sb, "X-WR-CALNAME:" + esc("לוח שנה עברי"));
        String stamp = stampNow();
        for (Event e : events) {
            String rrule = null;
            switch (e.type) {
                case Event.DAILY: rrule = "FREQ=DAILY"; break;
                case Event.WEEKLY: rrule = "FREQ=WEEKLY"; break;
                case Event.GREG_YEARLY: rrule = "FREQ=YEARLY"; break;
                default: break;
            }
            if (e.type == Event.ONCE || rrule != null) {
                vevent(sb, e, e.baseRd, e.uid, rrule, stamp);
            } else {
                int years = e.type == Event.HEB_YEARLY ? 10 : 3;
                long from = Math.max(e.baseRd, today - 30);
                for (long occ : Rules.occurrences(e, from, today + years * 366L, s)) {
                    vevent(sb, e, occ, e.uid + "-" + date(occ), null, stamp);
                }
            }
        }
        line(sb, "END:VCALENDAR");
        return sb.toString();
    }

    private static void vevent(StringBuilder sb, Event e, long rd, String uid, String rrule, String stamp) {
        line(sb, "BEGIN:VEVENT");
        line(sb, "UID:" + uid + "@luach.ozerishi.il");
        line(sb, "DTSTAMP:" + stamp);
        if (e.time < 0) {
            line(sb, "DTSTART;VALUE=DATE:" + date(rd));
            line(sb, "DTEND;VALUE=DATE:" + date(rd + 1));
        } else {
            line(sb, "DTSTART:" + date(rd) + "T" + two(e.time / 60) + two(e.time % 60) + "00");
            line(sb, "DURATION:PT1H");
        }
        if (rrule != null) line(sb, "RRULE:" + rrule);
        line(sb, "SUMMARY:" + esc(Rules.label(e, rd)));
        String desc = HebDate.of(HebDate.toCalendar(rd)) + " - " + e.dateText() + (e.note.length() > 0 ? "\n" + e.note : "");
        line(sb, "DESCRIPTION:" + esc(desc));
        line(sb, "END:VEVENT");
    }

    static String date(long rd) {
        Calendar c = HebDate.toCalendar(rd);
        return c.get(Calendar.YEAR) + two(c.get(Calendar.MONTH) + 1) + two(c.get(Calendar.DAY_OF_MONTH));
    }

    private static String two(int n) {
        return n < 10 ? "0" + n : String.valueOf(n);
    }

    private static String stampNow() {
        Calendar c = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
        return c.get(Calendar.YEAR) + two(c.get(Calendar.MONTH) + 1) + two(c.get(Calendar.DAY_OF_MONTH)) + "T"
                + two(c.get(Calendar.HOUR_OF_DAY)) + two(c.get(Calendar.MINUTE)) + two(c.get(Calendar.SECOND)) + "Z";
    }

    static String esc(String s) {
        return s.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace("\r", "").replace("\n", "\\n");
    }

    /** שורה עם קיפול ל-75 בתים (UTF-8), בלי לחתוך תו באמצע; CRLF. */
    static void line(StringBuilder sb, String s) {
        int bytes = 0, limit = 75;
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            int n = new String(Character.toChars(cp)).getBytes(UTF8).length;
            if (bytes + n > limit) {
                sb.append("\r\n ");
                bytes = 1;
                limit = 75;
            }
            sb.appendCodePoint(cp);
            bytes += n;
            i += Character.charCount(cp);
        }
        sb.append("\r\n");
    }
}
