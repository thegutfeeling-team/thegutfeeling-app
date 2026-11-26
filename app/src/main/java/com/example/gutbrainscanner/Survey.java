package com.example.gutbrainscanner;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Loads assets/survey.json and turns a set of answers into a GDST score (0-89).
 *
 * Answers are stored in a Map keyed by question id:
 *   single-choice -> Integer (index of the chosen option)
 *   multi-select  -> Set<Integer> (indexes of checked options)
 *   number        -> Double
 *   text          -> String
 */
public class Survey {

    public final JSONObject root;

    public Survey(JSONObject root) {
        this.root = root;
    }

    public static Survey load(Context context) throws IOException, JSONException {
        return new Survey(new JSONObject(readAsset(context, "survey.json")));
    }

    public static String readAsset(Context context, String fileName) throws IOException {
        try (InputStream in = context.getAssets().open(fileName)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int n;
            while ((n = in.read(buffer)) != -1) {
                out.write(buffer, 0, n);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    public JSONArray steps() {
        return root.optJSONArray("steps");
    }

    /** One of the 25 GDST items and how many points the user earned on it. */
    public static class Item {
        public String id;
        public String name;
        public String goodName; // positive wording, e.g. "Not smoking" instead of "Smoking"
        public int points;
        public int max;
        public String tip;
        public boolean fixed; // true for things the user can't change (age, birth history, conditions)
    }

    public static class Result {
        public int total;
        public int max;
        public List<Item> items = new ArrayList<>();

        public JSONObject toJson() throws JSONException {
            JSONObject o = new JSONObject();
            o.put("total", total);
            o.put("max", max);
            JSONArray arr = new JSONArray();
            for (Item it : items) {
                JSONObject j = new JSONObject();
                j.put("id", it.id);
                j.put("name", it.name);
                j.put("goodName", it.goodName);
                j.put("points", it.points);
                j.put("max", it.max);
                j.put("tip", it.tip);
                j.put("fixed", it.fixed);
                arr.put(j);
            }
            o.put("items", arr);
            return o;
        }

        public static Result fromJson(JSONObject o) {
            Result r = new Result();
            r.total = o.optInt("total");
            r.max = o.optInt("max", 89);
            JSONArray arr = o.optJSONArray("items");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject j = arr.optJSONObject(i);
                    Item it = new Item();
                    it.id = j.optString("id");
                    it.name = j.optString("name");
                    it.goodName = j.optString("goodName", it.name);
                    it.points = j.optInt("points");
                    it.max = j.optInt("max");
                    it.tip = j.optString("tip");
                    it.fixed = j.optBoolean("fixed");
                    r.items.add(it);
                }
            }
            return r;
        }
    }

    public Result score(Map<String, Object> answers) {
        Result result = new Result();
        JSONObject names = root.optJSONObject("gdstNames");
        goodNames = root.optJSONObject("gdstGoodNames");
        Set<String> fixed = new HashSet<>();
        JSONArray fixedArr = root.optJSONArray("fixedItems");
        if (fixedArr != null) {
            for (int i = 0; i < fixedArr.length(); i++) fixed.add(fixedArr.optString(i));
        }
        Set<String> conditionKeys = new HashSet<>();

        JSONArray steps = steps();
        for (int s = 0; s < steps.length(); s++) {
            JSONArray questions = steps.optJSONObject(s).optJSONArray("questions");
            for (int q = 0; q < questions.length(); q++) {
                JSONObject question = questions.optJSONObject(q);
                String qid = question.optString("id");
                String type = question.optString("type");
                Object answer = answers.get(qid);
                JSONArray options = question.optJSONArray("options");

                // Questions that map straight to one GDST item
                if (question.has("gdst")) {
                    Item item = new Item();
                    item.id = question.optString("gdst");
                    item.tip = question.optString("tip");
                    if (type.equals("single")) {
                        for (int i = 0; i < options.length(); i++) {
                            item.max = Math.max(item.max, options.optJSONObject(i).optInt("points"));
                        }
                        if (answer instanceof Integer) {
                            item.points = options.optJSONObject((Integer) answer).optInt("points");
                        }
                    } else if (type.equals("number")) {
                        // Ranges are listed from lowest to highest "min"; the last one the
                        // answer reaches wins, so values between ranges (e.g. 1.2) still score.
                        JSONArray ranges = question.optJSONArray("pointRanges");
                        for (int i = 0; i < ranges.length(); i++) {
                            JSONObject r = ranges.optJSONObject(i);
                            item.max = Math.max(item.max, r.optInt("points"));
                            if (answer instanceof Double && (Double) answer >= r.optDouble("min")) {
                                item.points = r.optInt("points");
                            }
                        }
                    }
                    addItem(result, item, names, fixed);
                }

                // Multi-select options can carry their own GDST item or count as a condition
                if (type.equals("multi") && options != null) {
                    Set<?> checked = answer instanceof Set ? (Set<?>) answer : new HashSet<>();
                    for (int i = 0; i < options.length(); i++) {
                        JSONObject opt = options.optJSONObject(i);
                        boolean isChecked = checked.contains(i);
                        JSONObject flag = opt.optJSONObject("gdstFlag");
                        if (flag != null) {
                            Item item = new Item();
                            item.id = flag.optString("item");
                            item.tip = flag.optString("tip");
                            item.points = isChecked ? flag.optInt("checked") : flag.optInt("unchecked");
                            item.max = Math.max(flag.optInt("checked"), flag.optInt("unchecked"));
                            addItem(result, item, names, fixed);
                        }
                        if (isChecked && opt.has("condition")) {
                            conditionKeys.add(opt.optString("condition"));
                        }
                    }
                }
            }
        }

        // GDST item s3q5: number of listed conditions -> points
        JSONArray byCount = root.optJSONArray("conditionPointsByCount");
        Item cond = new Item();
        cond.id = root.optString("conditionCountItem", "s3q5");
        cond.tip = root.optString("conditionTip");
        cond.max = byCount.optInt(0);
        cond.points = byCount.optInt(Math.min(conditionKeys.size(), byCount.length() - 1));
        addItem(result, cond, names, fixed);

        return result;
    }

    private JSONObject goodNames;

    private void addItem(Result result, Item item, JSONObject names, Set<String> fixed) {
        item.name = names != null ? names.optString(item.id, item.id) : item.id;
        item.goodName = goodNames != null ? goodNames.optString(item.id, item.name) : item.name;
        item.fixed = fixed.contains(item.id);
        result.items.add(item);
        result.total += item.points;
        result.max += item.max;
    }

    /** Human-readable answer for one question, e.g. "Often" or "Cannabis, Opioids". Empty if unanswered. */
    public static String describe(JSONObject q, Object answer) {
        if (answer == null) return "";
        JSONArray opts = q.optJSONArray("options");
        switch (q.optString("type")) {
            case "single":
                if (answer instanceof Integer && opts != null) {
                    JSONObject o = opts.optJSONObject((Integer) answer);
                    return o == null ? "" : o.optString("label");
                }
                return "";
            case "multi":
                if (answer instanceof Set && opts != null) {
                    List<String> labels = new ArrayList<>();
                    for (int i = 0; i < opts.length(); i++) {
                        if (((Set<?>) answer).contains(i)) labels.add(opts.optJSONObject(i).optString("label"));
                    }
                    return String.join(", ", labels);
                }
                return "";
            case "number":
                if (answer instanceof Double) {
                    double d = (Double) answer;
                    String n = d == Math.floor(d) ? String.valueOf((long) d) : String.valueOf(d);
                    return q.has("unit") ? n + " " + q.optString("unit") : n;
                }
                return "";
            case "height":
                if (answer instanceof Double) return Math.round((Double) answer) + " cm";
                return "";
            default:
                return String.valueOf(answer);
        }
    }

    /** Category label and color for a score, from the "categories" list in survey.json. */
    public JSONObject categoryFor(int score) {
        JSONArray cats = root.optJSONArray("categories");
        for (int i = 0; i < cats.length(); i++) {
            JSONObject c = cats.optJSONObject(i);
            if (score >= c.optInt("min") && score <= c.optInt("max")) return c;
        }
        return cats.optJSONObject(cats.length() - 1);
    }
}
