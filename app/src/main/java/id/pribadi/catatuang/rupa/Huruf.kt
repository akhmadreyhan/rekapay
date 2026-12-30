package id.pribadi.catatuang.rupa

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import id.pribadi.catatuang.R
import id.pribadi.catatuang.inti.bentukSamar
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

private val keluarga = HashMap<Int, FontFamily>()

/** Inter dengan berat dan opsz tertentu. opsz mengikuti ukuran huruf seperti font-optical-sizing: auto di peramban (batas fontnya 14 sampai 32). */
@OptIn(ExperimentalTextApi::class)
fun inter(berat: Int, ukuran: Float): FontFamily {
    val opsz = ukuran.roundToInt().coerceIn(14, 32)
    return keluarga.getOrPut(berat * 100 + opsz) {
        FontFamily(
            Font(
                R.font.inter,
                weight = FontWeight(berat),
                variationSettings = FontVariation.Settings(FontVariation.weight(berat), FontVariation.Setting("opsz", opsz.toFloat())),
            ),
        )
    }
}

private val TANPA_PAD = PlatformTextStyle(includeFontPadding = false)
private val TENGAH_BARIS = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

/**
 * Gaya tulisan dengan angka dari CSS: [ukuran] dan [tinggi] baris dalam satuan desain, [rapat] letter-spacing dalam em.
 * [angka] memakai lebar tetap (tnum).
 */
fun huruf(ukuran: Float, berat: Int = 400, rapat: Float = 0f, tinggi: Float = 0f, angka: Boolean = false, rata: TextAlign = TextAlign.Unspecified, coret: Boolean = false): TextStyle =
    TextStyle(
        fontSize = ukuran.sp,
        fontWeight = FontWeight(berat),
        fontFamily = inter(berat, ukuran),
        letterSpacing = rapat.em,
        lineHeight = if (tinggi > 0f) tinggi.sp else TextUnit.Unspecified,
        fontFeatureSettings = if (angka) "'tnum' 1, 'calt' 0" else null, // calt menaikkan tanda minus di sebelah angka; di desain tidak
        textAlign = rata,
        textDecoration = if (coret) TextDecoration.LineThrough else null,
        platformStyle = TANPA_PAD,
        lineHeightStyle = TENGAH_BARIS,
    )

/** Perkiraan lebar angka tebal yang dirapatkan, dalam em. Sama dengan em() di nilai.js. Boleh nominal yang disembunyikan. */
fun lebarAngka(teks: String): Float {
    var n = 0f
    for (c in bentukSamar(teks)) n += when (c) { '.' -> .23f; '-' -> .42f; else -> .582f }
    return n
}

/** Ukuran huruf angka besar supaya muat di [lebar], paling besar [maks]. */
fun ukuranAngka(teks: String, lebar: Float, maks: Float): Float = min(maks, floor(lebar / lebarAngka(teks).coerceAtLeast(.1f)))

/** Tulisan satu gaya. Warnanya lambda supaya dibaca di fase gambar. */
@Composable
fun Tulisan(teks: String, gaya: TextStyle, modifier: Modifier = Modifier, baris: Int = 1, warna: () -> Color) {
    BasicText(
        text = teks,
        modifier = modifier,
        style = gaya,
        maxLines = baris,
        softWrap = baris > 1,
        overflow = TextOverflow.Ellipsis,
        color = { warna() },
    )
}
