package il.ozerishi.wtest;

import android.app.Activity;
import android.appwidget.*;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.FrameLayout;

/** מסך בית מדומה לבדיקה: מציג את הווידג'ט של הלוח, ומוסיף אירוע דרך ממשק החיבור. */
public class Host extends Activity {
    private static final ComponentName W = new ComponentName("il.ozerishi.luach", "il.ozerishi.luach.Widget");
    private AppWidgetHost host;
    private int id;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        host = new AppWidgetHost(this, 77);
        add(getIntent());
        SharedPreferences p = getSharedPreferences("w", 0);
        id = p.getInt("id", 0);
        if (id != 0) { show(); return; }
        id = host.allocateAppWidgetId();
        if (AppWidgetManager.getInstance(this).bindAppWidgetIdIfAllowed(id, W)) bound();
        else startActivityForResult(new Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id).putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, W), 1);
    }

    @Override protected void onNewIntent(Intent i) { add(i); }

    @Override protected void onActivityResult(int q, int r, Intent d) {
        Log.i("WTEST", "bind result " + r);
        if (r == RESULT_OK) bound();
    }

    private void bound() {
        getSharedPreferences("w", 0).edit().putInt("id", id).commit();
        Log.i("WTEST", "bound " + id);
        show();
    }

    private void show() {
        AppWidgetProviderInfo info = AppWidgetManager.getInstance(this).getAppWidgetInfo(id);
        Log.i("WTEST", "show " + id + " " + info);
        if (info == null) return;
        FrameLayout f = new FrameLayout(this);
        AppWidgetHostView v = host.createView(this, id, info);
        float dp = getResources().getDisplayMetrics().density;
        f.addView(v, new FrameLayout.LayoutParams(-1, (int) (110 * dp), 17));
        setContentView(f);
        host.startListening();
    }

    private void add(Intent i) {
        String t = i.getStringExtra("title");
        if (t == null) return;
        Bundle e = new Bundle();
        e.putString("title", t);
        e.putString("date", i.getStringExtra("date"));
        Bundle r = getContentResolver().call(Uri.parse("content://il.ozerishi.luach.link"), "add", null, e);
        Log.i("WTEST", "add ok=" + r.getBoolean("ok") + " next=" + r.getString("next") + " err=" + r.getString("error"));
    }
}
