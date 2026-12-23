package com.wl.orders;

/**
 * Everything one Wosux product QR carries. Values are kept as text, exactly as the QR Maker wrote them.
 */
public final class QrItem {
    public final String id;          // full sticker id, e.g. WS01-11-4
    public final String sku;         // WS01   -> wbproducts.sku
    public final String number;      // 11     -> number in the batch
    public final String billId;      // 4      -> wbbills.id
    public final String productId;   // wbproducts.id (new stickers); empty on old stickers
    public final String name;        // only filled on old stickers (version 1)
    public final String buyPrice;
    public final String minPrice;
    public final String maxPrice;
    public final String date;        // YYYY-MM-DD
    public final String categoryId;  // 0 when the product has no numeric category
    public final String storeId;

    public int qty = 1;               // f[8]: how many stickers are in this purchase
    public int start = 1;             // f[9]: first number of the series
    public final java.util.Set<String> scannedIds = new java.util.LinkedHashSet<>();

    /** Every sticker id of the purchase, e.g. WS03-1-3, WS03-2-3, ... */
    public java.util.List<String> series() {
        java.util.List<String> ids = new java.util.ArrayList<>();
        for (int n = start; n < start + qty; n++) ids.add(sku + "-" + n + "-" + billId);
        return ids;
    }

    public String listText() {
        StringBuilder b = new StringBuilder("Scanned " + scannedIds.size() + " / " + qty);
        for (String s : series()) b.append('\n').append(scannedIds.contains(s) ? "\u2705  " : "\u25CB  ").append(s);
        return b.toString();
    }

    public QrItem(String id, String sku, String number, String billId, String productId, String name,
                  String buyPrice, String minPrice, String maxPrice, String date,
                  String categoryId, String storeId) {
        this.id = id;
        this.sku = sku;
        this.number = number;
        this.billId = billId;
        this.productId = productId;
        this.name = name;
        this.buyPrice = buyPrice;
        this.minPrice = minPrice;
        this.maxPrice = maxPrice;
        this.date = date;
        this.categoryId = categoryId;
        this.storeId = storeId;
    }
}
