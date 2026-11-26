package com.example.gutbrainscanner;

import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Research library: studies our team checked (verified) plus new ones found automatically on PubMed
 * that haven't been reviewed yet. Comes from the team's Google Sheet.
 */
public class ResearchActivity extends BaseActivity {

    private LinearLayout body;
    private TextView status;
    private GutBrain gb;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        setupPage("Research", TAB_OTHER);
        try {
            gb = GutBrain.load(this);
        } catch (Exception ignored) {
        }
        Ui.title(page, "Research library", "New studies are found on PubMed every day. Our team checks each one "
                + "before it's marked as verified.");

        LinearLayout how = Ui.addCard(page);
        how.addView(Ui.heading(this, "info", "How this works"));
        how.addView(Ui.bullet(this, "search", Ui.PRIMARY,
                "Every morning, our research sheet searches PubMed for new reviews and clinical trials on the gut, diet and the brain."));
        how.addView(Ui.bullet(this, "check", Ui.GOOD,
                "A team member writes a plain-English takeaway, and a second team member checks it. Then it's verified."));
        how.addView(Ui.bullet(this, "alert", Ui.OKAY,
                "New studies show up first as \"Not yet reviewed\". Treat those as news, not advice."));

        status = Ui.muted(this, "", 13);
        status.setPadding(Ui.dp(this, 4), Ui.dp(this, 6), 0, Ui.dp(this, 2));
        page.addView(status);
        Button refresh = Ui.secondaryButton(this, "Check for new research");
        refresh.setOnClickListener(v -> load(true));
        page.addView(refresh);

        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        page.addView(body);

        JSONObject cached = Research.cached(this);
        if (cached != null) show(cached);
        if (cached == null || Research.stale(this)) load(cached == null);
    }

    private void load(boolean showProgress) {
        if (showProgress) status.setText(L.t("Checking for new research..."));
        new Thread(() -> {
            JSONObject feed = null;
            String err = null;
            try {
                feed = Research.download(this);
            } catch (Exception e) {
                err = e.getMessage();
            }
            final JSONObject f = feed;
            final String e2 = err;
            runOnUiThread(() -> {
                if (isFinishing()) return;
                if (f != null) {
                    show(f);
                } else if (Research.cached(this) == null) {
                    status.setText(L.t("Couldn't load the research feed. Check your internet connection and try again."));
                } else {
                    status.setText(L.t("Showing saved research. Couldn't check for new studies right now."));
                }
            });
        }).start();
    }

    private void show(JSONObject feed) {
        body.removeAllViews();
        long at = Research.cachedAt(this);
        status.setText(at == 0 ? "" : L.f("Updated {0}", L.date(new java.util.Date(at))));

        JSONArray verified = feed.optJSONArray("verified");
        JSONArray fresh = feed.optJSONArray("newStudies");

        // ---- Verified, grouped by topic
        body.addView(Ui.overline(this, "Verified by our team"));
        if (verified == null || verified.length() == 0) {
            LinearLayout empty = Ui.addCard(body);
            empty.addView(Ui.muted(this, "No verified studies yet. Our team is reviewing the first ones.", 14));
        } else {
            Map<String, List<JSONObject>> byTopic = new LinkedHashMap<>();
            for (int i = verified.length() - 1; i >= 0; i--) {
                JSONObject s = verified.optJSONObject(i);
                if (s == null) continue;
                String topic = s.optString("topic", "Other");
                if (!byTopic.containsKey(topic)) byTopic.put(topic, new ArrayList<>());
                byTopic.get(topic).add(s);
            }
            for (Map.Entry<String, List<JSONObject>> e : byTopic.entrySet()) {
                TextView t = Ui.text(this, e.getKey(), 15, true);
                t.setPadding(Ui.dp(this, 4), Ui.dp(this, 10), 0, Ui.dp(this, 2));
                body.addView(t);
                for (JSONObject s : e.getValue()) body.addView(verifiedCard(s));
            }
        }

        // ---- New, not yet reviewed
        body.addView(Ui.overline(this, "New, not yet reviewed"));
        if (fresh == null || fresh.length() == 0) {
            LinearLayout empty = Ui.addCard(body);
            empty.addView(Ui.muted(this, "Nothing new right now.", 14));
        } else {
            LinearLayout list = Ui.addCard(body);
            for (int i = 0; i < Math.min(20, fresh.length()); i++) {
                JSONObject s = fresh.optJSONObject(i);
                if (s == null) continue;
                if (i > 0) list.addView(Ui.divider(this));
                list.addView(Ui.badge(this, L.t("Not yet reviewed"), Ui.OKAY));
                TextView title = Ui.text(this, s.optString("title"), 15, true);
                title.setPadding(0, Ui.dp(this, 4), 0, 0);
                list.addView(title);
                list.addView(Ui.muted(this, meta(s), 13));
                final String url = s.optString("link");
                TextView open = Ui.link(this, "Read on PubMed", "external");
                open.setOnClickListener(v -> GutBrainViews.openLink(this, url));
                list.addView(open);
            }
        }
    }

    private LinearLayout verifiedCard(JSONObject s) {
        LinearLayout card = Ui.card(this);
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(Ui.icon(this, "check", 18, Ui.GOOD));
        TextView v = Ui.colored(this, L.t("Verified"), 12, Ui.GOOD, true);
        v.setPadding(Ui.dp(this, 6), 0, Ui.dp(this, 8), 0);
        top.addView(v);
        top.addView(GutBrainViews.evidenceBadge(this, gb, s.optString("evidence")));
        card.addView(top);
        TextView take = Ui.text(this, "", 16, true);
        take.setText(Research.takeaway(s)); // already in the chosen language
        take.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 4));
        card.addView(take);
        TextView title = Ui.muted(this, "", 13);
        title.setText(s.optString("title"));
        card.addView(title);
        card.addView(Ui.muted(this, meta(s), 12));
        final String url = s.optString("link");
        TextView open = Ui.link(this, "Read the study", "external");
        open.setOnClickListener(x -> GutBrainViews.openLink(this, url));
        card.addView(open);
        return card;
    }

    private static String meta(JSONObject s) {
        StringBuilder b = new StringBuilder();
        if (!s.optString("journal").isEmpty()) b.append(s.optString("journal"));
        if (!s.optString("year").isEmpty()) b.append(b.length() > 0 ? " · " : "").append(s.optString("year"));
        if (!s.optString("type").isEmpty()) b.append(b.length() > 0 ? " · " : "").append(L.t(s.optString("type")));
        return b.toString();
    }
}
