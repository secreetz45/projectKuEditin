package com.example.mediamatch;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;

import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

public class AppNotificationUtil {
    private static final String CHANNEL_ID = "kueditin_statusbar_v3";
    private static final String PREFS_NAME = "kueditin_notif_state";
    private static ListenerRegistration clientReg;
    private static ListenerRegistration editorReg;
    private static ListenerRegistration supportReg;
    private static String activeUid = "";

    public static void start(Context context) {
        if (context == null || FirebaseAuth.getInstance().getCurrentUser() == null) return;
        final Context appCtx = context.getApplicationContext();
        createChannel(appCtx);
        requestPermissionIfNeeded(context);

        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        if (!uid.equals(activeUid)) {
            stop();
            activeUid = uid;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        final SharedPreferences prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        if (clientReg == null) {
            final boolean[] initialLoad = {true};
            clientReg = db.collection("orders").whereEqualTo("clientId", uid)
                    .addSnapshotListener((snap, e) -> {
                        if (snap == null) return;
                        if (initialLoad[0]) {
                            initialLoad[0] = false;
                            SharedPreferences.Editor ed = prefs.edit();
                            for (DocumentSnapshot doc : snap.getDocuments()) {
                                String st = safe(doc.getString("status"), "");
                                ed.putString("client_order_" + doc.getId(), st);
                            }
                            ed.apply();
                            return;
                        }
                        for (DocumentChange dc : snap.getDocumentChanges()) {
                            if (dc.getType() == DocumentChange.Type.ADDED || dc.getType() == DocumentChange.Type.MODIFIED) {
                                String id = dc.getDocument().getId();
                                String status = safe(dc.getDocument().getString("status"), "Order diperbarui");
                                String editor = safe(dc.getDocument().getString("editorName"), "Editor");
                                String prefKey = "client_order_" + id;
                                String prevStatus = prefs.getString(prefKey, null);

                                if (!status.equals(prevStatus)) {
                                    prefs.edit().putString(prefKey, status).apply();
                                    Intent intent = new Intent(appCtx, ClientOrderDetailActivity.class);
                                    intent.putExtra("orderId", id);
                                    show(appCtx, "Status Pesanan Diperbarui",
                                            "Proyek bersama " + editor + " kini berstatus: " + status, intent);
                                }
                            }
                        }
                    });
        }

        if (editorReg == null) {
            final boolean[] initialLoad = {true};
            editorReg = db.collection("orders").whereEqualTo("editorId", uid)
                    .addSnapshotListener((snap, e) -> {
                        if (snap == null) return;
                        if (initialLoad[0]) {
                            initialLoad[0] = false;
                            SharedPreferences.Editor ed = prefs.edit();
                            for (DocumentSnapshot doc : snap.getDocuments()) {
                                String st = safe(doc.getString("status"), "");
                                ed.putString("editor_order_" + doc.getId(), st);
                            }
                            ed.apply();
                            return;
                        }
                        for (DocumentChange dc : snap.getDocumentChanges()) {
                            String id = dc.getDocument().getId();
                            String status = safe(dc.getDocument().getString("status"), "Pesanan diperbarui");
                            String client = safe(dc.getDocument().getString("clientName"), "Klien");
                            String prefKey = "editor_order_" + id;
                            String prevStatus = prefs.getString(prefKey, null);

                            if (dc.getType() == DocumentChange.Type.ADDED && prevStatus == null) {
                                prefs.edit().putString(prefKey, status).apply();
                                Intent intent = new Intent(appCtx, EditorOrderDetailActivity.class);
                                intent.putExtra("orderId", id);
                                show(appCtx, "Pesanan Baru Masuk",
                                        client + " membuat pesanan baru untuk Anda.", intent);
                            } else if (dc.getType() == DocumentChange.Type.MODIFIED && !status.equals(prevStatus)) {
                                prefs.edit().putString(prefKey, status).apply();
                                Intent intent = new Intent(appCtx, EditorOrderDetailActivity.class);
                                intent.putExtra("orderId", id);
                                show(appCtx, "Pembaruan Pesanan",
                                        "Pesanan bersama " + client + " kini berstatus: " + status, intent);
                            }
                        }
                    });
        }

        if (supportReg == null) {
            final boolean[] initialLoad = {true};
            supportReg = db.collection("support_tickets").whereEqualTo("uid", uid)
                    .addSnapshotListener((snap, e) -> {
                        if (snap == null) return;
                        if (initialLoad[0]) {
                            initialLoad[0] = false;
                            SharedPreferences.Editor ed = prefs.edit();
                            for (DocumentSnapshot doc : snap.getDocuments()) {
                                String reply = safe(doc.getString("adminReply"), "");
                                ed.putString("ticket_reply_" + doc.getId(), reply);
                            }
                            ed.apply();
                            return;
                        }
                        for (DocumentChange dc : snap.getDocumentChanges()) {
                            if (dc.getType() == DocumentChange.Type.MODIFIED) {
                                String id = dc.getDocument().getId();
                                String reply = safe(dc.getDocument().getString("adminReply"), "");
                                String prefKey = "ticket_reply_" + id;
                                String prevReply = prefs.getString(prefKey, "");
                                if (!reply.isEmpty() && !reply.equals(prevReply)) {
                                    prefs.edit().putString(prefKey, reply).apply();
                                    Intent intent = new Intent(appCtx, HelpCenterActivity.class);
                                    show(appCtx, "Balasan Baru dari KuEditin Care", reply, intent);
                                }
                            }
                        }
                    });
        }
    }

    public static void stop() {
        if (clientReg != null) { clientReg.remove(); clientReg = null; }
        if (editorReg != null) { editorReg.remove(); editorReg = null; }
        if (supportReg != null) { supportReg.remove(); supportReg = null; }
        activeUid = "";
    }

    public static void show(Context context, String title, String message, Intent intent) {
        if (context == null) return;
        Context appCtx = context.getApplicationContext();
        createChannel(appCtx);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int notifId = Math.abs((title + message).hashCode());
        PendingIntent pi = PendingIntent.getActivity(appCtx, notifId, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Bitmap largeIcon = null;
        try {
            largeIcon = BitmapFactory.decodeResource(appCtx.getResources(), R.mipmap.ic_app_icon);
        } catch (Exception ignored) {}

        NotificationCompat.Builder builder = new NotificationCompat.Builder(appCtx, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_kueditin)
                .setLargeIcon(largeIcon)
                .setColor(0xFF7F1D3A)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setContentIntent(pi);

        try {
            if (Build.VERSION.SDK_INT < 33 || ActivityCompat.checkSelfPermission(appCtx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                NotificationManagerCompat.from(appCtx).notify(notifId, builder.build());
            }
        } catch (Exception ignored) {}
    }

    private static void createChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Notifikasi Status Bar KuEditin",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Pemberitahuan pesanan, pembayaran escrow, dan layanan bantuan di status bar");
            channel.enableVibration(true);
            channel.setShowBadge(true);
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }

    public static void requestPermissionIfNeeded(Context context) {
        if (Build.VERSION.SDK_INT >= 33 && context instanceof Activity) {
            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions((Activity) context, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 901);
            }
        }
    }

    private static String safe(String v, String f) {
        return v == null || v.trim().isEmpty() ? f : v.trim();
    }
}
