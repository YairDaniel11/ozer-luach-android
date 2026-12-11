package il.ozerishi.luach;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** חץ משולש (או כפול) לפס הניווט של החודש, כמו בלוח המקורי. מצויר ב-Canvas - לא תלוי בגופן. */
final class Arrow extends View {
    private final boolean left, dbl;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final float density;

    Arrow(Context c, boolean left, boolean dbl, int color) {
        super(c);
        this.left = left;
        this.dbl = dbl;
        density = c.getResources().getDisplayMetrics().density;
        paint.setColor(color);
        paint.setStyle(Paint.Style.FILL);
        setFocusable(true);
        setClickable(true);
    }

    @Override protected void onMeasure(int w, int h) {
        setMeasuredDimension((int) ((dbl ? 44 : 32) * density), (int) (40 * density));
    }

    @Override protected void onDraw(Canvas c) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float th = 9 * density, tw = 8 * density;
        int n = dbl ? 2 : 1;
        float total = n * tw + (n - 1) * 3 * density;
        float x0 = cx - total / 2f;
        for (int i = 0; i < n; i++) {
            float a = x0 + i * (tw + 3 * density);
            path.reset();
            if (left) {
                path.moveTo(a + tw, cy - th);
                path.lineTo(a + tw, cy + th);
                path.lineTo(a, cy);
            } else {
                path.moveTo(a, cy - th);
                path.lineTo(a, cy + th);
                path.lineTo(a + tw, cy);
            }
            path.close();
            c.drawPath(path, paint);
        }
    }
}
