package id.pribadi.catatuang.layar

import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import id.pribadi.catatuang.Kendali
import id.pribadi.catatuang.inti.Aksi
import id.pribadi.catatuang.inti.Akun
import id.pribadi.catatuang.inti.Keadaan
import id.pribadi.catatuang.inti.Layar
import id.pribadi.catatuang.inti.Status
import id.pribadi.catatuang.rupa.Adegan
import id.pribadi.catatuang.rupa.Jam
import id.pribadi.catatuang.rupa.Ukur
import kotlin.math.abs
import kotlin.math.max
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config

/** Dua app bersebelahan, satu titik per satuan desain. */
private const val BERDUA = "w824dp-h915dp-mdpi"
private const val TUTUP = "Sembunyikan nominal"
private const val BUKA = "Tampilkan nominal"

// Dua app yang isinya sama persis pun berbeda tipis selama bergerak, karena letaknya di gambar berbeda: diukur paling jauh 27, dan paling banyak
// 79 titik yang lebih dari 6. Satu angka yang bocor berarti ratusan titik.
private const val BATAS = 6
private const val BEDA_MAKS = 40
private const val TITIK_MAKS = 120

/** Tombol mata: menyembunyikan semua nominal, kecuali yang sedang diketik. */
class MataTest : PotretLayar() {
    private fun samar(contoh: String) = Contoh.kendali(contoh, jamSentuh = { aturan.mainClock.currentTime }).also { it.jalankan(Aksi.Mata) }
    private fun maju(ms: Long) = aturan.mainClock.advanceTimeBy(ms)

    // ---- potret

    private fun fotoSamar(contoh: String, nama: String, ukur: Ukur, gelap: Boolean = false) { pasang(samar(contoh), ukur, gelap); potret("samar-$nama") }

    @Test @Config(qualifiers = KANVAS) fun beranda() = fotoSamar("beranda:menunggu", "beranda", kanvas)
    @Test @Config(qualifiers = KANVAS) fun berandaGelap() = fotoSamar("beranda:menunggu", "beranda-gelap", kanvas, true)
    @Test fun berandaA55() = fotoSamar("beranda", "beranda-a55", a55)
    @Test fun antriA55() = fotoSamar("beranda:antri", "beranda-antri-a55", a55)
    @Test fun belumA55() = fotoSamar("beranda:belum", "beranda-belum-a55", a55)
    @Test fun pesanA55() = fotoSamar("beranda:pesan", "beranda-pesan-a55", a55)
    @Test fun bayarA55() = fotoSamar("bayar:kurang", "bayar-a55", a55)
    @Test fun bayarGelapA55() = fotoSamar("bayar", "bayar-gelap-a55", a55, true)
    @Test fun transaksiA55() = fotoSamar("transaksi:sisa", "transaksi-a55", a55)
    @Test fun selesaiA55() = fotoSamar("transaksi:selesai", "transaksi-selesai-a55", a55)
    @Test fun batalGelapA55() = fotoSamar("transaksi:batal", "transaksi-batal-gelap-a55", a55, true)
    @Test fun akunA55() = fotoSamar("akun", "akun-a55", a55)
    @Test fun akunGelapA55() = fotoSamar("akun:minus", "akun-gelap-a55", a55, true)
    @Test fun samakanA55() = fotoSamar("samakan:kurang", "samakan-a55", a55)
    @Test fun tertahanA55() = fotoSamar("samakan:menunggu", "samakan-menunggu-a55", a55)
    @Test fun betulkanA55() = fotoSamar("samakan:betulkan", "samakan-betulkan-a55", a55)

    // ---- yang dibaca pembaca layar

    private val nominal = Regex("""\d{1,3}(\.\d{3})+|\d{4,}""")

    private fun simpul(): List<SemanticsNode> = aturan.onAllNodes(SemanticsMatcher("semua") { true }, useUnmergedTree = true).fetchSemanticsNodes()

    private fun bacaan(): List<String> = simpul().flatMap { n ->
        n.config.run {
            getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + getOrNull(SemanticsProperties.ContentDescription).orEmpty() +
                listOfNotNull(getOrNull(SemanticsProperties.EditableText)?.text, getOrNull(SemanticsProperties.InputText)?.text, getOrNull(SemanticsProperties.StateDescription))
        }
    }

    private fun periksaBacaan(contoh: String) {
        val k = samar(contoh)
        pasang(k, a55)
        aturan.waitForIdle()
        val semua = bacaan()
        assertTrue(contoh, semua.size > 5)
        assertTrue("$contoh: matanya ada", BUKA in semua)
        for (t in semua) {
            assertFalse("$contoh masih membaca nominal: $t", nominal.containsMatchIn(t))
            assertFalse("$contoh membaca penandanya: $t", t.any { it in '\uE000'..'\uF8FF' })
        }
    }

    @Test fun `Beranda tidak membaca nominal`() = periksaBacaan("beranda:antri")
    @Test fun `kabar di Beranda tidak membaca nominal`() = periksaBacaan("beranda:pesan")
    @Test fun `Transaksi tidak membaca nominal`() = periksaBacaan("transaksi:sisa")
    @Test fun `Transaksi Selesai tidak membaca nominal`() = periksaBacaan("transaksi:selesai")
    @Test fun `Rincian akun tidak membaca nominal`() = periksaBacaan("akun")
    @Test fun `Samakan yang tertahan tidak membaca nominal`() = periksaBacaan("samakan:menunggu")
    @Test fun `Betulkan tidak membaca nominal`() = periksaBacaan("membetulkan 27")
    @Test fun `saldo lama yang dibetulkan tidak dibaca`() = periksaBacaan("samakan:betulkan")

    // ---- gambarnya: dua catatan dengan nominal yang jauh berbeda harus tampil sama persis

    private lateinit var dua: List<Kendali>
    private lateinit var panggung: List<Adegan>

    private fun Keadaan.kali(n: Long) = copy(
        catatan = catatan.copy(tx = catatan.tx.map { it.copy(n = it.n * n, admin = it.admin * n) }, sama = catatan.sama.map { it.copy(angka = it.angka * n) }),
        tempat = tempat.copy(
            catat = tempat.catat?.run { copy(nominal = "${nominal.toLong() * n}", admin = admin.toLongOrNull()?.let { "${it * n}" }.orEmpty()) },
            sisa = tempat.sisa.toLongOrNull()?.let { "${it * n}" }.orEmpty(), pesan = tempat.pesan.replace(Regex("""\d[\d.]*"""), "7.654.321"),
        ),
    )

    private fun berdua(contoh: String, n: Long = 37, gelap: Boolean = false, sebelum: Keadaan.() -> Keadaan = { this }) {
        dua = listOf(1L, n).map { Contoh.kendali(Contoh.keadaan(contoh).sebelum().kali(it), Contoh.jam(contoh), jamSentuh = { -10_000L }) }
        panggung = List(2) { Adegan(Jam(true)) }
        aturan.mainClock.autoAdvance = false
        aturan.setContent { Row { for (i in 0..1) Box(Modifier.size(412.dp, 915.dp)) { AppSaldo(dua[i], kanvas, gelap, panggung[i]) } } }
        maju(4000)
    }

    private fun lakukan(vararg aksi: Aksi) = ubah { for (k in dua) aksi.forEach(k::jalankan) }

    private var letakBeda = ""
    private var banyakBeda = 0

    /** Selisih warna terbesar antara app kiri dan kanan. */
    private fun beda(): Int {
        val g = aturan.onRoot().captureToImage().asAndroidBitmap()
        assertEquals(824, g.width)
        val kiri = IntArray(412 * g.height); val kanan = IntArray(412 * g.height)
        g.getPixels(kiri, 0, 412, 0, 0, 412, g.height); g.getPixels(kanan, 0, 412, 412, 0, 412, g.height)
        var paling = 0
        val x = ArrayList<Int>(); val y = ArrayList<Int>()
        for (i in kiri.indices) {
            var b = 0
            for (s in intArrayOf(0, 8, 16)) b = max(b, abs((kiri[i] shr s and 255) - (kanan[i] shr s and 255)))
            paling = max(paling, b)
            if (b > BATAS) { x += i % 412; y += i / 412 }
        }
        banyakBeda = x.size
        letakBeda = if (x.isEmpty()) "" else "${x.size} titik, x ${x.min()}..${x.max()}, y ${y.min()}..${y.max()}"
        return paling
    }

    private fun periksaSama(di: String) = beda().let { assertTrue("$di: nominalnya masih bisa dibedakan, sampai $it di $letakBeda", it <= BEDA_MAKS && banyakBeda <= TITIK_MAKS) }

    private fun samaPersis(contoh: String, gelap: Boolean = false, sebelum: Keadaan.() -> Keadaan = { this }) {
        berdua(contoh, gelap = gelap, sebelum = sebelum)
        assertTrue("$contoh: sebelum disembunyikan memang berbeda", beda() > 60)
        lakukan(Aksi.Mata); maju(3000)
        periksaSama(contoh)
        assertFalse(panggung.any { it.jam.sibuk })
    }

    @Test @Config(qualifiers = BERDUA) fun `gambar Beranda sama`() = samaPersis("beranda:antri")
    @Test @Config(qualifiers = BERDUA) fun `gambar Beranda gelap dengan kabar sama`() = samaPersis("beranda:pesan", gelap = true)
    @Test @Config(qualifiers = BERDUA) fun `gambar Bayar sama`() = samaPersis("bayar:nol")
    @Test @Config(qualifiers = BERDUA) fun `gambar Transaksi sama`() = samaPersis("transaksi:sisa")
    @Test @Config(qualifiers = BERDUA) fun `gambar Transaksi Dibatalkan sama`() = samaPersis("transaksi:batal")
    @Test @Config(qualifiers = BERDUA) fun `gambar Rincian akun sama`() = samaPersis("akun")
    @Test @Config(qualifiers = BERDUA) fun `gambar Samakan yang tertahan sama`() = samaPersis("samakan:menunggu")

    @Test @Config(qualifiers = BERDUA) fun `gambar Betulkan sama`() = samaPersis("membetulkan 27")

    @Test @Config(qualifiers = BERDUA) fun `dari Transaksi ke Betulkan dan kembali tidak membocorkan nominalnya`() {
        berdua("transaksi:selesai")
        lakukan(Aksi.Mata); maju(1000)
        jalan("membuka Betulkan", Aksi.Betulkan, 16, 96, 240, 480)
        jalan("menutup Betulkan", Aksi.Kembali, 16, 96, 240, 480)
    }

    /** Di antara dua layar pun angka aslinya tidak boleh kelihatan sekejap. */
    private fun jalan(di: String, aksi: Aksi, vararg waktu: Long = longArrayOf(16, 64, 128, 208, 320, 480, 800)) {
        lakukan(aksi)
        var lalu = 0L
        for (t in waktu) { maju(t - lalu); lalu = t; periksaSama("$di, $t ms") }
        maju(3000)
        periksaSama("$di, sesudah diam")
    }

    @Test @Config(qualifiers = BERDUA) fun `disembunyikan di Bayar, angkanya tidak kelihatan sekejap waktu pulang ke Beranda`() {
        berdua("beranda:menunggu")
        lakukan(Aksi.KeBayar); maju(3000)
        lakukan(Aksi.Mata); maju(1000)
        jalan("pulang dari Bayar", Aksi.Kembali)
    }

    @Test @Config(qualifiers = BERDUA) fun `nominal yang jatuh sesudah Selesai ikut disembunyikan`() {
        berdua("transaksi")
        lakukan(Aksi.Mata); maju(1000)
        jalan("Selesai", Aksi.Selesai, 64, 320)
        jalan("jatuh ke Beranda", Aksi.Kembali, 16, 80, 160, 240, 320, 400, 560)
        assertEquals(Layar.BERANDA, dua[0].keadaan.layar)
    }

    @Test @Config(qualifiers = BERDUA) fun `buka tutup kartu akun tidak membocorkan saldonya`() {
        berdua("beranda")
        lakukan(Aksi.Mata); maju(1000)
        jalan("membuka kartu", Aksi.BukaKartu(Akun.GOPAY), 16, 96, 240, 480)
        jalan("menutup kartu", Aksi.Kembali, 16, 96, 240, 480)
    }


    // ---- sebaliknya: yang seharusnya kelihatan memang kelihatan

    /** Seberapa tajam dan seberapa pekat isi satu petak: selisih terbesar antartitik bersebelahan, dan antara yang paling terang dan paling gelap. */
    private fun petak(kanan: Boolean, x: IntRange, y: IntRange): Pair<Int, Int> {
        val g = aturan.onRoot().captureToImage().asAndroidBitmap()
        fun terang(i: Int, j: Int) = g.getPixel(i + if (kanan) 412 else 0, j) shr 8 and 255
        val semua = y.flatMap { j -> x.map { terang(it, j) } }
        return y.maxOf { j -> x.drop(1).maxOf { abs(terang(it, j) - terang(it - 1, j)) } } to semua.max() - semua.min()
    }

    /** Kiri dibiarkan kelihatan, kanan disembunyikan. Isinya sama persis. */
    private fun periksaBuram(contoh: String, vararg letak: Pair<IntRange, IntRange>) {
        berdua(contoh, n = 1)
        ubah { dua[1].jalankan(Aksi.Mata) }; maju(3000)
        for ((x, y) in letak) {
            val (tajam, pekat) = petak(false, x, y)
            assertTrue("$contoh $x $y: angkanya kelihatan ($tajam, $pekat)", tajam > 70 && pekat > 90)
            val (halus, isi) = petak(true, x, y)
            assertTrue("$contoh $x $y: buram ($halus)", halus < tajam / 2 && halus <= 45)
            assertTrue("$contoh $x $y: tidak kosong ($isi)", isi > 40)
        }
        ubah { dua[1].jalankan(Aksi.Mata) }; maju(3000)
        periksaSama("$contoh ditampilkan lagi")
        assertFalse(panggung.any { it.jam.sibuk })
    }

    @Test @Config(qualifiers = BERDUA) fun `Beranda buram lalu kelihatan lagi`() = periksaBuram("beranda", 110..300 to 188..232, 312..370 to 308..326, 24..110 to 758..786)
    @Test @Config(qualifiers = BERDUA) fun `Transaksi buram lalu kelihatan lagi`() = periksaBuram("transaksi:sisa", 130..290 to 195..245, 330..375 to 378..394)
    @Test @Config(qualifiers = BERDUA) fun `Rincian akun buram lalu kelihatan lagi`() = periksaBuram("akun", 46..200 to 186..224, 330..370 to 314..328)

    @Test @Config(qualifiers = BERDUA) fun `Bayar kelihatan lagi`() = periksaBuram("bayar")
    @Test @Config(qualifiers = BERDUA) fun `Samakan kelihatan lagi`() = periksaBuram("samakan:kurang")

    /** "Hari ini keluar" 0 jauh lebih sempit daripada buramnya. Bergantinya cuma memudar, tidak ikut melar. */
    @Test @Config(qualifiers = BERDUA) fun `angka yang sempit tidak melar waktu matanya ditekan`() {
        berdua("beranda", n = 1) { copy(catatan = catatan.copy(tx = emptyList())) }
        for (kali in 1..2) {
            ubah { dua[1].jalankan(Aksi.Mata) }
            for (t in 1..8) {
                maju(17)
                beda()
                val g = aturan.onRoot().captureToImage().asAndroidBitmap()
                val melar = (180..400).sumOf { x -> (752..790).count { y -> abs((g.getPixel(x, y) shr 8 and 255) - (g.getPixel(x + 412, y) shr 8 and 255)) > 12 } }
                assertTrue("tekanan ke-$kali, bingkai $t: $melar titik jauh di kanan angkanya", melar < 60)
            }
            maju(2000)
        }
    }

    // ---- ditekan

    private fun tekan(sebutan: String) { aturan.onNodeWithContentDescription(sebutan).performTouchInput { click() }; maju(600) }

    private fun pasangDiam(k: Kendali, ukur: Ukur = a55) { aturan.mainClock.autoAdvance = false; pasang(k, ukur); maju(4000) }

    @Test fun `ditekan di Beranda, tetap berlaku di layar lain, dan bisa dibuka lagi di sana`() {
        val k = Contoh.kendali("beranda:menunggu", jamSentuh = { aturan.mainClock.currentTime })
        pasangDiam(k)
        tekan(TUTUP)
        assertTrue(k.keadaan.samar)
        aturan.onNodeWithText("Bayar QRIS").performTouchInput { click() }; maju(1500)
        for (h in "25") aturan.onNodeWithText(h.toString()).performTouchInput { click() }
        aturan.onNodeWithText("000").performTouchInput { click() }; maju(600)
        val semua = bacaan()
        assertTrue("yang diketik tetap jelas: $semua", "Nominal 25.000" in semua)
        assertTrue("saldonya tidak", "Bayar 25.000 lewat GoPay, saldo disembunyikan" in semua)
        tekan(BUKA)
        assertFalse(k.keadaan.samar)
        assertTrue("Bayar 25.000 lewat GoPay, saldo 150.000" in bacaan())
        tekan(TUTUP)
        ubah { k.jalankan(Aksi.Kembali) }; maju(3000)
        assertTrue(bacaan().toString(), "GoPay, saldo disembunyikan, disamakan kemarin" in bacaan())
        tekan(BUKA)
        assertEquals(Layar.BERANDA to false, k.keadaan.layar to k.keadaan.samar)
    }

    private fun isianDiketik() = simpul().mapNotNull { it.config.getOrNull(SemanticsProperties.EditableText)?.text }

    @Test fun `nominal di Transaksi kelihatan selama diketik, lalu disembunyikan lagi`() {
        val k = samar("transaksi")
        pasangDiam(k)
        val n = k.keadaan.transaksi!!.n
        assertFalse(isianDiketik().any { it.any(Char::isDigit) })
        aturan.onNodeWithContentDescription("Nominal disembunyikan, bisa dibetulkan").performTouchInput { click() }; maju(600)
        assertTrue("${isianDiketik()}", isianDiketik().any { it.replace(".", "") == "$n" })
        potret("samar-transaksi-diketik")
        aturan.onNode(isFocused()).performTextInput("0"); maju(100)
        // Menekan matanya juga menyelesaikan ketikan, sama seperti tombol lain.
        tekan(BUKA)
        assertEquals(n * 10, k.keadaan.transaksi!!.n)
        tekan(TUTUP)
        aturan.onNodeWithContentDescription("Nominal disembunyikan, bisa dibetulkan").assertExists()
        assertFalse(isianDiketik().any { it.any(Char::isDigit) })
    }

    /** Tinggi papan ketik HP, dikirim seperti Android mengirimnya. */
    private fun papanKetik(px: Int) {
        ubah {
            val isi = WindowInsetsCompat.Builder().setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, px)).build()
            ViewCompat.dispatchApplyWindowInsets(adegan.tampilan!!.parent as View, isi)
        }
        maju(1000)
    }

    @Test fun `papan ketik ditutup dengan gerakan kembali, isiannya buram lagi tanpa mencatat apa pun`() {
        val k = samar("transaksi:sisa")
        pasangDiam(k)
        val n = k.keadaan.transaksi!!.n
        for (sebutan in listOf("Nominal disembunyikan, bisa dibetulkan", "Sisa saldo sekarang, disembunyikan")) {
            aturan.onNodeWithContentDescription(sebutan).performTouchInput { click() }; maju(600)
            papanKetik(814)
            aturan.onNodeWithContentDescription(sebutan).assertDoesNotExist()
            if ("Nominal" in sebutan) { aturan.onNode(isFocused()).performTextReplacement("7"); maju(100) }
            papanKetik(0)
            aturan.onNodeWithContentDescription(sebutan).assertExists()
            assertFalse(isianDiketik().any { it.any(Char::isDigit) })
            if ("Nominal" in sebutan) {
                assertEquals("angka setengah jadi belum tercatat", n to "7", k.keadaan.transaksi!!.n to k.keadaan.tempat.nominalTx)
                aturan.onNodeWithContentDescription(sebutan).performSemanticsAction(SemanticsActions.OnClick); maju(600)
                assertTrue("dibuka lagi", "7" in isianDiketik())
            }
        }
        assertEquals(7L, k.keadaan.transaksi!!.n)
    }

    @Test fun `nominal setengah jadi yang dipulihkan Android tidak disembunyikan`() {
        run {
            val ketikan = "7"
            val awal = Contoh.keadaan("transaksi").let { it.copy(samar = true, tempat = it.tempat.copy(nominalTx = ketikan)) }
            val k = Contoh.kendali(awal, Contoh.jam("transaksi"), jamSentuh = { aturan.mainClock.currentTime })
            pasangDiam(k)
            assertTrue(ketikan in isianDiketik())
            aturan.onNodeWithText("Makan").performTouchInput { click() }; maju(600)
            assertEquals("sudah diurus, jadi tercatat", 7L, k.keadaan.transaksi!!.n)
            aturan.onNodeWithContentDescription("Nominal disembunyikan, bisa dibetulkan").assertExists()
        }
    }

    @Test fun `isian yang disembunyikan bisa dibuka lewat pembaca layar`() {
        val k = samar("transaksi:sisa")
        pasangDiam(k)
        for (sebutan in listOf("Nominal disembunyikan, bisa dibetulkan", "Sisa saldo sekarang, disembunyikan")) {
            aturan.onNodeWithContentDescription(sebutan).performSemanticsAction(SemanticsActions.OnClick); maju(600)
            aturan.onNodeWithContentDescription(sebutan).assertDoesNotExist()
            assertTrue(isianDiketik().any { it.any(Char::isDigit) })
        }
        aturan.onNodeWithContentDescription("Nominal disembunyikan, bisa dibetulkan").assertExists()
    }

    @Test fun `sisa saldo yang belum diisi tetap mengajak mengetik`() {
        pasangDiam(samar("transaksi"))
        aturan.onNodeWithText("ketik di sini", useUnmergedTree = true).assertExists()
        aturan.onNodeWithContentDescription("Sisa saldo sekarang, disembunyikan").assertDoesNotExist()
    }

    @Test fun `saldo lama yang dibetulkan jelas begitu tutsnya ditekan`() {
        val k = samar("samakan:betulkan")
        pasangDiam(k)
        assertTrue("Saldo disembunyikan" in bacaan())
        val lama = k.keadaan.tempat.angka
        aturan.onNodeWithContentDescription("Hapus angka").performTouchInput { click() }; maju(600)
        assertEquals(lama.dropLast(1), k.keadaan.tempat.angka)
        assertFalse("Saldo disembunyikan" in bacaan())
        potret("samar-samakan-diketik")
        maju(3000)
        assertFalse(adegan.jam.sibuk)
    }

    /** Meleset ke Hapus, lalu diulang di tempat matanya tadi: tidak boleh kena "Yakin hapus?" yang melebar. */
    private fun periksaMeleset(contoh: String) {
        val k = Contoh.kendali(contoh, jamSentuh = { aturan.mainClock.currentTime })
        pasangDiam(k)
        val c = k.keadaan.catatan
        val mata = aturan.onNodeWithContentDescription(TUTUP).fetchSemanticsNode().boundsInRoot
        aturan.onNodeWithText("Hapus").performTouchInput { click() }; maju(600)
        assertTrue(k.keadaan.tempat.yakin)
        for (x in listOf(mata.left + 4, mata.center.x, mata.right - 4)) { aturan.onRoot().performTouchInput { click(Offset(x, mata.center.y)) }; maju(600) }
        assertEquals("tidak ada yang terhapus", c, k.keadaan.catatan)
        assertTrue("matanya yang tertekan, tiga kali", k.keadaan.samar)
    }

    @Test fun `ketukan ulang di tempat mata tidak menghapus transaksi`() = periksaMeleset("transaksi:selesai")
    @Test fun `ketukan ulang di tempat mata tidak menghapus dari Betulkan`() = periksaMeleset("membetulkan 27")
    @Test fun `ketukan ulang di tempat mata tidak menghapus penyamaan`() = periksaMeleset("samakan:betulkan")

    @Test fun `mata di Transaksi tidak pindah tempat waktu Selesai ditekan`() {
        val k = Contoh.kendali("transaksi:kenal", jamSentuh = { aturan.mainClock.currentTime })
        pasangDiam(k)
        fun mata() = aturan.onNodeWithContentDescription(TUTUP).fetchSemanticsNode().boundsInRoot
        val dulu = mata()
        aturan.onNodeWithText("Selesai").performTouchInput { click() }; maju(3000)
        assertEquals(Status.SELESAI, k.keadaan.transaksi!!.status)
        assertEquals(dulu, mata())
    }

    @Test fun `tombol mata tidak menghapus apa pun waktu ditekan sesudah Hapus`() {
        val k = Contoh.kendali("transaksi:selesai", jamSentuh = { aturan.mainClock.currentTime })
        pasangDiam(k)
        aturan.onNodeWithText("Hapus").performTouchInput { click() }; maju(600)
        assertTrue(k.keadaan.tempat.yakin)
        tekan(TUTUP)
        assertFalse(k.keadaan.tempat.yakin)
        assertEquals(Status.SELESAI to Layar.TRANSAKSI, k.keadaan.transaksi!!.status to k.keadaan.layar)
    }

    // ---- letak

    private fun SemanticsNode.kotak() = boundsInRoot.let { val z = 2.625f * a55.skala; Rect(it.left / z, it.top / z, it.right / z, it.bottom / z) }

    private fun periksaLetak(contoh: String, sebelum: Kendali.() -> Unit = {}) {
        val k = samar(contoh)
        k.sebelum()
        pasangDiam(k)
        val semua = simpul()
        val mata = semua.single { BUKA in it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
        val m = mata.kotak()
        assertEquals("$contoh: lebar", 44f, m.width, .5f); assertEquals("$contoh: tinggi", 44f, m.height, .5f)
        assertTrue("$contoh: $m di dalam layar", m.left >= 0 && m.right <= 412f && m.top >= a55.bilahAtas)
        for (n in semua) {
            if (n.id == mata.id) continue
            val judul = n.config.getOrNull(SemanticsProperties.Heading) != null && k.keadaan.layar != Layar.BERANDA
            if (!judul && n.config.getOrNull(SemanticsActions.OnClick) == null) continue
            val b = n.kotak()
            if (b.width < 1 || b.height < 1) continue
            val tindih = m.intersect(b)
            assertTrue("$contoh: mata $m menimpa ${n.config.getOrNull(SemanticsProperties.ContentDescription) ?: n.config.getOrNull(SemanticsProperties.Text)} $b", tindih.width <= 1f || tindih.height <= 4f)
        }
        tekan(BUKA)
        assertFalse("$contoh: bisa ditekan", k.keadaan.samar)
    }

    @Test fun `letak di Beranda`() = periksaLetak("beranda")
    @Test fun `letak di Beranda dengan satu yang menunggu`() = periksaLetak("beranda:menunggu")
    @Test fun `letak di Beranda dengan tiga yang menunggu`() = periksaLetak("beranda:antri")
    @Test fun `letak di Beranda dengan enam yang menunggu`() = periksaLetak("uji:enam")
    @Test fun `letak di Beranda yang belum lengkap`() = periksaLetak("beranda:belum")
    @Test fun `letak di Bayar`() = periksaLetak("bayar")
    @Test fun `letak di Transaksi`() = periksaLetak("transaksi")
    @Test fun `letak di Transaksi yang ada Hapus-nya`() = periksaLetak("transaksi:selesai")
    @Test fun `letak di Transaksi dengan Yakin hapus`() = periksaLetak("transaksi:selesai") { jalankan(Aksi.Hapus) }
    @Test fun `letak di Rincian akun`() = periksaLetak("akun")
    @Test fun `letak di Samakan`() = periksaLetak("samakan:kurang")
    @Test fun `letak di Samakan di sebelah tombol kembali`() = periksaLetak("samakan:betulkan")
    @Test fun `letak di Betulkan`() = periksaLetak("membetulkan 27")
    @Test fun `letak di Betulkan dengan Yakin hapus`() = periksaLetak("membetulkan 27") { jalankan(Aksi.Hapus) }
    @Test fun `letak di Samakan yang tertahan`() = periksaLetak("samakan:menunggu")

    @Test fun `stiker Semua saldo tetap di tengah`() {
        pasangDiam(Contoh.kendali("beranda"))
        val stiker = aturan.onNodeWithText("Semua saldo").fetchSemanticsNode().kotak()
        assertEquals(206f, stiker.center.x, .6f)
        val mata = aturan.onNodeWithContentDescription(TUTUP).fetchSemanticsNode().kotak()
        assertEquals(stiker.center.y, mata.center.y, .6f)
        assertEquals(10f, mata.left + 12f - stiker.right, 1f)
    }
}
