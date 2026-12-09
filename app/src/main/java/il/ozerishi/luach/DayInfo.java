package il.ozerishi.luach;

import java.util.ArrayList;
import java.util.List;

/**
 * מה מיוחד ביום (RD): חגים וחול המועד, ערבי חג, צומות, ראש חודש, ספירת העומר ופרשת השבוע.
 * מנהג ארץ ישראל (כמו Holidays). פונקציות טהורות - נבדקות ב-DayInfoTest.
 */
final class DayInfo {
    final long rd;
    final HebDate heb;
    final List<String> labels = new ArrayList<>();
    /** שבת או יום טוב (צביעה בלוח). */
    boolean holy;
    boolean yomTov, fast, roshChodesh, shabbat;
    /** חג שאינו יום טוב (חנוכה, פורים, חול המועד...) - לסימון קטן בלוח. */
    boolean minor;
    int omer;
    /** בשבת: שם הפרשה (או null כשקוראים בחג). */
    String parasha;

    static final String[] DAYS = {"ראשון", "שני", "שלישי", "רביעי", "חמישי", "שישי", "שבת"};
    static final String[] DAY_LETTERS = {"א", "ב", "ג", "ד", "ה", "ו", "ש"};

    /** 0 = ראשון ... 6 = שבת (ב-RD: יום 1 הוא יום שני). */
    static int dow(long rd) {
        return (int) (((rd % 7) + 7) % 7);
    }

    private DayInfo(long rd) {
        this.rd = rd;
        java.util.Calendar c = HebDate.toCalendar(rd);
        heb = HebDate.of(c);
    }

    static DayInfo of(long rd) {
        DayInfo d = new DayInfo(rd);
        d.compute();
        return d;
    }

    private void compute() {
        int y = heb.year;
        shabbat = dow(rd) == 6;
        // ערבי חג (חגים גדולים בלבד)
        for (int yy = y; yy <= y + 1; yy++) {
            for (Holidays.Holiday h : Holidays.ALL) {
                if (!isMajor(h)) continue;
                if (Holidays.start(h, yy) - 1 == rd) labels.add("ערב " + h.name);
            }
        }
        for (Holidays.Holiday h : Holidays.ALL) {
            long s = Holidays.start(h, y);
            int k = (int) (rd - s);
            if (k < 0 || k >= h.days) continue;
            addHoliday(h, k);
        }
        // פורים קטן (י"ד ו-ט"ו באדר א')
        if (heb.leap && heb.month == 6 && (heb.day == 14 || heb.day == 15)) {
            labels.add(heb.day == 14 ? "פורים קטן" : "שושן פורים קטן");
            minor = true;
        }
        // ראש חודש: ל' בחודש, או א' בחודש (חוץ מתשרי)
        if (heb.day == 30) {
            int months = HebDate.isLeap(y) ? 13 : 12;
            if (heb.month < months) {
                labels.add("ראש חודש " + HebDate.monthName(y, heb.month + 1));
                roshChodesh = true;
            }
        } else if (heb.day == 1 && heb.month != 1) {
            labels.add("ראש חודש " + heb.monthName());
            roshChodesh = true;
        }
        omer = Holidays.omer(rd);
        if (shabbat) {
            String p = Parasha.of(rd);
            if (p != null && Parasha.isPortion(p)) {
                parasha = p;
                labels.add("פרשת " + p);
            }
        }
        holy = shabbat || yomTov;
        if (roshChodesh || fast) minor = true;
    }

    private static boolean isMajor(Holidays.Holiday h) {
        String n = h.name;
        return n.equals("ראש השנה") || n.equals("יום כיפור") || n.equals("סוכות") || n.equals("פסח") || n.equals("שבועות");
    }

    private void addHoliday(Holidays.Holiday h, int k) {
        String n = h.name;
        if (n.equals("ראש השנה")) {
            labels.add(k == 0 ? "ראש השנה א'" : "ראש השנה ב'");
            yomTov = true;
        } else if (n.equals("יום כיפור")) {
            labels.add(n);
            yomTov = true;
            fast = true;
        } else if (n.equals("סוכות")) {
            if (k == 0) {
                labels.add("סוכות");
                yomTov = true;
            } else {
                labels.add(k == 6 ? "הושענא רבה" : "חול המועד סוכות");
                minor = true;
            }
        } else if (n.equals("שמחת תורה")) {
            labels.add("שמיני עצרת - שמחת תורה");
            yomTov = true;
        } else if (n.equals("פסח")) {
            if (k == 0 || k == 6) {
                labels.add(k == 0 ? "פסח" : "שביעי של פסח");
                yomTov = true;
            } else {
                labels.add("חול המועד פסח");
                minor = true;
            }
        } else if (n.equals("שבועות")) {
            labels.add(n);
            yomTov = true;
        } else if (n.equals("חנוכה")) {
            labels.add(HebDate.gematria(k + 1) + " דחנוכה");
            minor = true;
        } else {
            labels.add(n);
            minor = true;
            if (h.postpone != 0 || n.equals("עשרה בטבת")) fast = true;
        }
    }

    /** "רביעי, כ"ט בכסלו תשפ"ז" */
    String title() {
        return DAYS[dow(rd)] + ", " + heb;
    }

    /** "9.12.2026" */
    static String greg(long rd) {
        java.util.Calendar c = HebDate.toCalendar(rd);
        return c.get(java.util.Calendar.DAY_OF_MONTH) + "." + (c.get(java.util.Calendar.MONTH) + 1) + "." + c.get(java.util.Calendar.YEAR);
    }

    /** פרשת השבוע של השבוע שבו נמצא היום (השבת הקרובה, או היום אם שבת). */
    static String weekParasha(long rd) {
        long s = rd + (6 - dow(rd));
        return Parasha.of(s);
    }

    /** האם מחר יום טוב או שבת (להדלקת נרות היום). */
    static boolean candlesToday(long rd) {
        DayInfo today = of(rd), tomorrow = of(rd + 1);
        return tomorrow.holy && !today.holy;
    }
}
