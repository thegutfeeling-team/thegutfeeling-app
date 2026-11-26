package com.example.gutbrainscanner;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Everything the app saves on the phone for the signed-in account: survey answers, score,
 * score history, food log and settings like research-sharing consent.
 */
public final class GutStore {

    private static final String KEY_RESULT = "result";
    private static final String KEY_ANSWERS = "answers";
    private static final String KEY_HISTORY = "score_history";
    private static final String KEY_FOODS = "food_log";

    private GutStore() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(Accounts.storageName(c), Context.MODE_PRIVATE);
    }

    public static boolean hasResult(Context c) {
        return prefs(c).contains(KEY_RESULT);
    }

    // ------------------------------------------------------------- survey

    /** Saves the newest result and answers, and adds the score to the history. */
    public static void saveSurvey(Context c, Survey.Result result, Map<String, Object> answers, boolean isUpdate)
            throws JSONException {
        JSONArray history = getScoreHistory(c);
        JSONObject entry = new JSONObject();
        entry.put("time", System.currentTimeMillis());
        entry.put("total", result.total);
        entry.put("type", isUpdate ? "update" : "survey");
        history.put(entry);
        prefs(c).edit()
                .putString(KEY_RESULT, result.toJson().toString())
                .putString(KEY_ANSWERS, answersToJson(answers).toString())
                .putString(KEY_HISTORY, history.toString())
                .apply();
    }

    public static Survey.Result getResult(Context c) {
        try {
            String s = prefs(c).getString(KEY_RESULT, null);
            return s == null ? null : Survey.Result.fromJson(new JSONObject(s));
        } catch (JSONException e) {
            return null;
        }
    }

    public static JSONArray getScoreHistory(Context c) {
        try {
            return new JSONArray(prefs(c).getString(KEY_HISTORY, "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    /** Loads saved answers back into the same types the survey screen uses. */
    public static Map<String, Object> getAnswers(Context c, Survey survey) {
        Map<String, Object> answers = new java.util.HashMap<>();
        try {
            JSONObject saved = new JSONObject(prefs(c).getString(KEY_ANSWERS, "{}"));
            JSONArray steps = survey.steps();
            for (int s = 0; s < steps.length(); s++) {
                JSONArray qs = steps.optJSONObject(s).optJSONArray("questions");
                for (int i = 0; i < qs.length(); i++) {
                    JSONObject q = qs.optJSONObject(i);
                    String id = q.optString("id");
                    if (!saved.has(id)) continue;
                    switch (q.optString("type")) {
                        case "single":
                            answers.put(id, saved.optInt(id));
                            break;
                        case "multi":
                            Set<Integer> set = new HashSet<>();
                            JSONArray arr = saved.optJSONArray(id);
                            for (int k = 0; arr != null && k < arr.length(); k++) set.add(arr.optInt(k));
                            answers.put(id, set);
                            break;
                        case "number":
                        case "height":
                            answers.put(id, saved.optDouble(id));
                            break;
                        default:
                            answers.put(id, saved.optString(id));
                    }
                }
            }
        } catch (JSONException ignored) {
        }
        return answers;
    }

    private static JSONObject answersToJson(Map<String, Object> answers) throws JSONException {
        JSONObject o = new JSONObject();
        for (Map.Entry<String, Object> e : answers.entrySet()) {
            Object v = e.getValue();
            if (v instanceof Set) {
                JSONArray arr = new JSONArray();
                for (Object x : (Set<?>) v) arr.put(x);
                o.put(e.getKey(), arr);
            } else {
                o.put(e.getKey(), v);
            }
        }
        return o;
    }

    // ------------------------------------------------------------- food log

    public static void addFood(Context c, JSONObject entry) {
        JSONArray log = getFoods(c);
        log.put(entry);
        prefs(c).edit().putString(KEY_FOODS, log.toString()).apply();
    }

    public static JSONArray getFoods(Context c) {
        try {
            return new JSONArray(prefs(c).getString(KEY_FOODS, "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    /** Foods logged within the last `days` days, newest first. */
    public static List<JSONObject> recentFoods(Context c, int days, long now) {
        JSONArray all = getFoods(c);
        long cutoff = now - days * 24L * 60 * 60 * 1000;
        List<JSONObject> out = new ArrayList<>();
        for (int i = all.length() - 1; i >= 0; i--) {
            JSONObject o = all.optJSONObject(i);
            if (o != null && o.optLong("time") >= cutoff) out.add(o);
        }
        return out;
    }

    public static void clearFoods(Context c) {
        prefs(c).edit().remove(KEY_FOODS).apply();
    }

    // ------------------------------------------------------------- small per-account values

    public static String getValue(Context c, String key, String def) {
        return prefs(c).getString(key, def);
    }

    public static void setValue(Context c, String key, String value) {
        prefs(c).edit().putString(key, value).apply();
    }

    /** Lets other code walk a JSONObject's keys without importing Iterator everywhere. */
    public static List<String> keys(JSONObject o) {
        List<String> out = new ArrayList<>();
        Iterator<String> it = o.keys();
        while (it.hasNext()) out.add(it.next());
        return out;
    }
}
