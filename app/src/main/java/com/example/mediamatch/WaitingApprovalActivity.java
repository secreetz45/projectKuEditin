package com.example.mediamatch;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

public class WaitingApprovalActivity extends androidx.appcompat.app.AppCompatActivity {
    private ListenerRegistration statusListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_waiting_approval);

        findViewById(R.id.btn_logout_waiting).setOnClickListener(v -> LogoutUtil.logout(this));

        listenForApproval();
    }

    private void listenForApproval() {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) return;
        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();

        statusListener = FirebaseFirestore.getInstance()
                .collection("user")
                .document(uid)
                .addSnapshotListener((snapshot, e) -> {
                    if (isFinishing() || isDestroyed() || e != null || snapshot == null || !snapshot.exists()) return;

                    boolean isApproved = checkEditorApproved(snapshot);
                    String status = snapshot.getString("status");

                    if (isApproved) {
                        if (statusListener != null) {
                            statusListener.remove();
                            statusListener = null;
                        }
                        Toast.makeText(this, "Selamat! Akun editor Anda telah disetujui HRD.", Toast.LENGTH_LONG).show();
                        Intent i = new Intent(this, EditorHomeActivity.class);
                        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(i);
                        finish();
                    } else if ("rejected".equalsIgnoreCase(status) || "ditolak".equalsIgnoreCase(status)) {
                        if (statusListener != null) {
                            statusListener.remove();
                            statusListener = null;
                        }
                        String reason = snapshot.getString("rejectedReason");
                        try { FirebaseAuth.getInstance().signOut(); } catch (Exception ignored) {}
                        LogoutUtil.clearManualLogout(this);
                        String msg = (reason != null && !reason.trim().isEmpty())
                                ? getString(R.string.account_rejected_desc) + "\n\n" + reason.trim()
                                : getString(R.string.account_rejected_desc);
                        new androidx.appcompat.app.AlertDialog.Builder(this)
                                .setTitle(R.string.account_rejected_title)
                                .setMessage(msg)
                                .setCancelable(false)
                                .setPositiveButton(android.R.string.ok, (d, w) -> {
                                    Intent i = new Intent(this, MainActivity.class);
                                    i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                    startActivity(i);
                                    finish();
                                })
                                .show();
                    }
                });
    }

    private boolean checkEditorApproved(DocumentSnapshot snapshot) {
        if (snapshot == null || !snapshot.exists()) return false;
        Boolean approvedObj = snapshot.getBoolean("isApproved");
        if (approvedObj == null) approvedObj = snapshot.getBoolean("isVerified");
        if (approvedObj == null) approvedObj = snapshot.getBoolean("isBestEditor");
        if (approvedObj != null && approvedObj) return true;

        String status = snapshot.getString("status");
        if (status == null || status.trim().isEmpty()) return true;

        String s = status.toLowerCase().trim();
        return !"pending_hrd".equals(s) && !"pending".equals(s) && !"rejected".equals(s) && !"ditolak".equals(s) && !"banned".equals(s);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (statusListener != null) {
            statusListener.remove();
        }
    }

    @Override
    public void onBackPressed() {
        moveTaskToBack(true);
    }
}
