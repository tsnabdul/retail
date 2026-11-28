package com.aone.app;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import org.json.JSONException;
import org.json.JSONObject;

public class LoginActivity extends BaseActivity {
    private boolean registering = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Api.token(this) != null) { go(); return; }

        title("Aone");
        text("Food, groceries, rides and intercity travel.");
        final EditText name = field("Name");
        name.setVisibility(android.view.View.GONE);
        final EditText phone = field("Phone number", InputType.TYPE_CLASS_PHONE);
        final EditText pass = field("Password (6+ characters)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        final Button go = button("Log in", null);
        final Button toggle = button("New here? Create an account", null);

        toggle.setOnClickListener(v -> {
            registering = !registering;
            name.setVisibility(registering ? android.view.View.VISIBLE : android.view.View.GONE);
            go.setText(registering ? "Create account" : "Log in");
            toggle.setText(registering ? "Have an account? Log in" : "New here? Create an account");
        });

        go.setOnClickListener(v -> {
            try {
                JSONObject body = new JSONObject().put("phone", phone.getText().toString())
                        .put("password", pass.getText().toString());
                if (registering) body.put("name", name.getText().toString());
                go.setEnabled(false);
                Api.call(this, "POST", registering ? "/api/auth/register" : "/api/auth/login", body, new Api.Callback() {
                    @Override public void ok(Object json) {
                        JSONObject r = (JSONObject) json;
                        Api.saveLogin(LoginActivity.this, r.optString("token"),
                                r.optJSONObject("user") != null ? r.optJSONObject("user").optString("name") : "");
                        go();
                    }
                    @Override public void fail(String m) { go.setEnabled(true); toast(m); }
                });
            } catch (JSONException e) { toast(e.getMessage()); }
        });
    }

    private void go() {
        startActivity(new Intent(this, HomeActivity.class));
        finish();
    }
}
