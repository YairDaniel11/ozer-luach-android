package il.ozerishi.luach;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

/** JSON משלנו, ושמירה/קריאה של הגיבוי. */
public class BackupTest {

    @Test public void jsonRoundTrip() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("s", "אבא ז\"ל\nשורה\\שנייה\t");
        m.put("n", 42L);
        m.put("neg", -7L);
        m.put("d", 1.5);
        m.put("t", true);
        m.put("z", null);
        m.put("l", Arrays.<Object>asList(1L, "x", false));
        for (String s : new String[]{Json.write(m), Json.pretty(m)}) {
            assertEquals(m, Json.parse(s));
        }
        assertEquals(new ArrayList<Object>(), Json.parse(" [ ] "));
    }

    @Test(expected = IllegalArgumentException.class)
    public void jsonBad() {
        Json.parse("{\"a\":1,}");
    }

    @Test public void backupRoundTrip() {
        List<Event> l = new ArrayList<>();
        Event a = new Event();
        a.uid = "u1";
        a.title = "אבא ז\"ל";
        a.type = Event.HEB_YEARLY;
        a.kind = Event.YAHRZEIT;
        a.setBase(HebDate.rdOf(5780, 5, 10));
        a.afterSunset = true;
        a.remind = Event.R_EVENING | Event.R_WEEK;
        a.note = "נר נשמה";
        l.add(a);
        Event b = new Event();
        b.uid = "u2";
        b.title = "פגישה";
        b.setBase(HebDate.fixedFromGregorian(2027, 3, 12));
        b.time = 18 * 60 + 30;
        l.add(b);
        Event c = new Event();
        c.uid = "u3";
        c.title = "אדר סתם";
        c.type = Event.HEB_YEARLY;
        c.setBase(HebDate.rdOf(5782, 6, 3)); // אדר א' בשנה מעוברת
        c.hm = 6; // אבל נבחר "אדר" סתם
        l.add(c);
        Map<String, Object> st = new LinkedHashMap<>();
        st.put("adar_yahrzeit", 1L);
        Backup.Data d = Backup.parse(Backup.build(l, st, "v1.1"));
        assertEquals(3, d.events.size());
        assertEquals(0, d.skipped);
        for (int i = 0; i < 3; i++) {
            Event x = l.get(i), y = d.events.get(i);
            assertEquals(x.uid, y.uid);
            assertEquals(x.title, y.title);
            assertEquals(x.type, y.type);
            assertEquals(x.kind, y.kind);
            assertEquals(x.baseRd, y.baseRd);
            assertEquals(x.hm, y.hm);
            assertEquals(x.hd, y.hd);
            assertEquals(x.afterSunset, y.afterSunset);
            assertEquals(x.time, y.time);
            assertEquals(x.remind, y.remind);
            assertEquals(x.note, y.note);
        }
        assertEquals(1L, d.settings.get("adar_yahrzeit"));
    }

    /** גיבוי מגרסה ישנה (האירוע בווידג'ט מוצג/מוסתר) מתורגם לבחירה החדשה; גיבוי חדש נשאר כמו שהוא. */
    @Test public void oldWidgetSetting() {
        Map<String, Object> st = new LinkedHashMap<>();
        st.put("widget_next", false);
        assertEquals((long) Prefs.NEXT_HIDDEN, parsed(st).get("widget_when"));
        st.put("widget_next", true);
        assertEquals((long) Prefs.NEXT_DAY_BEFORE, parsed(st).get("widget_when"));
        st.put("widget_when", (long) Prefs.NEXT_ALWAYS);
        assertEquals((long) Prefs.NEXT_ALWAYS, parsed(st).get("widget_when"));
        assertEquals(null, parsed(new LinkedHashMap<String, Object>()).get("widget_when"));
        assertEquals(true, Arrays.asList(Backup.INT_KEYS).contains("widget_when"));
    }

    private static Map<String, Object> parsed(Map<String, Object> st) {
        return Backup.parse(Backup.build(new ArrayList<Event>(), st, "v1.5")).settings;
    }

    @Test public void eventFieldParsing() {
        assertEquals(-1, Event.parseIso("2027-02-31"));
        assertEquals(HebDate.fixedFromGregorian(2027, 2, 28), Event.parseIso("2027-02-28"));
        assertEquals("2027-02-28", Event.iso(HebDate.fixedFromGregorian(2027, 2, 28)));
        assertEquals(-1, Event.parseTime(""));
        assertEquals(-2, Event.parseTime("25:00"));
        assertEquals(450, Event.parseTime("7:30"));
        assertEquals(Event.R_MORNING | Event.R_WEEK, Event.parseRemind("morning,week"));
        assertEquals("morning,week", Event.remindKeys(Event.R_MORNING | Event.R_WEEK));
    }

    @Test(expected = IllegalArgumentException.class)
    public void notOurBackup() {
        Backup.parse("{\"app\":\"other\"}");
    }

    @Test public void headerAndRejects() {
        String t = Backup.build(new ArrayList<Event>(), new LinkedHashMap<String, Object>(), "v1");
        Map<?, ?> root = (Map<?, ?>) Json.parse(t);
        assertEquals("il.ozerishi.luach", root.get("app"));
        org.junit.Assert.assertTrue(BackupFormat.time(root) > 0);
        assertEquals(16, String.valueOf(root.get("date")).length());
        assertRejects("{\"app\":\"il.ozerishi.notes\",\"format\":1}", "אפליקציה אחרת");
        assertRejects("{\"app\":\"il.ozerishi.luach\",\"format\":99}", "גרסה חדשה");
        assertRejects("{\"events\":[]}", "לא קובץ גיבוי");
        assertRejects("not json", "לא קובץ גיבוי");
        // גיבוי ישן עם "saved" עדיין נקרא
        assertEquals(0, Backup.parse("{\"app\":\"il.ozerishi.luach\",\"format\":1,\"saved\":5,\"events\":[]}").events.size());
        assertEquals("luach-backup.prev.json", Backup.PREV);
    }

    private static void assertRejects(String json, String part) {
        try {
            Backup.parse(json);
            org.junit.Assert.fail("expected reject: " + json);
        } catch (IllegalArgumentException e) {
            org.junit.Assert.assertTrue(e.getMessage(), e.getMessage().contains(part));
        }
    }
}
