package com.example.mediamatch;

import android.annotation.SuppressLint;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class UserGuideActivity extends AppCompatActivity {

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.applyTheme(this);
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        root.setBackgroundColor(getResources().getColor(R.color.colorBackground));

        // Top App Bar
        RelativeLayout header = new RelativeLayout(this);
        header.setBackgroundColor(getResources().getColor(R.color.colorSurface));
        header.setPadding(dp(12), 0, dp(14), 0);
        root.addView(header, new LinearLayout.LayoutParams(-1, dp(58)));

        ImageView btnBack = new ImageView(this);
        btnBack.setImageResource(R.drawable.ic_back_ios);
        btnBack.setColorFilter(getResources().getColor(R.color.textPrimary));
        btnBack.setPadding(dp(10), dp(10), dp(10), dp(10));
        btnBack.setClickable(true);
        btnBack.setFocusable(true);
        RelativeLayout.LayoutParams backLp = new RelativeLayout.LayoutParams(dp(40), dp(40));
        backLp.addRule(RelativeLayout.CENTER_VERTICAL);
        backLp.addRule(RelativeLayout.ALIGN_PARENT_START);
        btnBack.setOnClickListener(v -> finish());
        header.addView(btnBack, backLp);

        TextView title = new TextView(this);
        title.setText(getString(R.string.profile_opt_guide_title));
        title.setTextSize(16.5f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(getResources().getColor(R.color.textPrimary));
        title.setGravity(Gravity.CENTER);
        RelativeLayout.LayoutParams titleLp = new RelativeLayout.LayoutParams(-2, -2);
        titleLp.addRule(RelativeLayout.CENTER_IN_PARENT);
        header.addView(title, titleLp);

        View divider = new View(this);
        divider.setBackgroundColor(getResources().getColor(R.color.borderLight));
        root.addView(divider, new LinearLayout.LayoutParams(-1, dp(1)));

        // WebView displaying the responsive 3-language web guide
        WebView webView = new WebView(this);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        webView.setWebViewClient(new WebViewClient());
        root.addView(webView, new LinearLayout.LayoutParams(-1, 0, 1f));

        setContentView(root);

        String lang = LocaleUtil.getLanguage(this);
        boolean isNight = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        String theme = isNight ? "dark" : "light";

        webView.loadUrl("file:///android_asset/guide.html?lang=" + lang + "&theme=" + theme);
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }
}

