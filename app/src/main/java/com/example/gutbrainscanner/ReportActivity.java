package com.example.gutbrainscanner;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;

import androidx.core.content.FileProvider;

import java.io.File;

/** Doctor/Parent Report: makes a PDF summary on the phone and lets the person share or save it. */
public class ReportActivity extends BaseActivity {

    private File last;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        setupPage("Report", TAB_OTHER);
        Ui.title(page, "Doctor/Parent Report", "A one-tap PDF summary to bring to an appointment or show a parent.");

        LinearLayout what = Ui.addCard(page);
        what.addView(Ui.heading(this, "book", "What's in it"));
        what.addView(Ui.bullet(this, "check", Ui.GOOD, "Your gut health score, what it means, and how it has changed"));
        what.addView(Ui.bullet(this, "check", Ui.GOOD, "The areas to work on and what's going well"));
        what.addView(Ui.bullet(this, "check", Ui.GOOD, "Food patterns from the last 30 days, including plant variety and ultra-processed food"));
        what.addView(Ui.bullet(this, "check", Ui.GOOD, "Caffeine from the last 7 days, if you track it"));
        what.addView(Ui.bullet(this, "check", Ui.GOOD, "All of your survey answers, including symptoms and conditions"));

        LinearLayout privacy = Ui.addCard(page);
        privacy.addView(Ui.heading(this, "lock", "Private by design"));
        privacy.addView(Ui.text(this, "The PDF is made on this phone and isn't uploaded anywhere. It includes your name and "
                + "health answers, so only send it to people you trust.", 15, false));

        Button make = Ui.primaryButton(this, "Create PDF and share");
        make.setOnClickListener(v -> create(true));
        page.addView(make);
        Button view = Ui.secondaryButton(this, "Create PDF and open it");
        view.setOnClickListener(v -> create(false));
        page.addView(view);
    }

    private void create(boolean share) {
        try {
            last = HealthReport.build(this);
        } catch (Exception e) {
            Dialogs.toast(this, L.t("Couldn't make the report:") + " " + e.getMessage());
            return;
        }
        Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", last);
        Intent i;
        if (share) {
            i = new Intent(Intent.ACTION_SEND);
            i.setType("application/pdf");
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.putExtra(Intent.EXTRA_SUBJECT, L.t("Gut Health Summary"));
            i = Intent.createChooser(i, L.t("Share report"));
        } else {
            i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, "application/pdf");
        }
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(i);
        } catch (Exception e) {
            Dialogs.toast(this, "No app found to open PDFs. Try Share instead.");
        }
    }
}
