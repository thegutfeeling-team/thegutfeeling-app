package com.example.gutbrainscanner;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

/** First screen on a new phone: pick a language. Can be changed later in Settings. */
public class LanguageActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        setupPage("GutBrainScanner");

        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.HORIZONTAL);
        brand.setGravity(Gravity.CENTER_VERTICAL);
        brand.setPadding(0, Ui.dp(this, 16), 0, Ui.dp(this, 8));
        brand.addView(Ui.iconTile(this, "brain", 48));
        TextView name = Ui.text(this, "GutBrainScanner", 20, true);
        name.setPadding(Ui.dp(this, 14), 0, 0, 0);
        brand.addView(name);
        page.addView(brand);

        // Shown in every language at once, since we don't know which one they read yet
        TextView title = Ui.text(this, "Choose your language", 28, true);
        title.setText("Choose your language");
        title.setPadding(Ui.dp(this, 2), Ui.dp(this, 18), 0, Ui.dp(this, 2));
        page.addView(title);
        TextView sub = Ui.muted(this, "", 15);
        sub.setText("Elige tu idioma · 选择语言 · अपनी भाषा चुनें · Choisissez votre langue");
        sub.setPadding(Ui.dp(this, 2), 0, 0, Ui.dp(this, 14));
        page.addView(sub);

        LinearLayout card = Ui.addCard(page);
        String[] english = {"English", "Spanish", "Chinese (Simplified)", "Hindi", "French"};
        for (int i = 0; i < L.CODES.length; i++) {
            final String code = L.CODES[i];
            if (i > 0) card.addView(Ui.divider(this));
            LinearLayout row = Ui.menuRow(this, "book", L.NAMES[i], english[i]);
            row.setOnClickListener(v -> choose(code));
            card.addView(row);
        }

        TextView note = Ui.muted(this, "", 13);
        note.setText("You can change this anytime in Settings.");
        note.setPadding(Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 4), 0);
        page.addView(note);
    }

    private void choose(String code) {
        L.set(this, code);
        Intent i = new Intent(this, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    @Override
    protected void onBackButton() {
        finish();
    }
}
