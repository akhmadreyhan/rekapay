package id.pribadi.catatuang.rupa

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

/** Yang gampang rusak tanpa kelihatan di potret: isian uang, tekanan yang tertinggal, pembaca layar, dan kerja tiap bingkai. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w412dp-h915dp-xhdpi")
class JagaRupaTest {
    @get:Rule val aturan = createComposeRule()
    private val ukur = Ukur(412f, 915f)
    private var layar by mutableStateOf("a")
    private val adegan = Adegan(Jam(true))

    private fun pasang(isi: @Composable () -> Unit) = pasang({}, isi)

    private fun pasang(dek: @Composable () -> Unit, isi: @Composable () -> Unit) {
        aturan.mainClock.autoAdvance = false
        aturan.setContent { Panggung(layar, ukur.air(704f), ukur = ukur, gelap = false, adegan = adegan, dek = { dek() }) { isi() } }
        maju(100)
    }

    private fun maju(ms: Long) = aturan.mainClock.advanceTimeBy(ms)
    private fun ubah(f: () -> Unit) = aturan.runOnUiThread { f(); Snapshot.sendApplyNotifications() }

    // ---- isian uang

    private fun tempel(teks: String): String {
        val isi = TextFieldState()
        pasang { Isian(isi, "ketik di sini", "Sisa saldo", Modifier.di(16f, 300f, 200f), angka = true) }
        aturan.onNode(hasSetTextAction()).performTextReplacement(teks)
        maju(100)
        return isi.text.toString().substringBefore(',')
    }

    @Test fun `sen yang ditempel tidak ikut jadi rupiah`() = assertEquals("899000", tempel("Rp899.000,00"))
    @Test fun `gaya Inggris yang ditempel tetap benar`() = assertEquals("899000", tempel("899,000.00"))
    @Test fun `lebih dari sembilan angka ditolak seluruhnya`() = assertEquals("", tempel("1.250.000.000"))

    @Test fun `koma diketik satu per satu tidak menempel ke rupiahnya`() {
        val isi = TextFieldState()
        pasang { Isian(isi, "ketik di sini", "Sisa saldo", Modifier.di(16f, 300f, 200f), angka = true) }
        for (h in "899000,50") { aturan.onNode(hasSetTextAction()).performTextInput(h.toString()); maju(16) }
        assertEquals("899000", isi.text.toString().substringBefore(','))
    }

    @Test fun `angka bisa disisipkan di tengah, dan yang ditolak tidak mengubah apa pun`() {
        val isi = TextFieldState("899000")
        pasang { Isian(isi, "ketik di sini", "Sisa saldo", Modifier.di(16f, 300f, 200f), angka = true) }
        val n = aturan.onNode(hasSetTextAction())
        n.performSemanticsAction(SemanticsActions.SetSelection) { it(3, 3, true) }
        maju(32)
        assertEquals("kursornya bisa dipindah", TextRange(3), isi.selection)
        n.performTextInput("5"); maju(32)
        assertEquals("8995000", isi.text.toString())
        assertEquals(TextRange(4), isi.selection)
        n.performTextInput("000"); maju(32)
        assertEquals("melewati sembilan angka: ditolak seluruhnya", "8995000", isi.text.toString())
        assertEquals("kursornya tetap di tempat", TextRange(4), isi.selection)
        assertEquals("8.995.000", n.fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
    }

    // ---- tekanan

    @Test fun `tombol yang masih ditekan waktu layarnya berganti tidak tertinggal kecil`() {
        pasang { TombolKaca("Tekan $layar", "tombol", Modifier.di(20f, 750f, 120f, 60f)) {} }
        aturan.onNodeWithText("Tekan a").performTouchInput { down(center) }
        maju(100)
        assertTrue(adegan.cari("tombol")!!.tekan.x < .97f)
        ubah { layar = "b" }
        maju(3000)
        assertEquals(1f, adegan.cari("tombol")!!.tekan.x, 0f)
        assertFalse(adegan.jam.sibuk)
    }

    // ---- air dan kartu

    @Test fun `menyentuh air membuat tumpukan kartu mengangguk lalu diam lagi`() {
        val akun = listOf("bsi", "livin", "brimo", "dana", "shopee", "gopay")
        pasang({ akun.forEachIndexed { i, id -> KartuAkun(id, id, "", "1", Modifier.di(22f, 284f + i * 66, 368f, 66f)) {} } }) {}
        aturan.onRoot().performTouchInput { down(androidx.compose.ui.geometry.Offset(206 * density, 760 * density)); up() }
        var atas = 0f; var bawah = 0f
        repeat(20) { maju(16); atas = maxOf(atas, abs(adegan.cari("kartu-bsi")!!.y.x)); bawah = maxOf(bawah, abs(adegan.cari("kartu-gopay")!!.y.x)) }
        assertTrue("yang dalam lebih kelihatan: $atas, $bawah", bawah > atas * 2 && bawah in .5f..6f)
        maju(3000)
        assertFalse(adegan.jam.sibuk)
        // Disentuh di atas air: diam.
        aturan.onRoot().performTouchInput { down(androidx.compose.ui.geometry.Offset(206 * density, 120 * density)); up() }
        maju(32)
        assertEquals(0f, adegan.cari("kartu-gopay")!!.y.x, 0f)
    }

    @Test fun `kartu yang naik lagi goyangnya belasan satuan saja, makin ke depan makin kecil`() {
        val akun = listOf("bsi", "livin", "brimo", "dana", "shopee", "gopay")
        var naik by mutableStateOf(false)
        pasang({
            akun.forEachIndexed { i, id -> KartuAkun(id, id, "", "1", Modifier.di(22f, if (naik) 284f + i * 66 else 770f + i * 2, 368f, 66f), aktif = naik, susul = susulKartuNaik(i)) {} }
        }) {}
        ubah { naik = true }
        val lewat = FloatArray(6)
        repeat(120) { maju(8); akun.forEachIndexed { i, id -> lewat[i] = maxOf(lewat[i], -adegan.cari("kartu-$id")!!.y.x) } }
        akun.indices.forEach { assertEquals("kartu ke-$it", 17 - it * 1.6f, lewat[it], .8f) }
    }

    // ---- pembaca layar

    @Test fun `sebutan menggantikan isinya, bukan dibaca bersama isinya`() {
        pasang { UbinAkun("dana", "DANA", "80.000", Modifier.di(16f, 750f), tanda = "nggak cukup", sebutan = "Bayar pakai DANA, saldo 80.000, nggak cukup") {} }
        aturan.onNodeWithContentDescription("Bayar pakai DANA, saldo 80.000, nggak cukup").assertIsEnabled()
        assertEquals(0, aturan.onAllNodesWithText("DANA").fetchSemanticsNodes().size)
    }

    @Test fun `kartu yang tenggelam tidak dibaca, kartu yang dibuka dibaca sekali`() {
        pasang({
            KartuAkun("bsi", "BSI", "9 hari lalu", "375.000", Modifier.di(22f, 770f, 368f, 60f), aktif = false) {}
            KartuAkun("gopay", "GoPay", "kemarin", "150.000", Modifier.di(22f, 108f, 368f, 140f), BentukKartu.BUKA, aktif = false) {}
        }) {}
        assertEquals(0, aturan.onAllNodesWithText("BSI").fetchSemanticsNodes().size)
        assertEquals(listOf("GoPay", "kemarin", "150.000"), aturan.onNodeWithText("GoPay").fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text })
    }

    @Test fun `isian membawa petunjuknya tanpa menutupi nilainya`() {
        val isi = TextFieldState("140000")
        pasang { Isian(isi, "ketik di sini", "Sisa saldo", Modifier.di(16f, 300f, 200f), angka = true) }
        val n = aturan.onNode(hasSetTextAction()).fetchSemanticsNode().config
        assertFalse(n.contains(SemanticsProperties.ContentDescription))
        assertEquals("Sisa saldo", n[SemanticsProperties.HintText])
    }

    @Test fun `judul layar ditandai sebagai judul`() {
        pasang { JudulLayar("Bayar QRIS") }
        aturan.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).assertExists()
    }

    // ---- kerja tiap bingkai

    @Test fun `selagi kartu dibuka, ditutup, dan warnanya berganti tidak ada komposisi ulang tiap bingkai`() {
        var buka by mutableStateOf(false)
        var batal by mutableStateOf(false)
        val isi = TextFieldState("a")
        aturan.mainClock.autoAdvance = false
        aturan.setContent {
            Panggung("a", ukur.air(704f), ukur = ukur, gelap = false, batal = batal, adegan = adegan, dek = {
                val bentuk = if (buka) BentukKartu.BUKA else BentukKartu.TUMPUK
                KartuAkun("gopay", "GoPay", "kemarin", "150.000", Modifier.di(22f, if (buka) 108f else 500f, 368f, if (buka) 140f else 66f), bentuk) {}
            }) {
                Isian(isi, "contoh", "Nama", Modifier.di(16f, 300f, 200f))
                TombolUtama("Selesai", Modifier.di(136f, 823f), aktif = buka) {}
            }
        }
        maju(100)
        fun hitung(apa: String, f: () -> Unit) {
            ubah(f)
            maju(48)
            val awal = perubahan()
            repeat(6) { maju(16) }
            assertEquals("$apa: komposisi ulang selama enam bingkai", 0, perubahan() - awal)
            maju(3000)
        }
        hitung("dibuka") { buka = true }
        hitung("ditutup") { buka = false }
        hitung("dibatalkan") { batal = true }
    }

    private fun perubahan(): Long = aturan.runOnUiThread { Recomposer.runningRecomposers.value.sumOf { it.changeCount } }

    @Test fun `mengatur air yang sudah di tempat tidak membangunkan jam`() {
        pasang {}
        ubah { adegan.air.atur(704f, 266f, 853f, 1200f) }
        assertFalse(adegan.jam.sibuk)
    }

    @Test fun `digulir bukan berpindah`() {
        lateinit var gulir: ScrollState
        pasang {
            gulir = rememberScrollState()
            Column(Modifier.di(0f, 100f, 412f, 300f).verticalScroll(gulir)) {
                Spacer(Modifier.height(150.dp))
                Box(Modifier.size(100.dp, 40.dp).benda("baris", sisa = false))
                Spacer(Modifier.height(600.dp))
            }
        }
        val b = adegan.cari("baris")!!
        val y = b.tengahY
        ubah { gulir.dispatchRawDelta(80f) }
        aturan.waitForIdle()
        maju(16)
        assertEquals("letaknya ikut", y - 40f, b.tengahY, .6f)
        assertEquals("tanpa pegas", 0f, b.y.x, 0f)
        assertFalse(adegan.jam.sibuk)
    }
}
