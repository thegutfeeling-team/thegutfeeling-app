package com.example.gutbrainscanner;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Shows the GDST score, how it compares with the study group, and what to work on. */
public class ResultActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scroll = new ScrollView(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(page);
        Ui.padForSystemBars(scroll, 16);
        setContentView(scroll);

        Survey survey;
        Survey.Result result;
        try {
            survey = Survey.load(this);
            if (!GutStore.hasResult(this)) throw new IllegalStateException("no survey saved yet");
            // Re-score from the saved answers so wording/scoring fixes apply to older results too
            result = survey.score(GutStore.getAnswers(this, survey));
        } catch (Exception e) {
            page.addView(Ui.text(this, "Could not load your results: " + e.getMessage(), 16, false));
            return;
        }

        // ---- Score and category
        page.addView(Ui.text(this, "Your gut health score", 22, true));
        TextView score = Ui.text(this, result.total + " / " + result.max, 44, true);
        page.addView(score);

        JSONObject category = survey.categoryFor(result.total);
        int color = Color.parseColor(category.optString("color", "#888888"));
        TextView catLabel = Ui.text(this, category.optString("label"), 18, true);
        catLabel.setTextColor(color);
        page.addView(catLabel);

        ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(result.max);
        bar.setProgress(result.total);
        bar.setProgressTintList(ColorStateList.valueOf(color));
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 16));
        barParams.setMargins(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        page.addView(bar, barParams);

        // ---- Change since last time
        JSONArray history = GutStore.getScoreHistory(this);
        if (history.length() >= 2) {
            int previous = history.optJSONObject(history.length() - 2).optInt("total");
            int diff = result.total - previous;
            String change = diff > 0 ? "Up " + diff + " points since last time!"
                    : diff < 0 ? "Down " + (-diff) + " points since last time."
                    : "Same score as last time.";
            page.addView(Ui.text(this, change, 16, true));
        }

        // ---- Comparison with the study data
        String comparison = cohortComparison(result.total);
        if (comparison != null) page.addView(Ui.text(this, comparison, 15, false));

        // ---- What's helping
        List<Survey.Item> helping = new ArrayList<>();
        List<Survey.Item> improve = new ArrayList<>();
        List<Survey.Item> fixedLost = new ArrayList<>();
        for (Survey.Item it : result.items) {
            if (it.max == 0) continue;
            if (it.points == it.max && !it.fixed) helping.add(it);
            else if (it.points < it.max && !it.fixed) improve.add(it);
            else if (it.points < it.max) fixedLost.add(it);
        }
        // Biggest point losses first
        improve.sort((a, b) -> (b.max - b.points) - (a.max - a.points));

        if (!helping.isEmpty()) {
            section(page, "What's helping your gut");
            StringBuilder sb = new StringBuilder();
            for (Survey.Item it : helping) sb.append("✓ ").append(it.goodName).append('\n');
            page.addView(Ui.text(this, sb.toString().trim(), 15, false));
        }

        // ---- Where to improve
        if (!improve.isEmpty()) {
            section(page, "Where you can improve");
            int shown = Math.min(5, improve.size());
            for (int i = 0; i < shown; i++) {
                Survey.Item it = improve.get(i);
                page.addView(Ui.text(this, it.name + "  (" + it.points + " of " + it.max + " points)", 16, true));
                TextView tip = Ui.text(this, it.tip, 15, false);
                tip.setPadding(0, 0, 0, Ui.dp(this, 10));
                page.addView(tip);
            }
        }

        // ---- Things you can't change
        if (!fixedLost.isEmpty()) {
            section(page, "Things you can't change");
            StringBuilder sb = new StringBuilder("These lowered your score, but they're part of your history. "
                    + "Focus on the habits above instead.\n");
            for (Survey.Item it : fixedLost) sb.append("• ").append(it.name).append('\n');
            page.addView(Ui.text(this, sb.toString().trim(), 15, false));
        }

        // ---- Disclaimer
        TextView note = Ui.text(this, "This score comes from the Gut Dysbiosis Screening Tool (GDST). "
                + "It is for learning about your habits and is not a medical diagnosis. "
                + "Talk to a doctor about any symptoms that worry you.", 13, false);
        note.setPadding(0, Ui.dp(this, 20), 0, Ui.dp(this, 12));
        page.addView(note);

        Button home = new Button(this);
        home.setText("Go to home");
        home.setOnClickListener(v -> {
            Intent i = new Intent(this, HomeActivity.class);
            i.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(i);
            finish();
        });
        page.addView(home);
    }

    private void section(LinearLayout page, String title) {
        TextView tv = Ui.text(this, title, 19, true);
        tv.setPadding(0, Ui.dp(this, 20), 0, Ui.dp(this, 6));
        page.addView(tv);
    }

    /** "Your score is higher than X% of the 108 young adults in the study" from assets/cohort_scores.json. */
    private String cohortComparison(int total) {
        try {
            JSONArray scores = new JSONObject(Survey.readAsset(this, "cohort_scores.json")).getJSONArray("scores");
            int below = 0;
            int equal = 0;
            for (int i = 0; i < scores.length(); i++) {
                double s = scores.getDouble(i);
                if (s < total) below++;
                else if (s == total) equal++;
            }
            int n = scores.length();
            int pct = (int) Math.round((below + equal / 2.0) * 100.0 / n);
            return "Your score is higher than about " + pct + "% of the " + n
                    + " young adults (ages 18 to 30) who took the GDST in the research study.";
        } catch (Exception e) {
            return null;
        }
    }
}
