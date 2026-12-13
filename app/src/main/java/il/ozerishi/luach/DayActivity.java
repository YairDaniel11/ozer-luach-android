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
        boolean firstCard = true;
        for (final Event e : Store.get(this).all()) {
            if (Rules.occurrences(e, rd, rd, s).isEmpty()) continue;
            // שורה מלבנית ברוחב מלא; הראשונה מודגשת (כתום במקור). שם האירוע גדול, השעה בשורה מתחת,
            // וההערה מיד אחריו - עם קו מפריד
            LinearLayout c = ui.eventCard(firstCard);
            int fg = firstCard ? ui.onAccent : ui.onSurface;
            c.addView(ui.text(Rules.label(e, rd), 19, fg, true));
            int dim = Ui.mix(fg, firstCard ? ui.accent : ui.surface, 0.2f);
            if (e.time >= 0) c.addView(ui.text(Event.timeText(e.time), 16, dim, false));
            if (e.note.length() > 0) {
                View line = new View(this);
                line.setBackgroundColor(Ui.mix(fg, firstCard ? ui.accent : ui.surface, 0.55f));
                LinearLayout.LayoutParams ll = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, ui.dp(1)));
                ui.margins(ll, 0, 6, 0, 6);
                c.addView(line, ll);
                c.addView(ui.text(e.note, 16, dim, false));
            }
            c.setFocusable(true);
            c.setClickable(true);
            c.setTag(e.id);
            c.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { EventActivity.open(DayActivity.this, e.id); }
            });
            LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            ui.margins(lp, 0, 2, 0, 2);
            body.addView(c, lp);
            firstCard = false;
        }
        return item(body, "+ אירוע חדש ביום הזה", null, new View.OnClickListener() {
            @Override public void onClick(View v) { EventActivity.create(DayActivity.this, rd); }
        });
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

        // זמני היום (העיר - בהגדרות)
        final Zmanim.City city = Zmanim.city(Prefs.city(this));
        body.addView(ui.section("זמני היום - " + city.name));
        int[] z = Zmanim.of(cal, city);
        if (z == null) {
            body.addView(para("אי אפשר לחשב זמנים ליום הזה."));
        } else {
            LinearLayout list = ui.column();
            list.setPadding(ui.dp(20), 0, ui.dp(20), 0);
            if (DayInfo.candlesToday(rd)) {
                int cm = Zmanim.candleMinutes(city, Prefs.candles(this));
                list.addView(zman("הדלקת נרות (" + cm + " דקות)", z[Zmanim.SHKIA] - cm, true));
            }
            for (int i = 0; i < Zmanim.NAMES.length; i++) list.addView(zman(Zmanim.NAMES[i], z[i], false));
            if (d.holy && !DayInfo.of(rd + 1).holy) {
                list.addView(zman("צאת " + (d.shabbat ? "השבת" : "החג") + " (8.5°)", z[Zmanim.TZEIT], true));
            }
            body.addView(list);
            TextView note = ui.text("חישוב אסטרונומי בגובה פני הים - לא תחליף ללוח זמנים מוסמך.", 12, ui.onSurfaceVariant, false);
            note.setPadding(ui.dp(20), ui.dp(4), ui.dp(20), 0);
            body.addView(note);
        }

        // לימוד יומי: דף יומי בבלי, דף יומי ירושלמי, משנה יומית
        body.addView(ui.section("לימוד יומי"));
        StringBuilder learn = new StringBuilder();
        int[] daf = DafYomi.of(rd);
        if (daf != null) learn.append("דף יומי בבלי: ").append(DafYomi.text(daf));
        String yer = Limud.yerushalmi(rd);
        if (yer != null) learn.append(learn.length() > 0 ? "\n" : "").append("דף יומי ירושלמי: ").append(yer);
        String mishna = Limud.mishnaYomit(rd);
        if (mishna != null) learn.append(learn.length() > 0 ? "\n" : "").append("משנה יומית: ").append(mishna);
        body.addView(para(learn.toString().trim()));

        // כניסה ליום: המיקוד על "אירוע חדש"
        add.requestFocus();
        scroll.post(new Runnable() {
            @Override public void run() { scroll.scrollTo(0, 0); }
        });
    }

    private TextView para(String s) {
        TextView t = ui.text(s, 16, ui.onSurface, false);
        t.setPadding(ui.dp(20), 0, ui.dp(20), ui.dp(4));
        return t;
    }

    private View zman(String name, int minutes, boolean strong) {
        LinearLayout r = ui.row();
        r.setPadding(0, ui.dp(3), 0, ui.dp(3));
        TextView n = ui.text(name, 15, strong ? ui.primary : ui.onSurface, strong);
        TextView v = ui.text(Zmanim.hm(minutes), 15, strong ? ui.primary : ui.onSurface, true);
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
