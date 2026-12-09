# LensSpent

Aplikasi pencatat pengeluaran untuk mahasiswa yang hidup dengan anggaran bulanan.
Arahkan kamera ke struk, aplikasi membacanya di perangkat, lalu minta konfirmasi.
Kalau struk tidak terbaca, transaksi bisa diketik manual. Buku besar, struk, dan OCR
berjalan di perangkat, termasuk saat ponsel sedang offline.

Proyek UTS IF570L Lab Mobile Application Programming - Kelompok **Fantastic Four**.

## Deskripsi aplikasi

Lima jenis layar yang diwajibkan sudah ada:

| Jenis | Berkas | Isi |
| --- | --- | --- |
| List | `HomeScreen.kt` | Ringkasan bulan, grafik mingguan, daftar transaksi |
| Detail | `TransactionDetailScreen.kt` | Satu transaksi, dibuka dengan id |
| Form | `AddExpenseScreen.kt` | Tambah dan ubah transaksi, dengan validasi |
| Fitur native | `CameraScreen.kt` | Viewfinder, shutter, galeri, panel tips |
| Pilihan bebas | `AnalyticsScreen.kt` | Trends: Daily, Weekly, Yearly, Categories |

APK debug tersedia terpisah dari arsip kode sumber.
Build ulang: `gradlew.bat :app:assembleDebug`. Untuk APK UAS dengan sinkronisasi,
ikuti [konfigurasi Supabase](supabase/README.md).

Artwork untuk pemindai dan halaman pembuka tersedia di `app/src/main/res/drawable-nodpi`.
Lihat [catatan artwork](docs/receipt-artwork.md) untuk sumber dan prompt.

## Privasi dan keamanan

- Pemindaian struk dan pencatatan pengeluaran berjalan secara lokal. APK UAS dapat
  menyinkronkan detail pengeluaran baru setelah pengguna mengaktifkan sinkronisasi di Settings.
- Foto struk disimpan hanya di penyimpanan internal privat aplikasi, lalu dihapus
  setelah konfirmasi, pembatalan, atau penghapusan transaksi.
- Backup cloud dan pemindahan ke perangkat baru dinonaktifkan untuk buku besar,
  preferensi, dan gambar struk.
- Saat mengekspor, pengguna memilih aplikasi tujuan melalui menu berbagi Android.
- Izin kamera hanya diminta saat kamera dibuka. Galeri memakai pemilih foto sistem.
  APK UAS juga memakai jaringan untuk sinkronisasi pengeluaran.

## Anggota kelompok

| Nama | NIM |
| --- | --- |
| Muhammad Meccapareva | 000001113059 |
| Christian Kaliman | 00000105460 |
| Faturachman Al Kahfi | 00000075344 |
| Clarence Bradlee Gosal | 00000137487 |
| Ezequiel Emeraldo | 00000159857 |
| Farell Timothy | 00000108839 |

## Pembagian tugas dan sistem kerja

Pekerjaan dibagi per bagian aplikasi, bukan per jenis pekerjaan. Satu layar atau
satu lapisan dikerjakan satu orang sampai selesai, supaya tidak ada dua orang
menulis file yang sama pada waktu yang sama. Bagian yang menjadi fondasi
(struktur aplikasi, basis data, tema) dikerjakan lebih dulu karena layar lain
bergantung padanya.

Sistem kerja:

- Pekerjaan dibagi di awal minggu, lalu tiap anggota mengerjakan bagiannya di
  salinan proyek sendiri.
- Hasil digabungkan di satu salinan utama. Kalau ada file yang tersentuh dua
  orang, pemilik file itulah yang menggabungkannya, bukan orang yang terakhir
  menyimpan.
- Dua pertemuan per minggu: pertama membagi pekerjaan dan menyepakati tampilan,
  kedua menggabungkan hasil dan memeriksa aplikasi langsung di emulator.
- Semua keputusan tampilan mengacu ke lapisan tema di `ui/theme/` supaya warna,
  huruf, dan radius tidak ditulis ulang di masing-masing layar.
- Sebelum menyerahkan hasil, aplikasi dijalankan dari instalasi bersih dan seluruh
  alur dicoba ulang: tambah, ubah, hapus, pindai struk, dan buka semua
  kompartemen Trends.
**Farell Timothy (00000108839)**
- Menjalankan pengujian manual pada alur tambah, ubah, dan hapus transaksi, lalu mencatat temuan beserta langkah mengulanginya.
- Memeriksa data contoh yang muncul di dashboard dan Trends agar angkanya sesuai dengan isi basis data.
- Membantu memeriksa konsistensi teks dan format Rupiah di seluruh layar.
