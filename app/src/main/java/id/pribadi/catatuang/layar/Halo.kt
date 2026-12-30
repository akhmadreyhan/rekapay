package id.pribadi.catatuang.layar

import android.os.SystemClock
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.unit.dp
import id.pribadi.catatuang.Kendali
import id.pribadi.catatuang.inti.Aksi
import id.pribadi.catatuang.inti.Tampil
import id.pribadi.catatuang.rupa.Adegan
import id.pribadi.catatuang.rupa.GambarIkon
import id.pribadi.catatuang.rupa.Gaya
import id.pribadi.catatuang.rupa.Ikon
import id.pribadi.catatuang.rupa.Ketukan
import id.pribadi.catatuang.rupa.Lensa
import id.pribadi.catatuang.rupa.LetakAir
import id.pribadi.catatuang.rupa.LocalAdegan
import id.pribadi.catatuang.rupa.LocalWarna
import id.pribadi.catatuang.rupa.Masuk
import id.pribadi.catatuang.rupa.TINGGI_KANVAS
import id.pribadi.catatuang.rupa.Tulisan
import id.pribadi.catatuang.rupa.Ukur
import id.pribadi.catatuang.rupa.UkuranBenda
import id.pribadi.catatuang.rupa.benda
import id.pribadi.catatuang.rupa.di
import id.pribadi.catatuang.rupa.ingatTekan
import id.pribadi.catatuang.rupa.kaca
import id.pribadi.catatuang.rupa.ketuk
import kotlin.math.hypot
import kotlin.math.max

private const val JALUR_HALO = "M12 118C34 110 72 60 68 28C66 10 62 14 49 18C34 24 36 42 38 70C40 98 40 111 40 131C40 131 53 84 68 80C83 76 83 92 85 104C87 117 93 131 106 130" +
    "C128 129 154 126 154 104C154 88 147 78 134 78C117 78 110 89 110 104C110 119 119 130 132 130C145 130 152 104 155 84C151 108 160 130 174 130C192 130 216 60 214 32" +
    "C212 14 208 16 197 20C184 26 185 46 186 74C187 104 192 130 205 130C219 130 226 119 226 104C226 89 236 78 250 78C264 78 274 89 274 104C274 119 264 130 250 130" +
    "C236 130 226 119 226 104C226 88 238 78 252 78C266 78 284 90 300 84"
private const val KIRI_HALO = 41f
private const val BESAR_HALO = 330f / 310
private val GORES_HALO = Stroke(11f, cap = StrokeCap.Round, join = StrokeJoin.Round)

/** Ajakannya muncul waktu tulisannya hampir selesai (bagian dari lama menulisnya). */
private const val AJAK_PADA = .8f

private fun tengahHalo(ukur: Ukur) = 412 * ukur.tinggi / TINGGI_KANVAS

/** Airnya memenuhi layar. */
internal fun airHalo(ukur: Ukur): LetakAir = LetakAir(-40f, 206f, tengahHalo(ukur))

/** Tulisan tangan "halo" dan ujung penanya. Satuannya kotak gambar di halo.html. */
private class PenaHalo {
    val utuh: Path = PathParser().parsePathString(JALUR_HALO).toPath()
    private val meteran = PathMeasure().apply { setPath(utuh, false) }
    private val panjang = meteran.length
    private val potongan = Path()

    fun sampai(u: Float): Path {
        if (u >= 1f) return utuh
        potongan.reset()
        meteran.getSegment(0f, panjang * u, potongan, true)
        return potongan
    }

    fun ujung(u: Float): Offset = meteran.getPosition(panjang * u)
}

@Composable
internal fun BoxScope.LayarHalo(ukur: Ukur, kendali: Kendali) {
    val w = LocalWarna.current
    val adegan = LocalAdegan.current
    val pena = remember { PenaHalo() }
    val atasHalo = tengahHalo(ukur) - 82
    var tertulis by remember { mutableFloatStateOf(0f) }
    var ajak by remember { mutableStateOf(false) }

    LaunchedEffect(pena) {
        var riak = 0f
        fun riakkan(u: Float, kuat: Float, laju: Float, lebar: Float, reda: Float) {
            val q = pena.ujung(u)
            adegan.air.gelombang(KIRI_HALO + q.x * BESAR_HALO, atasHalo + q.y * BESAR_HALO, kuat, laju, lebar, reda)
        }
        animate(0f, 1f, animationSpec = tween(1250, delayMillis = 250, easing = LinearEasing)) { t, _ ->
            val u = t * t * (3 - 2 * t)
            tertulis = u
            if (t >= AJAK_PADA) ajak = true
            if (u - riak > .16f) { riak = u; riakkan(u, 11f, 520f, 42f, .42f) }
        }
        riakkan(1f, 12f, 700f, 54f, .5f)
    }

    fun mulai(k: Ketukan): Boolean {
        // Gelombang ke layar berikutnya berangkat dari ujung jarinya, bukan dari tengah layar.
        adegan.sumberX = k.x; adegan.sumberY = k.y; adegan.sumberPada = SystemClock.uptimeMillis()
        return kendali.tekan(k, Aksi.MulaiKenalan)
    }
    Box(
        Modifier.fillMaxSize().ketuk(ingatTekan(), Tampil.HALO) { mulai(it) }.pointerInput(adegan, kendali) {
            awaitEachGesture {
                val turun = awaitFirstDown(requireUnconsumed = false)
                val laju = VelocityTracker().apply { addPointerInputChange(turun) }
                var ditarik = false
                try {
                    while (true) {
                        val c = awaitPointerEvent().changes.firstOrNull { it.id == turun.id } ?: break
                        laju.addPointerInputChange(c)
                        val naik = (turun.position.y - c.position.y) / density
                        if (!c.pressed) {
                            if (c.isConsumed) break // dihentikan HP, misalnya geseran ke layar utama Android: bukan jari yang diangkat
                            val v = laju.calculateVelocity().y / density
                            if (naik > 60f || naik > 20f && v < -500f) {
                                if (ditarik) adegan.air.atas.v = (-v * .35f).coerceIn(0f, 900f)
                                if (mulai(Ketukan(turun.uptimeMillis, c.position.x / density, c.position.y / density))) ditarik = false
                            } else if (ditarik) adegan.air.gelombang(c.position.x / density, c.position.y / density, 12f, 760f, 52f, .4f)
                            break
                        }
                        if (!ditarik && hypot(c.position.x - turun.position.x, c.position.y - turun.position.y) < 8 * density) continue
                        ditarik = true
                        adegan.tarik(if (naik > 0f) -karet(naik * .95f, 560f) else karet(-naik * .5f, 60f), .14f, 1f)
                    }
                } finally {
                    // Dilepas tanpa jadi pindah, atau sentuhannya dihentikan HP: mantul pulang.
                    if (ditarik) adegan.tarik(0f, .5f, .4f)
                }
            }
        },
    ) {
        Spacer(
            Modifier.di(KIRI_HALO, atasHalo, 330f, 160f).benda("halo", Masuk.DIAM, UkuranBenda.TETAP, hanyut = false).drawBehind {
                val u = tertulis
                if (u > 0f) scale(BESAR_HALO * density, BESAR_HALO * density, Offset.Zero) { drawPath(pena.sampai(u), w.diatas, style = GORES_HALO) }
            },
        )
        if (ajak) Box(Modifier.di(80f, ukur.bawah(823f), 252f, 60f), Alignment.Center) {
            Spacer(Modifier.fillMaxSize().benda("ajak", Masuk.BAWAH, UkuranBenda.BENTUK).kaca(30f, Lensa.AJAK))
            Row(Modifier.benda(masuk = Masuk.KABUR, numpang = "ajak"), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Tulisan(Tampil.AJAK_HALO, Gaya.TOMBOL_KACA) { w.diatas }
                GambarIkon(Ikon.ATAS) { w.diatas }
            }
        }
    }
}

/** Makin jauh ditarik makin berat, paling jauh [n]. */
private fun karet(jauh: Float, n: Float) = n * (1 - 1 / (max(0f, jauh) / n + 1))

private fun Adegan.tarik(y: Float, respon: Float, redam: Float) {
    for (kunci in arrayOf("halo", "ajak")) {
        val b = cari(kunci) ?: continue
        b.y.ke(if (kunci == "halo") y else y * .8f, respon, redam)
        gerakkan(b)
    }
}
