package il.ozerishi.luach;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * עריכת אירוע / אירוע חדש. extras: "id" לעריכה, או MainActivity.EXTRA_RD - אירוע חדש ביום הזה.
 * כל שדה הוא שורה שנפתחת לבחירה (נוח במקשים); השם וההערה - שדות כתיבה.
 */
public class EventActivity extends Base {
    static final String EXTRA_ID = "id";

    private Event e;
    private boolean isNew;
    private LinearLayout form;
    private EditText title, note;
    /** האירוע כפי שנפתח - כדי לשאול לפני יציאה בלי שמירה. */
    private Event orig;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        long id = getIntent().getLongExtra(EXTRA_ID, 0);
        Event old = id > 0 ? Store.get(this).byId(id) : null;
        if (old != null) {
            e = old;
        } else {
            isNew = true;
            e = new Event();
            e.setBase(getIntent().getLongExtra(MainActivity.EXTRA_RD, MainActivity.today()));
            e.remind = Event.R_MORNING;
        }
        topBar(isNew ? "אירוע חדש" : "עריכת אירוע", null);
        ScrollView sv = new ScrollView(this);
        form = ui.column();
        form.setPadding(0, 0, 0, ui.dp(16));
        sv.addView(form);
        root.addView(sv, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        title = field("שם האירוע", e.title, false, 23);
        note = field("הערה", e.note, true, 17);
        orig = e.copy();
        build();
        title.requestFocus();
        // אנדרואיד 13+ עם חזרה חזויה (ברירת המחדל ב-targetSdk 36 מאנדרואיד 16) - onBackPressed לא נקרא
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                    new android.window.OnBackInvokedCallback() {
                        @Override public void onBackInvoked() { leave(); }
                    });
        }
    }

    @Override public void onBackPressed() {
        leave();
    }

    /** יש שינוי שלא נשמר (בשדות הכתיבה או בבחירות). */
    private boolean dirty() {
        return !title.getText().toString().trim().equals(orig.title.trim())
                || !note.getText().toString().trim().equals(orig.note.trim())
                || e.type != orig.type || e.kind != orig.kind || e.baseRd != orig.baseRd
                || e.hm != orig.hm || e.hd != orig.hd || e.afterSunset != orig.afterSunset
                || e.time != orig.time || e.remind != orig.remind;
    }

    /** חזרה/ביטול: אם יש שינויים - שואלים לפני שהם הולכים לאיבוד. */
    private void leave() {
        if (!dirty()) {
            finish();
            return;
        }
        ui.confirm("יציאה בלי שמירה?", "השינויים באירוע לא יישמרו.", "יציאה בלי שמירה", "המשך עריכה",
                new Runnable() {
                    @Override public void run() { finish(); }
                }, null);
    }

    private EditText field(String hint, String value, boolean multi, float sp) {
        EditText t = new EditText(this);
        t.setHint(hint);
        t.setText(value);
        t.setTextColor(ui.onSurface);
        t.setHintTextColor(ui.onSurfaceVariant);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp * ui.scale);
        if (multi) {
            t.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            t.setMinLines(2);
        } else {
            t.setSingleLine(true);
        }
        return t;
    }

    private void addField(EditText t, float top) {
        if (t.getParent() != null) ((ViewGroup) t.getParent()).removeView(t);
        LinearLayout.LayoutParams p = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ui.margins(p, 16, top, 16, 4);
        form.addView(t, p);
    }

    /** בונה את הטופס מחדש (אחרי כל בחירה); שדות הכתיבה נשמרים. */
    private void build() {
        form.removeAllViews();
        // שם האירוע - גדול ולא צמוד לפס העליון; ההערה מיד מתחתיו
        addField(title, 18);
        addField(note, 2);
        String more = Event.KIND_NAMES[e.kind] + " · " + Event.TYPE_NAMES[e.type] + " · " + (e.time < 0 ? "כל היום" : Event.timeText(e.time));
        item(form, "סוג, חזרה ושעה", more, new View.OnClickListener() {
            @Override public void onClick(View v) { options(); }
        });
        String date = e.dateText();
        if (e.type != Event.ONCE) date += "\nמתחיל מ: " + DayInfo.greg(e.baseRd) + " - " + HebDate.of(HebDate.toCalendar(e.baseRd));
        if (e.afterSunset) date += "\n(אחרי השקיעה - התאריך העברי הוא של היום שאחרי)";
        item(form, "תאריך", date, new View.OnClickListener() {
            @Override public void onClick(View v) { chooseDate(); }
        });
        form.addView(ui.section("התראות"));
        for (int i = 0; i < Event.REMIND_NAMES.length; i++) {
            final int bit = 1 << i;
            boolean on = (e.remind & bit) != 0;
            item(form, (on ? "☑  " : "☐  ") + Event.REMIND_NAMES[i], null, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    e.remind ^= bit;
                    rebuild();
                }
            });
        }
        long next = Rules.next(e, MainActivity.today(), Prefs.rules(this));
        TextView nx = ui.text(next < 0 ? "אין מופע בשלוש השנים הקרובות" : "המופע הקרוב: " + DayInfo.of(next).title() + " · " + DayInfo.greg(next),
                14, ui.onSurfaceVariant, false);
        nx.setPadding(ui.dp(20), ui.dp(8), ui.dp(20), ui.dp(8));
        form.addView(nx);

        // שמירה משמאל, ביטול מימין, ובאירוע קיים - מחיקה באמצע; שווה בשווה על כל הרוחב
        TextView save = ui.filled("שמירה");
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { save(); }
        });
        TextView cancel = ui.tonal("ביטול");
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { leave(); }
        });
        if (isNew) {
            form.addView(ui.pair(save, cancel));
        } else {
            TextView del = ui.tonal("מחיקה");
            del.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { delete(); }
            });
            form.addView(ui.trio(save, del, cancel));
        }
    }

    private void rebuild() {
        View f = getCurrentFocus();
        int idx = f != null ? form.indexOfChild(f) : -1;
        build();
        if (idx >= 0 && idx < form.getChildCount()) form.getChildAt(idx).requestFocus();
    }

    // ---------- תפריט קטן: סוג, חזרה, שעה ----------

    /** אחרי בחירה/ביטול בתפריט המשנה - חוזרים לתפריט הקטן. */
    private void backToOptions() {
        rebuild();
        options();
    }

    private void options() {
        final android.app.Dialog[] dlg = new android.app.Dialog[1];
        LinearLayout inner = ui.column();
        item(inner, "סוג", Event.KIND_NAMES[e.kind], new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg[0].dismiss();
                android.app.Dialog c = ui.choose("סוג", Event.KIND_NAMES, e.kind, new Ui.OnChoose() {
                    @Override public void onChoose(int i) {
                        e.kind = i;
                        // יום זיכרון/הולדת - כמעט תמיד שנתי עברי
                        if (i != Event.GENERAL && e.type == Event.ONCE) e.type = Event.HEB_YEARLY;
                        backToOptions();
                    }
                });
                c.setOnCancelListener(reopen);
            }
        });
        item(inner, "חזרה", Event.TYPE_NAMES[e.type], new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg[0].dismiss();
                android.app.Dialog c = ui.choose("חזרה", Event.TYPE_NAMES, e.type, new Ui.OnChoose() {
                    @Override public void onChoose(int i) {
                        e.type = i;
                        backToOptions();
                    }
                });
                c.setOnCancelListener(reopen);
            }
        });
        item(inner, "שעה", e.time < 0 ? "כל היום" : Event.timeText(e.time), new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg[0].dismiss();
                android.app.Dialog c = ui.timePicker("שעה", e.time, "כל היום", new Ui.OnTime() {
                    @Override public void on(int minutes) {
                        e.time = minutes;
                        backToOptions();
                    }
                }, new Runnable() {
                    @Override public void run() {
                        e.time = -1;
                        backToOptions();
                    }
                });
                c.setOnCancelListener(reopen);
            }
        });
        dlg[0] = ui.sheet("סוג, חזרה ושעה", inner);
    }

    private final android.content.DialogInterface.OnCancelListener reopen = new android.content.DialogInterface.OnCancelListener() {
        @Override public void onCancel(android.content.DialogInterface d) { backToOptions(); }
    };

    // ---------- תאריך ----------

    /** גלגל תאריך: יום, חודש ושנה, עברי או לועזי (מתחילים בעברי באירוע עברי, אחרת בלועזי). */
    private void chooseDate() {
        boolean greg = !(e.hebrew() || e.kind != Event.GENERAL);
        ui.datePicker("תאריך", e.baseRd, greg, new Ui.OnDate() {
            @Override public void on(final long rd, boolean gregPicked) {
                if (!gregPicked) {
                    HebDate h = HebDate.of(HebDate.toCalendar(rd));
                    e.baseRd = rd;
                    e.hm = Event.eventMonth(h.year, h.month);
                    e.hd = h.day;
                    e.afterSunset = false;
                    // שנתי/חודשי לועזי שנבחר לפי תאריך עברי - נשאר לועזי לפי היום הזה
                    if (!e.hebrew() && e.type != Event.ONCE) e.setBase(rd);
                    rebuild();
                    return;
                }
                e.setBase(rd);
                e.afterSunset = false;
                if (e.hebrew() || e.kind != Event.GENERAL) {
                    ui.confirm("אחרי השקיעה?",
                            "היום העברי מתחיל בשקיעה. אם האירוע (לידה, פטירה וכו') היה אחרי השקיעה, התאריך העברי הוא של היום שאחרי: "
                                    + HebDate.of(HebDate.toCalendar(rd + 1)) + " במקום " + HebDate.of(HebDate.toCalendar(rd))
                                    + ".\nההכרעה איך לנהוג - שלך.",
                            "אחרי השקיעה", "לפני השקיעה / לא ידוע", new Runnable() {
                                @Override public void run() {
                                    e.setBase(rd + 1);
                                    e.afterSunset = true;
                                    rebuild();
                                }
                            }, new Runnable() {
                                @Override public void run() { rebuild(); }
                            });
                } else {
                    rebuild();
                }
            }
        });
    }

    // ---------- שמירה ----------

    private void save() {
        String t = title.getText().toString().trim();
        if (t.length() == 0) {
            ui.message("אירוע", "צריך לכתוב שם לאירוע.");
            title.requestFocus();
            return;
        }
        e.title = t;
        e.note = note.getText().toString().trim();
        Store.put(this, e);
        if (e.remind != 0 && Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
            return; // נסגור אחרי התשובה
        }
        done();
    }

    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        done();
    }

    private void done() {
        toast("האירוע נשמר");
        setResult(RESULT_OK);
        finish();
    }

    private void delete() {
        ui.confirm("מחיקה", "למחוק את \"" + e.title + "\"?", "מחיקה", "ביטול", new Runnable() {
            @Override public void run() {
                Store.delete(EventActivity.this, e.id);
                toast("נמחק");
                setResult(RESULT_OK);
                finish();
            }
        }, null);
    }

    static void open(android.app.Activity a, long id) {
        a.startActivity(new Intent(a, EventActivity.class).putExtra(EXTRA_ID, id));
    }

    static void create(android.app.Activity a, long rd) {
        a.startActivity(new Intent(a, EventActivity.class).putExtra(MainActivity.EXTRA_RD, rd));
    }
}
