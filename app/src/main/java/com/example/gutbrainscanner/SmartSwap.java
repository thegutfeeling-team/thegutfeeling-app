package com.example.gutbrainscanner;

import android.content.Context;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Smart Swap: a better choice for a food that isn't great for your gut. Data: assets/swaps.json. */
public final class SmartSwap {

    /** One suggestion: swap {@code from} for {@code to}, because {@code why}. */
    public static final class Swap {
        public String from, to, why, check;
        public FoodAnalyzer.Report checked; // the swap run through the analyzer, to show its verdict
    }

    private final JSONObject data;

    private SmartSwap(JSONObject data) {
        this.data = data;
    }

    public static SmartSwap load(Context c) {
        try {
            return new SmartSwap(new JSONObject(Survey.readAsset(c, "swaps.json")));
        } catch (Exception e) {
            return null;
        }
    }

    /** Up to 3 swaps for the foods in a report (only for foods that aren't already good). */
    public List<Swap> suggest(FoodAnalyzer.Report r, FoodAnalyzer analyzer) {
        List<Swap> out = new ArrayList<>();
        if (r == null || !r.recognized) return out;
        JSONObject byFood = data.optJSONObject("byFood");
        JSONObject byTag = data.optJSONObject("byTag");
        Set<String> used = new LinkedHashSet<>();
        for (String food : r.matchedFoods) {
            JSONObject s = byFood == null ? null : byFood.optJSONObject(food);
            if (s == null || used.contains(s.optString("to"))) continue;
            out.add(make(food, s, analyzer));
            used.add(s.optString("to"));
            if (out.size() >= 3) return out;
        }
        // Nothing for the named foods (e.g. a scanned product): fall back on what's in it
        if (out.isEmpty() && r.level() < 1) {
            String[] order = {"sweetener", "added_sugar", "fried", "processed", "refined_grain"};
            for (String tag : order) {
                if (!r.tags.contains(tag)) continue;
                JSONObject s = byTag == null ? null : byTag.optJSONObject(tag);
                if (s == null) continue;
                out.add(make(r.name, s, analyzer));
                break;
            }
        }
        return out;
    }

    private static Swap make(String from, JSONObject s, FoodAnalyzer analyzer) {
        Swap w = new Swap();
        w.from = from;
        w.to = s.optString("to");
        w.why = s.optString("why");
        w.check = s.optString("check");
        if (analyzer != null && !w.check.isEmpty()) w.checked = analyzer.analyzeName(w.check);
        return w;
    }
}
