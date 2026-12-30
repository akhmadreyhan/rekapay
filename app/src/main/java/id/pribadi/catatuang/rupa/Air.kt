package id.pribadi.catatuang.rupa

import android.graphics.Paint
import android.graphics.RuntimeShader
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private const val PUTAR = (2 * PI).toFloat()

/** Kalau di HP tersendat, dikurangi berurutan seperti di serah-terima. Tiap tingkat memuat tingkat sebelumnya. */
object Hemat {
    const val PENUH = 0
    const val TANPA_BELOKAN = 1
    const val LINGKARAN_SEDIKIT = 2
    const val TANPA_OMBAK_BELAKANG = 3
}

/**
 * Keadaan air. Satu untuk seluruh app, dibuat oleh [Adegan]. Semua koordinat dalam satuan desain dari kiri atas layar.
 * Yang membaca medannya di fase gambar memanggil [bacaMedan] atau [bacaTepi], supaya digambar ulang hanya kalau berubah.
 */
@Stable
class Air internal constructor(private val jam: Jam, private val bangunkan: () -> Unit) {
    /** Tepi atas lembaran. */
    val atas = Pegas(TINGGI_KANVAS, halus = .05f)
    val pusatX = Pegas(266f, .6f, .72f, .05f)
    val pusatY = Pegas(853f, .6f, .72f, .05f)

    /** Sejauh mana lingkarannya kelihatan. 1200 = semuanya, 100 = Dibatalkan. */
    val jangkau = Pegas(1200f, .6f, .8f, .5f)
    val lengkung = Pegas(0f, .5f, .3f, .05f)
    val fase = Pegas(0f, 1.7f, .96f, .03f)
    val susul = Pegas(0f, .62f, .34f, .1f)

    var hemat by mutableIntStateOf(Hemat.PENUH)

    internal var tinggiLayar = TINGGI_KANVAS
    private var siap = false

    // Gelombang disimpan mendatar supaya tidak membuat objek tiap bingkai.
    internal var jumlah = 0
        private set
    internal val gx = FloatArray(GELOMBANG_MAKS)
    internal val gy = FloatArray(GELOMBANG_MAKS)
    internal val gt = FloatArray(GELOMBANG_MAKS)
    internal val ga = FloatArray(GELOMBANG_MAKS)
    internal val gLaju = FloatArray(GELOMBANG_MAKS)
    private val gKuat = FloatArray(GELOMBANG_MAKS)
    private val gLebar = FloatArray(GELOMBANG_MAKS)
    private val gReda = FloatArray(GELOMBANG_MAKS)

    private var sorotT = -1f
    private var sorotX = 0f
    private var sorotY = 0f
    private var sorotLaju = 0f
    private var surutAwal = 0f
    private var surutWarna = Color.Unspecified

    private var versiMedan by mutableIntStateOf(0)
    private var versiTepi by mutableIntStateOf(0)

    fun bacaMedan(): Int = versiMedan
    fun bacaTepi(): Int = versiTepi

    /** Panggilan [atur] berikutnya langsung di tempat lagi. */
    internal fun ulang() { siap = false }

    /** Letak air di satu layar. Yang sudah tampil menyusul dengan pegas, panggilan pertama langsung di tempat. */
    fun atur(atas: Float, pusatX: Float, pusatY: Float, jangkau: Float = 1200f) {
        if (!siap || !jam.hidup) {
            siap = true
            this.atas.taruh(atas); this.pusatX.taruh(pusatX); this.pusatY.taruh(pusatY); this.jangkau.taruh(jangkau)
            susul.taruh(0f); lengkung.taruh(0f); fase.taruh(0f)
            jumlah = 0; sorotT = -1f; surutAwal = 0f
            versiMedan++; versiTepi++
            return
        }
        if (this.atas.t != atas) this.atas.ke(atas, Gerak.PINDAH, redamAir(atas - this.atas.x))
        if (this.pusatX.t != pusatX) this.pusatX.ke(pusatX)
        if (this.pusatY.t != pusatY) this.pusatY.ke(pusatY)
        if (this.jangkau.t != jangkau) this.jangkau.ke(jangkau)
        if (!(this.atas.diam && this.pusatX.diam && this.pusatY.diam && this.jangkau.diam)) bangunkan()
    }

    /** Airnya yang turun jauh mantul paling banyak 16, supaya tepinya tidak turun melewati tombol yang mengapung di atasnya. */
    private fun redamAir(geser: Float): Float {
        val j = abs(geser)
        return if (geser > 0f) max(kenyal(j), redamDari(16f / max(1f, j))) else kenyal(j)
    }

    /** Gelombang dari satu titik. Paling banyak lima sekaligus; yang dibuang yang paling lemah. */
    fun gelombang(x: Float, y: Float, kuat: Float = 8f, laju: Float = 760f, lebar: Float = 46f, reda: Float = .42f) {
        if (!jam.hidup) return
        var i = jumlah
        if (i == GELOMBANG_MAKS) {
            i = 0
            for (k in 1 until GELOMBANG_MAKS) if (gKuat[k] * exp(-gt[k] / gReda[k]) < gKuat[i] * exp(-gt[i] / gReda[i])) i = k
        } else jumlah++
        gx[i] = x; gy[i] = y; gt[i] = 0f; ga[i] = 0f
        gKuat[i] = kuat; gLaju[i] = laju; gLebar[i] = lebar; gReda[i] = reda
        bangunkan()
    }

    /** Cincin terang sekejap yang berjalan bersama gelombang (Selesai). */
    fun sorot(x: Float, y: Float, laju: Float = 760f) {
        if (!jam.hidup) return
        sorotT = 0f; sorotX = x; sorotY = y; sorotLaju = laju
        bangunkan()
    }

    /** Warna lama lembaran mengecil ke tengah bersama garisnya (Batalkan). Panggil sesudah jangkau barunya diatur. */
    fun surut(warnaLama: Color) {
        if (!jam.hidup) return
        jangkau.x = min(jangkau.x, jauh() + 20)
        jangkau.v = 0f
        surutAwal = jangkau.x; surutWarna = warnaLama
        bangunkan()
    }

    /** Ombak di tepinya mengalir [n] panjang gelombang lalu berhenti di bentuk diamnya. Maju 1, balik -1. */
    fun alir(n: Int = 1) {
        if (!jam.hidup) return
        fase.ke(fase.t + PUTAR * n)
        bangunkan()
    }

    fun dorongFase(v: Float) {
        if (!jam.hidup) return
        fase.v += v
        bangunkan()
    }

    // Gelombang untuk tiap kejadian, angkanya dari gerak.js.

    /** Jari menyentuh lembaran. Di atas permukaan tidak terjadi apa-apa, dan hasilnya false. */
    fun sentuh(x: Float, y: Float): Boolean {
        if (y <= tepi(x)) return false
        gelombang(x, y, if (atas.t < 0f) 9f else 5f, 540f, 28f, .26f) // di Halo airnya memenuhi layar, jadi lebih kuat
        dorongFase(if (x < 206f) -2.4f else 2.4f)
        return true
    }

    /** Satu angka diketik ([tambah]) atau dihapus. */
    fun ketikan(tambah: Boolean) {
        gelombang(pusatX.t, pusatY.t, if (tambah) 10f else -7f, 900f, 36f, .14f)
        dorongFase(if (tambah) 1.5f else -1.5f)
    }

    /** Pindah layar. Maju lebih kuat daripada pulang. */
    fun pindahLayar(x: Float, y: Float, maju: Boolean) {
        val dalam = if (y > atas.x) y else min(tinggiLayar - 60, atas.x + 70)
        if (maju) gelombang(x, dalam, 17f, 940f, 60f, .45f) else gelombang(x, dalam, 11f, 820f, 54f, .4f)
        alir(if (maju) 1 else -1)
    }

    fun selesai(x: Float, y: Float) {
        alir(1)
        gelombang(x, y, 25f, 900f, 70f, .52f)
        sorot(x, y, 900f)
    }

    fun batalkan(warnaLama: Color) {
        alir(-1)
        surut(warnaLama)
    }

    /** Dari pusat ke sudut lembaran yang paling jauh. */
    fun jauh(): Float {
        val x = pusatX.x; val y = pusatY.x
        return hypot(max(x, LEBAR_KANVAS - x), max(y - atas.x, tinggiLayar - y)) + 24
    }

    /** Dorongan semua gelombang di satu titik. */
    fun dorong(x: Float, y: Float): Float {
        var n = 0f
        for (i in 0 until jumlah) {
            val a = x - gx[i]; val b = y - gy[i]
            val u = (sqrt(a * a + b * b) - gLaju[i] * gt[i]) / gLebar[i]
            if (abs(u) < 2.65f) n += ga[i] * exp(-u * u) * cos(2.2f * u)
        }
        return n
    }

    /** Tinggi permukaan di x, dari atas layar, lengkap dengan ombak dan gelombang yang sedang lewat. */
    fun tepi(x: Float): Float {
        val u = (x - 206) / 206
        val g = (lengkung.x + if (jumlah > 0) dorong(x, atas.x) * .6f else 0f) * max(0f, 1 - u * u)
        return atas.x + bentuk(x, fase.x) - g
    }

    fun tepiDiam(x: Float): Float = atas.x + bentuk(x, 0f)

    private fun bentuk(x: Float, f: Float) = 7 * sin(.0228757f * x + .5f + f) + 2.45f * sin(.0350760f * x + 1 + 2 * f) - 3

    internal fun langkah(dt: Float): Boolean {
        val laju = abs(atas.v)
        lengkung.t = if (laju < 14f) 0f else min(32f, laju * .021f)
        susul.t = if (laju < 14f) 0f else (-atas.v * .016f).coerceIn(-20f, 20f)
        val medanGerak = jumlah > 0 || !atas.diam || !pusatX.diam || !pusatY.diam || !jangkau.diam
        val tepiGerak = medanGerak || !lengkung.diam || !fase.diam || !susul.diam || sorotT >= 0f || surutAwal > 0f
        atas.langkah(dt); pusatX.langkah(dt); pusatY.langkah(dt); jangkau.langkah(dt)
        lengkung.langkah(dt); fase.langkah(dt); susul.langkah(dt)
        if (fase.diam && fase.x != 0f) fase.taruh(0f)

        var n = 0
        for (i in 0 until jumlah) {
            val t = gt[i] + dt
            val a = gKuat[i] * min(1f, t / .07f) * exp(-t / gReda[i])
            if (t >= .1f && (abs(a) <= .3f || gLaju[i] * t >= 1300f)) continue
            gx[n] = gx[i]; gy[n] = gy[i]; gt[n] = t; ga[n] = a
            gKuat[n] = gKuat[i]; gLaju[n] = gLaju[i]; gLebar[n] = gLebar[i]; gReda[n] = gReda[i]
            n++
        }
        jumlah = n

        if (sorotT >= 0f) { sorotT += dt; if (sorotT > .06f && pekatSorot() < .02f) sorotT = -1f }
        if (surutAwal > 0f && (sisaSurut() < .02f || jangkau.t > 900f)) surutAwal = 0f

        if (tepiGerak) versiTepi++
        if (medanGerak) versiMedan++
        return jumlah > 0 || sorotT >= 0f || surutAwal > 0f || !(atas.diam && pusatX.diam && pusatY.diam && jangkau.diam && lengkung.diam && fase.diam && susul.diam)
    }

    private fun pekatSorot() = exp(-sorotT / .3f) * min(1f, sorotT / .05f)
    private fun sisaSurut(): Float { val d = surutAwal - jangkau.t; return if (d <= 0f) 0f else (jangkau.x - jangkau.t) / d }

    // ---- menulis medan ke shader. Array-nya dipakai ulang, dan warnanya cuma ditulis kalau berubah

    private val u4 = FloatArray(4)
    private val uGel = FloatArray(GELOMBANG_MAKS * 8)

    internal fun isiMedan(s: RuntimeShader, warna: Warna, ingat: IntArray, skala: Float) {
        val u = u4
        val batas = jangkau.x
        u[0] = pusatX.x; u[1] = pusatY.x; u[2] = if (hemat >= Hemat.LINGKARAN_SEDIKIT) min(batas, 200f) else batas; u[3] = jauh()
        s.setFloatUniform("pusat", u)
        u[0] = atas.x; u[1] = fase.x; u[2] = lengkung.x; u[3] = susul.x
        s.setFloatUniform("muka", u)
        for (i in 0 until GELOMBANG_MAKS) {
            val o = i * 8
            val ada = i < jumlah
            uGel[o] = gx[i]; uGel[o + 1] = gy[i]; uGel[o + 2] = gLaju[i] * gt[i]; uGel[o + 3] = if (ada) 1f / gLebar[i] else 1f
            uGel[o + 4] = if (ada) ga[i] else 0f
        }
        s.setFloatUniform("gel", uGel)
        u[0] = jumlah.toFloat(); u[1] = skala; u[2] = hemat.toFloat(); u[3] = warna.terasKuat
        s.setFloatUniform("atur", u)
        s.setFloatUniform("kuat", warna.a1, warna.a2, warna.a3)
        warnai(s, ingat, 0, "warnaPanel", warna.panel)
        warnai(s, ingat, 1, "warnaTeras", warna.teras)
        warnai(s, ingat, 2, "warnaPita", warna.pita)
        warnai(s, ingat, 3, "warnaBibir", warna.bibir)
    }

    private fun warnai(s: RuntimeShader, ingat: IntArray, i: Int, nama: String, warna: Color) {
        val w = warna.toArgb()
        if (ingat[i] == w && ingat[SUDAH + i] == 1) return
        ingat[i] = w; ingat[SUDAH + i] = 1
        s.setColorUniform(nama, w)
    }

    // Satu shader untuk semua kaca: tiap gambar menangkap nilai uniformnya saat itu, dan kompilasinya cukup sekali.
    private val shaderLembar by lazy(LazyThreadSafetyMode.NONE) { RuntimeShader(SHADER_LEMBAR) }
    private val shaderKaca by lazy(LazyThreadSafetyMode.NONE) { RuntimeShader(SHADER_KACA) }
    private val ingatLembar = IntArray(2 * SUDAH)
    private val ingatKaca = IntArray(2 * SUDAH)
    private val kuasLembar by lazy(LazyThreadSafetyMode.NONE) { Paint().apply { shader = shaderLembar } }
    private val kuasKaca by lazy(LazyThreadSafetyMode.NONE) { Paint().apply { shader = shaderKaca } }

    /** Gambar lembarannya. [skala] = px per satuan desain. */
    internal fun gambarLembar(k: android.graphics.Canvas, warna: Warna, skala: Float) {
        val s = shaderLembar
        isiMedan(s, warna, ingatLembar, skala)
        val ada = sorotT >= 0f
        s.setFloatUniform("sorot", sorotX, sorotY, if (ada) max(1f, sorotLaju * sorotT + 40) else 1f, if (ada) pekatSorot() else 0f)
        s.setFloatUniform("surut", if (surutAwal > 0f) surutAwal * sisaSurut() else 0f)
        warnai(s, ingatLembar, 4, "warnaSurut", if (surutAwal > 0f) surutWarna else warna.panel)
        warnai(s, ingatLembar, 5, "warnaKilau", warna.kilau)
        warnai(s, ingatLembar, 6, "warnaOmbak", warna.ombak)
        warnai(s, ingatLembar, 7, "warnaBayang", warna.bayangOmbak)
        val naik = 37 + max(0f, lengkung.x) + max(0f, -susul.x) + if (jumlah > 0) 16 else 0
        k.drawRect(0f, (atas.x - naik) * skala, LEBAR_KANVAS * skala, tinggiLayar * skala + 1, kuasLembar)
    }

    /** Gambar satu kaca. (gx, gy) tengahnya di gambar dalam px, (lx, ly) tengahnya di layar dalam satuan. */
    internal fun gambarKaca(
        k: android.graphics.Canvas, warna: Warna, skala: Float, gx: Float, gy: Float, lx: Float, ly: Float,
        lebar: Float, tinggi: Float, sudut: Float, lapis: Float, lensa: Lensa, kilapKali: Float,
    ) {
        val s = shaderKaca
        isiMedan(s, warna, ingatKaca, skala)
        s.setFloatUniform("kotak", lebar, tinggi, min(sudut, min(lebar, tinggi) / 2), lapis)
        s.setFloatUniform("letak", lx, ly, gx, gy)
        s.setFloatUniform("lensa", lensa.tebal, lensa.kuat, lensa.besar, 0f)
        s.setFloatUniform("kilap", warna.kilap, kilapKali)
        warnai(s, ingatKaca, 4, "warnaTenang", warna.tenang)
        val w = lebar * skala / 2 + 1; val h = tinggi * skala / 2 + 1
        k.drawRect(gx - w, gy - h, gx + w, gy + h, kuasKaca)
    }

    private companion object { const val SUDAH = 8 }
}
