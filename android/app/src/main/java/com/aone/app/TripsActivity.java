package com.aone.app;

import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

public class TripsActivity extends BaseActivity {
    private final List<JSONObject> trips = new ArrayList<>();
    private final List<String> labels = new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private EditText from;
    private EditText to;
    private EditText date;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (!requireLogin()) return;
        title("Intercity travel");
        from = field("From");
        to = field("To");
        date = field("Date (yyyy-MM-dd, optional)");
        button("Search trips", v -> search());

        ListView list = new ListView(this);
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels);
        list.setAdapter(adapter);
        root.addView(list, new android.widget.LinearLayout.LayoutParams(-1, dp(420)));
        list.setOnItemClickListener((p, v, pos, id) -> confirm(trips.get(pos)));
        search();
    }

    private static String enc(String s) {
        try { return URLEncoder.encode(s.trim(), "UTF-8"); } catch (Exception e) { return ""; }
    }

    private void search() {
        String path = "/api/trips?origin=" + enc(from.getText().toString())
                + "&destination=" + enc(to.getText().toString());
        if (!date.getText().toString().trim().isEmpty()) path += "&date=" + enc(date.getText().toString());
        Api.call(this, "GET", path, null, new Api.Callback() {
            @Override public void ok(Object json) {
                trips.clear();
                labels.clear();
                JSONArray a = (JSONArray) json;
                for (int i = 0; i < a.length(); i++) {
                    JSONObject t = a.optJSONObject(i);
                    trips.add(t);
                    labels.add(t.optString("origin") + " → " + t.optString("destination") + "\n"
                            + t.optString("departAt").replace('T', ' ') + " · " + t.optString("operator")
                            + "\n" + money(t.optDouble("pricePerSeat")) + "/seat · " + t.optInt("seatsAvailable") + " left");
                }
                adapter.notifyDataSetChanged();
                if (trips.isEmpty()) toast("No trips match");
            }
            @Override public void fail(String m) { toast(m); }
        });
    }

    private void confirm(final JSONObject t) {
        new AlertDialog.Builder(this)
                .setTitle("Book 1 seat?")
                .setMessage(t.optString("origin") + " → " + t.optString("destination") + "\n"
                        + money(t.optDouble("pricePerSeat")))
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Book", (d, w) -> {
                    try {
                        Api.call(this, "POST", "/api/trips/" + t.optLong("id") + "/book",
                                new JSONObject().put("seats", 1), new Api.Callback() {
                            @Override public void ok(Object json) {
                                toast("Booked · " + money(((JSONObject) json).optDouble("total")));
                                search();
                            }
                            @Override public void fail(String m) { toast(m); }
                        });
                    } catch (Exception e) { toast(e.getMessage()); }
                }).show();
    }
}
