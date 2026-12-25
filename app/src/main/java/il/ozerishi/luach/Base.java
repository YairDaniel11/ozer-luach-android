package il.ozerishi.luach;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * בסיס לכל המסכים: ערכת הצבע (Ui), שורש RTL, פס עליון, ויצירה מחדש כשההגדרות של המראה משתנות.
 * כל המסכים נבנים בקוד, בלי XML.
 */
abstract class Base extends Activity {
    /** עולה בכל שינוי של צבע/מצב/גודל טקסט; מסך שנוצר לפני השינוי נבנה מחדש כשהוא חוזר לקדמה. */
    static int themeGen;

    Ui ui;
    LinearLayout root;
    private int myGen;

    @Override protected void onCreate(Bundle b) {
        Ui.applyTheme(this);
        super.onCreate(b);
        Files.initLog(this);
        // נפתח מהתראת התזכורות - הרשימה שבה נקראה
        if (getIntent() != null && getIntent().getBooleanExtra(Alarms.EXTRA_SEEN, false)) Alarms.seen(this);
        myGen = themeGen;
        ui = new Ui(this);
        ui.styleWindow(this);
        root = ui.column();
        if (Build.VERSION.SDK_INT >= 17) root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        if (Build.VERSION.SDK_INT >= 35) root.setFitsSystemWindows(true);
        setContentView(root);
    }

    @Override protected void onResume() {
        super.onResume();
        if (myGen != themeGen) {
            myGen = themeGen;
            recreate();
            return;
        }
        markScreen();
    }

    @Override protected void onPause() {
        super.onPause();
        // יציאה רגילה מהמסך (חזרה/שמירה) - המסך שמתחתיו יסמן את עצמו; יציאה מהאפליקציה (בית) - הסימון נשאר
        if (isFinishing()) {
            String k = screenKey();
            if (k != null && k.equals(Prefs.lastScreen(this))) Prefs.setLastScreen(this, null);
        }
    }

    /**
     * המסך הזה, כדי לחזור אליו בכניסה הבאה גם אם המערכת סגרה את המסכים שמעל הלוח בזמן שהאפליקציה ברקע
     * (MainActivity.restoreScreen). null - המסך הראשי, אין מה לשחזר.
     */
    String screenKey() {
        return null;
    }

    void markScreen() {
        Prefs.setLastScreen(this, screenKey());
    }

    /** פס עליון: כותרת (ותת-כותרת), וכפתורי פעולה משמאל. מחזיר את אזור הכפתורים. */
    LinearLayout topBar(CharSequence title, CharSequence subtitle) {
        LinearLayout bar = ui.navBar();
        bar.setPadding(ui.dp(12), ui.dp(6), ui.dp(8), ui.dp(6));
        LinearLayout texts = ui.column();
        TextView t = ui.text(title, 17, ui.calNavText, true);
        t.setSingleLine(true);
        texts.addView(t);
        if (subtitle != null) {
            TextView s = ui.text(subtitle, 12, Ui.mix(ui.calNavText, ui.calNav, 0.2f), false);
            s.setSingleLine(true);
            texts.addView(s);
        }
        bar.addView(texts, Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        LinearLayout actions = ui.row();
        actions.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        bar.addView(actions, Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(bar, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return actions;
    }

    /** כפתור קטן בפס העליון. */
    TextView action(LinearLayout actions, String label, View.OnClickListener l) {
        TextView b = ui.chip(label);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams p = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ui.margins(p, 4, 0, 0, 0);
        actions.addView(b, p);
        return b;
    }

    /** שורה בהגדרות/ברשימה: כותרת וערך, עם לחיצה. */
    LinearLayout item(LinearLayout parent, CharSequence title, CharSequence value, View.OnClickListener l) {
        LinearLayout r = ui.column();
        r.setFocusable(l != null);
        r.setClickable(l != null);
        r.setBackgroundDrawable(ui.ghost(16));
        r.setPadding(ui.dp(20), ui.dp(10), ui.dp(20), ui.dp(10));
        r.setMinimumHeight(ui.dp(52));
        r.addView(ui.text(title, 16, ui.onSurface, false));
        if (value != null && value.length() > 0) r.addView(ui.text(value, 13, ui.onSurfaceVariant, false));
        if (l != null) r.setOnClickListener(l);
        parent.addView(r, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return r;
    }

    /** הודעה קצרה בתחתית (Toast). */
    void toast(String s) {
        android.widget.Toast.makeText(this, s, android.widget.Toast.LENGTH_SHORT).show();
    }
}
