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
    /** Opened right after creating an account (or signing in before agreeing): shows both documents + Agree/Decline. */
    public static final String EXTRA_ACCEPT = "accept";
    public static final String TERMS = "terms";
    public static final String PRIVACY = "privacy";

    /** Saved per account when someone agrees, so we can ask again if the terms change. */
    public static final String KEY_ACCEPTED = "terms_version_accepted";

    public static boolean hasAccepted(Context c) {
        try {
            return Integer.parseInt(GutStore.getValue(c, KEY_ACCEPTED, "0")) >= currentVersion(c);
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public static int currentVersion(Context c) {
        try {
            return new JSONObject(Survey.readAsset(c, "terms.json")).optInt("version", 1);
        } catch (Exception e) {
            return 1;
        }
    }

    private boolean acceptMode;

    /** Both documents, then "I agree" (continue to the survey) or "Decline". */
    private void buildAcceptScreen() {
        acceptMode = true;
        JSONObject all;
        try {
            all = new JSONObject(Survey.readAsset(this, "terms.json"));
        } catch (Exception e) {
            setupPage("Terms");
            page.addView(Ui.text(this, "Could not load terms.json: " + e.getMessage(), 15, false));
            return;
        }
        setupPage("Terms and privacy");
        Ui.title(page, "Before you start", "Please read our Terms of Use and Privacy Policy. Last updated "
                + all.optString("updated") + ".");
        if (!"en".equals(L.code())) {
            TextView en = Ui.muted(this, "These terms are shown in English, which is the official version.", 13);
            en.setPadding(Ui.dp(this, 2), 0, 0, Ui.dp(this, 10));
            page.addView(en);
        }
        if (Underage.isOn(this)) {
            page.addView(Ui.hero(this, "Under-18 mode is on",
                    "Because you're under 18, please read these with a parent or guardian. In Under-18 mode, "
                            + "your data always stays on this phone and is never shared."));
        }
        for (String key : new String[]{TERMS, PRIVACY}) {
            JSONObject doc = all.optJSONObject(key);
            page.addView(Ui.overline(this, doc.optString("title")));
            LinearLayout card = Ui.addCard(page);
            card.addView(Ui.muted(this, doc.optString("intro"), 14));
            JSONArray sections = doc.optJSONArray("sections");
            for (int i = 0; i < sections.length(); i++) {
                JSONObject s = sections.optJSONObject(i);
                TextView h = Ui.text(this, s.optString("title"), 15, true);
                h.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 4));
                card.addView(h);
                card.addView(Ui.text(this, s.optString("body"), 14, false));
            }
        }
        android.widget.Button agree = Ui.primaryButton(this, "I agree");
        agree.setOnClickListener(v -> {
            GutStore.setValue(this, KEY_ACCEPTED, String.valueOf(currentVersion(this)));
            LoginActivity.routeIntoApp(this);
        });
        page.addView(agree);
        android.widget.Button decline = Ui.secondaryButton(this, "Decline");
        decline.setOnClickListener(v -> decline());
        page.addView(decline);
        page.addView(Ui.muted(this, "You need to agree to use GutBrainScanner. If you decline, "
                + "a new account is removed from this phone.", 13));
    }

    private void decline() {
        // A brand-new account (no survey yet) is removed; an older one is just signed out
        if (GutStore.hasResult(this)) Accounts.signOut(this);
        else Accounts.deleteCurrent(this);
        android.content.Intent i = new android.content.Intent(this, LoginActivity.class);
        i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    @Override
    protected void onBackButton() {
        if (acceptMode) decline();
        else super.onBackButton();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        String which = getIntent().getStringExtra(EXTRA_DOC);
        if (which == null) which = TERMS;
        if (getIntent().getBooleanExtra(EXTRA_ACCEPT, false)) {
            buildAcceptScreen();
            return;
        }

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
        if (!"en".equals(L.code())) {
            TextView en = Ui.muted(this, "These terms are shown in English, which is the official version.", 13);
            en.setPadding(Ui.dp(this, 2), 0, 0, Ui.dp(this, 10));
            page.addView(en);
        }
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
