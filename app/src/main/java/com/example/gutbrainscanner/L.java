package com.example.gutbrainscanner;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Languages. The app is written in English; every piece of text shown on screen passes through
 * {@link #t(String)}, which swaps it for the translation in assets/i18n/&lt;code&gt;.json.
 * Anything without a translation stays in English, so nothing ever shows up blank.
 */
public final class L {

    public static final String[] CODES = {"en", "es", "zh", "hi", "fr"};
    public static final String[] NAMES = {"English", "Español", "中文", "हिन्दी", "Français"};
    private static final String PREFS = "gut_settings";
    private static final String KEY = "lang";

    private static String lang = "en";
    private static final Map<String, String> strings = new HashMap<>();
    private static final List<Pattern> patterns = new ArrayList<>();
    private static final List<String> patternOut = new ArrayList<>();
    private static boolean loaded = false;
    /** Goes up when the language changes, so open screens can rebuild. */
    public static int version = 0;

    private L() {
    }

    /** True once the person has picked a language (shown on first launch). */
    public static boolean chosen(Context c) {
        return prefs(c).contains(KEY);
    }

    public static String code() {
        return lang;
    }

    public static int index() {
        for (int i = 0; i < CODES.length; i++) if (CODES[i].equals(lang)) return i;
        return 0;
    }

    /** Loads the saved language. Safe to call often. */
    public static void init(Context c) {
        String saved = prefs(c).getString(KEY, "en");
        if (loaded && saved.equals(lang)) return;
        load(c, saved);
    }

    public static void set(Context c, String code) {
        prefs(c).edit().putString(KEY, code).apply();
        load(c, code);
        version++;
    }

    private static void load(Context c, String code) {
        lang = code;
        strings.clear();
        patterns.clear();
        patternOut.clear();
        loaded = true;
        if ("en".equals(code)) return;
        try (InputStream in = c.getAssets().open("i18n/" + code + ".json")) {
            byte[] buf = new byte[in.available()];
            int off = 0;
            while (off < buf.length) {
                int r = in.read(buf, off, buf.length - off);
                if (r < 0) break;
                off += r;
            }
            JSONObject root = new JSONObject(new String(buf, 0, off, "UTF-8"));
            JSONObject s = root.optJSONObject("strings");
            if (s != null) {
                for (String k : GutStore.keys(s)) strings.put(k, s.optString(k));
            }
            JSONArray pats = root.optJSONArray("patterns");
            if (pats != null) {
                for (int i = 0; i < pats.length(); i++) {
                    JSONObject p = pats.optJSONObject(i);
                    if (p == null) continue;
                    patterns.add(compile(p.optString("en")));
                    patternOut.add(p.optString("t"));
                }
            }
        } catch (Exception ignored) {
            // missing file: stay in English
        }
    }

    /** Translates a piece of English text (or returns it unchanged). */
    public static String t(String s) {
        if (s == null || "en".equals(lang) || s.isEmpty()) return s;
        String hit = strings.get(s);
        if (hit != null && !hit.isEmpty()) return hit;
        String trimmed = s.trim();
        if (!trimmed.equals(s)) {
            hit = strings.get(trimmed);
            if (hit != null && !hit.isEmpty()) return s.replace(trimmed, hit);
        }
        // Text with numbers or names inside, e.g. "Logged 3 foods"
        for (int i = 0; i < patterns.size(); i++) {
            Matcher m = patterns.get(i).matcher(s);
            if (m.matches()) {
                String out = patternOut.get(i);
                for (int g = 1; g <= m.groupCount(); g++) {
                    String part = m.group(g);
                    String tr = strings.get(part);
                    out = out.replace("{" + (g - 1) + "}", tr != null ? tr : part);
                }
                return out;
            }
        }
        // Several sentences or lines: translate each one we know
        if (s.indexOf('\n') >= 0) {
            String[] lines = s.split("\n", -1);
            boolean any = false;
            for (int i = 0; i < lines.length; i++) {
                String tr = lines[i].trim().isEmpty() ? lines[i] : t(lines[i]);
                if (!tr.equals(lines[i])) any = true;
                lines[i] = tr;
            }
            if (any) return String.join("\n", lines);
        }
        return s;
    }

    /** "{0} of {1}" style text: the template is translated, then the values are filled in. */
    public static String f(String template, Object... values) {
        String out = t(template);
        for (int i = 0; i < values.length; i++) out = out.replace("{" + i + "}", String.valueOf(values[i]));
        return out;
    }

    /** A date like "March 4, 2010" in the chosen language. */
    public static String date(Date d) {
        Locale loc;
        switch (lang) {
            case "es": loc = new Locale("es"); break;
            case "zh": loc = Locale.SIMPLIFIED_CHINESE; break;
            case "hi": loc = new Locale("hi", "IN"); break;
            case "fr": loc = Locale.FRENCH; break;
            default: loc = Locale.US;
        }
        String pattern = "zh".equals(lang) ? "yyyy年M月d日" : "en".equals(lang) ? "MMMM d, yyyy" : "d MMMM yyyy";
        return new java.text.SimpleDateFormat(pattern, loc).format(d);
    }

    private static Pattern compile(String en) {
        StringBuilder re = new StringBuilder();
        int i = 0;
        while (i < en.length()) {
            int open = en.indexOf('{', i);
            if (open < 0) {
                re.append(Pattern.quote(en.substring(i)));
                break;
            }
            int close = en.indexOf('}', open);
            if (close < 0) {
                re.append(Pattern.quote(en.substring(i)));
                break;
            }
            if (open > i) re.append(Pattern.quote(en.substring(i, open)));
            re.append("(.+?)");
            i = close + 1;
        }
        return Pattern.compile(re.toString(), Pattern.DOTALL);
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
