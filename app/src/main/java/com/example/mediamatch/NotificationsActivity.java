package com.example.mediamatch;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class NotificationsActivity extends androidx.appcompat.app.AppCompatActivity {
    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private LinearLayout notificationContainer;
    private TextView txtNotificationCount;

    private ListenerRegistration orderListener;
    private int notificationCount = 0;

    @Override
    protected void onCreate(Bundle b) {
        ThemeUtil.applyTheme(this);
        super.onCreate(b);
        setContentView(R.layout.activity_notifications);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        bindViews();
        loadNotifications();
    }

    private void bindViews() {
        ImageView btnBack = findViewById(R.id.btn_back);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        notificationContainer = findViewById(R.id.notification_container);
        txtNotificationCount = findViewById(R.id.txt_notification_count);
        if (txtNotificationCount != null) {
            txtNotificationCount.setText(getString(R.string.notif_count, 0));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (LocaleUtil.syncLocaleOnResume(this)) return;
    }

    @Override
    protected void onStart() {
        super.onStart();
        PresenceUtil.online();
        AppNotificationUtil.start(this);
        if (orderListener == null) {
            loadNotifications();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (orderListener != null) {
            orderListener.remove();
            orderListener = null;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (orderListener != null) orderListener.remove();
    }

    private void loadNotifications() {
        if (auth.getCurrentUser() == null) {
            showEmptyState(getString(R.string.notif_login_title), getString(R.string.notif_login_desc));
            return;
        }

        String uid = auth.getCurrentUser().getUid();

        db.collection("user").document(uid).get().addOnSuccessListener(userDoc -> {
            if (isFinishing() || userDoc == null || !userDoc.exists()) return;

            String role = safe(userDoc.getString("role"), "client");
            boolean isEditor = "editor".equalsIgnoreCase(role);

            listenOrderUpdates(uid, isEditor);
        }).addOnFailureListener(e -> showEmptyState(getString(R.string.notif_load_err), e.getMessage()));
    }

    private void listenOrderUpdates(String uid, boolean isEditor) {
        if (notificationContainer == null) return;

        notificationContainer.removeAllViews();
        notificationContainer.addView(createLoadingCard());

        if (orderListener != null) orderListener.remove();

        Query query = db.collection("orders")
                .whereEqualTo(isEditor ? "editorId" : "clientId", uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(25);

        orderListener = query.addSnapshotListener((snap, e) -> {
            if (isFinishing()) return;

            if (e != null) {
                // Fallback query if index or ordering fails
                db.collection("orders")
                        .whereEqualTo(isEditor ? "editorId" : "clientId", uid)
                        .get()
                        .addOnSuccessListener(fallbackSnap -> {
                            if (!isFinishing() && !isDestroyed()) {
                                renderOrderNotifications(fallbackSnap.getDocuments(), isEditor);
                            }
                        })
                        .addOnFailureListener(err -> {
                            if (!isFinishing() && !isDestroyed()) {
                                showEmptyState(getString(R.string.notif_load_err), err.getMessage());
                            }
                        });
                return;
            }

            if (snap != null) {
                renderOrderNotifications(snap.getDocuments(), isEditor);
            }
        });
    }

    private void renderOrderNotifications(List<DocumentSnapshot> docs, boolean isEditor) {
        if (notificationContainer == null) return;
        notificationContainer.removeAllViews();
        notificationCount = 0;

        if (docs == null || docs.isEmpty()) {
            showEmptyState(getString(R.string.notif_empty_title), getString(R.string.notif_empty_desc));
            return;
        }

        for (DocumentSnapshot doc : docs) {
            notificationCount++;
            View card = createNotificationCard(doc, isEditor);
            notificationContainer.addView(card);
        }

        if (txtNotificationCount != null) {
            txtNotificationCount.setText(getString(R.string.notif_count, notificationCount));
        }
    }

    private View createNotificationCard(DocumentSnapshot doc, boolean isEditor) {
        String orderId = doc.getId();
        String status = safe(doc.getString("status"), "Order Diperbarui");
        String title = safe(doc.getString("judul"), safe(doc.getString("service"), "Proyek Editing"));

        String otherName = isEditor ? safe(doc.getString("clientName"), "Client") : safe(doc.getString("editorName"), "Editor");

        Date updatedAt = doc.getTimestamp("updatedAt") != null ? doc.getTimestamp("updatedAt").toDate() :
                (doc.getTimestamp("createdAt") != null ? doc.getTimestamp("createdAt").toDate() : new Date());

        String timeStr = new SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(updatedAt);

        MaterialCardView card = new MaterialCardView(this);
        card.setCardBackgroundColor(getResources().getColor(R.color.cardSurface));
        card.setRadius(dp(12));
        card.setCardElevation(dp(0));
        card.setStrokeColor(getResources().getColor(R.color.borderLight));
        card.setStrokeWidth(dp(1));
        card.setClickable(true);
        card.setFocusable(true);

        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(-1, -2);
        cardLp.setMargins(0, 0, 0, dp(12));
        card.setLayoutParams(cardLp);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(16), dp(18), dp(16));
        card.addView(box);

        // Header Row: Status Badge Pill + Time
        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        box.addView(topRow);

        String localizedStatus = LocaleUtil.localizeOrderStatus(this, status);
        TextView statusBadge = new TextView(this);
        statusBadge.setText(localizedStatus);
        statusBadge.setTextSize(11);
        statusBadge.setTypeface(null, android.graphics.Typeface.BOLD);
        statusBadge.setPadding(dp(10), dp(4), dp(10), dp(4));

        boolean isNight = (getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        String lowerStatus = status.toLowerCase();
        if (lowerStatus.contains("selesai") || lowerStatus.contains("done")) {
            statusBadge.setTextColor(Color.parseColor(isNight ? "#86EFAC" : "#166534"));
            statusBadge.setBackgroundResource(R.drawable.bg_badge_online);
        } else if (lowerStatus.contains("batal")) {
            statusBadge.setTextColor(Color.parseColor(isNight ? "#FCA5A5" : "#991B1B"));
            statusBadge.setBackgroundResource(R.drawable.bg_badge_canceled);
        } else if (lowerStatus.contains("review") || lowerStatus.contains("proses") || lowerStatus.contains("bayar")) {
            statusBadge.setTextColor(Color.parseColor(isNight ? "#FCD34D" : "#92400E"));
            statusBadge.setBackgroundResource(R.drawable.bg_badge_working);
        } else {
            statusBadge.setTextColor(getResources().getColor(R.color.colorPrimary));
            statusBadge.setBackgroundResource(R.drawable.bg_badge_pending);
        }

        LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(-2, -2);
        topRow.addView(statusBadge, badgeLp);

        View spacer = new View(this);
        LinearLayout.LayoutParams spacerLp = new LinearLayout.LayoutParams(0, -2, 1);
        topRow.addView(spacer, spacerLp);

        TextView timeTv = new TextView(this);
        timeTv.setText(timeStr);
        timeTv.setTextColor(getResources().getColor(R.color.textMuted));
        timeTv.setTextSize(11);
        topRow.addView(timeTv);

        // Title Row
        TextView titleTv = new TextView(this);
        titleTv.setText(isEditor ? getString(R.string.notif_from_client, otherName) : getString(R.string.notif_update_with, otherName));
        titleTv.setTextColor(getResources().getColor(R.color.textPrimary));
        titleTv.setTextSize(15);
        titleTv.setTypeface(null, android.graphics.Typeface.BOLD);
        titleTv.setPadding(0, dp(10), 0, 0);
        box.addView(titleTv);

        // Subtitle Message
        TextView msgTv = new TextView(this);
        msgTv.setText(getString(R.string.notif_proj_prefix, title) + " • " + localizedStatus);
        msgTv.setTextColor(getResources().getColor(R.color.textSecondary));
        msgTv.setTextSize(13);
        msgTv.setPadding(0, dp(4), 0, 0);
        box.addView(msgTv);

        card.setOnClickListener(v -> {
            Intent intent = new Intent(this, isEditor ? EditorOrderDetailActivity.class : ClientOrderDetailActivity.class);
            intent.putExtra("orderId", orderId);
            startActivity(intent);
            TransitionUtil.slideRight(this);
        });

        return card;
    }

    private View createLoadingCard() {
        MaterialCardView card = new MaterialCardView(this);
        card.setCardBackgroundColor(getResources().getColor(R.color.cardSurface));
        card.setRadius(dp(20));
        card.setCardElevation(dp(2));
        card.setStrokeColor(getResources().getColor(R.color.borderLight));
        card.setStrokeWidth(dp(1));

        TextView tv = new TextView(this);
        tv.setText(getString(R.string.notif_loading));
        tv.setTextColor(getResources().getColor(R.color.colorPrimary));
        tv.setTextSize(14);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(20), dp(30), dp(20), dp(30));
        card.addView(tv);
        return card;
    }

    private void showEmptyState(String title, String message) {
        if (notificationContainer == null) return;
        notificationContainer.removeAllViews();

        if (txtNotificationCount != null) {
            txtNotificationCount.setText(getString(R.string.notif_count, 0));
        }

        MaterialCardView card = new MaterialCardView(this);
        card.setCardBackgroundColor(getResources().getColor(R.color.cardSurface));
        card.setRadius(dp(24));
        card.setCardElevation(dp(3));
        card.setStrokeColor(getResources().getColor(R.color.borderLight));
        card.setStrokeWidth(dp(1));

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(24), dp(40), dp(24), dp(40));
        card.addView(box);

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_notification_bell);
        icon.setColorFilter(Color.parseColor("#94A3B8"));
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(36), dp(36));
        iconLp.gravity = Gravity.CENTER;
        icon.setLayoutParams(iconLp);
        box.addView(icon);

        TextView titleTv = new TextView(this);
        titleTv.setText(title);
        titleTv.setTextColor(getResources().getColor(R.color.textPrimary));
        titleTv.setTextSize(17);
        titleTv.setTypeface(null, android.graphics.Typeface.BOLD);
        titleTv.setGravity(Gravity.CENTER);
        titleTv.setPadding(0, dp(10), 0, 0);
        box.addView(titleTv);

        TextView msgTv = new TextView(this);
        msgTv.setText(message);
        msgTv.setTextColor(getResources().getColor(R.color.textMuted));
        msgTv.setTextSize(13);
        msgTv.setGravity(Gravity.CENTER);
        msgTv.setPadding(0, dp(6), 0, 0);
        box.addView(msgTv);

        notificationContainer.addView(card);
    }

    private String safe(String v, String fallback) {
        return v == null || v.trim().isEmpty() ? fallback : v;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
