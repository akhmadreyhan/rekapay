package id.pribadi.catatuang.layar

import android.os.SystemClock
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import id.pribadi.catatuang.rupa.Adegan
import id.pribadi.catatuang.rupa.Bergerak
import id.pribadi.catatuang.rupa.LetakAir
import id.pribadi.catatuang.rupa.LocalWarna
import id.pribadi.catatuang.rupa.Ukur
import id.pribadi.catatuang.rupa.Warna
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay

/** Sama dengan res/drawable/tetes.xml: kotak 288 x 288, dan yang kelihatan di layar pembuka Android cuma lingkaran 192 di tengahnya. */
internal const val JALUR_TETES = "M140.6,102.2C142,98.9 146,98.9 147.4,102.2C153.5,117.5 174,131 174,154A30,30 0 0 1 114,154C114,131 134.5,117.5 140.6,102.2Z"
private const val TENGAH_TETES = 144f
private const val KAKI_TETES = 40f // dari tengah kotaknya ke ujung bawah tetes

private const val ANCANG = .12f
private const val TINGGI_ANCANG = 14f
private const val JATUH = .27f
private const val SEMBUNYI = 360f // cahaya di atas permukaan air ikut di luar layar
private const val KOLAM = 64f

/** Layar pembuka Android yang masih menutupi app. Letaknya px dari kiri atas jendela, [lebar] = lebar ikonnya, 0 kalau tidak ada. [lepas] membuangnya. */
internal class Tirai(val x: Float, val y: Float, val lebar: Float, val lepas: () -> Unit)

/**
 * Dari layar pembuka Android ke layar pertama: tetes di tengah layar jatuh, airnya naik menyambut, lalu isi layarnya muncul seperti biasa.
 *
 * Selama masih tertutup, layar pertamanya sudah dipasang utuh di belakang tirai. Jadi kerja beratnya selesai sebelum ada yang bergerak, dan
 * kalau Android tidak pernah menyerahkan tirainya, app-nya tetap tampil lengkap. Tidak menyentuh Keadaan sama sekali.
 */
@Stable
class Pembuka(internal val adegan: Adegan, menunggu: Boolean) : Bergerak {
    internal enum class Babak { TERTUTUP, JATUH, SELESAI }

    internal var babak by mutableStateOf(if (menunggu && adegan.hidup) Babak.TERTUTUP else Babak.SELESAI)
        private set
    private val tirai = CompletableDeferred<Tirai>()
    private var kolam by mutableStateOf(false)

    private val bentuk by lazy(LazyThreadSafetyMode.NONE) { PathParser().parsePathString(JALUR_TETES).toPath() }
    private var versi by mutableIntStateOf(0)
    private var x = 206f
    private var y0 = 0f
    private var besar = 1f
    private var berat = 0f
    private var lama = -1f // di bawah 0 = tidak ada tetesnya

    /** false kalau animasi dimatikan di HP, atau app-nya dilanjutkan Android: tidak ada yang perlu ditunggu. */
    val menunggu: Boolean get() = babak == Babak.TERTUTUP

    // Kalau tirainya tidak pernah diserahkan, app-nya tidak boleh mati sentuh selamanya.
    private var kelamaan by mutableStateOf(false)
    internal val menahan: Boolean get() = menunggu && !kelamaan

    internal fun buka(t: Tirai) { if (!menunggu || !tirai.complete(t)) t.lepas() }

    internal fun air(ukur: Ukur) = LetakAir(ukur.tinggi + if (kolam) -KOLAM else SEMBUNYI, 206f, ukur.bawah(853f))

    // Sedikit terangkat dulu, lalu jatuh makin cepat.
    private val jatuh: Float get() = max(0f, lama - ANCANG)
    private val y: Float get() { val u = min(1f, max(0f, lama) / ANCANG); return y0 - TINGGI_ANCANG * u * (2 - u) + berat * jatuh * jatuh / 2 }

    private val melar: Float get() = 1 + min(.3f, berat * jatuh / 7000)

    override fun langkah(dt: Float): Boolean {
        lama += dt
        if (babak == Babak.JATUH && (y + KAKI_TETES * besar * melar > adegan.air.tepi(x) + 6 || jatuh > 2 * JATUH)) {
            adegan.sumberX = x; adegan.sumberY = adegan.air.tepi(x) + 30; adegan.sumberPada = SystemClock.uptimeMillis()
            babak = Babak.SELESAI
        }
        // Sesudah kena air tetap jatuh di belakang lembarannya sampai keluar layar.
        if (babak == Babak.SELESAI && jatuh > 2 * JATUH) lama = -1f
        versi++
        return lama >= 0f
    }

    /** Dipanggil waktu layar pertamanya baru saja masuk, sesudah tujuan airnya diatur. */
    internal fun tumbuk() {
        adegan.air.gelombang(x, adegan.sumberY, 27f, 900f, 70f, .5f)
        adegan.air.alir(1)
        adegan.air.atas.v = min(adegan.air.atas.v, -DORONG)
    }

    private fun DrawScope.gambar(warna: Warna) {
        if (versi < 0 || lama < 0f) return
        val z = besar * density
        val melar = melar
        val geserX = x * density; val geserY = y * density
        withTransform({
            translate(geserX, geserY)
            scale(z / melar, z * melar, Offset.Zero)
            translate(-TENGAH_TETES, -TENGAH_TETES)
        }) { drawPath(bentuk, warna.panel) }
    }

    /** Taruh paling belakang di dek, supaya tetesnya tenggelam di balik air. */
    @Composable
    internal fun Gambar(ukur: Ukur) {
        val w = LocalWarna.current
        val rapat = LocalDensity.current.density // di dalam Panggung: px per satuan desain
        LaunchedEffect(this) { if (menunggu) { delay(BATAS_TIRAI); kelamaan = true } }
        LaunchedEffect(this) {
            if (!menunggu) return@LaunchedEffect
            val t = tirai.await()
            while (!adegan.sudahTampil) withFrameNanos {}
            adegan.ulang()
            val ada = t.lebar > 0f
            x = if (ada) t.x / rapat else 206f
            y0 = if (ada) t.y / rapat else ukur.tinggi / 2
            besar = if (ada) t.lebar / rapat / 192 else 1f
            berat = 2 * (ukur.tinggi - KOLAM - KAKI_TETES * besar - y0 + TINGGI_ANCANG) / (JATUH * JATUH)
            lama = 0f; versi++
            babak = Babak.JATUH
            withFrameNanos {} // tetesnya sudah digambar persis di belakang ikon tirainya
            adegan.sudahTampil = true
            t.lepas()
            kolam = true
            adegan.jam.bangun(this@Pembuka)
        }
        Spacer(Modifier.fillMaxSize().drawBehind { gambar(w) })
    }

    private companion object {
        const val DORONG = 1100f
        const val BATAS_TIRAI = 2000L // sama dengan batas penyerahan di Android sendiri
    }
}
