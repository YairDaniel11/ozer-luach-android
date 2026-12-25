# ממשק החיבור של לוח (Link) - api 1

הממשק משמש את "עוזר אישי" ואת האפליקציות הנלוות. הכתובת היא `content://il.ozerishi.luach.link`, והגישה דרך `ContentResolver.call()` בלבד. אין שאילתות (`query`), אין הוספה (`insert`) ואין `Cursor`.

## הרשאה
- `il.ozerishi.permission.LINK`, ברמת `signature`. רק אפליקציה שחתומה באותו מפתח (debug.keystore של העוזר) יכולה לקרוא לממשק.
- ההרשאה מוגדרת גם בלוח וגם בעוזר, כך שכל אחד מהם עובד גם בלי השני.
- ההרשאה נבדקת ידנית בתוך `call()` (אנדרואיד לא בודק את `call()` מול `android:permission`). קריאה בלי ההרשאה זורקת `SecurityException`.
- המפתח ציבורי. זה סיכון ידוע ומקובל (ecosystem 1.4), ולכן הממשק חושף רק את מה שהפקודות צריכות.

## צורת התשובה
כל תשובה היא `Bundle` עם השדות האלה:

| שדה | סוג | פירוש |
|---|---|---|
| `ok` | boolean | האם הפעולה הצליחה |
| `api` | int | גרסת הממשק, עכשיו 1. עולה רק כשמשהו נשבר |
| `error` | String | רק כש-`ok=false`. הודעה בעברית, או `unsupported` לפקודה לא מוכרת |
| `json` | String | בפקודות שמחזירות רשימה או אירוע: JSON |

תאריכים לועזיים בפורמט `yyyy-MM-dd`. שעות בפורמט `H:mm`.

### מופע (אובייקט ב-`json`)
```json
{"id": 12, "uid": "…", "title": "סבא", "label": "יום זיכרון - סבא (5 שנים)",
 "type": "heb_yearly", "kind": "yahrzeit", "date": "2027-01-17", "hebrew": "י' בשבט תשפ\"ז",
 "time": null, "years": 5, "note": ""}
```
- `type`: `once`, `daily`, `weekly`, `greg_monthly`, `heb_monthly`, `greg_yearly` או `heb_yearly`.
- `kind`: `general`, `yahrzeit`, `birthday`, `anniversary`, `meeting`, `appointment`, `payment`, `task` או `other` (סוג בשם חופשי; השם מופיע ב-`label`).
- `time` הוא `null` לאירוע של כל היום.
- `label` הוא הטקסט שמוצג למשתמש. בו הלוח כבר הוסיף את מספר השנים ואת השעה.

## פקודות

### `info`
- **ארגומנטים:** אין.
- **מחזירה:** `version`, `count` (מספר האירועים), `summary` (משפט בעברית: כמה אירועים יש ומה הקרוב).

### `day`
- **ארגומנטים:** `arg` (או extras `date`) הוא `yyyy-MM-dd`. בלי ארגומנט: היום.
- **מחזירה:**
  - `date`, `hebrew`, `weekday`;
  - `holiday`: חגים וימים מיוחדים, מופרדים בפסיקים, בלי הפרשה;
  - `parasha`: פרשת השבוע;
  - `labels`: מערך JSON של כל התוויות;
  - `omer` (int, 0 אם אין), `holy` (boolean, שבת או יום טוב);
  - `daf`: הדף היומי;
  - `json`: מערך המופעים של אותו יום.

### `events`
- **ארגומנטים:** extras `from`, `to` (`yyyy-MM-dd`). הטווח הוא עד 400 ימים.
- **מחזירה:** `count`, ו-`json` עם כל המופעים בטווח, ממוינים לפי תאריך.

### `upcoming`
- **ארגומנטים (extras):**
  - `n`: עד 50, ברירת מחדל 5;
  - `days`: עד 400;
  - `type` (רשות): אחד מערכי `kind` או מערכי `type`.
- **מחזירה:** `count`, ו-`json` עם המופע הקרוב של כל אירוע (כל אירוע פעם אחת), ממוינים לפי תאריך.

### `add`
- **ארגומנטים (extras):**
  - `title` (חובה);
  - `kind`: ברירת מחדל `general`;
  - `type`: ברירת המחדל היא `heb_yearly` ליום זיכרון, יום הולדת או יום נישואין, ו-`once` לשאר;
  - תאריך, אחת משתי האפשרויות:
    - `date` (`yyyy-MM-dd`), ואפשר להוסיף `after_sunset` (boolean): אם הוא true, הבסיס עובר ליום העברי הבא;
    - `heb_month` (1-12, כש-6 = אדר ו-7 = ניסן; 13 = אדר א', 14 = אדר ב') ו-`heb_day` (1-30), ואפשר להוסיף `heb_year`. בלי שנה הלוח לוקח את המופע הקרוב.
  - `time` (`H:mm`);
  - `remind`: רשימה מופרדת בפסיקים מתוך `morning`, `evening`, `week`. ברירת המחדל היא `morning` לאירוע כללי ו-`evening` לשאר;
  - `note`.
- **מחזירה:** `id`, `uid`, `next` (המופע הקרוב), `hebrew`, ו-`json` עם האירוע המלא.
- כללי אדר בשנה מעוברת ויום ל' בחודש חסר נקבעים לפי הגדרות המשתמש בלוח.

### `delete`
- **ארגומנטים:** `arg` (או extras `id`) הוא מספר האירוע, או extras `uid`.
- **מחזירה:** `id`, `title`.

## תאימות לעוזר (ecosystem 2.4)
העוזר (`LuachLink`) קורא לממשק לפי הטבלה במסמך האקוסיסטם, והלוח מקבל גם את הצורה הזו:
- `add` עם `repeat` = `heb_year`, `type` = `yahrzeit` / `birthday` / `other` (הסוג, ולא החזרה), `heb_month` כשם החודש כפי שנאמר ("שבט", "אדר", "אדר א'", "אדר ב'"), `source` = `ozer`. בתשובה גם `date`: טקסט להצגה של המופע הקרוב ("י' בשבט תשפ"ז (28.1.2027)").
- בכל מופע ב-`json`, וב-`day`, יש גם `heb` (זהה ל-`hebrew`).
- `upcoming` עם `type` = `other` = אירועים כלליים.
- `id` ב-`delete` יכול להגיע כ-int, long או String.

## דוגמה (Java)
```java
Bundle x = new Bundle();
x.putString("title", "סבא");
x.putString("kind", "yahrzeit");
x.putInt("heb_month", 5);
x.putInt("heb_day", 10);
Bundle r = getContentResolver().call(Uri.parse("content://il.ozerishi.luach.link"), "add", null, x);
if (r != null && r.getBoolean("ok")) { /* r.getString("next") */ }
```
אם הלוח לא מותקן, `call` זורק `IllegalArgumentException` (Unknown authority). העוזר צריך לתפוס את החריגה ולהציע להתקין את הלוח.
