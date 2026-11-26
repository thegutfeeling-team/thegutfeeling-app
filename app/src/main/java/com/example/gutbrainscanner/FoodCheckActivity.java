package com.example.gutbrainscanner;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.FileProvider;

import com.google.mlkit.common.model.LocalModel;
import com.google.mlkit.vision.barcode.BarcodeScanner;
import com.google.mlkit.vision.barcode.BarcodeScannerOptions;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.label.ImageLabel;
import com.google.mlkit.vision.label.ImageLabeler;
import com.google.mlkit.vision.label.ImageLabeling;
import com.google.mlkit.vision.label.custom.CustomImageLabelerOptions;
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import org.json.JSONObject;

import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Three ways to check a food:
 *  1. Snap a photo of the meal itself (ML Kit image labeling) - identifies the food and logs it
 *  2. Type it (a single food or a whole meal)
 *  3. Photograph the Nutrition Facts / ingredients label (ML Kit text recognition)
 * All of it runs on the phone, no internet needed.
 */
public class FoodCheckActivity extends BaseActivity {

    /** Open this screen and go straight to the camera for a meal photo. */
    public static final String EXTRA_START_PHOTO = "start_photo";
    /** Opens the screen and checks this food right away (used by Student Mode). */
    public static final String EXTRA_CHECK_TEXT = "check_text";
    /** Optional: Google's AIY food classifier, to recognize ~2,000 dishes instead of ~25 food labels. */
    private static final String FOOD_MODEL = "food_model.tflite";

    private FoodAnalyzer analyzer;
    private GutBrain gutBrain;
    private Survey.Result surveyResult;

    private EditText nameField;
    private LinearLayout reportBox;
    private TextView status;
    private Uri photoUri;
    private int photoMode; // MODE_MEAL, MODE_LABEL or MODE_BARCODE
    private static final int MODE_MEAL = 0, MODE_LABEL = 1, MODE_BARCODE = 2;
    private SmartSwap swaps;
    private FoodAnalyzer.Report lastReport;
    private String lastSource;

    private final ActivityResultLauncher<Uri> takePhoto =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), saved -> {
                if (Boolean.TRUE.equals(saved) && photoUri != null) handlePhoto(photoUri);
            });

    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhoto =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) handlePhoto(uri);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;
        setupPage("Check a food", TAB_FOOD);

        try {
            analyzer = new FoodAnalyzer(new JSONObject(Survey.readAsset(this, "foods.json")));
        } catch (Exception e) {
            page.addView(Ui.text(this, "Could not load foods.json: " + e.getMessage(), 16, false));
            return;
        }
        analyzer.setAdditives(Additives.load(this));
        swaps = SmartSwap.load(this);
        try {
            gutBrain = GutBrain.load(this);
        } catch (Exception ignored) {
        }
        surveyResult = GutStore.getResult(this);

        // ---- 1. Photo of the meal (the main way)
        Ui.title(page, "Check a food", "Photograph your meal, type it, or scan a label.");
        LinearLayout hero = Ui.hero(this, "Snap your meal", hasFoodModel()
                ? "Take a photo of your plate. The app recognizes about 2,000 dishes and adds them to your log."
                : "Take a photo of your plate. The app identifies the food so you can log it. "
                + "Works best for fruit, vegetables, pizza, burgers, sushi, cake and coffee.");
        Button snap = Ui.primaryButton(this, "Take a photo");
        snap.setOnClickListener(v -> openCamera(MODE_MEAL));
        Button pick = Ui.secondaryButton(this, "Choose photo");
        pick.setBackground(Ui.rounded(Ui.CARD, 12, this));
        pick.setOnClickListener(v -> openGallery(MODE_MEAL));
        LinearLayout photoRow = Ui.row(this, snap, pick);
        photoRow.setPadding(0, Ui.dp(this, 10), 0, 0);
        hero.addView(photoRow);
        page.addView(hero);

        // ---- 2. Type it
        LinearLayout typeCard = Ui.addCard(page);
        typeCard.addView(Ui.heading(this, "keyboard", "Type it"));
        typeCard.addView(Ui.muted(this, "One food or a whole meal, like \"chicken, brown rice and broccoli\".", 14));
        nameField = new EditText(this);
        nameField.setHint(L.t("e.g. greek yogurt with berries"));
        nameField.setInputType(InputType.TYPE_CLASS_TEXT);
        nameField.setTextColor(Ui.TEXT);
        nameField.setHintTextColor(Ui.MUTED);
        nameField.setBackground(Ui.rounded(Ui.BG, 14, this));
        int p = Ui.dp(this, 12);
        nameField.setPadding(p, p, p, p);
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        fp.setMargins(0, Ui.dp(this, 10), 0, Ui.dp(this, 4));
        typeCard.addView(nameField, fp);
        Button check = Ui.primaryButton(this, "Check this food");
        check.setOnClickListener(v -> {
            String name = nameField.getText().toString().trim();
            if (name.isEmpty()) {
                Dialogs.toast(this, "Type a food first");
                return;
            }
            showReport(analyzer.analyzeName(name), "text", true);
        });
        typeCard.addView(check);

        // ---- 3. Barcode (most accurate for packaged food)
        LinearLayout barCard = Ui.addCard(page);
        barCard.addView(Ui.heading(this, "search", "Scan a barcode"));
        barCard.addView(Ui.muted(this, "The most accurate way to check packaged food. Looks up the real ingredients, "
                + "processing level and additives in Open Food Facts, a free food database. Needs internet.", 14));
        Button barCam = Ui.primaryButton(this, "Scan barcode");
        barCam.setOnClickListener(v -> openCamera(MODE_BARCODE));
        Button barType = Ui.secondaryButton(this, "Type the number");
        barType.setOnClickListener(v -> typeBarcode());
        barCard.addView(Ui.row(this, barCam, barType));

        // ---- 4. Photo of the label
        LinearLayout labelCard = Ui.addCard(page);
        labelCard.addView(Ui.heading(this, "tag", "Scan a label"));
        labelCard.addView(Ui.muted(this, "Nutrition Facts or ingredients. Hold the phone flat in good light. "
                + "Typing the product name above first gives better results.", 14));
        Button labelCam = Ui.primaryButton(this, "Take a photo");
        labelCam.setOnClickListener(v -> openCamera(MODE_LABEL));
        Button labelGallery = Ui.secondaryButton(this, "Choose photo");
        labelGallery.setOnClickListener(v -> openGallery(MODE_LABEL));
        labelCard.addView(Ui.row(this, labelCam, labelGallery));

        status = Ui.muted(this, "", 15);
        status.setPadding(Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4), 0);
        page.addView(status);

        reportBox = new LinearLayout(this);
        reportBox.setOrientation(LinearLayout.VERTICAL);
        page.addView(reportBox);

        if (savedInstanceState == null && getIntent().getBooleanExtra(EXTRA_START_PHOTO, false)) {
            openCamera(MODE_MEAL);
        }
        String preset = getIntent().getStringExtra(EXTRA_CHECK_TEXT);
        if (savedInstanceState == null && preset != null && !preset.isEmpty()) {
            nameField.setText(preset);
            showReport(analyzer.analyzeName(preset), "text", true);
        }
    }

    // ---------------------------------------------------------------- photos

    private void openCamera(int mode) {
        photoMode = mode;
        try {
            File dir = new File(getCacheDir(), "photos");
            if (!dir.exists() && !dir.mkdirs()) throw new IllegalStateException("no photo folder");
            File file = new File(dir, mode == MODE_LABEL ? "label.jpg" : mode == MODE_BARCODE ? "barcode.jpg" : "meal.jpg");
            photoUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
            takePhoto.launch(photoUri);
        } catch (ActivityNotFoundException e) {
            Dialogs.toast(this, "No camera app found");
        } catch (Exception e) {
            Dialogs.toast(this, "Could not open the camera: " + e.getMessage());
        }
    }

    private void openGallery(int mode) {
        photoMode = mode;
        pickPhoto.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    private void handlePhoto(Uri uri) {
        reportBox.removeAllViews();
        InputImage image;
        try {
            image = InputImage.fromFilePath(this, uri);
        } catch (Exception e) {
            status.setText(L.t("Couldn't open the photo:") + " " + e.getMessage());
            return;
        }
        if (photoMode == MODE_LABEL) readLabel(image);
        else if (photoMode == MODE_BARCODE) scanBarcode(image);
        else recognizeMeal(image, uri);
    }

    /** Reads the text on a Nutrition Facts / ingredients label. */
    private void readLabel(InputImage image) {
        status.setText(L.t("Reading the label..."));
        TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        recognizer.process(image)
                .addOnSuccessListener(text -> {
                    status.setText("");
                    String words = text.getText();
                    if (words.trim().isEmpty()) {
                        status.setText(L.t("I couldn't find any text. Try again closer, with good light, and hold the phone flat."));
                        return;
                    }
                    FoodAnalyzer.Report r = analyzer.analyzeLabel(words, nameField.getText().toString());
                    if (!r.recognized) {
                        status.setText(L.t("I read the photo but couldn't find Nutrition Facts or ingredients. "
                                + "Try a clearer photo of the label."));
                        return;
                    }
                    showReport(r, "label", true);
                })
                .addOnFailureListener(e -> status.setText(L.t("Couldn't read the photo:") + " " + e.getMessage()));
    }

    // ---------------------------------------------------------------- barcodes

    private void scanBarcode(InputImage image) {
        status.setText(L.t("Finding the barcode..."));
        BarcodeScannerOptions options = new BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E)
                .build();
        BarcodeScanning.getClient(options).process(image)
                .addOnSuccessListener(codes -> {
                    String value = null;
                    for (Barcode b : codes) {
                        if (b.getRawValue() != null && !b.getRawValue().isEmpty()) {
                            value = b.getRawValue();
                            break;
                        }
                    }
                    if (value == null) {
                        status.setText(L.t("No barcode found. Fill the photo with the barcode, hold steady, and try again. "
                                + "You can also type the number under it."));
                        return;
                    }
                    lookupBarcode(value);
                })
                .addOnFailureListener(e -> status.setText(L.t("Couldn't read the photo:") + " " + e.getMessage()));
    }

    private void typeBarcode() {
        final EditText field = new EditText(this);
        field.setInputType(InputType.TYPE_CLASS_NUMBER);
        field.setHint(L.t("Numbers under the barcode"));
        field.setTextColor(Ui.TEXT);
        field.setHintTextColor(Ui.MUTED);
        field.setBackground(Ui.rounded(Ui.BG, 12, this));
        int p = Ui.dp(this, 12);
        field.setPadding(p, p, p, p);
        Dialogs.custom(this, L.t("Type the barcode"), field, L.t("Look it up"), () -> {
            String code = field.getText().toString().trim();
            if (code.length() < 6) {
                Dialogs.toast(this, "That number looks too short");
                return;
            }
            lookupBarcode(code);
        }, L.t("Cancel"), null);
    }

    private void lookupBarcode(String code) {
        reportBox.removeAllViews();
        status.setText(L.t("Looking up the product..."));
        new Thread(() -> {
            JSONObject product = null;
            String problem = null;
            try {
                product = OpenFoodFacts.lookup(code);
            } catch (Exception e) {
                problem = e.getMessage();
            }
            final JSONObject found = product;
            final String err = problem;
            runOnUiThread(() -> {
                if (isFinishing()) return;
                if (err != null) {
                    status.setText(L.t("Couldn't reach Open Food Facts. Check your internet connection and try again."));
                } else if (found == null) {
                    status.setText(L.f("Barcode {0} isn't in Open Food Facts yet. Try scanning the label instead.", code));
                } else {
                    showReport(analyzer.analyzeProduct(found, code), "barcode", true);
                }
            });
        }).start();
    }

    private boolean hasFoodModel() {
        try (InputStream in = getAssets().open(FOOD_MODEL)) {
            return in != null;
        } catch (Exception e) {
            return false;
        }
    }

    /** Identifies the food in a photo of the meal, then lets the user confirm what's on the plate. */
    private void recognizeMeal(InputImage image, Uri uri) {
        status.setText(L.t("Looking at your meal..."));
        ImageLabeler labeler;
        if (hasFoodModel()) {
            LocalModel model = new LocalModel.Builder().setAssetFilePath(FOOD_MODEL).build();
            labeler = ImageLabeling.getClient(new CustomImageLabelerOptions.Builder(model)
                    .setConfidenceThreshold(0.1f)
                    .setMaxResultCount(6)
                    .build());
        } else {
            labeler = ImageLabeling.getClient(new ImageLabelerOptions.Builder()
                    .setConfidenceThreshold(0.4f)
                    .build());
        }
        labeler.process(image)
                .addOnSuccessListener(labels -> showMealGuesses(labels, uri))
                .addOnFailureListener(e -> status.setText(L.t("Couldn't look at the photo:") + " " + e.getMessage()));
    }

    private void showMealGuesses(List<ImageLabel> labels, Uri uri) {
        List<String> names = new ArrayList<>();
        List<String> seen = new ArrayList<>();
        for (ImageLabel l : labels) {
            String t = l.getText().replace('_', ' ').trim();
            if (!t.isEmpty()) seen.add(t);
            names.add(t);
        }
        List<String> foods = analyzer.foodsFromPhotoLabels(names);
        status.setText("");
        reportBox.removeAllViews();
        LinearLayout card = Ui.addCard(reportBox);
        card.addView(Ui.heading(this, "camera", "Your meal"));

        // Show the photo
        Bitmap thumb = loadThumbnail(uri, 900);
        if (thumb != null) {
            ImageView img = new ImageView(this);
            img.setImageBitmap(thumb);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            img.setBackground(Ui.rounded(Ui.BG, 18, this));
            img.setClipToOutline(true);
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 200));
            ip.setMargins(0, Ui.dp(this, 4), 0, Ui.dp(this, 10));
            card.addView(img, ip);
        }

        if (foods.isEmpty()) {
            String saw = seen.isEmpty() ? "nothing I recognize" : String.join(", ", seen).toLowerCase(Locale.US);
            card.addView(Ui.text(this, "I saw " + saw + ", but couldn't match it to a food. "
                    + "Type what's on the plate above, or try a closer photo.", 15, false));
            return;
        }
        card.addView(Ui.text(this, "Tap everything that's on your plate, then check the meal.", 15, true));
        card.addView(Ui.muted(this, "Anything missing? Type it in the box above.", 13));

        final Set<String> picked = new LinkedHashSet<>();
        picked.add(foods.get(0));
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.VERTICAL);
        final Button checkMeal = Ui.primaryButton(this, "");
        for (final String food : foods) {
            final TextView chip = Ui.chip(this, food, picked.contains(food));
            chip.setOnClickListener(v -> {
                if (picked.contains(food)) picked.remove(food);
                else picked.add(food);
                Ui.styleChip(this, chip, picked.contains(food));
                updateCheckButton(checkMeal, picked);
            });
            chips.addView(chip);
        }
        card.addView(chips);
        updateCheckButton(checkMeal, picked);
        checkMeal.setOnClickListener(v -> {
            if (picked.isEmpty()) {
                Dialogs.toast(this, "Tap at least one food");
                return;
            }
            String meal = String.join(", ", picked);
            nameField.setText(meal);
            showReport(analyzer.analyzeName(meal), "photo", false);
        });
        card.addView(checkMeal);

        // Show the top guess right away
        nameField.setText(foods.get(0));
        showReport(analyzer.analyzeName(foods.get(0)), "photo", false);
    }

    private void updateCheckButton(Button b, Set<String> picked) {
        b.setText(L.t(picked.size() <= 1 ? "Check this meal" : "Check meal (" + picked.size() + " foods)"));
    }

    /** Loads a smaller copy of the photo so it doesn't use too much memory. */
    private Bitmap loadThumbnail(Uri uri, int maxSize) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                BitmapFactory.decodeStream(in, null, bounds);
            }
            int sample = 1;
            while (Math.max(bounds.outWidth, bounds.outHeight) / sample > maxSize) sample *= 2;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                return BitmapFactory.decodeStream(in, null, opts);
            }
        } catch (Exception e) {
            return null;
        }
    }

    // ---------------------------------------------------------------- results

    /** @param clearFirst false keeps the photo card at the top and replaces only the report below it */
    private void showReport(FoodAnalyzer.Report r, String source, boolean clearFirst) {
        analyzer.personalize(r, surveyResult);
        lastReport = r;
        lastSource = source;
        if (clearFirst) reportBox.removeAllViews();
        else if (reportBox.getChildCount() > 1) reportBox.removeViews(1, reportBox.getChildCount() - 1);
        status.setText("");

        LinearLayout card = Ui.addCard(reportBox);
        card.addView(Ui.text(this, r.name, 20, true));
        int color = r.recognized ? Ui.levelColor(r.level()) : Ui.MUTED;
        card.addView(Ui.pill(this, r.verdict(), color));

        if (!r.recognized) {
            card.addView(Ui.text(this, "This food isn't in the app's list yet. Try a simpler name "
                    + "(like \"yogurt\" or \"chips\"), list the ingredients, or scan the label.", 15, false));
            return;
        }
        if (!r.matchedFoods.isEmpty()) card.addView(Ui.muted(this, "Found: " + String.join(", ", r.matchedFoods), 14));
        if (!r.brand.isEmpty()) card.addView(Ui.muted(this, r.brand, 14));
        for (String fact : r.labelFacts) card.addView(Ui.bullet(this, "dot", Ui.MUTED, fact));

        addList(card, "Good for your gut", r.good, "check", Ui.GOOD);
        addList(card, "Things to watch", r.bad, "alert", Ui.BAD);
        addList(card, "Based on your survey", r.personal, "user", Ui.PRIMARY);
        if (!r.digm.isEmpty()) {
            JSONObject info = analyzer.digmInfo();
            List<String> good = new ArrayList<>();
            List<String> limit = new ArrayList<>();
            for (String d : r.digm) {
                JSONObject c = info.optJSONObject(d);
                if (c == null) continue;
                if (c.optBoolean("good")) good.add(c.optString("label"));
                else limit.add(c.optString("label"));
            }
            addList(card, "DI-GM gut-friendly groups", good, "check", Ui.GOOD);
            addList(card, "DI-GM groups to limit", limit, "x", Ui.BAD);
        }
        if (r.good.isEmpty() && r.bad.isEmpty()) {
            card.addView(Ui.text(this, "Fairly neutral for your gut: not much fiber, "
                    + "but nothing that works against it either.", 15, false));
        }

        Button log = Ui.primaryButton(this, "Add to my food log");
        log.setOnClickListener(v -> {
            try {
                GutStore.addFood(this, FoodAnalyzer.toLogEntry(lastReport, lastSource, System.currentTimeMillis()));
                Dialogs.toast(this, "Logged!");
                log.setEnabled(false);
                log.setAlpha(0.5f);
                log.setText(L.t("Added to your log"));
            } catch (Exception e) {
                Dialogs.toast(this, "Could not save");
            }
        });
        card.addView(log);
        if (!r.dataSource.isEmpty()) {
            TextView src = Ui.muted(this, L.t("Product data:") + " " + r.dataSource
                    + (r.barcode.isEmpty() ? "" : " · " + r.barcode), 12);
            src.setPadding(0, Ui.dp(this, 8), 0, 0);
            card.addView(src);
        }

        // ---- Additive Decoder
        if (!r.additives.isEmpty()) addAdditiveCard(r);

        // ---- Smart Swap
        if (swaps != null) {
            List<SmartSwap.Swap> list = swaps.suggest(r, analyzer);
            if (!list.isEmpty()) addSwapCard(list);
        }

        // ---- Gut-brain connection for this food
        if (gutBrain != null) {
            List<String> ids = gutBrain.compoundsFor(r.tags, r.compounds);
            if (!ids.isEmpty()) {
                LinearLayout gb = Ui.addCard(reportBox);
                gb.addView(Ui.heading(this, "brain", "Gut-brain connection"));
                for (String id : ids) {
                    JSONObject c = gutBrain.compound(id);
                    boolean good = c.optBoolean("good");
                    LinearLayout row = Ui.bullet(this, good ? "check" : "alert", good ? Ui.GOOD : Ui.BAD, c.optString("name"));
                    gb.addView(row);
                    TextView s = Ui.muted(this, c.optString("short"), 13);
                    s.setPadding(Ui.dp(this, 28), 0, 0, Ui.dp(this, 6));
                    gb.addView(s);
                }
                Button watch = Ui.primaryButton(this, "Watch how it reaches your brain");
                final ArrayList<String> compoundIds = new ArrayList<>(ids);
                final String foodName = r.name;
                watch.setOnClickListener(v -> open(new Intent(this, PathwayActivity.class)
                        .putStringArrayListExtra(PathwayActivity.EXTRA_COMPOUNDS, compoundIds)
                        .putExtra(PathwayActivity.EXTRA_FOOD, foodName)));
                gb.addView(watch);
                Button more = Ui.secondaryButton(this, "See the research");
                final String meal = String.join(", ", r.matchedFoods);
                more.setOnClickListener(v -> open(new Intent(this, GutBrainActivity.class)
                        .putExtra(GutBrainActivity.EXTRA_MEAL, meal)));
                gb.addView(more);
            }
        }
        scroll.post(() -> scroll.smoothScrollTo(0, reportBox.getTop()));
    }

    private void addAdditiveCard(FoodAnalyzer.Report r) {
        Additives decoder = Additives.load(this);
        LinearLayout card = Ui.addCard(reportBox);
        card.addView(Ui.heading(this, "flask", "Additive Decoder"));
        card.addView(Ui.muted(this, "Specific additives in this food, and what research says about them.", 14));
        for (JSONObject a : r.additives) {
            card.addView(Ui.divider(this));
            LinearLayout top = new LinearLayout(this);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(android.view.Gravity.CENTER_VERTICAL);
            top.addView(Ui.text(this, a.optString("name"), 16, true),
                    new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            String level = a.optString("level");
            top.addView(Ui.pill(this, decoder == null ? level : decoder.levelLabel(level), Additives.levelColor(level)));
            card.addView(top);
            card.addView(Ui.muted(this, a.optString("what"), 13));
            TextView finding = Ui.text(this, a.optString("finding"), 14, false);
            finding.setPadding(0, Ui.dp(this, 6), 0, 0);
            card.addView(finding);
            card.addView(GutBrainViews.evidenceBadge(this, gutBrain, a.optString("evidence")));
            org.json.JSONArray src = a.optJSONArray("sources");
            for (int i = 0; src != null && i < src.length(); i++) {
                JSONObject s = gutBrain == null ? null : gutBrain.source(src.optString(i));
                if (s == null) continue;
                TextView link = Ui.link(this, s.optString("title"), "external");
                final String url = s.optString("url");
                link.setOnClickListener(v -> GutBrainViews.openLink(this, url));
                card.addView(link);
            }
        }
    }

    private void addSwapCard(List<SmartSwap.Swap> list) {
        LinearLayout card = Ui.addCard(reportBox);
        card.addView(Ui.heading(this, "refresh", "Smart Swap"));
        for (int i = 0; i < list.size(); i++) {
            SmartSwap.Swap w = list.get(i);
            if (i > 0) card.addView(Ui.divider(this));
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            TextView from = Ui.muted(this, w.from, 14);
            row.addView(from);
            android.widget.ImageView arrow = Ui.icon(this, "arrow_right", 16, Ui.MUTED);
            LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(Ui.dp(this, 16), Ui.dp(this, 16));
            ap.setMargins(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);
            row.addView(arrow, ap);
            row.addView(Ui.text(this, w.to, 15, true), new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            card.addView(row);
            TextView why = Ui.text(this, w.why, 14, false);
            why.setPadding(0, Ui.dp(this, 4), 0, 0);
            card.addView(why);
            if (w.checked != null && w.checked.recognized) {
                card.addView(Ui.pill(this, w.checked.verdict(), Ui.levelColor(w.checked.level())));
            }
            final String check = w.check;
            TextView tryIt = Ui.link(this, "Check the swap", "chevron_right");
            tryIt.setOnClickListener(v -> {
                nameField.setText(check);
                showReport(analyzer.analyzeName(check), "text", true);
            });
            card.addView(tryIt);
        }
    }

    private void addList(LinearLayout card, String heading, List<String> lines, String icon, int color) {
        if (lines.isEmpty()) return;
        TextView h = Ui.text(this, heading, 15, true);
        h.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 4));
        card.addView(h);
        for (String line : lines) card.addView(Ui.bullet(this, icon, color, line));
    }
}
