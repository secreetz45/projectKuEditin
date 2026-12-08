package com.example.mediamatch;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class FilterActivity extends AppCompatActivity {

    private String selectedPrice = "Semua";
    private String selectedRating = "Semua";
    private String selectedDeadline = "Semua";
    private String selectedType = "Semua";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_filter);

        Intent intent = getIntent();
        if (intent != null) {
            String p = intent.getStringExtra("current_price");
            if (p != null) selectedPrice = p;
            String r = intent.getStringExtra("current_rating");
            if (r != null) selectedRating = r;
            String d = intent.getStringExtra("current_deadline");
            if (d != null) selectedDeadline = d;
            String t = intent.getStringExtra("current_type");
            if (t != null) selectedType = t;
        }

        findViewById(R.id.btn_back_filter).setOnClickListener(v -> {
            finish();
            TransitionUtil.slideLeft(this);
        });
        findViewById(R.id.btn_reset_filter).setOnClickListener(v -> {
            resetFilters();
            Toast.makeText(this, "Filter telah direset", Toast.LENGTH_SHORT).show();
        });

        setupChips();
        restoreSelectedChips();

        findViewById(R.id.btn_apply_filter).setOnClickListener(v -> {
            Intent res = new Intent();
            res.putExtra("filter_price", selectedPrice);
            res.putExtra("filter_rating", selectedRating);
            res.putExtra("filter_deadline", selectedDeadline);
            res.putExtra("filter_type", selectedType);
            setResult(RESULT_OK, res);
            finish();
            TransitionUtil.slideLeft(this);
        });
    }

    private void setupChips() {
        setupPriceChip(R.id.f_price_all, "Semua");
        setupPriceChip(R.id.f_price_50k, "< Rp50K");
        setupPriceChip(R.id.f_price_100k, "Rp50K - Rp100K");
        setupPriceChip(R.id.f_price_200k, "> Rp200K");

        setupRatingChip(R.id.f_rating_all, "Semua");
        setupRatingChip(R.id.f_rating_45, "4.5+");
        setupRatingChip(R.id.f_rating_40, "4.0+");
        setupRatingChip(R.id.f_rating_35, "3.5+");

        setupDeadlineChip(R.id.f_deadline_all, "Semua");
        setupDeadlineChip(R.id.f_deadline_1d, "1 hari");
        setupDeadlineChip(R.id.f_deadline_23d, "2-3 hari");
        setupDeadlineChip(R.id.f_deadline_47d, "4-7 hari");

        setupTypeChip(R.id.f_type_all, "Semua");
        setupTypeChip(R.id.f_type_verified, "Terverifikasi");
        setupTypeChip(R.id.f_type_online, "Online");
    }

    private void setupPriceChip(int id, String val) {
        TextView tv = findViewById(id);
        if (tv != null) {
            tv.setOnClickListener(v -> {
                selectedPrice = val;
                updateGroupUI(new int[]{R.id.f_price_all, R.id.f_price_50k, R.id.f_price_100k, R.id.f_price_200k}, id);
            });
        }
    }

    private void setupRatingChip(int id, String val) {
        TextView tv = findViewById(id);
        if (tv != null) {
            tv.setOnClickListener(v -> {
                selectedRating = val;
                updateGroupUI(new int[]{R.id.f_rating_all, R.id.f_rating_45, R.id.f_rating_40, R.id.f_rating_35}, id);
            });
        }
    }

    private void setupDeadlineChip(int id, String val) {
        TextView tv = findViewById(id);
        if (tv != null) {
            tv.setOnClickListener(v -> {
                selectedDeadline = val;
                updateGroupUI(new int[]{R.id.f_deadline_all, R.id.f_deadline_1d, R.id.f_deadline_23d, R.id.f_deadline_47d}, id);
            });
        }
    }

    private void setupTypeChip(int id, String val) {
        TextView tv = findViewById(id);
        if (tv != null) {
            tv.setOnClickListener(v -> {
                selectedType = val;
                updateGroupUI(new int[]{R.id.f_type_all, R.id.f_type_verified, R.id.f_type_online}, id);
            });
        }
    }

    private void updateGroupUI(int[] ids, int selectedId) {
        for (int id : ids) {
            TextView tv = findViewById(id);
            if (tv != null) {
                boolean isSel = (id == selectedId);
                tv.setBackgroundResource(isSel ? R.drawable.bg_chip_selected : R.drawable.bg_chip);
                tv.setTextColor(getResources().getColor(isSel ? R.color.colorPrimary : R.color.textMuted));
                tv.setTypeface(null, isSel ? Typeface.BOLD : Typeface.NORMAL);
            }
        }
    }

    private void restoreSelectedChips() {
        int priceId = R.id.f_price_all;
        if ("< Rp50K".equalsIgnoreCase(selectedPrice)) priceId = R.id.f_price_50k;
        else if ("Rp50K - Rp100K".equalsIgnoreCase(selectedPrice)) priceId = R.id.f_price_100k;
        else if ("> Rp200K".equalsIgnoreCase(selectedPrice) || "> Rp100K".equalsIgnoreCase(selectedPrice)) priceId = R.id.f_price_200k;
        updateGroupUI(new int[]{R.id.f_price_all, R.id.f_price_50k, R.id.f_price_100k, R.id.f_price_200k}, priceId);

        int ratingId = R.id.f_rating_all;
        if (selectedRating.contains("4.5")) ratingId = R.id.f_rating_45;
        else if (selectedRating.contains("4.0")) ratingId = R.id.f_rating_40;
        else if (selectedRating.contains("3.5")) ratingId = R.id.f_rating_35;
        updateGroupUI(new int[]{R.id.f_rating_all, R.id.f_rating_45, R.id.f_rating_40, R.id.f_rating_35}, ratingId);

        int deadlineId = R.id.f_deadline_all;
        if (selectedDeadline.contains("1")) deadlineId = R.id.f_deadline_1d;
        else if (selectedDeadline.contains("2-3") || selectedDeadline.contains("2")) deadlineId = R.id.f_deadline_23d;
        else if (selectedDeadline.contains("4-7") || selectedDeadline.contains("4")) deadlineId = R.id.f_deadline_47d;
        updateGroupUI(new int[]{R.id.f_deadline_all, R.id.f_deadline_1d, R.id.f_deadline_23d, R.id.f_deadline_47d}, deadlineId);

        int typeId = R.id.f_type_all;
        if (selectedType.toLowerCase().contains("verif")) typeId = R.id.f_type_verified;
        else if (selectedType.toLowerCase().contains("online")) typeId = R.id.f_type_online;
        updateGroupUI(new int[]{R.id.f_type_all, R.id.f_type_verified, R.id.f_type_online}, typeId);
    }

    private void resetFilters() {
        selectedPrice = "Semua";
        selectedRating = "Semua";
        selectedDeadline = "Semua";
        selectedType = "Semua";
        updateGroupUI(new int[]{R.id.f_price_all, R.id.f_price_50k, R.id.f_price_100k, R.id.f_price_200k}, R.id.f_price_all);
        updateGroupUI(new int[]{R.id.f_rating_all, R.id.f_rating_45, R.id.f_rating_40, R.id.f_rating_35}, R.id.f_rating_all);
        updateGroupUI(new int[]{R.id.f_deadline_all, R.id.f_deadline_1d, R.id.f_deadline_23d, R.id.f_deadline_47d}, R.id.f_deadline_all);
        updateGroupUI(new int[]{R.id.f_type_all, R.id.f_type_verified, R.id.f_type_online}, R.id.f_type_all);
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        TransitionUtil.slideLeft(this);
    }
}

