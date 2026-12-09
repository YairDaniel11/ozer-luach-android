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
    private static final int EVENT_DOT = 0xFFE08A00;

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
        return ui.dp(22 * ui.scale);
    }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        int cellH = Math.max(ui.dp(34), Math.min(ui.dp(64), (int) (w / 7f * 0.78f)));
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

    @Override protected void onDraw(Canvas canvas) {
        float cw = cellW(), ch = cellH();
        int hh = headerH();
        // כותרות הימים
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextSize(hh * 0.62f);
        for (int c = 0; c < 7; c++) {
            float x = getWidth() - (c + 0.5f) * cw;
            paint.setColor(c == 6 ? ui.primary : ui.onSurfaceVariant);
            canvas.drawText(DayInfo.DAY_LETTERS[c], x, hh * 0.75f, paint);
        }
        for (int i = 0; i < infos.length; i++) {
            DayInfo d = infos[i];
            int row = i / 7, col = i % 7;
            float right = getWidth() - col * cw, left = right - cw;
            float top = hh + row * ch, bottom = top + ch;
            boolean in = d.rd >= monthStart && d.rd <= monthEnd;
            boolean sel = d.rd == selected;
            r.set(left + ui.dp(2), top + ui.dp(2), right - ui.dp(2), bottom - ui.dp(2));
            if (sel) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(isFocused() ? ui.primaryContainer : Ui.mix(ui.surface, ui.primaryContainer, 0.6f));
                canvas.drawRoundRect(r, ui.dp(10), ui.dp(10), paint);
            } else if (d.holy && in) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(ui.surfaceContainer);
                canvas.drawRoundRect(r, ui.dp(10), ui.dp(10), paint);
            }
            if (d.rd == today) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(ui.dp(2));
                paint.setColor(ui.primary);
                canvas.drawRoundRect(r, ui.dp(10), ui.dp(10), paint);
            }
            paint.setStyle(Paint.Style.FILL);
            int color = d.holy ? ui.primary : ui.onSurface;
            if (sel) color = ui.onPrimaryContainer;
            paint.setColor(in ? color : Ui.mix(color, ui.surface, 0.6f));
            Calendar c = HebDate.toCalendar(d.rd);
            int gday = c.get(Calendar.DAY_OF_MONTH);
            String big = greg ? String.valueOf(gday) : HebDate.gematria(d.heb.day);
            String small = greg ? HebDate.gematria(d.heb.day) : String.valueOf(gday);
            paint.setTypeface(d.holy || sel ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(ch * 0.40f);
            canvas.drawText(big, (left + right) / 2, top + ch * 0.60f, paint);
            paint.setTypeface(Typeface.DEFAULT);
            paint.setTextSize(ch * 0.22f);
            paint.setTextAlign(Paint.Align.LEFT);
            paint.setColor(in ? (sel ? ui.onPrimaryContainer : ui.onSurfaceVariant) : Ui.mix(ui.onSurfaceVariant, ui.surface, 0.6f));
            canvas.drawText(small, left + ui.dp(5), top + ch * 0.28f, paint);
            // סימונים בתחתית: חג/ראש חודש (פס), אירועים (נקודה)
            float by = bottom - ch * 0.16f;
            if (d.minor || d.yomTov) {
                paint.setColor(in ? ui.outline : Ui.mix(ui.outline, ui.surface, 0.6f));
                canvas.drawRect((left + right) / 2 - cw * 0.22f, by - ui.dp(1), (left + right) / 2 - cw * 0.04f, by + ui.dp(1), paint);
            }
            int ev = marks == null ? 0 : marks.events(d.rd);
            if (ev > 0) {
                paint.setColor(in ? EVENT_DOT : Ui.mix(EVENT_DOT, ui.surface, 0.6f));
                canvas.drawCircle((left + right) / 2 + cw * 0.13f, by, ui.dp(3), paint);
            }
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
