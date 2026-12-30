package id.pribadi.catatuang.layar

import android.view.View
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import id.pribadi.catatuang.Kendali
import id.pribadi.catatuang.inti.Aksi
import id.pribadi.catatuang.inti.Efek
import id.pribadi.catatuang.inti.Langkah
import id.pribadi.catatuang.inti.Layar
import id.pribadi.catatuang.inti.Tampil
import id.pribadi.catatuang.rupa.Panggung
import id.pribadi.catatuang.rupa.Ukur
import id.pribadi.catatuang.rupa.air
import id.pribadi.catatuang.rupa.ingatAdegan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config
import kotlin.math.abs

class AkunKenalanTest : PotretLayar() {
    // ---- potret, namanya sama dengan nama keadaannya di coba-desain.html

    @Test @Config(qualifiers = KANVAS) fun akun() = foto("akun", "akun", kanvas)
    @Test @Config(qualifiers = KANVAS) fun akunGelap() = foto("akun", "akun-gelap", kanvas, true)
    @Test @Config(qualifiers = KANVAS) fun akunMenunggu() = foto("akun:menunggu", "akun-menunggu", kanvas)
    @Test @Config(qualifiers = KANVAS) fun akunMinus() = foto("akun:minus", "akun-minus", kanvas)
    @Test @Config(qualifiers = KANVAS) fun akunMinusGelap() = foto("akun:minus", "akun-minus-gelap", kanvas, true)
    @Test @Config(qualifiers = KANVAS) fun akunBelum() = foto("akun:belum", "akun-belum", kanvas)
    @Test @Config(qualifiers = KANVAS) fun akunKosong() = foto("akun:kosong", "akun-kosong", kanvas)
    @Test fun akunA55() = foto("akun", "akun-a55", a55)
    @Test fun akunMenungguA55() = foto("akun:menunggu", "akun-menunggu-a55", a55)
    @Test fun akunMinusA55() = foto("akun:minus", "akun-minus-a55", a55)
    @Test fun akunBelumA55() = foto("akun:belum", "akun-belum-a55", a55)
    @Test fun akunKosongA55() = foto("akun:kosong", "akun-kosong-a55", a55)

    private fun fotoHalo(nama: String, ukur: Ukur, gelap: Boolean = false) { pasang(Contoh.baru(), ukur, gelap); potret(nama) }

    @Test @Config(qualifiers = KANVAS) fun halo() = fotoHalo("halo", kanvas)
    @Test @Config(qualifiers = KANVAS) fun haloGelap() = fotoHalo("halo-gelap", kanvas, true)
    @Test fun haloA55() = fotoHalo("halo-a55", a55)

    @Test @Config(qualifiers = KANVAS) fun kenalan() = foto("kenalan", "kenalan", kanvas)
    @Test @Config(qualifiers = KANVAS) fun kenalanGelap() = foto("kenalan", "kenalan-gelap", kanvas, true)
    @Test @Config(qualifiers = KANVAS) fun kenalanIsi() = foto("kenalan:isi", "kenalan-isi", kanvas)
    @Test @Config(qualifiers = KANVAS) fun kenalanUmur() = foto("kenalan:umur", "kenalan-umur", kanvas)
    @Test @Config(qualifiers = KANVAS) fun kenalanUmurGelap() = foto("kenalan:umur", "kenalan-umur-gelap", kanvas, true)
    @Test @Config(qualifiers = KANVAS) fun kenalanKerja() = foto("kenalan:kerja", "kenalan-kerja", kanvas)
    @Test @Config(qualifiers = KANVAS) fun kenalanKerjaGelap() = foto("kenalan:kerja", "kenalan-kerja-gelap", kanvas, true)
    @Test @Config(qualifiers = KANVAS) fun kenalanTulis() = foto("kenalan:tulis", "kenalan-tulis", kanvas)
    @Test @Config(qualifiers = KANVAS) fun kenalanUbah() = foto("kenalan:ubah", "kenalan-ubah", kanvas)
    @Test @Config(qualifiers = KANVAS) fun kenalanUbahGelap() = foto("kenalan:ubah", "kenalan-ubah-gelap", kanvas, true)
    @Test @Config(qualifiers = KANVAS) fun kenalanUbahKerja() = foto("kenalan:ubahkerja", "kenalan-ubahkerja", kanvas)
    @Test fun kenalanA55() = foto("kenalan", "kenalan-a55", a55)
    @Test fun kenalanIsiA55() = foto("kenalan:isi", "kenalan-isi-a55", a55)
    @Test fun kenalanUmurA55() = foto("kenalan:umur", "kenalan-umur-a55", a55)
    @Test fun kenalanKerjaA55() = foto("kenalan:kerja", "kenalan-kerja-a55", a55)
    @Test fun kenalanTulisA55() = foto("kenalan:tulis", "kenalan-tulis-a55", a55)
    @Test fun kenalanUbahA55() = foto("kenalan:ubah", "kenalan-ubah-a55", a55)
    @Test fun kenalanUbahKerjaA55() = foto("kenalan:ubahkerja", "kenalan-ubahkerja-a55", a55)

    // Selagi papan ketik setinggi 330 dp terbuka. Papan ketiknya sendiri tidak ikut terpotret.
    @Test fun kenalanPapanA55() = foto("kenalan:isi", "kenalan-papan-a55", a55.denganPapanKetik(330f))
    @Test fun kenalanTulisPapanA55() = foto("kenalan:tulis", "kenalan-tulis-papan-a55", a55.denganPapanKetik(330f))

    // ---- perilaku. Layar lain dibiarkan kosong, jadi yang diuji cuma tiga layar ini

    private lateinit var tampilan: View
    private val efek = mutableListOf<Efek>()

    private fun kendali(contoh: String) = Contoh.kendali(contoh, efek = efek, jamSentuh = { aturan.mainClock.currentTime })

    private fun buka(k: Kendali, ukur: Ukur = kanvas): Kendali {
        aturan.setContent {
            adegan = ingatAdegan()
            tampilan = LocalView.current
            val layar = k.keadaan.layar
            val kenalan = if (layar == Layar.KENALAN) Tampil.kenalan(k.keadaan) else null
            val akun = if (layar == Layar.AKUN) Tampil.akun(k.keadaan, k.kini, k.zona) else null
            val u = if (kenalan != null) ukurKenalan(ukur) else ukur
            val letak = if (kenalan != null) airKenalan(kenalan, u) else if (akun != null) airAkun(u) else if (layar == Layar.HALO) airHalo(u) else u.air(704f)
            Panggung(layar, letak, ukur = u, gelap = false, adegan = adegan) {
                if (kenalan != null) LayarKenalan(kenalan, u, k)
                if (akun != null) LayarAkun(akun, u, k)
                if (layar == Layar.HALO) LayarHalo(u, k)
            }
        }
        lewat()
        return k
    }

    private fun buka(contoh: String, ukur: Ukur = kanvas) = buka(kendali(contoh), ukur)

    /** Melewati penjaga ketukan, dan geraknya selesai. */
    private fun lewat() { aturan.mainClock.advanceTimeBy(600); aturan.waitForIdle() }
    private fun Kendali.jadi(aksi: Aksi) { ubah { jalankan(aksi) }; lewat() }
    private fun tekan(teks: String) { aturan.onNodeWithText(teks).performClick(); lewat() }
    private fun tekanSebutan(sebutan: String) { aturan.onNodeWithContentDescription(sebutan).performClick(); lewat() }

    private fun isian(petunjuk: String) = aturan.onNode(SemanticsMatcher.expectValue(SemanticsProperties.HintText, petunjuk))
    private fun tertulis(petunjuk: String) = isian(petunjuk).fetchSemanticsNode().config[SemanticsProperties.EditableText].text
    private val Kendali.langkah get() = keadaan.tempat.langkah

    // Rincian akun

    @Test @Config(qualifiers = KANVAS) fun `tiap baris membuka transaksi atau penyamaannya sendiri`() {
        val k = buka("akun:menunggu")
        val baris = Tampil.akun(k.keadaan, k.kini, k.zona).riwayat.flatMap { it.isi }.take(5)
        assertEquals("ada transaksi dan ada penyamaan", 2, baris.map { it.aksi::class }.distinct().size)
        for (b in baris) {
            aturan.onAllNodesWithContentDescription(b.sebut).onFirst().performClick()
            lewat()
            when (val a = b.aksi) {
                is Aksi.BukaTransaksi -> { assertEquals(Layar.TRANSAKSI, k.keadaan.layar); assertEquals(a.id, k.keadaan.tempat.txId) }
                is Aksi.BukaPenyamaan -> { assertEquals(Layar.SAMAKAN, k.keadaan.layar); assertEquals(a.id, k.keadaan.tempat.samaId) }
                else -> error("aksi lain")
            }
            k.jadi(Aksi.Kembali)
            assertEquals(Layar.AKUN, k.keadaan.layar)
        }
    }

    @Test @Config(qualifiers = KANVAS) fun `tombol utama ke Samakan, panahnya ke Beranda`() {
        val k = buka("akun")
        tekan("Samakan saldo")
        assertEquals(Layar.SAMAKAN, k.keadaan.layar)
        k.jadi(Aksi.Kembali)
        tekanSebutan("Kembali ke Beranda")
        assertEquals(Layar.BERANDA, k.keadaan.layar)
    }

    private fun barisTerakhir(ukur: Ukur) {
        val k = buka("akun", ukur)
        val riwayat = Tampil.akun(k.keadaan, k.kini, k.zona).riwayat
        aturan.onNode(hasScrollAction()).performScrollToIndex(riwayat.lastIndex)
        lewat()
        val b = adegan.cari("kertas-${riwayat.last().kunci}")!!
        assertTrue("sisi bawahnya ${b.tengahY + b.h / 2}, airnya ${adegan.air.atas.t}", b.tengahY + b.h / 2 <= adegan.air.atas.t - 40)
        aturan.onAllNodesWithContentDescription(riwayat.last().isi.last().sebut).onFirst().performClick()
        lewat()
        assertTrue("baris terakhir bisa ditekan", k.keadaan.layar != Layar.AKUN)
    }

    @Test @Config(qualifiers = KANVAS) fun `baris terakhir di atas air dan bisa ditekan`() = barisTerakhir(kanvas)
    @Test fun `baris terakhir di atas air dan bisa ditekan, di A55`() = barisTerakhir(a55)

    @Test @Config(qualifiers = KANVAS) fun `menggulir pendek tidak membuka baris yang tersentuh`() {
        val k = buka("akun")
        val riwayat = Tampil.akun(k.keadaan, k.kini, k.zona).riwayat
        val b = adegan.cari("kertas-${riwayat[2].kunci}")!!
        val y = b.tengahY
        aturan.onAllNodesWithContentDescription(riwayat[2].isi[0].sebut).onFirst().performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(0f, -2.2f * density)) }
            up()
        }
        lewat()
        assertTrue("daftarnya bergeser: $y ke ${b.tengahY}", b.tengahY < y - 1)
        assertEquals(Layar.AKUN, k.keadaan.layar)
    }

    // Halo

    @Test @Config(qualifiers = KANVAS) fun `halo satu tombol saja, dan mengetuknya memulai Kenalan`() {
        val k = buka(Contoh.baru())
        aturan.onAllNodes(hasClickAction()).assertCountEquals(1)
        aturan.onNodeWithContentDescription(Tampil.HALO).performTouchInput { click(Offset(60 * density, 200 * density)) }
        lewat()
        assertEquals(Layar.KENALAN, k.keadaan.layar)
        assertEquals(Langkah.NAMA, k.langkah)
    }

    @Test @Config(qualifiers = KANVAS) fun `halo digeser ke atas memulai Kenalan`() {
        val k = buka(Contoh.baru())
        aturan.onNodeWithContentDescription(Tampil.HALO).performTouchInput { swipe(Offset(200 * density, 700 * density), Offset(206 * density, 520 * density), 200) }
        lewat()
        assertEquals(Layar.KENALAN, k.keadaan.layar)
    }

    @Test @Config(qualifiers = KANVAS) fun `halo digeser sedikit atau ke bawah mantul pulang`() {
        val k = buka(Contoh.baru())
        for (jauh in listOf(-40f, 90f)) {
            aturan.onNodeWithContentDescription(Tampil.HALO).performTouchInput {
                swipe(Offset(200 * density, 500 * density), Offset(200 * density, (500 + jauh) * density), 800)
            }
            lewat()
            assertEquals("digeser $jauh", Layar.HALO, k.keadaan.layar)
            assertEquals("tulisannya kembali", 0f, adegan.cari("halo")!!.y.x, .2f)
        }
    }

    @Test @Config(qualifiers = KANVAS) fun `geseran halo yang dihentikan HP tidak memulai Kenalan`() {
        val k = buka(Contoh.baru())
        aturan.onNodeWithContentDescription(Tampil.HALO).performTouchInput {
            down(Offset(200 * density, 800 * density))
            repeat(10) { moveBy(Offset(0f, -20 * density)) }
            cancel()
        }
        lewat()
        assertEquals(Layar.HALO, k.keadaan.layar)
        assertEquals("tulisannya kembali", 0f, adegan.cari("halo")!!.y.x, .2f)
    }

    // Kenalan: nama

    @Test @Config(qualifiers = KANVAS) fun `nama diketik satu per satu tidak ada yang hilang, dan tetap ada sesudah bolak-balik`() {
        val k = buka("kenalan")
        aturan.onNodeWithText("Isi namanya dulu").assertIsNotEnabled()
        for (h in "Rara Wati") isian("Nama panggilan").performTextInput(h.toString())
        lewat()
        assertEquals("Rara Wati", k.keadaan.aku.nama)
        tekan("Lanjut")
        assertEquals(Langkah.UMUR, k.langkah)
        assertEquals("Rara Wati", tertulis("Nama panggilan"))
        tekanSebutan("Kembali")
        assertEquals(Langkah.NAMA, k.langkah)
        assertEquals("Rara Wati", tertulis("Nama panggilan"))
    }

    @Test @Config(qualifiers = KANVAS) fun `Enter tepat sesudah mengetik membawa hurufnya dan tidak kembali ke nama`() {
        val k = buka("kenalan")
        aturan.mainClock.autoAdvance = false
        isian("Nama panggilan").performTextInput("Rara ")
        isian("Nama panggilan").performImeAction()
        aturan.mainClock.autoAdvance = true
        lewat()
        assertEquals("Rara", k.keadaan.aku.nama)
        assertEquals(Langkah.UMUR, k.langkah)
        assertEquals("Rara", tertulis("Nama panggilan"))
    }

    @Test @Config(qualifiers = KANVAS) fun `nama yang disentuh dari pertanyaan lain langsung bisa diketik`() {
        val k = buka("kenalan:kerja")
        isian("Nama panggilan").performClick()
        lewat()
        assertEquals(Langkah.NAMA, k.langkah)
        isian("Nama panggilan").assertIsFocused().performTextReplacement("Dewi")
        lewat()
        assertEquals("Dewi", k.keadaan.aku.nama)
        assertEquals("Karyawan", k.keadaan.aku.kerja)
    }

    @Test @Config(qualifiers = KANVAS) fun `Lewati satu per satu, lalu Lewati semua`() {
        val k = buka("kenalan:isi")
        tekanSebutan("Lewati nama")
        assertEquals(Langkah.UMUR, k.langkah)
        assertEquals("", k.keadaan.aku.nama)
        assertEquals("", tertulis("Nama panggilan"))
        tekan("Lewati semua")
        assertEquals(Layar.BERANDA, k.keadaan.layar)
        assertTrue(k.keadaan.kenalan.selesai)
        assertNull(k.keadaan.aku.umur)
    }

    @Test @Config(qualifiers = KANVAS) fun `Kosongkan mengosongkan isiannya, dan ditutup tanpa menyimpan namanya kembali`() {
        val k = buka("kenalan:ubah")
        tekanSebutan("Kosongkan nama")
        assertEquals("", tertulis("Nama panggilan"))
        aturan.onNodeWithContentDescription("Kosongkan nama").assertIsNotEnabled()
        tekanSebutan("Tutup tanpa menyimpan")
        assertEquals(Layar.BERANDA, k.keadaan.layar)
        assertEquals("rur1e", k.keadaan.aku.nama)
    }

    // Kenalan: umur

    private fun angkaRoda(): ProgressBarRangeInfo = aturan.onNodeWithContentDescription("Umur").fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo]

    @Test @Config(qualifiers = KANVAS) fun `angka di bawah jendela diketuk, cuma angka itu yang tersimpan`() {
        val k = buka("kenalan:umur")
        efek.clear()
        aturan.onNodeWithContentDescription("Umur").performTouchInput { click(center + Offset(0f, 44 * density)) }
        lewat()
        assertEquals(26, k.keadaan.aku.umur)
        assertEquals(1, efek.size)
        assertEquals(26f, angkaRoda().current, 0f)
    }

    @Test @Config(qualifiers = KANVAS) fun `roda yang dilempar berhenti pas di angka yang tersimpan`() {
        val k = buka("kenalan:umur")
        efek.clear()
        aturan.mainClock.autoAdvance = false
        aturan.onNodeWithContentDescription("Umur").performTouchInput { swipe(center + Offset(0f, 60 * density), center - Offset(0f, 60 * density), 60) }
        aturan.mainClock.advanceTimeBy(64)
        val dituju = k.keadaan.aku.umur!!
        aturan.mainClock.autoAdvance = true
        lewat()
        assertTrue("terlempar jauh: $dituju", dituju in 32..80)
        assertEquals("angkanya sudah pasti waktu jarinya lepas", dituju, k.keadaan.aku.umur)
        assertTrue("yang cuma dilewati tidak disimpan: ${efek.size}", efek.size <= 5)
        assertFalse(adegan.jam.sibuk)
        aturan.onNodeWithContentDescription("Umur, $dituju tahun, ganti").assertExists()
    }

    @Test @Config(qualifiers = KANVAS) fun `roda berhenti di ujungnya`() {
        val k = buka("kenalan:umur")
        repeat(4) {
            aturan.onNodeWithContentDescription("Umur").performTouchInput { swipe(center - Offset(0f, 60 * density), center + Offset(0f, 60 * density), 60) }
            lewat()
        }
        assertEquals(10, k.keadaan.aku.umur)
    }

    @Test @Config(qualifiers = KANVAS) fun `umur bisa diganti lewat pembaca layar, dan usulan 25 tersimpan waktu Lanjut`() {
        val k = buka("kenalan:isi")
        tekan("Lanjut")
        assertNull(k.keadaan.aku.umur)
        tekan("Lanjut")
        assertEquals(25, k.keadaan.aku.umur)
        tekanSebutan("Kembali")
        aturan.onNodeWithContentDescription("Umur").performSemanticsAction(SemanticsActions.SetProgress) { it(31f) }
        lewat()
        assertEquals(31, k.keadaan.aku.umur)
        assertEquals(31f, angkaRoda().current, 0f)
    }

    // Kenalan: kerja

    @Test @Config(qualifiers = KANVAS) fun `kerja dipilih, ditulis sendiri, lalu Beres`() {
        val k = buka("kenalan:kerja")
        tekan("PNS")
        assertEquals("PNS", k.keadaan.aku.kerja)
        tekan("Tulis sendiri")
        isian("Kerja apa").assertIsFocused()
        isian("Kerja apa").performTextReplacement("")
        for (h in "Teknisi") isian("Kerja apa").performTextInput(h.toString())
        lewat()
        assertEquals("Teknisi", k.keadaan.aku.kerja)
        assertEquals("Teknisi", tertulis("Kerja apa"))
        tekan("Beres")
        assertEquals(Layar.BERANDA, k.keadaan.layar)
        assertEquals("Teknisi", k.keadaan.aku.kerja)
    }

    @Test @Config(qualifiers = KANVAS) fun `tombol pilihan kerja memenuhi barisnya seperti di desain`() {
        buka("kenalan:kerja")
        // kiri dan lebar tiap tombol, diukur dari foto 1-kenalan-04
        val foto = listOf(16f to 127f, 151f to 83.5f, 243f to 152.5f, 16f to 134.5f, 159f to 107.5f, 275f to 120.5f, 16f to 197.5f, 222f to 173.5f)
        foto.forEachIndexed { i, (kiri, lebar) ->
            val b = adegan.cari("kerja-$i")!!
            assertEquals("kiri tombol ke-$i", kiri, b.tengahX - b.w / 2, 2f)
            assertEquals("lebar tombol ke-$i", lebar, b.w, 2f)
        }
    }

    // Kenalan: letak dan gerak

    @Test @Config(qualifiers = KANVAS) fun `pil kaca memanjang di jalan lalu pas di baris yang ditanya`() {
        val k = buka("kenalan:umur")
        aturan.mainClock.autoAdvance = false
        ubah { k.jalankan(Aksi.KeLangkah(Langkah.NAMA)) }
        val s = SusunanKenalan(Tampil.kenalan(k.keadaan), kanvas)
        aturan.mainClock.advanceTimeBy(16)
        val b = adegan.cari("pil")!!
        assertTrue("berangkat dari baris umur: ${b.tengahY}", abs(b.tengahY - 671f) < 20f)
        aturan.mainClock.advanceTimeBy(4000)
        assertEquals(s.pil + 36, b.tengahY, .3f)
        assertEquals(72f, b.tinggiKini, .3f)
        assertEquals(380f, b.lebarKini, .3f)
        assertFalse(adegan.jam.sibuk)
    }

    @Test fun `selagi papan ketik terbuka semuanya tetap di antara bilah status dan papan ketik`() {
        for (contoh in listOf("kenalan", "kenalan:isi", "kenalan:tulis", "kenalan:ubah")) for (papan in 240..400 step 10) {
            val ukur = a55.denganPapanKetik(papan.toFloat())
            val s = SusunanKenalan(Tampil.kenalan(Contoh.keadaan(contoh)), ukur)
            val apa = "$contoh, papan ketik $papan"
            assertTrue("$apa: pertanyaannya mulai ${s.tanya}", s.tanya >= a55.bilahAtas + 8)
            assertTrue("$apa: pertanyaannya sampai ${s.tanya + s.tinggiTanya}, airnya ${s.atas}", s.tanya + s.tinggiTanya <= s.atas - 19.9f)
            assertTrue("$apa: tombolnya tertutup", ukur.bawah(883f) <= a55.tinggi - papan / a55.skala)
        }
    }

    private fun papan(px: Int) {
        ubah { ViewCompat.dispatchApplyWindowInsets(tampilan, WindowInsetsCompat.Builder().setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, px)).build()) }
        lewat()
    }

    @Test @Config(qualifiers = KANVAS) fun `papan ketik HP mengangkat lembarannya, lalu turun lagi`() {
        buka("kenalan")
        val dulu = adegan.air.atas.t
        papan(660) // 330 dp
        assertEquals("tombolnya berhenti 14 di atas papan ketik", dulu - 312, adegan.air.atas.t, .5f)
        assertEquals(571f - 312 + 24 + 36, adegan.cari("pil")!!.tengahY, .5f)
        papan(0)
        assertEquals(dulu, adegan.air.atas.t, .5f)
    }

    @Test @Config(qualifiers = KANVAS) fun `pertanyaan tanpa isian tidak ikut terangkat papan ketik yang belum selesai menutup`() {
        val k = buka("kenalan:isi")
        papan(660)
        assertEquals(571f - 312, adegan.air.atas.t, .5f)
        k.jadi(Aksi.LanjutKenalan)
        assertEquals(521f, adegan.air.atas.t, .5f)
    }

    @Test @Config(qualifiers = KANVAS) fun `semua yang bisa ditekan di Kenalan punya sebutan atau tulisan`() {
        val k = buka("kenalan:kerja")
        for (langkah in Langkah.entries) {
            k.jadi(Aksi.KeLangkah(langkah))
            aturan.onAllNodes(hasClickAction()).fetchSemanticsNodes().forEach { n ->
                assertTrue("$langkah", listOf(SemanticsProperties.ContentDescription, SemanticsProperties.Text, SemanticsProperties.EditableText).any { n.config.contains(it) })
            }
        }
    }
}
