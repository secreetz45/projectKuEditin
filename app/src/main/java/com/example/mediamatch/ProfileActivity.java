package com.example.mediamatch;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

public class ProfileActivity extends androidx.appcompat.app.AppCompatActivity {
    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private CircleImageView imgProfile;
    private TextView txtName, txtRole, txtOrder, txtProgress, txtRating;
    private String role = "client";
    private String photoUrl = "";
    private boolean loggingOut = false;
    private ListenerRegistration profileListener;
    private ListenerRegistration ordersListener;
    private ListenerRegistration ratingsListener;

    @Override
    protected void onCreate(Bundle b) {
        ThemeUtil.applyTheme(this);
        super.onCreate(b);
        setContentView(R.layout.activity_profile);
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        if (auth.getCurrentUser() == null) { openLogin(); return; }

        imgProfile = findViewById(R.id.img_profile);
        txtName = findViewById(R.id.txt_name);
        txtRole = findViewById(R.id.txt_role);
        txtOrder = findViewById(R.id.txt_order_count);
        txtProgress = findViewById(R.id.txt_progress_count);
        txtRating = findViewById(R.id.txt_rating_count);

        findViewById(R.id.btn_edit_profile).setOnClickListener(v -> {
            startActivity(new Intent(this, EditProfileActivity.class));
            TransitionUtil.slideRight(this);
        });

        findViewById(R.id.row_service).setOnClickListener(v -> {
            startActivity(new Intent(this, EditServiceActivity.class));
            TransitionUtil.slideRight(this);
        });

        findViewById(R.id.row_rules).setOnClickListener(v -> {
            if ("editor".equalsIgnoreCase(role)) showPricingRulesDialog();
            else showClientRulesDialog();
        });

        findViewById(R.id.row_dispute).setOnClickListener(v -> {
            showReportDialog();
        });

        findViewById(R.id.row_logout).setOnClickListener(v -> confirmLogout());

        findViewById(R.id.btn_setting).setOnClickListener(v -> {
            startActivity(new Intent(this, SettingsActivity.class));
            TransitionUtil.slideUp(this);
        });

        View btnSupport = findViewById(R.id.btn_support_headset);
        if (btnSupport != null) {
            btnSupport.setOnClickListener(v -> {
                startActivity(new Intent(this, HelpCenterActivity.class));
                TransitionUtil.slideRight(this);
            });
        }

        NavUtil.setupClientNav(this, 3);
        ChatUnreadUtil.listenUnreadBadge((TextView) findViewById(R.id.nav_chat), false);
    }

    @Override
    protected void onStart() {
        super.onStart();
        PresenceUtil.online();
        loadProfile();
    }

    @Override
    protected void onStop() {
        super.onStop();
        removeListeners();
        if (!loggingOut && auth != null && auth.getCurrentUser() != null) {
            PresenceUtil.offline();
        }
    }

    private void removeListeners() {
        if (profileListener != null) { profileListener.remove(); profileListener = null; }
        if (ordersListener != null) { ordersListener.remove(); ordersListener = null; }
        if (ratingsListener != null) { ratingsListener.remove(); ratingsListener = null; }
    }

    private void loadProfile() {
        if (auth.getCurrentUser() == null) return;
        String uid = auth.getCurrentUser().getUid();
        if (profileListener != null) profileListener.remove();
        profileListener = db.collection("user").document(uid).addSnapshotListener((doc, e) -> {
            if (isFinishing() || doc == null || !doc.exists()) return;
            bindProfile(doc);
        });
    }

    private void bindProfile(DocumentSnapshot doc) {
        role = safe(doc.getString("role"), "client");
        NavUtil.saveRole(this, role);
        String nama = safe(doc.getString("nama"), "Pengguna");
        photoUrl = safe(doc.getString("fotoProfil"), "");
        txtName.setText(nama);
        txtRole.setText(role.equalsIgnoreCase("editor")
                ? getString(R.string.profile_role_editor)
                : getString(R.string.profile_role_client));

        boolean isEditor = "editor".equalsIgnoreCase(role);

        View rowService = findViewById(R.id.row_service);
        if (rowService != null) {
            rowService.setVisibility(isEditor ? View.VISIBLE : View.GONE);
        }

        TextView txtRulesTitle = findViewById(R.id.txt_rules_title);
        if (txtRulesTitle != null) {
            txtRulesTitle.setText(isEditor
                    ? getString(R.string.profile_rules_editor)
                    : getString(R.string.profile_rules_client));
        }

        if (photoUrl != null && !photoUrl.isEmpty()) {
            imgProfile.setPadding(0, 0, 0, 0);
            imgProfile.clearColorFilter();
            ImageLoader.load(imgProfile, photoUrl);
        } else {
            imgProfile.setImageResource(R.drawable.ic_person);
            imgProfile.setColorFilter(getResources().getColor(R.color.colorPrimary));
            int p = (int) (14 * getResources().getDisplayMetrics().density + 0.5f);
            imgProfile.setPadding(p, p, p, p);
        }
        loadActivityStats();
    }

    private void loadActivityStats() {
        if (auth.getCurrentUser() == null) return;
        String uid = auth.getCurrentUser().getUid();
        TextView txtStat3Label = findViewById(R.id.txt_stat_3_label);

        if (ordersListener != null) { ordersListener.remove(); ordersListener = null; }
        if (ratingsListener != null) { ratingsListener.remove(); ratingsListener = null; }

        if ("editor".equalsIgnoreCase(role)) {
            if (txtStat3Label != null) txtStat3Label.setText(getString(R.string.profile_stat_rating));

            // Load Orders count for Editor
            ordersListener = db.collection("orders").whereEqualTo("editorId", uid).addSnapshotListener((snap, e) -> {
                if (isFinishing() || snap == null) return;
                int total = snap.size();
                int progress = 0;
                for (DocumentSnapshot d : snap) {
                    String st = safe(d.getString("status"), "");
                    if (!st.equalsIgnoreCase("selesai") && !st.equalsIgnoreCase("done")) progress++;
                }
                if (txtOrder != null) txtOrder.setText(String.valueOf(total));
                if (txtProgress != null) txtProgress.setText(String.valueOf(progress));
            });

            // Load Real Editor Rating Score on 5.0 scale
            ratingsListener = db.collection("ratings").whereEqualTo("editorId", uid).addSnapshotListener((snap, e) -> {
                if (isFinishing()) return;
                if (snap == null || snap.isEmpty()) {
                    if (txtRating != null) txtRating.setText("0.0");
                    return;
                }
                int count = snap.size();
                double sum = 0;
                for (DocumentSnapshot d : snap) {
                    Double r = d.getDouble("rating");
                    if (r == null) {
                        Long lv = d.getLong("rating");
                        if (lv != null) r = lv.doubleValue();
                    }
                    if (r != null) sum += r;
                }
                double avg = count == 0 ? 0.0 : Math.min(5.0, Math.max(0.0, sum / count));
                if (txtRating != null) txtRating.setText(String.format(java.util.Locale.US, "%.1f", avg));
            });
        } else {
            if (txtStat3Label != null) txtStat3Label.setText(getString(R.string.orders_tab_done));

            // Client Stats: Total Orders | Active Process | Completed Orders
            ordersListener = db.collection("orders").whereEqualTo("clientId", uid).addSnapshotListener((snap, e) -> {
                if (isFinishing() || snap == null) return;
                int total = snap.size();
                int progress = 0, done = 0;
                for (DocumentSnapshot d : snap) {
                    String st = safe(d.getString("status"), "");
                    if (st.equalsIgnoreCase("selesai") || st.equalsIgnoreCase("done")) done++;
                    else progress++;
                }
                if (txtOrder != null) txtOrder.setText(String.valueOf(total));
                if (txtProgress != null) txtProgress.setText(String.valueOf(progress));
                if (txtRating != null) txtRating.setText(String.valueOf(done));
            });
        }
    }

    private void showReportDialog() {
        android.widget.LinearLayout root = new android.widget.LinearLayout(this);
        root.setOrientation(android.widget.LinearLayout.VERTICAL);
        int pad = dp(20);
        root.setPadding(pad, pad, pad, dp(12));
        root.setBackgroundColor(getResources().getColor(R.color.cardSurface));

        TextView tvTitle = new TextView(this);
        tvTitle.setText(getString(R.string.profile_help_dialog_title));
        tvTitle.setTextSize(18f);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        tvTitle.setTextColor(getResources().getColor(R.color.textPrimary));
        root.addView(tvTitle);

        TextView tvSub = new TextView(this);
        tvSub.setText(getString(R.string.profile_help_dialog_sub));
        tvSub.setTextSize(12.5f);
        tvSub.setTextColor(getResources().getColor(R.color.textMuted));
        tvSub.setPadding(0, dp(4), 0, dp(16));
        root.addView(tvSub);

        AlertDialog[] dialogHolder = new AlertDialog[1];

        root.addView(createDialogOptionCard(
                R.drawable.ic_shield_guard,
                getString(R.string.profile_opt_dispute_title),
                getString(R.string.profile_opt_dispute_sub),
                () -> {
                    if (dialogHolder[0] != null) dialogHolder[0].dismiss();
                    startActivity(new Intent(this, RevisionDisputeActivity.class));
                    TransitionUtil.slideRight(this);
                }
        ));

        root.addView(createDialogOptionCard(
                R.drawable.ic_setting_about,
                getString(R.string.profile_opt_guide_title),
                getString(R.string.profile_opt_guide_sub),
                () -> {
                    if (dialogHolder[0] != null) dialogHolder[0].dismiss();
                    openWebUserGuide();
                }
        ));

        dialogHolder[0] = new AlertDialog.Builder(this)
                .setView(root)
                .setNegativeButton(getString(R.string.common_close), null)
                .create();
        dialogHolder[0].show();
    }

    private View createDialogOptionCard(int iconRes, String title, String subtitle, Runnable onClick) {
        com.google.android.material.card.MaterialCardView card = new com.google.android.material.card.MaterialCardView(this);
        card.setRadius(dp(14));
        card.setCardElevation(dp(1));
        card.setStrokeWidth(dp(1));
        card.setStrokeColor(getResources().getColor(R.color.borderLight));
        card.setCardBackgroundColor(getResources().getColor(R.color.colorSurfaceContainerLow));
        card.setClickable(true);
        card.setFocusable(true);

        android.widget.LinearLayout.LayoutParams cardLp = new android.widget.LinearLayout.LayoutParams(-1, -2);
        cardLp.bottomMargin = dp(10);
        card.setLayoutParams(cardLp);

        android.widget.LinearLayout row = new android.widget.LinearLayout(this);
        row.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(14), dp(14), dp(14));
        card.addView(row);

        android.widget.FrameLayout iconWrap = new android.widget.FrameLayout(this);
        iconWrap.setBackgroundResource(R.drawable.circle_soft);
        android.widget.LinearLayout.LayoutParams iconWrapLp = new android.widget.LinearLayout.LayoutParams(dp(40), dp(40));
        iconWrapLp.rightMargin = dp(12);
        row.addView(iconWrap, iconWrapLp);

        android.widget.ImageView iv = new android.widget.ImageView(this);
        iv.setImageResource(iconRes);
        iv.setColorFilter(getResources().getColor(R.color.colorPrimary));
        android.widget.FrameLayout.LayoutParams ivLp = new android.widget.FrameLayout.LayoutParams(dp(20), dp(20));
        ivLp.gravity = android.view.Gravity.CENTER;
        iconWrap.addView(iv, ivLp);

        android.widget.LinearLayout textCol = new android.widget.LinearLayout(this);
        textCol.setOrientation(android.widget.LinearLayout.VERTICAL);
        row.addView(textCol, new android.widget.LinearLayout.LayoutParams(0, -2, 1f));

        TextView tvT = new TextView(this);
        tvT.setText(title);
        tvT.setTextSize(14f);
        tvT.setTypeface(null, android.graphics.Typeface.BOLD);
        tvT.setTextColor(getResources().getColor(R.color.textPrimary));
        textCol.addView(tvT);

        TextView tvS = new TextView(this);
        tvS.setText(subtitle);
        tvS.setTextSize(12f);
        tvS.setTextColor(getResources().getColor(R.color.textMuted));
        tvS.setPadding(0, dp(2), 0, 0);
        textCol.addView(tvS);

        TextView arrow = new TextView(this);
        arrow.setText("›");
        arrow.setTextSize(20f);
        arrow.setTextColor(getResources().getColor(R.color.textMuted));
        arrow.setPadding(dp(8), 0, 0, 0);
        row.addView(arrow);

        card.setOnClickListener(v -> onClick.run());
        return card;
    }

    private void openWebUserGuide() {
        startActivity(new Intent(this, UserGuideActivity.class));
        TransitionUtil.slideRight(this);
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.settings_logout_title))
                .setMessage(getString(R.string.settings_logout_confirm))
                .setNegativeButton(getString(R.string.common_cancel), null)
                .setPositiveButton(getString(R.string.settings_logout_btn), (d, w) -> logout())
                .show();
    }

    private void logout() {
        loggingOut = true;
        LogoutUtil.logout(this);
    }

    private void openLogin() {
        Intent i = new Intent(this, MainActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    private void showPricingRulesDialog() {
        String message = "Kebijakan & Aturan Tarif Paket Editor KuEditin:\n\n" +
                "1. Biaya Layanan Platform (Komisi 10%)\n" +
                "- Setiap transaksi proyek atau paket jasa editor yang selesai dikenakan biaya layanan platform sebesar 10%.\n" +
                "- Pendapatan bersih editor adalah 90% dari total nilai transaksi pesanan.\n\n" +
                "2. Pencairan Saldo (Penarikan Dana)\n" +
                "- Pendapatan bersih dapat ditarik kapan saja melalui menu Pengaturan ke dompet digital atau rekening bank.\n\n" +
                "3. Status Verifikasi Editor\n" +
                "- Status 'Editor Pro' dan 'Editor Standar' diverifikasi oleh tim kurasi HRD berdasarkan portofolio dan kualitas hasil kerja.\n\n" +
                "4. Waktu Pengerjaan & Ketentuan Revisi\n" +
                "- Estimasi waktu pengerjaan dan batas jumlah revisi disepakati secara jelas bersama klien pada paket layanan.\n\n" +
                "5. Panduan Rentang Tarif Paket\n" +
                "- Editor Standar: Rp50.000 - Rp300.000 per proyek.\n" +
                "- Editor Pro: Rp300.000 - Rp2.000.000+ per proyek.\n\n" +
                "6. Penyesuaian Biaya Proyek\n" +
                "- Editor berhak mendiskusikan penyesuaian biaya tambahan apabila spesifikasi proyek memiliki tingkat kesulitan khusus.";

        new AlertDialog.Builder(this)
                .setTitle("Aturan Tarif & Paket Editor")
                .setMessage(message)
                .setPositiveButton("Saya Mengerti", null)
                .show();
    }

    private void showClientRulesDialog() {
        String message = "Panduan & Aturan Penggunaan Klien KuEditin:\n\n" +
                "1. Pemesanan & Detail Brief\n" +
                "- Klien wajib memberikan instruksi dan spesifikasi brief pesanan secara jelas saat membuat pesanan atau berdiskusi dengan editor.\n\n" +
                "2. Komunikasi Resmi\n" +
                "- Diskusi proyek, pengiriman materi, dan instruksi pengerjaan dilakukan secara langsung melalui fitur pesan resmi di aplikasi KuEditin.\n\n" +
                "3. Keamanan Transaksi Escrow\n" +
                "- Pembayaran diproses dan diamankan melalui sistem rekening bersama (Escrow) KuEditin sebelum pengerjaan proyek dimulai.\n\n" +
                "4. Pengajuan Revisi\n" +
                "- Pengajuan revisi dilakukan sesuai kesepakatan paket bersama editor melalui halaman detail pesanan.";

        new AlertDialog.Builder(this)
                .setTitle("Aturan & Panduan Klien")
                .setMessage(message)
                .setPositiveButton("Saya Mengerti", null)
                .show();
    }

    private static String safe(String v, String f) { return v == null || v.trim().isEmpty() ? f : v; }
}
