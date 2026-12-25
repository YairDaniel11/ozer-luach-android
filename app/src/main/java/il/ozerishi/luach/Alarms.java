package il.ozerishi.luach;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * תזכורות: התראה אחת מתוזמנת ב-AlarmManager בכל רגע - לתזכורת הקרובה. כשהיא מגיעה שולחים את כל
 * התזכורות שהגיע זמנן ומתזמנים את הבאה. אחרי הפעלת המכשיר, שינוי שעה/אזור זמן ועדכון - תזמון מחדש,
 * ותזכורות שהוחמצו (עד 12 שעות אחורה) נשלחות. החישוב עצמו (due/nextAt) טהור - AlarmsTest.
 */
final class Alarms {
    private Alarms() { }

    static final String ACTION_FIRE = "il.ozerishi.luach.REMIND";
    /** ההתראה נסגרה (החלקה) - מנקים את רשימת התזכורות שבה. */
    static final String ACTION_SEEN = "il.ozerishi.luach.REMIND_SEEN";
    /** extra בפתיחה מההתראה: מסך שנפתח ממנה מנקה את הרשימה (Base). */
    static final String EXTRA_SEEN = "remindSeen";
    /** כל התזכורות בהתראה אחת (סמל אחד בשורת ההתראות), עם רשימה כשיש כמה. */
    private static final int NOTIFY_ID = 1;
    private static final int MAX_LINES = 10;
    private static final String CHANNEL = "reminders";
    private static final long MISSED = 12 * 3600 * 1000L;

    /** תזכורת אחת: אירוע, המופע (RD), סוג (Event.R_*), והרגע. */
    static final class Due {
        final Event e;
        final long occ;
        final int which;
        final long at;

        Due(Event e, long occ, int which, long at) {
            this.e = e;
            this.occ = occ;
            this.which = which;
            this.at = at;
        }

        /** "מחר: יום זיכרון - אבא" */
        String text() {
            String when = which == Event.R_EVENING ? "מחר" : which == Event.R_WEEK ? "בעוד שבוע" : "היום";
            return when + ": " + Rules.label(e, occ);
        }
    }

    /** שעות התזכורת. eveningMin < 0 = כך וכך דקות לפני השקיעה בעיר. */
    static final class Times {
        final int morningMin, eveningMin;
        final Zmanim.City city;

        Times(int morningMin, int eveningMin, Zmanim.City city) {
            this.morningMin = morningMin;
            this.eveningMin = eveningMin;
            this.city = city;
        }
    }

    static long moment(long rd, int minutes) {
        Calendar c = HebDate.toCalendar(rd);
        c.set(Calendar.HOUR_OF_DAY, minutes / 60);
        c.set(Calendar.MINUTE, minutes % 60);
        return c.getTimeInMillis();
    }

    private static long rdOfMs(long ms) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ms);
        return HebDate.rdOf(c);
    }

    /** הרגע של תזכורת מסוג which למופע occ. */
    static long at(Event e, long occ, int which, Times t) {
        if (e.remindMin >= 0) {
            // שעת התראה שנבחרה לאירוע: באותו יום / יום לפני / שבוע לפני, בשעה הזו
            long day = which == Event.R_EVENING ? occ - 1 : which == Event.R_WEEK ? occ - 7 : occ;
            return moment(day, e.remindMin);
        }
        if (which == Event.R_EVENING) {
            long day = occ - 1;
            int m = t.eveningMin;
            if (m < 0) {
                int[] z = Zmanim.of(HebDate.toCalendar(day), t.city);
                m = z == null ? 18 * 60 : z[Zmanim.SHKIA] + m;
            }
            return moment(day, m);
        }
        long day = which == Event.R_WEEK ? occ - 7 : occ;
        int m = t.morningMin;
        // אירוע בשעה מוקדמת מהבוקר: שעה לפניו
        if (which == Event.R_MORNING && e.time >= 0 && e.time <= m) m = Math.max(0, e.time - 60);
        return moment(day, m);
    }

    /** כל התזכורות שהרגע שלהן בטווח (from, to], ממוינות. */
    static List<Due> due(List<Event> events, long from, long to, Rules.Settings s, Times t) {
        List<Due> out = new ArrayList<>();
        long rdFrom = rdOfMs(from) - 1, rdTo = rdOfMs(to) + 8;
        for (Event e : events) {
            if (e.remind == 0) continue;
            for (long occ : Rules.occurrences(e, rdFrom, rdTo, s)) {
                for (int which : new int[]{Event.R_MORNING, Event.R_EVENING, Event.R_WEEK}) {
                    if ((e.remind & which) == 0) continue;
                    long a = at(e, occ, which, t);
                    if (a > from && a <= to) out.add(new Due(e, occ, which, a));
                }
            }
        }
        Collections.sort(out, new Comparator<Due>() {
            @Override public int compare(Due a, Due b) { return a.at < b.at ? -1 : a.at > b.at ? 1 : 0; }
        });
        return out;
    }

    /** הרגע של התזכורת הקרובה אחרי after (עד 400 יום), או -1. */
    static long nextAt(List<Event> events, long after, Rules.Settings s, Times t) {
        long day = 24 * 3600 * 1000L;
        for (long span : new long[]{10 * day, 60 * day, 400 * day}) {
            List<Due> l = due(events, after, after + span, s, t);
            if (!l.isEmpty()) return l.get(0).at;
        }
        return -1;
    }

    static Times times(Context c) {
        return new Times(Prefs.morningMin(c), Prefs.eveningMin(c), Zmanim.city(Prefs.city(c)));
    }

    // ---------- AlarmManager ----------

    private static PendingIntent pending(Context c) {
        Intent i = new Intent(c, Receiver.class).setAction(ACTION_FIRE);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c, 1, i, flags);
    }

    static void setAlarm(Context c, long at, PendingIntent pi) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        } else if (Build.VERSION.SDK_INT >= 23) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        } else {
            am.setExact(AlarmManager.RTC_WAKEUP, at, pi);
        }
    }

    /** אחרי שינוי באירועים או בהגדרות: מתזמן את התזכורת הקרובה (בלי לשלוח תזכורות מהעבר). */
    static synchronized void schedule(Context c) {
        long now = System.currentTimeMillis();
        if (Prefs.lastFired(c) < now) Prefs.setLastFired(c, now);
        arm(c, Prefs.lastFired(c));
    }

    private static void arm(Context c, long after) {
        try {
            long at = nextAt(Store.get(c).all(), after, Prefs.rules(c), times(c));
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (at < 0) {
                if (am != null) am.cancel(pending(c));
                return;
            }
            setAlarm(c, at, pending(c));
        } catch (Throwable t) {
            Files.log("תזמון תזכורות: " + t);
        }
    }

    /** שולח את התזכורות שהגיע זמנן (כולל שהוחמצו עד 12 שעות) ומתזמן את הבאה. */
    static synchronized void fire(Context c) {
        long now = System.currentTimeMillis();
        long last = Prefs.lastFired(c);
        if (last > now + 60000) last = now; // השעון הוחזר אחורה
        long from = Math.max(last, now - MISSED), to = now + 60000;
        try {
            List<Due> l = due(Store.get(c).all(), from, to, Prefs.rules(c), times(c));
            if (!l.isEmpty()) notify(c, l);
        } catch (Throwable t) {
            Files.log("שליחת תזכורות: " + t);
        }
        Prefs.setLastFired(c, to);
        arm(c, to);
    }

    private static android.content.SharedPreferences shown(Context c) {
        return c.getSharedPreferences("luach_notify", Context.MODE_PRIVATE);
    }

    /** ההתראה נסגרה או נפתחה: הרשימה מתחילה מחדש בפעם הבאה. */
    static void seen(Context c) {
        shown(c).edit().remove("lines").apply();
    }

    /** התראה אחת לכל התזכורות: החדשות מצטרפות לאלה שעוד לא נקראו (עד 10). */
    private static void notify(Context c, List<Due> l) {
        List<String> lines = new ArrayList<>();
        String old = shown(c).getString("lines", "");
        for (String s : old.split("\n")) if (s.length() > 0) lines.add(s);
        for (Due d : l) lines.add(d.text() + " · " + HebDate.of(HebDate.toCalendar(d.occ)));
        while (lines.size() > MAX_LINES) lines.remove(0);
        StringBuilder sb = new StringBuilder();
        for (String s : lines) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(s);
        }
        shown(c).edit().putString("lines", sb.toString()).apply();
        if (lines.size() == 1) notify(c, l.get(0), null);
        else notify(c, l.get(l.size() - 1), lines);
    }

    private static void notify(Context c, Due d, List<String> lines) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(CHANNEL, "תזכורות לאירועים", NotificationManager.IMPORTANCE_HIGH));
            b = new Notification.Builder(c, CHANNEL);
        } else {
            b = new Notification.Builder(c);
            b.setDefaults(Notification.DEFAULT_ALL);
            b.setPriority(Notification.PRIORITY_HIGH);
        }
        // אחת - פותחת את היום של האירוע; כמה - את הלוח
        Intent open = (lines == null ? new Intent(c, DayActivity.class).putExtra(MainActivity.EXTRA_RD, d.occ)
                : new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP))
                .putExtra(EXTRA_SEEN, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        Intent gone = new Intent(c, Receiver.class).setAction(ACTION_SEEN);
        b.setSmallIcon(R.drawable.ic_notify)
                .setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(c, 2, open, flags))
                .setDeleteIntent(PendingIntent.getBroadcast(c, 3, gone, flags));
        if (lines == null) {
            String date = HebDate.of(HebDate.toCalendar(d.occ)) + " · " + DayInfo.greg(d.occ);
            b.setContentTitle(d.text())
                    .setContentText(date + (d.e.note.length() > 0 ? " · " + d.e.note : ""));
        } else {
            Notification.InboxStyle st = new Notification.InboxStyle();
            for (int i = lines.size() - 1; i >= 0; i--) st.addLine(lines.get(i));
            b.setContentTitle(lines.size() + " תזכורות לאירועים")
                    .setContentText(lines.get(lines.size() - 1))
                    .setNumber(lines.size())
                    .setStyle(st);
        }
        try {
            nm.notify(NOTIFY_ID, b.build());
        } catch (Throwable t) {
            Files.log("התראה: " + t);
        }
    }

    /** התראה מתוזמנת, הפעלת המכשיר, שינוי שעה/אזור זמן, עדכון האפליקציה. */
    public static final class Receiver extends BroadcastReceiver {
        @Override public void onReceive(Context c, Intent i) {
            Files.initLog(c);
            String a = i.getAction();
            if (ACTION_SEEN.equals(a)) {
                seen(c);
                return;
            }
            if (ACTION_FIRE.equals(a) || Intent.ACTION_BOOT_COMPLETED.equals(a) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)) {
                fire(c);
            } else {
                // שינוי שעה/אזור זמן: לא שולחים תזכורות מהעבר הרחוק, רק מתזמנים מחדש
                long now = System.currentTimeMillis();
                if (Prefs.lastFired(c) > now + 60000) Prefs.setLastFired(c, now);
                fire(c);
            }
            onSystemEvent(c, a);
        }
    }

    /** אחרי הפעלה/שינוי שעה: גם הווידג'ט (התאריך אולי השתנה). */
    static void onSystemEvent(Context c, String action) {
        if (!ACTION_FIRE.equals(action)) Widget.updateAll(c);
    }
}
