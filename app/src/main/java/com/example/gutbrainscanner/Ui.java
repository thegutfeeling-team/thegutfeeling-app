package com.example.gutbrainscanner;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * The app's design system: colors (from the current theme), type styles, cards, buttons,
 * rows and indicators. Every screen builds its UI from these so the app looks consistent.
 */
public final class Ui {

    // ---- Colors (set by the current theme, see Themes.java)
    public static int BG, CARD, PRIMARY, PRIMARY_DARK, PRIMARY_SOFT, TEXT, MUTED, BORDER, GOOD, OKAY, BAD;
    public static boolean DARK;

    // ---- Type
    public static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    public static final Typeface REGULAR = Typeface.create("sans-serif", Typeface.NORMAL);

    static {
        apply(Themes.ALL[0]);
    }

    /** Switches every color the app uses to the given theme. */
    public static void apply(Themes.Theme t) {
        BG = t.bg;
        CARD = t.card;
        PRIMARY = t.primary;
        PRIMARY_DARK = t.primaryDark;
        PRIMARY_SOFT = t.primarySoft;
        TEXT = t.text;
        MUTED = t.muted;
        BORDER = t.border;
        GOOD = t.good;
        OKAY = t.okay;
        BAD = t.bad;
        DARK = t.dark;
    }

    private Ui() {
    }

    public static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    /** Keeps content clear of the status bar, navigation bar and keyboard (Android 15+ draws edge to edge). */
    public static void padForSystemBars(View root, int extraDp) {
        final int extra = dp(root.getContext(), extraDp);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left + extra, bars.top + extra, bars.right + extra, bars.bottom + extra);
            return insets;
        });
    }

    // ---------------------------------------------------------------- text

    public static TextView text(Context context, String value, int sizeSp, boolean strong) {
        TextView tv = new TextView(context);
        tv.setText(L.t(value));
        tv.setTextSize(sizeSp);
        tv.setTextColor(TEXT);
        tv.setLineSpacing(0, 1.2f);
        tv.setTypeface(strong ? MEDIUM : REGULAR);
        if (sizeSp >= 22) tv.setLetterSpacing(-0.01f);
        return tv;
    }

    public static TextView muted(Context context, String value, int sizeSp) {
        TextView tv = text(context, value, sizeSp, false);
        tv.setTextColor(MUTED);
        return tv;
    }

    public static TextView colored(Context context, String value, int sizeSp, int color, boolean strong) {
        TextView tv = text(context, value, sizeSp, strong);
        tv.setTextColor(color);
        return tv;
    }

    /** Small uppercase label above a group, e.g. "WHAT'S HELPING". */
    public static TextView overline(Context c, String value) {
        TextView t = text(c, L.t(value).toUpperCase(java.util.Locale.getDefault()), 12, true);
        t.setTextColor(MUTED);
        t.setLetterSpacing(0.08f);
        t.setPadding(dp(c, 4), dp(c, 18), 0, dp(c, 6));
        return t;
    }

    /** Large page title with a muted subtitle. */
    public static void title(LinearLayout page, String title, String subtitle) {
        Context c = page.getContext();
        TextView t = text(c, title, 28, true);
        t.setPadding(dp(c, 2), dp(c, 8), 0, dp(c, 2));
        page.addView(t);
        if (subtitle != null) {
            TextView s = muted(c, subtitle, 15);
            s.setPadding(dp(c, 2), 0, 0, dp(c, 14));
            page.addView(s);
        }
    }

    /** Card heading. */
    public static TextView heading(Context c, String value) {
        TextView t = text(c, value, 17, true);
        t.setPadding(0, 0, 0, dp(c, 6));
        return t;
    }

    /** Card heading with a small icon in front. */
    public static LinearLayout heading(Context c, String icon, String value) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, 0, 0, dp(c, 8));
        row.addView(iconTile(c, icon, 34));
        TextView t = text(c, value, 17, true);
        t.setPadding(dp(c, 12), 0, 0, 0);
        row.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }

    // ---------------------------------------------------------------- icons

    public static ImageView icon(Context c, String name, int sizeDp, int color) {
        ImageView v = new ImageView(c);
        v.setImageDrawable(Icons.get(name, color));
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
        return v;
    }

    /** Icon on a soft rounded tile, used in menus and headings. */
    public static ImageView iconTile(Context c, String name, int sizeDp) {
        ImageView v = new ImageView(c);
        v.setImageDrawable(Icons.get(name, PRIMARY_DARK));
        v.setBackground(rounded(PRIMARY_SOFT, 10, c));
        int p = Math.round(sizeDp * 0.22f);
        v.setPadding(dp(c, p), dp(c, p), dp(c, p), dp(c, p));
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
        return v;
    }

    /** A line of text with a small icon in front (check, alert, arrow, dot...). */
    public static LinearLayout bullet(Context c, String icon, int iconColor, String value) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(c, 3), 0, dp(c, 3));
        ImageView i = icon(c, icon, 18, iconColor);
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(dp(c, 18), dp(c, 18));
        ip.setMargins(0, dp(c, 1), dp(c, 10), 0);
        row.addView(i, ip);
        row.addView(text(c, value, 15, false), new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }

    /** A tappable text link with an icon after it (e.g. "Open source" with an external-link icon). */
    public static TextView link(Context c, String value, String icon) {
        TextView t = colored(c, value, 14, PRIMARY, true);
        t.setCompoundDrawables(null, null, Icons.get(c, icon, PRIMARY, 16), null);
        t.setCompoundDrawablePadding(dp(c, 6));
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(0, dp(c, 8), 0, dp(c, 2));
        return t;
    }

    /** Small colored dot, e.g. to show a food's rating. */
    public static View dot(Context c, int color, int sizeDp) {
        View v = new View(c);
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        v.setBackground(d);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
        return v;
    }

    // ---------------------------------------------------------------- shapes and containers

    public static GradientDrawable rounded(int fill, int radiusDp, Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    /** A flat card with a hairline border. Add views to it like a vertical LinearLayout. */
    public static LinearLayout card(Context c) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = rounded(CARD, 16, c);
        bg.setStroke(Math.max(1, dp(c, 1)), BORDER);
        card.setBackground(bg);
        int p = dp(c, 18);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(c, 5), 0, dp(c, 7));
        card.setLayoutParams(lp);
        return card;
    }

    public static LinearLayout addCard(LinearLayout page) {
        LinearLayout card = card(page.getContext());
        page.addView(card);
        return card;
    }

    /** A soft tinted panel used for the main action at the top of a screen. */
    public static LinearLayout hero(Context c, String title, String subtitle) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(rounded(PRIMARY_SOFT, 18, c));
        int p = dp(c, 20);
        box.setPadding(p, p, p, p);
        TextView t = text(c, title, 22, true);
        t.setTextColor(PRIMARY_DARK);
        box.addView(t);
        if (subtitle != null) {
            TextView s = text(c, subtitle, 15, false);
            s.setTextColor(TEXT);
            s.setAlpha(0.8f);
            s.setPadding(0, dp(c, 4), 0, 0);
            box.addView(s);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(c, 4), 0, dp(c, 8));
        box.setLayoutParams(lp);
        return box;
    }

    /** Thin line between rows in a card. */
    public static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(BORDER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, 1)));
        lp.setMargins(0, dp(c, 10), 0, dp(c, 10));
        v.setLayoutParams(lp);
        return v;
    }

    /** A menu row: icon tile, title, subtitle, chevron. */
    public static LinearLayout menuRow(Context c, String icon, String title, String subtitle) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(c, 4), 0, dp(c, 4));
        row.addView(iconTile(c, icon, 42));
        LinearLayout words = new LinearLayout(c);
        words.setOrientation(LinearLayout.VERTICAL);
        words.setPadding(dp(c, 14), 0, dp(c, 8), 0);
        words.addView(text(c, title, 16, true));
        if (subtitle != null) words.addView(muted(c, subtitle, 13));
        row.addView(words, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(icon(c, "chevron_right", 20, MUTED));
        row.setClickable(true);
        return row;
    }

    // ---------------------------------------------------------------- buttons

    /** Filled button for the main action. */
    public static Button primaryButton(Context c, String label) {
        Button b = baseButton(c, label);
        b.setTextColor(DARK ? Color.parseColor("#0E1411") : Color.WHITE);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(PRIMARY_DARK), rounded(PRIMARY, 12, c), null));
        return b;
    }

    /** Tonal button for secondary actions. */
    public static Button secondaryButton(Context c, String label) {
        Button b = baseButton(c, label);
        b.setTextColor(PRIMARY_DARK);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(BORDER), rounded(PRIMARY_SOFT, 12, c), null));
        return b;
    }

    private static Button baseButton(Context c, String label) {
        Button b = new Button(c);
        b.setText(L.t(label));
        b.setAllCaps(false);
        b.setTextSize(15);
        b.setTypeface(MEDIUM);
        b.setStateListAnimator(null);
        b.setMinHeight(dp(c, 48));
        int h = dp(c, 18);
        b.setPadding(h, dp(c, 12), h, dp(c, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(c, 6), 0, dp(c, 4));
        b.setLayoutParams(lp);
        return b;
    }

    /** Two views side by side, each taking half the width. */
    public static LinearLayout row(Context c, View left, View right) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        l.setMargins(0, 0, dp(c, 5), 0);
        LinearLayout.LayoutParams r = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        r.setMargins(dp(c, 5), 0, 0, 0);
        row.addView(left, l);
        row.addView(right, r);
        return row;
    }

    /** Selectable tag. */
    public static TextView chip(Context c, String label, boolean selected) {
        TextView t = text(c, label, 14, true);
        styleChip(c, t, selected);
        t.setPadding(dp(c, 14), dp(c, 8), dp(c, 14), dp(c, 8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(c, 4), dp(c, 8), dp(c, 4));
        t.setLayoutParams(lp);
        return t;
    }

    public static void styleChip(Context c, TextView t, boolean selected) {
        GradientDrawable bg = rounded(selected ? PRIMARY : CARD, 10, c);
        bg.setStroke(dp(c, 1), selected ? PRIMARY : BORDER);
        t.setBackground(bg);
        t.setTextColor(selected ? (DARK ? Color.parseColor("#0E1411") : Color.WHITE) : TEXT);
        t.setCompoundDrawables(selected ? Icons.get(c, "check", DARK ? Color.parseColor("#0E1411") : Color.WHITE, 16) : null,
                null, null, null);
        t.setCompoundDrawablePadding(dp(c, 6));
    }

    /** Circular score ring (value out of 89). */
    public static View scoreBadge(Context c, String value, int color) {
        int v;
        try {
            v = Integer.parseInt(value);
        } catch (NumberFormatException e) {
            v = 0;
        }
        ScoreRing ring = new ScoreRing(c, v, 89, color);
        int size = dp(c, 92);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
        lp.setMargins(0, 0, dp(c, 18), 0);
        ring.setLayoutParams(lp);
        return ring;
    }

    /** Thin rounded progress bar. */
    public static LinearLayout bar(Context c, int value, int max, int color) {
        LinearLayout track = new LinearLayout(c);
        track.setOrientation(LinearLayout.HORIZONTAL);
        track.setBackground(rounded(PRIMARY_SOFT, 4, c));
        View fill = new View(c);
        fill.setBackground(rounded(color, 4, c));
        float frac = max <= 0 ? 0 : Math.max(0.02f, Math.min(1f, value / (float) max));
        track.addView(fill, new LinearLayout.LayoutParams(0, dp(c, 6), frac));
        track.addView(new View(c), new LinearLayout.LayoutParams(0, dp(c, 6), 1f - frac));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(c, 6));
        lp.setMargins(0, dp(c, 8), 0, dp(c, 8));
        track.setLayoutParams(lp);
        return track;
    }

    /** Small rounded label, e.g. an evidence level. */
    public static TextView badge(Context c, String label, int color) {
        TextView t = text(c, label, 12, true);
        t.setTextColor(color);
        t.setBackground(rounded(Color.argb(DARK ? 50 : 26, Color.red(color), Color.green(color), Color.blue(color)), 8, c));
        t.setPadding(dp(c, 10), dp(c, 4), dp(c, 10), dp(c, 4));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(c, 6), 0, dp(c, 4));
        t.setLayoutParams(lp);
        return t;
    }

    /** Solid status pill, e.g. "Great for your gut". */
    public static TextView pill(Context c, String label, int color) {
        TextView t = badge(c, label, color);
        t.setTextSize(13);
        return t;
    }

    public static int levelColor(int level) {
        return level > 0 ? GOOD : level == 0 ? OKAY : BAD;
    }
}
