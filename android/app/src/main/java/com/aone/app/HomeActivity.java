package com.aone.app;

import android.content.Intent;
import android.os.Bundle;

public class HomeActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (!requireLogin()) return;

        title("Hi, " + Api.userName(this));
        button("Order food, groceries & shops", v -> startActivity(new Intent(this, VendorsActivity.class)));
        button("Book a ride", v -> startActivity(new Intent(this, RideActivity.class)));
        button("Intercity travel", v -> startActivity(new Intent(this, TripsActivity.class)));
        button("My orders & tracking", v -> startActivity(new Intent(this, OrdersActivity.class)));
        button("Log out", v -> {
            Api.logout(this);
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
    }
}
