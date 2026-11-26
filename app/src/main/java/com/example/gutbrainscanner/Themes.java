package com.example.gutbrainscanner;

import android.content.Context;
import android.graphics.Color;

/** Color themes the user can pick in Settings. */
public final class Themes {

    public static final class Theme {
        public final String id, name;
        public final int bg, card, primary, primaryDark, primarySoft, text, muted, border, good, okay, bad;
        public final boolean dark;

        Theme(String id, String name, boolean dark, String bg, String card, String primary, String primaryDark,
              String primarySoft, String text, String muted, String border, String good, String okay, String bad) {
            this.id = id;
            this.name = name;
            this.dark = dark;
            this.bg = Color.parseColor(bg);
            this.card = Color.parseColor(card);
            this.primary = Color.parseColor(primary);
            this.primaryDark = Color.parseColor(primaryDark);
            this.primarySoft = Color.parseColor(primarySoft);
            this.text = Color.parseColor(text);
            this.muted = Color.parseColor(muted);
            this.border = Color.parseColor(border);
            this.good = Color.parseColor(good);
            this.okay = Color.parseColor(okay);
            this.bad = Color.parseColor(bad);
        }
    }

    public static final Theme[] ALL = {
            new Theme("forest", "Forest", false, "#F6F7F4", "#FFFFFF", "#2F6B4F", "#1F4A36", "#E4EEE7",
                    "#141A16", "#5D6761", "#E3E7E2", "#2F7D4F", "#A86B00", "#B3261E"),
            new Theme("ocean", "Ocean", false, "#F5F7FA", "#FFFFFF", "#2B59C3", "#1C3D8A", "#E3EAF8",
                    "#121722", "#5B6474", "#E1E6EE", "#2F7D4F", "#A86B00", "#B3261E"),
            new Theme("plum", "Plum", false, "#F8F6F9", "#FFFFFF", "#7A3E8E", "#552A63", "#F0E6F3",
                    "#1A141C", "#665E69", "#E8E2EA", "#2F7D4F", "#A86B00", "#B3261E"),
            new Theme("clay", "Clay", false, "#FAF7F5", "#FFFFFF", "#B4532A", "#7E3A1D", "#F6E6DE",
                    "#1E1612", "#6B605A", "#EEE5E0", "#2F7D4F", "#A86B00", "#B3261E"),
            new Theme("midnight", "Midnight", true, "#0F1412", "#171E1A", "#6FCF97", "#A6E3BF", "#1F2C25",
                    "#E6ECE8", "#9AA7A0", "#26322B", "#6FCF97", "#E8B84A", "#F08A80"),
    };

    private static final String PREFS = "gut_settings";
    private static final String KEY = "theme";
    /** Goes up every time the theme changes, so open screens know to redraw. */
    public static int version = 0;

    private Themes() {
    }

    public static Theme current(Context c) {
        String id = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, ALL[0].id);
        for (Theme t : ALL) if (t.id.equals(id)) return t;
        return ALL[0];
    }

    public static void set(Context c, Theme t) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, t.id).apply();
        version++;
        Ui.apply(t);
    }
}
