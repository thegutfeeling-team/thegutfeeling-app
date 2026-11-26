package com.example.gutbrainscanner;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** Shared cards for showing gut-brain research, used on several screens. */
public final class GutBrainViews {

    private GutBrainViews() {
    }

    /** Evidence-level badge ("Strong evidence" etc.). Works even if gutbrain.json didn't load. */
    public static TextView evidenceBadge(Activity a, GutBrain gb, String level) {
        String label = gb != null ? gb.evidenceLabel(level) : level;
        return Ui.badge(a, label, evidenceColor(level));
    }

    public static int evidenceColor(String level) {
        if ("strong".equals(level)) return Ui.GOOD;
        if ("moderate".equals(level)) return Ui.PRIMARY;
        return Ui.OKAY;
    }

    /** A full card for one compound: what it does in the gut, in the brain, evidence and sources. */
    public static LinearLayout compoundCard(Activity a, GutBrain gb, String id, boolean startOpen) {
        JSONObject c = gb.compound(id);
        LinearLayout card = Ui.card(a);
        if (c == null) return card;
        boolean good = c.optBoolean("good");
        LinearLayout top = new LinearLayout(a);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(android.view.Gravity.CENTER_VERTICAL);
        View dot = Ui.dot(a, good ? Ui.GOOD : Ui.BAD, 10);
        LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(Ui.dp(a, 10), Ui.dp(a, 10));
        dp.setMargins(0, 0, Ui.dp(a, 10), 0);
        top.addView(dot, dp);
        top.addView(Ui.text(a, c.optString("name"), 16, true),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(top);
        TextView role = Ui.colored(a, good ? "Supports the gut-brain axis" : "Can work against the gut-brain axis",
                13, good ? Ui.GOOD : Ui.BAD, true);
        role.setPadding(Ui.dp(a, 20), Ui.dp(a, 2), 0, Ui.dp(a, 4));
        card.addView(role);
        TextView sh = Ui.muted(a, c.optString("short"), 14);
        sh.setPadding(Ui.dp(a, 20), 0, 0, 0);
        card.addView(sh);

        LinearLayout details = new LinearLayout(a);
        details.setOrientation(LinearLayout.VERTICAL);
        details.addView(Ui.badge(a, gb.evidenceLabel(c.optString("evidence")), evidenceColor(c.optString("evidence"))));
        details.addView(label(a, "Found in"));
        details.addView(Ui.text(a, c.optString("foods"), 14, false));
        details.addView(label(a, "In your gut"));
        details.addView(Ui.text(a, c.optString("gut"), 14, false));
        details.addView(label(a, "For your brain"));
        details.addView(Ui.text(a, c.optString("brain"), 14, false));
        addSources(a, gb, details, c.optJSONArray("sources"));
        details.setVisibility(startOpen ? View.VISIBLE : View.GONE);
        card.addView(details);

        TextView more = Ui.link(a, startOpen ? "Show less" : "Show the research", startOpen ? "chevron_up" : "chevron_down");
        card.addView(more);
        card.setClickable(true);
        card.setOnClickListener(v -> {
            boolean open = details.getVisibility() == View.VISIBLE;
            details.setVisibility(open ? View.GONE : View.VISIBLE);
            more.setText(L.t(open ? "Show the research" : "Show less"));
            more.setCompoundDrawables(null, null, Icons.get(a, open ? "chevron_down" : "chevron_up", Ui.PRIMARY, 16), null);
        });
        return card;
    }

    /** Tappable list of sources. */
    public static void addSources(Activity a, GutBrain gb, LinearLayout parent, JSONArray ids) {
        if (ids == null || ids.length() == 0) return;
        parent.addView(label(a, "Sources"));
        for (int i = 0; i < ids.length(); i++) {
            JSONObject s = gb.source(ids.optString(i));
            if (s == null) continue;
            TextView t = Ui.link(a, s.optString("title"), "external");
            t.setTextSize(13);
            final String url = s.optString("url");
            t.setOnClickListener(v -> openLink(a, url));
            parent.addView(t);
            parent.addView(Ui.muted(a, s.optString("citation"), 12));
        }
    }

    public static void openLink(Activity a, String url) {
        if (url == null || url.isEmpty()) return;
        try {
            a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            Dialogs.toast(a, "No browser found to open " + url);
        }
    }

    private static TextView label(Activity a, String text) {
        TextView t = Ui.text(a, text.toUpperCase(java.util.Locale.US), 11, true);
        t.setTextColor(Ui.MUTED);
        t.setLetterSpacing(0.08f);
        t.setPadding(0, Ui.dp(a, 12), 0, Ui.dp(a, 2));
        return t;
    }
}
