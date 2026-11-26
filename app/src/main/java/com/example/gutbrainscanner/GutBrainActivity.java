package com.example.gutbrainscanner;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Gut-Brain tab: type a meal's ingredients and see which compounds are in them, what they do to
 * your gut bacteria and what that may mean for your brain, with the research behind each claim.
 * Also explains how your habits (alcohol, smoking, stress, sleep...) affect the gut-brain axis.
 */
public class GutBrainActivity extends BaseActivity {

    public static final String EXTRA_MEAL = "meal";

    private GutBrain gb;
    private FoodAnalyzer analyzer;
    private EditText mealField;
    private LinearLayout resultBox;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        setupPage("Gut-Brain", TAB_BRAIN);

        try {
            gb = GutBrain.load(this);
            analyzer = new FoodAnalyzer(new JSONObject(Survey.readAsset(this, "foods.json")));
        } catch (Exception e) {
            page.addView(Ui.text(this, "Could not load gut-brain data: " + e.getMessage(), 15, false));
            return;
        }

        Ui.title(page, "Gut-Brain", "How what you eat and do reaches your brain, with the research behind it.");
        LinearLayout quick = Ui.addCard(page);
        quick.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 8));
        LinearLayout watch = Ui.menuRow(this, "pulse", "Watch food reach your brain", "An animated walk through each step");
        watch.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        watch.setOnClickListener(v -> open(PathwayActivity.class));
        quick.addView(watch);
        quick.addView(Ui.divider(this));
        LinearLayout lib = Ui.menuRow(this, "flask", "Research library", "New studies, checked by our team");
        lib.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        lib.setOnClickListener(v -> open(ResearchActivity.class));
        quick.addView(lib);

        // ---- What is the gut-brain axis?
        LinearLayout intro = Ui.addCard(page);
        intro.addView(Ui.heading(this, "pulse", "How your gut talks to your brain"));
        intro.addView(Ui.text(this, gb.data.optString("intro"), 15, false));
        GutBrainViews.addSources(this, gb, intro, gb.data.optJSONArray("introSources"));

        // ---- Meal analyzer
        LinearLayout analyzerCard = Ui.addCard(page);
        analyzerCard.addView(Ui.heading(this, "plate", "Analyze a meal"));
        analyzerCard.addView(Ui.muted(this, "List the ingredients, like \"salmon, spinach, brown rice, olive oil\".", 14));
        mealField = new EditText(this);
        mealField.setHint(L.t("Ingredients in your meal"));
        mealField.setInputType(InputType.TYPE_CLASS_TEXT);
        mealField.setTextColor(Ui.TEXT);
        mealField.setHintTextColor(Ui.MUTED);
        mealField.setBackground(Ui.rounded(Ui.BG, 14, this));
        int p = Ui.dp(this, 12);
        mealField.setPadding(p, p, p, p);
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        fp.setMargins(0, Ui.dp(this, 10), 0, Ui.dp(this, 4));
        analyzerCard.addView(mealField, fp);
        Button analyze = Ui.primaryButton(this, "Analyze");
        analyze.setOnClickListener(v -> analyze(mealField.getText().toString()));
        Button photo = Ui.secondaryButton(this, "Use a photo");
        photo.setOnClickListener(v -> open(new Intent(this, FoodCheckActivity.class)
                .putExtra(FoodCheckActivity.EXTRA_START_PHOTO, true)));
        analyzerCard.addView(Ui.row(this, analyze, photo));

        resultBox = new LinearLayout(this);
        resultBox.setOrientation(LinearLayout.VERTICAL);
        page.addView(resultBox);

        // ---- Habits from the survey
        addHabits();

        // ---- Whole-diet evidence
        JSONObject whole = gb.data.optJSONObject("wholeDiet");
        LinearLayout wholeCard = Ui.addCard(page);
        wholeCard.addView(Ui.heading(this, "leaf", whole.optString("title")));
        wholeCard.addView(Ui.text(this, whole.optString("text"), 15, false));
        wholeCard.addView(Ui.badge(this, gb.evidenceLabel("strong"), GutBrainViews.evidenceColor("strong")));
        GutBrainViews.addSources(this, gb, wholeCard, whole.optJSONArray("sources"));

        // ---- Compound library
        page.addView(Ui.overline(this, "Compound library"));
        for (String id : GutStore.keys(gb.data.optJSONObject("compounds"))) {
            page.addView(GutBrainViews.compoundCard(this, gb, id, false));
        }

        TextView note = Ui.muted(this, "This tab explains research for learning. It can't diagnose anything or "
                + "replace a doctor. Evidence labels show how sure scientists are about each link.", 13);
        note.setPadding(Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 4), 0);
        page.addView(note);

        // Opened from a food result: analyze that food right away
        String meal = getIntent().getStringExtra(EXTRA_MEAL);
        if (meal != null && !meal.isEmpty()) {
            mealField.setText(meal);
            analyze(meal);
        }
    }

    private void analyze(String meal) {
        if (meal.trim().isEmpty()) {
            Dialogs.toast(this, "Type your ingredients first");
            return;
        }
        resultBox.removeAllViews();
        FoodAnalyzer.Report r = analyzer.analyzeName(meal);
        LinearLayout head = Ui.addCard(resultBox);
        if (!r.recognized) {
            head.addView(Ui.heading(this, "I couldn't find those ingredients"));
            head.addView(Ui.text(this, "Try simpler names, like \"chicken, rice, broccoli\". "
                    + "You can also browse the compound library below.", 15, false));
            return;
        }
        List<String> ids = gb.compoundsFor(r.tags, r.compounds);
        String verdict = GutBrain.verdict(ids, gb);
        int color = Ui.levelColor(GutBrain.verdictLevel(verdict));
        head.addView(Ui.text(this, "Found: " + String.join(", ", r.matchedFoods), 15, true));
        head.addView(Ui.pill(this, verdict, color));
        if (ids.isEmpty()) {
            head.addView(Ui.text(this, "None of the compounds in the app's research library were found in this meal.", 15, false));
        } else {
            head.addView(Ui.muted(this, ids.size() + " compound" + (ids.size() == 1 ? "" : "s")
                    + " found. Tap a card to see the research.", 14));
        }
        Button log = Ui.secondaryButton(this, "Add this meal to my food log");
        log.setOnClickListener(btn -> {
            try {
                GutStore.addFood(this, FoodAnalyzer.toLogEntry(r, "gut-brain", System.currentTimeMillis()));
                Dialogs.toast(this, "Logged!");
                log.setEnabled(false);
                log.setAlpha(0.5f);
                log.setText(L.t("Added to your log"));
            } catch (Exception e) {
                Dialogs.toast(this, "Could not save");
            }
        });
        head.addView(log);

        for (int i = 0; i < ids.size(); i++) {
            resultBox.addView(GutBrainViews.compoundCard(this, gb, ids.get(i), i == 0));
        }
        scroll.post(() -> scroll.smoothScrollTo(0, resultBox.getTop()));
    }

    private void addHabits() {
        Survey survey;
        Survey.Result result = null;
        Map<String, Object> answers = null;
        try {
            survey = Survey.load(this);
            if (GutStore.hasResult(this)) {
                answers = GutStore.getAnswers(this, survey);
                result = survey.score(answers);
            }
        } catch (Exception e) {
            return;
        }
        page.addView(Ui.overline(this, "Your habits and your brain"));

        if (result == null) {
            LinearLayout c = Ui.addCard(page);
            c.addView(Ui.text(this, "Take the survey to see how your habits affect your gut-brain axis.", 15, false));
            return;
        }
        boolean teen = Underage.isOn(this);
        for (GutBrain.HabitStatus h : gb.habits(result)) {
            LinearLayout c = Ui.addCard(page);
            LinearLayout top = new LinearLayout(this);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(android.view.Gravity.CENTER_VERTICAL);
            top.addView(Ui.text(this, h.info.optString("name"), 16, true),
                    new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            top.addView(Ui.pill(this, h.risk ? "Worth working on" : "Doing well", h.risk ? Ui.BAD : Ui.GOOD));
            c.addView(top);
            c.addView(Ui.text(this, h.risk ? h.info.optString("risk") : h.info.optString("good"), 14, false));
            if (teen && h.info.has("teen")) {
                TextView tn = Ui.text(this, h.info.optString("teen"), 14, true);
                tn.setTextColor(Ui.PRIMARY_DARK);
                tn.setPadding(0, Ui.dp(this, 6), 0, 0);
                c.addView(tn);
            }
            if (h.risk) {
                String lvl = h.info.optString("evidence");
                c.addView(Ui.badge(this, gb.evidenceLabel(lvl), GutBrainViews.evidenceColor(lvl)));
                LinearLayout src = new LinearLayout(this);
                src.setOrientation(LinearLayout.VERTICAL);
                GutBrainViews.addSources(this, gb, src, h.info.optJSONArray("sources"));
                c.addView(src);
            }
        }

        if (teen) {
            LinearLayout c = Ui.addCard(page);
            c.addView(Ui.heading(this, "info", "Need to talk to someone?"));
            c.addView(Ui.text(this, gb.data.optString("teenHelp"), 14, false));
            return;
        }
        List<JSONObject> subs = gb.substances(survey, answers);
        if (!subs.isEmpty()) {
            LinearLayout c = Ui.addCard(page);
            c.addView(Ui.heading(this, "alert", "Substance use and your gut"));
            for (JSONObject s : subs) {
                c.addView(Ui.text(this, s.optString("name"), 16, true));
                c.addView(Ui.text(this, s.optString("text"), 14, false));
                c.addView(Ui.badge(this, gb.evidenceLabel(s.optString("evidence")), GutBrainViews.evidenceColor(s.optString("evidence"))));
                LinearLayout src = new LinearLayout(this);
                src.setOrientation(LinearLayout.VERTICAL);
                GutBrainViews.addSources(this, gb, src, s.optJSONArray("sources"));
                c.addView(src);
            }
            TextView help = Ui.text(this, gb.data.optString("helpline"), 14, true);
            help.setPadding(0, Ui.dp(this, 10), 0, 0);
            c.addView(help);
        }
    }

    /** Returns which compounds in a list are helpful vs harmful, for other screens' summaries. */
    static List<String> names(GutBrain gb, List<String> ids) {
        List<String> out = new ArrayList<>();
        for (String id : ids) {
            JSONObject c = gb.compound(id);
            if (c != null) out.add(c.optString("name"));
        }
        return out;
    }
}
