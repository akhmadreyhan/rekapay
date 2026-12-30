package id.pribadi.catatuang.rupa

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** Angka pembandingnya dihasilkan dengan menjalankan kelas Pegas di dasar.js dan rumus redaman di gerak.js. */
class PegasTest {
    private fun cocok(p: Pegas, langkah: List<Float>, acuan: List<Pair<Float, Float>>) {
        langkah.zip(acuan).forEach { (dt, a) ->
            p.langkah(dt)
            assertEquals(a.first, p.x, .003f)
            assertEquals(a.second, p.v, .03f)
        }
    }

    @Test fun `sama dengan dasar_js waktu mantul`() = cocok(
        Pegas(100f, .5f, .42f).ke(0f), listOf(1f / 120, 1f / 60, .05f, .05f, .1f, .2f),
        listOf(99.46790f to -125.7428f, 95.50855f to -341.3157f, 67.66728f to -703.4960f, 31.15756f to -708.3281f, -17.89967f to -229.8823f, -3.44490f to 145.6300f),
    )

    @Test fun `sama dengan dasar_js waktu redamnya satu dan sudah punya kecepatan`() = cocok(
        Pegas(0f, .36f, 1f).apply { v = 50f }.ke(34f), listOf(1f / 120, 1f / 60, .05f, .05f, .1f),
        listOf(.68685f to 111.5716f, 3.24082f to 185.5955f, 13.80988f to 205.6422f, 22.49857f to 139.4433f, 30.92240f to 43.0247f),
    )

    @Test fun `jeda habis di tengah langkah`() = cocok(
        Pegas(34f, .28f, .52f).ke(0f, tunda = .03f), listOf(1f / 60, 1f / 60, 1f / 60, .05f),
        listOf(34f to 0f, 33.90735f to -54.8547f, 31.09939f to -264.5509f, 12.31773f to -384.3479f),
    )

    @Test fun `hasilnya sama di laju bingkai mana pun`() {
        val a = Pegas(300f, .5f, .5f).ke(0f); val b = Pegas(300f, .5f, .5f).ke(0f)
        repeat(24) { a.langkah(1f / 120) }
        repeat(6) { b.langkah(1f / 30) }
        assertEquals(a.x, b.x, .05f)
        assertEquals(a.v, b.v, .5f)
    }

    @Test fun `berhenti tepat di tujuan`() {
        val p = Pegas(100f, .5f, .42f).ke(0f)
        var n = 0
        while (!p.diam && n < 5000) { p.langkah(1f / 120); n++ }
        assertTrue("berhenti sesudah $n langkah", abs(n - 191) <= 2)
        assertEquals(0f, p.x, 0f)
    }

    @Test fun `dipotong di tengah jalan meneruskan letak dan kecepatan`() {
        val p = Pegas(0f, .5f, .6f).ke(100f)
        repeat(12) { p.langkah(1f / 120) }
        val x = p.x; val v = p.v
        assertTrue(v > 0f)
        p.ke(-50f)
        assertEquals(x, p.x, 0f); assertEquals(v, p.v, 0f)
        p.langkah(1f / 1000)
        assertTrue("masih terbawa ke arah lama sebentar", p.x > x)
        assertFalse(p.diam)
    }

    @Test fun `redaman dari jarak`() {
        val kenyal = mapOf(1f to .357857f, 20f to .357857f, 60f to .357857f, 150f to .521397f, 300f to .602498f, 623f to .654960f, 900f to .672048f)
        val tulisan = mapOf(1f to .357857f, 20f to .434167f, 60f to .614289f, 150f to .698295f, 300f to .767213f, 623f to .819271f, 900f to .839636f)
        kenyal.forEach { (j, r) -> assertEquals(r, kenyal(j), .00002f) }
        tulisan.forEach { (j, r) -> assertEquals(r, kenyalTulisan(j), .00002f) }
        assertEquals(.413591f, kenyalUkuran(100f, 200f), .00002f)
        assertEquals(.440441f, kenyalUkuran(-68f, 112f), .00002f)
    }

    @Test fun `kekakuan sama dengan tabel serah-terima`() {
        mapOf(.5f to 158, .56f to 126, .4f to 247, .44f to 204, .18f to 1218, .36f to 305, .28f to 504, .2f to 987).forEach { (r, k) -> assertEquals(k.toFloat(), kekakuan(r), 1f) }
        val s = pegasCompose<Float>(.5f, .42f)
        assertEquals(.42f, s.dampingRatio, 0f)
        assertEquals(kekakuan(.5f), s.stiffness, 0f)
    }
}
