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
 * לחיצה על זמן (אישור או מגע) - טיימר עד אליו, אחרי שאלה (ZmanTimer).
 */
public class InfoActivity extends Base {
    static final String EXTRA_KIND = "kind";
    static final int ZMANIM = 0, LIMUD = 1;

    private int kind;
    private long rd;
    private LinearLayout body;
    private ScrollView scroll;
    private TextView title, subtitle;
    /** שם הזמן שהמיקוד היה עליו לפני הבנייה מחדש. */
    private Object focused;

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
        // במקשים: חץ למעלה/למטה גולל את הלימוד היומי, ובזמני היום עובר בין הזמנים
        scroll.setFocusable(true);
        body = ui.column();
        body.setPadding(0, ui.dp(8), 0, ui.dp(12));
        scroll.addView(body);
        root.addView(scroll, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        build();
        if (kind == LIMUD) scroll.requestFocus();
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
        // במגע (אין זמן מסומן) - מתחילים מלמעלה; במקשים - נשארים על אותו זמן, גם ביום אחר
        scroll.scrollTo(0, 0);
        build();
        markScreen();
    }

    private void build() {
        View f = body.findFocus();
        focused = f == null ? null : f.getTag();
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
        final int[] z = Zmanim.of(cal, city);
        Object was = focused;
        focused = null;
        if (z == null) {
            body.addView(para("אי אפשר לחשב זמנים ליום הזה."));
            scroll.requestFocus();
        } else {
            LinearLayout list = ui.column();
            list.setPadding(ui.dp(8), 0, ui.dp(8), 0);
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
            View first = null, nextRow = null, same = null;
            for (int i = 0; i < names.size(); i++) {
                final String name = names.get(i);
                final int m = mins.get(i);
                View r = zman(name, m, strong.get(i), i == next);
                r.setTag(name);
                r.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { askTimer(name, m, z[Zmanim.SHKIA], z[Zmanim.TZEIT]); }
                });
                list.addView(r);
                if (first == null) first = r;
                if (i == next) nextRow = r;
                if (name.equals(was)) same = r;
            }
            body.addView(list);
            // במקשים: המיקוד על הזמן הקרוב, ובמעבר בין ימים - על אותו זמן
            (same != null ? same : nextRow != null ? nextRow : first).requestFocus();
            TextView tip = ui.text("לחיצה על זמן: טיימר עד אליו.", 12, ui.onSurfaceVariant, false);
            tip.setPadding(ui.dp(20), ui.dp(4), ui.dp(20), 0);
            body.addView(tip);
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
        if (dirshu != null) line(learn, "דף יומי בהלכה (דרשו)", dirshu[1].length() > 0 ? dirshu[1] : "אין שיעור חדש");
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
        r.setFocusable(true);
        r.setClickable(true);
        r.setBackgroundDrawable(ui.ghost(6));
        // במגע השורות גבוהות יותר, שיהיה נוח ללחוץ
        int pad = ui.dp(Prefs.keypad(this) ? 3 : 8);
        r.setPadding(ui.dp(12), pad, ui.dp(12), pad);
        int color = next ? NEXT_RED : strong ? ui.primary : ui.onSurface;
        TextView n = ui.text(name, 15, color, strong || next);
        TextView v = ui.text(Zmanim.hm(minutes % 1440), 15, color, true);
        r.addView(n, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        r.addView(v);
        return r;
    }

    // ---------- טיימר עד הזמן ----------

    /** שאלה לפני הפעלה (גם נגד לחיצה בטעות): עד איזו שעה וכמה נשאר. זמן שעבר או רחוק - רק הודעה. */
    private void askTimer(String name, final int minutes, int shkia, int tzeit) {
        final String label = ZmanTimer.label(name);
        final long at = Alarms.moment(rd, minutes);
        long now = System.currentTimeMillis();
        int state = ZmanTimer.state(at, now);
        if (state == ZmanTimer.PASSED) {
            toast(rd == MainActivity.today() ? "הזמן הזה כבר עבר היום." : "הזמן הזה כבר עבר.");
            return;
        }
        if (state == ZmanTimer.FAR) {
            toast("אפשר להפעיל טיימר רק לזמן שב-24 השעות הקרובות.");
            return;
        }
        String text = "בשעה " + Zmanim.hm(minutes) + ", בעוד " + ZmanTimer.left(at - now) + ".";
        String rest = ZmanTimer.restDay(DayInfo.of(rd), DayInfo.of(rd + 1), minutes, shkia, tzeit);
        if (rest != null) text += "\nשימו לב: הטיימר יצלצל ב" + rest + ".";
        ui.confirm("טיימר עד " + label, text, "הפעלה", "ביטול", new Runnable() {
            @Override public void run() { startTimer(label, minutes, at); }
        }, null);
    }

    private void startTimer(String label, int minutes, long at) {
        if (ZmanTimer.state(at, System.currentTimeMillis()) != ZmanTimer.READY) {
            toast("הזמן הזה כבר עבר.");
            return;
        }
        int r = ZmanTimer.start(this, at, label);
        if (r == ZmanTimer.STARTED) toast("הטיימר הופעל ויצלצל ב-" + Zmanim.hm(minutes));
        else if (r == ZmanTimer.EXISTS) toast("כבר פועל טיימר לזמן הזה.");
        else if (r == ZmanTimer.NONE) {
            ui.message("אין שעון עם טיימר", "כדי להפעיל טיימר מהלוח צריך להתקין את אפליקציית \"שעון\" של עוזר אישי.");
        }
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
