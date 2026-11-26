package com.example.gutbrainscanner;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;


import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The Gut Health Survey: one step per page, built from assets/survey.json.
 * Opened with EXTRA_MODE = MODE_UPDATE it shows only the questions that can change
 * (habits, diet, symptoms, medications), pre-filled with the saved answers.
 */
public class MainActivity extends BaseActivity {

    public static final String EXTRA_MODE = "mode";
    public static final String MODE_UPDATE = "update";
    public static final String MODE_RETAKE = "retake";

    private Survey survey;
    private boolean updateMode;
    private final List<Integer> visibleSteps = new ArrayList<>();
    private int step = 0; // index into visibleSteps
    private final Map<String, Object> answers = new HashMap<>();
    // Raw text typed into the height boxes, so it survives Back/Next
    private final Map<String, String> heightText = new HashMap<>();

    private TextView stepLabel;
    private TextView stepTitle;
    private LinearLayout progress;
    private LinearLayout questionList;
    private Button backButton;
    private Button nextButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String mode = getIntent().getStringExtra(EXTRA_MODE);
        // Already took the survey? Go straight to the home screen.
        if (mode == null && GutStore.hasResult(this)) {
            startActivity(new Intent(this, HomeActivity.class));
            finish();
            return;
        }
        updateMode = MODE_UPDATE.equals(mode);

        try {
            survey = Survey.load(this);
        } catch (Exception e) {
            Toast.makeText(this, "Could not load survey.json: " + e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }

        if (updateMode) answers.putAll(GutStore.getAnswers(this, survey));
        // Fill in age from the birthday given at sign-up
        Integer birthdayAge = Accounts.age(this);
        if (!answers.containsKey("age") && birthdayAge != null) answers.put("age", (double) birthdayAge);
        for (int i = 0; i < survey.steps().length(); i++) {
            if (!updateMode || stepHasUpdatable(i)) visibleSteps.add(i);
        }

        setupPage(updateMode ? "Update my answers" : survey.root.optString("title"));

        stepLabel = Ui.muted(this, "", 14);
        page.addView(stepLabel);
        progress = new LinearLayout(this);
        progress.setOrientation(LinearLayout.VERTICAL);
        page.addView(progress);
        stepTitle = Ui.text(this, "", 24, true);
        stepTitle.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
        page.addView(stepTitle);
        if (updateMode) {
            page.addView(Ui.muted(this, "Only the answers that can change are shown. Your other answers stay the same.", 14));
        }

        questionList = new LinearLayout(this);
        questionList.setOrientation(LinearLayout.VERTICAL);
        page.addView(questionList);

        backButton = Ui.secondaryButton(this, "Back");
        backButton.setOnClickListener(v -> onBackButton());
        nextButton = Ui.primaryButton(this, "Next");
        nextButton.setOnClickListener(v -> onNext());
        page.addView(Ui.row(this, backButton, nextButton));

        showStep();
    }

    // Top-bar arrows (and the phone's back gesture) move between survey steps
    @Override
    protected void onBackButton() {
        if (step > 0) {
            step--;
            showStep();
        } else {
            goBack();
        }
    }

    @Override
    protected void onForwardButton() {
        if (step < visibleSteps.size() - 1) onNext();
        else super.onForwardButton();
    }

    @Override
    protected boolean canGoForward() {
        return (survey != null && step < visibleSteps.size() - 1) || super.canGoForward();
    }

    private boolean stepHasUpdatable(int stepIndex) {
        JSONArray qs = survey.steps().optJSONObject(stepIndex).optJSONArray("questions");
        for (int i = 0; i < qs.length(); i++) {
            if (qs.optJSONObject(i).optBoolean("updatable")) return true;
        }
        return false;
    }

    private JSONObject currentStep() {
        return survey.steps().optJSONObject(visibleSteps.get(step));
    }

    private JSONArray currentQuestions() {
        return currentStep().optJSONArray("questions");
    }

    /** In update mode, permanent questions (birth, surgeries, location...) are hidden. */
    private boolean isShown(JSONObject q) {
        // Under-18 mode: the substance-use question is not asked
        if ("substances".equals(q.optString("id")) && Underage.isOn(this, answers)) return false;
        return !updateMode || q.optBoolean("updatable");
    }

    private void showStep() {
        int total = visibleSteps.size();
        stepLabel.setText("Step " + (step + 1) + " of " + total);
        progress.removeAllViews();
        progress.addView(Ui.bar(this, step + 1, total, Ui.PRIMARY));
        stepTitle.setText(currentStep().optString("title"));
        backButton.setText(step == 0 ? "Cancel" : "Back");
        nextButton.setText(step == total - 1 ? (updateMode ? "Save changes" : "See my results") : "Next");
        refreshForward();

        questionList.removeAllViews();
        JSONArray questions = currentQuestions();
        for (int i = 0; i < questions.length(); i++) {
            JSONObject q = questions.optJSONObject(i);
            if (isShown(q)) questionList.addView(buildQuestion(q));
        }
        scroll.scrollTo(0, 0);
    }

    // ---------------------------------------------------------------- question views

    private View buildQuestion(JSONObject q) {
        LinearLayout box = Ui.card(this);

        String label = q.optString("text") + (q.optBoolean("required") ? " *" : "");
        box.addView(Ui.text(this, label, 17, true));
        if (q.has("hint")) {
            box.addView(Ui.muted(this, q.optString("hint"), 13));
        }

        String type = q.optString("type");
        String ui = q.optString("ui");
        JSONArray options = q.optJSONArray("options");
        int count = options == null ? 0 : options.length();
        switch (type) {
            case "single":
                // Long lists open a picker; short ones are tap chips
                box.addView("select".equals(ui) || count > 7
                        ? SurveyInputs.select(this, q, answers) : SurveyInputs.singleChips(this, q, answers));
                break;
            case "multi":
                box.addView("sheet".equals(ui) || count > 12
                        ? SurveyInputs.sheet(this, q, answers) : SurveyInputs.multiChips(this, q, answers));
                break;
            case "number":
                if ("wheel".equals(ui)) box.addView(SurveyInputs.ageWheel(this, q, answers));
                else if ("numberChips".equals(ui)) box.addView(SurveyInputs.numberChips(this, q, answers));
                else box.addView(buildNumber(q));
                break;
            case "height":
                box.addView(SurveyInputs.heightWheel(this, q, answers, heightText));
                break;
            default:
                if ("country".equals(ui)) {
                    box.addView(SurveyInputs.country(this, q, answers, this::refreshRegion));
                } else if ("region".equals(ui)) {
                    regionBox = new LinearLayout(this);
                    regionBox.setOrientation(LinearLayout.VERTICAL);
                    regionQuestion = q;
                    regionBox.addView(SurveyInputs.region(this, q, answers));
                    box.addView(regionBox);
                } else {
                    box.addView(buildText(q));
                }
        }
        return box;
    }

    // The state/region box changes when the country changes (state list for the U.S., text box elsewhere)
    private LinearLayout regionBox;
    private JSONObject regionQuestion;

    private void refreshRegion() {
        if (regionBox == null || regionQuestion == null) return;
        answers.remove(regionQuestion.optString("id"));
        regionBox.removeAllViews();
        regionBox.addView(SurveyInputs.region(this, regionQuestion, answers));
    }

    private View buildSingle(JSONObject q) {
        final String id = q.optString("id");
        JSONArray options = q.optJSONArray("options");
        RadioGroup group = new RadioGroup(this);
        Object saved = answers.get(id);
        for (int i = 0; i < options.length(); i++) {
            final int index = i;
            RadioButton rb = new RadioButton(this);
            rb.setId(View.generateViewId());
            rb.setText(options.optJSONObject(i).optString("label"));
            rb.setTextSize(15);
            rb.setTextColor(Ui.TEXT);
            rb.setButtonTintList(android.content.res.ColorStateList.valueOf(Ui.PRIMARY));
            rb.setPadding(Ui.dp(this, 4), Ui.dp(this, 6), 0, Ui.dp(this, 6));
            group.addView(rb);
            if (saved instanceof Integer && (Integer) saved == i) rb.setChecked(true);
            rb.setOnCheckedChangeListener((button, isChecked) -> {
                if (isChecked) answers.put(id, index);
            });
        }
        return group;
    }

    private void buildMulti(JSONObject q, LinearLayout box) {
        final String id = q.optString("id");
        final JSONArray options = q.optJSONArray("options");
        final List<CheckBox> boxes = new ArrayList<>();
        Object saved = answers.get(id);
        final Set<Integer> selected = saved instanceof Set ? castSet(saved) : new HashSet<>();

        for (int i = 0; i < options.length(); i++) {
            final int index = i;
            final boolean exclusive = options.optJSONObject(i).optBoolean("exclusive");
            CheckBox cb = new CheckBox(this);
            cb.setText(options.optJSONObject(i).optString("label"));
            cb.setTextSize(15);
            cb.setTextColor(Ui.TEXT);
            cb.setButtonTintList(android.content.res.ColorStateList.valueOf(Ui.PRIMARY));
            cb.setPadding(Ui.dp(this, 4), Ui.dp(this, 6), 0, Ui.dp(this, 6));
            cb.setChecked(selected.contains(i));
            cb.setOnCheckedChangeListener((button, isChecked) -> {
                if (isChecked) {
                    selected.add(index);
                    // "None" clears everything else; anything else clears "None"
                    for (int j = 0; j < boxes.size(); j++) {
                        boolean otherExclusive = options.optJSONObject(j).optBoolean("exclusive");
                        if (j != index && (exclusive || otherExclusive) && boxes.get(j).isChecked()) {
                            boxes.get(j).setChecked(false);
                        }
                    }
                } else {
                    selected.remove(index);
                }
                if (selected.isEmpty()) answers.remove(id);
                else answers.put(id, selected);
            });
            boxes.add(cb);
            box.addView(cb);
        }
    }

    @SuppressWarnings("unchecked")
    private static Set<Integer> castSet(Object o) {
        return (Set<Integer>) o;
    }

    private View buildNumber(JSONObject q) {
        final String id = q.optString("id");
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        EditText field = new EditText(this);
        styleField(field);
        field.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        field.setMinWidth(Ui.dp(this, 100));
        Object saved = answers.get(id);
        if (saved instanceof Double) field.setText(formatNumber((Double) saved));
        field.addTextChangedListener(new SimpleWatcher(s -> {
            Double v = parse(s);
            if (v == null) answers.remove(id);
            else answers.put(id, v);
        }));
        row.addView(field);
        if (q.has("unit")) row.addView(Ui.text(this, "  " + q.optString("unit"), 15, false));
        return row;
    }

    private View buildText(JSONObject q) {
        final String id = q.optString("id");
        EditText field = new EditText(this);
        styleField(field);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        Object saved = answers.get(id);
        if (saved instanceof String) field.setText((String) saved);
        field.addTextChangedListener(new SimpleWatcher(s -> {
            if (s.trim().isEmpty()) answers.remove(id);
            else answers.put(id, s.trim());
        }));
        return field;
    }

    /** Height in ft + in, or cm. Saved as centimetres under the question id. */
    private View buildHeight(JSONObject q) {
        final String id = q.optString("id");
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        final EditText ft = heightField("ft");
        final EditText in = heightField("in");
        final EditText cm = heightField("cm");
        Runnable update = () -> {
            Double cmVal = parse(cm.getText().toString());
            Double ftVal = parse(ft.getText().toString());
            Double inVal = parse(in.getText().toString());
            heightText.put("ft", ft.getText().toString());
            heightText.put("in", in.getText().toString());
            heightText.put("cm", cm.getText().toString());
            if (cmVal != null) answers.put(id, cmVal);
            else if (ftVal != null) answers.put(id, ftVal * 30.48 + (inVal == null ? 0 : inVal * 2.54));
            else answers.remove(id);
        };
        for (EditText e : new EditText[]{ft, in, cm}) {
            e.addTextChangedListener(new SimpleWatcher(s -> update.run()));
        }
        row.addView(ft);
        row.addView(Ui.text(this, " ft  ", 15, false));
        row.addView(in);
        row.addView(Ui.text(this, " in    or  ", 15, false));
        row.addView(cm);
        row.addView(Ui.text(this, " cm", 15, false));
        return row;
    }

    private EditText heightField(String key) {
        EditText e = new EditText(this);
        styleField(e);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        e.setMinWidth(Ui.dp(this, 56));
        String saved = heightText.get(key);
        if (saved != null) e.setText(saved);
        return e;
    }

    /** Theme colors for text boxes (needed for the dark theme). */
    private void styleField(EditText e) {
        e.setTextColor(Ui.TEXT);
        e.setHintTextColor(Ui.MUTED);
        e.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Ui.PRIMARY));
    }

    // ---------------------------------------------------------------- navigation

    private void onNext() {
        String missing = firstMissingRequired();
        if (missing != null) {
            Toast.makeText(this, "Please answer: " + missing, Toast.LENGTH_LONG).show();
            return;
        }
        if (step < visibleSteps.size() - 1) {
            step++;
            showStep();
        } else {
            finishSurvey();
        }
    }

    private String firstMissingRequired() {
        JSONArray questions = currentQuestions();
        for (int i = 0; i < questions.length(); i++) {
            JSONObject q = questions.optJSONObject(i);
            if (isShown(q) && q.optBoolean("required") && !answers.containsKey(q.optString("id"))) {
                return q.optString("text");
            }
        }
        return null;
    }

    private void finishSurvey() {
        if (Underage.isOn(this, answers)) answers.remove("substances");
        Survey.Result result = survey.score(answers);
        try {
            GutStore.saveSurvey(this, result, answers, updateMode);
        } catch (JSONException e) {
            Toast.makeText(this, "Could not save results", Toast.LENGTH_LONG).show();
            return;
        }
        DataShare.sendNow(this); // only does something if the user agreed to share
        open(new Intent(this, ResultActivity.class));
        finish();
    }

    // ---------------------------------------------------------------- small utilities

    private static Double parse(String s) {
        try {
            return s == null || s.trim().isEmpty() ? null : Double.parseDouble(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String formatNumber(double d) {
        return d == Math.floor(d) ? String.valueOf((long) d) : String.valueOf(d);
    }

    /** TextWatcher that only cares about the new text. */
    private static class SimpleWatcher implements TextWatcher {
        interface OnText {
            void changed(String text);
        }

        private final OnText callback;

        SimpleWatcher(OnText callback) {
            this.callback = callback;
        }

        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
        }

        @Override
        public void afterTextChanged(Editable s) {
            callback.changed(s.toString());
        }
    }
}
