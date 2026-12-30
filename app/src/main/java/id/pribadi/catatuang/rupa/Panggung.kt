package id.pribadi.catatuang.rupa

import android.os.SystemClock
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.FrameRateCategory
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.TraversableNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.preferredFrameRate
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import kotlin.math.min

/** Letak air di satu layar, satuan desain yang sudah digeser [Ukur]. Pusat (266, 853) di Beranda, Bayar, Transaksi; (206, 853) di yang lain. */
@Immutable
data class LetakAir(val atas: Float, val pusatX: Float = 266f, val pusatY: Float = 853f, val jangkau: Float = 1200f)

fun Ukur.air(atasDesain: Float, pusatX: Float = 266f, pusatY: Float = 853f, jangkau: Float = 1200f) =
    LetakAir(bawah(atasDesain), pusatX, bawah(pusatY), jangkau)

/** Ukuran huruf besar di pengaturan HP belum dirancang, jadi dibatasi di ukuran desain supaya nominal tidak terpotong. */
private const val HURUF_MAKS = 1f

/**
 * Alas semua layar: latar, cahaya, benda di belakang air ([dek]: kartu akun), lembaran air, lalu isi layar.
 * Di dalamnya 1.dp = 1 satuan desain dan layarnya selalu selebar 412.
 *
 * Kalau [layar] berganti, isi lama langsung dibuang (tidak bisa ditekan lagi) dan gambarnya memudar .15 detik. Benda berkunci sama
 * menyusul ke tempat barunya, lihat [benda]. [padaGanti] mengirim gelombangnya; bawaannya gelombang maju dari tombol yang ditekan.
 */
@Composable
fun Panggung(
    layar: Any,
    letakAir: LetakAir,
    modifier: Modifier = Modifier,
    ukur: Ukur = ingatUkur(),
    gelap: Boolean = isSystemInDarkTheme(),
    batal: Boolean = false,
    adegan: Adegan = ingatAdegan(),
    padaGanti: Adegan.(dari: Any, ke: Any) -> Unit = { _, _ -> gelombangPindah(maju = true) },
    dek: @Composable BoxScope.() -> Unit = {},
    isi: @Composable BoxScope.() -> Unit,
) {
    val warna = ingatWarna(gelap, batal, adegan.jam)
    val rapatHp = LocalDensity.current
    val rapat = remember(rapatHp, ukur) { Density(rapatHp.density * ukur.skala, min(rapatHp.fontScale, HURUF_MAKS)) }
    LaunchedEffect(adegan) {
        withFrameNanos {} // tampilan pertama langsung di tempat; yang datang sesudahnya bergerak
        adegan.sudahTampil = true
        adegan.jam.jalan()
    }
    val ingat = remember { arrayOf(layar) }
    val jendela = LocalActivity.current?.window
    val tampilan = LocalView.current
    // Dibaca di sini supaya ikon bilahnya dihitung lagi tepat waktu airnya lewat, bukan waktu airnya baru berangkat.
    remember(adegan, ukur) {
        derivedStateOf { adegan.air.bacaTepi(); (if (adegan.air.atas.x < ukur.tinggi) 1 else 0) + if (adegan.air.atas.x <= ukur.bilahAtas) 2 else 0 }
    }.value
    SideEffect {
        val dulu = ingat[0]
        ingat[0] = layar
        adegan.tampilan = tampilan
        adegan.air.tinggiLayar = ukur.tinggi
        adegan.air.atur(letakAir.atas, letakAir.pusatX, letakAir.pusatY, letakAir.jangkau)
        if (dulu != layar && adegan.hidup && adegan.sudahTampil) adegan.padaGanti(dulu, layar)
        // Ikon bilah navigasi ada di atas air, ikon bilah status di atas latar. Di mode gelap airnya yang terang.
        if (jendela != null) WindowCompat.getInsetsController(jendela, jendela.decorView).run {
            val y = adegan.air.atas.x
            isAppearanceLightNavigationBars = if (y < ukur.tinggi) gelap else !gelap
            isAppearanceLightStatusBars = if (y <= ukur.bilahAtas) gelap else !gelap
        }
    }
    CompositionLocalProvider(
        LocalAdegan provides adegan, LocalWarna provides warna, LocalUkur provides ukur, LocalDensity provides rapat,
    ) {
        Box(
            modifier.fillMaxSize().preferredFrameRate(FrameRateCategory.High).onPlaced { adegan.koordinat = it }
                .then(JariElement(adegan)).drawBehind { drawRect(warna.latar) },
        ) {
            Cahaya(adegan.air, warna)
            Box(Modifier.fillMaxSize()) { dek() }
            Spacer(
                Modifier.fillMaxSize().graphicsLayer().drawBehind {
                    adegan.air.bacaTepi(); adegan.air.bacaMedan()
                    drawIntoCanvas { adegan.air.gambarLembar(it.nativeCanvas, warna, density) }
                },
            )
            key(layar) { Box(Modifier.fillMaxSize().graphicsLayer().then(LayarElement(adegan))) { isi() } }
            Spacer(Modifier.fillMaxSize().graphicsLayer().then(SisaElement(adegan)))
        }
    }
}

/** Gelombang pindah layar dari tombol yang baru ditekan. Kalau tombolnya di atas air, dari tengah lembaran. */
fun Adegan.gelombangPindah(maju: Boolean) {
    val diAir = SystemClock.uptimeMillis() - sumberPada < 700 && sumberY > air.atas.x
    air.pindahLayar(if (diAir) sumberX else 206f, if (diAir) sumberY else 0f, maju)
}

/** Terang di atas permukaan. Ikut naik turun bersama lembarannya, dan tidak digambar di bawahnya. */
@Composable
private fun Cahaya(air: Air, warna: Warna) {
    Spacer(
        Modifier.fillMaxSize().graphicsLayer().then(
            remember(air, warna) {
                Modifier.drawCahaya(air, warna)
            },
        ),
    )
}

private fun Modifier.drawCahaya(air: Air, warna: Warna): Modifier {
    var kuas: Brush? = null
    var untuk = androidx.compose.ui.graphics.Color.Unspecified
    return drawBehind {
        air.bacaTepi()
        val w = warna.cahaya
        val d = density
        val b = kuas.takeIf { untuk == w } ?: Brush.radialGradient(
            0f to w.copy(alpha = .62f), .3f to w.copy(alpha = .5f), .58f to w.copy(alpha = .24f), .82f to w.copy(alpha = .07f), 1f to w.copy(alpha = 0f),
            center = Offset.Zero, radius = 296 * d,
        ).also { kuas = it; untuk = w }
        val y = air.atas.x * d
        clipRect(bottom = y + 20 * d) {
            translate(206 * d, y) {
                scale(1f, 330f / 296, Offset.Zero) { drawRect(b, Offset(-296 * d, -296 * d), Size(592 * d, 330 * d), alpha = warna.kuatCahaya) }
            }
        }
    }
}

// ---- satu layar: gambarnya disimpan supaya bisa memudar sesudah isinya dibuang

internal const val KUNCI_LAYAR = "id.pribadi.catatuang.rupa.layar"

private data class LayarElement(val adegan: Adegan) : ModifierNodeElement<LayarNode>() {
    override fun create() = LayarNode(adegan)
    override fun update(node: LayarNode) = Unit
    override fun InspectorInfo.inspectableProperties() { name = "layar" }
}

internal class LayarNode(private val adegan: Adegan) : Modifier.Node(), DrawModifierNode, TraversableNode {
    override val traverseKey: Any get() = KUNCI_LAYAR
    private var lapisan: GraphicsLayer? = null
    private var pabrik: GraphicsContext? = null

    /** true sampai layarnya pertama kali digambar: benda yang muncul ikut giliran gelombangnya. */
    var baru = false
        private set
    var pergi = false
        private set

    override fun onAttach() {
        pergi = false
        baru = adegan.sudahTampil
        pabrik = requireGraphicsContext().also { lapisan = it.createGraphicsLayer() }
    }

    override fun onDetach() {
        pergi = true
        val l = lapisan ?: return
        val g = pabrik ?: return
        lapisan = null
        adegan.gantiLayarPada = SystemClock.uptimeMillis()
        val s = adegan.lapis
        if (s != null && adegan.hidup && adegan.sudahTampil) s.titipLayar(l, g) else g.releaseGraphicsLayer(l)
    }

    override fun ContentDrawScope.draw() {
        baru = false
        val l = lapisan ?: return drawContent()
        l.record { this@draw.drawContent() }
        drawLayer(l)
    }
}

private data class SisaElement(val adegan: Adegan) : ModifierNodeElement<SisaNode>() {
    override fun create() = SisaNode(adegan)
    override fun update(node: SisaNode) = Unit
    override fun InspectorInfo.inspectableProperties() { name = "sisa" }
}

private const val LAMA_LAYAR = .15f
private const val LAMA_BENDA = .13f

/** Sisa layar lama dan benda yang baru hilang, memudar cepat di atas layar baru. */
internal class SisaNode(private val adegan: Adegan) : Modifier.Node(), DrawModifierNode {
    private class Titipan(val lapisan: GraphicsLayer, val pabrik: GraphicsContext, val layar: LayarNode?, val benda: Benda, val x: Float, val y: Float) {
        var umur = 0f
        var tersembunyi = false
    }

    private val titipan = ArrayList<Titipan>()
    private var layar: GraphicsLayer? = null
    private var pabrik: GraphicsContext? = null
    private var umur = 0f

    override fun onAttach() { adegan.lapis = this }

    override fun onDetach() {
        adegan.lapis = null
        kosongkan()
    }

    private fun buangLayar() {
        layar?.let { pabrik?.releaseGraphicsLayer(it) }
        layar = null
    }

    fun kosongkan() {
        buangLayar()
        titipan.forEach { it.pabrik.releaseGraphicsLayer(it.lapisan) }
        titipan.clear()
        if (isAttached) invalidateDraw()
    }

    fun titipLayar(l: GraphicsLayer, g: GraphicsContext) {
        buangLayar()
        layar = l; pabrik = g; umur = 0f
        bangun()
    }

    fun titip(n: BendaNode, l: GraphicsLayer, g: GraphicsContext) {
        val b = n.benda
        titipan += Titipan(l, g, n.layar, b, b.cx - b.w / 2, b.cy - b.h / 2)
        // Benda yang sudah diambil pemilik lain tidak boleh kelihatan kembar.
        if (b.pemilik != null) titipan.last().sembunyi()
        bangun()
    }

    private fun Titipan.sembunyi() { tersembunyi = true; lapisan.alpha = 0f }

    /** Bendanya dilanjutkan layar baru, jadi yang di sisa layar lama tidak digambar lagi. */
    fun sembunyikan(b: Benda) {
        for (t in titipan) if (t.benda === b && !t.tersembunyi) t.sembunyi()
    }

    private fun bangun() {
        if (isAttached) invalidateDraw()
        adegan.jam.bangun(adegan)
    }

    fun langkah(dt: Float): Boolean {
        if (layar == null && titipan.isEmpty()) return false
        umur += dt
        if (layar != null && umur >= LAMA_LAYAR) buangLayar()
        var i = titipan.size
        while (--i >= 0) {
            val t = titipan[i]
            t.umur += dt
            if (t.umur >= LAMA_LAYAR) { t.pabrik.releaseGraphicsLayer(t.lapisan); titipan.removeAt(i) }
        }
        if (isAttached) invalidateDraw()
        return layar != null || titipan.size > 0
    }

    override fun ContentDrawScope.draw() {
        layar?.let { l ->
            val u = min(1f, umur / LAMA_LAYAR)
            l.alpha = 1 - keluar(u)
            l.scaleX = 1 - .03f * u; l.scaleY = l.scaleX
            drawLayer(l)
        }
        for (i in titipan.indices) {
            val t = titipan[i]
            if (t.tersembunyi || t.layar?.pergi == true) continue
            val u = min(1f, t.umur / LAMA_BENDA)
            t.lapisan.alpha = 1 - keluar(u)
            translate(t.x * density, t.y * density) { drawLayer(t.lapisan) }
        }
        drawContent()
    }

    private fun keluar(u: Float) = 1 - (1 - u) * (1 - u)
}
