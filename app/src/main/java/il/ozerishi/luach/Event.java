package il.ozerishi.luach;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * אירוע. סוגי החזרה באותם מספרים כמו `_recurrence` של HebQin (נוח לייבוא):
 * 0 חד-פעמי, 1 יומי, 2 שבועי, 3 חודשי לועזי, 4 חודשי עברי, 5 שנתי לועזי, 6 שנתי עברי.
 *
 * חודש עברי של אירוע (hm) - מספור קבוע שלא תלוי בשנה: 1 תשרי ... 5 שבט, 6 אדר (סתם), 7 ניסן ... 12 אלול,
 * 13 אדר א', 14 אדר ב'. "אדר" סתם בשנה מעוברת - לפי ההגדרה (Rules.Settings).
 */
final class Event {
    static final int ONCE = 0, DAILY = 1, WEEKLY = 2, GREG_MONTHLY = 3, HEB_MONTHLY = 4, GREG_YEARLY = 5, HEB_YEARLY = 6;
    static final String[] TYPE_NAMES = {"חד-פעמי", "כל יום", "כל שבוע", "כל חודש (לועזי)", "כל חודש (עברי)",
            "כל שנה (לועזי)", "כל שנה (עברי)"};
    /** שמות לממשק החיבור ולגיבוי. */
    static final String[] TYPE_KEYS = {"once", "daily", "weekly", "greg_monthly", "heb_monthly", "greg_yearly", "heb_yearly"};

    static final int GENERAL = 0, YAHRZEIT = 1, BIRTHDAY = 2, ANNIVERSARY = 3, MEETING = 4, APPOINTMENT = 5,
            PAYMENT = 6, TASK = 7, OTHER = 8;
    static final String[] KIND_NAMES = {"אירוע", "יום זיכרון", "יום הולדת", "יום נישואין", "פגישה", "תור",
            "תשלום", "משימה", "סוג אחר"};
    static final String[] KIND_KEYS = {"general", "yahrzeit", "birthday", "anniversary", "meeting", "appointment",
            "payment", "task", "other"};

    /** התראות (מסכה): בבוקר היום, בערב שלפני, שבוע לפני. */
    static final int R_MORNING = 1, R_EVENING = 2, R_WEEK = 4;
    static final String[] REMIND_NAMES = {"בבוקר היום", "בערב שלפני", "שבוע לפני"};
    static final String[] REMIND_KEYS = {"morning", "evening", "week"};

    static final String[] HEB_MONTH_NAMES = {"", "תשרי", "חשוון", "כסלו", "טבת", "שבט", "אדר", "ניסן", "אייר",
            "סיוון", "תמוז", "אב", "אלול", "אדר א'", "אדר ב'"};

    long id;
    /** מזהה יציב בין גיבויים ומכשירים. */
    String uid = "";
    String title = "";
    int type = ONCE;
    int kind = GENERAL;
    /** היום הראשון (RD). בסוגים העבריים - גם הגבול התחתון: אין מופעים לפניו. */
    long baseRd;
    /** חודש ויום עבריים (בסוגים העבריים). */
    int hm, hd;
    /** האירוע אחרי השקיעה (התאריך העברי כבר הוזז ליום הבא) - לתצוגה בלבד. */
    boolean afterSunset;
    /** שעה בדקות מחצות, או -1 = כל היום. */
    int time = -1;
    int remind;
    /** שעת ההתראה בדקות מחצות, או -1 = לפי ההגדרות (בוקר / ערב שלפני). */
    int remindMin = -1;
    /** שם הסוג כשהסוג "סוג אחר" (נכתב בידי המשתמש). */
    String kindName = "";
    String note = "";
    long created, updated;
    /** מקור: user / hebqin / link / backup. */
    String source = "user";

    Event copy() {
        Event e = new Event();
        e.id = id;
        e.uid = uid;
        e.title = title;
        e.type = type;
        e.kind = kind;
        e.baseRd = baseRd;
        e.hm = hm;
        e.hd = hd;
        e.afterSunset = afterSunset;
        e.time = time;
        e.remind = remind;
        e.remindMin = remindMin;
        e.kindName = kindName;
        e.note = note;
        e.created = created;
        e.updated = updated;
        e.source = source;
        return e;
    }

    /** אירוע שנתי מטבעו (זיכרון, הולדת, נישואין): כברירת מחדל שנתי עברי, עם שאלת "אחרי השקיעה". */
    boolean annual() {
        return kind == YAHRZEIT || kind == BIRTHDAY || kind == ANNIVERSARY;
    }

    /** שם הסוג לתצוגה ("סוג אחר" - השם שהמשתמש כתב). */
    String kindLabel() {
        if (kind == OTHER && kindName.trim().length() > 0) return kindName.trim();
        return KIND_NAMES[kind];
    }

    boolean hebrew() {
        return type == HEB_MONTHLY || type == HEB_YEARLY;
    }

    /** חודש האירוע (מספור קבוע) מתאריך עברי (מספור מתשרי, תלוי שנה). */
    static int eventMonth(int year, int month) {
        if (!HebDate.isLeap(year)) return month;
        if (month <= 5) return month;
        if (month == 6) return 13;
        if (month == 7) return 14;
        return month - 1;
    }

    /** קובע את baseRd, ובסוגים העבריים גם את hm/hd לפי התאריך העברי של baseRd. */
    void setBase(long rd) {
        baseRd = rd;
        HebDate h = HebDate.of(HebDate.toCalendar(rd));
        hm = eventMonth(h.year, h.month);
        hd = h.day;
    }

    /** "י' בשבט", "כל ט"ו בחודש" וכו' - תיאור התאריך לפי הסוג. */
    String dateText() {
        java.util.Calendar c = HebDate.toCalendar(baseRd);
        switch (type) {
            case DAILY: return "כל יום";
            case WEEKLY: return "כל יום " + DayInfo.DAYS[DayInfo.dow(baseRd)];
            case GREG_MONTHLY: return "כל " + c.get(java.util.Calendar.DAY_OF_MONTH) + " בחודש";
            case HEB_MONTHLY: return "כל " + HebDate.gematria(hd) + " בחודש העברי";
            case GREG_YEARLY: return c.get(java.util.Calendar.DAY_OF_MONTH) + " ב" + MainActivity.GREG_MONTHS[c.get(java.util.Calendar.MONTH)];
            case HEB_YEARLY: return HebDate.gematria(hd) + " ב" + HEB_MONTH_NAMES[hm];
            default: return DayInfo.greg(baseRd) + " - " + HebDate.of(c);
        }
    }

    static String timeText(int t) {
        return t < 0 ? "" : Zmanim.hm(t);
    }

    /** "12:30" -> 750, "" -> -1, שגוי -> -2. */
    static int parseTime(String s) {
        s = s == null ? "" : s.trim();
        if (s.length() == 0) return -1;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("^(\\d{1,2})(?:[:.](\\d{2}))?$").matcher(s);
        if (!m.find()) return -2;
        int h = Integer.parseInt(m.group(1)), mi = m.group(2) == null ? 0 : Integer.parseInt(m.group(2));
        if (h > 23 || mi > 59) return -2;
        return h * 60 + mi;
    }

    static int indexOf(String[] keys, String k, int def) {
        if (k == null) return def;
        for (int i = 0; i < keys.length; i++) if (keys[i].equals(k)) return i;
        return def;
    }

    // ---------- JSON (גיבוי וממשק החיבור) ----------

    static String iso(long rd) {
        java.util.Calendar c = HebDate.toCalendar(rd);
        return String.format(java.util.Locale.ROOT, "%04d-%02d-%02d", c.get(java.util.Calendar.YEAR),
                c.get(java.util.Calendar.MONTH) + 1, c.get(java.util.Calendar.DAY_OF_MONTH));
    }

    /** "2026-12-09" -> RD, או -1. */
    static long parseIso(String s) {
        if (s == null) return -1;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("^(\\d{4})-(\\d{1,2})-(\\d{1,2})$").matcher(s.trim());
        if (!m.find()) return -1;
        int y = Integer.parseInt(m.group(1)), mo = Integer.parseInt(m.group(2)), d = Integer.parseInt(m.group(3));
        if (mo < 1 || mo > 12 || d < 1 || d > 31) return -1;
        long rd = HebDate.fixedFromGregorian(y, mo, d);
        // 31.2 וכו' - נדחה
        java.util.Calendar c = HebDate.toCalendar(rd);
        if (c.get(java.util.Calendar.DAY_OF_MONTH) != d) return -1;
        return rd;
    }

    static String remindKeys(int r) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < REMIND_KEYS.length; i++) {
            if ((r & (1 << i)) == 0) continue;
            if (sb.length() > 0) sb.append(',');
            sb.append(REMIND_KEYS[i]);
        }
        return sb.toString();
    }

    static int parseRemind(String s) {
        int r = 0;
        if (s == null) return 0;
        for (String p : s.split(",")) {
            int i = indexOf(REMIND_KEYS, p.trim(), -1);
            if (i >= 0) r |= 1 << i;
        }
        return r;
    }

    Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("uid", uid);
        m.put("title", title);
        m.put("type", TYPE_KEYS[type]);
        m.put("kind", KIND_KEYS[kind]);
        m.put("date", iso(baseRd));
        m.put("heb_month", hm);
        m.put("heb_day", hd);
        m.put("after_sunset", afterSunset);
        m.put("time", time < 0 ? null : timeText(time));
        m.put("remind", remindKeys(remind));
        if (remindMin >= 0) m.put("remind_time", timeText(remindMin));
        m.put("kind_name", kindName);
        m.put("note", note);
        m.put("created", created);
        m.put("updated", updated);
        m.put("source", source);
        return m;
    }

    /** מהגיבוי. null אם חסר משהו חיוני. */
    static Event fromMap(Map<?, ?> m) {
        Event e = new Event();
        Object t = m.get("title");
        long rd = parseIso(str(m.get("date")));
        if (!(t instanceof String) || rd < 0) return null;
        e.title = (String) t;
        e.uid = str(m.get("uid"));
        e.type = indexOf(TYPE_KEYS, str(m.get("type")), ONCE);
        e.kind = indexOf(KIND_KEYS, str(m.get("kind")), GENERAL);
        e.setBase(rd);
        int hm = num(m.get("heb_month"), 0), hd = num(m.get("heb_day"), 0);
        if (hm >= 1 && hm <= 14 && hd >= 1 && hd <= 30) {
            e.hm = hm;
            e.hd = hd;
        }
        e.afterSunset = Boolean.TRUE.equals(m.get("after_sunset"));
        int time = parseTime(str(m.get("time")));
        e.time = time < 0 ? -1 : time;
        e.remind = parseRemind(str(m.get("remind")));
        int rt = parseTime(str(m.get("remind_time")));
        e.remindMin = rt < 0 ? -1 : rt;
        e.kindName = str(m.get("kind_name"));
        e.note = str(m.get("note"));
        e.created = lnum(m.get("created"), 0);
        e.updated = lnum(m.get("updated"), 0);
        String src = str(m.get("source"));
        e.source = src.length() > 0 ? src : "backup";
        return e;
    }

    static String str(Object o) {
        return o instanceof String ? (String) o : "";
    }

    static int num(Object o, int def) {
        return o instanceof Number ? ((Number) o).intValue() : def;
    }

    static long lnum(Object o, long def) {
        return o instanceof Number ? ((Number) o).longValue() : def;
    }
}
