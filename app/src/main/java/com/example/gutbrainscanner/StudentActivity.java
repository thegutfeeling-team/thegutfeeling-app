package com.example.gutbrainscanner;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;

/** Student Mode: school lunch checks, exam-week focus, stress and your gut, and caffeine. */
public class StudentActivity extends BaseActivity {

    private static final String[][] LUNCHES = {
            {"Pizza", "pizza"}, {"Chicken nuggets", "chicken nuggets"}, {"Burger", "burger"},
            {"Salad bar", "salad, chickpeas and carrots"}, {"Sandwich", "sandwich"}, {"Tacos", "tacos"},
            {"Mac and cheese", "mac and cheese"}, {"Fries", "french fries"}, {"Fruit cup", "fruit"},
            {"Chips", "chips"}, {"Milk", "milk"}, {"Chocolate milk", "milk and chocolate bar"},
            {"Yogurt parfait", "yogurt and granola"}, {"Rice bowl", "white rice, chicken and vegetables"},
    };

    private GutBrain gb;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        setupPage("Student Mode", TAB_OTHER);
        try {
            gb = GutBrain.load(this);
        } catch (Exception ignored) {
        }

        LinearLayout hero = Ui.hero(this, "Student Mode",
                "Eat for focus, steady energy and a calmer stomach during the school day.");
        page.addView(hero);

        // ---- Lunch check
        page.addView(Ui.overline(this, "Check your school lunch"));
        LinearLayout lunch = Ui.addCard(page);
        lunch.addView(Ui.muted(this, "Tap what's on your tray to see how it does for your gut, plus a Smart Swap.", 14));
        FlowLayout chips = new FlowLayout(this);
        for (String[] l : LUNCHES) {
            final String query = l[1];
            TextView chip = Ui.chip(this, l[0], false);
            chip.setOnClickListener(v -> open(new Intent(this, FoodCheckActivity.class)
                    .putExtra(FoodCheckActivity.EXTRA_CHECK_TEXT, query)));
            chips.addView(chip);
        }
        lunch.addView(chips);
        android.widget.Button snap = Ui.secondaryButton(this, "Snap your tray instead");
        snap.setOnClickListener(v -> open(new Intent(this, FoodCheckActivity.class)
                .putExtra(FoodCheckActivity.EXTRA_START_PHOTO, true)));
        lunch.addView(snap);

        // ---- Exam week
        page.addView(Ui.overline(this, "Exam week"));
        LinearLayout exam = Ui.addCard(page);
        exam.addView(Ui.heading(this, "brain", "Food and habits for focus"));
        exam.addView(Ui.muted(this, "What research says, with how sure scientists are. Tap any card for the details.", 14));
        String[] ids = {"omega3", "fiber_scfa", "polyphenols", "added_sugar"};
        if (gb != null) {
            for (String id : ids) {
                if (gb.compound(id) == null) continue;
                page.addView(GutBrainViews.compoundCard(this, gb, id, false));
            }
        }
        LinearLayout sleep = Ui.addCard(page);
        sleep.addView(Ui.heading(this, "clock", "Sleep beats an all-nighter"));
        sleep.addView(Ui.bullet(this, "check", Ui.GOOD,
                "Stop caffeine at least 6 hours before bed. In a sleep study, caffeine even 6 hours before bed cut sleep by about an hour, and people didn't notice."));
        sleep.addView(Ui.bullet(this, "x", Ui.BAD,
                "Skip energy drinks. Pediatricians say they have no place in teens' diets."));
        if (gb != null) {
            JSONArray src = new JSONArray();
            src.put("drake2013");
            src.put("aap2011");
            GutBrainViews.addSources(this, gb, sleep, src);
        }
        android.widget.Button caffeine = Ui.secondaryButton(this, "Open the caffeine tracker");
        caffeine.setOnClickListener(v -> open(CaffeineActivity.class));
        sleep.addView(caffeine);

        // ---- Stress and your gut
        page.addView(Ui.overline(this, "Stress and your gut"));
        LinearLayout stress = Ui.addCard(page);
        stress.addView(Ui.heading(this, "gut", "Your gut and brain talk both ways"));
        stress.addView(Ui.text(this, "The gut-brain axis runs in both directions. Stress can change digestion, which "
                + "is why some people get a nervous stomach before a test.", 15, false));
        if (gb != null) {
            JSONArray src = new JSONArray();
            src.put("cryan2019");
            GutBrainViews.addSources(this, gb, stress, src);
        }
        android.widget.Button breathe = Ui.primaryButton(this, "1-minute breathing break");
        breathe.setOnClickListener(v -> breathing());
        stress.addView(breathe);

        // ---- Someone to talk to
        LinearLayout help = Ui.addCard(page);
        help.addView(Ui.heading(this, "user", "Need to talk to someone?"));
        String text = gb != null ? gb.data.optString("teenHelp") : "";
        help.addView(Ui.text(this, text.isEmpty()
                ? "Talk to a parent, school counselor or doctor you trust." : text, 15, false));
    }

    /** Slow breathing: 4 seconds in, 6 seconds out, for one minute. */
    private void breathing() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        final TextView circle = Ui.text(this, "", 22, true);
        circle.setGravity(Gravity.CENTER);
        circle.setTextColor(Ui.PRIMARY_DARK);
        circle.setBackground(Ui.rounded(Ui.PRIMARY_SOFT, 999, this));
        int size = Ui.dp(this, 180);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
        lp.setMargins(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
        box.addView(circle, lp);
        final TextView left = Ui.muted(this, "", 14);
        left.setGravity(Gravity.CENTER);
        box.addView(left);

        final long start = System.currentTimeMillis();
        final boolean[] running = {true};
        final Runnable[] tick = new Runnable[1];
        tick[0] = () -> {
            if (!running[0]) return;
            long ms = System.currentTimeMillis() - start;
            if (ms >= 60000) {
                circle.setText(L.t("Done"));
                circle.setScaleX(1f);
                circle.setScaleY(1f);
                left.setText(L.t("Nice work. Notice how you feel."));
                return;
            }
            long inCycle = ms % 10000;
            boolean in = inCycle < 4000;
            float frac = in ? inCycle / 4000f : 1f - (inCycle - 4000) / 6000f;
            float scale = 0.7f + 0.3f * frac;
            circle.setScaleX(scale);
            circle.setScaleY(scale);
            circle.setText(L.t(in ? "Breathe in" : "Breathe out"));
            left.setText(L.f("{0} seconds left", (60000 - ms) / 1000));
            handler.postDelayed(tick[0], 50);
        };
        android.app.Dialog d = Dialogs.custom(this, "Breathing break", box, "Close", () -> running[0] = false, null, null);
        d.setOnDismissListener(x -> running[0] = false);
        handler.post(tick[0]);
    }
}
