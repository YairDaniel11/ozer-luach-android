package il.ozerishi.luach;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ייבוא מ-HebQin (`com.sec.jewishcalendar`) בלי root: ה-Provider שלו פתוח לקריאה.
 * טבלה `events_details`: תאריכים כטקסט "d-M-yyyy HH:mm" (לועזי, חודש 1-12),
 * `_recurrence` 0-6 = אותם מספרים כמו Event.type (6 = שנתי עברי, 4 = חודשי עברי),
 * `_reminder`: 0 אין, 1-4 = בזמן/דקות/שעה לפני -> בבוקר היום, 5 = יום לפני -> בערב שלפני, 6 = שבוע לפני.
 * ייבוא חד-פעמי עם תצוגה מקדימה; uid = "hebqin-<_id>", כך שייבוא חוזר לא מכפיל.
 * (נכתב מאפס לפי מבנה הנתונים; קוד HebQin קנייני ולא הועתק.)
 */
final class HebQin {
    private HebQin() { }

    static final String PKG = "com.sec.jewishcalendar";
    static final Uri URI = Uri.parse("content://com.sec.jewishcelandar.events.provider.Events/events");

    private static final Pattern DATE = Pattern.compile("^(\\d{1,2})-(\\d{1,2})-(\\d{4})(?:\\s+(\\d{1,2}):(\\d{2}))?");

    /** שורה אחת -> אירוע, או null אם התאריך לא נקרא. */
    static Event fromRow(long id, String desc, String from, int recurrence, int reminder) {
        if (from == null) return null;
        Matcher m = DATE.matcher(from.trim());
        if (!m.find()) return null;
        int d = Integer.parseInt(m.group(1)), mo = Integer.parseInt(m.group(2)), y = Integer.parseInt(m.group(3));
        if (mo < 1 || mo > 12 || d < 1 || d > 31) return null;
        long rd = Event.parseIso(String.format(java.util.Locale.ROOT, "%04d-%02d-%02d", y, mo, d));
        if (rd < 0) return null;
        Event e = new Event();
        e.uid = "hebqin-" + id;
        e.title = desc == null || desc.trim().length() == 0 ? "(בלי שם)" : desc.trim();
        e.type = recurrence >= 0 && recurrence <= 6 ? recurrence : Event.ONCE;
        e.setBase(rd);
        if (m.group(4) != null) {
            int t = Integer.parseInt(m.group(4)) * 60 + Integer.parseInt(m.group(5));
            e.time = t == 0 || t >= 1440 ? -1 : t;
        }
        if (reminder >= 1 && reminder <= 4) e.remind = Event.R_MORNING;
        else if (reminder == 5) e.remind = Event.R_EVENING;
        else if (reminder == 6) e.remind = Event.R_WEEK;
        e.source = "hebqin";
        return e;
    }

    /** כל האירועים ב-HebQin, או null אם אי אפשר לקרוא (לא מותקן / מושבת / חסום). */
    static List<Event> read(Context c) {
        Cursor cur;
        try {
            cur = c.getContentResolver().query(URI, null, null, null, null);
        } catch (Throwable t) {
            Files.log("HebQin: " + t);
            return null;
        }
        if (cur == null) return null;
        List<Event> out = new ArrayList<>();
        try {
            int iId = cur.getColumnIndex("_id"), iDesc = cur.getColumnIndex("eventDescription"),
                    iFrom = cur.getColumnIndex("fromDateAndTime"), iRec = cur.getColumnIndex("_recurrence"),
                    iRem = cur.getColumnIndex("_reminder");
            if (iFrom < 0) return null;
            while (cur.moveToNext()) {
                Event e = fromRow(iId >= 0 ? cur.getLong(iId) : cur.getPosition(), iDesc >= 0 ? cur.getString(iDesc) : "",
                        cur.getString(iFrom), iRec >= 0 ? cur.getInt(iRec) : 0, iRem >= 0 ? cur.getInt(iRem) : 0);
                if (e != null) out.add(e);
            }
        } catch (Throwable t) {
            Files.log("HebQin: " + t);
            return null;
        } finally {
            cur.close();
        }
        return out;
    }

    static boolean installed(Context c) {
        try {
            c.getPackageManager().getPackageInfo(PKG, 0);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** מסך הייבוא: תצוגה מקדימה ואישור. */
    static void importWithPreview(final Base a) {
        final List<Event> all = read(a);
        if (all == null) {
            a.ui.message("ייבוא מ-HebQin", installed(a)
                    ? "לא הצלחתי לקרוא את האירועים מ-HebQin (אולי האפליקציה מושבתת). אם השבתת אותה - אפשר להחזיר אותה בהגדרות, לייבא, ולהשבית שוב."
                    : "HebQin לא מותקן במכשיר.");
            return;
        }
        final List<Event> fresh = new ArrayList<>();
        Store st = Store.get(a);
        for (Event e : all) if (st.byUid(e.uid) == null) fresh.add(e);
        if (fresh.isEmpty()) {
            a.ui.message("ייבוא מ-HebQin", all.isEmpty() ? "אין אירועים ב-HebQin." : "כל " + all.size() + " האירועים כבר יובאו.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("יובאו ").append(fresh.size()).append(" אירועים").append(all.size() > fresh.size() ? " (" + (all.size() - fresh.size()) + " כבר יובאו קודם)" : "").append(":\n");
        int n = 0;
        for (Event e : fresh) {
            if (n++ >= 60) {
                sb.append("\n... ועוד ").append(fresh.size() - 60);
                break;
            }
            sb.append("\n• ").append(e.title).append(" - ").append(e.dateText());
            if (e.type != Event.ONCE) sb.append(" (").append(Event.TYPE_NAMES[e.type]).append(")");
        }
        sb.append("\n\nאירוע שנתי שנקבע באדר של שנה פשוטה יחול בשנה מעוברת לפי ההגדרה \"ימי זיכרון/אירועים שנקבעו באדר\". ")
                .append("אחרי הייבוא כדאי לכבות את התזכורות ב-HebQin, כדי שלא יגיעו פעמיים.");
        a.ui.confirm("ייבוא מ-HebQin", sb.toString(), "ייבוא", "ביטול", new Runnable() {
            @Override public void run() {
                Store s = Store.get(a);
                for (Event e : fresh) s.putRaw(e);
                Store.changed(a);
                a.ui.message("ייבוא מ-HebQin", "יובאו " + fresh.size() + " אירועים.");
            }
        }, null);
    }
}
