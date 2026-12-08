package com.example.mediamatch;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.LruCache;
import android.widget.ImageView;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ImageLoader {
    private static final int DEFAULT_MAX_DIM_PX = 420;
    private static final int FULL_MAX_DIM_PX = 1080;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(4);
    private static final LruCache<String, Bitmap> MEMORY_CACHE;
    private static final ConcurrentHashMap<String, List<WeakReference<ImageView>>> IN_FLIGHT = new ConcurrentHashMap<>();
    private static volatile File diskCacheDir;

    static {
        int maxKb = (int) (Runtime.getRuntime().maxMemory() / 1024L);
        int cacheKb = Math.max(8192, maxKb / 6);
        MEMORY_CACHE = new LruCache<String, Bitmap>(cacheKb) {
            @Override
            protected int sizeOf(String key, Bitmap value) {
                return value.getByteCount() / 1024;
            }
        };
    }

    private static String fastKey(String s, int maxDimPx) {
        int len = s.length();
        if (len <= 128) return maxDimPx + ":" + s.trim();
        return maxDimPx + ":" + len + ":" + s.substring(0, 48) + ":" + s.substring(len - 48);
    }

    public static void load(ImageView view, String source) {
        load(view, source, DEFAULT_MAX_DIM_PX);
    }

    public static void loadFull(ImageView view, String source) {
        load(view, source, FULL_MAX_DIM_PX);
    }

    public static void load(ImageView view, String source, int maxDimPx) {
        if (view == null || source == null || source.trim().isEmpty()) return;

        final String trimmed = source.trim();
        final String key = fastKey(trimmed, maxDimPx);
        view.setTag(key);

        Bitmap cached = MEMORY_CACHE.get(key);
        if (cached != null && !cached.isRecycled()) {
            view.setImageBitmap(cached);
            return;
        }

        ensureDiskCacheDir(view.getContext());

        List<WeakReference<ImageView>> waiters = IN_FLIGHT.get(key);
        if (waiters != null) {
            synchronized (waiters) {
                if (IN_FLIGHT.containsKey(key)) {
                    waiters.add(new WeakReference<>(view));
                    return;
                }
            }
        }

        List<WeakReference<ImageView>> newWaiters = new ArrayList<>();
        newWaiters.add(new WeakReference<>(view));
        List<WeakReference<ImageView>> prev = IN_FLIGHT.putIfAbsent(key, newWaiters);
        if (prev != null) {
            synchronized (prev) {
                prev.add(new WeakReference<>(view));
            }
            return;
        }

        EXECUTOR.execute(() -> {
            Bitmap bitmap = decodeSource(trimmed, maxDimPx);
            if (bitmap != null) {
                MEMORY_CACHE.put(key, bitmap);
            }
            List<WeakReference<ImageView>> targets = IN_FLIGHT.remove(key);
            if (bitmap == null || targets == null) return;
            MAIN.post(() -> {
                synchronized (targets) {
                    for (WeakReference<ImageView> ref : targets) {
                        ImageView target = ref.get();
                        if (target != null && key.equals(target.getTag())) {
                            target.setImageBitmap(bitmap);
                        }
                    }
                }
            });
        });
    }

    private static void ensureDiskCacheDir(Context ctx) {
        if (diskCacheDir != null || ctx == null) return;
        File dir = new File(ctx.getApplicationContext().getCacheDir(), "kueditin_img_cache");
        if (!dir.exists()) dir.mkdirs();
        diskCacheDir = dir;
    }

    private static Bitmap decodeSource(String value, int maxDimPx) {
        if (!value.startsWith("http://") && !value.startsWith("https://")) {
            try {
                String base64 = value;
                if (base64.startsWith("data:image")) {
                    int commaIndex = base64.indexOf(',');
                    if (commaIndex >= 0) base64 = base64.substring(commaIndex + 1);
                }
                byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
                return decodeSampledBytes(bytes, maxDimPx);
            } catch (Exception ignored) {
                return null;
            }
        }

        byte[] diskBytes = readFromDisk(value);
        if (diskBytes != null) {
            Bitmap fromDisk = decodeSampledBytes(diskBytes, maxDimPx);
            if (fromDisk != null) return fromDisk;
        }

        HttpURLConnection conn = null;
        try {
            URL u = new URL(value);
            conn = (HttpURLConnection) u.openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(12000);
            conn.setUseCaches(true);
            conn.connect();
            try (InputStream input = conn.getInputStream();
                 ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
                byte[] chunk = new byte[8192];
                int read;
                while ((read = input.read(chunk)) != -1) {
                    buffer.write(chunk, 0, read);
                }
                byte[] bytes = buffer.toByteArray();
                writeToDisk(value, bytes);
                return decodeSampledBytes(bytes, maxDimPx);
            }
        } catch (Exception ignored) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static byte[] readFromDisk(String url) {
        File dir = diskCacheDir;
        if (dir == null) return null;
        File f = new File(dir, hashUrl(url));
        if (!f.exists() || f.length() == 0) return null;
        try (FileInputStream fis = new FileInputStream(f);
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = fis.read(buf)) != -1) bos.write(buf, 0, n);
            return bos.toByteArray();
        } catch (Exception ignored) {
            return null;
        }
    }

    private static void writeToDisk(String url, byte[] bytes) {
        File dir = diskCacheDir;
        if (dir == null || bytes == null || bytes.length == 0 || bytes.length > 4 * 1024 * 1024) return;
        File f = new File(dir, hashUrl(url));
        try (FileOutputStream fos = new FileOutputStream(f)) {
            fos.write(bytes);
        } catch (Exception ignored) {}
    }

    private static String hashUrl(String url) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(url.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return String.valueOf(url.hashCode());
        }
    }

    private static Bitmap decodeSampledBytes(byte[] bytes, int maxDimPx) {
        if (bytes == null || bytes.length == 0) return null;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opts);
        int sampleSize = 1;
        int halfW = opts.outWidth / 2;
        int halfH = opts.outHeight / 2;
        while (halfW / sampleSize >= maxDimPx && halfH / sampleSize >= maxDimPx) {
            sampleSize *= 2;
        }
        opts.inJustDecodeBounds = false;
        opts.inSampleSize = sampleSize;
        if ("image/jpeg".equalsIgnoreCase(opts.outMimeType)) {
            opts.inPreferredConfig = Bitmap.Config.RGB_565;
        } else {
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opts);
    }
}
