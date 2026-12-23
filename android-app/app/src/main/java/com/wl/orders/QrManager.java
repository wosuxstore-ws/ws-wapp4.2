package com.wl.orders;

import android.content.Context;

import com.android.volley.DefaultRetryPolicy;
import com.android.volley.Request;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/**
 * Server calls for the QR scan popup:
 *  - lookup: product name (wbproducts) + store name (wbstore) from the ids inside the QR
 *  - addStock: saves the scanned sticker into wbstock_in_flow
 * A "session expired" answer arrives as OrdersManager.SESSION_EXPIRED.
 */
public class QrManager {

    private final Context context;
    private final String token;

    public QrManager(Context context, String token) {
        this.context = context;
        this.token = token;
    }

    /** Reply: "product_name" and "store_name" (each null when that id is not in the database). */
    public void lookup(String productId, String storeId, ApiCallback callback) {
        String url = ApiConfig.GET_QR_LOOKUP_URL
                + "?product_id=" + android.net.Uri.encode(productId == null ? "" : productId)
                + "&store_id=" + android.net.Uri.encode(storeId == null ? "" : storeId);
        send(Request.Method.GET, url, null, 20000, 1, callback);
    }

    /** Reply: "exists" (true/false) and, when true, "product": {id, name, img, min_sale, max_sale}. */
    public void addSale(JSONObject body, ApiCallback callback) {
        // 0 retries so a slow network can't record the sale twice
        send(Request.Method.POST, ApiConfig.ADD_SALE_URL, body, 20000, 0, callback);
    }

    public void checkSku(String sku, ApiCallback callback) {
        String url = ApiConfig.CHECK_SKU_URL + "?sku=" + android.net.Uri.encode(sku == null ? "" : sku);
        send(Request.Method.GET, url, null, 20000, 1, callback);
    }

    /** product = wbproducts.id, sku = sticker id (e.g. WS04-1-3), cost = buying price, bill = bill no. */
    public void addStock(String productId, java.util.Collection<String> skus, String cost, String bill, ApiCallback callback) {
        JSONObject body = new JSONObject();
        try {
            body.put("product_id", productId);
            body.put("skus", new org.json.JSONArray(skus));
            body.put("cost", cost);
            body.put("bill", bill);
        } catch (JSONException e) {
            callback.onError("Bad request");
            return;
        }
        // 0 retries: a second automatic try after a timeout could save the sticker twice.
        send(Request.Method.POST, ApiConfig.ADD_STOCK_IN_URL, body, 20000, 0, callback);
    }

    private void send(int method, String url, JSONObject body, int timeoutMs, int retries, ApiCallback callback) {
        JsonObjectRequest request = new JsonObjectRequest(
                method, url, body,
                callback::onSuccess,
                error -> callback.onError(parseError(error))) {
            @Override
            public Map<String, String> getHeaders() {
                Map<String, String> headers = new HashMap<>();
                headers.put("X-Auth-Token", token);
                return headers;
            }
        };
        request.setShouldCache(false);
        request.setRetryPolicy(new DefaultRetryPolicy(timeoutMs, retries, 1f));
        VolleySingleton.getInstance(context).addToRequestQueue(request);
    }

    private String parseError(VolleyError error) {
        if (error.networkResponse != null) {
            if (error.networkResponse.statusCode == 401) {
                return OrdersManager.SESSION_EXPIRED;
            }
            if (error.networkResponse.data != null) {
                String raw = new String(error.networkResponse.data);
                try {
                    return new JSONObject(raw).optString("message", raw);
                } catch (JSONException e) {
                    return raw.length() > 200 ? raw.substring(0, 200) : raw;
                }
            }
        }
        return error.getMessage() != null ? error.getMessage() : "Network error";
    }
}
