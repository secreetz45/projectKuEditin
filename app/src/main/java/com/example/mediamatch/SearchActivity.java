package com.example.mediamatch;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SearchActivity extends AppCompatActivity {

    public static final int REQ_FILTER = 100;

    private FirebaseFirestore db;
    private final List<HomeClientActivity.EditorItem> allEditors = new ArrayList<>();

    private EditText searchInput;
    private View btnClearQuery;
    private View filterActiveDot;
    private HorizontalScrollView scrollActiveFilters;
    private LinearLayout containerActiveFilterChips;
    private LinearLayout recentContainer;
    private LinearLayout popularContainer;
    private LinearLayout resultsContainer;
    private View sectionRecent;
    private View sectionPopular;
    private TextView txtResultsHeader;

    private String selectedCategory = "Semua";
    private String filterPrice = "Semua";
    private String filterRating = "Semua";
    private String filterDeadline = "Semua";
    private String filterType = "Semua";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search);

        db = FirebaseFirestore.getInstance();

        searchInput = findViewById(R.id.input_search_query);
        btnClearQuery = findViewById(R.id.btn_clear_query);
        filterActiveDot = findViewById(R.id.filter_active_dot);
        scrollActiveFilters = findViewById(R.id.scroll_active_filters);
        containerActiveFilterChips = findViewById(R.id.container_active_filter_chips);
        recentContainer = findViewById(R.id.container_recent_items);
        popularContainer = findViewById(R.id.container_popular_tags);
        resultsContainer = findViewById(R.id.search_results_container);
        sectionRecent = findViewById(R.id.section_recent_searches);
        sectionPopular = findViewById(R.id.section_popular_searches);
        txtResultsHeader = findViewById(R.id.txt_results_header);

        findViewById(R.id.btn_back_search).setOnClickListener(v -> finish());
        findViewById(R.id.btn_filter_search).setOnClickListener(v -> {
            Intent intent = new Intent(SearchActivity.this, FilterActivity.class);
            intent.putExtra("current_price", filterPrice);
            intent.putExtra("current_rating", filterRating);
            intent.putExtra("current_deadline", filterDeadline);
            intent.putExtra("current_type", filterType);
            startActivityForResult(intent, REQ_FILTER);
            TransitionUtil.slideRight(this);
        });

        btnClearQuery.setOnClickListener(v -> {
            if (searchInput != null) {
                searchInput.setText("");
            }
        });

        View btnClearRecent = findViewById(R.id.btn_clear_recent);
        if (btnClearRecent != null) {
            btnClearRecent.setOnClickListener(v -> {
                if (recentContainer != null) recentContainer.removeAllViews();
                if (sectionRecent != null) sectionRecent.setVisibility(View.GONE);
            });
        }

        setupCategoryChips();
        setupRecentItems();
        setupPopularTags();

        final android.os.Handler searchHandler = new android.os.Handler(android.os.Looper.getMainLooper());
        final Runnable filterRunnable = this::applyFilters;
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (btnClearQuery != null) {
                    btnClearQuery.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                }
                searchHandler.removeCallbacks(filterRunnable);
                searchHandler.postDelayed(filterRunnable, 140);
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        loadEditors();
    }

    private void setupCategoryChips() {
        int[] chipIds = new int[]{R.id.chip_cat_all, R.id.chip_cat_video, R.id.chip_cat_foto, R.id.chip_cat_uiux, R.id.chip_cat_motion};
        String[] cats = new String[]{"Semua", "Video", "Foto", "UI/UX", "Motion"};
        for (int i = 0; i < chipIds.length; i++) {
            final String cat = cats[i];
            View v = findViewById(chipIds[i]);
            if (v != null) {
                v.setOnClickListener(view -> {
                    selectedCategory = cat;
                    updateCategoryChipsUI();
                    applyFilters();
                });
            }
        }
        updateCategoryChipsUI();
    }

    private void updateCategoryChipsUI() {
        int[] catIds = new int[]{R.id.chip_cat_all, R.id.chip_cat_video, R.id.chip_cat_foto, R.id.chip_cat_uiux, R.id.chip_cat_motion};
        String[] catNames = new String[]{"Semua", "Video", "Foto", "UI/UX", "Motion"};
        for (int i = 0; i < catIds.length; i++) {
            TextView tv = findViewById(catIds[i]);
            if (tv != null) {
                boolean isSel = catNames[i].equalsIgnoreCase(selectedCategory);
                tv.setBackgroundResource(isSel ? R.drawable.bg_chip_selected : R.drawable.bg_chip);
                tv.setTextColor(getResources().getColor(isSel ? R.color.colorPrimary : R.color.textSecondary));
                tv.setTypeface(null, isSel ? Typeface.BOLD : Typeface.NORMAL);
            }
        }
    }

    private void setupRecentItems() {
        if (recentContainer == null) return;
        recentContainer.removeAllViews();
        List<String> recents = Arrays.asList("edit video tiktok", "thumbnail youtube", "logo minimalis", "edit reels");
        for (String q : recents) {
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.HORIZONTAL);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(0, dp(8), 0, dp(8));
            item.setClickable(true);
            item.setFocusable(true);

            ImageView clockIcon = new ImageView(this);
            clockIcon.setImageResource(R.drawable.ic_search);
            clockIcon.setLayoutParams(new LinearLayout.LayoutParams(dp(16), dp(16)));
            clockIcon.setColorFilter(getResources().getColor(R.color.textMuted));
            item.addView(clockIcon);

            TextView tv = new TextView(this);
            tv.setText(q);
            tv.setTextColor(getResources().getColor(R.color.textPrimary));
            tv.setTextSize(13f);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
            lp.setMargins(dp(12), 0, 0, 0);
            tv.setLayoutParams(lp);
            item.addView(tv);

            item.setOnClickListener(v -> {
                if (searchInput != null) {
                    searchInput.setText(q);
                    searchInput.setSelection(q.length());
                }
            });
            recentContainer.addView(item);
        }
    }

    private void setupPopularTags() {
        if (popularContainer == null) return;
        popularContainer.removeAllViews();
        List<String> tags = Arrays.asList("Edit TikTok", "Edit Reels", "Thumbnail YouTube", "Logo & Branding", "Motion Graphic", "Desain Poster");
        for (String t : tags) {
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.HORIZONTAL);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(0, dp(8), 0, dp(8));
            item.setClickable(true);
            item.setFocusable(true);

            ImageView searchIcon = new ImageView(this);
            searchIcon.setImageResource(R.drawable.ic_search);
            searchIcon.setLayoutParams(new LinearLayout.LayoutParams(dp(16), dp(16)));
            searchIcon.setColorFilter(getResources().getColor(R.color.textMuted));
            item.addView(searchIcon);

            TextView tv = new TextView(this);
            tv.setText(t);
            tv.setTextColor(getResources().getColor(R.color.textPrimary));
            tv.setTextSize(13f);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
            lp.setMargins(dp(12), 0, 0, 0);
            tv.setLayoutParams(lp);
            item.addView(tv);

            item.setOnClickListener(v -> {
                if (searchInput != null) {
                    searchInput.setText(t);
                    searchInput.setSelection(t.length());
                }
            });
            popularContainer.addView(item);
        }
    }

    private void loadEditors() {
        db.collection("user").whereEqualTo("role", "editor").get().addOnSuccessListener(snapshot -> {
            if (isFinishing() || isDestroyed()) return;
            allEditors.clear();
            if (snapshot != null) {
                for (DocumentSnapshot doc : snapshot.getDocuments()) {
                    if (HomeClientActivity.EditorItem.isHiddenFromCatalog(doc)) continue;
                    HomeClientActivity.EditorItem item = HomeClientActivity.EditorItem.fromFirestore(doc);
                    allEditors.add(item);
                }
            }
            applyFilters();
        });
    }

    private boolean hasActiveFilters() {
        return (!"Semua".equalsIgnoreCase(filterPrice) ||
                !"Semua".equalsIgnoreCase(filterRating) ||
                !"Semua".equalsIgnoreCase(filterDeadline) ||
                !"Semua".equalsIgnoreCase(filterType));
    }

    private void updateActiveFilterChipsUI() {
        if (containerActiveFilterChips == null || scrollActiveFilters == null) return;
        containerActiveFilterChips.removeAllViews();

        boolean active = hasActiveFilters();
        scrollActiveFilters.setVisibility(active ? View.VISIBLE : View.GONE);
        if (filterActiveDot != null) {
            filterActiveDot.setVisibility(active ? View.VISIBLE : View.GONE);
        }

        if (!active) return;

        if (!"Semua".equalsIgnoreCase(filterPrice)) {
            addFilterChip("Harga: " + filterPrice, () -> {
                filterPrice = "Semua";
                updateActiveFilterChipsUI();
                applyFilters();
            });
        }
        if (!"Semua".equalsIgnoreCase(filterRating)) {
            addFilterChip("Rating: " + filterRating, () -> {
                filterRating = "Semua";
                updateActiveFilterChipsUI();
                applyFilters();
            });
        }
        if (!"Semua".equalsIgnoreCase(filterDeadline)) {
            addFilterChip("Waktu: " + filterDeadline, () -> {
                filterDeadline = "Semua";
                updateActiveFilterChipsUI();
                applyFilters();
            });
        }
        if (!"Semua".equalsIgnoreCase(filterType)) {
            addFilterChip("Status: " + filterType, () -> {
                filterType = "Semua";
                updateActiveFilterChipsUI();
                applyFilters();
            });
        }

        // Reset all chip
        TextView resetBtn = new TextView(this);
        resetBtn.setText("Reset Semua");
        resetBtn.setTextSize(11.5f);
        resetBtn.setTextColor(Color.parseColor("#EF4444"));
        resetBtn.setBackgroundResource(R.drawable.bg_chip);
        resetBtn.setPadding(dp(12), dp(6), dp(12), dp(6));
        resetBtn.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rLp.setMargins(0, 0, dp(8), 0);
        resetBtn.setLayoutParams(rLp);
        resetBtn.setOnClickListener(v -> {
            filterPrice = "Semua";
            filterRating = "Semua";
            filterDeadline = "Semua";
            filterType = "Semua";
            updateActiveFilterChipsUI();
            applyFilters();
        });
        containerActiveFilterChips.addView(resetBtn);
    }

    private void addFilterChip(String text, Runnable onDismiss) {
        LinearLayout chip = new LinearLayout(this);
        chip.setOrientation(LinearLayout.HORIZONTAL);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setBackgroundResource(R.drawable.bg_badge_skill_selected);
        chip.setPadding(dp(10), dp(5), dp(10), dp(5));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, dp(8), 0);
        chip.setLayoutParams(lp);

        TextView label = new TextView(this);
        label.setText(text);
        label.setTextColor(Color.WHITE);
        label.setTextSize(11.5f);
        label.setTypeface(null, Typeface.BOLD);
        chip.addView(label);

        TextView closeIcon = new TextView(this);
        closeIcon.setText("  X");
        closeIcon.setTextColor(Color.WHITE);
        closeIcon.setTextSize(11f);
        closeIcon.setPadding(dp(4), 0, 0, 0);
        chip.addView(closeIcon);

        chip.setOnClickListener(v -> onDismiss.run());
        containerActiveFilterChips.addView(chip);
    }

    private void applyFilters() {
        String q = searchInput != null ? searchInput.getText().toString().trim().toLowerCase() : "";
        boolean isCatAll = "Semua".equalsIgnoreCase(selectedCategory);
        boolean hasFilter = hasActiveFilters();

        if (q.isEmpty() && isCatAll && !hasFilter) {
            if (sectionRecent != null) sectionRecent.setVisibility(View.VISIBLE);
            if (sectionPopular != null) sectionPopular.setVisibility(View.VISIBLE);
            if (txtResultsHeader != null) txtResultsHeader.setVisibility(View.GONE);
            if (resultsContainer != null) resultsContainer.removeAllViews();
            return;
        }

        if (sectionRecent != null) sectionRecent.setVisibility(View.GONE);
        if (sectionPopular != null) sectionPopular.setVisibility(View.GONE);
        if (resultsContainer != null) resultsContainer.removeAllViews();

        List<HomeClientActivity.EditorItem> matched = new ArrayList<>();
        for (HomeClientActivity.EditorItem item : allEditors) {
            if ("pending_hrd".equalsIgnoreCase(item.statusStr)) continue;

            if (!isCatAll && !item.hasSkill(selectedCategory)) continue;

            if (!q.isEmpty()) {
                boolean matchName = item.name.toLowerCase().contains(q);
                boolean matchService = item.service.toLowerCase().contains(q);
                boolean matchSkills = item.skillsText().toLowerCase().contains(q);
                if (!matchName && !matchService && !matchSkills) continue;
            }

            // Price filter
            if (!"Semua".equalsIgnoreCase(filterPrice)) {
                long priceVal = 0;
                try {
                    String clean = item.price.replaceAll("[^0-9]", "");
                    priceVal = Long.parseLong(clean);
                    if (item.price.contains("K") || item.price.contains("k")) priceVal *= 1000;
                } catch (Exception ignored) {}

                if ("< Rp50K".equalsIgnoreCase(filterPrice) && priceVal > 50000) continue;
                if ("Rp50K - Rp100K".equalsIgnoreCase(filterPrice) && (priceVal < 50000 || priceVal > 100000)) continue;
                if (("> Rp200K".equalsIgnoreCase(filterPrice) || "> Rp100K".equalsIgnoreCase(filterPrice)) && priceVal < 100000) continue;
            }

            // Rating filter
            if (!"Semua".equalsIgnoreCase(filterRating)) {
                double rVal = 0.0;
                try { rVal = Double.parseDouble(item.rating); } catch (Exception ignored) {}
                if (filterRating.contains("4.5") && rVal < 4.5) continue;
                if (filterRating.contains("4.0") && rVal < 4.0) continue;
                if (filterRating.contains("3.5") && rVal < 3.5) continue;
            }

            // Type filter
            if (!"Semua".equalsIgnoreCase(filterType)) {
                if (filterType.toLowerCase().contains("verif") && !item.isVerified) continue;
                if (filterType.toLowerCase().contains("online") && !item.isOnline) continue;
            }

            matched.add(item);
        }

        if (txtResultsHeader != null) {
            txtResultsHeader.setVisibility(View.VISIBLE);
            txtResultsHeader.setText(getString(R.string.search_results_fmt, matched.size()));
        }

        if (matched.isEmpty()) {
            LinearLayout empty = new LinearLayout(this);
            empty.setOrientation(LinearLayout.VERTICAL);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(20), dp(40), dp(20), dp(40));

            ImageView iv = new ImageView(this);
            iv.setImageResource(R.drawable.ic_search);
            iv.setColorFilter(getResources().getColor(R.color.textMuted));
            LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(dp(48), dp(48));
            ivLp.gravity = Gravity.CENTER;
            iv.setLayoutParams(ivLp);
            empty.addView(iv);

            TextView t1 = new TextView(this);
            t1.setText(getString(R.string.search_empty_title));
            t1.setTextSize(15);
            t1.setTypeface(null, Typeface.BOLD);
            t1.setTextColor(getResources().getColor(R.color.textPrimary));
            t1.setGravity(Gravity.CENTER);
            t1.setPadding(0, dp(8), 0, dp(4));
            empty.addView(t1);

            TextView t2 = new TextView(this);
            t2.setText(getString(R.string.search_empty_sub));
            t2.setTextColor(Color.parseColor("#94A3B8"));
            t2.setTextSize(12.5f);
            t2.setGravity(Gravity.CENTER);
            empty.addView(t2);

            resultsContainer.addView(empty);
        } else {
            for (HomeClientActivity.EditorItem item : matched) {
                View card = createServiceResultCard(item);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.setMargins(0, 0, 0, dp(12));
                card.setLayoutParams(lp);
                resultsContainer.addView(card);
            }
        }
    }

    private View createServiceResultCard(HomeClientActivity.EditorItem item) {
        MaterialCardView card = new MaterialCardView(this);
        card.setCardBackgroundColor(getResources().getColor(R.color.cardSurface));
        card.setRadius(dp(12));
        card.setCardElevation(0);
        card.setStrokeColor(getResources().getColor(R.color.borderLight));
        card.setStrokeWidth(dp(1));

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        card.addView(box);

        FrameLayout coverFrame = new FrameLayout(this);
        coverFrame.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(150)));

        ImageView coverImg = new ImageView(this);
        coverImg.setLayoutParams(new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        coverImg.setScaleType(ImageView.ScaleType.CENTER_CROP);

        String sampleCover = item.getSampleCoverUrl();
        if (sampleCover != null && !sampleCover.isEmpty()) {
            ImageLoader.load(coverImg, sampleCover);
        } else if (item.photo != null && !item.photo.isEmpty()) {
            ImageLoader.load(coverImg, item.photo);
        } else {
            coverImg.setImageResource(R.drawable.bg_home_header);
        }
        coverFrame.addView(coverImg);

        if (item.isVerified) {
            boolean isNight = (getResources().getConfiguration().uiMode
                    & android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES;
            TextView verifiedChip = new TextView(this);
            verifiedChip.setText(getString(R.string.common_verified));
            verifiedChip.setTextSize(10f);
            verifiedChip.setTypeface(null, Typeface.BOLD);
            verifiedChip.setTextColor(Color.parseColor(isNight ? "#86EFAC" : "#166534"));
            verifiedChip.setBackgroundResource(R.drawable.bg_badge_online);
            verifiedChip.setPadding(dp(7), dp(3), dp(7), dp(3));
            FrameLayout.LayoutParams vLp = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
            vLp.gravity = Gravity.TOP | Gravity.START;
            vLp.setMargins(dp(8), dp(8), 0, 0);
            coverFrame.addView(verifiedChip, vLp);
        }

        boolean hasRating = !"0.0".equals(item.rating) && !"0".equals(item.rating);
        TextView ratingBadge = new TextView(this);
        ratingBadge.setText(hasRating ? item.rating : "5.0");
        ratingBadge.setTextSize(10.5f);
        ratingBadge.setTypeface(null, Typeface.BOLD);
        ratingBadge.setTextColor(Color.WHITE);
        ratingBadge.setBackgroundResource(R.drawable.bg_badge_rating_dark);
        ratingBadge.setPadding(dp(7), dp(3), dp(7), dp(3));
        FrameLayout.LayoutParams rLp = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        rLp.gravity = Gravity.TOP | Gravity.END;
        rLp.setMargins(0, dp(8), dp(8), 0);
        coverFrame.addView(ratingBadge, rLp);

        box.addView(coverFrame);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(dp(12), dp(10), dp(12), dp(12));
        box.addView(info);

        TextView title = new TextView(this);
        title.setText(item.service);
        title.setTextColor(getResources().getColor(R.color.textPrimary));
        title.setTextSize(14f);
        title.setTypeface(null, Typeface.BOLD);
        info.addView(title);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(4), 0, 0);

        TextView author = new TextView(this);
        author.setText(item.name);
        author.setTextColor(getResources().getColor(R.color.textMuted));
        author.setTextSize(12f);
        author.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));
        row.addView(author);

        TextView price = new TextView(this);
        price.setText(item.price.equals("Rp0") ? "Hubungi" : item.price);
        price.setTextColor(getResources().getColor(R.color.colorPrimary));
        price.setTextSize(13f);
        price.setTypeface(null, Typeface.BOLD);
        row.addView(price);

        info.addView(row);

        card.setOnClickListener(v -> {
            Intent intent = new Intent(SearchActivity.this, DetailEditorActivity.class);
            intent.putExtra("editorId", item.id);
            startActivity(intent);
            TransitionUtil.slideRight(this);
        });

        return card;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_FILTER && resultCode == RESULT_OK && data != null) {
            String p = data.getStringExtra("filter_price");
            if (p != null) filterPrice = p;
            String r = data.getStringExtra("filter_rating");
            if (r != null) filterRating = r;
            String d = data.getStringExtra("filter_deadline");
            if (d != null) filterDeadline = d;
            String t = data.getStringExtra("filter_type");
            if (t != null) filterType = t;

            updateActiveFilterChipsUI();
            applyFilters();
            Toast.makeText(this, "Filter berhasil diterapkan", Toast.LENGTH_SHORT).show();
        }
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
