package il.ozerishi.luach;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * גיבוי ושחזור: `Ozer/luach-backup.json` (או בתיקייה הפרטית באנדרואיד חדש) - כל האירועים וההגדרות.
 * גיבוי אוטומטי אחרי כל שינוי. הכותרת, הגיבוי הקודם (`luach-backup.prev.json`) ודחיית קובץ זר או גרסה חדשה -
 * לפי BackupFormat, כמו בשאר האפליקציות. באנדרואיד 10+ נשמר גם עותק ב-Documents/Ozer (SharedBackup).
 * שחזור = מיזוג לפי uid (לא מוחק אירועים קיימים). הבנייה והפענוח טהורים - BackupTest.
 */
final class Backup {
    private Backup() { }

    static final String FILE = "luach-backup.json", PREV = BackupFormat.prevName(FILE);
    /** שם הגיבוי הקודם בגרסאות קודמות - עדיין נקרא אם אין חדש. */
    static final String OLD_PREV = "luach-backup-prev.json";
    static final int FORMAT = 1;

    /** הגדרות שנכנסות לגיבוי (כולן int/boolean). מצב המכשיר (בדיקת עדכון, תזכורת אחרונה, לוח מערכת) - לא. */
    static final String[] INT_KEYS = {"palette", "mode", "size", "city", "candles", "adar_yahrzeit", "adar_other", "day30",
            "morning", "evening", "morning_min", "evening_min", "device",
            "widget_bg", "widget_size", "widget_when", "new_remind_min"};
    static final String[] BOOL_KEYS = {"greg_mode", "auto_update", "auto_backup", "widget_next", "ask_remind"};

    static final class Data {
        final List<Event> events = new ArrayList<>();
        final Map<String, Object> settings = new LinkedHashMap<>();
        int skipped;
    }

    static String build(List<Event> events, Map<String, Object> settings, String version) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("app", "il.ozerishi.luach");
        root.put("format", FORMAT);
        root.put("version", version);
        long now = System.currentTimeMillis();
        root.put("date", BackupFormat.dateText(now));
        root.put("time", now);
        List<Object> l = new ArrayList<>();
        for (Event e : events) l.add(e.toMap());
        root.put("events", l);
        root.put("settings", settings);
        return Json.pretty(root);
    }

    /** זורק IllegalArgumentException אם הקובץ לא גיבוי של הלוח. */
    static Data parse(String s) {
        Object o;
        try {
            o = Json.parse(s);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("זה לא קובץ גיבוי של הלוח.");
        }
        if (!(o instanceof Map)) throw new IllegalArgumentException("זה לא קובץ גיבוי של הלוח.");
        Map<?, ?> root = (Map<?, ?>) o;
        BackupFormat.check(root.get("app"), root.get("format"), "il.ozerishi.luach", FORMAT, "הלוח", false);
        Data d = new Data();
        Object ev = root.get("events");
        if (ev instanceof List) {
            for (Object x : (List<?>) ev) {
                Event e = x instanceof Map ? Event.fromMap((Map<?, ?>) x) : null;
                if (e == null) d.skipped++;
                else d.events.add(e);
            }
        }
        Object st = root.get("settings");
        if (st instanceof Map) {
            for (Map.Entry<?, ?> en : ((Map<?, ?>) st).entrySet()) d.settings.put(String.valueOf(en.getKey()), en.getValue());
        }
        // גיבוי מגרסה ישנה: האירוע בווידג'ט היה רק מוצג/מוסתר
        Object shown = d.settings.get("widget_next");
        if (shown instanceof Boolean && !d.settings.containsKey("widget_when")) {
            d.settings.put("widget_when", (long) Prefs.oldWidgetNext((Boolean) shown));
        }
        return d;
    }

    /** כמה אירועים יש בקובץ, או -1 אם אין/לא קריא. */
    static int countIn(File f) {
        try {
            return f.isFile() ? parse(Files.readUtf8(f)).events.size() : -1;
        } catch (Throwable t) {
            return -1;
        }
    }

    static File file(Context c) {
        return new File(Files.dataDir(c), FILE);
    }

    /** הגיבוי הקודם: השם האחיד, או השם הישן אם רק הוא קיים. */
    static File prevFile(Context c) {
        File p = new File(Files.dataDir(c), PREV);
        if (p.isFile()) return p;
        File old = new File(Files.dataDir(c), OLD_PREV);
        return old.isFile() ? old : p;
    }

    static Map<String, Object> settings(Context c) {
        SharedPreferences sp = Prefs.store(c);
        Map<String, Object> m = new LinkedHashMap<>();
        for (String k : INT_KEYS) if (sp.contains(k)) m.put(k, sp.getInt(k, 0));
        for (String k : BOOL_KEYS) if (sp.contains(k)) m.put(k, sp.getBoolean(k, false));
        return m;
    }

    /** שמירה. manual=false - גיבוי אוטומטי (שקט). מחזיר הודעה למשתמש. */
    static synchronized String save(Context c, boolean manual) {
        try {
            List<Event> events = Store.get(c).all();
            File f = file(c);
            File prev = prevFile(c);
            if (BackupFormat.rotate(countIn(f), countIn(prev))) {
                File p = new File(f.getParentFile(), PREV);
                p.delete();
                if (f.renameTo(p) && !p.equals(prev)) prev.delete(); // השם הישן כבר לא נחוץ
            }
            String text = build(events, settings(c), Updater.current(c));
            File tmp = new File(f.getPath() + ".tmp");
            Files.writeUtf8(tmp, text, false);
            if (!tmp.renameTo(f)) {
                f.delete();
                if (!tmp.renameTo(f)) throw new java.io.IOException("לא הצלחתי לשמור את " + f);
            }
            String copy = SharedBackup.saveCopy(c, FILE, text);
            return "נשמרו " + events.size() + " אירועים ב:\n" + f.getAbsolutePath()
                    + (copy != null && manual ? "\nועותק ב-" + copy : "");
        } catch (Throwable t) {
            Files.log("גיבוי: " + t);
            return "הגיבוי נכשל: " + t.getMessage();
        }
    }

    /** שחזור (מיזוג לפי uid) מקובץ. מחזיר הודעה למשתמש. */
    static String restore(Context c, File f, boolean withSettings) {
        try {
            return restoreText(c, Files.readUtf8(f), withSettings);
        } catch (Throwable t) {
            return "לא הצלחתי לקרוא את הגיבוי: " + t.getMessage();
        }
    }

    /** שחזור מטקסט של קובץ גיבוי (למשל קובץ שנבחר בבוחר הקבצים). זורק אם הקובץ לא גיבוי של הלוח. */
    static String restoreText(Context c, String text, boolean withSettings) {
        Data d = parse(text);
        Store st = Store.get(c);
        int added = 0, updated = 0;
        for (Event e : d.events) {
            Event old = e.uid.length() > 0 ? st.byUid(e.uid) : null;
            if (old != null) {
                e.id = old.id;
                updated++;
            } else {
                e.id = 0;
                added++;
            }
            st.putRaw(e);
        }
        if (withSettings) {
            SharedPreferences.Editor ed = Prefs.store(c).edit();
            for (String k : INT_KEYS) {
                Object v = d.settings.get(k);
                if (v instanceof Number) ed.putInt(k, ((Number) v).intValue());
            }
            for (String k : BOOL_KEYS) {
                Object v = d.settings.get(k);
                if (v instanceof Boolean) ed.putBoolean(k, (Boolean) v);
            }
            ed.apply();
        }
        Alarms.schedule(c);
        Widget.updateAll(c);
        return "שוחזרו " + added + " אירועים חדשים" + (updated > 0 ? " ועודכנו " + updated : "")
                + (d.skipped > 0 ? " (" + d.skipped + " לא נקראו)" : "") + ".";
    }
}
