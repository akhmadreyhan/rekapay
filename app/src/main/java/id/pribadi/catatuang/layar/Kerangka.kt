package id.pribadi.catatuang.layar

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import id.pribadi.catatuang.Kendali
import id.pribadi.catatuang.inti.Aksi
import id.pribadi.catatuang.inti.Layar
import id.pribadi.catatuang.inti.Status
import id.pribadi.catatuang.inti.Tampil
import id.pribadi.catatuang.rupa.Adegan
import id.pribadi.catatuang.rupa.Panggung
import id.pribadi.catatuang.rupa.Ukur
import id.pribadi.catatuang.rupa.gelombangPindah
import id.pribadi.catatuang.rupa.ingatAdegan
import id.pribadi.catatuang.rupa.ingatUkur

/** Seluruh app: memilih layar dari keadaan, dan menaruh kartu akun yang bertahan di semua layar. */
@Composable
fun AppSaldo(
    kendali: Kendali, ukurLayar: Ukur = ingatUkur(), gelap: Boolean = isSystemInDarkTheme(), adegan: Adegan = ingatAdegan(),
    pembuka: Pembuka = remember(adegan) { Pembuka(adegan, menunggu = false) },
) {
    val k = kendali.keadaan
    val kini = kendali.kini
    val zona = kendali.zona
    BackHandler(enabled = !k.kembaliMenutupApp) { kendali.jalankan(Aksi.Kembali) }

    val ukur = if (k.layar == Layar.KENALAN) ukurKenalan(ukurLayar) else ukurLayar
    val beranda = remember(k, kini, zona) { Tampil.beranda(k, kini, zona) }
    val bayar = if (k.layar == Layar.BAYAR) remember(k) { Tampil.bayar(k) } else null
    val transaksi = if (k.layar == Layar.TRANSAKSI) remember(k, kini, zona) { Tampil.transaksi(k, kini, zona) } else null
    val akun = if (k.layar == Layar.AKUN) remember(k, kini, zona) { Tampil.akun(k, kini, zona) } else null
    val samakan = if (k.layar == Layar.SAMAKAN) remember(k, kini, zona) { Tampil.samakan(k, kini, zona) } else null
    val kenalan = if (k.layar == Layar.KENALAN) remember(k) { Tampil.kenalan(k) } else null
    val catat = if (k.layar == Layar.CATAT) remember(k, kini, zona) { Tampil.catat(k, kini, zona) } else null

    val papanDp = if (transaksi != null || catat != null) papanKetikDp() else 0f

    val jatuh = pembuka.babak == Pembuka.Babak.JATUH
    val letakAir = when {
        jatuh -> pembuka.air(ukurLayar)
        transaksi != null -> airTransaksi(transaksi, ukur, papanDp)
        catat != null -> airCatat(catat, ukur, papanDp)
        bayar != null -> airBayar(ukur)
        akun != null -> airAkun(ukur)
        samakan != null -> airSamakan(samakan, ukur)
        kenalan != null -> airKenalan(kenalan, ukur)
        k.layar == Layar.HALO -> airHalo(ukur)
        else -> airBeranda(beranda, ukur)
    }
    val dalam = k.tempat.asal.size
    val dalamLalu = remember { intArrayOf(dalam) }
    val uangMasuk = remember(adegan) { UangMasuk(adegan) }
    CompositionLocalProvider(LocalUangMasuk provides uangMasuk) { Panggung(
        layar = if (jatuh) Pembuka.Babak.JATUH else k.layar, letakAir = letakAir, ukur = ukur, gelap = gelap, batal = transaksi?.status == Status.DIBATALKAN, adegan = adegan,
        modifier = if (pembuka.menahan) Modifier.telanSentuhan() else Modifier,
        padaGanti = { dari, ke ->
            // Transaksi menggantikan Bayar, jadi jejaknya tidak bertambah walaupun maju.
            if (dari == Pembuka.Babak.JATUH) { pembuka.tumbuk(); kendali.tombolPindah() } // tombolnya baru muncul: jeda 300 ms juga berlaku
            else gelombangPindah(maju = dalam > dalamLalu[0] || dari == Layar.HALO || dari == Layar.BAYAR && ke == Layar.TRANSAKSI)
            dalamLalu[0] = dalam
            // Mampir ke Betulkan belum berarti ditinggal: uangnya tetap jatuh waktu dari Transaksi pulang ke Beranda.
            if (dari == Layar.TRANSAKSI && ke != Layar.CATAT || dari == Layar.CATAT && ke != Layar.TRANSAKSI) uangMasuk.ditinggal(dari == Layar.TRANSAKSI && ke == Layar.BERANDA && k.catatan.tx.any { it.id == uangMasuk.id }, beranda.hariIniKeluar, ukur)
        },
        dek = {
            pembuka.Gambar(ukurLayar)
            uangMasuk.Gambar()
            DekAkun(if (jatuh) Layar.HALO else k.layar, beranda, akun.takeIf { !jatuh }, samakan.takeIf { !jatuh }, letakAir, ukur, kendali, adaPembuka = pembuka.menunggu) // di Halo kartunya menunggu di bawah layar
        },
    ) {
        when {
            jatuh -> Unit
            transaksi != null -> LayarTransaksi(transaksi, ukur, papanDp, kendali)
            catat != null -> LayarCatat(catat, ukur, papanDp, kendali)
            bayar != null -> LayarBayar(bayar, ukur, kendali)
            akun != null -> LayarAkun(akun, ukur, kendali)
            samakan != null -> LayarSamakan(samakan, ukur, kendali)
            kenalan != null -> LayarKenalan(kenalan, ukur, kendali)
            k.layar == Layar.HALO -> LayarHalo(ukur, kendali)
            k.layar == Layar.BERANDA -> LayarBeranda(beranda, ukur, kendali)
        }
    } }
}

/** Sentuhan tembus layar pembuka Android. Yang ada di belakangnya belum kelihatan, jadi tidak boleh tertekan. */
private fun Modifier.telanSentuhan() = pointerInput(Unit) {
    awaitPointerEventScope { while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() } }
}
