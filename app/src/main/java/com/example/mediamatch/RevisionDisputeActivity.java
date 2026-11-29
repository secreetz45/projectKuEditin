package com.example.mediamatch;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.card.MaterialCardView;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class RevisionDisputeActivity extends AppCompatActivity {
    public static final String EXTRA_ORDER_ID = "extra_order_id";
    public static final String EXTRA_FOCUS_HISTORY = "extra_focus_history";

    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private EditText edOrderId, edTitle, edDesc;
    private TextView chipTidakSesuai, chipPenipuan, btnSubmit, txtHistoryEmpty;
    private LinearLayout historyContainer;
    private ScrollView scrollView;
    private View historySection;
    private String selectedType = "Hasil Tidak Sesuai";
    private ListenerRegistration disputeListener;

    @Override
    protected void onCreate(Bundle b) {
        ThemeUtil.applyTheme(this);
        super.onCreate(b);
        setContentView(R.layout.activity_revision_dispute);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        scrollView = findViewById(R.id.dispute_scroll);
        edOrderId = findViewById(R.id.edt_order_id);
        edTitle = findViewById(R.id.edt_dispute_title);
        edDesc = findViewById(R.id.edt_dispute_desc);
        chipTidakSesuai = findViewById(R.id.chip_tidak_sesuai);
        chipPenipuan = findViewById(R.id.chip_penipuan);
        btnSubmit = findViewById(R.id.btn_submit_dispute);
        historySection = findViewById(R.id.dispute_history_section);
        historyContainer = findViewById(R.id.dispute_history_container);
        txtHistoryEmpty = findViewById(R.id.txt_dispute_history_empty);

        String prefillOrderId = getIntent().getStringExtra(EXTRA_ORDER_ID);
        if (prefillOrderId != null && !prefillOrderId.trim().isEmpty()) {
            edOrderId.setText("#" + prefillOrderId.trim());
        }

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        chipTidakSesuai.setOnClickListener(v -> { selectedType = "Hasil Tidak Sesuai"; updateUI(); });
        chipPenipuan.setOnClickListener(v -> { selectedType = "Indikasi Penipuan"; updateUI(); });

        btnSubmit.setOnClickListener(v -> submit());
        updateUI();
        listenDisputeHistory();

        if (getIntent().getBooleanExtra(EXTRA_FOCUS_HISTORY, false) && scrollView != null && historySection != null) {
            scrollView.post(() -> scrollView.smoothScrollTo(0, historySection.getTop()));
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (disputeListener != null) {
            disputeListener.remove();
            disputeListener = null;
        }
    }

    private void updateUI() {
        boolean isTidakSesuai = "Hasil Tidak Sesuai".equals(selectedType);
        chipTidakSesuai.setBackgroundResource(isTidakSesuai ? R.drawable.bg_chip_selected : 0);
        chipTidakSesuai.setTextColor(getResources().getColor(isTidakSesuai ? R.color.colorPrimary : R.color.textMuted));
        chipTidakSesuai.setTypeface(null, isTidakSesuai ? Typeface.BOLD : Typeface.NORMAL);

        chipPenipuan.setBackgroundResource(!isTidakSesuai ? R.drawable.bg_chip_selected : 0);
        chipPenipuan.setTextColor(getResources().getColor(!isTidakSesuai ? R.color.colorPrimary : R.color.textMuted));
        chipPenipuan.setTypeface(null, !isTidakSesuai ? Typeface.BOLD : Typeface.NORMAL);

        if (btnSubmit != null) {
            btnSubmit.setText(isTidakSesuai
                    ? getString(R.string.dispute_submit)
                    : getString(R.string.dispute_submit_fraud));
        }
    }

    private void submit() {
        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, getString(R.string.dispute_err_login), Toast.LENGTH_SHORT).show();
            return;
        }

        String orderRef = edOrderId.getText().toString().trim();
        String title = edTitle.getText().toString().trim();
        String desc = edDesc.getText().toString().trim();

        if (orderRef.isEmpty()) { edOrderId.setError(getString(R.string.dispute_err_order)); return; }
        if (title.isEmpty()) { edTitle.setError(getString(R.string.dispute_err_subject)); return; }
        if (desc.isEmpty()) { edDesc.setError(getString(R.string.dispute_err_detail)); return; }

        btnSubmit.setEnabled(false);

        Map<String, Object> m = new HashMap<>();
        m.put("uid", auth.getCurrentUser().getUid());
        m.put("orderRef", orderRef);
        m.put("type", selectedType);
        m.put("title", title);
        m.put("description", desc);
        m.put("status", "Menunggu Tanggapan");
        m.put("createdAt", FieldValue.serverTimestamp());

        db.collection("disputes").add(m)
                .addOnSuccessListener(r -> {
                    btnSubmit.setEnabled(true);
                    edTitle.setText("");
                    edDesc.setText("");
                    Toast.makeText(this, getString(R.string.dispute_sent_success), Toast.LENGTH_SHORT).show();
                    if (scrollView != null && historySection != null) {
                        scrollView.post(() -> scrollView.smoothScrollTo(0, historySection.getTop()));
                    }
                })
                .addOnFailureListener(e -> {
                    btnSubmit.setEnabled(true);
                    Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void listenDisputeHistory() {
        if (auth.getCurrentUser() == null) return;
        String uid = auth.getCurrentUser().getUid();
        if (disputeListener != null) disputeListener.remove();
        disputeListener = db.collection("disputes")
                .whereEqualTo("uid", uid)
                .addSnapshotListener((snap, e) -> {
                    if (isFinishing() || snap == null) return;
                    List<DocumentSnapshot> docs = new ArrayList<>(snap.getDocuments());
                    Collections.sort(docs, (a, b) -> {
                        Timestamp ta = a.getTimestamp("createdAt");
                        Timestamp tb = b.getTimestamp("createdAt");
                        long ma = ta != null ? ta.toDate().getTime() : 0L;
                        long mb = tb != null ? tb.toDate().getTime() : 0L;
                        return Long.compare(mb, ma);
                    });
                    renderHistory(docs);
                });
    }

    private String localizedType(String rawType) {
        String low = rawType.toLowerCase(Locale.ROOT);
        if (low.contains("penipuan") || low.contains("fraud")) {
            return getString(R.string.dispute_cat_fraud);
        }
        return getString(R.string.dispute_cat_mismatch);
    }

    private String localizedStatus(String rawStatus) {
        String low = rawStatus.toLowerCase(Locale.ROOT);
        if (low.contains("selesai") || low.contains("resolved")) {
            return getString(R.string.dispute_status_resolved);
        }
        return getString(R.string.dispute_status_pending);
    }

    private void renderHistory(List<DocumentSnapshot> docs) {
        if (historyContainer == null || txtHistoryEmpty == null) return;
        historyContainer.removeAllViews();
        if (docs.isEmpty()) {
            txtHistoryEmpty.setVisibility(View.VISIBLE);
            return;
        }
        txtHistoryEmpty.setVisibility(View.GONE);
        SimpleDateFormat fmt = new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault());
        int pad = dp(16);
        int gap = dp(10);

        for (DocumentSnapshot d : docs) {
            MaterialCardView card = new MaterialCardView(this);
            card.setRadius(dp(14));
            card.setCardElevation(dp(1));
            card.setStrokeWidth(dp(1));
            card.setStrokeColor(getResources().getColor(R.color.borderLight));
            card.setCardBackgroundColor(getResources().getColor(R.color.cardSurface));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = gap;
            card.setLayoutParams(lp);

            LinearLayout inner = new LinearLayout(this);
            inner.setOrientation(LinearLayout.VERTICAL);
            inner.setPadding(pad, pad, pad, pad);
            card.addView(inner);

            String rawType = safe(d.getString("type"), "Hasil Tidak Sesuai");
            String rawStatus = safe(d.getString("status"), "Menunggu Tanggapan");
            String orderRef = safe(d.getString("orderRef"), "-");
            String title = safe(d.getString("title"), "-");
            String desc = safe(d.getString("description"), "-");
            String adminNote = safe(d.getString("adminNote"), "");
            Timestamp ts = d.getTimestamp("createdAt");
            String dateStr = ts != null ? fmt.format(ts.toDate()) : getString(R.string.dispute_just_now);
            boolean resolved = rawStatus.toLowerCase(Locale.ROOT).contains("selesai");

            LinearLayout topRow = new LinearLayout(this);
            topRow.setOrientation(LinearLayout.HORIZONTAL);
            topRow.setGravity(Gravity.CENTER_VERTICAL);
            inner.addView(topRow);

            TextView meta = new TextView(this);
            meta.setText(localizedType(rawType) + " • " + orderRef);
            meta.setTextSize(11.5f);
            meta.setTypeface(null, Typeface.BOLD);
            meta.setTextColor(getResources().getColor(R.color.textMuted));
            topRow.addView(meta, new LinearLayout.LayoutParams(0, -2, 1f));

            TextView badge = new TextView(this);
            badge.setText(localizedStatus(rawStatus));
            badge.setTextSize(11f);
            badge.setTypeface(null, Typeface.BOLD);
            badge.setPadding(dp(10), dp(4), dp(10), dp(4));
            badge.setBackgroundResource(resolved ? R.drawable.bg_badge_online : R.drawable.bg_chip_selected);
            badge.setTextColor(getResources().getColor(resolved ? R.color.success : R.color.colorPrimary));
            topRow.addView(badge);

            TextView tvTitle = new TextView(this);
            tvTitle.setText(title);
            tvTitle.setTextSize(14.5f);
            tvTitle.setTypeface(null, Typeface.BOLD);
            tvTitle.setTextColor(getResources().getColor(R.color.textPrimary));
            tvTitle.setPadding(0, dp(8), 0, dp(3));
            inner.addView(tvTitle);

            TextView tvDesc = new TextView(this);
            tvDesc.setText(desc);
            tvDesc.setTextSize(12.5f);
            tvDesc.setTextColor(getResources().getColor(R.color.textSecondary));
            inner.addView(tvDesc);

            if (!adminNote.isEmpty()) {
                TextView tvNote = new TextView(this);
                tvNote.setText(getString(R.string.dispute_admin_decision, adminNote));
                tvNote.setTextSize(12f);
                tvNote.setTypeface(null, Typeface.BOLD);
                tvNote.setTextColor(getResources().getColor(R.color.success));
                tvNote.setPadding(0, dp(8), 0, 0);
                inner.addView(tvNote);
            }

            TextView tvDate = new TextView(this);
            tvDate.setText(dateStr);
            tvDate.setTextSize(11f);
            tvDate.setTextColor(getResources().getColor(R.color.textMuted));
            tvDate.setPadding(0, dp(8), 0, 0);
            inner.addView(tvDate);

            historyContainer.addView(card);
        }
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private static String safe(String v, String f) {
        return v == null || v.trim().isEmpty() ? f : v.trim();
    }
}
