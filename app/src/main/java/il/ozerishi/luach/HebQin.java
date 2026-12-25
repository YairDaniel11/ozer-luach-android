package il.ozerishi.luach;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ייבוא מ-HebQin (`com.sec.jewishcalendar`) בלי root: ה-Provider שלו פתוח לקריאה. בגרסה המקורית הכתובת
 * `com.sec.jewishcelandar...` (שגיאת כתיב), ובגרסה 2.0.4 `com.sec.jewishcalendar...` - מנסים את שתיהן.
 * טבלה `events_details`: תאריכים כטקסט "d-M-yyyy HH:mm" (לועזי, חודש 1-12),
 * `_recurrence` 0-6 = אותם מספרים כמו Event.type (6 = שנתי עברי, 4 = חודשי עברי),
 * `_reminder`: 0 אין, 1-4 = בזמן/דקות/שעה לפני -> בבוקר היום, 5 = יום לפני -> בערב שלפני, 6 = שבוע לפני.
 * ייבוא חד-פעמי עם תצוגה מקדימה; uid = "hebqin-<_id>", כך שייבוא חוזר לא מכפיל.
 * במכשירים שבהם לוח השנה העברי בשם אחר: המשתמש בוחר את האפליקציה בהגדרות (Prefs.hebqinPkg),
 * ומנסים את ה-Provider שלה (רשות "events" אם יש), ואחריו את הכתובת המקורית.
 * (נכתב מאפס לפי מבנה הנתונים; קוד HebQin קנייני ולא הועתק.)
 */
final class HebQin {
    private HebQin() { }

    static final String PKG = "com.sec.jewishcalendar";
    /** הכתובת בגרסה המקורית (עם שגיאת הכתיב "celandar"), ובגרסה 2.0.4 ואחרות - בכתיב הנכון. */
    static final Uri URI = Uri.parse("content://com.sec.jewishcelandar.events.provider.Events/events");
    static final Uri URI_FIXED = Uri.parse("content://com.sec.jewishcalendar.events.provider.Events/events");

    /** האפליקציה שנבחרה בהגדרות (ברירת מחדל: HebQin). */
    static String pkg(Context c) {
        String p = Prefs.hebqinPkg(c);
        return p == null || p.length() == 0 ? PKG : p;
    }

    /** שם האפליקציה לתצוגה ("HebQin" לברירת המחדל). */
    static String name(Context c) {
        String p = pkg(c);
        if (PKG.equals(p)) return "HebQin";
        try {
            android.content.pm.PackageManager pm = c.getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(p, 0)).toString();
        } catch (Throwable t) {
            return p;
        }
    }

    /** הכתובות לנסות: ה-Providers של האפליקציה שנבחרה (קודם מה שמכיל "event"), ואחריהם הכתובת של HebQin. */
    static List<Uri> uris(Context c) {
        List<Uri> out = new ArrayList<>();
        String p = pkg(c);
        // ה-Providers של האפליקציה עצמה (גם HebQin: יש גרסאות שבהן הכתובת שונה מהמקור)
        {
            try {
                android.content.pm.ProviderInfo[] pr = c.getPackageManager()
                        .getPackageInfo(p, android.content.pm.PackageManager.GET_PROVIDERS).providers;
                List<Uri> other = new ArrayList<>();
                if (pr != null) {
                    for (android.content.pm.ProviderInfo i : pr) {
                        if (i.authority == null) continue;
                        for (String a : i.authority.split(";")) {
                            // נתיבים אפשריים לטבלת האירועים (בגרסאות שונות של הלוח)
                            List<Uri> to = a.toLowerCase(java.util.Locale.ROOT).contains("event") ? out : other;
                            for (String path : PATHS) to.add(Uri.parse("content://" + a + path));
                        }
                    }
                }
                out.addAll(other);
            } catch (Throwable t) {
                Files.log("HebQin: " + t);
            }
        }
        for (Uri u : new Uri[]{URI_FIXED, URI}) if (!out.contains(u)) out.add(u);
        return out;
    }

    private static final String[] PATHS = {"/events", "/events_details", "/event", ""};

    /** אפליקציות שאפשר לבחור (מופיעות במסך האפליקציות): {שם, חבילה}; לוחות שנה קודם. */
    static List<String[]> candidates(Context c) {
        android.content.pm.PackageManager pm = c.getPackageManager();
        android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_MAIN)
                .addCategory(android.content.Intent.CATEGORY_LAUNCHER);
        List<String[]> cal = new ArrayList<>(), rest = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        seen.add(c.getPackageName());
        try {
            for (android.content.pm.ResolveInfo r : pm.queryIntentActivities(i, 0)) {
                String p = r.activityInfo.packageName;
                if (!seen.add(p)) continue;
                String label = r.loadLabel(pm).toString();
                String low = (p + " " + label).toLowerCase(java.util.Locale.ROOT);
                boolean isCal = low.contains("calendar") || low.contains("jewish") || low.contains("heb")
                        || low.contains("luach") || label.contains("לוח") || label.contains("שנה");
                (isCal ? cal : rest).add(new String[]{label, p});
            }
        } catch (Throwable t) {
            Files.log("HebQin: " + t);
        }
        java.util.Comparator<String[]> byName = new java.util.Comparator<String[]>() {
            @Override public int compare(String[] a, String[] b) { return a[0].compareTo(b[0]); }
        };
        java.util.Collections.sort(cal, byName);
        java.util.Collections.sort(rest, byName);
        cal.addAll(rest);
        return cal;
    }

    private static final Pattern DATE = Pattern.compile("^(\\d{1,2})-(\\d{1,2})-(\\d{4})(?:\\s+(\\d{1,2}):(\\d{2}))?");

    private static final Pattern ISO = Pattern.compile("^(\\d{4})-(\\d{1,2})-(\\d{1,2})(?:[T\\s]+(\\d{1,2}):(\\d{2}))?");

    /** שורה אחת -> אירוע, או null אם התאריך לא נקרא. */
    static Event fromRow(long id, String desc, String from, int recurrence, int reminder) {
        if (from == null) return null;
        Matcher m = DATE.matcher(from.trim());
        int d, mo, y;
        String hh, mm;
        if (m.find()) {
            d = Integer.parseInt(m.group(1));
            mo = Integer.parseInt(m.group(2));
            y = Integer.parseInt(m.group(3));
            hh = m.group(4);
            mm = m.group(5);
        } else {
            // גם תאריך בתבנית yyyy-MM-dd או yyyy-MM-ddTHH:mm (ליתר ביטחון, יש גרסאות ששומרות כך)
            Matcher iso = ISO.matcher(from.trim());
            if (!iso.find()) return null;
            y = Integer.parseInt(iso.group(1));
            mo = Integer.parseInt(iso.group(2));
            d = Integer.parseInt(iso.group(3));
            hh = iso.group(4);
            mm = iso.group(5);
        }
        if (mo < 1 || mo > 12 || d < 1 || d > 31) return null;
        long rd = Event.parseIso(String.format(java.util.Locale.ROOT, "%04d-%02d-%02d", y, mo, d));
        if (rd < 0) return null;
        Event e = new Event();
        e.uid = "hebqin-" + id;
        e.title = desc == null || desc.trim().length() == 0 ? "(בלי שם)" : desc.trim();
        e.type = recurrence >= 0 && recurrence <= 6 ? recurrence : Event.ONCE;
        e.setBase(rd);
        if (hh != null) {
            int t = Integer.parseInt(hh) * 60 + Integer.parseInt(mm);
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
        for (Uri u : uris(c)) {
            List<Event> l = read(c, u);
            if (l != null) return l;
        }
        return null;
    }

    private static List<Event> read(Context c, Uri uri) {
        Cursor cur;
        try {
            cur = c.getContentResolver().query(uri, null, null, null, null);
        } catch (Throwable t) {
            Files.log("HebQin: " + uri + ": " + t);
            return null;
        }
        if (cur == null) {
            Files.log("HebQin: " + uri + " - אין תשובה");
            return null;
        }
        Files.log("HebQin: קורא מ-" + uri + " (" + cur.getCount() + " שורות)");
        List<Event> out = new ArrayList<>();
        try {
            int iId = cur.getColumnIndex("_id"), iDesc = col(cur, "eventDescription", "description", "title"),
                    iFrom = col(cur, "fromDateAndTime", "from_date_and_time", "fromDate"), iRec = col(cur, "_recurrence", "recurrence"),
                    iRem = col(cur, "_reminder", "reminder");
            if (iFrom < 0) {
                // לא הטבלה שחיפשנו: רושמים את העמודות ביומן, כדי לדעת מה יש באפליקציה הזו
                Files.log("HebQin: " + uri + " - אין עמודת תאריך. עמודות: " + java.util.Arrays.toString(cur.getColumnNames()));
                return null;
            }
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

    /** העמודה הראשונה שקיימת מבין השמות. */
    private static int col(Cursor cur, String... names) {
        for (String n : names) {
            int i = cur.getColumnIndex(n);
            if (i >= 0) return i;
        }
        return -1;
    }

    static boolean installed(Context c) {
        try {
            c.getPackageManager().getPackageInfo(pkg(c), 0);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** מסך הייבוא: תצוגה מקדימה ואישור. */
    static void importWithPreview(final Base a) {
        final List<Event> all = read(a);
        final String nm = name(a);
        if (all == null) {
            a.ui.message("ייבוא מ-" + nm, installed(a)
                    ? "לא הצלחתי לקרוא את האירועים מ-" + nm + " (אולי האפליקציה מושבתת, או שזו לא אפליקציית הלוח העברי). "
                            + "אפשר לבחור אפליקציה אחרת בהגדרות, בשורה \"אפליקציית הלוח העברי\". אם השבתת אותה - אפשר להחזיר אותה בהגדרות, לייבא, ולהשבית שוב.\n\n"
                            + "פרטי הניסיון נשמרו בקובץ luach-log.txt בתיקיית Ozer - אפשר לשלוח אותו כדי שנבדוק."
                    : nm + " לא מותקן במכשיר. אפשר לבחור את אפליקציית הלוח העברי בהגדרות.");
            return;
        }
        final List<Event> fresh = new ArrayList<>();
        Store st = Store.get(a);
        for (Event e : all) if (st.byUid(e.uid) == null) fresh.add(e);
        if (fresh.isEmpty()) {
            a.ui.message("ייבוא מ-" + nm, all.isEmpty() ? "אין אירועים ב-" + nm + "." : "כל " + all.size() + " האירועים כבר יובאו.");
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
                .append("אחרי הייבוא כדאי לכבות את התזכורות ב-" + nm + ", כדי שלא יגיעו פעמיים.");
        a.ui.confirm("ייבוא מ-" + nm, sb.toString(), "ייבוא", "ביטול", new Runnable() {
            @Override public void run() {
                Store s = Store.get(a);
                for (Event e : fresh) s.putRaw(e);
                Store.changed(a);
                a.ui.message("ייבוא מ-" + nm, "יובאו " + fresh.size() + " אירועים.");
            }
        }, null);
    }
}
