package il.ozerishi.luach;

import android.content.Context;
import android.content.SharedPreferences;

/** העדפות המשתמש. מפתח חדש - להוסיף גם ל-Backup.PREF_KEYS (או להסביר למה לא). */
final class Prefs {
    private Prefs() {}

    static final int MODE_SYSTEM = 0, MODE_LIGHT = 1, MODE_DARK = 2;
    static final String[] MODE_NAMES = {"לפי המערכת", "בהיר", "כהה"};
    static final String[] SIZE_NAMES = {"רגיל", "גדול", "גדול מאוד"};
    static final float[] SIZES = {1.0f, 1.18f, 1.36f};

    /** כלל אדר לאירוע שנתי שנקבע ב"אדר" (שנה פשוטה) כשהשנה מעוברת. */
    static final String[] ADAR_NAMES = {"אדר א'", "אדר ב'", "בשני האדרים"};
    static final int ADAR_I = 0, ADAR_II = 1, ADAR_BOTH = 2;
    /** כלל יום ל' כשבחודש יש רק 29 ימים (חשוון, כסלו, אדר א'). */
    static final String[] DAY30_NAMES = {"כ\"ט באותו חודש", "א' בחודש שאחריו", "בשני הימים"};
    static final int D30_29 = 0, D30_NEXT = 1, D30_BOTH = 2;

    /** ברירות מחדל ומיגרציה מהגרסאות הישנות (שמרו אינדקס ברשימה קבועה). */
    private static final int[] OLD_MORNING_MIN = {360, 420, 480, 540, 600};
    private static final int[] OLD_EVENING_MIN = {-60, 960, 1020, 1080, 1140, 1200};
    /** ערך התזכורת בערב שלפני: מינוס = כך וכך דקות לפני השקיעה בעיר. */
    static final int EVENING_BEFORE_SUNSET = -60;
    static final String[] START_NAMES = {"לוח עברי (חודש עברי)", "לוח לועזי (חודש לועזי)"};

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("luach", Context.MODE_PRIVATE);
    }

    static SharedPreferences store(Context c) {
        return sp(c);
    }

    private static int clamp(int v, int n) {
        return v < 0 || v >= n ? 0 : v;
    }

    static int palette(Context c) { return sp(c).getInt("palette", Ui.ORIGINAL); }
    static void setPalette(Context c, int v) { sp(c).edit().putInt("palette", v).apply(); }

    static int mode(Context c) { return sp(c).getInt("mode", MODE_SYSTEM); }
    static void setMode(Context c, int v) { sp(c).edit().putInt("mode", v).apply(); }

    static int textSize(Context c) { return sp(c).getInt("size", 0); }
    static void setTextSize(Context c, int v) { sp(c).edit().putInt("size", v).apply(); }

    /** עיר לזמני היום (אינדקס ב-Zmanim.CITIES). */
    static int city(Context c) { return clamp(sp(c).getInt("city", 0), Zmanim.CITIES.length); }
    static void setCity(Context c, int v) { sp(c).edit().putInt("city", v).apply(); }

    /** הדלקת נרות: אינדקס ב-Zmanim.CANDLE_NAMES. */
    static int candles(Context c) { return clamp(sp(c).getInt("candles", 0), Zmanim.CANDLE_NAMES.length); }
    static void setCandles(Context c, int v) { sp(c).edit().putInt("candles", v).apply(); }

    /** המסך הראשי מציג חודש עברי (false) או לועזי (true). */
    // ---------- וידג'ט ----------
    static final String[] WIDGET_BG_NAMES = {"כחול כהה", "שחור", "בהיר", "שקוף - כתב לבן", "שקוף - כתב כהה"};
    static final String[] WIDGET_SIZE_NAMES = {"קטן", "רגיל", "גדול", "גדול מאוד"};
    static int widgetBg(Context c) { return clamp(sp(c).getInt("widget_bg", 0), WIDGET_BG_NAMES.length); }
    static void setWidgetBg(Context c, int v) { sp(c).edit().putInt("widget_bg", v).apply(); }
    static int widgetSize(Context c) { return clamp(sp(c).getInt("widget_size", 1), WIDGET_SIZE_NAMES.length); }
    static void setWidgetSize(Context c, int v) { sp(c).edit().putInt("widget_size", v).apply(); }
    /** מתי האירוע הקרוב מופיע בווידג'ט. */
    static final int NEXT_DAY = 0, NEXT_DAY_BEFORE = 1, NEXT_ALWAYS = 2, NEXT_HIDDEN = 3;
    static final String[] WIDGET_NEXT_NAMES = {"יום האירוע בלבד", "יום האירוע ויום לפניו", "תמיד", "מוסתר"};
    /** "widget_next" הוא המפתח הישן (מוצג/מוסתר): מי שהסתיר נשאר מוסתר, והשאר עוברים לברירת המחדל. */
    static int widgetNext(Context c) {
        SharedPreferences p = sp(c);
        int v = p.getInt("widget_when", oldWidgetNext(p.getBoolean("widget_next", true)));
        return v < 0 || v >= WIDGET_NEXT_NAMES.length ? NEXT_DAY_BEFORE : v;
    }
    static int oldWidgetNext(boolean shown) { return shown ? NEXT_DAY_BEFORE : NEXT_HIDDEN; }
    static void setWidgetNext(Context c, int v) {
        sp(c).edit().putInt("widget_when", v).putBoolean("widget_next", v != NEXT_HIDDEN).apply();
    }

    /** חבילת אפליקציית הלוח העברי לייבוא (ריק = HebQin). תלוי מכשיר - לא בגיבוי. */
    static String hebqinPkg(Context c) { return sp(c).getString("hebqin_pkg", ""); }
    static void setHebqinPkg(Context c, String v) { sp(c).edit().putString("hebqin_pkg", v).apply(); }

    static boolean gregMode(Context c) { return sp(c).getBoolean("greg_mode", false); }
    static void setGregMode(Context c, boolean v) { sp(c).edit().putBoolean("greg_mode", v).apply(); }

    static int adarYahrzeit(Context c) { return clamp(sp(c).getInt("adar_yahrzeit", ADAR_BOTH), 3); }
    static void setAdarYahrzeit(Context c, int v) { sp(c).edit().putInt("adar_yahrzeit", v).apply(); }

    static int adarOther(Context c) { return clamp(sp(c).getInt("adar_other", ADAR_BOTH), 3); }
    static void setAdarOther(Context c, int v) { sp(c).edit().putInt("adar_other", v).apply(); }

    static int day30(Context c) { return clamp(sp(c).getInt("day30", D30_BOTH), 3); }
    static void setDay30(Context c, int v) { sp(c).edit().putInt("day30", v).apply(); }

    static Rules.Settings rules(Context c) {
        return new Rules.Settings(adarYahrzeit(c), adarOther(c), day30(c));
    }

    /** שעת תזכורת הבוקר, בדקות מחצות (בחירה חופשית; מפתח חדש "morning_min"). */
    static int morningMin(Context c) {
        SharedPreferences p = sp(c);
        if (p.contains("morning_min")) return Math.max(0, Math.min(1439, p.getInt("morning_min", 480)));
        return OLD_MORNING_MIN[clamp(p.getInt("morning", 2), OLD_MORNING_MIN.length)];
    }
    static void setMorningMin(Context c, int v) { sp(c).edit().putInt("morning_min", v).apply(); }

    /** שעת תזכורת הערב שלפני: דקות מחצות, או EVENING_BEFORE_SUNSET. */
    static int eveningMin(Context c) {
        SharedPreferences p = sp(c);
        if (p.contains("evening_min")) {
            int v = p.getInt("evening_min", EVENING_BEFORE_SUNSET);
            return v < 0 ? EVENING_BEFORE_SUNSET : Math.min(1439, v);
        }
        return OLD_EVENING_MIN[clamp(p.getInt("evening", 0), OLD_EVENING_MIN.length)];
    }
    static void setEveningMin(Context c, int v) { sp(c).edit().putInt("evening_min", v).apply(); }

    /** מצב מכשיר: 0 זיהוי אוטומטי, 1 מכשיר מקשים, 2 מסך מגע. */
    static final String[] DEVICE_NAMES = {"זיהוי אוטומטי", "מכשיר מקשים", "מסך מגע"};
    static int device(Context c) { return clamp(sp(c).getInt("device", 0), DEVICE_NAMES.length); }
    static void setDevice(Context c, int v) { sp(c).edit().putInt("device", v).apply(); }

    /** האם זה מכשיר מקשים (ניווט במקשי חצים): לפי ההגדרה, ובאוטומטי - לפי תצורת המכשיר. */
    static boolean keypad(Context c) {
        int d = device(c);
        if (d == 1) return true;
        if (d == 2) return false;
        android.content.res.Configuration cf = c.getResources().getConfiguration();
        return cf.keyboard == android.content.res.Configuration.KEYBOARD_12KEY
                || cf.navigation == android.content.res.Configuration.NAVIGATION_DPAD
                || cf.navigation == android.content.res.Configuration.NAVIGATION_TRACKBALL
                || cf.navigation == android.content.res.Configuration.NAVIGATION_WHEEL;
    }

    /** הזמן האחרון שעד אליו נשלחו תזכורות (כדי לא לשלוח פעמיים, ולהשלים תזכורות שהוחמצו בזמן כיבוי). */
    static long lastFired(Context c) { return sp(c).getLong("last_fired", 0); }
    static void setLastFired(Context c, long t) { sp(c).edit().putLong("last_fired", t).apply(); }

    static boolean autoUpdate(Context c) { return sp(c).getBoolean("auto_update", true); }
    static void setAutoUpdate(Context c, boolean v) { sp(c).edit().putBoolean("auto_update", v).apply(); }

    static long lastUpdateCheck(Context c) { return sp(c).getLong("update_check", 0); }
    static void setLastUpdateCheck(Context c, long t) { sp(c).edit().putLong("update_check", t).apply(); }

    static String postponedTag(Context c) { return sp(c).getString("postponed_tag", ""); }
    static long postponedAt(Context c) { return sp(c).getLong("postponed_at", 0); }
    static void setPostponed(Context c, String tag, long at) {
        sp(c).edit().putString("postponed_tag", tag).putLong("postponed_at", at).apply();
    }

    /** גיבוי אוטומטי אחרי כל שינוי באירועים. */
    static boolean autoBackup(Context c) { return sp(c).getBoolean("auto_backup", true); }
    static void setAutoBackup(Context c, boolean v) { sp(c).edit().putBoolean("auto_backup", v).apply(); }

    /** כבר הוצעה שחזור מגיבוי כשהרשימה ריקה (פעם אחת). */
    static boolean restoreOffered(Context c) { return sp(c).getBoolean("restore_offered", false); }
    static void setRestoreOffered(Context c) { sp(c).edit().putBoolean("restore_offered", true).apply(); }

    /** המסך האחרון שהיה פתוח (Base.screenKey) ומתי. מצב מכשיר - לא בגיבוי. */
    static String lastScreen(Context c) { return sp(c).getString("last_screen", null); }
    static long lastScreenAt(Context c) { return sp(c).getLong("last_screen_at", 0); }
    static void setLastScreen(Context c, String key) {
        sp(c).edit().putString("last_screen", key).putLong("last_screen_at", System.currentTimeMillis()).apply();
    }

    /** שעת ההתראה שאירוע חדש מתחיל בה: דקות מחצות, או -1 = לפי ההגדרות (בבוקר / בערב שלפני). */
    static int newRemindMin(Context c) {
        int v = sp(c).getInt("new_remind_min", -2);
        if (v == -2) return morningMin(c);
        return v < 0 ? -1 : Math.min(1439, v);
    }
    static void setNewRemindMin(Context c, int v) { sp(c).edit().putInt("new_remind_min", v).apply(); }

    /** באירוע חדש - חלונית בחירת שעת ההתראה קופצת כשיורדים מההערה (אחרת - רק בלחיצה על "שעת התראה"). */
    static boolean askRemind(Context c) { return sp(c).getBoolean("ask_remind", true); }
    static void setAskRemind(Context c, boolean v) { sp(c).edit().putBoolean("ask_remind", v).apply(); }

    /** מזהה לוח המערכת שאליו ייצאנו (CalendarContract), או -1. */
    static long sysCalendar(Context c) { return sp(c).getLong("sys_calendar", -1); }
    static void setSysCalendar(Context c, long id) { sp(c).edit().putLong("sys_calendar", id).apply(); }
}
