package com.example.mediamatch;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.NumberFormat;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class EditorOrderDetailActivity extends androidx.appcompat.app.AppCompatActivity {
    private FirebaseFirestore db;
    private String orderId;

    private TextView txtEditorTitle, txtEditorClient, txtEditorPackage, txtEditorPrice, txtEditorNetRevenue, txtEditorBrief;
    private TextView txtOpenBahanLabel, txtOpenResultLabel;
    private View btnOpenBahan, btnUploadResult, btnOpenResult, btnOpenCloudLink, btnCopyCloudLink;
    private View btnActionAccept, btnActionReview, btnActionFinish, btnAcceptRevisionContainer, btnAcceptRevision;

    // KuEditin Pipeline & Receipt Views
    private View btnEditorViewReceipt, btnEditWorkflow;
    private TextView txtPipelineSectionTitle, txtPipelineStageLabel, txtWorkflowEditorHint;
    private View stepPipeline1, stepPipeline2, stepPipeline3, stepPipeline4;
    private TextView txtStep1Num, txtStep2Num, txtStep3Num, txtStep4Num;
    private TextView txtStep1Title, txtStep2Title, txtStep3Title, txtStep4Title;
    private TextView txtTrackTag1, txtTrackTag2, txtTrackTag3;

    private String fileBase64 = "", fileName = "", fileMime = "", fileUrl = "", cloudLink = "";
    private String resultBase64 = "", resultName = "", resultMime = "", resultUrl = "";
    private String currentService = "", currentPackage = "", currentJudul = "";
    private long orderPrice = 0;
    private int currentProgress = 0;

    private static final int REQ_RESULT = 501;

    @Override
    protected void onCreate(Bundle b) {
        ThemeUtil.applyTheme(this);
        super.onCreate(b);
        setContentView(R.layout.activity_editor_order_detail);

        db = FirebaseFirestore.getInstance();
        orderId = getIntent().getStringExtra("orderId");

        bindViews();
        load();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (LocaleUtil.syncLocaleOnResume(this)) return;
        load();
    }

    private void bindViews() {
        ImageView btnBack = findViewById(R.id.btn_back);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        txtEditorTitle = findViewById(R.id.txt_editor_title);
        txtEditorClient = findViewById(R.id.txt_editor_client);
        txtEditorPackage = findViewById(R.id.txt_editor_package);
        txtEditorPrice = findViewById(R.id.txt_editor_price);
        txtEditorNetRevenue = findViewById(R.id.txt_editor_net_revenue);
        txtEditorBrief = findViewById(R.id.txt_editor_brief);

        if (txtEditorBrief != null) {
            txtEditorBrief.setAutoLinkMask(android.text.util.Linkify.WEB_URLS);
        }

        btnOpenBahan = findViewById(R.id.btn_open_bahan);
        txtOpenBahanLabel = findViewById(R.id.txt_open_bahan_label);

        btnOpenCloudLink = findViewById(R.id.btn_open_cloud_link);
        btnCopyCloudLink = findViewById(R.id.btn_copy_cloud_link);

        btnUploadResult = findViewById(R.id.btn_upload_result);
        btnOpenResult = findViewById(R.id.btn_open_result);
        txtOpenResultLabel = findViewById(R.id.txt_open_result_label);

        btnActionAccept = findViewById(R.id.btn_action_accept);
        btnActionReview = findViewById(R.id.btn_action_review);
        btnActionFinish = findViewById(R.id.btn_action_finish);
        btnAcceptRevisionContainer = findViewById(R.id.btn_accept_revision_container);
        btnAcceptRevision = findViewById(R.id.btn_accept_revision);

        if (btnActionAccept != null) btnActionAccept.setOnClickListener(v -> updateStatus("Diproses", 25));
        if (btnActionReview != null) btnActionReview.setOnClickListener(v -> updateStatus("Review Client", 80));
        if (btnActionFinish != null) btnActionFinish.setOnClickListener(v -> finishOrder());
        if (btnAcceptRevision != null) btnAcceptRevision.setOnClickListener(v -> updateStatus("Diproses (Revisi)", 50));

        if (btnUploadResult != null) btnUploadResult.setOnClickListener(v -> pickResult());

        if (btnOpenBahan != null) {
            btnOpenBahan.setOnClickListener(v -> FileBase64Util.openFile(this, fileUrl, fileBase64, fileName, fileMime));
        }

        if (btnOpenResult != null) {
            btnOpenResult.setOnClickListener(v -> FileBase64Util.openFile(this, resultUrl, resultBase64, resultName, resultMime));
        }

        btnEditorViewReceipt = findViewById(R.id.btn_editor_view_receipt);
        btnEditWorkflow = findViewById(R.id.btn_edit_workflow);
        txtPipelineSectionTitle = findViewById(R.id.txt_pipeline_section_title);
        txtPipelineStageLabel = findViewById(R.id.txt_pipeline_stage_label);
        txtWorkflowEditorHint = findViewById(R.id.txt_workflow_editor_hint);

        stepPipeline1 = findViewById(R.id.step_pipeline_1);
        stepPipeline2 = findViewById(R.id.step_pipeline_2);
        stepPipeline3 = findViewById(R.id.step_pipeline_3);
        stepPipeline4 = findViewById(R.id.step_pipeline_4);

        txtStep1Num = findViewById(R.id.txt_step_1_num);
        txtStep2Num = findViewById(R.id.txt_step_2_num);
        txtStep3Num = findViewById(R.id.txt_step_3_num);
        txtStep4Num = findViewById(R.id.txt_step_4_num);

        txtStep1Title = findViewById(R.id.txt_step_1_title);
        txtStep2Title = findViewById(R.id.txt_step_2_title);
        txtStep3Title = findViewById(R.id.txt_step_3_title);
        txtStep4Title = findViewById(R.id.txt_step_4_title);

        txtTrackTag1 = findViewById(R.id.txt_track_tag_1);
        txtTrackTag2 = findViewById(R.id.txt_track_tag_2);
        txtTrackTag3 = findViewById(R.id.txt_track_tag_3);
    }

    private void load() {
        if (orderId == null || orderId.trim().isEmpty()) {
            Toast.makeText(this, getString(R.string.ed_ord_not_found), Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        db.collection("orders").document(orderId).get().addOnSuccessListener(this::render)
                .addOnFailureListener(e -> Toast.makeText(this, getString(R.string.common_load_failed, e.getMessage()), Toast.LENGTH_LONG).show());
    }

    private void render(DocumentSnapshot d) {
        if (isFinishing() || d == null || !d.exists()) return;

        String client = safe(d.getString("clientName"), "Client");
        currentService = safe(d.getString("service"), "Jasa Kreatif");
        currentPackage = safe(d.getString("packageName"), currentService);
        currentJudul = safe(d.getString("judul"), "Proyek Editing");
        String brief = safe(d.getString("brief"), "Tidak ada catatan brief khusus.");
        String status = safe(d.getString("status"), "Menunggu konfirmasi");

        Long priceVal = d.getLong("hargaMulai");
        if (priceVal == null) priceVal = d.getLong("harga");
        if (priceVal == null) priceVal = d.getLong("price");
        long price = priceVal == null ? 0 : priceVal;
        orderPrice = price;

        long platformFee = (price * 10) / 100;
        long netRevenue = price - platformFee;

        Long progressLong = d.getLong("progress");
        long progressVal = progressLong == null ? 0 : progressLong;
        currentProgress = (int) progressVal;

        String paymentCode = safe(d.getString("paymentCode"), "#ORD-" + (orderId.length() > 6 ? orderId.substring(orderId.length() - 6).toUpperCase(Locale.ROOT) : orderId.toUpperCase(Locale.ROOT)));

        if (btnEditorViewReceipt != null) {
            btnEditorViewReceipt.setOnClickListener(v -> showReceiptDialog(paymentCode, currentJudul, client, currentPackage, price, netRevenue, status));
        }

        if (txtEditorTitle != null) txtEditorTitle.setText(currentJudul);
        if (txtEditorClient != null) txtEditorClient.setText(getString(R.string.ed_ord_client_prefix, client));
        if (txtEditorPackage != null) txtEditorPackage.setText(currentPackage);
        if (txtEditorPrice != null) txtEditorPrice.setText(rupiah(price));
        if (txtEditorNetRevenue != null) txtEditorNetRevenue.setText(rupiah(netRevenue));
        if (txtEditorBrief != null) txtEditorBrief.setText(brief);

        fileBase64 = safe(d.getString("fileBase64"));
        fileUrl = safe(d.getString("fileUrl"));
        fileName = safe(d.getString("fileName"), "file_bahan");
        fileMime = safe(d.getString("fileMime"), "*/*");

        resultBase64 = safe(d.getString("resultBase64"));
        resultUrl = safe(d.getString("resultUrl"));
        resultName = safe(d.getString("resultName"), "hasil_editing");
        resultMime = safe(d.getString("resultMime"), "*/*");

        boolean hasResult = !resultUrl.trim().isEmpty() || !resultBase64.trim().isEmpty();

        // Action Button Visibility Rules based on Order Status
        String stLower = status.toLowerCase(Locale.ROOT);
        boolean isPending = stLower.contains("menunggu") || stLower.contains("konfirmasi") || stLower.contains("pending");
        boolean isDone = stLower.contains("selesai") || stLower.contains("done") || stLower.contains("completed");
        boolean isCancelled = stLower.contains("batal") || stLower.contains("cancel");
        boolean canEditWork = !isPending && !isDone && !isCancelled;
        boolean isRevision = (stLower.contains("revisi") || stLower.contains("revision")) && !isDone && !isCancelled;

        CreativeWorkflowHelper.CreativeWorkflow wf = updateCreativePipeline(d, currentJudul, currentPackage, status, progressVal);
        bindEditorWorkflowControls(wf, canEditWork, isPending, hasResult, status);

        if (btnActionAccept != null) btnActionAccept.setVisibility(isPending ? View.VISIBLE : View.GONE);
        if (btnActionReview != null) btnActionReview.setVisibility(canEditWork ? View.VISIBLE : View.GONE);
        if (btnActionFinish != null) btnActionFinish.setVisibility(canEditWork ? View.VISIBLE : View.GONE);
        if (btnUploadResult != null) btnUploadResult.setVisibility(canEditWork ? View.VISIBLE : View.GONE);
        if (btnAcceptRevisionContainer != null) btnAcceptRevisionContainer.setVisibility(isRevision ? View.VISIBLE : View.GONE);

        boolean hasFile = !fileUrl.isEmpty() || !fileBase64.isEmpty();
        if (btnOpenBahan != null) {
            btnOpenBahan.setVisibility(hasFile ? View.VISIBLE : View.GONE);
            if (txtOpenBahanLabel != null && hasFile) {
                txtOpenBahanLabel.setText(getString(R.string.ed_ord_open_raw_fmt, fileName));
            }
        }

        cloudLink = safe(d.getString("cloudLink"), "");
        if (cloudLink.isEmpty() && brief != null) {
            for (String word : brief.split("\\s+")) {
                if (word.startsWith("http://") || word.startsWith("https://")) {
                    cloudLink = word.trim();
                    break;
                }
            }
        }

        final String finalCloudLink = cloudLink;
        boolean hasCloudLink = !finalCloudLink.isEmpty() && finalCloudLink.startsWith("http");

        if (btnOpenCloudLink != null) {
            btnOpenCloudLink.setVisibility(hasCloudLink ? View.VISIBLE : View.GONE);
            btnOpenCloudLink.setOnClickListener(v -> {
                try {
                    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(finalCloudLink));
                    startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(this, "Gagal membuka link: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        }

        if (btnCopyCloudLink != null) {
            btnCopyCloudLink.setVisibility(hasCloudLink ? View.VISIBLE : View.GONE);
            btnCopyCloudLink.setOnClickListener(v -> {
                try {
                    android.content.ClipboardManager clipboard = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    android.content.ClipData clip = android.content.ClipData.newPlainText("Link Bahan Cloud", finalCloudLink);
                    if (clipboard != null) clipboard.setPrimaryClip(clip);
                    Toast.makeText(this, getString(R.string.ed_ord_copy_cloud_ok), Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Toast.makeText(this, getString(R.string.common_update_failed, e.getMessage()), Toast.LENGTH_SHORT).show();
                }
            });
        }

        if (btnOpenResult != null) {
            btnOpenResult.setVisibility(hasResult ? View.VISIBLE : View.GONE);
            if (txtOpenResultLabel != null && hasResult) {
                txtOpenResultLabel.setText(getString(R.string.ed_ord_open_result_fmt, resultName));
            }
        }

        View btnSendResultLink = findViewById(R.id.btn_send_result_link);
        if (btnSendResultLink != null) {
            btnSendResultLink.setVisibility(canEditWork ? View.VISIBLE : View.GONE);
            btnSendResultLink.setOnClickListener(v -> showResultLinkDialog());
        }

        View btnUpdateProgress = findViewById(R.id.btn_update_progress);
        if (btnUpdateProgress != null) {
            btnUpdateProgress.setVisibility(canEditWork ? View.VISIBLE : View.GONE);
            btnUpdateProgress.setOnClickListener(v -> showProgressDialog());
        }
    }

    private void pickResult() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        startActivityForResult(i, REQ_RESULT);
    }

    @Override
    protected void onActivityResult(int r, int c, Intent data) {
        super.onActivityResult(r, c, data);
        if (r == REQ_RESULT && c == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            Toast.makeText(this, getString(R.string.ed_ord_uploading_result), Toast.LENGTH_SHORT).show();

            CloudinaryUtil.uploadUri(this, uri, "mediamatch/hasil_editor", new CloudinaryUtil.Callback() {
                @Override
                public void onSuccess(String url, String publicId, String name, String mime) {
                    Map<String, Object> m = new HashMap<>();
                    m.put("resultName", name);
                    m.put("resultMime", mime);
                    m.put("resultUrl", url);
                    m.put("resultBase64", "");
                    m.put("status", "Review Client");
                    m.put("progress", 90);
                    m.put("updatedAt", FieldValue.serverTimestamp());

                    db.collection("orders").document(orderId).update(m).addOnSuccessListener(v -> {
                        Toast.makeText(EditorOrderDetailActivity.this, getString(R.string.ed_ord_result_sent), Toast.LENGTH_SHORT).show();
                        load();
                    });
                }

                @Override
                public void onError(String message) {
                    Toast.makeText(EditorOrderDetailActivity.this, message, Toast.LENGTH_LONG).show();
                }
            });
        }
    }

    private void finishOrder() {
        if (resultUrl == null) resultUrl = "";
        if (resultBase64 == null) resultBase64 = "";
        if (resultUrl.trim().isEmpty() && resultBase64.trim().isEmpty()) {
            Toast.makeText(this, getString(R.string.ed_ord_upload_before_finish), Toast.LENGTH_LONG).show();
            return;
        }
        updateStatus("Selesai", 100);
    }

    private void updateStatus(String status, int progress) {
        db.collection("orders").document(orderId)
                .update("status", status, "progress", progress, "updatedAt", FieldValue.serverTimestamp())
                .addOnSuccessListener(v -> {
                    Toast.makeText(this, getString(R.string.ed_ord_status_updated, LocaleUtil.localizeOrderStatus(this, status)), Toast.LENGTH_SHORT).show();
                    load();
                })
                .addOnFailureListener(e -> Toast.makeText(this, getString(R.string.common_update_failed, e.getMessage()), Toast.LENGTH_SHORT).show());
    }

    private void bindEditorWorkflowControls(CreativeWorkflowHelper.CreativeWorkflow wf, boolean canEditWork, boolean isPending, boolean hasResult, String currentStatus) {
        if (txtWorkflowEditorHint != null) {
            if (canEditWork) {
                txtWorkflowEditorHint.setText(getString(R.string.ed_ord_workflow_hint));
                txtWorkflowEditorHint.setVisibility(View.VISIBLE);
            } else if (isPending) {
                txtWorkflowEditorHint.setText(getString(R.string.ed_ord_wf_pending_note));
                txtWorkflowEditorHint.setVisibility(View.VISIBLE);
            } else {
                txtWorkflowEditorHint.setVisibility(View.GONE);
            }
        }
        if (btnEditWorkflow != null) {
            btnEditWorkflow.setVisibility(canEditWork ? View.VISIBLE : View.GONE);
            btnEditWorkflow.setOnClickListener(canEditWork ? v -> showEditWorkflowDialog(wf) : null);
        }
        View[] steps = {stepPipeline1, stepPipeline2, stepPipeline3, stepPipeline4};
        int[] stageProgress = {25, 55, 80, 100};
        for (int i = 0; i < steps.length; i++) {
            final int idx = i;
            if (steps[i] == null) continue;
            steps[i].setClickable(canEditWork);
            steps[i].setEnabled(canEditWork);
            if (!canEditWork) {
                steps[i].setOnClickListener(null);
                continue;
            }
            steps[i].setOnClickListener(v -> {
                String stageName = (wf.stepTitles != null && idx < wf.stepTitles.length) ? wf.stepTitles[idx] : ("Stage " + (idx + 1));
                if (idx == 3) {
                    if (!hasResult) {
                        Toast.makeText(this, getString(R.string.ed_ord_upload_before_finish), Toast.LENGTH_LONG).show();
                        return;
                    }
                    new androidx.appcompat.app.AlertDialog.Builder(this)
                            .setTitle(getString(R.string.ed_ord_finish_stage_title))
                            .setMessage(getString(R.string.ed_ord_finish_stage_msg))
                            .setPositiveButton(getString(R.string.ed_ord_finish), (d, w) -> finishOrder())
                            .setNegativeButton(getString(R.string.common_cancel), null)
                            .show();
                    return;
                }
                int targetProgress = stageProgress[idx];
                String nextStatus = (idx == 2 && hasResult) ? "Review Client" : "Diproses";
                if (idx == 2 && currentStatus.toLowerCase(Locale.ROOT).contains("review")) {
                    nextStatus = "Review Client";
                }
                db.collection("orders").document(orderId)
                        .update("status", nextStatus, "progress", targetProgress, "updatedAt", FieldValue.serverTimestamp())
                        .addOnSuccessListener(x -> {
                            Toast.makeText(this, getString(R.string.ed_ord_workflow_stage_updated, stageName, targetProgress), Toast.LENGTH_SHORT).show();
                            load();
                        })
                        .addOnFailureListener(e -> Toast.makeText(this, getString(R.string.common_update_failed, e.getMessage()), Toast.LENGTH_SHORT).show());
            });
        }
    }

    private String rupiah(long v) {
        return NumberFormat.getCurrencyInstance(new Locale("in", "ID")).format(v).replace(",00", "");
    }

    private String safe(String v) { return v == null ? "" : v; }
    private String safe(String v, String f) { return v == null || v.trim().isEmpty() ? f : v; }

    private void showResultLinkDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22), dp(22), dp(22), dp(22));
        box.setBackgroundColor(getResources().getColor(R.color.cardSurface));

        TextView title = new TextView(this);
        title.setText(getString(R.string.ed_ord_send_link_title));
        title.setTextSize(18);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(getResources().getColor(R.color.textPrimary));
        box.addView(title);

        TextView sub = new TextView(this);
        sub.setText(getString(R.string.ed_ord_send_link_sub));
        sub.setTextSize(12);
        sub.setTextColor(getResources().getColor(R.color.textMuted));
        sub.setPadding(0, dp(4), 0, dp(14));
        box.addView(sub);

        EditText inputLink = new EditText(this);
        inputLink.setHint(getString(R.string.ed_ord_send_link_hint));
        inputLink.setInputType(android.text.InputType.TYPE_TEXT_VARIATION_URI);
        inputLink.setTextSize(14);
        inputLink.setTextColor(getResources().getColor(R.color.textPrimary));
        inputLink.setHintTextColor(getResources().getColor(R.color.textMuted));
        inputLink.setBackgroundResource(R.drawable.bg_input);
        inputLink.setPadding(dp(16), dp(12), dp(16), dp(12));
        if (resultUrl != null && !resultUrl.isEmpty()) inputLink.setText(resultUrl);
        box.addView(inputLink);

        androidx.appcompat.app.AlertDialog dialog = new androidx.appcompat.app.AlertDialog.Builder(this)
                .setView(box)
                .setPositiveButton(getString(R.string.ed_ord_send_link), null)
                .setNegativeButton(getString(R.string.common_cancel), null)
                .create();

        dialog.setOnShowListener(d -> {
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setTextColor(getResources().getColor(R.color.colorPrimary));
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_NEGATIVE).setTextColor(getResources().getColor(R.color.textSecondary));
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String link = inputLink.getText().toString().trim();
                if (link.isEmpty()) {
                    inputLink.setError(getString(R.string.ed_ord_send_link_err));
                    return;
                }

                Map<String, Object> m = new HashMap<>();
                m.put("resultUrl", link);
                m.put("resultName", getString(R.string.ed_ord_send_link));
                m.put("status", "Review Client");
                m.put("progress", 90);
                m.put("updatedAt", FieldValue.serverTimestamp());

                db.collection("orders").document(orderId).update(m).addOnSuccessListener(x -> {
                    Toast.makeText(this, getString(R.string.ed_ord_link_sent), Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                    load();
                });
            });
        });

        dialog.show();
    }

    private void showProgressDialog() {
        boolean hasResult = !(resultUrl == null || resultUrl.trim().isEmpty())
                || !(resultBase64 == null || resultBase64.trim().isEmpty());
        int maxAllowed = hasResult ? 100 : 99;
        int initialProgress = Math.min(Math.max(0, currentProgress), maxAllowed);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22), dp(22), dp(22), dp(22));
        box.setBackgroundColor(getResources().getColor(R.color.cardSurface));

        TextView title = new TextView(this);
        title.setText(getString(R.string.ed_ord_progress_title));
        title.setTextSize(18f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(getResources().getColor(R.color.textPrimary));
        box.addView(title);

        TextView sub = new TextView(this);
        sub.setText(getString(R.string.ed_ord_progress_sub));
        sub.setTextSize(12f);
        sub.setTextColor(getResources().getColor(R.color.textMuted));
        sub.setPadding(0, dp(4), 0, dp(14));
        box.addView(sub);

        TextView txtProgressVal = new TextView(this);
        txtProgressVal.setText(initialProgress + "%");
        txtProgressVal.setTextSize(28f);
        txtProgressVal.setTypeface(null, android.graphics.Typeface.BOLD);
        txtProgressVal.setTextColor(getResources().getColor(R.color.colorPrimary));
        txtProgressVal.setGravity(android.view.Gravity.CENTER);
        txtProgressVal.setPadding(0, dp(8), 0, dp(14));
        box.addView(txtProgressVal);

        SeekBar seekBar = new SeekBar(this);
        seekBar.setMax(maxAllowed);
        seekBar.setProgress(initialProgress);
        seekBar.setPadding(dp(16), dp(10), dp(16), dp(10));
        box.addView(seekBar);

        if (!hasResult) {
            TextView capNote = new TextView(this);
            capNote.setText(getString(R.string.ed_ord_progress_cap_hint));
            capNote.setTextSize(11.5f);
            capNote.setTextColor(getResources().getColor(R.color.colorPrimary));
            capNote.setGravity(android.view.Gravity.CENTER);
            capNote.setPadding(0, dp(6), 0, dp(4));
            box.addView(capNote);
        }

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int progress, boolean fromUser) {
                txtProgressVal.setText(progress + "%");
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });

        androidx.appcompat.app.AlertDialog dialog = new androidx.appcompat.app.AlertDialog.Builder(this)
                .setView(box)
                .setPositiveButton(getString(R.string.ed_ord_progress_save), null)
                .setNegativeButton(getString(R.string.common_cancel), null)
                .create();

        dialog.setOnShowListener(d -> {
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setTextColor(getResources().getColor(R.color.colorPrimary));
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_NEGATIVE).setTextColor(getResources().getColor(R.color.textSecondary));
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                int pVal = seekBar.getProgress();
                if (pVal >= 100 && !hasResult) {
                    Toast.makeText(this, getString(R.string.ed_ord_upload_before_100), Toast.LENGTH_LONG).show();
                    return;
                }
                db.collection("orders").document(orderId)
                        .update("progress", pVal, "updatedAt", FieldValue.serverTimestamp())
                        .addOnSuccessListener(x -> {
                            Toast.makeText(this, getString(R.string.ed_ord_progress_updated, pVal), Toast.LENGTH_SHORT).show();
                            dialog.dismiss();
                            load();
                        })
                        .addOnFailureListener(e -> Toast.makeText(this, getString(R.string.common_update_failed, e.getMessage()), Toast.LENGTH_SHORT).show());
            });
        });

        dialog.show();
    }

    private void showEditWorkflowDialog(CreativeWorkflowHelper.CreativeWorkflow wf) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22), dp(22), dp(22), dp(16));
        box.setBackgroundColor(getResources().getColor(R.color.cardSurface));

        TextView title = new TextView(this);
        title.setText(getString(R.string.ed_ord_wf_dialog_title));
        title.setTextSize(18);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(getResources().getColor(R.color.textPrimary));
        box.addView(title);

        TextView sub = new TextView(this);
        sub.setText(getString(R.string.ed_ord_wf_dialog_sub));
        sub.setTextSize(12);
        sub.setTextColor(getResources().getColor(R.color.textMuted));
        sub.setPadding(0, dp(4), 0, dp(12));
        box.addView(sub);

        EditText inputTitle = new EditText(this);
        inputTitle.setHint(getString(R.string.ed_ord_wf_title_hint));
        inputTitle.setText(wf.sectionTitle);
        inputTitle.setSingleLine(true);
        inputTitle.setTextSize(13.5f);
        inputTitle.setTextColor(getResources().getColor(R.color.textPrimary));
        inputTitle.setHintTextColor(getResources().getColor(R.color.textMuted));
        inputTitle.setBackgroundResource(R.drawable.bg_input);
        inputTitle.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(-1, -2);
        tLp.setMargins(0, 0, 0, dp(10));
        box.addView(inputTitle, tLp);

        EditText[] stepInputs = new EditText[4];
        for (int i = 0; i < 4; i++) {
            EditText st = new EditText(this);
            st.setHint(getString(R.string.ed_ord_wf_step_hint, i + 1));
            if (wf.stepTitles != null && i < wf.stepTitles.length) {
                st.setText(wf.stepTitles[i]);
            }
            st.setSingleLine(true);
            st.setTextSize(13.5f);
            st.setTextColor(getResources().getColor(R.color.textPrimary));
            st.setHintTextColor(getResources().getColor(R.color.textMuted));
            st.setBackgroundResource(R.drawable.bg_input);
            st.setPadding(dp(14), dp(10), dp(14), dp(10));
            LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(-1, -2);
            sLp.setMargins(0, 0, 0, dp(8));
            box.addView(st, sLp);
            stepInputs[i] = st;
        }

        androidx.appcompat.app.AlertDialog dialog = new androidx.appcompat.app.AlertDialog.Builder(this)
                .setView(box)
                .setPositiveButton(getString(R.string.common_save), null)
                .setNegativeButton(getString(R.string.common_cancel), null)
                .create();

        dialog.setOnShowListener(d -> {
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setTextColor(getResources().getColor(R.color.colorPrimary));
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_NEGATIVE).setTextColor(getResources().getColor(R.color.textSecondary));
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String customTitle = inputTitle.getText().toString().trim();
                if (customTitle.isEmpty()) customTitle = wf.sectionTitle;

                java.util.List<String> stepsList = new java.util.ArrayList<>();
                for (int i = 0; i < 4; i++) {
                    String val = stepInputs[i].getText().toString().trim();
                    if (val.isEmpty()) {
                        stepInputs[i].setError(getString(R.string.reg_required));
                        return;
                    }
                    stepsList.add(val);
                }

                Map<String, Object> upd = new HashMap<>();
                upd.put("customWorkflowTitle", customTitle);
                upd.put("customWorkflowSteps", stepsList);
                upd.put("updatedAt", FieldValue.serverTimestamp());

                db.collection("orders").document(orderId).update(upd)
                        .addOnSuccessListener(x -> {
                            Toast.makeText(this, getString(R.string.ed_ord_wf_saved), Toast.LENGTH_SHORT).show();
                            dialog.dismiss();
                            load();
                        })
                        .addOnFailureListener(e -> Toast.makeText(this, getString(R.string.common_update_failed, e.getMessage()), Toast.LENGTH_SHORT).show());
            });
        });

        dialog.show();
    }

    private CreativeWorkflowHelper.CreativeWorkflow updateCreativePipeline(DocumentSnapshot doc, String judul, String paket, String status, long progressVal) {
        CreativeWorkflowHelper.CreativeWorkflow wf = CreativeWorkflowHelper.getWorkflow(this, judul, paket);
        CreativeWorkflowHelper.applyCustomWorkflow(wf, doc);
        if (txtPipelineSectionTitle != null) txtPipelineSectionTitle.setText(wf.sectionTitle);

        int stageIndex;
        String stLow = status.toLowerCase(Locale.ROOT);
        if (stLow.contains("selesai") || stLow.contains("done") || stLow.contains("completed")) {
            stageIndex = 3;
        } else if (stLow.contains("review") || progressVal >= 75) {
            stageIndex = 2;
        } else if (progressVal >= 40) {
            stageIndex = 1;
        } else {
            stageIndex = 0;
        }

        if (txtPipelineStageLabel != null) {
            txtPipelineStageLabel.setText(getString(R.string.ed_ord_stage_label, stageIndex + 1));
        }

        View[] steps = {stepPipeline1, stepPipeline2, stepPipeline3, stepPipeline4};
        TextView[] stepNums = {txtStep1Num, txtStep2Num, txtStep3Num, txtStep4Num};
        TextView[] stepTitles = {txtStep1Title, txtStep2Title, txtStep3Title, txtStep4Title};

        for (int i = 0; i < 4; i++) {
            if (stepNums[i] != null && wf.stepCodes != null && i < wf.stepCodes.length) {
                stepNums[i].setText(wf.stepCodes[i]);
            }
            if (stepTitles[i] != null && wf.stepTitles != null && i < wf.stepTitles.length) {
                stepTitles[i].setText(wf.stepTitles[i]);
            }
            if (steps[i] != null) {
                boolean isCurrentOrPast = (i <= stageIndex);
                steps[i].setBackgroundResource(isCurrentOrPast ? R.drawable.bg_pipeline_step_active : R.drawable.bg_pipeline_step_inactive);
                int textColor = isCurrentOrPast ? Color.WHITE : getResources().getColor(R.color.textMuted);
                if (stepNums[i] != null) stepNums[i].setTextColor(textColor);
                if (stepTitles[i] != null) stepTitles[i].setTextColor(textColor);
            }
        }

        TextView[] tags = {txtTrackTag1, txtTrackTag2, txtTrackTag3};
        for (int i = 0; i < 3; i++) {
            if (tags[i] != null) {
                if (wf.tags != null && i < wf.tags.length) {
                    tags[i].setVisibility(View.VISIBLE);
                    tags[i].setText(wf.tags[i]);
                    if (wf.tagBgDrawables != null && i < wf.tagBgDrawables.length) {
                        tags[i].setBackgroundResource(wf.tagBgDrawables[i]);
                    }
                    if (wf.tagColors != null && i < wf.tagColors.length) {
                        tags[i].setTextColor(wf.tagColors[i]);
                    }
                } else {
                    tags[i].setVisibility(View.GONE);
                }
            }
        }
        return wf;
    }

    private void showReceiptDialog(String paymentCode, String judul, String client, String paket, long price, long netRevenue, String status) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22), dp(22), dp(22), dp(22));
        box.setBackgroundColor(getResources().getColor(R.color.cardSurface));

        TextView title = text(getString(R.string.ed_ord_receipt_title), 16, getResources().getColor(R.color.colorPrimary), true);
        title.setGravity(android.view.Gravity.CENTER);
        box.addView(title);

        TextView sub = text(getString(R.string.ed_ord_receipt_sub), 12, getResources().getColor(R.color.textMuted), false);
        sub.setGravity(android.view.Gravity.CENTER);
        sub.setPadding(0, dp(2), 0, dp(14));
        box.addView(sub);

        View div1 = new View(this);
        div1.setBackgroundColor(getResources().getColor(R.color.borderLight));
        box.addView(div1, new LinearLayout.LayoutParams(-1, dp(1)));

        LinearLayout rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        rows.setPadding(0, dp(12), 0, dp(12));

        rows.addView(createReceiptRow(getString(R.string.order_tx_code), paymentCode, true));
        rows.addView(createReceiptRow(getString(R.string.ed_ord_receipt_client), client, false));
        rows.addView(createReceiptRow(getString(R.string.ed_ord_receipt_pkg), paket, false));
        rows.addView(createReceiptRow(getString(R.string.ed_ord_receipt_proj), judul, false));
        rows.addView(createReceiptRow(getString(R.string.ed_ord_contract), rupiah(price), false));
        rows.addView(createReceiptRow(getString(R.string.ed_ord_net), rupiah(netRevenue), true));
        rows.addView(createReceiptRow(getString(R.string.ed_ord_receipt_status), LocaleUtil.localizeOrderStatus(this, status), false));

        box.addView(rows);

        View div2 = new View(this);
        div2.setBackgroundColor(getResources().getColor(R.color.borderLight));
        box.addView(div2, new LinearLayout.LayoutParams(-1, dp(1)));

        TextView note = text(getString(R.string.ed_ord_receipt_note), 11, getResources().getColor(R.color.textMuted), false);
        note.setGravity(android.view.Gravity.CENTER);
        note.setPadding(0, dp(12), 0, dp(16));
        box.addView(note);

        androidx.appcompat.app.AlertDialog dialog = new androidx.appcompat.app.AlertDialog.Builder(this)
                .setView(box)
                .setPositiveButton(getString(R.string.common_close), null)
                .create();

        dialog.setOnShowListener(d -> {
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setTextColor(getResources().getColor(R.color.colorPrimary));
        });
        dialog.show();
    }

    private View createReceiptRow(String label, String value, boolean isBold) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(4), 0, dp(4));

        TextView lbl = text(label, 12, getResources().getColor(R.color.textMuted), false);
        lbl.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(lbl);

        TextView val = text(value, 12, getResources().getColor(R.color.textPrimary), isBold);
        val.setGravity(android.view.Gravity.END);
        row.addView(val);

        return row;
    }

    private TextView text(String s, int size, int colorInt, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(s);
        tv.setTextSize(size);
        tv.setTextColor(colorInt);
        if (bold) tv.setTypeface(null, 1);
        return tv;
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }
}
