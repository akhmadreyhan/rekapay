package id.pribadi.catatuang.rupa

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RuntimeShader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.findNearestAncestor
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireDensity
import androidx.compose.ui.platform.InspectorInfo
import kotlin.math.min

/** Lensa kaca: [tebal] bibirnya, [kuat] belokannya, dan [besar] perbesaran di tengahnya. */
@Immutable
data class Lensa(val tebal: Float, val kuat: Float, val besar: Float) {
    companion object {
        val BAWAAN = Lensa(17f, 22f, .08f)
        val TOMBOL_KIRI = Lensa(19f, 25f, .1f)
        val TOMBOL_KIRI_LEBAR = Lensa(13f, 25f, .1f)
        val HASIL = Lensa(17f, 25f, .06f)
        val AJAK = Lensa(13f, 18f, .07f)

        /** Dicari sekali per ubin di nilai.js, supaya garisnya lewat dengan bersih di letaknya. */
        fun ubin(id: String): Lensa = when (id) {
            "bsi" -> Lensa(13f, 25f, .1f)
            "livin" -> Lensa(19f, 25f, .1f)
            "brimo" -> Lensa(13f, 20f, .1f)
            "dana" -> Lensa(13f, 19f, .07f)
            "shopee" -> Lensa(19f, 25f, .07f)
            else -> Lensa(17f, 21f, .07f)
        }
    }
}

/** Satu box-shadow CSS: geser, blur, dan spread dalam satuan desain. */
internal class Bayangan(val dx: Float, val dy: Float, val blur: Float, val sebar: Float)

// Satu untuk semua bayangan, seperti kuas kaca di Air: tiap gambar menangkap nilainya saat itu.
private val shaderBayang by lazy(LazyThreadSafetyMode.NONE) { RuntimeShader(SHADER_BAYANG) }
private val kuasBayang by lazy(LazyThreadSafetyMode.NONE) { Paint().apply { shader = shaderBayang } }

internal fun Canvas.gambarBayangan(b: Bayangan, warna: Color, cx: Float, cy: Float, w: Float, h: Float, sudut: Float, skala: Float) {
    val lx = (w / 2 + b.sebar) * skala; val ly = (h / 2 + b.sebar) * skala
    if (lx <= 0f || ly <= 0f || warna.alpha == 0f) return
    val x = cx + b.dx * skala; val y = cy + b.dy * skala
    val sigma = b.blur * skala / 2
    val s = shaderBayang
    s.setFloatUniform("kotak", lx, ly, min(((sudut + b.sebar) * skala).coerceAtLeast(0f), min(lx, ly)), sigma)
    s.setFloatUniform("letak", x, y, cx, cy)
    s.setFloatUniform("benda", w / 2 * skala, h / 2 * skala, sudut * skala)
    s.setColorUniform("warna", warna.toArgb())
    drawRect(x - lx - 3 * sigma, y - ly - 3 * sigma, x + lx + 3 * sigma, y + ly + 3 * sigma, kuasBayang)
}

private val KACA_DEKAT = Bayangan(0f, 1f, 2f, 0f)
private val KACA_JAUH = Bayangan(0f, 10f, 22f, -4f)

/**
 * Permukaan kaca di atas air. Yang kelihatan di dalamnya dihitung dari medan air yang sama, dibaca dari titik yang sudah dibelokkan
 * lensa. Letak, ukuran, dan regangannya dibaca waktu menggambar dari [benda] terdekat, jadi tetap cocok selagi bergerak.
 * Pakai bersama `benda(ukuran = UkuranBenda.BENTUK)`. [kilap] di bawah 1 untuk tombol mati.
 */
@Composable
fun Modifier.kaca(sudut: Float = 30f, lensa: Lensa = Lensa.BAWAAN, kilap: Float = 1f, bayangan: Boolean = true): Modifier =
    this then KacaElement(LocalAdegan.current, LocalWarna.current, sudut, lensa, kilap, bayangan)

internal data class KacaElement(
    val adegan: Adegan, val warna: Warna, val sudut: Float, val lensa: Lensa, val kilap: Float, val bayangan: Boolean,
) : ModifierNodeElement<KacaNode>() {
    override fun create() = KacaNode(this)
    override fun update(node: KacaNode) { node.p = this; node.invalidateDraw() }
    override fun InspectorInfo.inspectableProperties() { name = "kaca" }
}

/** Yang digambar seukuran benda yang sedang kelihatan. */
internal abstract class PermukaanNode : Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode {
    protected var induk: BendaNode? = null
    private var kx = 0f
    private var ky = 0f
    protected abstract val adegan: Adegan

    override fun onAttach() {
        induk = findNearestAncestor(BendaNode.KUNCI) as BendaNode?
        induk?.penggambar = this
    }

    override fun onDetach() {
        if (induk?.penggambar === this) induk?.penggambar = null
        induk = null
    }

    fun gambarLagi() { if (isAttached) invalidateDraw() }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        if (induk != null) return
        val akar = adegan.koordinat ?: return
        val d = requireDensity().density
        val o = akar.localPositionOf(coordinates, Offset.Zero)
        val x = o.x / d + coordinates.size.width / d / 2; val y = o.y / d + coordinates.size.height / d / 2
        if (x != kx || y != ky) { kx = x; ky = y; invalidateDraw() }
    }

    final override fun ContentDrawScope.draw() {
        val b = induk?.benda
        val d = density
        val bentuk = b != null && b.ukuran == UkuranBenda.BENTUK
        val w = if (bentuk) b.lebarKini else size.width / d
        val h = if (bentuk) b.tinggiKini else size.height / d
        if (w > .5f && h > .5f) drawIntoCanvas {
            gambar(it.nativeCanvas, size.width / 2, size.height / 2, w, h, b?.tengahX ?: kx, b?.tengahY ?: ky, b?.tekan?.x ?: 1f, d)
        }
        drawContent()
    }

    /** ([gx], [gy]) tengahnya di gambar (px); ([lx], [ly]) tengahnya di layar (satuan); [lapis] = skala lapisannya. */
    abstract fun gambar(k: Canvas, gx: Float, gy: Float, w: Float, h: Float, lx: Float, ly: Float, lapis: Float, d: Float)
}

internal class KacaNode(var p: KacaElement) : PermukaanNode() {
    override val adegan: Adegan get() = p.adegan
    override fun gambar(k: Canvas, gx: Float, gy: Float, w: Float, h: Float, lx: Float, ly: Float, lapis: Float, d: Float) {
        val a = p.adegan.air
        a.bacaMedan()
        // Cuma kaca di dekat permukaan yang perlu tahu di mana airnya habis.
        if (ly - h < a.atas.x + 60) a.bacaTepi()
        val warna = p.warna
        val sudut = min(p.sudut, min(w, h) / 2)
        if (p.bayangan) {
            k.gambarBayangan(KACA_JAUH, warna.bayangKaca, gx, gy, w, h, sudut, d)
            k.gambarBayangan(KACA_DEKAT, warna.bayangKaca, gx, gy, w, h, sudut, d)
        }
        a.gambarKaca(k, warna, d, gx, gy, lx, ly, w, h, sudut, lapis, p.lensa, p.kilap)
    }
}

/** Bayangan di bawah permukaan yang tidak tembus. */
enum class BayanganAlas { TIDAK_ADA, KERTAS, UTAMA, PILIHAN, HAPUS, KARTU }

private val KERTAS_DEKAT = Bayangan(0f, 1f, 1f, 0f)
private val KERTAS_JAUH = Bayangan(0f, 10f, 28f, 0f)
private val KERTAS_JAUH_GELAP = Bayangan(0f, 12f, 28f, 0f)
private val BAYANG_UTAMA = Bayangan(0f, 10f, 24f, -4f)
private val BAYANG_PILIHAN = Bayangan(0f, 6f, 16f, -4f)
private val BAYANG_HAPUS = Bayangan(0f, 8f, 20f, -6f)
private val BAYANG_KARTU = Bayangan(0f, -5f, 14f, -8f)
private val WarnaBayangKartu = Color(10 / 255f, 16 / 255f, 70 / 255f, .36f)

/** Permukaan rata bersudut bulat. Dengan `benda(ukuran = UkuranBenda.BENTUK)` sudutnya tetap bulat selama ukurannya berubah. */
@Composable
fun Modifier.alas(sudut: Float, bayangan: BayanganAlas = BayanganAlas.KERTAS, tepi: (() -> Color)? = null, warna: () -> Color): Modifier =
    this then AlasElement(LocalAdegan.current, LocalWarna.current, sudut, bayangan, tepi, warna)

private data class AlasElement(
    val adegan: Adegan, val palet: Warna, val sudut: Float, val bayangan: BayanganAlas, val tepi: (() -> Color)?, val warna: () -> Color,
) : ModifierNodeElement<AlasNode>() {
    override fun create() = AlasNode(this)
    override fun update(node: AlasNode) { node.p = this; node.invalidateDraw() }
    override fun InspectorInfo.inspectableProperties() { name = "alas" }
}

private class AlasNode(var p: AlasElement) : PermukaanNode() {
    override val adegan: Adegan get() = p.adegan
    private val cat = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun gambar(k: Canvas, gx: Float, gy: Float, w: Float, h: Float, lx: Float, ly: Float, lapis: Float, d: Float) {
        val sudut = min(p.sudut, min(w, h) / 2)
        val c = p.palet
        val gelap = c.palet.gelap
        when (p.bayangan) {
            BayanganAlas.TIDAK_ADA -> Unit
            BayanganAlas.KERTAS -> if (gelap) k.gambarBayangan(KERTAS_JAUH_GELAP, c.bayangJauh, gx, gy, w, h, sudut, d) else {
                k.gambarBayangan(KERTAS_JAUH, c.bayangJauh, gx, gy, w, h, sudut, d)
                k.gambarBayangan(KERTAS_DEKAT, c.bayangDekat, gx, gy, w, h, sudut, d)
            }
            BayanganAlas.UTAMA -> k.gambarBayangan(BAYANG_UTAMA, c.bayangKaca, gx, gy, w, h, sudut, d)
            BayanganAlas.PILIHAN -> k.gambarBayangan(BAYANG_PILIHAN, c.bayangKaca, gx, gy, w, h, sudut, d)
            BayanganAlas.HAPUS -> k.gambarBayangan(BAYANG_HAPUS, MerahHapusBayang, gx, gy, w, h, sudut, d)
            BayanganAlas.KARTU -> k.gambarBayangan(BAYANG_KARTU, WarnaBayangKartu, gx, gy, w, h, sudut, d)
        }
        val x = w * d / 2; val y = h * d / 2; val r = sudut * d
        cat.style = Paint.Style.FILL
        cat.color = p.warna().toArgb()
        k.drawRoundRect(gx - x, gy - y, gx + x, gy + y, r, r, cat)
        if (gelap && p.bayangan == BayanganAlas.KERTAS) {
            // inset 0 1px 0: garis terang setinggi satu satuan di sisi atasnya
            val simpan = k.save()
            k.clipRect(gx - x, gy - y, gx + x, gy - y + r + d)
            cat.color = c.bayangDekat.toArgb()
            k.clipOutRoundRect(gx - x, gy - y + d, gx + x, gy + y + d, r)
            k.drawRoundRect(gx - x, gy - y, gx + x, gy + y, r, r, cat)
            k.restoreToCount(simpan)
        }
        p.tepi?.let {
            val t = 1.2f * d
            cat.style = Paint.Style.STROKE
            cat.strokeWidth = t
            cat.color = it().toArgb()
            k.drawRoundRect(gx - x + t / 2, gy - y + t / 2, gx + x - t / 2, gy + y - t / 2, r - t / 2, r - t / 2, cat)
        }
    }

    private val jalur = android.graphics.Path()
    private fun Canvas.clipOutRoundRect(l: Float, t: Float, r: Float, b: Float, s: Float) {
        jalur.rewind()
        jalur.addRoundRect(l, t, r, b, s, s, android.graphics.Path.Direction.CW)
        clipOutPath(jalur)
    }
}

/** Badan kartu akun: warnanya terus ke bawah setinggi [tinggi] walaupun yang bisa ditekan cuma bagian atasnya. */
internal fun Modifier.badanKartu(warna: Color, tinggi: () -> Float): Modifier = drawBehind {
    val d = density
    val w = size.width / d
    val h = tinggi()
    drawIntoCanvas { it.nativeCanvas.gambarBayangan(BAYANG_KARTU, WarnaBayangKartu, size.width / 2, h * d / 2, w, h, 26f, d) }
    drawRoundRect(warna, size = Size(size.width, h * d), cornerRadius = CornerRadius(26 * d))
}

/** Memudarkan tanpa membaca nilainya di komposisi. */
internal fun Modifier.pudarLapis(a: () -> Float): Modifier = graphicsLayer { alpha = a(); compositingStrategy = CompositingStrategy.ModulateAlpha }
