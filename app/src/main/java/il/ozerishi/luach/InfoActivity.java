package il.ozerishi.luach;

import android.app.Activity;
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
 * חלון של זמני היום (ZMANIM) או של הלימוד היומי (LIMUD) ליום אחד - נפתח מהכפתורים במסך היום.
 * מקשים כמו במסך היום: שמאל/4 - היום הבא, ימין/6 - הקודם, ✱ - היום; חזרה - למסך היום.
 */
public class InfoActivity extends Base {
    static final String EXTRA_KIND = "kind";
    static final int ZMANIM = 0, LIMUD = 1;

    private int kind;
    private long rd;
    private LinearLayout body;
    private ScrollView scroll;
    private TextView title, subtitle;

    static void open(Activity a, int kind, long rd) {
        a.startActivity(new Intent(a, InfoActivity.class).putExtra(EXTRA_KIND, kind).putExtra(MainActivity.EXTRA_RD, rd));
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        kind = getIntent().getIntExtra(EXTRA_KIND, ZMANIM) == LIMUD ? LIMUD : ZMANIM;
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
        if (!Prefs.keypad(this)) {
            action(actions, "›", new View.OnClickListener() {
                @Override public void onClick(View v) { go(rd - 1); }
            }).setContentDescription("היום הקודם");
            action(actions, "‹", new View.OnClickListener() {
                @Override public void onClick(View v) { go(rd + 1); }
            }).setContentDescription("היום הבא");
        }
        scroll = new ScrollView(this);
        // במקשים: חץ למעלה/למטה גולל את הרשימה
        scroll.setFocusable(true);
        body = ui.column();
        body.setPadding(0, ui.dp(8), 0, ui.dp(12));
        scroll.addView(body);
        root.addView(scroll, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        build();
        scroll.requestFocus();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putLong(MainActivity.EXTRA_RD, rd);
    }

    @Override String screenKey() {
        return (kind == LIMUD ? "limud:" : "zmanim:") + rd;
    }

    private void go(long newRd) {
        rd = newRd;
        build();
        scroll.scrollTo(0, 0);
        markScreen();
    }

    private void build() {
        body.removeAllViews();
        DayInfo d = DayInfo.of(rd);
        Zmanim.City city = Zmanim.city(Prefs.city(this));
        title.setText(kind == LIMUD ? "לימוד יומי" : "זמני היום - " + city.name);
        subtitle.setText(d.title() + " · " + DayInfo.greg(rd) + (rd == MainActivity.today() ? " · היום" : ""));
        Calendar cal = HebDate.toCalendar(rd);
        if (kind == LIMUD) addLimud(cal, d);
        else addZmanim(cal, d, city);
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
    }

    private void addLimud(Calendar cal, DayInfo d) {
        // לימוד יומי - כמו בעוזר: דף יומי, עמוד יומי ודף יומי בהלכה (דרשו), ירושלמי, משנה יומית, רמב"ם, תהלים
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
        // כל לימוד בשורה משלו: השם קטן ומודגש, והשיעור מתחתיו
        for (String row : learn.toString().trim().split("\n")) {
            int c = row.indexOf(": ");
            if (c < 0) continue;
            LinearLayout r = ui.column();
            r.setPadding(ui.dp(20), ui.dp(6), ui.dp(20), ui.dp(6));
            r.addView(ui.text(row.substring(0, c), 13, ui.primary, true));
            r.addView(ui.text(row.substring(c + 2), 17, ui.onSurface, false));
            body.addView(r);
        }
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
            default:
                return super.onKeyDown(keyCode, event);
        }
    }
}
