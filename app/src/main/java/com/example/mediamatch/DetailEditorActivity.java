package com.example.mediamatch;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DetailEditorActivity extends androidx.appcompat.app.AppCompatActivity {
    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private String editorId;
    private String editorName = "Editor";
    private String service = "Editor";
    private String price = "Rp0";
    private String rating = "0.0";
    private String bio = "";
    private final List<String> skills = new ArrayList<>();

    private TextView txtName, txtJob, txtBio, txtStatRating, txtStatOrders, txtStatPrice, txtStatExperience, txtStatus, txtSummaryScore, txtSummarySub, btnUploadBanner;
    private CircleImageView avatar;
    private ImageView imgBanner;
    private View bannerScrim;
    private LinearLayout skillContainer, portfolioContainer, reviewContainer, softwareContainer;
    private ProgressBar loading;
    private static final int REQ_BANNER = 701;

    @Override
    protected void onCreate(Bundle b) {
        ThemeUtil.applyTheme(this);
        super.onCreate(b);
        setContentView(R.layout.activity_detail_editor);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        editorId = getIntent().getStringExtra("editorId");

        txtName = findViewById(R.id.txt_editor_name);
        txtJob = findViewById(R.id.txt_editor_job);
        txtStatRating = findViewById(R.id.txt_stat_rating);
        txtStatPrice = findViewById(R.id.txt_stat_price);
        txtStatOrders = findViewById(R.id.txt_stat_orders);
        txtStatExperience = findViewById(R.id.txt_stat_experience);
        txtBio = findViewById(R.id.txt_editor_bio);
        txtStatus = findViewById(R.id.txt_editor_status);
        txtSummaryScore = findViewById(R.id.txt_summary_score);
        txtSummarySub = findViewById(R.id.txt_review_summary_sub);
        avatar = findViewById(R.id.editor_avatar);
        imgBanner = findViewById(R.id.img_editor_banner);
        bannerScrim = findViewById(R.id.banner_scrim);
        btnUploadBanner = findViewById(R.id.btn_upload_banner);
        skillContainer = findViewById(R.id.container_skills);
        portfolioContainer = findViewById(R.id.container_portfolio);
        reviewContainer = findViewById(R.id.container_reviews);
        softwareContainer = findViewById(R.id.container_software_tools);
        loading = findViewById(R.id.progress_detail);

        if (txtStatRating != null) {
            txtStatRating.setClickable(true);
            txtStatRating.setFocusable(true);
            txtStatRating.setOnClickListener(v -> scrollToReviews());
        }

        if (txtSummaryScore != null) {
            txtSummaryScore.setClickable(true);
            txtSummaryScore.setFocusable(true);
            txtSummaryScore.setOnClickListener(v -> scrollToReviews());
        }

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_chat_editor).setOnClickListener(v -> openOrCreateChat());
        findViewById(R.id.btn_order_editor).setOnClickListener(v -> {
            Intent i = new Intent(this, DetailServiceActivity.class);
            i.putExtra("editorId", editorId);
            startActivity(i);
        });

        boolean isOwnProfile = auth.getCurrentUser() != null && editorId != null && editorId.equals(auth.getCurrentUser().getUid());
        if (btnUploadBanner != null) {
            btnUploadBanner.setVisibility(isOwnProfile ? View.VISIBLE : View.GONE);
            btnUploadBanner.setOnClickListener(isOwnProfile ? v -> pickBanner() : null);
        }

        loadEditor();
        loadReviews();
    }

    private void pickBanner() {
        Intent i = new Intent(Intent.ACTION_PICK);
        i.setType("image/*");
        startActivityForResult(i, REQ_BANNER);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_BANNER && res == RESULT_OK && data != null && data.getData() != null && editorId != null) {
            android.net.Uri uri = data.getData();
            Toast.makeText(this, getString(R.string.banner_uploading), Toast.LENGTH_SHORT).show();
            if (CloudinaryUtil.isConfigured(this)) {
                CloudinaryUtil.uploadUri(this, uri, "mediamatch/banners", new CloudinaryUtil.Callback() {
                    @Override public void onSuccess(String url, String publicId, String name, String mime) {
                        saveUploadedBanner(url);
                    }
                    @Override public void onError(String message) {
                        Toast.makeText(DetailEditorActivity.this, message, Toast.LENGTH_SHORT).show();
                    }
                });
            } else {
                new Thread(() -> {
                    String b64 = FileBase64Util.imageUriToDataUrl(this, uri, 960, 65);
                    runOnUiThread(() -> {
                        if (!isFinishing() && !b64.isEmpty()) saveUploadedBanner(b64);
                    });
                }).start();
            }
        }
    }

    private void saveUploadedBanner(String bannerVal) {
        if (isFinishing() || isDestroyed() || bannerVal == null || bannerVal.trim().isEmpty()) return;
        db.collection("user").document(editorId).update("bannerUrl", bannerVal.trim())
                .addOnSuccessListener(v -> {
                    Toast.makeText(this, getString(R.string.banner_saved), Toast.LENGTH_SHORT).show();
                    applyBannerImage(bannerVal.trim());
                })
                .addOnFailureListener(e -> Toast.makeText(this, getString(R.string.common_update_failed, e.getMessage()), Toast.LENGTH_SHORT).show());
    }

    private void applyBannerImage(String bannerUrl) {
        if (imgBanner == null) return;
        if (bannerUrl != null && !bannerUrl.trim().isEmpty()) {
            imgBanner.setVisibility(View.VISIBLE);
            if (bannerScrim != null) bannerScrim.setVisibility(View.VISIBLE);
            ImageLoader.loadFull(imgBanner, bannerUrl.trim());
        } else {
            imgBanner.setVisibility(View.GONE);
            if (bannerScrim != null) bannerScrim.setVisibility(View.GONE);
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        PresenceUtil.online();
    }

    private void loadReviews() {
        if (reviewContainer == null) return;
        reviewContainer.removeAllViews();
        db.collection("ratings").whereEqualTo("editorId", editorId).get()
                .addOnSuccessListener(qs -> {
                    if (isFinishing()) return;
                    if (qs == null || qs.isEmpty()) {
                        if (txtSummarySub != null) txtSummarySub.setVisibility(View.GONE);
                        reviewContainer.addView(createEmptyReviewCard());
                        return;
                    }

                    int count = qs.size();
                    double sumRating = 0;
                    for (DocumentSnapshot doc : qs.getDocuments()) {
                        Double val = doc.getDouble("rating");
                        if (val == null) {
                            Long lv = doc.getLong("rating");
                            if (lv != null) val = lv.doubleValue();
                        }
                        if (val != null) sumRating += val;
                    }
                    double avgRating = count == 0 ? 0.0 : Math.min(5.0, Math.max(0.0, sumRating / count));

                    if (txtSummaryScore != null) {
                        txtSummaryScore.setText("★ " + String.format(Locale.US, "%.1f", avgRating) + " (" + count + ")");
                    }
                    if (txtStatRating != null) {
                        txtStatRating.setText(String.format(Locale.US, "%.1f", avgRating));
                    }
                    if (txtSummarySub != null) {
                        txtSummarySub.setVisibility(View.GONE);
                    }

                    for (DocumentSnapshot doc : qs.getDocuments()) {
                        reviewContainer.addView(createReviewCard(doc));
                    }
                })
                .addOnFailureListener(e -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (txtSummarySub != null) txtSummarySub.setVisibility(View.GONE);
                    reviewContainer.addView(createEmptyReviewCard());
                });
    }

    private View createEmptyReviewCard() {
        MaterialCardView card = new MaterialCardView(this);
        card.setRadius(dp(12));
        card.setCardElevation(0);
        card.setStrokeColor(getResources().getColor(R.color.borderLight));
        card.setStrokeWidth(dp(1));
        card.setCardBackgroundColor(getResources().getColor(R.color.cardSurface));

        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int cardWidth = Math.max(dp(260), screenWidth - dp(40));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(cardWidth, -2);
        card.setLayoutParams(lp);

        TextView tv = text(getString(R.string.ed_no_reviews), 13, getResources().getColor(R.color.textMuted), false);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(16), dp(20), dp(16), dp(20));
        card.addView(tv);
        return card;
    }

    private View createReviewCard(DocumentSnapshot d) {
        MaterialCardView card = new MaterialCardView(this);
        card.setRadius(dp(12));
        card.setCardElevation(0);
        card.setStrokeColor(getResources().getColor(R.color.borderLight));
        card.setStrokeWidth(dp(1));
        card.setCardBackgroundColor(getResources().getColor(R.color.cardSurface));

        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int cardWidth = Math.max(dp(250), (int) (screenWidth * 0.78f));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(cardWidth, -2);
        lp.setMargins(0, 0, dp(10), 0);
        card.setLayoutParams(lp);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(14), dp(14), dp(14));
        card.addView(box);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        box.addView(top);

        String rawName = safe(d.getString("clientName"), "Klien");
        FrameLayout avatarWrap = new FrameLayout(this);
        avatarWrap.setLayoutParams(new LinearLayout.LayoutParams(dp(36), dp(36)));

        android.graphics.drawable.GradientDrawable initialBg = new android.graphics.drawable.GradientDrawable();
        initialBg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        initialBg.setColor(getResources().getColor(R.color.colorCta));

        TextView initialTv = new TextView(this);
        initialTv.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));
        initialTv.setGravity(Gravity.CENTER);
        initialTv.setText(rawName.substring(0, 1).toUpperCase(Locale.getDefault()));
        initialTv.setTextColor(Color.WHITE);
        initialTv.setTextSize(14);
        initialTv.setTypeface(null, android.graphics.Typeface.BOLD);
        initialTv.setBackground(initialBg);
        avatarWrap.addView(initialTv);

        CircleImageView clientAvatar = new CircleImageView(this);
        clientAvatar.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));
        avatarWrap.addView(clientAvatar);
        top.addView(avatarWrap);

        String photo = d.getString("clientPhoto");
        if (photo != null && !photo.trim().isEmpty()) {
            clientAvatar.setVisibility(View.VISIBLE);
            ImageLoader.load(clientAvatar, photo.trim());
        } else {
            clientAvatar.setVisibility(View.GONE);
        }

        LinearLayout nameCol = new LinearLayout(this);
        nameCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(0, -2, 1);
        ip.setMargins(dp(10), 0, dp(8), 0);

        TextView clientNameTv = text(rawName, 14, getResources().getColor(R.color.textPrimary), true);
        clientNameTv.setMaxLines(1);
        clientNameTv.setEllipsize(android.text.TextUtils.TruncateAt.END);
        nameCol.addView(clientNameTv);

        TextView roleTag = text(getString(R.string.ed_client_role), 11, getResources().getColor(R.color.textMuted), false);
        nameCol.addView(roleTag);

        top.addView(nameCol, ip);

        double ratingVal = 0;
        Object rObj = d.get("rating");
        if (rObj instanceof Number) ratingVal = Math.min(5.0, Math.max(0.0, ((Number) rObj).doubleValue()));

        TextView ratingBadge = new TextView(this);
        ratingBadge.setText("★ " + String.format(Locale.US, "%.1f", ratingVal));
        ratingBadge.setTextColor(getResources().getColor(R.color.chipPendingText));
        ratingBadge.setBackgroundResource(R.drawable.bg_badge_rating);
        ratingBadge.setTextSize(11);
        ratingBadge.setTypeface(null, android.graphics.Typeface.BOLD);
        ratingBadge.setPadding(dp(8), dp(3), dp(8), dp(3));
        top.addView(ratingBadge);

        TextView comment = text(safe(d.getString("review"), "-"), 13, getResources().getColor(R.color.textSecondary), false);
        comment.setPadding(0, dp(10), 0, 0);
        comment.setLineSpacing(dp(2), 1f);
        comment.setMaxLines(3);
        comment.setEllipsize(android.text.TextUtils.TruncateAt.END);
        box.addView(comment);

        return card;
    }

    private void loadEditor() {
        loading.setVisibility(View.VISIBLE);
        db.collection("user").document(editorId).get()
                .addOnSuccessListener(doc -> {
                    if (isFinishing() || isDestroyed()) return;
                    loading.setVisibility(View.GONE);
                    if (!doc.exists()) {
                        Toast.makeText(this, getString(R.string.common_editors_not_found), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    bindEditor(doc);
                    renderUI();
                })
                .addOnFailureListener(e -> {
                    loading.setVisibility(View.GONE);
                    Toast.makeText(this, getString(R.string.common_load_failed, e.getMessage()), Toast.LENGTH_SHORT).show();
                });
    }

    private void bindEditor(DocumentSnapshot doc) {
        editorName = safe(doc.getString("nama"), "Editor");
        bio = safe(doc.getString("deskripsi"), "");
        skills.clear();
        Object skillObj = doc.get("skill");
        if (skillObj instanceof List) {
            for (Object s : (List<?>) skillObj) skills.add(String.valueOf(s));
        }
        service = skills.isEmpty() ? "Editor" : toService(skills.get(0));

        Double r = doc.getDouble("rating");
        double ratingNum = r == null ? 0.0 : Math.min(5.0, Math.max(0.0, r));
        rating = String.format(Locale.US, "%.1f", ratingNum);

        Long harga = doc.getLong("hargaMulai");
        price = formatPrice(harga == null ? 0 : harga);
        Long totalProject = doc.getLong("totalOrder");

        // Online & Working Status
        boolean isOnline = false;
        Boolean onlineObj = doc.getBoolean("isOnline");
        if (onlineObj != null) isOnline = onlineObj;

        boolean isWorking = true;
        Boolean workingObj = doc.getBoolean("isWorking");
        if (workingObj != null) isWorking = workingObj;

        final boolean editorIsWorking = isWorking;

        long lastSeen = 0;
        com.google.firebase.Timestamp ts = doc.getTimestamp("lastSeen");
        if (ts != null) lastSeen = ts.toDate().getTime();

        boolean actuallyOnline = isOnline && lastSeen > 0 && (System.currentTimeMillis() - lastSeen < 180000);

        if (txtStatus != null) {
            boolean isNight = (getResources().getConfiguration().uiMode
                    & android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES;
            if (!editorIsWorking) {
                txtStatus.setText(getString(R.string.ed_unavailable));
                txtStatus.setTextColor(Color.parseColor(isNight ? "#F87171" : "#991B1B"));
                txtStatus.setBackgroundResource(R.drawable.bg_badge_canceled);
            } else if (actuallyOnline) {
                txtStatus.setText(getString(R.string.ed_available));
                txtStatus.setTextColor(Color.parseColor(isNight ? "#4ADE80" : "#166534"));
                txtStatus.setBackgroundResource(R.drawable.bg_badge_online);
            } else {
                String lastText = PresenceUtil.lastOnlineText(this, lastSeen);
                txtStatus.setText(lastText);
                txtStatus.setTextColor(getResources().getColor(R.color.textMuted));
                txtStatus.setBackgroundResource(R.drawable.bg_chip);
            }
        }

        View btnOrder = findViewById(R.id.btn_order_editor);
        if (btnOrder instanceof TextView) {
            TextView orderTv = (TextView) btnOrder;
            if (!editorIsWorking) {
                orderTv.setText(getString(R.string.status_editor_busy));
                orderTv.setTextColor(getResources().getColor(R.color.textMuted));
                orderTv.setBackgroundResource(R.drawable.bg_chip);
            } else {
                orderTv.setText(getString(R.string.ed_view_packages));
                orderTv.setTextColor(Color.WHITE);
                orderTv.setBackgroundResource(R.drawable.bg_btn);
            }

            orderTv.setOnClickListener(v -> {
                if (!editorIsWorking) {
                    Toast.makeText(this, getString(R.string.detail_ed_busy_msg), Toast.LENGTH_LONG).show();
                    return;
                }
                Intent i = new Intent(this, DetailServiceActivity.class);
                i.putExtra("editorId", editorId);
                startActivity(i);
            });
        }

        String bannerUrl = safe(doc.getString("bannerUrl"), "");
        applyBannerImage(bannerUrl);

        String photo = safe(doc.getString("fotoProfil"), "");
        if (!photo.isEmpty()) {
            ImageLoader.load(avatar, photo);
        } else {
            avatar.setImageResource(R.drawable.ic_person);
            avatar.setColorFilter(getResources().getColor(R.color.colorPrimary));
            avatar.setPadding(dp(16), dp(16), dp(16), dp(16));
        }

        if (txtName != null) txtName.setText(editorName);
        if (txtJob != null) txtJob.setText(service);

        if (txtStatRating != null) {
            txtStatRating.setText(rating);
            if (ratingNum > 0) {
                txtStatRating.setTextColor(getResources().getColor(R.color.chipPendingText));
                if (txtSummaryScore != null) {
                    txtSummaryScore.setText("★ " + rating);
                    txtSummaryScore.setTextColor(getResources().getColor(R.color.chipPendingText));
                    txtSummaryScore.setBackgroundResource(R.drawable.bg_badge_rating);
                }
            } else {
                txtStatRating.setTextColor(getResources().getColor(R.color.textMuted));
                if (txtSummaryScore != null) {
                    txtSummaryScore.setText("★ 0.0");
                    txtSummaryScore.setTextColor(getResources().getColor(R.color.textMuted));
                    txtSummaryScore.setBackgroundResource(R.drawable.bg_chip);
                }
            }
        }

        if (txtStatPrice != null) txtStatPrice.setText(price);
        if (txtStatOrders != null) txtStatOrders.setText(String.valueOf(totalProject == null ? 0 : totalProject));

        // Experience Years Stat
        String expYears = safe(doc.getString("experienceYears"), safe(doc.getString("pengalaman"), ""));
        if (expYears.matches("\\d+")) {
            expYears = expYears + " " + getString(R.string.ed_years_short);
        }
        if (txtStatExperience != null) {
            txtStatExperience.setText(expYears.isEmpty() ? "-" : expYears);
        }

        View verifiedMark = findViewById(R.id.img_verified_mark);
        if (verifiedMark != null) {
            Boolean isVer = doc.getBoolean("isVerified");
            verifiedMark.setVisibility(Boolean.TRUE.equals(isVer) ? View.VISIBLE : View.GONE);
        }

        if (txtBio != null) {
            if (bio.isEmpty()) {
                txtBio.setVisibility(View.GONE);
            } else {
                txtBio.setVisibility(View.VISIBLE);
                txtBio.setText(bio);
            }
        }

        // Load Portfolio Images
        if (portfolioContainer != null) {
            portfolioContainer.removeAllViews();
            List<String> portImg = new ArrayList<>();
            Object pObj = doc.get("portfolioImages");
            if (pObj == null) pObj = doc.get("sampleImages");
            if (pObj instanceof List) {
                for (Object p : (List<?>) pObj) {
                    if (p != null && !p.toString().trim().isEmpty()) {
                        portImg.add(p.toString().trim());
                    }
                }
            }

            String sampleUrl = safe(doc.getString("sampleUrl"), safe(doc.getString("sampleLink"), ""));
            if (portImg.isEmpty() && !sampleUrl.isEmpty() && sampleUrl.startsWith("http")) {
                portImg.add(sampleUrl);
            }

            TextView countBadge = findViewById(R.id.txt_portfolio_count);
            if (portImg.isEmpty()) {
                if (countBadge != null) countBadge.setVisibility(View.GONE);
                portfolioContainer.addView(createEmptyPortfolioCard());
            } else {
                if (countBadge != null) {
                    countBadge.setVisibility(View.VISIBLE);
                    countBadge.setText(getString(R.string.ed_works_count, portImg.size()));
                }
                for (String url : portImg) portfolioContainer.addView(createPortfolioItem(url));
            }
        }

        // Load Software & Tools Used (Filled directly by Editor without hardcoded icons)
        if (softwareContainer != null) {
            softwareContainer.removeAllViews();
            String toolsStr = safe(doc.getString("softwareTools"), safe(doc.getString("toolsUsed"), ""));
            renderSoftwareTools(toolsStr);
        }
    }

    private void renderSoftwareTools(String toolsStr) {
        View sectionSoftware = findViewById(R.id.section_software_tools);
        if (softwareContainer == null) return;
        softwareContainer.removeAllViews();

        List<String> tools = new ArrayList<>();
        if (toolsStr != null && !toolsStr.trim().isEmpty()) {
            for (String t : toolsStr.split(",")) {
                String cleaned = t.trim();
                if (!cleaned.isEmpty()) tools.add(cleaned);
            }
        }

        if (tools.isEmpty()) {
            if (sectionSoftware != null) sectionSoftware.setVisibility(View.GONE);
            return;
        }
        if (sectionSoftware != null) sectionSoftware.setVisibility(View.VISIBLE);
        renderFlowTags(softwareContainer, tools, false);
    }

    private View createEmptyPortfolioCard() {
        MaterialCardView card = new MaterialCardView(this);
        card.setRadius(dp(12));
        card.setCardElevation(0);
        card.setStrokeColor(getResources().getColor(R.color.borderLight));
        card.setStrokeWidth(dp(1));
        card.setCardBackgroundColor(getResources().getColor(R.color.cardSurface));

        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int cardWidth = Math.max(dp(260), screenWidth - dp(40));
        card.setLayoutParams(new LinearLayout.LayoutParams(cardWidth, dp(84)));

        TextView msg = text(getString(R.string.ed_no_portfolio), 13, getResources().getColor(R.color.textMuted), false);
        msg.setGravity(Gravity.CENTER);
        msg.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.addView(msg);
        return card;
    }

    private View createPortfolioItem(String url) {
        MaterialCardView card = new MaterialCardView(this);
        card.setRadius(dp(14));
        card.setCardElevation(0);
        card.setStrokeColor(getResources().getColor(R.color.borderLight));
        card.setStrokeWidth(dp(1));
        card.setCardBackgroundColor(getResources().getColor(R.color.cardSurface));
        card.setClickable(true);
        card.setFocusable(true);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(224), dp(144));
        lp.setMargins(0, 0, dp(10), 0);
        card.setLayoutParams(lp);

        FrameLayout frame = new FrameLayout(this);
        frame.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));

        ImageView img = new ImageView(this);
        img.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);

        if (url != null && !url.trim().isEmpty() && url.startsWith("http")) {
            ImageLoader.loadFull(img, url.trim());
            card.setOnClickListener(v -> showImageFullscreenDialog(url.trim()));
        } else {
            img.setImageResource(R.drawable.bg_home_header);
        }
        frame.addView(img);

        View scrim = new View(this);
        FrameLayout.LayoutParams scrimLp = new FrameLayout.LayoutParams(-1, dp(44));
        scrimLp.gravity = Gravity.BOTTOM;
        scrim.setLayoutParams(scrimLp);
        scrim.setBackgroundResource(R.drawable.bg_gradient_bottom_shadow);
        frame.addView(scrim);

        TextView previewChip = new TextView(this);
        previewChip.setText(getString(R.string.ed_preview_chip));
        previewChip.setTextSize(10.5f);
        previewChip.setTypeface(null, android.graphics.Typeface.BOLD);
        previewChip.setTextColor(Color.WHITE);
        previewChip.setBackgroundResource(R.drawable.bg_badge_rating_dark);
        previewChip.setPadding(dp(9), dp(4), dp(9), dp(4));
        FrameLayout.LayoutParams pLp = new FrameLayout.LayoutParams(-2, -2);
        pLp.gravity = Gravity.BOTTOM | Gravity.END;
        pLp.setMargins(0, 0, dp(8), dp(8));
        frame.addView(previewChip, pLp);

        card.addView(frame);
        return card;
    }

    private void showImageFullscreenDialog(String url) {
        if (url == null || url.trim().isEmpty() || isFinishing()) return;

        android.app.Dialog dialog = new android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);

        FrameLayout root = new FrameLayout(this);
        root.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.setBackgroundColor(Color.parseColor("#0A0F1D"));

        // Main Fullscreen Image View
        ImageView img = new ImageView(this);
        FrameLayout.LayoutParams imgLp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        imgLp.gravity = Gravity.CENTER;
        img.setLayoutParams(imgLp);
        img.setScaleType(ImageView.ScaleType.FIT_CENTER);
        img.setPadding(dp(16), dp(80), dp(16), dp(16));
        ImageLoader.loadFull(img, url.trim());
        root.addView(img);

        // Top Header Bar Overlay
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(16), dp(48), dp(16), dp(14));
        topBar.setBackgroundColor(Color.parseColor("#B30A0F1D"));
        topBar.setClipChildren(false);
        topBar.setClipToPadding(false);

        FrameLayout.LayoutParams topLp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        topLp.gravity = Gravity.TOP;
        root.addView(topBar, topLp);

        // Back Circle Button
        ImageView btnClose = new ImageView(this);
        btnClose.setImageResource(R.drawable.ic_back_ios);
        btnClose.setColorFilter(getResources().getColor(R.color.colorPrimary));
        btnClose.setPadding(dp(10), dp(10), dp(10), dp(10));
        btnClose.setBackgroundResource(R.drawable.circle_white_elevated);
        btnClose.setClickable(true);
        btnClose.setFocusable(true);
        LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams(dp(40), dp(40));
        topBar.addView(btnClose, closeLp);

        TextView titleTv = new TextView(this);
        titleTv.setText("Pratinjau Foto");
        titleTv.setTextColor(Color.WHITE);
        titleTv.setTextSize(17);
        titleTv.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleLp.setMargins(dp(14), 0, 0, 0);
        topBar.addView(titleTv, titleLp);

        dialog.setContentView(root);

        if (dialog.getWindow() != null) {
            dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        }

        btnClose.setOnClickListener(v -> dialog.dismiss());
        img.setOnClickListener(v -> dialog.dismiss());
        root.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private void renderUI() {
        if (skillContainer == null) return;
        skillContainer.removeAllViews();

        List<String> displaySkills = new ArrayList<>();
        if (skills.isEmpty()) {
            displaySkills.add(service);
        } else {
            displaySkills.addAll(skills);
        }
        renderFlowTags(skillContainer, displaySkills, true);
    }

    /** Renders compact, natural-width pill tags wrapped neatly across rows inside a card. */
    private void renderFlowTags(LinearLayout container, List<String> tags, boolean accentStyle) {
        int maxWidth = getResources().getDisplayMetrics().widthPixels - dp(72);
        LinearLayout currentRow = new LinearLayout(this);
        currentRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(-1, -2);
        rowLp.setMargins(0, 0, 0, dp(8));
        currentRow.setLayoutParams(rowLp);

        int usedWidth = 0;
        for (String tag : tags) {
            TextView chip = new TextView(this);
            chip.setText(tag);
            chip.setTextColor(getResources().getColor(accentStyle ? R.color.colorPrimary : R.color.textPrimary));
            chip.setTextSize(12);
            chip.setTypeface(null, android.graphics.Typeface.BOLD);
            chip.setPadding(dp(12), dp(6), dp(12), dp(6));
            chip.setBackgroundResource(accentStyle ? R.drawable.bg_badge_skill : R.drawable.bg_chip);

            chip.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
            int chipWidth = chip.getMeasuredWidth() + dp(8);

            if (usedWidth > 0 && usedWidth + chipWidth > maxWidth) {
                container.addView(currentRow);
                currentRow = new LinearLayout(this);
                currentRow.setOrientation(LinearLayout.HORIZONTAL);
                rowLp = new LinearLayout.LayoutParams(-1, -2);
                rowLp.setMargins(0, 0, 0, dp(8));
                currentRow.setLayoutParams(rowLp);
                usedWidth = 0;
            }

            LinearLayout.LayoutParams chipLp = new LinearLayout.LayoutParams(-2, -2);
            chipLp.setMargins(0, 0, dp(8), 0);
            chip.setLayoutParams(chipLp);
            currentRow.addView(chip);
            usedWidth += chipWidth;
        }

        if (currentRow.getChildCount() > 0) {
            container.addView(currentRow);
        }
    }

    private void openOrCreateChat() {
        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Silakan login terlebih dahulu", Toast.LENGTH_SHORT).show();
            return;
        }
        String myUid = auth.getCurrentUser().getUid();
        if (myUid.equals(editorId)) {
            Toast.makeText(this, "Ini akun Anda sendiri", Toast.LENGTH_SHORT).show();
            return;
        }

        db.collection("user").document(myUid).get().addOnSuccessListener(myDoc -> {
            String myName = safe(myDoc.getString("nama"), "Client");
            String myRole = safe(myDoc.getString("role"), "client");

            db.collection("chats")
                    .whereArrayContains("participantIds", myUid)
                    .get()
                    .addOnSuccessListener(qs -> {
                        DocumentSnapshot existing = null;
                        for (DocumentSnapshot doc : qs.getDocuments()) {
                            List<?> p = (List<?>) doc.get("participantIds");
                            if (p != null && p.contains(editorId)) {
                                existing = doc;
                                break;
                            }
                        }

                        if (existing != null) {
                            Intent i = new Intent(this, ChatRoomActivity.class);
                            i.putExtra("chatId", existing.getId());
                            i.putExtra("otherName", editorName);
                            startActivity(i);
                            TransitionUtil.slideRight(this);
                        } else {
                            Map<String, Object> newChat = new HashMap<>();
                            newChat.put("participantIds", Arrays.asList(myUid, editorId));
                            if ("editor".equalsIgnoreCase(myRole)) {
                                newChat.put("editorId", myUid);
                                newChat.put("editorName", myName);
                                newChat.put("clientId", editorId);
                                newChat.put("clientName", editorName);
                            } else {
                                newChat.put("clientId", myUid);
                                newChat.put("clientName", myName);
                                newChat.put("editorId", editorId);
                                newChat.put("editorName", editorName);
                            }
                            newChat.put("lastMessage", "Saling menyapa");
                            newChat.put("updatedAt", FieldValue.serverTimestamp());

                            db.collection("chats").add(newChat).addOnSuccessListener(ref -> {
                                Intent i = new Intent(this, ChatRoomActivity.class);
                                i.putExtra("chatId", ref.getId());
                                i.putExtra("otherName", editorName);
                                startActivity(i);
                                TransitionUtil.slideRight(this);
                            });
                        }
                    });
        });
    }

    private static String toService(String skill) {
        String s = skill == null ? "" : skill.toLowerCase();
        if (s.contains("video")) return "Video Editor";
        if (s.contains("ui") || s.contains("ux")) return "UI/UX Designer";
        if (s.contains("foto") || s.contains("photo")) return "Foto Editor";
        if (s.contains("motion")) return "Motion Graphic";
        if (s.contains("logo")) return "Logo Designer";
        if (s.contains("design")) return "Graphic Designer";
        return skill == null || skill.isEmpty() ? "Editor" : skill;
    }

    private TextView text(String s, int sp, int colorInt, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(s);
        tv.setTextSize(sp);
        tv.setTextColor(colorInt);
        if (bold) tv.setTypeface(null, android.graphics.Typeface.BOLD);
        return tv;
    }

    private TextView text(String s, int sp, String color, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(s);
        tv.setTextSize(sp);
        tv.setTextColor(Color.parseColor(color));
        if (bold) tv.setTypeface(null, android.graphics.Typeface.BOLD);
        return tv;
    }

    private String formatPrice(long value) {
        if (value <= 0) return "Rp0";
        if (value >= 1000) return "Rp" + (value / 1000) + "K";
        return "Rp" + value;
    }

    private static String safe(String v, String f) {
        return v == null || v.trim().isEmpty() ? f : v;
    }

    private void scrollToReviews() {
        android.widget.ScrollView scroll = findViewById(R.id.detail_editor_scroll);
        if (reviewContainer != null && scroll != null) {
            final android.widget.ScrollView finalScroll = scroll;
            finalScroll.post(() -> finalScroll.smoothScrollTo(0, reviewContainer.getTop()));
        } else {
            Toast.makeText(this, "Membuka ulasan klien...", Toast.LENGTH_SHORT).show();
        }
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }
}
