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
    /** היום שממנו נפתח העורך (לשחזור המסך אחרי יציאה מהאפליקציה), או -1. */
    static final String EXTRA_PARENT_RD = "parent_rd";

    private Event e;
    private boolean isNew;
    private LinearLayout form;
    private EditText title, note;
    private TextView saveBtn;
    /** חלונית שעת ההתראה כבר קפצה באירוע החדש הזה. */
    private boolean askedRemind;
    private static final String STATE_ASKED = "asked_remind";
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
            // שעת ההתראה שהמשתמש בחר בהגדרות (או -1 = בבוקר / בערב שלפני, כמו פעם)
            e.remindMin = Prefs.newRemindMin(this);
        }
        topBar(isNew ? "אירוע חדש" : "עריכת אירוע", null);
        ScrollView sv = new ScrollView(this);
        form = ui.column();
        form.setPadding(0, 0, 0, ui.dp(16));
        sv.addView(form);
        root.addView(sv, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        title = field("שם האירוע", e.title, false, 23);
        note = field("הערה", e.note, true, 17);
        askedRemind = b != null && b.getBoolean(STATE_ASKED, false);
        // אירוע חדש: כשיורדים מההערה לשורות שמתחתיה - חלונית בחירת שעת ההתראה, פעם אחת (לפי ההגדרות).
        // בעריכת אירוע קיים - לא קופצת
        if (isNew && Prefs.askRemind(this)) {
            note.getViewTreeObserver().addOnGlobalFocusChangeListener(new android.view.ViewTreeObserver.OnGlobalFocusChangeListener() {
                @Override public void onGlobalFocusChanged(View oldFocus, View newFocus) {
                    if (askedRemind || oldFocus != note || newFocus == null || newFocus == title) return;
                    askedRemind = true;
                    note.post(new Runnable() {
                        @Override public void run() {
                            if (!isFinishing()) chooseRemindTime();
                        }
                    });
                }
            });
        }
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

    /** חץ שמאלה או ימינה בשורות הטופס - ישר לכפתור השמירה למטה, בלי לגלול את כל ההגדרות. בשדה כתיבה - אחרי שהסמן הגיע לקצה. */
    @Override public boolean onKeyDown(int keyCode, android.view.KeyEvent event) {
        if ((keyCode == android.view.KeyEvent.KEYCODE_DPAD_LEFT || keyCode == android.view.KeyEvent.KEYCODE_DPAD_RIGHT)
                && saveBtn != null) {
            View f = getCurrentFocus();
            // מגיע לכאן רק מה שהשדה לא השתמש בו: בשדה כתיבה - כשהסמן כבר בקצה
            if (f != null && f != saveBtn && f.getParent() == form) {
                saveBtn.requestFocus();
                return true;
            }
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putBoolean(STATE_ASKED, askedRemind);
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
                || e.time != orig.time || e.remind != orig.remind || e.remindMin != orig.remindMin
                || !e.kindName.equals(orig.kindName);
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
        String more = e.kindLabel() + " · " + Event.TYPE_NAMES[e.type] + " · " + (e.time < 0 ? "כל היום" : Event.timeText(e.time));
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
        item(form, "שעת התראה", e.remindMin < 0 ? "לפי ההגדרות (בבוקר / בערב שלפני)" : Event.timeText(e.remindMin),
                new View.OnClickListener() {
                    @Override public void onClick(View v) { chooseRemindTime(); }
                });
        View last = item(form, "מתי", whenText(e.remind), new View.OnClickListener() {
            @Override public void onClick(View v) { chooseWhen(); }
        });
        long next = Rules.next(e, MainActivity.today(), Prefs.rules(this));
        TextView nx = ui.text(next < 0 ? "אין מופע בשלוש השנים הקרובות" : "המופע הקרוב: " + DayInfo.of(next).title() + " · " + DayInfo.greg(next),
                14, ui.onSurfaceVariant, false);
        nx.setPadding(ui.dp(20), ui.dp(8), ui.dp(20), ui.dp(8));
        form.addView(nx);

        // שמירה משמאל, ביטול מימין, ובאירוע קיים - מחיקה באמצע; שווה בשווה על כל הרוחב
        TextView save = ui.filled("שמירה");
        save.setId(View.generateViewId());
        saveBtn = save;
        // מהשורה האחרונה למטה - ישר לשמירה (ולא לביטול שבצד)
        last.setNextFocusDownId(save.getId());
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

    // ---------- התראות ----------

    private static final int[] WHEN_MASKS = {0, Event.R_MORNING, Event.R_EVENING, Event.R_WEEK,
            Event.R_MORNING | Event.R_EVENING, Event.R_MORNING | Event.R_WEEK, Event.R_EVENING | Event.R_WEEK,
            Event.R_MORNING | Event.R_EVENING | Event.R_WEEK};

    /** שמות הימים: עם שעת התראה - "ביום האירוע / יום לפני"; בלעדיה - לפי ההגדרות "בבוקר היום / בערב שלפני". */
    private String[] whenNames() {
        return e.remindMin < 0 ? Event.REMIND_NAMES : new String[]{"ביום האירוע", "יום לפני", "שבוע לפני"};
    }

    private String whenText(int mask) {
        if (mask == 0) return "בלי התראה";
        String[] n = whenNames();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n.length; i++) {
            if ((mask & (1 << i)) == 0) continue;
            if (sb.length() > 0) sb.append(" + ");
            sb.append(n[i]);
        }
        return sb.toString();
    }

    private void chooseRemindTime() {
        int start = e.remindMin >= 0 ? e.remindMin : e.time >= 0 ? Math.max(0, e.time - 60) : Prefs.morningMin(this);
        ui.timePicker("באיזו שעה להתריע?", start, "בבוקר / בערב שלפני (לפי ההגדרות)", new Ui.OnTime() {
            @Override public void on(int minutes) {
                e.remindMin = minutes;
                if (e.remind == 0) e.remind = Event.R_MORNING;
                rebuild();
            }
        }, new Runnable() {
            @Override public void run() {
                e.remindMin = -1;
                rebuild();
            }
        }, true);
    }

    private void chooseWhen() {
        String[] names = new String[WHEN_MASKS.length];
        int sel = 0;
        for (int i = 0; i < WHEN_MASKS.length; i++) {
            names[i] = whenText(WHEN_MASKS[i]);
            if (WHEN_MASKS[i] == e.remind) sel = i;
        }
        ui.choose("מתי להתריע", names, sel, new Ui.OnChoose() {
            @Override public void onChoose(int i) {
                e.remind = WHEN_MASKS[i];
                rebuild();
            }
        });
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
        item(inner, "סוג", e.kindLabel(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg[0].dismiss();
                // הראשון ברשימה - שם סוג חופשי; אחריו הסוגים הקבועים ("סוג אחר" עצמו לא ברשימה)
                String[] names = new String[Event.OTHER + 1];
                names[0] = e.kind == Event.OTHER && e.kindName.trim().length() > 0
                        ? "✎ " + e.kindName.trim() + " (עריכת השם)" : "✎ סוג אחר - כתיבת שם";
                System.arraycopy(Event.KIND_NAMES, 0, names, 1, Event.OTHER);
                int sel = e.kind == Event.OTHER ? 0 : e.kind + 1;
                android.app.Dialog c = ui.choose("סוג", names, sel, new Ui.OnChoose() {
                    @Override public void onChoose(int i) {
                        if (i == 0) {
                            android.app.Dialog in = ui.input("שם הסוג", e.kindName, new Ui.OnText() {
                                @Override public void onText(String t) {
                                    if (t.trim().length() == 0) {
                                        backToOptions();
                                        return;
                                    }
                                    e.kind = Event.OTHER;
                                    e.kindName = t.trim();
                                    backToOptions();
                                }
                            });
                            in.setOnCancelListener(reopen);
                            return;
                        }
                        e.kind = i - 1;
                        // יום זיכרון/הולדת/נישואין - כמעט תמיד שנתי עברי
                        if (e.annual() && e.type == Event.ONCE) e.type = Event.HEB_YEARLY;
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
                // אחרי בחירת השעה - חוזרים לעריכת האירוע (לשמירה), לא לתפריט הקטן
                android.app.Dialog c = ui.timePicker("שעה", e.time, "כל היום", new Ui.OnTime() {
                    @Override public void on(int minutes) {
                        e.time = minutes;
                        rebuild();
                    }
                }, new Runnable() {
                    @Override public void run() {
                        e.time = -1;
                        rebuild();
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

    /**
     * גלגל תאריך: יום, חודש ושנה, עברי או לועזי (# מחליף). מתחילים בעברי, חוץ מחזרה לועזית (חודשי/שנתי),
     * או אירוע חד-פעמי כשהלוח מוצג בלועזי.
     */
    private void chooseDate() {
        boolean greg = e.type == Event.GREG_MONTHLY || e.type == Event.GREG_YEARLY
                || (e.type == Event.ONCE && !e.annual() && Prefs.gregMode(this));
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
                if (e.hebrew() || e.annual()) {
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
        open(a, id, -1);
    }

    static void open(android.app.Activity a, long id, long parentRd) {
        a.startActivity(new Intent(a, EventActivity.class).putExtra(EXTRA_ID, id).putExtra(EXTRA_PARENT_RD, parentRd));
    }

    @Override String screenKey() {
        if (isNew) return "newevent:" + getIntent().getLongExtra(MainActivity.EXTRA_RD, MainActivity.today());
        return "event:" + e.id + ":" + getIntent().getLongExtra(EXTRA_PARENT_RD, -1);
    }

    static void create(android.app.Activity a, long rd) {
        a.startActivity(new Intent(a, EventActivity.class).putExtra(MainActivity.EXTRA_RD, rd));
    }
}
