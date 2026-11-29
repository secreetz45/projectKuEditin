const state = {
    currentTab: 'tab-dashboard',
    isLiveConnected: false,
    currentUser: null,
    pendingEditors: [],
    orders: [],
    disputes: [],
    withdrawals: [],
    supportTickets: [],
    users: [],
    listeners: [],
    listenerErrors: {}
};

const app = {
    init() {
        this.bindEvents();
        if (!isFirebaseLive || !auth || !db) {
            this.showLoginError('Firebase tidak dapat diinisialisasi. Periksa koneksi dan konfigurasi Firebase.');
            document.getElementById('login-submit').disabled = true;
            this.setConnectionStatus(false, 'Firebase tidak tersedia');
            return;
        }

        auth.onAuthStateChanged(user => {
            if (!user) {
                this.stopListeners();
                this.showLogin();
                return;
            }
            this.verifyAdmin(user);
        }, error => {
            this.showLoginError(`Gagal memeriksa sesi login: ${error.message}`);
        });
    },

    bindEvents() {
        document.querySelectorAll('.menu-item[data-tab]').forEach(item => {
            item.addEventListener('click', event => {
                event.preventDefault();
                this.switchTab(item.getAttribute('data-tab'));
            });
        });

        document.getElementById('admin-login-form').addEventListener('submit', event => {
            event.preventDefault();
            this.login();
        });

        document.getElementById('logout-button').addEventListener('click', () => this.logout());
        document.getElementById('search-orders').addEventListener('input', () => this.applyOrdersFilter());
        document.getElementById('filter-escrow-status').addEventListener('change', () => this.applyOrdersFilter());
        document.getElementById('export-orders-btn').addEventListener('click', () => this.exportOrdersCsv());
        document.getElementById('search-users').addEventListener('input', () => this.applyUsersFilter());
        document.getElementById('filter-user-role').addEventListener('change', () => this.applyUsersFilter());
        document.getElementById('filter-support-priority').addEventListener('change', () => this.applySupportFilter());
        const syncEmailsBtn = document.getElementById('sync-emails-btn');
        if (syncEmailsBtn) syncEmailsBtn.addEventListener('click', () => this.syncIncomingEmails(false));
        document.getElementById('add-admin-btn').addEventListener('click', () => this.showAddAdminModal());
        document.getElementById('export-users-btn').addEventListener('click', () => this.exportUsersCsv());

        const modal = document.getElementById('detail-modal');
        document.getElementById('modal-close-btn').addEventListener('click', () => this.closeModal());
        modal.addEventListener('click', event => {
            if (event.target === modal) this.closeModal();
        });
        document.addEventListener('keydown', event => {
            if (event.key === 'Escape' && !modal.hidden) this.closeModal();
        });

        const mobileBtn = document.getElementById('mobile-menu-btn');
        const backdrop = document.getElementById('sidebar-backdrop');
        if (mobileBtn) mobileBtn.addEventListener('click', () => this.toggleMobileSidebar(true));
        if (backdrop) backdrop.addEventListener('click', () => this.toggleMobileSidebar(false));
    },

    toggleMobileSidebar(open) {
        const sidebar = document.getElementById('admin-sidebar');
        const backdrop = document.getElementById('sidebar-backdrop');
        if (!sidebar || !backdrop) return;
        sidebar.classList.toggle('open', open);
        backdrop.hidden = !open;
    },

    async login() {
        const submitButton = document.getElementById('login-submit');
        const email = document.getElementById('admin-email').value.trim();
        const password = document.getElementById('admin-password').value;
        submitButton.disabled = true;
        this.showLoginError('');
        try {
            await auth.signInWithEmailAndPassword(email, password);
        } catch (error) {
            this.showLoginError(this.authErrorMessage(error));
        } finally {
            submitButton.disabled = false;
        }
    },

    showBootstrapForm(show) {
        document.getElementById('admin-login-form').hidden = show;
        document.getElementById('show-bootstrap-button').hidden = show;
        document.getElementById('bootstrap-form').hidden = !show;
        this.showLoginError('');
        this.showBootstrapError('');
    },

    showBootstrapError(message) {
        const errorBox = document.getElementById('bootstrap-error');
        errorBox.textContent = message;
        errorBox.hidden = !message;
    },

    async bootstrapAdmin() {
        const submitButton = document.getElementById('bootstrap-submit');
        if (!functions) {
            this.showBootstrapError('Layanan setup admin belum tersedia. Deploy Cloud Function terlebih dahulu.');
            return;
        }

        const name = document.getElementById('bootstrap-name').value.trim();
        const email = document.getElementById('bootstrap-email').value.trim();
        const password = document.getElementById('bootstrap-password').value;
        const setupKey = document.getElementById('bootstrap-key').value;
        submitButton.disabled = true;
        this.showBootstrapError('');

        try {
            const createFirstAdmin = functions.httpsCallable('bootstrapFirstAdmin');
            await createFirstAdmin({ name, email, password, setupKey });
        } catch (error) {
            const setupAlreadyUsed = error.code === 'functions/failed-precondition'
                || (error.code === 'functions/already-exists' && /setup admin/i.test(error.message));
            const message = setupAlreadyUsed
                ? 'Setup admin pertama sudah pernah digunakan. Silakan login dengan akun admin yang sudah dibuat.'
                : error.code === 'functions/already-exists'
                    ? 'Email tersebut sudah terdaftar. Gunakan email lain atau masuk dengan akun yang ada.'
                    : error.code === 'functions/not-found'
                        ? 'Layanan setup admin belum ditemukan. Deploy Cloud Function bootstrapFirstAdmin ke project mediamatchz di region asia-southeast1, lalu buka dashboard melalui URL Hosting.'
                        : error.code === 'functions/unauthenticated' || error.code === 'functions/permission-denied'
                            ? 'Kode setup salah atau tidak valid. Pastikan kode sama dengan secret ADMIN_BOOTSTRAP_KEY di Firebase.'
                            : error.code === 'functions/invalid-argument'
                                ? `Data pembuatan akun tidak valid: ${error.message}`
                                : error.code === 'functions/unavailable' || error.code === 'functions/deadline-exceeded'
                                    ? 'Layanan Firebase sementara tidak tersedia. Periksa koneksi dan coba lagi.'
                                    : `Gagal membuat akun admin (${error.code || 'error'}): ${error.message}`;
            this.showBootstrapError(message);
            return;
        } finally {
            submitButton.disabled = false;
        }

        document.getElementById('admin-email').value = email;
        document.getElementById('bootstrap-key').value = '';
        this.showBootstrapForm(false);
        try {
            await auth.signInWithEmailAndPassword(email, password);
        } catch (error) {
            this.showLoginError(`Akun admin berhasil dibuat. Silakan login dengan email tersebut: ${this.authErrorMessage(error)}`);
        } finally {
            document.getElementById('bootstrap-password').value = '';
        }
    },

    async logout() {
        try {
            await auth.signOut();
        } catch (error) {
            this.showDataError(`Gagal keluar: ${error.message}`);
        }
    },

    async verifyAdmin(user) {
        try {
            const profile = await db.collection('user').doc(user.uid).get();
            if (!profile.exists || String(profile.get('role') || '').toLowerCase() !== 'admin') {
                await auth.signOut();
                this.showLoginError('Akun ini tidak memiliki akses administrator. Gunakan akun dengan role "admin".');
                return;
            }

            state.currentUser = user;
            document.getElementById('admin-name').textContent = profile.get('nama') || profile.get('name') || 'Administrator';
            document.getElementById('admin-email-label').textContent = user.email || '';
            document.getElementById('admin-sidebar').hidden = false;
            document.getElementById('admin-main').hidden = false;
            document.getElementById('login-screen').hidden = true;
            this.showLoginError('');
            this.startListeners();
        } catch (error) {
            this.showLoginError(`Akun berhasil login, tetapi role admin tidak dapat diverifikasi: ${error.message}`);
            try {
                await auth.signOut();
            } catch (signOutError) {
                this.showLoginError(`Tidak dapat memverifikasi admin dan gagal keluar: ${signOutError.message}`);
            }
        }
    },

    showLogin() {
        state.currentUser = null;
        document.getElementById('login-screen').hidden = false;
        document.getElementById('admin-sidebar').hidden = true;
        document.getElementById('admin-main').hidden = true;
        this.setConnectionStatus(false, 'Firebase: belum login');
    },

    showLoginError(message) {
        const errorBox = document.getElementById('login-error');
        errorBox.textContent = message;
        errorBox.hidden = !message;
    },

    authErrorMessage(error) {
        if (error.code === 'auth/invalid-credential' || error.code === 'auth/wrong-password' || error.code === 'auth/user-not-found') {
            return 'Email atau password salah.';
        }
        if (error.code === 'auth/too-many-requests') return 'Terlalu banyak percobaan. Coba lagi beberapa saat.';
        return `Gagal login: ${error.message}`;
    },

    switchTab(tabId) {
        state.currentTab = tabId;
        document.querySelectorAll('.menu-item').forEach(element => element.classList.remove('active'));
        const activeLink = document.querySelector(`.menu-item[data-tab="${tabId}"]`);
        if (activeLink) activeLink.classList.add('active');
        document.querySelectorAll('.tab-pane').forEach(element => element.classList.remove('active'));
        const pane = document.getElementById(tabId);
        if (pane) pane.classList.add('active');
        this.updateHeader(tabId);
        this.toggleMobileSidebar(false);
    },

    updateHeader(tabId) {
        const headers = {
            'tab-dashboard': ['Dashboard Overview', 'Ringkasan pengguna, pendaftaran, transaksi, dan dana escrow'],
            'tab-verifikasi': ['Pendaftaran Editor', 'Daftar akun editor yang menunggu verifikasi'],
            'tab-transaksi': ['Transaksi Escrow', 'Pantau pesanan dan status dana rekening bersama'],
            'tab-dispute': ['Laporan Sengketa', 'Pantau laporan hasil tidak sesuai dan indikasi penipuan'],
            'tab-withdrawal': ['Pengajuan Penarikan', 'Daftar permintaan pencairan saldo editor'],
            'tab-support': ['Tiket Bantuan Aplikasi', 'Keluhan dan laporan bug yang diteruskan dari Asisten KuEditin'],
            'tab-users': ['Daftar Pengguna', 'Akun klien dan editor yang tersimpan di Firebase']
        };
        if (headers[tabId]) {
            document.getElementById('topbar-title').textContent = headers[tabId][0];
            document.getElementById('topbar-desc').textContent = headers[tabId][1];
        }
    },

    formatRupiah(value) {
        return 'Rp ' + this.number(value).toLocaleString('id-ID');
    },

    number(value) {
        if (typeof value === 'number' && Number.isFinite(value)) return value;
        const parsed = Number(String(value ?? '').replace(/[^\d.-]/g, ''));
        return Number.isFinite(parsed) ? parsed : 0;
    },

    timestamp(value) {
        if (!value) return null;
        if (typeof value.toDate === 'function') return value.toDate();
        if (value instanceof Date) return value;
        if (typeof value === 'number') return new Date(value);
        return null;
    },

    formatDate(value, includeTime = false) {
        const date = this.timestamp(value);
        if (!date || Number.isNaN(date.getTime())) return '-';
        return new Intl.DateTimeFormat('id-ID', includeTime
            ? { dateStyle: 'medium', timeStyle: 'short' }
            : { dateStyle: 'medium' }).format(date);
    },

    setConnectionStatus(isLive, message) {
        const badge = document.getElementById('firebase-status-label');
        badge.textContent = message;
        badge.previousElementSibling.style.backgroundColor = isLive ? '#10B981' : '#F59E0B';
        state.isLiveConnected = isLive;
    },

    startListeners() {
        this.stopListeners();
        state.pendingEditors = [];
        state.orders = [];
        state.disputes = [];
        state.withdrawals = [];
        state.supportTickets = [];
        state.users = [];
        state.listenerErrors = {};
        this.setConnectionStatus(true, 'Firebase: tersambung');
        this.renderAll();

        this.listen('users', 'user', snapshot => {
            state.users = snapshot.docs.map(doc => ({ id: doc.id, ...doc.data() }));
            state.pendingEditors = state.users.filter(user => {
                const role = String(user.role || '').toLowerCase();
                const status = String(user.status || '').toLowerCase();
                return role === 'editor' && user.isApproved !== true && user.isVerified !== true
                    && ['pending_hrd', 'pending', 'waiting_approval'].includes(status);
            });
            this.renderAll();
        });

        this.listen('orders', 'orders', snapshot => {
            state.orders = snapshot.docs.map(doc => {
                const data = doc.data();
                return {
                    ...data,
                    docId: doc.id,
                    amount: this.number(data.price ?? data.totalPrice ?? data.paymentNominal ?? data.dp),
                    dateValue: data.createdAt
                };
            }).sort((a, b) => (this.timestamp(b.dateValue)?.getTime() || 0) - (this.timestamp(a.dateValue)?.getTime() || 0));
            this.renderAll();
        });

        this.listen('withdrawals', 'withdrawals', snapshot => {
            state.withdrawals = snapshot.docs.map(doc => ({ id: doc.id, ...doc.data() }))
                .sort((a, b) => (this.timestamp(b.createdAt)?.getTime() || 0) - (this.timestamp(a.createdAt)?.getTime() || 0));
            this.renderAll();
        });

        this.listen('disputes', 'disputes', snapshot => {
            state.disputes = snapshot.docs.map(doc => ({ id: doc.id, ...doc.data() }))
                .sort((a, b) => (this.timestamp(b.createdAt)?.getTime() || 0) - (this.timestamp(a.createdAt)?.getTime() || 0));
            this.renderAll();
        });

        this.listen('support_tickets', 'support_tickets', snapshot => {
            state.supportTickets = snapshot.docs.map(doc => ({ id: doc.id, ...doc.data() }))
                .sort((a, b) => (this.timestamp(b.createdAt)?.getTime() || 0) - (this.timestamp(a.createdAt)?.getTime() || 0));
            this.renderAll();
        });

        this.startGmailEmailPolling();
    },

    listen(key, collection, onSnapshot) {
        const unsubscribe = db.collection(collection).onSnapshot(snapshot => {
            delete state.listenerErrors[key];
            onSnapshot(snapshot);
            this.updateErrorBanner();
            this.setConnectionStatus(Object.keys(state.listenerErrors).length === 0,
                Object.keys(state.listenerErrors).length ? 'Firebase: sebagian data gagal dimuat' : 'Firebase: tersambung (live)');
        }, error => {
            state.listenerErrors[key] = error.message;
            this.updateErrorBanner();
            this.setConnectionStatus(false, 'Firebase: akses data bermasalah');
            console.error(`Firestore ${collection} listener failed:`, error);
        });
        state.listeners.push(unsubscribe);
    },

    stopListeners() {
        state.listeners.forEach(unsubscribe => unsubscribe());
        state.listeners = [];
        this.stopGmailEmailPolling();
    },

    updateErrorBanner() {
        const banner = document.getElementById('data-alert');
        const errors = Object.entries(state.listenerErrors);
        banner.textContent = errors.length
            ? `Sebagian data tidak dapat dibaca (${errors.map(([name, message]) => `${name}: ${message}`).join(' | ')}). Periksa aturan akses Firestore.`
            : '';
        banner.hidden = errors.length === 0;
    },

    showDataError(message) {
        state.listenerErrors.session = message;
        this.updateErrorBanner();
    },

    renderAll() {
        if (this._renderFrame) cancelAnimationFrame(this._renderFrame);
        this._renderFrame = requestAnimationFrame(() => {
            this._renderFrame = null;
            this.renderStats();
            this.renderRecentOrders();
            this.renderVerificationTable();
            this.renderOrdersTable();
            this.renderDisputesTable();
            this.renderWithdrawalsTable();
            this.renderSupportTicketsTable();
            this.renderUsersTable();
        });
    },

    escrowStatus(order) {
        const escrow = String(order.escrowStatus || '').toLowerCase();
        const status = String(order.status || '').toLowerCase();
        if (escrow === 'released' || escrow.includes('lepas') || status.includes('selesai')) return 'Dilepaskan';
        if (escrow === 'refunded' || status.includes('batal') || status.includes('refund')) return 'Dikembalikan';
        if (status.includes('dispute') || status.includes('sengketa')) return 'Sengketa';
        return 'Tertahan';
    },

    isActiveOrder(order) {
        return !['Dilepaskan', 'Dikembalikan'].includes(this.escrowStatus(order));
    },

    renderStats() {
        const escrowTotal = state.orders.filter(order => this.isActiveOrder(order))
            .reduce((sum, order) => sum + this.number(order.amount), 0);
        const pendingWithdrawals = state.withdrawals.filter(item => {
            const status = String(item.status || '').toLowerCase();
            return !status.includes('selesai') && !status.includes('ditolak') && !status.includes('batal');
        }).length;
        document.getElementById('stat-escrow-balance').textContent = this.formatRupiah(escrowTotal);
        document.getElementById('stat-active-orders').textContent = state.orders.filter(order => this.isActiveOrder(order)).length;
        document.getElementById('stat-users').textContent = state.users.length;
        document.getElementById('stat-pending-approval').textContent = state.pendingEditors.length;
        document.getElementById('stat-pending-withdrawals').textContent = pendingWithdrawals;
        document.getElementById('badge-pending-count').textContent = state.pendingEditors.length;
        document.getElementById('badge-dispute-count').textContent = state.disputes.length;
        const openSupportCount = state.supportTickets.filter(t => {
            const st = String(t.status || '').toLowerCase();
            const prio = String(t.priority || '').toLowerCase();
            return prio === 'important' && !st.includes('selesai');
        }).length;
        document.getElementById('badge-support-count').textContent = openSupportCount;
    },

    cell(row, value, className = '') {
        const cell = document.createElement('td');
        cell.textContent = value == null || value === '' ? '-' : String(value);
        if (className) cell.className = className;
        row.appendChild(cell);
        return cell;
    },

    badge(row, value, type = 'neutral') {
        const cell = document.createElement('td');
        const badge = document.createElement('span');
        badge.className = `badge badge-${type}`;
        badge.textContent = value;
        cell.appendChild(badge);
        row.appendChild(cell);
    },

    setEmpty(tbody, columns, message) {
        tbody.replaceChildren();
        const row = document.createElement('tr');
        const cell = document.createElement('td');
        cell.colSpan = columns;
        cell.className = 'empty-state';
        cell.textContent = message;
        row.appendChild(cell);
        tbody.appendChild(row);
    },

    orderName(order, field) {
        const id = order[field];
        const user = state.users.find(item => item.id === id);
        const explicitName = field === 'clientId' ? order.clientName : order.editorName;
        return explicitName || (user && (user.nama || user.name)) || (id ? `Pengguna ${id.slice(0, 7)}` : '-');
    },

    orderTitle(order) {
        return order.packageName || order.judul || order.service || 'Pesanan';
    },

    renderRecentOrders() {
        const tbody = document.getElementById('table-recent-orders');
        tbody.replaceChildren();
        if (!state.orders.length) return this.setEmpty(tbody, 9, 'Belum ada data pesanan.');
        state.orders.slice(0, 5).forEach(order => {
            const row = document.createElement('tr');
            this.cell(row, `#${order.docId.slice(0, 10).toUpperCase()}`);
            this.cell(row, this.orderName(order, 'clientId'));
            this.cell(row, this.orderName(order, 'editorId'));
            this.cell(row, this.orderTitle(order));
            this.cell(row, this.formatRupiah(order.amount));
            this.cell(row, `${order.status || 'Diproses'}${order.progress ? ` (${order.progress}%)` : ''}`);
            this.badge(row, this.escrowStatus(order), this.escrowBadge(this.escrowStatus(order)));
            this.cell(row, this.formatDate(order.createdAt));
            this.actionCell(row, [
                { label: 'Detail', className: 'btn-outline', onClick: () => this.showOrderDetail(order.docId) }
            ]);
            tbody.appendChild(row);
        });
    },

    renderVerificationTable() {
        const tbody = document.getElementById('table-editor-verification');
        tbody.replaceChildren();
        if (!state.pendingEditors.length) return this.setEmpty(tbody, 7, 'Belum ada pendaftaran editor yang menunggu verifikasi.');
        state.pendingEditors.forEach(user => {
            const row = document.createElement('tr');
            this.cell(row, user.nama || user.name || `Pengguna ${user.id.slice(0, 7)}`);
            this.cell(row, user.email || '-');
            this.cell(row, user.noHp || user.phone || '-');
            this.cell(row, Array.isArray(user.skill) ? user.skill.join(', ') : user.skill || user.tipe_editor || '-');
            const portfolioCell = document.createElement('td');
            const url = this.safeUrl(user.portfolio);
            if (url) {
                const link = document.createElement('a');
                link.href = url;
                link.target = '_blank';
                link.rel = 'noopener noreferrer';
                link.textContent = 'Buka portofolio';
                portfolioCell.appendChild(link);
            } else {
                portfolioCell.textContent = user.portfolio || '-';
            }
            row.appendChild(portfolioCell);
            this.cell(row, this.formatDate(user.createdAt));
            this.actionCell(row, [
                { label: 'Detail', className: 'btn-outline', onClick: () => this.showEditorVerificationDetail(user.id) },
                { label: 'Setujui', className: 'btn-success', onClick: () => this.approveEditor(user.id) },
                { label: 'Tolak', className: 'btn-danger', onClick: () => this.showEditorVerificationDetail(user.id) }
            ]);
            tbody.appendChild(row);
        });
    },

    renderOrdersTable() {
        const tbody = document.getElementById('table-all-orders');
        tbody.replaceChildren();
        if (!state.orders.length) return this.setEmpty(tbody, 9, 'Belum ada data pesanan.');
        state.orders.forEach(order => {
            const row = document.createElement('tr');
            const escrow = this.escrowStatus(order);
            row.dataset.escrow = escrow;
            this.cell(row, `#${order.docId}`);
            this.cell(row, this.orderName(order, 'clientId'));
            this.cell(row, this.orderName(order, 'editorId'));
            this.cell(row, this.orderTitle(order));
            this.cell(row, this.formatRupiah(order.amount));
            this.cell(row, order.status || '-');
            this.badge(row, escrow, this.escrowBadge(escrow));
            this.cell(row, this.formatDate(order.createdAt));
            const actions = [
                { label: 'Detail', className: 'btn-outline', onClick: () => this.showOrderDetail(order.docId) }
            ];
            if (escrow === 'Tertahan' || escrow === 'Sengketa') {
                actions.push({ label: 'Lepas Escrow', className: 'btn-success', onClick: () => this.releaseEscrow(order.docId) });
            }
            this.actionCell(row, actions);
            tbody.appendChild(row);
        });
        this.applyOrdersFilter();
    },

    applyOrdersFilter() {
        const query = document.getElementById('search-orders').value.trim().toLocaleLowerCase('id');
        const escrowFilter = document.getElementById('filter-escrow-status').value.trim().toLocaleLowerCase('id');
        document.querySelectorAll('#table-all-orders tr').forEach(row => {
            const text = row.textContent.toLocaleLowerCase('id');
            const matchesQuery = !query || text.includes(query);
            const matchesEscrow = !escrowFilter || (row.dataset.escrow || '').toLocaleLowerCase('id') === escrowFilter;
            row.hidden = !(matchesQuery && matchesEscrow);
        });
    },

    escrowBadge(status) {
        if (status === 'Dilepaskan') return 'active';
        if (status === 'Sengketa') return 'danger';
        if (status === 'Dikembalikan') return 'neutral';
        return 'escrow';
    },

    renderDisputesTable() {
        const tbody = document.getElementById('table-disputes');
        tbody.replaceChildren();
        if (!state.disputes.length) return this.setEmpty(tbody, 8, 'Belum ada laporan sengketa.');
        state.disputes.forEach(dispute => {
            const orderRef = String(dispute.orderRef || '').replace(/^#/, '').toLowerCase();
            const order = orderRef ? state.orders.find(item => item.docId.toLowerCase() === orderRef
                || item.docId.toLowerCase().startsWith(orderRef)) : undefined;
            const reporter = state.users.find(item => item.id === dispute.uid);
            const reported = order && state.users.find(item => item.id === order.editorId);
            const isResolved = String(dispute.status || '').toLowerCase().includes('selesai');
            const row = document.createElement('tr');
            this.cell(row, dispute.orderRef || '-');
            this.cell(row, reporter ? (reporter.nama || reporter.name) : dispute.uid || '-');
            this.cell(row, (reported && (reported.nama || reported.name)) || (order && order.editorName) || dispute.reported || '-');
            this.cell(row, dispute.title || dispute.description || '-');
            this.cell(row, order ? this.formatRupiah(order.amount) : '-');
            this.cell(row, this.formatDate(dispute.createdAt));
            this.badge(row, dispute.status || 'Baru', isResolved ? 'active' : 'pending');
            const actions = [
                { label: 'Detail', className: 'btn-outline', onClick: () => this.showDisputeDetail(dispute.id) }
            ];
            if (!isResolved) {
                actions.push({ label: 'Selesaikan', className: 'btn-success', onClick: () => this.resolveDispute(dispute.id) });
            }
            this.actionCell(row, actions);
            tbody.appendChild(row);
        });
    },

    renderWithdrawalsTable() {
        const tbody = document.getElementById('table-withdrawals');
        tbody.replaceChildren();
        if (!state.withdrawals.length) return this.setEmpty(tbody, 9, 'Belum ada pengajuan penarikan.');
        state.withdrawals.forEach(withdrawal => {
            const user = state.users.find(item => item.id === withdrawal.uid);
            const row = document.createElement('tr');
            this.cell(row, withdrawal.editorName || (user && (user.nama || user.name)) || (withdrawal.uid ? `Pengguna ${withdrawal.uid.slice(0, 7)}` : '-'));
            this.cell(row, withdrawal.method || '-');
            this.cell(row, withdrawal.account || '-');
            this.cell(row, withdrawal.accountHolder || (user && (user.nama || user.name)) || '-');
            this.cell(row, this.formatRupiah(withdrawal.amount));
            this.cell(row, this.formatDate(withdrawal.createdAt, true));
            const status = withdrawal.status || 'Menunggu Proses';
            const lowerStatus = status.toLowerCase();
            const isDone = lowerStatus.includes('selesai');
            const isRejected = lowerStatus.includes('ditolak') || lowerStatus.includes('batal');
            this.badge(row, status, isDone ? 'active' : isRejected ? 'danger' : 'pending');
            this.cell(row, withdrawal.id);
            const actions = [
                { label: 'Detail', className: 'btn-outline', onClick: () => this.showWithdrawalDetail(withdrawal.id) }
            ];
            if (!isDone && !isRejected) {
                actions.push({ label: 'Konfirmasi', className: 'btn-success', onClick: () => this.confirmWithdrawal(withdrawal.id) });
                actions.push({ label: 'Tolak', className: 'btn-danger', onClick: () => this.showWithdrawalDetail(withdrawal.id) });
            }
            this.actionCell(row, actions);
            tbody.appendChild(row);
        });
    },

    renderSupportTicketsTable() {
        const tbody = document.getElementById('table-support-tickets');
        tbody.replaceChildren();
        if (!state.supportTickets.length) return this.setEmpty(tbody, 7, 'Belum ada tiket bantuan dari pengguna.');
        state.supportTickets.forEach(ticket => {
            const row = document.createElement('tr');
            const status = ticket.status || 'Menunggu Admin';
            const priority = ticket.priority || 'Hanya Bertanya';
            const isImportant = priority.toLowerCase() === 'important';
            const isDone = status.toLowerCase().includes('selesai');
            row.dataset.priority = priority;
            this.cell(row, `${ticket.userName || 'Pengguna'} (${ticket.userEmail || ticket.userRole || 'guest'})`);
            this.badge(row, priority, isImportant ? 'danger' : 'neutral');
            this.cell(row, ticket.category || 'Bantuan Umum');
            this.cell(row, ticket.summary || '-');
            this.cell(row, this.formatDate(ticket.createdAt, true));
            this.badge(row, status, isDone ? 'active' : isImportant ? 'pending' : 'neutral');
            this.actionCell(row, [
                { label: 'Detail & Balas', className: 'btn-primary', onClick: () => this.showSupportTicketDetail(ticket.id) }
            ]);
            tbody.appendChild(row);
        });
        this.applySupportFilter();
    },

    applySupportFilter() {
        const select = document.getElementById('filter-support-priority');
        const filterVal = select ? select.value.trim().toLowerCase() : '';
        document.querySelectorAll('#table-support-tickets tr').forEach(row => {
            if (!row.dataset.priority) return;
            row.hidden = filterVal ? row.dataset.priority.toLowerCase() !== filterVal : false;
        });
    },

    showSupportTicketDetail(ticketId) {
        const ticket = state.supportTickets.find(item => item.id === ticketId);
        if (!ticket) return;
        const isDone = String(ticket.status || '').toLowerCase().includes('selesai');
        const actions = [];
        if (ticket.userEmail) {
            actions.push({
                label: 'Kirim ke Email (kueditinsupport)',
                className: 'btn-primary',
                onClick: note => this.sendSupportEmailDirect(ticket, note)
            });
        }
        if (!isDone) {
            if (!ticket.liveChatActive) {
                actions.push({ label: 'Aktifkan Chat Langsung', className: 'btn-primary', onClick: () => this.startLiveTicketChat(ticket.id) });
            }
            actions.push({ label: 'Kirim Balasan (Ditangani)', className: 'btn-outline', onClick: note => this.replySupportTicket(ticket.id, note, 'Ditangani', false) });
            actions.push({ label: 'Selesaikan Tiket', className: 'btn-success', onClick: note => this.replySupportTicket(ticket.id, note, 'Selesai', false) });
        }

        this.openModal({
            title: ticket.category || 'Detail Tiket Bantuan',
            subtitle: `Pengguna: ${ticket.userName || '-'} (${ticket.userEmail || '-'})`,
            items: [
                { label: 'Nama Pengguna', value: ticket.userName },
                { label: 'Email Balasan', value: ticket.userEmail || '-' },
                { label: 'Prioritas', value: ticket.priority || 'Hanya Bertanya' },
                { label: 'Status', value: ticket.status || 'Menunggu Admin' },
                { label: 'Role', value: ticket.userRole || '-' },
                { label: 'Tanggal Masuk', value: this.formatDate(ticket.createdAt, true) },
                { label: 'Ringkasan Keluhan', value: ticket.summary, full: true },
                { label: 'Transkrip Percakapan Asisten', value: ticket.conversation, full: true }
            ],
            noteField: isDone ? null : {
                label: 'Balasan Admin (tampil di menu Tiket Saya atau dikirim via Email)',
                placeholder: 'Tulis penjelasan atau solusi untuk pengguna...',
                value: ticket.adminReply || ''
            },
            actions
        });

        this.mountLiveTicketChat(ticket);
    },

    mountLiveTicketChat(ticket) {
        const body = document.getElementById('modal-body');
        if (!body) return;

        const box = document.createElement('div');
        box.className = 'live-chat-box';

        const header = document.createElement('div');
        header.className = 'detail-label';
        header.textContent = ticket.liveChatActive
            ? 'Chat Langsung dengan Pengguna (Aktif)'
            : 'Chat Langsung dengan Pengguna (Klik "Aktifkan Chat Langsung" jika darurat)';
        box.appendChild(header);

        const list = document.createElement('div');
        list.className = 'live-chat-messages';
        box.appendChild(list);

        if (ticket.liveChatActive) {
            const row = document.createElement('div');
            row.className = 'live-chat-input-row';
            const input = document.createElement('input');
            input.type = 'text';
            input.placeholder = 'Ketik pesan langsung ke pengguna...';
            const sendBtn = document.createElement('button');
            sendBtn.type = 'button';
            sendBtn.className = 'btn btn-primary btn-sm';
            sendBtn.textContent = 'Kirim';

            const send = async () => {
                const text = input.value.trim();
                if (!text) return;
                input.value = '';
                try {
                    await db.collection('support_tickets').doc(ticket.id).collection('messages').add({
                        senderRole: 'admin',
                        senderName: 'Admin KuEditin',
                        text,
                        createdAt: firebase.firestore.FieldValue.serverTimestamp()
                    });
                } catch (err) {
                    this.toast(`Gagal mengirim chat: ${err.message}`, 'error');
                }
            };
            sendBtn.addEventListener('click', send);
            input.addEventListener('keydown', e => {
                if (e.key === 'Enter') { e.preventDefault(); send(); }
            });
            row.append(input, sendBtn);
            box.appendChild(row);
        }

        body.appendChild(box);

        if (this._liveTicketUnsub) this._liveTicketUnsub();
        this._liveTicketUnsub = db.collection('support_tickets').doc(ticket.id).collection('messages')
            .orderBy('createdAt')
            .onSnapshot(snap => {
                list.replaceChildren();
                if (snap.empty) {
                    const empty = document.createElement('div');
                    empty.style.fontSize = '12px';
                    empty.style.color = '#64748B';
                    empty.textContent = 'Belum ada pesan chat langsung.';
                    list.appendChild(empty);
                    return;
                }
                snap.forEach(doc => {
                    const m = doc.data();
                    const isAdmin = String(m.senderRole || '').toLowerCase() === 'admin';
                    const item = document.createElement('div');
                    item.className = `live-msg ${isAdmin ? 'admin' : 'user'}`;
                    const meta = document.createElement('div');
                    meta.className = 'live-msg-meta';
                    meta.textContent = isAdmin ? 'Admin KuEditin' : (m.senderName || 'Pengguna');
                    const txt = document.createElement('div');
                    txt.textContent = m.text || '';
                    item.append(meta, txt);
                    list.appendChild(item);
                });
                list.scrollTop = list.scrollHeight;
            });
    },

    async startLiveTicketChat(ticketId) {
        try {
            await db.collection('support_tickets').doc(ticketId).update({
                liveChatActive: true,
                status: 'Chat Langsung Admin',
                repliedBy: state.currentUser.uid
            });
            this.toast('Chat langsung dengan pengguna diaktifkan.', 'success');
            const updated = state.supportTickets.find(item => item.id === ticketId);
            if (updated) {
                updated.liveChatActive = true;
                updated.status = 'Chat Langsung Admin';
                this.showSupportTicketDetail(ticketId);
            }
        } catch (error) {
            this.toast(`Gagal mengaktifkan chat langsung: ${error.message}`, 'error');
        }
    },

    async callMailApi(name, path, payload) {
        const opts = payload
            ? { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(payload) }
            : { method: 'GET' };
        try {
            const response = await fetch(path, opts);
            const result = await response.json().catch(() => ({}));
            if (response.ok && result.ok) {
                return result;
            }
            if (response.status !== 404 && response.status !== 501) {
                throw new Error(result.error || `HTTP ${response.status}`);
            }
        } catch (localErr) {
            if (!functions) throw localErr;
        }
        if (functions) {
            const res = await functions.httpsCallable(name)(payload || {});
            return res.data;
        }
        throw new Error('Server mailer lokal (node server.js) tidak berjalan.');
    },

    async sendSupportEmailDirect(ticket, replyText) {
        const cleanReply = String(replyText || '').trim();
        if (!cleanReply) {
            this.toast('Tulis isi balasan terlebih dahulu sebelum mengirim email.', 'error');
            const noteInput = document.getElementById('modal-note-input');
            if (noteInput) noteInput.focus();
            return;
        }
        try {
            this.toast('Mengirim email atas nama kueditinsupport...', 'info');

            await this.callMailApi('sendSupportEmail', '/api/send-support-email', {
                to: ticket.userEmail,
                userName: ticket.userName || 'Pengguna KuEditin',
                category: ticket.category || 'Bantuan Aplikasi',
                replyText: cleanReply,
                ticketId: ticket.id
            });

            await db.collection('support_tickets').doc(ticket.id).update({
                adminReply: cleanReply,
                status: 'Ditangani',
                liveChatActive: false,
                emailedFrom: 'kueditinsupport',
                repliedAt: firebase.firestore.FieldValue.serverTimestamp(),
                repliedBy: state.currentUser ? state.currentUser.uid : 'admin'
            });

            await db.collection('support_tickets').doc(ticket.id).collection('messages').add({
                senderRole: 'admin',
                senderName: 'Admin (kueditinsupport)',
                text: `[Balasan Email Sent] ${cleanReply}`,
                source: 'email',
                createdAt: firebase.firestore.FieldValue.serverTimestamp()
            });

            this.closeModal();
            this.toast(`Email berhasil dikirim langsung ke ${ticket.userEmail} atas nama kueditinsupport.`, 'success');
        } catch (error) {
            this.toast(`Gagal mengirim email: ${error.message}`, 'error');
        }
    },

    async syncIncomingEmails(silent = false) {
        if (!silent) {
            this.toast('Memeriksa balasan email masuk dari Gmail...', 'info');
        }
        try {
            const data = await this.callMailApi('syncIncomingEmails', '/api/sync-incoming-emails');
            if (!data || !Array.isArray(data.emails)) return;

            let addedCount = 0;
            for (const email of data.emails) {
                if (!email.fromEmail || !email.text) continue;

                const cleanMsgId = String(email.messageId || Date.now())
                    .replace(/[^a-zA-Z0-9]/g, '_')
                    .substring(0, 50);
                const msgDocId = `gmail_${cleanMsgId}`;

                let matchedTicket = null;
                if (email.ticketId) {
                    matchedTicket = state.supportTickets.find(t => t.id === email.ticketId || (t.id && t.id.startsWith(email.ticketId)));
                }
                if (!matchedTicket) {
                    matchedTicket = state.supportTickets.find(t => t.userEmail && t.userEmail.toLowerCase() === email.fromEmail.toLowerCase());
                }

                const emailDate = email.date ? new Date(email.date) : new Date();

                if (matchedTicket) {
                    const msgRef = db.collection('support_tickets').doc(matchedTicket.id).collection('messages').doc(msgDocId);
                    const snap = await msgRef.get();
                    if (!snap.exists) {
                        await msgRef.set({
                            senderRole: 'user',
                            senderName: email.fromName || email.fromEmail,
                            text: email.text,
                            source: 'gmail',
                            messageId: email.messageId,
                            createdAt: firebase.firestore.Timestamp.fromDate(emailDate)
                        });
                        await db.collection('support_tickets').doc(matchedTicket.id).update({
                            status: 'Menunggu Admin',
                            updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
                            hasEmailReply: true
                        });
                        addedCount++;
                    }
                } else {
                    const existingSnap = await db.collection('support_tickets')
                        .where('userEmail', '==', email.fromEmail)
                        .get()
                        .catch(() => null);

                    if (existingSnap && !existingSnap.empty) {
                        const firstDoc = existingSnap.docs[0];
                        const msgRef = db.collection('support_tickets').doc(firstDoc.id).collection('messages').doc(msgDocId);
                        const snap = await msgRef.get();
                        if (!snap.exists) {
                            await msgRef.set({
                                senderRole: 'user',
                                senderName: email.fromName || email.fromEmail,
                                text: email.text,
                                source: 'gmail',
                                messageId: email.messageId,
                                createdAt: firebase.firestore.Timestamp.fromDate(emailDate)
                            });
                            await db.collection('support_tickets').doc(firstDoc.id).update({
                                status: 'Menunggu Admin',
                                updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
                                hasEmailReply: true
                            });
                            addedCount++;
                        }
                    } else {
                        const newRef = db.collection('support_tickets').doc();
                        await newRef.set({
                            uid: 'gmail_' + email.fromEmail.replace(/[^a-zA-Z0-9]/g, '_'),
                            userName: email.fromName || email.fromEmail.split('@')[0],
                            userEmail: email.fromEmail,
                            userRole: 'client/guest',
                            category: email.subject || 'Email Masuk (Gmail)',
                            priority: 'Important',
                            status: 'Menunggu Admin',
                            summary: email.text.substring(0, 200),
                            conversation: `[Email Masuk Gmail]\nSubject: ${email.subject}\n\n${email.text}`,
                            createdAt: firebase.firestore.Timestamp.fromDate(emailDate),
                            updatedAt: firebase.firestore.FieldValue.serverTimestamp(),
                            source: 'gmail'
                        });
                        await newRef.collection('messages').doc(msgDocId).set({
                            senderRole: 'user',
                            senderName: email.fromName || email.fromEmail,
                            text: email.text,
                            source: 'gmail',
                            messageId: email.messageId,
                            createdAt: firebase.firestore.Timestamp.fromDate(emailDate)
                        });
                        addedCount++;
                    }
                }
            }

            if (addedCount > 0) {
                this.toast(`${addedCount} balasan email baru dari Gmail telah dimasukkan ke Web Admin!`, 'success');
            } else if (!silent) {
                this.toast('Pemeriksaan selesai. Tidak ada balasan email Gmail baru.', 'info');
            }
        } catch (error) {
            if (!silent) {
                this.toast(`Gagal sync email Gmail: ${error.message}`, 'error');
            }
        }
    },

    startGmailEmailPolling() {
        this.stopGmailEmailPolling();
        state.gmailPollTimer = setInterval(() => this.syncIncomingEmails(true), 25000);
        setTimeout(() => this.syncIncomingEmails(true), 3000);
    },

    stopGmailEmailPolling() {
        if (state.gmailPollTimer) {
            clearInterval(state.gmailPollTimer);
            state.gmailPollTimer = null;
        }
    },

    async replySupportTicket(ticketId, adminReply, status, liveChatActive = false) {
        try {
            const ticket = state.supportTickets.find(item => item.id === ticketId);
            const cleanReply = String(adminReply || '').trim();
            let emailed = false;
            let emailError = '';
            // Kirim otomatis lewat email kueditinsupport (server SMTP), tanpa membuka Gmail pengguna.
            if (ticket && ticket.userEmail && cleanReply) {
                try {
                    await this.callMailApi('sendSupportEmail', '/api/send-support-email', {
                        to: ticket.userEmail,
                        userName: ticket.userName || 'Pengguna KuEditin',
                        category: ticket.category || 'Bantuan Aplikasi',
                        replyText: cleanReply,
                        ticketId: ticket.id
                    });
                    emailed = true;
                } catch (e) {
                    emailError = e.message;
                }
            }
            const update = {
                adminReply: adminReply || '',
                status,
                liveChatActive,
                repliedAt: firebase.firestore.FieldValue.serverTimestamp(),
                repliedBy: state.currentUser.uid
            };
            if (emailed) update.emailedFrom = 'kueditinsupport';
            await db.collection('support_tickets').doc(ticketId).update(update);
            if (emailed) {
                await db.collection('support_tickets').doc(ticketId).collection('messages').add({
                    senderRole: 'admin',
                    senderName: 'Admin (kueditinsupport)',
                    text: `[Balasan Email Sent] ${cleanReply}`,
                    source: 'email',
                    createdAt: firebase.firestore.FieldValue.serverTimestamp()
                });
            }
            this.closeModal();
            if (emailed) {
                this.toast(`Balasan terkirim ke aplikasi dan email ${ticket.userEmail} (kueditinsupport).`, 'success');
            } else if (emailError) {
                this.toast(`Balasan tersimpan di aplikasi, tetapi email gagal dikirim: ${emailError}. Pastikan Cloud Function sendSupportEmail sudah di-deploy.`, 'error');
            } else {
                this.toast('Balasan tiket bantuan berhasil dikirim ke pengguna.', 'success');
            }
        } catch (error) {
            this.toast(`Gagal mengirim balasan: ${error.message}`, 'error');
        }
    },

    renderUsersTable() {
        const tbody = document.getElementById('table-all-users');
        tbody.replaceChildren();
        if (!state.users.length) return this.setEmpty(tbody, 8, 'Belum ada pengguna yang terdaftar.');
        state.users.forEach(user => {
            const role = String(user.role || 'client').toLowerCase();
            const userOrders = state.orders.filter(order => order.clientId === user.id || order.editorId === user.id).length;
            const lastSeen = this.timestamp(user.lastSeen);
            const online = user.isOnline === true && lastSeen && Date.now() - lastSeen.getTime() < 180000;
            const accountStatus = String(user.account_status || '').toLowerCase();
            let status = 'Terdaftar';
            let statusBadge = 'active';
            if (accountStatus === 'banned') {
                status = 'Diblokir (Ban)';
                statusBadge = 'danger';
            } else if (accountStatus === 'disabled' || accountStatus === 'nonaktif') {
                status = 'Dinonaktifkan';
                statusBadge = 'danger';
            } else if (accountStatus === 'suspended') {
                status = 'Ditangguhkan (Suspend)';
                statusBadge = 'pending';
            } else if (role === 'editor' && ['pending_hrd', 'pending', 'waiting_approval'].includes(String(user.status || '').toLowerCase())) {
                status = 'Menunggu Verifikasi';
                statusBadge = 'pending';
            } else if (user.status === 'rejected') {
                status = 'Ditolak';
                statusBadge = 'danger';
            } else if (user.isApproved || user.isVerified) {
                status = 'Terverifikasi';
                statusBadge = 'active';
            }
            const row = document.createElement('tr');
            row.dataset.role = role === 'editor' ? 'Editor' : role === 'admin' ? 'Admin' : 'Klien';
            this.cell(row, user.nama || user.name || `Pengguna ${user.id.slice(0, 7)}`);
            this.cell(row, user.email || '-');
            this.badge(row, role === 'editor' ? 'Editor' : role === 'admin' ? 'Admin' : 'Klien', role === 'editor' ? 'escrow' : role === 'admin' ? 'neutral' : 'active');
            this.cell(row, user.noHp || user.phone || '-');
            this.cell(row, `${userOrders} pesanan`);
            this.badge(row, status, statusBadge);
            this.cell(row, online ? 'Online' : lastSeen ? `Terakhir aktif ${this.formatDate(lastSeen, true)}` : 'Belum ada aktivitas');
            this.actionCell(row, [
                { label: 'Detail', className: 'btn-outline', onClick: () => this.showUserDetail(user.id) }
            ]);
            tbody.appendChild(row);
        });
        this.applyUsersFilter();
    },

    applyUsersFilter() {
        const query = document.getElementById('search-users').value.trim().toLocaleLowerCase('id');
        const roleFilter = document.getElementById('filter-user-role').value.trim().toLocaleLowerCase('id');
        document.querySelectorAll('#table-all-users tr').forEach(row => {
            const text = row.textContent.toLocaleLowerCase('id');
            const matchesQuery = !query || text.includes(query);
            const matchesRole = !roleFilter || (row.dataset.role || '').toLocaleLowerCase('id') === roleFilter;
            row.hidden = !(matchesQuery && matchesRole);
        });
    },

    downloadCsv(filename, headers, rows) {
        const escape = val => `"${String(val ?? '').replace(/"/g, '""')}"`;
        const lines = [headers.map(escape).join(','), ...rows.map(r => r.map(escape).join(','))];
        const blob = new Blob([lines.join('\n')], { type: 'text/csv;charset=utf-8;' });
        const url = URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.download = filename;
        link.click();
        URL.revokeObjectURL(url);
    },

    exportOrdersCsv() {
        if (!state.orders.length) return this.toast('Tidak ada data transaksi untuk diekspor.', 'info');
        const rows = state.orders.map(order => [
            order.docId,
            this.orderName(order, 'clientId'),
            this.orderName(order, 'editorId'),
            this.orderTitle(order),
            this.number(order.amount),
            order.status || '-',
            this.escrowStatus(order),
            this.formatDate(order.createdAt, true)
        ]);
        this.downloadCsv('transaksi-escrow-kueditin.csv',
            ['ID Pesanan', 'Klien', 'Editor', 'Proyek', 'Nominal', 'Status Pesanan', 'Status Escrow', 'Tanggal'], rows);
        this.toast('File CSV transaksi berhasil diunduh.', 'success');
    },

    showAddAdminModal() {
        this.openModal({
            title: 'Tambah Akun Admin Baru',
            subtitle: 'Akun baru langsung dapat digunakan untuk masuk ke Panel Operasional KuEditin',
            items: [],
            actions: [
                {
                    label: 'Buat Akun Admin',
                    className: 'btn-primary',
                    onClick: () => this.createNewAdminAccount()
                }
            ]
        });

        const body = document.getElementById('modal-body');
        if (!body) return;
        body.replaceChildren();

        const fields = [
            { id: 'new-admin-name', label: 'Nama Admin', type: 'text', placeholder: 'Contoh: Safinas Admin' },
            { id: 'new-admin-email', label: 'Email Admin', type: 'email', placeholder: 'admin2@kueditin.id' },
            { id: 'new-admin-password', label: 'Kata Sandi (minimal 8 karakter)', type: 'password', placeholder: 'Minimal 8 karakter' }
        ];

        fields.forEach(f => {
            const group = document.createElement('div');
            group.className = 'detail-note-group';
            group.style.marginTop = '12px';
            const lbl = document.createElement('label');
            lbl.htmlFor = f.id;
            lbl.textContent = f.label;
            const input = document.createElement('input');
            input.id = f.id;
            input.type = f.type;
            input.placeholder = f.placeholder;
            group.append(lbl, input);
            body.appendChild(group);
        });
    },

    async createNewAdminAccount() {
        const name = (document.getElementById('new-admin-name')?.value || '').trim();
        const email = (document.getElementById('new-admin-email')?.value || '').trim();
        const password = document.getElementById('new-admin-password')?.value || '';

        if (!name) return this.toast('Nama admin wajib diisi.', 'error');
        if (!email || !email.includes('@')) return this.toast('Format email tidak valid.', 'error');
        if (password.length < 8) return this.toast('Kata sandi minimal 8 karakter.', 'error');

        let secondaryApp = null;
        try {
            this.toast('Membuat akun admin baru...', 'info');
            const appName = `admin-creator-${Date.now()}`;
            secondaryApp = firebase.initializeApp(firebaseConfig, appName);
            const secondaryAuth = secondaryApp.auth();
            const cred = await secondaryAuth.createUserWithEmailAndPassword(email, password);
            const newUid = cred.user.uid;

            await db.collection('user').doc(newUid).set({
                uid: newUid,
                nama: name,
                email,
                role: 'admin',
                isApproved: true,
                isVerified: true,
                account_status: 'active',
                createdAt: firebase.firestore.FieldValue.serverTimestamp(),
                createdBy: state.currentUser.uid
            });

            await secondaryAuth.signOut();
            this.closeModal();
            this.toast(`Akun admin ${email} berhasil dibuat.`, 'success');
        } catch (error) {
            const msg = error.code === 'auth/email-already-in-use'
                ? 'Email tersebut sudah terdaftar. Gunakan email lain atau ubah role akun tersebut menjadi admin.'
                : error.message;
            this.toast(`Gagal membuat admin: ${msg}`, 'error');
        } finally {
            if (secondaryApp) {
                try { await secondaryApp.delete(); } catch {}
            }
        }
    },

    exportUsersCsv() {
        if (!state.users.length) return this.toast('Tidak ada data pengguna untuk diekspor.', 'info');
        const rows = state.users.map(user => [
            user.id,
            user.nama || user.name || '-',
            user.email || '-',
            user.role || 'client',
            user.noHp || user.phone || '-',
            user.account_status || user.status || 'active',
            this.number(user.saldo ?? user.balance)
        ]);
        this.downloadCsv('pengguna-kueditin.csv',
            ['UID', 'Nama', 'Email', 'Role', 'WhatsApp', 'Status', 'Saldo'], rows);
        this.toast('File CSV pengguna berhasil diunduh.', 'success');
    },

    actionCell(row, buttons) {
        const cell = document.createElement('td');
        const group = document.createElement('div');
        group.className = 'action-group';
        buttons.forEach(item => {
            const btn = document.createElement('button');
            btn.type = 'button';
            btn.className = `btn btn-sm ${item.className || 'btn-outline'}`;
            btn.textContent = item.label;
            btn.addEventListener('click', item.onClick);
            group.appendChild(btn);
        });
        cell.appendChild(group);
        row.appendChild(cell);
        return cell;
    },

    toast(message, type = 'info') {
        const container = document.getElementById('toast-container');
        if (!container) return;
        const el = document.createElement('div');
        el.className = 'toast';
        if (type === 'success') el.style.backgroundColor = '#065F46';
        if (type === 'error') el.style.backgroundColor = '#991B1B';
        el.textContent = message;
        container.appendChild(el);
        setTimeout(() => el.remove(), 4000);
    },

    openModal({ title, subtitle = '', items = [], noteField = null, actions = [] }) {
        document.getElementById('modal-title').textContent = title;
        document.getElementById('modal-subtitle').textContent = subtitle;
        const body = document.getElementById('modal-body');
        body.replaceChildren();

        const grid = document.createElement('div');
        grid.className = 'detail-grid';
        items.forEach(item => {
            const card = document.createElement('div');
            card.className = `detail-item${item.full ? ' full' : ''}`;
            const label = document.createElement('div');
            label.className = 'detail-label';
            label.textContent = item.label;
            const value = document.createElement('div');
            value.className = 'detail-value';
            if (item.url) {
                const link = document.createElement('a');
                link.href = item.url;
                link.target = '_blank';
                link.rel = 'noopener noreferrer';
                link.textContent = item.value || item.url;
                value.appendChild(link);
            } else {
                value.textContent = item.value == null || item.value === '' ? '-' : String(item.value);
            }
            card.append(label, value);
            grid.appendChild(card);
        });
        body.appendChild(grid);

        if (noteField) {
            const noteGroup = document.createElement('div');
            noteGroup.className = 'detail-note-group';
            const noteLabel = document.createElement('label');
            noteLabel.htmlFor = 'modal-note-input';
            noteLabel.textContent = noteField.label;
            const textarea = document.createElement('textarea');
            textarea.id = 'modal-note-input';
            textarea.rows = 3;
            textarea.placeholder = noteField.placeholder || '';
            textarea.value = noteField.value || '';
            noteGroup.append(noteLabel, textarea);
            body.appendChild(noteGroup);
        }

        const footer = document.getElementById('modal-footer');
        footer.replaceChildren();
        actions.forEach(action => {
            const btn = document.createElement('button');
            btn.type = 'button';
            btn.className = `btn ${action.className || 'btn-outline'}`;
            btn.textContent = action.label;
            btn.addEventListener('click', () => {
                const noteEl = document.getElementById('modal-note-input');
                action.onClick(noteEl ? noteEl.value.trim() : '');
            });
            footer.appendChild(btn);
        });
        const closeBtn = document.createElement('button');
        closeBtn.type = 'button';
        closeBtn.className = 'btn btn-outline';
        closeBtn.textContent = 'Tutup';
        closeBtn.addEventListener('click', () => this.closeModal());
        footer.appendChild(closeBtn);

        document.getElementById('detail-modal').hidden = false;
    },

    closeModal() {
        if (this._liveTicketUnsub) {
            this._liveTicketUnsub();
            this._liveTicketUnsub = null;
        }
        document.getElementById('detail-modal').hidden = true;
    },

    showEditorVerificationDetail(userId) {
        const user = state.users.find(item => item.id === userId);
        if (!user) return;
        const portfolioUrl = this.safeUrl(user.portfolio);
        this.openModal({
            title: user.nama || user.name || 'Detail Pendaftaran Editor',
            subtitle: `UID: ${user.id}`,
            items: [
                { label: 'Nama Lengkap', value: user.nama || user.name },
                { label: 'Email', value: user.email },
                { label: 'Nomor HP / WhatsApp', value: user.noHp || user.phone },
                { label: 'Tipe Editor', value: user.tipe_editor },
                { label: 'Keahlian (Skill)', value: Array.isArray(user.skill) ? user.skill.join(', ') : user.skill, full: true },
                { label: 'Pengalaman', value: user.pengalaman || user.experienceYears },
                { label: 'Status Saat Ini', value: user.status || 'pending_hrd' },
                { label: 'Portofolio', value: user.portfolio || '-', url: portfolioUrl, full: true },
                { label: 'Visi & Misi / Tujuan', value: user.visi_misi, full: true },
                { label: 'Tanggal Mendaftar', value: this.formatDate(user.createdAt, true) }
            ],
            noteField: {
                label: 'Catatan / Alasan Penolakan (opsional jika menolak)',
                placeholder: 'Contoh: Link portofolio tidak dapat diakses atau data belum lengkap...',
                value: user.rejectedReason || ''
            },
            actions: [
                { label: 'Setujui Editor', className: 'btn-success', onClick: () => this.approveEditor(user.id) },
                { label: 'Tolak Pendaftaran', className: 'btn-danger', onClick: note => this.rejectEditor(user.id, note) }
            ]
        });
    },

    async approveEditor(userId) {
        try {
            await db.collection('user').doc(userId).update({
                isApproved: true,
                isVerified: true,
                status: 'approved',
                approvedAt: firebase.firestore.FieldValue.serverTimestamp(),
                approvedBy: state.currentUser.uid
            });
            this.closeModal();
            this.toast('Akun editor berhasil disetujui.', 'success');
        } catch (error) {
            this.toast(`Gagal menyetujui editor: ${error.message}`, 'error');
        }
    },

    async rejectEditor(userId, reason = '') {
        try {
            await db.collection('user').doc(userId).update({
                isApproved: false,
                isVerified: false,
                status: 'rejected',
                rejectedReason: reason,
                rejectedAt: firebase.firestore.FieldValue.serverTimestamp(),
                rejectedBy: state.currentUser.uid
            });
            this.closeModal();
            this.toast('Pendaftaran editor ditolak.', 'info');
        } catch (error) {
            this.toast(`Gagal menolak editor: ${error.message}`, 'error');
        }
    },

    showOrderDetail(docId) {
        const order = state.orders.find(item => item.docId === docId);
        if (!order) return;
        const escrow = this.escrowStatus(order);
        const resultUrl = this.safeUrl(order.resultUrl || order.deliveryUrl || order.finalLink);
        const actions = [];
        if (escrow === 'Tertahan' || escrow === 'Sengketa') {
            actions.push({ label: 'Lepaskan Dana ke Editor', className: 'btn-success', onClick: () => this.releaseEscrow(order.docId) });
            actions.push({ label: 'Refund ke Klien', className: 'btn-danger', onClick: () => this.refundEscrow(order.docId) });
        }
        this.openModal({
            title: `Pesanan #${order.docId.slice(0, 12).toUpperCase()}`,
            subtitle: `ID Dokumen: ${order.docId}`,
            items: [
                { label: 'Klien', value: this.orderName(order, 'clientId') },
                { label: 'Editor', value: this.orderName(order, 'editorId') },
                { label: 'Paket / Layanan', value: this.orderTitle(order) },
                { label: 'Nominal', value: this.formatRupiah(order.amount) },
                { label: 'Status Pesanan', value: `${order.status || '-'}${order.progress ? ` (${order.progress}%)` : ''}` },
                { label: 'Status Escrow', value: escrow },
                { label: 'Metode Pembayaran', value: order.paymentMethod },
                { label: 'Tanggal Dibuat', value: this.formatDate(order.createdAt, true) },
                { label: 'Brief / Catatan Klien', value: order.brief || order.catatan || order.description, full: true },
                { label: 'Link Hasil Pengerjaan', value: order.resultUrl || order.deliveryUrl || order.finalLink || '-', url: resultUrl, full: true }
            ],
            actions
        });
    },

    async releaseEscrow(docId) {
        const order = state.orders.find(item => item.docId === docId);
        if (!order) return;
        try {
            await db.runTransaction(async transaction => {
                const orderRef = db.collection('orders').doc(docId);
                const orderSnap = await transaction.get(orderRef);
                if (!orderSnap.exists) throw new Error('Pesanan tidak ditemukan.');
                const data = orderSnap.data();
                if (String(data.escrowStatus || '').toLowerCase() === 'released') {
                    throw new Error('Dana escrow sudah dilepaskan sebelumnya.');
                }
                const amount = this.number(data.price ?? data.totalPrice ?? data.paymentNominal ?? data.dp);
                const editorId = data.editorId;
                transaction.update(orderRef, {
                    status: 'Selesai',
                    progress: 100,
                    escrowStatus: 'released',
                    releasedAt: firebase.firestore.FieldValue.serverTimestamp(),
                    releasedBy: state.currentUser.uid
                });
                if (editorId && amount > 0) {
                    const editorRef = db.collection('user').doc(editorId);
                    transaction.update(editorRef, {
                        saldo: firebase.firestore.FieldValue.increment(amount)
                    });
                }
            });
            this.closeModal();
            this.toast('Dana escrow berhasil dilepaskan ke saldo editor.', 'success');
        } catch (error) {
            this.toast(`Gagal melepas escrow: ${error.message}`, 'error');
        }
    },

    async refundEscrow(docId) {
        try {
            await db.collection('orders').doc(docId).update({
                status: 'Dibatalkan',
                escrowStatus: 'refunded',
                refundedAt: firebase.firestore.FieldValue.serverTimestamp(),
                refundedBy: state.currentUser.uid
            });
            this.closeModal();
            this.toast('Status pesanan diubah menjadi Refunded.', 'info');
        } catch (error) {
            this.toast(`Gagal memproses refund: ${error.message}`, 'error');
        }
    },

    showDisputeDetail(disputeId) {
        const dispute = state.disputes.find(item => item.id === disputeId);
        if (!dispute) return;
        const orderRef = String(dispute.orderRef || '').replace(/^#/, '').toLowerCase();
        const order = orderRef ? state.orders.find(item => item.docId.toLowerCase() === orderRef
            || item.docId.toLowerCase().startsWith(orderRef)) : undefined;
        const reporter = state.users.find(item => item.id === dispute.uid);
        const reported = order && state.users.find(item => item.id === order.editorId);
        const isResolved = String(dispute.status || '').toLowerCase().includes('selesai');
        const actions = [];
        if (!isResolved) {
            actions.push({ label: 'Tandai Selesai', className: 'btn-success', onClick: note => this.resolveDispute(dispute.id, note) });
            if (order && this.isActiveOrder(order)) {
                actions.push({
                    label: 'Selesaikan & Lepas ke Editor',
                    className: 'btn-primary',
                    onClick: async note => {
                        await this.releaseEscrow(order.docId);
                        await this.resolveDispute(dispute.id, note || 'Dana dilepaskan ke editor oleh admin');
                    }
                });
                actions.push({
                    label: 'Selesaikan & Refund Klien',
                    className: 'btn-danger',
                    onClick: async note => {
                        await this.refundEscrow(order.docId);
                        await this.resolveDispute(dispute.id, note || 'Dana dikembalikan ke klien oleh admin');
                    }
                });
            }
        }
        this.openModal({
            title: dispute.title || 'Detail Sengketa / Revisi',
            subtitle: `Referensi Order: ${dispute.orderRef || '-'}`,
            items: [
                { label: 'Jenis Laporan', value: dispute.type || 'Sengketa' },
                { label: 'Status', value: dispute.status || 'Menunggu Tanggapan' },
                { label: 'Pelapor', value: reporter ? (reporter.nama || reporter.name) : dispute.uid },
                { label: 'Pihak Terlapor', value: (reported && (reported.nama || reported.name)) || (order && order.editorName) || dispute.reported },
                { label: 'Nominal Tertahan', value: order ? this.formatRupiah(order.amount) : '-' },
                { label: 'Tanggal Masuk', value: this.formatDate(dispute.createdAt, true) },
                { label: 'Deskripsi Masalah', value: dispute.description, full: true }
            ],
            noteField: isResolved ? null : {
                label: 'Catatan Keputusan Admin',
                placeholder: 'Tuliskan ringkasan hasil mediasi...',
                value: dispute.adminNote || ''
            },
            actions
        });
    },

    async resolveDispute(disputeId, note = '') {
        try {
            await db.collection('disputes').doc(disputeId).update({
                status: 'Selesai',
                adminNote: note,
                resolvedAt: firebase.firestore.FieldValue.serverTimestamp(),
                resolvedBy: state.currentUser.uid
            });
            this.closeModal();
            this.toast('Laporan sengketa ditandai selesai.', 'success');
        } catch (error) {
            this.toast(`Gagal menyelesaikan sengketa: ${error.message}`, 'error');
        }
    },

    showWithdrawalDetail(withdrawalId) {
        const withdrawal = state.withdrawals.find(item => item.id === withdrawalId);
        if (!withdrawal) return;
        const user = state.users.find(item => item.id === withdrawal.uid);
        const status = withdrawal.status || 'Menunggu Proses';
        const lowerStatus = status.toLowerCase();
        const isDone = lowerStatus.includes('selesai');
        const isRejected = lowerStatus.includes('ditolak') || lowerStatus.includes('batal');
        const actions = [];
        if (!isDone && !isRejected) {
            actions.push({ label: 'Konfirmasi Sudah Ditransfer', className: 'btn-success', onClick: () => this.confirmWithdrawal(withdrawal.id) });
            actions.push({ label: 'Tolak Penarikan', className: 'btn-danger', onClick: note => this.rejectWithdrawal(withdrawal.id, note) });
        }
        this.openModal({
            title: 'Detail Penarikan Saldo',
            subtitle: `ID Pengajuan: ${withdrawal.id}`,
            items: [
                { label: 'Nama Editor', value: withdrawal.editorName || (user && (user.nama || user.name)) || withdrawal.uid },
                { label: 'Saldo Editor Saat Ini', value: user ? this.formatRupiah(user.saldo ?? user.balance) : '-' },
                { label: 'Metode / Bank Tujuan', value: withdrawal.method },
                { label: 'Nomor Rekening / E-Wallet', value: withdrawal.account },
                { label: 'Atas Nama', value: withdrawal.accountHolder || (user && (user.nama || user.name)) },
                { label: 'Jumlah Penarikan', value: this.formatRupiah(withdrawal.amount) },
                { label: 'Status', value: status },
                { label: 'Tanggal Pengajuan', value: this.formatDate(withdrawal.createdAt, true) }
            ],
            noteField: (!isDone && !isRejected) ? {
                label: 'Alasan Penolakan (opsional jika menolak)',
                placeholder: 'Contoh: Nomor rekening tidak valid atau saldo tidak mencukupi...',
                value: withdrawal.rejectedReason || ''
            } : null,
            actions
        });
    },

    async confirmWithdrawal(withdrawalId) {
        try {
            await db.runTransaction(async transaction => {
                const ref = db.collection('withdrawals').doc(withdrawalId);
                const snap = await transaction.get(ref);
                if (!snap.exists) throw new Error('Pengajuan penarikan tidak ditemukan.');
                const data = snap.data();
                if (String(data.status || '').toLowerCase().includes('selesai')) {
                    throw new Error('Penarikan ini sudah dikonfirmasi sebelumnya.');
                }
                const amount = this.number(data.amount);
                if (data.uid && amount > 0) {
                    const userRef = db.collection('user').doc(data.uid);
                    const userSnap = await transaction.get(userRef);
                    if (userSnap.exists) {
                        const currentSaldo = this.number(userSnap.get('saldo') ?? userSnap.get('balance'));
                        if (currentSaldo >= amount) {
                            transaction.update(userRef, { saldo: currentSaldo - amount });
                        }
                    }
                }
                transaction.update(ref, {
                    status: 'Selesai Ditransfer',
                    processedAt: firebase.firestore.FieldValue.serverTimestamp(),
                    processedBy: state.currentUser.uid
                });
            });
            this.closeModal();
            this.toast('Penarikan saldo berhasil dikonfirmasi.', 'success');
        } catch (error) {
            this.toast(`Gagal mengonfirmasi penarikan: ${error.message}`, 'error');
        }
    },

    async rejectWithdrawal(withdrawalId, reason = '') {
        try {
            await db.collection('withdrawals').doc(withdrawalId).update({
                status: 'Ditolak',
                rejectedReason: reason,
                processedAt: firebase.firestore.FieldValue.serverTimestamp(),
                processedBy: state.currentUser.uid
            });
            this.closeModal();
            this.toast('Pengajuan penarikan ditolak.', 'info');
        } catch (error) {
            this.toast(`Gagal menolak penarikan: ${error.message}`, 'error');
        }
    },

    showUserDetail(userId) {
        const user = state.users.find(item => item.id === userId);
        if (!user) return;
        const role = String(user.role || 'client').toLowerCase();
        const accountStatus = String(user.account_status || 'active').toLowerCase();
        const portfolioUrl = this.safeUrl(user.portfolio);
        const banUntilDate = this.timestamp(user.ban_until);
        const banInfo = accountStatus === 'banned'
            ? (user.ban_duration_label || (banUntilDate ? `Sampai ${this.formatDate(banUntilDate, true)}` : 'Permanen'))
            : '-';

        const actions = [];
        if (role === 'editor' && user.isApproved !== true && user.isVerified !== true) {
            actions.push({ label: 'Setujui Editor', className: 'btn-success', onClick: () => this.approveEditor(user.id) });
        }
        if (role !== 'admin') {
            if (accountStatus === 'suspended') {
                actions.push({ label: 'Unsuspend Akun', className: 'btn-success', onClick: () => this.updateUserAccountStatus(user.id, 'active', '') });
            } else if (accountStatus === 'banned') {
                actions.push({ label: 'Unban Akun', className: 'btn-success', onClick: () => this.updateUserAccountStatus(user.id, 'active', '') });
            } else if (accountStatus === 'disabled' || accountStatus === 'nonaktif') {
                actions.push({ label: 'Aktifkan Kembali', className: 'btn-success', onClick: () => this.updateUserAccountStatus(user.id, 'active', '') });
            }
            actions.push({ label: 'Nonaktifkan', className: 'btn-outline', onClick: note => this.updateUserAccountStatus(user.id, 'disabled', note) });
            actions.push({ label: 'Suspend', className: 'btn-warning', onClick: note => this.updateUserAccountStatus(user.id, 'suspended', note) });
            actions.push({
                label: 'Ban Akun',
                className: 'btn-danger',
                onClick: note => {
                    const durSelect = document.getElementById('modal-ban-duration');
                    const days = durSelect ? durSelect.value : 'permanent';
                    this.updateUserAccountStatus(user.id, 'banned', note, days);
                }
            });
        }
        this.openModal({
            title: user.nama || user.name || 'Detail Pengguna',
            subtitle: `UID: ${user.id}`,
            items: [
                { label: 'Nama', value: user.nama || user.name },
                { label: 'Email', value: user.email },
                { label: 'Role', value: role },
                { label: 'Nomor HP / WhatsApp', value: user.noHp || user.phone },
                { label: 'Saldo', value: this.formatRupiah(user.saldo ?? user.balance) },
                { label: 'Status Akun', value: user.account_status || user.status || 'active' },
                { label: 'Masa Ban', value: banInfo },
                { label: 'Alasan / Catatan', value: user.warning_note || '-' },
                { label: 'Keahlian', value: Array.isArray(user.skill) ? user.skill.join(', ') : user.skill },
                { label: 'Tipe / Pengalaman', value: [user.tipe_editor, user.pengalaman || user.experienceYears].filter(Boolean).join(' • ') },
                { label: 'Portofolio', value: user.portfolio || '-', url: portfolioUrl, full: true },
                { label: 'Visi & Misi', value: user.visi_misi, full: true },
                { label: 'Terdaftar Sejak', value: this.formatDate(user.createdAt, true) },
                { label: 'Terakhir Aktif', value: this.formatDate(user.lastSeen, true) }
            ],
            noteField: role !== 'admin' ? {
                label: 'Alasan Nonaktifkan / Suspend / Ban (Wajib diisi untuk sanksi)',
                placeholder: 'Contoh: Pelanggaran ketentuan transaksi di luar platform atau spam...',
                value: user.warning_note || ''
            } : null,
            actions
        });

        if (role !== 'admin') {
            const body = document.getElementById('modal-body');
            if (body) {
                const durGroup = document.createElement('div');
                durGroup.className = 'detail-note-group';
                const durLabel = document.createElement('label');
                durLabel.htmlFor = 'modal-ban-duration';
                durLabel.textContent = 'Durasi Ban (Berlaku jika menekan tombol Ban Akun)';
                const durSelect = document.createElement('select');
                durSelect.id = 'modal-ban-duration';
                durSelect.className = 'search-input';
                durSelect.style.width = '100%';
                [
                    ['1', '1 Hari'],
                    ['3', '3 Hari'],
                    ['7', '7 Hari'],
                    ['14', '14 Hari'],
                    ['30', '30 Hari'],
                    ['permanent', 'Permanen']
                ].forEach(([val, text]) => {
                    const opt = document.createElement('option');
                    opt.value = val;
                    opt.textContent = text;
                    durSelect.appendChild(opt);
                });
                durGroup.append(durLabel, durSelect);
                body.appendChild(durGroup);
            }
        }
    },

    async updateUserAccountStatus(userId, accountStatus, warningNote = '', banDuration = 'permanent') {
        const cleanNote = String(warningNote || '').trim();
        if (accountStatus !== 'active' && !cleanNote) {
            this.toast('Alasan wajib diisi sebelum menonaktifkan, suspend, atau ban akun.', 'error');
            const noteInput = document.getElementById('modal-note-input');
            if (noteInput) noteInput.focus();
            return;
        }
        try {
            const payload = {
                account_status: accountStatus,
                warning_note: accountStatus === 'active' ? '' : cleanNote,
                moderatedAt: firebase.firestore.FieldValue.serverTimestamp(),
                moderatedBy: state.currentUser.uid
            };
            if (accountStatus === 'banned') {
                const days = Number(banDuration);
                if (Number.isFinite(days) && days > 0) {
                    const until = new Date(Date.now() + days * 24 * 60 * 60 * 1000);
                    payload.ban_until = firebase.firestore.Timestamp.fromDate(until);
                    payload.ban_duration_label = `${days} Hari`;
                } else {
                    payload.ban_until = null;
                    payload.ban_duration_label = 'Permanen';
                }
            } else {
                payload.ban_until = null;
                payload.ban_duration_label = '';
            }
            await db.collection('user').doc(userId).update(payload);
            this.closeModal();
            const label = accountStatus === 'active' ? 'diaktifkan kembali' : accountStatus;
            this.toast(`Status akun diperbarui menjadi ${label}.`, 'success');
        } catch (error) {
            this.toast(`Gagal memperbarui status akun: ${error.message}`, 'error');
        }
    },

    safeUrl(value) {
        if (typeof value !== 'string' || !value.trim()) return null;
        try {
            const url = new URL(value);
            return ['http:', 'https:'].includes(url.protocol) ? url.href : null;
        } catch {
            return null;
        }
    },

    filterTable(inputId, tableId) {
        const query = document.getElementById(inputId).value.trim().toLocaleLowerCase('id');
        document.querySelectorAll(`#${tableId} tr`).forEach(row => {
            row.hidden = !row.textContent.toLocaleLowerCase('id').includes(query);
        });
    },

    refreshData() {
        if (!state.currentUser) return;
        this.startListeners();
    }
};

document.addEventListener('DOMContentLoaded', () => app.init());
