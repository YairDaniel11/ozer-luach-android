package il.ozerishi.luach;

import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * רשימת אירועים: הקרובים (לפי המופע הבא) או כולם (לפי שם), עם סינון לפי סוג.
 * מקשים: # - החלפת סינון, 2 - אירוע חדש.
 */
public class ListActivity extends Base {
    /** 0 = הכול; אחר כך לפי סוג (Event.KIND_*, באותו סדר). */
    private static final String[] FILTERS = {"כל האירועים", "אירועים כלליים", "ימי זיכרון", "ימי הולדת", "ימי נישואין",
            "פגישות", "תורים", "תשלומים", "משימות", "סוגים אחרים"};
    private int filter;
    private boolean byName;
    private LinearLayout list;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout actions = topBar("אירועים", null);
        action(actions, "סינון", new View.OnClickListener() {
            @Override public void onClick(View v) { chooseFilter(); }
        });
        action(actions, "+", new View.OnClickListener() {
            @Override public void onClick(View v) { EventActivity.create(ListActivity.this, MainActivity.today()); }
        }).setContentDescription("אירוע חדש");
        ScrollView sv = new ScrollView(this);
        list = ui.column();
        sv.addView(list);
        root.addView(sv, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
    }

    @Override String screenKey() {
        return "list";
    }

    @Override protected void onResume() {
        super.onResume();
        build();
    }

    private boolean matches(Event e) {
        return filter == 0 || e.kind == filter - 1;
    }

    /** בונה מחדש ומחזיר את המיקוד לאותה שורה (אותו אירוע, או אותו מקום אם נמחק), כדי שלא יקפוץ לראש המסך. */
    private void build() {
        View f = getCurrentFocus();
        int idx = f != null ? list.indexOfChild(f) : -1;
        Object tag = idx >= 0 ? f.getTag() : null;
        fill();
        View target = null;
        if (tag != null) {
            for (int i = 0; i < list.getChildCount(); i++) {
                if (tag.equals(list.getChildAt(i).getTag())) target = list.getChildAt(i);
            }
        }
        if (target == null && idx >= 0 && list.getChildCount() > 0) target = list.getChildAt(Math.min(idx, list.getChildCount() - 1));
        // כניסה ראשונה: על האירוע הראשון (שורה 0 היא המיון)
        if (target == null && f == null && list.getChildCount() > 1) target = list.getChildAt(1);
        if (target != null && !target.isFocusable()) target = list.getChildAt(0); // שורת "אין אירועים" - למיון
        if (target != null) target.requestFocus();
    }

    private void fill() {
        list.removeAllViews();
        final long today = MainActivity.today();
        Rules.Settings s = Prefs.rules(this);
        List<Event> all = new ArrayList<>();
        for (Event e : Store.get(this).all()) if (matches(e)) all.add(e);
        final java.util.Map<Long, Long> next = new java.util.HashMap<>();
        for (Event e : all) next.put(e.id, Rules.next(e, today, s));
        Collections.sort(all, new Comparator<Event>() {
            @Override public int compare(Event a, Event b) {
                if (byName) return a.title.compareTo(b.title);
                long x = next.get(a.id), y = next.get(b.id);
                if (x < 0) x = Long.MAX_VALUE;
                if (y < 0) y = Long.MAX_VALUE;
                return x < y ? -1 : x > y ? 1 : a.title.compareTo(b.title);
            }
        });
        item(list, "מיון: " + (byName ? "לפי שם" : "לפי המועד הקרוב") + " · " + FILTERS[filter], "לחיצה - החלפת המיון; # - סינון",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        byName = !byName;
                        build();
                    }
                });
        if (all.isEmpty()) {
            if (filter == 0) item(list, "אין אירועים", "להוספה: הכפתור +, או 2 במקשים", null);
            else item(list, "אין אירועים מהסוג הזה", "סינון אחר: הכפתור \"סינון\", או # במקשים", null);
            return;
        }
        for (final Event e : all) {
            long n = next.get(e.id);
            String when;
            if (n < 0) when = "עבר";
            else if (n == today) when = "היום";
            else if (n == today + 1) when = "מחר";
            else when = "בעוד " + (n - today) + " ימים";
            String sub = e.dateText() + (n >= 0 ? " · " + when + " (" + DayInfo.greg(n) + ")" : " · " + when);
            item(list, n >= 0 ? Rules.label(e, n) : e.title, sub, new View.OnClickListener() {
                @Override public void onClick(View v) { EventActivity.open(ListActivity.this, e.id); }
            }).setTag(e.id);
        }
    }

    private void chooseFilter() {
        ui.choose("סינון", FILTERS, filter, new Ui.OnChoose() {
            @Override public void onChoose(int i) {
                filter = i;
                build();
            }
        });
    }

    @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_POUND) {
            chooseFilter();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_2) {
            EventActivity.create(this, MainActivity.today());
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }
}
