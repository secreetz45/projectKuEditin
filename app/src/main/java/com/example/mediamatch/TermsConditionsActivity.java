package com.example.mediamatch;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class TermsConditionsActivity extends AppCompatActivity {
    private TextView tabClient, tabEditor, tabGeneral;
    private LinearLayout termsContentBox;
    private String activeTab = "client";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_terms_conditions);

        View btnBack = findViewById(R.id.btn_back);
        if (btnBack != null) btnBack.setOnClickListener(v -> finish());

        View btnAccept = findViewById(R.id.btn_accept_terms);
        if (btnAccept != null) btnAccept.setOnClickListener(v -> finish());

        tabClient = findViewById(R.id.tab_client_terms);
        tabEditor = findViewById(R.id.tab_editor_terms);
        tabGeneral = findViewById(R.id.tab_general_terms);
        termsContentBox = findViewById(R.id.terms_content_box);

        if (tabClient != null) tabClient.setOnClickListener(v -> switchTab("client"));
        if (tabEditor != null) tabEditor.setOnClickListener(v -> switchTab("editor"));
        if (tabGeneral != null) tabGeneral.setOnClickListener(v -> switchTab("general"));

        renderTerms();
    }

    private void switchTab(String tab) {
        activeTab = tab;
        updateTabStyle();
        renderTerms();
    }

    private void updateTabStyle() {
        setTabStyle(tabClient, "client".equals(activeTab));
        setTabStyle(tabEditor, "editor".equals(activeTab));
        setTabStyle(tabGeneral, "general".equals(activeTab));
    }

    private void setTabStyle(TextView tab, boolean active) {
        if (tab == null) return;
        tab.setBackgroundResource(active ? R.drawable.bg_btn : R.drawable.bg_chip);
        tab.setTextColor(active ? Color.WHITE : getResources().getColor(R.color.textMuted));
        tab.setTypeface(null, active ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
    }

    private void renderTerms() {
        if (termsContentBox == null) return;
        termsContentBox.removeAllViews();

        if ("client".equals(activeTab)) {
            addSection(getString(R.string.terms_c_t1), getString(R.string.terms_c_d1));
            addSection(getString(R.string.terms_c_t2), getString(R.string.terms_c_d2));
            addSection(getString(R.string.terms_c_t3), getString(R.string.terms_c_d3));
            addSection(getString(R.string.terms_c_t4), getString(R.string.terms_c_d4));
        } else if ("editor".equals(activeTab)) {
            addSection(getString(R.string.terms_e_t1), getString(R.string.terms_e_d1));
            addSection(getString(R.string.terms_e_t2), getString(R.string.terms_e_d2));
            addSection(getString(R.string.terms_e_t3), getString(R.string.terms_e_d3));
            addSection(getString(R.string.terms_e_t4), getString(R.string.terms_e_d4));
        } else {
            addSection(getString(R.string.terms_g_t1), getString(R.string.terms_g_d1));
            addSection(getString(R.string.terms_g_t2), getString(R.string.terms_g_d2));
            addSection(getString(R.string.terms_g_t3), getString(R.string.terms_g_d3));
        }
    }

    private void addSection(String title, String description) {
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(15);
        t.setTypeface(null, android.graphics.Typeface.BOLD);
        t.setTextColor(getResources().getColor(R.color.textPrimary));

        TextView d = new TextView(this);
        d.setText(description);
        d.setTextSize(13);
        d.setTextColor(getResources().getColor(R.color.textSecondary));
        d.setLineSpacing(dp(4), 1.1f);
        d.setPadding(0, dp(4), 0, dp(16));

        termsContentBox.addView(t);
        termsContentBox.addView(d);
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }
}
