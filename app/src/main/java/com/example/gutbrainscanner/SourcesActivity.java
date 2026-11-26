package com.example.gutbrainscanner;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** Lists every source of data and research used in the app (from assets/sources.json). */
public class SourcesActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        setupPage("Sources", TAB_OTHER);

        JSONObject data;
        try {
            data = new JSONObject(Survey.readAsset(this, "sources.json"));
        } catch (Exception e) {
            page.addView(Ui.text(this, "Could not load sources.json: " + e.getMessage(), 15, false));
            return;
        }

        Ui.title(page, "Where our data comes from", data.optString("intro"));
        LinearLayout feed = Ui.addCard(page);
        feed.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 8));
        LinearLayout feedRow = Ui.menuRow(this, "flask", "Research library", "New studies found daily, checked by our team");
        feedRow.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        feedRow.setOnClickListener(v -> open(ResearchActivity.class));
        feed.addView(feedRow);

        JSONArray groups = data.optJSONArray("groups");
        for (int g = 0; g < groups.length(); g++) {
            JSONObject group = groups.optJSONObject(g);
            page.addView(Ui.overline(this, group.optString("title")));

            JSONArray sources = group.optJSONArray("sources");
            for (int i = 0; i < sources.length(); i++) {
                JSONObject s = sources.optJSONObject(i);
                LinearLayout card = Ui.addCard(page);
                card.addView(Ui.heading(this, s.optString("title")));
                card.addView(Ui.muted(this, s.optString("citation"), 13));
                TextView used = Ui.text(this, "How we use it: " + s.optString("usedFor"), 15, false);
                used.setPadding(0, Ui.dp(this, 8), 0, 0);
                card.addView(used);
                final String url = s.optString("url");
                if (!url.isEmpty()) {
                    TextView link = Ui.link(this, "Open source", "external");
                    card.addView(link);
                    card.setClickable(true);
                    card.setOnClickListener(v -> openLink(url));
                }
            }
        }

        // ---- Gut-brain research (from gutbrain.json)
        try {
            GutBrain gb = GutBrain.load(this);
            page.addView(Ui.overline(this, "Gut-brain research"));
            page.addView(Ui.muted(this, "Used in the Gut-Brain tab. Universities and research institutes are named in each citation.", 14));
            JSONObject srcs = gb.data.optJSONObject("sources");
            for (String id : GutStore.keys(srcs)) {
                JSONObject src = srcs.optJSONObject(id);
                LinearLayout card = Ui.addCard(page);
                card.addView(Ui.heading(this, src.optString("title")));
                card.addView(Ui.muted(this, src.optString("citation"), 13));
                final String url = src.optString("url");
                TextView link = Ui.link(this, "Open source", "external");
                card.addView(link);
                card.setClickable(true);
                card.setOnClickListener(v -> openLink(url));
            }
        } catch (Exception ignored) {
        }

        TextView note = Ui.muted(this, data.optString("note"), 13);
        note.setPadding(Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 4), 0);
        page.addView(note);
    }

    private void openLink(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            Dialogs.toast(this, "No browser found to open " + url);
        }
    }
}
