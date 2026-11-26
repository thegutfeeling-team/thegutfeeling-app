package com.example.gutbrainscanner;

import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Shows the GDST score, how it compares with the study group, and what to work on. */
public class ResultActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        setupPage("My gut health score", TAB_OTHER);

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

        JSONObject category = survey.categoryFor(result.total);
        int color = Color.parseColor(category.optString("color", "#888888"));

        // ---- Score card
        LinearLayout scoreCard = Ui.addCard(page);
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(Ui.scoreBadge(this, String.valueOf(result.total), color));
        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        words.addView(Ui.muted(this, "out of " + result.max, 14));
        words.addView(Ui.colored(this, category.optString("label"), 18, color, true));
        top.addView(words, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        scoreCard.addView(top);
        scoreCard.addView(Ui.bar(this, result.total, result.max, color));

        JSONArray history = GutStore.getScoreHistory(this);
        if (history.length() >= 2) {
            int previous = history.optJSONObject(history.length() - 2).optInt("total");
            int diff = result.total - previous;
            String change = diff > 0 ? "Up " + diff + " points since last time"
                    : diff < 0 ? "Down " + (-diff) + " points since last time"
                    : "Same score as last time.";
            scoreCard.addView(Ui.colored(this, change, 15, diff > 0 ? Ui.GOOD : diff < 0 ? Ui.BAD : Ui.MUTED, true));
        }
        String comparison = cohortComparison(result.total);
        if (comparison != null) {
            TextView cmp = Ui.text(this, comparison, 15, false);
            cmp.setPadding(0, Ui.dp(this, 6), 0, 0);
            scoreCard.addView(cmp);
        }

        // ---- Sort items
        List<Survey.Item> helping = new ArrayList<>();
        List<Survey.Item> improve = new ArrayList<>();
        List<Survey.Item> fixedLost = new ArrayList<>();
        for (Survey.Item it : result.items) {
            if (it.max == 0) continue;
            if (it.points == it.max && !it.fixed) helping.add(it);
            else if (it.points < it.max && !it.fixed) improve.add(it);
            else if (it.points < it.max) fixedLost.add(it);
        }
        improve.sort((a, b) -> (b.max - b.points) - (a.max - a.points));

        if (!helping.isEmpty()) {
            LinearLayout card = Ui.addCard(page);
            card.addView(Ui.heading(this, "check", "What's helping your gut"));
            for (Survey.Item it : helping) card.addView(Ui.bullet(this, "check", Ui.GOOD, it.goodName));
        }

        if (!improve.isEmpty()) {
            LinearLayout card = Ui.addCard(page);
            card.addView(Ui.heading(this, "chart", "Where you can improve"));
            int shown = Math.min(5, improve.size());
            for (int i = 0; i < shown; i++) {
                Survey.Item it = improve.get(i);
                card.addView(Ui.text(this, it.name, 16, true));
                card.addView(Ui.bar(this, it.points, it.max, Ui.OKAY));
                TextView tip = Ui.text(this, it.tip, 15, false);
                tip.setPadding(0, 0, 0, Ui.dp(this, 12));
                card.addView(tip);
            }
        }

        if (!fixedLost.isEmpty()) {
            LinearLayout card = Ui.addCard(page);
            card.addView(Ui.heading(this, "info", "Things you can't change"));
            card.addView(Ui.muted(this, "These lowered your score, but they're part of your history. "
                    + "Focus on the habits above instead.", 14));
            for (Survey.Item it : fixedLost) card.addView(Ui.bullet(this, "dot", Ui.MUTED, it.name));
        }

        // ---- Gut-brain notes from the user's habits
        try {
            GutBrain gb = GutBrain.load(this);
            int shownRisks = 0;
            LinearLayout gbCard = Ui.card(this);
            gbCard.addView(Ui.heading(this, "brain", "Your gut-brain connection"));
            for (GutBrain.HabitStatus h : gb.habits(result)) {
                if (!h.risk || shownRisks >= 2) continue;
                shownRisks++;
                gbCard.addView(Ui.text(this, h.info.optString("name"), 15, true));
                TextView t = Ui.text(this, h.info.optString("risk"), 14, false);
                t.setPadding(0, 0, 0, Ui.dp(this, 8));
                gbCard.addView(t);
            }
            if (shownRisks == 0) {
                gbCard.addView(Ui.text(this, "Your habits look good for your gut-brain axis. See what your meals add in the Gut-Brain tab.", 14, false));
            }
            Button gbBtn = Ui.secondaryButton(this, "Open Gut-Brain");
            gbBtn.setOnClickListener(v -> open(GutBrainActivity.class));
            gbCard.addView(gbBtn);
            page.addView(gbCard);
        } catch (Exception ignored) {
        }

        TextView note = Ui.muted(this, "This score comes from the Gut Dysbiosis Screening Tool (GDST). "
                + "It is for learning about your habits and is not a medical diagnosis. "
                + "Talk to a doctor about any symptoms that worry you.", 13);
        note.setPadding(Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8));
        page.addView(note);

        Button food = Ui.primaryButton(this, "Check a food");
        food.setOnClickListener(v -> open(FoodCheckActivity.class));
        page.addView(food);
        // After setting up, ask once whether they'd like to share anonymously (optional)
        if (!DataShare.hasAnswered(this)) {
            page.post(() -> DataShare.askConsent(this, null));
        }

        Button home = Ui.secondaryButton(this, "Go to home");
        home.setOnClickListener(v -> open(HomeActivity.class));
        page.addView(home);
    }

    /** "Higher than X% of the 108 young adults in the study" from assets/cohort_scores.json. */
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
