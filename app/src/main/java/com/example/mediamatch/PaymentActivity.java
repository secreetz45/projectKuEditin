package com.example.mediamatch;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;

import java.text.NumberFormat;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class PaymentActivity extends androidx.appcompat.app.AppCompatActivity {
    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private String editorId, editorName, editorPhoto, clientName, clientEmail, clientPhoto;
    private String service, packageName, packageType, judul, brief, fileName, fileMime, fileUrl, fileLocalUri;
    private long price, deadlineMillis;

    private TextView txtPaymentTitle, txtPaymentPackage, txtPaymentEditor, txtPaymentPrice, txtPaymentCountdown;
    private ImageView imgPaymentQr;
    private CountDownTimer countDownTimer;
    private boolean isCreatingOrder = false;

    @Override
    protected void onCreate(Bundle b) {
        ThemeUtil.applyTheme(this);
        super.onCreate(b);
        setContentView(R.layout.activity_payment);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        Intent in = getIntent();
        editorId = in.getStringExtra("editorId");
        editorName = in.getStringExtra("editorName");
        editorPhoto = in.getStringExtra("editorPhoto");
        clientName = in.getStringExtra("clientName");
        clientEmail = in.getStringExtra("clientEmail");
        clientPhoto = in.getStringExtra("clientPhoto");
        service = in.getStringExtra("service");
        packageName = in.getStringExtra("packageName");
        packageType = in.getStringExtra("packageType");
        judul = in.getStringExtra("judul");
        brief = in.getStringExtra("brief");
        fileName = in.getStringExtra("fileName");
        fileMime = in.getStringExtra("fileMime");
        fileUrl = in.getStringExtra("fileUrl");
        fileLocalUri = in.getStringExtra("fileLocalUri");
        price = in.getLongExtra("price", 0);
        deadlineMillis = in.getLongExtra("deadlineMillis", 0);

        bindViews();
    }

    private void bindViews() {
        ImageView btnBack = findViewById(R.id.btn_back);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        txtPaymentTitle = findViewById(R.id.txt_payment_title);
        txtPaymentPackage = findViewById(R.id.txt_payment_package);
        txtPaymentEditor = findViewById(R.id.txt_payment_editor);
        txtPaymentPrice = findViewById(R.id.txt_payment_price);
        txtPaymentCountdown = findViewById(R.id.txt_payment_countdown);
        imgPaymentQr = findViewById(R.id.img_payment_qr);

        if (txtPaymentTitle != null) txtPaymentTitle.setText(safe(judul, safe(packageName, "Proyek Editing Video")));
        if (txtPaymentPackage != null) txtPaymentPackage.setText(safe(packageName, safe(service, "Paket Jasa")));
        if (txtPaymentEditor != null) txtPaymentEditor.setText("Editor: " + safe(editorName, "Editor Pro"));
        if (txtPaymentPrice != null) txtPaymentPrice.setText(rupiah(price));

        if (imgPaymentQr != null) {
            final String qrValue = String.valueOf(price > 0 ? price : 100000);
            new Thread(() -> {
                Bitmap qr = makeQr(qrValue);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed() && imgPaymentQr != null) {
                        imgPaymentQr.setImageBitmap(qr);
                    }
                });
            }).start();
        }

        View btnCopyAmount = findViewById(R.id.btn_copy_amount);
        if (btnCopyAmount != null) {
            btnCopyAmount.setOnClickListener(v -> {
                ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(ClipData.newPlainText("Nominal KuEditin", String.valueOf(price)));
                    Toast.makeText(this, "Nominal " + rupiah(price) + " berhasil disalin", Toast.LENGTH_SHORT).show();
                }
            });
        }

        startCountdownTimer();

        View btnPaidConfirm = findViewById(R.id.btn_paid_confirm);
        if (btnPaidConfirm != null) {
            btnPaidConfirm.setOnClickListener(v -> createPaidOrder());
        }

        View btnCancel = findViewById(R.id.btn_cancel_payment);
        if (btnCancel != null) {
            btnCancel.setOnClickListener(v -> finish());
        }
    }

    private void createPaidOrder() {
        if (isCreatingOrder) return;
        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Silakan login terlebih dahulu", Toast.LENGTH_SHORT).show();
            return;
        }
        isCreatingOrder = true;
        View btnPaid = findViewById(R.id.btn_paid_confirm);
        if (btnPaid != null) btnPaid.setEnabled(false);

        String uid = auth.getCurrentUser().getUid();

        long platformFee = (price * 10) / 100; // 10% System Commission
        long editorNetRevenue = price - platformFee; // 90% Editor Net Payout

        Map<String, Object> data = new HashMap<>();
        data.put("clientId", uid);
        data.put("clientName", safe(clientName, "Client"));
        data.put("clientEmail", safe(clientEmail, ""));
        data.put("clientPhoto", safe(clientPhoto, ""));
        data.put("editorId", safe(editorId, ""));
        data.put("editorName", safe(editorName, "Editor"));
        data.put("editorPhoto", safe(editorPhoto, ""));
        data.put("service", safe(service, "Jasa Kreatif"));
        data.put("packageName", safe(packageName, "Paket Jasa"));
        data.put("packageType", safe(packageType, "basic"));
        data.put("price", price);
        data.put("dp", price);
        data.put("remainingPayment", 0);
        data.put("paymentStatus", "LUNAS");
        data.put("paymentNominal", price);
        data.put("platformFee", platformFee);
        data.put("editorNetRevenue", editorNetRevenue);
        data.put("judul", safe(judul, "Proyek Editing"));
        data.put("brief", safe(brief, ""));

        if (deadlineMillis > 0) {
            data.put("deadline", new com.google.firebase.Timestamp(new java.util.Date(deadlineMillis)));
        }

        data.put("fileName", safe(fileName, ""));
        data.put("fileMime", safe(fileMime, ""));
        data.put("fileUrl", safe(fileUrl, ""));
        data.put("fileLocalUri", safe(fileLocalUri, ""));
        data.put("status", "Menunggu konfirmasi");
        data.put("progress", 0);
        data.put("createdAt", FieldValue.serverTimestamp());
        data.put("updatedAt", FieldValue.serverTimestamp());

        Toast.makeText(this, "Memproses pembayaran...", Toast.LENGTH_SHORT).show();

        db.collection("orders").add(data).addOnSuccessListener(r -> {
            if (isFinishing() || isDestroyed()) return;
            Toast.makeText(this, "Pembayaran berhasil!", Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(this, SuccessOrderActivity.class);
            intent.putExtra("orderId", r.getId());
            intent.putExtra("editorId", editorId);
            intent.putExtra("editorName", editorName);
            intent.putExtra("packageName", packageName);
            intent.putExtra("judul", judul);
            intent.putExtra("price", price);
            startActivity(intent);
            finish();
        }).addOnFailureListener(e -> {
            isCreatingOrder = false;
            if (btnPaid != null) btnPaid.setEnabled(true);
            Toast.makeText(this, "Gagal membuat order: " + e.getMessage(), Toast.LENGTH_LONG).show();
        });
    }

    private Bitmap makeQr(String value) {
        try {
            int size = 400;
            BitMatrix matrix = new MultiFormatWriter().encode(value, BarcodeFormat.QR_CODE, size, size);
            int[] pixels = new int[size * size];
            for (int y = 0; y < size; y++) {
                int offset = y * size;
                for (int x = 0; x < size; x++) {
                    pixels[offset + x] = matrix.get(x, y) ? Color.BLACK : Color.WHITE;
                }
            }
            Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565);
            bmp.setPixels(pixels, 0, size, 0, 0, size, size);
            return bmp;
        } catch (Exception e) {
            Bitmap bmp = Bitmap.createBitmap(200, 200, Bitmap.Config.RGB_565);
            bmp.eraseColor(Color.WHITE);
            return bmp;
        }
    }

    private String rupiah(long v) {
        return NumberFormat.getCurrencyInstance(new Locale("in", "ID")).format(v).replace(",00", "");
    }

    private String safe(String v, String f) {
        return v == null || v.trim().isEmpty() ? f : v;
    }

    private void startCountdownTimer() {
        if (txtPaymentCountdown == null) return;
        countDownTimer = new CountDownTimer(900000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long minutes = (millisUntilFinished / 1000) / 60;
                long seconds = (millisUntilFinished / 1000) % 60;
                txtPaymentCountdown.setText(String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds));
            }

            @Override
            public void onFinish() {
                txtPaymentCountdown.setText("00:00");
            }
        }.start();
    }

    @Override
    protected void onStart() {
        super.onStart();
        PresenceUtil.online();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (countDownTimer != null) {
            countDownTimer.cancel();
            countDownTimer = null;
        }
    }
}
