package com.example.gutbrainscanner;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Builds the Doctor/Parent Report: a clean PDF of the score, trend, survey answers, food patterns
 * and caffeine. Made on the phone; nothing is uploaded. The person chooses where to send it.
 */
public final class HealthReport {

    private static final int W = 612, H = 792, M = 54; // US Letter, 0.75" margins
    private static final int INK = Color.rgb(22, 32, 27), GREY = Color.rgb(96, 106, 101), RULE = Color.rgb(220, 226, 223);

    private final PdfDocument doc = new PdfDocument();
    private PdfDocument.Page page;
    private Canvas canvas;
    private int pageNo = 0;
    private float y;
    private final Paint title = paint(20, true, INK);
    private final Paint h2 = paint(13, true, INK);
    private final Paint body = paint(10.5f, false, INK);
    private final Paint small = paint(8.5f, false, GREY);
    private final Paint rule = new Paint();
    private final int accent;
    private final String footer;

    private HealthReport(int accent, String footer) {
        this.accent = accent;
        this.footer = footer;
        rule.setColor(RULE);
        rule.setStrokeWidth(0.8f);
    }

    /** Writes the PDF to the app's cache and returns the file. */
    public static File build(Context c) throws Exception {
        Survey survey = Survey.load(c);
        Survey.Result result = GutStore.getResult(c);
        JSONObject acc = Accounts.current(c);
        String made = L.date(new Date());
        HealthReport r = new HealthReport(Ui.PRIMARY, L.t("GutBrainScanner report") + " · " + made
                + " · " + L.t("Not a medical diagnosis"));
        r.newPage();

        // ---- Header
        r.text(L.t("Gut Health Summary"), r.title, 26);
        String who = acc == null ? "" : acc.optString("name");
        Integer age = Accounts.age(c);
        r.text((who.isEmpty() ? "" : who + "   ·   ") + (age == null ? "" : L.f("Age {0}", age) + "   ·   ")
                + L.f("Made {0}", made), r.small, 18);
        r.para(L.t("This report was made by the GutBrainScanner app from the person's own survey answers and food log. "
                + "It is meant to help start a conversation with a doctor or parent. It is not a diagnosis."), r.small);
        r.gap(6);

        // ---- Score
        if (result != null) {
            r.section("Gut health score");
            JSONObject cat = survey.categoryFor(result.total);
            r.text(L.f("{0} out of {1}", result.total, result.max) + "   ·   " + L.t(cat.optString("label")), r.h2, 18);
            r.para(L.t("Based on the GDST-25 gut health questionnaire. Higher scores mean a higher likelihood of good gut health."), r.small);
            JSONArray hist = GutStore.getScoreHistory(c);
            if (hist.length() > 1) {
                SimpleDateFormat fmt = new SimpleDateFormat("MMM d, yyyy", Locale.getDefault());
                StringBuilder line = new StringBuilder(L.t("History:") + " ");
                int from = Math.max(0, hist.length() - 8);
                for (int i = from; i < hist.length(); i++) {
                    JSONObject e = hist.optJSONObject(i);
                    if (i > from) line.append("  →  ");
                    line.append(e.optInt("total")).append(" (").append(fmt.format(new Date(e.optLong("time")))).append(")");
                }
                r.para(line.toString(), r.body);
            }
            r.gap(4);

            // Areas to work on / going well
            List<Survey.Item> improve = new ArrayList<>();
            List<Survey.Item> good = new ArrayList<>();
            for (Survey.Item it : result.items) {
                if (it.max <= 0) continue;
                if (it.points < it.max * 0.6 && !it.fixed) improve.add(it);
                else if (it.points >= it.max) good.add(it);
            }
            improve.sort((a, b) -> Float.compare(a.points / (float) a.max, b.points / (float) b.max));
            if (!improve.isEmpty()) {
                r.text(L.t("Areas to work on"), r.h2, 16);
                for (int i = 0; i < Math.min(6, improve.size()); i++) {
                    Survey.Item it = improve.get(i);
                    r.bullet(L.t(it.name) + "  (" + it.points + "/" + it.max + ")");
                }
            }
            if (!good.isEmpty()) {
                r.text(L.t("Going well"), r.h2, 16);
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < Math.min(8, good.size()); i++) {
                    if (i > 0) sb.append(", ");
                    sb.append(L.t(good.get(i).goodName != null && !good.get(i).goodName.isEmpty() ? good.get(i).goodName : good.get(i).name));
                }
                r.para(sb.toString(), r.body);
            }
        }

        // ---- Food patterns
        long now = System.currentTimeMillis();
        List<JSONObject> foods = GutStore.recentFoods(c, 30, now);
        r.section("Food log, last 30 days");
        if (foods.isEmpty()) {
            r.para(L.t("No foods logged in the last 30 days."), r.body);
        } else {
            int great = 0, okay = 0, easy = 0;
            Map<String, Integer> counts = new HashMap<>();
            java.util.Set<String> plants7 = new java.util.HashSet<>();
            java.util.Set<String> upfDays = new java.util.HashSet<>();
            SimpleDateFormat dayKey = new SimpleDateFormat("yyyyMMdd", Locale.US);
            for (JSONObject f : foods) {
                int lv = f.optInt("level");
                if (lv > 0) great++;
                else if (lv == 0) okay++;
                else easy++;
                String n = f.optString("name");
                counts.put(n, counts.getOrDefault(n, 0) + 1);
                JSONArray tags = f.optJSONArray("tags");
                if (tags != null && tags.toString().contains("\"processed\"")) upfDays.add(dayKey.format(new Date(f.optLong("time"))));
                if (now - f.optLong("time") <= 7L * 24 * 3600 * 1000) {
                    JSONArray pl = f.optJSONArray("plants");
                    for (int i = 0; pl != null && i < pl.length(); i++) plants7.add(pl.optString(i));
                }
            }
            r.para(L.f("{0} foods logged: {1} great for the gut, {2} okay, {3} to go easy on.", foods.size(), great, okay, easy), r.body);
            r.para(L.f("Different plants in the last 7 days: {0} (research goal: 30 a week).", plants7.size()), r.body);
            r.para(L.f("Days with ultra-processed food: {0} of the last 30.", upfDays.size()), r.body);
            List<Map.Entry<String, Integer>> top = new ArrayList<>(counts.entrySet());
            top.sort((a, b) -> b.getValue() - a.getValue());
            StringBuilder sb = new StringBuilder(L.t("Most logged:") + " ");
            for (int i = 0; i < Math.min(8, top.size()); i++) {
                if (i > 0) sb.append(", ");
                sb.append(top.get(i).getKey()).append(" (").append(top.get(i).getValue()).append(")");
            }
            r.para(sb.toString(), r.body);
        }

        // ---- Caffeine
        int limit = Caffeine.limit(c);
        int sum = 0, over = 0, days = 0;
        for (int i = 0; i < 7; i++) {
            int mg = Caffeine.total(c, i);
            sum += mg;
            if (mg > 0) days++;
            if (mg > limit) over++;
        }
        if (days > 0) {
            r.section("Caffeine, last 7 days");
            r.para(L.f("Average {0} mg a day. Over the {1} mg daily limit on {2} of 7 days.", sum / 7, limit, over), r.body);
        }

        // ---- Survey answers
        Map<String, Object> answers = GutStore.getAnswers(c, survey);
        if (!answers.isEmpty()) {
            r.section("Survey answers");
            JSONArray steps = survey.steps();
            for (int s = 0; s < steps.length(); s++) {
                JSONObject step = steps.optJSONObject(s);
                r.text(L.t(step.optString("title")), r.h2, 16);
                JSONArray qs = step.optJSONArray("questions");
                for (int q = 0; q < qs.length(); q++) {
                    JSONObject question = qs.optJSONObject(q);
                    Object a = answers.get(question.optString("id"));
                    if (a == null) continue;
                    String ans = L.t(Survey.describe(question, a));
                    r.qa(L.t(question.optString("text")), ans);
                }
            }
        }

        r.finishPage();
        File dir = new File(c.getCacheDir(), "reports");
        if (!dir.exists() && !dir.mkdirs()) throw new IllegalStateException("no reports folder");
        File out = new File(dir, "GutBrainScanner-report.pdf");
        try (FileOutputStream fos = new FileOutputStream(out)) {
            r.doc.writeTo(fos);
        }
        r.doc.close();
        return out;
    }

    // ---------------------------------------------------------------- layout helpers

    private void newPage() {
        pageNo++;
        PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(W, H, pageNo).create();
        page = doc.startPage(info);
        canvas = page.getCanvas();
        Paint bar = new Paint();
        bar.setColor(accent);
        canvas.drawRect(0, 0, W, 8, bar);
        y = M;
    }

    private void finishPage() {
        canvas.drawLine(M, H - 40, W - M, H - 40, rule);
        canvas.drawText(footer, M, H - 26, small);
        String n = String.valueOf(pageNo);
        canvas.drawText(n, W - M - small.measureText(n), H - 26, small);
        doc.finishPage(page);
    }

    private void need(float h) {
        if (y + h > H - 56) {
            finishPage();
            newPage();
        }
    }

    private void gap(float h) {
        y += h;
    }

    private void text(String s, Paint p, float lineH) {
        need(lineH);
        y += lineH - 4;
        canvas.drawText(s, M, y, p);
        y += 4;
    }

    private void section(String name) {
        need(40);
        y += 14;
        canvas.drawLine(M, y, W - M, y, rule);
        y += 6;
        Paint p = paint(9, true, accent);
        p.setLetterSpacing(0.08f);
        text(L.t(name).toUpperCase(Locale.getDefault()), p, 16);
    }

    private void para(String s, Paint p) {
        for (String line : wrap(s, p, W - 2 * M)) text(line, p, p.getTextSize() + 5);
        y += 3;
    }

    private void bullet(String s) {
        List<String> lines = wrap(s, body, W - 2 * M - 14);
        for (int i = 0; i < lines.size(); i++) {
            need(body.getTextSize() + 5);
            y += body.getTextSize() + 1;
            if (i == 0) canvas.drawCircle(M + 4, y - 3.5f, 2f, h2);
            canvas.drawText(lines.get(i), M + 14, y, body);
            y += 4;
        }
    }

    private void qa(String q, String a) {
        List<String> ql = wrap(q, small, W - 2 * M);
        List<String> al = wrap(a, body, W - 2 * M);
        need((ql.size() + al.size()) * 14 + 6);
        for (String l : ql) text(l, small, 12);
        for (String l : al) text(l, body, 14);
        y += 4;
    }

    private static List<String> wrap(String s, Paint p, float width) {
        List<String> out = new ArrayList<>();
        for (String para : s.split("\n")) {
            String[] words = para.split(" ");
            StringBuilder line = new StringBuilder();
            for (String w : words) {
                String test = line.length() == 0 ? w : line + " " + w;
                if (p.measureText(test) > width && line.length() > 0) {
                    out.add(line.toString());
                    line = new StringBuilder(w);
                } else {
                    line = new StringBuilder(test);
                }
            }
            out.add(line.toString());
        }
        return out;
    }

    private static Paint paint(float size, boolean bold, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTextSize(size);
        p.setColor(color);
        p.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        return p;
    }
}
