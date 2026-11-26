package com.example.gutbrainscanner;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Every screen extends this. It gives each page:
 *  - the current color theme
 *  - a top bar with Back and Forward buttons that work like a web browser
 *  - a bottom tab bar (Home, Food, Gut-Brain, My Gut, Settings)
 */
public abstract class BaseActivity extends AppCompatActivity {

    public static final int TAB_NONE = -1, TAB_OTHER = 99, TAB_HOME = 0, TAB_FOOD = 1, TAB_BRAIN = 2, TAB_MYGUT = 3, TAB_SETTINGS = 4;
    private static final String[][] TABS = {
            {"home", "Home"}, {"leaf", "Food"}, {"brain", "Gut-Brain"}, {"chart", "My Gut"}, {"sliders", "Settings"}};

    private static final String EXTRA_FROM_FORWARD = "nav_from_forward";
    /** Screens you backed out of, newest first. Opening a brand-new screen clears it, like a browser. */
    private static final Deque<Intent> FORWARD = new ArrayDeque<>();

    protected LinearLayout page;   // add your content here
    protected ScrollView scroll;
    private ImageView forwardButton;
    private TextView titleView;
    private int themeVersionAtCreate;
    private int langVersionAtCreate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // The app draws its own light/dark themes, so the phone's dark mode never switches in
        // Android's default (black and purple) look.
        androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO);
        Ui.apply(Themes.current(this));
        L.init(this);
        themeVersionAtCreate = Themes.version;
        langVersionAtCreate = L.version;
        super.onCreate(savedInstanceState);
        // First launch: pick a language before anything else
        if (!(this instanceof LanguageActivity) && !L.chosen(this)) {
            Intent pick = new Intent(this, LanguageActivity.class);
            pick.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(pick);
            finish();
        } else
        // Every screen needs a signed-in account (except the sign-in screen itself)
        if (!(this instanceof LoginActivity) && !(this instanceof TermsActivity) && !(this instanceof LanguageActivity)
                && Accounts.current(this) == null) {
            Intent login = new Intent(this, LoginActivity.class);
            login.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(login);
            finish();
        } else if (!(this instanceof LoginActivity) && !(this instanceof TermsActivity) && !(this instanceof LanguageActivity)
                && !TermsActivity.hasAccepted(this)) {
            // Signed in but hasn't agreed to the (current) terms yet
            Intent terms = new Intent(this, TermsActivity.class).putExtra(TermsActivity.EXTRA_ACCEPT, true);
            terms.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(terms);
            finish();
        }
        getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Ui.BG));
        getWindow().getDecorView().setBackgroundColor(Ui.BG);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightStatusBars(!Ui.DARK);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightNavigationBars(!Ui.DARK);

        // System back button / gesture behaves the same as our Back button
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                onBackButton();
            }
        });
    }

    protected void setupPage(String barTitle) {
        setupPage(barTitle, TAB_NONE);
    }

    /** Builds the top bar, scrolling page and (if tab >= 0) the bottom tab bar. Then add views to {@link #page}. */
    protected void setupPage(String barTitle, int tab) {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(0, 0, 0, Ui.dp(this, 8));

        ImageView back = navButton("arrow_left");
        back.setContentDescription("Back");
        back.setOnClickListener(v -> onBackButton());
        titleView = Ui.text(this, barTitle, 16, true);
        titleView.setGravity(Gravity.CENTER);
        forwardButton = navButton("arrow_right");
        forwardButton.setContentDescription("Forward");
        forwardButton.setOnClickListener(v -> onForwardButton());

        bar.addView(back);
        bar.addView(titleView, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        bar.addView(forwardButton);
        root.addView(bar);

        scroll = new ScrollView(this);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(0, 0, 0, Ui.dp(this, 24));
        scroll.addView(page);
        root.addView(scroll, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        if (tab != TAB_NONE) root.addView(tabBar(tab));

        Ui.padForSystemBars(root, 14);
        setContentView(root);
    }

    protected void setBarTitle(String title) {
        if (titleView != null) titleView.setText(L.t(title));
    }

    private ImageView navButton(String icon) {
        ImageView b = new ImageView(this);
        b.setImageDrawable(Icons.get(icon, Ui.TEXT));
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(Ui.CARD);
        circle.setStroke(Math.max(1, Ui.dp(this, 1)), Ui.BORDER);
        b.setBackground(circle);
        int pad = Ui.dp(this, 10);
        b.setPadding(pad, pad, pad, pad);
        int size = Ui.dp(this, 42);
        b.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        b.setClickable(true);
        return b;
    }

    /** The bottom tab bar, like in most modern apps. */
    private View tabBar(int selected) {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        GradientDrawable bg = Ui.rounded(Ui.CARD, 20, this);
        bg.setStroke(Math.max(1, Ui.dp(this, 1)), Ui.BORDER);
        bar.setBackground(bg);
        bar.setPadding(Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 6));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, Ui.dp(this, 8), 0, 0);
        bar.setLayoutParams(lp);

        for (int i = 0; i < TABS.length; i++) {
            final int index = i;
            boolean on = i == selected;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            ImageView icon = new ImageView(this);
            icon.setImageDrawable(Icons.get(TABS[i][0], on ? Ui.PRIMARY_DARK : Ui.MUTED));
            int px = Ui.dp(this, 4);
            icon.setPadding(px, px, px, px);
            if (on) icon.setBackground(Ui.rounded(Ui.PRIMARY_SOFT, 14, this));
            item.addView(icon, new LinearLayout.LayoutParams(Ui.dp(this, 56), Ui.dp(this, 30)));
            TextView label = Ui.text(this, TABS[i][1], 11, on);
            label.setGravity(Gravity.CENTER);
            label.setTextColor(on ? Ui.PRIMARY_DARK : Ui.MUTED);
            label.setPadding(0, Ui.dp(this, 3), 0, 0);
            item.addView(label);
            item.setContentDescription(TABS[i][1] + " tab");
            item.setClickable(true);
            item.setOnClickListener(v -> {
                if (index != selected) openTab(index);
            });
            bar.addView(item, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        }
        return bar;
    }

    private void openTab(int index) {
        Class<?> screen;
        switch (index) {
            case TAB_FOOD: screen = FoodCheckActivity.class; break;
            case TAB_BRAIN: screen = GutBrainActivity.class; break;
            case TAB_MYGUT: screen = ExplainActivity.class; break;
            case TAB_SETTINGS: screen = SettingsActivity.class; break;
            default: screen = HomeActivity.class;
        }
        Intent i = new Intent(this, screen);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        open(i);
        overridePendingTransition(0, 0);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // The theme changed while this screen was in the background: redraw it
        if (themeVersionAtCreate != Themes.version || langVersionAtCreate != L.version) {
            recreate();
            return;
        }
        refreshForward();
    }

    protected void refreshForward() {
        if (forwardButton == null) return;
        boolean can = canGoForward();
        forwardButton.setAlpha(can ? 1f : 0.3f);
        forwardButton.setEnabled(can);
    }

    // ---------------------------------------------------------------- navigation

    /** Open a new screen. Like clicking a link in a browser, this clears the Forward history. */
    protected void open(Intent intent) {
        FORWARD.clear();
        startActivity(intent);
    }

    protected void open(Class<?> screen) {
        Intent i = new Intent(this, screen);
        // Don't stack up copies of the home screen
        if (screen == HomeActivity.class) i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        open(i);
    }

    /** Screens can override this (the survey uses it to go back one step). */
    protected void onBackButton() {
        goBack();
    }

    /** Screens can override this (the survey uses it to go forward one step). */
    protected void onForwardButton() {
        goForward();
    }

    protected boolean canGoForward() {
        return !FORWARD.isEmpty();
    }

    protected void goBack() {
        Intent me = new Intent(getIntent());
        me.removeExtra(EXTRA_FROM_FORWARD);
        me.setFlags(0);
        FORWARD.push(me);
        // If nothing is underneath (e.g. a tab opened on its own), go home instead of closing the app
        if (isTaskRoot() && !(this instanceof HomeActivity)) {
            Intent home = new Intent(this, HomeActivity.class);
            home.putExtra(EXTRA_FROM_FORWARD, true);
            startActivity(home);
        }
        finish();
    }

    protected void goForward() {
        if (FORWARD.isEmpty()) return;
        Intent next = FORWARD.pop();
        next.putExtra(EXTRA_FROM_FORWARD, true);
        startActivity(next);
    }

    /** Small helper used by several screens for gaps between cards. */
    protected View spacer(int dp) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, Ui.dp(this, dp)));
        v.setBackgroundColor(Color.TRANSPARENT);
        return v;
    }
}
