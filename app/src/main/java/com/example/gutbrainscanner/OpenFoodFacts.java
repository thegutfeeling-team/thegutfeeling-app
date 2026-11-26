package com.example.gutbrainscanner;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Looks up a barcode in Open Food Facts (https://world.openfoodfacts.org), a free, open database
 * of food products. No account or key is needed. Call from a background thread.
 */
public final class OpenFoodFacts {

    private static final String FIELDS = "product_name,generic_name,brands,ingredients_text,ingredients_text_en,"
            + "nutriments,nova_group,additives_tags,serving_size";

    private OpenFoodFacts() {
    }

    /** @return the product, or null if the barcode isn't in the database. Throws if there's no internet. */
    public static JSONObject lookup(String barcode) throws Exception {
        String clean = barcode.replaceAll("[^0-9]", "");
        if (clean.isEmpty()) return null;
        URL url = new URL("https://world.openfoodfacts.org/api/v2/product/" + clean + ".json?fields=" + FIELDS);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(15000);
        // Open Food Facts asks apps to identify themselves
        conn.setRequestProperty("User-Agent", "GutBrainScanner/7.0 (Android; student research app)");
        try {
            int code = conn.getResponseCode();
            if (code == 404) return null;
            if (code != 200) throw new Exception("Open Food Facts returned " + code);
            JSONObject root = new JSONObject(read(conn.getInputStream()));
            if (root.optInt("status", 0) != 1) return null;
            return root.optJSONObject("product");
        } finally {
            conn.disconnect();
        }
    }

    static String read(InputStream in) throws Exception {
        try (InputStream s = in; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = s.read(buf)) > 0) out.write(buf, 0, n);
            return out.toString("UTF-8");
        }
    }
}
