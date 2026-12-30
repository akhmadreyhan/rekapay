package id.pribadi.catatuang.layar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.pribadi.catatuang.Kendali
import id.pribadi.catatuang.inti.Aksi
import id.pribadi.catatuang.inti.TampilSamakan
import id.pribadi.catatuang.inti.TampilTahan
import id.pribadi.catatuang.rupa.AngkaGulir
import id.pribadi.catatuang.rupa.AngkaKetik
import id.pribadi.catatuang.rupa.Gaya
import id.pribadi.catatuang.rupa.Gerak
import id.pribadi.catatuang.rupa.Ikon
import id.pribadi.catatuang.rupa.JudulLayar
import id.pribadi.catatuang.rupa.Lensa
import id.pribadi.catatuang.rupa.LetakAir
import id.pribadi.catatuang.rupa.LocalAdegan
import id.pribadi.catatuang.rupa.LocalWarna
import id.pribadi.catatuang.rupa.Masuk
import id.pribadi.catatuang.rupa.PapanAngka
import id.pribadi.catatuang.rupa.PilPutih
import id.pribadi.catatuang.rupa.RataAngka
import id.pribadi.catatuang.rupa.Sisi
import id.pribadi.catatuang.rupa.TombolBundar
import id.pribadi.catatuang.rupa.TombolMata
import id.pribadi.catatuang.rupa.TombolUtama
import id.pribadi.catatuang.rupa.Tulisan
import id.pribadi.catatuang.rupa.Ukur
import id.pribadi.catatuang.rupa.UkuranBenda
import id.pribadi.catatuang.rupa.air
import id.pribadi.catatuang.rupa.benda
import id.pribadi.catatuang.rupa.di
import id.pribadi.catatuang.rupa.huruf
import id.pribadi.catatuang.rupa.kaca
import id.pribadi.catatuang.inti.Ketukan as Jenis

private val TANYA = huruf(16f, 400, -.015f, 22f, rata = TextAlign.Center)
private val AJAKAN = huruf(30f, 700, -.045f, 35f, rata = TextAlign.Center)
private val KET_SELISIH = huruf(14f, 400, -.005f, 18f)
private val SELISIH = huruf(24f, 600, -.035f, angka = true)
private val KET_AWAL = huruf(15f, 500, -.012f, 20f)

/** Lebih dari ini daftarnya digulir. */
private const val KERTAS_MUAT = 6
private const val TINGGI_GULIR = 340f

internal fun airSamakan(t: TampilSamakan, ukur: Ukur): LetakAir = ukur.air(if (t.tahan != null) 791f else 704f, pusatX = 206f)

@Composable
internal fun BoxScope.LayarSamakan(t: TampilSamakan, ukur: Ukur, kendali: Kendali) {
    val w = LocalWarna.current
    val adegan = LocalAdegan.current
    val atas = ukur.atasAman
    TombolBundar(Ikon.KEMBALI, "Kembali tanpa menyimpan", Modifier.di(16f, atas)) { kendali.tekan(it, Aksi.Kembali) }
    val judulAwal = remember { t.judul }
    if (t.judul == judulAwal) JudulLayar(t.judul, Modifier.di(0f, atas))
    else key(t.judul) { // "2 dari 6" dan seterusnya berganti di tempat, tidak jatuh lagi dari bilah status
        Box(Modifier.di(0f, atas, 412f), Alignment.Center) { Tulisan(t.judul, Gaya.JUDUL, Modifier.benda(masuk = Masuk.KABUR).semantics { heading() }) { w.teks } }
    }

    val pojok = Modifier.align(Alignment.TopEnd).padding(top = atas.dp, end = 16.dp)
    val hapus = t.hapus
    val yakin = kendali.keadaan.tempat.yakin
    if (t.bisaDilewati) PilPutih("Lewati", "lewati", pojok) { kendali.tekan(it, Aksi.LewatiAkun) }
    if (hapus != null) PilPutih(hapus, "hapus", pojok, merah = yakin) { kendali.tekan(it, Aksi.Hapus, Jenis.HAPUS) }
    t.mata?.let { m ->
        TombolMata(m.terpilih, m.sebut, if (t.bisaDilewati || hapus != null) Modifier.di(X_MATA_KIRI, atas) else pojok) { kendali.tekan(it, m.aksi) }
    }
    WaktuGanti(yakin) { adegan.denyut("hapus", .86f, .36f, .38f) }

    // Mengisi saldo awal berurutan: layarnya tetap, akunnya yang berganti. Gelombangnya dari tombol yang baru ditekan.
    WaktuGanti(t.akun) {
        val diAir = adegan.sumberY > adegan.air.atas.x // Lewati ada di atas air: gelombangnya dari tengah lembaran
        adegan.air.gelombang(if (diAir) adegan.sumberX else 206f, if (diAir) adegan.sumberY else ukur.bawah(790f), 15f, 900f, 58f, .44f)
        adegan.air.alir(1)
    }

    val tahan = t.tahan
    if (tahan != null) Tertahan(tahan, ukur, kendali) else Mengisi(t, ukur, kendali)
}

@Composable
private fun Mengisi(t: TampilSamakan, ukur: Ukur, kendali: Kendali) {
    val w = LocalWarna.current
    val air = LocalAdegan.current.air
    val y = ukur.antara(198f, 114f, 376f, dari = 174f) // pertanyaan dan angkanya satu kelompok, di antara kartu dan tuts
    key(t.tanya) { Tulisan(t.tanya, TANYA, Modifier.di(20f, y, 372f).benda(masuk = Masuk.KABUR)) { w.redup } }
    AngkaKetik(if (t.kosong) "" else t.angka, Modifier.di(0f, y + 38f), sebutan = "Saldo")
    PapanAngka(Modifier.di(16f, ukur.bawah(376f)), { kendali.ketikTuts(Aksi.Tuts(it), air) }, { kendali.ketikTuts(Aksi.HapusAngka, air) })
    Hasil(t, Modifier.di(16f, ukur.bawah(733f), 380f, 72f))
    TombolUtama(t.utama.label, Modifier.di(16f, ukur.bawah(823f)), aktif = !t.utama.mati, lebar = true) { kendali.tekan(it, Aksi.Samakan) }
}

/** Kaca di atas tombol utama: selisihnya, atau cara mengisi saldo awal. */
@Composable
private fun Hasil(t: TampilSamakan, modifier: Modifier) {
    val w = LocalWarna.current
    Box(modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, Alignment.CenterStart) {
        Spacer(
            Modifier.fillMaxSize().benda("hasil", ukuran = UkuranBenda.BENTUK, lentur = 1f, skalaAwal = .6f, redamMuncul = Gerak.MUNCUL_REDAM_LEBAR)
                .kaca(24f, Lensa.HASIL),
        )
        val ketAwal = t.ketAwal
        if (ketAwal != null) {
            key(ketAwal) {
                // Kanannya 18, bukan 22: baris pertama untuk GoPay di desain cuma bersisa satu satuan, jadi mudah terpatah di tempat lain.
                Tulisan(ketAwal, KET_AWAL, Modifier.padding(start = 22.dp, end = 18.dp).benda(masuk = Masuk.KABUR, numpang = "hasil", sisi = Sisi.KIRI), baris = 3) { w.diatas }
            }
        } else {
            Row(Modifier.padding(horizontal = 22.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Tulisan("Selisih", Gaya.NAMA, Modifier.benda(masuk = Masuk.KABUR, numpang = "hasil", sisi = Sisi.KIRI)) { w.diatas }
                    key(t.ketSelisih) {
                        Tulisan(t.ketSelisih, KET_SELISIH, Modifier.benda(masuk = Masuk.KABUR, numpang = "hasil", sisi = Sisi.KIRI), baris = 2) { w.diatas }
                    }
                }
                AngkaGulir(
                    t.selisih, SELISIH, Modifier.benda(masuk = Masuk.KABUR, ukuran = UkuranBenda.TETAP, numpang = "hasil", sisi = Sisi.KANAN),
                    kunci = "beda", rata = RataAngka.KANAN,
                ) { w.diatas }
            }
        }
    }
}

/** F1.6: belum bisa disamakan selama masih ada yang Menunggu. */
@Composable
private fun Tertahan(tahan: TampilTahan, ukur: Ukur, kendali: Kendali) {
    val w = LocalWarna.current
    Tulisan(tahan.ajakan, AJAKAN, Modifier.di(0f, ukur.atas(226f), 412f).benda(masuk = Masuk.BAWAH), baris = 2) { w.teks }
    Tulisan(tahan.ket, TANYA, Modifier.di(0f, ukur.atas(308f), 412f).benda(masuk = Masuk.BAWAH)) { w.redup }

    val antre = tahan.menunggu
    val tinggi = if (antre.size > 1) 50f else 60f
    val gulir = antre.size > KERTAS_MUAT
    val gulung = rememberScrollState()
    Box(
        Modifier.di(0f, ukur.atas(352f), 412f, if (gulir) TINGGI_GULIR else Float.NaN)
            .then(if (gulir) Modifier.pudarTepi().verticalScroll(gulung) else Modifier),
    ) {
        Box(Modifier.size(412.dp, (10f + (antre.size - 1) * 52f + tinggi + 12f).dp)) {
            antre.forEachIndexed { i, x ->
                key(x.id) {
                    KertasMenunggu(x, Modifier.di(56f, 10f + i * 52f, 300f, tinggi), miringKertas(i, antre.size)) { kendali.tekan(it, x.aksi) }
                }
            }
        }
    }
    TombolUtama(tahan.utama.nama, Modifier.di(16f, ukur.bawah(823f)), Ikon.PANAH, lebar = true) { kendali.tekan(it, tahan.utama.aksi) }
}

/** Kertas yang keluar masuk karena digulir memudar di tepinya: 10 di atas, 12 di bawah. */
private fun Modifier.pudarTepi(): Modifier = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
    drawContent()
    val atas = 10.dp.toPx() / size.height
    val bawah = 1f - 12.dp.toPx() / size.height
    drawRect(Brush.verticalGradient(0f to Color.Transparent, atas to Color.Black, bawah to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
}
