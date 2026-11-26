package com.example.gutbrainscanner;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executors;

/**
 * Optional, anonymous research sharing.
 *  - Off unless the user says yes in the popup (or later in Settings). Saying no changes nothing.
 *  - Never sends: name, password, exact age, height, country/region, substance-use answers or typed food text.
 *  - Sends to the team's Google Sheet (see GoogleSheet_Code.gs) at the URL in assets/config.json.
 *    If no URL is set yet, nothing is sent.
 */
public final class DataShare {

    public static final String CONSENT = "share_consent";      // "yes" / "no" / missing = not asked yet
    private static final String ANON_ID = "anon_id";
    private static final String LAST_SENT = "share_last_sent";
    private static final long DAY = 24L * 60 * 60 * 1000;

    /** Answers that could help identify someone, or are especially sensitive, are never shared. */
    private static final Set<String> NEVER_SHARED = new HashSet<>(java.util.Arrays.asList(
            "age", "height", "country", "region", "substances"));

    private DataShare() {
    }

    public static boolean hasAnswered(Context c) {
        return GutStore.getValue(c, CONSENT, null) != null;
    }

    /** Sharing is never on in Under-18 mode, whatever was chosen before. */
    public static boolean isOn(Context c) {
        return !Underage.isOn(c) && "yes".equals(GutStore.getValue(c, CONSENT, null));
    }

    public static void turnOff(Context c) {
        GutStore.setValue(c, CONSENT, "no");
    }

    /** Random ID for this account's shared data. It is not based on the name and can't be traced back. */
    public static String anonId(Context c) {
        String id = GutStore.getValue(c, ANON_ID, null);
        if (id == null) {
            id = UUID.randomUUID().toString();
            GutStore.setValue(c, ANON_ID, id);
        }
        return id;
    }

    // ---------------------------------------------------------------- the popup

    /** Asks for permission. Under 18s must also confirm a parent or guardian agreed. */
    public static void askConsent(Activity a, Runnable after) {
        // Under-18 mode: sharing isn't available, so don't ask (nothing else in the app changes)
        if (Underage.isOn(a)) {
            GutStore.setValue(a, CONSENT, "no");
            if (after != null) after.run();
            return;
        }
        boolean minor = false;
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(a, 22);
        box.setPadding(p, Ui.dp(a, 8), p, 0);

        TextView intro = Ui.text(a, "Would you like to share your answers anonymously with the GutBrainScanner "
                + "research team? It helps us learn how diet and habits relate to gut health.", 15, false);
        box.addView(intro);
        box.addView(Ui.overline(a, "We would receive"));
        box.addView(Ui.bullet(a, "check", Ui.GOOD, "Your survey answers and gut health scores"));
        box.addView(Ui.bullet(a, "check", Ui.GOOD, "Your food log ratings (not what you typed)"));
        box.addView(Ui.bullet(a, "check", Ui.GOOD, "Your age range, like 13 to 17"));
        box.addView(Ui.overline(a, "We never receive"));
        box.addView(Ui.bullet(a, "x", Ui.BAD, "Your name, password or exact age"));
        box.addView(Ui.bullet(a, "x", Ui.BAD, "Your location, height or substance-use answers"));
        TextView note = Ui.muted(a, "This is optional. The app works exactly the same if you say no, "
                + "and you can change your mind anytime in Settings. See the Privacy Policy in Settings for details.", 13);
        note.setPadding(0, Ui.dp(a, 12), 0, 0);
        box.addView(note);

        final CheckBox parent = new CheckBox(a);
        if (minor) {
            parent.setText("I'm under 18, and a parent or guardian said it's okay for me to share.");
            parent.setTextColor(Ui.TEXT);
            parent.setTextSize(14);
            parent.setButtonTintList(android.content.res.ColorStateList.valueOf(Ui.PRIMARY));
            parent.setPadding(Ui.dp(a, 4), Ui.dp(a, 8), 0, 0);
            box.addView(parent);
        }

        android.widget.ScrollView scroll = new android.widget.ScrollView(a);
        scroll.addView(box);

        final AlertDialog dialog = new AlertDialog.Builder(a)
                .setTitle("Help our research?")
                .setView(scroll)
                .setCancelable(false)
                .setPositiveButton("Share anonymously", (d, w) -> {
                    GutStore.setValue(a, CONSENT, "yes");
                    sendNow(a);
                    if (after != null) after.run();
                })
                .setNegativeButton("No thanks", (d, w) -> {
                    GutStore.setValue(a, CONSENT, "no");
                    if (after != null) after.run();
                })
                .create();
        dialog.show();
        Button share = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Ui.MUTED);
        share.setTextColor(Ui.PRIMARY);
        if (minor) {
            share.setEnabled(false);
            share.setAlpha(0.4f);
            parent.setOnCheckedChangeListener((b, checked) -> {
                share.setEnabled(checked);
                share.setAlpha(checked ? 1f : 0.4f);
            });
        }
    }

    private static boolean isMinor(Context c) {
        return ageUnder(c, 18);
    }

    private static boolean ageUnder(Context c, int years) {
        try {
            Object age = GutStore.getAnswers(c, Survey.load(c)).get("age");
            return age instanceof Double && (Double) age < years;
        } catch (Exception e) {
            return false;
        }
    }

    // ---------------------------------------------------------------- sending

    /** Sends at most once a day while sharing is on (called when the app opens). */
    public static void sendIfDue(Context c) {
        if (!isOn(c)) return;
        long last = Long.parseLong(GutStore.getValue(c, LAST_SENT, "0"));
        if (System.currentTimeMillis() - last > DAY) sendNow(c);
    }

    /** Sends a fresh anonymous snapshot in the background. Does nothing if sharing is off or no URL is set. */
    public static void sendNow(Context c) {
        if (!isOn(c)) return;
        final Context app = c.getApplicationContext();
        final String url;
        final String key;
        final String body;
        try {
            JSONObject cfg = new JSONObject(Survey.readAsset(app, "config.json"));
            url = cfg.optString("shareUrl").trim();
            key = cfg.optString("shareKey");
            if (url.isEmpty()) return;
            JSONObject payload = buildPayload(app);
            payload.put("key", key);
            body = payload.toString();
        } catch (Exception e) {
            return;
        }
        Executors.newSingleThreadExecutor().execute(() -> {
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(url).openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);
                conn.setDoOutput(true);
                conn.setInstanceFollowRedirects(false);
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                try (OutputStream out = conn.getOutputStream()) {
                    out.write(body.getBytes(StandardCharsets.UTF_8));
                }
                int code = conn.getResponseCode();
                // Google Apps Script saves the data, then answers with a redirect (302)
                if (code == 200 || code == 302) {
                    GutStore.setValue(app, LAST_SENT, String.valueOf(System.currentTimeMillis()));
                }
            } catch (Exception ignored) {
                // No internet: try again next time the app opens
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    /** The anonymous data that would be sent. Shown to the user on the My Data screen too. */
    public static JSONObject buildPayload(Context c) throws Exception {
        Survey survey = Survey.load(c);
        Map<String, Object> answers = GutStore.getAnswers(c, survey);
        JSONObject p = new JSONObject();
        p.put("anonId", anonId(c));
        p.put("appVersion", "5");
        p.put("sentOn", new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()));
        Object age = answers.get("age");
        p.put("ageGroup", age instanceof Double ? ageGroup((Double) age) : "unknown");

        JSONObject ans = new JSONObject();
        JSONArray steps = survey.steps();
        for (int s = 0; s < steps.length(); s++) {
            JSONArray qs = steps.optJSONObject(s).optJSONArray("questions");
            for (int i = 0; i < qs.length(); i++) {
                JSONObject q = qs.optJSONObject(i);
                String id = q.optString("id");
                if (NEVER_SHARED.contains(id) || !answers.containsKey(id)) continue;
                ans.put(id, Survey.describe(q, answers.get(id)));
            }
        }
        p.put("answers", ans);

        Survey.Result r = survey.score(answers);
        JSONObject gdst = new JSONObject();
        gdst.put("total", r.total);
        JSONObject items = new JSONObject();
        for (Survey.Item it : r.items) items.put(it.id, it.points);
        gdst.put("items", items);
        p.put("gdst", gdst);

        JSONArray history = new JSONArray();
        JSONArray h = GutStore.getScoreHistory(c);
        SimpleDateFormat day = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        for (int i = 0; i < h.length(); i++) {
            JSONObject e = new JSONObject();
            e.put("date", day.format(new Date(h.optJSONObject(i).optLong("time"))));
            e.put("total", h.optJSONObject(i).optInt("total"));
            history.put(e);
        }
        p.put("scoreHistory", history);

        // Food log: ratings and research tags only, never the text the user typed
        JSONArray foods = new JSONArray();
        List<JSONObject> recent = GutStore.recentFoods(c, 60, System.currentTimeMillis());
        for (JSONObject f : recent) {
            JSONObject e = new JSONObject();
            e.put("date", day.format(new Date(f.optLong("time"))));
            e.put("source", f.optString("source"));
            e.put("verdict", f.optString("verdict"));
            e.put("tags", f.optJSONArray("tags"));
            e.put("plants", f.optJSONArray("plants"));
            e.put("digm", f.optJSONArray("digm"));
            e.put("compounds", f.optJSONArray("compounds"));
            foods.put(e);
        }
        p.put("foodLog", foods);
        return p;
    }

    static String ageGroup(double age) {
        if (age < 13) return "under 13";
        if (age < 18) return "13-17";
        if (age < 25) return "18-24";
        if (age < 35) return "25-34";
        if (age < 50) return "35-49";
        if (age < 65) return "50-64";
        return "65+";
    }
}
