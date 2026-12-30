package id.pribadi.catatuang

import id.pribadi.catatuang.inti.Simpanan

/**
 * Menjaga urutan tulisan. Saat app ke belakang tulisannya dikerjakan langsung di utas utama, sementara yang sebelumnya
 * mungkin masih antre di utas lain. Yang lebih lama tidak boleh menimpa yang lebih baru; isinya sudah termuat di sana.
 */
internal class Penulis(private val tulis: (Simpanan) -> Unit) {
    private var ditulis = 0L

    /** Selesai berarti [isi], atau yang lebih baru darinya, sudah aman di penyimpanan. */
    @Synchronized
    fun tulis(nomor: Long, isi: Simpanan) {
        if (nomor <= ditulis) return
        tulis(isi)
        ditulis = nomor
    }
}
