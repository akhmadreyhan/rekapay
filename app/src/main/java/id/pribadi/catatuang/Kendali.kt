package id.pribadi.catatuang

import android.os.SystemClock
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import id.pribadi.catatuang.inti.Akun
import id.pribadi.catatuang.inti.Aksi
import id.pribadi.catatuang.inti.Efek
import id.pribadi.catatuang.inti.JagaKetukan
import id.pribadi.catatuang.inti.Keadaan
import id.pribadi.catatuang.inti.Perilaku
import id.pribadi.catatuang.rupa.Ketukan
import java.time.ZoneId
import id.pribadi.catatuang.inti.Ketukan as Jenis

/**
 * Penghubung layar dengan [Perilaku]. Satu untuk seluruh app, hanya dipakai di utas utama.
 * Layar tidak pernah mengubah keadaan sendiri: tombol lewat [tekan], ketikan lewat [jalankan].
 */
@Stable
class Kendali(
    awal: Keadaan,
    /** App yang terpasang, dicek ke Android tepat saat ubinnya ditekan. */
    val terpasang: () -> Set<Akun>,
    private val jam: () -> Long = System::currentTimeMillis,
    private val jamSentuh: () -> Long = SystemClock::uptimeMillis,
    private val zonaKini: () -> ZoneId = ZoneId::systemDefault,
    private val padaEfek: (List<Efek>) -> Unit,
) {
    var keadaan by mutableStateOf(awal)
        private set

    /** Jam untuk tulisan seperti "barusan" dan sapaan. Maju tiap menit dan tiap ada aksi. */
    var kini by mutableLongStateOf(jam())
        private set
    var zona by mutableStateOf(zonaKini())
        private set
    private val jaga = JagaKetukan()

    fun segarkanJam() { kini = jam(); zona = zonaKini() }

    /** Tanpa penjaga ketukan: ketikan di isian, tuts angka, tombol kembali Android, dan kabar dari [Efek]. Selesai sebelum kembali. */
    fun jalankan(aksi: Aksi) {
        val lama = keadaan
        segarkanJam()
        val hasil = Perilaku.jalankan(lama, aksi, kini, zona)
        keadaan = hasil.keadaan
        jaga.sesudah(lama, keadaan, jamSentuh())
        if (hasil.efek.isNotEmpty()) padaEfek(hasil.efek)
    }

    /** Tombolnya baru saja pindah tempat selagi layarnya tetap. Ketukan yang menyusul sekejap sesudahnya bisa mengenai tombol yang salah. */
    fun tombolPindah() = jaga.tombolPindah(jamSentuh())

    /** Menanyakan penjaga ketukan. false = ketukannya harus dibuang. Dipakai langsung cuma oleh tombol yang tidak menjalankan [Aksi]. */
    fun terima(ketukan: Ketukan, jenis: Jenis = Jenis.BIASA): Boolean =
        if (ketukan.dariJari) jaga.terima(ketukan.jamSentuh, ketukan.x, ketukan.y, jenis) else jaga.terimaTanpaSentuhan(ketukan.jamSentuh, jenis)

    /** Semua tombol. false = ketukannya dibuang penjaga, dan tidak ada yang berubah. */
    fun tekan(ketukan: Ketukan, aksi: Aksi, jenis: Jenis = Jenis.BIASA): Boolean = terima(ketukan, jenis).also { if (it) jalankan(aksi) }
}
