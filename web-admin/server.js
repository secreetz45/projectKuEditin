const http = require('node:http');
const fs = require('node:fs');
const path = require('node:path');
const nodemailer = require('nodemailer');
const imaps = require('imap-simple');
const { simpleParser } = require('mailparser');

const PORT = process.env.PORT || 8080;
const ROOT_DIR = __dirname;

const SMTP_USER = 'kueditinmarketplace@gmail.com';
const SMTP_PASS = 'zhma hlew blcj vfqc';
const SENDER_NAME = 'kueditinsupport';

const transporter = nodemailer.createTransport({
    host: 'smtp.gmail.com',
    port: 465,
    secure: true,
    auth: {
        user: SMTP_USER,
        pass: SMTP_PASS
    }
});

const MIME_TYPES = {
    '.html': 'text/html; charset=utf-8',
    '.css': 'text/css; charset=utf-8',
    '.js': 'application/javascript; charset=utf-8',
    '.json': 'application/json; charset=utf-8',
    '.png': 'image/png',
    '.jpg': 'image/jpeg',
    '.jpeg': 'image/jpeg',
    '.svg': 'image/svg+xml',
    '.ico': 'image/x-icon'
};

function setCorsHeaders(res) {
    res.setHeader('Access-Control-Allow-Origin', '*');
    res.setHeader('Access-Control-Allow-Methods', 'GET, POST, OPTIONS');
    res.setHeader('Access-Control-Allow-Headers', 'Content-Type, Authorization');
}

function escapeHtml(str) {
    return String(str || '')
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;');
}

function buildSupportEmailHtml({ userName, category, replyText, ticketId }) {
    const formattedReply = escapeHtml(replyText).replace(/\n/g, '<br>');
    const ticketTagHtml = ticketId ? `<div style="font-size: 11px; background: #FAF0F3; color: #7F1D3A; padding: 4px 8px; display: inline-block; border-radius: 4px; margin-bottom: 12px; font-weight: 600;">ID Tiket: #${escapeHtml(ticketId)}</div>` : '';
    return `
        <div style="font-family: 'Segoe UI', Arial, sans-serif; max-width: 580px; margin: 0 auto; background: #FAF7F8; padding: 24px; border-radius: 14px; border: 1px solid #EDE3E7;">
            <div style="background: #7F1D3A; color: #FFFFFF; padding: 18px 22px; border-radius: 10px 10px 0 0;">
                <h2 style="margin: 0; font-size: 18px;">kueditinsupport</h2>
                <p style="margin: 4px 0 0; font-size: 12px; opacity: 0.9;">Layanan Bantuan Resmi Aplikasi KuEditin</p>
            </div>
            <div style="background: #FFFFFF; padding: 22px; border-radius: 0 0 10px 10px; border: 1px solid #EDE3E7; border-top: 0;">
                ${ticketTagHtml}
                <p style="margin: 0 0 12px; color: #0F172A; font-size: 14px;">Halo <strong>${escapeHtml(userName || 'Pengguna KuEditin')}</strong>,</p>
                <p style="margin: 0 0 12px; color: #475569; font-size: 13px;">Menindaklanjuti laporan Anda pada kategori <strong>${escapeHtml(category || 'Bantuan Aplikasi')}</strong>, berikut tanggapan resmi dari tim Admin:</p>
                <div style="background: #FDF0F3; border-left: 4px solid #7F1D3A; padding: 14px 16px; border-radius: 6px; color: #0F172A; font-size: 14px; line-height: 1.6; margin: 14px 0;">
                    ${formattedReply}
                </div>
                <p style="margin: 18px 0 0; color: #64748B; font-size: 12px;">Anda dapat membalas email ini secara langsung, dan balasan Anda akan terhubung otomatis ke Web Admin & aplikasi KuEditin.</p>
            </div>
        </div>
    `;
}

function cleanEmailReplyText(text) {
    if (!text) return '';
    let cleaned = text.split(/(?:\r?\n)(?:On\s+.*wrote:|Pada\s+.*menulis:|-----Original Message-----|---------- Forwarded message ---------)/i)[0];
    return cleaned.trim();
}

async function fetchIncomingEmails() {
    const config = {
        imap: {
            user: SMTP_USER,
            password: SMTP_PASS,
            host: 'imap.gmail.com',
            port: 993,
            tls: true,
            authTimeout: 10000,
            tlsOptions: { rejectUnauthorized: false }
        }
    };

    const connection = await imaps.connect(config);
    await connection.openBox('INBOX');

    const searchCriteria = ['ALL'];
    const fetchOptions = { bodies: [''], struct: true, markSeen: false };
    const messages = await connection.search(searchCriteria, fetchOptions);

    const emailList = [];
    const recentMessages = messages.slice(-50);

    for (const msg of recentMessages) {
        try {
            const all = msg.parts.find(part => part.which === '');
            if (!all) continue;
            const parsed = await simpleParser(all.body);

            const fromAddr = parsed.from && parsed.from.value && parsed.from.value[0] ? parsed.from.value[0].address : '';
            const fromName = parsed.from && parsed.from.value && parsed.from.value[0] ? parsed.from.value[0].name || '' : '';

            const lowerFrom = fromAddr.toLowerCase();
            if (!lowerFrom || lowerFrom === SMTP_USER.toLowerCase()
                || /(no-?reply|mailer-daemon|postmaster|notifications?@|@accounts\.google\.com|@google\.com$)/i.test(lowerFrom)) {
                continue;
            }

            const subject = parsed.subject || '';
            const textContent = cleanEmailReplyText(parsed.text || parsed.html || '');
            if (!textContent) continue;

            let ticketId = null;
            const matchTicket = subject.match(/\[Tiket #([a-zA-Z0-9_-]+)\]/i);
            if (matchTicket) {
                ticketId = matchTicket[1];
            }

            emailList.push({
                messageId: parsed.messageId || `msg_${msg.attributes.uid}_${Date.now()}`,
                uid: msg.attributes.uid,
                fromEmail: fromAddr.toLowerCase(),
                fromName: fromName || fromAddr.split('@')[0],
                subject: subject,
                text: textContent,
                date: parsed.date ? parsed.date.toISOString() : new Date().toISOString(),
                ticketId: ticketId
            });
        } catch (err) {
            console.error('Error parsing email message:', err);
        }
    }

    connection.end();
    return emailList;
}

function readJsonBody(req) {
    return new Promise((resolve, reject) => {
        let body = '';
        req.on('data', chunk => {
            body += chunk;
            if (body.length > 1024 * 1024) {
                reject(new Error('Payload terlalu besar'));
                req.destroy();
            }
        });
        req.on('end', () => {
            try {
                resolve(JSON.parse(body || '{}'));
            } catch (err) {
                reject(err);
            }
        });
        req.on('error', reject);
    });
}

const server = http.createServer(async (req, res) => {
    const reqUrl = new URL(req.url, `http://localhost:${PORT}`);

    if (req.method === 'OPTIONS') {
        setCorsHeaders(res);
        res.writeHead(204);
        res.end();
        return;
    }

    if (reqUrl.pathname === '/api/sync-incoming-emails') {
        setCorsHeaders(res);
        try {
            const emails = await fetchIncomingEmails();
            res.writeHead(200, { 'Content-Type': 'application/json' });
            res.end(JSON.stringify({ ok: true, count: emails.length, emails }));
        } catch (err) {
            console.error('Failed to sync incoming emails:', err);
            res.writeHead(500, { 'Content-Type': 'application/json' });
            res.end(JSON.stringify({ ok: false, error: err.message }));
        }
        return;
    }

    if (req.method === 'POST' && reqUrl.pathname === '/api/send-otp') {
        setCorsHeaders(res);
        try {
            const { to, subject, otpCode } = await readJsonBody(req);
            if (!to || !otpCode) {
                res.writeHead(400, { 'Content-Type': 'application/json' });
                res.end(JSON.stringify({ ok: false, error: 'Email dan kode OTP wajib diisi.' }));
                return;
            }
            await transporter.sendMail({
                from: `"${SENDER_NAME}" <${SMTP_USER}>`,
                to,
                subject: `[KuEditin] Kode Verifikasi OTP - ${subject || 'Verifikasi Akun'}`,
                text: `Kode OTP KuEditin Anda adalah: ${otpCode}. Jangan berikan kode ini kepada siapa pun.`,
                html: `<div style="font-family:sans-serif;max-width:480px;margin:0 auto;padding:24px;border:1px solid #EAE0E4;border-radius:14px;">
                    <h2 style="color:#7F1D3A;margin:0 0 8px;">Verifikasi Keamanan KuEditin</h2>
                    <p style="color:#47333A;font-size:14px;">Gunakan 6-digit kode OTP berikut untuk melanjutkan proses <strong>${subject || 'Verifikasi Akun'}</strong>:</p>
                    <div style="background:#FDF0F3;color:#7F1D3A;font-size:28px;font-weight:800;letter-spacing:6px;text-align:center;padding:16px;border-radius:10px;margin:18px 0;">${otpCode}</div>
                    <p style="color:#755D66;font-size:12px;">Kode ini berlaku selama 5 menit. Jangan bagikan kode ini kepada siapa pun.</p>
                </div>`
            });
            res.writeHead(200, { 'Content-Type': 'application/json' });
            res.end(JSON.stringify({ ok: true }));
        } catch (err) {
            res.writeHead(500, { 'Content-Type': 'application/json' });
            res.end(JSON.stringify({ ok: false, error: err.message }));
        }
        return;
    }

    if (req.method === 'POST' && reqUrl.pathname === '/api/send-support-email') {
        setCorsHeaders(res);
        try {
            const { to, userName, category, replyText, ticketId } = await readJsonBody(req);
            if (!to || !replyText) {
                res.writeHead(400, { 'Content-Type': 'application/json' });
                res.end(JSON.stringify({ ok: false, error: 'Email tujuan dan isi balasan wajib diisi.' }));
                return;
            }
            const ticketTag = ticketId ? `[Tiket #${ticketId}] ` : '';
            await transporter.sendMail({
                from: `"${SENDER_NAME}" <${SMTP_USER}>`,
                to,
                subject: `${ticketTag}[kueditinsupport] Balasan: ${category || 'Bantuan Aplikasi KuEditin'}`,
                text: `Halo ${userName || 'Pengguna'},\n\n${replyText}\n\nSalam,\nkueditinsupport`,
                html: buildSupportEmailHtml({ userName, category, replyText, ticketId })
            });
            res.writeHead(200, { 'Content-Type': 'application/json' });
            res.end(JSON.stringify({ ok: true }));
        } catch (err) {
            console.error('Failed to send support email:', err);
            res.writeHead(500, { 'Content-Type': 'application/json' });
            res.end(JSON.stringify({ ok: false, error: err.message }));
        }
        return;
    }

    let filePath = reqUrl.pathname === '/' ? '/index.html' : reqUrl.pathname;
    if (!path.extname(filePath)) {
        filePath += '.html';
    }
    const resolved = path.normalize(path.join(ROOT_DIR, filePath));
    if (!resolved.startsWith(ROOT_DIR) || resolved.includes('server.js') || resolved.includes('package')) {
        res.writeHead(403);
        res.end('Forbidden');
        return;
    }

    fs.readFile(resolved, (err, content) => {
        if (err) {
            res.writeHead(err.code === 'ENOENT' ? 404 : 500);
            res.end(err.code === 'ENOENT' ? 'Not found' : 'Server error');
            return;
        }
        const ext = path.extname(resolved).toLowerCase();
        res.writeHead(200, { 'Content-Type': MIME_TYPES[ext] || 'application/octet-stream' });
        res.end(content);
    });
});

server.listen(PORT, () => {
    console.log(`KuEditin Web Admin & kueditinsupport mailer running at http://localhost:${PORT}`);
});
