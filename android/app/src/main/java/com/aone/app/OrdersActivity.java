package com.aone.app;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;

/** Orders and rides with their live status, refreshed every few seconds. */
public class OrdersActivity extends BaseActivity {
    private static final long REFRESH_MS = 8000;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView ordersView;
    private TextView ridesView;
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            refresh();
            handler.postDelayed(this, REFRESH_MS);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (!requireLogin()) return;
        title("My orders");
        ordersView = text("Loading…");
        title("My rides");
        ridesView = text("Loading…");
    }

    @Override protected void onResume() {
        super.onResume();
        if (Api.token(this) != null) handler.post(tick);
    }

    @Override protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }

    private void refresh() {
        Api.call(this, "GET", "/api/orders", null, new Api.Callback() {
            @Override public void ok(Object json) {
                JSONArray a = (JSONArray) json;
                if (a.length() == 0) { ordersView.setText("No orders yet."); return; }
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < a.length(); i++) {
                    JSONObject o = a.optJSONObject(i);
                    sb.append('#').append(o.optLong("id")).append(" · ").append(o.optString("vendorName"))
                      .append('\n').append(pretty(o.optString("status"))).append(" · ")
                      .append(money(o.optDouble("total"))).append("\n\n");
                }
                ordersView.setText(sb.toString().trim());
            }
            @Override public void fail(String m) { ordersView.setText(m); }
        });
        Api.call(this, "GET", "/api/rides", null, new Api.Callback() {
            @Override public void ok(Object json) {
                JSONArray a = (JSONArray) json;
                if (a.length() == 0) { ridesView.setText("No rides yet."); return; }
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < a.length(); i++) {
                    JSONObject r = a.optJSONObject(i);
                    sb.append(r.optString("pickup")).append(" → ").append(r.optString("dropoff"))
                      .append('\n').append(pretty(r.optString("status"))).append(" · ")
                      .append(r.optString("vehicle")).append(" · ").append(money(r.optDouble("fare"))).append("\n\n");
                }
                ridesView.setText(sb.toString().trim());
            }
            @Override public void fail(String m) { ridesView.setText(m); }
        });
    }
}
