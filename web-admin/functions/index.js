const crypto = require('node:crypto');
const { initializeApp } = require('firebase-admin/app');
const { getAuth } = require('firebase-admin/auth');
const { FieldValue, getFirestore } = require('firebase-admin/firestore');
const { defineSecret } = require('firebase-functions/params');
const { HttpsError, onCall } = require('firebase-functions/v2/https');
const logger = require('firebase-functions/logger');

initializeApp();

const db = getFirestore();
const bootstrapKeySecret = defineSecret('ADMIN_BOOTSTRAP_KEY');
const bootstrapRef = db.collection('_adminSetup').doc('bootstrap');
const staleClaimMs = 15 * 60 * 1000;

function isValidSetupKey(providedKey, expectedKey) {
    if (typeof providedKey !== 'string' || !providedKey || !expectedKey) return false;
    const provided = Buffer.from(providedKey);
    const expected = Buffer.from(expectedKey);
    return provided.length === expected.length && crypto.timingSafeEqual(provided, expected);
}

exports.bootstrapFirstAdmin = onCall({
    region: 'asia-southeast1',
    maxInstances: 1,
    concurrency: 1,
    timeoutSeconds: 60,
    secrets: [bootstrapKeySecret]
}, async request => {
    const { name, email, password, setupKey } = request.data || {};
    if (!isValidSetupKey(setupKey, bootstrapKeySecret.value())) {
        throw new HttpsError('permission-denied', 'Kode setup tidak valid.');
    }

    if (typeof name !== 'string' || !name.trim() || name.trim().length > 100) {
        throw new HttpsError('invalid-argument', 'Nama wajib diisi dan maksimal 100 karakter.');
    }
    if (typeof email !== 'string' || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) {
        throw new HttpsError('invalid-argument', 'Alamat email tidak valid.');
    }
    if (typeof password !== 'string' || password.length < 12) {
        throw new HttpsError('invalid-argument', 'Password admin harus minimal 12 karakter.');
    }

    const claimId = crypto.randomUUID();
    const now = Date.now();
    try {
        await db.runTransaction(async transaction => {
            const setup = await transaction.get(bootstrapRef);
            if (setup.exists && setup.get('state') === 'complete') {
                throw new HttpsError('already-exists', 'Setup admin pertama sudah pernah digunakan.');
            }
            if (setup.exists && setup.get('state') === 'creating') {
                const claimedAt = setup.get('claimedAt');
                const claimedAtMs = claimedAt && typeof claimedAt.toMillis === 'function' ? claimedAt.toMillis() : now;
                if (now - claimedAtMs < staleClaimMs) {
                    throw new HttpsError('already-exists', 'Setup admin pertama sedang diproses.');
                }
            }
            transaction.set(bootstrapRef, {
                state: 'creating',
                claimId,
                claimedAt: FieldValue.serverTimestamp()
            });
        });
    } catch (error) {
        if (error instanceof HttpsError) throw error;
        logger.error('Failed to claim first-admin setup', error);
        throw new HttpsError('internal', 'Tidak dapat memulai setup admin.');
    }

    let createdUser = null;
    try {
        createdUser = await getAuth().createUser({
            email: email.trim(),
            password,
            displayName: name.trim()
        });

        const batch = db.batch();
        batch.set(db.collection('user').doc(createdUser.uid), {
            uid: createdUser.uid,
            nama: name.trim(),
            email: email.trim(),
            role: 'admin',
            isApproved: true,
            isVerified: true,
            createdAt: FieldValue.serverTimestamp()
        });
        batch.set(bootstrapRef, {
            state: 'complete',
            uid: createdUser.uid,
            completedAt: FieldValue.serverTimestamp()
        });
        await batch.commit();

        return { uid: createdUser.uid };
    } catch (error) {
        if (createdUser) {
            try {
                await db.collection('user').doc(createdUser.uid).delete();
            } catch (cleanupError) {
                logger.error('Failed to clean up incomplete first-admin profile', cleanupError);
            }
            try {
                await getAuth().deleteUser(createdUser.uid);
            } catch (cleanupError) {
                logger.error('Failed to clean up incomplete first-admin authentication user', cleanupError);
            }
        }

        try {
            await db.runTransaction(async transaction => {
                const setup = await transaction.get(bootstrapRef);
                if (setup.exists && setup.get('claimId') === claimId) {
                    transaction.delete(bootstrapRef);
                }
            });
        } catch (cleanupError) {
            logger.error('Failed to release first-admin setup claim', cleanupError);
        }

        if (error.code === 'auth/email-already-exists') {
            throw new HttpsError('already-exists', 'Email tersebut sudah terdaftar di Firebase Authentication.');
        }
        if (error instanceof HttpsError) throw error;
        logger.error('Failed to create first admin', error);
        throw new HttpsError('internal', 'Gagal membuat akun admin. Periksa log Cloud Functions.');
    }
});

// ===== Email support (kueditinmarketplace@gmail.com) =====
const nodemailer = require('nodemailer');
const imaps = require('imap-simple');
const { simpleParser } = require('mailparser');

const gmailPassSecret = defineSecret('GMAIL_APP_PASSWORD');
const MAIL_USER = 'kueditinmarketplace@gmail.com';
const MAIL_SENDER_NAME = 'kueditinsupport';

async function requireAdmin(request) {
    if (!request.auth) throw new HttpsError('unauthenticated', 'Harus login sebagai admin.');
    const snap = await db.collection('user').doc(request.auth.uid).get();
    if (!snap.exists || String(snap.get('role') || '').toLowerCase() !== 'admin') {
        throw new HttpsError('permission-denied', 'Hanya admin yang boleh menggunakan fitur ini.');
    }
}

function escapeHtml(str) {
    return String(str || '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
}

function buildSupportEmailHtml({ userName, category, replyText, ticketId }) {
    const formattedReply = escapeHtml(replyText).replace(/\n/g, '<br>');
    const tag = ticketId ? `<div style="font-size:11px;background:#FAF0F3;color:#7F1D3A;padding:4px 8px;display:inline-block;border-radius:4px;margin-bottom:12px;font-weight:600;">ID Tiket: #${escapeHtml(ticketId)}</div>` : '';
    return `<div style="font-family:Arial,sans-serif;max-width:580px;margin:0 auto;background:#FAF7F8;padding:24px;border-radius:14px;border:1px solid #EDE3E7;">
<div style="background:#7F1D3A;color:#fff;padding:18px 22px;border-radius:10px 10px 0 0;"><h2 style="margin:0;font-size:18px;">kueditinsupport</h2><p style="margin:4px 0 0;font-size:12px;opacity:.9;">Layanan Bantuan Resmi Aplikasi KuEditin</p></div>
<div style="background:#fff;padding:22px;border-radius:0 0 10px 10px;border:1px solid #EDE3E7;border-top:0;">${tag}
<p style="margin:0 0 12px;color:#0F172A;font-size:14px;">Halo <strong>${escapeHtml(userName || 'Pengguna KuEditin')}</strong>,</p>
<p style="margin:0 0 12px;color:#475569;font-size:13px;">Menindaklanjuti laporan Anda pada kategori <strong>${escapeHtml(category || 'Bantuan Aplikasi')}</strong>, berikut tanggapan resmi dari tim Admin:</p>
<div style="background:#FDF0F3;border-left:4px solid #7F1D3A;padding:14px 16px;border-radius:6px;color:#0F172A;font-size:14px;line-height:1.6;margin:14px 0;">${formattedReply}</div>
<p style="margin:18px 0 0;color:#64748B;font-size:12px;">Anda dapat membalas email ini langsung, dan balasan Anda akan muncul otomatis di Web Admin.</p></div></div>`;
}

exports.sendSupportEmail = onCall({
    region: 'asia-southeast1',
    timeoutSeconds: 60,
    secrets: [gmailPassSecret]
}, async request => {
    await requireAdmin(request);
    const { to, userName, category, replyText, ticketId } = request.data || {};
    if (typeof to !== 'string' || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(to.trim()) || typeof replyText !== 'string' || !replyText.trim()) {
        throw new HttpsError('invalid-argument', 'Email tujuan dan isi balasan wajib diisi.');
    }
    const transporter = nodemailer.createTransport({
        host: 'smtp.gmail.com', port: 465, secure: true,
        auth: { user: MAIL_USER, pass: gmailPassSecret.value() }
    });
    try {
        const ticketTag = ticketId ? `[Tiket #${ticketId}] ` : '';
        await transporter.sendMail({
            from: `"${MAIL_SENDER_NAME}" <${MAIL_USER}>`,
            to: to.trim(),
            subject: `${ticketTag}[kueditinsupport] Balasan: ${category || 'Bantuan Aplikasi KuEditin'}`,
            text: `Halo ${userName || 'Pengguna'},\n\n${replyText}\n\nSalam,\nkueditinsupport`,
            html: buildSupportEmailHtml({ userName, category, replyText, ticketId })
        });
        return { ok: true };
    } catch (error) {
        logger.error('Failed to send support email', error);
        throw new HttpsError('internal', 'Gagal mengirim email: ' + error.message);
    }
});

function cleanEmailReplyText(text) {
    if (!text) return '';
    return text.split(/(?:\r?\n)(?:On\s+.*wrote:|Pada\s+.*menulis:|-----Original Message-----|---------- Forwarded message ---------)/i)[0].trim();
}

exports.syncIncomingEmails = onCall({
    region: 'asia-southeast1',
    timeoutSeconds: 120,
    secrets: [gmailPassSecret]
}, async request => {
    await requireAdmin(request);
    let connection;
    try {
        connection = await imaps.connect({
            imap: { user: MAIL_USER, password: gmailPassSecret.value(), host: 'imap.gmail.com', port: 993, tls: true, authTimeout: 10000 }
        });
        await connection.openBox('INBOX');
        const messages = await connection.search(['ALL'], { bodies: [''], struct: true, markSeen: false });
        const emails = [];
        for (const msg of messages.slice(-50)) {
            try {
                const all = msg.parts.find(p => p.which === '');
                if (!all) continue;
                const parsed = await simpleParser(all.body);
                const from = parsed.from && parsed.from.value && parsed.from.value[0];
                const fromAddr = from ? from.address : '';
                if (!fromAddr || fromAddr.toLowerCase() === MAIL_USER) continue;
                const text = cleanEmailReplyText(parsed.text || '');
                if (!text) continue;
                const subject = parsed.subject || '';
                const m = subject.match(/\[Tiket #([a-zA-Z0-9_-]+)\]/i);
                emails.push({
                    messageId: parsed.messageId || `msg_${msg.attributes.uid}`,
                    fromEmail: fromAddr.toLowerCase(),
                    fromName: (from && from.name) || fromAddr.split('@')[0],
                    subject,
                    text,
                    date: parsed.date ? parsed.date.toISOString() : new Date().toISOString(),
                    ticketId: m ? m[1] : null
                });
            } catch (err) {
                logger.warn('Failed to parse email', err);
            }
        }
        return { ok: true, count: emails.length, emails };
    } catch (error) {
        logger.error('Failed to sync incoming emails', error);
        throw new HttpsError('internal', 'Gagal membaca inbox: ' + error.message);
    } finally {
        if (connection) connection.end();
    }
});
