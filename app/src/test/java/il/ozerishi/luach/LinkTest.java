package il.ozerishi.luach;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

/** ממשק החיבור (LinkCore) מול רשימה בזיכרון. */
public class LinkTest {
    static final class Mem implements LinkCore.Repo {
        final List<Event> l = new ArrayList<>();
        long next = 1;

        @Override public List<Event> all() { return l; }

        @Override public long put(Event e) {
            if (e.id <= 0) e.id = next++;
            if (e.uid == null || e.uid.length() == 0) e.uid = "u" + e.id;
            if (!l.contains(e)) l.add(e);
            return e.id;
        }

        @Override public boolean delete(long id) {
            for (Event e : l) if (e.id == id) return l.remove(e);
            return false;
        }
    }

    static final long TODAY = HebDate.fixedFromGregorian(2026, 12, 9); // כ"ט כסלו תשפ"ז

    private static Map<String, Object> call(String m, String arg, Mem r, Object... kv) {
        Map<String, Object> x = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) x.put((String) kv[i], kv[i + 1]);
        return LinkCore.handle(m, arg, x, r, TODAY, Rules.Settings.DEFAULT, "v1.test");
    }

    @Test public void infoAndUnknown() {
        Mem r = new Mem();
        Map<String, Object> m = call("info", null, r);
        assertEquals(true, m.get("ok"));
        assertEquals(1, m.get("api"));
        assertEquals(0, m.get("count"));
        assertEquals(false, call("nope", null, r).get("ok"));
        assertEquals("unsupported", call("nope", null, r).get("error"));
    }

    @Test public void addHebrewYahrzeitAndQuery() {
        Mem r = new Mem();
        Map<String, Object> a = call("add", null, r, "title", "סבא", "kind", "yahrzeit", "heb_month", 5, "heb_day", 10);
        assertEquals(a.toString(), true, a.get("ok"));
        Event e = r.l.get(0);
        assertEquals(Event.HEB_YEARLY, e.type);
        assertEquals(Event.R_EVENING, e.remind);
        assertEquals(5, e.hd == 10 ? e.hm : -1);
        long next = HebDate.rdOf(5787, 5, 10);
        assertEquals(Event.iso(next), a.get("next"));
        Map<String, Object> d = call("day", Event.iso(next), r);
        assertTrue((String) d.get("json"), ((String) d.get("json")).contains("סבא"));
        Map<String, Object> u = call("upcoming", null, r, "n", 3, "type", "yahrzeit");
        assertEquals(1, u.get("count"));
        assertEquals(0, call("upcoming", null, r, "type", "birthday").get("count"));
        assertEquals(false, call("upcoming", null, r, "type", "xyz").get("ok"));
    }

    @Test public void addGregorianAndEvents() {
        Mem r = new Mem();
        Map<String, Object> a = call("add", null, r, "title", "רופא", "date", "2026-12-20", "time", "09:30");
        assertEquals(true, a.get("ok"));
        assertEquals(Event.ONCE, r.l.get(0).type);
        assertEquals(570, r.l.get(0).time);
        Map<String, Object> ev = call("events", null, r, "from", "2026-12-01", "to", "2026-12-31");
        assertEquals(1, ev.get("count"));
        assertTrue(((String) ev.get("json")).contains("\"time\":\"9:30\""));
        assertEquals(false, call("events", null, r, "from", "2026-01-01", "to", "2028-01-01").get("ok"));
        assertEquals(false, call("add", null, r, "title", "x", "date", "2026-13-01").get("ok"));
        assertEquals(false, call("add", null, r, "title", "x", "date", "2026-12-01", "time", "26:00").get("ok"));
        assertEquals(false, call("add", null, r, "title", " ").get("ok"));
        assertEquals(false, call("add", null, r, "title", "x").get("ok"));
    }

    @Test public void deleteByIdOrUid() {
        Mem r = new Mem();
        call("add", null, r, "title", "א", "date", "2026-12-20");
        call("add", null, r, "title", "ב", "date", "2026-12-21");
        assertEquals(true, call("delete", "1", r).get("ok"));
        assertEquals(false, call("delete", "1", r).get("ok"));
        assertEquals(true, call("delete", null, r, "uid", "u2").get("ok"));
        assertTrue(r.l.isEmpty());
    }

    @Test public void dayInfo() {
        Map<String, Object> d = call("day", "2026-12-09", new Mem());
        assertEquals(true, d.get("ok"));
        assertTrue((String) d.get("hebrew"), ((String) d.get("hebrew")).contains("כסלו"));
        assertTrue((String) d.get("holiday"), ((String) d.get("holiday")).contains("חנוכה"));
        assertEquals(false, call("day", "bad", new Mem()).get("ok"));
    }

    /** בדיוק מה שהעוזר שולח (LuachLink.addHebrewYearly, ecosystem 2.4). */
    @Test public void ozerContract() {
        Mem r = new Mem();
        Map<String, Object> a = call("add", null, r, "repeat", "heb_year", "title", "יום זיכרון לאבא", "type", "yahrzeit",
                "heb_day", 10, "heb_month", "שבט", "source", "ozer");
        assertEquals(a.toString(), true, a.get("ok"));
        Event e = r.l.get(0);
        assertEquals(Event.HEB_YEARLY, e.type);
        assertEquals(Event.YAHRZEIT, e.kind);
        assertEquals(5, e.hm);
        assertEquals(10, e.hd);
        assertEquals("ozer", e.source);
        assertTrue((String) a.get("date"), ((String) a.get("date")).contains("שבט"));
        Map<String, Object> b = call("add", null, r, "repeat", "heb_year", "title", "יום הולדת ליוסי", "type", "birthday",
                "heb_day", 14, "heb_month", "אדר ב'", "source", "ozer");
        assertEquals(true, b.get("ok"));
        assertEquals(14, r.l.get(1).hm);
        assertEquals(Event.BIRTHDAY, r.l.get(1).kind);
        assertEquals(true, call("add", null, r, "repeat", "heb_year", "title", "x", "type", "other", "heb_day", 1, "heb_month", "ניסן").get("ok"));
        assertEquals(Event.GENERAL, r.l.get(2).kind);
        // רשימה ויום - עם heb
        Map<String, Object> u = call("upcoming", null, r, "n", 5, "type", "yahrzeit");
        assertEquals(1, u.get("count"));
        assertTrue(((String) u.get("json")).contains("\"heb\":"));
        assertTrue(call("day", null, r, "date", "2026-12-09").containsKey("heb"));
        // מחיקה לפי id שמגיע כ-long
        assertEquals(true, call("delete", null, r, "id", 1L).get("ok"));
    }

    @Test public void monthNames() {
        assertEquals(1, LinkCore.hebMonth("תשרי"));
        assertEquals(2, LinkCore.hebMonth("מרחשוון"));
        assertEquals(6, LinkCore.hebMonth("אדר"));
        assertEquals(13, LinkCore.hebMonth("אדר א'"));
        assertEquals(14, LinkCore.hebMonth("אדר ב"));
        assertEquals(7, LinkCore.hebMonth("ניסן"));
        assertEquals(11, LinkCore.hebMonth("אב"));
        assertEquals(5, LinkCore.hebMonth(5));
        assertEquals(0, LinkCore.hebMonth("שטויות"));
    }
}
