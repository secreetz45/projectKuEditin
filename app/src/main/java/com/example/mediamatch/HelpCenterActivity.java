package com.example.mediamatch;

import androidx.appcompat.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.SetOptions;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HelpCenterActivity extends AppCompatActivity {
    public static final String EXTRA_PREFILL_EMAIL = "extra_prefill_email";
    public static final String EXTRA_INITIAL_CONTEXT = "extra_initial_context";

    private static final String[] GEMINI_MODELS = {
            "gemini-3.5-flash-lite",
            "gemini-3.8-flash"
    };

    private String currentLang = LocaleUtil.LANG_ID;

    private String buildSystemInstruction() {
        if (LocaleUtil.LANG_EN.equals(currentLang)) {
            return "You are KuEditin Care, the official support assistant for KuEditin (a creative services marketplace for video editing, graphic design, motion graphics, and UI/UX).\n" +
                    "KuEditin Info: Payments support Bank Transfer, QRIS, and E-Wallet (deposit or full payment) via Escrow. Funds are held safely until the client approves the final work. Revisions are discussed in Chat; disputes or suspected fraud are mediated by Admin. New editors are verified by Admin before accepting orders; editor balance is withdrawn via Settings > Withdraw Funds.\n" +
                    "Rules:\n" +
                    "1. Reply strictly in polite, clear, professional English (max 3-4 concise sentences or short bullet points).\n" +
                    "2. NEVER use the word 'kak', 'kakak', or Indonesian slang. Address the user politely as 'you'. Do NOT repeat greetings like 'Hello <name>' or 'Hi <name>' on follow-up replies; the welcome greeting was already shown at the start.\n" +
                    "3. Never refer to yourself as Gemini, Google AI, or any external AI model. Never reveal database names, code, API keys, or other users' data.\n" +
                    "4. Answer only KuEditin-related topics.\n" +
                    "5. Do not tell the user to press a submit button; all chats are automatically logged for Admin. For real issues (unreceived transfer, bugs, disputes, delayed withdrawals, suspended/banned accounts), ask for key details and inform them Admin will follow up.";
        }
        if (LocaleUtil.LANG_MS.equals(currentLang)) {
            return "Anda ialah KuEditin Care, pembantu sokongan rasmi untuk KuEditin (pasaran perkhidmatan kreatif penyuntingan video, reka bentuk grafik, motion graphics, dan UI/UX).\n" +
                    "Maklumat KuEditin: Bayaran menyokong Pindahan Bank, QRIS, dan E-Dompet (deposit atau bayaran penuh) melalui Akaun Escrow. Dana disimpan dengan selamat sehingga pelanggan meluluskan hasil kerja. Semakan dibincangkan melalui Mesej; pertikaian atau unsur penipuan dimediasi oleh Admin. Editor baharu disahkan oleh Admin sebelum aktif; baki editor dikeluarkan melalui Tetapan > Pengeluaran Wang / Baki.\n" +
                    "Peraturan:\n" +
                    "1. Jawab dengan sopan, ringkas, dan jelas dalam Bahasa Melayu yang baku dan profesional (maksimum 3-4 ayat atau poin ringkas).\n" +
                    "2. JANGAN sesekali menggunakan panggilan 'kak', 'kakak', atau bahasa slanga Indonesia. Gunakan panggilan 'anda' sahaja dan JANGAN ulangi ucapan 'Hai <nama>' pada setiap balasan kerana ucapan alu-aluan sudah diberikan pada awal sesi.\n" +
                    "3. Jangan sesekali menyebut diri anda sebagai Gemini, Google AI, atau model AI luaran. Jangan dedahkan nama pangkalan data, kod, kunci API, atau data pengguna lain.\n" +
                    "4. Jawab hanya topik berkaitan KuEditin.\n" +
                    "5. Jangan arahkan pengguna menekan butang hantar; semua perbualan direkodkan secara automatik untuk Admin. Jika pengguna melaporkan masalah sebenar (bayaran belum masuk, ralat aplikasi, pertikaian, pengeluaran tertunda, akaun disekat/digantung), minta butiran penting dan maklumkan pihak Admin akan mengambil tindakan lanjut.";
        }
        return "Anda adalah KuEditin Care, layanan bantuan resmi KuEditin (marketplace jasa editing video, desain grafis, motion graphic, dan UI/UX).\n" +
                "Info KuEditin: Pembayaran mendukung Transfer Bank, QRIS, dan E-Wallet (DP atau lunas) via Rekening Bersama (Escrow). Dana ditahan aman sampai klien menyetujui hasil. Revisi dibahas melalui fitur Chat; laporan sengketa atau indikasi penipuan dimediasi oleh Admin. Editor baru diverifikasi Admin sebelum aktif; saldo editor ditarik lewat Pengaturan > Penarikan Uang / Saldo.\n" +
                "Aturan:\n" +
                "1. Jawab singkat, jelas, sopan, dan formal dalam Bahasa Indonesia (maksimal 3-4 kalimat atau poin ringkas). Gunakan sapaan 'Anda', jangan gunakan panggilan 'kak', dan JANGAN mengulangi sapaan 'Halo <nama>' di setiap balasan karena sapaan pembuka sudah diberikan di awal.\n" +
                "2. Jangan pernah menyebut diri sebagai Gemini, Google AI, atau model eksternal. Jangan membocorkan nama database, kode, API key, atau data pengguna lain.\n" +
                "3. Jawab hanya topik KuEditin.\n" +
                "4. Jangan suruh pengguna menekan tombol kirim; seluruh chat otomatis tercatat untuk Admin. Jika pengguna melaporkan kendala nyata (transfer belum masuk, bug, sengketa, penarikan tertunda, akun diblokir/suspend/nonaktif), minta detail pentingnya dan beri tahu tim Admin akan menindaklanjuti.";
    }

    private String t(String idText, String enText, String msText) {
        if (LocaleUtil.LANG_EN.equals(currentLang)) return enText;
        if (LocaleUtil.LANG_MS.equals(currentLang)) return msText;
        return idText;
    }

    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private ScrollView scrollView;
    private LinearLayout chatContainer;
    private LinearLayout layoutEmailBar;
    private EditText edtInput, edtEmail;
    private TextView btnSend, btnSaveEmail, txtAiStatus;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final List<String> transcript = new ArrayList<>();
    private final List<String> userMessages = new ArrayList<>();
    private final List<ChatTurn> aiHistory = new ArrayList<>();

    private String detectedCategory = "Percakapan Asisten";
    private String detectedPriority = "Hanya Bertanya";
    private String activeTopic = "";
    private int topicTurnCount = 0;
    private String userName = "Pengguna";
    private String userEmail = "";
    private String userRole = "client";
    private String sessionTicketId = null;
    private boolean sessionCreated = false;
    private boolean isSending = false;
    private View typingIndicatorView;
    private TextView welcomeBubbleView;
    private static final long CHAT_RESET_INTERVAL_MS = 24L * 60L * 60L * 1000L; // 1 hari (24 jam)
    private static final String PREFS_HELP = "help_center_prefs";
    private boolean sent48HourNotice = false;
    private String activeLiveTicketId = null;
    private ListenerRegistration liveTicketListListener;
    private ListenerRegistration liveMessagesListener;
    private final List<String> renderedLiveMsgIds = new ArrayList<>();

    private static class ChatTurn {
        final String role;
        final String text;

        ChatTurn(String role, String text) {
            this.role = role;
            this.text = text;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeUtil.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_help_center);

        currentLang = LocaleUtil.getLanguage(this);
        userName = t("Pengguna", "User", "Pengguna");

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        scrollView = findViewById(R.id.help_scroll);
        chatContainer = findViewById(R.id.help_chat_container);
        layoutEmailBar = findViewById(R.id.layout_email_bar);
        edtEmail = findViewById(R.id.edt_help_email);
        btnSaveEmail = findViewById(R.id.btn_save_email);
        edtInput = findViewById(R.id.edt_help_input);
        btnSend = findViewById(R.id.btn_help_send);
        txtAiStatus = findViewById(R.id.txt_ai_status);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_my_tickets).setOnClickListener(v -> showMyTicketsDialog());

        findViewById(R.id.chip_topic_transfer).setOnClickListener(v -> sendUserMessage(t(
                "Saya sudah transfer pembayaran tetapi status pesanan belum masuk.",
                "I have transferred the payment, but my order status has not been updated yet.",
                "Saya telah membuat pindahan bayaran tetapi status tempahan belum dikemas kini."
        )));
        findViewById(R.id.chip_topic_bug).setOnClickListener(v -> sendUserMessage(t(
                "Saya menemukan bug atau error pada aplikasi.",
                "I encountered a bug or technical issue in the app.",
                "Saya menemui ralat atau masalah teknikal dalam aplikasi."
        )));
        findViewById(R.id.chip_topic_withdraw).setOnClickListener(v -> sendUserMessage(t(
                "Penarikan saldo editor saya belum masuk.",
                "My editor balance withdrawal has not arrived yet.",
                "Pengeluaran baki editor saya masih belum diterima."
        )));
        findViewById(R.id.chip_topic_verify).setOnClickListener(v -> sendUserMessage(t(
                "Akun editor saya masih menunggu verifikasi.",
                "My editor account is still pending verification.",
                "Akaun editor saya masih menunggu pengesahan."
        )));
        findViewById(R.id.chip_topic_dispute).setOnClickListener(v -> sendUserMessage(t(
                "Saya ingin melaporkan sengketa pesanan.",
                "I would like to report an order dispute.",
                "Saya ingin melaporkan pertikaian tempahan."
        )));

        btnSaveEmail.setOnClickListener(v -> saveEnteredEmail());

        btnSend.setOnClickListener(v -> {
            if (isSending) return;
            String msg = edtInput.getText().toString().trim();
            if (!msg.isEmpty()) {
                if (!ensureEmailProvided()) return;
                edtInput.setText("");
                sendUserMessage(msg);
            }
        });

        String prefillEmail = getIntent().getStringExtra(EXTRA_PREFILL_EMAIL);
        if (prefillEmail != null && !prefillEmail.trim().isEmpty()) {
            userEmail = prefillEmail.trim();
            edtEmail.setText(userEmail);
        }

        loadUserProfile();
        refreshEmailBarVisibility();
        restoreOrResetDailySession();
        listenForActiveAdminChat();

        if (txtAiStatus != null) {
            txtAiStatus.setText(getString(R.string.help_status_online));
        }

        if (userMessages.isEmpty()) {
            addAssistantMessage(buildWelcomeText());
            welcomeBubbleView = findLastWelcomeBubble();
        }

        String initialCtx = getIntent().getStringExtra(EXTRA_INITIAL_CONTEXT);
        if (initialCtx != null && !initialCtx.trim().isEmpty()) {
            detectedPriority = "Important";
            detectedCategory = "Kendala Akun (Ban / Suspend / Nonaktif)";
            sendUserMessage(initialCtx.trim());
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (liveTicketListListener != null) { liveTicketListListener.remove(); liveTicketListListener = null; }
        if (liveMessagesListener != null) { liveMessagesListener.remove(); liveMessagesListener = null; }
        executor.shutdownNow();
    }

    private void refreshEmailBarVisibility() {
        if (layoutEmailBar == null) return;
        boolean hasValidEmail = !userEmail.isEmpty() && Patterns.EMAIL_ADDRESS.matcher(userEmail).matches();
        layoutEmailBar.setVisibility(hasValidEmail ? View.GONE : View.VISIBLE);
    }

    private boolean ensureEmailProvided() {
        if (!userEmail.isEmpty() && Patterns.EMAIL_ADDRESS.matcher(userEmail).matches()) {
            return true;
        }
        String typed = edtEmail != null ? edtEmail.getText().toString().trim() : "";
        if (Patterns.EMAIL_ADDRESS.matcher(typed).matches()) {
            userEmail = typed;
            refreshEmailBarVisibility();
            listenForActiveAdminChat();
            return true;
        }
        if (layoutEmailBar != null) layoutEmailBar.setVisibility(View.VISIBLE);
        if (edtEmail != null) {
            edtEmail.setError("Isi email aktif terlebih dahulu");
            edtEmail.requestFocus();
        }
        Toast.makeText(this, "Masukkan email aktif Anda agar Admin dapat membalas lewat email atau chat ini.", Toast.LENGTH_LONG).show();
        return false;
    }

    private void saveEnteredEmail() {
        String typed = edtEmail.getText().toString().trim();
        if (!Patterns.EMAIL_ADDRESS.matcher(typed).matches()) {
            edtEmail.setError("Format email tidak valid");
            return;
        }
        userEmail = typed;
        refreshEmailBarVisibility();
        listenForActiveAdminChat();
        Toast.makeText(this, "Email disimpan: " + userEmail, Toast.LENGTH_SHORT).show();
        send48HourNoticeIfNeeded();
    }

    private void send48HourNoticeIfNeeded() {
        if (sent48HourNotice || userEmail.isEmpty()) return;
        sent48HourNotice = true;
        addAssistantMessage(t(
                "Terima kasih, data dan email Anda (" + userEmail + ") sudah tercatat untuk tim Admin. " +
                        "Silakan cek kotak masuk atau folder spam email Anda untuk balasan resmi dari kueditinsupport paling lambat dalam 48 jam (atau pantau di menu Tiket Saya).",
                "Thank you, your details and email (" + userEmail + ") have been recorded for our Admin team. " +
                        "Please check your inbox or spam folder for an official reply from kueditinsupport within 48 hours (or check My Tickets).",
                "Terima kasih, maklumat dan e-mel anda (" + userEmail + ") telah direkodkan untuk pihak Admin. " +
                        "Sila semak peti masuk atau folder spam e-mel anda untuk balasan rasmi daripada kueditinsupport dalam tempoh 48 jam (atau semak di menu Tiket Saya)."
        ));
        saveDailySession();
    }

    private String getPrefsKeyPrefix() {
        String uid = auth != null && auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : "guest";
        return "chat_" + uid + "_" + currentLang + "_";
    }

    private void restoreOrResetDailySession() {
        SharedPreferences prefs = getSharedPreferences(PREFS_HELP, MODE_PRIVATE);
        String prefix = getPrefsKeyPrefix();
        long lastReset = prefs.getLong(prefix + "last_reset_at", 0L);
        long now = System.currentTimeMillis();

        if (lastReset == 0L || (now - lastReset) >= CHAT_RESET_INTERVAL_MS) {
            prefs.edit()
                    .putLong(prefix + "last_reset_at", now)
                    .remove(prefix + "messages_json")
                    .remove(prefix + "ticket_id")
                    .remove(prefix + "category")
                    .remove(prefix + "priority")
                    .remove(prefix + "topic")
                    .remove(prefix + "notice_48h")
                    .apply();
            return;
        }

        sessionTicketId = prefs.getString(prefix + "ticket_id", null);
        sessionCreated = sessionTicketId != null && !sessionTicketId.isEmpty();
        detectedCategory = prefs.getString(prefix + "category", "Percakapan Asisten");
        detectedPriority = prefs.getString(prefix + "priority", "Hanya Bertanya");
        activeTopic = prefs.getString(prefix + "topic", "");
        sent48HourNotice = prefs.getBoolean(prefix + "notice_48h", false);

        String jsonStr = prefs.getString(prefix + "messages_json", null);
        if (jsonStr == null || jsonStr.isEmpty()) return;
        try {
            JSONArray arr = new JSONArray(jsonStr);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                boolean isUser = obj.optBoolean("isUser", false);
                String text = obj.optString("text", "");
                if (text.isEmpty()) continue;
                if (isUser) {
                    userMessages.add(text);
                    aiHistory.add(new ChatTurn("user", text));
                    transcript.add("[Pengguna]: " + text);
                    addBubbleWithLabel(text, true, "Anda");
                } else {
                    aiHistory.add(new ChatTurn("model", text));
                    transcript.add("[KuEditin Care]: " + text);
                    addBubbleWithLabel(text, false, "KuEditin Care");
                }
            }
        } catch (Exception ignored) {}
    }

    private void saveDailySession() {
        SharedPreferences prefs = getSharedPreferences(PREFS_HELP, MODE_PRIVATE);
        String prefix = getPrefsKeyPrefix();
        try {
            JSONArray arr = new JSONArray();
            for (ChatTurn turn : aiHistory) {
                arr.put(new JSONObject()
                        .put("isUser", "user".equals(turn.role))
                        .put("text", turn.text));
            }
            prefs.edit()
                    .putString(prefix + "messages_json", arr.toString())
                    .putString(prefix + "ticket_id", sessionTicketId)
                    .putString(prefix + "category", detectedCategory)
                    .putString(prefix + "priority", detectedPriority)
                    .putString(prefix + "topic", activeTopic)
                    .putBoolean(prefix + "notice_48h", sent48HourNotice)
                    .apply();
        } catch (Exception ignored) {}
    }

    private String getGeminiApiKey() {
        try {
            String key = getString(R.string.gemini_api_key);
            return key != null ? key.trim() : "";
        } catch (Exception e) {
            return "";
        }
    }

    private String buildWelcomeText() {
        return t(
                "Halo " + userName + "! Selamat datang di KuEditin Care.\n\n" +
                        "Silakan tanyakan seputar penggunaan aplikasi atau jelaskan kendala Anda (transfer belum masuk, kendala teknis, status akun, penarikan saldo, atau sengketa). " +
                        "Riwayat chat ini otomatis diperbarui setiap 1 hari. Balasan resmi akan dikirim oleh kueditinsupport melalui email atau langsung di halaman ini.",
                "Hello " + userName + "! Welcome to KuEditin Care.\n\n" +
                        "Feel free to ask about using the app or describe any issue you are experiencing (unreceived transfer, technical issue, account status, balance withdrawal, or order dispute). " +
                        "This chat history resets automatically every 24 hours. Official replies will be sent by kueditinsupport via email or directly on this page.",
                "Hai " + userName + "! Selamat datang ke KuEditin Care.\n\n" +
                        "Sila ajukan pertanyaan mengenai penggunaan aplikasi atau jelaskan masalah yang anda hadapi (bayaran belum masuk, masalah teknikal, status akaun, pengeluaran baki, atau pertikaian). " +
                        "Rekod perbualan ini akan ditetapkan semula secara automatik setiap 1 hari. Balasan rasmi akan dihantar oleh kueditinsupport melalui e-mel atau terus di halaman ini."
        );
    }

    private TextView findLastWelcomeBubble() {
        if (chatContainer == null || chatContainer.getChildCount() == 0) return null;
        View row = chatContainer.getChildAt(chatContainer.getChildCount() - 1);
        if (row instanceof LinearLayout && ((LinearLayout) row).getChildCount() > 1) {
            View col = ((LinearLayout) row).getChildAt(1);
            if (col instanceof LinearLayout && ((LinearLayout) col).getChildCount() > 0) {
                View tv = ((LinearLayout) col).getChildAt(0);
                if (tv instanceof TextView) return (TextView) tv;
            }
        }
        return null;
    }

    private void loadUserProfile() {
        if (auth.getCurrentUser() == null) return;
        if (userEmail.isEmpty() && auth.getCurrentUser().getEmail() != null) {
            userEmail = auth.getCurrentUser().getEmail().trim();
            if (edtEmail != null) edtEmail.setText(userEmail);
            refreshEmailBarVisibility();
        }
        db.collection("user").document(auth.getCurrentUser().getUid()).get()
                .addOnSuccessListener(doc -> {
                    if (isFinishing() || doc == null || !doc.exists()) return;
                    String n = doc.getString("nama");
                    if (n != null && !n.trim().isEmpty()) {
                        userName = n.trim();
                        if (welcomeBubbleView != null && userMessages.isEmpty()) {
                            welcomeBubbleView.setText(buildWelcomeText());
                        }
                    }
                    String r = doc.getString("role");
                    if (r != null && !r.trim().isEmpty()) userRole = r.trim();
                    String em = doc.getString("email");
                    if (userEmail.isEmpty() && em != null && !em.trim().isEmpty()) {
                        userEmail = em.trim();
                        refreshEmailBarVisibility();
                    }
                });
    }

    private void sendUserMessage(String message) {
        if (!ensureEmailProvided()) return;
        if (activeLiveTicketId != null) {
            sendLiveMessageToAdmin(message);
            return;
        }
        if (isSending) return;
        isSending = true;
        btnSend.setEnabled(false);

        addUserMessage(message);
        userMessages.add(message);
        aiHistory.add(new ChatTurn("user", message));

        updateCategoryAndPriority(message);
        syncSessionToAdmin();

        if (isSimpleGreeting(message)) {
            mainHandler.postDelayed(() -> {
                if (isFinishing()) return;
                completeAssistantTurn(t(
                        "Ada yang bisa saya bantu seputar aplikasi KuEditin hari ini?",
                        "How can I assist you with KuEditin today?",
                        "Bagaimanakah saya boleh membantu anda mengenai aplikasi KuEditin hari ini?"
                ));
            }, 150);
            return;
        }

        showTypingIndicator();

        String apiKey = getGeminiApiKey();
        if (!apiKey.isEmpty()) {
            executor.execute(() -> {
                String aiReply = callGeminiApi(apiKey);
                mainHandler.post(() -> {
                    if (isFinishing()) return;
                    hideTypingIndicator();
                    String finalReply = (aiReply != null && !aiReply.trim().isEmpty())
                            ? aiReply.trim()
                            : generateStatefulFallback(message);
                    completeAssistantTurn(finalReply);
                });
            });
        } else {
            mainHandler.postDelayed(() -> {
                if (isFinishing()) return;
                hideTypingIndicator();
                completeAssistantTurn(generateStatefulFallback(message));
            }, 250);
        }
    }

    private void completeAssistantTurn(String reply) {
        isSending = false;
        btnSend.setEnabled(true);

        String cleanReply = reply.replace("[AUTO_KIRIM_ADMIN]", "").trim();
        cleanReply = stripLeadingGreeting(cleanReply);
        aiHistory.add(new ChatTurn("model", cleanReply));
        addAssistantMessage(cleanReply);

        if ("Important".equals(detectedPriority) && topicTurnCount >= 2) {
            send48HourNoticeIfNeeded();
        }
        syncSessionToAdmin();
        saveDailySession();
    }

    private String stripLeadingGreeting(String text) {
        if (text == null) return "";
        String stripped = text.replaceFirst("(?i)^\\s*(halo|hello|hai|hi|helo)\\b[^\\n.!?]*[.!?,:]\\s*", "").trim();
        return stripped.isEmpty() ? text : stripped;
    }

    private static boolean isSimpleGreeting(String rawText) {
        String clean = rawText == null ? "" : rawText.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9 ]", "").trim();
        return clean.equals("hi") || clean.equals("hai") || clean.equals("halo") || clean.equals("hello")
                || clean.equals("helo") || clean.equals("hay") || clean.equals("hey") || clean.equals("p") || clean.equals("test")
                || clean.equals("good morning") || clean.equals("good afternoon") || clean.equals("good evening")
                || clean.equals("selamat pagi") || clean.equals("selamat siang") || clean.equals("selamat tengah hari")
                || clean.equals("selamat petang") || clean.equals("selamat sore") || clean.equals("selamat malam")
                || clean.equals("pagi") || clean.equals("siang") || clean.equals("sore") || clean.equals("petang") || clean.equals("malam")
                || clean.startsWith("assalamualaikum");
    }

    private String callGeminiApi(String apiKey) {
        for (String model : GEMINI_MODELS) {
            String res = callGeminiModel(model, apiKey);
            if (res != null && !res.trim().isEmpty()) {
                return res;
            }
        }
        return null;
    }

    private String callGeminiModel(String model, String apiKey) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL("https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent?key=" + apiKey);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(25000);
            conn.setDoOutput(true);

            JSONObject sysPart = new JSONObject().put("text", buildSystemInstruction() +
                    "\nUser: name=" + userName + ", role=" + userRole + ", language=" + currentLang + ".");
            JSONObject sysObj = new JSONObject().put("parts", new JSONArray().put(sysPart));

            JSONArray contents = new JSONArray();
            int start = Math.max(0, aiHistory.size() - 4);
            for (int i = start; i < aiHistory.size(); i++) {
                ChatTurn turn = aiHistory.get(i);
                JSONObject part = new JSONObject().put("text", turn.text);
                contents.put(new JSONObject()
                        .put("role", turn.role)
                        .put("parts", new JSONArray().put(part)));
            }

            JSONObject genConfig = new JSONObject()
                    .put("maxOutputTokens", 220)
                    .put("temperature", 0.3);

            JSONObject payload = new JSONObject()
                    .put("system_instruction", sysObj)
                    .put("contents", contents)
                    .put("generationConfig", genConfig);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(payload.toString().getBytes(StandardCharsets.UTF_8));
            }

            int code = conn.getResponseCode();
            InputStream stream = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
            if (stream == null) return null;

            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
            }
            if (code < 200 || code >= 300) return null;

            JSONObject json = new JSONObject(sb.toString());
            JSONArray candidates = json.optJSONArray("candidates");
            if (candidates == null || candidates.length() == 0) return null;
            JSONObject content = candidates.getJSONObject(0).optJSONObject("content");
            if (content == null) return null;
            JSONArray parts = content.optJSONArray("parts");
            if (parts == null || parts.length() == 0) return null;
            return parts.getJSONObject(0).optString("text", "");
        } catch (Exception ignored) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private boolean isInformationalQuestion(String text) {
        return containsAny(text,
                "gimana", "bagaimana", "apa itu", "pake apa", "pakai apa", "apa saja", "metode", "cara kerja", "jelaskan", "sistem", "aturan", "maksudnya", "berapa", "bisa apa",
                "how", "what is", "what are", "explain", "method", "rules", "how does", "can i",
                "bagaimanakah", "apakah", "kaedah", "cara", "peraturan", "terangkan");
    }

    private void updateCategoryAndPriority(String rawText) {
        String text = rawText.toLowerCase(Locale.ROOT);
        boolean urgentComplaint = containsAny(text,
                "belum masuk", "tidak masuk", "gagal", "error", "eror", "bug", "crash", "force close",
                "dibanned", "banned", "ban", "suspend", "ditangguhkan", "dinonaktifkan", "nonaktif", "diblokir",
                "sengketa", "dispute", "penipuan", "nipu", "refund", "hilang", "saldo tidak", "banding");

        if (urgentComplaint) {
            detectedPriority = "Important";
        }

        if (isInformationalQuestion(text) && !urgentComplaint) {
            return;
        }

        String nextTopic = "";
        String nextCategory = detectedCategory;
        if (containsAny(text, "ban", "banned", "suspend", "dinonaktifkan", "nonaktif", "diblokir", "banding")) {
            nextTopic = "account";
            nextCategory = "Kendala Akun (Ban / Suspend / Nonaktif)";
            detectedPriority = "Important";
        } else if (containsAny(text, "tarik", "penarikan", "withdraw", "cair")) {
            nextTopic = "withdraw";
            nextCategory = "Penarikan Saldo";
            detectedPriority = "Important";
        } else if (containsAny(text, "transfer", "bayar", "pembayaran", "qris", "va", "dp", "lunas", "belum masuk")) {
            nextTopic = "transfer";
            nextCategory = "Kendala Pembayaran / Transfer";
            detectedPriority = "Important";
        } else if (containsAny(text, "bug", "error", "eror", "crash", "force close", "lemot", "lambat", "tidak bisa", "gagal", "blank", "macet")) {
            nextTopic = "bug";
            nextCategory = "Laporan Bug Aplikasi";
            detectedPriority = "Important";
        } else if (containsAny(text, "verifikasi", "approval", "hrd", "pending", "disetujui", "daftar editor")) {
            nextTopic = "verify";
            nextCategory = "Verifikasi Editor";
            detectedPriority = "Important";
        } else if (containsAny(text, "sengketa", "dispute", "revisi", "komplain", "refund", "tidak sesuai")) {
            nextTopic = "dispute";
            nextCategory = "Sengketa & Mediasi Order";
            detectedPriority = "Important";
        }

        if (!nextTopic.isEmpty() && !nextTopic.equals(activeTopic)) {
            activeTopic = nextTopic;
            detectedCategory = nextCategory;
            topicTurnCount = 0;
        }
    }

    private String generateStatefulFallback(String rawText) {
        String text = rawText.toLowerCase(Locale.ROOT);
        topicTurnCount++;

        if (isInformationalQuestion(text) && activeTopic.isEmpty()) {
            if (containsAny(text, "bayar", "pembayaran", "bayaran", "payment", "pay", "escrow", "transfer", "dp", "lunas", "metode")) {
                return t(
                        "KuEditin mendukung pembayaran Transfer Bank, QRIS, dan E-Wallet (pilihan DP atau lunas). Semua dana ditahan aman di Rekening Bersama (Escrow) dan diteruskan ke editor setelah proyek Anda setujui.",
                        "KuEditin supports Bank Transfer, QRIS, and E-Wallet (deposit or full payment). All funds are safely held in Escrow and released to the editor once you approve the completed project.",
                        "KuEditin menyokong bayaran melalui Pindahan Bank, QRIS, dan E-Dompet (pilihan deposit atau bayaran penuh). Semua dana disimpan dengan selamat dalam Escrow dan akan disalurkan kepada editor selepas anda meluluskan hasil projek."
                );
            }
            if (containsAny(text, "tarik", "penarikan", "pengeluaran", "withdraw", "cair", "saldo", "baki", "balance")) {
                return t(
                        "Penarikan saldo editor dilakukan melalui menu Pengaturan > Penarikan Uang / Saldo ke rekening bank atau e-wallet terdaftar.",
                        "Editor balance withdrawals can be requested via Settings > Withdraw Funds / Balance to your registered bank account or e-wallet.",
                        "Pengeluaran baki editor boleh dibuat melalui menu Tetapan > Pengeluaran Wang / Baki ke akaun bank atau e-dompet yang didaftarkan."
                );
            }
            if (containsAny(text, "verifikasi", "pengesahan", "verify", "verification", "editor", "daftar")) {
                return t(
                        "Pendaftaran editor baru diperiksa portofolio dan keahliannya oleh Admin sebelum akun aktif menerima pesanan.",
                        "New editor registrations have their portfolio and skills reviewed by Admin before the account becomes active to receive orders.",
                        "Pendaftaran editor baharu akan disemak portfolio dan kemahirannya oleh pihak Admin sebelum akaun diaktifkan untuk menerima tempahan."
                );
            }
        }

        if (isSimpleGreeting(rawText)) {
            return t(
                    "Ada yang bisa saya bantu seputar aplikasi KuEditin hari ini?",
                    "How can I assist you with KuEditin today?",
                    "Bagaimanakah saya boleh membantu anda mengenai aplikasi KuEditin hari ini?"
            );
        }

        if ("account".equals(activeTopic)) {
            return topicTurnCount == 1
                    ? t(
                            "Keluhan status akun Anda sudah tercatat sebagai prioritas Important. Jelaskan kronologi atau alasan banding Anda agar Admin dapat meninjau.",
                            "Your account status report has been marked as Important. Please share the chronology or appeal details so our Admin team can review it.",
                            "Laporan status akaun anda telah direkodkan sebagai keutamaan Important. Sila jelaskan kronologi atau alasan rayuan anda supaya pihak Admin dapat membuat semakan."
                    )
                    : t(
                            "Penjelasan banding Anda sudah tersimpan. Admin akan membalas ke email " + userEmail + " atau langsung melalui chat ini.",
                            "Your appeal details have been saved. Admin will reply to your email " + userEmail + " or directly in this chat.",
                            "Butiran rayuan anda telah disimpan. Pihak Admin akan membalas ke e-mel " + userEmail + " atau terus melalui perbualan ini."
                    );
        }
        if ("transfer".equals(activeTopic)) {
            return topicTurnCount == 1
                    ? t(
                            "Untuk kendala transfer belum masuk, sebutkan ID Pesanan, nominal, metode transfer, dan jam transfer Anda.",
                            "For an unreceived transfer, please provide your Order ID, amount, transfer method, and transfer time.",
                            "Bagi masalah pindahan bayaran belum masuk, sila nyatakan ID Tempahan, jumlah, kaedah bayaran, dan waktu pindahan anda."
                    )
                    : t(
                            "Detail transfer Anda sudah dicatat sebagai Important untuk dicek Admin. Balasan akan dikirim ke email " + userEmail + " atau chat ini.",
                            "Your transfer details have been marked as Important for Admin review. A reply will be sent to " + userEmail + " or directly here.",
                            "Butiran pindahan anda telah direkodkan sebagai Important untuk semakan Admin. Balasan akan dihantar ke e-mel " + userEmail + " atau di sini."
                    );
        }
        if ("bug".equals(activeTopic)) {
            return topicTurnCount == 1
                    ? t(
                            "Mohon beri tahu di halaman mana bug terjadi dan pesan error yang muncul.",
                            "Please let us know which screen the issue occurred on and any error message displayed.",
                            "Sila maklumkan halaman tempat ralat berlaku dan mesej ralat yang dipaparkan."
                    )
                    : t(
                            "Laporan bug Anda sudah dicatat sebagai Important untuk segera ditangani Admin.",
                            "Your issue report has been marked as Important for our Admin team to investigate.",
                            "Laporan ralat anda telah direkodkan sebagai Important untuk tindakan segera pihak Admin."
                    );
        }
        if ("withdraw".equals(activeTopic)) {
            return topicTurnCount == 1
                    ? t(
                            "Sebutkan nominal penarikan dan bank/e-wallet tujuan agar Admin dapat mengecek mutasinya.",
                            "Please provide the withdrawal amount and destination bank or e-wallet so Admin can verify the transaction.",
                            "Sila nyatakan jumlah pengeluaran serta bank atau e-dompet tujuan supaya pihak Admin dapat menyemak transaksi tersebut."
                    )
                    : t(
                            "Detail penarikan Anda sudah tercatat untuk diperiksa bagian Admin.",
                            "Your withdrawal details have been logged for Admin verification.",
                            "Butiran pengeluaran anda telah direkodkan untuk semakan pihak Admin."
                    );
        }
        if ("verify".equals(activeTopic)) {
            return t(
                    "Status verifikasi akun editor Anda sudah dicatat untuk ditinjau Admin.",
                    "Your editor account verification status has been logged for Admin review.",
                    "Status pengesahan akaun editor anda telah direkodkan untuk semakan pihak Admin."
            );
        }
        if ("dispute".equals(activeTopic)) {
            return topicTurnCount == 1
                    ? t(
                            "Dana tetap aman di Escrow. Sebutkan ID Pesanan dan bagian yang bermasalah.",
                            "Your funds remain safely protected in Escrow. Please share your Order ID and describe the issue.",
                            "Dana anda kekal selamat dalam Escrow. Sila nyatakan ID Tempahan dan bahagian yang bermasalah."
                    )
                    : t(
                            "Laporan sengketa Anda sudah tercatat sebagai Important untuk dimediasi Admin.",
                            "Your dispute report has been marked as Important for Admin mediation.",
                            "Laporan pertikaian anda telah direkodkan sebagai Important untuk mediasi pihak Admin."
                    );
        }

        return t(
                "Terima kasih. Pertanyaan Anda seputar KuEditin sudah saya catat. Jika ada kendala khusus (pembayaran, bug, atau akun), jelaskan detailnya di sini.",
                "Thank you. Your inquiry regarding KuEditin has been noted. If you have a specific issue (payment, technical issue, or account), please share the details here.",
                "Terima kasih. Pertanyaan anda mengenai KuEditin telah direkodkan. Jika terdapat masalah khusus (bayaran, ralat aplikasi, atau akaun), sila nyatakan butirannya di sini."
        );
    }

    private void syncSessionToAdmin() {
        if (userMessages.isEmpty()) return;
        if (sessionTicketId == null) {
            sessionTicketId = db.collection("support_tickets").document().getId();
        }

        String summary = TextUtils.join(" | ", userMessages);
        if (summary.length() > 300) {
            summary = summary.substring(0, 297) + "...";
        }
        String fullConversation = TextUtils.join("\n", transcript);

        Map<String, Object> ticket = new HashMap<>();
        ticket.put("uid", auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : "guest_" + userEmail.toLowerCase(Locale.ROOT));
        ticket.put("userName", userName);
        ticket.put("userEmail", userEmail);
        ticket.put("userRole", auth.getCurrentUser() != null ? userRole : "guest/blocked");
        ticket.put("category", detectedCategory);
        ticket.put("priority", detectedPriority);
        ticket.put("summary", summary);
        ticket.put("conversation", fullConversation);
        ticket.put("updatedAt", FieldValue.serverTimestamp());

        if (!sessionCreated) {
            sessionCreated = true;
            ticket.put("status", "Important".equals(detectedPriority) ? "Menunggu Admin" : "Hanya Bertanya");
            ticket.put("adminReply", "");
            ticket.put("createdAt", FieldValue.serverTimestamp());
        } else if ("Important".equals(detectedPriority) && activeLiveTicketId == null) {
            ticket.put("status", "Menunggu Admin");
        }

        db.collection("support_tickets").document(sessionTicketId)
                .set(ticket, SetOptions.merge());
    }

    private void showMyTicketsDialog() {
        String uid = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (uid == null && userEmail.isEmpty()) {
            Toast.makeText(this, "Masukkan email Anda terlebih dahulu.", Toast.LENGTH_SHORT).show();
            return;
        }
        Toast.makeText(this, "Memuat riwayat tiket bantuan...", Toast.LENGTH_SHORT).show();
        com.google.firebase.firestore.Query query = uid != null
                ? db.collection("support_tickets").whereEqualTo("uid", uid)
                : db.collection("support_tickets").whereEqualTo("userEmail", userEmail);

        query.get()
                .addOnSuccessListener(snap -> {
                    if (isFinishing()) return;
                    if (snap == null || snap.isEmpty()) {
                        new AlertDialog.Builder(this)
                                .setTitle("Tiket Bantuan Saya")
                                .setMessage("Belum ada riwayat bantuan.")
                                .setPositiveButton("Tutup", null)
                                .show();
                        return;
                    }
                    List<DocumentSnapshot> docs = new ArrayList<>(snap.getDocuments());
                    Collections.sort(docs, (a, b) -> {
                        Timestamp ta = a.getTimestamp("createdAt");
                        Timestamp tb = b.getTimestamp("createdAt");
                        long ma = ta != null ? ta.toDate().getTime() : 0L;
                        long mb = tb != null ? tb.toDate().getTime() : 0L;
                        return Long.compare(mb, ma);
                    });

                    SimpleDateFormat fmt = new SimpleDateFormat("dd MMM yyyy, HH:mm", new Locale("id", "ID"));
                    StringBuilder sb = new StringBuilder();
                    for (DocumentSnapshot d : docs) {
                        String prio = safe(d.getString("priority"), "Hanya Bertanya");
                        String cat = safe(d.getString("category"), "Bantuan");
                        String st = safe(d.getString("status"), "Menunggu Admin");
                        String sum = safe(d.getString("summary"), "-");
                        String reply = safe(d.getString("adminReply"), "");
                        Timestamp ts = d.getTimestamp("createdAt");
                        String dateStr = ts != null ? fmt.format(ts.toDate()) : "-";

                        sb.append("[").append(prio).append(" • ").append(st).append("] ").append(cat).append("\n")
                                .append("Tanggal: ").append(dateStr).append("\n")
                                .append("Keluhan: ").append(sum).append("\n");
                        if (!reply.isEmpty()) {
                            sb.append("Balasan Admin: ").append(reply).append("\n");
                        }
                        sb.append("\n----------------\n\n");
                    }

                    new AlertDialog.Builder(this)
                            .setTitle("Tiket Bantuan Saya")
                            .setMessage(sb.toString().trim())
                            .setPositiveButton("Tutup", null)
                            .show();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Gagal memuat tiket: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
    }

    private void listenForActiveAdminChat() {
        String uid = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (uid == null && userEmail.isEmpty()) return;
        if (liveTicketListListener != null) liveTicketListListener.remove();
        com.google.firebase.firestore.Query query = uid != null
                ? db.collection("support_tickets").whereEqualTo("uid", uid)
                : db.collection("support_tickets").whereEqualTo("userEmail", userEmail);

        liveTicketListListener = query.addSnapshotListener((snap, e) -> {
            if (isFinishing() || snap == null) return;
            String foundLiveId = null;
            for (DocumentSnapshot d : snap.getDocuments()) {
                Boolean live = d.getBoolean("liveChatActive");
                String st = safe(d.getString("status"), "").toLowerCase(Locale.ROOT);
                if (Boolean.TRUE.equals(live) && !st.contains("selesai")) {
                    foundLiveId = d.getId();
                    break;
                }
            }
            if (foundLiveId != null && !foundLiveId.equals(activeLiveTicketId)) {
                attachLiveAdminChat(foundLiveId);
            } else if (foundLiveId == null && activeLiveTicketId != null) {
                activeLiveTicketId = null;
                if (liveMessagesListener != null) { liveMessagesListener.remove(); liveMessagesListener = null; }
                if (txtAiStatus != null) txtAiStatus.setText(getString(R.string.help_status_online));
                addAssistantMessage(t(
                        "Sesi chat langsung dengan Admin telah selesai. Anda kembali terhubung dengan KuEditin Care.",
                        "The live chat session with Admin has ended. You are now reconnected with KuEditin Care.",
                        "Sesi sembang langsung bersama Admin telah tamat. Anda kini disambungkan semula dengan KuEditin Care."
                ));
            }
        });
    }

    private void attachLiveAdminChat(String ticketId) {
        activeLiveTicketId = ticketId;
        renderedLiveMsgIds.clear();
        if (txtAiStatus != null) {
            txtAiStatus.setText(getString(R.string.help_status_admin));
        }
        addAssistantMessage(t(
                "Admin KuEditin bergabung ke obrolan ini untuk membantu Anda secara langsung.",
                "KuEditin Admin has joined this chat to assist you directly.",
                "Admin KuEditin telah menyertai perbualan ini untuk membantu anda secara langsung."
        ));

        if (liveMessagesListener != null) liveMessagesListener.remove();
        liveMessagesListener = db.collection("support_tickets")
                .document(ticketId)
                .collection("messages")
                .orderBy("createdAt")
                .addSnapshotListener((snap, e) -> {
                    if (isFinishing() || snap == null) return;
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        if (renderedLiveMsgIds.contains(d.getId())) continue;
                        renderedLiveMsgIds.add(d.getId());
                        String senderRole = safe(d.getString("senderRole"), "admin");
                        String text = safe(d.getString("text"), "");
                        if (text.isEmpty()) continue;
                        if ("user".equalsIgnoreCase(senderRole)) {
                            addBubbleWithLabel(text, true, "Anda");
                        } else {
                            addBubbleWithLabel(text, false, "Admin KuEditin");
                        }
                    }
                });
    }

    private void sendLiveMessageToAdmin(String message) {
        if (activeLiveTicketId == null) return;
        Map<String, Object> msg = new HashMap<>();
        msg.put("senderRole", "user");
        msg.put("senderName", userName);
        msg.put("text", message);
        msg.put("createdAt", FieldValue.serverTimestamp());

        db.collection("support_tickets")
                .document(activeLiveTicketId)
                .collection("messages")
                .add(msg)
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Gagal mengirim pesan: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void showTypingIndicator() {
        hideTypingIndicator();
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowLp.bottomMargin = dp(10);
        row.setLayoutParams(rowLp);

        View badge = createSupportAvatar(false);
        row.addView(badge);

        TextView bubble = new TextView(this);
        bubble.setText(getString(R.string.help_typing));
        bubble.setTextSize(12.5f);
        bubble.setTextColor(getResources().getColor(R.color.textMuted));
        bubble.setPadding(dp(12), dp(8), dp(12), dp(8));
        bubble.setBackground(createBubbleDrawable(false));
        row.addView(bubble);

        typingIndicatorView = row;
        chatContainer.addView(row);
        scrollView.post(() -> scrollView.fullScroll(View.FOCUS_DOWN));
    }

    private void hideTypingIndicator() {
        if (typingIndicatorView != null) {
            chatContainer.removeView(typingIndicatorView);
            typingIndicatorView = null;
        }
    }

    private void addUserMessage(String text) {
        transcript.add("[Pengguna]: " + text);
        addBubbleWithLabel(text, true, getString(R.string.common_you));
    }

    private void addAssistantMessage(String text) {
        transcript.add("[KuEditin Care]: " + text);
        addBubbleWithLabel(text, false, "KuEditin Care");
    }

    private View createSupportAvatar(boolean isAdmin) {
        FrameLayout wrap = new FrameLayout(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(28), dp(28));
        lp.rightMargin = dp(8);
        wrap.setLayoutParams(lp);

        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        if (isAdmin) {
            bg.setColor(getResources().getColor(R.color.colorCta));
        } else {
            bg.setColor(getResources().getColor(R.color.colorSurfaceContainer));
            bg.setStroke(dp(1), getResources().getColor(R.color.borderLight));
        }
        wrap.setBackground(bg);

        ImageView icon = new ImageView(this);
        FrameLayout.LayoutParams iconLp = new FrameLayout.LayoutParams(dp(15), dp(15));
        iconLp.gravity = Gravity.CENTER;
        icon.setLayoutParams(iconLp);
        icon.setImageResource(isAdmin ? R.drawable.ic_shield_guard : R.drawable.ic_headset_support);
        icon.setColorFilter(isAdmin ? Color.WHITE : getResources().getColor(R.color.colorPrimary));
        wrap.addView(icon);
        return wrap;
    }

    private GradientDrawable createBubbleDrawable(boolean isUser) {
        GradientDrawable bg = new GradientDrawable();
        float r = dp(14);
        float sharp = dp(4);
        if (isUser) {
            bg.setColor(getResources().getColor(R.color.colorCta));
            bg.setCornerRadii(new float[]{r, r, sharp, sharp, r, r, r, r});
        } else {
            bg.setColor(getResources().getColor(R.color.cardSurface));
            bg.setStroke(dp(1), getResources().getColor(R.color.borderLight));
            bg.setCornerRadii(new float[]{sharp, sharp, r, r, r, r, r, r});
        }
        return bg;
    }

    private void addBubbleWithLabel(String text, boolean isUser, String senderLabel) {
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.HORIZONTAL);
        outer.setGravity(isUser ? Gravity.END : (Gravity.START | Gravity.BOTTOM));
        LinearLayout.LayoutParams outerLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        outerLp.bottomMargin = dp(12);
        outer.setLayoutParams(outerLp);

        if (!isUser) {
            outer.addView(createSupportAvatar("Admin KuEditin".equals(senderLabel)));
        }

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(isUser ? Gravity.END : Gravity.START);

        TextView bubble = new TextView(this);
        bubble.setText(text);
        bubble.setTextSize(13.5f);
        bubble.setLineSpacing(0f, 1.25f);
        bubble.setPadding(dp(14), dp(10), dp(14), dp(10));
        bubble.setMaxWidth((int) (getResources().getDisplayMetrics().widthPixels * 0.75f));
        bubble.setBackground(createBubbleDrawable(isUser));
        bubble.setTextColor(isUser ? Color.WHITE : getResources().getColor(R.color.textPrimary));
        col.addView(bubble);

        TextView timeView = new TextView(this);
        String timeStr = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
        timeView.setText(senderLabel + " • " + timeStr);
        timeView.setTextSize(10f);
        timeView.setTextColor(getResources().getColor(R.color.textMuted));
        timeView.setPadding(dp(4), dp(3), dp(4), 0);
        col.addView(timeView);

        outer.addView(col);
        chatContainer.addView(outer);
        scrollView.post(() -> scrollView.fullScroll(View.FOCUS_DOWN));
    }

    private static boolean containsAny(String haystack, String... needles) {
        for (String n : needles) {
            if (haystack.contains(n)) return true;
        }
        return false;
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private static String safe(String v, String f) {
        return v == null || v.trim().isEmpty() ? f : v.trim();
    }
}
