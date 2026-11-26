package com.example.gutbrainscanner;

import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * "Explain my gut health": what you've been eating this week, how it compares with your survey,
 * the DI-GM food checklist, plant variety, and an estimated score if you keep it up.
 */
public class ExplainActivity extends BaseActivity {

    /** A habit the food log can track, and the GDST item it lines up with. */
    private static class Habit {
        final String[] tags;
        final String item;
        final String label;
        final boolean good;

        Habit(String label, String item, boolean good, String... tags) {
            this.label = label;
            this.item = item;
            this.good = good;
            this.tags = tags;
        }
    }

    private static final Habit[] HABITS = {
            new Habit("Fermented foods", "s2q3", true, "fermented"),
            new Habit("Fruits and vegetables", "s2q6", true, "fruit_veg"),
            new Habit("Beans, lentils and nuts", "s2q7", true, "legume_nut"),
            new Habit("Added sugar and juice", "s2q4", false, "added_sugar", "juice"),
            new Habit("Artificial sweeteners", "s2q5", false, "sweetener"),
            new Habit("Diet products", "s2q9", false, "diet_product"),
            new Habit("Saturated fat and fried food", "s2q8", false, "sat_fat", "fried"),
            new Habit("Fast and processed food", "s2q10", false, "processed"),
            new Habit("Alcohol", "s1q7", false, "alcohol"),
    };

    /** Dys-R (Balmant et al. 2023): ultra-processed food more than 3 times a week is a dysbiosis risk factor. */
    static final int DYSR_UPF_DAYS = 3;
    /** American Gut Project (McDonald et al. 2018): 30+ plant types a week -> more diverse gut bacteria. */
    static final int AGP_PLANT_GOAL = 30;

    private static final long DAY = 24L * 60 * 60 * 1000;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        setupPage("Explain my gut health", TAB_MYGUT);
    }

    @Override
    protected void onResume() {
        super.onResume();
        build();
    }

    private void build() {
        page.removeAllViews();
        Ui.title(page, "My gut this week", "Based on the foods you've logged in the last 7 days.");

        Survey survey;
        JSONObject foodsData;
        try {
            survey = Survey.load(this);
            foodsData = new JSONObject(Survey.readAsset(this, "foods.json"));
        } catch (Exception e) {
            page.addView(Ui.text(this, "Could not load app data: " + e.getMessage(), 15, false));
            return;
        }
        Survey.Result result = GutStore.getResult(this);
        long now = System.currentTimeMillis();
        List<JSONObject> week = GutStore.recentFoods(this, 7, now);

        if (week.isEmpty()) {
            LinearLayout card = Ui.addCard(page);
            card.addView(Ui.heading(this, "info", "Nothing logged yet"));
            card.addView(Ui.text(this, "Use \"Check a food\" and tap \"Add to my food log\". "
                    + "The more you log, the more this page can tell you.", 15, false));
            addCheckFoodButton(card);
            addScoreHistory();
            return;
        }

        // ---------------- Summary
        int good = 0, okay = 0, easy = 0;
        Set<String> plants = new LinkedHashSet<>();
        Set<Long> loggedDays = new HashSet<>();
        for (JSONObject f : week) {
            int level = f.optInt("level");
            if (level > 0) good++;
            else if (level == 0) okay++;
            else easy++;
            JSONArray p = f.optJSONArray("plants");
            for (int i = 0; p != null && i < p.length(); i++) plants.add(p.optString(i));
            loggedDays.add(dayIndex(f.optLong("time"), now));
        }
        LinearLayout summary = Ui.addCard(page);
        summary.addView(Ui.heading(this, "plate", week.size() + " foods on " + loggedDays.size() + " of 7 days"));
        LinearLayout counts = new LinearLayout(this);
        counts.setOrientation(LinearLayout.HORIZONTAL);
        counts.addView(stat(String.valueOf(good), "great", Ui.GOOD), statParams());
        counts.addView(stat(String.valueOf(okay), "okay", Ui.OKAY), statParams());
        counts.addView(stat(String.valueOf(easy), "go easy", Ui.BAD), statParams());
        summary.addView(counts);

        // ---------------- Dys-R ultra-processed warning
        int upfDays = daysWithTag(week, new String[]{"processed"}, now);
        LinearLayout upf = Ui.addCard(page);
        upf.addView(Ui.heading(this, "alert", "Ultra-processed food: " + upfDays + " of 7 days"));
        if (upfDays > DYSR_UPF_DAYS) {
            upf.addView(Ui.colored(this, "More than " + DYSR_UPF_DAYS + " days this week.", 15, Ui.BAD, true));
            upf.addView(Ui.text(this, "In the Dys-R study, eating ultra-processed food more than 3 times a week "
                    + "was linked to a higher risk of an unbalanced gut. Try swapping one packaged snack for fruit or nuts.", 14, false));
        } else {
            upf.addView(Ui.colored(this, "Within the Dys-R limit of 3 days a week.", 15, Ui.GOOD, true));
        }

        // ---------------- Plant variety (American Gut Project)
        LinearLayout plantCard = Ui.addCard(page);
        plantCard.addView(Ui.heading(this, "leaf", "Plant variety: " + plants.size() + " of " + AGP_PLANT_GOAL));
        plantCard.addView(Ui.bar(this, plants.size(), AGP_PLANT_GOAL, Ui.PRIMARY));
        plantCard.addView(Ui.muted(this, "In the American Gut Project, people who ate more than 30 different plant "
                + "foods a week had more diverse gut bacteria than people who ate 10 or fewer.", 14));
        if (!plants.isEmpty()) plantCard.addView(Ui.text(this, String.join(", ", plants), 14, false));

        // ---------------- DI-GM checklist
        addDigm(week, foodsData);

        // ---------------- Gut-brain this week
        addGutBrainWeek(week, now);

        // ---------------- Habits vs. survey + projected score
        LinearLayout habits = Ui.addCard(page);
        habits.addView(Ui.heading(this, "chart", "Compared with your survey"));
        habits.addView(Ui.muted(this, "Days this week you logged a food with each habit.", 14));
        int projectedChange = 0;
        boolean enoughData = loggedDays.size() >= 3;
        for (Habit h : HABITS) {
            int days = daysWithTag(week, h.tags, now);
            Survey.Item item = findItem(result, h.item);
            if (item == null) continue;
            int estimate = h.good ? goodPoints(days) : (h.item.equals("s1q7") ? alcoholPoints(days) : badPoints(days));
            if (enoughData) projectedChange += estimate - item.points;
            String trend;
            int color;
            if (estimate > item.points) {
                trend = "Better than your survey answer";
                color = Ui.GOOD;
            } else if (estimate < item.points) {
                trend = h.good ? "Less than your survey answer" : "More than your survey answer";
                color = Ui.BAD;
            } else {
                trend = "Same as your survey answer";
                color = Ui.MUTED;
            }
            TextView label = Ui.text(this, h.label + "  ·  " + days + " of 7 days", 15, true);
            label.setPadding(0, Ui.dp(this, 8), 0, 0);
            habits.addView(label);
            habits.addView(Ui.colored(this, trend, 14, color, false));
        }

        if (result != null) {
            LinearLayout proj = Ui.addCard(page);
            proj.addView(Ui.heading(this, "pulse", "If you keep eating like this"));
            if (enoughData) {
                int projected = Math.max(0, Math.min(result.max, result.total + projectedChange));
                JSONObject cat = survey.categoryFor(projected);
                int color = Color.parseColor(cat.optString("color", "#3C8D2F"));
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.addView(Ui.scoreBadge(this, String.valueOf(projected), color));
                LinearLayout words = new LinearLayout(this);
                words.setOrientation(LinearLayout.VERTICAL);
                words.addView(Ui.muted(this, "Estimated score (survey score: " + result.total + ")", 14));
                words.addView(Ui.colored(this, cat.optString("label"), 16, color, true));
                row.addView(words, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                proj.addView(row);
                proj.addView(Ui.muted(this, "This swaps your survey's diet answers for what you actually logged. "
                        + "If it looks right, use \"Update my answers\" to make it official.", 14));
                Button update = Ui.secondaryButton(this, "Update my answers");
                update.setOnClickListener(v -> open(new android.content.Intent(this, MainActivity.class)
                        .putExtra(MainActivity.EXTRA_MODE, MainActivity.MODE_UPDATE)));
                proj.addView(update);
            } else {
                proj.addView(Ui.text(this, "Log foods on at least 3 different days to see an estimated score ("
                        + loggedDays.size() + " so far).", 15, false));
            }
        }

        // ---------------- Recent foods
        LinearLayout recent = Ui.addCard(page);
        recent.addView(Ui.heading(this, "clock", "Recent foods"));
        SimpleDateFormat fmt = new SimpleDateFormat("EEE, MMM d", Locale.US);
        int shown = 0;
        for (JSONObject f : week) {
            if (shown++ >= 20) break;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
            android.view.View dot = Ui.dot(this, Ui.levelColor(f.optInt("level")), 10);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(Ui.dp(this, 10), Ui.dp(this, 10));
            dlp.setMargins(0, 0, Ui.dp(this, 14), 0);
            row.addView(dot, dlp);
            LinearLayout words = new LinearLayout(this);
            words.setOrientation(LinearLayout.VERTICAL);
            words.addView(Ui.text(this, f.optString("name"), 15, true));
            words.addView(Ui.muted(this, fmt.format(new Date(f.optLong("time"))) + "  ·  " + f.optString("verdict"), 13));
            row.addView(words);
            recent.addView(row);
        }
        addCheckFoodButton(recent);

        addScoreHistory();

        TextView note = Ui.muted(this, "These are estimates based on what you log. They're for learning, "
                + "not a medical diagnosis. See Sources on the home screen for the research behind them.", 13);
        note.setPadding(Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 4), 0);
        page.addView(note);
    }

    // ------------------------------------------------------------------ DI-GM

    /**
     * Simplified weekly version of the Dietary Index for Gut Microbiota (Kase et al. 2024).
     * Helpful foods count if eaten at least once this week; foods to limit count if eaten on 2 days or fewer.
     */
    private void addDigm(List<JSONObject> week, JSONObject foodsData) {
        JSONObject info = foodsData.optJSONObject("digm");
        JSONObject fromTags = foodsData.optJSONObject("digmFromTags");
        if (info == null) return;
        long now = System.currentTimeMillis();
        Map<String, Set<Long>> daysByComponent = new HashMap<>();
        for (JSONObject f : week) {
            Set<String> comps = new HashSet<>();
            JSONArray dg = f.optJSONArray("digm");
            for (int i = 0; dg != null && i < dg.length(); i++) comps.add(dg.optString(i));
            JSONArray tags = f.optJSONArray("tags"); // older log entries only have tags
            for (int i = 0; tags != null && fromTags != null && i < tags.length(); i++) {
                if (fromTags.has(tags.optString(i))) comps.add(fromTags.optString(tags.optString(i)));
            }
            for (String c : comps) {
                Set<Long> days = daysByComponent.get(c);
                if (days == null) {
                    days = new HashSet<>();
                    daysByComponent.put(c, days);
                }
                days.add(dayIndex(f.optLong("time"), now));
            }
        }

        int goodHit = 0, goodTotal = 0, limitOk = 0, limitTotal = 0;
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        for (String key : GutStore.keys(info)) {
            JSONObject c = info.optJSONObject(key);
            Set<Long> d = daysByComponent.get(key);
            int days = d == null ? 0 : d.size();
            boolean isGood = c.optBoolean("good");
            boolean ok;
            if (isGood) {
                goodTotal++;
                ok = days >= 1;
                if (ok) goodHit++;
            } else {
                limitTotal++;
                ok = days <= 2;
                if (ok) limitOk++;
            }
            String mark = ok ? "check" : (isGood ? "dot" : "x");
            int color = ok ? Ui.GOOD : (isGood ? Ui.MUTED : Ui.BAD);
            String detail = isGood ? (days == 0 ? "not yet this week" : days + (days == 1 ? " day" : " days"))
                    : days + (days == 1 ? " day" : " days") + (ok ? "" : " (try 2 or fewer)");
            list.addView(Ui.bullet(this, mark, color, c.optString("label") + "  ·  " + detail));
        }

        LinearLayout card = Ui.addCard(page);
        card.addView(Ui.heading(this, "check", "DI-GM checklist: " + (goodHit + limitOk) + " of " + (goodTotal + limitTotal)));
        card.addView(Ui.bar(this, goodHit + limitOk, goodTotal + limitTotal, Ui.PRIMARY));
        card.addView(Ui.muted(this, goodHit + " of " + goodTotal + " gut-friendly foods eaten · "
                + limitOk + " of " + limitTotal + " foods to limit kept low. Based on the Dietary Index for "
                + "Gut Microbiota, built from 106 studies (simplified weekly version).", 13));
        TextView spacer = Ui.text(this, "", 4, false);
        card.addView(spacer);
        card.addView(list);
    }

    // ------------------------------------------------------------------ gut-brain

    /** Which gut-brain compounds showed up this week, and on how many days. */
    private void addGutBrainWeek(List<JSONObject> week, long now) {
        GutBrain gb;
        try {
            gb = GutBrain.load(this);
        } catch (Exception e) {
            return;
        }
        Map<String, Set<Long>> days = new HashMap<>();
        for (JSONObject f : week) {
            for (String id : gb.compoundsFor(f)) {
                Set<Long> d = days.get(id);
                if (d == null) {
                    d = new HashSet<>();
                    days.put(id, d);
                }
                d.add(dayIndex(f.optLong("time"), now));
            }
        }
        LinearLayout card = Ui.addCard(page);
        card.addView(Ui.heading(this, "brain", "Gut-brain this week"));
        if (days.isEmpty()) {
            card.addView(Ui.text(this, "None of your logged foods matched the gut-brain research library yet.", 14, false));
            return;
        }
        List<String> helpful = new java.util.ArrayList<>();
        List<String> harmful = new java.util.ArrayList<>();
        for (String id : gb.compoundsFor(new java.util.ArrayList<>(), days.keySet())) {
            JSONObject c = gb.compound(id);
            String line = c.optString("name") + "  ·  " + days.get(id).size()
                    + (days.get(id).size() == 1 ? " day" : " days");
            (c.optBoolean("good") ? helpful : harmful).add(line);
        }
        if (!helpful.isEmpty()) {
            card.addView(Ui.colored(this, "Helping your gut-brain axis", 15, Ui.GOOD, true));
            for (String l : helpful) card.addView(Ui.bullet(this, "check", Ui.GOOD, l));
        }
        if (!harmful.isEmpty()) {
            TextView h = Ui.colored(this, "Working against it", 15, Ui.BAD, true);
            h.setPadding(0, Ui.dp(this, 8), 0, 0);
            card.addView(h);
            for (String l : harmful) card.addView(Ui.bullet(this, "alert", Ui.BAD, l));
        }
        Button open = Ui.secondaryButton(this, "See the research");
        open.setOnClickListener(v -> open(GutBrainActivity.class));
        card.addView(open);
    }

    // ------------------------------------------------------------------ pieces

    private LinearLayout stat(String number, String label, int color) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackground(Ui.rounded(Ui.BG, 14, this));
        box.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        TextView n = Ui.colored(this, number, 26, color, true);
        n.setGravity(Gravity.CENTER);
        box.addView(n);
        TextView l = Ui.muted(this, label, 13);
        l.setGravity(Gravity.CENTER);
        box.addView(l);
        return box;
    }

    private LinearLayout.LayoutParams statParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), 0);
        return lp;
    }

    private void addScoreHistory() {
        JSONArray history = GutStore.getScoreHistory(this);
        if (history.length() == 0) return;
        LinearLayout card = Ui.addCard(page);
        card.addView(Ui.heading(this, "Score history"));
        SimpleDateFormat fmt = new SimpleDateFormat("MMM d, yyyy", Locale.US);
        for (int i = history.length() - 1; i >= 0 && i >= history.length() - 10; i--) {
            JSONObject h = history.optJSONObject(i);
            String type = "update".equals(h.optString("type")) ? "updated answers" : "full survey";
            card.addView(Ui.text(this, fmt.format(new Date(h.optLong("time"))) + ":  " + h.optInt("total")
                    + " / 89  (" + type + ")", 15, false));
        }
    }

    private void addCheckFoodButton(LinearLayout parent) {
        Button b = Ui.primaryButton(this, "Check a food");
        b.setOnClickListener(v -> open(FoodCheckActivity.class));
        parent.addView(b);
    }

    private static Survey.Item findItem(Survey.Result r, String id) {
        if (r == null) return null;
        for (Survey.Item it : r.items) if (it.id.equals(id)) return it;
        return null;
    }

    /** 0 = today, 1 = yesterday, ... */
    private static long dayIndex(long time, long now) {
        return (now - time) / DAY;
    }

    private static int daysWithTag(List<JSONObject> foods, String[] tags, long now) {
        Set<Long> days = new HashSet<>();
        for (JSONObject f : foods) {
            JSONArray t = f.optJSONArray("tags");
            for (int i = 0; t != null && i < t.length(); i++) {
                for (String want : tags) {
                    if (want.equals(t.optString(i))) days.add(dayIndex(f.optLong("time"), now));
                }
            }
        }
        return days.size();
    }

    /** Days a week -> GDST points for "how often do you eat ___" (good habits: Rarely 0 ... Daily 5). */
    static int goodPoints(int days) {
        if (days >= 6) return 5;
        if (days >= 4) return 3;
        if (days >= 2) return 2;
        return days == 1 ? 1 : 0;
    }

    /** Days a week -> GDST points for habits to limit (Frequently 0 ... Rarely 3). */
    static int badPoints(int days) {
        if (days >= 6) return 0;
        if (days >= 4) return 1;
        if (days >= 2) return 2;
        return 3;
    }

    /** GDST alcohol: none 3, about 1 a week 2, 1-2 a week 1, more than 2 a week 0. */
    static int alcoholPoints(int days) {
        if (days == 0) return 3;
        if (days == 1) return 2;
        if (days == 2) return 1;
        return 0;
    }
}
