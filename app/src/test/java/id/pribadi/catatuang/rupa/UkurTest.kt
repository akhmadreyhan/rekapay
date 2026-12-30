package id.pribadi.catatuang.rupa

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UkurTest {
    private val kanvas = Ukur(412f, 915f)
    private val a55 = Ukur(1080 / 2.625f, 2340 / 2.625f, 34f, 48f)
    private val a55Geser = a55.copy(bilahBawahDp = 16f)
    private val semua = listOf(kanvas, a55, a55Geser, a55.copy(bilahBawahDp = 24f), Ukur(360f, 780f, 30f, 48f), Ukur(412f, 980f, 24f, 20f), Ukur(411f, 891f, 52f, 48f))

    @Test fun `di kanvas desain tidak ada yang bergeser`() {
        assertEquals(0f, kanvas.geserBawah, 0f)
        assertEquals(0f, kanvas.geserAtas, 0f)
        val b = kanvas.beranda(0, true)
        assertEquals(704f, b.air, 0f); assertEquals(152f, b.total, .01f); assertEquals(284f, b.kartu, .01f); assertEquals(66f, b.jarakKartu, .01f)
        assertEquals(172f, kanvas.antara(172f, 76f, 332f), .01f)
        for (n in 0..4) for (ada in listOf(true, false)) {
            val s = kanvas.beranda(n, ada)
            assertEquals("kartu $n $ada", when (n) { 0 -> if (ada) 284f else 330f; 1 -> 308f; 2 -> 352f; else -> 378f }, s.kartu, .01f)
            assertEquals(when (n) { 0 -> if (ada) 66f else 74f; 1 -> 57f; 2 -> 52f; else -> 47f }, s.jarakKartu, .01f)
        }
    }

    @Test fun `tombol bawah selalu minimal 12 dp di atas bilah navigasi`() {
        semua.forEach { u ->
            val utama = (u.tinggi - u.bawah(883f) - u.bilahBawah) * u.skala
            val ubin = (u.tinggi - u.bawah(885f) - u.bilahBawah) * u.skala
            assertTrue("$u tombol utama $utama", utama >= 11.99f)
            assertTrue("$u ubin $ubin", ubin >= 11.99f)
        }
    }

    @Test fun `di A55 semuanya naik sama jauh`() {
        assertEquals(52.4f, a55.geserBawah, .2f)
        assertEquals(a55.geserBawah, 632f - a55.bawah(632f), .001f)
        assertEquals(a55.geserBawah, 823f - a55.bawah(823f), .001f)
        assertEquals(0f, a55.geserAtas, 0f) // bilah status 34 dp masih di atas tombol di y 52
        assertTrue("navigasi geser menggeser lebih sedikit", a55Geser.geserBawah < 25f)
    }

    @Test fun `kepala tidak pernah masuk bilah status`() = semua.forEach { u -> assertTrue("$u", u.atasAman >= u.bilahAtas + 7.99f) }

    @Test fun `nominal di Bayar tetap di antara kepala dan papan angka`() = semua.forEach { u ->
        val y = u.antara(172f, 76f, 332f)
        assertTrue("$u atas", y >= u.atas(96f) - .01f)
        assertTrue("$u bawah ${y + 76} ${u.bawah(332f)}", y + 76 <= u.bawah(332f) + .01f)
    }

    @Test fun `kartu Beranda merapat tanpa bertumpuk dengan jumlah, antrean, dan air`() {
        for (u in listOf(kanvas, a55, a55Geser)) for (n in 0..4) for (ada in listOf(true, false)) {
            val s = u.beranda(n, ada)
            val tinggiTotal = if (n > 2) 83f else if (n == 0 && !ada) 103f else 93f
            val bawahAntre = u.atas(when (n) { 0 -> 96f; 1 -> 174f; 2 -> 216f; 3 -> 268f; else -> 274f })
            assertTrue("$u $n jumlah", s.total >= bawahAntre + 4f)
            assertTrue("$u $n kartu", s.kartu >= s.total + tinggiTotal + 4f)
            assertTrue("$u $n jarak ${s.jarakKartu}", s.jarakKartu >= 41f)
            assertTrue("$u $n air ${s.air - s.kartu - 6 * s.jarakKartu}", s.air - (s.kartu + 6 * s.jarakKartu) >= 16.9f)
        }
        val s = a55.beranda(0, true)
        println("A55 Beranda: $s, geser ${a55.geserBawah}")
        assertTrue(s.jarakKartu in 57f..62f)
    }

    @Test fun `papan ketik menaikkan lembaran Kenalan saja`() {
        val u = a55.denganPapanKetik(300f)
        assertTrue(u.tinggi - u.bawah(883f) >= 300f / u.skala + 11.9f)
        assertEquals(a55, a55.denganPapanKetik(0f))
    }
}
