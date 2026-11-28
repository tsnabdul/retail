package com.aone.app;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** Shared helpers so each screen can build its UI in a few lines (no XML layouts). */
public abstract class BaseActivity extends Activity {
    protected LinearLayout root;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(16), dp(16), dp(16));
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.addView(root);
        setContentView(sv);
    }

    protected int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    protected void toast(String m) { Toast.makeText(this, m, Toast.LENGTH_LONG).show(); }

    protected TextView title(String t) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(22);
        v.setPadding(0, 0, 0, dp(12));
        root.addView(v);
        return v;
    }

    protected TextView text(String t) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(15);
        v.setPadding(0, dp(4), 0, dp(4));
        root.addView(v);
        return v;
    }

    protected EditText field(String hint) { return field(hint, InputType.TYPE_CLASS_TEXT); }

    protected EditText field(String hint, int inputType) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setInputType(inputType);
        e.setSingleLine(true);
        root.addView(e);
        return e;
    }

    protected Button button(String label, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(label);
        b.setOnClickListener(l);
        root.addView(b);
        return b;
    }

    protected boolean requireLogin() {
        if (Api.token(this) != null) return true;
        startActivity(new android.content.Intent(this, LoginActivity.class));
        finish();
        return false;
    }

    protected static String money(double v) { return String.format(java.util.Locale.US, "₹%.2f", v); }

    protected static String pretty(String status) { return status == null ? "" : status.replace('_', ' '); }
}
