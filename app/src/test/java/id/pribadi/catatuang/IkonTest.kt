package id.pribadi.catatuang

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import java.io.File
import kotlin.math.abs
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** Ikon dan nama app, dibandingkan dengan berkas logo dari desain (logo-rekapay, 30 Des 2026). */
@RunWith(RobolectricTestRunner::class)
class IkonTest {
    private val app: Application get() = RuntimeEnvironment.getApplication()
    private val ikon get() = app.getDrawable(app.applicationInfo.icon) as AdaptiveIconDrawable

    /** Satu lapisan utuh 108 x 108 dp, [sisi] titik. */
    private fun gambar(sisi: Int, geser: Int, kanvas: Int, vararg lapisan: Drawable) = Bitmap.createBitmap(kanvas, kanvas, Bitmap.Config.ARGB_8888).also { b ->
        val c = Canvas(b)
        lapisan.forEach { it.setBounds(geser, geser, geser + sisi, geser + sisi); it.draw(c) }
    }

    private fun simpan(nama: String, b: Bitmap) {
        val f = File("build/potret/$nama.png").apply { parentFile!!.mkdirs() }
        f.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun `nama tampilannya Rekapay dan nama paketnya tetap`() {
        assertEquals("Rekapay", app.packageManager.getApplicationLabel(app.applicationInfo).toString())
        assertEquals("id.pribadi.catatuang", app.packageName)
    }

    @Test fun `ikonnya sama dengan pratinjau dari desain`() {
        // Yang kelihatan di HP adalah 72 dp di tengah kanvas 108 dp; pratinjaunya persis bagian itu.
        val jadi = gambar(768, -128, 512, ikon.background, ikon.foreground)
        val desain = javaClass.getResourceAsStream("/ikon-pratinjau.png")!!.use { BitmapFactory.decodeStream(it) }
        assertEquals(512, desain.width); assertEquals(512, desain.height)
        var jumlah = 0L; var jauh = 0
        for (y in 0 until 512) for (x in 0 until 512) {
            val a = jadi.getPixel(x, y); val b = desain.getPixel(x, y)
            val beda = maxOf(abs(Color.red(a) - Color.red(b)), abs(Color.green(a) - Color.green(b)), abs(Color.blue(a) - Color.blue(b)))
            jumlah += beda; if (beda > 48) jauh++
        }
        assertTrue("rata-rata beda ${jumlah / 262144.0}", jumlah / 262144.0 < .5)
        assertTrue("$jauh titik jauh beda", jauh < 260)
    }

    @Test fun `gambarnya di dalam lingkaran aman 66 dan di tengah`() {
        listOf(ikon.foreground, ikon.monochrome!!).forEach { lapisan ->
            val b = gambar(1080, 0, 1080, lapisan)
            var jauh = 0.0; var kiri = 1080; var kanan = 0; var atas = 1080; var bawah = 0
            for (y in 0 until 1080) for (x in 0 until 1080) if (Color.alpha(b.getPixel(x, y)) > 127) {
                jauh = maxOf(jauh, hypot(x + .5 - 540, y + .5 - 540)); kiri = minOf(kiri, x); kanan = maxOf(kanan, x); atas = minOf(atas, y); bawah = maxOf(bawah, y)
            }
            assertTrue("terjauh ${jauh / 10} dp", jauh <= 331)
            assertEquals(listOf(270, 270, 809, 809), listOf(kiri, atas, kanan, bawah))
        }
    }

    @Test fun `ikon bertema bentuknya sama dengan yang berwarna`() {
        assertNotNull(ikon.monochrome)
        val a = gambar(432, 0, 432, ikon.foreground); val b = gambar(432, 0, 432, ikon.monochrome!!)
        // Jalurnya sama persis. Empat bidang terpisah dan satu bidang gabungan dibulatkan sedikit berbeda di tepinya (di Chrome sampai 10).
        var beda = 0
        for (y in 0 until 432) for (x in 0 until 432) beda = maxOf(beda, abs(Color.alpha(a.getPixel(x, y)) - Color.alpha(b.getPixel(x, y))))
        assertTrue("beda terbesar $beda", beda <= 16)
    }

    @Test fun `potret lapisan ikon`() {
        simpan("ikon-berwarna", gambar(432, 0, 432, ikon.background, ikon.foreground))
        simpan("ikon-satu-warna", gambar(432, 0, 432, ikon.monochrome!!))
        simpan("ikon-dari-android", gambar(288, 0, 288, ikon))
    }
}
