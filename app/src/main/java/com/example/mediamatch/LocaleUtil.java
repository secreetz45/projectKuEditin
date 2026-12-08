package com.example.mediamatch;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

public class LocaleUtil {
    public static final String LANG_ID = "id";
    public static final String LANG_EN = "en";
    public static final String LANG_MS = "ms";

    private static final String PREF_NAME = "app_settings";
    private static final String KEY_LANG = "app_language";

    public static String getLanguage(Context context) {
        if (context == null) return LANG_ID;
        SharedPreferences pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String saved = pref.getString(KEY_LANG, LANG_ID);
        if (LANG_EN.equalsIgnoreCase(saved)) return LANG_EN;
        if (LANG_MS.equalsIgnoreCase(saved)) return LANG_MS;
        return LANG_ID;
    }

    public static void applySavedLocale(Context context) {
        if (context == null) return;
        String lang = getLanguage(context);
        LocaleListCompat desired = LocaleListCompat.forLanguageTags(lang);
        LocaleListCompat current = AppCompatDelegate.getApplicationLocales();
        if (current.isEmpty() || !desired.toLanguageTags().equalsIgnoreCase(current.toLanguageTags())) {
            AppCompatDelegate.setApplicationLocales(desired);
        }
    }

    public static void setLanguage(Context context, String langCode) {
        if (context == null) return;
        String normalized = LANG_ID;
        if (LANG_EN.equalsIgnoreCase(langCode)) normalized = LANG_EN;
        else if (LANG_MS.equalsIgnoreCase(langCode)) normalized = LANG_MS;

        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LANG, normalized)
                .apply();

        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(normalized));
    }

    /** Ensures an already-created Activity matches the saved locale when returning via back stack. */
    public static boolean syncLocaleOnResume(android.app.Activity activity) {
        if (activity == null || activity.isFinishing()) return false;
        String desired = getLanguage(activity);
        java.util.Locale current = activity.getResources().getConfiguration().getLocales().get(0);
        String currentLang = current != null ? current.getLanguage() : LANG_ID;
        if ("in".equalsIgnoreCase(currentLang)) currentLang = LANG_ID;
        if (!desired.equalsIgnoreCase(currentLang)) {
            applySavedLocale(activity);
            activity.recreate();
            return true;
        }
        return false;
    }

    public static String getLanguageDisplayName(Context context) {
        String lang = getLanguage(context);
        if (LANG_EN.equals(lang)) return "English";
        if (LANG_MS.equals(lang)) return "Bahasa Melayu";
        return "Bahasa Indonesia";
    }

    public static String localizeOrderStatus(Context context, String rawStatus) {
        if (context == null) return rawStatus == null ? "" : rawStatus;
        String v = rawStatus == null ? "" : rawStatus.toLowerCase(java.util.Locale.ROOT);
        if (v.contains("selesai") || v.contains("done") || v.contains("completed")) {
            return context.getString(R.string.order_status_done);
        }
        if (v.contains("batal") || v.contains("cancel")) {
            return context.getString(R.string.order_status_cancelled);
        }
        if (v.contains("revisi") || v.contains("revision")) {
            return context.getString(R.string.order_status_revision);
        }
        if (v.contains("review") || v.contains("semak")) {
            return context.getString(R.string.order_status_review);
        }
        if (v.contains("menunggu") || v.contains("konfirmasi") || v.contains("pending")) {
            return context.getString(R.string.order_status_waiting);
        }
        return context.getString(R.string.order_status_in_progress);
    }
}

