package com.example.gutbrainscanner;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** "How this food reaches your brain": an animated path with the research behind each step. */
public class PathwayActivity extends BaseActivity {

    public static final String EXTRA_COMPOUNDS = "compounds";
    public static final String EXTRA_FOOD = "food";

    private GutBrain gb;
    private LinearLayout body;
    private final List<LinearLayout> stepCards = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        setupPage("Food to brain", TAB_OTHER);
        try {
            gb = GutBrain.load(this);
        } catch (Exception e) {
            page.addView(Ui.text(this, "Could not load the research data.", 15, false));
            return;
        }
        ArrayList<String> ids = getIntent().getStringArrayListExtra(EXTRA_COMPOUNDS);
        String food = getIntent().getStringExtra(EXTRA_FOOD);
        if (ids == null || ids.isEmpty()) {
            ids = new ArrayList<>(gb.compoundIds());
        }
        Ui.title(page, food == null || food.isEmpty() ? L.t("How food reaches your brain")
                : L.f("How {0} reaches your brain", food), "Tap the animation to pause it.");

        final List<String> list = ids;
        if (list.size() > 1) {
            FlowLayout chips = new FlowLayout(this);
            final List<TextView> views = new ArrayList<>();
            for (int i = 0; i < list.size(); i++) {
                final int index = i;
                JSONObject c = gb.compound(list.get(i));
                if (c == null) continue;
                TextView chip = Ui.chip(this, c.optString("messenger", c.optString("name")), i == 0);
                chip.setOnClickListener(v -> {
                    for (int j = 0; j < views.size(); j++) Ui.styleChip(this, views.get(j), j == index);
                    show(list.get(index));
                });
                views.add(chip);
                chips.addView(chip);
            }
            page.addView(chips);
        }
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        page.addView(body);
        show(list.get(0));
    }

    private void show(String id) {
        body.removeAllViews();
        stepCards.clear();
        JSONObject c = gb.compound(id);
        if (c == null) return;
        boolean good = c.optBoolean("good");
        String messenger = c.optString("messenger", "Messengers");

        LinearLayout anim = Ui.addCard(body);
        anim.addView(Ui.heading(this, good ? "check" : "alert", c.optString("name")));
        PathwayView view = new PathwayView(this, new String[]{"Food", "Gut", messenger, "Brain"}, good);
        anim.addView(view);

        String[][] steps = {
                {"plate", "1. You eat it", L.t("Found in:") + " " + c.optString("foods")},
                {"gut", "2. In your gut", c.optString("gut")},
                {"pulse", "3. " + L.t(messenger), c.optString("route")},
                {"brain", "4. In your brain", c.optString("brain")},
        };
        for (String[] s : steps) {
            LinearLayout card = Ui.addCard(body);
            card.addView(Ui.heading(this, s[0], s[1]));
            card.addView(Ui.text(this, s[2], 15, false));
            stepCards.add(card);
        }
        view.setOnStage(stage -> {
            for (int i = 0; i < stepCards.size(); i++) stepCards.get(i).setAlpha(i == stage ? 1f : 0.55f);
        });

        LinearLayout ev = Ui.addCard(body);
        ev.addView(Ui.heading(this, "book", "How sure are scientists?"));
        ev.addView(GutBrainViews.evidenceBadge(this, gb, c.optString("evidence")));
        GutBrainViews.addSources(this, gb, ev, c.optJSONArray("sources"));
        TextView note = Ui.muted(this, "This shows how scientists think the gut and brain are connected. "
                + "It's a simplified picture, not medical advice.", 13);
        note.setPadding(0, Ui.dp(this, 8), 0, 0);
        ev.addView(note);
    }
}
