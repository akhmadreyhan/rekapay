package id.pribadi.catatuang.inti

import kotlin.math.abs

enum class Ketukan { BIASA, /** Tuts angka: selalu diterima, supaya mengetik tetap cepat. */ TUTS, /** Tombol Hapus. */ HAPUS }

/**
 * Serah-terima, "Yang menjaga catatan uang" nomor 1 sampai 3. Satu benda untuk seluruh app, dipakai di utas utama.
 * Semua jam memakai jam yang sama dengan sentuhannya (uptimeMillis). Yang dihitung selalu saat jari menyentuh,
 * karena di HP yang sibuk ketukannya bisa baru diproses jauh sesudah itu.
 */
class JagaKetukan {
    private var layarSejak: Long? = null
    private var yakinSejak: Long? = null
    private var jamAkhir: Long? = null
    private var xAkhir = 0f
    private var yAkhir = 0f

    /** Panggil tiap kali [Perilaku.jalankan] selesai, dengan keadaan sebelum dan sesudahnya. */
    fun sesudah(lama: Keadaan, baru: Keadaan, jam: Long) {
        if (lama.halaman != baru.halaman) layarSejak = jam
        if (!baru.tempat.yakin) yakinSejak = null else if (!lama.tempat.yakin) yakinSejak = jam
    }

    /** Tombol di layar yang sama pindah tempat, misalnya terangkat papan ketik. Jedanya sama dengan layar yang berganti. */
    fun tombolPindah(jam: Long) { layarSejak = jam }

    /** Letak dalam dp. Bila salah, ketukannya dibuang tanpa menjalankan apa pun. */
    fun terima(jamSentuh: Long, x: Float, y: Float, jenis: Ketukan = Ketukan.BIASA): Boolean {
        if (jenis == Ketukan.TUTS) return true
        if (belum(layarSejak, jamSentuh, JEDA_LAYAR)) return false
        if (belum(jamAkhir, jamSentuh, JEDA_GANDA) && abs(x - xAkhir) < LEBAR_GANDA && abs(y - yAkhir) < TINGGI_GANDA) {
            // Mengetuk Hapus terus-menerus tidak boleh berujung menghapus.
            if (jenis == Ketukan.HAPUS) jamAkhir = jamSentuh
            return false
        }
        // Dicatat juga bila sesudah ini ditolak, supaya ketukan beruntun yang jaraknya tidak rata tetap dihitung satu.
        jamAkhir = jamSentuh; xAkhir = x; yAkhir = y
        return jenis != Ketukan.HAPUS || !belum(yakinSejak, jamSentuh, JEDA_YAKIN)
    }

    /** Ditekan lewat pembaca layar atau papan ketik, jadi tidak ada letaknya. Yang berlaku hanya jeda "Yakin hapus?". */
    fun terimaTanpaSentuhan(jam: Long, jenis: Ketukan = Ketukan.BIASA): Boolean = jenis != Ketukan.HAPUS || !belum(yakinSejak, jam, JEDA_YAKIN)

    private fun belum(sejak: Long?, jam: Long, jeda: Long) = sejak != null && jam - sejak < jeda

    companion object {
        const val JEDA_LAYAR = 300L
        const val JEDA_GANDA = 450L
        const val JEDA_YAKIN = 450L
        const val LEBAR_GANDA = 48f
        const val TINGGI_GANDA = 36f
    }
}
