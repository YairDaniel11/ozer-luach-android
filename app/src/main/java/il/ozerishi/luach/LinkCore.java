package il.ozerishi.luach;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * הלוגיקה של ממשק החיבור (Link) - בלי אנדרואיד, כדי שתיבדק (LinkTest). LinkProvider ממיר Bundle <-> Map.
 * החוזה המלא: docs/link.md. api = 1; עולה רק כשמשהו נשבר.
 */
final class LinkCore {
    private LinkCore() { }

    static final int API = 1;
    static final int MAX_RANGE = 400, MAX_N = 50;

    /** גישה לאירועים (Store באפליקציה, רשימה בזיכרון בבדיקות). */
    interface Repo {
        List<Event> all();

        long put(Event e);

        boolean delete(long id);
    }

    static Map<String, Object> ok() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ok", true);
        m.put("api", API);
        return m;
    }

    static Map<String, Object> err(String msg) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ok", false);
        m.put("api", API);
        m.put("error", msg);
        return m;
    }

    static Map<String, Object> handle(String method, String arg, Map<String, Object> x, Repo repo, long today,
                                      Rules.Settings s, String version) {
        if (x == null) x = new LinkedHashMap<>();
        if (method == null) return err("unsupported");
        switch (method) {
            case "info": return info(repo, today, s, version);
            case "day": return day(arg != null ? arg : str(x, "date"), repo, today, s);
            case "events": return events(str(x, "from"), str(x, "to"), repo, s);
            case "upcoming": return upcoming(x, repo, today, s);
            case "add": return add(x, repo, today, s);
            case "delete": return delete(arg, x, repo);
            default: return err("unsupported");
        }
    }

    static String str(Map<String, Object> x, String k) {
        Object o = x.get(k);
        return o == null ? null : String.valueOf(o);
    }

    private static long rd(String iso, long def) {
        if (iso == null || iso.length() == 0) return def;
        return Event.parseIso(iso);
    }

    /** מופע אחד כ-JSON. */
    static Map<String, Object> occ(Event e, long rd) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.id);
        m.put("uid", e.uid);
        m.put("title", e.title);
        m.put("label", Rules.label(e, rd));
        m.put("type", Event.TYPE_KEYS[e.type]);
        m.put("kind", Event.KIND_KEYS[e.kind]);
        m.put("date", Event.iso(rd));
        String heb = HebDate.of(HebDate.toCalendar(rd)).toString();
        m.put("hebrew", heb);
        m.put("heb", heb); // השם בחוזה של העוזר (ecosystem 2.4)
        m.put("time", e.time < 0 ? null : Event.timeText(e.time));
        m.put("years", Rules.years(e, rd));
        m.put("note", e.note);
        return m;
    }

    private static List<Object> occurrences(List<Event> events, long from, long to, Rules.Settings s) {
        final List<Object[]> pairs = new ArrayList<>();
        for (Event e : events) for (long rd : Rules.occurrences(e, from, to, s)) pairs.add(new Object[]{rd, e});
        Collections.sort(pairs, new Comparator<Object[]>() {
            @Override public int compare(Object[] a, Object[] b) {
                long x = (Long) a[0], y = (Long) b[0];
                return x < y ? -1 : x > y ? 1 : ((Event) a[1]).title.compareTo(((Event) b[1]).title);
            }
        });
        List<Object> out = new ArrayList<>();
        for (Object[] p : pairs) out.add(occ((Event) p[1], (Long) p[0]));
        return out;
    }

    static Map<String, Object> info(Repo repo, long today, Rules.Settings s, String version) {
        Map<String, Object> m = ok();
        List<Event> all = repo.all();
        m.put("version", version);
        m.put("count", all.size());
        long best = -1;
        Event be = null;
        for (Event e : all) {
            long n = Rules.next(e, today, s);
            if (n >= 0 && (best < 0 || n < best)) {
                best = n;
                be = e;
            }
        }
        String sum = all.size() + " אירועים";
        if (be != null) sum += ", הקרוב: " + Rules.label(be, best) + " (" + (best == today ? "היום" : HebDate.of(HebDate.toCalendar(best))) + ")";
        m.put("summary", sum);
        return m;
    }

    static Map<String, Object> day(String date, Repo repo, long today, Rules.Settings s) {
        long rd = rd(date, today);
        if (rd < 0) return err("תאריך לא תקין: " + date + " (צריך yyyy-MM-dd)");
        DayInfo d = DayInfo.of(rd);
        Map<String, Object> m = ok();
        m.put("date", Event.iso(rd));
        m.put("hebrew", d.heb.toString());
        m.put("heb", d.heb.toString());
        m.put("weekday", DayInfo.DAYS[DayInfo.dow(rd)]);
        List<Object> labels = new ArrayList<Object>(d.labels);
        m.put("labels", Json.write(labels));
        StringBuilder hol = new StringBuilder();
        for (String l : d.labels) {
            if (l.startsWith("פרשת ")) continue;
            if (hol.length() > 0) hol.append(", ");
            hol.append(l);
        }
        m.put("holiday", hol.toString());
        String p = DayInfo.weekParasha(rd);
        m.put("parasha", p == null ? "" : p);
        m.put("omer", d.omer);
        m.put("holy", d.holy);
        int[] daf = DafYomi.of(rd);
        m.put("daf", daf == null ? "" : DafYomi.text(daf));
        m.put("json", Json.write(occurrences(repo.all(), rd, rd, s)));
        return m;
    }

    static Map<String, Object> events(String from, String to, Repo repo, Rules.Settings s) {
        long a = rd(from, -1), b = rd(to, -1);
        if (a < 0 || b < 0) return err("צריך from ו-to בפורמט yyyy-MM-dd");
        if (b < a) return err("to לפני from");
        if (b - a > MAX_RANGE) return err("טווח ארוך מדי (עד " + MAX_RANGE + " ימים)");
        Map<String, Object> m = ok();
        List<Object> l = occurrences(repo.all(), a, b, s);
        m.put("count", l.size());
        m.put("json", Json.write(l));
        return m;
    }

    static int num(Map<String, Object> x, String k, int def) {
        Object o = x.get(k);
        if (o instanceof Number) return ((Number) o).intValue();
        if (o instanceof String) {
            try {
                return Integer.parseInt(((String) o).trim());
            } catch (NumberFormatException e) {
                return def;
            }
        }
        return def;
    }

    /** המופע הבא של כל אירוע (כל אירוע פעם אחת), ממוין; סינון לפי type = סוג (kind) או חזרה. */
    static Map<String, Object> upcoming(Map<String, Object> x, Repo repo, long today, Rules.Settings s) {
        int n = Math.max(1, Math.min(MAX_N, num(x, "n", 5)));
        int days = Math.max(1, Math.min(MAX_RANGE, num(x, "days", MAX_RANGE)));
        String type = str(x, "type");
        if ("other".equals(type)) type = "general";
        int kind = Event.indexOf(Event.KIND_KEYS, type, -1), rec = Event.indexOf(Event.TYPE_KEYS, type, -1);
        if (type != null && type.length() > 0 && kind < 0 && rec < 0) return err("type לא מוכר: " + type);
        final List<Object[]> pairs = new ArrayList<>();
        for (Event e : repo.all()) {
            if (kind >= 0 && e.kind != kind) continue;
            if (rec >= 0 && e.type != rec) continue;
            long nx = Rules.next(e, today, s);
            if (nx >= 0 && nx <= today + days) pairs.add(new Object[]{nx, e});
        }
        Collections.sort(pairs, new Comparator<Object[]>() {
            @Override public int compare(Object[] a, Object[] b) {
                long p = (Long) a[0], q = (Long) b[0];
                return p < q ? -1 : p > q ? 1 : ((Event) a[1]).title.compareTo(((Event) b[1]).title);
            }
        });
        List<Object> out = new ArrayList<>();
        for (int i = 0; i < pairs.size() && i < n; i++) out.add(occ((Event) pairs.get(i)[1], (Long) pairs.get(i)[0]));
        Map<String, Object> m = ok();
        m.put("count", out.size());
        m.put("json", Json.write(out));
        return m;
    }

    static Map<String, Object> add(Map<String, Object> x, Repo repo, long today, Rules.Settings s) {
        String title = str(x, "title");
        if (title == null || title.trim().length() == 0) return err("חסר שם לאירוע (title)");
        if (title.length() > 200) return err("השם ארוך מדי");
        Event e = new Event();
        e.title = title.trim();
        String t = str(x, "type"), k = str(x, "kind"), repeat = str(x, "repeat");
        // חוזה העוזר (ecosystem 2.4): type = סוג האירוע (yahrzeit/birthday/other), repeat = החזרה (heb_year)
        if (k == null && t != null && ("other".equals(t) || Event.indexOf(Event.KIND_KEYS, t, -1) >= 0)) {
            k = "other".equals(t) ? "general" : t;
            t = repeat == null ? null : "heb_year".equals(repeat) ? "heb_yearly" : repeat;
        } else if (t == null && repeat != null) {
            t = "heb_year".equals(repeat) ? "heb_yearly" : repeat;
        }
        e.kind = Event.indexOf(Event.KIND_KEYS, k, -2);
        if (e.kind == -2) {
            if (k != null) return err("סוג אירוע לא מוכר: " + k);
            e.kind = Event.GENERAL;
        }
        e.type = Event.indexOf(Event.TYPE_KEYS, t, -2);
        if (e.type == -2) {
            if (t != null) return err("type לא מוכר: " + t);
            e.type = e.kind == Event.GENERAL ? Event.ONCE : Event.HEB_YEARLY;
        }
        String date = str(x, "date");
        int hm = hebMonth(x.get("heb_month")), hd = num(x, "heb_day", 0);
        if (date != null) {
            long rd = Event.parseIso(date);
            if (rd < 0) return err("תאריך לא תקין: " + date + " (צריך yyyy-MM-dd)");
            boolean sunset = Boolean.TRUE.equals(x.get("after_sunset")) || "true".equals(str(x, "after_sunset"));
            // אחרי השקיעה משנה רק אירוע לפי הלוח העברי
            sunset = sunset && e.hebrew();
            e.setBase(sunset ? rd + 1 : rd);
            e.afterSunset = sunset;
        } else if (hm >= 1 && hm <= 14 && hd >= 1 && hd <= 30) {
            int y = num(x, "heb_year", 0);
            if (y != 0 && (y < 3800 || y > 6000)) return err("heb_year לא תקין");
            if (y == 0) {
                // בלי שנה: המופע הקרוב (היום או אחריו)
                y = HebDate.yearOf(today);
                if (HebDate.rdOf(y, Rules.months(hm, y, Prefs.ADAR_I)[0], 1) + hd - 1 < today) y++;
            }
            int m = Rules.months(hm, y, Prefs.ADAR_I)[0];
            if (e.type == Event.ONCE && hd > HebDate.daysInMonth(y, m)) return err("אין יום כזה בחודש בשנה הזו");
            e.baseRd = HebDate.rdOf(y, m, Math.min(hd, HebDate.daysInMonth(y, m)));
            if (e.hebrew() || e.type == Event.ONCE) {
                e.hm = hm;
                e.hd = hd;
                if (e.type == Event.ONCE) e.setBase(e.baseRd);
            } else {
                e.setBase(e.baseRd);
            }
        } else {
            return err("צריך date (yyyy-MM-dd) או heb_month (1-14) ו-heb_day (1-30)");
        }
        String time = str(x, "time");
        if (time != null) {
            int tm = Event.parseTime(time);
            if (tm == -2) return err("שעה לא תקינה: " + time + " (צריך HH:mm)");
            e.time = tm;
        }
        String rem = str(x, "remind");
        e.remind = rem == null ? (e.kind == Event.GENERAL ? Event.R_MORNING : Event.R_EVENING) : Event.parseRemind(rem);
        String note = str(x, "note");
        e.note = note == null ? "" : note.trim();
        e.source = str(x, "source") != null ? str(x, "source") : "link";
        repo.put(e);
        Map<String, Object> m = ok();
        m.put("id", e.id);
        m.put("uid", e.uid);
        long nx = Rules.next(e, today, s);
        m.put("next", nx < 0 ? "" : Event.iso(nx));
        // date - טקסט להצגה בעוזר ("י' בשבט תשפ"ז (28.1.2027)")
        m.put("date", nx < 0 ? "" : HebDate.of(HebDate.toCalendar(nx)) + " (" + DayInfo.greg(nx) + ")");
        m.put("hebrew", nx < 0 ? "" : HebDate.of(HebDate.toCalendar(nx)).toString());
        m.put("json", Json.write(e.toMap()));
        return m;
    }

    private static final String[][] MONTH_NAMES = {
            {"תשרי"}, {"חשון", "חשוון", "מרחשון", "מרחשוון", "מר חשון"}, {"כסלו", "כסליו"}, {"טבת"}, {"שבט"},
            {"אדר"}, {"ניסן"}, {"אייר", "איר"}, {"סיון", "סיוון"}, {"תמוז"}, {"אב", "מנחם אב"}, {"אלול"}};

    /** heb_month: מספר (1-14), או שם החודש כפי שנאמר ("שבט", "אדר א'", "אדר ב'"). 0 = לא מוכר. */
    static int hebMonth(Object o) {
        if (o instanceof Number) return ((Number) o).intValue();
        if (o == null) return 0;
        String s = String.valueOf(o).trim().replace("\u05F3", "'").replace("\"", "").replaceFirst("^ב", "");
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException ignored) {
        }
        String n = s.replace("'", "").replaceAll("\\s+", " ").trim();
        if (n.equals("אדר א") || n.equals("אדר ראשון")) return 13;
        if (n.equals("אדר ב") || n.equals("אדר שני")) return 14;
        for (int i = 0; i < MONTH_NAMES.length; i++) for (String name : MONTH_NAMES[i]) if (n.equals(name)) return i + 1;
        return 0;
    }

    static Map<String, Object> delete(String arg, Map<String, Object> x, Repo repo) {
        long id = -1;
        String a = arg != null ? arg : str(x, "id");
        if (a != null) {
            try {
                id = Long.parseLong(a.trim());
            } catch (NumberFormatException ignored) {
            }
        }
        String uid = str(x, "uid");
        Event found = null;
        for (Event e : repo.all()) {
            if ((id > 0 && e.id == id) || (uid != null && uid.equals(e.uid))) {
                found = e;
                break;
            }
        }
        if (found == null) return err("לא מצאתי את האירוע");
        if (!repo.delete(found.id)) return err("המחיקה נכשלה");
        Map<String, Object> m = ok();
        m.put("id", found.id);
        m.put("title", found.title);
        return m;
    }
}
