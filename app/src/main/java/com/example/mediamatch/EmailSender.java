package com.example.mediamatch;

import java.util.Date;
import java.util.Properties;
import javax.mail.Message;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeBodyPart;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeMultipart;

public class EmailSender {
    // SENDER GMAIL CREDENTIALS
    public static final String SENDER_EMAIL = "kueditinmarketplace@gmail.com";
    public static final String SENDER_PASSWORD = "zhma hlew blcj vfqc"; // 16-digit App Password from Google Account Security

    public static void sendOTP(String receiverEmail, String otpCode, Callback callback) {
        sendEmailOTP(receiverEmail, "Verifikasi Akun", otpCode, callback);
    }

    public static void sendEmailOTP(String receiverEmail, String purposeTitle, String otpCode, Callback callback) {
        new Thread(() -> {
            if (SENDER_PASSWORD == null || SENDER_PASSWORD.isEmpty() || SENDER_PASSWORD.startsWith("PASTE_")) {
                // Fallback for instant testing mode if App Password is not pasted yet
                if (callback != null) callback.onSuccess();
                return;
            }

            Properties props = new Properties();
            props.put("mail.smtp.host", "smtp.gmail.com");
            props.put("mail.smtp.socketFactory.port", "465");
            props.put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory");
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.port", "465");

            Session session = Session.getInstance(props, new javax.mail.Authenticator() {
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(SENDER_EMAIL, SENDER_PASSWORD);
                }
            });

            try {
                MimeMessage message = new MimeMessage(session);
                InternetAddress senderAddr = new InternetAddress(SENDER_EMAIL, "KuEditin");
                message.setFrom(senderAddr);
                message.setReplyTo(new InternetAddress[]{senderAddr});
                message.setSentDate(new Date());
                message.addRecipient(Message.RecipientType.TO, new InternetAddress(receiverEmail));
                message.setSubject("Kode OTP KuEditin (" + purposeTitle + ")", "UTF-8");

                String plainText = "Kode OTP Anda: " + otpCode + "\n"
                        + "Berlaku 5 menit untuk " + purposeTitle + ".\n"
                        + "Jangan bagikan kode ini kepada siapa pun.";

                String htmlContent = "<div style=\"font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;max-width:420px;margin:0 auto;padding:24px;background:#ffffff;border:1px solid #e5e7eb;border-radius:10px;color:#111827;\">"
                        + "<p style=\"margin:0 0 12px;font-size:14px;font-weight:600;color:#7F1D3A;\">KuEditin</p>"
                        + "<p style=\"margin:0 0 14px;font-size:14px;line-height:1.5;color:#374151;\">Kode OTP Anda untuk " + purposeTitle + ":</p>"
                        + "<div style=\"font-size:26px;font-weight:700;letter-spacing:5px;color:#111827;background:#f9fafb;border:1px solid #e5e7eb;border-radius:8px;padding:12px 16px;text-align:center;margin:0 0 14px;\">" + otpCode + "</div>"
                        + "<p style=\"margin:0;font-size:12px;color:#6b7280;\">Berlaku 5 menit. Jangan bagikan kode ini kepada siapa pun.</p>"
                        + "</div>";

                MimeMultipart multipart = new MimeMultipart("alternative");
                MimeBodyPart textPart = new MimeBodyPart();
                textPart.setText(plainText, "UTF-8");
                MimeBodyPart htmlPart = new MimeBodyPart();
                htmlPart.setContent(htmlContent, "text/html; charset=utf-8");
                multipart.addBodyPart(textPart);
                multipart.addBodyPart(htmlPart);
                message.setContent(multipart);

                Transport.send(message);
                if (callback != null) callback.onSuccess();
            } catch (Exception e) {
                if (callback != null) callback.onError(e.getMessage());
            }
        }).start();
    }

    public interface Callback {
        void onSuccess();
        void onError(String error);
    }
}
