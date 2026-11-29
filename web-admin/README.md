# Web Admin KuEditin

Dashboard web baca-saja untuk memantau data Firebase aplikasi KuEditin:

- jumlah pengguna, pendaftaran editor yang menunggu verifikasi, dan aktivitas akun;
- pesanan, nilai dana escrow yang belum selesai, serta laporan sengketa;
- permintaan penarikan saldo dan statusnya.

Dashboard membaca koleksi Firestore `user`, `orders`, `withdrawals`, dan `disputes` secara real-time. Dashboard tidak memakai data contoh dan tidak mengubah saldo, status pesanan, atau pengajuan.

## Membuat akun admin pertama

1. Pastikan Firebase Authentication mengaktifkan metode **Email/Password**.
2. Dari root project, pasang dependency Cloud Function dan login ke Firebase CLI:

   ```bash
   npm install --prefix web-admin/functions
   firebase login
   ```

3. Buat kode setup acak yang panjang di terminal lokal, lalu simpan sebagai secret Firebase. Jangan masukkan kode ke source code atau kirimkan di chat:

   ```bash
   openssl rand -base64 32
   firebase functions:secrets:set ADMIN_BOOTSTRAP_KEY
   ```

   Saat diminta, tempel kode yang dihasilkan perintah pertama.

4. Deploy fungsi dan website ke project `mediamatchz`:

   ```bash
   firebase deploy --only functions,hosting
   ```

   Cloud Functions memerlukan project dengan paket **Blaze** dan billing aktif.

5. Buka URL Firebase Hosting melalui HTTPS, pilih **Setup admin pertama**, lalu masukkan nama, email, password minimal 12 karakter, dan kode setup tadi. Fungsi server membuat akun Firebase Authentication serta dokumen `user/{uid}` dengan `role: "admin"`; setup hanya bisa berhasil satu kali.
6. Tambahkan domain website di **Authentication → Settings → Authorized domains** jika belum ada. Jangan gunakan halaman melalui `file://`.

Jangan publikasikan atau bagikan kode setup. Setelah admin pertama berhasil dibuat, endpoint akan menolak semua permintaan setup selanjutnya karena penanda setup tersimpan di Firestore.

## Aturan keamanan Firestore

Pemeriksaan `role` di halaman web hanya mengatur tampilan dan **bukan** pengganti aturan keamanan server. Pastikan Firestore Security Rules membatasi pembacaan koleksi admin ke pengguna terautentikasi yang memiliki role admin; jangan membuka database dengan aturan publik seperti `allow read, write: if true`. Gabungkan perubahan dengan aturan aplikasi yang sudah ada agar fungsi Android tetap berjalan.

## Menjalankan secara lokal

Dari direktori `web-admin/`, jalankan server statis:

```bash
python3 -m http.server 8080
```

Buka `http://localhost:8080` dan pastikan `localhost` terdaftar sebagai authorized domain Firebase.

Konfigurasi Firebase web berada di `js/firebase-config.js`. Firebase API key pada aplikasi web mengidentifikasi project, bukan memberi hak admin; akses data tetap harus dilindungi Firebase Authentication dan Firestore Security Rules.
