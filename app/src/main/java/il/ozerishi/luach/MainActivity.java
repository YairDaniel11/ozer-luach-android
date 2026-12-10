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
 * מקשים: חצים - יום/שבוע, אישור - פתיחת היום, 1/3 - חודש קודם/הבא, 7/9 - שנה קודמת/הבאה,
 * ✱ - היום, # - עברי/לועזי, 0 - קפיצה לתאריך, תפריט - כל הפעולות.
 */
public class MainActivity extends Base implements MonthView.Listener {
    static final String EXTRA_RD = "rd";

    private MonthView month;
    private TextView title, subtitle, info;
    private long selected;
    /** מספר האירועים לכל יום ברשת המוצגת. */
    private final java.util.Map<Long, Integer> marks = new java.util.HashMap<>();
    private java.util.List<Event> events = new java.util.ArrayList<>();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        selected = b != null ? b.getLong(EXTRA_RD, today()) : getIntent().getLongExtra(EXTRA_RD, today());

        // פס הניווט (כמו בלוח המקורי): שנה/חודש קודם מימין, הבא משמאל, הכותרת באמצע (לחיצה = תפריט)
        LinearLayout bar = ui.navBar();
        bar.addView(arrow("»", new Runnable() { @Override public void run() { shiftYear(-1); } }));
        bar.addView(arrow("›", new Runnable() { @Override public void run() { shiftMonth(-1); } }));
        LinearLayout texts = ui.column();
        texts.setGravity(android.view.Gravity.CENTER);
        title = ui.text("", 17, ui.calNavText, true);
        title.setSingleLine(true);
        title.setGravity(android.view.Gravity.CENTER);
        subtitle = ui.text("", 11, Ui.mix(ui.calNavText, ui.calNav, 0.2f), false);
        subtitle.setSingleLine(true);
        subtitle.setGravity(android.view.Gravity.CENTER);
        texts.addView(title, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        texts.addView(subtitle, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        texts.setClickable(true);
        texts.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { menu(); }
        });
        bar.addView(texts, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        bar.addView(arrow("‹", new Runnable() { @Override public void run() { shiftMonth(1); } }));
        bar.addView(arrow("«", new Runnable() { @Override public void run() { shiftYear(1); } }));
        root.addView(bar, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        month = new MonthView(this, ui);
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

        // כרטיס היום הנבחר (במקום שורת התיאור של המקור)
        ScrollView sv = new ScrollView(this);
        sv.setFocusable(false);
        info = ui.text("", 14, ui.onSurface, false);
        info.setBackgroundDrawable(ui.shape(ui.surfaceContainer, 6));
        info.setPadding(ui.dp(10), ui.dp(6), ui.dp(10), ui.dp(6));
        sv.addView(info);
        LinearLayout.LayoutParams sp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1);
        ui.margins(sp, 6, 4, 6, 2);
        root.addView(sv, sp);

        TextView hint = ui.text("1/3 חודש · 5 פתיחה · # לועזי · 2 חדש · תפריט", 11, ui.onSurfaceVariant, false);
        hint.setPadding(ui.dp(8), ui.dp(1), ui.dp(8), ui.dp(3));
        hint.setGravity(android.view.Gravity.CENTER);
        hint.setSingleLine(true);
        root.addView(hint, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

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
        if (i.hasExtra(EXTRA_RD)) go(i.getLongExtra(EXTRA_RD, today()));
    }

    @Override protected void onResume() {
        super.onResume();
        // היום התחלף בזמן שהמסך היה ברקע - מסמנים מחדש
        month.show(month.selected(), month.greg());
        loadMarks();
        updateTexts();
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

    /** פרטי היום הנבחר מתחת ללוח: שורה מודגשת, תוויות היום, ואירועים עם ▸ בצבע הסימון. */
    CharSequence summary(long rd) {
        DayInfo d = DayInfo.of(rd);
        android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder();
        sb.append(d.title()).append(" · ").append(DayInfo.greg(rd));
        if (rd == today()) sb.append(" (היום)");
        sb.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, sb.length(), 0);
        StringBuilder labels = new StringBuilder();
        for (String l : d.labels) labels.append(labels.length() > 0 ? ", " : "").append(l);
        if (d.omer > 0) labels.append(labels.length() > 0 ? ", " : "").append(Holidays.omerText(d.omer));
        if (!d.shabbat) {
            String p = DayInfo.weekParasha(rd);
            if (p != null && Parasha.isPortion(p) && labels.indexOf("פרשת") < 0)
                labels.append(labels.length() > 0 ? " · " : "").append("פרשת ").append(p);
        }
        if (labels.length() > 0) sb.append(" - ").append(labels);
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

    /** כפתור חץ בפס הניווט. */
    private TextView arrow(String label, final Runnable r) {
        TextView t = ui.text(label, 22, ui.calNavText, true);
        t.setGravity(android.view.Gravity.CENTER);
        t.setPadding(ui.dp(8), 0, ui.dp(8), ui.dp(2));
        t.setClickable(true);
        t.setFocusable(false);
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
        ui.input("קפיצה לתאריך (למשל: כ\"ג אדר, י' שבט תשפ\"ח, 12.3.2027)", "", new Ui.OnText() {
            @Override public void onText(String text) {
                long rd = Jump.parse(text, today());
                if (rd < 0) ui.message("קפיצה לתאריך", "לא הבנתי את התאריך \"" + text + "\".");
                else go(rd);
            }
        });
    }

    /** תפריט 3×3 כמו במקור; בכל אריח המקש הקצר שלו. חזרה - בימין למטה. */
    void menu() {
        String[] keys = {"0", "✱", "#", "8", "2", "5", "", "", ""};
        String[] labels = {"עבור אל", "להיום", month.greg() ? "עברי" : "לועזי", "אירועים", "אירוע חדש", "זמני היום",
                "חזרה", "הגדרות", "אודות"};
        ui.tiles("תפריט", keys, labels, 6, new Ui.OnChoose() {
            @Override public void onChoose(int i) {
                switch (i) {
                    case 0: jump(); break;
                    case 1: go(today()); break;
                    case 2: toggleMode(); break;
                    case 3: startActivity(new Intent(MainActivity.this, ListActivity.class)); break;
                    case 4: EventActivity.create(MainActivity.this, selected); break;
                    case 5: onOpen(selected); break;
                    case 7: startActivity(new Intent(MainActivity.this, SettingsActivity.class)); break;
                    case 8: SettingsActivity.about(MainActivity.this, ui); break;
                    default: break;
                }
            }
        });
    }

    @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_1: shiftMonth(-1); return true;
            case KeyEvent.KEYCODE_3: shiftMonth(1); return true;
            case KeyEvent.KEYCODE_7: shiftYear(-1); return true;
            case KeyEvent.KEYCODE_9: shiftYear(1); return true;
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
