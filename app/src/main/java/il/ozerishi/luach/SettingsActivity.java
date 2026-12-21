package il.ozerishi.luach;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;

/** הגדרות. כל שורה פותחת בחירה; המסך נבנה מחדש אחרי כל שינוי. */
public class SettingsActivity extends Base {
    /** extra: true = מסך הגדרות האירועים החוזרים בלבד (נפתח מכפתור בהגדרות). */
    static final String EXTRA_RECURRING = "recurring";
    /** בחירת קובץ גיבוי בבוחר הקבצים של המערכת. */
    private static final int REQ_RESTORE_FILE = 10;
    LinearLayout list;
    private ScrollView sv;
    private boolean recurringPage;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        recurringPage = getIntent().getBooleanExtra(EXTRA_RECURRING, false);
        topBar(recurringPage ? "אירועים חוזרים" : "הגדרות", null);
        sv = new ScrollView(this);
        list = ui.column();
        list.setPadding(0, 0, 0, ui.dp(16));
        sv.addView(list);
        root.addView(sv, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        build();
        // אחרי שינוי מראה (המסך נוצר מחדש) - המיקוד חוזר לשורה שנבחרה, ולא לראש ההגדרות
        int idx = b != null ? b.getInt(STATE_FOCUS, -1) : -1;
        if (idx >= 0 && idx < list.getChildCount() && list.getChildAt(idx).isFocusable()) list.getChildAt(idx).requestFocus();
    }

    private static final String STATE_FOCUS = "focus";

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        View f = getCurrentFocus();
        out.putInt(STATE_FOCUS, f != null ? list.indexOfChild(f) : -1);
    }

    /** חזרה מרשימת האירועים או מהגדרות האירועים החוזרים - מספר האירועים וההגדרות מתעדכנים. */
    @Override protected void onRestart() {
        super.onRestart();
        rebuild();
    }

    @Override String screenKey() {
        return recurringPage ? "settings:recurring" : "settings";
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
        if (recurringPage) {
            buildRecurring();
            return;
        }

        // רשימת האירועים - בראש ההגדרות
        item(list, "רשימת האירועים", Store.get(a).count() + " אירועים", new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new android.content.Intent(a, ListActivity.class)); }
        });
        item(list, "הגדרות אירועים חוזרים", "אדר, יום ל' בחודש וכו' - בהכרעה שלך", new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new android.content.Intent(a, SettingsActivity.class).putExtra(EXTRA_RECURRING, true));
            }
        });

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

        list.addView(ui.section("תזכורות"));
        item(list, "תזכורת בבוקר / שבוע לפני - בשעה", Zmanim.hm(Prefs.morningMin(a)), new View.OnClickListener() {
            @Override public void onClick(View v) {
                ui.timePicker("תזכורת בבוקר / שבוע לפני - בשעה", Prefs.morningMin(a), null, new Ui.OnTime() {
                    @Override public void on(int minutes) {
                        Prefs.setMorningMin(a, minutes);
                        Alarms.schedule(a);
                        rebuild();
                    }
                }, null);
            }
        });
        int ev = Prefs.eveningMin(a);
        item(list, "תזכורת בערב שלפני", ev < 0 ? "שעה לפני השקיעה" : Zmanim.hm(ev), new View.OnClickListener() {
            @Override public void onClick(View v) {
                final int cur = Prefs.eveningMin(a);
                ui.choose("תזכורת בערב שלפני", new String[]{"שעה לפני השקיעה", "שעה קבועה"}, cur < 0 ? 0 : 1, new Ui.OnChoose() {
                    @Override public void onChoose(int i) {
                        if (i == 0) {
                            Prefs.setEveningMin(a, Prefs.EVENING_BEFORE_SUNSET);
                            Alarms.schedule(a);
                            rebuild();
                            return;
                        }
                        ui.timePicker("תזכורת בערב שלפני - בשעה", cur < 0 ? 1080 : cur, null, new Ui.OnTime() {
                            @Override public void on(int minutes) {
                                Prefs.setEveningMin(a, minutes);
                                Alarms.schedule(a);
                                rebuild();
                            }
                        }, null);
                    }
                });
            }
        });

        // אירוע חדש: באיזו שעה ההתראה (בחירת המשתמש), והאם החלונית קופצת אחרי ההערה
        int nr = Prefs.newRemindMin(a);
        item(list, "שעת התראה באירוע חדש", nr < 0 ? "בבוקר / בערב שלפני (לפי השעות למעלה)" : Zmanim.hm(nr) + " ביום האירוע",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        final int cur = Prefs.newRemindMin(a);
                        ui.choose("שעת התראה באירוע חדש", new String[]{"שעה שאבחר", "בבוקר / בערב שלפני (לפי השעות למעלה)"},
                                cur < 0 ? 1 : 0, new Ui.OnChoose() {
                                    @Override public void onChoose(int i) {
                                        if (i == 1) {
                                            Prefs.setNewRemindMin(a, -1);
                                            rebuild();
                                            return;
                                        }
                                        ui.timePicker("שעת התראה באירוע חדש", cur < 0 ? Prefs.morningMin(a) : cur, null, new Ui.OnTime() {
                                            @Override public void on(int minutes) {
                                                Prefs.setNewRemindMin(a, minutes);
                                                rebuild();
                                            }
                                        }, null);
                                    }
                                });
                    }
                });
        choice("בחירת שעת ההתראה באירוע חדש", new String[]{"חלונית קופצת כשיורדים מההערה", "רק בלחיצה על \"שעת התראה\""},
                Prefs.askRemind(a) ? 0 : 1, new Setter() {
                    @Override public void set(int v) { Prefs.setAskRemind(a, v == 0); }
                });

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
        // בערכה המקורית המצב תמיד כהה, כמו בלוח הישן
        if (Prefs.palette(a) != Ui.ORIGINAL) {
            choice("מצב תצוגה", Prefs.MODE_NAMES, Prefs.mode(a), new Setter() {
                @Override public void set(int v) {
                    Prefs.setMode(a, v);
                    themeChanged();
                }
            });
        }
        choice("גודל טקסט", Prefs.SIZE_NAMES, Prefs.textSize(a), new Setter() {
            @Override public void set(int v) {
                Prefs.setTextSize(a, v);
                themeChanged();
            }
        });
        choice("סוג המכשיר", Prefs.DEVICE_NAMES, Prefs.device(a), new Setter() {
            @Override public void set(int v) { Prefs.setDevice(a, v); }
        });

        list.addView(ui.section("וידג'ט"));
        choice("רקע הווידג'ט", Prefs.WIDGET_BG_NAMES, Prefs.widgetBg(a), new Setter() {
            @Override public void set(int v) {
                Prefs.setWidgetBg(a, v);
                Widget.updateAll(a);
            }
        });
        choice("גודל הכתב בווידג'ט", Prefs.WIDGET_SIZE_NAMES, Prefs.widgetSize(a), new Setter() {
            @Override public void set(int v) {
                Prefs.setWidgetSize(a, v);
                Widget.updateAll(a);
            }
        });
        choice("האירוע הקרוב בווידג'ט", new String[]{"מוצג", "מוסתר"}, Prefs.widgetNext(a) ? 0 : 1, new Setter() {
            @Override public void set(int v) {
                Prefs.setWidgetNext(a, v == 0);
                Widget.updateAll(a);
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

    /** מסך הגדרות האירועים החוזרים. ההכרעות ההלכתיות - של המשתמש; ברירת המחדל ניטרלית (שני המועדים). */
    void buildRecurring() {
        final Activity a = this;
        list.addView(ui.section("אירועים חוזרים לפי הלוח העברי"));
        item(list, "על ההגדרות האלה", "ההכרעה ההלכתית שלך - ברירת המחדל מזכירה בשני המועדים", new View.OnClickListener() {
            @Override public void onClick(View v) {
                ui.message("אדר ויום ל'", "יש שאלות שבהן המנהגים שונים, והלוח לא מכריע בהן:\n\n"
                        + "• אירוע שנקבע ב\"אדר\" של שנה פשוטה, כשהשנה מעוברת - באדר א', באדר ב', או בשניהם. "
                        + "אפשר לקבוע בנפרד לימי זיכרון ולשאר האירועים. אירוע שנקבע מראש באדר א' או באדר ב' נשאר בחודש שלו (ובשנה פשוטה - באדר).\n\n"
                        + "• אירוע ביום ל' בחודש שיש בו בשנה מסוימת רק 29 ימים (חשוון, כסלו, אדר א') - בכ\"ט, בא' של החודש הבא, או בשניהם.\n\n"
                        + "• לידה או פטירה אחרי השקיעה - נשאלים על כך בכל אירוע כשמזינים תאריך לועזי.\n\n"
                        + "ברירת המחדל היא \"בשניהם\", כדי שלא תפספס. מומלץ לשאול רב.", true);
            }
        });
        choice("ימי זיכרון שנקבעו באדר", Prefs.ADAR_NAMES, Prefs.adarYahrzeit(a), new Setter() {
            @Override public void set(int v) { Prefs.setAdarYahrzeit(a, v); Alarms.schedule(a); }
        });
        choice("ימי הולדת ושאר אירועים שנקבעו באדר", Prefs.ADAR_NAMES, Prefs.adarOther(a), new Setter() {
            @Override public void set(int v) { Prefs.setAdarOther(a, v); Alarms.schedule(a); }
        });
        choice("יום ל' בחודש של 29 ימים", Prefs.DAY30_NAMES, Prefs.day30(a), new Setter() {
            @Override public void set(int v) { Prefs.setDay30(a, v); Alarms.schedule(a); }
        });
    }

    /** גיבוי ושחזור, ייבוא וייצוא. */
    void buildData() {
        final Activity a = this;
        list.addView(ui.section("גיבוי"));
        choice("גיבוי אוטומטי אחרי כל שינוי", new String[]{"פעיל", "כבוי"}, Prefs.autoBackup(a) ? 0 : 1, new Setter() {
            @Override public void set(int v) { Prefs.setAutoBackup(a, v == 0); }
        });
        item(list, "גיבוי עכשיו", "שומר עותק של האירועים וההגדרות בקובץ, כדי לשחזר אחרי התקנה מחדש או החלפת מכשיר.\n" + Backup.file(a).getAbsolutePath(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (needStorage()) return;
                ui.message("גיבוי", Backup.save(a, true));
            }
        });
        item(list, "שחזור מגיבוי", "מחזיר אירועים והגדרות מהקובץ שנשמר. אירועים שכבר קיימים לא נמחקים ולא מוכפלים.", new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (needStorage()) return;
                final java.io.File f = Backup.file(a);
                final java.io.File prev = Backup.prevFile(a);
                int n = Backup.countIn(f), p = Backup.countIn(prev);
                if (n < 0 && p < 0) {
                    ui.message("שחזור", "לא נמצא גיבוי ב:\n" + f.getAbsolutePath()
                            + "\n\nאפשר לבחור קובץ ב\"שחזור מקובץ אחר\".");
                    return;
                }
                String[] items = {"הגיבוי האחרון (" + Math.max(n, 0) + " אירועים)", "הגיבוי הקודם (" + Math.max(p, 0) + " אירועים)"};
                ui.choose("שחזור", items, 0, new Ui.OnChoose() {
                    @Override public void onChoose(int i) {
                        ui.message("שחזור", Backup.restore(a, i == 0 ? f : prev, false));
                        rebuild();
                    }
                });
            }
        });
        item(list, "שחזור מקובץ אחר", "בחירת קובץ גיבוי, למשל מ-Documents/Ozer אחרי התקנה מחדש.", new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (!SharedBackup.pick(a, REQ_RESTORE_FILE)) ui.message("שחזור", "אין במכשיר אפליקציה לבחירת קבצים.");
            }
        });
        buildMore();
    }

    /** ייבוא וייצוא. */
    void buildMore() {
        final Activity a = this;
        list.addView(ui.section("ייבוא וייצוא"));
        item(list, "אפליקציית הלוח העברי", HebQin.name(a) + "\nבמכשירים שבהם הלוח העברי בשם אחר - לבחור אותו כאן", new View.OnClickListener() {
            @Override public void onClick(View v) { chooseHebApp(); }
        });
        item(list, "ייבוא מ-" + HebQin.name(a) + " (הלוח העברי המקורי)", HebQin.installed(a) ? "תצוגה מקדימה לפני הייבוא; ייבוא חוזר לא מכפיל" : HebQin.name(a) + " לא מותקן",
                new View.OnClickListener() {
                    @Override public void onClick(View v) { HebQin.importWithPreview(SettingsActivity.this); }
                });
        item(list, "ייצוא לקובץ ICS", "קובץ יומן סטנדרטי, כדי להעביר את האירועים לאפליקציית יומן אחרת (למשל גוגל קלנדר). לא מחליף את הגיבוי.\n" + new java.io.File(Files.dataDir(a), "luach.ics").getAbsolutePath(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (needStorage()) return;
                try {
                    java.io.File f = new java.io.File(Files.dataDir(a), "luach.ics");
                    Files.writeUtf8(f, Ics.build(Store.get(a).all(), MainActivity.today(), Prefs.rules(a)), false);
                    ui.message("ייצוא ICS", "נשמר:\n" + f.getAbsolutePath()
                            + "\n\nאירועים לפי הלוח העברי נכתבים כמופעים נפרדים (שנתי - 10 שנים, חודשי - 3 שנים).");
                } catch (Throwable t) {
                    ui.message("ייצוא ICS", "השמירה נכשלה: " + t.getMessage());
                }
            }
        });
        item(list, "ייצוא ליומן המערכת", "יוצר לוח נפרד באפליקציית היומן של הטלפון, עם האירועים לשנתיים קדימה, כדי לראות אותם שם. לא מתעדכן לבד - צריך לייצא שוב אחרי שינוי.", new View.OnClickListener() {
            @Override public void onClick(View v) { calendar(true); }
        });
        item(list, "הסרת הייצוא מיומן המערכת", "מוחק מהיומן של הטלפון את הלוח שנוצר בייצוא. האירועים כאן נשארים.", new View.OnClickListener() {
            @Override public void onClick(View v) {
                ui.confirm("הסרה מיומן המערכת", "למחוק מהיומן של הטלפון את הלוח שנוצר בייצוא? האירועים כאן נשארים.",
                        "הסרה", "ביטול", new Runnable() {
                            @Override public void run() { calendar(false); }
                        }, null);
            }
        });
        buildRoot();
    }

    /** בחירת אפליקציית הלוח העברי: HebQin, או אחת מהאפליקציות במכשיר (לוחות שנה קודם). */
    void chooseHebApp() {
        final java.util.List<String[]> apps = HebQin.candidates(this);
        String cur = HebQin.pkg(this);
        String[] names = new String[apps.size() + 1];
        names[0] = "HebQin (ברירת המחדל)";
        int sel = HebQin.PKG.equals(cur) ? 0 : -1;
        for (int i = 0; i < apps.size(); i++) {
            names[i + 1] = apps.get(i)[0];
            if (sel < 0 && apps.get(i)[1].equals(cur)) sel = i + 1;
        }
        ui.choose("אפליקציית הלוח העברי", names, Math.max(0, sel), new Ui.OnChoose() {
            @Override public void onChoose(int i) {
                Prefs.setHebqinPkg(SettingsActivity.this, i == 0 ? "" : apps.get(i - 1)[1]);
                rebuild();
            }
        });
    }

    /** root (רשות): גיבוי והשבתה של HebQin. מוצג רק כש-HebQin מותקן. */
    void buildRoot() {
        if (!HebQin.installed(this)) return;
        list.addView(ui.section("HebQin המקורי (root)"));
        if (!Root.suPresent()) {
            item(list, "השבתת HebQin", "דורש root - לא נמצא במכשיר", new View.OnClickListener() {
                @Override public void onClick(View v) {
                    ui.message("השבתת HebQin", "כדי להשבית את הלוח המקורי צריך root, ובמכשיר הזה לא נמצא.\n\n"
                            + "בלי root אפשר:\n• לייבא ממנו את האירועים (למעלה, \"ייבוא מ-HebQin\");\n"
                            + "• לכבות בו את התזכורות, כדי שלא יגיעו פעמיים;\n"
                            + "• להסיר את הקיצור שלו ממסך הבית.\n\nהלוח הזה עובד בכל מקרה, גם כש-HebQin מותקן.");
                }
            });
            return;
        }
        final boolean enabled = Root.hebqinEnabled(this);
        if (enabled) {
            item(list, "גיבוי והשבתה של HebQin", "קודם מגבה ל-Ozer/originals, ורק אם הגיבוי הצליח - משבית", new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (needStorage()) return;
                    ui.confirm("השבתת HebQin", "קודם כדאי לייבא ממנו את האירועים (\"ייבוא מ-HebQin\").\n\n"
                                    + "עכשיו יגובו הנתונים שלו ל-Ozer/originals, ואחר כך הוא יושבת (pm disable-user). "
                                    + "אפשר להחזיר אותו מכאן בכל רגע. להמשיך?",
                            "השבתה", "ביטול", new Runnable() {
                                @Override public void run() {
                                    background("השבתת HebQin", new java.util.concurrent.Callable<String>() {
                                        @Override public String call() { return Root.backupAndDisable(getApplicationContext()); }
                                    });
                                }
                            }, null);
                }
            });
        } else {
            item(list, "החזרת HebQin לפעולה", "HebQin מושבת כרגע (pm enable)", new View.OnClickListener() {
                @Override public void onClick(View v) {
                    background("החזרת HebQin", new java.util.concurrent.Callable<String>() {
                        @Override public String call() { return Root.enable(getApplicationContext()); }
                    });
                }
            });
        }
    }

    /** פעולה חוסמת ברקע עם חלון המתנה, ואחריה הודעה ובנייה מחדש. */
    private void background(final String title, final java.util.concurrent.Callable<String> job) {
        final Ui.Progress p = ui.progress(title, "רגע...", null);
        final android.os.Handler h = new android.os.Handler();
        new Thread(new Runnable() {
            @Override public void run() {
                String m;
                try {
                    m = job.call();
                } catch (Throwable t) {
                    m = "שגיאה: " + t.getMessage();
                }
                final String msg = m;
                h.post(new Runnable() {
                    @Override public void run() {
                        try { p.dialog.dismiss(); } catch (Throwable ignored) { }
                        if (isFinishing()) return;
                        rebuild();
                        ui.message(title, msg);
                    }
                });
            }
        }, "root").start();
    }

    private boolean pendingExport;

    /** ייצוא/הסרה ביומן המערכת - ברקע, אחרי הרשאה. */
    private void calendar(final boolean export) {
        if (android.os.Build.VERSION.SDK_INT >= 23
                && (checkSelfPermission(android.Manifest.permission.WRITE_CALENDAR) != android.content.pm.PackageManager.PERMISSION_GRANTED
                || checkSelfPermission(android.Manifest.permission.READ_CALENDAR) != android.content.pm.PackageManager.PERMISSION_GRANTED)) {
            pendingExport = export;
            requestPermissions(new String[]{android.Manifest.permission.READ_CALENDAR, android.Manifest.permission.WRITE_CALENDAR}, 3);
            return;
        }
        final Ui.Progress p = ui.progress("יומן המערכת", export ? "מייצא..." : "מסיר...", null);
        final android.os.Handler h = new android.os.Handler();
        final android.content.Context app = getApplicationContext();
        new Thread(new Runnable() {
            @Override public void run() {
                final String msg = export ? SysCal.export(app) : SysCal.remove(app);
                h.post(new Runnable() {
                    @Override public void run() {
                        try { p.dialog.dismiss(); } catch (Throwable ignored) { }
                        if (!isFinishing()) ui.message("יומן המערכת", msg);
                    }
                });
            }
        }, "syscal").start();
    }

    /** אנדרואיד 6-9: כתיבה ל-/sdcard/Ozer דורשת הרשאה. true = ביקשנו (הפעולה תרוץ שוב בלחיצה הבאה). */
    boolean needStorage() {
        if (android.os.Build.VERSION.SDK_INT < 23 || android.os.Build.VERSION.SDK_INT > 28) return false;
        if (checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) == android.content.pm.PackageManager.PERMISSION_GRANTED) return false;
        requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE}, 2);
        return true;
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_RESTORE_FILE || res != RESULT_OK || data == null || data.getData() == null) return;
        try {
            final String text = SharedBackup.readPicked(this, data.getData());
            Backup.Data d = Backup.parse(text); // בדיקה לפני השאלה
            final Activity a = this;
            ui.choose("שחזור (" + d.events.size() + " אירועים)", new String[]{"אירועים בלבד", "אירועים והגדרות"}, 0, new Ui.OnChoose() {
                @Override public void onChoose(int i) {
                    String msg;
                    try {
                        msg = Backup.restoreText(a, text, i == 1);
                    } catch (Throwable t) {
                        msg = "השחזור נכשל: " + t.getMessage();
                    }
                    ui.message("שחזור", msg);
                    rebuild();
                }
            });
        } catch (Throwable t) {
            ui.message("השחזור נכשל", String.valueOf(t.getMessage()));
        }
    }

    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        if (code == 3) {
            boolean ok = results.length == 2 && results[0] == android.content.pm.PackageManager.PERMISSION_GRANTED
                    && results[1] == android.content.pm.PackageManager.PERMISSION_GRANTED;
            if (ok) calendar(pendingExport);
            else ui.message("יומן המערכת", "בלי הרשאה ליומן אי אפשר לייצא אליו.");
            return;
        }
        if (code == 2) {
            // needStorage: הפעולה עצמה לא רצה - צריך ללחוץ עליה שוב
            boolean ok = results.length > 0 && results[0] == android.content.pm.PackageManager.PERMISSION_GRANTED;
            if (ok) toast("ההרשאה ניתנה - אפשר ללחוץ שוב על הפעולה");
            else ui.message("הרשאת אחסון", "בלי הרשאה לאחסון אי אפשר לשמור או לקרוא את קובץ הגיבוי.");
        }
        rebuild();
    }

    private void themeChanged() {
        themeGen++;
        recreate();
    }

    static void about(Activity a, Ui ui) {
        ui.message("לוח שנה עברי", "לוח שנה עברי ולועזי, " + Updater.current(a) + "\n\n"
                + "חגים ופרשות - מנהג ארץ ישראל. זמני היום - חישוב אסטרונומי בגובה פני הים, לא תחליף ללוח זמנים מוסמך.\n\n"
                + "אפליקציה נלווית ל\"עוזר אישי\", ועובדת גם בלעדיו: בלי רשת (חוץ מבדיקת עדכונים) ובלי root.", true);
    }
}
