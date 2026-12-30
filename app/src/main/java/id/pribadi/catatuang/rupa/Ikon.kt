package id.pribadi.catatuang.rupa

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp

private const val KOTAK_SCAN = "M5.7 4h3a1.7 1.7 0 0 1 1.7 1.7v3a1.7 1.7 0 0 1-1.7 1.7h-3A1.7 1.7 0 0 1 4 8.700v-3A1.7 1.7 0 0 1 5.7 4z" +
    "M15.3 4h3a1.7 1.7 0 0 1 1.7 1.7v3a1.7 1.7 0 0 1-1.7 1.7h-3a1.7 1.7 0 0 1-1.7-1.7v-3A1.7 1.7 0 0 1 15.3 4z" +
    "M5.7 13.600h3a1.7 1.7 0 0 1 1.7 1.7v3a1.7 1.7 0 0 1-1.7 1.7h-3A1.7 1.7 0 0 1 4 18.300v-3a1.7 1.7 0 0 1 1.7-1.7z"

/** Jalur ikon dari coba-desain.html, digambar di kotak [kotak] x [kotak] dengan garis [tebal]. */
enum class Ikon(val jalur: String, val ukuran: Float, val tebal: Float, val kotak: Float = 24f, val titik: String? = null) {
    ATAS("m6 14.500 6-6 6 6", 20f, 2.2f),
    BAWAH("m6 9.500 6 6 6-6", 20f, 2.1f),
    KIRI("m14.500 6-6 6 6 6", 22f, 2.2f),
    KANAN("m9.500 6 6 6-6 6", 16f, 2.2f),
    KEMBALI("M20 12H4.5M11 5l-7 7 7 7", 20f, 2.1f),
    PANAH("M4 12h15.5M13 5l7 7-7 7", 20f, 2.2f),
    CENTANG("m4.500 12.800 5 5L19.500 6.500", 20f, 2.4f),
    PENSIL("m4 20 1-4.2L16.2 4.6a1.9 1.9 0 0 1 2.7 0l.5.5a1.9 1.9 0 0 1 0 2.700L8.200 19z", 16f, 2f),
    SERONG("M7 17 17 7M8.500 7H17v8.500", 20f, 2.1f),
    SAMA("M5 9h14M5 15h14", 21f, 2.2f),
    MATA("M2.800 12S6.100 5.800 12 5.800 21.200 12 21.200 12 17.900 18.200 12 18.200 2.800 12 2.800 12zM12 9.100a2.900 2.900 0 1 0 0 5.800 2.900 2.900 0 0 0 0-5.800z", 20f, 2f),
    MATA_TUTUP("M10.600 5.900A9.600 9.600 0 0 1 12 5.800c5.900 0 9.200 6.200 9.200 6.200a17 17 0 0 1-2.500 3.300M6.500 7.500A16 16 0 0 0 2.800 12S6.100 18.200 12 18.200a9.200 9.200 0 0 0 4.600-1.200M9.900 10a2.900 2.900 0 0 0 4.100 4.100M4 4l16 16", 20f, 2f),
    SCAN(KOTAK_SCAN, 23f, 2f, titik = "M14 14h.01M19.600 14h.01M16.800 16.800h.01M14 19.600h.01M19.600 19.600h.01"),
    HAPUS("M9.2 5.500H20a1.600 1.600 0 0 1 1.600 1.600v9.800a1.600 1.600 0 0 1-1.600 1.600H9.200L2.600 12zM11.800 9.400l5.200 5.200m0-5.200-5.200 5.200", 26f, 1.7f),

    // Lambang di daftar Rincian akun.
    LAMBANG_KELUAR("M4 14L14 4M6.500 4H14v7.500", 18f, 1.9f, 18f),
    LAMBANG_MASUK("M14 4L4 14M4 6.500V14h7.500", 18f, 1.9f, 18f),
    LAMBANG_PINDAH("M3 6.500h11M11 3.500l3 3-3 3M15 11.500H4M7 8.500l-3 3 3 3", 18f, 1.9f, 18f),
    LAMBANG_SAMA("M4 6.500h10M4 11.500h10", 18f, 1.9f, 18f),
    ;

    internal val bentuk: Path by lazy(LazyThreadSafetyMode.NONE) { PathParser().parsePathString(jalur).toPath() }
    internal val bentukTitik: Path? by lazy(LazyThreadSafetyMode.NONE) { titik?.let { PathParser().parsePathString(it).toPath() } }
    internal val goresan = Stroke(tebal, cap = StrokeCap.Round, join = StrokeJoin.Round)
}

private val GORES_TITIK = Stroke(2.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)

fun DrawScope.gambarIkon(ikon: Ikon, warna: Color, goresan: Stroke = ikon.goresan) {
    scale(size.width / ikon.kotak, size.height / ikon.kotak, Offset.Zero) {
        drawPath(ikon.bentuk, warna, style = goresan)
        ikon.bentukTitik?.let { drawPath(it, warna, style = GORES_TITIK) }
    }
}

@Composable
fun GambarIkon(ikon: Ikon, modifier: Modifier = Modifier, ukuran: Float = ikon.ukuran, tebal: Float = ikon.tebal, warna: () -> Color) {
    val goresan = if (tebal == ikon.tebal) ikon.goresan else Stroke(tebal, cap = StrokeCap.Round, join = StrokeJoin.Round)
    Spacer(modifier.size(ukuran.dp).drawBehind { gambarIkon(ikon, warna(), goresan) })
}
