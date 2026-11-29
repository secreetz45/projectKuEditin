// Shared utilities for KuEditin Web (Portal, Client, Editor)
const KuWeb = (() => {
  const ADMIN_PATH = '/kueditin-ops-panel';

  function getLang() {
    const saved = localStorage.getItem('kueditin_lang') || 'id';
    return ['id', 'en', 'ms'].includes(saved) ? saved : 'id';
  }

  function setLang(lang) {
    if (!['id', 'en', 'ms'].includes(lang)) return;
    localStorage.setItem('kueditin_lang', lang);
    document.documentElement.lang = lang;
  }

  function applySavedTheme() {
    const isDark = localStorage.getItem('kueditin_theme') === 'dark';
    document.body.classList.toggle('dark', isDark);
    document.querySelectorAll('.brand-logo-img').forEach(img => {
      img.src = isDark ? 'assets/logo-kueditin-light.png' : 'assets/logo-kueditin.png';
    });
  }

  function toggleTheme() {
    const nextDark = !document.body.classList.contains('dark');
    localStorage.setItem('kueditin_theme', nextDark ? 'dark' : 'light');
    applySavedTheme();
  }

  function rupiah(v) {
    const n = Number(v || 0);
    return 'Rp ' + n.toLocaleString('id-ID');
  }

  function esc(str) {
    return String(str == null ? '' : str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  function toast(msg) {
    let el = document.getElementById('kuToast');
    if (!el) {
      el = document.createElement('div');
      el.id = 'kuToast';
      el.className = 'toast';
      document.body.appendChild(el);
    }
    el.textContent = msg;
    el.classList.add('show');
    clearTimeout(el._timer);
    el._timer = setTimeout(() => el.classList.remove('show'), 3200);
  }

  function localizeStatus(raw, lang) {
    const l = lang || getLang();
    const v = String(raw || '').toLowerCase();
    const map = {
      done: { id: 'Selesai', en: 'Completed', ms: 'Selesai' },
      cancel: { id: 'Dibatalkan', en: 'Cancelled', ms: 'Dibatalkan' },
      revision: { id: 'Revisi', en: 'Revision', ms: 'Semakan Semula' },
      review: { id: 'Review', en: 'In Review', ms: 'Semakan' },
      waiting: { id: 'Menunggu Konfirmasi', en: 'Pending Confirmation', ms: 'Menunggu Pengesahan' },
      progress: { id: 'Diproses', en: 'In Progress', ms: 'Dalam Proses' }
    };
    if (v.includes('selesai') || v.includes('done')) return map.done[l];
    if (v.includes('batal') || v.includes('cancel')) return map.cancel[l];
    if (v.includes('revisi')) return map.revision[l];
    if (v.includes('review')) return map.review[l];
    if (v.includes('menunggu') || v.includes('konfirmasi')) return map.waiting[l];
    return map.progress[l];
  }

  function statusBadgeClass(raw) {
    const v = String(raw || '').toLowerCase();
    if (v.includes('selesai') || v.includes('done')) return 'badge-success';
    if (v.includes('batal') || v.includes('cancel') || v.includes('tolak')) return 'badge-danger';
    if (v.includes('review') || v.includes('proses') || v.includes('berlangsung')) return 'badge-warning';
    return 'badge-primary';
  }

  function formatTs(ts) {
    if (!ts) return '-';
    const d = ts.toDate ? ts.toDate() : new Date(ts);
    if (isNaN(d.getTime())) return '-';
    return d.toLocaleString(getLang() === 'en' ? 'en-US' : 'id-ID', {
      day: '2-digit', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit'
    });
  }

  function initLangButtons(onChange) {
    const cur = getLang();
    document.querySelectorAll('.lang-btn').forEach(btn => {
      btn.classList.toggle('active', btn.dataset.lang === cur);
      btn.addEventListener('click', () => {
        setLang(btn.dataset.lang);
        document.querySelectorAll('.lang-btn').forEach(b => b.classList.toggle('active', b.dataset.lang === btn.dataset.lang));
        if (onChange) onChange(btn.dataset.lang);
      });
    });
  }

  function initThemeButton() {
    applySavedTheme();
    const btn = document.getElementById('themeToggle');
    if (btn) btn.addEventListener('click', toggleTheme);

    // Mobile slide-over drawer toggle
    const sidebar = document.getElementById('appSidebar');
    const backdrop = document.getElementById('sidebarBackdrop');
    const menuBtn = document.getElementById('btnMenuToggle');
    const closeDrawer = () => {
      if (sidebar) sidebar.classList.remove('open');
      if (backdrop) backdrop.classList.remove('open');
    };
    if (menuBtn && sidebar && backdrop) {
      menuBtn.addEventListener('click', () => {
        sidebar.classList.toggle('open');
        backdrop.classList.toggle('open');
      });
      backdrop.addEventListener('click', closeDrawer);
      sidebar.querySelectorAll('.nav-item').forEach(item => {
        item.addEventListener('click', closeDrawer);
      });
    }
  }

  function redirectByRole(role) {
    const r = String(role || 'client').toLowerCase();
    if (r === 'admin') window.location.href = ADMIN_PATH;
    else if (r === 'editor') window.location.href = '/editor';
    else window.location.href = '/client';
  }

  // Shared KuEditin Care Widget (Matches HelpCenterActivity.java, 3 languages, no "kak")
  function initKuEditinCare(opts) {
    const { getUser, getProfile } = opts;
    let ticketId = null;
    let liveTicketId = null;
    let unsubLive = null;
    const transcript = [];
    const userMsgs = [];

    function t(idStr, enStr, msStr) {
      const l = getLang();
      if (l === 'en') return enStr;
      if (l === 'ms') return msStr;
      return idStr;
    }

    function addCareBubble(text, isUser, sender) {
      const box = document.getElementById('careMessages');
      if (!box) return;
      const div = document.createElement('div');
      div.className = 'bubble ' + (isUser ? 'me' : 'them');
      div.innerHTML = `<div style="font-size:10.5px; opacity:0.75; font-weight:700; margin-bottom:2px;">${esc(sender)}</div><div>${esc(text)}</div>`;
      box.appendChild(div);
      box.scrollTop = box.scrollHeight;
    }

    function detectMeta(raw) {
      const low = raw.toLowerCase();
      if (/ban|suspend|nonaktif|blokir|sekat/.test(low)) return ['Important', 'Kendala Akun (Ban / Suspend / Nonaktif)'];
      if (/tarik|withdraw|pengeluaran|cair/.test(low)) return ['Important', 'Penarikan Saldo'];
      if (/transfer|bayar|payment|qris|belum masuk/.test(low)) return ['Important', 'Kendala Pembayaran / Transfer'];
      if (/bug|error|ralat|gagal|crash/.test(low)) return ['Important', 'Laporan Bug Aplikasi'];
      if (/verifikasi|pengesahan|verify|pending/.test(low)) return ['Important', 'Verifikasi Editor'];
      if (/sengketa|dispute|pertikaian|refund|penipuan/.test(low)) return ['Important', 'Sengketa & Mediasi Order'];
      return ['Hanya Bertanya', 'Percakapan Asisten'];
    }

    function generateCareReply(raw) {
      const low = raw.toLowerCase();
      const prof = getProfile() || {};
      const name = prof.nama || t('Pengguna', 'User', 'Pengguna');
      if (/^(hi|hai|halo|hello|hey|pagi|siang|sore|malam|assalamualaikum)/.test(low.trim())) {
        return t(
          'Ada pertanyaan atau kendala seputar KuEditin yang ingin Anda sampaikan?',
          'How can I assist you with KuEditin today?',
          'Bagaimanakah saya boleh membantu anda mengenai KuEditin hari ini?'
        );
      }
      if (/transfer|bayar|payment|qris|escrow/.test(low)) {
        return t(
          'Untuk kendala transfer belum masuk, sebutkan ID Pesanan, nominal, metode pembayaran, dan waktu transfer. Dana Anda dijamin aman di sistem Escrow dan tim Admin akan segera meninjau.',
          'For an unreceived transfer, please share your Order ID, amount, payment method, and transfer time. Your funds are protected in Escrow and our Admin team will review it shortly.',
          'Bagi masalah pindahan bayaran belum masuk, sila nyatakan ID Tempahan, jumlah, kaedah bayaran, dan waktu pindahan. Dana anda dilindungi dalam Escrow dan pihak Admin akan menyemaknya.'
        );
      }
      if (/tarik|withdraw|pengeluaran|saldo|baki/.test(low)) {
        return t(
          'Penarikan saldo editor diproses melalui menu Dompet & Penarikan tanpa biaya admin (Rp 0). Sebutkan nominal dan tujuan penarikan jika status penarikan Anda tertunda.',
          'Editor balance withdrawals are processed via Wallet & Withdrawal with zero admin fee (Rp 0). Please share the amount and destination account if your withdrawal is delayed.',
          'Pengeluaran baki editor diproses melalui Dompet & Pengeluaran tanpa caj admin (Rp 0). Sila nyatakan jumlah dan akaun tujuan jika pengeluaran anda tertunda.'
        );
      }
      if (/verifikasi|pengesahan|verify/.test(low)) {
        return t(
          'Pendaftaran editor baru diperiksa portofolio dan keahliannya oleh tim Admin sebelum akun aktif menerima pesanan. Status akun Anda sudah tercatat untuk ditinjau.',
          'New editor registrations have their portfolio and skills reviewed by Admin before activation. Your verification inquiry has been logged for review.',
          'Pendaftaran editor baharu disemak portfolio dan kemahirannya oleh pihak Admin sebelum diaktifkan. Pertanyaan pengesahan anda telah direkodkan.'
        );
      }
      if (/sengketa|dispute|pertikaian|penipuan|fraud/.test(low)) {
        return t(
          'Dana transaksi tetap aman di Escrow. Sebutkan ID Pesanan dan kronologi kendala Anda, atau ajukan melalui menu Laporan Sengketa agar segera dimediasi Admin.',
          'Your transaction funds remain safely held in Escrow. Please share your Order ID and chronology, or submit via Dispute Report for Admin mediation.',
          'Dana transaksi kekal selamat dalam Escrow. Sila nyatakan ID Tempahan dan kronologi masalah anda, atau hantar melalui Laporan Pertikaian untuk mediasi Admin.'
        );
      }
      return t(
        'Terima kasih. Pesan Anda sudah tercatat otomatis untuk tim Admin KuEditin. Balasan resmi akan dikirim melalui halaman ini atau email kueditinsupport.',
        'Thank you. Your message has been automatically logged for the KuEditin Admin team. An official reply will be sent here or via kueditinsupport email.',
        'Terima kasih. Mesej anda telah direkodkan secara automatik untuk pasukan Admin KuEditin. Balasan rasmi akan dihantar di sini atau melalui e-mel kueditinsupport.'
      );
    }

    async function sendCareMessage(text) {
      const u = getUser();
      const prof = getProfile() || {};
      if (!u || !text.trim()) return;
      const msg = text.trim();

      if (liveTicketId) {
        await db.collection('support_tickets').doc(liveTicketId).collection('messages').add({
          senderRole: 'user',
          senderName: prof.nama || u.email,
          text: msg,
          createdAt: firebase.firestore.FieldValue.serverTimestamp()
        });
        return;
      }

      addCareBubble(msg, true, t('Anda', 'You', 'Anda'));
      userMsgs.push(msg);
      transcript.push('[Pengguna]: ' + msg);

      const reply = generateCareReply(msg);
      setTimeout(() => {
        addCareBubble(reply, false, 'KuEditin Care');
      }, 220);
      transcript.push('[KuEditin Care]: ' + reply);

      const [prio, cat] = detectMeta(msg);
      if (!ticketId) ticketId = db.collection('support_tickets').doc().id;
      await db.collection('support_tickets').doc(ticketId).set({
        uid: u.uid,
        userName: prof.nama || u.email,
        userEmail: u.email || prof.email || '',
        userRole: prof.role || 'client',
        category: cat,
        priority: prio,
        summary: userMsgs.join(' | ').slice(0, 290),
        conversation: transcript.join('\n'),
        status: prio === 'Important' ? 'Menunggu Admin' : 'Hanya Bertanya',
        updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
        createdAt: firebase.firestore.FieldValue.serverTimestamp()
      }, { merge: true });
    }

    function resetWelcome() {
      const box = document.getElementById('careMessages');
      if (!box || userMsgs.length > 0) return;
      const prof = getProfile() || {};
      const name = prof.nama || t('Pengguna', 'User', 'Pengguna');
      box.innerHTML = '';
      addCareBubble(t(
        `Halo ${name}! Selamat datang di KuEditin Care. Silakan tanyakan seputar penggunaan aplikasi atau jelaskan kendala Anda (transfer belum masuk, kendala teknis, status akun, penarikan saldo, atau sengketa). Seluruh chat tercatat otomatis untuk Admin.`,
        `Hello ${name}! Welcome to KuEditin Care. Feel free to ask about using the platform or describe any issue (unreceived transfer, technical issue, account status, withdrawal, or dispute). All chats are automatically logged for Admin.`,
        `Hai ${name}! Selamat datang ke KuEditin Care. Sila ajukan pertanyaan mengenai penggunaan aplikasi atau jelaskan masalah anda (bayaran belum masuk, masalah teknikal, status akaun, pengeluaran baki, atau pertikaian). Semua perbualan direkodkan secara automatik untuk Admin.`
      ), false, 'KuEditin Care');
    }

    function attachListeners() {
      const form = document.getElementById('careForm');
      if (form) {
        form.addEventListener('submit', e => {
          e.preventDefault();
          const inp = document.getElementById('careInput');
          if (!inp || !inp.value.trim()) return;
          const v = inp.value;
          inp.value = '';
          sendCareMessage(v);
        });
      }
      document.querySelectorAll('[data-care-topic]').forEach(btn => {
        btn.addEventListener('click', () => {
          const topic = btn.dataset.careTopic;
          const map = {
            transfer: t('Saya sudah transfer pembayaran tetapi status pesanan belum masuk.', 'I have transferred the payment, but my order status has not been updated.', 'Saya telah membuat pindahan bayaran tetapi status tempahan belum dikemas kini.'),
            bug: t('Saya menemukan kendala teknis pada aplikasi.', 'I encountered a technical issue.', 'Saya menemui masalah teknikal dalam aplikasi.'),
            withdraw: t('Penarikan saldo editor saya belum masuk.', 'My editor balance withdrawal has not arrived yet.', 'Pengeluaran baki editor saya masih belum diterima.'),
            verify: t('Akun editor saya masih menunggu verifikasi.', 'My editor account is still pending verification.', 'Akaun editor saya masih menunggu pengesahan.'),
            dispute: t('Saya ingin melaporkan sengketa pesanan.', 'I would like to report an order dispute.', 'Saya ingin melaporkan pertikaian tempahan.')
          };
          sendCareMessage(map[topic] || map.transfer);
        });
      });

      const u = getUser();
      if (u) {
        db.collection('support_tickets').where('uid', '==', u.uid).onSnapshot(snap => {
          let foundLive = null;
          const histBox = document.getElementById('careTicketsList');
          const tickets = [];
          snap.forEach(d => {
            const data = d.data() || {};
            tickets.push({ id: d.id, ...data });
            if (data.liveChatActive === true && !String(data.status || '').toLowerCase().includes('selesai')) {
              foundLive = d.id;
            }
          });
          if (histBox) {
            if (!tickets.length) {
              histBox.innerHTML = `<div class="empty-box">${t('Belum ada riwayat tiket bantuan.', 'No support tickets yet.', 'Belum ada rekod tiket bantuan.')}</div>`;
            } else {
              histBox.innerHTML = tickets.map(tk => `
                <div style="border:1px solid var(--border); border-radius:10px; padding:10px; font-size:12.5px;">
                  <div style="display:flex; justify-content:space-between; font-weight:700;">
                    <span>${esc(tk.category || 'Bantuan')}</span>
                    <span class="badge ${statusBadgeClass(tk.status)}">${esc(tk.status || 'Menunggu')}</span>
                  </div>
                  <div style="color:var(--text-secondary); margin-top:4px;">${esc(tk.summary || '-')}</div>
                  ${tk.adminReply ? `<div style="color:var(--success); font-weight:700; margin-top:4px;">Admin: ${esc(tk.adminReply)}</div>` : ''}
                </div>`).join('');
            }
          }
          if (foundLive && foundLive !== liveTicketId) {
            liveTicketId = foundLive;
            if (unsubLive) unsubLive();
            unsubLive = db.collection('support_tickets').doc(foundLive).collection('messages').orderBy('createdAt')
              .onSnapshot(msnap => {
                const box = document.getElementById('careMessages');
                if (!box) return;
                box.innerHTML = '';
                msnap.forEach(m => {
                  const md = m.data() || {};
                  const isMe = md.senderRole === 'user';
                  addCareBubble(md.text || '', isMe, isMe ? t('Anda', 'You', 'Anda') : 'Admin KuEditin');
                });
              });
          } else if (!foundLive && liveTicketId) {
            liveTicketId = null;
            if (unsubLive) { unsubLive(); unsubLive = null; }
          }
        });
      }
      resetWelcome();
    }

    return { attachListeners, resetWelcome };
  }

  return {
    ADMIN_PATH,
    getLang,
    setLang,
    applySavedTheme,
    toggleTheme,
    rupiah,
    esc,
    toast,
    localizeStatus,
    statusBadgeClass,
    formatTs,
    initLangButtons,
    initThemeButton,
    redirectByRole,
    initKuEditinCare
  };
})();

