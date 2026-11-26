package com.example.gutbrainscanner;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The research behind the Gut-Brain tab (assets/gutbrain.json): which compounds are in a meal,
 * what they do in the gut and brain, and which of the user's habits matter.
 */
public class GutBrain {

    public final JSONObject data;

    public GutBrain(JSONObject data) {
        this.data = data;
    }

    public static GutBrain load(Context c) throws Exception {
        return new GutBrain(new JSONObject(Survey.readAsset(c, "gutbrain.json")));
    }

    public JSONObject compound(String id) {
        return data.optJSONObject("compounds").optJSONObject(id);
    }

    /** Every compound id, in the order they're listed. */
    public List<String> compoundIds() {
        List<String> out = new java.util.ArrayList<>();
        JSONObject c = data.optJSONObject("compounds");
        if (c != null) out.addAll(GutStore.keys(c));
        return out;
    }

    public JSONObject source(String id) {
        return data.optJSONObject("sources").optJSONObject(id);
    }

    public String evidenceLabel(String level) {
        return data.optJSONObject("evidenceLabels").optString(level, level);
    }

    /** Compounds in a food/meal: the ones named on specific foods plus the ones its tags imply. Helpful ones first. */
    public List<String> compoundsFor(Collection<String> tags, Collection<String> explicit) {
        Set<String> all = new LinkedHashSet<>(explicit);
        JSONObject fromTags = data.optJSONObject("compoundsFromTags");
        for (String t : tags) {
            if (fromTags.has(t)) all.add(fromTags.optString(t));
        }
        List<String> good = new ArrayList<>();
        List<String> bad = new ArrayList<>();
        for (String id : all) {
            JSONObject c = compound(id);
            if (c == null) continue;
            if (c.optBoolean("good")) good.add(id);
            else bad.add(id);
        }
        good.addAll(bad);
        return good;
    }

    /** Same, from a saved food-log entry. */
    public List<String> compoundsFor(JSONObject logEntry) {
        return compoundsFor(toList(logEntry.optJSONArray("tags")), toList(logEntry.optJSONArray("compounds")));
    }

    /** "Brain-friendly", "Mixed" or "Watch out", from helpful vs. harmful compounds. */
    public static String verdict(List<String> ids, GutBrain gb) {
        int good = 0, bad = 0;
        for (String id : ids) {
            JSONObject c = gb.compound(id);
            if (c == null) continue;
            if (c.optBoolean("good")) good++;
            else bad++;
        }
        if (good == 0 && bad == 0) return "Neutral";
        if (bad == 0) return "Gut-brain friendly";
        if (good > bad) return "Mostly gut-brain friendly";
        if (good == bad) return "Mixed";
        return "Watch out";
    }

    public static int verdictLevel(String verdict) {
        if (verdict.startsWith("Gut-brain") || verdict.startsWith("Mostly")) return 1;
        if (verdict.equals("Watch out")) return -1;
        return 0;
    }

    /** One habit from the survey and whether it's currently a risk for this user. */
    public static class HabitStatus {
        public String id;
        public JSONObject info;
        public boolean risk;
    }

    /** Looks up the user's survey points for each habit. Risky habits come first. */
    public List<HabitStatus> habits(Survey.Result result) {
        List<HabitStatus> risks = new ArrayList<>();
        List<HabitStatus> fine = new ArrayList<>();
        JSONObject habits = data.optJSONObject("habits");
        for (String id : GutStore.keys(habits)) {
            JSONObject h = habits.optJSONObject(id);
            Survey.Item item = null;
            if (result != null) {
                for (Survey.Item it : result.items) if (it.id.equals(h.optString("item"))) item = it;
            }
            if (item == null) continue;
            HabitStatus s = new HabitStatus();
            s.id = id;
            s.info = h;
            s.risk = item.points < item.max;
            (s.risk ? risks : fine).add(s);
        }
        risks.addAll(fine);
        return risks;
    }

    /** Substances the user said they use (from the optional survey question). */
    public List<JSONObject> substances(Survey survey, Map<String, Object> answers) {
        List<JSONObject> out = new ArrayList<>();
        Object a = answers.get("substances");
        if (!(a instanceof Set)) return out;
        JSONObject q = findQuestion(survey, "substances");
        if (q == null) return out;
        JSONArray opts = q.optJSONArray("options");
        for (Object o : (Set<?>) a) {
            int idx = (Integer) o;
            JSONObject opt = opts.optJSONObject(idx);
            if (opt != null && opt.has("substance")) {
                JSONObject s = data.optJSONObject("substances").optJSONObject(opt.optString("substance"));
                if (s != null) out.add(s);
            }
        }
        return out;
    }

    private static JSONObject findQuestion(Survey survey, String id) {
        JSONArray steps = survey.steps();
        for (int s = 0; s < steps.length(); s++) {
            JSONArray qs = steps.optJSONObject(s).optJSONArray("questions");
            for (int i = 0; i < qs.length(); i++) {
                if (id.equals(qs.optJSONObject(i).optString("id"))) return qs.optJSONObject(i);
            }
        }
        return null;
    }

    private static List<String> toList(JSONArray a) {
        List<String> out = new ArrayList<>();
        for (int i = 0; a != null && i < a.length(); i++) out.add(a.optString(i));
        return out;
    }
}
