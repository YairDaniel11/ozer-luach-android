package il.ozerishi.luach;

import android.content.Intent;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Calendar;

/**
 * המסך הראשי: חודש עברי או לועזי, ומתחתיו פרטי היום הנבחר.
 * מקשים: חצים - יום/שבוע (חץ למעלה מהשורה הראשונה - לחצי החודש והשנה), אישור - פתיחת היום, 1/3 - חודש הבא/קודם, 7/9 - שנה הבאה/קודמת,
 * ✱ - היום, # - עברי/לועזי, 0 - קפיצה לתאריך, תפריט - כל הפעולות.
 */
public class MainActivity extends Base implements MonthView.Listener {
    static final String EXTRA_RD = "rd";

    private MonthView month;
    private TextView title, subtitle, info;
    private View yearBack, monthBack, monthFwd, yearFwd;
    private long selected;
    /** מספר האירועים לכל יום ברשת המוצגת. */
    private final java.util.Map<Long, Integer> marks = new java.util.HashMap<>();
    private java.util.List<Event> events = new java.util.ArrayList<>();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        selected = b != null ? b.getLong(EXTRA_RD, today()) : getIntent().getLongExtra(EXTRA_RD, today());
        if (getIntent() != null && (getIntent().hasExtra(EXTRA_RD) || getIntent().hasExtra(Alarms.EXTRA_SEEN))) {
            Prefs.setLastScreen(this, null);
        }

        // פס הניווט (כמו בלוח המקורי): שנה/חודש קודם מימין, הבא משמאל, הכותרת באמצע (לחיצה = תפריט)
        // כל המסך בצבע הלוח (אפור במקור)
        root.setBackgroundColor(ui.calGrid);
        LinearLayout bar = ui.navBar();
        // מימין: שנה אחורה, חודש אחורה; משמאל: חודש קדימה, שנה קדימה (חיצים מצוירים, נגישים גם במקשים)
        yearBack = arrow(false, true, new Runnable() { @Override public void run() { shiftYear(-1); } });
        monthBack = arrow(false, false, new Runnable() { @Override public void run() { shiftMonth(-1); } });
        bar.addView(yearBack);
        bar.addView(monthBack);
        title = ui.text("", 18, ui.calNavText, false);
        title.setSingleLine(true);
        title.setGravity(android.view.Gravity.CENTER);
        title.setFocusable(true);
        title.setClickable(true);
        title.setBackgroundDrawable(ui.ghost(14));
        // לחיצה על החודש: קפיצה לחודש/שנה אחרים (בלוח עברי - תאריך עברי, בלועזי - לועזי)
        title.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { jump(); }
        });
        subtitle = ui.text("", 11, ui.calNavText, false);
        subtitle.setVisibility(View.GONE); // במקור - רק החודש והשנה
        bar.addView(title, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        monthFwd = arrow(true, false, new Runnable() { @Override public void run() { shiftMonth(1); } });
        yearFwd = arrow(true, true, new Runnable() { @Override public void run() { shiftYear(1); } });
        bar.addView(monthFwd);
        bar.addView(yearFwd);
        root.addView(bar, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        month = new MonthView(this, ui);
        month.setId(View.generateViewId());
        month.setListener(this);
        month.setMarks(new MonthView.Marks() {
            @Override public int events(long rd) {
                Integer n = marks.get(rd);
                return n == null ? 0 : n;
            }
        });
        LinearLayout.LayoutParams mp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ui.margins(mp, 3, 2, 3, 0);
        root.addView(month, mp);

        // תיאור היום הנבחר במרכז, מתחת ללוח (כמו במקור)
        ScrollView sv = new ScrollView(this);
        sv.setFocusable(false);
        sv.setVerticalScrollBarEnabled(false); // בלי פס גלילה בצד האירועים של היום
        info = ui.text("", 18, ui.calText, false);
        info.setGravity(android.view.Gravity.CENTER);
        if (ui.calShadow) info.setShadowLayer(ui.dp(1), 0, ui.dp(1), 0xFF333333);
        info.setPadding(ui.dp(8), ui.dp(8), ui.dp(8), ui.dp(6));
        sv.addView(info);
        LinearLayout.LayoutParams sp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1);
        ui.margins(sp, 6, 4, 6, 2);
        root.addView(sv, sp);

        // במכשיר מגע אין מקש תפריט: שורת כפתורים תחתונה (הגדרות משמאל, תפריט מימין)
        if (!Prefs.keypad(this)) {
            TextView bSettings = ui.tonal("הגדרות");
            bSettings.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { startActivity(new Intent(MainActivity.this, SettingsActivity.class)); }
            });
            TextView bEvents = ui.tonal("אירועים");
            bEvents.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { startActivity(new Intent(MainActivity.this, ListActivity.class)); }
            });
            TextView bMenu = ui.tonal("תפריט");
            bMenu.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { menu(); }
            });
            root.addView(ui.trio(bSettings, bEvents, bMenu),
                    Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        // במקשים: חץ למעלה מהשורה הראשונה מגיע לפס הניווט, וחץ למטה חוזר ללוח
        month.setNextFocusUpId(monthBack.getId());
        for (View v : new View[]{yearBack, monthBack, title, monthFwd, yearFwd}) v.setNextFocusDownId(month.getId());

        month.show(selected, Prefs.gregMode(this));
        loadMarks();
        month.requestFocus();
        updateTexts();
        Updater.autoCheck(this, ui);
        offerRestore();
    }

    /** התקנה חדשה (אין אירועים) ויש גיבוי עם אירועים - מציעים לשחזר, פעם אחת. */
    private void offerRestore() {
        if (Prefs.restoreOffered(this) || Store.get(this).count() > 0) return;
        Prefs.setRestoreOffered(this);
        final java.io.File f = Backup.file(this);
        int n = Backup.countIn(f);
        if (n <= 0) return;
        ui.confirm("נמצא גיבוי", "נמצא גיבוי של הלוח עם " + n + " אירועים:\n" + f.getAbsolutePath() + "\nלשחזר אותו?",
                "שחזור", "לא עכשיו", new Runnable() {
                    @Override public void run() {
                        String msg = Backup.restore(MainActivity.this, f, true);
                        themeGen++;
                        toast(msg);
                        recreate();
                    }
                }, null);
    }

    /** מחשב מחדש את סימוני האירועים לרשת המוצגת. */
    private void loadMarks() {
        events = Store.get(this).all();
        marks.clear();
        Rules.Settings s = Prefs.rules(this);
        for (Event e : events) {
            for (long rd : Rules.occurrences(e, month.firstCell(), month.lastCell(), s)) {
                Integer n = marks.get(rd);
                marks.put(rd, n == null ? 1 : n + 1);
            }
        }
        month.refresh();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putLong(EXTRA_RD, selected);
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        // נפתח מהתראה/מהעוזר ליום מסוים - לא משחזרים את המסך הקודם
        if (i.hasExtra(EXTRA_RD) || i.hasExtra(Alarms.EXTRA_SEEN)) Prefs.setLastScreen(this, null);
        if (i.hasExtra(EXTRA_RD)) go(i.getLongExtra(EXTRA_RD, today()));
    }

    /** כמה זמן אחרי היציאה עוד חוזרים למסך שהיה פתוח. */
    private static final long RESTORE_MS = 3 * 60 * 60 * 1000L;

    @Override protected void onResume() {
        // לפני super: Base מסמן את המסך הראשי כמסך הנוכחי
        String last = Prefs.lastScreen(this);
        long at = Prefs.lastScreenAt(this);
        super.onResume();
        if (last != null && !isFinishing() && System.currentTimeMillis() - at < RESTORE_MS && restoreScreen(last)) return;
        // היום התחלף בזמן שהמסך היה ברקע - מסמנים מחדש
        month.show(month.selected(), month.greg());
        loadMarks();
        updateTexts();
    }

    /**
     * המערכת סגרה את המסכים שמעל הלוח בזמן שהאפליקציה הייתה ברקע (זיכרון נמוך, או משגר שמאפס את המשימה):
     * פותחים מחדש את המסך שהיה פתוח (Base.screenKey). מחזיר true אם נפתח.
     */
    private boolean restoreScreen(String key) {
        try {
            String[] p = key.split(":");
            java.util.List<Intent> st = new java.util.ArrayList<>();
            if (p[0].equals("day") || p[0].equals("zmanim") || p[0].equals("limud") || p[0].equals("newevent")) {
                long rd = Long.parseLong(p[1]);
                st.add(new Intent(this, DayActivity.class).putExtra(EXTRA_RD, rd));
                if (p[0].equals("zmanim") || p[0].equals("limud")) {
                    st.add(new Intent(this, InfoActivity.class).putExtra(EXTRA_RD, rd)
                            .putExtra(InfoActivity.EXTRA_KIND, p[0].equals("limud") ? InfoActivity.LIMUD : InfoActivity.ZMANIM));
                } else if (p[0].equals("newevent")) {
                    st.add(new Intent(this, EventActivity.class).putExtra(EXTRA_RD, rd));
                }
            } else if (p[0].equals("event")) {
                long id = Long.parseLong(p[1]);
                long parent = p.length > 2 ? Long.parseLong(p[2]) : -1;
                if (Store.get(this).byId(id) == null) return false;
                if (parent >= 0) st.add(new Intent(this, DayActivity.class).putExtra(EXTRA_RD, parent));
                st.add(new Intent(this, EventActivity.class).putExtra(EventActivity.EXTRA_ID, id)
                        .putExtra(EventActivity.EXTRA_PARENT_RD, parent));
            } else if (p[0].equals("list")) {
                st.add(new Intent(this, ListActivity.class));
            } else if (p[0].equals("settings")) {
                st.add(new Intent(this, SettingsActivity.class));
                if (p.length > 1) st.add(new Intent(this, SettingsActivity.class).putExtra(SettingsActivity.EXTRA_RECURRING, true));
            }
            if (st.isEmpty()) return false;
            startActivities(st.toArray(new Intent[0]));
            overridePendingTransition(0, 0);
            return true;
        } catch (RuntimeException ex) {
            Files.log("restoreScreen " + key + ": " + ex);
            Prefs.setLastScreen(this, null);
            return false;
        }
    }

    static long today() {
        return HebDate.rdOf(Calendar.getInstance());
    }

    private void go(long rd) {
        selected = rd;
        month.show(rd, month.greg());
        loadMarks();
        updateTexts();
    }

    private void updateTexts() {
        long ms = month.monthStart(), me = month.monthEnd();
        HebDate a = HebDate.of(HebDate.toCalendar(ms)), z = HebDate.of(HebDate.toCalendar(me));
        Calendar ga = HebDate.toCalendar(ms), gz = HebDate.toCalendar(me);
        String hebTitle = a.monthName() + " " + HebDate.gematria(a.year % 1000);
        String hebRange = a.monthName().equals(z.monthName()) ? hebTitle
                : a.monthName() + "-" + z.monthName() + " " + HebDate.gematria(z.year % 1000);
        String gregTitle = GREG_MONTHS[ga.get(Calendar.MONTH)] + " " + ga.get(Calendar.YEAR);
        String gregRange = ga.get(Calendar.MONTH) == gz.get(Calendar.MONTH) ? gregTitle
                : GREG_MONTHS[ga.get(Calendar.MONTH)] + "-" + GREG_MONTHS[gz.get(Calendar.MONTH)] + " " + gz.get(Calendar.YEAR);
        if (month.greg()) {
            title.setText(gregTitle);
            subtitle.setText(hebRange);
        } else {
            title.setText(hebTitle);
            subtitle.setText(gregRange);
        }
        info.setText(summary(selected));
    }

    static final String[] GREG_MONTHS = {"ינואר", "פברואר", "מרץ", "אפריל", "מאי", "יוני", "יולי", "אוגוסט",
            "ספטמבר", "אוקטובר", "נובמבר", "דצמבר"};

    /** תיאור היום הנבחר כמו במקור: חגים, התאריך העברי, ובשורה הבאה הלועזי; ואחריהם אירועי היום. */
    CharSequence summary(long rd) {
        DayInfo d = DayInfo.of(rd);
        android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder();
        for (String l : d.labels) sb.append(l).append(", ");
        if (d.omer > 0) sb.append(Holidays.omerText(d.omer)).append(", ");
        sb.append(d.heb.toString()).append(",\n");
        Calendar c = HebDate.toCalendar(rd);
        sb.append(String.format(java.util.Locale.ROOT, "%d/%d/%d", c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.MONTH) + 1, c.get(Calendar.YEAR)));
        if (rd == today()) sb.append(" (היום)");
        Rules.Settings s = Prefs.rules(this);
        for (Event e : events) {
            if (Rules.occurrences(e, rd, rd, s).isEmpty()) continue;
            sb.append("\n");
            int st = sb.length();
            sb.append("▸ ");
            sb.setSpan(new android.text.style.ForegroundColorSpan(ui.eventMark), st, sb.length(), 0);
            sb.append(Rules.label(e, rd));
        }
        return sb;
    }

    /** חץ בפס הניווט: מצויר, עם מיקוד (במקשים) ולחיצה (במגע). */
    private View arrow(boolean left, boolean dbl, final Runnable r) {
        Arrow t = new Arrow(this, left, dbl, ui.calNavText);
        t.setId(View.generateViewId());
        // לקורא מסך (TalkBack): החץ מצויר ואין בו טקסט. ב-RTL ימין = אחורה, שמאל = קדימה
        t.setContentDescription(dbl ? (left ? "שנה הבאה" : "שנה קודמת") : (left ? "חודש הבא" : "חודש קודם"));
        t.setBackgroundDrawable(ui.ghost(14));
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { r.run(); }
        });
        return t;
    }

    // ---------- MonthView.Listener ----------

    @Override public void onSelect(long rd) {
        selected = rd;
        // MonthView כבר בנה חודש חדש אם צריך - הסימונים לפי הרשת הנוכחית
        loadMarks();
        updateTexts();
    }

    @Override public void onOpen(long rd) {
        startActivity(new Intent(this, DayActivity.class).putExtra(EXTRA_RD, rd));
    }

    // ---------- ניווט ----------

    /** חודש קודם/הבא (עברי או לועזי לפי המצב), באותו יום בחודש ככל האפשר. */
    private void shiftMonth(int delta) {
        if (month.greg()) {
            Calendar c = HebDate.toCalendar(selected);
            int day = c.get(Calendar.DAY_OF_MONTH);
            c.set(Calendar.DAY_OF_MONTH, 1);
            c.add(Calendar.MONTH, delta);
            c.set(Calendar.DAY_OF_MONTH, Math.min(day, c.getActualMaximum(Calendar.DAY_OF_MONTH)));
            go(HebDate.rdOf(c));
        } else {
            HebDate h = HebDate.of(HebDate.toCalendar(selected));
            int y = h.year, m = h.month + delta;
            while (m < 1) {
                y--;
                m += HebDate.isLeap(y) ? 13 : 12;
            }
            while (m > (HebDate.isLeap(y) ? 13 : 12)) {
                m -= HebDate.isLeap(y) ? 13 : 12;
                y++;
            }
            go(HebDate.rdOf(y, m, Math.min(h.day, HebDate.daysInMonth(y, m))));
        }
    }

    private void shiftYear(int delta) {
        if (month.greg()) {
            Calendar c = HebDate.toCalendar(selected);
            int day = c.get(Calendar.DAY_OF_MONTH);
            c.set(Calendar.DAY_OF_MONTH, 1);
            c.add(Calendar.YEAR, delta);
            c.set(Calendar.DAY_OF_MONTH, Math.min(day, c.getActualMaximum(Calendar.DAY_OF_MONTH)));
            go(HebDate.rdOf(c));
        } else {
            HebDate h = HebDate.of(HebDate.toCalendar(selected));
            int y = h.year + delta;
            int m = h.month;
            // אדר א'/ב' <-> אדר, וניסן ואילך זזים בשנה מעוברת
            if (h.leap && !HebDate.isLeap(y) && m >= 7) m--;
            else if (!h.leap && HebDate.isLeap(y) && m >= 7) m++;
            go(HebDate.rdOf(y, m, Math.min(h.day, HebDate.daysInMonth(y, m))));
        }
    }

    private void toggleMode() {
        boolean g = !month.greg();
        Prefs.setGregMode(this, g);
        month.show(selected, g);
        loadMarks();
        updateTexts();
    }

    private void jump() {
        ui.datePicker("קפיצה לתאריך", selected, month.greg(), new Ui.OnDate() {
            @Override public void on(long rd, boolean greg) { go(rd); }
        });
    }

    /** תפריט 3×2 כמו במקור; בכל אריח המקש הקצר שלו. חזרה - במקש החזרה של המכשיר. */
    void menu() {
        String[] keys = {"0", "✱", "#", "8", "2", ""};
        String[] labels = {"עבור אל", "להיום", month.greg() ? "עברי" : "לועזי", "אירועים", "אירוע חדש", "הגדרות"};
        ui.tiles("תפריט", keys, labels, -1, new Ui.OnChoose() {
            @Override public void onChoose(int i) {
                switch (i) {
                    case 0: jump(); break;
                    case 1: go(today()); break;
                    case 2: toggleMode(); break;
                    case 3: startActivity(new Intent(MainActivity.this, ListActivity.class)); break;
                    case 4: EventActivity.create(MainActivity.this, selected); break;
                    case 5: startActivity(new Intent(MainActivity.this, SettingsActivity.class)); break;
                    default: break;
                }
            }
        });
    }

    @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_1: shiftMonth(1); return true;
            case KeyEvent.KEYCODE_3: shiftMonth(-1); return true;
            case KeyEvent.KEYCODE_7: shiftYear(1); return true;
            case KeyEvent.KEYCODE_9: shiftYear(-1); return true;
            case KeyEvent.KEYCODE_STAR: go(today()); return true;
            case KeyEvent.KEYCODE_POUND: toggleMode(); return true;
            case KeyEvent.KEYCODE_0: jump(); return true;
            case KeyEvent.KEYCODE_5: onOpen(selected); return true;
            case KeyEvent.KEYCODE_2: EventActivity.create(this, selected); return true;
            case KeyEvent.KEYCODE_8: startActivity(new Intent(this, ListActivity.class)); return true;
            case KeyEvent.KEYCODE_MENU: menu(); return true;
            default: return super.onKeyDown(keyCode, event);
        }
    }
}
