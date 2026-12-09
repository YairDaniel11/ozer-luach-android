package il.ozerishi.luach;

/**
 * "קפיצה לתאריך": טקסט חופשי -> RD. עברי ("כ"ג אדר", "י' שבט תשפ"ח", "ט"ו בשבט"),
 * לועזי ("12.3.2027", "5 במרץ"), או שנה עברית לבדה ("תשפ"ח" - א' בתשרי). -1 אם לא הובן.
 * בלי שנה - המופע הקרוב (היום או אחריו). "אדר" סתם בשנה מעוברת - אדר א'.
 */
final class Jump {
    private Jump() { }

    static long parse(String text, long today) {
        if (text == null) return -1;
        String t = text.trim().replace('׳', '\'').replace('״', '"');
        if (t.length() == 0) return -1;
        DateTalk.Heb h = DateTalk.hebrew(t);
        if (h != null) {
            int year = hebYear(h.rest);
            if (year > 0) {
                int m = DateTalk.month(h.kind, year);
                if (h.day > HebDate.daysInMonth(year, m)) return -1;
                return HebDate.rdOf(year, m, h.day);
            }
            java.util.List<long[]> l = DateTalk.hebRds(h, today, DateTalk.UPCOMING);
            return l.isEmpty() ? -1 : l.get(0)[0];
        }
        int[] g = DateTalk.gregorian(t);
        if (g != null) {
            int thisYear = HebDate.toCalendar(today).get(java.util.Calendar.YEAR);
            return DateTalk.gregRd(g, today, thisYear);
        }
        int year = hebYear(t);
        if (year > 0) return HebDate.newYear(year);
        return -1;
    }

    /** שנה עברית במילה אחת: "תשפ"ח" / "התשפ"ח" / "5788". 0 אם אין. */
    static int hebYear(String s) {
        for (String w : s.trim().split("\\s+")) {
            if (w.matches("5\\d{3}")) return Integer.parseInt(w);
            String letters = w.replace("\"", "").replace("'", "");
            if (letters.startsWith("ה") && letters.length() >= 4) letters = letters.substring(1);
            if ((w.contains("\"") || letters.length() >= 3) && letters.matches("ת[א-ת]{1,3}")) {
                int v = DateTalk.gematria(letters);
                if (v >= 400 && v < 1000) return 5000 + v;
            }
        }
        return 0;
    }
}
