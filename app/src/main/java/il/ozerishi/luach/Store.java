package il.ozerishi.luach;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * שכבת הגישה היחידה לאירועים (SQLite פרטי, `luach.db`). כל שינוי עובר כאן, ואחריו:
 * תזמון התזכורות מחדש וגיבוי אוטומטי (changed).
 * הרשימה נשמרת גם בזיכרון (מעט אירועים; קריאה מהירה למסך החודש ול-Link).
 */
final class Store extends SQLiteOpenHelper {
    private static final int VERSION = 2;
    private static Store inst;
    private static List<Event> cache;

    private Store(Context c) {
        super(c.getApplicationContext(), "luach.db", null, VERSION);
    }

    static synchronized Store get(Context c) {
        if (inst == null) inst = new Store(c);
        return inst;
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE events (_id INTEGER PRIMARY KEY AUTOINCREMENT, uid TEXT UNIQUE, title TEXT NOT NULL,"
                + " type INTEGER, kind INTEGER, base_rd INTEGER, heb_month INTEGER, heb_day INTEGER,"
                + " after_sunset INTEGER, time INTEGER, remind INTEGER, note TEXT, created INTEGER, updated INTEGER, source TEXT,"
                + " remind_min INTEGER DEFAULT -1, kind_name TEXT)");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldV, int newV) {
        // ALTER TABLE בלבד - לעולם לא למחוק נתונים (הבאג של HebQin)
        if (oldV < 2) {
            db.execSQL("ALTER TABLE events ADD COLUMN remind_min INTEGER DEFAULT -1");
            db.execSQL("ALTER TABLE events ADD COLUMN kind_name TEXT");
        }
    }

    private static ContentValues values(Event e) {
        ContentValues v = new ContentValues();
        v.put("uid", e.uid);
        v.put("title", e.title);
        v.put("type", e.type);
        v.put("kind", e.kind);
        v.put("base_rd", e.baseRd);
        v.put("heb_month", e.hm);
        v.put("heb_day", e.hd);
        v.put("after_sunset", e.afterSunset ? 1 : 0);
        v.put("time", e.time);
        v.put("remind", e.remind);
        v.put("note", e.note);
        v.put("created", e.created);
        v.put("updated", e.updated);
        v.put("source", e.source);
        v.put("remind_min", e.remindMin);
        v.put("kind_name", e.kindName);
        return v;
    }

    private static Event read(Cursor c) {
        Event e = new Event();
        e.id = c.getLong(0);
        e.uid = c.getString(1);
        e.title = c.getString(2);
        e.type = c.getInt(3);
        e.kind = c.getInt(4);
        e.baseRd = c.getLong(5);
        e.hm = c.getInt(6);
        e.hd = c.getInt(7);
        e.afterSunset = c.getInt(8) != 0;
        e.time = c.getInt(9);
        e.remind = c.getInt(10);
        e.note = c.getString(11);
        if (e.note == null) e.note = "";
        e.created = c.getLong(12);
        e.updated = c.getLong(13);
        e.source = c.getString(14);
        e.remindMin = c.isNull(15) ? -1 : c.getInt(15);
        e.kindName = c.isNull(16) ? "" : c.getString(16);
        return e;
    }

    /** עותק של כל האירועים. */
    synchronized List<Event> all() {
        if (cache == null) {
            List<Event> l = new ArrayList<>();
            Cursor c = getReadableDatabase().query("events", new String[]{"_id", "uid", "title", "type", "kind", "base_rd",
                    "heb_month", "heb_day", "after_sunset", "time", "remind", "note", "created", "updated", "source",
                    "remind_min", "kind_name"},
                    null, null, null, null, "_id");
            try {
                while (c.moveToNext()) l.add(read(c));
            } finally {
                c.close();
            }
            cache = l;
        }
        List<Event> out = new ArrayList<>();
        for (Event e : cache) out.add(e.copy());
        return out;
    }

    synchronized Event byId(long id) {
        for (Event e : all()) if (e.id == id) return e;
        return null;
    }

    synchronized Event byUid(String uid) {
        for (Event e : all()) if (e.uid.equals(uid)) return e;
        return null;
    }

    synchronized int count() {
        return all().size();
    }

    /** הוספה או עדכון (לפי id). מחזיר את ה-id. בלי changed - הקורא מחליט (ייבוא של הרבה בבת אחת). */
    synchronized long putRaw(Event e) {
        long now = System.currentTimeMillis();
        if (e.uid == null || e.uid.length() == 0) e.uid = UUID.randomUUID().toString();
        if (e.created == 0) e.created = now;
        e.updated = now;
        SQLiteDatabase db = getWritableDatabase();
        if (e.id > 0) db.update("events", values(e), "_id=?", new String[]{String.valueOf(e.id)});
        else e.id = db.insertOrThrow("events", null, values(e));
        cache = null;
        return e.id;
    }

    synchronized boolean deleteRaw(long id) {
        int n = getWritableDatabase().delete("events", "_id=?", new String[]{String.valueOf(id)});
        cache = null;
        return n > 0;
    }

    /** הוספה/עדכון של אירוע אחד, ואחריו כל מה שתלוי באירועים. */
    static long put(Context c, Event e) {
        long id = get(c).putRaw(e);
        changed(c);
        return id;
    }

    static boolean delete(Context c, long id) {
        boolean ok = get(c).deleteRaw(id);
        if (ok) changed(c);
        return ok;
    }

    /** אחרי שינוי: תזכורות וגיבוי אוטומטי. */
    static void changed(Context c) {
        Alarms.schedule(c);
        Widget.updateAll(c);
        if (Prefs.autoBackup(c)) Backup.save(c, false);
    }
}
