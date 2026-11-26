package com.example.gutbrainscanner;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;

/** Caffeine log, saved per account. Limits: 400 mg/day for most adults (FDA), 100 mg/day for teens (AAP/AACAP). */
public final class Caffeine {

    private static final String KEY = "caffeine_log";

    /** {name, typical mg, 1 if energy drink} — typical amounts; real drinks vary, so check the label. */
    public static final Object[][] DRINKS = {
            {"Coffee, 12 oz", 150, 0},
            {"Espresso shot", 64, 0},
            {"Iced coffee drink, 16 oz", 165, 0},
            {"Black tea, 12 oz", 71, 0},
            {"Green tea, 12 oz", 37, 0},
            {"Matcha latte, 12 oz", 80, 0},
            {"Soda, 12 oz", 40, 0},
            {"Energy drink, 16 oz", 160, 1},
            {"Energy shot", 200, 1},
            {"Pre-workout scoop", 200, 1},
    };

    private Caffeine() {
    }

    public static int limit(Context c) {
        return Underage.isOn(c) ? 100 : 400;
    }

    public static JSONArray log(Context c) {
        try {
            return new JSONArray(GutStore.getValue(c, KEY, "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    public static void add(Context c, String name, int mg, boolean energy) {
        try {
            JSONArray log = log(c);
            JSONObject o = new JSONObject();
            o.put("time", System.currentTimeMillis());
            o.put("name", name);
            o.put("mg", mg);
            o.put("energy", energy);
            log.put(o);
            // keep the last 90 days
            long cutoff = System.currentTimeMillis() - 90L * 24 * 3600 * 1000;
            JSONArray kept = new JSONArray();
            for (int i = 0; i < log.length(); i++) {
                JSONObject e = log.optJSONObject(i);
                if (e != null && e.optLong("time") >= cutoff) kept.put(e);
            }
            GutStore.setValue(c, KEY, kept.toString());
        } catch (Exception ignored) {
        }
    }

    public static void remove(Context c, long time) {
        JSONArray log = log(c);
        JSONArray kept = new JSONArray();
        for (int i = 0; i < log.length(); i++) {
            JSONObject e = log.optJSONObject(i);
            if (e != null && e.optLong("time") != time) kept.put(e);
        }
        GutStore.setValue(c, KEY, kept.toString());
    }

    /** Total mg on the day {@code daysAgo} days before today (0 = today). */
    public static int total(Context c, int daysAgo) {
        long[] range = dayRange(daysAgo);
        int sum = 0;
        JSONArray log = log(c);
        for (int i = 0; i < log.length(); i++) {
            JSONObject e = log.optJSONObject(i);
            if (e == null) continue;
            long t = e.optLong("time");
            if (t >= range[0] && t < range[1]) sum += e.optInt("mg");
        }
        return sum;
    }

    public static long[] dayRange(int daysAgo) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo);
        long start = cal.getTimeInMillis();
        cal.add(Calendar.DAY_OF_YEAR, 1);
        return new long[]{start, cal.getTimeInMillis()};
    }

    /** True if the entry was after 4 PM (about 6 hours before a 10 PM bedtime). */
    public static boolean late(long time) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(time);
        return cal.get(Calendar.HOUR_OF_DAY) >= 16;
    }
}
