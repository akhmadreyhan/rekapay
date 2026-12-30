package id.pribadi.catatuang.rupa

import android.os.Build
import android.os.SystemClock
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.TraversableNode
import androidx.compose.ui.node.findNearestAncestor
import androidx.compose.ui.node.invalidatePlacement
import androidx.compose.ui.node.requireDensity
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

// Benda berpindah antarlayar.
//
// SharedTransitionLayout tidak dipakai: di sana semua benda diukur ulang tiap bingkai (puluhan benda di 120 Hz), tidak ada jeda per benda
// dan tidak bisa didorong gelombang, dan layar lama tetap hidup selama berpindah, padahal tombolnya tidak boleh kena ketukan kedua.
// Di sini tata letak selalu langsung di keadaan akhir; yang bergerak cuma lapisan gambarnya, dari letak terakhir yang KELIHATAN.
// Selama bergerak tidak ada komposisi, pengukuran, atau perekaman ulang gambar; yang berubah cuma sifat lapisannya.

/** Cara muncul benda yang kuncinya belum ada di layar lama. */
enum class Masuk { DIAM, BAWAH, ATAS, SKALA, KABUR, GANTUNG }

/** Apa yang terjadi dengan ukurannya selama berpindah. */
enum class UkuranBenda {
    /** Cuma letaknya yang bergerak. */
    TETAP,

    /** Diperbesar atau diperkecil utuh. Untuk tulisan dan titik warna. */
    SKALA,

    /** Digambar seukuran yang sedang kelihatan, jadi sudut tetap bulat dan tepi tetap tipis. Untuk [alas] dan [kaca]. */
    BENTUK,
}

/** Bagian kaca yang ditumpangi: jarak ke sisi itu selalu sama selama kacanya melar. */
enum class Sisi(internal val fx: Float, internal val fy: Float) {
    TENGAH(0f, 0f), KIRI_ATAS(-1f, -1f), KANAN_ATAS(1f, -1f), KIRI_BAWAH(-1f, 1f), KANAN_BAWAH(1f, 1f), KIRI(-1f, 0f), KANAN(1f, 0f)
}

/** Pegas khusus untuk satu perpindahan. [redam] NaN = dihitung dari jaraknya, lihat [kenyal], atau dari [goyang] = sejauh apa lewatnya. */
@Immutable
data class Susul(val respon: Float = Gerak.PINDAH, val redam: Float = Float.NaN, val tunda: Float = 0f, val goyang: Float = Float.NaN)

/** Susulan kartu ke-[i] dari enam: yang menyelam berangkat dari yang paling dekat air, yang naik terbuka seperti kipas. */
fun susulKartuTurun(i: Int, banyak: Int = 6) = Susul(Gerak.KARTU_TURUN, Gerak.KARTU_TURUN_REDAM, (banyak - 1 - i) * Gerak.KARTU_TURUN_JEDA)

/** Goyangnya dari gerak.js, bukan 16 + 4% jarak seperti di tabel: dengan angka tabel kartu teratasnya menabrak jumlah saldo waktu ada yang Menunggu. */
fun susulKartuNaik(i: Int) = Susul(Gerak.KARTU_NAIK, tunda = .02f + i * Gerak.KARTU_NAIK_JEDA, goyang = 17 - i * 1.6f)

/** Satu benda yang bertahan antarlayar. Letaknya dalam satuan desain dari kiri atas [Panggung]. */
@Stable
class Benda internal constructor(kunci: String?) {
    var kunci: String? = kunci
        internal set
    internal var cx = 0f
    internal var cy = 0f
    internal var w = 0f
    internal var h = 0f
    internal var ada = false

    internal val x = Pegas(0f, halus = .1f)
    internal val y = Pegas(0f, halus = .1f)
    internal val lebar = Pegas(1f, halus = .0006f)
    internal val tinggi = Pegas(1f, halus = .0006f)
    internal val tekan = Pegas(1f, halus = .0006f)
    internal val pudar = Pegas(1f, .2f, 1f, .004f)
    internal val putar = Pegas(0f, .62f, .3f, .02f)

    internal var induk: Benda? = null
    internal var sisi = Sisi.TENGAH
    internal var ukuran = UkuranBenda.SKALA
    internal var lentur = 0f
    internal var huruf = 0f
    internal var pemilik: BendaNode? = null
    internal var lepasPada = 0L
    internal var aktif = false

    /** Ketinggian yang harus dilewati tumpukan kartu dulu sebelum benda ini muncul. NaN = tidak menunggu. */
    internal var tungguDek = Float.NaN

    // Tengahnya yang terakhir digambar. Dicatat sendiri, karena waktu benda ini dipindah kacanya mungkin sudah lebih dulu dipindah.
    internal var akhirX = 0f
    internal var akhirY = 0f

    /** Yang ikut bergerak kalau benda ini bergerak. */
    internal val penumpang = ArrayList<BendaNode>()

    // Yang lebar menipis paling banyak kira-kira 10 tiap sisi, supaya tepinya tidak melewati tulisannya.
    private val melesat: Float get() = if (lentur == 0f) 0f else min(.2f, hypot(x.v, y.v) / 6500) * min(lentur, 120 / max(1f, w))
    private val datar: Float get() { val q = x.v * x.v + y.v * y.v; return if (q == 0f) 0f else x.v * x.v / q }

    // Yang melesat memanjang searah geraknya dan menipis di sisi lain, seperti tetes air.
    internal val regangX: Float get() { val k = melesat; return if (k < .001f) 1f else 1 + k * (1.8f * datar - .8f) }
    internal val regangY: Float get() { val k = melesat; return if (k < .001f) 1f else 1 + k * (1 - 1.8f * datar) }

    val lebarKini: Float get() = w * lebar.x * regangX
    val tinggiKini: Float get() = h * tinggi.x * regangY
    val tengahX: Float get() = cx + geserX
    val tengahY: Float get() = cy + geserY

    internal val geserX: Float get() { val k = induk; return if (k == null) x.x else x.x + k.x.x + sisi.fx * (k.w * k.lebar.x * k.tekan.x - k.w) / 2 }
    internal val geserY: Float get() { val k = induk; return if (k == null) y.x else y.x + k.y.x + sisi.fy * (k.h * k.tinggi.x * k.tekan.x - k.h) / 2 }

    internal val diam: Boolean get() = x.diam && y.diam && lebar.diam && tinggi.diam && tekan.diam && pudar.diam && putar.diam

    internal fun langkah(dt: Float): Boolean {
        val melar = !(lebar.diam && tinggi.diam) || lentur > 0f
        val bergerak = !(x.diam && y.diam && tekan.diam)
        x.langkah(dt); y.langkah(dt); lebar.langkah(dt); tinggi.langkah(dt); tekan.langkah(dt); pudar.langkah(dt); putar.langkah(dt)
        pemilik?.terapkan()
        for (i in 0 until penumpang.size) penumpang[i].terapkan()
        // Permukaannya digambar ulang cuma kalau bentuknya berubah. Kaca juga kalau letaknya berubah, karena isinya ikut letak.
        val p = pemilik?.penggambar
        if (p != null && (melar || bergerak && p is KacaNode)) p.gambarLagi()
        return !diam
    }

    /** Menunda semua yang belum berangkat paling sedikit [detik]. */
    internal fun tahan(detik: Float) {
        for (i in 0..5) {
            val p = when (i) { 0 -> x; 1 -> y; 2 -> lebar; 3 -> tinggi; 4 -> tekan; else -> pudar }
            if (!p.diam) p.tunda = max(p.tunda, detik)
        }
    }

    internal fun tenang() {
        x.taruh(0f); y.taruh(0f); lebar.taruh(1f); tinggi.taruh(1f); tekan.taruh(1f); pudar.taruh(1f); putar.taruh(0f)
    }

    // Isian yang tidak berubah selama benda ini hidup di satu tempat.
    internal fun atur(p: ParamBenda) {
        ukuran = p.ukuran; lentur = p.lentur; sisi = p.sisi
    }

    /** Letak jadinya berganti: berangkat dari yang sedang kelihatan, dengan kecepatan yang sedang berjalan. */
    internal fun pindah(cx: Float, cy: Float, w: Float, h: Float, induk: Benda?, p: ParamBenda) {
        val lamaX = akhirX; val lamaY = akhirY; val lamaW = this.w * lebar.x; val lamaH = this.h * tinggi.x
        val lamaVx = x.v + (this.induk?.x?.v ?: 0f); val lamaVy = y.v + (this.induk?.y?.v ?: 0f)
        val vw = lebar.v * this.w; val vh = tinggi.v * this.h
        val bergeser = abs(this.cx - cx) + abs(this.cy - cy) > .5f || this.induk !== induk
        val hurufLama = huruf
        this.cx = cx; this.cy = cy; this.w = w; this.h = h; this.induk = induk
        atur(p)
        if (!bergeser && abs(lamaW - w) + abs(lamaH - h) < .5f && x.diam && y.diam && lebar.diam && tinggi.diam) { huruf = p.huruf; return }

        // Ukuran waktu berangkat dulu, karena menentukan tepi mana yang dibandingkan.
        when {
            p.ukuran == UkuranBenda.TETAP || w <= 0f || h <= 0f -> { lebar.taruh(1f); tinggi.taruh(1f) }
            p.huruf > 0f && hurufLama > 0f -> { // tulisan membesar menurut ukuran hurufnya, bukan kotaknya
                lebar.x = hurufLama * lebar.x / p.huruf; tinggi.x = lebar.x
            }
            else -> { lebar.x = lamaW / w; tinggi.x = lamaH / h; lebar.v = vw / w; tinggi.v = vh / h }
        }
        x.x = 0f; y.x = 0f
        x.x = tepiDiam(lamaX - tengahX, (lamaW - w * lebar.x) / 2)
        y.x = tepiDiam(lamaY - tengahY, (lamaH - h * tinggi.x) / 2)
        x.v = lamaVx - (induk?.x?.v ?: 0f); y.v = lamaVy - (induk?.y?.v ?: 0f)
        val jarak = hypot(x.x, y.x)
        val s = p.susul
        val respon = if (induk != null) .4f else s.respon
        var rx = if (!s.redam.isNaN()) s.redam else if (!s.goyang.isNaN()) redamDari(s.goyang / max(1f, jarak)) else if (induk != null) .88f else if (p.huruf > 0f) kenyalTulisan(jarak) else kenyal(jarak)
        var ry = rx
        if (p.ukuran != UkuranBenda.TETAP) {
            if (p.huruf > 0f && hurufLama > 0f) {
                val r = max(.6f, rx)
                lebar.ke(1f, respon, r, s.tunda); tinggi.ke(1f, respon, r, s.tunda)
            } else {
                // Letak dan ukuran memakai redaman yang sama, supaya sisi yang diam tetap diam.
                if (s.redam.isNaN()) {
                    if (abs(lamaW - w) > .5f) rx = max(max(rx, kenyalUkuran(lamaW - w, w)), p.redamUkuran)
                    if (abs(lamaH - h) > .5f) ry = max(max(ry, kenyalUkuran(lamaH - h, h)), p.redamUkuran)
                }
                lebar.ke(1f, respon, rx, s.tunda); tinggi.ke(1f, respon, ry, s.tunda)
            }
        }
        huruf = p.huruf
        x.ke(0f, respon, rx, s.tunda); y.ke(0f, respon, ry, s.tunda)
        if (pudar.t != 1f || !pudar.diam) pudar.ke(1f, Gerak.PUDAR, 1f)
    }

    // Isinya berganti di tempat: yang dihitung geseran tepi yang paling diam (kiri, tengah, atau kanan), jadi tulisan rata kiri tidak ikut bergeser.
    private fun tepiDiam(tengah: Float, beda: Float): Float {
        val a = tengah - beda; val b = tengah + beda
        return if (abs(tengah) <= abs(a) && abs(tengah) <= abs(b)) tengah else if (abs(a) <= abs(b)) a else b
    }
}

@Immutable
internal data class ParamBenda(
    val kunci: String?,
    val masuk: Masuk,
    val ukuran: UkuranBenda,
    val susul: Susul,
    val tunda: Float,
    val numpang: String?,
    val sisi: Sisi,
    val huruf: Float,
    val lentur: Float,
    val miring: Float,
    val skalaAwal: Float,
    val redamMuncul: Float,
    val redamUkuran: Float,
    val hanyut: Boolean,
    val apung: Boolean,
    val sisa: Boolean,
    val tekan: Tekan?,
)

/** Pengendali semua benda. Satu untuk seluruh app; lihat [ingatAdegan]. */
@Stable
class Adegan(internal val jam: Jam = Jam()) : Bergerak {
    val air = Air(jam) { jam.bangun(this) }

    internal var koordinat: LayoutCoordinates? = null
    internal var tampilan: View? = null
    private val apung = ArrayList<BendaNode>()
    internal var sudahTampil = false
    internal var lapis: SisaNode? = null

    private val benda = HashMap<String, Benda>()
    private val semua = ArrayList<Benda>()
    private val aktif = ArrayList<Benda>()
    private var adaYatim = false
    private var tepiTerakhir = 0

    /** Kapan layar terakhir berganti (jam SystemClock.uptimeMillis), untuk penjaga ketukan. */
    var gantiLayarPada = Long.MIN_VALUE / 2
        internal set

    // Jari terakhir: gelombang dan benda baru berangkat dari sini.
    internal var sumberX = 266f
    internal var sumberY = 853f
    internal var sumberPada = Long.MIN_VALUE / 2
    internal var jumlahJari = 0

    /** Nilai angka yang terakhir tampil per kunci, supaya angka yang berubah di layar lain bergulir waktu layarnya dibuka. */
    internal val angkaTerakhir = HashMap<String, String>()

    /** Nominal buram yang sudah dibuat, per gaya tulisan. Isinya lewat [bercak]. */
    internal val bercakJadi = HashMap<Any, Bercak>()

    /** false kalau animasi dimatikan di HP. */
    val hidup: Boolean get() = jam.hidup

    /** Benda dengan kunci ini, kalau sedang ada di layar. */
    fun cari(kunci: String): Benda? = benda[kunci]?.takeIf { it.ada }

    /** Tampilan berikutnya langsung di tempat, seperti waktu pertama kali. Dipakai pembuka selagi layarnya masih tertutup. */
    internal fun ulang() { sudahTampil = false; air.ulang(); lapis?.kosongkan() }

    internal fun ambil(kunci: String?): Benda = if (kunci == null) Benda(null) else benda.getOrPut(kunci) { Benda(kunci) }

    internal fun gantiKunci(b: Benda, baru: String) {
        if (benda[b.kunci] === b) benda.remove(b.kunci)
        b.kunci = baru
        benda[baru] = b
    }

    internal fun catat(b: Benda) { if (b.kunci != null && b !in semua) semua += b }

    internal fun catatApung(n: BendaNode, ya: Boolean) { if (ya) { if (n !in apung) apung += n } else apung -= n }

    // Lapisan benda diatur langsung, tidak lewat state Compose, jadi layarnya harus diberi tahu bahwa ada yang berubah.
    // Mulai Android 15 lewat invalidate(), karena permintaan 120 Hz dari Compose ikut di situ; isi tiap lapisan tidak direkam ulang.
    internal fun tampilkan() {
        val v = tampilan ?: return
        if (Build.VERSION.SDK_INT >= 35) v.invalidate() else v.parent?.onDescendantInvalidated(v, v)
    }

    internal fun gerakkan(b: Benda) {
        if (!b.aktif) { b.aktif = true; aktif += b }
        jam.bangun(this)
    }

    internal fun yatim(b: Benda) {
        if (b.kunci == null) return
        b.lepasPada = jam.nomor
        adaYatim = true
        jam.bangun(this)
    }

    /** Benda lain yang kuncinya berawalan [awalan] terdorong sedikit menjauh dari ([x], [y]), seperti tuts di sebelah yang ditekan. */
    internal fun dorongSekitar(awalan: String, x: Float, y: Float) {
        if (!hidup) return
        for (b in semua) {
            if (!b.ada || b.pemilik == null || b.kunci?.startsWith(awalan) != true) continue
            val dx = b.cx - x; val dy = b.cy - y
            val d = hypot(dx, dy)
            if (d < 4f || d > 200f) continue
            val v = 130 * (1 - d / 230)
            b.x.v += dx / d * v; b.y.v += dy / d * v
            b.x.ke(0f, .34f, .46f); b.y.ke(0f, .34f, .46f)
            gerakkan(b)
        }
    }

    /** Membuat kartu atau stiker berayun lalu diam lagi di miringnya. */
    fun ayun(kunci: String, sudut: Float, kecepatan: Float = 0f, respon: Float = .62f, redam: Float = .3f) {
        val b = cari(kunci) ?: return
        if (!hidup) return
        b.putar.x = sudut; b.putar.v = kecepatan
        b.putar.ke(0f, respon, redam)
        gerakkan(b)
    }

    /** Membengkakkan sebentar, misalnya stiker status waktu Selesai (1.16) atau tombol hapus waktu minta dipastikan (.86). */
    fun denyut(kunci: String, dari: Float, respon: Float = .46f, redam: Float = .34f) {
        val b = cari(kunci) ?: return
        if (!hidup) return
        b.tekan.x = dari
        b.tekan.ke(1f, respon, redam)
        gerakkan(b)
    }

    /** Tumpukan kartu mengangguk waktu airnya digoyang, yang paling dalam paling kelihatan. Cuma kalau tumpukannya sedang berdiri (Beranda). */
    fun angguk(kuat: Float) {
        if (!hidup) return
        var berdiri = 0
        for (b in semua) if (b.kartuBerdiri) berdiri++
        if (berdiri < 2) return
        var i = 0
        for (b in semua) if (b.kartuBerdiri) {
            val kini = i++
            if (b.y.tunda > 0f || b.y.t != 0f) continue // yang belum berangkat atau sedang ditahan jari dibiarkan
            if (b.y.diam) b.y.ke(0f, .5f, .34f)
            b.y.v += kuat * (.3f + kini * .14f)
            gerakkan(b)
        }
    }

    private val Benda.kartuBerdiri: Boolean get() = ada && pemilik != null && kunci?.startsWith("kartu-") == true && cy < air.atas.t

    override fun langkah(dt: Float): Boolean {
        val airSibuk = air.langkah(dt)
        if (air.jumlah > 0) hanyut(dt)
        val tepi = air.bacaTepi()
        if (tepi != tepiTerakhir) { tepiTerakhir = tepi; for (k in 0 until apung.size) apung[k].terapkan() }
        for (k in 0 until aktif.size) {
            val b = aktif[k]
            if (!b.tungguDek.isNaN()) { b.tahan(kapanDekLewat(b.tungguDek)); b.tungguDek = Float.NaN }
        }
        var i = 0
        while (i < aktif.size) {
            val b = aktif[i]
            if (b.langkah(dt)) i++ else {
                b.aktif = false
                aktif[i] = aktif[aktif.size - 1]
                aktif.removeAt(aktif.size - 1)
            }
        }
        if (adaYatim) buangYatim()
        val sisaSibuk = lapis?.langkah(dt) ?: false
        tampilkan()
        return airSibuk || aktif.size > 0 || adaYatim || sisaSibuk
    }

    // Benda yang tidak diambil layar baru. Ditunggu sampai tata letak barunya pasti sudah jadi.
    private fun buangYatim() {
        adaYatim = false
        var i = semua.size
        while (--i >= 0) {
            val b = semua[i]
            if (b.pemilik != null) continue
            if (jam.nomor - b.lepasPada < 2) { adaYatim = true; continue }
            semua.removeAt(i)
            b.ada = false
            if (benda[b.kunci] === b) benda.remove(b.kunci)
        }
    }

    // Gelombang yang sedang melewati sebuah benda mendorongnya menjauh dan membengkakkan kacanya sekejap.
    private fun hanyut(dt: Float) {
        for (i in 0 until air.jumlah) {
            val a = air.ga[i]
            if (a < 1.6f) continue
            val luar = air.gLaju[i] * air.gt[i]
            val dalam = luar - air.gLaju[i] * dt
            for (k in 0 until semua.size) {
                val b = semua[k]
                val p = b.pemilik
                if (!b.ada || p == null || !p.mengapung) continue
                val dx = b.cx - air.gx[i]; val dy = b.cy - air.gy[i]
                val d = hypot(dx, dy)
                if (d < dalam || d >= luar || d < 16f) continue
                if (b.x.diam && b.y.diam) { b.x.ke(0f, .42f, .52f); b.y.ke(0f, .42f, .52f) }
                b.x.v += dx / d * a * 13; b.y.v += dy / d * a * 13
                if (p.penggambar is KacaNode) { if (b.tekan.diam) b.tekan.ke(b.tekan.t, .34f, .5f); b.tekan.v += a * .035f }
                gerakkan(b)
            }
        }
    }

    // ---- kapan benda baru boleh muncul (detik)

    private val coba = Pegas()

    /** Gelombang dari tombol terakhir sampai ke satu titik. */
    internal fun kapanSampai(x: Float, y: Float, kini: Long): Float {
        val baru = kini - sumberPada < 700 && sumberY > air.atas.x // tombol di atas air tidak menggerakkan airnya dari sana
        return min(.2f, hypot(x - if (baru) sumberX else air.pusatX.t, y - if (baru) sumberY else air.pusatY.t) / 2100)
    }

    /** Tumpukan kartu yang sedang menyelam sudah lewat di bawah ketinggian [y]: yang baru muncul di tempatnya menunggu, supaya tidak bertumpuk. */
    internal fun kapanDekLewat(y: Float): Float {
        var k: Benda? = null
        for (i in 0 until semua.size) {
            val b = semua[i]
            if (b.ada && b.pemilik != null && b.y.x < -12f && b.kunci!!.startsWith("kartu-") && (k == null || b.tengahY - b.h < k.tengahY - k.h)) k = b
        }
        if (k == null) return 0f
        coba.salin(k.y)
        var t = 0f
        while (t < .3f) {
            if (k.cy - k.h / 2 + coba.x >= y) return t
            coba.langkah(1f / 60)
            t += 1f / 60
        }
        return .3f
    }

    /** Tepi air yang sedang turun melewati ketinggian [y], supaya tulisan gelap tidak pernah muncul di atas air. */
    internal fun kapanSurut(y: Float): Float {
        val batas = max(y, min(y + 60, air.atas.t - 8))
        coba.salin(air.atas)
        var t = 0f
        while (t < .7f) {
            if (coba.x >= batas) return t
            coba.langkah(1f / 60)
            t += 1f / 60
        }
        return 0f
    }
}

val LocalAdegan = staticCompositionLocalOf<Adegan> { error("Harus di dalam Panggung") }

@Composable
fun ingatAdegan(): Adegan = remember { Adegan() }

/**
 * Membuat elemen ini jadi benda. [kunci] yang sama di layar berikutnya = benda yang sama: dia pindah tempat, bukan hilang lalu muncul.
 * Tanpa kunci, elemennya cuma muncul dengan cara [masuk].
 *
 * Aturan pakai:
 * - Tulis [ketuk] SEBELUM modifier ini. Dengan begitu yang bisa ditekan selalu letak jadinya, bukan letak yang sedang goyang.
 * - Benda tidak boleh berada di dalam benda lain. Permukaan dan tulisannya bersaudara; tulisannya [numpang] ke kunci permukaannya,
 *   dan permukaannya ditulis lebih dulu.
 */
@Composable
fun Modifier.benda(
    kunci: String? = null,
    masuk: Masuk = Masuk.SKALA,
    ukuran: UkuranBenda = UkuranBenda.SKALA,
    susul: Susul = SUSUL_BIASA,
    /** Jeda sebelum muncul, detik. NaN = menunggu gelombang atau air yang sedang turun. */
    tunda: Float = Float.NaN,
    numpang: String? = null,
    sisi: Sisi = Sisi.TENGAH,
    /** Untuk tulisan: ukuran hurufnya, supaya membesar menurut huruf dan bukan kotaknya. */
    huruf: Float = 0f,
    lentur: Float = 0f,
    miring: Float = 0f,
    skalaAwal: Float = .5f,
    redamMuncul: Float = Gerak.MUNCUL_REDAM,
    redamUkuran: Float = 0f,
    /** false = tidak ikut terdorong gelombang walaupun letaknya di dalam air. */
    hanyut: Boolean = true,
    /** Mengapung di permukaan: naik turun dan miring bersama ombaknya. */
    apung: Boolean = false,
    /** Waktu hilang, gambarnya memudar sebentar di tempatnya. Matikan untuk baris yang keluar masuk karena digulir. */
    sisa: Boolean = true,
    tekan: Tekan? = null,
): Modifier = this then BendaElement(
    LocalAdegan.current,
    ParamBenda(kunci, masuk, ukuran, susul, tunda, numpang, sisi, huruf, lentur, miring, skalaAwal, redamMuncul, redamUkuran, hanyut, apung, sisa, tekan),
)

private val SUSUL_BIASA = Susul()

private data class BendaElement(val adegan: Adegan, val p: ParamBenda) : ModifierNodeElement<BendaNode>() {
    override fun create() = BendaNode(adegan, p)
    override fun update(node: BendaNode) = node.ganti(p)
    override fun InspectorInfo.inspectableProperties() { name = "benda"; properties["kunci"] = p.kunci }
}

internal class BendaNode(val adegan: Adegan, var p: ParamBenda) :
    Modifier.Node(), LayoutModifierNode, GlobalPositionAwareModifierNode, TraversableNode {

    override val traverseKey: Any get() = KUNCI
    var benda: Benda = Benda(null)
        private set
    var penggambar: PermukaanNode? = null
    var mengapung = false
        private set
    internal var layar: LayarNode? = null
    private var terpasang = false
    private var lapisan: GraphicsLayer? = null
    private var pabrik: GraphicsContext? = null
    private var rapat = 1f
    private var lamaDx = 0f
    private var lamaDy = 0f

    override fun onAttach() {
        benda = adegan.ambil(p.kunci)
        layar = findNearestAncestor(KUNCI_LAYAR) as LayarNode?
        pabrik = requireGraphicsContext().also {
            lapisan = it.createGraphicsLayer().apply { compositingStrategy = CompositingStrategy.ModulateAlpha }
        }
        p.tekan?.benda?.add(this)
        if (p.apung) adegan.catatApung(this, true)
    }

    override fun onDetach() {
        p.tekan?.benda?.remove(this)
        adegan.catatApung(this, false)
        lepas()
        lapisan?.let { l ->
            val g = pabrik
            val s = adegan.lapis
            if (g != null) if (s != null && adegan.hidup && adegan.sudahTampil && terpasang && (p.sisa || layar?.pergi == true)) s.titip(this, l, g) else g.releaseGraphicsLayer(l)
        }
        lapisan = null
        terpasang = false
        layar = null
    }

    private fun lepas() {
        val b = benda
        b.induk?.penumpang?.remove(this)
        if (b.pemilik === this) { b.pemilik = null; adegan.yatim(b) }
    }

    fun ganti(baru: ParamBenda) {
        val lama = p
        p = baru
        if (lama.tekan !== baru.tekan) { lama.tekan?.benda?.remove(this); baru.tekan?.benda?.add(this) }
        if (lama.apung != baru.apung) adegan.catatApung(this, baru.apung)
        if (lama.kunci != baru.kunci) {
            // Elemen yang sama berganti kunci (misalnya akun transaksinya diganti): tetap benda yang sama, cuma namanya yang lain.
            if (lama.kunci != null && baru.kunci != null) adegan.gantiKunci(benda, baru.kunci) else {
                lepas()
                benda = adegan.ambil(baru.kunci)
                terpasang = false
                invalidatePlacement()
            }
        }
        if (lama.miring != baru.miring) { terapkan(); adegan.tampilkan() }
    }

    // Lapisannya milik sendiri (bukan graphicsLayer {}) karena tiga hal: letaknya diatur langsung tanpa state, jadi tidak pernah telat
    // sebingkai; yang bisa ditekan tetap letak jadinya; dan di sisa layar lama benda yang ikut pindah bisa disembunyikan satu per satu.
    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val isi = measurable.measure(constraints)
        return layout(isi.width, isi.height) {
            val l = lapisan
            if (l == null) isi.place(0, 0) else isi.placeWithLayer(0, 0, l)
        }
    }

    /** Dipanggil sesudah seluruh tata letak jadi dan sebelum digambar, juga kalau yang bergeser leluhurnya. */
    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        val akar = adegan.koordinat ?: return
        if (!akar.isAttached) return
        rapat = requireDensity().density
        val d = rapat
        val diam = akar.localPositionOf(coordinates, Offset.Zero, includeMotionFrameOfReference = false)
        val gulir = akar.localPositionOf(coordinates, Offset.Zero)
        val w = coordinates.size.width / d
        val h = coordinates.size.height / d
        val cx = gulir.x / d + w / 2
        val cy = gulir.y / d + h / 2
        val b = benda
        val induk = p.numpang?.let { adegan.cari(it) }
        // Yang berubah karena digulir bukan perpindahan.
        val berpindah = abs(diam.x / d - lamaDx) + abs(diam.y / d - lamaDy) > .5f || abs(w - b.w) + abs(h - b.h) > .5f || induk !== b.induk
        lamaDx = diam.x / d; lamaDy = diam.y / d
        if (terpasang && !berpindah) {
            // Letak terakhirnya ikut digeser. Kalau tidak, perpindahan berikutnya berangkat dari tempat sebelum digulir.
            if (b.cx != cx || b.cy != cy) { b.akhirX += cx - b.cx; b.akhirY += cy - b.cy; b.cx = cx; b.cy = cy; if (penggambar is KacaNode) penggambar?.gambarLagi() }
            return
        }

        val gerak = adegan.hidup && adegan.sudahTampil
        val kenal = b.ada && b.w > 0f
        if (b.pemilik !== this && b.kunci != null) adegan.lapis?.sembunyikan(b)
        b.pemilik = this
        adegan.catat(b)
        if (b.induk !== induk) { b.induk?.penumpang?.remove(this); induk?.penumpang?.add(this) } else if (induk != null && this !in induk.penumpang) induk.penumpang += this
        if (gerak && (terpasang || kenal)) b.pindah(cx, cy, w, h, induk, p)
        else {
            b.cx = cx; b.cy = cy; b.w = w; b.h = h; b.induk = induk; b.huruf = p.huruf
            b.atur(p)
            b.tenang()
            if (gerak && !terpasang) lahir(b)
        }
        b.ada = true
        terpasang = true
        mengapung = p.hanyut && !p.apung && p.kunci != null && p.numpang == null && cy > adegan.air.atas.t
        terapkan()
        penggambar?.gambarLagi()
        if (!b.diam) adegan.gerakkan(b)
    }

    // Benda yang kuncinya belum ada di layar lama.
    private fun lahir(b: Benda) {
        val m = p.masuk
        if (m == Masuk.DIAM) return
        val air = adegan.air
        val diAir = p.apung || b.cy > air.atas.t
        val naik = air.atas.x - air.atas.t
        val layarBaru = layar?.baru == true
        var tunda = if (!p.tunda.isNaN()) p.tunda else if (layarBaru) { if (diAir) adegan.kapanSampai(b.cx, b.cy, SystemClock.uptimeMillis()) else .06f } else 0f
        val lebar = p.redamMuncul >= Gerak.MUNCUL_REDAM_LEBAR
        val awal = if (lebar) max(p.skalaAwal, 1 - 56 / max(57f, b.w)) else p.skalaAwal
        when {
            b.induk != null -> if (m == Masuk.SKALA) { b.tekan.x = max(.6f, awal); b.tekan.ke(1f, Gerak.MUNCUL, .55f, tunda) }
            diAir && naik > 4f -> { // terangkat bersama lembarannya
                b.y.x = min(naik, 320f); b.y.ke(0f, Gerak.PINDAH, kenyal(b.y.x))
                if (naik > 200f) tunda = 0f else if (m == Masuk.SKALA) { b.tekan.x = max(.7f, awal); b.tekan.ke(1f, .42f, .62f, tunda) }
            }
            m == Masuk.BAWAH -> { b.y.x = 34f; b.y.ke(0f, .46f, max(.46f, kenyal(34f)), tunda); b.tekan.x = .96f; b.tekan.ke(1f, .42f, .42f, tunda) }
            m == Masuk.ATAS -> { b.y.x = -30f; b.y.ke(0f, .46f, max(.46f, kenyal(30f)), tunda) }
            m == Masuk.GANTUNG -> {
                b.y.x = -96f; b.y.ke(0f, Gerak.PINDAH, .62f, tunda)
                b.putar.x = -13f; b.putar.ke(0f, .62f, .3f, tunda)
            }
            m == Masuk.SKALA -> {
                b.tekan.x = awal; b.tekan.ke(1f, Gerak.MUNCUL, p.redamMuncul, tunda)
                if (lebar && diAir) { b.y.x = 26f; b.y.ke(0f, .5f, .5f, tunda) }
            }
        }
        if (!diAir && naik < -4f && m != Masuk.BAWAH) tunda = max(tunda, adegan.kapanSurut(b.cy + b.h / 2))
        b.pudar.x = 0f; b.pudar.ke(1f, Gerak.PUDAR, 1f, tunda)
        // Dihitung di langkah pertama: di tata letak ini kartunya mungkin belum mendapat tujuan barunya.
        if (!diAir) b.tungguDek = if (b.h > 80f) b.cy + b.h / 2 else b.cy
    }

    /** Menulis keadaan pegasnya ke lapisan. */
    fun terapkan() {
        val l = lapisan ?: return
        if (!terpasang) return
        val b = benda
        if (b.pemilik !== this) return
        val k = b.induk
        var naik = b.geserY
        var miring = p.miring + b.putar.x
        if (p.apung) {
            val air = adegan.air
            val x = b.cx.coerceIn(40f, 372f)
            naik += (air.tepi(x) - air.tepiDiam(x)) * .9f
            miring += (air.tepi(x + 50) - air.tepiDiam(x + 50) - air.tepi(x - 50) + air.tepiDiam(x - 50)) * .45f
        }
        b.akhirX = b.tengahX; b.akhirY = b.tengahY
        l.translationX = b.geserX * rapat
        l.translationY = naik * rapat
        // Yang menumpang di tengah ikut mengecil waktu permukaannya ditekan; yang di sudut cukup bergeser.
        val z = if (k != null && b.sisi == Sisi.TENGAH) b.tekan.x * k.tekan.x else b.tekan.x
        val utuh = b.ukuran == UkuranBenda.SKALA
        l.scaleX = if (utuh) z * b.lebar.x * b.regangX else z
        l.scaleY = if (utuh) z * b.tinggi.x * b.regangY else z
        l.rotationZ = miring
        l.alpha = b.pudar.x.coerceIn(0f, 1f)
    }

    companion object { const val KUNCI = "id.pribadi.catatuang.rupa.benda" }
}
