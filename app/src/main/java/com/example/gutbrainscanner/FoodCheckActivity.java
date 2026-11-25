package com.example.gutbrainscanner;

import android.content.ActivityNotFoundException;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import org.json.JSONObject;

import java.io.File;

/** Type a food or photograph its label, get gut-health feedback, then log it. */
public class FoodCheckActivity extends AppCompatActivity {

    private FoodAnalyzer analyzer;
    private Survey.Result surveyResult;

    private EditText nameField;
    private LinearLayout reportBox;
    private TextView status;
    private Uri photoUri;
    private FoodAnalyzer.Report lastReport;
    private String lastSource;

    private final ActivityResultLauncher<Uri> takePhoto =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), saved -> {
                if (Boolean.TRUE.equals(saved) && photoUri != null) readLabel(photoUri);
            });

    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhoto =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) readLabel(uri);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scroll = new ScrollView(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(page);
        Ui.padForSystemBars(scroll, 16);
        setContentView(scroll);

        try {
            analyzer = new FoodAnalyzer(new JSONObject(Survey.readAsset(this, "foods.json")));
        } catch (Exception e) {
            page.addView(Ui.text(this, "Could not load foods.json: " + e.getMessage(), 16, false));
            return;
        }
        surveyResult = GutStore.getResult(this);

        page.addView(Ui.text(this, "Check a food", 24, true));
        page.addView(Ui.text(this, "Type what you're eating. You can list a whole meal, like "
                + "\"chicken, brown rice and broccoli\".", 15, false));

        nameField = new EditText(this);
        nameField.setHint("e.g. greek yogurt with berries");
        nameField.setInputType(InputType.TYPE_CLASS_TEXT);
        page.addView(nameField);

        Button check = new Button(this);
        check.setText("Check this food");
        check.setOnClickListener(v -> {
            String name = nameField.getText().toString().trim();
            if (name.isEmpty()) {
                Toast.makeText(this, "Type a food first", Toast.LENGTH_SHORT).show();
                return;
            }
            showReport(analyzer.analyzeName(name), "text");
        });
        page.addView(check);

        TextView or = Ui.text(this, "Or scan the Nutrition Facts / ingredients label:", 15, true);
        or.setPadding(0, Ui.dp(this, 16), 0, Ui.dp(this, 4));
        page.addView(or);
        page.addView(Ui.text(this, "Tip: type the product name above first for better results.", 13, false));

        LinearLayout photoRow = new LinearLayout(this);
        photoRow.setOrientation(LinearLayout.HORIZONTAL);
        Button camera = new Button(this);
        camera.setText("Take a photo");
        camera.setOnClickListener(v -> openCamera());
        Button gallery = new Button(this);
        gallery.setText("Choose a photo");
        gallery.setOnClickListener(v -> pickPhoto.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build()));
        photoRow.addView(camera);
        photoRow.addView(gallery);
        page.addView(photoRow);

        status = Ui.text(this, "", 14, false);
        page.addView(status);

        reportBox = new LinearLayout(this);
        reportBox.setOrientation(LinearLayout.VERTICAL);
        reportBox.setPadding(0, Ui.dp(this, 12), 0, 0);
        page.addView(reportBox);
    }

    private void openCamera() {
        try {
            File dir = new File(getCacheDir(), "photos");
            if (!dir.exists() && !dir.mkdirs()) throw new IllegalStateException("no photo folder");
            File file = new File(dir, "label.jpg");
            photoUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
            takePhoto.launch(photoUri);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No camera app found", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Could not open the camera: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    /** Uses ML Kit (on the phone, no internet needed) to read the text on the label. */
    private void readLabel(Uri uri) {
        status.setText("Reading the label...");
        reportBox.removeAllViews();
        try {
            InputImage image = InputImage.fromFilePath(this, uri);
            TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            recognizer.process(image)
                    .addOnSuccessListener(text -> {
                        status.setText("");
                        String words = text.getText();
                        if (words.trim().isEmpty()) {
                            status.setText("I couldn't find any text. Try again closer, with good light, and hold the phone flat.");
                            return;
                        }
                        FoodAnalyzer.Report r = analyzer.analyzeLabel(words, nameField.getText().toString());
                        if (!r.recognized) {
                            status.setText("I read the photo but couldn't find Nutrition Facts or ingredients. "
                                    + "Try a clearer photo of the label.");
                            return;
                        }
                        showReport(r, "label");
                    })
                    .addOnFailureListener(e -> status.setText("Couldn't read the photo: " + e.getMessage()));
        } catch (Exception e) {
            status.setText("Couldn't open the photo: " + e.getMessage());
        }
    }

    private void showReport(FoodAnalyzer.Report r, String source) {
        analyzer.personalize(r, surveyResult);
        lastReport = r;
        lastSource = source;
        reportBox.removeAllViews();
        status.setText("");

        TextView title = Ui.text(this, r.name, 20, true);
        reportBox.addView(title);

        TextView verdict = Ui.text(this, r.verdict(), 18, true);
        verdict.setTextColor(!r.recognized ? Color.GRAY
                : r.level() > 0 ? Color.parseColor("#3C8D2F")
                : r.level() == 0 ? Color.parseColor("#B58105")
                : Color.parseColor("#C0392B"));
        reportBox.addView(verdict);

        if (!r.recognized) {
            reportBox.addView(Ui.text(this, "This food isn't in the app's list yet. Try a simpler name "
                    + "(like \"yogurt\" or \"chips\"), list the ingredients, or scan the label.", 15, false));
            return;
        }

        if (!r.matchedFoods.isEmpty()) {
            reportBox.addView(Ui.text(this, "Found: " + String.join(", ", r.matchedFoods), 14, false));
        }
        for (String fact : r.labelFacts) {
            reportBox.addView(Ui.text(this, "• " + fact, 14, false));
        }

        addList("Good for your gut", r.good, "✓ ");
        addList("Things to watch", r.bad, "! ");
        addList("Based on your survey", r.personal, "→ ");
        if (r.good.isEmpty() && r.bad.isEmpty()) {
            reportBox.addView(Ui.text(this, "This food is fairly neutral for your gut: not much fiber, "
                    + "but nothing that works against it either.", 15, false));
        }

        Button log = new Button(this);
        log.setText("Add to my food log");
        log.setOnClickListener(v -> {
            try {
                GutStore.addFood(this, FoodAnalyzer.toLogEntry(lastReport, lastSource, System.currentTimeMillis()));
                Toast.makeText(this, "Logged!", Toast.LENGTH_SHORT).show();
                log.setEnabled(false);
                log.setText("Added to your log");
            } catch (Exception e) {
                Toast.makeText(this, "Could not save", Toast.LENGTH_SHORT).show();
            }
        });
        reportBox.addView(log);
        reportBox.setVisibility(View.VISIBLE);
    }

    private void addList(String heading, java.util.List<String> lines, String bullet) {
        if (lines.isEmpty()) return;
        TextView h = Ui.text(this, heading, 16, true);
        h.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 2));
        reportBox.addView(h);
        for (String line : lines) {
            TextView t = Ui.text(this, bullet + line, 15, false);
            t.setPadding(0, 0, 0, Ui.dp(this, 4));
            reportBox.addView(t);
        }
    }
}
