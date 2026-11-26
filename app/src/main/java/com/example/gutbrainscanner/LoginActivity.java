package com.example.gutbrainscanner;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * First screen: sign in to an account on this phone, or create one (name, birthday, password).
 * New accounts then go to the Terms, then the survey.
 */
public class LoginActivity extends BaseActivity {

    private boolean creating;
    private EditText nameField, passField, confirmField;
    private TextView error, switchLink, subtitle, birthdayValue;
    private Button submit;
    private LinearLayout createOnly, confirmBox;
    private String birthday; // yyyy-MM-dd

    /** Where a signed-in user goes next: Terms (if not agreed yet), then the survey (if not taken), then Home. */
    public static void routeIntoApp(Activity a) {
        Intent i;
        if (!TermsActivity.hasAccepted(a)) {
            i = new Intent(a, TermsActivity.class).putExtra(TermsActivity.EXTRA_ACCEPT, true);
        } else if (!GutStore.hasResult(a)) {
            i = new Intent(a, MainActivity.class).putExtra(MainActivity.EXTRA_MODE, MainActivity.MODE_RETAKE);
        } else {
            i = new Intent(a, HomeActivity.class);
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        a.startActivity(i);
        a.finish();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        if (Accounts.current(this) != null) {
            routeIntoApp(this);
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

        // Birthday (create only)
        createOnly = new LinearLayout(this);
        createOnly.setOrientation(LinearLayout.VERTICAL);
        createOnly.addView(label("Birthday"));
        birthdayValue = Ui.text(this, "Select your birthday", 15, false);
        birthdayValue.setTextColor(Ui.MUTED);
        birthdayValue.setBackground(Ui.rounded(Ui.BG, 12, this));
        int p = Ui.dp(this, 12);
        birthdayValue.setPadding(p, p, p, p);
        birthdayValue.setCompoundDrawables(null, null, Icons.get(this, "clock", Ui.MUTED, 18), null);
        birthdayValue.setOnClickListener(v -> pickBirthday());
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bp.setMargins(0, 0, 0, Ui.dp(this, 8));
        createOnly.addView(birthdayValue, bp);
        card.addView(createOnly);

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

        TextView note = Ui.muted(this, "Your account and data are saved only on this phone. Your birthday is used "
                + "only to turn on Under-18 mode, which keeps your data private.", 13);
        note.setPadding(Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 4), 0);
        page.addView(note);

        refresh(title);
    }

    private void pickBirthday() {
        Calendar cal = Calendar.getInstance();
        int y = cal.get(Calendar.YEAR) - 16, m = 0, d = 1;
        int[] cur = birthday == null ? null : Accounts.parseDate(birthday);
        if (cur != null) {
            y = cur[0];
            m = cur[1] - 1;
            d = cur[2];
        }
        Dialogs.date(this, "Your birthday", y, m, d, (year, month, day) -> {
            Calendar picked = Calendar.getInstance();
            picked.set(year, month, day);
            if (picked.getTimeInMillis() > System.currentTimeMillis()) {
                Dialogs.toast(this, "Your birthday can't be in the future");
                return;
            }
            birthday = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day);
            birthdayValue.setText(L.date(picked.getTime()));
            birthdayValue.setTextColor(Ui.TEXT);
        });
    }

    private void refresh(TextView title) {
        title.setText(L.t(creating ? "Create your account" : "Welcome back"));
        subtitle.setText(L.t(creating ? "Your survey, scores and food log will be saved under your name."
                : "Sign in to see your gut health data."));
        createOnly.setVisibility(creating ? View.VISIBLE : View.GONE);
        confirmBox.setVisibility(creating ? View.VISIBLE : View.GONE);
        submit.setText(L.t(creating ? "Create account" : "Sign in"));
        switchLink.setText(L.t(creating ? "I already have an account" : "Create a new account"));
        error.setVisibility(View.GONE);
    }

    private TextView label(String text) {
        TextView l = Ui.text(this, text, 13, true);
        l.setTextColor(Ui.MUTED);
        l.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 4));
        return l;
    }

    private EditText field(LinearLayout parent, String label, int inputType) {
        parent.addView(label(label));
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
            if (birthday == null) err = "Please select your birthday.";
            else if (!pass.equals(confirmField.getText().toString())) err = "The passwords don't match.";
            else err = Accounts.create(this, name, pass, birthday);
        } else {
            err = Accounts.signIn(this, name, pass);
        }
        if (err != null) {
            error.setText(L.t(err));
            error.setVisibility(View.VISIBLE);
            return;
        }
        routeIntoApp(this);
    }

    @Override
    protected void onBackButton() {
        finish();
    }
}
