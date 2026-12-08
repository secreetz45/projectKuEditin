package com.example.mediamatch;

import androidx.appcompat.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.card.MaterialCardView;

public class SettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle b) {
        ThemeUtil.applyTheme(this);
        super.onCreate(b);
        setContentView(R.layout.activity_settings);

        LinearLayout content = findViewById(R.id.settings_content);

        ImageView btnBack = findViewById(R.id.btn_back);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        if (content != null) {
            content.addView(section(getString(R.string.settings_sec_security)));
            rowIcon(content, R.drawable.ic_setting_security,
                    getString(R.string.settings_change_pass),
                    getString(R.string.settings_change_pass_sub), () -> {
                        startActivity(new Intent(this, ChangePasswordActivity.class));
                        TransitionUtil.slideRight(this);
                    });

            content.addView(section(getString(R.string.settings_sec_display)));

            String themeSub = ThemeUtil.getThemeName(this);
            rowIcon(content, R.drawable.ic_setting_theme,
                    getString(R.string.settings_theme_title),
                    themeSub, this::showThemeDialog);

            String langSub = LocaleUtil.getLanguageDisplayName(this);
            rowIcon(content, R.drawable.ic_setting_language,
                    getString(R.string.settings_lang_title),
                    langSub, this::showLanguageDialog);

            if (!NavUtil.isEditor(this)) {
                int currentCols = getSharedPreferences("app_settings", MODE_PRIVATE).getInt("feed_grid_mode", 2);
                String modeSub = currentCols == 1
                        ? getString(R.string.settings_feed_list)
                        : getString(R.string.settings_feed_grid);
                rowIcon(content, R.drawable.ic_setting_layout,
                        getString(R.string.settings_feed_title),
                        modeSub, this::showFeedModeDialog);
            }

            content.addView(section(getString(R.string.settings_sec_finance)));
            rowIcon(content, R.drawable.ic_setting_withdrawal,
                    getString(R.string.settings_withdraw_title),
                    getString(R.string.settings_withdraw_sub), () -> {
                        startActivity(new Intent(this, WithdrawalActivity.class));
                        TransitionUtil.slideRight(this);
                    });

            content.addView(section(getString(R.string.settings_sec_app)));
            rowIcon(content, R.drawable.ic_setting_about,
                    getString(R.string.settings_about_title),
                    getString(R.string.settings_about_sub), () -> {
                        showInfo(getString(R.string.settings_about_title), getString(R.string.settings_about_msg));
                    });

            rowIcon(content, R.drawable.ic_setting_logout,
                    getString(R.string.logout),
                    getString(R.string.settings_logout_sub), this::confirmLogout);
        }
    }

    private void showLanguageDialog() {
        String current = LocaleUtil.getLanguage(this);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22), dp(22), dp(22), dp(22));
        box.setBackgroundColor(getResources().getColor(R.color.cardSurface));

        TextView title = new TextView(this);
        title.setText(getString(R.string.settings_lang_dialog_title));
        title.setTextSize(18);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(getResources().getColor(R.color.textPrimary));
        box.addView(title);

        TextView sub = new TextView(this);
        sub.setText(getString(R.string.settings_lang_dialog_sub));
        sub.setTextSize(12);
        sub.setTextColor(getResources().getColor(R.color.textMuted));
        sub.setPadding(0, dp(4), 0, dp(16));
        box.addView(sub);

        AlertDialog[] dialogHolder = new AlertDialog[1];

        addSpacedCard(box, createSelectionCard(0, "Bahasa Indonesia", "Indonesia (Default)", LocaleUtil.LANG_ID.equals(current), () -> {
            selectLanguage(LocaleUtil.LANG_ID, "Bahasa Indonesia", dialogHolder[0]);
        }));

        addSpacedCard(box, createSelectionCard(0, "English", "International English", LocaleUtil.LANG_EN.equals(current), () -> {
            selectLanguage(LocaleUtil.LANG_EN, "English", dialogHolder[0]);
        }));

        addSpacedCard(box, createSelectionCard(0, "Bahasa Melayu", "Malaysia / Melayu", LocaleUtil.LANG_MS.equals(current), () -> {
            selectLanguage(LocaleUtil.LANG_MS, "Bahasa Melayu", dialogHolder[0]);
        }));

        dialogHolder[0] = new AlertDialog.Builder(this)
                .setView(box)
                .setNegativeButton(getString(R.string.common_cancel), null)
                .create();

        dialogHolder[0].show();
    }

    private void selectLanguage(String langCode, String displayName, AlertDialog dialog) {
        if (dialog != null) dialog.dismiss();
        LocaleUtil.setLanguage(this, langCode);
        Toast.makeText(this, getString(R.string.settings_lang_changed, displayName), Toast.LENGTH_SHORT).show();
        androidx.core.app.ActivityCompat.recreate(this);
    }

    private void showThemeDialog() {
        String current = getSharedPreferences("app_settings", MODE_PRIVATE).getString("theme_mode", "light");

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22), dp(22), dp(22), dp(22));
        box.setBackgroundColor(getResources().getColor(R.color.cardSurface));

        TextView title = new TextView(this);
        title.setText(getString(R.string.theme_dialog_title));
        title.setTextSize(18);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(getResources().getColor(R.color.textPrimary));
        title.setPadding(0, 0, 0, dp(16));
        box.addView(title);

        AlertDialog[] dialogHolder = new AlertDialog[1];

        addSpacedCard(box, createSelectionCard(0, getString(R.string.theme_light), "", "light".equalsIgnoreCase(current), () -> {
            ThemeUtil.setTheme(this, "light");
            Toast.makeText(this, getString(R.string.theme_changed_light), Toast.LENGTH_SHORT).show();
            if (dialogHolder[0] != null) dialogHolder[0].dismiss();
            androidx.core.app.ActivityCompat.recreate(this);
        }));

        addSpacedCard(box, createSelectionCard(0, getString(R.string.theme_dark), "", "dark".equalsIgnoreCase(current), () -> {
            ThemeUtil.setTheme(this, "dark");
            Toast.makeText(this, getString(R.string.theme_changed_dark), Toast.LENGTH_SHORT).show();
            if (dialogHolder[0] != null) dialogHolder[0].dismiss();
            androidx.core.app.ActivityCompat.recreate(this);
        }));

        addSpacedCard(box, createSelectionCard(0, getString(R.string.theme_system), "", "system".equalsIgnoreCase(current), () -> {
            ThemeUtil.setTheme(this, "system");
            Toast.makeText(this, getString(R.string.theme_changed_system), Toast.LENGTH_SHORT).show();
            if (dialogHolder[0] != null) dialogHolder[0].dismiss();
            androidx.core.app.ActivityCompat.recreate(this);
        }));

        dialogHolder[0] = new AlertDialog.Builder(this)
                .setView(box)
                .setNegativeButton(getString(R.string.common_cancel), null)
                .create();

        dialogHolder[0].show();
    }

    private void showFeedModeDialog() {
        int currentCols = getSharedPreferences("app_settings", MODE_PRIVATE).getInt("feed_grid_mode", 2);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22), dp(22), dp(22), dp(22));
        box.setBackgroundColor(getResources().getColor(R.color.cardSurface));

        TextView title = new TextView(this);
        title.setText(getString(R.string.settings_feed_dialog_title));
        title.setTextSize(18);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(getResources().getColor(R.color.textPrimary));
        box.addView(title);

        TextView sub = new TextView(this);
        sub.setText(getString(R.string.settings_feed_dialog_sub));
        sub.setTextSize(12);
        sub.setTextColor(getResources().getColor(R.color.textMuted));
        sub.setPadding(0, dp(4), 0, dp(16));
        box.addView(sub);

        AlertDialog[] dialogHolder = new AlertDialog[1];

        addSpacedCard(box, createSelectionCard(R.drawable.ic_layout_grid,
                getString(R.string.settings_feed_grid),
                getString(R.string.settings_feed_grid_sub), currentCols == 2, () -> {
                    getSharedPreferences("app_settings", MODE_PRIVATE).edit().putInt("feed_grid_mode", 2).apply();
                    Toast.makeText(this, getString(R.string.settings_feed_grid_toast), Toast.LENGTH_SHORT).show();
                    if (dialogHolder[0] != null) dialogHolder[0].dismiss();
                    recreate();
                }));

        addSpacedCard(box, createSelectionCard(R.drawable.ic_layout_list,
                getString(R.string.settings_feed_list),
                getString(R.string.settings_feed_list_sub), currentCols == 1, () -> {
                    getSharedPreferences("app_settings", MODE_PRIVATE).edit().putInt("feed_grid_mode", 1).apply();
                    Toast.makeText(this, getString(R.string.settings_feed_list_toast), Toast.LENGTH_SHORT).show();
                    if (dialogHolder[0] != null) dialogHolder[0].dismiss();
                    recreate();
                }));

        dialogHolder[0] = new AlertDialog.Builder(this)
                .setView(box)
                .setNegativeButton(getString(R.string.common_cancel), null)
                .create();

        dialogHolder[0].show();
    }

    private void addSpacedCard(LinearLayout parent, View card) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(10);
        parent.addView(card, lp);
    }

    private View createSelectionCard(int iconRes, String titleText, String subtitleText, boolean selected, Runnable onSelect) {
        MaterialCardView card = new MaterialCardView(this);
        card.setRadius(dp(16));
        card.setCardElevation(dp(selected ? 3 : 1));
        card.setStrokeColor(selected ? getResources().getColor(R.color.colorPrimary) : getResources().getColor(R.color.borderLight));
        card.setStrokeWidth(dp(selected ? 2 : 1));
        card.setCardBackgroundColor(selected ? getResources().getColor(R.color.bg_soft_blue) : getResources().getColor(R.color.cardSurface));
        card.setClickable(true);
        card.setFocusable(true);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.addView(row);

        if (iconRes != 0) {
            android.widget.FrameLayout iconWrap = new android.widget.FrameLayout(this);
            iconWrap.setBackgroundResource(R.drawable.circle_soft);
            LinearLayout.LayoutParams iconWrapLp = new LinearLayout.LayoutParams(dp(36), dp(36));
            iconWrapLp.setMargins(0, 0, dp(12), 0);
            row.addView(iconWrap, iconWrapLp);

            ImageView iv = new ImageView(this);
            iv.setImageResource(iconRes);
            iv.setColorFilter(getResources().getColor(selected ? R.color.colorPrimary : R.color.textPrimary));
            android.widget.FrameLayout.LayoutParams ivLp = new android.widget.FrameLayout.LayoutParams(dp(18), dp(18));
            ivLp.gravity = Gravity.CENTER;
            iconWrap.addView(iv, ivLp);
        }

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, -2, 1);
        row.addView(texts, tlp);

        TextView t = new TextView(this);
        t.setText(titleText);
        t.setTextSize(14);
        t.setTypeface(null, android.graphics.Typeface.BOLD);
        t.setTextColor(selected ? getResources().getColor(R.color.colorPrimary) : getResources().getColor(R.color.textPrimary));
        texts.addView(t);

        if (subtitleText != null && !subtitleText.trim().isEmpty()) {
            TextView sub = new TextView(this);
            sub.setText(subtitleText);
            sub.setTextSize(12);
            sub.setTextColor(selected ? getResources().getColor(R.color.colorPrimary) : getResources().getColor(R.color.textMuted));
            sub.setPadding(0, dp(2), 0, 0);
            texts.addView(sub);
        }

        TextView radioDot = new TextView(this);
        radioDot.setText(selected ? "●" : "○");
        radioDot.setTextSize(18);
        radioDot.setTextColor(selected ? getResources().getColor(R.color.colorPrimary) : getResources().getColor(R.color.textMuted));
        row.addView(radioDot);

        card.setOnClickListener(v -> onSelect.run());
        return card;
    }

    private void rowIcon(LinearLayout parent, int iconRes, String title, String subtitle, Runnable action) {
        MaterialCardView card = new MaterialCardView(this);
        card.setCardBackgroundColor(getResources().getColor(R.color.cardSurface));
        card.setRadius(dp(18));
        card.setCardElevation(dp(3));
        card.setStrokeColor(getResources().getColor(R.color.borderLight));
        card.setStrokeWidth(dp(1));
        card.setClickable(true);
        card.setFocusable(true);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 0, 0, dp(12));
        card.setLayoutParams(lp);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.addView(row);

        boolean isLogout = iconRes == R.drawable.ic_setting_logout;

        if (iconRes != 0) {
            android.widget.FrameLayout iconWrap = new android.widget.FrameLayout(this);
            iconWrap.setBackgroundResource(R.drawable.circle_soft);
            LinearLayout.LayoutParams iconWrapLp = new LinearLayout.LayoutParams(dp(42), dp(42));
            iconWrapLp.setMargins(0, 0, dp(14), 0);
            row.addView(iconWrap, iconWrapLp);

            ImageView iv = new ImageView(this);
            iv.setImageResource(iconRes);
            int iconColor = isLogout ? Color.parseColor("#EF4444") : getResources().getColor(R.color.colorPrimary);
            iv.setColorFilter(iconColor);
            android.widget.FrameLayout.LayoutParams ivLp = new android.widget.FrameLayout.LayoutParams(dp(22), dp(22));
            ivLp.gravity = Gravity.CENTER;
            iconWrap.addView(iv, ivLp);
        }

        LinearLayout txts = new LinearLayout(this);
        txts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, -2, 1);
        tlp.setMargins(0, 0, dp(8), 0);
        row.addView(txts, tlp);

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(15);
        t.setTypeface(null, android.graphics.Typeface.BOLD);
        t.setTextColor(isLogout ? Color.parseColor("#EF4444") : getResources().getColor(R.color.textPrimary));
        txts.addView(t);

        TextView sub = new TextView(this);
        sub.setText(subtitle);
        sub.setTextSize(12);
        sub.setTextColor(getResources().getColor(R.color.textMuted));
        sub.setPadding(0, dp(2), 0, 0);
        txts.addView(sub);

        TextView arrow = new TextView(this);
        arrow.setText("›");
        arrow.setTextSize(20);
        arrow.setTextColor(isLogout ? Color.parseColor("#EF4444") : getResources().getColor(R.color.hint_color));
        row.addView(arrow);

        card.setOnClickListener(v -> action.run());
        parent.addView(card);
    }

    private TextView section(String title) {
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(16);
        t.setTypeface(null, android.graphics.Typeface.BOLD);
        t.setTextColor(getResources().getColor(R.color.textPrimary));
        t.setPadding(dp(4), dp(16), 0, dp(10));
        return t;
    }

    private void showInfo(String title, String msg) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(msg)
                .setPositiveButton(getString(R.string.common_close), null)
                .show();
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
        try {
            LogoutUtil.logout(this);
        } catch (Exception e) {
            Toast.makeText(this, getString(R.string.settings_logout_done), Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        PresenceUtil.online();
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }
}
