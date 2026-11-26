package com.example.gutbrainscanner;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;

/**
 * Switches the home-screen icon to match the theme. The manifest has one launcher
 * "activity-alias" per theme (each with its own icon); this turns on the chosen one and turns off the rest.
 */
public final class AppIcon {

    private AppIcon() {
    }

    /** Alias name in AndroidManifest.xml for a theme, e.g. ".LauncherForest". */
    static String aliasFor(Themes.Theme t) {
        return "com.example.gutbrainscanner.Launcher" + Character.toUpperCase(t.id.charAt(0)) + t.id.substring(1);
    }

    public static void apply(Context c, Themes.Theme chosen) {
        PackageManager pm = c.getPackageManager();
        // Turn the new icon on first, so the app always has a launcher icon
        set(pm, c, aliasFor(chosen), true);
        for (Themes.Theme t : Themes.ALL) {
            if (!t.id.equals(chosen.id)) set(pm, c, aliasFor(t), false);
        }
    }

    private static void set(PackageManager pm, Context c, String alias, boolean enabled) {
        try {
            pm.setComponentEnabledSetting(new ComponentName(c.getPackageName(), alias),
                    enabled ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                            : PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP);
        } catch (Exception ignored) {
            // Alias missing from the manifest: keep the current icon
        }
    }
}
