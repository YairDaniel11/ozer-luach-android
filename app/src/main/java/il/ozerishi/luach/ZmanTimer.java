package il.ozerishi.luach;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * טיימר עד אחד מזמני היום (לחיצה על זמן ב-InfoActivity). הלוח לא מצלצל בעצמו: הטיימר נקבע באפליקציית השעון של
 * "עוזר אישי" דרך ממשק החיבור שלה (docs/link.md שם, timer_set) בלי לצאת מהלוח, ואם היא לא מותקנת -
 * בשעון של המערכת (SET_TIMER; לא בכל מכשיר יש כזה). החישובים טהורים - ZmanTimerTest.
 */
final class ZmanTimer {
    private ZmanTimer() { }

    static final String CLOCK = "il.ozerishi.clock";
    /** טיימר של המערכת מוגבל ל-24 שעות; זמן רחוק יותר הוא כמעט תמיד לחיצה בטעות על יום אחר. */
    static final long MAX = 24 * 3600 * 1000L;

    static final int READY = 0, PASSED = 1, FAR = 2;

    static int state(long at, long now) {
        return at <= now ? PASSED : at - now > MAX ? FAR : READY;
    }

    /** שם קצר לטיימר: בלי הסוגריים של שיטת החישוב. "צאת הכוכבים (8.5°)" - "צאת הכוכבים". */
    static String label(String name) {
        int i = name.indexOf(" (");
        return i > 0 ? name.substring(0, i) : name;
    }

    /** כמה נשאר, מעוגל למעלה לדקה: "דקה", "12 דקות", "שעה ו-5 דקות", "שעתיים". */
    static String left(long ms) {
        int t = (int) ((ms + 59999) / 60000), h = t / 60, m = t % 60;
        String hs = h == 0 ? "" : h == 1 ? "שעה" : h == 2 ? "שעתיים" : h + " שעות";
        String ms1 = m == 1 ? "דקה" : m + " דקות";
        if (h == 0) return ms1;
        if (m == 0) return hs;
        return hs + (m == 1 ? " ודקה" : " ו-" + ms1);
    }

    /** הטיימר יצלצל בתוך שבת או חג? "שבת" / "חג" / null. minutes - הזמן ביום today, shkia ו-tzeit שלו. */
    static String restDay(DayInfo today, DayInfo tomorrow, int minutes, int shkia, int tzeit) {
        if (today.holy && minutes < tzeit) return today.shabbat ? "שבת" : "חג";
        if (tomorrow.holy && minutes >= shkia) return tomorrow.shabbat ? "שבת" : "חג";
        return null;
    }

    // ---------- הפעלה ----------

    /** הופעל בשעון של עוזר אישי / כבר יש שם טיימר לזמן הזה / נפתח שעון אחר / אין איפה. */
    static final int STARTED = 0, EXISTS = 1, OPENED = 2, NONE = 3;

    static int start(Context c, long at, String label) {
        try {
            Bundle r = call(c, "timer_list", null);
            if (r != null && r.getBoolean("ok") && running(r.getString("json"), at)) return EXISTS;
            Bundle e = new Bundle();
            e.putInt("seconds", seconds(at, System.currentTimeMillis()));
            e.putString("label", label);
            r = call(c, "timer_set", e);
            if (r != null && r.getBoolean("ok")) return STARTED;
            Files.log("טיימר: השעון החזיר " + (r == null ? "כלום" : r.getString("error")));
        } catch (Throwable t) {
            // לא מותקן (Unknown URI), או חתימה אחרת
            Files.log("טיימר: אין חיבור לשעון - " + t);
        }
        try {
            c.startActivity(new Intent("android.intent.action.SET_TIMER")
                    .putExtra("android.intent.extra.alarm.LENGTH", seconds(at, System.currentTimeMillis()))
                    .putExtra("android.intent.extra.alarm.MESSAGE", label)
                    .putExtra("android.intent.extra.alarm.SKIP_UI", false));
            return OPENED;
        } catch (Throwable t) {
            Files.log("טיימר: אין שעון אחר - " + t);
            return NONE;
        }
    }

    private static Bundle call(Context c, String method, Bundle extras) {
        return c.getContentResolver().call(Uri.parse("content://" + CLOCK + ".link"), method, null, extras);
    }

    /** שניות עד הזמן, מעוגל למעלה: עיגול למטה היה מציג בשעון שעת סיום של דקה קודם (16:43:59.8). */
    static int seconds(long at, long now) {
        return (int) Math.max(1, (at - now + 999) / 1000);
    }

    /** טיימר פעיל שמסתיים באותה דקה (לחיצה שנייה על אותו זמן). */
    private static boolean running(String json, long at) throws Exception {
        if (json == null) return false;
        JSONArray a = new JSONArray(json);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.getJSONObject(i);
            if ("running".equals(o.optString("state")) && Math.abs(o.optLong("end_at") - at) < 30000) return true;
        }
        return false;
    }
}
