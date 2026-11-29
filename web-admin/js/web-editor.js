// KuEditin Web Editor Portal (/editor)
(() => {
  const I18N = {
    id: {
      roleBadge: 'Editor', navOrders: 'Manajemen Pesanan', navChat: 'Pesan Klien',
      navService: 'Profil & Tarif Jasa', navWallet: 'Dompet & Penarikan', navCare: 'KuEditin Care', navSecurity: 'Akun & Aturan Tarif', navGuide: 'Panduan Penggunaan',
      btnLogout: 'Keluar', kpiLblBalance: 'Saldo Tersedia (Net 90%)', kpiLblTotal: 'Total Pesanan',
      kpiLblActive: 'Sedang Dikerjakan', kpiLblDone: 'Selesai',
      tabConfirm: '1. Konfirmasi', tabProgress: '2. Dikerjakan', tabDone: '3. Selesai', tabCancelled: '4. Dibatalkan',
      btnChatSend: 'Kirim', btnSaveService: 'Simpan Profil & Tarif', btnWdSubmit: 'Tarik Saldo ke Rekening',
      ready: 'Siap Order', busy: 'Sedang Sibuk', acceptBtn: 'Terima Pesanan', rejectBtn: 'Batalkan',
      deliverBtn: 'Update Progres / Kirim Hasil', chatBtn: 'Chat Klien', noOrders: 'Belum ada pesanan pada tab ini.',
      titles: {
        orders: ['Manajemen Pesanan', 'Kelola alur pengerjaan karya dari brief hingga pengiriman final'],
        chat: ['Pesan Klien', 'Diskusikan brief dan revisi langsung dengan klien'],
        service: ['Profil & Tarif Jasa', 'Atur keahlian, portofolio, dan harga mulai layanan Anda'],
        wallet: ['Dompet & Penarikan', 'Cairkan saldo pendapatan bersih hasil proyek'],
        care: ['KuEditin Care', 'Layanan bantuan resmi untuk editor KuEditin'],
        security: ['Akun & Aturan Tarif', 'Keamanan kata sandi dan kebijakan komisi 90% editor']
      }
    },
    en: {
      roleBadge: 'Editor', navOrders: 'Order Management', navChat: 'Client Messages',
      navService: 'Profile & Pricing', navWallet: 'Wallet & Withdrawal', navCare: 'KuEditin Care', navSecurity: 'Security & Rules', navGuide: 'User Guide',
      btnLogout: 'Sign Out', kpiLblBalance: 'Available Balance (Net 90%)', kpiLblTotal: 'Total Orders',
      kpiLblActive: 'In Progress', kpiLblDone: 'Completed',
      tabConfirm: '1. Confirm', tabProgress: '2. Working', tabDone: '3. Completed', tabCancelled: '4. Cancelled',
      btnChatSend: 'Send', btnSaveService: 'Save Profile & Pricing', btnWdSubmit: 'Withdraw Balance',
      ready: 'Ready for Orders', busy: 'Currently Busy', acceptBtn: 'Accept Order', rejectBtn: 'Cancel',
      deliverBtn: 'Update Progress / Deliver', chatBtn: 'Chat Client', noOrders: 'No orders in this tab.',
      titles: {
        orders: ['Order Management', 'Manage your workflow from project brief to final delivery'],
        chat: ['Client Messages', 'Discuss briefs and revisions directly with clients'],
        service: ['Profile & Pricing', 'Manage your editing skills, portfolio, and starting price'],
        wallet: ['Wallet & Withdrawal', 'Withdraw your completed project earnings'],
        care: ['KuEditin Care', 'Official customer care and support tickets'],
        security: ['Security & Pricing Rules', 'Account password security and 90% net earnings rules']
      }
    },
    ms: {
      roleBadge: 'Editor', navOrders: 'Pengurusan Tempahan', navChat: 'Mesej Pelanggan',
      navService: 'Profil & Kadar Harga', navWallet: 'Dompet & Pengeluaran', navCare: 'KuEditin Care', navSecurity: 'Akaun & Peraturan', navGuide: 'Panduan Penggunaan',
      btnLogout: 'Log Keluar', kpiLblBalance: 'Baki Tersedia (Bersih 90%)', kpiLblTotal: 'Jumlah Tempahan',
      kpiLblActive: 'Dalam Proses', kpiLblDone: 'Selesai',
      tabConfirm: '1. Pengesahan', tabProgress: '2. Dalam Proses', tabDone: '3. Selesai', tabCancelled: '4. Dibatalkan',
      btnChatSend: 'Hantar', btnSaveService: 'Simpan Profil & Kadar', btnWdSubmit: 'Keluarkan Baki',
      ready: 'Sedia Terima Tempahan', busy: 'Sibuk Sekarang', acceptBtn: 'Terima Tempahan', rejectBtn: 'Batalkan',
      deliverBtn: 'Kemas Kini / Hantar Hasil', chatBtn: 'Mesej Pelanggan', noOrders: 'Tiada tempahan dalam tab ini.',
      titles: {
        orders: ['Pengurusan Tempahan', 'Urus aliran kerja daripada taklimat hingga penghantaran akhir'],
        chat: ['Mesej Pelanggan', 'Bincang taklimat dan semakan terus bersama pelanggan'],
        service: ['Profil & Kadar Harga', 'Urus kemahiran, portfolio, dan kadar harga permulaan anda'],
        wallet: ['Dompet & Pengeluaran', 'Keluarkan baki pendapatan hasil projek yang selesai'],
        care: ['KuEditin Care', 'Khidmat bantuan rasmi dan tiket sokongan'],
        security: ['Akaun & Peraturan Kadar', 'Keselamatan kata laluan dan peraturan komisen 90% editor']
      }
    }
  };

  let currentUser = null;
  let currentProfile = {};
  let currentView = 'orders';
  let currentTab = 'confirm';
  let ordersCache = [];
  let activeOrderId = null;
  let activeChatId = null;
  let unsubMessages = null;

  function tr() { return I18N[KuWeb.getLang()] || I18N.id; }

  function applyI18n() {
    const t = tr();
    ['roleBadge','navOrders','navChat','navService','navWallet','navCare','navSecurity','navGuide',
     'kpiLblBalance','kpiLblTotal','kpiLblActive','kpiLblDone',
     'tabConfirm','tabProgress','tabDone','tabCancelled','btnChatSend','btnSaveService','btnWdSubmit']
      .forEach(id => { const el = document.getElementById(id); if (el) el.textContent = t[id]; });
    const lo = document.getElementById('btnLogoutText'); if (lo) lo.textContent = t.btnLogout;
    const heading = t.titles[currentView] || t.titles.orders;
    document.getElementById('pageTitle').textContent = heading[0];
    document.getElementById('pageSub').textContent = heading[1];
    updateBusyBtn();
    renderOrders();
  }

  function updateBusyBtn() {
    const btn = document.getElementById('btnToggleBusy');
    const isBusy = currentProfile.isWorking === true;
    const t = tr();
    btn.textContent = isBusy ? ('● ' + t.busy) : ('● ' + t.ready);
    btn.style.color = isBusy ? 'var(--warning)' : 'var(--success)';
  }

  document.getElementById('btnToggleBusy').addEventListener('click', async () => {
    if (!currentUser) return;
    const nextBusy = !(currentProfile.isWorking === true);
    await db.collection('user').doc(currentUser.uid).set({
      isWorking: nextBusy,
      statusKerja: nextBusy ? 'Sedang Sibuk' : 'Siap Order'
    }, { merge: true });
    currentProfile.isWorking = nextBusy;
    updateBusyBtn();
  });

  function switchView(view) {
    currentView = view;
    document.querySelectorAll('.nav-item[data-view]').forEach(b => b.classList.toggle('active', b.dataset.view === view));
    ['orders', 'chat', 'service', 'wallet', 'care', 'security'].forEach(v => {
      const el = document.getElementById('view-' + v);
      if (el) el.classList.toggle('hidden', v !== view);
    });
    const heading = tr().titles[view] || tr().titles.orders;
    document.getElementById('pageTitle').textContent = heading[0];
    document.getElementById('pageSub').textContent = heading[1];
  }

  let pendingEdPhoto = '';
  document.getElementById('edPhotoInput').addEventListener('change', (e) => {
    const file = e.target.files && e.target.files[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      pendingEdPhoto = reader.result;
      document.getElementById('edAvatarPreview').innerHTML = `<img src="${reader.result}" alt="" />`;
    };
    reader.readAsDataURL(file);
  });

  function listenProfile() {
    db.collection('user').doc(currentUser.uid).onSnapshot(doc => {
      if (!doc.exists) return;
      currentProfile = doc.data() || {};
      document.getElementById('userDisplayName').textContent = currentProfile.nama || 'Editor KuEditin';
      document.getElementById('userDisplayEmail').textContent = currentUser.email || '';
      document.getElementById('kpiBalance').textContent = KuWeb.rupiah(currentProfile.saldo || 0);
      updateBusyBtn();

      const st = String(currentProfile.status || '').toLowerCase();
      const isPending = (st === 'pending_hrd' || st === 'pending') && currentProfile.isApproved !== true;
      const waitEl = document.getElementById('waitingApprovalBanner');
      if (waitEl) waitEl.classList.toggle('hidden', !isPending);

      if (currentProfile.fotoProfil) {
        document.getElementById('edAvatarPreview').innerHTML = `<img src="${KuWeb.esc(currentProfile.fotoProfil)}" alt="" />`;
      } else {
        document.getElementById('edAvatarPreview').textContent = (currentProfile.nama || 'E').slice(0, 1).toUpperCase();
      }
      document.getElementById('srvName').value = currentProfile.nama || '';
      document.getElementById('srvPhone').value = currentProfile.noHp || '';
      document.getElementById('srvSkill').value = Array.isArray(currentProfile.skill) ? currentProfile.skill.join(', ') : (currentProfile.skill || currentProfile.tipe_editor || '');
      document.getElementById('srvPrice').value = Number(currentProfile.hargaMulai || currentProfile.harga || 100000);
      document.getElementById('srvSoft').value = currentProfile.software || '';
      document.getElementById('srvPort').value = currentProfile.portfolio || currentProfile.sampleUrl || '';
      document.getElementById('srvBio').value = currentProfile.deskripsi || currentProfile.visi_misi || currentProfile.pengalaman || '';
    });
  }

  function loadOrders() {
    db.collection('orders').where('editorId', '==', currentUser.uid).onSnapshot(snap => {
      ordersCache = [];
      let activeCount = 0;
      let doneCount = 0;
      snap.forEach(doc => {
        const d = doc.data() || {};
        ordersCache.push({ id: doc.id, ...d });
        const st = String(d.status || '').toLowerCase();
        if (st.includes('selesai') || st.includes('done')) doneCount++;
        else if (!st.includes('batal') && !st.includes('cancel')) activeCount++;
      });
      ordersCache.sort((a, b) => (b.createdAt?.toMillis?.() || 0) - (a.createdAt?.toMillis?.() || 0));
      document.getElementById('kpiTotal').textContent = ordersCache.length;
      document.getElementById('kpiActive').textContent = activeCount;
      document.getElementById('kpiDone').textContent = doneCount;
      renderOrders();
    });
  }

  function renderOrders() {
    const listEl = document.getElementById('orderList');
    const t = tr();
    const filtered = ordersCache.filter(o => {
      const st = String(o.status || '').toLowerCase();
      const prog = Number(o.progress || 0);
      if (currentTab === 'done') return st.includes('selesai') || st.includes('done');
      if (currentTab === 'cancelled') return st.includes('batal') || st.includes('cancel');
      if (currentTab === 'confirm') return (st.includes('menunggu') || st.includes('konfirmasi') || prog <= 10) && !st.includes('batal') && !st.includes('selesai');
      return !st.includes('menunggu') && !st.includes('konfirmasi') && !st.includes('selesai') && !st.includes('done') && !st.includes('batal') && !st.includes('cancel');
    });

    if (!filtered.length) {
      listEl.innerHTML = `<div class="empty-box">${t.noOrders}</div>`;
      return;
    }

    listEl.innerHTML = filtered.map(o => {
      const st = String(o.status || '');
      const stLow = st.toLowerCase();
      const prog = Number(o.progress || 0);
      const isPending = stLow.includes('menunggu') || stLow.includes('konfirmasi') || prog <= 10;
      const isClosed = stLow.includes('selesai') || stLow.includes('done') || stLow.includes('batal');
      return `
        <div class="order-card">
          <div class="order-top">
            <div>
              <div style="font-weight:800; font-size:15px;">${KuWeb.esc(o.judul || o.packageName || 'Proyek Editing')}</div>
              <div style="font-size:12.5px; color:var(--text-muted);">Klien: ${KuWeb.esc(o.clientName || '-')} • ${KuWeb.esc(o.packageName || o.service || '')}</div>
            </div>
            <span class="badge ${KuWeb.statusBadgeClass(st)}">${KuWeb.esc(KuWeb.localizeStatus(st))} • ${prog}%</span>
          </div>
          <div style="font-size:13px; color:var(--text-secondary); background:var(--surface-alt); padding:10px 12px; border-radius:10px;">
            <strong>Brief:</strong> ${KuWeb.esc(o.brief || '-')}
          </div>
          <div style="display:flex; justify-content:space-between; align-items:center; font-size:13px;">
            <span>Nilai Pesanan: <strong style="color:var(--primary);">${KuWeb.rupiah(o.price || o.harga || 0)}</strong> (Net 90%: ${KuWeb.rupiah(Math.round(Number(o.price || o.harga || 0) * 0.9))})</span>
          </div>
          <div class="progress-track"><div class="progress-fill" style="width:${Math.min(100, Math.max(0, prog))}%"></div></div>
          <div style="display:flex; gap:8px; flex-wrap:wrap; margin-top:4px;">
            ${isPending && !isClosed ? `
              <button class="btn btn-primary btn-sm" data-accept-ord="${KuWeb.esc(o.id)}">${t.acceptBtn}</button>
              <button class="btn btn-danger btn-sm" data-reject-ord="${KuWeb.esc(o.id)}">${t.rejectBtn}</button>
            ` : ''}
            ${!isPending && !isClosed ? `
              <button class="btn btn-primary btn-sm" data-deliver-ord="${KuWeb.esc(o.id)}">${t.deliverBtn}</button>
            ` : ''}
            <button class="btn btn-outline btn-sm" data-chat-client="${KuWeb.esc(o.clientId || '')}" data-chat-name="${KuWeb.esc(o.clientName || 'Klien')}">${t.chatBtn}</button>
          </div>
        </div>`;
    }).join('');

    listEl.querySelectorAll('[data-accept-ord]').forEach(b => {
      b.addEventListener('click', () => updateOrderStatus(b.dataset.acceptOrd, 'Sedang berlangsung', 30));
    });
    listEl.querySelectorAll('[data-reject-ord]').forEach(b => {
      b.addEventListener('click', () => updateOrderStatus(b.dataset.rejectOrd, 'Batal', 0));
    });
    listEl.querySelectorAll('[data-deliver-ord]').forEach(b => {
      b.addEventListener('click', () => {
        activeOrderId = b.dataset.deliverOrd;
        const ord = ordersCache.find(x => x.id === activeOrderId);
        document.getElementById('delivProgress').value = ord ? Math.max(50, Number(ord.progress || 80)) : 80;
        document.getElementById('delivUrl').value = (ord && ord.resultUrl) || '';
        document.getElementById('deliverModal').classList.add('open');
      });
    });
    listEl.querySelectorAll('[data-chat-client]').forEach(b => {
      b.addEventListener('click', () => startOrOpenChat(b.dataset.chatClient, b.dataset.chatName));
    });
  }

  async function updateOrderStatus(orderId, status, progress, extra = {}) {
    try {
      await db.collection('orders').doc(orderId).update({ status, progress, ...extra });
      KuWeb.toast('Status pesanan diperbarui.');
    } catch (err) {
      KuWeb.toast('Gagal: ' + err.message);
    }
  }

  document.getElementById('btnCloseDeliverModal').addEventListener('click', () => {
    document.getElementById('deliverModal').classList.remove('open');
  });

  document.getElementById('deliverForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    if (!activeOrderId) return;
    const prog = Number(document.getElementById('delivProgress').value || 80);
    const url = document.getElementById('delivUrl').value.trim();
    const st = document.getElementById('delivStatus').value;
    await updateOrderStatus(activeOrderId, st, prog, url ? { resultUrl: url } : {});
    document.getElementById('deliverModal').classList.remove('open');
  });

  async function startOrOpenChat(clientId, clientName) {
    if (!clientId) return;
    const chatId = [currentUser.uid, clientId].sort().join('_');
    await db.collection('chats').doc(chatId).set({
      participants: [currentUser.uid, clientId],
      clientId,
      clientName: clientName || 'Klien',
      editorId: currentUser.uid,
      editorName: currentProfile.nama || 'Editor',
      updatedAt: firebase.firestore.FieldValue.serverTimestamp()
    }, { merge: true });
    switchView('chat');
    openChatRoom(chatId, clientName || 'Klien');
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
        const name = r.clientName || 'Klien';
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
          box.innerHTML = `<div style="margin:auto; color:var(--text-muted); font-size:13px;">Mulai diskusi dengan ${KuWeb.esc(title)}.</div>`;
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

  document.getElementById('serviceForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const price = Number(document.getElementById('srvPrice').value || 100000);
    const upd = {
      nama: document.getElementById('srvName').value.trim(),
      noHp: document.getElementById('srvPhone').value.trim(),
      skill: document.getElementById('srvSkill').value.trim(),
      tipe_editor: document.getElementById('srvSkill').value.trim(),
      hargaMulai: price,
      harga: price,
      software: document.getElementById('srvSoft').value.trim(),
      portfolio: document.getElementById('srvPort').value.trim(),
      sampleUrl: document.getElementById('srvPort').value.trim(),
      deskripsi: document.getElementById('srvBio').value.trim()
    };
    if (pendingEdPhoto) upd.fotoProfil = pendingEdPhoto;
    await db.collection('user').doc(currentUser.uid).set(upd, { merge: true });
    KuWeb.toast('Profil & tarif jasa berhasil disimpan!');
  });

  document.getElementById('edChangePassForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const p1 = document.getElementById('edCpNew').value;
    const p2 = document.getElementById('edCpConfirm').value;
    if (p1 !== p2) { KuWeb.toast('Konfirmasi kata sandi baru tidak sama.'); return; }
    try {
      await currentUser.updatePassword(p1);
      document.getElementById('edChangePassForm').reset();
      KuWeb.toast('Kata sandi berhasil diperbarui!');
    } catch (err) {
      KuWeb.toast('Gagal ubah kata sandi (silakan login ulang): ' + err.message);
    }
  });

  function loadWithdrawals() {
    db.collection('withdrawals').where('editorId', '==', currentUser.uid).onSnapshot(snap => {
      const box = document.getElementById('withdrawHistory');
      const items = [];
      snap.forEach(d => items.push({ id: d.id, ...d.data() }));
      items.sort((a, b) => (b.createdAt?.toMillis?.() || 0) - (a.createdAt?.toMillis?.() || 0));
      if (!items.length) {
        box.innerHTML = `<div class="empty-box">Belum ada riwayat penarikan.</div>`;
        return;
      }
      box.innerHTML = items.map(w => `
        <div style="border:1px solid var(--border); border-radius:12px; padding:12px; display:flex; justify-content:space-between; align-items:center;">
          <div>
            <div style="font-weight:800; font-size:14px;">${KuWeb.rupiah(w.amount || w.nominal || 0)}</div>
            <div style="font-size:12px; color:var(--text-muted);">${KuWeb.esc(w.bankName || w.method || '')} • ${KuWeb.esc(w.accountNumber || '')}</div>
          </div>
          <span class="badge ${KuWeb.statusBadgeClass(w.status)}">${KuWeb.esc(w.status || 'Pending')}</span>
        </div>`).join('');
    });
  }

  document.getElementById('withdrawForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const amount = Number(document.getElementById('wdAmount').value || 0);
    const curSaldo = Number(currentProfile.saldo || 0);
    if (amount > curSaldo) {
      KuWeb.toast('Saldo tidak mencukupi untuk nominal tersebut.');
      return;
    }
    const btn = document.getElementById('btnWdSubmit');
    btn.disabled = true;
    try {
      await db.collection('withdrawals').add({
        editorId: currentUser.uid,
        editorName: currentProfile.nama || currentUser.email,
        bankName: document.getElementById('wdBank').value,
        method: document.getElementById('wdBank').value,
        accountNumber: document.getElementById('wdAccNo').value.trim(),
        accountName: document.getElementById('wdAccName').value.trim(),
        amount,
        nominal: amount,
        status: 'Menunggu Konfirmasi',
        createdAt: firebase.firestore.FieldValue.serverTimestamp()
      });
      document.getElementById('withdrawForm').reset();
      KuWeb.toast('Permintaan penarikan saldo dikirim ke Admin.');
    } catch (err) {
      KuWeb.toast('Gagal: ' + err.message);
    } finally {
      btn.disabled = false;
    }
  });

  document.querySelectorAll('.nav-item[data-view]').forEach(btn => {
    btn.addEventListener('click', () => switchView(btn.dataset.view));
  });
  document.querySelectorAll('#orderTabs .chip').forEach(ch => {
    ch.addEventListener('click', () => {
      document.querySelectorAll('#orderTabs .chip').forEach(c => c.classList.remove('active'));
      ch.classList.add('active');
      currentTab = ch.dataset.tab;
      renderOrders();
    });
  });
  document.getElementById('btnLogout').addEventListener('click', async () => {
    await auth.signOut();
    window.location.href = '/';
  });

  const careWidget = KuWeb.initKuEditinCare({
    getUser: () => currentUser,
    getProfile: () => currentProfile
  });

  KuWeb.initThemeButton();
  KuWeb.initLangButtons(() => { applyI18n(); careWidget.resetWelcome(); });
  applyI18n();
  careWidget.resetWelcome();

  auth.onAuthStateChanged(user => {
    if (!user) { window.location.href = '/'; return; }
    currentUser = user;
    listenProfile();
    loadOrders();
    loadChats();
    loadWithdrawals();
    careWidget.attachListeners();
  });
})();

