# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

# לוח שנה עברי (`il.ozerishi.luach`; שם התצוגה של האפליקציה - "לוח שנה עברי")

לוח שנה עברי ולועזי עם אירועים ותזכורות - אפליקציה נלווית ל"עוזר אישי" (מאגר `YairDaniel11/ozer-ishi-android`), ומחליפה את HebQin (`com.sec.jewishcalendar`) של ה-Qin. עובדת לגמרי לבד: בלי העוזר, בלי רשת (חוץ מבדיקת עדכונים) ובלי root. Java, minSdk 19, compileSdk/targetSdk 36, בלי AndroidX ובלי XML לממשק. מכשיר יעד: Xiaomi/Duoqin Qin 1S+ (מקשים, 2 ליבות, 512MB). כל התקשורת עם המשתמש - בעברית בלבד. מסמך-האם: `docs/ecosystem.md` במאגר העוזר (פרקים 0-2 ו-5).

## בנייה
- רק ב-GitHub Actions (`.github/workflows/build.yml`). לא לבנות מקומית ולא להוריד SDK/JDK/Gradle. job `test` (`gradle testDebugUnitTest`, JUnit 4 ב-`app/src/test`), ו-`app` תלוי בו.
- push ל-main = בנייה ובדיקות בלבד; ה-APK מועלה כ-artifact (`ozer-luach`). **פרסום Release רק בהרצה ידנית (`workflow_dispatch`), ורק אחרי אישור מפורש של המשתמש** - לא להפעיל לבד. ה-Release נקרא `v1.N` (N = מספר תגיות `v1.*` שכבר קיימות), `versionName` זהה, `versionCode` = מספר הריצה. ה-APK נקרא `ozer-luach.apk` (`rootProject.name`) - לא לשנות: העדכון מתוך האפליקציה מחפש את ה-Release האחרון. לעקוב: `gh run list -L 1`, `gh run view <id> --log-failed` (NetFree מנתק לפעמים - לנסות שוב).
- AGP 8.9.1, Gradle 8.11.1 (בשני מקומות ב-workflow), בלי wrapper. חתימה: `app/debug.keystore` - **אותו קובץ כמו בעוזר** (סיסמה `android`). בלעדיו העדכון מעל גרסה קודמת וההרשאה `il.ozerishi.permission.LINK` (signature) לא עובדים. המפתח ציבורי - סיכון ידוע ומקובל (ecosystem 1.4), ולכן ה-Link חושף רק מה שהפקודות צריכות.
- `testOptions.unitTests.returnDefaultValues = true`: מחלקות אנדרואיד (כולל org.json) הן סטאבים בבדיקות - לבדוק רק פונקציות טהורות (לכן יש `Json` משלנו).
- אייקון: וקטור ב-`res/drawable` (נהפך ל-PNG בבנייה מתחת ל-API 21) + adaptive ב-`drawable-anydpi-v26`.

## קוד משותף (מועתק, לא ספרייה)
מועתקים מהעוזר, commit 9f4977b, עם הערה בראש הקובץ: `Ui`, `Files` (בלי ZIM), `Updater` (מול ה-Releases של המאגר הזה), `HebDate`, `Holidays`, `Parasha`, `Zmanim`, `SunTimes`, `DafYomi`, `DateTalk` (+`HebNum`; `gematria` הועבר לתוכו מ-Tehillim), והבדיקות שלהם. **מקור האמת הוא העוזר**: תיקון באחד מחייב בדיקה בעוזר ובשאר האפליקציות הנלוות.

## ארכיטקטורה
- `Base` - בסיס לכל Activity: ערכת צבע, שורש RTL, `setFitsSystemWindows` ב-SDK 35+, פס עליון, ויצירה מחדש כשהמראה משתנה (`themeGen`).
- `MainActivity` - חודש (`MonthView`, מצויר ב-Canvas: 7 עמודות מימין לשמאל, ראשון בימין) + פרטי היום הנבחר. מצב עברי/לועזי (`Prefs.gregMode`). מקשים: חצים יום/שבוע (ב-RTL שמאל = קדימה), אישור/5 פתיחת יום, 1/3 חודש, 7/9 שנה, ✱ היום, # עברי/לועזי, 0 קפיצה לתאריך (`Jump` על בסיס `DateTalk`), תפריט.
- `DayActivity` - יום: `DayInfo` (חגים, חול המועד, ערבי חג, צומות, ראש חודש, עומר, פרשה), זמני היום לפי העיר שבהגדרות, הדלקת נרות/צאת, דף יומי בבלי וירושלמי, משנה יומית. בכניסה המיקוד על "אירוע חדש". מקשים: שמאל/4 הבא, ימין/6 הקודם, ✱ היום, 2 אירוע חדש. במכשיר מקשים (`Prefs.keypad`) אין כפתורי ›‹.
- `Limud` (טהור, `LimudTest`) - דף יומי ירושלמי (וילנה) ומשנה יומית, לפי hebcal-learning; מוצגים ב-`DayActivity` מתחת לזמני היום. הרמב"ם היומי הוסר (לבקשת המשתמש).
- `DayInfo` - פונקציות טהורות מעל `Holidays`/`Parasha` (נבדקו מול hebcal בעוזר); `DayInfoTest`.
- `SettingsActivity` - שורות בחירה (`ui.choose`/`ui.pick`), נבנה מחדש אחרי כל שינוי.
- אירועים: `Event` (מודל; קודי `type` = מספרי `_recurrence` של HebQin; `hm` 1-12 קבוע, 6 = אדר סתם, 13/14 = אדר א'/ב'), `Rules` (מופעים, טהור; כללי אדר/יום ל' מ-`Prefs.rules`), `Store` (SQLite + מטמון; `Store.changed` = תזכורות + וידג'ט + גיבוי אוטומטי), `EventActivity` (עורך), `ListActivity`. סוגים: `Event.KIND_*` (כולל `OTHER` עם `kindName` חופשי); `annual()` = זיכרון/הולדת/נישואין (שנתי עברי כברירת מחדל). `remindMin` = שעת התראה לאירוע (-1 = שעות ההגדרות). מסד הנתונים בגרסה 2 (`remind_min`, `kind_name` נוספו ב-ALTER TABLE). כל התזכורות בהתראה אחת (`Alarms.notify`, רשימה ב-`luach_notify` שמתנקה בפתיחה/סגירה).
- `Alarms` - התראה אחת ב-AlarmManager לתזכורת הבאה; `lastFired` משלים מה שהוחמץ (עד 12 שעות). `Receiver` גם לאתחול/שינוי שעה/עדכון.
- `Backup` (+`Json` משלנו) - `Ozer/luach-backup.json`, שחזור במיזוג לפי `uid`. כותרת, גיבוי קודם (`luach-backup.prev.json`; השם הישן `luach-backup-prev.json` עדיין נקרא) ודחיית קובץ זר/גרסה חדשה - `BackupFormat` (משותף לכל האפליקציות). `SharedBackup` - עותק ב-Documents/Ozer באנדרואיד 10+, ושחזור מקובץ דרך בוחר הקבצים.
- `HebQin` - ייבוא מה-Provider שלו בלי root (`uid = hebqin-<_id>`); `Ics` - ייצוא RFC 5545 (חזרה עברית נפרסת); `SysCal` - לוח מקומי נפרד ביומן המערכת; `Widget`.
- `LinkCore` (טהור, `LinkTest`) + `LinkProvider` - ממשק החיבור, `docs/link.md`. שינוי שובר = `api` עולה, ולעדכן את README ואת העוזר.
- `Root` - רשות: su -> גיבוי `/data/data/com.sec.jewishcalendar` ל-`Ozer/originals/`, ורק אם הצליח `pm disable-user`; `pm enable` להחזרה.

## כללי ממשק (קבועים, מהמשתמש)
- **אין הקלדה חופשית של שעה/תאריך:** גלגלים (`Ui.timePicker`, `Ui.datePicker`) - חץ למעלה/למטה מגלגל, # מחליף עברי/לועזי, אישור = בוצע. שעות התזכורת (`Prefs.morningMin/eveningMin`) חופשיות.
- במסך החודש חץ למעלה מהשורה הראשונה מגיע לחיצי החודש/שנה (`Arrow`), ומשם חץ למטה חוזר.
- ימים מחוץ לחודש המוצג - באפור (`Ui.calOutText`).
- **אישור/המשך/שמירה - תמיד בצד שמאל. ביטול/חזרה - תמיד בצד ימין.**
- **בכל מסכי האישור הכפתורים מתחלקים שווה בשווה על כל רוחב החלון** - גם כפתור יחיד (סגירה/ביטול/חזרה) נמתח על כל הרוחב.
- הכול דרך `Ui`: `pair(ok, cancel)` (חצי-חצי), `trio(ok, middle, cancel)` (שליש-שליש, למשל מחיקה באמצע בעורך), `single(b)`. השורה נבנית משמאל לימין (LTR קבוע, כדי שהסדר יהיה נכון גם באנדרואיד 4.4, שבו אין כיוון RTL). אסור לבנות שורת כפתורים ידנית. רשימות בחירה (`choose`/`pick`) מסתיימות בכפתור "חזרה". כאן `Ui` שונה מהעוזר.

## מראה (בחירת המשתמש: "אפשרות א - נאמן למקור" ב-`design/options.html`)
- כמעט אחד לאחד כמו הלוח המקורי, כדי שמשתמש ותיק ירגיש בבית: כל המסך הראשי בצבע הלוח (`calGrid`), פס ניווט עם חצים (שנה/חודש) והחודש באמצע, משבצות מרובעות עם קווים (`calLine`), תאריך גדול במרכז עם צל, משולש כתום בפינה ליום עם אירוע, צבעי ימים (שבת אדום, שישי כחול, חג/חנוכה סגול, ר"ח), ומתחת - תיאור היום במרכז ("א' ר"ח, ו' חנוכה, ל' כסלו תשפ"ז," ובשורה הבאה 10/12/2026). תפריט אריחים צמוד לתחתית (`Ui.tiles`), שורות אירוע מלבניות (הראשונה בצבע ההדגשה), כפתורים בפינות כמעט ישרות.
- שינוי מבוקש מהמקור: גופן התאריכים **מעט דק מהדגשה** (`Ui.dateFont`). אפשרות ב (מרוענן) כבר מומשה ונזנחה - ב-git (commit "מראה קרוב ללוח המקורי (אפשרות ב)").
- ערכות צבע: 6 של העוזר (בהיר/כהה) + `Ui.ORIGINAL` "מקורי" (גווני HebQin, תמיד כהה) - ברירת המחדל. צבעי הלוח בשדות `cal*`/`day*`/`eventMark`/`accent` של `Ui`.

## מלכודות
- `nextFocusLeft/Right` פיזיים ולא מתהפכים ב-RTL. ב-`MonthView` החצים מטופלים ידנית.
- `setBackgroundDrawable` מאפס padding - להגדיר אחרי.
- `ContentProvider.call()` לא נבדק מול `android:permission` של ה-provider - לבדוק ידנית (`checkCallingPermission`).
- קוד HebQin המפוענח קנייני: רק לעיון בהתנהגות ובמבנה הנתונים, לעולם לא להעתיק למאגר.
- הכרעות הלכתיות (כלל אדר בשנה מעוברת, יום ל' בחודש חסר, לידה/פטירה אחרי השקיעה) - הגדרות עם ברירת מחדל ניטרלית ("בשני האדרים"/"בשני הימים"), ובממשק כתוב שההכרעה של המשתמש.

- קוד משותף (תאריך עברי, זמני היום, חגים, גיבוי, PrivateCopy): מקור האמת הוא המאגר ozer-common. לא לשנות עותק כאן לבד: לתקן שם ולהריץ `java tools/DriftCheck.java <ozer-common> <המאגר הזה> --sync`. ה-CI בודק שאין סטייה.
