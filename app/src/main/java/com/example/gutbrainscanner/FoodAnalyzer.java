package com.example.gutbrainscanner;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns a typed food name, or the text read from a food label, into gut-health feedback.
 * All rules live in assets/foods.json so the team can edit them without touching code.
 */
public class FoodAnalyzer {

    /** The feedback for one food or meal. */
    public static class Report {
        public String name = "";
        public int score;                                  // sum of tag points
        public Set<String> tags = new LinkedHashSet<>();
        public List<String> matchedFoods = new ArrayList<>();
        public List<String> plants = new ArrayList<>();    // for the weekly plant count
        public List<String> good = new ArrayList<>();      // reasons it helps
        public List<String> bad = new ArrayList<>();       // reasons to go easy
        public List<String> personal = new ArrayList<>();  // tied to the user's survey results
        public List<String> labelFacts = new ArrayList<>(); // numbers read off the label
        public Set<String> digm = new LinkedHashSet<>();   // DI-GM components (Kase et al. 2024)
        public Set<String> compounds = new LinkedHashSet<>(); // gut-brain compounds named on specific foods (omega-3...)
        public boolean recognized;
        public List<JSONObject> additives = new ArrayList<>(); // Additive Decoder matches
        public int nova;               // processing level from Open Food Facts (1-4), 0 = unknown
        public String brand = "";
        public String dataSource = ""; // e.g. "Open Food Facts"
        public String barcode = "";

        public String verdict() {
            if (!recognized) return "Not sure about this one";
            if (score >= 2) return "Great for your gut";
            if (score >= 0) return "Okay for your gut";
            return "Go easy on this one";
        }

        /** 1 = good, 0 = okay, -1 = go easy */
        public int level() {
            if (score >= 2) return 1;
            return score >= 0 ? 0 : -1;
        }
    }

    private final JSONObject data;
    private final JSONObject tagInfo;
    private Additives additives;

    /** Turns on the Additive Decoder for labels and barcodes. */
    public void setAdditives(Additives a) {
        this.additives = a;
    }

    public FoodAnalyzer(JSONObject data) {
        this.data = data;
        this.tagInfo = data.optJSONObject("tags");
    }

    // ------------------------------------------------------------------ typed names

    /** "chicken, brown rice and broccoli" -> finds all three foods and combines them. */
    public Report analyzeName(String input) {
        Report r = new Report();
        String text = " " + normalize(input) + " ";
        r.name = input.trim();

        // Collect every alias, longest first, so "brown rice" wins over "rice".
        List<String[]> aliases = new ArrayList<>(); // {alias, foodIndex}
        JSONArray foods = data.optJSONArray("foods");
        for (int i = 0; i < foods.length(); i++) {
            JSONObject f = foods.optJSONObject(i);
            aliases.add(new String[]{normalize(f.optString("name")), String.valueOf(i)});
            JSONArray al = f.optJSONArray("aliases");
            for (int j = 0; j < al.length(); j++) {
                aliases.add(new String[]{normalize(al.optString(j)), String.valueOf(i)});
            }
        }
        aliases.sort((a, b) -> b[0].length() - a[0].length());

        Set<Integer> found = new LinkedHashSet<>();
        for (String[] a : aliases) {
            String needle = " " + a[0] + " ";
            int at = text.indexOf(needle);
            if (at >= 0) {
                found.add(Integer.parseInt(a[1]));
                // Blank out the match so "rice" can't match again inside "brown rice"
                text = text.substring(0, at) + " " + repeat('#', a[0].length()) + " " + text.substring(at + needle.length());
            }
        }

        for (int idx : found) {
            JSONObject f = foods.optJSONObject(idx);
            r.matchedFoods.add(f.optString("name"));
            JSONArray tags = f.optJSONArray("tags");
            boolean plant = false;
            for (int j = 0; j < tags.length(); j++) {
                String t = tags.optString(j);
                r.tags.add(t);
                if (t.equals("fruit_veg") || t.equals("legume_nut") || t.equals("whole_grain")) plant = true;
            }
            if (plant) r.plants.add(f.optString("name"));
            JSONArray dg = f.optJSONArray("digm");
            for (int j = 0; dg != null && j < dg.length(); j++) r.digm.add(dg.optString(j));
            JSONArray cp = f.optJSONArray("compounds");
            for (int j = 0; cp != null && j < cp.length(); j++) r.compounds.add(cp.optString(j));
        }
        r.recognized = !found.isEmpty();
        finish(r);
        return r;
    }

    // ------------------------------------------------------------------ label photos

    /** Reads Nutrition Facts numbers and the ingredient list from OCR text. */
    public Report analyzeLabel(String ocrText, String productName) {
        Report r = new Report();
        r.name = productName == null || productName.trim().isEmpty() ? "Scanned label" : productName.trim();
        String text = fixOcr(ocrText.toLowerCase(Locale.US));
        JSONObject rules = data.optJSONObject("labelRules");

        Double fiber = findGrams(text, "(?:dietary\\s+)?fib(?:er|re)");
        Double added = findGrams(text, "added\\s+sugars?");
        if (added == null) added = findGramsBefore(text, "added\\s+sugars?");
        Double totalSugar = findGrams(text, "total\\s+sugars?");
        Double satFat = findGrams(text, "saturated\\s+fat");
        Double sodium = findNumberAfter(text, "sodium", "mg");

        int facts = 0;
        if (fiber != null) {
            facts++;
            r.labelFacts.add("Fiber: " + fmt(fiber) + " g");
            if (fiber >= rules.optDouble("fiberHigh")) r.tags.add("fiber");
        }
        if (added != null) {
            facts++;
            r.labelFacts.add("Added sugars: " + fmt(added) + " g");
            if (added >= rules.optDouble("addedSugarHigh")) r.tags.add("added_sugar");
            else if (added >= rules.optDouble("addedSugarSome")) r.bad.add("Has some added sugar (" + fmt(added) + " g).");
        } else if (totalSugar != null) {
            facts++;
            r.labelFacts.add("Total sugars: " + fmt(totalSugar) + " g (added sugars not found)");
        }
        if (satFat != null) {
            facts++;
            r.labelFacts.add("Saturated fat: " + fmt(satFat) + " g");
            if (satFat >= rules.optDouble("satFatHigh")) r.tags.add("sat_fat");
        }
        if (sodium != null) {
            facts++;
            r.labelFacts.add("Sodium: " + fmt(sodium) + " mg");
            if (sodium >= rules.optDouble("sodiumHigh")) r.tags.add("high_sodium");
        }

        // Ingredient list
        int ingredientsAt = text.indexOf("ingredients");
        String ingredients = ingredientsAt >= 0 ? text.substring(ingredientsAt) : text;
        JSONObject ingRules = data.optJSONObject("ingredientRules");
        Iterator<String> keys = ingRules.keys();
        while (keys.hasNext()) {
            String tag = keys.next();
            JSONArray words = ingRules.optJSONArray(tag);
            for (int i = 0; i < words.length(); i++) {
                if (ingredients.contains(words.optString(i))) {
                    r.tags.add(tag);
                    break;
                }
            }
        }
        JSONArray markers = data.optJSONArray("processedMarkers");
        List<String> additives = new ArrayList<>();
        for (int i = 0; i < markers.length(); i++) {
            String m = markers.optString(i);
            if (ingredients.contains(m)) additives.add(m);
        }
        if (additives.size() >= 2) {
            r.tags.add("processed");
            r.labelFacts.add("Additives found: " + String.join(", ", additives));
        }

        // A label with a typed name can also match the food list (e.g. "greek yogurt")
        if (productName != null && !productName.trim().isEmpty()) {
            Report byName = analyzeName(productName);
            r.tags.addAll(byName.tags);
            r.plants.addAll(byName.plants);
            r.matchedFoods.addAll(byName.matchedFoods);
            r.digm.addAll(byName.digm);
            r.compounds.addAll(byName.compounds);
        }

        if (fiber != null && fiber >= rules.optDouble("fiberGood") && fiber < rules.optDouble("fiberHigh")) {
            r.good.add("A good source of fiber (" + fmt(fiber) + " g).");
            r.score += 1;
        }
        if (this.additives != null) {
            r.additives.addAll(this.additives.find(ingredients, null));
            if (!r.additives.isEmpty()) r.recognized = true;
        }
        r.recognized = r.recognized || facts > 0 || !r.tags.isEmpty();
        finish(r);
        applyAdditiveScore(r);
        return r;
    }

    // ------------------------------------------------------------------ barcodes (Open Food Facts)

    /** Builds a report from an Open Food Facts product (looked up by barcode). */
    public Report analyzeProduct(JSONObject p, String barcode) {
        String name = p.optString("product_name", "").trim();
        if (name.isEmpty()) name = p.optString("generic_name", "").trim();
        if (name.isEmpty()) name = "Scanned product";
        String ingredients = p.optString("ingredients_text_en", "");
        if (ingredients.trim().isEmpty()) ingredients = p.optString("ingredients_text", "");
        JSONObject n = p.optJSONObject("nutriments");
        if (n == null) n = new JSONObject();

        // Prefer per-serving numbers (what the thresholds are for); fall back on per 100 g
        boolean perServing = n.has("fiber_serving") || n.has("sugars_serving") || n.has("saturated-fat_serving");
        String suffix = perServing ? "_serving" : "_100g";
        StringBuilder label = new StringBuilder();
        double fiber = n.optDouble("fiber" + suffix, Double.NaN);
        double added = n.optDouble("added-sugars" + suffix, Double.NaN);
        double sugars = n.optDouble("sugars" + suffix, Double.NaN);
        double sat = n.optDouble("saturated-fat" + suffix, Double.NaN);
        double sodium = n.optDouble("sodium" + suffix, Double.NaN);
        if (!Double.isNaN(fiber)) label.append("dietary fiber ").append(fmt(fiber)).append("g\n");
        if (!Double.isNaN(added)) label.append("added sugars ").append(fmt(added)).append("g\n");
        if (!Double.isNaN(sugars)) label.append("total sugars ").append(fmt(sugars)).append("g\n");
        if (!Double.isNaN(sat)) label.append("saturated fat ").append(fmt(sat)).append("g\n");
        if (!Double.isNaN(sodium)) label.append("sodium ").append(Math.round(sodium * 1000)).append("mg\n");
        label.append("ingredients: ").append(ingredients.toLowerCase(Locale.US));

        Report r = analyzeLabel(label.toString(), name);
        r.name = name;
        r.brand = p.optString("brands", "");
        r.barcode = barcode == null ? "" : barcode;
        r.dataSource = "Open Food Facts";
        if (!perServing && (!Double.isNaN(fiber) || !Double.isNaN(sugars))) {
            r.labelFacts.add("Numbers are per 100 g (no serving size listed)");
        }
        // Additives from the product's own additive codes too
        if (additives != null) {
            int before = concernCount(r);
            for (JSONObject a : additives.find(ingredients, p.optJSONArray("additives_tags"))) {
                if (!r.additives.contains(a)) r.additives.add(a);
            }
            int after = concernCount(r);
            r.score -= Math.max(0, Math.min(2, after) - Math.min(2, before));
        }
        r.nova = p.optInt("nova_group", 0);
        if (r.nova == 4) {
            r.labelFacts.add("Ultra-processed food (NOVA group 4)");
            addTag(r, "processed");
        } else if (r.nova == 1) {
            r.labelFacts.add("Unprocessed or minimally processed (NOVA group 1)");
        } else if (r.nova > 0) {
            r.labelFacts.add("Processing level: NOVA group " + r.nova + " of 4");
        }
        r.recognized = true;
        return r;
    }

    private static int concernCount(Report r) {
        int n = 0;
        for (JSONObject a : r.additives) if ("concern".equals(a.optString("level"))) n++;
        return n;
    }

    /** Additives research says to limit lower the score a little (at most 2 points). */
    private void applyAdditiveScore(Report r) {
        int minus = 0;
        for (JSONObject a : r.additives) if ("concern".equals(a.optString("level"))) minus++;
        r.score -= Math.min(2, minus);
    }

    /** Adds one tag after the report was built, with its points and explanation. */
    private void addTag(Report r, String tag) {
        if (!r.tags.add(tag)) return;
        JSONObject info = tagInfo.optJSONObject(tag);
        if (info == null) return;
        r.score += info.optInt("points");
        if (info.optBoolean("good")) r.good.add(info.optString("reason"));
        else r.bad.add(info.optString("reason"));
        JSONObject fromTags = data.optJSONObject("digmFromTags");
        if (fromTags != null && fromTags.has(tag)) r.digm.add(fromTags.optString(tag));
    }

    // ------------------------------------------------------------------ shared

    /** Adds up tag points and writes the explanations. */
    private void finish(Report r) {
        JSONObject fromTags = data.optJSONObject("digmFromTags");
        for (String t : r.tags) {
            if (fromTags != null && fromTags.has(t)) r.digm.add(fromTags.optString(t));
        }
        for (String t : r.tags) {
            JSONObject info = tagInfo.optJSONObject(t);
            if (info == null) continue;
            r.score += info.optInt("points");
            if (info.optBoolean("good")) r.good.add(info.optString("reason"));
            else r.bad.add(info.optString("reason"));
        }
    }

    /**
     * Adds lines that connect the food to the user's own survey results,
     * e.g. "Your survey showed you rarely eat fermented foods. This helps close that gap."
     */
    public void personalize(Report r, Survey.Result result) {
        if (result == null) return;
        Set<String> doneItems = new LinkedHashSet<>();
        for (String t : r.tags) {
            JSONObject info = tagInfo.optJSONObject(t);
            if (info == null || info.isNull("item")) continue;
            String item = info.optString("item");
            if (doneItems.contains(item)) continue;
            for (Survey.Item it : result.items) {
                if (!it.id.equals(item) || it.points >= it.max) continue;
                String area = it.name;
                if (info.optBoolean("good")) {
                    r.personal.add("Your survey flagged \"" + area + "\" as an area to improve. This food helps with that.");
                } else {
                    r.personal.add("Your survey already flagged \"" + area + "\" as an area to work on, so this one is worth limiting.");
                }
                doneItems.add(item);
            }
        }
    }

    /** DI-GM component labels, e.g. "fermented_dairy" -> {label, good}. */
    public JSONObject digmInfo() {
        return data.optJSONObject("digm");
    }

    /**
     * Picks the photo labels that match a food in the list, best first.
     * Labels come from ML Kit image labeling ("Pizza", "Fruit", "caesar salad"...).
     */
    public List<String> foodsFromPhotoLabels(List<String> labels) {
        List<String> out = new ArrayList<>();
        for (String label : labels) {
            Report r = analyzeName(label);
            if (r.recognized && !out.contains(label)) out.add(label);
        }
        return out;
    }

    private static String normalize(String s) {
        return s.toLowerCase(Locale.US).replaceAll("[^a-z0-9&' ]", " ").replaceAll("\\s+", " ").trim();
    }

    /** Common OCR mix-ups in numbers: "1Og" -> "10g", "O g" -> "0 g". */
    private static String fixOcr(String t) {
        t = t.replaceAll("(?<=\\d)[oO](?=\\s*m?g)", "0");
        t = t.replaceAll("(?<=\\s)[oO](?=\\s*m?g\\b)", "0");
        t = t.replaceAll("(?<=\\d)[lI](?=\\s*m?g)", "1");
        return t.replace(',', ' ').replaceAll("[ \\t]+", " ");
    }

    /** "dietary fiber 3g" -> 3.0 */
    private static Double findGrams(String text, String labelRegex) {
        Matcher m = Pattern.compile(labelRegex + "[^0-9\\n]{0,12}(\\d+(?:\\.\\d+)?)\\s*g").matcher(text);
        return m.find() ? Double.parseDouble(m.group(1)) : null;
    }

    /** "includes 10g added sugars" -> 10.0 */
    private static Double findGramsBefore(String text, String labelRegex) {
        Matcher m = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*g\\s*(?:of\\s+)?" + labelRegex).matcher(text);
        return m.find() ? Double.parseDouble(m.group(1)) : null;
    }

    private static Double findNumberAfter(String text, String labelRegex, String unit) {
        Matcher m = Pattern.compile(labelRegex + "[^0-9\\n]{0,12}(\\d+(?:\\.\\d+)?)\\s*" + unit).matcher(text);
        return m.find() ? Double.parseDouble(m.group(1)) : null;
    }

    private static String fmt(double d) {
        return d == Math.floor(d) ? String.valueOf((long) d) : String.valueOf(d);
    }

    private static String repeat(char c, int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) sb.append(c);
        return sb.toString();
    }

    // ------------------------------------------------------------------ saving to the food log

    public static JSONObject toLogEntry(Report r, String source, long time) throws JSONException {
        JSONObject o = new JSONObject();
        o.put("time", time);
        o.put("name", r.name);
        o.put("source", source);
        o.put("score", r.score);
        o.put("verdict", r.verdict());
        o.put("level", r.level());
        JSONArray tags = new JSONArray();
        for (String t : r.tags) tags.put(t);
        o.put("tags", tags);
        JSONArray plants = new JSONArray();
        for (String p : r.plants) plants.put(p);
        o.put("plants", plants);
        JSONArray digm = new JSONArray();
        for (String d : r.digm) digm.put(d);
        o.put("digm", digm);
        JSONArray comps = new JSONArray();
        for (String c : r.compounds) comps.put(c);
        o.put("compounds", comps);
        return o;
    }
}
