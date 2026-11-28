package com.aone.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

public class VendorsActivity extends BaseActivity {
    private final List<JSONObject> vendors = new ArrayList<>();
    private final List<String> labels = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        title("Vendors");
        final EditText q = field("Search restaurants, groceries, shops");
        button("Search", v -> load(q.getText().toString()));

        ListView list = new ListView(this);
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels);
        list.setAdapter(adapter);
        list.setNestedScrollingEnabled(true);
        // ListView inside ScrollView needs a fixed height
        root.addView(list, new android.widget.LinearLayout.LayoutParams(-1, dp(480)));
        list.setOnItemClickListener((p, view, pos, id) -> {
            JSONObject v = vendors.get(pos);
            if (!v.optBoolean("openNow", true)) { toast(v.optString("name") + " is closed right now"); return; }
            Intent i = new Intent(this, MenuActivity.class);
            i.putExtra("vendorId", v.optLong("id"));
            i.putExtra("vendorName", v.optString("name"));
            startActivity(i);
        });
        load("");
    }

    private void load(String query) {
        String path;
        try { path = "/api/vendors?q=" + URLEncoder.encode(query, "UTF-8"); } catch (Exception e) { path = "/api/vendors"; }
        Api.call(this, "GET", path, null, new Api.Callback() {
            @Override public void ok(Object json) {
                vendors.clear();
                labels.clear();
                JSONArray a = (JSONArray) json;
                for (int i = 0; i < a.length(); i++) {
                    JSONObject v = a.optJSONObject(i);
                    vendors.add(v);
                    labels.add(v.optString("name") + "  ★" + v.optDouble("rating") + "\n"
                            + v.optString("type") + " · " + (v.optBoolean("openNow", true) ? "Open" : "Closed"));
                }
                adapter.notifyDataSetChanged();
            }
            @Override public void fail(String m) { toast(m); }
        });
    }
}
