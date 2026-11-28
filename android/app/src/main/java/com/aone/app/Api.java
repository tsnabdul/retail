package com.aone.app;

import android.app.Activity;
import android.content.SharedPreferences;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;
import org.json.JSONTokener;

/** Tiny REST client + token storage for the Aone backend. */
public final class Api {
    /** 10.0.2.2 is the host machine as seen from the Android emulator. Use your PC's LAN IP on a real phone. */
    public static final String BASE_URL = "http://10.0.2.2:8080";

    public interface Callback {
        void ok(Object json); // JSONObject or JSONArray
        void fail(String message);
    }

    private Api() {}

    private static SharedPreferences prefs(Activity a) {
        return a.getSharedPreferences("aone", Activity.MODE_PRIVATE);
    }

    public static String token(Activity a) { return prefs(a).getString("token", null); }
    public static String userName(Activity a) { return prefs(a).getString("name", ""); }

    public static void saveLogin(Activity a, String token, String name) {
        prefs(a).edit().putString("token", token).putString("name", name).apply();
    }

    public static void logout(Activity a) { prefs(a).edit().clear().apply(); }

    /** Runs the request on a background thread and delivers the result on the UI thread. */
    public static void call(final Activity act, final String method, final String path,
                            final JSONObject body, final Callback cb) {
        final String token = token(act);
        new Thread(() -> {
            Object result = null;
            String error = null;
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(BASE_URL + path).openConnection();
                c.setRequestMethod(method);
                c.setConnectTimeout(10000);
                c.setReadTimeout(15000);
                c.setRequestProperty("Content-Type", "application/json");
                if (token != null) c.setRequestProperty("Authorization", "Bearer " + token);
                if (body != null) {
                    c.setDoOutput(true);
                    try (OutputStream o = c.getOutputStream()) {
                        o.write(body.toString().getBytes(StandardCharsets.UTF_8));
                    }
                }
                int code = c.getResponseCode();
                InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
                String text = is == null ? "" : read(is);
                Object parsed = text.isEmpty() ? null : new JSONTokener(text).nextValue();
                if (code >= 400) {
                    error = parsed instanceof JSONObject ? ((JSONObject) parsed).optString("error", "Error " + code)
                                                         : "Error " + code;
                    if (code == 401) logout(act); // expired token: force a fresh login next time
                } else {
                    result = parsed;
                }
            } catch (Exception e) {
                error = "Network error: " + e.getMessage();
            }
            final Object r = result;
            final String err = error;
            act.runOnUiThread(() -> {
                if (act.isFinishing()) return;
                if (err != null) cb.fail(err); else cb.ok(r);
            });
        }).start();
    }

    private static String read(InputStream is) throws Exception {
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line).append('\n');
            return sb.toString();
        }
    }
}
