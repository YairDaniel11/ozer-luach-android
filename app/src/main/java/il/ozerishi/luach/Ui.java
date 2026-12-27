package il.ozerishi.luach;

// מועתק מ-ozer-ishi-android, commit 9f4977b (מקור האמת: העוזר). תיקון כאן - לבדוק גם שם ובשאר האפליקציות הנלוות.

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * מערכת העיצוב: ערכות צבע בסגנון Material 3 שנגזרות מצבע בסיס, ורכיבים (כפתורים, צ'יפים, כרטיסים,
 * דיאלוגים) שנבנים בקוד עם מצבי לחיצה ומיקוד - בלי AndroidX ובלי XML לכל צבע, ועובד מ-API 19.
 * מיקוד במקשים מסומן בטבעת עבה וברקע מודגש, כדי שתמיד יהיה ברור איפה אתה.
 */
final class Ui {

    // ---------- ערכות צבע ----------

    static final String[] PALETTE_NAMES = {"ענבר", "טורקיז", "כחול", "סגול", "ירוק", "אפור", "מקורי (שיאומי S1+)"};
    static final int[] PALETTE_SEEDS = {0xFF9A4A16, 0xFF006A60, 0xFF2F5DA8, 0xFF6750A4, 0xFF3B6D11, 0xFF5F5E5A, 0xFF8F8F8F};
    /** הערכה "מקורי": הגוונים של הלוח העברי הישן (HebQin) - רקע שחור, משבצות אפורות, כתום להדגשה. תמיד כהה. */
    static final int ORIGINAL = 6;

    final boolean dark;
    final int primary, onPrimary, primaryContainer, onPrimaryContainer;
    final int surface, surfaceContainer, surfaceHigh, onSurface, onSurfaceVariant, outline;
    final int error, errorContainer, onErrorContainer, ring;
    final float scale;
    /** צבעי הלוח (חודש/יום/אירועים): משבצת, ניווט, נבחר, היום, סוגי ימים, סימון אירוע, הדגשה. */
    final int calGrid, calLine, calCell, calText, calNav, calNavText, calSel, calSelText, calToday;
    final int daySat, dayFri, dayHoliday, dayRoshChodesh, eventMark, accent, onAccent;
    /** צבע התאריך בימים שאינם מהחודש המוצג (אפור). */
    final int calOutText;
    /** צל לטקסט במשבצות (כמו במקור). */
    final boolean calShadow;
    private final Context ctx;
    private final float density;

    Ui(Context c) {
        ctx = c;
        density = c.getResources().getDisplayMetrics().density;
        scale = Prefs.SIZES[Math.max(0, Math.min(Prefs.SIZES.length - 1, Prefs.textSize(c)))];
        int p = Math.max(0, Math.min(PALETTE_SEEDS.length - 1, Prefs.palette(c)));
        int seed = PALETTE_SEEDS[p];
        dark = isDark(c);
        int white = Color.WHITE, black = Color.BLACK;
        if (p == ORIGINAL) {
            primary = 0xFFF47A00;
            onPrimary = black;
            primaryContainer = 0xFFD9D9D9;
            onPrimaryContainer = black;
            surface = black;
            surfaceContainer = 0xFF1B1B1B;
            surfaceHigh = 0xFF2E2E2E;
            onSurface = white;
            error = 0xFFFFB4AB;
            errorContainer = 0xFF93000A;
            onErrorContainer = 0xFFFFDAD6;
            ring = 0xFF4FD0E0;
        } else if (!dark) {
            primary = seed;
            onPrimary = white;
            primaryContainer = mix(seed, white, 0.80f);
            onPrimaryContainer = mix(seed, black, 0.55f);
            surface = mix(seed, white, 0.965f);
            surfaceContainer = mix(seed, white, 0.915f);
            surfaceHigh = mix(seed, white, 0.865f);
            onSurface = mix(seed, black, 0.82f);
            error = 0xFFBA1A1A;
            errorContainer = 0xFFFFDAD6;
            onErrorContainer = 0xFF410002;
            ring = mix(seed, black, 0.45f);
        } else {
            primary = mix(seed, white, 0.50f);
            onPrimary = mix(seed, black, 0.70f);
            primaryContainer = mix(seed, black, 0.45f);
            onPrimaryContainer = mix(seed, white, 0.82f);
            surface = mix(seed, black, 0.90f);
            surfaceContainer = mix(seed, black, 0.84f);
            surfaceHigh = mix(seed, black, 0.77f);
            onSurface = mix(seed, white, 0.90f);
            error = 0xFFFFB4AB;
            errorContainer = 0xFF93000A;
            onErrorContainer = 0xFFFFDAD6;
            ring = mix(seed, white, 0.78f);
        }
        onSurfaceVariant = mix(onSurface, surface, 0.30f);
        outline = mix(onSurface, surface, 0.55f);
        eventMark = 0xFFE8A400;
        if (p == ORIGINAL) {
            calGrid = 0xFF8F8F8F;
            calLine = 0xFFC9C9C9;
            calCell = 0xFFA7A7A7;
            calText = white;
            calNav = 0xFF8F8F8F;
            calNavText = white;
            calSel = 0xFF2F6FB5;
            calSelText = white;
            calToday = 0xFF4FD0E0;
            daySat = 0xFFFF1A1A;
            dayFri = 0xFF2563EA;
            dayHoliday = 0xFFE026ED;
            dayRoshChodesh = 0xFFC00000;
            accent = 0xFFF45600;
            onAccent = white;
            calShadow = true;
        } else {
            calGrid = surfaceHigh;
            calLine = mix(surfaceHigh, onSurface, 0.12f);
            calCell = surfaceContainer;
            calText = onSurface;
            calNav = primary;
            calNavText = onPrimary;
            calSel = primary;
            calSelText = onPrimary;
            calToday = dark ? mix(seed, white, 0.75f) : mix(seed, black, 0.35f);
            daySat = dark ? 0xFFFF8A80 : 0xFFC62828;
            dayFri = dark ? 0xFF8AB4FF : 0xFF1F5FD6;
            dayHoliday = dark ? 0xFFE59AF0 : 0xFF9C27B0;
            dayRoshChodesh = dark ? 0xFFFF9E7A : 0xFFC2410C;
            accent = primaryContainer;
            onAccent = onPrimaryContainer;
            calShadow = false;
        }
        calOutText = p == ORIGINAL ? mix(calCell, black, 0.45f) : mix(calText, calCell, 0.55f);
    }

    /** גופן התאריכים: מעט דק מהדגשה מלאה (medium מאנדרואיד 5; לפני כן - רגיל). */
    static Typeface dateFont() {
        return Build.VERSION.SDK_INT >= 21 ? Typeface.create("sans-serif-medium", Typeface.NORMAL) : Typeface.DEFAULT;
    }

    /** פס עליון בצבע הניווט (כמו פס החודש). */
    LinearLayout navBar() {
        LinearLayout bar = row();
        bar.setBackgroundColor(calNav);
        bar.setPadding(dp(8), dp(5), dp(8), dp(5));
        return bar;
    }

    /** שורת אירוע בסגנון המקור: מלבן ברוחב מלא; המודגש בצבע ההדגשה (כתום במקור), השאר עם קו מפריד. */
    LinearLayout eventCard(boolean hl) {
        LinearLayout l = column();
        // בלי קו מתאר: בין שני אירועים הוא נראה כפס כהה (ההצללה לסירוגין מפרידה ביניהם)
        GradientDrawable ld = new GradientDrawable();
        ld.setColor(hl ? accent : surface);
        StateListDrawable s = new StateListDrawable();
        GradientDrawable focused = new GradientDrawable();
        focused.setColor(hl ? accent : surfaceContainer);
        focused.setStroke(dp(3), ring);
        s.addState(new int[]{android.R.attr.state_focused}, focused);
        s.addState(new int[]{android.R.attr.state_pressed}, focused);
        s.addState(new int[]{}, ld);
        l.setBackgroundDrawable(s);
        l.setPadding(dp(10), dp(8), dp(10), dp(8));
        return l;
    }

    static boolean systemDark(Context c) {
        int night = c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return night == Configuration.UI_MODE_NIGHT_YES;
    }

    static boolean isDark(Context c) {
        if (Prefs.palette(c) == ORIGINAL) return true;
        int m = Prefs.mode(c);
        if (m == Prefs.MODE_DARK) return true;
        if (m == Prefs.MODE_LIGHT) return false;
        return systemDark(c);
    }

    static int mix(int a, int b, float t) {
        int r = (int) (Color.red(a) + (Color.red(b) - Color.red(a)) * t);
        int g = (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * t);
        int bl = (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t);
        return Color.rgb(r, g, bl);
    }

    static int alpha(int color, float a) {
        return (color & 0x00FFFFFF) | ((int) (a * 255) << 24);
    }

    int dp(float v) {
        return Math.round(v * density);
    }

    // ---------- ערכת נושא לחלון ----------

    /** לפני super.onCreate: ערכת בסיס כהה/בהירה (שדות טקסט, גלילה). */
    static void applyTheme(Activity a) {
        a.setTheme(isDark(a) ? R.style.AppDark : R.style.AppLight);
    }

    /** צבעי שורת המצב והניווט (API 21+), ואייקונים כהים על רקע בהיר (API 23+/26+). */
    void styleWindow(Activity a) {
        Window w = a.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(surface));
        if (Build.VERSION.SDK_INT >= 21) {
            w.setStatusBarColor(surface);
            w.setNavigationBarColor(surfaceContainer);
        }
        View decor = w.getDecorView();
        if (Build.VERSION.SDK_INT >= 17) decor.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        if (Build.VERSION.SDK_INT >= 23) {
            int f = decor.getSystemUiVisibility();
            f = dark ? f & ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR : f | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= 26) {
                f = dark ? f & ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : f | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            decor.setSystemUiVisibility(f);
        }
    }

    // ---------- רקעים ----------

    GradientDrawable shape(int fill, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    /** רקע עם מצבי לחיצה ומיקוד: שכבת מצב (כמו M3) וטבעת מיקוד. content = צבע התוכן שעל הרקע. */
    Drawable states(int fill, int content, float radiusDp) {
        StateListDrawable s = new StateListDrawable();
        GradientDrawable pressed = shape(mix(fill, content, 0.16f), radiusDp);
        GradientDrawable focused = shape(mix(fill, content, 0.12f), radiusDp);
        focused.setStroke(dp(3), ring);
        GradientDrawable focusedPressed = shape(mix(fill, content, 0.20f), radiusDp);
        focusedPressed.setStroke(dp(3), ring);
        s.addState(new int[]{android.R.attr.state_focused, android.R.attr.state_pressed}, focusedPressed);
        s.addState(new int[]{android.R.attr.state_pressed}, pressed);
        s.addState(new int[]{android.R.attr.state_focused}, focused);
        s.addState(new int[]{android.R.attr.state_selected}, focused);
        s.addState(new int[]{}, shape(fill, radiusDp));
        return s;
    }

    /** רקע שקוף שמופיע רק בלחיצה/מיקוד (שורות רשימה, כפתורי אייקון). */
    Drawable ghost(float radiusDp) {
        StateListDrawable s = new StateListDrawable();
        GradientDrawable pressed = shape(alpha(onSurface, 0.12f), radiusDp);
        GradientDrawable focused = shape(alpha(onSurface, 0.08f), radiusDp);
        focused.setStroke(dp(3), ring);
        s.addState(new int[]{android.R.attr.state_pressed}, pressed);
        s.addState(new int[]{android.R.attr.state_focused}, focused);
        s.addState(new int[]{}, new ColorDrawable(Color.TRANSPARENT));
        return s;
    }

    // ---------- טקסט ----------

    TextView text(CharSequence s, float sp, int color, boolean bold) {
        TextView t = new TextView(ctx);
        t.setText(s);
        t.setTextColor(color);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp * scale);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLineSpacing(0, 1.15f);
        t.setGravity(Gravity.START);
        if (Build.VERSION.SDK_INT >= 17) t.setTextDirection(View.TEXT_DIRECTION_RTL);
        return t;
    }

    // ---------- כפתורים ----------

    private TextView button(CharSequence label, int fill, int content, float sp, float radius) {
        TextView b = text(label, sp, content, true);
        b.setGravity(Gravity.CENTER);
        b.setSingleLine(true);
        b.setFocusable(true);
        b.setClickable(true);
        b.setBackgroundDrawable(states(fill, content, radius));
        b.setMinHeight(dp(44));
        b.setPadding(dp(18), dp(8), dp(18), dp(8));
        return b;
    }

    TextView filled(CharSequence label) {
        return button(label, primary, onPrimary, 15, 3);
    }

    TextView tonal(CharSequence label) {
        return button(label, primaryContainer, onPrimaryContainer, 15, 3);
    }

    /** צ'יפ: רקע עדין עם מסגרת דקה. */
    TextView chip(CharSequence label) {
        TextView b = text(label, 14, onSurface, false);
        b.setGravity(Gravity.CENTER);
        b.setSingleLine(true);
        b.setFocusable(true);
        b.setClickable(true);
        StateListDrawable s = new StateListDrawable();
        GradientDrawable normal = shape(surface, 12);
        normal.setStroke(dp(1), outline);
        GradientDrawable pressed = shape(mix(surface, onSurface, 0.14f), 12);
        pressed.setStroke(dp(1), outline);
        GradientDrawable focused = shape(primaryContainer, 12);
        focused.setStroke(dp(3), ring);
        s.addState(new int[]{android.R.attr.state_pressed}, pressed);
        s.addState(new int[]{android.R.attr.state_focused}, focused);
        s.addState(new int[]{}, normal);
        b.setBackgroundDrawable(s);
        b.setMinHeight(dp(40));
        b.setPadding(dp(14), dp(6), dp(14), dp(6));
        return b;
    }

    /** כפתור אייקון עגול. fill=0 -> שקוף. */
    ImageView icon(int res, String desc, int fill, int tint, float sizeDp) {
        ImageView v = new ImageView(ctx);
        v.setImageResource(res);
        v.setColorFilter(tint, PorterDuff.Mode.SRC_IN);
        v.setScaleType(ImageView.ScaleType.CENTER);
        v.setContentDescription(desc);
        v.setFocusable(true);
        v.setClickable(true);
        v.setBackgroundDrawable(fill == 0 ? ghost(sizeDp / 2) : states(fill, tint, sizeDp / 2));
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        return v;
    }

    // ---------- מכלים ----------

    LinearLayout column() {
        LinearLayout l = new LinearLayout(ctx);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    LinearLayout row() {
        LinearLayout l = new LinearLayout(ctx);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    LinearLayout card(int fill) {
        LinearLayout l = column();
        l.setBackgroundDrawable(shape(fill, 22));
        l.setPadding(dp(18), dp(14), dp(18), dp(14));
        return l;
    }

    static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    static LinearLayout.LayoutParams lp(int w, int h, float weight) {
        return new LinearLayout.LayoutParams(w, h, weight);
    }

    LinearLayout.LayoutParams margins(LinearLayout.LayoutParams p, float start, float top, float end, float bottom) {
        p.setMargins(dp(end), dp(top), dp(start), dp(bottom));
        if (Build.VERSION.SDK_INT >= 17) {
            p.setMarginStart(dp(start));
            p.setMarginEnd(dp(end));
        }
        return p;
    }

    /** כותרת מקטע קטנה בצבע הראשי. */
    TextView section(String s) {
        TextView t = text(s, 13, primary, true);
        t.setPadding(dp(20), dp(18), dp(20), dp(6));
        return t;
    }

    // ---------- דיאלוגים ----------

    interface OnChoose {
        void onChoose(int index);
    }

    private Dialog base(String title, View content) {
        final Dialog d = new Dialog(ctx);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = column();
        box.setBackgroundDrawable(shape(surfaceHigh, 28));
        box.setPadding(dp(8), dp(20), dp(8), dp(12));
        if (Build.VERSION.SDK_INT >= 17) box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        TextView t = text(title, 20, onSurface, true);
        t.setPadding(dp(16), 0, dp(16), dp(12));
        box.addView(t);
        box.addView(content);
        d.setContentView(box);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = (int) (ctx.getResources().getDisplayMetrics().widthPixels * 0.92f);
            w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        return d;
    }

    /**
     * תפריט אריחים, 3 בשורה (כמו התפריט של הלוח המקורי). keys = המקש הקצר שמוצג גדול (ריק = בלי),
     * back = אינדקס האריח שהוא "חזרה" (סוגר בלי בחירה; בשורה RTL אינדקס 0 בכל שורה הוא הימני).
     */
    Dialog tiles(String title, String[] keys, String[] labels, int back, final OnChoose cb) {
        LinearLayout grid = column();
        final Dialog d = base(title, grid);
        View first = null;
        LinearLayout line = null;
        for (int i = 0; i < labels.length; i++) {
            if (i % 3 == 0) {
                line = row();
                if (Build.VERSION.SDK_INT >= 17) line.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                line.setPadding(dp(8), 0, dp(8), 0);
                grid.addView(line, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            final int idx = i;
            final boolean isBack = i == back;
            String k = keys[i] == null ? "" : keys[i];
            TextView t = text(k.length() > 0 ? k + "\n" + labels[i] : labels[i], 13, isBack ? onPrimaryContainer : onSurface, false);
            if (k.length() > 0) {
                android.text.SpannableString ss = new android.text.SpannableString(k + "\n" + labels[i]);
                ss.setSpan(new android.text.style.RelativeSizeSpan(1.5f), 0, k.length(), 0);
                ss.setSpan(new android.text.style.StyleSpan(Typeface.BOLD), 0, k.length(), 0);
                t.setText(ss);
            }
            t.setGravity(Gravity.CENTER);
            t.setFocusable(true);
            t.setClickable(true);
            t.setMinHeight(dp(56));
            t.setPadding(dp(4), dp(6), dp(4), dp(6));
            t.setBackgroundDrawable(isBack ? states(primaryContainer, onPrimaryContainer, 2) : states(surfaceContainer, onSurface, 2));
            t.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (isBack) {
                        d.cancel();
                        return;
                    }
                    d.dismiss();
                    cb.onChoose(idx);
                }
            });
            LinearLayout.LayoutParams l = lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            l.setMargins(dp(1), dp(1), dp(1), dp(1));
            line.addView(t, l);
            if (first == null) first = t;
        }
        Window w = d.getWindow();
        if (w != null) {
            w.setGravity(Gravity.BOTTOM);
            w.setLayout(ctx.getResources().getDisplayMetrics().widthPixels, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        d.show();
        if (first != null) first.requestFocus();
        return d;
    }

    /** רשימת בחירה; הפריט הנבחר מסומן ומקבל מיקוד ראשוני. */
    Dialog choose(String title, String[] items, int selected, final OnChoose cb) {
        LinearLayout list = column();
        ScrollView sv = new ScrollView(ctx);
        sv.addView(list);
        final Dialog d = base(title, sv);
        View first = null;
        for (int i = 0; i < items.length; i++) {
            final int idx = i;
            boolean sel = i == selected;
            TextView row = text((sel ? "●  " : "○  ") + items[i], 17, sel ? primary : onSurface, sel);
            row.setFocusable(true);
            row.setClickable(true);
            row.setMinHeight(dp(52));
            row.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            row.setPadding(dp(16), dp(8), dp(16), dp(8));
            row.setBackgroundDrawable(ghost(16));
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    d.dismiss();
                    cb.onChoose(idx);
                }
            });
            list.addView(row, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            if (sel || first == null) first = row;
        }
        list.addView(single(back(d)));
        final View focus = first;
        d.show();
        if (focus != null) focus.requestFocus();
        return d;
    }

    /** הודעה עם כפתור סגירה (למשל אודות). */
    Dialog message(String title, CharSequence body) {
        return message(title, body, false);
    }

    /**
     * fromTop: טקסט ארוך (למשל הסבר ועזרה) - המיקוד על הגלילה ולא על "סגירה", כדי שהתצוגה תתחיל מלמעלה
     * ומקשי החצים יגללו (בסוף הטקסט - חץ למטה מגיע לכפתור).
     */
    Dialog message(String title, CharSequence body, boolean fromTop) {
        LinearLayout inner = column();
        TextView t = text(body, 15, onSurfaceVariant, false);
        t.setPadding(dp(16), 0, dp(16), dp(12));
        inner.addView(t);
        final ScrollView sv = new ScrollView(ctx);
        sv.addView(inner);
        if (fromTop) {
            sv.setFocusable(true);
            sv.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
        }
        final Dialog d = base(title, sv);
        TextView ok = filled("סגירה");
        ok.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { d.dismiss(); }
        });
        inner.addView(single(ok));
        d.show();
        if (fromTop) {
            sv.requestFocus();
            sv.post(new Runnable() {
                @Override public void run() { sv.scrollTo(0, 0); }
            });
        } else {
            ok.requestFocus();
        }
        return d;
    }

    /** שאלה עם שני כפתורים (למשל "עדכן כעת" / "אחר כך"). */
    Dialog confirm(String title, String body, String yes, String no, final Runnable onYes, final Runnable onNo) {
        LinearLayout inner = column();
        TextView t = text(body, 15, onSurfaceVariant, false);
        t.setPadding(dp(16), 0, dp(16), dp(12));
        inner.addView(t);
        ScrollView sv = new ScrollView(ctx);
        sv.addView(inner);
        final Dialog d = base(title, sv);
        TextView ok = filled(yes);
        TextView later = tonal(no);
        ok.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                d.dismiss();
                if (onYes != null) onYes.run();
            }
        });
        later.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                d.dismiss();
                if (onNo != null) onNo.run();
            }
        });
        d.setOnCancelListener(new android.content.DialogInterface.OnCancelListener() {
            @Override public void onCancel(android.content.DialogInterface di) {
                if (onNo != null) onNo.run();
            }
        });
        inner.addView(pair(ok, later));
        d.show();
        ok.requestFocus();
        return d;
    }

    /**
     * שורות כפתורים (כלל קבוע מהמשתמש, בכל המסכים): הכפתורים מתחלקים שווה בשווה על כל רוחב החלון;
     * אישור/המשך/שמירה תמיד משמאל, ביטול/חזרה תמיד מימין. השורה נבנית משמאל לימין (LTR קבוע), כדי שהסדר
     * יהיה נכון גם באנדרואיד 4.4, שבו אי אפשר לקבוע כיוון RTL והשורה תמיד משמאל לימין.
     * (שינוי מהעוזר: שם האישור היה מימין והכפתורים ברוחב התוכן.)
     */
    LinearLayout pair(TextView ok, TextView cancel) {
        return buttons(ok, cancel);
    }

    /** שלושה כפתורים: אישור משמאל, פעולה נוספת (למשל מחיקה) באמצע, ביטול מימין - שליש כל אחד. */
    LinearLayout trio(TextView ok, TextView middle, TextView cancel) {
        return buttons(ok, middle, cancel);
    }

    /** כפתור יחיד (סגירה/ביטול/חזרה) - על כל רוחב החלון. */
    LinearLayout single(TextView b) {
        return buttons(b);
    }

    /** משמאל לימין, כל כפתור באותו רוחב. */
    private LinearLayout buttons(TextView... leftToRight) {
        LinearLayout row = row();
        if (Build.VERSION.SDK_INT >= 17) row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        row.setPadding(dp(12), dp(4), dp(12), dp(4));
        for (TextView b : leftToRight) {
            LinearLayout.LayoutParams l = lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            l.setMargins(dp(4), 0, dp(4), 0);
            b.setGravity(Gravity.CENTER);
            if (leftToRight.length > 1) {
                // במסך צר כיתוב ארוך ("יציאה בלי שמירה") נשבר לשתי שורות במקום להיחתך
                b.setSingleLine(false);
                b.setMaxLines(2);
                b.setPadding(dp(6), dp(6), dp(6), dp(6));
            }
            row.addView(b, l);
        }
        return row;
    }

    static final class Progress {
        Dialog dialog;
        TextView text;
    }

    /** חלון התקדמות (טקסט שמתעדכן) עם כפתור ביטול אופציונלי. */
    Progress progress(String title, String body, final Runnable onCancel) {
        LinearLayout inner = column();
        final Progress p = new Progress();
        p.text = text(body, 17, onSurface, false);
        p.text.setPadding(dp(16), 0, dp(16), dp(12));
        inner.addView(p.text);
        p.dialog = base(title, inner);
        p.dialog.setCancelable(onCancel != null);
        if (onCancel != null) {
            TextView stop = tonal("ביטול");
            stop.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    p.dialog.dismiss();
                    onCancel.run();
                }
            });
            p.dialog.setOnCancelListener(new android.content.DialogInterface.OnCancelListener() {
                @Override public void onCancel(android.content.DialogInterface di) { onCancel.run(); }
            });
            inner.addView(single(stop));
        }
        p.dialog.show();
        return p;
    }

    interface OnText {
        void onText(String text);
    }

    /** שדה טקסט עם כפתור שמירה. */
    Dialog input(String title, String value, final OnText cb) {
        return input(title, value, cb, null, null);
    }

    /** שדה טקסט עם כפתור שמירה, וכפתור נוסף (למשל "אמור את השם"). altLabel = null - בלי. */
    Dialog input(String title, String value, final OnText cb, String altLabel, final Runnable alt) {
        LinearLayout inner = column();
        final android.widget.EditText e = new android.widget.EditText(ctx);
        e.setText(value);
        e.setSingleLine(true);
        e.setTextColor(onSurface);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        if (value != null) e.setSelection(value.length());
        LinearLayout.LayoutParams elp = lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        elp.setMargins(dp(16), 0, dp(16), dp(8));
        inner.addView(e, elp);
        final Dialog d = base(title, inner);
        TextView ok = filled("שמירה");
        ok.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                d.dismiss();
                cb.onText(e.getText().toString().trim());
            }
        });
        TextView other;
        if (altLabel != null) {
            other = tonal(altLabel);
            other.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    d.dismiss();
                    alt.run();
                }
            });
        } else {
            other = tonal("ביטול");
            other.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { d.dismiss(); }
            });
        }
        inner.addView(pair(ok, other));
        d.show();
        e.requestFocus();
        return d;
    }

    /** רשימה ארוכה (למשל כל האפליקציות) עם שדה סינון מעליה. מוצגות עד 150 שורות מתאימות. */
    Dialog pick(String title, final String[] items, final OnChoose cb) {
        LinearLayout inner = column();
        final android.widget.EditText filter = new android.widget.EditText(ctx);
        filter.setSingleLine(true);
        filter.setHint("סינון לפי שם...");
        filter.setTextColor(onSurface);
        filter.setHintTextColor(onSurfaceVariant);
        filter.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        LinearLayout.LayoutParams flp = lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        flp.setMargins(dp(16), 0, dp(16), dp(8));
        inner.addView(filter, flp);
        final LinearLayout list = column();
        ScrollView sv = new ScrollView(ctx);
        sv.addView(list);
        inner.addView(sv, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        final Dialog d = base(title, inner);
        final Runnable fill = new Runnable() {
            @Override public void run() {
                list.removeAllViews();
                String q = filter.getText().toString().trim().toLowerCase(java.util.Locale.ROOT);
                int shown = 0;
                for (int i = 0; i < items.length && shown < 150; i++) {
                    if (q.length() > 0 && !items[i].toLowerCase(java.util.Locale.ROOT).contains(q)) continue;
                    final int idx = i;
                    TextView row = text(items[i], 17, onSurface, false);
                    row.setFocusable(true);
                    row.setClickable(true);
                    row.setMinHeight(dp(52));
                    row.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
                    row.setPadding(dp(16), dp(8), dp(16), dp(8));
                    row.setBackgroundDrawable(ghost(16));
                    row.setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            d.dismiss();
                            cb.onChoose(idx);
                        }
                    });
                    list.addView(row, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                    shown++;
                }
                if (shown == 0) {
                    TextView none = text(items.length == 0 ? "הרשימה ריקה" : "אין התאמות", 15, onSurfaceVariant, false);
                    none.setPadding(dp(16), dp(8), dp(16), dp(8));
                    list.addView(none);
                }
                list.addView(single(back(d)));
            }
        };
        filter.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence c, int a, int b, int n) { }
            @Override public void onTextChanged(CharSequence c, int a, int b, int n) { }
            @Override public void afterTextChanged(android.text.Editable e) { fill.run(); }
        });
        fill.run();
        d.show();
        // במקשים: המיקוד מתחיל ברשימה (חץ למעלה = הסינון); במגע - אפשר להקליד מיד
        View first = list.getChildCount() > 0 && list.getChildAt(0).isFocusable() ? list.getChildAt(0) : filter;
        first.requestFocus();
        return d;
    }

    // ---------- גלגלי בחירה (שעה ותאריך): בלי הקלדה ----------

    interface OnTime {
        void on(int minutes);
    }

    interface OnDate {
        void on(long rd, boolean greg);
    }

    /**
     * גלגל מספרים: + למעלה, הערך באמצע, - למטה. במקשים: חץ למעלה/למטה על הערך מגלגל (ולחיצה ממושכת חוזרת),
     * שמאלה/ימינה עוברים בין הגלגלים, אישור = בוצע.
     */
    final class Wheel {
        final LinearLayout box = column();
        final TextView value;
        int min, max, val;
        String[] labels;
        Runnable change, confirm, toggle;
        /** הקלדת ספרות (רק בשעת התראה - הזנה חופשית); next - אחרי ערך מלא עוברים לגלגל הבא. */
        boolean typing;
        Runnable next;
        /** בקצוות השורה: חץ שמאלה/ימינה עובר לכפתורים למטה (חץ למטה מגלגל ולא יוצא מהגלגל). */
        View leftTarget, rightTarget;
        private int typed = -1;

        Wheel() {
            TextView plus = tonal("+");
            plus.setFocusable(false);
            plus.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { step(1); }
            });
            TextView minus = tonal("\u2212");
            minus.setFocusable(false);
            minus.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { step(-1); }
            });
            value = new TextView(ctx) {
                @Override public boolean onKeyDown(int k, android.view.KeyEvent e) {
                    if (k == android.view.KeyEvent.KEYCODE_DPAD_UP) { step(1); return true; }
                    if (k == android.view.KeyEvent.KEYCODE_DPAD_DOWN) { step(-1); return true; }
                    if (k == android.view.KeyEvent.KEYCODE_POUND && toggle != null) { toggle.run(); return true; }
                    if (k == android.view.KeyEvent.KEYCODE_DPAD_LEFT && leftTarget != null) { leftTarget.requestFocus(); return true; }
                    if (k == android.view.KeyEvent.KEYCODE_DPAD_RIGHT && rightTarget != null) { rightTarget.requestFocus(); return true; }
                    if (typing && k >= android.view.KeyEvent.KEYCODE_0 && k <= android.view.KeyEvent.KEYCODE_9) {
                        type(k - android.view.KeyEvent.KEYCODE_0);
                        return true;
                    }
                    if ((k == android.view.KeyEvent.KEYCODE_DPAD_CENTER || k == android.view.KeyEvent.KEYCODE_ENTER) && confirm != null) {
                        confirm.run();
                        return true;
                    }
                    return super.onKeyDown(k, e);
                }

                @Override protected void onFocusChanged(boolean f, int dir, android.graphics.Rect r) {
                    super.onFocusChanged(f, dir, r);
                    typed = -1;
                }
            };
            value.setTextColor(onSurface);
            value.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22 * scale);
            value.setTypeface(Typeface.DEFAULT_BOLD);
            value.setGravity(Gravity.CENTER);
            value.setSingleLine(true);
            value.setFocusable(true);
            value.setMinHeight(dp(52));
            value.setBackgroundDrawable(states(surfaceContainer, onSurface, 4));
            LinearLayout.LayoutParams lv = lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lv.setMargins(0, dp(4), 0, dp(4));
            box.addView(plus, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            box.addView(value, lv);
            box.addView(minus, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        void set(int min, int max, int v, String[] labels) {
            this.min = min;
            this.max = max;
            this.labels = labels;
            val = Math.max(min, Math.min(max, v));
            show();
        }

        void show() {
            value.setText(labels != null ? labels[val - min] : String.valueOf(val));
        }

        /** ספרה שהוקלדה: "2" ואז "0" = 20; כשאי אפשר להוסיף עוד ספרה - עוברים לגלגל הבא. */
        void type(int d) {
            boolean add = typed >= 0 && typed * 10 + d <= max;
            int v = add ? typed * 10 + d : d;
            boolean full = add || v * 10 > max;
            typed = full ? -1 : v;
            val = Math.max(min, Math.min(max, v));
            show();
            if (change != null) change.run();
            if (full && next != null) next.run();
        }

        void step(int d) {
            typed = -1;
            val += d;
            if (val > max) val = min;
            if (val < min) val = max;
            show();
            if (change != null) change.run();
        }
    }

    private static String two(int n) {
        return n < 10 ? "0" + n : String.valueOf(n);
    }

    /**
     * בחירת שעה בגלילה בין שעות ודקות. אישור משמאל, ביטול מימין; middleLabel (אם יש) - כפתור באמצע
     * (למשל "כל היום"). minutes < 0 - מתחילים מ-8:00.
     */
    Dialog timePicker(String title, int minutes, String middleLabel, final OnTime cb, final Runnable middle) {
        return timePicker(title, minutes, middleLabel, cb, middle, false);
    }

    /** free - אפשר גם להקליד את השעה בספרות (לשעת התראה). */
    Dialog timePicker(String title, int minutes, String middleLabel, final OnTime cb, final Runnable middle, boolean free) {
        if (minutes < 0) minutes = 480;
        LinearLayout inner = column();
        final Wheel h = new Wheel(), m = new Wheel();
        String[] hl = new String[24], ml = new String[60];
        for (int i = 0; i < 24; i++) hl[i] = two(i);
        for (int i = 0; i < 60; i++) ml[i] = two(i);
        h.set(0, 23, minutes / 60, hl);
        m.set(0, 59, minutes % 60, ml);
        LinearLayout row = row();
        if (Build.VERSION.SDK_INT >= 17) row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        row.setPadding(dp(16), 0, dp(16), 0);
        row.addView(captioned(h.box, "שעות"), lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView colon = text(":", 26, onSurface, true);
        colon.setPadding(dp(8), 0, dp(8), 0);
        row.addView(colon);
        row.addView(captioned(m.box, "דקות"), lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        inner.addView(row);
        if (free) {
            h.typing = true;
            m.typing = true;
            h.next = new Runnable() {
                @Override public void run() { m.value.requestFocus(); }
            };
        }
        TextView hint = text(free ? "ספרות - הקלדת השעה · חצים - גלילה · אישור - בוצע"
                : "חצים למעלה/למטה - גלילה · אישור - בוצע", 12, onSurfaceVariant, false);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(dp(8), dp(8), dp(8), dp(4));
        inner.addView(hint);
        final Dialog d = base(title, inner);
        TextView ok = filled("בוצע");
        TextView cancel = tonal("ביטול");
        final Runnable done = new Runnable() {
            @Override public void run() {
                d.dismiss();
                cb.on(h.val * 60 + m.val);
            }
        };
        h.confirm = done;
        m.confirm = done;
        ok.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { done.run(); }
        });
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { d.cancel(); }
        });
        // הכפתור האמצעי (למשל "כל היום") בשורה משלו - במסך צר הוא נחתך בשלישייה
        TextView midBtn = null;
        if (middleLabel != null) {
            TextView mid = tonal(middleLabel);
            midBtn = mid;
            mid.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    d.dismiss();
                    if (middle != null) middle.run();
                }
            });
            inner.addView(single(mid));
        }
        inner.addView(pair(ok, cancel));
        // השעות משמאל, הדקות מימין. למעלה/למטה - שינוי; ימינה/שמאלה - בין השעות לדקות, ועוד לחיצה מעבר
        // לקצה - לכפתור הנוסף (אם יש), ואם אין - שמאלה ל"בוצע", ימינה ל"ביטול"
        h.leftTarget = midBtn != null ? midBtn : ok;
        m.rightTarget = midBtn != null ? midBtn : cancel;
        d.show();
        h.value.requestFocus();
        return d;
    }

    /** גלגל עם כיתוב קטן מתחתיו ("שעות" / "דקות"), כדי שיהיה ברור איזה גלגל הוא מה. */
    private View captioned(View wheel, String caption) {
        LinearLayout c = column();
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.addView(wheel, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView t = text(caption, 12, onSurfaceVariant, false);
        t.setGravity(Gravity.CENTER);
        c.addView(t, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return c;
    }

    private static String[] numberLabels(int from, int to, boolean gematria) {
        String[] a = new String[to - from + 1];
        for (int i = 0; i < a.length; i++) a[i] = gematria ? HebDate.gematria(from + i) : String.valueOf(from + i);
        return a;
    }

    /**
     * בחירת תאריך בגלילה: יום, חודש ושנה, בעברי או בלועזי (כפתור באמצע מחליף; # במקשים).
     * בתחתית מוצג אותו תאריך בלוח השני.
     */
    Dialog datePicker(String title, long rd0, boolean greg0, final OnDate cb) {
        final boolean[] greg = {greg0};
        final long[] rd = {rd0};
        final Wheel day = new Wheel(), mon = new Wheel(), yr = new Wheel();
        final String[] gregMonths = MainActivity.GREG_MONTHS;
        final String[] hebYears = numberLabels(5600, 5999, false);
        for (int i = 0; i < hebYears.length; i++) hebYears[i] = HebDate.gematria((5600 + i) % 1000);
        final String[] hebDays = numberLabels(1, 30, true);
        LinearLayout inner = column();
        LinearLayout row = row();
        if (Build.VERSION.SDK_INT >= 17) row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        row.setPadding(dp(8), 0, dp(8), 0);
        LinearLayout.LayoutParams a = lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        a.setMargins(dp(3), 0, dp(3), 0);
        LinearLayout.LayoutParams b = lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.5f);
        b.setMargins(dp(3), 0, dp(3), 0);
        row.addView(day.box, a);
        row.addView(mon.box, b);
        row.addView(yr.box, b);
        inner.addView(row);
        final TextView other = text("", 14, onSurfaceVariant, false);
        other.setGravity(Gravity.CENTER);
        other.setPadding(dp(8), dp(8), dp(8), dp(2));
        inner.addView(other);
        TextView hint = text("חצים למעלה/למטה - גלילה · # עברי/לועזי · אישור - בוצע", 12, onSurfaceVariant, false);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(dp(8), 0, dp(8), dp(4));
        inner.addView(hint);
        final Dialog d = base(title, inner);
        final TextView ok = filled("בוצע");
        final TextView cancel = tonal("ביטול");
        final TextView mode = tonal(greg0 ? "עברי" : "לועזי");
        final int[] hebY = {0};

        // טוען את הגלגלים מהתאריך הנוכחי
        final Runnable load = new Runnable() {
            @Override public void run() {
                java.util.Calendar c = HebDate.toCalendar(rd[0]);
                if (greg[0]) {
                    int y = c.get(java.util.Calendar.YEAR), mo = c.get(java.util.Calendar.MONTH) + 1;
                    yr.set(1900, 2100, y, null);
                    mon.set(1, 12, mo, gregMonths);
                    day.set(1, c.getActualMaximum(java.util.Calendar.DAY_OF_MONTH), c.get(java.util.Calendar.DAY_OF_MONTH), null);
                    other.setText(HebDate.of(c).toString());
                } else {
                    HebDate h = HebDate.of(c);
                    hebY[0] = h.year;
                    int n = HebDate.isLeap(h.year) ? 13 : 12;
                    String[] names = new String[n];
                    for (int i = 1; i <= n; i++) names[i - 1] = HebDate.monthName(h.year, i);
                    yr.set(5600, 5999, h.year, hebYears);
                    mon.set(1, n, h.month, names);
                    int len = HebDate.daysInMonth(h.year, h.month);
                    String[] dl = new String[len];
                    System.arraycopy(hebDays, 0, dl, 0, len);
                    day.set(1, len, h.day, dl);
                    other.setText(c.get(java.util.Calendar.DAY_OF_MONTH) + "." + (c.get(java.util.Calendar.MONTH) + 1) + "." + c.get(java.util.Calendar.YEAR));
                }
            }
        };
        // אחרי שינוי בגלגל: מחשב תאריך חדש (עם חיתוך יום/חודש) וטוען מחדש
        final Wheel[] changed = new Wheel[1];
        Runnable onChange = new Runnable() {
            @Override public void run() {
                if (greg[0]) {
                    int y = yr.val, mo = mon.val;
                    int len = new java.util.GregorianCalendar(y, mo - 1, 1).getActualMaximum(java.util.Calendar.DAY_OF_MONTH);
                    rd[0] = HebDate.fixedFromGregorian(y, mo, Math.min(day.val, len));
                } else {
                    int y = yr.val, mo = mon.val;
                    if (y != hebY[0]) {
                        // שנה אחרת: נשארים באותו חודש לפי שמו (אדר א'/ב' <-> אדר)
                        int em = Event.eventMonth(hebY[0], mo);
                        mo = Rules.months(em, y, Prefs.ADAR_I)[0];
                    }
                    mo = Math.min(mo, HebDate.isLeap(y) ? 13 : 12);
                    rd[0] = HebDate.rdOf(y, mo, Math.min(day.val, HebDate.daysInMonth(y, mo)));
                }
                load.run();
            }
        };
        day.change = onChange;
        mon.change = onChange;
        yr.change = onChange;
        final Runnable toggle = new Runnable() {
            @Override public void run() {
                greg[0] = !greg[0];
                mode.setText(greg[0] ? "עברי" : "לועזי");
                load.run();
            }
        };
        final Runnable done = new Runnable() {
            @Override public void run() {
                d.dismiss();
                cb.on(rd[0], greg[0]);
            }
        };
        for (Wheel w : new Wheel[]{day, mon, yr}) {
            w.toggle = toggle;
            w.confirm = done;
        }
        load.run();
        ok.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { done.run(); }
        });
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { d.cancel(); }
        });
        mode.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggle.run(); }
        });
        inner.addView(trio(ok, mode, cancel));
        // השורה מימין לשמאל: היום מימין, השנה משמאל
        yr.leftTarget = ok;
        day.rightTarget = cancel;
        d.show();
        day.value.requestFocus();
        return d;
    }

    /** חלון עם תוכן חופשי (שורות שנבנו בקוד) וכפתור סגירה, עם גלילה. */
    Dialog sheet(String title, LinearLayout inner) {
        ScrollView sv = new ScrollView(ctx);
        sv.addView(inner);
        final Dialog d = base(title, sv);
        TextView ok = filled("סגירה");
        ok.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { d.dismiss(); }
        });
        inner.addView(single(ok));
        d.show();
        // מיקוד ראשון למעלה (ולא בכפתור הסגירה שבסוף), כדי שהחלון לא ייפתח גלול לסוף
        View first = firstFocusable(inner);
        (first != null ? first : ok).requestFocus();
        return d;
    }

    /** כפתור "חזרה" שסוגר את החלון. */
    private TextView back(final Dialog d) {
        TextView b = tonal("חזרה");
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { d.cancel(); }
        });
        return b;
    }

    private static View firstFocusable(View v) {
        if (v.isFocusable() && v.getVisibility() == View.VISIBLE) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View f = firstFocusable(g.getChildAt(i));
                if (f != null) return f;
            }
        }
        return null;
    }
}
