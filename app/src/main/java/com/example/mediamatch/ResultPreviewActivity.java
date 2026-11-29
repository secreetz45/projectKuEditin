package com.example.mediamatch;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.google.android.material.card.MaterialCardView;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldValue;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.NumberFormat;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ResultPreviewActivity extends androidx.appcompat.app.AppCompatActivity {
    private FirebaseFirestore db;
    private LinearLayout root;
    private String orderId = "", resultUrl = "", resultBase64 = "", resultName = "hasil_editing", resultMime = "*/*";
    private long remainingPayment = 0;
    private boolean resultPaid = false;

    @Override
    protected void onCreate(Bundle b) {
        ThemeUtil.applyTheme(this);
        super.onCreate(b);
        db = FirebaseFirestore.getInstance();
        orderId = safe(getIntent().getStringExtra("orderId"));
        resultUrl = safe(getIntent().getStringExtra("resultUrl"));
        resultBase64 = safe(getIntent().getStringExtra("resultBase64"));
        resultName = safe(getIntent().getStringExtra("resultName"), "hasil_editing");
        resultMime = safe(getIntent().getStringExtra("resultMime"), "*/*");
        remainingPayment = getIntent().getLongExtra("remainingPayment", 0);
        resultPaid = getIntent().getBooleanExtra("resultPaid", false) || remainingPayment <= 0;
        render();
    }

    private void render() {
        ScrollView sc = new ScrollView(this);
        sc.setBackgroundColor(ContextCompat.getColor(this, R.color.colorBackground));
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(32), dp(20), dp(32));
        sc.addView(root);
        setContentView(sc);

        LinearLayout titleBar = new LinearLayout(this);
        titleBar.setOrientation(LinearLayout.HORIZONTAL);
        titleBar.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(titleBar);

        ImageView btnBack = new ImageView(this);
        btnBack.setImageResource(R.drawable.ic_back_ios);
        btnBack.setColorFilter(ContextCompat.getColor(this, R.color.textPrimary));
        btnBack.setPadding(dp(8), dp(8), dp(8), dp(8));
        btnBack.setOnClickListener(v -> finish());
        titleBar.addView(btnBack, new LinearLayout.LayoutParams(dp(36), dp(36)));

        TextView backTitle = new TextView(this);
        backTitle.setText("Pratinjau Hasil Proyek");
        backTitle.setTextSize(18);
        backTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        backTitle.setTextColor(ContextCompat.getColor(this, R.color.textPrimary));
        backTitle.setPadding(dp(8), 0, 0, 0);
        titleBar.addView(backTitle);

        if (resultPaid) renderUnlocked(); else renderLocked();
    }

    private void renderLocked() {
        MaterialCardView previewCard = new MaterialCardView(this);
        previewCard.setCardBackgroundColor(ContextCompat.getColor(this, R.color.cardSurface));
        previewCard.setRadius(dp(20));
        previewCard.setCardElevation(dp(1));
        previewCard.setStrokeColor(ContextCompat.getColor(this, R.color.borderLight));
        previewCard.setStrokeWidth(dp(1));
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, dp(260));
        pp.setMargins(0, dp(20), 0, dp(18));
        root.addView(previewCard, pp);

        LinearLayout previewInner = new LinearLayout(this);
        previewInner.setOrientation(LinearLayout.VERTICAL);
        previewInner.setGravity(Gravity.CENTER);
        previewInner.setPadding(dp(24), dp(24), dp(24), dp(24));
        previewCard.addView(previewInner, new LinearLayout.LayoutParams(-1, -1));

        ImageView lockIcon = new ImageView(this);
        lockIcon.setImageResource(R.drawable.ic_lock);
        lockIcon.setColorFilter(ContextCompat.getColor(this, R.color.colorPrimary));
        previewInner.addView(lockIcon, new LinearLayout.LayoutParams(dp(44), dp(44)));

        TextView lockTitle = new TextView(this);
        lockTitle.setText("Akses Berkas Terkunci");
        lockTitle.setTextSize(16);
        lockTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        lockTitle.setTextColor(ContextCompat.getColor(this, R.color.textPrimary));
        lockTitle.setGravity(Gravity.CENTER);
        lockTitle.setPadding(0, dp(12), 0, dp(6));
        previewInner.addView(lockTitle);

        TextView lockSub = new TextView(this);
        lockSub.setText("Selesaikan verifikasi pembayaran untuk membuka dan mengunduh berkas master hasil pekerjaan");
        lockSub.setTextSize(13);
        lockSub.setTextColor(ContextCompat.getColor(this, R.color.textSecondary));
        lockSub.setGravity(Gravity.CENTER);
        lockSub.setLineSpacing(dp(3), 1.15f);
        previewInner.addView(lockSub);

        MaterialCardView payCard = card();
        root.addView(payCard, margin(0, 0, 0, 16));

        LinearLayout payBox = new LinearLayout(this);
        payBox.setOrientation(LinearLayout.VERTICAL);
        payBox.setPadding(dp(20), dp(20), dp(20), dp(20));
        payCard.addView(payBox);

        TextView title = new TextView(this);
        title.setText("Total Nominal Pelunasan");
        title.setTextSize(13);
        title.setTextColor(ContextCompat.getColor(this, R.color.textMuted));
        payBox.addView(title);

        TextView total = new TextView(this);
        total.setText(rupiah(remainingPayment));
        total.setTextSize(24);
        total.setTypeface(null, android.graphics.Typeface.BOLD);
        total.setTextColor(ContextCompat.getColor(this, R.color.colorPrimary));
        total.setPadding(0, dp(6), 0, dp(10));
        payBox.addView(total);

        TextView note = new TextView(this);
        note.setText("Pindai QR kode berikut melalui aplikasi m-Banking atau E-Wallet untuk menyelesaikan transaksi.");
        note.setTextSize(12);
        note.setTextColor(ContextCompat.getColor(this, R.color.textSecondary));
        note.setLineSpacing(dp(2), 1.15f);
        payBox.addView(note);

        ImageView qr = new ImageView(this);
        qr.setBackgroundColor(Color.WHITE);
        qr.setPadding(dp(12), dp(12), dp(12), dp(12));
        qr.setImageBitmap(makeQr(String.valueOf(remainingPayment)));
        LinearLayout.LayoutParams qp = new LinearLayout.LayoutParams(dp(220), dp(220));
        qp.gravity = Gravity.CENTER_HORIZONTAL;
        qp.setMargins(0, dp(16), 0, dp(8));
        payBox.addView(qr, qp);

        TextView paid = button("Saya Sudah Melakukan Pembayaran", true);
        paid.setOnClickListener(v -> markPaid());
        root.addView(paid, margin(0, 0, 0, 10));

        TextView cancel = new TextView(this);
        cancel.setText("Kembali ke Halaman Sebelumnya");
        cancel.setTextSize(14);
        cancel.setTextColor(ContextCompat.getColor(this, R.color.textMuted));
        cancel.setGravity(Gravity.CENTER);
        cancel.setPadding(0, dp(12), 0, dp(12));
        cancel.setOnClickListener(v -> finish());
        root.addView(cancel);
    }

    private void renderUnlocked() {
        MaterialCardView statusCard = card();
        LinearLayout statusBox = new LinearLayout(this);
        statusBox.setOrientation(LinearLayout.HORIZONTAL);
        statusBox.setGravity(Gravity.CENTER_VERTICAL);
        statusBox.setPadding(dp(16), dp(16), dp(16), dp(16));
        statusCard.addView(statusBox);

        ImageView checkIcon = new ImageView(this);
        checkIcon.setImageResource(R.drawable.ic_check_circle);
        checkIcon.setColorFilter(Color.parseColor("#16A34A"));
        statusBox.addView(checkIcon, new LinearLayout.LayoutParams(dp(28), dp(28)));

        TextView success = new TextView(this);
        success.setText("Pembayaran Terverifikasi (Lunas)\nBerkas master proyek siap dibuka dan diunduh.");
        success.setTextSize(13);
        success.setTextColor(ContextCompat.getColor(this, R.color.textPrimary));
        success.setLineSpacing(dp(2), 1.15f);
        success.setPadding(dp(12), 0, 0, 0);
        statusBox.addView(success);

        root.addView(statusCard, margin(20, 0, 0, 16));

        if (isImage()) {
            MaterialCardView box = card();
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, dp(340));
            bp.setMargins(0, dp(4), 0, dp(16));
            root.addView(box, bp);

            ImageView img = new ImageView(this);
            img.setAdjustViewBounds(true);
            img.setScaleType(ImageView.ScaleType.FIT_CENTER);
            box.addView(img, new LinearLayout.LayoutParams(-1, -1));
            loadImage(img);
        } else if (isVideo()) {
            MaterialCardView videoCard = card();
            LinearLayout videoBox = new LinearLayout(this);
            videoBox.setOrientation(LinearLayout.VERTICAL);
            videoBox.setGravity(Gravity.CENTER);
            videoBox.setPadding(dp(20), dp(48), dp(20), dp(48));
            videoCard.addView(videoBox);

            ImageView vidIcon = new ImageView(this);
            vidIcon.setImageResource(R.drawable.ic_cat_video);
            vidIcon.setColorFilter(ContextCompat.getColor(this, R.color.colorPrimary));
            videoBox.addView(vidIcon, new LinearLayout.LayoutParams(dp(44), dp(44)));

            TextView videoTitle = new TextView(this);
            videoTitle.setText("Format Berkas Video");
            videoTitle.setTextSize(16);
            videoTitle.setTypeface(null, android.graphics.Typeface.BOLD);
            videoTitle.setTextColor(ContextCompat.getColor(this, R.color.textPrimary));
            videoTitle.setPadding(0, dp(12), 0, dp(4));
            videoBox.addView(videoTitle);

            TextView videoSub = new TextView(this);
            videoSub.setText("Berkas video resolusi penuh siap dibuka atau diunduh");
            videoSub.setTextSize(13);
            videoSub.setTextColor(ContextCompat.getColor(this, R.color.textMuted));
            videoBox.addView(videoSub);

            root.addView(videoCard, margin(4, 0, 0, 16));
        } else {
            MaterialCardView fileCard = card();
            LinearLayout fileBox = new LinearLayout(this);
            fileBox.setOrientation(LinearLayout.VERTICAL);
            fileBox.setGravity(Gravity.CENTER);
            fileBox.setPadding(dp(20), dp(48), dp(20), dp(48));
            fileCard.addView(fileBox);

            ImageView docIcon = new ImageView(this);
            docIcon.setImageResource(R.drawable.ic_attach_file);
            docIcon.setColorFilter(ContextCompat.getColor(this, R.color.colorPrimary));
            fileBox.addView(docIcon, new LinearLayout.LayoutParams(dp(44), dp(44)));

            TextView fileTitle = new TextView(this);
            fileTitle.setText(resultName);
            fileTitle.setTextSize(15);
            fileTitle.setTypeface(null, android.graphics.Typeface.BOLD);
            fileTitle.setTextColor(ContextCompat.getColor(this, R.color.textPrimary));
            fileTitle.setPadding(0, dp(12), 0, dp(4));
            fileBox.addView(fileTitle);

            TextView fileSub = new TextView(this);
            fileSub.setText("Gunakan tombol di bawah untuk membuka atau mengunduh berkas");
            fileSub.setTextSize(13);
            fileSub.setTextColor(ContextCompat.getColor(this, R.color.textMuted));
            fileBox.addView(fileSub);

            root.addView(fileCard, margin(4, 0, 0, 16));
        }

        TextView download = button("Unduh Berkas ke Perangkat", true);
        download.setOnClickListener(v -> downloadOrOpen());
        root.addView(download, margin(0, 0, 0, 12));

        TextView open = button("Buka Berkas", false);
        open.setOnClickListener(v -> FileBase64Util.openFile(this, resultUrl, resultBase64, resultName, resultMime));
        root.addView(open);
    }

    private void markPaid() {
        if (orderId.isEmpty()) {
            Toast.makeText(this, "Data pesanan tidak ditemukan", Toast.LENGTH_SHORT).show();
            return;
        }
        Map<String, Object> m = new HashMap<>();
        m.put("resultPaymentPaid", true);
        m.put("resultPaymentNominal", remainingPayment);
        m.put("resultPaymentAt", FieldValue.serverTimestamp());
        m.put("paymentStatus", "LUNAS");
        db.collection("orders").document(orderId).update(m).addOnSuccessListener(v -> {
            Toast.makeText(this, "Pembayaran berhasil diverifikasi", Toast.LENGTH_SHORT).show();
            resultPaid = true;
            root.removeAllViews();
            render();
        }).addOnFailureListener(e -> Toast.makeText(this, "Gagal memperbarui status pembayaran: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void loadImage(ImageView img) {
        if (!resultBase64.isEmpty()) {
            try {
                byte[] bytes = android.util.Base64.decode(resultBase64, android.util.Base64.DEFAULT);
                Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                img.setImageBitmap(bmp);
            } catch (Exception e) {
                img.setImageResource(android.R.drawable.ic_menu_report_image);
            }
            return;
        }
        if (resultUrl.isEmpty()) {
            img.setImageResource(android.R.drawable.ic_menu_report_image);
            return;
        }
        ExecutorService ex = Executors.newSingleThreadExecutor();
        ex.execute(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(resultUrl).openConnection();
                c.connect();
                InputStream is = c.getInputStream();
                Bitmap bmp = BitmapFactory.decodeStream(is);
                runOnUiThread(() -> img.setImageBitmap(bmp));
            } catch (Exception e) {
                runOnUiThread(() -> img.setImageResource(android.R.drawable.ic_menu_report_image));
            }
        });
    }

    private void downloadOrOpen() {
        if (resultUrl == null || resultUrl.isEmpty()) {
            FileBase64Util.openFile(this, resultUrl, resultBase64, resultName, resultMime);
            return;
        }
        try {
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(resultUrl));
            req.setTitle(resultName);
            req.setDescription("Mengunduh hasil pengerjaan KuEditin");
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, resultName);
            DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm != null) dm.enqueue(req);
            Toast.makeText(this, "Berkas sedang diunduh ke folder Download", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Membuka berkas...", Toast.LENGTH_SHORT).show();
            FileBase64Util.openFile(this, resultUrl, resultBase64, resultName, resultMime);
        }
    }

    private boolean isImage() {
        String s = (resultMime + " " + resultName + " " + resultUrl).toLowerCase(Locale.ROOT);
        return s.contains("image") || s.endsWith(".jpg") || s.endsWith(".jpeg") || s.endsWith(".png") || s.contains(".webp");
    }

    private boolean isVideo() {
        String s = (resultMime + " " + resultName + " " + resultUrl).toLowerCase(Locale.ROOT);
        return s.contains("video") || s.contains(".mp4") || s.contains(".mov") || s.contains(".mkv") || s.contains(".webm");
    }

    private Bitmap makeQr(String value) {
        try {
            int size = 720;
            BitMatrix matrix = new MultiFormatWriter().encode(value, BarcodeFormat.QR_CODE, size, size);
            Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565);
            for (int x = 0; x < size; x++) {
                for (int y = 0; y < size; y++) bmp.setPixel(x, y, matrix.get(x, y) ? Color.BLACK : Color.WHITE);
            }
            return bmp;
        } catch (Exception e) {
            Bitmap bmp = Bitmap.createBitmap(360, 360, Bitmap.Config.RGB_565);
            bmp.eraseColor(Color.WHITE);
            return bmp;
        }
    }

    private MaterialCardView card() {
        MaterialCardView l = new MaterialCardView(this);
        l.setCardBackgroundColor(ContextCompat.getColor(this, R.color.cardSurface));
        l.setRadius(dp(18));
        l.setCardElevation(dp(1));
        l.setStrokeColor(ContextCompat.getColor(this, R.color.borderLight));
        l.setStrokeWidth(dp(1));
        return l;
    }

    private TextView button(String s, boolean isPrimary) {
        TextView tv = new TextView(this);
        tv.setText(s);
        tv.setTextSize(15);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        tv.setTextColor(isPrimary ? Color.WHITE : ContextCompat.getColor(this, R.color.colorPrimary));
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(16), dp(14), dp(16), dp(14));
        tv.setBackgroundResource(isPrimary ? R.drawable.bg_btn : R.drawable.bg_chip);
        return tv;
    }

    private LinearLayout.LayoutParams margin(int top, int left, int right, int bottom) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(dp(left), dp(top), dp(right), dp(bottom));
        return p;
    }

    private String rupiah(long v) { return NumberFormat.getCurrencyInstance(new Locale("in", "ID")).format(v).replace(",00", ""); }
    private String safe(String s) { return s == null ? "" : s; }
    private String safe(String s, String f) { return s == null || s.trim().isEmpty() ? f : s; }
    private int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
}
