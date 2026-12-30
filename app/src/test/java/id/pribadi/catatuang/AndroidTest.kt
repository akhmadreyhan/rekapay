package id.pribadi.catatuang

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Looper
import androidx.lifecycle.ViewModelProvider
import id.pribadi.catatuang.inti.Aksi
import id.pribadi.catatuang.inti.Akun
import id.pribadi.catatuang.inti.HasilBaca
import id.pribadi.catatuang.inti.Kenalan
import id.pribadi.catatuang.inti.Layar
import id.pribadi.catatuang.inti.Penyimpanan
import id.pribadi.catatuang.inti.Simpanan
import id.pribadi.catatuang.inti.Status
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController

/** Bagian yang bicara langsung dengan Android: app lain, hidup matinya app, dan isi manifes. */
@RunWith(RobolectricTestRunner::class)
class AndroidTest {
    private val app: Application get() = RuntimeEnvironment.getApplication()
    private val folder get() = File(app.filesDir, "catatan")

    @Before fun siapkan() {
        shadowOf(app).checkActivities(true) // app yang tidak ada benar-benar gagal dibuka
        Penyimpanan(folder).tulis(Simpanan(kenalan = Kenalan(selesai = true)))
    }

    private fun pasang(akun: Akun, scanner: Boolean = false) {
        val nama = ComponentName(akun.paket, akun.paket + ".Utama")
        val paket = shadowOf(app.packageManager)
        paket.addActivityIfNotPresent(nama)
        paket.addIntentFilterForActivity(nama, IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
        if (scanner) paket.addIntentFilterForActivity(nama, IntentFilter(Intent.ACTION_VIEW).apply {
            addCategory(Intent.CATEGORY_DEFAULT); addDataScheme(Uri.parse(akun.tautanScan!!).scheme!!)
        })
    }

    // ---- app lain

    @Test fun `GoPay dibuka langsung di scannernya`() {
        pasang(Akun.GOPAY, scanner = true)
        assertTrue(AppLainAndroid(app).buka(Akun.GOPAY))
        val niat = shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, niat.action)
        assertEquals(Akun.GOPAY.tautanScan, niat.dataString)
        assertEquals(Akun.GOPAY.paket, niat.`package`)
    }

    @Test fun `GoPay yang tidak kenal tautannya dibuka biasa`() {
        pasang(Akun.GOPAY)
        assertTrue(AppLainAndroid(app).buka(Akun.GOPAY))
        val niat = shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_MAIN, niat.action)
        assertEquals(Akun.GOPAY.paket, niat.component!!.packageName)
    }

    @Test fun `app yang tidak ada tidak bisa dibuka`() {
        pasang(Akun.DANA)
        val lain = AppLainAndroid(app)
        assertEquals(setOf(Akun.DANA), lain.terpasang())
        assertTrue(lain.buka(Akun.DANA))
        assertFalse(lain.buka(Akun.GOPAY))
        assertFalse(lain.buka(Akun.BSI))
    }

    // ---- hidup matinya app

    private fun diam() = shadowOf(Looper.getMainLooper()).idle()
    private fun buka(): ActivityController<UtamaActivity> = Robolectric.buildActivity(UtamaActivity::class.java).setup().also { diam() }
    private val ActivityController<UtamaActivity>.kendali get() = ViewModelProvider(get())[UtamaViewModel::class.java].kendali
    private fun Kendali.bayar(akun: Akun) = listOf(Aksi.KeBayar, Aksi.Tuts("5"), Aksi.Tuts("000"), Aksi.BayarLewat(akun, terpasang())).forEach(::jalankan)
    private fun diBerkas() = (Penyimpanan(folder).baca() as HasilBaca.Ada).isi

    @Test fun `app yang dimatikan sesudah ke belakang tidak kehilangan pembayarannya`() {
        pasang(Akun.DANA)
        val a = buka()
        a.kendali.bayar(Akun.DANA)
        a.pause().stop()
        assertEquals(Status.MENUNGGU, diBerkas().catatan.tx.single().status)
        assertEquals(Layar.TRANSAKSI, diBerkas().tempat!!.layar)
        a.destroy()
        val b = buka()
        assertEquals("dibuka baru dari ikon", Layar.BERANDA, b.kendali.keadaan.layar)
        assertEquals(5_000L, b.kendali.keadaan.catatan.tx.single().n)
    }

    @Test fun `layar yang dibuat ulang Android mempertahankan isiannya`() {
        pasang(Akun.DANA)
        val a = buka()
        a.kendali.bayar(Akun.DANA)
        a.kendali.jalankan(Aksi.KetikSisa("75000"))
        a.recreate(); diam()
        assertEquals(Layar.TRANSAKSI, a.kendali.keadaan.layar)
        assertEquals("75000", a.kendali.keadaan.tempat.sisa)
    }

    @Test fun `app yang dipulihkan Android sesudah lama ditinggal mulai dari Beranda`() {
        pasang(Akun.DANA)
        val a = buka()
        a.kendali.bayar(Akun.DANA)
        a.pause().stop().destroy()
        val isi = diBerkas()
        for ((menit, layar) in listOf(50 to Layar.TRANSAKSI, 61 to Layar.BERANDA)) {
            Penyimpanan(folder).tulis(isi.copy(tempat = isi.tempat!!.copy(ditinggal = isi.tempat!!.ditinggal!! - menit * 60_000)))
            val b = Robolectric.buildActivity(UtamaActivity::class.java).setup(Bundle()).also { diam() }
            assertEquals("$menit menit", layar, b.kendali.keadaan.layar)
            assertEquals(Status.MENUNGGU, b.kendali.keadaan.catatan.tx.single().status)
            b.pause().stop().destroy()
        }
    }

    @Test fun `pembuka cuma diputar kalau app-nya dibuka baru`() {
        assertTrue(buka().get().pembuka.menunggu)
        val dilanjutkan = Robolectric.buildActivity(UtamaActivity::class.java).setup(Bundle()).also { diam() }
        assertFalse("sepulang dari app bank", dilanjutkan.get().pembuka.menunggu)
    }

    @Test fun `mode gelap berganti tanpa membuat ulang layarnya`() {
        val a = buka()
        val layar = a.get()
        RuntimeEnvironment.setQualifiers("+night")
        a.configurationChange(app.resources.configuration); diam()
        assertSame(layar, a.get())
        assertEquals(Layar.BERANDA, a.kendali.keadaan.layar)
    }

    @Test fun `tombol kembali Android pulang ke Beranda, lalu keluar dari app`() {
        val a = buka()
        a.kendali.jalankan(Aksi.KeBayar); diam()
        a.get().onBackPressedDispatcher.onBackPressed(); diam()
        assertEquals(Layar.BERANDA, a.kendali.keadaan.layar)
        assertFalse(a.get().isFinishing)
        a.get().onBackPressedDispatcher.onBackPressed(); diam()
        assertEquals("app-nya ditinggal, bukan pindah layar", Layar.BERANDA, a.kendali.keadaan.layar)
    }

    // ---- manifes dan kode sumber (T2, T4 sampai T7)

    @Test fun `app tidak meminta izin apa pun dan datanya tidak ikut dicadangkan`() {
        val paket = app.packageManager.getPackageInfo(app.packageName, PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()))
        assertNull("izin: ${paket.requestedPermissions?.toList()}", paket.requestedPermissions?.takeIf { it.isNotEmpty() })
        assertEquals("allowBackup", 0, paket.applicationInfo!!.flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
    }

    @Test fun `semua app yang dipakai terdaftar di manifes`() {
        val manifes = File("src/main/AndroidManifest.xml").readText()
        for (paket in Akun.entries.map { it.paket } + "id.co.bri.brimons") assertTrue(paket, "<package android:name=\"$paket\" />" in manifes)
    }

    @Test fun `tidak ada yang menulis ke log`() {
        val terlarang = Regex("""android\.util\.Log\b|\bLog\.[dewiv]\(|\bprintln\(|\bprintStackTrace\(|\bTimber\b""")
        val berkas = listOf("src/main", "../inti/src/main").flatMap { File(it).walk().filter { f -> f.extension == "kt" } }
        assertTrue("kode sumbernya terbaca", berkas.size > 15)
        assertEquals(emptyList<String>(), berkas.filter { terlarang.containsMatchIn(it.readText()) }.map { it.name })
    }
}
