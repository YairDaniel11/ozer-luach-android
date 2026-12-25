package il.ozerishi.luach;

import android.content.Context;

import java.io.File;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * לוחות הלימוד של דרשו: "העמוד היומי" (גמרא, עמוד ליום) ו"הדף היומי בהלכה" (משנה ברורה).
 * מועתק מ-ozer-ishi-android (StudyCalendar, ענף improvements, commit 63d05ca), עם קריאת JSON דרך Json שלנו.
 * הדף היומי בהלכה לא הולך בקצב קבוע, ולכן נלקח מהקובץ study_calendar.json (נארז ב-assets; קובץ חדש יותר
 * בתיקיית Ozer גובר). העמוד היומי - מהקובץ, ובלעדיו בחישוב (יומא ב. עד סוף חגיגה).
 */
final class StudyCalendar {
    private StudyCalendar() { }

    static final String FILE = "study_calendar.json";

    /** תאריך (yyyy-MM-dd) -> {עמוד יומי, דף יומי בהלכה}. */
    @SuppressWarnings("unchecked")
    static TreeMap<String, String[]> parse(String json) {
        TreeMap<String, String[]> out = new TreeMap<>();
        try {
            Object root = Json.parse(json);
            if (!(root instanceof Map)) return out;
            Object a = ((Map<String, Object>) root).get("schedule");
            if (!(a instanceof List)) return out;
            for (Object x : (List<Object>) a) {
                if (!(x instanceof Map)) continue;
                Map<String, Object> e = (Map<String, Object>) x;
                String d = str(e.get("gregorianDate"));
                if (!d.matches("\\d{4}-\\d{2}-\\d{2}")) continue;
                out.put(d, new String[]{str(e.get("amud_yomi")).trim(), str(e.get("daf_yomi_halacha")).trim()});
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    static String key(int y, int m, int d) {
        return String.format(Locale.ROOT, "%04d-%02d-%02d", y, m, d);
    }

    // ---------- העמוד היומי בחישוב ----------

    /** יומא ע. = 12 בספטמבר 2026 (א' תשרי תשפ"ז). */
    private static final long ANCHOR = HebDate.fixedFromGregorian(2026, 9, 12);
    /** המסכתות שבטווח החישוב: אינדקס ב-DafYomi.NAMES, ועמוד הסיום (דף*2 + 0 לעמוד א / 1 לעמוד ב). */
    private static final int[][] RANGE = {
            {5, 88 * 2},      // יומא - פח.
            {6, 56 * 2 + 1},  // סוכה - נו:
            {7, 40 * 2 + 1},  // ביצה - מ:
            {8, 35 * 2},      // ראש השנה - לה.
            {9, 31 * 2},      // תענית - לא.
            {10, 32 * 2},     // מגילה - לב.
            {11, 29 * 2},     // מועד קטן - כט.
            {12, 27 * 2},     // חגיגה - כז.
    };
    /** מספר העמוד של יומא ע. מתחילת הטווח (יומא ב.). */
    private static final int ANCHOR_INDEX = 70 * 2 - 4;

    /** [מסכת, דף, 0=א/1=ב], או null מחוץ לטווח הבטוח. */
    static int[] amud(long rd) {
        long n = ANCHOR_INDEX + (rd - ANCHOR);
        if (n < 0) return null;
        for (int[] m : RANGE) {
            int count = m[1] - 4 + 1; // מ-ב. (4) עד עמוד הסיום
            if (n < count) {
                int x = (int) n + 4;
                return new int[]{m[0], x / 2, x % 2};
            }
            n -= count;
        }
        return null;
    }

    /** "יומא ע." / "יומא ע:" - כמו בלוח. */
    static String amudText(int[] a) {
        return DafYomi.NAMES[a[0]] + " " + HebDate.gematria(a[1]).replaceAll("[\"'׳״]", "") + (a[2] == 0 ? "." : ":");
    }

    /** "יומא ע:" -> "יומא דף ע עמוד ב" (להקראה ולתצוגה). */
    static String spoken(String amud) {
        String s = amud.trim();
        if (s.endsWith(".")) return s.substring(0, s.length() - 1).replaceFirst(" (\\S+)$", " דף $1 עמוד א");
        if (s.endsWith(":")) return s.substring(0, s.length() - 1).replaceFirst(" (\\S+)$", " דף $1 עמוד ב");
        return s;
    }

    // ---------- טעינת הקובץ ----------

    private static TreeMap<String, String[]> cache;

    /** הלוח: קובץ בתיקיית Ozer שמכסה את התאריך גובר על זה שבאפליקציה. */
    static synchronized TreeMap<String, String[]> load(Context c, String day) {
        if (cache != null && cache.containsKey(day)) return cache;
        TreeMap<String, String[]> best = null;
        try {
            File f = new File(Files.dataDir(c), FILE);
            if (f.isFile() && f.length() < 2_000_000) best = parse(Files.readUtf8(f));
        } catch (Exception ignored) {
        }
        if (best == null || !best.containsKey(day)) {
            try {
                InputStream in = c.getAssets().open(FILE);
                TreeMap<String, String[]> t = parse(Files.readUtf8(in));
                if (best == null || best.isEmpty() || t.containsKey(day)) best = t;
            } catch (Exception ignored) {
            }
        }
        cache = best != null ? best : new TreeMap<String, String[]>();
        return cache;
    }
}
