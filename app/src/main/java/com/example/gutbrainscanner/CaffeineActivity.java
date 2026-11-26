package com.example.gutbrainscanner;

import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Caffeine and energy drink tracker: today's total against a safe limit, the week, and the research. */
public class CaffeineActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        setupPage("Caffeine", TAB_OTHER);
        build();
    }

    private void build() {
        page.removeAllViews();
        boolean teen = Underage.isOn(this);
        int limit = Caffeine.limit(this);
        int today = Caffeine.total(this, 0);

        Ui.title(page, "Caffeine tracker", teen
                ? "Teens should have no more than 100 mg a day."
                : "Most adults should stay under 400 mg a day.");

        // ---- Today
        LinearLayout todayCard = Ui.addCard(page);
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.BOTTOM);
        TextView big = Ui.text(this, String.valueOf(today), 40, true);
        top.addView(big);
        TextView unit = Ui.muted(this, L.f("mg of {0} mg today", limit), 15);
        unit.setPadding(Ui.dp(this, 8), 0, 0, Ui.dp(this, 8));
        top.addView(unit);
        todayCard.addView(top);
        int color = today > limit ? Ui.BAD : today > limit * 0.75 ? Ui.OKAY : Ui.GOOD;
        todayCard.addView(Ui.bar(this, today, limit, color));
        String status;
        if (today == 0) status = "Nothing logged today.";
        else if (today > limit) status = "Over the daily limit. Too much caffeine can cause a racing heart, anxiety, an upset stomach and poor sleep.";
        else if (today > limit * 0.75) status = "Close to the daily limit.";
        else status = "Within the daily limit.";
        todayCard.addView(Ui.text(this, status, 15, false));

        // Late caffeine warning
        boolean late = false;
        boolean energy = false;
        JSONArray log = Caffeine.log(this);
        long[] range = Caffeine.dayRange(0);
        for (int i = 0; i < log.length(); i++) {
            JSONObject e = log.optJSONObject(i);
            if (e == null || e.optLong("time") < range[0]) continue;
            if (Caffeine.late(e.optLong("time"))) late = true;
            if (e.optBoolean("energy")) energy = true;
        }
        if (late) {
            todayCard.addView(Ui.bullet(this, "clock", Ui.OKAY,
                    "You had caffeine after 4 PM. In a sleep study, caffeine even 6 hours before bed cut sleep by about an hour."));
        }
        if (energy && teen) {
            todayCard.addView(Ui.bullet(this, "alert", Ui.BAD,
                    "Pediatricians say energy drinks have no place in kids' and teens' diets."));
        }

        // ---- Add a drink
        page.addView(Ui.overline(this, "Add a drink"));
        LinearLayout addCard = Ui.addCard(page);
        addCard.addView(Ui.muted(this, "Typical amounts. Drinks vary a lot, so check the label when you can.", 13));
        FlowLayout chips = new FlowLayout(this);
        for (Object[] d : Caffeine.DRINKS) {
            final String name = (String) d[0];
            final int mg = (Integer) d[1];
            final boolean isEnergy = ((Integer) d[2]) == 1;
            TextView chip = Ui.chip(this, L.t(name) + " · " + mg + " mg", false);
            chip.setOnClickListener(v -> {
                Caffeine.add(this, name, mg, isEnergy);
                Dialogs.toast(this, L.f("Added {0} mg", mg));
                build();
            });
            chips.addView(chip);
        }
        addCard.addView(chips);
        TextView custom = Ui.link(this, "Enter a different amount", "chevron_right");
        custom.setOnClickListener(v -> customAmount());
        addCard.addView(custom);

        // ---- This week
        page.addView(Ui.overline(this, "Last 7 days"));
        LinearLayout week = Ui.addCard(page);
        SimpleDateFormat day = new SimpleDateFormat("EEE", Locale.getDefault());
        for (int i = 6; i >= 0; i--) {
            int mg = Caffeine.total(this, i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView name = Ui.muted(this, i == 0 ? L.t("Today") : day.format(new Date(Caffeine.dayRange(i)[0])), 13);
            row.addView(name, new LinearLayout.LayoutParams(Ui.dp(this, 52), LinearLayout.LayoutParams.WRAP_CONTENT));
            LinearLayout bar = Ui.bar(this, mg, Math.max(limit, 1), mg > limit ? Ui.BAD : Ui.PRIMARY);
            row.addView(bar, new LinearLayout.LayoutParams(0, Ui.dp(this, 6), 1f));
            TextView v = Ui.text(this, mg + " mg", 13, false);
            v.setGravity(Gravity.END);
            row.addView(v, new LinearLayout.LayoutParams(Ui.dp(this, 64), LinearLayout.LayoutParams.WRAP_CONTENT));
            week.addView(row);
        }

        // ---- Today's entries
        if (today > 0) {
            page.addView(Ui.overline(this, "Today's drinks"));
            LinearLayout list = Ui.addCard(page);
            SimpleDateFormat time = new SimpleDateFormat("h:mm a", Locale.getDefault());
            for (int i = log.length() - 1; i >= 0; i--) {
                JSONObject e = log.optJSONObject(i);
                if (e == null || e.optLong("time") < range[0]) continue;
                final long t = e.optLong("time");
                LinearLayout row = Ui.menuRow(this, "clock", L.t(e.optString("name")) + " · " + e.optInt("mg") + " mg",
                        time.format(new Date(t)));
                row.setOnClickListener(v -> Dialogs.message(this, "Remove this drink?", e.optString("name"),
                        "Remove", () -> {
                            Caffeine.remove(this, t);
                            build();
                        }, "Cancel", null));
                list.addView(row);
            }
        }

        // ---- Why it matters
        page.addView(Ui.overline(this, "Caffeine, your gut and your brain"));
        LinearLayout why = Ui.addCard(page);
        why.addView(Ui.bullet(this, "brain", Ui.PRIMARY,
                "Caffeine blocks adenosine, a chemical that makes you feel sleepy. That's why it wakes you up, and why late caffeine hurts sleep."));
        why.addView(Ui.bullet(this, "gut", Ui.PRIMARY,
                "Too much can upset your stomach. Coffee and tea also contain polyphenols that gut bacteria use."));
        why.addView(Ui.bullet(this, "pulse", Ui.OKAY,
                "Too much caffeine in teens can cause a racing heart, anxiety and sleep problems."));
        try {
            GutBrain gb = GutBrain.load(this);
            org.json.JSONArray ids = new org.json.JSONArray();
            ids.put("fda_caffeine");
            ids.put("aap2011");
            ids.put("drake2013");
            GutBrainViews.addSources(this, gb, why, ids);
        } catch (Exception ignored) {
        }
    }

    private void customAmount() {
        String[] shown = new String[61];
        for (int i = 0; i < shown.length; i++) shown[i] = (i * 5) + " mg";
        final android.widget.NumberPicker wheel = Dialogs.wheel(this, shown);
        wheel.setValue(10);
        Dialogs.custom(this, "How much caffeine?", wheel, "Add", () -> {
            int mg = wheel.getValue() * 5;
            if (mg > 0) {
                Caffeine.add(this, "Other drink", mg, false);
                build();
            }
        }, "Cancel", null);
    }
}
