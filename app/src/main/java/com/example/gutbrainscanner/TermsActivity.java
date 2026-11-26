package com.example.gutbrainscanner;

import android.content.Context;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** Shows the Terms of Use or the Privacy Policy (from assets/terms.json). Readable before signing in. */
public class TermsActivity extends BaseActivity {

    public static final String EXTRA_DOC = "doc";
    public static final String TERMS = "terms";
    public static final String PRIVACY = "privacy";

    /** Saved per account when someone agrees, so we can ask again if the terms change. */
    public static final String KEY_ACCEPTED = "terms_version_accepted";

    public static int currentVersion(Context c) {
        try {
            return new JSONObject(Survey.readAsset(c, "terms.json")).optInt("version", 1);
        } catch (Exception e) {
            return 1;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String which = getIntent().getStringExtra(EXTRA_DOC);
        if (which == null) which = TERMS;

        JSONObject all;
        try {
            all = new JSONObject(Survey.readAsset(this, "terms.json"));
        } catch (Exception e) {
            setupPage("Terms");
            page.addView(Ui.text(this, "Could not load terms.json: " + e.getMessage(), 15, false));
            return;
        }
        JSONObject doc = all.optJSONObject(which);
        setupPage(doc.optString("title"), Accounts.current(this) == null ? TAB_NONE : TAB_OTHER);

        Ui.title(page, doc.optString("title"), "Last updated " + all.optString("updated"));
        LinearLayout intro = Ui.hero(this, "In short", doc.optString("intro"));
        page.addView(intro);

        LinearLayout card = Ui.addCard(page);
        JSONArray sections = doc.optJSONArray("sections");
        for (int i = 0; i < sections.length(); i++) {
            JSONObject s = sections.optJSONObject(i);
            TextView h = Ui.text(this, s.optString("title"), 16, true);
            h.setPadding(0, i == 0 ? 0 : Ui.dp(this, 16), 0, Ui.dp(this, 4));
            card.addView(h);
            card.addView(Ui.text(this, s.optString("body"), 15, false));
        }

        String contact = all.optString("contact").trim();
        LinearLayout questions = Ui.addCard(page);
        questions.addView(Ui.heading(this, "info", "Questions"));
        questions.addView(Ui.text(this, contact.isEmpty()
                ? "Contact the GutBrainScanner team through your Conrad Challenge team page."
                : "Email the GutBrainScanner team at " + contact + ".", 15, false));

        TextView other = Ui.link(this, TERMS.equals(which) ? "Read the Privacy Policy" : "Read the Terms of Use", "chevron_right");
        final String otherDoc = TERMS.equals(which) ? PRIVACY : TERMS;
        other.setOnClickListener(v -> open(new android.content.Intent(this, TermsActivity.class).putExtra(EXTRA_DOC, otherDoc)));
        page.addView(other);
    }
}
