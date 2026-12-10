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

        LinearLayout bar = ui.row();
        bar.setPadding(ui.dp(16), ui.dp(6), ui.dp(8), ui.dp(2));
        LinearLayout texts = ui.column();
        title = ui.text("", 19, ui.onSurface, true);
        title.setSingleLine(true);
        subtitle = ui.text("", 13, ui.onSurfaceVariant, false);
        subtitle.setSingleLine(true);
        texts.addView(title);
        texts.addView(subtitle);
        bar.addView(texts, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        LinearLayout actions = ui.row();
        bar.addView(actions);
        root.addView(bar, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        action(actions, "היום", new View.OnClickListener() {
            @Override public void onClick(View v) { go(today()); }
        });
        action(actions, "⋮", new View.OnClickListener() {
            @Override public void onClick(View v) { menu(); }
        });

        month = new MonthView(this, ui);
        month.setListener(this);
        month.setMarks(new MonthView.Marks() {
            @Override public int events(long rd) {
                Integer n = marks.get(rd);
                return n == null ? 0 : n;
            }
        });
        LinearLayout.LayoutParams mp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ui.margins(mp, 6, 0, 6, 0);
        root.addView(month, mp);

        ScrollView sv = new ScrollView(this);
        sv.setFocusable(false);
        info = ui.text("", 15, ui.onSurface, false);
        info.setPadding(ui.dp(18), ui.dp(8), ui.dp(18), ui.dp(8));
        sv.addView(info);
        root.addView(sv, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        TextView hint = ui.text("1/3 חודש · 7/9 שנה · ✱ היום · # עברי/לועזי · 0 תאריך · 2 חדש · 8 רשימה", 11, ui.onSurfaceVariant, false);
        hint.setPadding(ui.dp(12), ui.dp(2), ui.dp(12), ui.dp(4));
        hint.setSingleLine(true);
        root.addView(hint);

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

    /** פרטי היום הנבחר מתחת ללוח. */
    CharSequence summary(long rd) {
        DayInfo d = DayInfo.of(rd);
        StringBuilder sb = new StringBuilder();
        sb.append(d.title()).append(" · ").append(DayInfo.greg(rd));
        if (rd == today()) sb.append(" (היום)");
        for (String l : d.labels) sb.append("\n• ").append(l);
        if (d.omer > 0) sb.append("\n• ").append(Holidays.omerText(d.omer));
        if (!d.shabbat) {
            String p = DayInfo.weekParasha(rd);
            if (p != null && Parasha.isPortion(p)) sb.append("\nפרשת השבוע: ").append(p);
        }
        Rules.Settings s = Prefs.rules(this);
        for (Event e : events) {
            if (!Rules.occurrences(e, rd, rd, s).isEmpty()) sb.append("\n★ ").append(Rules.label(e, rd));
        }
        return sb.toString();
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

    void menu() {
        final String[] items = {"פתיחת היום הנבחר", "אירוע חדש ביום הנבחר", "רשימת האירועים", "היום", "קפיצה לתאריך...",
                month.greg() ? "תצוגת חודש עברי" : "תצוגת חודש לועזי", "חודש קודם", "חודש הבא", "הגדרות", "אודות"};
        ui.choose("תפריט", items, -1, new Ui.OnChoose() {
            @Override public void onChoose(int i) {
                switch (i) {
                    case 0: onOpen(selected); break;
                    case 1: EventActivity.create(MainActivity.this, selected); break;
                    case 2: startActivity(new Intent(MainActivity.this, ListActivity.class)); break;
                    case 3: go(today()); break;
                    case 4: jump(); break;
                    case 5: toggleMode(); break;
                    case 6: shiftMonth(-1); break;
                    case 7: shiftMonth(1); break;
                    case 8: startActivity(new Intent(MainActivity.this, SettingsActivity.class)); break;
                    default: SettingsActivity.about(MainActivity.this, ui); break;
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
