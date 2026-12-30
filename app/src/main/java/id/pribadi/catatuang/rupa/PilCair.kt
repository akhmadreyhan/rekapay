package id.pribadi.catatuang.rupa

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Pil kaca yang pindah baris seperti tetes cairan, di Kenalan dan di Catat: tepi depannya berangkat dulu, tepi belakangnya menyusul, dan
 * pinggangnya menyempit selama memanjang. Selama jalan dia yang memegang letak dan ukuran benda "pil", bukan pegas bendanya sendiri.
 */
internal class PilCair(private val adegan: Adegan) : Bergerak {
    private val a = Pegas(halus = .05f)
    private val z = Pegas(halus = .05f)
    private val lebar = Pegas(1f, .12f, 1f, .0006f)
    private val coba = Pegas()
    private val coba2 = Pegas()
    private var acuan = 1f
    var jalan = false
        private set
    /** Baru mekar dari satu baris: tepi atasnya cuma ikut barisnya, jadi yang ditunggu [kapanMuat] tinggal tingginya. */
    private var baruMekar = false

    /** Tepi atas dan bawahnya yang baru. Dipanggil sebelum tata letaknya berubah: bendanya masih di tempat yang sedang kelihatan. */
    fun ke(atas: Float, bawah: Float) {
        val b = adegan.cari("pil") ?: return
        if (!adegan.hidup || jalan && a.t == atas && z.t == bawah) return
        if (!jalan) {
            val h = b.tinggiKini
            a.taruh(b.tengahY - h / 2); z.taruh(b.tengahY + h / 2); lebar.taruh(1f)
        }
        val lamaAtas = if (jalan) a.t else b.cy - b.h / 2
        val lamaTinggi = if (jalan) z.t - a.t else b.h
        val turun = atas > lamaAtas
        acuan = max(bawah - atas, lamaTinggi)
        depan(if (turun) z else a, if (turun) bawah else atas)
        belakang(if (turun) a else z, if (turun) atas else bawah)
        jalan = true; baruMekar = false
        adegan.jam.bangun(this)
    }

    /**
     * Pilnya baru muncul: mekar dari baris setinggi [tinggi] yang ditekan. [baris] = y tengah baris itu, NaN kalau bukan karena barisnya
     * ditekan; berangkatnya dari barisnya sendiri, ikut air yang sedang naik. Dipanggil sesudah tata letaknya jadi.
     */
    fun mekar(baris: Float, tinggi: Float) {
        val b = adegan.cari("pil") ?: return
        if (!adegan.hidup || !adegan.sudahTampil) return
        val atas = b.cy - b.h / 2
        val dari = if (baris.isNaN()) atas + adegan.air.atas.x - adegan.air.atas.t else baris - tinggi / 2
        a.taruh(dari); z.taruh(dari + tinggi); lebar.taruh(1f)
        acuan = b.h
        a.ke(atas, .52f, .9f); z.ke(atas + b.h, Gerak.PINDAH, kenyalUkuran(b.h - tinggi, b.h))
        b.tekan.taruh(1f); b.pudar.x = 0f; b.pudar.ke(1f, Gerak.PUDAR, 1f)
        jalan = true; baruMekar = true
        pasang(b)
        adegan.gerakkan(b)
        adegan.jam.bangun(this)
    }

    /** Letaknya diserahkan lagi ke pegas bendanya, dari tempat yang sedang kelihatan. */
    fun henti() {
        if (!jalan) return
        jalan = false
        val b = adegan.cari("pil") ?: return
        b.y.ke(0f, Gerak.PINDAH, 1f); b.lebar.ke(1f, Gerak.PINDAH, 1f); b.tinggi.ke(1f, Gerak.PINDAH, 1f)
        adegan.gerakkan(b)
    }

    private fun depan(p: Pegas, t: Float) { p.ke(t, .36f, .56f) }
    private fun belakang(p: Pegas, t: Float) { p.ke(t, .52f, .58f, .045f) }

    override fun langkah(dt: Float): Boolean {
        val b = adegan.cari("pil")
        if (b == null || !jalan) { jalan = false; return false }
        a.langkah(dt); z.langkah(dt)
        val n = z.x - a.x
        val tiba = a.diam && z.diam
        val melar = if (tiba) 0f else if (n > acuan) n / acuan - 1 else min(0f, n / b.h - 1)
        lebar.ke(1 - (melar * .16f).coerceIn(-.02f, .09f))
        lebar.langkah(dt)
        jalan = !(tiba && lebar.diam)
        pasang(b)
        return jalan
    }

    private fun pasang(b: Benda) {
        b.x.taruh(0f); b.y.taruh(if (jalan) (a.x + z.x) / 2 - b.cy else 0f)
        b.lebar.taruh(if (jalan) lebar.x else 1f); b.tinggi.taruh(if (jalan) (z.x - a.x) / b.h else 1f)
        b.pemilik?.run { terapkan(); penggambar?.gambarLagi() }
        for (i in b.penumpang.indices) b.penumpang[i].terapkan()
        adegan.tampilkan()
    }

    /** Berapa detik lagi tepi bawahnya selesai melewati ketinggian [y]. Pilnya mantul, jadi yang dihitung lewatnya yang terakhir. */
    fun kapanLepas(y: Float): Float {
        if (!jalan) return 0f
        coba.salin(z)
        var akhir = 0f
        for (i in 1..48) {
            if (coba.x > y + 2) akhir = i / 60f
            coba.langkah(1f / 60)
        }
        return akhir
    }

    /** Berapa detik lagi pilnya cukup tinggi untuk memuat isi sampai sejauh [tinggi] dari tepi atasnya. */
    fun kapanMuat(tinggi: Float): Float {
        val b = adegan.cari("pil") ?: return 0f
        coba.salin(if (jalan) z else b.tinggi); coba2.salin(a)
        for (i in 0..30) {
            if (if (jalan) coba.x - coba2.x >= tinggi && (baruMekar || abs(coba2.x - coba2.t) < 5) else b.h * coba.x >= tinggi) return i / 60f
            coba.langkah(1f / 60); coba2.langkah(1f / 60)
        }
        return .2f
    }
}
