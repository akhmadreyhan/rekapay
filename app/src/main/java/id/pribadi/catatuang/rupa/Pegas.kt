package id.pribadi.catatuang.rupa

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pegas dengan rumus pasti, sama dengan kelas Pegas di dasar.js: hasilnya tidak bergantung laju bingkai.
 * [respon] dalam detik, [redam] 1 = tidak mantul, [halus] = sisa gerak yang dianggap sudah sampai.
 */
class Pegas(awal: Float = 0f, var respon: Float = .5f, var redam: Float = .72f, var halus: Float = .02f) {
    var x = awal
    var v = 0f
    var t = awal
    var tunda = 0f

    val diam: Boolean get() = tunda <= 0f && x == t && v == 0f

    /** Tujuan baru. Letak dan kecepatan yang sedang berjalan diteruskan. */
    fun ke(t: Float, respon: Float = this.respon, redam: Float = this.redam, tunda: Float = 0f): Pegas {
        this.t = t; this.respon = respon; this.redam = redam; this.tunda = tunda
        return this
    }

    /** Langsung di tempat, tanpa gerak. */
    fun taruh(x: Float): Pegas {
        this.x = x; t = x; v = 0f; tunda = 0f
        return this
    }

    fun salin(p: Pegas) {
        x = p.x; v = p.v; t = p.t; respon = p.respon; redam = p.redam; tunda = p.tunda; halus = p.halus
    }

    fun langkah(dt: Float) {
        var lama = dt.toDouble()
        if (tunda > 0f) {
            tunda -= dt
            if (tunda > 0f) return
            lama = -tunda.toDouble()
            tunda = 0f
        }
        if (x == t && v == 0f) return
        val w = 2 * PI / respon
        val z = min(redam.toDouble(), .9999)
        val wd = w * sqrt(1 - z * z)
        val e = exp(-z * w * lama)
        val d = (x - t).toDouble()
        val b = (v + z * w * d) / wd
        val c = cos(wd * lama)
        val s = sin(wd * lama)
        val n = e * (d * c + b * s)
        v = (e * ((b * wd - z * w * d) * c - (d * wd + z * w * b) * s)).toFloat()
        x = (t + n).toFloat()
        if (abs(n) < halus && abs(v) < halus * 10) { x = t; v = 0f }
    }
}

/** Redaman yang lewatnya sebesar [lebih] (bagian dari jaraknya). */
fun redamDari(lebih: Float): Float {
    val l = ln(lebih.coerceIn(.004f, .3f).toDouble())
    return (-l / hypot(PI, l)).toFloat()
}

/** Redaman dari jarak tempuh dalam satuan desain: goyangnya 16 ditambah 4% jarak, jadi terasa sama di jarak pendek dan jauh. */
fun kenyal(jarak: Float): Float = redamDari((16 + jarak * .04f) / max(1f, jarak))

/** Untuk tulisan: goyangnya lebih kecil supaya tetap di dalam ubinnya. */
fun kenyalTulisan(jarak: Float): Float = redamDari(min(7f, 4 + jarak * .02f) / max(1f, jarak))

/** Untuk benda yang ukurannya berubah sebesar [selisih] menjadi [jadi]. */
fun kenyalUkuran(selisih: Float, jadi: Float): Float = redamDari(min(24f, .13f * jadi) / max(1f, abs(selisih)))

fun kekakuan(respon: Float): Float { val w = 2 * PI / respon; return (w * w).toFloat() }

/** Padanan [Pegas] untuk animasi bawaan Compose. Animasi yang dimatikan di HP sudah diurus Compose sendiri. */
fun <T> pegasCompose(respon: Float, redam: Float, ambang: T? = null): SpringSpec<T> =
    spring(dampingRatio = redam, stiffness = kekakuan(respon), visibilityThreshold = ambang)

/** Angka-angka di tabel Gerak, serah-terima.md. */
object Gerak {
    const val PINDAH = .5f
    const val KARTU_NAIK = .56f
    const val KARTU_NAIK_JEDA = .018f
    const val KARTU_TURUN = .4f
    const val KARTU_TURUN_REDAM = .95f
    const val KARTU_TURUN_JEDA = .011f
    const val MUNCUL = .44f
    const val MUNCUL_REDAM = .42f
    const val MUNCUL_REDAM_LEBAR = .6f
    const val TEKAN = .18f
    const val TEKAN_REDAM = .8f
    const val LEPAS = .36f
    const val LEPAS_REDAM = .42f
    const val KETIK = .28f
    const val KETIK_REDAM = .52f
    const val PUDAR = .2f
}
