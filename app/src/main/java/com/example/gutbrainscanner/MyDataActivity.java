package com.example.gutbrainscanner;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Everything the app has saved for this account, in plain language, plus controls to delete it. */
public class MyDataActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setupPage("My data", TAB_OTHER);

        JSONObject acc = Accounts.current(this);
        if (acc == null) return;
        SimpleDateFormat day = new SimpleDateFormat("MMM d, yyyy", Locale.US);

        Ui.title(page, acc.optString("name"), "Account created " + day.format(new Date(acc.optLong("created"))));

        // ---- Account and sharing
        LinearLayout account = Ui.addCard(page);
        account.addView(Ui.heading(this, "lock", "Account"));
        account.addView(row("Name", acc.optString("name")));
        account.addView(row("Password", "Saved only as a secure hash"));
        account.addView(row("Stored", "Only on this phone"));
        if (acc.has("birthday")) account.addView(row("Birthday", acc.optString("birthday")));
        account.addView(row("Under-18 mode", Underage.isOn(this) ? "On" : "Off"));
        account.addView(row("Research sharing", Underage.isOn(this) ? "Not available (Under-18 mode)"
                : DataShare.isOn(this) ? "On (anonymous)" : "Off"));

        // ---- Survey answers
        Survey survey;
        Map<String, Object> answers;
        try {
            survey = Survey.load(this);
            answers = GutStore.getAnswers(this, survey);
        } catch (Exception e) {
            page.addView(Ui.text(this, "Could not load your answers.", 15, false));
            return;
        }
        page.addView(Ui.overline(this, "Survey answers"));
        JSONArray steps = survey.steps();
        for (int s = 0; s < steps.length(); s++) {
            JSONObject step = steps.optJSONObject(s);
            LinearLayout card = Ui.addCard(page);
            card.addView(Ui.heading(this, step.optString("title")));
            JSONArray qs = step.optJSONArray("questions");
            for (int i = 0; i < qs.length(); i++) {
                JSONObject q = qs.optJSONObject(i);
                String a = Survey.describe(q, answers.get(q.optString("id")));
                TextView question = Ui.muted(this, q.optString("text"), 13);
                question.setPadding(0, Ui.dp(this, 8), 0, 0);
                card.addView(question);
                card.addView(Ui.text(this, a.isEmpty() ? "Not answered" : a, 15, true));
            }
        }

        // ---- Scores
        JSONArray history = GutStore.getScoreHistory(this);
        if (history.length() > 0) {
            page.addView(Ui.overline(this, "Score history"));
            LinearLayout card = Ui.addCard(page);
            for (int i = history.length() - 1; i >= 0; i--) {
                JSONObject h = history.optJSONObject(i);
                card.addView(row(day.format(new Date(h.optLong("time"))), h.optInt("total") + " of 89"));
            }
        }

        // ---- Food log
        List<JSONObject> foods = GutStore.recentFoods(this, 3650, System.currentTimeMillis());
        page.addView(Ui.overline(this, "Food log (" + foods.size() + ")"));
        LinearLayout foodCard = Ui.addCard(page);
        if (foods.isEmpty()) foodCard.addView(Ui.muted(this, "No foods logged yet.", 14));
        int shown = 0;
        for (JSONObject f : foods) {
            if (shown++ >= 30) {
                foodCard.addView(Ui.muted(this, "and " + (foods.size() - 30) + " more", 13));
                break;
            }
            foodCard.addView(row(f.optString("name"), day.format(new Date(f.optLong("time")))));
        }

        // ---- What sharing would send
        page.addView(Ui.overline(this, "What anonymous sharing sends"));
        LinearLayout share = Ui.addCard(page);
        if (Underage.isOn(this)) {
            share.addView(Ui.text(this, "Nothing. Under-18 mode is on, so your data is never shared.", 14, false));
        } else {
        share.addView(Ui.text(this, DataShare.isOn(this)
                ? "Sharing is on. This is exactly what the research team receives, with no name or password:"
                : "Sharing is off, so nothing is sent. If you turn it on, this is exactly what would be sent:", 14, false));
        try {
            TextView json = Ui.muted(this, DataShare.buildPayload(this).toString(2), 11);
            json.setTypeface(android.graphics.Typeface.MONOSPACE);
            json.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
            json.setBackground(Ui.rounded(Ui.BG, 10, this));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, Ui.dp(this, 10), 0, 0);
            share.addView(json, lp);
        } catch (Exception ignored) {
        }
        }

        // ---- Delete
        page.addView(Ui.overline(this, "Delete"));
        LinearLayout del = Ui.addCard(page);
        Button clearFoods = Ui.secondaryButton(this, "Delete my food log");
        clearFoods.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Delete food log?")
                .setMessage("This removes every food you've logged. It can't be undone.")
                .setPositiveButton("Delete", (d, w) -> {
                    GutStore.clearFoods(this);
                    recreate();
                })
                .setNegativeButton("Cancel", null)
                .show());
        del.addView(clearFoods);
        Button delete = Ui.secondaryButton(this, "Delete my account");
        delete.setTextColor(Ui.BAD);
        delete.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Delete account?")
                .setMessage("This deletes your account, survey answers, scores and food log from this phone. "
                        + "It can't be undone. (Anything already shared anonymously can't be linked back to you.)")
                .setPositiveButton("Delete account", (d, w) -> {
                    Accounts.deleteCurrent(this);
                    Toast.makeText(this, "Account deleted", Toast.LENGTH_SHORT).show();
                    Intent i = new Intent(this, LoginActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(i);
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show());
        del.addView(delete);
    }

    private LinearLayout row(String label, String value) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        r.addView(Ui.muted(this, label, 14), new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView v = Ui.text(this, value, 14, true);
        v.setGravity(Gravity.END);
        r.addView(v, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        return r;
    }
}
