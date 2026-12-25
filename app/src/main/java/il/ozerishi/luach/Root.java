package il.ozerishi.luach;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * פעולות root אופציונליות (רק אם יש su): גיבוי הנתונים של HebQin ל-Ozer/originals/ והשבתתו (pm disable-user),
 * והחזרתו (pm enable). שום דבר כאן לא נדרש לשאר האפליקציה. כל הפונקציות חוסמות - להריץ ברקע.
 */
final class Root {
    private Root() { }

    private static final String[] SU_PATHS = {"/system/xbin/su", "/system/bin/su", "/sbin/su", "/su/bin/su",
            "/system/sbin/su", "/vendor/bin/su", "/data/adb/magisk/su"};

    /** האם יש קובץ su במקום מוכר (בדיקה מהירה, בלי להריץ). */
    static boolean suPresent() {
        for (String p : SU_PATHS) if (new File(p).exists()) return true;
        return false;
    }

    /** מריץ פקודה כ-root; מחזיר {קוד יציאה, פלט}. קוד -1 = אין su / נדחה. */
    static Object[] run(String cmd) {
        Process p = null;
        try {
            p = Runtime.getRuntime().exec("su");
            OutputStream os = p.getOutputStream();
            os.write((cmd + "\nexit\n").getBytes("UTF-8"));
            os.flush();
            os.close();
            StringBuilder sb = new StringBuilder();
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
            BufferedReader er = new BufferedReader(new InputStreamReader(p.getErrorStream(), "UTF-8"));
            while ((line = er.readLine()) != null) sb.append(line).append('\n');
            int code = p.waitFor();
            return new Object[]{code, sb.toString().trim()};
        } catch (Throwable t) {
            return new Object[]{-1, String.valueOf(t.getMessage())};
        } finally {
            if (p != null) p.destroy();
        }
    }

    /** האם root באמת ניתן (מריץ id). */
    static boolean granted() {
        Object[] r = run("id");
        return (Integer) r[0] == 0 && ((String) r[1]).contains("uid=0");
    }

    static boolean hebqinEnabled(Context c) {
        try {
            return c.getPackageManager().getApplicationInfo(HebQin.pkg(c), 0).enabled;
        } catch (Throwable t) {
            return false;
        }
    }

    /** גיבוי databases ו-shared_prefs של HebQin. מחזיר את התיקייה, או null. */
    static File backup(Context c, StringBuilder log) {
        File dir = new File(new File(Files.dataDir(c), "originals"),
                "hebqin-" + new SimpleDateFormat("yyyy-MM-dd-HHmm", Locale.ROOT).format(new Date()));
        if (!dir.isDirectory() && !dir.mkdirs()) {
            log.append("לא הצלחתי ליצור את ").append(dir.getAbsolutePath());
            return null;
        }
        String src = "/data/data/" + HebQin.pkg(c);
        String d = dir.getAbsolutePath();
        Object[] r = run("cp -r " + src + "/databases '" + d + "/' 2>&1; cp -r " + src + "/shared_prefs '" + d + "/' 2>&1; "
                + PrivateCopy.shell("'" + d.replace("'", "'\\''") + "'", c.getApplicationInfo().uid) + "; ls -R '" + d + "'");
        log.append((String) r[1]);
        File db = new File(dir, "databases");
        if (!db.isDirectory() || db.list() == null || db.list().length == 0) return null;
        return dir;
    }

    /** גיבוי, ואז השבתה. מחזיר הודעה למשתמש. */
    static String backupAndDisable(Context c) {
        if (!granted()) return "אין הרשאת root (או שהבקשה נדחתה).";
        StringBuilder log = new StringBuilder();
        File dir = backup(c, log);
        if (dir == null) {
            Files.log("גיבוי HebQin: " + log);
            return "הגיבוי נכשל, ולכן HebQin לא הושבת.\n" + log;
        }
        Object[] r = run("pm disable-user " + HebQin.pkg(c) + " || pm disable " + HebQin.pkg(c));
        boolean ok = !hebqinEnabled(c);
        Files.log("השבתת HebQin: " + r[1]);
        return "הנתונים של HebQin גובו ל:\n" + dir.getAbsolutePath() + "\n\n"
                + (ok ? "HebQin הושבת. אפשר להחזיר אותו מכאן בכל רגע." : "ההשבתה לא הצליחה: " + r[1]);
    }

    static String enable(Context c) {
        if (!granted()) return "אין הרשאת root (או שהבקשה נדחתה).";
        Object[] r = run("pm enable " + HebQin.pkg(c));
        return hebqinEnabled(c) ? "HebQin הוחזר לפעולה." : "ההחזרה לא הצליחה: " + r[1];
    }
}
