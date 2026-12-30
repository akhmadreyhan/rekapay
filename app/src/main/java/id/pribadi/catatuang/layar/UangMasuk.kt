package id.pribadi.catatuang.layar

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import id.pribadi.catatuang.inti.bentukSamar
import id.pribadi.catatuang.inti.SAMAR
import id.pribadi.catatuang.inti.Status
import id.pribadi.catatuang.rupa.Adegan
import id.pribadi.catatuang.rupa.Bercak
import id.pribadi.catatuang.rupa.bercak
import id.pribadi.catatuang.rupa.Bergerak
import id.pribadi.catatuang.rupa.gambarBercak
import id.pribadi.catatuang.rupa.LocalWarna
import id.pribadi.catatuang.rupa.Pegas
import id.pribadi.catatuang.rupa.Ukur
import id.pribadi.catatuang.rupa.Warna
import id.pribadi.catatuang.rupa.campurWarna
import id.pribadi.catatuang.rupa.huruf
import id.pribadi.catatuang.rupa.hurufAngkaBesar
import id.pribadi.catatuang.rupa.ukuranAngka
import kotlin.math.min

internal val KELUAR = huruf(28f, 700, -.04f, 34f, angka = true)

/** null di luar [AppSaldo], misalnya waktu satu layar dites sendirian. */
internal val LocalUangMasuk = staticCompositionLocalOf<UangMasuk?> { null }

private const val TEMPUH = .34f
private const val LAJU_AWAL = 260f

/**
 * Transaksi yang baru saja Selesai: waktu pulang ke Beranda, nominalnya jatuh ke "Hari ini keluar" dan tenggelam begitu kena air
 * (masukAir di gerak.js). Makin cepat seperti benda sungguhan, dan warnanya berubah jadi warna airnya.
 */
internal class UangMasuk(private val adegan: Adegan) : Bergerak {
    // Transaksi yang sedang dibuka.
    var id: Long? = null
        private set
    private var status: Status? = null
    private var nominal = ""
    /** Status transaksi yang sedang dibuka baru saja berganti jadi Selesai, jadi uangnya akan jatuh waktu pulang ke Beranda. */
    var siap = false
        private set

    private var pengukur: TextMeasurer? = null
    private var bentuk: TextLayoutResult? = null
    /** Yang digambar kalau nominalnya sedang disembunyikan. */
    private var bercak: Bercak? = null
    private var versi by mutableIntStateOf(0)
    private var dariY = 0f
    private var keX = 0f
    private var ukuran = 64f
    private var berat = 0f
    private var lama = 0f
    private var basah = false
    private val pudar = Pegas(1f, .07f, 1f, .004f)

    private val u: Float get() = min(1f, lama / TEMPUH)
    private val x: Float get() = 206f + keX * u * u * (3 - 2 * u)
    private val y: Float get() = dariY + LAJU_AWAL * lama + berat * lama * lama / 2

    /** Dipanggil halaman Transaksi tiap isinya berganti. */
    fun catat(id: Long?, status: Status, nominal: String) {
        if (id != this.id) siap = false else if (status != this.status) siap = status == Status.SELESAI
        this.id = id; this.status = status; this.nominal = nominal
    }

    /** Halaman Transaksi baru saja ditinggal. [masuk] = ke Beranda, dan transaksinya tidak dihapus. */
    fun ditinggal(masuk: Boolean, hariIniKeluar: String?, ukur: Ukur) {
        val jatuh = siap && masuk && adegan.hidup
        siap = false; id = null
        val p = pengukur
        if (!jatuh || hariIniKeluar == null || p == null) return
        val asal = adegan.ambil("nominal")
        adegan.lapis?.sembunyikan(asal) // yang ikut memudar bersama layar lama tidak boleh kelihatan kembar
        fun ukurTulisan(teks: String, gaya: TextStyle) = p.measure(bentukSamar(teks), gaya, softWrap = false, maxLines = 1)
        ukuran = ukuranAngka(nominal, 316f, 64f)
        val b = ukurTulisan(nominal, hurufAngkaBesar(ukuran, 76f))
        val rapat = b.layoutInput.density.density
        bentuk = b
        bercak = if (nominal == SAMAR) adegan.bercak(p, hurufAngkaBesar(ukuran, 76f)) else null
        dariY = asal.tengahY
        keX = 20 + ukurTulisan(hariIniKeluar, KELUAR).size.width / rapat / 2 - 206
        berat = 2 * (ukur.bawah(ATAS_ANGKA_KELUAR) + 6 - dariY - LAJU_AWAL * TEMPUH) / (TEMPUH * TEMPUH)
        lama = 0f; basah = false
        pudar.taruh(1f)
        adegan.jam.bangun(this)
    }

    override fun langkah(dt: Float): Boolean {
        if (bentuk == null) return false
        if (basah) {
            pudar.langkah(dt)
            if (pudar.x < .03f) bentuk = null
        } else {
            lama += dt
            pudar.taruh(1 - .14f * u)
            val tepi = adegan.air.tepi(x)
            if (y > tepi - 9 || u >= 1f) {
                basah = true
                pudar.ke(0f)
                adegan.air.gelombang(x, tepi + 24, 24f, 660f, 48f, .42f)
                adegan.angguk(-150f)
            }
        }
        versi++
        return bentuk != null
    }

    private fun DrawScope.gambar(warna: Warna) {
        val b = bentuk
        if (versi < 0 || b == null) return
        val z = 1 + (KELUAR.fontSize.value / ukuran - 1) * u
        val w = b.size.width / 2f; val t = b.size.height / 2f
        val kiri = x * density - w; val atas = y * density - t // di dalam withTransform tidak ada density
        withTransform({ translate(kiri, atas); scale(z, z, Offset(w, t)) }) {
            val tinta = campurWarna(warna.teks, warna.aksen, min(1f, u * 1.6f))
            val a = pudar.x.coerceIn(0f, 1f)
            bercak?.let { gambarBercak(it, 0f, 0f, tinta, a) } ?: drawText(b, color = tinta, alpha = a)
        }
    }

    /** Taruh paling belakang di dek, supaya uangnya jatuh di belakang kartu yang sedang naik. */
    @Composable
    fun Gambar() {
        val p = rememberTextMeasurer()
        val w = LocalWarna.current
        SideEffect { pengukur = p }
        Spacer(Modifier.fillMaxSize().drawBehind { gambar(w) })
    }
}

/** y angka "Hari ini keluar" di kanvas desain: 726, stiker 25, jarak 4. */
private const val ATAS_ANGKA_KELUAR = 755f
