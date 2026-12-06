# Antri Zone

**Aplikasi Android untuk reservasi dan antrean pasien rumah sakit secara online.**

Pasien tidak perlu datang ke rumah sakit hanya untuk mendaftar dan mengambil nomor antrean. Cukup pilih dokter, tanggal, dan jam lewat aplikasi, lalu nomor antrean langsung terbit dan bisa dipantau dari HP.

> Proyek UAS mata kuliah **Mobile Programming**.

## Latar Belakang

Sebelumnya, pasien yang sudah diperbolehkan pulang tetapi harus kontrol (check up) wajib datang ke rumah sakit untuk mengisi data, menyampaikan keluhan, mengambil nomor antrean, lalu menunggu langsung di lokasi. Antri Zone memindahkan proses itu ke aplikasi, sehingga pasien hanya perlu datang saat jadwalnya tiba.

## Fitur Utama

| Fitur | Keterangan |
|---|---|
| Autentikasi | Daftar akun, login, sesi tersimpan (tidak perlu login ulang), dan logout |
| Daftar Dokter | Enam dokter dengan spesialisnya, dilengkapi **pencarian** berdasarkan nama atau spesialis |
| Jadwal Dokter | Jadwal praktik per hari dengan **filter hari** |
| Reservasi | Pilih dokter, tanggal, dan jam. Sistem memeriksa jadwal praktik, kuota, dan reservasi ganda |
| Nomor Antrean | Terbit otomatis saat reservasi berhasil, contoh `A-001` (per dokter dan per tanggal) |
| Riwayat | Daftar reservasi terpisah menjadi **Aktif** dan **Selesai/Dibatalkan** |
| Kalender | Menandai tanggal yang memiliki reservasi aktif dan menyaring daftar per tanggal |
| Notifikasi | Lonceng di beranda dengan penanda kabar baru |
| Konsultasi | Prototipe chat dengan dokter, batas waktu 20 menit (balasan masih simulasi) |
| Profil | Ubah data diri, foto profil dari galeri, dan logout |

### CRUD pada data reservasi

| Operasi | Di aplikasi |
|---|---|
| **Create** | Membuat reservasi baru |
| **Read** | Riwayat, Kalender, dan kartu antrean aktif di beranda |
| **Update** | Tombol **Ubah Keluhan** pada reservasi aktif |
| **Delete** | Tombol **Hapus Reservasi** pada reservasi yang sudah selesai atau dibatalkan |

Reservasi yang masih aktif harus **dibatalkan lebih dulu** sebelum bisa dihapus, karena reservasi aktif memegang nomor antrean dan kuota jam.

### Aturan reservasi

- Tanggal harus sesuai hari praktik dokter, dan tanggal yang sudah lewat tidak bisa dipilih.
- Kuota maksimal **5 pasien per jam** untuk setiap dokter. Jam yang penuh ditandai `(Penuh)`.
- Satu pasien hanya boleh memiliki **satu reservasi aktif** pada dokter dan tanggal yang sama.
- Nomor antrean dibuat dalam satu **transaksi Firestore**, sehingga tidak akan kembar meskipun dua pasien memesan bersamaan.
- Membatalkan reservasi mengembalikan kuota jam dan membuka kembali kemungkinan memesan ulang. Nomor antrean yang sudah dibatalkan tidak dipakai ulang.

## Teknologi

- **Bahasa:** Kotlin
- **Platform:** Android (minSdk 24, targetSdk 37)
- **Backend:** Firebase Authentication dan Cloud Firestore
- **UI:** Material Components, ViewPager2, tema terang yang konsisten di semua mode
- **IDE:** Android Studio

## Struktur Data (Cloud Firestore)

| Koleksi | Fungsi |
|---|---|
| `users` | Profil pasien: nama, nomor telepon, email, tanggal lahir, jenis kelamin |
| `reservations` | Data reservasi: pasien, dokter, spesialis, tanggal, jam, keluhan, status, nomor antrean, waktu dibuat |
| `queue_counters` | Penghitung nomor antrean per dokter dan tanggal |
| `slot_counters` | Penghitung kuota per dokter, tanggal, dan jam |
| `reservation_guards` | Penanda untuk mencegah reservasi ganda |

## Cara Menjalankan

1. Clone repositori ini:
   ```
   git clone https://github.com/Naifa07/antri-zone-uas.git
   ```
2. Buka folder proyek di **Android Studio**, lalu tunggu proses Gradle Sync selesai.
3. Buat proyek di [Firebase Console](https://console.firebase.google.com), lalu:
   - Tambahkan aplikasi Android dengan package name `com.example.mediqueue`.
   - Aktifkan **Authentication** dengan metode Email/Password.
   - Buat database **Cloud Firestore**.
4. Unduh file `google-services.json` dari Firebase, lalu letakkan di folder `app/`.
   File ini sengaja **tidak disertakan** di repositori karena berisi kunci proyek.
5. Atur **Rules** Firestore agar hanya pengguna yang sudah login yang dapat mengakses data, dan setiap pasien hanya dapat mengakses reservasi miliknya.
6. Jalankan aplikasi di emulator atau HP Android (Android 7.0 atau lebih baru).

## Batasan dan Pengembangan Lanjutan

Karena keterbatasan waktu pengerjaan, aplikasi ini berfokus pada sisi **pasien**.

- **Belum ada peran admin.** Status reservasi langsung `Dikonfirmasi` saat dibuat, dan status `Selesai` dihitung otomatis dari tanggal dan jam. Belum ada status `Dipanggil` maupun posisi antrean secara real-time.
- **Konsultasi masih prototipe.** Balasan dokter berupa simulasi dan riwayat chat tidak disimpan.
- **Notifikasi** masih berupa kabar di dalam aplikasi, belum push notification.
- **Data dokter** masih tersimpan di dalam kode, belum dikelola dari database.

Rencana pengembangan selanjutnya:

- Peran admin untuk mengonfirmasi dan memanggil pasien
- Push notification dengan Firebase Cloud Messaging
- Chat konsultasi dua arah dengan dokter
- Data dokter dan jadwal yang dikelola dari Firestore
- Pengamanan penghitung antrean lewat Cloud Functions
- Arsitektur MVVM (ViewModel dan Repository)

## Unduh Aplikasi

APK dapat diunduh di halaman **[Releases](../../releases)** repositori ini.

## Pembuat

**Nama: Naifa Alfiati**
**Nim: 240170172**
**Unit: A6**