# Rekapay

Aplikasi Android untuk melihat saldo GoPay, ShopeePay, DANA, BRImo, Livin', dan BYOND di satu layar, lalu membayar QRIS lewat salah satunya.

<p>
<img src="gambar/beranda.png" width="24%" alt="Beranda dengan saldo enam akun">
<img src="gambar/bayar.png" width="24%" alt="Mengetik nominal dan memilih akun untuk membayar QRIS">
<img src="gambar/selesai.png" width="24%" alt="Menandai pembayaran selesai atau batal">
<img src="gambar/samakan.png" width="24%" alt="Menyamakan catatan dengan saldo asli">
</p>

Saldo di gambar hanya contoh.

Aplikasi ini dibuat untuk dipakai sendiri, supaya mengecek saldo tidak perlu membuka enam aplikasi satu per satu. Angkanya hasil hitungan: kamu mengisi saldo awal tiap akun, lalu Rekapay menguranginya setiap kali kamu membayar. Karena saldo asli di bank tidak bisa dibaca, catatannya bisa meleset. Kalau itu terjadi, ketik saldo yang benar di halaman akunnya dan selisihnya ikut tercatat.

## Cara pakai

1. Isi saldo awal. Akun yang belum sempat diisi boleh dilewati.
2. Tekan Bayar QRIS, ketik nominalnya, lalu pilih akunnya.
3. Bayar seperti biasa di aplikasi yang terbuka.
4. Kembali ke Rekapay dan tekan Selesai, atau Batalkan kalau tidak jadi bayar.

Saldonya baru berkurang setelah Selesai ditekan. Kalau layarmu bisa dilihat orang lain, tekan tombol mata untuk memburamkan nominal.

## Yang belum bisa

Uang masuk, transfer, dan isi ulang belum bisa dicatat, jadi sesudahnya saldo akun itu perlu disamakan dulu. Rencananya, bukti transaksi cukup dibagikan ke Rekapay, dan setelah itu baru dibuat rekap pengeluaran bulanan.

## Data

Rekapay tidak punya izin internet, jadi semua catatan tinggal di HP. PIN, kata sandi, dan OTP tidak pernah diminta.

Catatannya tidak dicadangkan. Kalau aplikasinya dihapus, semua catatan ikut hilang.

## Compile sendiri

Kamu butuh JDK 21 dan Android SDK 37. Untuk memasangnya, HP harus arm64 dengan Android 13 ke atas.

```
git clone https://github.com/akhmadreyhan/rekapay.git
cd rekapay
./gradlew :app:assembleDebug
```

Hasilnya ada di `app/build/outputs/apk/debug`. Untuk menjalankan semua tes:

```
./gradlew :inti:test :app:testDebugUnitTest
```

Rekapay ditulis dengan Kotlin dan Jetpack Compose. Folder `inti` berisi hitungan saldo dan bisa dites tanpa Android, sedangkan `app` berisi tampilannya.
