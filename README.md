# Laporin

Asisten task pribadi di Android: catat task (Klien → Proyek → Task), tandai Done / On Progress,
lalu kirim laporan mingguan ke WhatsApp dengan sekali tekan.

## Unduh APK
Buka tab **Releases** repo ini dari HP, unduh `Laporin.apk` terbaru, lalu pasang
(izinkan "Instal aplikasi tak dikenal" bila diminta).

## Format laporan
Dikelompokkan per proyek. **Done** = selesai 7 hari terakhir, **On Progress** = semua yang belum selesai.

## Build
Setiap push ke `main` menjalankan GitHub Actions yang menguji, mem-build, dan menerbitkan APK.
Secrets `KEYSTORE_BASE64` dan `KEYSTORE_PASSWORD` membuat tanda tangan APK tetap sama
sehingga versi baru bisa langsung meng-update versi lama.
