package il.ozerishi.luach;

import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * תצוגת יום: תאריך עברי ולועזי, חגים, פרשה, אירועים, וכפתורים לזמני היום וללימוד היומי - כל אחד בחלון משלו (InfoActivity).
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
        markScreen();
    }

    @Override String screenKey() {
        return "day:" + rd;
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
                @Override public void onClick(View v) { EventActivity.open(DayActivity.this, e.id, rd); }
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

        // זמני היום ולימוד יומי - שני כפתורים, כל אחד פותח חלון משלו (העיר - בהגדרות)
        final Zmanim.City city = Zmanim.city(Prefs.city(this));
        item(body, "זמני היום - " + city.name, null, new View.OnClickListener() {
            @Override public void onClick(View v) { InfoActivity.open(DayActivity.this, InfoActivity.ZMANIM, rd); }
        }).setTag("zmanim");
        item(body, "לימוד יומי", null, new View.OnClickListener() {
            @Override public void onClick(View v) { InfoActivity.open(DayActivity.this, InfoActivity.LIMUD, rd); }
        }).setTag("limud");

        // כניסה ליום: המיקוד על "אירוע חדש"
        add.requestFocus();
        scroll.post(new Runnable() {
            @Override public void run() { scroll.scrollTo(0, 0); }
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
            case KeyEvent.KEYCODE_2:
                EventActivity.create(this, rd);
                return true;
            default:
                return super.onKeyDown(keyCode, event);
        }
    }
}
