// KuEditin Web Client Portal (/client)
(() => {
  const I18N = {
    id: {
      roleBadge: 'Klien', navExplore: 'Eksplor Editor', navOrders: 'Pesanan Saya', navChat: 'Pesan',
      navDispute: 'Laporan Sengketa', navCare: 'KuEditin Care', navProfile: 'Profil & Pengaturan', navGuide: 'Panduan Penggunaan', btnLogout: 'Keluar',
      tabOrdActive: 'Aktif Berjalan', tabOrdDone: 'Selesai', tabOrdCancel: 'Dibatalkan',
      btnChatSend: 'Kirim', btnDispSubmit: 'Kirim Laporan Sengketa',
      searchHint: 'Cari editor video, UI/UX, foto, animasi...', chatHint: 'Ketik pesan...',
      busy: 'Sedang Sibuk', orderNow: 'Pesan Jasa', chatBtn: 'Chat', approveBtn: 'Setujui & Selesai',
      track: 'Pantau Progres', noEditors: 'Tidak ada editor yang cocok.', noOrders: 'Belum ada pesanan pada tab ini.',
      titles: {
        explore: ['Eksplor Editor', 'Temukan editor kreatif terverifikasi dengan perlindungan Escrow'],
        orders: ['Pesanan Saya', 'Pantau progres proyek dan status Escrow Anda'],
        chat: ['Pesan & Diskusi', 'Konsultasi brief dan revisi langsung dengan editor'],
        dispute: ['Laporan Sengketa', 'Perlindungan dana Escrow dan mediasi Admin'],
        care: ['KuEditin Care', 'Layanan bantuan resmi dan pemantauan tiket bantuan'],
        profile: ['Profil & Pengaturan', 'Kelola informasi profil, foto, dan keamanan akun Anda']
      }
    },
    en: {
      roleBadge: 'Client', navExplore: 'Explore Editors', navOrders: 'My Orders', navChat: 'Messages',
      navDispute: 'Dispute Report', navCare: 'KuEditin Care', navProfile: 'Profile & Settings', navGuide: 'User Guide', btnLogout: 'Sign Out',
      tabOrdActive: 'In Progress', tabOrdDone: 'Completed', tabOrdCancel: 'Cancelled',
      btnChatSend: 'Send', btnDispSubmit: 'Submit Dispute Report',
      searchHint: 'Search video, UI/UX, photo, motion editors...', chatHint: 'Type a message...',
      busy: 'Currently Busy', orderNow: 'Order Service', chatBtn: 'Chat', approveBtn: 'Approve & Finish',
      track: 'Track Progress', noEditors: 'No matching editors found.', noOrders: 'No orders in this tab.',
      titles: {
        explore: ['Explore Editors', 'Discover verified creative editors with Escrow protection'],
        orders: ['My Orders', 'Track project progress and Escrow status'],
        chat: ['Messages', 'Discuss briefs and revisions directly with your editor'],
        dispute: ['Dispute Report', 'Escrow fund protection and Admin mediation'],
        care: ['KuEditin Care', 'Official customer care and support ticket tracking'],
        profile: ['Profile & Settings', 'Manage your profile details, photo, and account security']
      }
    },
    ms: {
      roleBadge: 'Pelanggan', navExplore: 'Teroka Editor', navOrders: 'Tempahan Saya', navChat: 'Mesej',
      navDispute: 'Laporan Pertikaian', navCare: 'KuEditin Care', navProfile: 'Profil & Tetapan', navGuide: 'Panduan Penggunaan', btnLogout: 'Log Keluar',
      tabOrdActive: 'Sedang Berjalan', tabOrdDone: 'Selesai', tabOrdCancel: 'Dibatalkan',
      btnChatSend: 'Hantar', btnDispSubmit: 'Hantar Laporan Pertikaian',
      searchHint: 'Cari editor video, UI/UX, foto, animasi...', chatHint: 'Taip mesej...',
      busy: 'Sibuk Sekarang', orderNow: 'Tempah', chatBtn: 'Mesej', approveBtn: 'Luluskan & Selesai',
      track: 'Pantau Kemajuan', noEditors: 'Tiada editor yang sepadan.', noOrders: 'Tiada tempahan dalam tab ini.',
      titles: {
        explore: ['Teroka Editor', 'Temui editor kreatif disahkan dengan perlindungan Escrow'],
        orders: ['Tempahan Saya', 'Pantau kemajuan projek dan status Escrow anda'],
        chat: ['Mesej', 'Bincang taklimat dan semakan terus bersama editor'],
        dispute: ['Laporan Pertikaian', 'Perlindungan dana Escrow dan mediasi Admin'],
        care: ['KuEditin Care', 'Khidmat bantuan rasmi dan pemantauan tiket bantuan'],
        profile: ['Profil & Tetapan', 'Urus maklumat profil, foto, dan keselamatan akaun anda']
      }
    }
  };

  let currentUser = null;
  let currentProfile = {};
  let currentView = 'explore';
  let currentCat = 'all';
  let currentOrderTab = 'active';
  let editorsCache = [];
  let ordersCache = [];
  let activeChatId = null;
  let unsubMessages = null;
  let selectedEditor = null;

  function tr() { return I18N[KuWeb.getLang()] || I18N.id; }

  function applyI18n() {
    const t = tr();
    ['roleBadge','navExplore','navOrders','navChat','navDispute','navCare','navProfile','navGuide',
     'tabOrdActive','tabOrdDone','tabOrdCancel','btnChatSend','btnDispSubmit']
      .forEach(id => { const el = document.getElementById(id); if (el) el.textContent = t[id]; });
    const lo = document.getElementById('btnLogoutText'); if (lo) lo.textContent = t.btnLogout;
    document.getElementById('editorSearch').placeholder = t.searchHint;
    document.getElementById('chatInput').placeholder = t.chatHint;
    const heading = t.titles[currentView] || t.titles.explore;
    document.getElementById('pageTitle').textContent = heading[0];
    document.getElementById('pageSub').textContent = heading[1];
    renderEditors();
    renderOrders();
  }

  function switchView(view) {
    currentView = view;
    document.querySelectorAll('.nav-item[data-view]').forEach(b => b.classList.toggle('active', b.dataset.view === view));
    ['explore', 'orders', 'chat', 'dispute', 'care', 'profile'].forEach(v => {
      const el = document.getElementById('view-' + v);
      if (el) el.classList.toggle('hidden', v !== view);
    });
    const heading = tr().titles[view] || tr().titles.explore;
    document.getElementById('pageTitle').textContent = heading[0];
    document.getElementById('pageSub').textContent = heading[1];
  }

  function loadEditors() {
    db.collection('user').where('role', '==', 'editor').onSnapshot(snap => {
      editorsCache = [];
      snap.forEach(doc => {
        const d = doc.data() || {};
        const st = String(d.status || '').toLowerCase();
        if (st === 'banned' || st === 'suspended' || st === 'disabled' || st === 'rejected') return;
        if (d.isApproved === false && st !== 'approved') return;
        editorsCache.push({ id: doc.id, ...d });
      });
      renderEditors();
    });
  }

  function renderEditors() {
    const grid = document.getElementById('editorGrid');
    const q = (document.getElementById('editorSearch').value || '').trim().toLowerCase();
    const t = tr();
    const list = editorsCache.filter(e => {
      const hay = [e.nama, e.skill, e.tipe_editor, e.software, e.deskripsi].join(' ').toLowerCase();
      if (currentCat !== 'all' && !hay.includes(currentCat)) return false;
      if (q && !hay.includes(q)) return false;
      return true;
    });
    if (!list.length) {
      grid.innerHTML = `<div class="empty-box" style="grid-column: 1/-1;">${t.noEditors}</div>`;
      return;
    }
    grid.innerHTML = list.map(e => {
      const price = Number(e.hargaMulai || e.harga || 100000);
      const rating = Number(e.rating || 5.0).toFixed(1);
      const isBusy = e.isWorking === true || String(e.statusKerja || '').toLowerCase().includes('sibuk');
      const isOnline = e.isOnline === true;
      const cover = (Array.isArray(e.portfolioImages) && e.portfolioImages[0]) || e.sampleUrl || '';
      const photo = e.fotoProfil || '';
      const initials = (e.nama || 'E').slice(0, 1).toUpperCase();
      return `
        <article class="editor-card">
          <div class="editor-cover">${cover ? `<img src="${KuWeb.esc(cover)}" alt="" />` : ''}</div>
          <div class="editor-body">
            <div class="editor-head">
              <div class="avatar">${photo ? `<img src="${KuWeb.esc(photo)}" alt="" />` : KuWeb.esc(initials)}</div>
              <div style="min-width:0; flex:1;">
                <div style="font-weight:700; font-size:14px; white-space:nowrap; overflow:hidden; text-overflow:ellipsis;">${KuWeb.esc(e.nama || 'Editor')}</div>
                <div style="font-size:11.5px; color:var(--text-muted);">
                  <span class="online-dot ${isOnline ? 'on' : 'off'}"></span>${KuWeb.esc(e.skill || e.tipe_editor || 'Creative Editor')}
                </div>
              </div>
              <span class="badge badge-warning">★ ${rating}</span>
            </div>
            <div style="display:flex; justify-content:space-between; align-items:center; margin-top:4px;">
              <strong style="color:var(--primary); font-size:14px;">${isBusy ? t.busy : KuWeb.rupiah(price)}</strong>
              <span style="font-size:11.5px; color:var(--text-muted);">${e.isVerified ? '✓ Verified' : ''}</span>
            </div>
            <div style="display:flex; gap:8px; margin-top:auto; padding-top:6px;">
              <button class="btn btn-primary btn-sm" style="flex:1;" ${isBusy ? 'disabled' : ''} data-order-editor="${KuWeb.esc(e.id)}">${isBusy ? t.busy : t.orderNow}</button>
              <button class="btn btn-outline btn-sm" data-chat-editor="${KuWeb.esc(e.id)}">${t.chatBtn}</button>
            </div>
          </div>
        </article>`;
    }).join('');

    grid.querySelectorAll('[data-order-editor]').forEach(btn => {
      btn.addEventListener('click', () => {
        const ed = editorsCache.find(x => x.id === btn.dataset.orderEditor);
        if (ed) openOrderModal(ed);
      });
    });
    grid.querySelectorAll('[data-chat-editor]').forEach(btn => {
      btn.addEventListener('click', () => {
        const ed = editorsCache.find(x => x.id === btn.dataset.chatEditor);
        if (ed) startOrOpenChat(ed);
      });
    });
  }

  function openOrderModal(ed) {
    selectedEditor = ed;
    document.getElementById('modalEditorInfo').textContent = `Editor: ${ed.nama || 'Editor'} (${ed.skill || 'Creative'})`;
    document.getElementById('ordPkg').value = ed.skill || 'Paket Editing Standar';
    document.getElementById('ordPrice').value = Number(ed.hargaMulai || ed.harga || 100000);
    document.getElementById('ordJudul').value = '';
    document.getElementById('ordBrief').value = '';
    document.getElementById('orderModal').classList.add('open');
  }

  document.getElementById('btnCloseOrderModal').addEventListener('click', () => {
    document.getElementById('orderModal').classList.remove('open');
  });

  document.getElementById('orderForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    if (!selectedEditor || !currentUser) return;
    const btn = document.getElementById('btnSubmitOrder');
    btn.disabled = true;
    try {
      const price = Number(document.getElementById('ordPrice').value || 0);
      await db.collection('orders').add({
        clientId: currentUser.uid,
        clientName: currentProfile.nama || currentUser.email,
        clientPhoto: currentProfile.fotoProfil || '',
        editorId: selectedEditor.id,
        editorName: selectedEditor.nama || 'Editor',
        editorPhoto: selectedEditor.fotoProfil || '',
        judul: document.getElementById('ordJudul').value.trim(),
        packageName: document.getElementById('ordPkg').value.trim(),
        service: selectedEditor.skill || 'Jasa Kreatif',
        brief: document.getElementById('ordBrief').value.trim(),
        price,
        harga: price,
        progress: 10,
        status: 'Menunggu konfirmasi',
        escrowStatus: 'held',
        paymentMethod: 'Web Escrow',
        createdAt: firebase.firestore.FieldValue.serverTimestamp()
      });
      document.getElementById('orderModal').classList.remove('open');
      KuWeb.toast('Pesanan Escrow berhasil dibuat!');
      switchView('orders');
    } catch (err) {
      KuWeb.toast('Gagal membuat pesanan: ' + err.message);
    } finally {
      btn.disabled = false;
    }
  });

  function loadOrders() {
    db.collection('orders').where('clientId', '==', currentUser.uid).onSnapshot(snap => {
      ordersCache = [];
      let activeCnt = 0;
      let doneCnt = 0;
      snap.forEach(doc => {
        const d = doc.data() || {};
        ordersCache.push({ id: doc.id, ...d });
        const st = String(d.status || '').toLowerCase();
        if (st.includes('selesai') || st.includes('done')) doneCnt++;
        else if (!st.includes('batal') && !st.includes('cancel')) activeCnt++;
      });
      ordersCache.sort((a, b) => (b.createdAt?.toMillis?.() || 0) - (a.createdAt?.toMillis?.() || 0));
      const elTot = document.getElementById('profStatTotal');
      const elAct = document.getElementById('profStatActive');
      const elDon = document.getElementById('profStatDone');
      if (elTot) elTot.textContent = ordersCache.length;
      if (elAct) elAct.textContent = activeCnt;
      if (elDon) elDon.textContent = doneCnt;
      renderOrders();
    });
  }

  function renderOrders() {
    const listEl = document.getElementById('orderList');
    const t = tr();
    const filtered = ordersCache.filter(o => {
      const st = String(o.status || '').toLowerCase();
      if (currentOrderTab === 'done') return st.includes('selesai') || st.includes('done');
      if (currentOrderTab === 'cancelled') return st.includes('batal') || st.includes('cancel');
      return !st.includes('selesai') && !st.includes('done') && !st.includes('batal') && !st.includes('cancel');
    });
    if (!filtered.length) {
      listEl.innerHTML = `<div class="empty-box">${t.noOrders}</div>`;
      return;
    }
    listEl.innerHTML = filtered.map(o => {
      const prog = Number(o.progress || 0);
      const st = String(o.status || '');
      const canApprove = !st.toLowerCase().includes('selesai') && !st.toLowerCase().includes('batal') && prog >= 50;
      return `
        <div class="order-card">
          <div class="order-top">
            <div>
              <div style="font-weight:800; font-size:15px;">${KuWeb.esc(o.judul || o.packageName || 'Proyek Kreatif')}</div>
              <div style="font-size:12.5px; color:var(--text-muted);">Editor: ${KuWeb.esc(o.editorName || '-')} • ${KuWeb.esc(o.packageName || o.service || '')}</div>
            </div>
            <span class="badge ${KuWeb.statusBadgeClass(st)}">${KuWeb.esc(KuWeb.localizeStatus(st))}</span>
          </div>
          <div style="display:flex; justify-content:space-between; font-size:12.5px;">
            <span><strong>${t.track}:</strong> ${prog}%</span>
            <strong style="color:var(--primary);">${KuWeb.rupiah(o.price || o.harga || 0)}</strong>
          </div>
          <div class="progress-track"><div class="progress-fill" style="width:${Math.min(100, Math.max(0, prog))}%"></div></div>
          ${o.resultUrl ? `<div style="font-size:12.5px;">Hasil: <a href="${KuWeb.esc(o.resultUrl)}" target="_blank">${KuWeb.esc(o.resultUrl)}</a></div>` : ''}
          <div style="display:flex; gap:8px; flex-wrap:wrap; margin-top:4px;">
            ${canApprove ? `<button class="btn btn-success btn-sm" data-approve-order="${KuWeb.esc(o.id)}">${t.approveBtn}</button>` : ''}
            <button class="btn btn-outline btn-sm" data-open-chat-uid="${KuWeb.esc(o.editorId || '')}" data-open-chat-name="${KuWeb.esc(o.editorName || 'Editor')}">${t.chatBtn}</button>
          </div>
        </div>`;
    }).join('');

    listEl.querySelectorAll('[data-approve-order]').forEach(btn => {
      btn.addEventListener('click', () => approveOrder(btn.dataset.approveOrder));
    });
    listEl.querySelectorAll('[data-open-chat-uid]').forEach(btn => {
      btn.addEventListener('click', () => startOrOpenChat({ id: btn.dataset.openChatUid, nama: btn.dataset.openChatName }));
    });
  }

  async function approveOrder(orderId) {
    const o = ordersCache.find(x => x.id === orderId);
    if (!o) return;
    try {
      const net = Math.round(Number(o.price || o.harga || 0) * 0.9);
      await db.runTransaction(async tx => {
        const orderRef = db.collection('orders').doc(orderId);
        const snap = await tx.get(orderRef);
        if (!snap.exists || String(snap.data().status || '').toLowerCase().includes('selesai')) return;
        tx.update(orderRef, { status: 'Selesai', progress: 100, escrowStatus: 'released' });
        if (o.editorId) {
          const edRef = db.collection('user').doc(o.editorId);
          tx.set(edRef, { saldo: firebase.firestore.FieldValue.increment(net) }, { merge: true });
        }
      });
      KuWeb.toast('Pesanan selesai! Dana Escrow diteruskan ke editor.');
      openRatingModal(o);
    } catch (err) {
      KuWeb.toast('Gagal menyetujui: ' + err.message);
    }
  }

  let ratingTargetOrder = null;
  function openRatingModal(order) {
    ratingTargetOrder = order;
    document.getElementById('rateStars').value = '5';
    document.getElementById('rateComment').value = '';
    document.getElementById('ratingModal').classList.add('open');
  }
  document.getElementById('btnCloseRatingModal').addEventListener('click', () => {
    document.getElementById('ratingModal').classList.remove('open');
  });
  document.getElementById('ratingForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    if (!ratingTargetOrder) return;
    const rating = Number(document.getElementById('rateStars').value || 5);
    const review = document.getElementById('rateComment').value.trim();
    await db.collection('ratings').add({
      orderId: ratingTargetOrder.id,
      clientId: currentUser.uid,
      clientName: currentProfile.nama || currentUser.email,
      editorId: ratingTargetOrder.editorId || '',
      rating,
      review,
      createdAt: firebase.firestore.FieldValue.serverTimestamp()
    });
    document.getElementById('ratingModal').classList.remove('open');
    KuWeb.toast('Terima kasih atas ulasan Anda!');
  });

  async function startOrOpenChat(editor) {
    if (!editor.id) return;
    const chatId = [currentUser.uid, editor.id].sort().join('_');
    await db.collection('chats').doc(chatId).set({
      participants: [currentUser.uid, editor.id],
      clientId: currentUser.uid,
      clientName: currentProfile.nama || currentUser.email,
      editorId: editor.id,
      editorName: editor.nama || 'Editor',
      updatedAt: firebase.firestore.FieldValue.serverTimestamp()
    }, { merge: true });
    switchView('chat');
    openChatRoom(chatId, editor.nama || 'Editor');
  }

  function loadChats() {
    db.collection('chats').where('participants', 'array-contains', currentUser.uid).onSnapshot(snap => {
      const list = document.getElementById('chatRoomList');
      const rooms = [];
      snap.forEach(doc => rooms.push({ id: doc.id, ...doc.data() }));
      rooms.sort((a, b) => (b.updatedAt?.toMillis?.() || 0) - (a.updatedAt?.toMillis?.() || 0));
      if (!rooms.length) {
        list.innerHTML = `<div class="empty-box" style="border:0;">Belum ada percakapan.</div>`;
        return;
      }
      list.innerHTML = rooms.map(r => {
        const name = r.editorName || 'Editor';
        return `
          <div class="chat-room-item ${r.id === activeChatId ? 'active' : ''}" data-room="${KuWeb.esc(r.id)}" data-name="${KuWeb.esc(name)}">
            <div class="avatar">${KuWeb.esc(name.slice(0,1).toUpperCase())}</div>
            <div style="min-width:0; flex:1;">
              <div style="font-weight:700; font-size:13.5px; white-space:nowrap; overflow:hidden; text-overflow:ellipsis;">${KuWeb.esc(name)}</div>
              <div style="font-size:11.5px; color:var(--text-muted); white-space:nowrap; overflow:hidden; text-overflow:ellipsis;">${KuWeb.esc(r.lastMessage || '...')}</div>
            </div>
          </div>`;
      }).join('');
      list.querySelectorAll('.chat-room-item').forEach(item => {
        item.addEventListener('click', () => openChatRoom(item.dataset.room, item.dataset.name));
      });
    });
  }

  function openChatRoom(chatId, title) {
    activeChatId = chatId;
    document.getElementById('chatActiveTitle').textContent = title;
    if (unsubMessages) unsubMessages();
    unsubMessages = db.collection('chats').doc(chatId).collection('messages').orderBy('timestamp')
      .onSnapshot(snap => {
        const box = document.getElementById('chatMessages');
        if (snap.empty) {
          box.innerHTML = `<div style="margin:auto; color:var(--text-muted); font-size:13px;">Mulai percakapan dengan ${KuWeb.esc(title)}.</div>`;
          return;
        }
        box.innerHTML = snap.docs.map(d => {
          const m = d.data() || {};
          const isMe = m.senderId === currentUser.uid;
          return `<div class="bubble ${isMe ? 'me' : 'them'}">${KuWeb.esc(m.text || m.message || '')}</div>`;
        }).join('');
        box.scrollTop = box.scrollHeight;
      });
  }

  document.getElementById('chatForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const input = document.getElementById('chatInput');
    const text = input.value.trim();
    if (!text || !activeChatId) return;
    input.value = '';
    await db.collection('chats').doc(activeChatId).collection('messages').add({
      senderId: currentUser.uid,
      senderName: currentProfile.nama || currentUser.email,
      text,
      timestamp: firebase.firestore.FieldValue.serverTimestamp()
    });
    await db.collection('chats').doc(activeChatId).set({
      lastMessage: text,
      updatedAt: firebase.firestore.FieldValue.serverTimestamp()
    }, { merge: true });
  });

  function loadDisputes() {
    db.collection('disputes').where('uid', '==', currentUser.uid).onSnapshot(snap => {
      const box = document.getElementById('disputeHistory');
      const items = [];
      snap.forEach(d => items.push({ id: d.id, ...d.data() }));
      items.sort((a, b) => (b.createdAt?.toMillis?.() || 0) - (a.createdAt?.toMillis?.() || 0));
      if (!items.length) {
        box.innerHTML = `<div class="empty-box">Belum ada laporan sengketa.</div>`;
        return;
      }
      box.innerHTML = items.map(d => `
        <div style="border:1px solid var(--border); border-radius:12px; padding:12px;">
          <div style="display:flex; justify-content:space-between; gap:8px; margin-bottom:4px;">
            <strong style="font-size:13px;">${KuWeb.esc(d.type || 'Sengketa')} • ${KuWeb.esc(d.orderRef || '-')}</strong>
            <span class="badge ${KuWeb.statusBadgeClass(d.status)}">${KuWeb.esc(d.status || 'Menunggu')}</span>
          </div>
          <div style="font-weight:700; font-size:13.5px;">${KuWeb.esc(d.title || '')}</div>
          <div style="font-size:12.5px; color:var(--text-secondary); margin-top:2px;">${KuWeb.esc(d.description || '')}</div>
          ${d.adminNote ? `<div style="font-size:12px; color:var(--success); font-weight:700; margin-top:6px;">Admin: ${KuWeb.esc(d.adminNote)}</div>` : ''}
        </div>`).join('');
    });
  }

  document.getElementById('disputeForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const btn = document.getElementById('btnDispSubmit');
    btn.disabled = true;
    try {
      await db.collection('disputes').add({
        uid: currentUser.uid,
        type: document.getElementById('dispType').value,
        orderRef: document.getElementById('dispOrderRef').value.trim(),
        title: document.getElementById('dispTitle').value.trim(),
        description: document.getElementById('dispDesc').value.trim(),
        status: 'Menunggu Tanggapan',
        createdAt: firebase.firestore.FieldValue.serverTimestamp()
      });
      document.getElementById('disputeForm').reset();
      KuWeb.toast('Laporan sengketa dikirim ke Admin.');
    } catch (err) {
      KuWeb.toast('Gagal: ' + err.message);
    } finally {
      btn.disabled = false;
    }
  });

  // Event bindings
  document.querySelectorAll('.nav-item[data-view]').forEach(btn => {
    btn.addEventListener('click', () => switchView(btn.dataset.view));
  });
  document.querySelectorAll('#view-explore .chip').forEach(ch => {
    ch.addEventListener('click', () => {
      document.querySelectorAll('#view-explore .chip').forEach(c => c.classList.remove('active'));
      ch.classList.add('active');
      currentCat = ch.dataset.cat;
      renderEditors();
    });
  });
  document.getElementById('editorSearch').addEventListener('input', renderEditors);
  document.querySelectorAll('#orderTabs .chip').forEach(ch => {
    ch.addEventListener('click', () => {
      document.querySelectorAll('#orderTabs .chip').forEach(c => c.classList.remove('active'));
      ch.classList.add('active');
      currentOrderTab = ch.dataset.tab;
      renderOrders();
    });
  });
  document.getElementById('btnLogout').addEventListener('click', async () => {
    await auth.signOut();
    window.location.href = '/';
  });

  let pendingPhotoData = '';
  document.getElementById('profPhotoInput').addEventListener('change', (e) => {
    const file = e.target.files && e.target.files[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      pendingPhotoData = reader.result;
      document.getElementById('profAvatarPreview').innerHTML = `<img src="${reader.result}" alt="" />`;
    };
    reader.readAsDataURL(file);
  });

  document.getElementById('editProfileForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    if (!currentUser) return;
    const nama = document.getElementById('profName').value.trim();
    const noHp = document.getElementById('profPhone').value.trim();
    const upd = { nama, noHp };
    if (pendingPhotoData) upd.fotoProfil = pendingPhotoData;
    await db.collection('user').doc(currentUser.uid).set(upd, { merge: true });
    currentProfile = { ...currentProfile, ...upd };
    document.getElementById('userDisplayName').textContent = nama;
    KuWeb.toast('Profil berhasil diperbarui!');
  });

  document.getElementById('changePassForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const p1 = document.getElementById('cpNew').value;
    const p2 = document.getElementById('cpConfirm').value;
    if (p1 !== p2) { KuWeb.toast('Konfirmasi kata sandi baru tidak sama.'); return; }
    try {
      await currentUser.updatePassword(p1);
      document.getElementById('changePassForm').reset();
      KuWeb.toast('Kata sandi berhasil diperbarui!');
    } catch (err) {
      KuWeb.toast('Gagal ubah kata sandi (silakan login ulang): ' + err.message);
    }
  });

  const careWidget = KuWeb.initKuEditinCare({
    getUser: () => currentUser,
    getProfile: () => currentProfile
  });

  KuWeb.initThemeButton();
  KuWeb.initLangButtons(() => { applyI18n(); careWidget.resetWelcome(); });
  applyI18n();
  careWidget.resetWelcome();

  auth.onAuthStateChanged(async user => {
    if (!user) { window.location.href = '/'; return; }
    currentUser = user;
    const doc = await db.collection('user').doc(user.uid).get();
    currentProfile = doc.exists ? (doc.data() || {}) : {};
    if (String(currentProfile.role || '').toLowerCase() === 'editor') {
      window.location.href = '/editor';
      return;
    }
    document.getElementById('userDisplayName').textContent = currentProfile.nama || 'Klien KuEditin';
    document.getElementById('userDisplayEmail').textContent = user.email || '';
    document.getElementById('profName').value = currentProfile.nama || '';
    document.getElementById('profEmail').value = user.email || '';
    document.getElementById('profPhone').value = currentProfile.noHp || '';
    if (currentProfile.fotoProfil) {
      document.getElementById('profAvatarPreview').innerHTML = `<img src="${KuWeb.esc(currentProfile.fotoProfil)}" alt="" />`;
    } else {
      document.getElementById('profAvatarPreview').textContent = (currentProfile.nama || 'K').slice(0, 1).toUpperCase();
    }
    loadEditors();
    loadOrders();
    loadChats();
    loadDisputes();
    careWidget.attachListeners();
  });
})();

