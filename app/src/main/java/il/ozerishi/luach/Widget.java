package il.ozerishi.luach;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.widget.RemoteViews;

import java.util.Calendar;
import java.util.List;

/**
 * וידג'ט: התאריך העברי, היום (חג או פרשת השבוע), והאירוע הקרוב.
 * מתעדכן אחרי כל שינוי באירועים (Store.changed), בחצות (התראה לא מעירה), ואחרי הפעלה/שינוי שעה.
 */
public class Widget extends AppWidgetProvider {
    static final String ACTION_MIDNIGHT = "il.ozerishi.luach.MIDNIGHT";

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        updateAll(c);
    }

    @Override public void onEnabled(Context c) {
        updateAll(c);
    }

    @Override public void onDisabled(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(midnight(c));
    }

    @Override public void onReceive(Context c, Intent i) {
        super.onReceive(c, i);
        if (ACTION_MIDNIGHT.equals(i.getAction())) updateAll(c);
    }

    private static PendingIntent midnight(Context c) {
        Intent i = new Intent(c, Widget.class).setAction(ACTION_MIDNIGHT);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c, 2, i, flags);
    }

    /** הטקסטים: {תאריך עברי, יום, אירוע קרוב}. */
    static String[] texts(Context c) {
        long today = MainActivity.today();
        DayInfo d = DayInfo.of(today);
        String day = DayInfo.DAYS[DayInfo.dow(today)] + " · " + DayInfo.greg(today);
        String extra = d.labels.isEmpty() ? null : d.labels.get(0);
        if (extra == null) {
            String p = DayInfo.weekParasha(today);
            if (p != null) extra = Parasha.isPortion(p) ? "פרשת " + p : p;
        }
        if (extra != null) day = extra + " · " + day;
        String next = "";
        try {
            next = nextText(Store.get(c).all(), today, Prefs.rules(c), Prefs.widgetNext(c));
        } catch (Throwable t) {
            Files.log("וידג'ט: " + t);
        }
        return new String[]{d.heb.toString(), day, next};
    }

    /** שורת האירוע הקרוב, או ריק כשאין אירוע או שהוא רחוק מהמותר לפי show (Prefs.NEXT_*). */
    static String nextText(List<Event> events, long today, Rules.Settings s, int show) {
        if (show == Prefs.NEXT_HIDDEN) return "";
        long best = -1;
        Event be = null;
        for (Event e : events) {
            long n = Rules.next(e, today, s);
            if (n >= 0 && (best < 0 || n < best)) {
                best = n;
                be = e;
            }
        }
        if (be == null) return "";
        if (show == Prefs.NEXT_DAY && best > today) return "";
        if (show == Prefs.NEXT_DAY_BEFORE && best > today + 1) return "";
        String when = best == today ? "היום" : best == today + 1 ? "מחר" : "בעוד " + (best - today) + " ימים";
        return when + ": " + Rules.label(be, best);
    }

    /** רקעים לבחירה בהגדרות (Prefs.WIDGET_BG_NAMES), וצבעי הכתב לכל אחד: {תאריך, יום, אירוע}. */
    private static final int[] BG = {R.drawable.widget_bg, R.drawable.widget_bg_black, R.drawable.widget_bg_light,
            R.drawable.widget_bg_none, R.drawable.widget_bg_none};
    private static final int[][] FG = {
            {0xFFFFFFFF, 0xDDFFFFFF, 0xFFFFD38A},
            {0xFFFFFFFF, 0xDDFFFFFF, 0xFFFFD38A},
            {0xFF1B3A6B, 0xFF444444, 0xFFB3261E},
            {0xFFFFFFFF, 0xEEFFFFFF, 0xFFFFD38A},
            {0xFF1B1B1F, 0xFF333333, 0xFFB3261E}};
    /** גודל הכתב (sp) לכל גודל בהגדרות: {תאריך, שורות}. */
    private static final int[][] SIZE = {{15, 11}, {18, 13}, {22, 16}, {26, 19}};

    private static void style(Context c, RemoteViews v, boolean hasNext) {
        int bg = Prefs.widgetBg(c), sz = Prefs.widgetSize(c);
        v.setInt(R.id.widget_root, "setBackgroundResource", BG[bg]);
        v.setTextColor(R.id.w_heb, FG[bg][0]);
        v.setTextColor(R.id.w_day, FG[bg][1]);
        v.setTextColor(R.id.w_next, FG[bg][2]);
        v.setTextViewTextSize(R.id.w_heb, android.util.TypedValue.COMPLEX_UNIT_SP, SIZE[sz][0]);
        v.setTextViewTextSize(R.id.w_day, android.util.TypedValue.COMPLEX_UNIT_SP, SIZE[sz][1]);
        v.setTextViewTextSize(R.id.w_next, android.util.TypedValue.COMPLEX_UNIT_SP, SIZE[sz][1]);
        v.setViewVisibility(R.id.w_next, hasNext ? android.view.View.VISIBLE : android.view.View.GONE);
    }

    /**
     * בזמן מדויק: set() רגיל מ-4.4 והלאה רשאי לאחר בשעות, ואז האירוע של אתמול נשאר בווידג'ט.
     * RTC בלי WAKEUP - לא מעיר את המכשיר; אם הוא ישן, מתעדכן כשהמסך נדלק.
     */
    private static void setMidnight(AlarmManager am, long at, PendingIntent pi) {
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) am.setWindow(AlarmManager.RTC, at, 10 * 60000L, pi);
        else am.setExact(AlarmManager.RTC, at, pi);
    }

    static void updateAll(Context c) {
        try {
            AppWidgetManager m = AppWidgetManager.getInstance(c);
            if (m == null) return;
            int[] ids = m.getAppWidgetIds(new ComponentName(c, Widget.class));
            if (ids == null || ids.length == 0) return;
            String[] t = texts(c);
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
            v.setTextViewText(R.id.w_heb, t[0]);
            v.setTextViewText(R.id.w_day, t[1]);
            v.setTextViewText(R.id.w_next, t[2]);
            style(c, v, t[2].length() > 0);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            Intent open = new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            v.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(c, 3, open, flags));
            m.updateAppWidget(ids, v);
            // עדכון הבא: דקה אחרי חצות
            Calendar n = Calendar.getInstance();
            n.add(Calendar.DAY_OF_MONTH, 1);
            n.set(Calendar.HOUR_OF_DAY, 0);
            n.set(Calendar.MINUTE, 1);
            n.set(Calendar.SECOND, 0);
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am != null) setMidnight(am, n.getTimeInMillis(), midnight(c));
        } catch (Throwable t) {
            Files.log("וידג'ט: " + t);
        }
    }
}
