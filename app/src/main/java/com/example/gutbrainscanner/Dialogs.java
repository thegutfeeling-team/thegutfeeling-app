package com.example.gutbrainscanner;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Calendar;

/**
 * Every popup in the app is built here, from the app's own design system and current theme.
 * (Android's built-in dialogs and date picker use the phone's default colors, which is where the
 * black-and-purple screens came from. Nothing in the app uses those anymore.)
 */
public final class Dialogs {

    private Dialogs() {
    }

    public interface OnPick {
        void pick(int index);
    }

    public interface OnMulti {
        void done(boolean[] checked);
    }

    public interface OnDate {
        void date(int year, int month0, int day);
    }

    /** A themed dialog with a title, any content view, and up to two buttons. Returns it already shown. */
    public static Dialog custom(Activity a, String title, View content,
                                String primary, Runnable onPrimary,
                                String secondary, Runnable onSecondary) {
        final Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        android.graphics.drawable.GradientDrawable bg = Ui.rounded(Ui.CARD, 22, a);
        bg.setStroke(Math.max(1, Ui.dp(a, 1)), Ui.BORDER);
        box.setBackground(bg);
        int p = Ui.dp(a, 22);
        box.setPadding(p, p, p, Ui.dp(a, 16));

        if (title != null) {
            TextView t = Ui.text(a, title, 19, true);
            t.setPadding(0, 0, 0, Ui.dp(a, 10));
            box.addView(t);
        }
        if (content != null) {
            ScrollView scroll = new ScrollView(a);
            scroll.setVerticalScrollBarEnabled(false);
            scroll.addView(content);
            int max = (int) (a.getResources().getDisplayMetrics().heightPixels * 0.6);
            box.addView(new MaxHeight(a, scroll, max));
        }

        if (primary != null || secondary != null) {
            LinearLayout buttons = new LinearLayout(a);
            buttons.setOrientation(LinearLayout.HORIZONTAL);
            buttons.setPadding(0, Ui.dp(a, 12), 0, 0);
            if (secondary != null) {
                Button s = Ui.secondaryButton(a, secondary);
                s.setOnClickListener(v -> {
                    d.dismiss();
                    if (onSecondary != null) onSecondary.run();
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                lp.setMargins(0, 0, primary != null ? Ui.dp(a, 6) : 0, 0);
                buttons.addView(s, lp);
            }
            if (primary != null) {
                Button b = Ui.primaryButton(a, primary);
                b.setOnClickListener(v -> {
                    d.dismiss();
                    if (onPrimary != null) onPrimary.run();
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                lp.setMargins(secondary != null ? Ui.dp(a, 6) : 0, 0, 0, 0);
                buttons.addView(b, lp);
            }
            box.addView(buttons);
        }

        d.setContentView(box);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = (int) (a.getResources().getDisplayMetrics().widthPixels * 0.9);
            w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setDimAmount(Ui.DARK ? 0.7f : 0.45f);
        }
        d.show();
        if (w != null) {
            int width = (int) (a.getResources().getDisplayMetrics().widthPixels * 0.9);
            w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        return d;
    }

    /** A simple message with one or two buttons. */
    public static Dialog message(Activity a, String title, String body,
                                 String primary, Runnable onPrimary,
                                 String secondary, Runnable onSecondary) {
        TextView t = Ui.text(a, body, 15, false);
        t.setTextColor(Ui.TEXT);
        t.setAlpha(0.85f);
        return custom(a, title, t, primary, onPrimary, secondary, onSecondary);
    }

    /** Pick one item from a list. Tapping a row picks it and closes the dialog. */
    public static Dialog choice(Activity a, String title, String[] items, int selected, OnPick onPick) {
        LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        final Dialog[] holder = new Dialog[1];
        for (int i = 0; i < items.length; i++) {
            final int index = i;
            LinearLayout row = listRow(a, items[i], i == selected, false);
            row.setOnClickListener(v -> {
                if (holder[0] != null) holder[0].dismiss();
                onPick.pick(index);
            });
            list.addView(row);
        }
        holder[0] = custom(a, title, list, null, null, "Cancel", null);
        return holder[0];
    }

    /**
     * Pick several items. Items in {@code exclusive} (like "None of these") can't be combined with others.
     */
    public static Dialog multi(Activity a, String title, String[] items, boolean[] start, boolean[] exclusive, OnMulti onDone) {
        final boolean[] checked = start.clone();
        LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        final LinearLayout[] rows = new LinearLayout[items.length];
        for (int i = 0; i < items.length; i++) {
            final int index = i;
            rows[i] = listRow(a, items[i], checked[i], true);
            rows[i].setOnClickListener(v -> {
                checked[index] = !checked[index];
                if (checked[index]) {
                    for (int j = 0; j < items.length; j++) {
                        if (j == index) continue;
                        boolean ex = (exclusive != null && (exclusive[index] || exclusive[j]));
                        if (ex) checked[j] = false;
                    }
                }
                for (int j = 0; j < items.length; j++) setRowChecked(a, rows[j], checked[j], true);
            });
            list.addView(rows[i]);
        }
        return custom(a, title, list, "Done", () -> onDone.done(checked), "Cancel", null);
    }

    /** Birthday picker: month, day and year wheels in the app's colors. */
    public static Dialog date(Activity a, String title, int year, int month0, int day, OnDate onDate) {
        Calendar now = Calendar.getInstance();
        final int thisYear = now.get(Calendar.YEAR);
        final String[] months = {"January", "February", "March", "April", "May", "June", "July",
                "August", "September", "October", "November", "December"};
        String[] shownMonths = new String[12];
        for (int i = 0; i < 12; i++) shownMonths[i] = L.t(months[i]);
        String[] days = new String[31];
        for (int i = 0; i < 31; i++) days[i] = String.valueOf(i + 1);
        String[] years = new String[121];
        for (int i = 0; i <= 120; i++) years[i] = String.valueOf(thisYear - i);

        final NumberPicker pm = wheel(a, shownMonths);
        final NumberPicker pd = wheel(a, days);
        final NumberPicker py = wheel(a, years);
        pm.setValue(Math.max(0, Math.min(11, month0)));
        pd.setValue(Math.max(0, Math.min(30, day - 1)));
        py.setValue(Math.max(0, Math.min(120, thisYear - year)));

        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.addView(pm, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.6f));
        row.addView(pd, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(py, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f));

        return custom(a, title, row, "Done", () -> {
            int y = thisYear - py.getValue();
            int m = pm.getValue();
            Calendar c = Calendar.getInstance();
            c.set(y, m, 1);
            int maxDay = c.getActualMaximum(Calendar.DAY_OF_MONTH);
            int d = Math.min(pd.getValue() + 1, maxDay);
            onDate.date(y, m, d);
        }, "Cancel", null);
    }

    /** A scroll wheel styled for the current theme. */
    public static NumberPicker wheel(Activity a, String[] shown) {
        NumberPicker p = new NumberPicker(a);
        p.setMinValue(0);
        p.setMaxValue(shown.length - 1);
        p.setDisplayedValues(shown);
        p.setWrapSelectorWheel(false);
        p.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        if (Build.VERSION.SDK_INT >= 29) {
            p.setTextColor(Ui.TEXT);
            p.setSelectionDividerHeight(Math.max(1, Ui.dp(a, 1)));
        }
        return p;
    }

    /**
     * Short message at the bottom of the screen, in the app's colors. Drawn inside the app's own
     * window (Android no longer allows custom-styled system toasts), and fades out by itself.
     */
    public static void toast(Activity a, String message) {
        if (a == null || message == null) return;
        a.runOnUiThread(() -> {
            if (a.isFinishing() || a.getWindow() == null) return;
            final ViewGroup root = (ViewGroup) a.getWindow().getDecorView();
            final TextView t = Ui.text(a, L.t(message), 14, true);
            t.setTextColor(Ui.DARK ? Color.parseColor("#0E1411") : Color.WHITE);
            t.setBackground(Ui.rounded(Ui.DARK ? Ui.PRIMARY : Color.parseColor("#1F2A24"), 14, a));
            t.setGravity(Gravity.CENTER);
            int p = Ui.dp(a, 14);
            t.setPadding(Ui.dp(a, 18), p, Ui.dp(a, 18), p);
            t.setElevation(Ui.dp(a, 6));
            android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            lp.setMargins(Ui.dp(a, 24), 0, Ui.dp(a, 24), Ui.dp(a, 110));
            t.setAlpha(0f);
            root.addView(t, lp);
            t.animate().alpha(1f).setDuration(150).start();
            long showFor = message.length() > 40 ? 3500 : 2000;
            t.postDelayed(() -> t.animate().alpha(0f).setDuration(250)
                    .withEndAction(() -> root.removeView(t)).start(), showFor);
        });
    }

    // ---------------------------------------------------------------- helpers

    private static LinearLayout listRow(Activity a, String label, boolean checked, boolean box) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(a, 12), Ui.dp(a, 12), Ui.dp(a, 12), Ui.dp(a, 12));
        row.setClickable(true);
        TextView t = Ui.text(a, label, 15, false);
        row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        ImageView mark = new ImageView(a);
        row.addView(mark, new LinearLayout.LayoutParams(Ui.dp(a, 22), Ui.dp(a, 22)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, Ui.dp(a, 2), 0, Ui.dp(a, 2));
        row.setLayoutParams(lp);
        setRowChecked(a, row, checked, box);
        return row;
    }

    private static void setRowChecked(Activity a, LinearLayout row, boolean checked, boolean box) {
        row.setBackground(Ui.rounded(checked ? Ui.PRIMARY_SOFT : Color.TRANSPARENT, 12, a));
        TextView t = (TextView) row.getChildAt(0);
        t.setTypeface(checked ? Ui.MEDIUM : Ui.REGULAR);
        t.setTextColor(checked ? Ui.PRIMARY_DARK : Ui.TEXT);
        ImageView mark = (ImageView) row.getChildAt(1);
        if (checked) {
            mark.setImageDrawable(Icons.get("check", Ui.PRIMARY_DARK));
            mark.setBackground(null);
        } else if (box) {
            android.graphics.drawable.GradientDrawable sq = Ui.rounded(Color.TRANSPARENT, 6, a);
            sq.setStroke(Ui.dp(a, 2), Ui.BORDER);
            mark.setImageDrawable(null);
            mark.setBackground(sq);
        } else {
            mark.setImageDrawable(null);
            mark.setBackground(null);
        }
    }

    /** Wraps a view so it never grows taller than {@code max} pixels (long lists scroll instead). */
    private static final class MaxHeight extends android.widget.FrameLayout {
        private final int max;

        MaxHeight(Activity a, View child, int max) {
            super(a);
            this.max = max;
            addView(child);
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(max, MeasureSpec.AT_MOST));
        }
    }
}
