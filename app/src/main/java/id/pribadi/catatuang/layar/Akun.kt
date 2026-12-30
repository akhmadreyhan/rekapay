package id.pribadi.catatuang.layar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.pribadi.catatuang.Kendali
import id.pribadi.catatuang.inti.Aksi
import id.pribadi.catatuang.inti.Lambang
import id.pribadi.catatuang.inti.TampilAkun
import id.pribadi.catatuang.inti.TampilBaris
import id.pribadi.catatuang.inti.TampilHari
import id.pribadi.catatuang.rupa.GambarIkon
import id.pribadi.catatuang.rupa.Ikon
import id.pribadi.catatuang.rupa.JudulLayar
import id.pribadi.catatuang.rupa.Ketukan
import id.pribadi.catatuang.rupa.LetakAir
import id.pribadi.catatuang.rupa.LocalWarna
import id.pribadi.catatuang.rupa.Masuk
import id.pribadi.catatuang.rupa.TombolBundar
import id.pribadi.catatuang.rupa.TombolMata
import id.pribadi.catatuang.rupa.TombolUtama
import id.pribadi.catatuang.rupa.Tulisan
import id.pribadi.catatuang.rupa.TulisanUang
import id.pribadi.catatuang.rupa.Ukur
import id.pribadi.catatuang.rupa.UkuranBenda
import id.pribadi.catatuang.rupa.air
import id.pribadi.catatuang.rupa.alas
import id.pribadi.catatuang.rupa.benda
import id.pribadi.catatuang.rupa.di
import id.pribadi.catatuang.rupa.huruf
import id.pribadi.catatuang.rupa.ingatTekan
import id.pribadi.catatuang.rupa.ketuk

private val HARI = huruf(14f, 600, -.01f, 18f)
private val SEPI = huruf(16f, 400, -.01f, 23f, rata = TextAlign.Center)
private val JUDUL = huruf(16f, 600, -.015f, 21f)
private val KET = huruf(13f, 400, 0f, 17f)
private val UANG = huruf(16f, 600, -.015f, 21f, angka = true)
private val UANG_CORET = huruf(16f, 600, -.015f, 21f, angka = true, coret = true)
private val JAM = huruf(13f, 400, 0f, 17f, angka = true)

// Dua warna yang di gaya.css cuma dipakai di daftar ini.
private val HariTerang = Color(0xFF50525E)
private val LambangGelap = Color.White.copy(alpha = .08f)

internal fun airAkun(ukur: Ukur): LetakAir = ukur.air(791f, pusatX = 206f)

@Composable
internal fun BoxScope.LayarAkun(t: TampilAkun, ukur: Ukur, kendali: Kendali) {
    TombolBundar(Ikon.KEMBALI, "Kembali ke Beranda", Modifier.di(16f, ukur.atasAman)) { kendali.tekan(it, Aksi.Kembali) }
    JudulLayar("Rincian akun", Modifier.di(0f, ukur.atasAman))
    t.mata?.let { m -> TombolMata(m.terpilih, m.sebut, Modifier.di(X_MATA, ukur.atasAman)) { kendali.tekan(it, m.aksi) } }
    val atas = ukur.atas(264f)
    Riwayat(t, Modifier.di(0f, atas, 412f, (ukur.bawah(772f) - atas).coerceAtLeast(62f)), kendali)
    TombolUtama(t.utama.label, Modifier.di(16f, ukur.bawah(823f)), Ikon.SAMA, ikonDiDepan = true, aktif = !t.utama.mati, lebar = true) { kendali.tekan(it, Aksi.KeSamakan) }
    t.pesan?.let { PesanAir(it, ukur.bawah(777f)) }
}

@Composable
private fun Riwayat(t: TampilAkun, modifier: Modifier, kendali: Kendali) {
    val w = LocalWarna.current
    // Baris yang baru tersusun karena digulir sudah ada dari tadi, jadi cuma yang pertama kelihatan yang bergerak masuk.
    val baruDibuka = remember { booleanArrayOf(true) }
    LaunchedEffect(Unit) {
        repeat(2) { withFrameNanos {} }
        baruDibuka[0] = false
    }
    fun cara() = if (baruDibuka[0]) Masuk.BAWAH else Masuk.DIAM
    LazyColumn(modifier.tepiMemudar(10f, 22f), contentPadding = PaddingValues(start = 22.dp, top = 4.dp, end = 22.dp, bottom = 24.dp)) {
        t.sepi?.let { kalimat ->
            item(key = "sepi") {
                val masuk = remember { cara() }
                Box(Modifier.fillMaxWidth().padding(start = 10.dp, top = 20.dp, end = 10.dp, bottom = 14.dp), Alignment.Center) {
                    Tulisan(kalimat, SEPI, Modifier.benda(masuk = masuk, sisa = false), baris = 2) { w.redup }
                }
            }
        }
        itemsIndexed(t.riwayat, key = { _, h -> h.kunci }) { i, h ->
            // LazyColumn memakai ulang tempat bekas hari lain. Isinya dibuat baru, karena kertasnya benda berkunci dan akan terbang dari tempat lamanya.
            key(h.kunci) {
                val masuk = remember { cara() }
                Sehari(h, if (i == 0 && t.sepi == null) 6f else 10f, masuk, .06f + i * .03f) { b, k -> kendali.tekan(k, b.aksi) }
            }
        }
    }
}

/** Satu hari: tanggalnya, lalu selembar kertas berisi baris-barisnya. */
@Composable
private fun Sehari(h: TampilHari, atas: Float, masuk: Masuk, tunda: Float, padaKetuk: (TampilBaris, Ketukan) -> Unit) {
    val w = LocalWarna.current
    val kertas = "kertas-${h.kunci}"
    Column(Modifier.fillMaxWidth()) {
        Tulisan(
            h.hari, HARI,
            Modifier.padding(start = 6.dp, top = atas.dp, end = 6.dp, bottom = 7.dp).benda(masuk = masuk, tunda = tunda, sisa = false).semantics { heading() },
        ) { if (w.palet.gelap) w.redup else HariTerang }
        Box(Modifier.fillMaxWidth()) {
            Spacer(Modifier.matchParentSize().benda(kertas, masuk, UkuranBenda.BENTUK, tunda = tunda, sisa = false).alas(26f) { w.benda })
            Column(Modifier.fillMaxWidth()) {
                h.isi.forEachIndexed { i, b -> key(b.kunci) { Baris(b, i > 0, kertas, if (masuk == Masuk.DIAM) masuk else Masuk.KABUR, tunda, padaKetuk) } }
            }
        }
    }
}

@Composable
private fun Baris(b: TampilBaris, garis: Boolean, kertas: String, masuk: Masuk, tunda: Float, padaKetuk: (TampilBaris, Ketukan) -> Unit) {
    val w = LocalWarna.current
    val tekan = ingatTekan(.97f)
    Row(
        Modifier.fillMaxWidth().height(62.dp).ketuk(tekan, b.sebut) { padaKetuk(b, it) }
            .benda(masuk = masuk, tunda = tunda, numpang = kertas, sisa = false, tekan = tekan)
            .drawBehind { if (garis) drawRect(w.garis, Offset(18 * density, 0f), Size(size.width - 36 * density, density)) }
            .padding(start = 14.dp, end = 18.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        val sama = b.lambang == Lambang.SAMA
        Box(
            Modifier.size(38.dp).drawBehind {
                drawCircle(if (b.menunggu) w.stiker else if (sama) w.bola else if (w.palet.gelap) LambangGelap else w.latar)
            },
            Alignment.Center,
        ) { GambarIkon(ikon(b.lambang)) { if (b.menunggu) w.stikerTeks else if (sama) w.bolaTeks else w.teks } }
        Column(Modifier.weight(1f)) {
            Tulisan(b.judul, JUDUL) { w.teks }
            TulisanUang(b.ket, KET) { w.redup }
        }
        Column(horizontalAlignment = Alignment.End) {
            TulisanUang(b.uang, if (b.coret) UANG_CORET else UANG) { if (b.coret) w.redup else w.teks }
            Tulisan(b.jam, JAM) { w.redup }
        }
    }
}

private fun ikon(l: Lambang): Ikon = when (l) {
    Lambang.KELUAR -> Ikon.LAMBANG_KELUAR
    Lambang.MASUK -> Ikon.LAMBANG_MASUK
    Lambang.PINDAH -> Ikon.LAMBANG_PINDAH
    Lambang.SAMA -> Ikon.LAMBANG_SAMA
}

/** Isinya memudar di [atas] dan [bawah] satuan paling tepi, seperti mask-image di gaya.css. */
internal fun Modifier.tepiMemudar(atas: Float, bawah: Float): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithCache {
        val a = atas * density
        val b = bawah * density
        val z = size.height
        val kuasAtas = Brush.verticalGradient(listOf(Color.Transparent, Color.Black), startY = 0f, endY = a)
        val kuasBawah = Brush.verticalGradient(listOf(Color.Black, Color.Transparent), startY = z - b, endY = z)
        onDrawWithContent {
            drawContent()
            drawRect(kuasAtas, size = Size(size.width, a), blendMode = BlendMode.DstIn)
            drawRect(kuasBawah, topLeft = Offset(0f, z - b), size = Size(size.width, b), blendMode = BlendMode.DstIn)
        }
    }
