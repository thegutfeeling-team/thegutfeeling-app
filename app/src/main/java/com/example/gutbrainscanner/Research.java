package com.example.gutbrainscanner;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.net.HttpURLConnection;
import java.net.URL;

/**
 * The research feed from the team's Google Sheet (server/Code.gs): studies the team approved
 * ("verified") and new ones found on PubMed that nobody has reviewed yet. Cached on the phone.
 */
public final class Research {

    private static final String PREFS = "gut_settings";
    private static final String KEY = "research_cache";
    private static final String KEY_TIME = "research_time";
    private static final long MAX_AGE = 12L * 3600 * 1000;

    private Research() {
    }

    /** The last downloaded feed, or null if there isn't one yet. */
    public static JSONObject cached(Context c) {
        try {
            String s = prefs(c).getString(KEY, null);
            return s == null ? null : new JSONObject(s);
        } catch (Exception e) {
            return null;
        }
    }

    public static long cachedAt(Context c) {
        return prefs(c).getLong(KEY_TIME, 0);
    }

    public static boolean stale(Context c) {
        return System.currentTimeMillis() - cachedAt(c) > MAX_AGE;
    }

    /** Downloads the feed (call from a background thread). Returns it, and caches it. */
    public static JSONObject download(Context c) throws Exception {
        JSONObject cfg = new JSONObject(Survey.readAsset(c, "config.json"));
        String base = cfg.optString("shareUrl").trim();
        if (base.isEmpty()) throw new IllegalStateException("No research link in config.json");
        URL url = new URL(base + (base.contains("?") ? "&" : "?") + "action=research");
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setInstanceFollowRedirects(true); // Google sends the answer from a second address
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(20000);
        try {
            int code = conn.getResponseCode();
            if (code >= 300 && code < 400) {
                String next = conn.getHeaderField("Location");
                conn.disconnect();
                conn = (HttpURLConnection) new URL(next).openConnection();
                code = conn.getResponseCode();
            }
            if (code != 200) throw new Exception("The research sheet returned " + code);
            JSONObject feed = new JSONObject(OpenFoodFacts.read(conn.getInputStream()));
            if (!feed.optBoolean("ok")) throw new Exception("The research sheet sent an error");
            prefs(c).edit().putString(KEY, feed.toString()).putLong(KEY_TIME, System.currentTimeMillis()).apply();
            return feed;
        } finally {
            conn.disconnect();
        }
    }

    /** A verified study's takeaway in the app's language (falls back to English). */
    public static String takeaway(JSONObject study) {
        JSONObject t = study.optJSONObject("takeaway");
        if (t == null) return "";
        String s = t.optString(L.code(), "");
        return s.isEmpty() ? t.optString("en", "") : s;
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
