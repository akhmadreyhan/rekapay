# Rekapay

Aplikasi Android untuk melihat saldo enam akun di satu tempat dan membayar QRIS lewat salah satunya. Akunnya GoPay, ShopeePay, DANA, BRImo, Livin' by Mandiri, dan BYOND by BSI.

Rekapay tidak tersambung ke bank. Kamu mengisi saldo awal, lalu Rekapay menghitung sisanya dari transaksi yang kamu catat.

## Yang sudah bisa

1. Melihat saldo tiap akun dan jumlah semuanya.
2. Membayar QRIS. Ketik nominal, pilih akun, lalu bayar di aplikasi yang terbuka. Setelah kembali ke Rekapay, tekan Selesai dan saldonya berkurang.
3. Mencatat uang masuk.
4. Menyamakan catatan dengan saldo asli. Uang yang hilang tanpa catatan masuk ke Tidak tercatat.
5. Menyembunyikan semua nominal dengan tombol mata.

## Yang belum

1. Mencatat transaksi dari bukti bayar yang dibagikan ke Rekapay.
2. Rekap pengeluaran bulanan per kelompok.

## Data

Semua catatan hanya ada di HP. Rekapay tidak punya izin internet dan tidak pernah meminta PIN, kata sandi, atau OTP.

Catatannya tidak punya cadangan. Kalau aplikasinya dihapus, catatannya ikut hilang.

## Compile

Butuh JDK 21, Android SDK 37, dan HP arm64 dengan Android 13 ke atas.

```
./gradlew :app:assembleDebug
```

Hasilnya ada di `app/build/outputs/apk/debug`.

Menjalankan tes:

```
./gradlew :inti:test :app:testDebugUnitTest
```

Dibuat dengan Kotlin dan Jetpack Compose. Hitungan saldo ada di folder `inti`, tampilannya di folder `app`.
