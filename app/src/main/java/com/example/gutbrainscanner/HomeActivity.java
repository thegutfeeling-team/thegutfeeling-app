package com.example.gutbrainscanner;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/** Home screen: score at a glance plus buttons for every feature. */
public class HomeActivity extends AppCompatActivity {

    private TextView scoreLine;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scroll = new ScrollView(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(page);
        Ui.padForSystemBars(scroll, 16);
        setContentView(scroll);

        page.addView(Ui.text(this, "GutBrainScanner", 26, true));
        scoreLine = Ui.text(this, "", 17, false);
        scoreLine.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 16));
        page.addView(scoreLine);

        addButton(page, "Check a food", "Type a food or scan a label to see how it affects your gut.",
                FoodCheckActivity.class, null);
        addButton(page, "Explain my gut health", "See the foods you've logged and how they line up with your score.",
                ExplainActivity.class, null);
        addButton(page, "My gut health score", "Your full results and tips.",
                ResultActivity.class, null);
        addButton(page, "Update my answers", "Changed a habit? Update your diet, lifestyle and symptoms.",
                MainActivity.class, MainActivity.MODE_UPDATE);
        addButton(page, "Retake the full survey", "Start over from the beginning.",
                MainActivity.class, MainActivity.MODE_RETAKE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        Survey.Result r = GutStore.getResult(this);
        scoreLine.setText(r == null ? "Take the survey to get your score."
                : "Your gut health score: " + r.total + " / " + r.max);
    }

    private void addButton(LinearLayout page, String title, String subtitle, Class<?> screen, String mode) {
        Button b = new Button(this);
        b.setText(title);
        b.setOnClickListener(v -> {
            Intent i = new Intent(this, screen);
            if (mode != null) i.putExtra(MainActivity.EXTRA_MODE, mode);
            startActivity(i);
        });
        page.addView(b);
        TextView sub = Ui.text(this, subtitle, 13, false);
        sub.setPadding(Ui.dp(this, 4), 0, 0, Ui.dp(this, 14));
        page.addView(sub);
    }
}
