package com.example.gutbrainscanner;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Home: greeting, score at a glance, the main "log a meal" action, and links to everything else. */
public class HomeActivity extends BaseActivity {

    private LinearLayout scoreArea;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        setupPage("GutBrainScanner", TAB_HOME);

        Ui.title(page, greeting(), new SimpleDateFormat("EEEE, MMMM d", Locale.US).format(new Date()));
        if (Underage.isOn(this)) {
            android.widget.TextView badge = Ui.badge(this, "Under-18 mode", Ui.PRIMARY);
            badge.setCompoundDrawables(Icons.get(this, "lock", Ui.PRIMARY, 14), null, null, null);
            badge.setCompoundDrawablePadding(Ui.dp(this, 6));
            badge.setOnClickListener(v -> SettingsActivity.showUnderageInfo(this));
            page.addView(badge);
        }

        scoreArea = new LinearLayout(this);
        scoreArea.setOrientation(LinearLayout.VERTICAL);
        page.addView(scoreArea);

        // ---- Main action
        LinearLayout log = Ui.hero(this, "Log a meal", "Snap a photo of your plate and the app identifies the food, "
                + "explains how it affects your gut and brain, and adds it to your log.");
        Button snap = Ui.primaryButton(this, "Take a photo");
        snap.setOnClickListener(v -> open(new Intent(this, FoodCheckActivity.class)
                .putExtra(FoodCheckActivity.EXTRA_START_PHOTO, true)));
        Button type = Ui.secondaryButton(this, "Type it instead");
        type.setOnClickListener(v -> open(FoodCheckActivity.class));
        LinearLayout buttons = Ui.row(this, snap, type);
        buttons.setPadding(0, Ui.dp(this, 10), 0, 0);
        log.addView(buttons);
        page.addView(log);

        // ---- Explore
        page.addView(Ui.overline(this, "Explore"));
        LinearLayout menu = Ui.addCard(page);
        menu.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 8));
        if (Underage.isOn(this)) {
            addRow(menu, "book", "Student Mode", "School lunches, exam week, stress and your gut",
                    new Intent(this, StudentActivity.class), true);
        }
        addRow(menu, "brain", "Gut-Brain", "What's in your meals and how it reaches your brain",
                new Intent(this, GutBrainActivity.class), true);
        addRow(menu, "chart", "My gut this week", "Logged foods, habits and the DI-GM checklist",
                new Intent(this, ExplainActivity.class), true);
        addRow(menu, "pulse", "My gut health score", "Full results and what to work on",
                new Intent(this, ResultActivity.class), true);
        addRow(menu, "clock", "Caffeine tracker", "Coffee, tea, soda and energy drinks vs. a safe daily limit",
                new Intent(this, CaffeineActivity.class), true);
        addRow(menu, "flask", "Research library", "New studies, checked by our team",
                new Intent(this, ResearchActivity.class), !Underage.isOn(this));
        if (!Underage.isOn(this)) {
            addRow(menu, "book", "Student Mode", "School lunches, exam week, stress and your gut",
                    new Intent(this, StudentActivity.class), false);
        }

        page.addView(Ui.overline(this, "Your profile"));
        LinearLayout profile = Ui.addCard(page);
        profile.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 8));
        addRow(profile, "edit", "Update my answers", "Changed a habit? Update diet, lifestyle and symptoms",
                new Intent(this, MainActivity.class).putExtra(MainActivity.EXTRA_MODE, MainActivity.MODE_UPDATE), true);
        addRow(profile, "book", "Sources", "The research and data behind the app",
                new Intent(this, SourcesActivity.class), true);
        addRow(profile, "external", "Doctor/Parent Report", "Make a PDF summary to share",
                new Intent(this, ReportActivity.class), true);
        addRow(profile, "refresh", "Retake the full survey", "Start over from the beginning",
                new Intent(this, MainActivity.class).putExtra(MainActivity.EXTRA_MODE, MainActivity.MODE_RETAKE), false);
    }

    private static String greeting() {
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (h < 12) return "Good morning";
        if (h < 18) return "Good afternoon";
        return "Good evening";
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (scoreArea == null) return;
        DataShare.sendIfDue(this); // only if the user agreed to share
        scoreArea.removeAllViews();
        Survey.Result r = GutStore.getResult(this);
        LinearLayout card = Ui.addCard(scoreArea);
        if (r == null) {
            card.addView(Ui.text(this, "Take the survey to get your gut health score.", 15, false));
            return;
        }
        int color = Ui.PRIMARY;
        String label = "";
        try {
            JSONObject cat = Survey.load(this).categoryFor(r.total);
            color = Color.parseColor(cat.optString("color", "#2F6B4F"));
            label = cat.optString("label");
        } catch (Exception ignored) {
        }
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(Ui.scoreBadge(this, String.valueOf(r.total), color));
        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        words.addView(Ui.muted(this, "Gut health score", 13));
        words.addView(Ui.text(this, label, 17, true));
        words.addView(Ui.link(this, "View results", "chevron_right"));
        row.addView(words, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(row);
        card.setClickable(true);
        card.setOnClickListener(v -> open(ResultActivity.class));
    }

    private void addRow(LinearLayout parent, String icon, String title, String subtitle, Intent target, boolean divider) {
        LinearLayout row = Ui.menuRow(this, icon, title, subtitle);
        row.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        row.setOnClickListener(v -> open(target));
        parent.addView(row);
        if (divider) {
            android.view.View d = Ui.divider(this);
            ((LinearLayout.LayoutParams) d.getLayoutParams()).setMargins(Ui.dp(this, 56), 0, 0, 0);
            parent.addView(d);
        }
    }

    // Home is the first screen, so Back closes the app (without saving Home to the Forward list)
    @Override
    protected void onBackButton() {
        finish();
    }
}
