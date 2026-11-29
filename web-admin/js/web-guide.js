    const ICONS = {
      order: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="16" rx="2"/><path d="M7 8h10M7 12h6M7 16h4"/></svg>',
      escrow: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/><path d="m9 12 2 2 4-4"/></svg>',
      revision: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/></svg>',
      dispute: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M10.29 3.86 1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/><line x1="12" y1="9" x2="12" y2="13"/><line x1="12" y1="17" x2="12.01" y2="17"/></svg>',
      editor: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="7" width="20" height="14" rx="2"/><path d="M16 7V5a2 2 0 0 0-2-2h-4a2 2 0 0 0-2 2v2"/></svg>',
      care: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 18v-6a9 9 0 0 1 18 0v6"/><path d="M21 19a2 2 0 0 1-2 2h-1a2 2 0 0 1-2-2v-3a2 2 0 0 1 2-2h3zM3 19a2 2 0 0 0 2 2h1a2 2 0 0 0 2-2v-3a2 2 0 0 0-2-2H3z"/></svg>'
    };

    const CONTENT = {
      id: {
        title: "KuEditin — Panduan Penggunaan",
        tag: "Panduan Resmi",
        kicker: "PANDUAN RESMI KUEDITIN",
        heroTitle: "Panduan Penggunaan Aplikasi KuEditin",
        heroSub: "Panduan ringkas pemesanan jasa kreatif, keamanan pembayaran Escrow, revisi via chat, hingga pencairan saldo dan mediasi sengketa.",
        searchPlaceholder: "Cari topik panduan (Escrow, revisi, saldo, sengketa)...",
        emptySearch: "Topik panduan tidak ditemukan. Coba kata kunci lain.",
        faqHeading: "Pertanyaan yang Sering Ditanyakan",
        supportTitle: "Masih membutuhkan bantuan lebih lanjut?",
        supportDesc: "Hubungi KuEditin Care langsung dari aplikasi atau kirim email resmi ke tim kami.",
        tabs: [
          { key: "all", label: "Semua Topik" },
          { key: "client", label: "Untuk Klien" },
          { key: "editor", label: "Untuk Editor" },
          { key: "safety", label: "Keamanan & Sengketa" }
        ],
        flow: [
          { title: "Pesan & Isi Brief", desc: "Pilih editor, tentukan paket, dan jelaskan arahan proyek Anda." },
          { title: "Dana Aman di Escrow", desc: "Pembayaran ditahan sistem hingga hasil pekerjaan selesai." },
          { title: "Setujui & Selesai", desc: "Tinjau hasil akhir, lalu dana otomatis diteruskan ke editor." }
        ],
        sections: [
          {
            id: "order", group: "client", badge: "Klien", title: "Cara Memesan Jasa Editor",
            items: [
              "Jelajahi editor berdasarkan kategori Video, Foto, Motion Graphic, atau UI/UX di halaman Beranda.",
              "Periksa portofolio, ulasan klien sebelumnya, serta daftar paket dan tarif di profil editor.",
              "Pilih paket layanan, isi brief proyek secara jelas, lalu selesaikan pembayaran melalui Transfer Bank, QRIS, atau E-Wallet.",
              "Pantau perkembangan pengerjaan di menu Pesanan dan berdiskusi langsung lewat menu Pesan."
            ]
          },
          {
            id: "escrow", group: "safety", badge: "Keamanan", title: "Sistem Rekening Bersama (Escrow)",
            items: [
              "Setiap pembayaran klien disimpan aman oleh sistem Escrow KuEditin sebelum pekerjaan selesai.",
              "Dana baru diteruskan ke saldo editor setelah klien meninjau dan menyetujui hasil akhir.",
              "Jika pesanan dibatalkan sesuai ketentuan atau laporan sengketa disetujui Admin, dana dapat dikembalikan (refund)."
            ],
            note: "Selalu lakukan pembayaran dan komunikasi di dalam aplikasi KuEditin agar transaksi tetap terlindungi Escrow."
          },
          {
            id: "revision", group: "client", badge: "Klien", title: "Pengajuan Revisi Melalui Chat",
            items: [
              "Untuk permintaan revisi biasa (warna, teks, potongan klip, atau penyesuaian brief), sampaikan langsung di ruang Chat bersama editor.",
              "Sertakan catatan yang spesifik agar editor dapat segera menyelesaikan perbaikan sesuai kesepakatan paket."
            ]
          },
          {
            id: "dispute", group: "safety", badge: "Mediasi", title: "Laporan Sengketa & Indikasi Penipuan",
            items: [
              "Gunakan halaman Laporan Sengketa jika sudah membayar tetapi hasil sangat tidak sesuai brief, pesanan tidak dikerjakan, atau ada indikasi penipuan.",
              "Pilih kategori (Hasil Tidak Sesuai atau Indikasi Penipuan), cantumkan ID Pesanan, pokok laporan, serta kronologi dan bukti.",
              "Tim Admin akan meninjau laporan dan memutuskan mediasi, pelepasan dana, atau pengembalian dana (refund)."
            ]
          },
          {
            id: "editor", group: "editor", badge: "Editor", title: "Verifikasi Editor & Penarikan Saldo",
            items: [
              "Editor baru melengkapi data keahlian dan portofolio; akun aktif setelah diverifikasi oleh Admin.",
              "Setiap pesanan selesai dikenakan biaya layanan platform 10% (editor menerima pendapatan bersih 90%).",
              "Saldo dapat ditarik kapan saja melalui Pengaturan > Penarikan Uang / Saldo ke bank atau e-wallet terdaftar."
            ]
          },
          {
            id: "care", group: "safety", badge: "Bantuan", title: "Layanan Bantuan KuEditin Care",
            items: [
              "Tekan ikon headset di sudut kanan atas Profil atau tombol bantuan di halaman Login untuk membuka KuEditin Care.",
              "Percakapan tercatat otomatis untuk Admin; balasan resmi dikirim lewat live chat atau email kueditinsupport."
            ]
          }
        ],
        faqs: [
          { q: "Kapan dana saya diteruskan ke editor?", a: "Dana hanya diteruskan ke saldo editor setelah Anda meninjau hasil akhir dan menekan tombol setujui/selesai pada detail pesanan." },
          { q: "Di mana saya mengajukan revisi hasil editing?", a: "Revisi biasa disampaikan langsung melalui ruang Chat bersama editor. Halaman Laporan Sengketa khusus untuk hasil yang jauh tidak sesuai atau indikasi penipuan." },
          { q: "Berapa lama proses penarikan saldo editor?", a: "Permintaan penarikan diproses melalui Pengaturan > Penarikan Uang / Saldo tanpa biaya admin (Rp 0) dan dikonfirmasi oleh tim Admin." }
        ]
      },
      en: {
        title: "KuEditin — User Guide",
        tag: "Official Guide",
        kicker: "OFFICIAL KUEDITIN GUIDE",
        heroTitle: "KuEditin App User Guide",
        heroSub: "A clear guide to ordering creative services, Escrow payment protection, revisions in Chat, editor withdrawals, and dispute mediation.",
        searchPlaceholder: "Search guide topics (Escrow, revisions, withdrawal, dispute)...",
        emptySearch: "No matching guide topics found. Try another keyword.",
        faqHeading: "Frequently Asked Questions",
        supportTitle: "Still need additional help?",
        supportDesc: "Contact KuEditin Care directly inside the app or send an official email to our team.",
        tabs: [
          { key: "all", label: "All Topics" },
          { key: "client", label: "For Clients" },
          { key: "editor", label: "For Editors" },
          { key: "safety", label: "Safety & Disputes" }
        ],
        flow: [
          { title: "Order & Brief", desc: "Choose a verified editor, pick a package, and submit your brief." },
          { title: "Protected in Escrow", desc: "Your payment is held safely until final delivery is completed." },
          { title: "Approve & Release", desc: "Review the final work and release earnings to the editor." }
        ],
        sections: [
          {
            id: "order", group: "client", badge: "Client", title: "How to Order Creative Services",
            items: [
              "Browse editors by category (Video, Photo, Motion Graphics, or UI/UX) from the Home screen.",
              "Inspect portfolios, previous client ratings, and service packages on the editor's profile.",
              "Select a package, fill out a clear project brief, and pay via Bank Transfer, QRIS, or E-Wallet.",
              "Track progress under Orders and communicate directly with your editor in Messages."
            ]
          },
          {
            id: "escrow", group: "safety", badge: "Security", title: "Escrow Payment Protection",
            items: [
              "All client payments are safely held in KuEditin Escrow until the project is completed.",
              "Funds are only released to the editor's balance after the client reviews and approves the final work.",
              "If an order is cancelled under policy or a dispute is resolved in the client's favor, funds can be refunded."
            ],
            note: "Always keep payments and discussions inside KuEditin so your transaction stays protected by Escrow."
          },
          {
            id: "revision", group: "client", badge: "Client", title: "Requesting Revisions via Chat",
            items: [
              "For standard revisions (color grading, text edits, timing cuts, or brief adjustments), message your editor directly in Chat.",
              "Share clear, specific notes so your editor can complete revisions promptly within your package terms."
            ]
          },
          {
            id: "dispute", group: "safety", badge: "Mediation", title: "Dispute Reports & Suspected Fraud",
            items: [
              "Use the Dispute Report screen if you have paid but the result does not match the brief, work was not delivered, or fraud is suspected.",
              "Choose the category (Result Mismatch or Suspected Fraud), include your Order ID, subject, chronology, and evidence.",
              "Our Admin team reviews every report and decides on mediation, escrow release, or refund."
            ]
          },
          {
            id: "editor", group: "editor", badge: "Editor", title: "Editor Verification & Balance Withdrawal",
            items: [
              "New editors submit their skills and portfolio; accounts are activated once approved by Admin.",
              "Completed orders include a 10% platform service fee (editors keep 90% net earnings).",
              "Withdraw available balance anytime via Settings > Withdraw Funds / Balance to your bank or e-wallet."
            ]
          },
          {
            id: "care", group: "safety", badge: "Support", title: "KuEditin Care Support",
            items: [
              "Tap the headset icon at the top-right of Profile or the help button on Sign In to open KuEditin Care.",
              "All chats are automatically logged for Admin; official replies are sent via live chat or kueditinsupport email."
            ]
          }
        ],
        faqs: [
          { q: "When are my funds released to the editor?", a: "Funds are only released to the editor's balance after you review the final delivery and approve the order." },
          { q: "Where should I request normal revisions?", a: "Send normal revision requests directly in Chat with your editor. Reserve Dispute Report for mismatched deliveries or suspected fraud." },
          { q: "How do editors withdraw their earnings?", a: "Editors can request withdrawals anytime via Settings > Withdraw Funds / Balance with zero admin fee (Rp 0)." }
        ]
      },
      ms: {
        title: "KuEditin — Panduan Penggunaan",
        tag: "Panduan Rasmi",
        kicker: "PANDUAN RASMI KUEDITIN",
        heroTitle: "Panduan Penggunaan Aplikasi KuEditin",
        heroSub: "Panduan ringkas tempahan perkhidmatan kreatif, perlindungan bayaran Escrow, semakan di mesej, pengeluaran baki, dan mediasi pertikaian.",
        searchPlaceholder: "Cari topik panduan (Escrow, semakan, baki, pertikaian)...",
        emptySearch: "Tiada topik panduan ditemui. Cuba kata kunci lain.",
        faqHeading: "Soalan Lazim",
        supportTitle: "Masih memerlukan bantuan lanjut?",
        supportDesc: "Hubungi KuEditin Care terus dari aplikasi atau hantar e-mel rasmi kepada pasukan kami.",
        tabs: [
          { key: "all", label: "Semua Topik" },
          { key: "client", label: "Untuk Pelanggan" },
          { key: "editor", label: "Untuk Editor" },
          { key: "safety", label: "Keselamatan & Pertikaian" }
        ],
        flow: [
          { title: "Tempah & Taklimat", desc: "Pilih editor disahkan, tentukan pakej, dan isi taklimat projek." },
          { title: "Dana Selamat di Escrow", desc: "Bayaran disimpan selamat sehingga hasil akhir disiapkan." },
          { title: "Luluskan & Selesai", desc: "Semak hasil akhir dan dana disalurkan kepada editor." }
        ],
        sections: [
          {
            id: "order", group: "client", badge: "Pelanggan", title: "Cara Menempah Perkhidmatan Editor",
            items: [
              "Layari senarai editor mengikut kategori Video, Foto, Motion Graphic, atau UI/UX di halaman Utama.",
              "Semak portfolio, penilaian pelanggan terdahulu, serta pakej dan harga pada profil editor.",
              "Pilih pakej, isi taklimat projek dengan jelas, lalu lengkapkan bayaran melalui Pindahan Bank, QRIS, atau E-Dompet.",
              "Pantau kemajuan kerja di menu Tempahan dan berbincang terus bersama editor di menu Mesej."
            ]
          },
          {
            id: "escrow", group: "safety", badge: "Keselamatan", title: "Sistem Akaun Escrow",
            items: [
              "Setiap bayaran pelanggan disimpan selamat oleh sistem Escrow KuEditin sehingga projek selesai.",
              "Dana hanya dipindahkan ke baki editor selepas pelanggan menyemak dan meluluskan hasil akhir.",
              "Jika tempahan dibatalkan mengikut syarat atau pertikaian diluluskan Admin, dana boleh dipulangkan."
            ],
            note: "Sentiasa lakukan bayaran dan perbincangan di dalam aplikasi KuEditin agar transaksi kekal dilindungi Escrow."
          },
          {
            id: "revision", group: "client", badge: "Pelanggan", title: "Permintaan Semakan Melalui Mesej",
            items: [
              "Untuk semakan biasa (warna, teks, suntingan klip, atau pelarasan taklimat), maklumkan terus di ruang Mesej bersama editor.",
              "Berikan catatan yang jelas supaya editor dapat menyiapkan penambahbaikan dengan segera."
            ]
          },
          {
            id: "dispute", group: "safety", badge: "Mediasi", title: "Laporan Pertikaian & Unsur Penipuan",
            items: [
              "Gunakan halaman Laporan Pertikaian jika anda sudah membayar tetapi hasil tidak menepati, tempahan tidak disiapkan, atau terdapat unsur penipuan.",
              "Pilih kategori (Hasil Tidak Menepati atau Unsur Penipuan), sertakan ID Tempahan, tajuk laporan, kronologi, serta bukti.",
              "Pihak Admin akan menyemak laporan dan membuat keputusan mediasi, pelepasan dana, atau pemulangan dana."
            ]
          },
          {
            id: "editor", group: "editor", badge: "Editor", title: "Pengesahan Editor & Pengeluaran Baki",
            items: [
              "Editor baharu melengkapkan kemahiran dan portfolio; akaun aktif selepas disahkan oleh pihak Admin.",
              "Setiap tempahan selesai dikenakan caj platform 10% (editor menerima pendapatan bersih 90%).",
              "Baki boleh dikeluarkan pada bila-bila masa melalui Tetapan > Pengeluaran Wang / Baki ke bank atau e-dompet berdaftar."
            ]
          },
          {
            id: "care", group: "safety", badge: "Bantuan", title: "Khidmat Bantuan KuEditin Care",
            items: [
              "Tekan ikon fon kepala di penjuru kanan atas Profil atau butang bantuan di halaman Log Masuk untuk membuka KuEditin Care.",
              "Semua perbualan direkodkan secara automatik untuk Admin; balasan rasmi dihantar melalui sembang langsung atau e-mel kueditinsupport."
            ]
          }
        ],
        faqs: [
          { q: "Bilakah dana saya dipindahkan kepada editor?", a: "Dana hanya dipindahkan ke baki editor selepas anda menyemak hasil akhir dan meluluskan tempahan tersebut." },
          { q: "Di manakah saya boleh meminta semakan biasa?", a: "Permintaan semakan biasa dibuat terus melalui ruang Mesej bersama editor. Laporan Pertikaian dikhaskan untuk hasil tidak menepati atau unsur penipuan." },
          { q: "Bagaimanakah editor mengeluarkan baki pendapatan?", a: "Editor boleh memohon pengeluaran pada bila-bila masa melalui Tetapan > Pengeluaran Wang / Baki tanpa caj pentadbiran (Rp 0)." }
        ]
      }
    };

    let currentLang = "id";
    let currentTab = "all";
    let searchQuery = "";

    function applyTheme(isDark) {
      document.body.classList.toggle("dark", isDark);
      const logo = document.getElementById("brandLogo");
      if (logo) logo.src = isDark ? "assets/logo-kueditin-light.png" : "assets/logo-kueditin.png";
    }

    function render() {
      const data = CONTENT[currentLang] || CONTENT.id;
      document.documentElement.lang = currentLang;
      document.title = data.title;
      document.getElementById("headerTag").textContent = data.tag;
      document.getElementById("heroKicker").textContent = data.kicker;
      document.getElementById("heroTitle").textContent = data.heroTitle;
      document.getElementById("heroSub").textContent = data.heroSub;
      document.getElementById("searchInput").placeholder = data.searchPlaceholder;
      document.getElementById("faqHeading").textContent = data.faqHeading;
      document.getElementById("supportTitle").textContent = data.supportTitle;
      document.getElementById("supportDesc").textContent = data.supportDesc;

      document.querySelectorAll(".lang-btn").forEach(btn => {
        btn.classList.toggle("active", btn.dataset.lang === currentLang);
      });

      // Flow strip
      const flowEl = document.getElementById("flowStrip");
      flowEl.innerHTML = data.flow.map((f, i) => `
        <div class="flow-item">
          <span class="flow-num">${i + 1}</span>
          <div>
            <h3>${f.title}</h3>
            <p>${f.desc}</p>
          </div>
        </div>
      `).join("");

      // Filter tabs
      const tabsEl = document.getElementById("filterTabs");
      tabsEl.innerHTML = data.tabs.map(t => `
        <button class="filter-tab ${t.key === currentTab ? "active" : ""}" data-tab="${t.key}" type="button">${t.label}</button>
      `).join("");
      tabsEl.querySelectorAll(".filter-tab").forEach(btn => {
        btn.addEventListener("click", () => {
          currentTab = btn.dataset.tab;
          render();
        });
      });

      // Guide cards filtered by tab & search
      const q = searchQuery.trim().toLowerCase();
      const filtered = data.sections.filter(sec => {
        if (currentTab !== "all" && sec.group !== currentTab) return false;
        if (!q) return true;
        const hay = (sec.title + " " + sec.badge + " " + sec.items.join(" ") + " " + (sec.note || "")).toLowerCase();
        return hay.includes(q);
      });

      const gridEl = document.getElementById("guideSections");
      if (!filtered.length) {
        gridEl.innerHTML = `<div class="empty-state">${data.emptySearch}</div>`;
      } else {
        gridEl.innerHTML = filtered.map(sec => `
          <article class="guide-card" id="${sec.id}">
            <div class="guide-head">
              <span class="icon-box">${ICONS[sec.id] || ICONS.order}</span>
              <div>
                <div class="guide-meta">${sec.badge}</div>
                <h2>${sec.title}</h2>
              </div>
            </div>
            <ul class="step-list">
              ${sec.items.map(it => `<li><span class="step-dot"></span><span>${it}</span></li>`).join("")}
            </ul>
            ${sec.note ? `<div class="note-box"><div class="note-inner">${sec.note}</div></div>` : ""}
          </article>
        `).join("");
      }

      // FAQs
      const faqEl = document.getElementById("faqList");
      faqEl.innerHTML = data.faqs.map((f, idx) => `
        <div class="faq-item ${idx === 0 ? "open" : ""}">
          <button class="faq-q" type="button">
            <span>${f.q}</span>
            <span class="chev">⌄</span>
          </button>
          <div class="faq-a">${f.a}</div>
        </div>
      `).join("");
      faqEl.querySelectorAll(".faq-q").forEach(btn => {
        btn.addEventListener("click", () => {
          btn.parentElement.classList.toggle("open");
        });
      });
    }

    const params = new URLSearchParams(window.location.search);
    if ((params.get("theme") || "").toLowerCase() === "dark") {
      applyTheme(true);
    }
    const initLang = (params.get("lang") || "id").toLowerCase();
    currentLang = CONTENT[initLang] ? initLang : "id";
    render();

    document.getElementById("themeToggle").addEventListener("click", () => {
      applyTheme(!document.body.classList.contains("dark"));
    });
    document.getElementById("searchInput").addEventListener("input", (e) => {
      searchQuery = e.target.value;
      render();
    });
    document.querySelectorAll(".lang-btn").forEach(btn => {
      btn.addEventListener("click", () => {
        currentLang = btn.dataset.lang;
        render();
        try {
          const url = new URL(window.location.href);
          url.searchParams.set("lang", currentLang);
          window.history.replaceState({}, "", url);
        } catch (ignored) {}
      });
    });
