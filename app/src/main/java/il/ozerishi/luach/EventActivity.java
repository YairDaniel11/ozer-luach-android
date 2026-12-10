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

        title = field("שם האירוע (למשל: אבא ז\"ל, יוסי, חתונה)", e.title, false);
        note = field("הערה (לא חובה)", e.note, true);
        build();
        title.requestFocus();
    }

    private EditText field(String hint, String value, boolean multi) {
        EditText t = new EditText(this);
        t.setHint(hint);
        t.setText(value);
        t.setTextColor(ui.onSurface);
        t.setHintTextColor(ui.onSurfaceVariant);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17 * ui.scale);
        if (multi) {
            t.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            t.setMinLines(2);
        } else {
            t.setSingleLine(true);
        }
        return t;
    }

    private void addField(EditText t) {
        if (t.getParent() != null) ((ViewGroup) t.getParent()).removeView(t);
        LinearLayout.LayoutParams p = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ui.margins(p, 16, 4, 16, 4);
        form.addView(t, p);
    }

    /** בונה את הטופס מחדש (אחרי כל בחירה); שדות הכתיבה נשמרים. */
    private void build() {
        form.removeAllViews();
        addField(title);
        item(form, "סוג", Event.KIND_NAMES[e.kind], new View.OnClickListener() {
            @Override public void onClick(View v) {
                ui.choose("סוג", Event.KIND_NAMES, e.kind, new Ui.OnChoose() {
                    @Override public void onChoose(int i) {
                        e.kind = i;
                        // יום זיכרון/הולדת - כמעט תמיד שנתי עברי
                        if (i != Event.GENERAL && e.type == Event.ONCE) e.type = Event.HEB_YEARLY;
                        rebuild();
                    }
                });
            }
        });
        item(form, "חזרה", Event.TYPE_NAMES[e.type], new View.OnClickListener() {
            @Override public void onClick(View v) {
                ui.choose("חזרה", Event.TYPE_NAMES, e.type, new Ui.OnChoose() {
                    @Override public void onChoose(int i) {
                        e.type = i;
                        rebuild();
                    }
                });
            }
        });
        String date = e.dateText();
        if (e.type != Event.ONCE) date += "\nמתחיל מ: " + DayInfo.greg(e.baseRd) + " - " + HebDate.of(HebDate.toCalendar(e.baseRd));
        if (e.afterSunset) date += "\n(אחרי השקיעה - התאריך העברי הוא של היום שאחרי)";
        item(form, "תאריך", date, new View.OnClickListener() {
            @Override public void onClick(View v) { chooseDate(); }
        });
        item(form, "שעה", e.time < 0 ? "כל היום" : Event.timeText(e.time), new View.OnClickListener() {
            @Override public void onClick(View v) {
                ui.input("שעה (למשל 18:30; ריק = כל היום)", e.time < 0 ? "" : Event.timeText(e.time), new Ui.OnText() {
                    @Override public void onText(String s) {
                        int t = Event.parseTime(s);
                        if (t == -2) ui.message("שעה", "לא הבנתי את השעה \"" + s + "\". כותבים למשל 7:30 או 18:00.");
                        else {
                            e.time = t;
                            rebuild();
                        }
                    }
                });
            }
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
        addField(note);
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
            @Override public void onClick(View v) { finish(); }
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

    // ---------- תאריך ----------

    private void chooseDate() {
        ui.choose("תאריך", new String[]{"לפי תאריך עברי", "לפי תאריך לועזי"}, e.hebrew() || e.kind != Event.GENERAL ? 0 : 1,
                new Ui.OnChoose() {
                    @Override public void onChoose(int i) {
                        if (i == 0) hebMonth();
                        else gregDate();
                    }
                });
    }

    private void hebMonth() {
        final String[] names = new String[14];
        for (int m = 1; m <= 14; m++) {
            names[m - 1] = Event.HEB_MONTH_NAMES[m] + (m == 6 ? " (בשנה מעוברת - לפי ההגדרות)" : "");
        }
        ui.choose("חודש עברי", names, e.hm - 1, new Ui.OnChoose() {
            @Override public void onChoose(int i) { hebDay(i + 1); }
        });
    }

    private void hebDay(final int hm) {
        String[] days = new String[30];
        for (int d = 1; d <= 30; d++) days[d - 1] = HebDate.gematria(d);
        ui.choose("יום ב" + Event.HEB_MONTH_NAMES[hm], days, Math.min(e.hd, 30) - 1, new Ui.OnChoose() {
            @Override public void onChoose(int i) { hebYear(hm, i + 1); }
        });
    }

    private void hebYear(final int hm, final int hd) {
        int cur = HebDate.yearOf(MainActivity.today());
        boolean recurring = e.type != Event.ONCE;
        String t = recurring ? "שנה (לא חובה; למשל תשמ\"ה - לחישוב גיל/שנים)" : "שנה (למשל " + HebDate.gematria(cur % 1000) + ")";
        ui.input(t, recurring ? "" : HebDate.gematria(cur % 1000), new Ui.OnText() {
            @Override public void onText(String s) {
                int y = s.trim().length() == 0 ? 0 : Jump.hebYear(s);
                if (s.trim().length() > 0 && y == 0) {
                    ui.message("שנה", "לא הבנתי את השנה \"" + s + "\". כותבים למשל תשפ\"ז או 5787.");
                    return;
                }
                long today = MainActivity.today();
                if (y == 0) {
                    // בלי שנה: המופע בשנה הנוכחית (גם אם עבר - אז הבא יהיה בשנה הבאה)
                    y = HebDate.yearOf(today);
                }
                int[] ms = Rules.months(hm, y, Prefs.ADAR_I);
                int m = ms[0];
                int len = HebDate.daysInMonth(y, m);
                long rd = HebDate.rdOf(y, m, Math.min(hd, len));
                e.baseRd = rd;
                e.hm = hm;
                e.hd = hd;
                e.afterSunset = false;
                if (!e.hebrew() && e.type != Event.ONCE) {
                    // שנתי/חודשי לועזי שנבחר לפי תאריך עברי - נשאר לועזי לפי היום הזה
                    e.setBase(rd);
                }
                rebuild();
            }
        });
    }

    private void gregDate() {
        ui.input("תאריך לועזי (למשל 12.3.1985)", DayInfo.greg(e.baseRd), new Ui.OnText() {
            @Override public void onText(String s) {
                int[] g = DateTalk.gregorian(s);
                long today = MainActivity.today();
                long rd = g == null ? -1 : DateTalk.gregRd(g, today, HebDate.toCalendar(today).get(java.util.Calendar.YEAR));
                if (rd < 0) {
                    ui.message("תאריך", "לא הבנתי את התאריך \"" + s + "\". כותבים למשל 12.3.1985.");
                    return;
                }
                final long day = rd;
                e.setBase(day);
                e.afterSunset = false;
                if (e.hebrew() || e.kind != Event.GENERAL) {
                    ui.confirm("אחרי השקיעה?",
                            "היום העברי מתחיל בשקיעה. אם האירוע (לידה, פטירה וכו') היה אחרי השקיעה, התאריך העברי הוא של היום שאחרי: "
                                    + HebDate.of(HebDate.toCalendar(day + 1)) + " במקום " + HebDate.of(HebDate.toCalendar(day))
                                    + ".\nההכרעה איך לנהוג - שלך.",
                            "אחרי השקיעה", "לפני השקיעה / לא ידוע", new Runnable() {
                                @Override public void run() {
                                    e.setBase(day + 1);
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
