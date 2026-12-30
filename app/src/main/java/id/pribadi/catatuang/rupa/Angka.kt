package id.pribadi.catatuang.rupa

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.invalidateMeasurement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import id.pribadi.catatuang.inti.SAMAR
import id.pribadi.catatuang.inti.bentukSamar
import id.pribadi.catatuang.inti.sebutSamar
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

// Android membagi letter-spacing ke dua sisi huruf dan membuangnya di ujung tulisan; CSS menaruh semuanya di kanan tiap huruf.
// Huruf yang digambar sendiri-sendiri, dan lebar yang ditengahkan, disamakan dengan cara CSS.
private fun TextLayoutResult.rapatPx(): Float = with(layoutInput.density) { layoutInput.style.letterSpacing.let { if (it.isEm) it.value * layoutInput.style.fontSize.toPx() else 0f } }
private fun TextLayoutResult.kiriHuruf(i: Int): Float = if (i == 0) 0f else getHorizontalPosition(i, true) + rapatPx() / 2
private fun TextLayoutResult.lebarCss(): Float = size.width + rapatPx()

/** Gaya angka besar di gaya.css (.angka-besar). */
fun hurufAngkaBesar(ukuran: Float, tinggi: Float): TextStyle = huruf(ukuran, 700, -.05f, tinggi, angka = true)

/**
 * Nominal yang sedang diketik, di tengah, dengan kursornya (diam, tidak berkedip). Angka lama bergeser memberi tempat, angka baru melompat
 * masuk dari bawah. [teks] sudah bertitik ribuan. Kosong = "0" yang pudar, [SAMAR] = disembunyikan sampai diketik.
 */
@Composable
fun AngkaKetik(teks: String, modifier: Modifier = Modifier, kunci: String? = "nominal", lebar: Float = LEBAR_KANVAS, muat: Float = 352f, maks: Float = 64f, sebutan: String = "") {
    val samar = teks == SAMAR
    val tulis = bentukSamar(teks).ifEmpty { "0" }
    Spacer(
        modifier.width(lebar.dp).height(76.dp).benda(kunci, ukuran = UkuranBenda.TETAP, susul = SUSUL_NOMINAL, skalaAwal = .8f, hanyut = false).semantics { text = AnnotatedString(if (samar) "$sebutan disembunyikan" else if (sebutan.isEmpty()) tulis else "$sebutan $tulis") }
            .then(KetikElement(LocalAdegan.current, LocalWarna.current, rememberTextMeasurer(64), tulis, teks.isEmpty(), samar, ukuranAngka(tulis, muat, maks))),
    )
}

private val SUSUL_NOMINAL = Susul(.3f, .62f)

private data class KetikElement(
    val adegan: Adegan, val warna: Warna, val ukur: TextMeasurer, val teks: String, val kosong: Boolean, val samar: Boolean, val ukuran: Float,
) : ModifierNodeElement<KetikNode>() {
    override fun create() = KetikNode(this)
    override fun update(node: KetikNode) = node.ganti(this)
    override fun InspectorInfo.inspectableProperties() { name = "angkaKetik" }
}

private class Huruf(val c: Char, val pudar: Boolean, val bentuk: TextLayoutResult) {
    val x = Pegas(0f, halus = .1f)
    val y = Pegas(0f, halus = .1f)
    val s = Pegas(1f, halus = .002f)
    val a = Pegas(1f, .13f, 1f, .004f)
    var pergi = -1f

    fun langkah(dt: Float): Boolean {
        x.langkah(dt); y.langkah(dt); s.langkah(dt); a.langkah(dt)
        if (pergi >= 0f) pergi += dt
        return pergi >= 0f || !(x.diam && y.diam && s.diam && a.diam)
    }
}

private const val LAMA_PERGI = .12f

private class KetikNode(private var p: KetikElement) : Modifier.Node(), DrawModifierNode, Bergerak {
    private var isi = ArrayList<Huruf>()
    private val pergi = ArrayList<Huruf>()
    private val kursor = Pegas(0f, .2f, .62f, .1f)
    private val besar = Pegas(1f, .34f, .6f, .001f)
    private var bercak: Bercak? = null
    private var kiriBercak = 0f
    private val tutup = Pegas(if (p.samar) 1f else 0f, Gerak.PUDAR, 1f, .004f)

    fun ganti(baru: KetikElement) {
        val lama = p
        p = baru
        if (lama.samar != baru.samar) {
            // Angka palsunya tidak ikut bergeser jadi angka yang diketik: buramnya memudar, dan yang diketik langsung ada.
            isi.clear(); pergi.clear()
            susun(null, baru, false)
            tutup.ke(if (baru.samar) 1f else 0f)
            if (baru.adegan.hidup) baru.adegan.jam.bangun(this) else tutup.taruh(tutup.t)
        } else if (lama.teks != baru.teks || lama.kosong != baru.kosong || lama.ukuran != baru.ukuran) susun(lama, baru, baru.adegan.hidup)
        invalidateDraw()
    }

    // Satuan px, relatif ke tengah komponen, supaya tidak perlu tahu lebarnya.
    private fun susun(lama: KetikElement?, k: KetikElement, gerak: Boolean) {
        val gaya = hurufAngkaBesar(k.ukuran, 76f)
        val utuh = k.ukur.measure(k.teks, gaya, softWrap = false, maxLines = 1)
        val d = utuh.layoutInput.density.density
        val w = utuh.lebarCss()
        val kiri = -(w + 11 * d) / 2
        if (k.samar) { bercak = k.adegan.bercak(k.ukur, gaya); kiriBercak = kiri }
        val dulu = isi
        val kini = ArrayList<Huruf>(k.teks.length)
        val banding = if (lama == null) 1f else k.ukuran / lama.ukuran
        val z = besar.x / banding
        val pakai = BooleanArray(dulu.size)

        // Angka dicocokkan dari depan; titik dicocokkan dari jumlah angka di depannya, jadi tidak pernah menyeberangi angka.
        val angkaDulu = dulu.indices.filter { dulu[it].c != '.' }
        val angkaKini = k.teks.indices.filter { k.teks[it] != '.' }
        var sama = 0
        while (sama < angkaDulu.size && sama < angkaKini.size && dulu[angkaDulu[sama]].let { it.c == k.teks[angkaKini[sama]] && it.pudar == k.kosong }) sama++
        var urut = 0
        for (i in k.teks.indices) {
            val c = k.teks[i]
            val h = Huruf(c, k.kosong, k.ukur.measure(c.toString(), gaya, softWrap = false, maxLines = 1))
            val x = kiri + utuh.kiriHuruf(i)
            val asal = if (c == '.') {
                val di = angkaKini.count { it < i }
                dulu.indices.firstOrNull { j -> dulu[j].c == '.' && angkaDulu.count { it < j } == di } ?: -1
            } else angkaKini.indexOf(i).let { if (it < sama) angkaDulu[it] else -1 }
            if (asal >= 0) {
                val o = dulu[asal]
                pakai[asal] = true
                h.x.salin(o.x); h.y.salin(o.y); h.s.salin(o.s); h.a.salin(o.a)
                h.x.x = o.x.x * banding // letak yang kelihatan tetap, walaupun ukuran hurufnya berganti
                h.x.ke(x, .3f, .6f); h.y.ke(0f); h.s.ke(1f); h.a.ke(1f)
            } else {
                h.x.taruh(x)
                val titik = c == '.'
                val n = if (titik) .02f else urut++ * .026f
                h.y.x = if (titik) 0f else 34 * d
                h.s.x = if (titik) .2f else .55f
                h.a.x = 0f
                h.y.ke(0f, Gerak.KETIK, Gerak.KETIK_REDAM, n); h.s.ke(1f, .3f, .5f, n); h.a.ke(1f, .13f, 1f, n)
            }
            kini += h
        }
        if (gerak) for (j in dulu.indices) if (!pakai[j]) pergi += dulu[j].also { it.pergi = 0f }
        isi = kini
        besar.x = z
        besar.ke(1f, .34f, .6f)
        kursor.ke(kiri + w + 8 * d, .2f, .62f)
        if (gerak) k.adegan.jam.bangun(this) else {
            for (h in isi) { h.x.taruh(h.x.t); h.y.taruh(0f); h.s.taruh(1f); h.a.taruh(1f) }
            pergi.clear()
            besar.taruh(1f); kursor.taruh(kursor.t)
        }
    }

    override fun onAttach() { if (isi.isEmpty()) susun(null, p, false) }

    override fun langkah(dt: Float): Boolean {
        if (!isAttached) return false
        var sibuk = !(kursor.diam && besar.diam && tutup.diam)
        kursor.langkah(dt); besar.langkah(dt); tutup.langkah(dt)
        for (i in isi.indices) if (isi[i].langkah(dt)) sibuk = true
        var i = pergi.size
        while (--i >= 0) { val h = pergi[i]; h.langkah(dt); if (h.pergi > LAMA_PERGI) pergi.removeAt(i) else sibuk = true }
        invalidateDraw()
        return sibuk
    }

    override fun ContentDrawScope.draw() {
        val warna = p.warna
        val cx = size.width / 2; val cy = size.height / 2
        bercak?.let { gambarBercak(it, cx + kiriBercak, cy - it.tinggi / 2, warna.teks, tutup.x) }
        if (!p.samar) withTransform({ translate(cx, cy); scale(besar.x, besar.x, Offset.Zero) }) {
            for (i in pergi.indices) {
                val h = pergi[i]
                val u = (h.pergi / LAMA_PERGI).coerceIn(0f, 1f)
                huruf(h, warna, if (h.pudar) 0f else 30 * density * u, 1 - .3f * u, 1 - u)
            }
            for (i in isi.indices) huruf(isi[i], warna, 0f, 1f, 1f)
        }
        drawRoundRect(warna.aksen, Offset(cx + kursor.x, cy - 26 * density), Size(3 * density, 52 * density), CornerRadius(1.5f * density))
    }

    private fun DrawScope.huruf(h: Huruf, warna: Warna, turun: Float, kecil: Float, pudar: Float) {
        val a = (h.a.x * pudar).coerceIn(0f, 1f) * if (h.pudar) .74f else 1f
        if (a <= .004f) return
        val b = h.bentuk
        val s = h.s.x * kecil
        val w = b.size.width; val t = b.size.height
        withTransform({ translate(h.x.x, h.y.x + turun - t / 2f); if (s != 1f) scale(s, s, Offset(w / 2f, t / 2f)) }) {
            drawText(b, color = if (h.pudar) warna.redup else warna.teks, alpha = a)
        }
    }
}

/** Sisi yang diam waktu jumlah digitnya berubah. */
enum class RataAngka(internal val u: Float) { KIRI(0f), TENGAH(.5f), KANAN(1f) }

/**
 * Angka yang bergulir waktu nilainya berubah: yang lama naik keluar, yang baru menyusul dari bawah, cuma digit yang berbeda.
 * Dengan [kunci], nilai terakhirnya diingat antarlayar: saldo yang berubah di Transaksi baru bergulir waktu Beranda dibuka.
 * [SAMAR] digambar buram. Waktu disembunyikan atau ditampilkan lagi, keduanya bersilang memudar.
 */
@Composable
fun AngkaGulir(teks: String, gaya: TextStyle, modifier: Modifier = Modifier, kunci: String? = null, rata: RataAngka = RataAngka.TENGAH, tunda: Float = .02f, warna: () -> Color) {
    Spacer(
        modifier.semantics { text = AnnotatedString(sebutSamar(teks)) }
            .then(GulirElement(LocalAdegan.current, rememberTextMeasurer(16), teks, gaya, kunci, rata, tunda, warna)),
    )
}

private data class GulirElement(
    val adegan: Adegan, val ukur: TextMeasurer, val teks: String, val gaya: TextStyle, val kunci: String?, val rata: RataAngka, val tunda: Float, val warna: () -> Color,
) : ModifierNodeElement<GulirNode>() {
    override fun create() = GulirNode(this)
    override fun update(node: GulirNode) = node.ganti(this)
    override fun InspectorInfo.inspectableProperties() { name = "angkaGulir" }
    val samar get() = teks == SAMAR
}

private class Digit(val lama: TextLayoutResult?, val baru: TextLayoutResult?, val x: Float, val geser: Float, tunda: Float) {
    val p = Pegas(0f, .46f, .5f, .002f).ke(1f, .46f, .5f, tunda)
}

private class GulirNode(private var p: GulirElement) : Modifier.Node(), LayoutModifierNode, DrawModifierNode, Bergerak {
    private var bentuk = ukur(p.teks)
    private val digit = ArrayList<Digit>()
    private val geser = Pegas(0f, .34f, .78f, .002f)
    private var naik = 1f
    private var bercak: Bercak? = if (p.samar) p.adegan.bercak(p.ukur, p.gaya) else null
    private val tutup = Pegas(if (p.samar) 1f else 0f, Gerak.PUDAR, 1f, .004f)
    /** Angka yang baru saja disembunyikan, selagi memudar. */
    private var tadi: TextLayoutResult? = null

    private fun ukur(teks: String) = p.ukur.measure(bentukSamar(teks), p.gaya, softWrap = false, maxLines = 1)

    override fun onAttach() {
        tutup.taruh(if (p.samar) 1f else 0f); tadi = null
        val k = p.kunci ?: return
        val dulu = p.adegan.angkaTerakhir.put(k, p.teks)
        if (dulu != null && dulu != p.teks) gulung(dulu, p.teks)
    }

    fun ganti(baru: GulirElement) {
        val lama = p
        p = baru
        if (lama.kunci != baru.kunci || lama.teks != baru.teks) baru.kunci?.let { baru.adegan.angkaTerakhir[it] = baru.teks }
        if (lama.teks != baru.teks || lama.gaya != baru.gaya) {
            val dulu = bentuk
            bentuk = ukur(baru.teks)
            digit.clear()
            if (baru.samar) bercak = baru.adegan.bercak(baru.ukur, baru.gaya)
            if (lama.samar != baru.samar) {
                val gerak = baru.adegan.hidup && baru.adegan.sudahTampil
                tadi = dulu.takeIf { baru.samar && gerak }
                tutup.ke(if (baru.samar) 1f else 0f)
                if (gerak) baru.adegan.jam.bangun(this) else tutup.taruh(tutup.t)
            } else if (lama.teks != baru.teks) gulung(lama.teks, baru.teks)
            invalidateMeasurement()
        }
        invalidateDraw()
    }

    private fun angka(t: String) = t.isNotEmpty() && t.all { it.isDigit() || it == '.' || it == '-' } && t.any { it.isDigit() }
    private fun nilai(t: String) = t.replace(".", "").toLongOrNull() ?: 0

    private fun gulung(dulu: String, kini: String) {
        if (!p.adegan.hidup || !p.adegan.sudahTampil || !angka(dulu) || !angka(kini)) return
        val lama = ukur(dulu)
        val mulai = (bentuk.lebarCss() - lama.lebarCss()) * p.rata.u
        naik = if (nilai(kini) > nilai(dulu)) 1f else -1f
        var urut = 0
        // Dicocokkan dari belakang: satuan dengan satuan.
        for (i in -max(dulu.length, kini.length)..-1) {
            val a = dulu.getOrNull(dulu.length + i); val b = kini.getOrNull(kini.length + i)
            val xa = if (a != null) mulai + lama.kiriHuruf(dulu.length + i) else 0f
            val xb = if (b != null) bentuk.kiriHuruf(kini.length + i) else 0f
            val g = if (a != null && b != null) xa - xb else 0f
            digit += if (a == b) Digit(null, ukur(b.toString()), xb, g, 0f).also { it.p.taruh(1f) }
            else Digit(a?.let { ukur(it.toString()) }, b?.let { ukur(it.toString()) }, if (b != null) xb else xa, g, p.tunda + urut++ * .045f)
        }
        geser.x = 1f; geser.v = 0f
        geser.ke(0f, .34f, .78f, p.tunda)
        p.adegan.jam.bangun(this)
    }

    override fun langkah(dt: Float): Boolean {
        if (!isAttached || digit.isEmpty() && tutup.diam) return false
        var sibuk = false
        if (digit.isNotEmpty()) {
            geser.langkah(dt)
            sibuk = !geser.diam
            for (i in digit.indices) { val q = digit[i].p; q.langkah(dt); if (!q.diam) sibuk = true }
            if (!sibuk) digit.clear()
        }
        tutup.langkah(dt)
        if (tutup.diam) tadi = null else sibuk = true
        invalidateDraw()
        return sibuk
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val isi = measurable.measure(Constraints.fixed(constraints.constrainWidth(bentuk.lebarCss().roundToInt()), constraints.constrainHeight(tinggiBaris().roundToInt())))
        return layout(isi.width, isi.height) { isi.place(0, 0) }
    }

    // Kalau tinggi barisnya lebih pendek dari hurufnya, Compose menambah bantalan di atas dan bawah. Di CSS tidak.
    private fun tinggiBaris(): Float = with(bentuk.layoutInput.density) { p.gaya.lineHeight.let { if (it.isSp) it.toPx() else bentuk.size.height.toFloat() } }

    override fun ContentDrawScope.draw() {
        val w = p.warna()
        val atas = (tinggiBaris() - bentuk.size.height) / 2
        val s = tutup.x.coerceIn(0f, 1f)
        val lebar = bentuk.lebarCss()
        if (s > 0f) bercak?.let { gambarBercak(it, (lebar - it.lebar) * p.rata.u, (tinggiBaris() - it.tinggi) / 2, w, s) }
        if (p.samar) {
            tadi?.let { drawText(it, color = w, topLeft = Offset((lebar - it.lebarCss()) * p.rata.u, (tinggiBaris() - it.size.height) / 2), alpha = 1 - s) }
            return
        }
        if (digit.isEmpty()) { drawText(bentuk, color = w, topLeft = Offset(0f, atas), alpha = if (s > 0f) 1 - s else Float.NaN); return }
        val h = tinggiBaris() * .62f * naik
        for (i in digit.indices) {
            val q = digit[i]
            val u = q.p.x
            val x = q.x + q.geser * geser.x
            if (q.lama == null && abs(u - 1) < .001f) { q.baru?.let { drawText(it, color = w, topLeft = Offset(x, atas)) }; continue }
            q.baru?.let { drawText(it, color = w, topLeft = Offset(x, atas + (1 - u) * h), alpha = (u * 1.5f - .25f).coerceIn(0f, 1f)) }
            q.lama?.let { drawText(it, color = w, topLeft = Offset(x, atas - u * h), alpha = (1 - u * 1.7f).coerceIn(0f, 1f)) }
        }
    }
}
