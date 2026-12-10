package il.ozerishi.luach;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

import java.util.Calendar;

/**
 * רשת החודש (מצויירת ב-Canvas, קל למכשיר חלש): 7 עמודות מימין לשמאל (ראשון בימין).
 * במצב עברי - חודש עברי, המספר הגדול הוא היום העברי; במצב לועזי - להפך.
 * מקשים: חצים מזיזים יום/שבוע (ב-RTL: שמאל = היום הבא), אישור פותח את היום.
 */
final class MonthView extends View {
    interface Listener {
        /** היום הנבחר השתנה (אולי לחודש אחר). */
        void onSelect(long rd);

        /** אישור/לחיצה על היום הנבחר. */
        void onOpen(long rd);
    }

    /** סימונים לכל יום: אירועים (מספר) - ממלא המסך הראשי. */
    interface Marks {
        int events(long rd);
    }

    private final Ui ui;
    private Listener listener;
    private Marks marks;
    private boolean greg;
    private long selected, today;
    private long first, monthStart, monthEnd;
    private int rows;
    private DayInfo[] infos = new DayInfo[0];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();

    MonthView(Context c, Ui ui) {
        super(c);
        this.ui = ui;
        setFocusable(true);
        setFocusableInTouchMode(true);
        setClickable(true);
    }

    void setListener(Listener l) { listener = l; }

    void setMarks(Marks m) { marks = m; }

    long selected() { return selected; }

    long monthStart() { return monthStart; }

    long monthEnd() { return monthEnd; }

    boolean greg() { return greg; }

    /** היום הראשון והאחרון שמוצגים ברשת (כולל ימים מהחודשים הסמוכים). */
    long firstCell() { return first; }

    long lastCell() { return first + rows * 7L - 1; }

    /** קובע מצב (עברי/לועזי) ויום נבחר, ובונה את החודש שמכיל אותו. */
    void show(long rd, boolean gregMode) {
        greg = gregMode;
        selected = rd;
        today = HebDate.rdOf(Calendar.getInstance());
        if (greg) {
            Calendar c = HebDate.toCalendar(rd);
            int y = c.get(Calendar.YEAR), m = c.get(Calendar.MONTH) + 1;
            monthStart = HebDate.fixedFromGregorian(y, m, 1);
            monthEnd = monthStart + c.getActualMaximum(Calendar.DAY_OF_MONTH) - 1;
        } else {
            HebDate h = HebDate.of(HebDate.toCalendar(rd));
            monthStart = HebDate.rdOf(h.year, h.month, 1);
            monthEnd = monthStart + HebDate.daysInMonth(h.year, h.month) - 1;
        }
        first = monthStart - DayInfo.dow(monthStart);
        rows = (int) ((monthEnd - first) / 7) + 1;
        infos = new DayInfo[rows * 7];
        for (int i = 0; i < infos.length; i++) infos[i] = DayInfo.of(first + i);
        requestLayout();
        invalidate();
    }

    /** ציור מחדש (למשל אחרי שינוי באירועים). */
    void refresh() {
        invalidate();
    }

    private int headerH() {
        return ui.dp(17 * ui.scale);
    }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        int cellH = Math.max(ui.dp(30), Math.min(ui.dp(60), (int) (w / 7f * 0.92f)));
        int h = headerH() + Math.max(rows, 5) * cellH;
        if (MeasureSpec.getMode(hSpec) == MeasureSpec.AT_MOST) h = Math.min(h, MeasureSpec.getSize(hSpec));
        setMeasuredDimension(w, h);
    }

    private float cellW() {
        return getWidth() / 7f;
    }

    private float cellH() {
        return (getHeight() - headerH()) / (float) Math.max(rows, 5);
    }

    /** צבע התאריך לפי סוג היום (כמו בלוח המקורי): חג/חנוכה, שבת, ראש חודש, שישי. */
    private int dayColor(DayInfo d, int col) {
        if (d.yomTov || d.minor) return ui.dayHoliday;
        if (col == 6 || d.shabbat) return ui.daySat;
        if (d.roshChodesh) return ui.dayRoshChodesh;
        if (col == 5) return ui.dayFri;
        return ui.calText;
    }

    private final android.graphics.Path tri = new android.graphics.Path();
    private static final Typeface DATE_FONT = Ui.dateFont();

    @Override protected void onDraw(Canvas canvas) {
        float cw = cellW(), ch = cellH();
        int hh = headerH();
        float gap = ui.dp(1), rad = ui.dp(5);
        // כותרות הימים: שבת באדום, שישי בכחול
        paint.setShadowLayer(0, 0, 0, 0);
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextSize(hh * 0.68f);
        for (int c = 0; c < 7; c++) {
            float x = getWidth() - (c + 0.5f) * cw;
            paint.setColor(c == 6 ? ui.daySat : c == 5 ? ui.dayFri : ui.onSurfaceVariant);
            canvas.drawText(DayInfo.DAY_LETTERS[c], x, hh * 0.78f, paint);
        }
        boolean focused = isFocused();
        for (int i = 0; i < infos.length; i++) {
            DayInfo d = infos[i];
            int row = i / 7, col = i % 7;
            float right = getWidth() - col * cw, left = right - cw;
            float top = hh + row * ch, bottom = top + ch;
            boolean in = d.rd >= monthStart && d.rd <= monthEnd;
            boolean sel = d.rd == selected;
            r.set(left + gap, top + gap, right - gap, bottom - gap);
            // משבצת
            paint.setShadowLayer(0, 0, 0, 0);
            paint.setStyle(Paint.Style.FILL);
            int fill = sel ? (focused ? ui.calSel : Ui.mix(ui.calCell, ui.calSel, 0.6f)) : ui.calCell;
            paint.setColor(in || sel ? fill : Ui.mix(fill, ui.surface, 0.5f));
            canvas.drawRoundRect(r, rad, rad, paint);
            // סימון אירוע: משולש בפינה השמאלית התחתונה (כמו במקור)
            int ev = marks == null ? 0 : marks.events(d.rd);
            if (ev > 0) {
                float t = Math.min(cw, ch) * 0.30f;
                tri.reset();
                tri.moveTo(r.left, r.bottom - t);
                tri.lineTo(r.left, r.bottom - rad * 0.4f);
                tri.quadTo(r.left, r.bottom, r.left + rad * 0.4f, r.bottom);
                tri.lineTo(r.left + t, r.bottom);
                tri.close();
                paint.setColor(in ? ui.eventMark : Ui.mix(ui.eventMark, ui.surface, 0.5f));
                canvas.drawPath(tri, paint);
            }
            // היום: מסגרת
            if (d.rd == today) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(ui.dp(2));
                paint.setColor(ui.calToday);
                RectF o = new RectF(r.left + ui.dp(1), r.top + ui.dp(1), r.right - ui.dp(1), r.bottom - ui.dp(1));
                canvas.drawRoundRect(o, rad, rad, paint);
                paint.setStyle(Paint.Style.FILL);
            }
            // התאריך הגדול (עברי, או לועזי במצב לועזי) - גופן מעט דק מהדגשה מלאה
            int color = sel ? ui.calSelText : dayColor(d, col);
            if (!in && !sel) color = Ui.mix(color, ui.surface, 0.45f);
            Calendar c = HebDate.toCalendar(d.rd);
            int gday = c.get(Calendar.DAY_OF_MONTH);
            String big = greg ? String.valueOf(gday) : HebDate.gematria(d.heb.day);
            String small = greg ? HebDate.gematria(d.heb.day) : String.valueOf(gday);
            if (ui.calShadow && !sel) paint.setShadowLayer(ui.dp(1), 0, ui.dp(1), 0xFF333333);
            paint.setColor(color);
            paint.setTypeface(DATE_FONT);
            paint.setFakeBoldText(false);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(Math.min(ch * 0.46f, cw * 0.42f));
            canvas.drawText(big, (left + right) / 2, top + ch * 0.68f, paint);
            // התאריך הקטן בפינה
            paint.setShadowLayer(0, 0, 0, 0);
            paint.setTypeface(Typeface.DEFAULT);
            paint.setTextSize(ch * 0.22f);
            paint.setTextAlign(Paint.Align.LEFT);
            int sc = sel ? ui.calSelText : (ui.calShadow ? 0xFFEFEFEF : ui.onSurfaceVariant);
            paint.setColor(in || sel ? sc : Ui.mix(sc, ui.surface, 0.5f));
            canvas.drawText(small, r.left + ui.dp(3), r.top + ch * 0.24f, paint);
        }
    }

    private void move(long delta) {
        selected += delta;
        if (selected < monthStart || selected > monthEnd) show(selected, greg);
        else invalidate();
        if (listener != null) listener.onSelect(selected);
    }

    @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT: move(1); return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT: move(-1); return true;
            case KeyEvent.KEYCODE_DPAD_UP: move(-7); return true;
            case KeyEvent.KEYCODE_DPAD_DOWN: move(7); return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
                if (listener != null) listener.onOpen(selected);
                return true;
            default:
                return super.onKeyDown(keyCode, event);
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_UP) {
            float y = e.getY() - headerH();
            if (y >= 0) {
                int row = (int) (y / cellH());
                int col = (int) ((getWidth() - e.getX()) / cellW());
                if (row >= 0 && row < rows && col >= 0 && col < 7) {
                    long rd = first + row * 7 + col;
                    requestFocus();
                    if (rd == selected) {
                        if (listener != null) listener.onOpen(rd);
                    } else {
                        selected = rd;
                        if (rd < monthStart || rd > monthEnd) show(rd, greg);
                        else invalidate();
                        if (listener != null) listener.onSelect(rd);
                    }
                }
            }
            return true;
        }
        return true;
    }

    @Override protected void onFocusChanged(boolean f, int dir, android.graphics.Rect prev) {
        super.onFocusChanged(f, dir, prev);
        invalidate();
    }
}
