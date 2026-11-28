package com.aone.app;

import android.os.Bundle;
import android.text.InputType;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import org.json.JSONObject;

public class RideActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (!requireLogin()) return;
        title("Book a ride");
        final EditText pickup = field("Pickup location");
        final EditText dropoff = field("Drop location");
        final EditText km = field("Distance (km)", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        final Spinner vehicle = new Spinner(this);
        vehicle.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"BIKE", "AUTO", "CAR"}));
        root.addView(vehicle);
        final TextView fare = text("");
        fare.setTextSize(24);

        button("Get fare", v -> {
            try {
                JSONObject body = new JSONObject().put("distanceKm", Double.parseDouble(km.getText().toString()))
                        .put("vehicle", vehicle.getSelectedItem().toString());
                Api.call(this, "POST", "/api/rides/estimate", body, new Api.Callback() {
                    @Override public void ok(Object json) { fare.setText(money(((JSONObject) json).optDouble("fare"))); }
                    @Override public void fail(String m) { toast(m); }
                });
            } catch (Exception e) { toast("Enter a distance in km"); }
        });

        button("Book ride", v -> {
            try {
                JSONObject body = new JSONObject().put("pickup", pickup.getText().toString())
                        .put("dropoff", dropoff.getText().toString())
                        .put("distanceKm", Double.parseDouble(km.getText().toString()))
                        .put("vehicle", vehicle.getSelectedItem().toString());
                Api.call(this, "POST", "/api/rides", body, new Api.Callback() {
                    @Override public void ok(Object json) {
                        JSONObject r = (JSONObject) json;
                        toast("Ride #" + r.optLong("id") + " requested · " + money(r.optDouble("fare")));
                        startActivity(new android.content.Intent(RideActivity.this, OrdersActivity.class));
                        finish();
                    }
                    @Override public void fail(String m) { toast(m); }
                });
            } catch (Exception e) { toast("Enter a distance in km"); }
        });
    }
}
