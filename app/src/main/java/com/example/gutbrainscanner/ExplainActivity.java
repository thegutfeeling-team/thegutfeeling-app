package com.example.gutbrainscanner;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * "Explain my gut health": what you've been eating this week, how it compares with
 * your survey answers, and what your score could look like if you keep it up.
 */
public class ExplainActivity extends AppCompatActivity {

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

    private static final long DAY = 24L * 60 * 60 * 1000;
    private LinearLayout page;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ScrollView scroll = new ScrollView(this);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(page);
        Ui.padForSystemBars(scroll, 16);
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        build();
    }

    private void build() {
        page.removeAllViews();
        page.addView(Ui.text(this, "Explain my gut health", 24, true));

        Survey survey;
        try {
            survey = Survey.load(this);
        } catch (Exception e) {
            page.addView(Ui.text(this, "Could not load survey.json", 15, false));
            return;
        }
        Survey.Result result = GutStore.getResult(this);
        long now = System.currentTimeMillis();
        List<JSONObject> week = GutStore.recentFoods(this, 7, now);

        // ---------------- This week at a glance
        section("Your last 7 days");
        if (week.isEmpty()) {
            page.addView(Ui.text(this, "You haven't logged any foods yet. Use \"Check a food\" and tap "
                    + "\"Add to my food log\" to start. The more you log, the more this page can tell you.", 15, false));
            addCheckFoodButton();
            addScoreHistory();
            return;
        }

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
        page.addView(Ui.text(this, week.size() + " foods logged on " + loggedDays.size() + " of the last 7 days", 16, true));
        page.addView(colored("✓ " + good + " great for your gut", "#3C8D2F"));
        page.addView(colored("• " + okay + " okay", "#B58105"));
        page.addView(colored("! " + easy + " to go easy on", "#C0392B"));

        // ---------------- Plant variety
        section("Plant variety");
        page.addView(Ui.text(this, plants.size() + " different plant foods this week (goal: 30)", 16, true));
        page.addView(Ui.text(this, "Studies have found that people who eat around 30 different plant foods a week "
                + "tend to have more diverse gut bacteria. Fruits, vegetables, beans, nuts, seeds and whole grains all count.", 14, false));
        if (!plants.isEmpty()) page.addView(Ui.text(this, String.join(", ", plants), 14, false));

        // ---------------- Habits vs. survey
        section("How your foods compare with your survey");
        page.addView(Ui.text(this, "Each line shows how many days this week you logged a food with that habit.", 14, false));
        int projectedChange = 0;
        boolean enoughData = loggedDays.size() >= 3;
        for (Habit h : HABITS) {
            int days = daysWithTag(week, h.tags, now);
            Survey.Item item = findItem(result, h.item);
            if (item == null) continue;
            int estimate = h.good ? goodPoints(days) : (h.item.equals("s1q7") ? alcoholPoints(days) : badPoints(days));
            if (enoughData) projectedChange += estimate - item.points;

            String trend;
            String color;
            if (estimate > item.points) {
                trend = "Better than your survey answer ↑";
                color = "#3C8D2F";
            } else if (estimate < item.points) {
                trend = h.good ? "Less than your survey answer ↓" : "More than your survey answer ↓";
                color = "#C0392B";
            } else {
                trend = "Matches your survey answer";
                color = "#666666";
            }
            page.addView(Ui.text(this, h.label + ": " + days + " of 7 days", 15, true));
            TextView t = colored(trend, color);
            t.setPadding(0, 0, 0, Ui.dp(this, 8));
            page.addView(t);
        }

        // ---------------- Projected score
        if (result != null) {
            section("If you keep eating like this");
            if (enoughData) {
                int projected = Math.max(0, Math.min(result.max, result.total + projectedChange));
                JSONObject cat = survey.categoryFor(projected);
                page.addView(Ui.text(this, "Estimated score: " + projected + " / " + result.max
                        + "  (survey score: " + result.total + ")", 17, true));
                TextView c = colored(cat.optString("label"), cat.optString("color", "#666666"));
                page.addView(c);
                page.addView(Ui.text(this, "This estimate swaps your survey's diet answers for what you actually "
                        + "logged this week. If it looks right, tap \"Update my answers\" on the home screen to make it official.", 14, false));
            } else {
                page.addView(Ui.text(this, "Log foods on at least 3 different days to see an estimated score. "
                        + "(" + loggedDays.size() + " so far)", 15, false));
            }
        }

        // ---------------- Recent foods
        section("Recent foods");
        SimpleDateFormat fmt = new SimpleDateFormat("EEE, MMM d", Locale.US);
        int shown = 0;
        for (JSONObject f : week) {
            if (shown++ >= 20) break;
            String line = fmt.format(new Date(f.optLong("time"))) + "  ·  " + f.optString("name");
            page.addView(Ui.text(this, line, 15, true));
            int level = f.optInt("level");
            page.addView(colored(f.optString("verdict"),
                    level > 0 ? "#3C8D2F" : level == 0 ? "#B58105" : "#C0392B"));
        }

        addScoreHistory();
        addCheckFoodButton();

        TextView note = Ui.text(this, "These are estimates based on what you log. They're for learning, "
                + "not a medical diagnosis.", 13, false);
        note.setPadding(0, Ui.dp(this, 16), 0, 0);
        page.addView(note);
    }

    // ------------------------------------------------------------------ pieces

    private void addScoreHistory() {
        JSONArray history = GutStore.getScoreHistory(this);
        if (history.length() == 0) return;
        section("Score history");
        SimpleDateFormat fmt = new SimpleDateFormat("MMM d, yyyy", Locale.US);
        for (int i = history.length() - 1; i >= 0 && i >= history.length() - 10; i--) {
            JSONObject h = history.optJSONObject(i);
            String type = "update".equals(h.optString("type")) ? "updated answers" : "full survey";
            page.addView(Ui.text(this, fmt.format(new Date(h.optLong("time"))) + ":  " + h.optInt("total")
                    + " / 89  (" + type + ")", 15, false));
        }
    }

    private void addCheckFoodButton() {
        Button b = new Button(this);
        b.setText("Check a food");
        b.setOnClickListener(v -> startActivity(new Intent(this, FoodCheckActivity.class)));
        page.addView(b);
    }

    private void section(String title) {
        TextView tv = Ui.text(this, title, 19, true);
        tv.setPadding(0, Ui.dp(this, 20), 0, Ui.dp(this, 6));
        page.addView(tv);
    }

    private TextView colored(String text, String hex) {
        TextView t = Ui.text(this, text, 15, false);
        t.setTextColor(Color.parseColor(hex));
        return t;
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
