package id.pribadi.catatuang.layar

import android.util.TypedValue
import android.view.Window
import androidx.activity.compose.LocalActivity
import id.pribadi.catatuang.Kendali
import id.pribadi.catatuang.R
import id.pribadi.catatuang.inti.Aksi
import id.pribadi.catatuang.inti.Akun
import id.pribadi.catatuang.inti.Layar
import id.pribadi.catatuang.inti.Tampil
import id.pribadi.catatuang.layar.Contoh.lakukan
import id.pribadi.catatuang.rupa.Adegan
import id.pribadi.catatuang.rupa.Jam
import id.pribadi.catatuang.rupa.PaletGelap
import id.pribadi.catatuang.rupa.PaletTerang
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.core.view.WindowCompat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

/** Dari layar pembuka Android ke layar pertama. */
class PembukaTest : PotretLayar() {
    private lateinit var pembuka: Pembuka
    private var dilepas = 0
    private lateinit var jendela: Window

    /** Jam sentuhnya jam tes, supaya jeda 300 ms benar-benar ikut diuji. */
    private fun kendali(contoh: String) = Contoh.kendali(contoh, jamSentuh = { aturan.mainClock.currentTime })

    private fun buka(k: Kendali, gelap: Boolean = false, hidup: Boolean = true) {
        adegan = Adegan(Jam(hidup))
        pembuka = Pembuka(adegan, menunggu = true)
        aturan.mainClock.autoAdvance = false
        aturan.setContent { jendela = LocalActivity.current!!.window; AppSaldo(k, a55, gelap, adegan, pembuka) }
        maju(80)
    }

    /** Android menyerahkan layar pembukanya, dengan ikon 192 dp di tengah layar. */
    private fun lepas(padaLepas: () -> Unit = {}) = ubah {
        pembuka.buka(Tirai(a55.lebarDp / 2 * 2.625f, a55.tinggiDp / 2 * 2.625f, 192 * 2.625f) { dilepas++; padaLepas() })
    }

    /** Layar polos: air dan semua kartu di luar layar, isinya tidak ada. */
    private fun periksaKosong(vararg isi: String) {
        assertTrue("airnya di luar layar: ${adegan.air.atas.x}", adegan.air.atas.x > a55.tinggi + 300)
        for (id in listOf("bsi", "livin", "brimo", "dana", "shopee", "gopay")) assertTrue("kartu $id di luar layar: ${atasKartu(id)}", atasKartu(id) >= a55.tinggi)
        for (n in isi) assertEquals(n, null, adegan.cari(n)?.pemilik)
    }

    private fun bilah() = WindowCompat.getInsetsController(jendela, jendela.decorView).run { isAppearanceLightStatusBars to isAppearanceLightNavigationBars }

    private fun maju(ms: Long) = aturan.mainClock.advanceTimeBy(ms)
    private fun atasKartu(id: String) = adegan.cari("kartu-$id")!!.let { it.tengahY - it.h / 2 }

    /** Letak semua yang ada di Beranda, untuk dibandingkan dengan Beranda yang dibuka tanpa pembuka. */
    private fun letak() = listOf("kartu-bsi", "kartu-livin", "kartu-brimo", "kartu-dana", "kartu-shopee", "kartu-gopay", "total", "pil-atas")
        .associateWith { n -> adegan.cari(n)!!.let { listOf(it.tengahX, it.tengahY, it.lebarKini, it.tinggiKini) } }

    @Test fun `tetesnya jatuh, airnya naik, lalu kartunya muncul`() {
        buka(Contoh.kendali("beranda:menunggu"))
        maju(4000) // kertas Menunggu-nya selesai berayun
        val tertutup = letak() // utuh di belakang tirai
        assertFalse(adegan.jam.sibuk)
        assertTrue(atasKartu("gopay") < adegan.air.atas.x)
        potret("pembuka-tertutup")

        lepas { periksaKosong("total") } // waktu tirainya dibuang, layarnya sudah persis sama: latar polos dan tetesnya
        assertEquals("belum ada bingkai yang digambar", 0, dilepas)
        maju(16); potret("pembuka-0")
        maju(32)
        assertEquals(1, dilepas)
        var lalu = 48L
        for (t in listOf(160L, 352L, 480L, 640L)) { maju(t - lalu); lalu = t; potret("pembuka-$t") }
        maju(5000)
        assertFalse("semuanya diam", adegan.jam.sibuk)
        assertEquals("Beranda-nya sama dengan yang tadi di belakang tirai", tertutup, letak())
        assertEquals(1, dilepas)
        potret("pembuka-akhir")
    }

    @Test fun `ketukan 300 ms pertama diabaikan, sesudah itu Bayar QRIS bisa ditekan`() {
        val k = kendali("beranda")
        buka(k)
        lepas()
        maju(496)
        assertEquals(Pembuka.Babak.SELESAI, pembuka.babak)
        aturan.onNodeWithText("Bayar QRIS").performClick()
        maju(16)
        assertEquals("tombolnya baru saja muncul", Layar.BERANDA, k.keadaan.layar)
        maju(480) // lewat juga dari jeda ketukan ganda
        aturan.onNodeWithText("Bayar QRIS").performClick()
        maju(16)
        assertEquals(Layar.BAYAR, k.keadaan.layar)
        maju(5000)
        assertFalse(adegan.jam.sibuk)
        assertEquals(airBayar(a55).atas, adegan.air.atas.x)
    }

    /** Sentuhan tembus layar pembuka Android, dan yang di belakangnya belum kelihatan. */
    @Test fun `ketukan selagi tirainya menutup tidak menekan apa pun`() {
        val k = kendali("beranda")
        buka(k)
        for (tombol in listOf(aturan.onNodeWithText("Bayar QRIS"), aturan.onAllNodesWithContentDescription("GoPay", substring = true).onFirst())) {
            tombol.performTouchInput { click() }
            maju(480)
        }
        assertEquals(Layar.BERANDA, k.keadaan.layar)
        lepas()
        maju(5000)
        assertEquals(Layar.BERANDA, k.keadaan.layar)
    }

    @Test fun `ketukan di halo selagi tirainya menutup tidak melewatinya`() {
        val k = Contoh.baru()
        buka(k)
        aturan.onNodeWithContentDescription(Tampil.HALO).performTouchInput { click() }
        maju(100)
        assertEquals(Layar.HALO, k.keadaan.layar)
    }

    @Test fun `tirai yang terlambat datang tidak meninggalkan kartu yang sedang dibuka`() {
        val k = kendali("beranda")
        buka(k)
        maju(3000)
        ubah { k.lakukan(Aksi.BukaKartu(Akun.GOPAY)) }
        maju(48) // layar lamanya masih memudar
        lepas { periksaKosong("total") }
        maju(48); potret("pembuka-telat-akun")
        assertEquals(1, dilepas)
        maju(6000)
        assertEquals(Layar.AKUN, k.keadaan.layar)
        assertFalse(adegan.jam.sibuk)
        assertEquals(airAkun(a55).atas, adegan.air.atas.x)
    }

    @Test fun `ikon bilah HP berganti waktu airnya lewat, bukan sebelumnya`() {
        buka(Contoh.baru())
        lepas { assertEquals("di atas latar polos ikonnya gelap", true to true, bilah()) }
        var lama = 0
        while (adegan.air.atas.x > a55.bilahAtas || pembuka.babak != Pembuka.Babak.SELESAI) {
            maju(16)
            assertTrue("airnya tidak pernah sampai", lama++ < 200)
            val y = adegan.air.atas.x
            if (dilepas > 0) assertEquals("air di $y", (y > a55.bilahAtas) to (y >= a55.tinggi), bilah())
        }
        maju(3000)
        assertEquals("di atas air ikonnya putih", false to false, bilah())
    }

    @Test fun `kertas yang sedang berayun di belakang tirai tidak meninggalkan bekas`() {
        buka(Contoh.kendali("beranda:menunggu"))
        assertTrue("tirainya dibuka selagi kertasnya masih berayun", adegan.jam.sibuk)
        lepas { periksaKosong("total") }
        maju(48); potret("pembuka-berayun-0")
        maju(6000)
        assertFalse(adegan.jam.sibuk)
    }

    @Test fun `mode gelap`() {
        buka(Contoh.kendali("beranda"), gelap = true)
        lepas { periksaKosong("total") }
        maju(48); potret("pembuka-gelap-0")
        maju(304); potret("pembuka-gelap-352")
        maju(200); potret("pembuka-gelap-552")
    }

    @Test fun `pertama kali dibuka airnya naik memenuhi layar lalu halo ditulis`() {
        buka(Contoh.baru())
        lepas { periksaKosong("halo") }
        maju(48); potret("pembuka-halo-0")
        assertEquals(1, dilepas)
        maju(432); potret("pembuka-halo-480")
        maju(5000)
        assertEquals(airHalo(a55).atas, adegan.air.atas.x)
        aturan.onNodeWithContentDescription(Tampil.HALO).assertIsDisplayed()
        assertTrue("ajakannya sudah muncul", adegan.cari("ajak") != null)
        potret("pembuka-halo-akhir")
    }

    @Test fun `kenalan yang belum selesai juga lewat pembuka`() {
        val k = Contoh.baru().lakukan(Aksi.MulaiKenalan)
        buka(k)
        lepas { periksaKosong("nama-aku") }
        maju(6000)
        assertEquals(1, dilepas)
        assertEquals(Layar.KENALAN, k.keadaan.layar)
        assertFalse(adegan.jam.sibuk)
        potret("pembuka-kenalan-akhir")
        ubah { k.jalankan(Aksi.LewatiSemua) }
        maju(5000)
        assertEquals(Layar.BERANDA, k.keadaan.layar)
        assertTrue(atasKartu("gopay") < adegan.air.atas.x)
    }

    @Test fun `tanpa layar pembuka dari Android app-nya tetap tampil dan bisa dipakai`() {
        val k = Contoh.kendali("beranda")
        buka(k)
        maju(3000)
        assertEquals(Layar.BERANDA, k.keadaan.layar)
        aturan.onNodeWithText("Bayar QRIS").performClick()
        maju(2000)
        assertEquals(Layar.BAYAR, k.keadaan.layar)
        // Tirainya baru datang sesudah layarnya berpindah: tetap sampai di layar yang sedang dibuka.
        lepas()
        maju(6000)
        assertEquals(1, dilepas)
        assertEquals(Layar.BAYAR, k.keadaan.layar)
        assertEquals(airBayar(a55).atas, adegan.air.atas.x)
        potret("pembuka-telat")
    }

    @Test fun `animasi yang dimatikan di HP langsung menampilkan layarnya`() {
        buka(Contoh.kendali("beranda"), hidup = false)
        assertFalse(pembuka.menunggu)
        lepas()
        assertEquals("tirainya langsung dibuang", 1, dilepas)
        maju(100)
        aturan.onNodeWithText("Bayar QRIS").assertIsDisplayed()
        assertTrue(atasKartu("gopay") < adegan.air.atas.x)
    }

    @Test fun `tirai kedua langsung dibuang`() {
        buka(Contoh.kendali("beranda"))
        lepas(); lepas()
        assertEquals(1, dilepas)
        maju(3000)
        assertEquals(2, dilepas)
        lepas()
        assertEquals(3, dilepas)
        assertEquals(Pembuka.Babak.SELESAI, pembuka.babak)
    }

    // ---- sama dengan yang digambar Android

    @Test fun `bentuk tetesnya sama dengan ikon di layar pembuka Android`() {
        val x = RuntimeEnvironment.getApplication().resources.getXml(R.drawable.tetes)
        var jalur: String? = null
        while (x.next() != XmlPullParser.END_DOCUMENT) if (x.eventType == XmlPullParser.START_TAG && x.name == "path") jalur = x.getAttributeValue("http://schemas.android.com/apk/res/android", "pathData")
        assertEquals(JALUR_TETES, jalur)
    }

    private fun periksaTema(latar: Int, air: Int) {
        val app = RuntimeEnvironment.getApplication()
        app.setTheme(R.style.Tema_Saldo)
        val v = TypedValue()
        assertTrue(app.theme.resolveAttribute(android.R.attr.windowSplashScreenBackground, v, true))
        assertEquals(latar, v.data)
        assertTrue(app.theme.resolveAttribute(android.R.attr.windowSplashScreenAnimatedIcon, v, false))
        assertEquals(R.drawable.tetes, v.data)
        assertEquals(air, app.getColor(R.color.air))
    }

    @Test fun `warna layar pembuka sama dengan warna app, terang`() = periksaTema(PaletTerang.latar.toArgb(), PaletTerang.panel.toArgb())

    @Test @Config(qualifiers = "+night") fun `warna layar pembuka sama dengan warna app, gelap`() = periksaTema(PaletGelap.latar.toArgb(), PaletGelap.panel.toArgb())
}
