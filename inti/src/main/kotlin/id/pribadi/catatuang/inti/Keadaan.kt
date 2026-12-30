package id.pribadi.catatuang.inti

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
enum class Layar {
    @SerialName("halo") HALO,
    @SerialName("kenalan") KENALAN,
    @SerialName("beranda") BERANDA,
    @SerialName("bayar") BAYAR,
    @SerialName("transaksi") TRANSAKSI,
    @SerialName("akun") AKUN,
    @SerialName("samakan") SAMAKAN,
    @SerialName("catat") CATAT,
}

/** Baris di layar Catat yang bisa dibuka. */
@Serializable
enum class BarisCatat {
    @SerialName("akun") AKUN,
    @SerialName("ke") KE,
    @SerialName("waktu") WAKTU,
    @SerialName("kelompok") KELOMPOK,
}

/** Isi baris Waktu di layar Catat. */
@Serializable
enum class PilihanWaktu(internal val pasti: Boolean) {
    /** Tulisannya "barusan", tetapi belum disentuh, jadi belum pasti (F6.7). */
    @SerialName("diam") DIAM(false),
    /** "Barusan" yang ditekan sendiri. */
    @SerialName("barusan") BARUSAN(true),
    @SerialName("lupa") LUPA(false),
    @SerialName("kemarin") KEMARIN(false),
    /** Tanggal dan jam yang dipilih, atau jam transaksi yang sedang dibetulkan. */
    @SerialName("pasti") PASTI(true),
    /** Membetulkan catatan yang dulu disimpan dengan [DIAM]. Jamnya jam dicatat. */
    @SerialName("dicatat") DICATAT(false),
}

/** Jawaban aturan 8 untuk [akun]: nomor penyamaan yang tepat mendahului transaksinya, atau null bila sebelum yang pertama hari itu. */
@Serializable
data class JawabanUrutan(val akun: Akun, val sesudah: Long?)

/** Isian layar Catat yang belum disimpan. Isian uang memakai bentuk [ketikUang]. */
@Serializable
data class IsianCatat(
    /** Transaksi yang sedang dibetulkan. Kosong berarti mencatat yang baru. */
    val id: Long? = null,
    val nominal: String = "",
    val toko: String = "",
    val admin: String = "",
    val jenis: Jenis = Jenis.BELANJA,
    val akun: Akun? = null,
    /** Akun tujuan, hanya untuk Pindah. */
    val ke: Akun? = null,
    val waktu: PilihanWaktu = PilihanWaktu.DIAM,
    /** Untuk "barusan": jam layarnya dibuka atau "Barusan" ditekan, supaya hari dan jawabannya tidak berubah kalau disimpan lewat tengah malam. */
    val t: Long = 0,
    val urutan: List<JawabanUrutan> = emptyList(),
    val kel: Kelompok? = null,
    /** Sama dengan [Transaksi.lepas]. */
    val lepas: String? = null,
    val status: Status = Status.SELESAI,
    val buka: BarisCatat? = null,
) : Rahasia()

/** Layar yang dibuka lagi oleh panah kembali. */
@Serializable
data class Jejak(val layar: Layar = Layar.BERANDA, val akun: Akun = Akun.GOPAY, val txId: Long? = null, val berurut: Akun? = null)

/**
 * Di mana Reyhan berada dan apa yang sedang diketik. Ikut disimpan supaya pulih bila Android mematikan app (temuan B8).
 * Isian uang memakai bentuk [ketikUang].
 */
@Serializable
data class Tempat(
    val layar: Layar = Layar.BERANDA,
    val asal: List<Jejak> = emptyList(),
    val akun: Akun = Akun.GOPAY,
    val txId: Long? = null,
    /** Penyamaan yang sedang dibetulkan; kosong berarti menyamakan yang baru. */
    val samaId: Long? = null,
    /** Akun pertama saat keenam saldo awal diisi berurutan. */
    val berurut: Akun? = null,
    /** Isian layar Catat. Hanya ada di layar itu. */
    val catat: IsianCatat? = null,

    /** Isian di layar Bayar. */
    val nominal: String = "",
    /** Isian di layar Samakan. */
    val angka: String = "",
    /** "Sisa saldo sekarang" di layar Transaksi. Hilang bila halamannya ditinggal (F2.4). */
    val sisa: String = "",
    /** Nominal transaksi yang sedang diketik, belum masuk catatan (temuan B10). Null bila tidak sedang diketik. */
    val nominalTx: String? = null,

    val langkah: Langkah = Langkah.NAMA,
    /** Isian "Kartu kamu" yang belum disimpan. Null bila bukan sedang mengganti lewat sapaan. */
    val kartu: Aku? = null,
    val tulisKerja: Boolean = false,

    val mengetikToko: Boolean = false,
    val tokoDiubah: Boolean = false,
    val pilihAkun: Boolean = false,
    val semuaKelompok: Boolean = false,
    /** Pertanyaan F2.15 sedang tampil. */
    val bertanya: Boolean = false,
    /** "Yakin hapus?" sedang tampil. */
    val yakin: Boolean = false,
    /** Layar Samakan: angkanya sudah diubah lewat tuts. Sebelum itu saldo lama yang sedang dibetulkan ikut disembunyikan. */
    val angkaDiketik: Boolean = false,
    /** App yang ditekan di layar Bayar ternyata tidak ada. */
    val takAda: Akun? = null,
    val gagalSimpan: Boolean = false,

    val pesan: String = "",
    val sapaKe: Int = 0,
    /** Jam app ditinggal ke belakang. Null selama app-nya tampil. */
    val ditinggal: Long? = null,
) : Rahasia()

data class Keadaan(
    val catatan: Catatan, val aku: Aku, val kenalan: Kenalan, val tempat: Tempat,
    /** Isi berkas yang tidak dikenal versi ini. */
    val lain: JsonObject = TANPA_LAIN,
    /** Semua nominal disembunyikan, kecuali yang sedang diketik (keputusan Reyhan 30 Des 2026). */
    val samar: Boolean = false,
) : Rahasia() {
    val layar get() = tempat.layar

    /** Transaksi yang sedang dibuka di layar Transaksi. */
    val transaksi get() = catatan.transaksi(tempat.txId)

    /** Data Kenalan yang tampil: yang sedang diketik di "Kartu kamu" didahulukan. */
    val akuTampak get() = tempat.kartu ?: aku

    /** Bila benar, tombol kembali milik Android menutup app. Untuk `BackHandler(enabled = !kembaliMenutupApp)`. */
    val kembaliMenutupApp get() = when (tempat.layar) {
        Layar.BERANDA, Layar.HALO -> true
        Layar.KENALAN -> tempat.kartu == null && tempat.langkah == Langkah.NAMA
        else -> false
    }

    internal val halaman: List<Any?> get() = with(tempat) {
        listOf(
            layar, bertanya,
            if (layar == Layar.TRANSAKSI) txId else null,
            if (layar == Layar.AKUN || layar == Layar.SAMAKAN) akun to samaId else null,
            if (layar == Layar.KENALAN) langkah else null,
            if (layar == Layar.CATAT) catat?.id else null,
        )
    }

    fun simpanan() = Simpanan(catatan = catatan, aku = aku, kenalan = kenalan, tempat = tempat, samar = samar, lain = lain)
}

/** Semua yang bisa dilakukan. Aksi yang tidak cocok dengan layar yang sedang tampil diabaikan. */
sealed class Aksi : Rahasia() {
    /** Panah kembali, tombol kembali Android, dan "Beres" di layar Transaksi. */
    data object Kembali : Aksi()
    /** App ditinggal ke belakang (onStop): layar dan isian terakhir ikut ditulis. */
    data object KeBelakang : Aksi()
    /** App tampil lagi (onStart). Kalau sudah lama ditinggal, mulai dari Beranda. */
    data object KeDepan : Aksi()
    /** Tombol mata: menyembunyikan semua nominal, atau menampilkannya lagi. Ada di semua layar yang memuat nominal. */
    data object Mata : Aksi()

    // Halo dan Kenalan
    data object MulaiKenalan : Aksi()
    data class KetikNama(val teks: String) : Aksi()
    /** Isian nama disentuh, atau baris Umur dan Kerja ditekan. */
    data class KeLangkah(val langkah: Langkah) : Aksi()
    /** Angka yang dituju roda. Yang cuma dilewati waktu berputar sendiri jangan dikirim. */
    data class PutarRoda(val umur: Int) : Aksi()
    data class PilihKerja(val kerja: String) : Aksi()
    data object TulisKerja : Aksi()
    data class KetikKerja(val teks: String) : Aksi()
    /** Tombol utama: Lanjut, Beres, atau Simpan. */
    data object LanjutKenalan : Aksi()
    /** Tombol kiri: Lewati, atau Kosongkan bila dibuka dari sapaan. */
    data object KiriKenalan : Aksi()
    data object LewatiSemua : Aksi()

    // Beranda
    data object BukaKartuku : Aksi()
    data object KeBayar : Aksi()
    data object KeCatat : Aksi()
    data class BukaKartu(val akun: Akun) : Aksi()
    data class BukaTransaksi(val id: Long) : Aksi()

    // Tuts angka di Bayar dan Samakan
    /** "1" sampai "9", "0", atau "000". */
    data class Tuts(val isi: String) : Aksi()
    data object HapusAngka : Aksi()

    // Bayar
    /** [terpasang] dicek ke Android tepat saat ubinnya ditekan. */
    data class BayarLewat(val akun: Akun, val terpasang: Set<Akun>) : Aksi()
    /** Jawaban untuk [Efek.BukaApp] bila semua cara membukanya gagal. */
    data class AppGagalDibuka(val idTransaksi: Long) : Aksi()
    /** [Efek.Simpan] gagal. [idTransaksi] diisi bila sesudahnya ada [Efek.BukaApp], yang jadi tidak boleh dijalankan. */
    data class GagalSimpan(val idTransaksi: Long? = null) : Aksi()

    // Transaksi
    data class KetikNominal(val teks: String) : Aksi()
    /** Isian nominal ditinggal: selesai di papan ketik atau pindah isian. */
    data object NominalDitinggal : Aksi()
    data class KetikToko(val teks: String) : Aksi()
    data class PilihSaran(val toko: String) : Aksi()
    data class KetikSisa(val teks: String) : Aksi()
    /** Salah satu isian mulai diketik. Pertanyaan F2.15 ditutup, karena jawabannya tertutup papan ketik. */
    data object IsianDisentuh : Aksi()
    data object BukaPilihanAkun : Aksi()
    data class PilihAkun(val akun: Akun) : Aksi()
    data object BukaSemuaKelompok : Aksi()
    data class PilihKelompok(val kelompok: Kelompok) : Aksi()
    data object Selesai : Aksi()
    /** Jawaban F2.15: nomor penyamaan yang tepat mendahului pembayarannya, atau null bila sebelum yang pertama. */
    data class JawabTanya(val sesudah: Long?) : Aksi()
    data object Batalkan : Aksi()
    /** "Jadi Dibatalkan" atau "Jadi Selesai". */
    data object BalikStatus : Aksi()
    /** Transaksi, Samakan, dan Catat. Tekanan pertama memunculkan "Yakin hapus?", yang kedua menghapus. */
    data object Hapus : Aksi()

    /** Baris waktu di transaksi yang sudah Selesai atau Dibatalkan: membuka layar Catat untuk membetulkannya. */
    data object Betulkan : Aksi()

    // Catat
    data class CatatNominal(val teks: String) : Aksi()
    data class CatatToko(val teks: String) : Aksi()
    data class CatatAdmin(val teks: String) : Aksi()
    data class CatatJenis(val jenis: Jenis) : Aksi()
    data class BukaBaris(val baris: BarisCatat) : Aksi()
    data class CatatAkun(val akun: Akun) : Aksi()
    data class CatatKe(val akun: Akun) : Aksi()
    /** "Barusan", "Lupa jam", atau "Kemarin". */
    data class CatatWaktu(val waktu: PilihanWaktu) : Aksi()
    /** Tanggal dan jam yang dipilih, sampai menitnya. Yang belum lewat diabaikan. */
    data class CatatTanggal(val t: Long) : Aksi()
    data class CatatKelompok(val kelompok: Kelompok) : Aksi()
    data class CatatUrutan(val akun: Akun, val sesudah: Long?) : Aksi()
    /** Membolak-balik status transaksi Dibatalkan yang sedang dibetulkan. */
    data object CatatStatus : Aksi()
    data object SimpanCatatan : Aksi()

    // Akun dan Samakan
    data object KeSamakan : Aksi()
    data class BukaPenyamaan(val id: Long) : Aksi()
    data object Samakan : Aksi()
    data object LewatiAkun : Aksi()
}

/** Dijalankan berurutan. Efek berikutnya baru boleh jalan sesudah [Simpan] selesai ditulis. */
sealed class Efek : Rahasia() {
    data class Simpan(val isi: Simpanan) : Efek()
    data class BukaApp(val akun: Akun, val idTransaksi: Long) : Efek()
    data object TutupApp : Efek()
}

data class Hasil(val keadaan: Keadaan, val efek: List<Efek> = emptyList()) : Rahasia()
