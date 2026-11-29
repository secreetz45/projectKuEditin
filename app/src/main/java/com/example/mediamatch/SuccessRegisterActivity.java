package com.example.mediamatch;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;

public class SuccessRegisterActivity extends androidx.appcompat.app.AppCompatActivity {
    @Override
    protected void onCreate(Bundle b) {
        ThemeUtil.applyTheme(this);
        super.onCreate(b);
        FirebaseAuth.getInstance().signOut();

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(ContextCompat.getColor(this, R.color.colorBackground));
        setContentView(root);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        content.setPadding(dp(28), dp(40), dp(28), dp(40));
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER);
        root.addView(content, cp);

        MaterialCardView card = new MaterialCardView(this);
        card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.cardSurface));
        card.setRadius(dp(24));
        card.setCardElevation(dp(2));
        card.setStrokeColor(ContextCompat.getColor(this, R.color.borderLight));
        card.setStrokeWidth(dp(1));

        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setGravity(Gravity.CENTER_HORIZONTAL);
        inner.setPadding(dp(24), dp(36), dp(24), dp(32));
        card.addView(inner);

        FrameLayout badge = new FrameLayout(this);
        badge.setBackgroundResource(R.drawable.circle_soft);
        inner.addView(badge, new LinearLayout.LayoutParams(dp(96), dp(96)));

        ImageView checkIcon = new ImageView(this);
        checkIcon.setImageResource(R.drawable.ic_check_circle);
        checkIcon.setColorFilter(ContextCompat.getColor(this, R.color.colorPrimary));
        FrameLayout.LayoutParams tickP = new FrameLayout.LayoutParams(dp(56), dp(56), Gravity.CENTER);
        badge.addView(checkIcon, tickP);

        TextView title = new TextView(this);
        title.setText("Pendaftaran Akun Berhasil");
        title.setTextSize(22);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(ContextCompat.getColor(this, R.color.textPrimary));
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, -2);
        tp.setMargins(0, dp(24), 0, 0);
        inner.addView(title, tp);

        TextView sub = new TextView(this);
        sub.setText("Akun Anda telah berhasil dibuat.\nSilakan masuk untuk melanjutkan ke dashboard KuEditin.");
        sub.setTextSize(14);
        sub.setTextColor(ContextCompat.getColor(this, R.color.textSecondary));
        sub.setGravity(Gravity.CENTER);
        sub.setLineSpacing(dp(4), 1.15f);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.setMargins(0, dp(10), 0, 0);
        inner.addView(sub, sp);

        TextView btn = new TextView(this);
        btn.setText("Lanjut ke Halaman Masuk");
        btn.setTextSize(15);
        btn.setTypeface(null, android.graphics.Typeface.BOLD);
        btn.setTextColor(Color.WHITE);
        btn.setGravity(Gravity.CENTER);
        btn.setBackgroundResource(R.drawable.bg_btn);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, dp(50));
        bp.setMargins(0, dp(28), 0, 0);
        inner.addView(btn, bp);

        btn.setOnClickListener(v -> {
            Intent i = new Intent(this, MainActivity.class);
            i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
        });

        content.addView(card, new LinearLayout.LayoutParams(-1, -2));
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }
}
