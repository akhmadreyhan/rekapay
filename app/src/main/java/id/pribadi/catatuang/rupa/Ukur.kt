package id.pribadi.catatuang.rupa

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import kotlin.math.max

/** Kanvas desain. Lebar layar HP selalu dianggap 412 satuan, jadi di dalam [Panggung] 1.dp = 1 satuan desain. */
const val LEBAR_KANVAS = 412f
const val TINGGI_KANVAS = 915f

private const val BAWAH_TERENDAH = 885f // sisi bawah ubin terakhir di Bayar; tombol utama berhenti di 883
private const val JARAK_BILAH_DP = 12f
private const val ATAS_KANVAS = 52f
private const val BAWAH_KEPALA = 96f

/**
 * Pembanding kanvas desain dengan layar yang sebenarnya. Masukannya dp HP, keluarannya satuan desain.
 * Yang menempel ke bawah (air, tombol utama, ubin, papan angka) semuanya lewat [bawah], jadi bergeser bersama.
 */
@Immutable
data class Ukur(
    val lebarDp: Float,
    val tinggiDp: Float,
    val bilahAtasDp: Float = 0f,
    val bilahBawahDp: Float = 0f,
) {
    /** dp HP untuk satu satuan desain. */
    val skala: Float get() = lebarDp / LEBAR_KANVAS
    val tinggi: Float get() = tinggiDp / skala
    val bilahAtas: Float get() = bilahAtasDp / skala
    val bilahBawah: Float get() = bilahBawahDp / skala

    /** Sejauh apa semua yang menempel ke bawah naik dari letaknya di desain. Minus kalau layarnya lebih tinggi dari kanvas. */
    val geserBawah: Float
        get() = BAWAH_TERENDAH + max(TINGGI_KANVAS - BAWAH_TERENDAH, bilahBawah + JARAK_BILAH_DP / skala) - tinggi

    /** Sejauh apa kepala layar turun supaya tidak masuk bilah status. 0 selama bilahnya tidak lebih dari 44. */
    val geserAtas: Float get() = max(0f, bilahAtas + 8f - ATAS_KANVAS)

    /** y paling atas yang aman untuk tombol di kepala layar. */
    val atasAman: Float get() = ATAS_KANVAS + geserAtas

    /** Garis paling bawah yang masih boleh ditempati tombol. */
    val batasBawah: Float get() = BAWAH_TERENDAH - geserBawah

    /** Letak jadi untuk yang menempel ke bawah, dari y di desain. */
    fun bawah(y: Float): Float = y - geserBawah

    /** Letak jadi untuk yang menempel ke atas, dari y di desain. */
    fun atas(y: Float): Float = y + geserAtas

    /**
     * Letak jadi untuk isi di antara kepala dan yang menempel ke bawah. Ruang kosong di atas dan di bawahnya merapat
     * dengan perbandingan yang sama. Semua angka dari desain: [y] dan [tinggi] isinya, [sampai] = y benda di bawahnya.
     */
    fun antara(y: Float, tinggi: Float, sampai: Float, dari: Float = BAWAH_KEPALA): Float {
        val dulu = sampai - dari - tinggi
        if (dulu <= 0f) return atas(y)
        val kini = max(0f, dulu - geserBawah - geserAtas)
        return atas(dari) + (y - dari) * kini / dulu
    }

    /** Ukuran yang sama selagi papan ketik terbuka. Dipakai layar yang lembarannya ikut naik (Kenalan). */
    fun denganPapanKetik(tinggiDp: Float): Ukur = if (tinggiDp > bilahBawahDp) copy(bilahBawahDp = tinggiDp) else this

    /** Susunan Beranda. [menunggu] = jumlah kartu Menunggu, [adaKeluar] = baris "Hari ini keluar" tampil. */
    fun beranda(menunggu: Int, adaKeluar: Boolean): SusunanBeranda {
        val n = menunggu.coerceIn(0, 4)
        val air = if (adaKeluar) 704f else 791f
        val total = when (n) { 0 -> if (adaKeluar) 152f else 146f; 1 -> 194f; 2 -> 230f; else -> 280f }
        val kartu = when (n) { 0 -> if (adaKeluar) 284f else 330f; 1 -> 308f; 2 -> 352f; else -> 378f }
        val jarak = when (n) { 0 -> if (adaKeluar) 66f else 74f; 1 -> 57f; 2 -> 52f; else -> 47f }
        val tinggiTotal = when { n > 2 -> 83f; n == 0 && !adaKeluar -> 103f; else -> 93f }
        val bawahAntre = when (n) { 0 -> BAWAH_KEPALA; 1 -> 174f; 2 -> 216f; 3 -> 268f; else -> 274f }

        // Kekurangan ruang dibagi rata ke semua celah menurut kelonggarannya masing-masing.
        val celah = floatArrayOf(total - bawahAntre, kartu - total - tinggiTotal, air - kartu - 6 * jarak)
        val paling = floatArrayOf(minOf(celah[0], if (n == 0) 28f else 6f), minOf(celah[1], if (n == 0) 18f else 8f), minOf(celah[2], 17f))
        var longgar = 6 * (jarak - JARAK_KARTU_MIN)
        for (i in 0..2) longgar += celah[i] - paling[i]
        val kurang = geserBawah + geserAtas
        val bagian = (kurang / longgar).coerceIn(-1f, 1f)
        val sisa = kurang - bagian * longgar
        fun rapat(i: Int) = celah[i] - (celah[i] - paling[i]) * bagian

        val yTotal = atas(bawahAntre) + rapat(0)
        val yKartu = yTotal + tinggiTotal + rapat(1)
        return SusunanBeranda(
            air = bawah(air),
            antre = atas(104f),
            total = yTotal,
            kartu = yKartu,
            jarakKartu = jarak - (jarak - JARAK_KARTU_MIN) * bagian - sisa / 6,
            hurufTotalMaks = if (n > 2) 48f else 56f,
        )
    }
}

private const val JARAK_KARTU_MIN = 41f // tulisan dua baris di kartu tingginya 38

/** Letak jadi di Beranda, dalam satuan desain dari atas layar. Kartu ke-i ada di [kartu] + i * [jarakKartu]. */
@Immutable
data class SusunanBeranda(
    val air: Float,
    val antre: Float,
    val total: Float,
    val kartu: Float,
    val jarakKartu: Float,
    val hurufTotalMaks: Float,
)

val LocalUkur = staticCompositionLocalOf { Ukur(LEBAR_KANVAS, TINGGI_KANVAS) }

/** Ukuran jendela dan bilahnya sekarang. Harus dipanggil di luar [Panggung], karena di dalamnya dp sudah diganti satuan. */
@Composable
fun ingatUkur(): Ukur {
    val rapat = LocalDensity.current
    val jendela = LocalWindowInfo.current.containerSize
    val atas = WindowInsets.statusBars.getTop(rapat)
    val bawah = WindowInsets.navigationBars.getBottom(rapat)
    return remember(rapat, jendela, atas, bawah) {
        val d = rapat.density
        if (jendela.width <= 0) Ukur(LEBAR_KANVAS, TINGGI_KANVAS) else Ukur(jendela.width / d, jendela.height / d, atas / d, bawah / d)
    }
}
