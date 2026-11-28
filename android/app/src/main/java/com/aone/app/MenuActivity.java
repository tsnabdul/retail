package com.aone.app;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

public class MenuActivity extends BaseActivity {
    private static final double DELIVERY_FEE = 30.0;
    private final List<JSONObject> products = new ArrayList<>();
    private final List<String> labels = new ArrayList<>();
    private final Map<Long, Integer> cart = new LinkedHashMap<>(); // productId -> qty
    private TextView cartView;
    private long vendorId;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (!requireLogin()) return;
        vendorId = getIntent().getLongExtra("vendorId", -1);
        title(getIntent().getStringExtra("vendorName"));
        text("Tap an item to add it to your cart.");

        ListView list = new ListView(this);
        final ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels);
        list.setAdapter(adapter);
        root.addView(list, new android.widget.LinearLayout.LayoutParams(-1, dp(300)));
        list.setOnItemClickListener((p, v, pos, id) -> {
            long pid = products.get(pos).optLong("id");
            cart.put(pid, cart.containsKey(pid) ? cart.get(pid) + 1 : 1);
            renderCart();
        });

        cartView = text("Cart is empty");
        final EditText address = field("Delivery address");
        button("Clear cart", v -> { cart.clear(); renderCart(); });
        button("Place order", v -> placeOrder(address.getText().toString()));

        Api.call(this, "GET", "/api/vendors/" + vendorId + "/products", null, new Api.Callback() {
            @Override public void ok(Object json) {
                JSONArray a = (JSONArray) json;
                for (int i = 0; i < a.length(); i++) {
                    JSONObject p = a.optJSONObject(i);
                    products.add(p);
                    labels.add(p.optString("name") + "  —  " + money(p.optDouble("price")));
                }
                adapter.notifyDataSetChanged();
            }
            @Override public void fail(String m) { toast(m); }
        });
    }

    private void renderCart() {
        if (cart.isEmpty()) { cartView.setText("Cart is empty"); return; }
        StringBuilder sb = new StringBuilder();
        double sub = 0;
        for (JSONObject p : products) {
            Integer q = cart.get(p.optLong("id"));
            if (q == null) continue;
            sub += p.optDouble("price") * q;
            sb.append(p.optString("name")).append(" × ").append(q).append('\n');
        }
        sb.append("Subtotal ").append(money(sub)).append(" + ").append(money(DELIVERY_FEE)).append(" delivery");
        cartView.setText(sb.toString());
    }

    private void placeOrder(String address) {
        if (cart.isEmpty()) { toast("Your cart is empty"); return; }
        try {
            JSONArray items = new JSONArray();
            for (Map.Entry<Long, Integer> e : cart.entrySet())
                items.put(new JSONObject().put("productId", e.getKey()).put("qty", e.getValue()));
            JSONObject body = new JSONObject().put("vendorId", vendorId).put("address", address).put("items", items);
            Api.call(this, "POST", "/api/orders", body, new Api.Callback() {
                @Override public void ok(Object json) {
                    JSONObject o = (JSONObject) json;
                    toast("Order #" + o.optLong("id") + " placed · " + money(o.optDouble("total")));
                    startActivity(new android.content.Intent(MenuActivity.this, OrdersActivity.class));
                    finish();
                }
                @Override public void fail(String m) { toast(m); }
            });
        } catch (Exception e) { toast(e.getMessage()); }
    }
}
