package com.example.mediamatch;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;

public class PaymentMethodsActivity extends androidx.appcompat.app.AppCompatActivity {
    private String selected = "DANA";
    private EditText edDana, edBankName, edBankNumber, edQris;
    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private final List<TextView> chips = new ArrayList<>();

    @Override
    protected void onCreate(Bundle b) {
        ThemeUtil.applyTheme(this);
        super.onCreate(b);
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(ContextCompat.getColor(this, R.color.colorBackground));
        setContentView(root);

        // Header Section
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(20), dp(36), dp(20), dp(20));
        header.setBackgroundColor(ContextCompat.getColor(this, R.color.cardSurface));
        root.addView(header, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout titleBar = new LinearLayout(this);
        titleBar.setOrientation(LinearLayout.HORIZONTAL);
        titleBar.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(titleBar);

        ImageView btnBack = new ImageView(this);
        btnBack.setImageResource(R.drawable.ic_back_ios);
        btnBack.setColorFilter(ContextCompat.getColor(this, R.color.textPrimary));
        btnBack.setPadding(dp(8), dp(8), dp(8), dp(8));
        btnBack.setOnClickListener(v -> finish());
        titleBar.addView(btnBack, new LinearLayout.LayoutParams(dp(36), dp(36)));

        TextView title = new TextView(this);
        title.setText("Metode Pembayaran");
        title.setTextSize(18);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(this, R.color.textPrimary));
        title.setPadding(dp(10), 0, 0, 0);
        titleBar.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Konfigurasi rekening penerimaan dan metode pembayaran transaksi");
        sub.setTextSize(13);
        sub.setTextColor(ContextCompat.getColor(this, R.color.textMuted));
        sub.setPadding(dp(4), dp(8), 0, 0);
        header.addView(sub);

        ScrollView sv = new ScrollView(this);
        sv.setPadding(dp(20), dp(16), dp(20), dp(28));
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        sv.addView(c);

        MaterialCardView card = new MaterialCardView(this);
        card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.cardSurface));
        card.setRadius(dp(18));
        card.setCardElevation(dp(1));
        card.setStrokeColor(ContextCompat.getColor(this, R.color.borderLight));
        card.setStrokeWidth(dp(1));

        LinearLayout formBox = new LinearLayout(this);
        formBox.setOrientation(LinearLayout.VERTICAL);
        formBox.setPadding(dp(18), dp(20), dp(18), dp(20));
        card.addView(formBox);

        TextView lblChoice = new TextView(this);
        lblChoice.setText("Pilihan Metode Utama");
        lblChoice.setTextSize(13);
        lblChoice.setTypeface(null, Typeface.BOLD);
        lblChoice.setTextColor(ContextCompat.getColor(this, R.color.textPrimary));
        lblChoice.setPadding(0, 0, 0, dp(10));
        formBox.addView(lblChoice);

        LinearLayout chipsRow = new LinearLayout(this);
        chipsRow.setOrientation(LinearLayout.HORIZONTAL);
        formBox.addView(chipsRow);

        chip(chipsRow, "DANA");
        chip(chipsRow, "QRIS");
        chip(chipsRow, "BANK");

        edDana = input(formBox, "Nomor Akun Dompet Digital DANA", "Contoh: 081234567890");
        edQris = input(formBox, "Nama Akun QRIS Merchant", "Contoh: KuEditin Official / Nama Toko");
        edBankName = input(formBox, "Nama Bank", "Contoh: Bank Central Asia (BCA)");
        edBankNumber = input(formBox, "Nomor Rekening Bank", "Contoh: 1234567890");

        c.addView(card);

        TextView info = new TextView(this);
        info.setText("Catatan: Data rekening dan nomor pembayaran ini digunakan saat melakukan penarikan saldo dompet atau verifikasi transaksi escrow.");
        info.setTextSize(12);
        info.setTextColor(ContextCompat.getColor(this, R.color.textMuted));
        info.setPadding(dp(4), dp(14), dp(4), dp(16));
        info.setLineSpacing(dp(3), 1.15f);
        c.addView(info);

        TextView save = new TextView(this);
        save.setText("Simpan Metode Pembayaran");
        save.setTextSize(15);
        save.setTypeface(null, Typeface.BOLD);
        save.setTextColor(Color.WHITE);
        save.setGravity(Gravity.CENTER);
        save.setBackgroundResource(R.drawable.bg_btn);
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(-1, dp(50));
        save.setOnClickListener(v -> saveData());
        c.addView(save, btnLp);

        loadData();
    }

    private void chip(LinearLayout parent, String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(13);
        t.setTypeface(null, Typeface.BOLD);
        t.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(42), 1);
        lp.setMargins(dp(3), 0, dp(3), dp(16));
        parent.addView(t, lp);
        chips.add(t);
        t.setOnClickListener(v -> {
            selected = s;
            updateChips();
            Toast.makeText(this, "Metode utama dipilih: " + s, Toast.LENGTH_SHORT).show();
        });
        updateChips();
    }

    private void updateChips() {
        for (TextView t : chips) {
            boolean active = t.getText().toString().equalsIgnoreCase(selected);
            t.setTextColor(active ? Color.WHITE : ContextCompat.getColor(this, R.color.colorPrimary));
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(dp(12));
            if (active) {
                g.setColor(ContextCompat.getColor(this, R.color.colorCta));
                g.setStroke(0, Color.TRANSPARENT);
            } else {
                g.setColor(ContextCompat.getColor(this, R.color.bg_soft_blue));
                g.setStroke(dp(1), ContextCompat.getColor(this, R.color.borderLight));
            }
            t.setBackground(g);
        }
    }

    private EditText input(LinearLayout parent, String label, String hint) {
        TextView l = new TextView(this);
        l.setText(label);
        l.setTextSize(13);
        l.setTypeface(null, Typeface.BOLD);
        l.setTextColor(ContextCompat.getColor(this, R.color.textPrimary));
        l.setPadding(0, dp(10), 0, dp(6));
        parent.addView(l);

        EditText e = new EditText(this);
        e.setHint(hint);
        e.setSingleLine(true);
        e.setTextColor(ContextCompat.getColor(this, R.color.textPrimary));
        e.setHintTextColor(ContextCompat.getColor(this, R.color.textMuted));
        e.setTextSize(13.5f);
        e.setPadding(dp(14), 0, dp(14), 0);
        e.setBackgroundResource(R.drawable.bg_input);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(48));
        lp.setMargins(0, 0, 0, dp(6));
        parent.addView(e, lp);
        return e;
    }

    private void saveData() {
        if (auth.getCurrentUser() == null) return;
        Map<String, Object> map = new HashMap<>();
        map.put("paymentDefault", selected);
        map.put("dana", edDana.getText().toString().trim());
        map.put("qrisName", edQris.getText().toString().trim());
        map.put("bankName", edBankName.getText().toString().trim());
        map.put("bankNumber", edBankNumber.getText().toString().trim());
        db.collection("user").document(auth.getCurrentUser().getUid())
                .update(map)
                .addOnSuccessListener(v -> Toast.makeText(this, "Metode pembayaran berhasil disimpan", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(this, "Gagal menyimpan metode pembayaran", Toast.LENGTH_SHORT).show());
    }

    private void loadData() {
        if (auth.getCurrentUser() == null) return;
        db.collection("user").document(auth.getCurrentUser().getUid()).get().addOnSuccessListener(d -> {
            if (isFinishing() || !d.exists()) return;
            edDana.setText(safe(d.getString("dana")));
            edQris.setText(safe(d.getString("qrisName")));
            edBankName.setText(safe(d.getString("bankName")));
            edBankNumber.setText(safe(d.getString("bankNumber")));
            selected = safe(d.getString("paymentDefault"), "DANA");
            updateChips();
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        PresenceUtil.online();
    }

    private static String safe(String v) { return v == null ? "" : v; }
    private static String safe(String v, String f) { return v == null || v.isEmpty() ? f : v; }
    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }
}
