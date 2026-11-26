package com.example.gutbrainscanner;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Additive Decoder: finds specific additives in an ingredient list (or Open Food Facts additive
 * codes like "en:e466") and explains what research says about each one. Data: assets/additives.json.
 */
public final class Additives {

    private final JSONObject data;

    private Additives(JSONObject data) {
        this.data = data;
    }

    public static Additives load(Context c) {
        try {
            return new Additives(new JSONObject(Survey.readAsset(c, "additives.json")));
        } catch (Exception e) {
            return null;
        }
    }

    /** Every additive found, each only once. */
    public List<JSONObject> find(String ingredients, JSONArray codes) {
        List<JSONObject> out = new ArrayList<>();
        String text = " " + (ingredients == null ? "" : ingredients.toLowerCase(Locale.US)) + " ";
        StringBuilder codeText = new StringBuilder(" ");
        for (int i = 0; codes != null && i < codes.length(); i++) {
            String code = codes.optString(i).toLowerCase(Locale.US);
            int colon = code.indexOf(':');
            if (colon >= 0) code = code.substring(colon + 1);
            codeText.append(code).append(' ');
        }
        String all = text + codeText;
        JSONArray list = data.optJSONArray("additives");
        for (int i = 0; list != null && i < list.length(); i++) {
            JSONObject a = list.optJSONObject(i);
            JSONArray match = a.optJSONArray("match");
            for (int j = 0; match != null && j < match.length(); j++) {
                String m = match.optString(j).toLowerCase(Locale.US);
                boolean code = m.matches("e\\d{3}[a-z]?");
                boolean hit = code
                        ? all.matches("(?s).*(^|[^a-z0-9])" + m + "([^0-9]|$).*")
                        : all.contains(m);
                if (hit) {
                    out.add(a);
                    break;
                }
            }
        }
        return out;
    }

    /** "Limit this", "Worth watching" or "Low concern". */
    public String levelLabel(String level) {
        JSONObject l = data.optJSONObject("levels");
        return l == null ? level : l.optString(level, level);
    }

    public static int levelColor(String level) {
        if ("concern".equals(level)) return Ui.BAD;
        if ("watch".equals(level)) return Ui.OKAY;
        return Ui.GOOD;
    }
}
