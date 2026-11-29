package com.example.mediamatch;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.LruCache;
import android.widget.ImageView;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ImageLoader {
    private static final int MAX_DIMENSION_PX = 360;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(4);
    private static final LruCache<String, Bitmap> MEMORY_CACHE;

    static {
        int maxKb = (int) (Runtime.getRuntime().maxMemory() / 1024L);
        int cacheKb = Math.max(6144, maxKb / 6);
        MEMORY_CACHE = new LruCache<String, Bitmap>(cacheKb) {
            @Override
            protected int sizeOf(String key, Bitmap value) {
                return value.getByteCount() / 1024;
            }
        };
    }

    private static String fastKey(String s) {
        int len = s.length();
        if (len <= 128) return s.trim();
        return len + ":" + s.substring(0, 48) + ":" + s.substring(len - 48);
    }

    public static void load(ImageView view, String source) {
        if (view == null || source == null || source.isEmpty()) return;

        final String key = fastKey(source);
        view.setTag(key);

        Bitmap cached = MEMORY_CACHE.get(key);
        if (cached != null && !cached.isRecycled()) {
            view.setImageBitmap(cached);
            return;
        }

        EXECUTOR.execute(() -> {
            Bitmap bitmap = decodeSource(source.trim());
            if (bitmap == null) return;
            MEMORY_CACHE.put(key, bitmap);
            MAIN.post(() -> {
                if (key.equals(view.getTag())) {
                    view.setImageBitmap(bitmap);
                }
            });
        });
    }

    private static Bitmap decodeSource(String value) {
        if (!value.startsWith("http://") && !value.startsWith("https://")) {
            try {
                String base64 = value;
                if (base64.startsWith("data:image")) {
                    int commaIndex = base64.indexOf(',');
                    if (commaIndex >= 0) base64 = base64.substring(commaIndex + 1);
                }
                byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
                return decodeSampledBytes(bytes);
            } catch (Exception ignored) {
                return null;
            }
        }

        HttpURLConnection conn = null;
        try {
            URL u = new URL(value);
            conn = (HttpURLConnection) u.openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            conn.setUseCaches(true);
            conn.connect();
            try (InputStream input = conn.getInputStream();
                 ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
                byte[] chunk = new byte[8192];
                int read;
                while ((read = input.read(chunk)) != -1) {
                    buffer.write(chunk, 0, read);
                }
                return decodeSampledBytes(buffer.toByteArray());
            }
        } catch (Exception ignored) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static Bitmap decodeSampledBytes(byte[] bytes) {
        if (bytes == null || bytes.length == 0) return null;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opts);
        int sampleSize = 1;
        int halfW = opts.outWidth / 2;
        int halfH = opts.outHeight / 2;
        while (halfW / sampleSize >= MAX_DIMENSION_PX && halfH / sampleSize >= MAX_DIMENSION_PX) {
            sampleSize *= 2;
        }
        opts.inJustDecodeBounds = false;
        opts.inSampleSize = sampleSize;
        opts.inPreferredConfig = Bitmap.Config.RGB_565;
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opts);
    }
}
