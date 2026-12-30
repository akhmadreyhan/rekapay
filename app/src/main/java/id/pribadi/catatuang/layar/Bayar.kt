package id.pribadi.catatuang.layar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import id.pribadi.catatuang.Kendali
import id.pribadi.catatuang.inti.Aksi
import id.pribadi.catatuang.inti.TampilBayar
import id.pribadi.catatuang.rupa.Air
import id.pribadi.catatuang.rupa.AngkaKetik
import id.pribadi.catatuang.rupa.Gaya
import id.pribadi.catatuang.rupa.Ikon
import id.pribadi.catatuang.rupa.JudulLayar
import id.pribadi.catatuang.rupa.LetakAir
import id.pribadi.catatuang.rupa.LocalAdegan
import id.pribadi.catatuang.rupa.PapanAngka
import id.pribadi.catatuang.rupa.Sisi
import id.pribadi.catatuang.rupa.Stiker
import id.pribadi.catatuang.rupa.TombolBundar
import id.pribadi.catatuang.rupa.TombolMata
import id.pribadi.catatuang.rupa.UbinAkun
import id.pribadi.catatuang.rupa.Ukur
import id.pribadi.catatuang.rupa.air
import id.pribadi.catatuang.rupa.di

internal fun airBayar(ukur: Ukur): LetakAir = ukur.air(632f)

@Composable
internal fun BoxScope.LayarBayar(t: TampilBayar, ukur: Ukur, kendali: Kendali) {
    val adegan = LocalAdegan.current
    TombolBundar(Ikon.KEMBALI, "Kembali ke Beranda", Modifier.di(16f, ukur.atasAman)) { kendali.tekan(it, Aksi.Kembali) }
    JudulLayar("Bayar QRIS", Modifier.di(0f, ukur.atasAman))
    t.mata?.let { m -> TombolMata(m.terpilih, m.sebut, Modifier.di(X_MATA, ukur.atasAman)) { kendali.tekan(it, m.aksi) } }
    AngkaKetik(if (t.kosong) "" else t.nominal, Modifier.di(0f, ukur.antara(172f, 76f, 332f)), sebutan = "Nominal")
    PapanAngka(Modifier.di(16f, ukur.bawah(332f)), { kendali.ketikTuts(Aksi.Tuts(it), adegan.air) }, { kendali.ketikTuts(Aksi.HapusAngka, adegan.air) })

    fun kiri(i: Int) = 16f + i % 2 * 194
    fun atas(i: Int) = ukur.bawah(677f + i / 2 * 72)
    t.ubin.forEachIndexed { i, u ->
        val tanda = u.tanda
        UbinAkun(
            u.akun.id, u.nama, u.saldo, Modifier.di(kiri(i), atas(i)), aktif = !u.mati,
            tanda = if (tanda != null && menjulur(tanda, u.saldo)) null else tanda, sebutan = u.sebut,
        ) { kendali.tekan(it, Aksi.BayarLewat(u.akun, kendali.terpasang())) }
    }
    // Yang menjulur keluar dari ubinnya digambar sesudah semua ubin. Kalau tidak, ujungnya tertutup ubin di bawahnya.
    t.ubin.forEachIndexed { i, u ->
        val tanda = u.tanda
        if (tanda != null && menjulur(tanda, u.saldo)) Box(Modifier.di(kiri(i), atas(i), 186f, 64f).clearAndSetSemantics {}) {
            Stiker(
                tanda, Modifier.align(Alignment.BottomEnd).offset(3.dp, 8.dp), Gaya.STIKER_UBIN,
                kunci = "tanda-${u.akun.id}", miring = -3f, numpang = "ubin-${u.akun.id}", sisi = Sisi.KANAN_BAWAH,
            )
        }
    }

    Column(
        Modifier.di(0f, ukur.bawah(616f), 412f).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        t.petunjuk.forEachIndexed { i, teks ->
            val kunci = "petunjuk-${i + 1}"
            Stiker(teks, if (i == 0) Modifier else Modifier.di(0f, -3f), kunci = kunci, miring = if (i == 0) 0f else -3f, apung = true)
            WaktuGanti(teks) { adegan.denyut(kunci, .92f, .3f, .46f) }
        }
    }
}

/** Tidak muat di samping saldonya. Batasnya sama dengan di [UbinAkun]. */
private fun menjulur(tanda: String, saldo: String) = tanda.length > 11 || saldo.length > 6

/** Tuts angka di Bayar dan Samakan. Airnya bergoyang hanya kalau isiannya berubah, jadi yang ditolak batas sembilan angka diam saja. */
internal fun Kendali.ketikTuts(aksi: Aksi, air: Air) {
    val lama = keadaan.tempat
    jalankan(aksi)
    val kini = keadaan.tempat
    if (kini.nominal != lama.nominal || kini.angka != lama.angka) air.ketikan(tambah = aksi is Aksi.Tuts)
}

/** Menjalankan [gerak] tiap kali [nilai] berganti selagi layarnya terbuka. Tampilan pertamanya tidak dihitung. */
@Composable
internal fun <T> WaktuGanti(nilai: T, gerak: () -> Unit) {
    val lalu = remember { arrayOf<Any?>(nilai) }
    SideEffect {
        if (lalu[0] != nilai) {
            lalu[0] = nilai
            gerak()
        }
    }
}
