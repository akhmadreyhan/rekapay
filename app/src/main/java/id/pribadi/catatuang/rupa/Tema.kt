package id.pribadi.catatuang.rupa

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Satu susunan warna dari gaya.css. Namanya sama dengan nama di sana. */
@Immutable
data class Palet(
    val gelap: Boolean,
    val latar: Color, val teks: Color, val redup: Color, val benda: Color, val garis: Color,
    val ombak: Color, val bayangOmbak: Color,
    val panel: Color, val kilau: Color, val teras: Color, val terasKuat: Float, val pita: Color, val bibir: Color,
    val a1: Float, val a2: Float, val a3: Float, val kilap: Float, val tenang: Color,
    val diatas: Color, val diatasRedup: Color, val cahaya: Color, val kuatCahaya: Float,
    val stiker: Color, val stikerTeks: Color, val utama: Color, val utamaTeks: Color,
    val bola: Color, val bolaTeks: Color, val aksen: Color,
    val garisKecil: Color, val lapis: Color, val bayangKaca: Color,
    val bayangDekat: Color, val bayangJauh: Color,
)

private fun rgba(r: Int, g: Int, b: Int, a: Float) = Color(r / 255f, g / 255f, b / 255f, a)

val PaletTerang = Palet(
    gelap = false,
    latar = Color(0xFFF8F8FA), teks = Color(0xFF0B0B0F), redup = Color(0xFF666874), benda = Color.White, garis = rgba(20, 24, 80, .09f),
    ombak = Color(0xFF8C9DFF), bayangOmbak = rgba(6, 10, 80, .016f),
    panel = Color(0xFF2C40FA), kilau = Color(0xFFA0A9FD), teras = Color(52, 104, 255), terasKuat = .45f, pita = Color(0xFF0A1190), bibir = Color.White,
    a1 = .10f, a2 = .13f, a3 = .225f, kilap = .16f, tenang = rgba(42, 60, 246, .6f),
    diatas = Color.White, diatasRedup = rgba(255, 255, 255, .8f), cahaya = Color(92, 142, 255), kuatCahaya = .8f,
    stiker = Color(0xFF0B0B0F), stikerTeks = Color.White, utama = Color.White, utamaTeks = Color(0xFF0B0B0F),
    bola = Color(0xFF2C40FA), bolaTeks = Color.White, aksen = Color(0xFF2C40FA),
    garisKecil = rgba(255, 255, 255, .28f), lapis = rgba(255, 255, 255, .17f), bayangKaca = rgba(8, 14, 120, .34f),
    bayangDekat = rgba(20, 24, 80, .04f), bayangJauh = rgba(28, 36, 120, .10f),
)

val PaletGelap = Palet(
    gelap = true,
    latar = Color(0xFF080908), teks = Color(0xFFF6F7F2), redup = Color(0xFF9B9D95), benda = Color(0xFF171816), garis = rgba(255, 255, 255, .09f),
    ombak = Color(0xFF3A5400), bayangOmbak = rgba(0, 0, 0, .018f),
    panel = Color(0xFFC8F233), kilau = Color(0xFFE6F9A3), teras = Color(224, 255, 84), terasKuat = .57f, pita = Color(0xFF4B6600), bibir = Color(0xFFFBFFE4),
    a1 = .09f, a2 = .12f, a3 = .75f, kilap = .2f, tenang = rgba(204, 245, 66, .6f),
    diatas = Color(0xFF0C0E06), diatasRedup = rgba(12, 14, 6, .74f), cahaya = Color(128, 226, 40), kuatCahaya = .4f,
    stiker = Color(0xFFF6F7F2), stikerTeks = Color(0xFF0B0B0F), utama = Color(0xFF0B0C09), utamaTeks = Color(0xFFF6F7F2),
    bola = Color(0xFFC8F233), bolaTeks = Color(0xFF0B0C09), aksen = Color(0xFFC8F233),
    garisKecil = rgba(20, 30, 0, .22f), lapis = rgba(12, 14, 6, .13f), bayangKaca = rgba(60, 85, 0, .42f),
    bayangDekat = rgba(255, 255, 255, .07f), bayangJauh = rgba(0, 0, 0, .5f),
)

val PaletTerangBatal = PaletTerang.copy(
    ombak = Color(0xFFA3A6B2), panel = Color(0xFF5D606D), kilau = Color(0xFFB6B8BF), teras = Color(128, 132, 148), pita = Color(0xFF20222B),
    tenang = rgba(90, 93, 106, .6f), cahaya = Color(150, 154, 172), bola = Color(0xFF5D606D), aksen = Color(0xFF5D606D), bayangKaca = rgba(20, 22, 34, .36f),
)

val PaletGelapBatal = PaletGelap.copy(
    ombak = Color(0xFF72756A), panel = Color(0xFFB3B6AA), kilau = Color(0xFFDFE1DA), teras = Color(214, 217, 204), pita = Color(0xFF474A40),
    tenang = rgba(182, 185, 173, .6f), cahaya = Color(150, 156, 138), bola = Color(0xFFB3B6AA), aksen = Color(0xFFB3B6AA), bayangKaca = rgba(44, 48, 36, .42f), bibir = Color.White,
)

fun paletUntuk(gelap: Boolean, batal: Boolean): Palet = when {
    gelap -> if (batal) PaletGelapBatal else PaletGelap
    else -> if (batal) PaletTerangBatal else PaletTerang
}

val MerahHapus = Color(0xFFD92D20)
val MerahHapusBayang = rgba(217, 45, 32, .6f)

/** Warna tiap akun. Kuncinya sama dengan Akun.id. */
@Immutable
data class WarnaAkun(val warna: Color, val tinta: Color, val tintaRedup: Color)

private fun terang(w: Long) = WarnaAkun(Color(w), Color(0xFF0B0B0F), rgba(11, 11, 15, .78f))

private val akunBsi = terang(0xFF5FD6CB)
private val akunLivin = terang(0xFFFFD04A)
private val akunBrimo = WarnaAkun(Color(0xFF17337F), Color.White, rgba(255, 255, 255, .78f))
private val akunDana = terang(0xFF79B8FF)
private val akunShopee = terang(0xFFFF6A5C)
private val akunGopay = terang(0xFF44CF87)

fun warnaAkun(id: String): WarnaAkun = when (id) {
    "bsi" -> akunBsi
    "livin" -> akunLivin
    "brimo" -> akunBrimo
    "dana" -> akunDana
    "shopee" -> akunShopee
    else -> akunGopay
}

/**
 * Warna yang sedang tampil. Yang berbeda antara susunan lama dan baru berpindah halus .4 detik (Dibatalkan, ganti mode).
 * Yang sama di keduanya tidak membaca kemajuannya, jadi tulisan biasa tidak ikut dihitung ulang.
 * Baca di fase gambar: lewat lambda warna atau di dalam DrawScope.
 */
@Stable
class Warna(awal: Palet) {
    private var dari by mutableStateOf(awal)
    private var ke by mutableStateOf(awal)
    private val maju = Animatable(1f)

    /** Susunan yang dituju, untuk angka yang tidak perlu berpindah halus. */
    val palet: Palet get() = ke

    suspend fun pindah(baru: Palet, hidup: Boolean) {
        if (baru == ke) return
        val u = maju.value
        dari = if (u >= 1f) ke else kini(u)
        maju.snapTo(0f)
        ke = baru
        if (hidup) maju.animateTo(1f, tween(400, easing = EASE)) else maju.snapTo(1f)
    }

    fun langsung(baru: Palet) { dari = baru; ke = baru }

    val latar: Color get() = campur(dari.latar, ke.latar)
    val teks: Color get() = campur(dari.teks, ke.teks)
    val redup: Color get() = campur(dari.redup, ke.redup)
    val benda: Color get() = campur(dari.benda, ke.benda)
    val garis: Color get() = campur(dari.garis, ke.garis)
    val ombak: Color get() = campur(dari.ombak, ke.ombak)
    val bayangOmbak: Color get() = campur(dari.bayangOmbak, ke.bayangOmbak)
    val panel: Color get() = campur(dari.panel, ke.panel)
    val kilau: Color get() = campur(dari.kilau, ke.kilau)
    val teras: Color get() = campur(dari.teras, ke.teras)
    val terasKuat: Float get() = campur(dari.terasKuat, ke.terasKuat)
    val pita: Color get() = campur(dari.pita, ke.pita)
    val bibir: Color get() = campur(dari.bibir, ke.bibir)
    val a1: Float get() = campur(dari.a1, ke.a1)
    val a2: Float get() = campur(dari.a2, ke.a2)
    val a3: Float get() = campur(dari.a3, ke.a3)
    val kilap: Float get() = campur(dari.kilap, ke.kilap)
    val tenang: Color get() = campur(dari.tenang, ke.tenang)
    val diatas: Color get() = campur(dari.diatas, ke.diatas)
    val diatasRedup: Color get() = campur(dari.diatasRedup, ke.diatasRedup)
    val cahaya: Color get() = campur(dari.cahaya, ke.cahaya)
    val kuatCahaya: Float get() = campur(dari.kuatCahaya, ke.kuatCahaya)
    val stiker: Color get() = campur(dari.stiker, ke.stiker)
    val stikerTeks: Color get() = campur(dari.stikerTeks, ke.stikerTeks)
    val utama: Color get() = campur(dari.utama, ke.utama)
    val utamaTeks: Color get() = campur(dari.utamaTeks, ke.utamaTeks)
    val bola: Color get() = campur(dari.bola, ke.bola)
    val bolaTeks: Color get() = campur(dari.bolaTeks, ke.bolaTeks)
    val aksen: Color get() = campur(dari.aksen, ke.aksen)
    val garisKecil: Color get() = campur(dari.garisKecil, ke.garisKecil)
    val lapis: Color get() = campur(dari.lapis, ke.lapis)
    val bayangKaca: Color get() = campur(dari.bayangKaca, ke.bayangKaca)
    val bayangDekat: Color get() = campur(dari.bayangDekat, ke.bayangDekat)
    val bayangJauh: Color get() = campur(dari.bayangJauh, ke.bayangJauh)

    private fun campur(a: Color, b: Color): Color = if (a == b) a else campurWarna(a, b, maju.value)
    private fun campur(a: Float, b: Float): Float = if (a == b) a else a + (b - a) * maju.value

    // Dipotong di tengah jalan: mulai lagi dari warna yang sedang kelihatan.
    private fun kini(u: Float): Palet {
        fun c(a: Color, b: Color) = campurWarna(a, b, u)
        fun f(a: Float, b: Float) = a + (b - a) * u
        val a = dari; val b = ke
        return Palet(
            b.gelap, c(a.latar, b.latar), c(a.teks, b.teks), c(a.redup, b.redup), c(a.benda, b.benda), c(a.garis, b.garis),
            c(a.ombak, b.ombak), c(a.bayangOmbak, b.bayangOmbak), c(a.panel, b.panel), c(a.kilau, b.kilau), c(a.teras, b.teras), f(a.terasKuat, b.terasKuat),
            c(a.pita, b.pita), c(a.bibir, b.bibir), f(a.a1, b.a1), f(a.a2, b.a2), f(a.a3, b.a3), f(a.kilap, b.kilap), c(a.tenang, b.tenang),
            c(a.diatas, b.diatas), c(a.diatasRedup, b.diatasRedup), c(a.cahaya, b.cahaya), f(a.kuatCahaya, b.kuatCahaya), c(a.stiker, b.stiker),
            c(a.stikerTeks, b.stikerTeks), c(a.utama, b.utama), c(a.utamaTeks, b.utamaTeks), c(a.bola, b.bola), c(a.bolaTeks, b.bolaTeks), c(a.aksen, b.aksen),
            c(a.garisKecil, b.garisKecil), c(a.lapis, b.lapis), c(a.bayangKaca, b.bayangKaca), c(a.bayangDekat, b.bayangDekat), c(a.bayangJauh, b.bayangJauh),
        )
    }
}

private val EASE = CubicBezierEasing(.25f, .1f, .25f, 1f)

/** Campuran di sRGB seperti peramban, bukan Oklab seperti lerp bawaan Compose. */
fun campurWarna(a: Color, b: Color, u: Float): Color = Color(
    red = a.red + (b.red - a.red) * u,
    green = a.green + (b.green - a.green) * u,
    blue = a.blue + (b.blue - a.blue) * u,
    alpha = a.alpha + (b.alpha - a.alpha) * u,
)

val LocalWarna = staticCompositionLocalOf { Warna(PaletTerang) }

@Composable
internal fun ingatWarna(gelap: Boolean, batal: Boolean, jam: Jam): Warna {
    val tujuan = paletUntuk(gelap, batal)
    val warna = remember { Warna(tujuan) }
    LaunchedEffect(tujuan) { warna.pindah(tujuan, jam.hidup) }
    return warna
}
