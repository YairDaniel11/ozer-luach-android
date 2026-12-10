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
 * תצוגת יום: תאריך עברי ולועזי, חגים, פרשה, זמני היום לפי העיר, הדלקת נרות, דף יומי ורמב"ם.
 * מקשים: שמאל/4 - היום הבא... (RTL: שמאל = קדימה), ימין/6 - הקודם, ✱ - היום, # - בחירת עיר.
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
        action(actions, "›", new View.OnClickListener() {
            @Override public void onClick(View v) { go(rd - 1); }
        }).setContentDescription("היום הקודם");
        action(actions, "‹", new View.OnClickListener() {
            @Override public void onClick(View v) { go(rd + 1); }
        }).setContentDescription("היום הבא");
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
        build();
    }

    private void go(long newRd) {
        rd = newRd;
        build();
        scroll.scrollTo(0, 0);
    }

    /** האירועים של היום, וכפתור לאירוע חדש. */
    void addExtra(LinearLayout body, final long rd) {
        body.addView(ui.section("אירועים"));
        Rules.Settings s = Prefs.rules(this);
        boolean firstCard = true;
        for (final Event e : Store.get(this).all()) {
            if (Rules.occurrences(e, rd, rd, s).isEmpty()) continue;
            // כרטיס עם פס בצבע הסימון; הראשון מודגש (כתום במקור)
            LinearLayout c = ui.eventCard(firstCard);
            int fg = firstCard ? ui.onAccent : ui.onSurface;
            c.addView(ui.text(Rules.label(e, rd), 15, fg, false));
            c.addView(ui.text(e.dateText() + (e.note.length() > 0 ? " · " + e.note : ""), 12, Ui.mix(fg, firstCard ? ui.accent : ui.surfaceContainer, 0.25f), false));
            c.setFocusable(true);
            c.setClickable(true);
            c.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { EventActivity.open(DayActivity.this, e.id); }
            });
            LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            ui.margins(lp, 8, 3, 8, 3);
            body.addView(c, lp);
            firstCard = false;
        }
        item(body, "+ אירוע חדש ביום הזה (2)", null, new View.OnClickListener() {
            @Override public void onClick(View v) { EventActivity.create(DayActivity.this, rd); }
        });
    }

    void build() {
        body.removeAllViews();
        DayInfo d = DayInfo.of(rd);
        title.setText(d.title());
        subtitle.setText(DayInfo.greg(rd) + (rd == MainActivity.today() ? " · היום" : ""));
        Calendar cal = HebDate.toCalendar(rd);

        StringBuilder sb = new StringBuilder();
        for (String l : d.labels) sb.append(sb.length() > 0 ? "\n" : "").append(l);
        if (d.omer > 0) sb.append(sb.length() > 0 ? "\n" : "").append("היום ").append(Holidays.omerText(d.omer));
        if (!d.shabbat) {
            String p = DayInfo.weekParasha(rd);
            if (p != null) sb.append(sb.length() > 0 ? "\n" : "").append(Parasha.isPortion(p) ? "פרשת השבוע: " + p : "בשבת: " + p);
        }
        if (sb.length() > 0) {
            body.addView(ui.section("היום"));
            body.addView(para(sb.toString()));
        }

        addExtra(body, rd);

        // זמני היום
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
        item(body, "עיר לזמני היום", city.name + " (לשינוי - לחיצה או #)", new View.OnClickListener() {
            @Override public void onClick(View v) { chooseCity(); }
        });

        // לימוד יומי
        body.addView(ui.section("לימוד יומי"));
        StringBuilder learn = new StringBuilder();
        int[] daf = DafYomi.of(rd);
        if (daf != null) learn.append("דף יומי: ").append(DafYomi.text(daf));
        int rm = Prefs.rambam(this);
        String[] one = RambamYomi.one(cal);
        if (one != null && rm != 2) learn.append("\nרמב\"ם (פרק אחד): ").append(one[0]).append(' ').append(one[1]);
        String[][] three = RambamYomi.three(cal);
        if (three != null && rm != 1) learn.append("\nרמב\"ם (שלושה פרקים): ").append(RambamYomi.joinThree(three));
        body.addView(para(learn.toString().trim()));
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

    private void chooseCity() {
        ui.pick("עיר לזמני היום", Zmanim.cityNames(), new Ui.OnChoose() {
            @Override public void onChoose(int i) {
                Prefs.setCity(DayActivity.this, i);
                build();
            }
        });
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
            case KeyEvent.KEYCODE_POUND:
                chooseCity();
                return true;
            case KeyEvent.KEYCODE_2:
                EventActivity.create(this, rd);
                return true;
            default:
                return super.onKeyDown(keyCode, event);
        }
    }
}
