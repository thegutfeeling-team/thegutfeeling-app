package com.example.gutbrainscanner;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Build;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.NumberPicker;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Quick input styles for the survey: tap chips, dropdown pickers, multi-select lists and scroll wheels.
 * Answers are saved in exactly the same format as before (index, set of indexes, number, text),
 * so scoring and data quality don't change.
 */
public final class SurveyInputs {

    private SurveyInputs() {
    }

    // ---------------------------------------------------------------- chips (short single / multi choice)

    /** Single choice as tap chips. */
    public static View singleChips(Activity a, JSONObject q, Map<String, Object> answers) {
        final String id = q.optString("id");
        JSONArray options = q.optJSONArray("options");
        FlowLayout flow = flow(a);
        final List<TextView> chips = new ArrayList<>();
        for (int i = 0; i < options.length(); i++) {
            final int index = i;
            Object saved = answers.get(id);
            TextView chip = Ui.chip(a, options.optJSONObject(i).optString("label"),
                    saved instanceof Integer && (Integer) saved == i);
            chip.setOnClickListener(v -> {
                answers.put(id, index);
                for (int j = 0; j < chips.size(); j++) Ui.styleChip(a, chips.get(j), j == index);
            });
            chips.add(chip);
            flow.addView(chip);
        }
        return flow;
    }

    /** Multi-select as tap chips ("None" clears the others, and the others clear "None"). */
    public static View multiChips(Activity a, JSONObject q, Map<String, Object> answers) {
        final String id = q.optString("id");
        final JSONArray options = q.optJSONArray("options");
        final Set<Integer> selected = currentSet(answers.get(id));
        FlowLayout flow = flow(a);
        final List<TextView> chips = new ArrayList<>();
        for (int i = 0; i < options.length(); i++) {
            final int index = i;
            TextView chip = Ui.chip(a, options.optJSONObject(i).optString("label"), selected.contains(i));
            chip.setOnClickListener(v -> {
                toggle(options, selected, index);
                for (int j = 0; j < chips.size(); j++) Ui.styleChip(a, chips.get(j), selected.contains(j));
                save(answers, id, selected);
            });
            chips.add(chip);
            flow.addView(chip);
        }
        return flow;
    }

    /** A number picked from a few chips, e.g. meals per day 1-6+. Saved as a number. */
    public static View numberChips(Activity a, JSONObject q, Map<String, Object> answers) {
        final String id = q.optString("id");
        JSONArray values = q.optJSONArray("values");
        JSONArray labels = q.optJSONArray("labels");
        FlowLayout flow = flow(a);
        final List<TextView> chips = new ArrayList<>();
        for (int i = 0; i < values.length(); i++) {
            final double value = values.optDouble(i);
            Object saved = answers.get(id);
            boolean on = saved instanceof Double && Math.abs((Double) saved - value) < 0.01;
            TextView chip = Ui.chip(a, labels.optString(i), on);
            chip.setMinWidth(Ui.dp(a, 48));
            chip.setGravity(Gravity.CENTER);
            final int index = i;
            chip.setOnClickListener(v -> {
                answers.put(id, value);
                for (int j = 0; j < chips.size(); j++) Ui.styleChip(a, chips.get(j), j == index);
            });
            chips.add(chip);
            flow.addView(chip);
        }
        if (q.has("unit")) {
            TextView unit = Ui.muted(a, q.optString("unit") + " per day", 13);
            unit.setPadding(0, Ui.dp(a, 10), 0, 0);
            flow.addView(unit);
        }
        return flow;
    }

    // ---------------------------------------------------------------- dropdowns (long lists)

    /** Single choice from a long list: a field that opens a picker. */
    public static View select(Activity a, JSONObject q, Map<String, Object> answers) {
        final String id = q.optString("id");
        final JSONArray options = q.optJSONArray("options");
        final String[] labels = labels(options);
        Object saved = answers.get(id);
        final TextView field = field(a, saved instanceof Integer ? labels[(Integer) saved] : null, "Select one");
        field.setOnClickListener(v -> {
            Object cur = answers.get(id);
            int checked = cur instanceof Integer ? (Integer) cur : -1;
            new AlertDialog.Builder(a)
                    .setTitle(q.optString("text"))
                    .setSingleChoiceItems(labels, checked, (d, which) -> {
                        answers.put(id, which);
                        setValue(field, labels[which]);
                        d.dismiss();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
        return field;
    }

    /** Multi-select from a long list: a field showing the choices, opening a checklist. */
    public static View sheet(Activity a, JSONObject q, Map<String, Object> answers) {
        final String id = q.optString("id");
        final JSONArray options = q.optJSONArray("options");
        final String[] labels = labels(options);
        final TextView field = field(a, summary(labels, currentSet(answers.get(id))), "Tap to choose");
        field.setOnClickListener(v -> {
            final Set<Integer> working = new HashSet<>(currentSet(answers.get(id)));
            final boolean[] checked = new boolean[labels.length];
            for (int i : working) if (i < checked.length) checked[i] = true;
            final AlertDialog[] holder = new AlertDialog[1];
            holder[0] = new AlertDialog.Builder(a)
                    .setTitle(q.optString("text"))
                    .setMultiChoiceItems(labels, checked, (d, which, isChecked) -> {
                        if (isChecked) {
                            working.add(which);
                            // "None of these" can't be picked together with anything else
                            boolean exclusive = options.optJSONObject(which).optBoolean("exclusive");
                            for (int j2 = 0; j2 < labels.length; j2++) {
                                if (j2 == which) continue;
                                if (exclusive || options.optJSONObject(j2).optBoolean("exclusive")) working.remove(j2);
                            }
                        } else {
                            working.remove(which);
                        }
                        ListView list = holder[0].getListView();
                        for (int j2 = 0; j2 < labels.length; j2++) {
                            boolean on = working.contains(j2);
                            if (checked[j2] != on) {
                                checked[j2] = on;
                                list.setItemChecked(j2, on);
                            }
                        }
                    })
                    .setPositiveButton("Done", (d, w) -> {
                        save(answers, id, working);
                        setValue(field, summary(labels, working));
                    })
                    .setNegativeButton("Cancel", null)
                    .create();
            holder[0].show();
        });
        return field;
    }

    /** Country picker (saved as the country's name, the same as typing it). */
    public static View country(Activity a, JSONObject q, Map<String, Object> answers, Runnable onChange) {
        final String id = q.optString("id");
        final String[] countries = countries();
        Object saved = answers.get(id);
        final TextView field = field(a, saved instanceof String ? (String) saved : null, "Select your country");
        field.setOnClickListener(v -> {
            Object cur = answers.get(id);
            int checked = -1;
            for (int i = 0; i < countries.length; i++) if (countries[i].equals(cur)) checked = i;
            new AlertDialog.Builder(a)
                    .setTitle("Which country do you live in?")
                    .setSingleChoiceItems(countries, checked, (d, which) -> {
                        answers.put(id, countries[which]);
                        setValue(field, countries[which]);
                        d.dismiss();
                        if (onChange != null) onChange.run();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
        return field;
    }

    /** State picker for the U.S., a text box for other countries. Saved as text either way. */
    public static View region(Activity a, JSONObject q, Map<String, Object> answers) {
        final String id = q.optString("id");
        Object saved = answers.get(id);
        if ("United States".equals(answers.get("country"))) {
            final String[] states = US_STATES;
            final TextView field = field(a, saved instanceof String ? (String) saved : null, "Select your state");
            field.setOnClickListener(v -> {
                Object cur = answers.get(id);
                int checked = -1;
                for (int i = 0; i < states.length; i++) if (states[i].equals(cur)) checked = i;
                new AlertDialog.Builder(a)
                        .setTitle("Which state?")
                        .setSingleChoiceItems(states, checked, (d, which) -> {
                            answers.put(id, states[which]);
                            setValue(field, states[which]);
                            d.dismiss();
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            });
            return field;
        }
        EditText e = new EditText(a);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        e.setHint("State, province or region (optional)");
        e.setTextColor(Ui.TEXT);
        e.setHintTextColor(Ui.MUTED);
        e.setBackground(Ui.rounded(Ui.BG, 12, a));
        int p = Ui.dp(a, 12);
        e.setPadding(p, p, p, p);
        if (saved instanceof String) e.setText((String) saved);
        e.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int c, int af) { }
            public void onTextChanged(CharSequence s, int st, int b, int c) { }
            public void afterTextChanged(Editable s) {
                String t = s.toString().trim();
                if (t.isEmpty()) answers.remove(id);
                else answers.put(id, t);
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, Ui.dp(a, 8), 0, 0);
        e.setLayoutParams(lp);
        return e;
    }

    // ---------------------------------------------------------------- wheels

    /** Age as a scroll wheel. Starts blank ("–") unless we already know it, so nothing is guessed. */
    public static View ageWheel(Activity a, JSONObject q, Map<String, Object> answers) {
        final String id = q.optString("id");
        final int min = q.optInt("min", 13), max = q.optInt("max", 100);
        String[] shown = new String[max - min + 2];
        shown[0] = "–";
        for (int i = 0; i <= max - min; i++) shown[i + 1] = String.valueOf(min + i);
        NumberPicker p = wheel(a, shown);
        Object saved = answers.get(id);
        if (saved instanceof Double) {
            int v = (int) Math.round((Double) saved);
            if (v >= min && v <= max) p.setValue(v - min + 1);
        }
        p.setOnValueChangedListener((picker, oldV, newV) -> {
            if (newV == 0) answers.remove(id);
            else answers.put(id, (double) (min + newV - 1));
        });
        LinearLayout row = centered(a);
        row.addView(p);
        TextView unit = Ui.muted(a, "years old", 15);
        unit.setPadding(Ui.dp(a, 12), 0, 0, 0);
        row.addView(unit);
        if (saved instanceof Double) {
            TextView note = Ui.muted(a, "Filled in from your birthday", 12);
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.addView(row);
            note.setGravity(Gravity.CENTER);
            col.addView(note);
            return col;
        }
        return row;
    }

    /** Height with feet/inches wheels, or a centimeter wheel. Saved in centimeters, like before. */
    public static View heightWheel(Activity a, JSONObject q, Map<String, Object> answers, Map<String, String> memory) {
        final String id = q.optString("id");
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);

        final boolean[] metric = {"cm".equals(memory.get("unit"))};
        FlowLayout units = flow(a);
        final TextView ftIn = Ui.chip(a, "ft / in", !metric[0]);
        final TextView cm = Ui.chip(a, "cm", metric[0]);
        units.addView(ftIn);
        units.addView(cm);
        col.addView(units);

        final LinearLayout wheels = centered(a);
        col.addView(wheels);

        final Runnable[] build = new Runnable[1];
        build[0] = () -> {
            wheels.removeAllViews();
            Object saved = answers.get(id);
            if (metric[0]) {
                String[] shown = new String[132];
                shown[0] = "–";
                for (int i = 1; i < shown.length; i++) shown[i] = String.valueOf(99 + i); // 100..230
                NumberPicker p = wheel(a, shown);
                if (saved instanceof Double) p.setValue(clamp((int) Math.round((Double) saved) - 99, 0, shown.length - 1));
                p.setOnValueChangedListener((pk, o, n) -> {
                    if (n == 0) answers.remove(id);
                    else answers.put(id, (double) (99 + n));
                });
                wheels.addView(p);
                wheels.addView(unitLabel(a, "cm"));
            } else {
                String[] feet = {"–", "3", "4", "5", "6", "7"};
                String[] inches = new String[13];
                inches[0] = "–";
                for (int i = 0; i < 12; i++) inches[i + 1] = String.valueOf(i);
                final NumberPicker pf = wheel(a, feet);
                final NumberPicker pi = wheel(a, inches);
                if (saved instanceof Double) {
                    int totalIn = (int) Math.round((Double) saved / 2.54);
                    pf.setValue(clamp(totalIn / 12 - 2, 0, feet.length - 1));
                    pi.setValue(clamp(totalIn % 12 + 1, 0, inches.length - 1));
                }
                NumberPicker.OnValueChangeListener update = (pk, o, n) -> {
                    if (pf.getValue() == 0) {
                        answers.remove(id);
                        return;
                    }
                    if (pi.getValue() == 0) pi.setValue(1); // feet chosen: inches start at 0
                    int ft = pf.getValue() + 2;
                    int in = pi.getValue() - 1;
                    answers.put(id, ft * 30.48 + in * 2.54);
                };
                pf.setOnValueChangedListener(update);
                pi.setOnValueChangedListener(update);
                wheels.addView(pf);
                wheels.addView(unitLabel(a, "ft"));
                wheels.addView(pi);
                wheels.addView(unitLabel(a, "in"));
            }
        };
        ftIn.setOnClickListener(v -> {
            metric[0] = false;
            memory.put("unit", "ft");
            Ui.styleChip(a, ftIn, true);
            Ui.styleChip(a, cm, false);
            build[0].run();
        });
        cm.setOnClickListener(v -> {
            metric[0] = true;
            memory.put("unit", "cm");
            Ui.styleChip(a, ftIn, false);
            Ui.styleChip(a, cm, true);
            build[0].run();
        });
        build[0].run();
        return col;
    }

    // ---------------------------------------------------------------- helpers

    private static NumberPicker wheel(Activity a, String[] shown) {
        NumberPicker p = new NumberPicker(a);
        p.setMinValue(0);
        p.setMaxValue(shown.length - 1);
        p.setDisplayedValues(shown);
        p.setWrapSelectorWheel(false);
        p.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS); // no keyboard popping up
        if (Build.VERSION.SDK_INT >= 29) p.setTextColor(Ui.TEXT);
        return p;
    }

    private static TextView unitLabel(Activity a, String text) {
        TextView t = Ui.muted(a, text, 15);
        t.setPadding(Ui.dp(a, 6), 0, Ui.dp(a, 14), 0);
        return t;
    }

    private static LinearLayout centered(Activity a) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, Ui.dp(a, 4), 0, 0);
        return row;
    }

    private static FlowLayout flow(Activity a) {
        FlowLayout f = new FlowLayout(a);
        f.setPadding(0, Ui.dp(a, 10), 0, Ui.dp(a, 2));
        return f;
    }

    /** A rounded field with a chevron, showing the current value or a placeholder. */
    private static TextView field(Activity a, String value, String placeholder) {
        TextView f = Ui.text(a, value == null || value.isEmpty() ? placeholder : value, 15, false);
        f.setTextColor(value == null || value.isEmpty() ? Ui.MUTED : Ui.TEXT);
        f.setTag(placeholder);
        f.setBackground(Ui.rounded(Ui.BG, 12, a));
        int p = Ui.dp(a, 14);
        f.setPadding(p, p, p, p);
        f.setCompoundDrawables(null, null, Icons.get(a, "chevron_down", Ui.MUTED, 18), null);
        f.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, Ui.dp(a, 10), 0, 0);
        f.setLayoutParams(lp);
        f.setClickable(true);
        return f;
    }

    private static void setValue(TextView field, String value) {
        boolean empty = value == null || value.isEmpty();
        field.setText(empty ? String.valueOf(field.getTag()) : value);
        field.setTextColor(empty ? Ui.MUTED : Ui.TEXT);
    }

    private static String[] labels(JSONArray options) {
        String[] out = new String[options.length()];
        for (int i = 0; i < out.length; i++) out[i] = options.optJSONObject(i).optString("label");
        return out;
    }

    private static String summary(String[] labels, Set<Integer> selected) {
        if (selected.isEmpty()) return null;
        List<Integer> sorted = new ArrayList<>(selected);
        Collections.sort(sorted);
        List<String> names = new ArrayList<>();
        for (int i : sorted) if (i < labels.length) names.add(labels[i]);
        return String.join(", ", names);
    }

    @SuppressWarnings("unchecked")
    private static Set<Integer> currentSet(Object o) {
        return o instanceof Set ? new HashSet<>((Set<Integer>) o) : new HashSet<>();
    }

    private static void toggle(JSONArray options, Set<Integer> selected, int index) {
        if (selected.contains(index)) {
            selected.remove(index);
            return;
        }
        selected.add(index);
        boolean exclusive = options.optJSONObject(index).optBoolean("exclusive");
        for (int j = 0; j < options.length(); j++) {
            if (j == index) continue;
            if (exclusive || options.optJSONObject(j).optBoolean("exclusive")) selected.remove(j);
        }
    }

    private static void save(Map<String, Object> answers, String id, Set<Integer> selected) {
        if (selected.isEmpty()) answers.remove(id);
        else answers.put(id, new HashSet<>(selected));
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    /** Country names from the phone's own list, United States first. */
    static String[] countries() {
        List<String> names = new ArrayList<>();
        for (String code : Locale.getISOCountries()) {
            String n = new Locale("", code).getDisplayCountry(Locale.US);
            if (!n.isEmpty() && !n.equals("United States")) names.add(n);
        }
        Collections.sort(names);
        names.add(0, "United States");
        names.add("Other");
        return names.toArray(new String[0]);
    }

    static final String[] US_STATES = {"Alabama", "Alaska", "Arizona", "Arkansas", "California", "Colorado",
            "Connecticut", "Delaware", "District of Columbia", "Florida", "Georgia", "Hawaii", "Idaho", "Illinois",
            "Indiana", "Iowa", "Kansas", "Kentucky", "Louisiana", "Maine", "Maryland", "Massachusetts", "Michigan",
            "Minnesota", "Mississippi", "Missouri", "Montana", "Nebraska", "Nevada", "New Hampshire", "New Jersey",
            "New Mexico", "New York", "North Carolina", "North Dakota", "Ohio", "Oklahoma", "Oregon", "Pennsylvania",
            "Rhode Island", "South Carolina", "South Dakota", "Tennessee", "Texas", "Utah", "Vermont", "Virginia",
            "Washington", "West Virginia", "Wisconsin", "Wyoming", "Puerto Rico", "Other U.S. territory"};
}
