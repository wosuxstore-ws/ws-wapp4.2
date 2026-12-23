package com.wl.orders;

import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.Locale;

public class SaleActivity extends AppCompatActivity {
    private JSONArray items;
    private LinearLayout list;
    private TextView total;
    private Button save;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = column();
        root.setPadding(32, 32, 32, 32);
        root.setFitsSystemWindows(true);
        EditText name = input("Customer name (optional)", InputType.TYPE_CLASS_TEXT, "");
        EditText phone = input("Phone number (optional)", InputType.TYPE_CLASS_PHONE, "");
        root.addView(name);
        root.addView(phone);
        list = column();
        ScrollView scroll = new ScrollView(this);
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        total = new TextView(this);
        total.setTextSize(22);
        root.addView(total);
        save = new Button(this);
        save.setText("Sale");
        save.setOnClickListener(v -> showBill(name.getText().toString().trim(), phone.getText().toString().trim()));
        root.addView(save);
        setContentView(root);
        items = Cart.load(this);
        render();
    }

    private void render() {
        list.removeAllViews();
        for (int i = 0; i < items.length(); i++) {
            final int index = i;
            JSONObject line = items.optJSONObject(i);
            TextView title = new TextView(this);
            title.setText(line.optString("name"));
            title.setTextSize(17);
            title.setPadding(0, 32, 0, 0);
            list.addView(title);
            LinearLayout row = new LinearLayout(this);
            EditText price = input("Amount", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL,
                    line.optString("price"));
            price.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
                @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
                @Override public void afterTextChanged(Editable s) { put(line, "price", s.toString()); }
            });
            row.addView(price, new LinearLayout.LayoutParams(0, -2, 1));
            TextView qty = new TextView(this);
            qty.setText(String.valueOf(line.optInt("qty")));
            qty.setTextSize(18);
            qty.setPadding(24, 0, 24, 0);
            row.addView(button("\u2212", () -> step(line, qty, -1)));
            row.addView(qty);
            row.addView(button("+", () -> step(line, qty, 1)));
            row.addView(button("\u2715", () -> {
                items.remove(index);
                Cart.save(this, items);
                render();
            }));
            list.addView(row);
        }
        showTotal();
    }

    private void step(JSONObject line, TextView qty, int by) {
        int n = Math.max(1, line.optInt("qty") + by);
        qty.setText(String.valueOf(n));
        put(line, "qty", n);
    }

    private void put(JSONObject line, String key, Object value) {
        try {
            line.put(key, value);
        } catch (JSONException ignored) { }
        Cart.save(this, items);
        showTotal();
    }

    private void showTotal() {
        double sum = 0;
        for (int i = 0; i < items.length(); i++) {
            JSONObject line = items.optJSONObject(i);
            sum += line.optDouble("price", 0) * line.optInt("qty");
        }
        total.setText(String.format(Locale.US, "Total: Rs %.2f", sum));
        save.setEnabled(items.length() > 0);
    }

    /** The bill to check. Nothing is sent to the server until Confirm is tapped. */
    private void showBill(String name, String phone) {
        StringBuilder bill = new StringBuilder();
        if (!name.isEmpty()) bill.append("Name: ").append(name).append('\n');
        if (!phone.isEmpty()) bill.append("Phone: ").append(phone).append('\n');
        double sum = 0;
        for (int i = 0; i < items.length(); i++) {
            JSONObject line = items.optJSONObject(i);
            double price = line.optDouble("price", 0);
            int qty = line.optInt("qty");
            if (!(price > 0)) {
                toast("Enter the amount for " + line.optString("name"));
                return;
            }
            sum += price * qty;
            bill.append('\n').append(line.optString("name")).append('\n').append(
                    String.format(Locale.US, "%d x %.2f = Rs %.2f\n", qty, price, price * qty));
        }
        bill.append(String.format(Locale.US, "\nTotal: Rs %.2f", sum));
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Bill")
                .setMessage(bill)
                .setNegativeButton("Back", null)
                .setPositiveButton("Confirm", (dialog, which) -> send(name, phone))
                .show();
    }

    private void send(String name, String phone) {
        JSONObject body = new JSONObject();
        try {
            body.put("name", name).put("phone", phone).put("items", items);
        } catch (JSONException e) {
            return;
        }
        save.setEnabled(false);
        new QrManager(this, new SessionManager(this).getToken()).addSale(body, new ApiCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                toast(response.optString("message"));
                if (response.optBoolean("success")) {
                    Cart.save(SaleActivity.this, new JSONArray());
                    finish();
                } else {
                    save.setEnabled(true);
                }
            }

            @Override
            public void onError(String message) {
                toast(message);
                save.setEnabled(true);
            }
        });
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private EditText input(String hint, int type, String value) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setInputType(type);
        e.setText(value);
        return e;
    }

    private Button button(String label, Runnable action) {
        Button b = new Button(this);
        b.setText(label);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setOnClickListener(v -> action.run());
        return b;
    }
}
