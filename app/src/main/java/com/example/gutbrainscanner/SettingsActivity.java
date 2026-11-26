package com.example.gutbrainscanner;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

/** Settings: account, research sharing, theme (also changes the home-screen icon), and about. */
public class SettingsActivity extends BaseActivity {

    /** Explains what Under-18 mode changes. Also used from Home. */
    static void showUnderageInfo(android.app.Activity a) {
        Dialogs.message(a, "Under-18 mode",
                "Under-18 mode turns on when your birthday or survey age is under 18.\n\n"
                        + "In this mode:\n"
                        + "  - Your data always stays on this phone and is never shared\n"
                        + "  - The survey doesn't ask about substance use\n"
                        + "  - Information about alcohol and smoking is written for teens\n\n"
                        + "Everything else, like your score, food checks and the Gut-Brain tab, works the same.",
                "Got it", null, null, null);
    }

    private void showUnderageInfo() {
        showUnderageInfo(this);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        setupPage("Settings", TAB_SETTINGS);
        Ui.title(page, "Settings", null);

        // ---- Account
        JSONObject acc = Accounts.current(this);
        page.addView(Ui.overline(this, "Account"));
        LinearLayout account = Ui.addCard(page);
        account.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 8));
        LinearLayout who = Ui.menuRow(this, "user", acc == null ? "Not signed in" : acc.optString("name"),
                "View everything saved in your account");
        who.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        who.setOnClickListener(v -> open(MyDataActivity.class));
        account.addView(who);
        account.addView(Ui.divider(this));
        LinearLayout update = Ui.menuRow(this, "edit", "Update my answers", "Diet, lifestyle and symptoms");
        update.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        update.setOnClickListener(v -> open(new Intent(this, MainActivity.class)
                .putExtra(MainActivity.EXTRA_MODE, MainActivity.MODE_UPDATE)));
        account.addView(update);
        account.addView(Ui.divider(this));
        LinearLayout signOut = Ui.menuRow(this, "arrow_left", "Sign out", "Switch to another account on this phone");
        signOut.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        signOut.setOnClickListener(v -> {
            Accounts.signOut(this);
            Intent i = new Intent(this, LoginActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
            finish();
        });
        account.addView(signOut);

        // ---- Research sharing
        page.addView(Ui.overline(this, "Research sharing"));
        LinearLayout share = Ui.addCard(page);
        if (Underage.isOn(this)) {
            LinearLayout t = new LinearLayout(this);
            t.setOrientation(LinearLayout.HORIZONTAL);
            t.setGravity(Gravity.CENTER_VERTICAL);
            t.addView(Ui.text(this, "Anonymous sharing", 16, true),
                    new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            t.addView(Ui.pill(this, "Not available", Ui.MUTED));
            share.addView(t);
            share.addView(Ui.muted(this, "Under-18 mode is on, so your data always stays on this phone and is never "
                    + "shared. Everything else in the app works the same.", 14));
            TextView why = Ui.link(this, "About Under-18 mode", "chevron_right");
            why.setOnClickListener(v -> showUnderageInfo());
            share.addView(why);
        } else {
        boolean on = DataShare.isOn(this);
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(Ui.text(this, "Anonymous sharing", 16, true),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(Ui.pill(this, on ? "On" : "Off", on ? Ui.GOOD : Ui.MUTED));
        share.addView(top);
        share.addView(Ui.muted(this, "Optional. Sends your answers and scores without your name, password, "
                + "location or exact age. The app works the same either way.", 14));
        Button toggle = on ? Ui.secondaryButton(this, "Stop sharing") : Ui.primaryButton(this, "Share anonymously");
        toggle.setOnClickListener(v -> {
            if (DataShare.isOn(this)) {
                DataShare.turnOff(this);
                recreate();
            } else {
                DataShare.askConsent(this, this::recreate);
            }
        });
        share.addView(toggle);
        TextView see = Ui.link(this, "See exactly what is sent", "chevron_right");
        see.setOnClickListener(v -> open(MyDataActivity.class));
        share.addView(see);
        }

        // ---- Language
        page.addView(Ui.overline(this, "Language"));
        LinearLayout langCard = Ui.addCard(page);
        langCard.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 8));
        LinearLayout langRow = Ui.menuRow(this, "book", L.NAMES[L.index()], "Tap to change the app's language");
        langRow.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        langRow.setOnClickListener(v -> Dialogs.choice(this, "Language", L.NAMES, L.index(), which -> {
            L.set(this, L.CODES[which]);
            recreate();
        }));
        langCard.addView(langRow);
        if (!"en".equals(L.code())) {
            TextView note = Ui.muted(this, "Some research details are still in English, and translations may "
                    + "not be perfect. If something reads wrong, please tell us.", 13);
            note.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 6));
            langCard.addView(note);
        }

        // ---- Theme
        page.addView(Ui.overline(this, "Theme"));
        LinearLayout themeCard = Ui.addCard(page);
        themeCard.addView(Ui.muted(this, "Changes the colors of the app and its icon on your home screen.", 14));
        Themes.Theme current = Themes.current(this);
        for (Themes.Theme t : Themes.ALL) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
            boolean sel = t.id.equals(current.id);
            GradientDrawable rowBg = Ui.rounded(sel ? Ui.PRIMARY_SOFT : Ui.CARD, 12, this);
            rowBg.setStroke(Math.max(1, Ui.dp(this, 1)), sel ? Ui.PRIMARY : Ui.BORDER);
            row.setBackground(rowBg);

            // Preview of the app icon in this theme
            android.widget.ImageView preview = new android.widget.ImageView(this);
            preview.setImageDrawable(Icons.get("brain", 0xFFFFFFFF));
            preview.setBackground(Ui.rounded(t.dark ? t.bg : t.primary, 10, this));
            int ip = Ui.dp(this, 7);
            preview.setPadding(ip, ip, ip, ip);
            row.addView(preview, new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));

            TextView name = Ui.text(this, t.name, 15, sel);
            name.setPadding(Ui.dp(this, 14), 0, 0, 0);
            row.addView(name, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            if (sel) row.addView(Ui.icon(this, "check", 20, Ui.PRIMARY));

            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rp.setMargins(0, Ui.dp(this, 8), 0, 0);
            row.setClickable(true);
            row.setOnClickListener(v -> {
                if (t.id.equals(Themes.current(this).id)) return;
                Themes.set(this, t);
                AppIcon.apply(this, t);
                recreate();
            });
            themeCard.addView(row, rp);
        }

        // ---- About
        page.addView(Ui.overline(this, "About"));
        LinearLayout about = Ui.addCard(page);
        about.addView(Ui.text(this, "GutBrainScanner was built for the Conrad Challenge. It uses the Gut Dysbiosis "
                + "Screening Tool and published research to help you understand your gut and brain. "
                + "It is for learning, not a medical diagnosis.", 14, false));
        TextView sources = Ui.link(this, "See all sources", "chevron_right");
        sources.setOnClickListener(v -> open(SourcesActivity.class));
        about.addView(sources);
        TextView terms = Ui.link(this, "Terms of Use", "chevron_right");
        terms.setOnClickListener(v -> open(new Intent(this, TermsActivity.class)
                .putExtra(TermsActivity.EXTRA_DOC, TermsActivity.TERMS)));
        about.addView(terms);
        TextView privacy = Ui.link(this, "Privacy Policy", "chevron_right");
        privacy.setOnClickListener(v -> open(new Intent(this, TermsActivity.class)
                .putExtra(TermsActivity.EXTRA_DOC, TermsActivity.PRIVACY)));
        about.addView(privacy);
    }
}
