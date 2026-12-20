package il.ozerishi.luach;

import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Calendar;

/**
 * תצוגת יום: תאריך עברי ולועזי, חגים, פרשה, אירועים, זמני היום לפי העיר, הדלקת נרות, דף יומי (בבלי וירושלמי) ומשנה יומית.
 * מקשים: שמאל/4 - היום הבא... (RTL: שמאל = קדימה), ימין/6 - הקודם, ✱ - היום, 2 - אירוע חדש.
 */
public class DayActivity extends Base {
    private long rd;
    private LinearLayout body;
    private ScrollView scroll;
    private TextView title, subtitle;
    /** זמני היום ולימוד יומי - נפתחים בלחיצה (סגורים כברירת מחדל). */
    private boolean showZmanim;
    private boolean focusZmanim;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        rd = b != null ? b.getLong(MainActivity.EXTRA_RD, MainActivity.today())
                : getIntent().getLongExtra(MainActivity.EXTRA_RD, MainActivity.today());
        LinearLayout bar = ui.navBar();
        bar.setPadding(ui.dp(12), ui.dp(6), ui.dp(8), ui.dp(6));
        LinearLayout texts = ui.column();
        title = ui.text("", 17, ui.calNavText, true);
        subtitle = ui.text("", 12, Ui.mix(ui.calNavText, ui.calNav, 0.2f), false);
        texts.addView(title);
        texts.addView(subtitle);
        bar.addView(texts, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        LinearLayout actions = ui.row();
        bar.addView(actions);
        root.addView(bar, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        // במכשיר מקשים עוברים בין ימים במקשי החצים - הכפתורים מיותרים
        if (!Prefs.keypad(this)) {
            action(actions, "›", new View.OnClickListener() {
                @Override public void onClick(View v) { go(rd - 1); }
            }).setContentDescription("היום הקודם");
            action(actions, "‹", new View.OnClickListener() {
                @Override public void onClick(View v) { go(rd + 1); }
            }).setContentDescription("היום הבא");
        }
        scroll = new ScrollView(this);
        body = ui.column();
        body.setPadding(0, 0, 0, ui.dp(12));
        scroll.addView(body);
        root.addView(scroll, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        build();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putLong(MainActivity.EXTRA_RD, rd);
    }

    @Override protected void onRestart() {
        super.onRestart();
        // חזרה מעריכת אירוע: המיקוד נשאר על אותו אירוע (אם עדיין ביום הזה), ולא קופץ ל"אירוע חדש"
        View f = getCurrentFocus();
        Object tag = f != null && f.getParent() == body ? f.getTag() : null;
        build();
        if (tag == null) return;
        for (int i = 0; i < body.getChildCount(); i++) {
            final View c = body.getChildAt(i);
            if (tag.equals(c.getTag())) {
                c.requestFocus();
                scroll.post(new Runnable() {
                    @Override public void run() { scroll.scrollTo(0, Math.max(0, c.getTop() - ui.dp(8))); }
                });
                return;
            }
        }
    }

    private void go(long newRd) {
        rd = newRd;
        build();
        scroll.scrollTo(0, 0);
    }

    /** האירועים של היום, וכפתור לאירוע חדש (מקבל מיקוד). */
    private View addEvents(LinearLayout body, final long rd) {
        Rules.Settings s = Prefs.rules(this);
        int n = 0;
        View first = null;
        for (final Event e : Store.get(this).all()) {
            if (Rules.occurrences(e, rd, rd, s).isEmpty()) continue;
            // שורה מלבנית ברוחב מלא, לסירוגין: אחת בגוון מודגש (כתום במקור) ואחת רגילה - קל לקרוא.
            // השעה כבר בשורת השם (Rules.label); ההערה מתחת - עם קו מפריד
            boolean hl = n % 2 == 0;
            LinearLayout c = ui.eventCard(hl);
            int fg = hl ? ui.onAccent : ui.onSurface;
            c.addView(ui.text(Rules.label(e, rd), 19, fg, true));
            int dim = Ui.mix(fg, hl ? ui.accent : ui.surface, 0.2f);
            if (e.note.length() > 0) {
                View line = new View(this);
                line.setBackgroundColor(Ui.mix(fg, hl ? ui.accent : ui.surface, 0.55f));
                LinearLayout.LayoutParams ll = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, ui.dp(1)));
                ui.margins(ll, 0, 6, 0, 6);
                c.addView(line, ll);
                c.addView(ui.text(e.note, 18, dim, false));
            }
            c.setFocusable(true);
            c.setClickable(true);
            c.setTag(e.id);
            c.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { EventActivity.open(DayActivity.this, e.id); }
            });
            LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            body.addView(c, lp); // צמודים, בלי רווח - ההצללה לסירוגין מפרידה
            if (first == null) {
                first = c;
                c.setId(View.generateViewId());
            }
            n++;
        }
        View add = item(body, "+ אירוע חדש ביום הזה", null, new View.OnClickListener() {
            @Override public void onClick(View v) { EventActivity.create(DayActivity.this, rd); }
        });
        // מ"אירוע חדש" למעלה - לאירוע הראשון ברשימה (ולא לזה שמעליו)
        if (first != null) add.setNextFocusUpId(first.getId());
        return add;
    }

    void build() {
        body.removeAllViews();
        DayInfo d = DayInfo.of(rd);
        title.setText(d.title());
        subtitle.setText(DayInfo.greg(rd) + (rd == MainActivity.today() ? " · היום" : ""));
        Calendar cal = HebDate.toCalendar(rd);

        // פרטי היום - שורה קצרה אחת, בלי כותרת
        StringBuilder sb = new StringBuilder();
        for (String l : d.labels) sb.append(sb.length() > 0 ? " · " : "").append(l);
        if (d.omer > 0) sb.append(sb.length() > 0 ? " · " : "").append("היום ").append(Holidays.omerText(d.omer));
        if (!d.shabbat) {
            String p = DayInfo.weekParasha(rd);
            if (p != null) sb.append(sb.length() > 0 ? " · " : "").append(Parasha.isPortion(p) ? "פרשת השבוע: " + p : "בשבת: " + p);
        }
        if (sb.length() > 0) {
            TextView t = ui.text(sb.toString(), 14, ui.onSurfaceVariant, false);
            t.setPadding(ui.dp(20), ui.dp(6), ui.dp(20), ui.dp(2));
            body.addView(t);
        }

        View add = addEvents(body, rd);

        // זמני היום ולימוד יומי - מאחורי כפתור נפתח (העיר - בהגדרות)
        final Zmanim.City city = Zmanim.city(Prefs.city(this));
        // בלי סימן חץ ובלי שורת משנה: במכשיר הסימן לא מוצג והכותרת נראתה מוזחת
        View toggle = item(body, "זמני היום ולימוד יומי - " + city.name, null, new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        showZmanim = !showZmanim;
                        focusZmanim = true;
                        build();
                    }
                });
        if (showZmanim) addZmanim(cal, d, city);

        if (focusZmanim) {
            focusZmanim = false;
            toggle.requestFocus();
            return;
        }
        // כניסה ליום: המיקוד על "אירוע חדש"
        add.requestFocus();
        scroll.post(new Runnable() {
            @Override public void run() { scroll.scrollTo(0, 0); }
        });
    }

    private void addZmanim(Calendar cal, DayInfo d, Zmanim.City city) {
        int[] z = Zmanim.of(cal, city);
        if (z == null) {
            body.addView(para("אי אפשר לחשב זמנים ליום הזה."));
        } else {
            LinearLayout list = ui.column();
            list.setPadding(ui.dp(20), 0, ui.dp(20), 0);
            java.util.List<String> names = new java.util.ArrayList<>();
            java.util.List<Integer> mins = new java.util.ArrayList<>();
            java.util.List<Boolean> strong = new java.util.ArrayList<>();
            if (DayInfo.candlesToday(rd)) {
                int cm = Zmanim.candleMinutes(city, Prefs.candles(this));
                names.add("הדלקת נרות (" + cm + " דקות)");
                mins.add(z[Zmanim.SHKIA] - cm);
                strong.add(true);
            }
            for (int i = 0; i < Zmanim.NAMES.length; i++) {
                names.add(Zmanim.NAMES[i]);
                mins.add(z[i]);
                strong.add(false);
            }
            if (d.holy && !DayInfo.of(rd + 1).holy) {
                names.add("צאת " + (d.shabbat ? "השבת" : "החג") + " (8.5°)");
                mins.add(z[Zmanim.TZEIT]);
                strong.add(true);
            }
            // חצות הלילה: אמצע הזמן בין השקיעה להנץ של מחר (אחרי 24:00 - נספר מעבר לחצות)
            int[] zt = Zmanim.of(HebDate.toCalendar(rd + 1), city);
            names.add("חצות הלילה");
            mins.add(zt != null ? (z[Zmanim.SHKIA] + 1440 + zt[Zmanim.NETZ]) / 2 : z[Zmanim.CHATZOT] + 720);
            strong.add(false);
            // היום: הזמן הקרוב שעוד לא עבר - באדום
            int next = -1;
            if (rd == MainActivity.today()) {
                Calendar now = Calendar.getInstance();
                int nm = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
                for (int i = 0; i < mins.size(); i++) {
                    int m = mins.get(i);
                    if (m > nm && (next < 0 || m < mins.get(next))) next = i;
                }
            }
            for (int i = 0; i < names.size(); i++) list.addView(zman(names.get(i), mins.get(i), strong.get(i), i == next));
            body.addView(list);
            TextView note = ui.text("חישוב אסטרונומי בגובה פני הים - לא תחליף ללוח זמנים מוסמך.", 12, ui.onSurfaceVariant, false);
            note.setPadding(ui.dp(20), ui.dp(4), ui.dp(20), 0);
            body.addView(note);
        }

        // לימוד יומי - כמו בעוזר: דף יומי, עמוד יומי ודף יומי בהלכה (דרשו), ירושלמי, משנה יומית, רמב"ם, תהלים
        body.addView(ui.section("לימוד יומי"));
        StringBuilder learn = new StringBuilder();
        int[] daf = DafYomi.of(rd);
        if (daf != null) line(learn, "דף יומי בבלי", DafYomi.text(daf));
        String day = StudyCalendar.key(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
        String[] dirshu = StudyCalendar.load(this, day).get(day);
        String amud = dirshu != null && dirshu[0].length() > 0 ? dirshu[0] : null;
        if (amud == null) {
            int[] a = StudyCalendar.amud(rd);
            if (a != null) amud = StudyCalendar.amudText(a);
        }
        if (amud != null) line(learn, "עמוד יומי (דרשו)", amud);
        if (dirshu != null) line(learn, "דף יומי בהלכה (דרשו)", dirshu[1].length() > 0 ? "משנה ברורה " + dirshu[1] : "אין שיעור חדש");
        String yer = Limud.yerushalmi(rd);
        if (yer != null) line(learn, "דף יומי ירושלמי", yer);
        String mishna = Limud.mishnaYomit(rd);
        if (mishna != null) line(learn, "משנה יומית", mishna);
        String[][] r3 = RambamYomi.three(cal);
        if (r3 != null) line(learn, "רמב\"ם (3 פרקים)", RambamYomi.joinThree(r3));
        String[] r1 = RambamYomi.one(cal);
        if (r1 != null) line(learn, "רמב\"ם (פרק אחד)", r1[0] + " " + r1[1]);
        line(learn, "תהלים (חודשי)", Tehillim.byMonth(d.heb.day, HebDate.daysInMonth(d.heb.year, d.heb.month)));
        line(learn, "תהלים (שבועי)", Tehillim.byWeek(cal.get(Calendar.DAY_OF_WEEK) - 1));
        body.addView(para(learn.toString().trim()));
    }

    private static void line(StringBuilder sb, String name, String value) {
        if (sb.length() > 0) sb.append('\n');
        sb.append(name).append(": ").append(value);
    }

    private TextView para(String s) {
        TextView t = ui.text(s, 16, ui.onSurface, false);
        t.setPadding(ui.dp(20), 0, ui.dp(20), ui.dp(4));
        return t;
    }

    /** הזמן הקרוב: אדום ברור בכל ערכות הצבע (צבע ה"שגיאה" בערכה הכהה ורדרד). */
    private static final int NEXT_RED = 0xFFE53935;

    private View zman(String name, int minutes, boolean strong, boolean next) {
        LinearLayout r = ui.row();
        r.setPadding(0, ui.dp(3), 0, ui.dp(3));
        int color = next ? NEXT_RED : strong ? ui.primary : ui.onSurface;
        TextView n = ui.text(name, 15, color, strong || next);
        TextView v = ui.text(Zmanim.hm(minutes % 1440), 15, color, true);
        r.addView(n, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        r.addView(v);
        return r;
    }

    @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_4:
                go(rd + 1);
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_6:
                go(rd - 1);
                return true;
            case KeyEvent.KEYCODE_STAR:
                go(MainActivity.today());
                return true;
            case KeyEvent.KEYCODE_2:
                EventActivity.create(this, rd);
                return true;
            default:
                return super.onKeyDown(keyCode, event);
        }
    }
}
