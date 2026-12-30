package id.pribadi.catatuang.rupa

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Angka pembandingnya dihasilkan dengan menjalankan air.js. */
class AirTest {
    private val adegan = Adegan(Jam(true))
    private val air = adegan.air.apply { atur(632f, 266f, 853f) }

    @Test fun `bentuk diam tepinya sama dengan air_js`() =
        listOf(0f to 634.418f, 60f to 635.774f, 206f to 625.140f, 333f to 636.037f, 412f to 626.266f).forEach { (x, y) -> assertEquals(y, air.tepi(x), .002f) }

    @Test fun `medan dan tepinya sama dengan air_js selagi bergelombang`() {
        air.gelombang(110f, 720f, 25f, 900f, 70f, .52f)
        air.gelombang(266f, 853f, 10f, 900f, 36f, .14f)
        repeat(9) { air.langkah(1f / 60) }
        // air.js mengambil bentuk gelombangnya dari tabel berlangkah .01, jadi bedanya boleh sampai sepersepuluh.
        listOf(Triple(110f, 700f, -1.130f), Triple(200f, 640f, 16.053f), Triple(266f, 700f, 14.101f), Triple(330f, 800f, -2.924f), Triple(40f, 860f, 13.216f))
            .forEach { (x, y, n) -> assertEquals(n, air.dorong(x, y), .15f) }
        listOf(0f to 634.418f, 60f to 633.587f, 206f to 614.086f, 333f to 636.762f, 412f to 626.266f).forEach { (x, y) -> assertEquals(y, air.tepi(x), .1f) }
        repeat(200) { air.langkah(1f / 60) }
        assertEquals(0, air.jumlah)
    }

    @Test fun `paling banyak lima gelombang, yang dibuang yang paling lemah`() {
        air.gelombang(10f, 700f, kuat = 3f)
        repeat(4) { air.gelombang(100f + it, 700f, kuat = 20f) }
        air.gelombang(300f, 700f, kuat = 12f)
        assertEquals(5, air.jumlah)
        assertFalse(air.gx.any { it == 10f })
        assertTrue(air.gx.any { it == 300f })
    }

    @Test fun `air kembali diam sendiri`() {
        air.selesai(266f, 853f)
        air.atur(704f, 206f, 853f)
        var n = 0
        while (adegan.langkah(1f / 120) && n < 5000) n++
        assertTrue("diam sesudah $n bingkai", n < 120 * 6)
        assertEquals(704f, air.atas.x, 0f)
        assertEquals("bentuk diamnya selalu sama", 0f, air.fase.x, 0f)
        assertEquals(air.tepiDiam(100f), air.tepi(100f), 0f)
    }

    @Test fun `sentuhan di atas permukaan tidak mengirim gelombang`() {
        air.sentuh(200f, 500f)
        assertEquals(0, air.jumlah)
        air.sentuh(200f, 760f)
        assertEquals(1, air.jumlah)
    }

    @Test fun `animasi HP dimatikan, airnya langsung di tempat`() {
        val b = Adegan(Jam(false)).air
        b.atur(632f, 266f, 853f); b.atur(704f, 206f, 800f, 100f)
        b.selesai(100f, 720f); b.alir(1); b.ketikan(true)
        assertEquals(704f, b.atas.x, 0f); assertEquals(206f, b.pusatX.x, 0f); assertEquals(100f, b.jangkau.x, 0f)
        assertEquals(0, b.jumlah); assertEquals(0f, b.fase.x, 0f)
    }
}
