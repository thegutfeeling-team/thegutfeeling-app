package com.example.gutbrainscanner;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** First screen: sign in to an account on this phone, or create one. */
public class LoginActivity extends BaseActivity {

    private boolean creating;
    private EditText nameField, passField, confirmField;
    private TextView error, switchLink, subtitle;
    private Button submit;
    private LinearLayout confirmBox;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Already signed in? Skip straight into the app.
        if (Accounts.current(this) != null) {
            goIn();
            return;
        }
        creating = Accounts.list(this).length() == 0;
        setupPage("GutBrainScanner");

        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.HORIZONTAL);
        brand.setGravity(android.view.Gravity.CENTER_VERTICAL);
        brand.setPadding(0, Ui.dp(this, 16), 0, Ui.dp(this, 4));
        brand.addView(Ui.iconTile(this, "brain", 48));
        TextView name = Ui.text(this, "GutBrainScanner", 20, true);
        name.setPadding(Ui.dp(this, 14), 0, 0, 0);
        brand.addView(name);
        page.addView(brand);

        TextView title = Ui.text(this, "", 28, true);
        title.setPadding(Ui.dp(this, 2), Ui.dp(this, 18), 0, Ui.dp(this, 2));
        page.addView(title);
        subtitle = Ui.muted(this, "", 15);
        subtitle.setPadding(Ui.dp(this, 2), 0, 0, Ui.dp(this, 14));
        page.addView(subtitle);

        LinearLayout card = Ui.addCard(page);
        nameField = field(card, "Name", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        passField = field(card, "Password", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        confirmBox = new LinearLayout(this);
        confirmBox.setOrientation(LinearLayout.VERTICAL);
        confirmField = field(confirmBox, "Confirm password", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        card.addView(confirmBox);

        error = Ui.colored(this, "", 14, Ui.BAD, false);
        error.setVisibility(View.GONE);
        card.addView(error);

        submit = Ui.primaryButton(this, "");
        submit.setOnClickListener(v -> submit());
        card.addView(submit);

        switchLink = Ui.link(this, "", "chevron_right");
        switchLink.setOnClickListener(v -> {
            creating = !creating;
            refresh(title);
        });
        page.addView(switchLink);

        // Quick pick for accounts already on this phone
        List<String> names = Accounts.names(this);
        if (!names.isEmpty()) {
            page.addView(Ui.overline(this, "Accounts on this phone"));
            LinearLayout list = Ui.addCard(page);
            list.setPadding(Ui.dp(this, 16), Ui.dp(this, 6), Ui.dp(this, 16), Ui.dp(this, 6));
            for (String n : names) {
                LinearLayout row = Ui.menuRow(this, "user", n, null);
                row.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
                row.setOnClickListener(v -> {
                    creating = false;
                    refresh(title);
                    nameField.setText(n);
                    passField.requestFocus();
                });
                list.addView(row);
            }
        }

        TextView note = Ui.muted(this, "Your account and data are saved only on this phone. "
                + "Anyone using this phone can see the account names, but can only open your data in the app with your password.", 13);
        note.setPadding(Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 4), 0);
        page.addView(note);

        refresh(title);
    }

    private void refresh(TextView title) {
        title.setText(creating ? "Create your account" : "Welcome back");
        subtitle.setText(creating ? "Your survey, scores and food log will be saved under your name."
                : "Sign in to see your gut health data.");
        confirmBox.setVisibility(creating ? View.VISIBLE : View.GONE);
        submit.setText(creating ? "Create account" : "Sign in");
        switchLink.setText(creating ? "I already have an account" : "Create a new account");
        error.setVisibility(View.GONE);
    }

    private EditText field(LinearLayout parent, String label, int inputType) {
        TextView l = Ui.text(this, label, 13, true);
        l.setTextColor(Ui.MUTED);
        l.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 4));
        parent.addView(l);
        EditText e = new EditText(this);
        e.setInputType(inputType);
        e.setTextColor(Ui.TEXT);
        e.setHintTextColor(Ui.MUTED);
        e.setBackground(Ui.rounded(Ui.BG, 12, this));
        int p = Ui.dp(this, 12);
        e.setPadding(p, p, p, p);
        e.setSingleLine(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, Ui.dp(this, 8));
        parent.addView(e, lp);
        return e;
    }

    private void submit() {
        String name = nameField.getText().toString();
        String pass = passField.getText().toString();
        String err;
        if (creating) {
            if (!pass.equals(confirmField.getText().toString())) err = "The passwords don't match.";
            else err = Accounts.create(this, name, pass);
        } else {
            err = Accounts.signIn(this, name, pass);
        }
        if (err != null) {
            error.setText(err);
            error.setVisibility(View.VISIBLE);
            return;
        }
        goIn();
    }

    /** Into the app: the survey if this account hasn't taken it yet, otherwise Home. */
    private void goIn() {
        Intent i = new Intent(this, GutStore.hasResult(this) ? HomeActivity.class : MainActivity.class);
        if (!GutStore.hasResult(this)) i.putExtra(MainActivity.EXTRA_MODE, MainActivity.MODE_RETAKE);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    // The sign-in screen is the start of the app: Back closes it
    @Override
    protected void onBackButton() {
        finish();
    }
}
