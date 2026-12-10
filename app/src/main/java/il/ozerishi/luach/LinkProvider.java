package il.ozerishi.luach;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * ממשק החיבור לעוזר ולאפליקציות הנלוות: content://il.ozerishi.luach.link, דרך call() בלבד.
 * ההרשאה il.ozerishi.permission.LINK (signature) - call() לא נבדק אוטומטית מול android:permission,
 * לכן בודקים ידנית. החוזה: docs/link.md.
 */
public class LinkProvider extends ContentProvider {
    static final String PERMISSION = "il.ozerishi.permission.LINK";

    @Override public boolean onCreate() {
        return true;
    }

    @Override public Bundle call(String method, String arg, Bundle extras) {
        final Context c = getContext();
        if (c == null) return toBundle(LinkCore.err("no context"));
        if (c.checkCallingOrSelfPermission(PERMISSION) != PackageManager.PERMISSION_GRANTED) {
            throw new SecurityException("נדרשת ההרשאה " + PERMISSION);
        }
        try {
            Files.initLog(c);
            LinkCore.Repo repo = new LinkCore.Repo() {
                @Override public List<Event> all() { return Store.get(c).all(); }

                @Override public long put(Event e) { return Store.put(c, e); }

                @Override public boolean delete(long id) { return Store.delete(c, id); }
            };
            return toBundle(LinkCore.handle(method, arg, toMap(extras), repo, MainActivity.today(),
                    Prefs.rules(c), Updater.current(c)));
        } catch (Throwable t) {
            Files.log("Link " + method + ": " + t);
            return toBundle(LinkCore.err("שגיאה: " + t.getMessage()));
        }
    }

    static Map<String, Object> toMap(Bundle b) {
        Map<String, Object> m = new LinkedHashMap<>();
        if (b == null) return m;
        for (String k : b.keySet()) m.put(k, b.get(k));
        return m;
    }

    static Bundle toBundle(Map<String, Object> m) {
        Bundle b = new Bundle();
        for (Map.Entry<String, Object> e : m.entrySet()) {
            Object v = e.getValue();
            String k = e.getKey();
            if (v == null) b.putString(k, null);
            else if (v instanceof Boolean) b.putBoolean(k, (Boolean) v);
            else if (v instanceof Integer) b.putInt(k, (Integer) v);
            else if (v instanceof Long) b.putLong(k, (Long) v);
            else b.putString(k, String.valueOf(v));
        }
        return b;
    }

    // אין טבלאות - רק call()
    @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) { return null; }

    @Override public String getType(Uri u) { return null; }

    @Override public Uri insert(Uri u, ContentValues v) { return null; }

    @Override public int delete(Uri u, String s, String[] a) { return 0; }

    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
