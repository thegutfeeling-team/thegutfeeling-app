package com.example.gutbrainscanner;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Accounts stored on this phone. Each account has a name and a password; the password is never
 * saved, only a salted PBKDF2 hash of it. Each account's data lives in its own storage file.
 */
public final class Accounts {

    private static final String PREFS = "gut_accounts";
    private static final String KEY_LIST = "accounts";
    private static final String KEY_CURRENT = "current";
    private static final int ITERATIONS = 20000;

    private Accounts() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static JSONArray list(Context c) {
        try {
            return new JSONArray(prefs(c).getString(KEY_LIST, "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    public static List<String> names(Context c) {
        List<String> out = new ArrayList<>();
        JSONArray a = list(c);
        for (int i = 0; i < a.length(); i++) out.add(a.optJSONObject(i).optString("name"));
        return out;
    }

    /** The signed-in account, or null. */
    public static JSONObject current(Context c) {
        String id = prefs(c).getString(KEY_CURRENT, null);
        if (id == null) return null;
        JSONArray a = list(c);
        for (int i = 0; i < a.length(); i++) {
            if (id.equals(a.optJSONObject(i).optString("id"))) return a.optJSONObject(i);
        }
        return null;
    }

    /** Storage file name for the signed-in account's data. */
    public static String storageName(Context c) {
        JSONObject cur = current(c);
        return "gut_profile_" + (cur == null ? "guest" : cur.optString("id"));
    }

    private static JSONObject find(Context c, String name) {
        JSONArray a = list(c);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o.optString("name").trim().equalsIgnoreCase(name.trim())) return o;
        }
        return null;
    }

    /**
     * Creates an account and signs in. Returns an error message, or null if it worked.
     * @param birthday "yyyy-MM-dd" (saved only on this phone; used for Under-18 mode)
     */
    public static String create(Context c, String name, String password, String birthday) {
        name = name.trim();
        if (birthday == null || birthday.isEmpty()) return "Please enter your birthday.";
        int[] b = parseDate(birthday);
        if (b == null) return "Please enter your birthday.";
        int age = Underage.ageFrom(b[0], b[1] - 1, b[2]);
        if (age < 0 || age > 120) return "Please check your birthday.";
        if (age < Underage.MIN_AGE) return "Sorry, you need to be at least 13 to use GutBrainScanner.";
        if (name.length() < 2) return "Please enter a name (at least 2 characters).";
        if (password.length() < 6) return "Your password needs at least 6 characters.";
        if (find(c, name) != null) return "An account named \"" + name + "\" already exists on this phone.";
        try {
            boolean first = list(c).length() == 0;
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);
            JSONObject acc = new JSONObject();
            acc.put("id", UUID.randomUUID().toString());
            acc.put("name", name);
            acc.put("salt", hex(salt));
            acc.put("hash", hash(password, salt));
            acc.put("created", System.currentTimeMillis());
            acc.put("birthday", birthday);
            JSONArray a = list(c);
            a.put(acc);
            prefs(c).edit().putString(KEY_LIST, a.toString()).putString(KEY_CURRENT, acc.optString("id")).apply();
            if (first) migrateOldData(c, acc.optString("id"));
            return null;
        } catch (Exception e) {
            return "Couldn't create the account: " + e.getMessage();
        }
    }

    /** Signs in. Returns an error message, or null if it worked. */
    public static String signIn(Context c, String name, String password) {
        JSONObject acc = find(c, name);
        if (acc == null) return "No account with that name on this phone.";
        try {
            String h = hash(password, unhex(acc.optString("salt")));
            if (!h.equals(acc.optString("hash"))) return "That password isn't right.";
            prefs(c).edit().putString(KEY_CURRENT, acc.optString("id")).apply();
            return null;
        } catch (Exception e) {
            return "Couldn't sign in: " + e.getMessage();
        }
    }

    /** Age from the signed-in account's birthday, or null if there isn't one (older accounts). */
    public static Integer age(Context c) {
        JSONObject cur = current(c);
        if (cur == null) return null;
        int[] b = parseDate(cur.optString("birthday"));
        return b == null ? null : Underage.ageFrom(b[0], b[1] - 1, b[2]);
    }

    static int[] parseDate(String s) {
        try {
            String[] p = s.split("-");
            if (p.length != 3) return null;
            return new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])};
        } catch (Exception e) {
            return null;
        }
    }

    public static void signOut(Context c) {
        prefs(c).edit().remove(KEY_CURRENT).apply();
    }

    /** Deletes the signed-in account and all of its data on this phone. */
    public static void deleteCurrent(Context c) {
        JSONObject cur = current(c);
        if (cur == null) return;
        c.getSharedPreferences(storageName(c), Context.MODE_PRIVATE).edit().clear().apply();
        JSONArray a = list(c);
        JSONArray keep = new JSONArray();
        for (int i = 0; i < a.length(); i++) {
            if (!cur.optString("id").equals(a.optJSONObject(i).optString("id"))) keep.put(a.optJSONObject(i));
        }
        prefs(c).edit().putString(KEY_LIST, keep.toString()).remove(KEY_CURRENT).apply();
    }

    /** Data saved before accounts existed goes to the first account created. */
    private static void migrateOldData(Context c, String id) {
        SharedPreferences old = c.getSharedPreferences("gut_profile", Context.MODE_PRIVATE);
        Map<String, ?> all = old.getAll();
        if (all.isEmpty()) return;
        SharedPreferences.Editor e = c.getSharedPreferences("gut_profile_" + id, Context.MODE_PRIVATE).edit();
        for (Map.Entry<String, ?> en : all.entrySet()) {
            if (en.getValue() instanceof String) e.putString(en.getKey(), (String) en.getValue());
        }
        e.apply();
        old.edit().clear().apply();
    }

    // ---------------------------------------------------------------- hashing

    static String hash(String password, byte[] salt) throws Exception {
        KeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, 256);
        SecretKeyFactory f = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1");
        return hex(f.generateSecret(spec).getEncoded());
    }

    static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format(Locale.US, "%02x", x));
        return sb.toString();
    }

    static byte[] unhex(String s) {
        byte[] out = new byte[s.length() / 2];
        for (int i = 0; i < out.length; i++) out[i] = (byte) Integer.parseInt(s.substring(i * 2, i * 2 + 2), 16);
        return out;
    }
}
