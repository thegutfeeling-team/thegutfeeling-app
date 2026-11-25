package com.example.gutbrainscanner;

import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.widget.TextView;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/** Small helpers shared by the screens. */
public final class Ui {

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

    public static TextView text(Context context, String value, int sizeSp, boolean bold) {
        TextView tv = new TextView(context);
        tv.setText(value);
        tv.setTextSize(sizeSp);
        if (bold) tv.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return tv;
    }
}
