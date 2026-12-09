package il.ozerishi.luach;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;

/** הגדרות. כל שורה פותחת בחירה; המסך נבנה מחדש אחרי כל שינוי. */
public class SettingsActivity extends Base {
    LinearLayout list;
    private ScrollView sv;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        topBar("הגדרות", null);
        sv = new ScrollView(this);
        list = ui.column();
        list.setPadding(0, 0, 0, ui.dp(16));
        sv.addView(list);
        root.addView(sv, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        build();
    }

    interface Setter {
        void set(int v);
    }

    /** שורת בחירה מתוך רשימה. */
    void choice(final String title, final String[] names, final int current, final Setter s) {
        item(list, title, names[Math.max(0, Math.min(names.length - 1, current))], new View.OnClickListener() {
            @Override public void onClick(View v) {
                ui.choose(title, names, current, new Ui.OnChoose() {
                    @Override public void onChoose(int i) {
                        s.set(i);
                        rebuild();
                    }
                });
            }
        });
    }

    void rebuild() {
        int y = sv.getScrollY();
        View f = getCurrentFocus();
        int idx = f != null ? list.indexOfChild(f) : -1;
        build();
        sv.scrollTo(0, y);
        if (idx >= 0 && idx < list.getChildCount()) list.getChildAt(idx).requestFocus();
    }

    void build() {
        list.removeAllViews();
        final Activity a = this;

        list.addView(ui.section("זמנים"));
        item(list, "עיר לזמני היום", Zmanim.city(Prefs.city(a)).name, new View.OnClickListener() {
            @Override public void onClick(View v) {
                ui.pick("עיר לזמני היום", Zmanim.cityNames(), new Ui.OnChoose() {
                    @Override public void onChoose(int i) {
                        Prefs.setCity(a, i);
                        rebuild();
                    }
                });
            }
        });
        choice("הדלקת נרות לפני השקיעה", Zmanim.CANDLE_NAMES, Prefs.candles(a), new Setter() {
            @Override public void set(int v) { Prefs.setCandles(a, v); }
        });
        choice("רמב\"ם יומי", Prefs.RAMBAM_NAMES, Prefs.rambam(a), new Setter() {
            @Override public void set(int v) { Prefs.setRambam(a, v); }
        });

        buildEvents();

        list.addView(ui.section("מראה"));
        choice("תצוגה בפתיחה", Prefs.START_NAMES, Prefs.gregMode(a) ? 1 : 0, new Setter() {
            @Override public void set(int v) { Prefs.setGregMode(a, v == 1); }
        });
        choice("ערכת צבע", Ui.PALETTE_NAMES, Prefs.palette(a), new Setter() {
            @Override public void set(int v) {
                Prefs.setPalette(a, v);
                themeChanged();
            }
        });
        choice("מצב תצוגה", Prefs.MODE_NAMES, Prefs.mode(a), new Setter() {
            @Override public void set(int v) {
                Prefs.setMode(a, v);
                themeChanged();
            }
        });
        choice("גודל טקסט", Prefs.SIZE_NAMES, Prefs.textSize(a), new Setter() {
            @Override public void set(int v) {
                Prefs.setTextSize(a, v);
                themeChanged();
            }
        });

        buildData();

        list.addView(ui.section("כללי"));
        choice("בדיקת עדכונים אוטומטית", new String[]{"פעיל", "כבוי"}, Prefs.autoUpdate(a) ? 0 : 1, new Setter() {
            @Override public void set(int v) { Prefs.setAutoUpdate(a, v == 0); }
        });
        item(list, "עדכון גרסה", "הגרסה המותקנת: " + Updater.current(a), new View.OnClickListener() {
            @Override public void onClick(View v) { Updater.manualCheck(SettingsActivity.this, ui); }
        });
        item(list, "אודות", null, new View.OnClickListener() {
            @Override public void onClick(View v) { about(SettingsActivity.this, ui); }
        });
    }

    /** הגדרות אירועים ותזכורות (שלב 2). */
    void buildEvents() { }

    /** גיבוי, ייבוא וייצוא (שלבים 2-5). */
    void buildData() { }

    private void themeChanged() {
        themeGen++;
        recreate();
    }

    static void about(Activity a, Ui ui) {
        ui.message("לוח", "לוח - לוח שנה עברי ולועזי, " + Updater.current(a) + "\n\n"
                + "אפליקציה נלווית ל\"עוזר אישי\", ועובדת גם בלעדיו: בלי רשת (חוץ מבדיקת עדכונים) ובלי root.\n\n"
                + "חגים ופרשות - מנהג ארץ ישראל. זמני היום - חישוב אסטרונומי בגובה פני הים, לא תחליף ללוח זמנים מוסמך.\n\n"
                + "קוד פתוח: github.com/YairDaniel11/ozer-luach-android", true);
    }
}
