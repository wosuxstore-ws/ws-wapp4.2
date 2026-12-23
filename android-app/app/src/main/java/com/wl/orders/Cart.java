package com.wl.orders;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Products waiting to be sold. Kept on the phone, so it survives closing the app. */
final class Cart {
    static JSONArray load(Context c) {
        try {
            return new JSONArray(c.getSharedPreferences("cart", 0).getString("items", "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    static void save(Context c, JSONArray items) {
        c.getSharedPreferences("cart", 0).edit().putString("items", items.toString()).apply();
    }

    static void add(Context c, JSONObject product, String sku) {
        JSONArray items = load(c);
        try {
            JSONObject line = null;
            for (int i = 0; i < items.length(); i++) {
                if (items.getJSONObject(i).optInt("product_id") == product.optInt("id")) line = items.getJSONObject(i);
            }
            boolean isNew = line == null;
            if (isNew) {
                line = new JSONObject().put("product_id", product.optInt("id")).put("name", product.optString("name"))
                        .put("price", product.optString("max_sale")).put("qty", 0).put("skus", new JSONArray());
                items.put(line);
            }
            JSONArray skus = line.getJSONArray("skus");
            boolean seen = sku != null && skus.toString().contains("\"" + sku + "\"");
            if (sku != null && !seen) skus.put(sku);
            // scanning the same sticker again must not raise the quantity
            int qty = line.getInt("qty");
            line.put("qty", isNew ? 1 : sku == null ? qty + 1 : Math.max(qty, skus.length()));
        } catch (JSONException ignored) {
            return;
        }
        save(c, items);
    }
}
