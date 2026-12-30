package id.pribadi.catatuang.layar

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.Dialog
import android.app.TimePickerDialog
import android.content.DialogInterface
import android.os.Looper
import android.view.View
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.AnnotatedString
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import id.pribadi.catatuang.Kendali
import id.pribadi.catatuang.inti.Aksi
import id.pribadi.catatuang.inti.Aku
import id.pribadi.catatuang.inti.Akun
import id.pribadi.catatuang.inti.BarisCatat
import id.pribadi.catatuang.inti.Catatan
import id.pribadi.catatuang.inti.Jenis
import id.pribadi.catatuang.inti.Keadaan
import id.pribadi.catatuang.inti.Kelompok
import id.pribadi.catatuang.inti.Kenalan
import id.pribadi.catatuang.inti.Layar
import id.pribadi.catatuang.inti.Penyamaan
import id.pribadi.catatuang.inti.PilihanWaktu
import id.pribadi.catatuang.inti.Status
import id.pribadi.catatuang.inti.Tampil
import id.pribadi.catatuang.inti.Tempat
import id.pribadi.catatuang.inti.keluar
import id.pribadi.catatuang.inti.nilaiUang
import id.pribadi.catatuang.inti.saldo
import id.pribadi.catatuang.inti.tidakTercatat
import id.pribadi.catatuang.rupa.Adegan
import id.pribadi.catatuang.rupa.Benda
import id.pribadi.catatuang.rupa.Ukur
import id.pribadi.catatuang.rupa.ingatAdegan
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowToast

private const val PENDEK = "w360dp-h640dp-xhdpi"
private const val MENIT = 60_000L

/** Layar Catat sendiri dan Betulkan (F6). */
class CatatLayarTest : PotretLayar() {
    private val pendek = Ukur(360f, 640f, 24f, 48f)

    // ---- potret, namanya sama dengan nomor fotonya

    @Test @Config(qualifiers = KANVAS) fun sendiri() = foto("catat:sendiri", "catat-01-sendiri", kanvas)
    @Test @Config(qualifiers = KANVAS) fun sendiriGelap() = foto("catat:sendiri", "catat-01-sendiri-gelap", kanvas, gelap = true)
    @Test @Config(qualifiers = KANVAS) fun pindah() = foto("catat:pindah", "catat-03-pindah", kanvas)
    @Test @Config(qualifiers = KANVAS) fun pindahGelap() = foto("catat:pindah", "catat-03-pindah-gelap", kanvas, gelap = true)
    @Test @Config(qualifiers = KANVAS) fun masuk() = foto("catat:masuk", "catat-04-masuk", kanvas)
    @Test @Config(qualifiers = KANVAS) fun masukGelap() = foto("catat:masuk", "catat-04-masuk-gelap", kanvas, gelap = true)
    @Test @Config(qualifiers = KANVAS) fun kelompok() = foto("catat:kelompok", "catat-05-kelompok", kanvas)
    @Test @Config(qualifiers = KANVAS) fun kelompokGelap() = foto("catat:kelompok", "catat-05-kelompok-gelap", kanvas, gelap = true)
    @Test @Config(qualifiers = KANVAS) fun lupa() = foto("catat:ragu", "catat-07-lupa", kanvas)
    @Test @Config(qualifiers = KANVAS) fun lupaGelap() = foto("catat:ragu", "catat-07-lupa-gelap", kanvas, gelap = true)
    @Test @Config(qualifiers = KANVAS) fun tanya() = foto(keadaanSatu(), "catat-tanya", kanvas)
    @Test @Config(qualifiers = KANVAS) fun tanyaGelap() = foto(keadaanSatu(), "catat-tanya-gelap", kanvas, gelap = true)
    @Test @Config(qualifiers = KANVAS) fun tanyaTiga() = foto(keadaanTiga(), "catat-tanya-tiga", kanvas)
    @Test @Config(qualifiers = KANVAS) fun tanyaTigaGelap() = foto(keadaanTiga(), "catat-tanya-tiga-gelap", kanvas, gelap = true)
    @Test @Config(qualifiers = KANVAS) fun betulkan() = foto(kendali("membetulkan 27"), "catat-betulkan", kanvas)
    @Test @Config(qualifiers = KANVAS) fun betulkanGelap() = foto(kendali("membetulkan 27"), "catat-betulkan-gelap", kanvas, gelap = true)
    @Test @Config(qualifiers = KANVAS) fun samar() = foto(samar("membetulkan 27"), "catat-samar", kanvas)
    @Test @Config(qualifiers = KANVAS) fun samarGelap() = foto(samar("membetulkan 27"), "catat-samar-gelap", kanvas, gelap = true)

    @Test fun sendiriA55() = foto("catat:sendiri", "catat-01-sendiri-a55", a55)
    @Test fun pindahA55() = foto("catat:pindah", "catat-03-pindah-a55", a55)
    @Test fun masukA55() = foto("catat:masuk", "catat-04-masuk-a55", a55)
    @Test fun kelompokA55() = foto("catat:kelompok", "catat-05-kelompok-a55", a55)
    @Test fun lupaA55() = foto("catat:ragu", "catat-07-lupa-a55", a55)
    @Test fun tanyaA55() = foto(keadaanSatu(), "catat-tanya-a55", a55)
    @Test fun tanyaTigaA55() = foto(keadaanTiga(), "catat-tanya-tiga-a55", a55)
    @Test fun betulkanA55() = foto(kendali("membetulkan 27").lalu(Aksi.Hapus), "catat-betulkan-a55", a55)
    @Test fun samarA55() = foto(samar("membetulkan 27"), "catat-samar-a55", a55)

    /** Yang paling tinggi: Dibatalkan dengan kelompok terbuka, dan Pindah dengan dua pertanyaan. */
    @Test fun batalA55() = foto(kendali("membetulkan 15").lalu(Aksi.BukaBaris(BarisCatat.KELOMPOK)), "catat-batal-a55", a55)
    @Test fun tanyaDuaA55() = foto(keadaanDua(), "catat-tanya-dua-a55", a55)
    @Test @Config(qualifiers = PENDEK) fun sendiriPendek() = foto("catat:sendiri", "catat-pendek-sendiri", pendek)
    @Test @Config(qualifiers = PENDEK) fun batalPendek() = foto(kendali("membetulkan 15").lalu(Aksi.BukaBaris(BarisCatat.KELOMPOK)), "catat-pendek-batal", pendek)
    @Test @Config(qualifiers = PENDEK) fun tanyaDuaPendek() = foto(keadaanDua(), "catat-pendek-tanya-dua", pendek)

    private fun foto(kendali: Kendali, nama: String, ukur: Ukur, gelap: Boolean = false) { pasang(kendali, ukur, gelap); aturan.waitForIdle(); potret(nama) }

    // ---- keadaan contoh

    private fun kendali(contoh: String) = Contoh.kendali(contoh, jamSentuh = { aturan.mainClock.currentTime })
    private fun samar(contoh: String) = kendali(contoh).lalu(Aksi.Mata)
    private fun Kendali.lalu(vararg aksi: Aksi) = apply { aksi.forEach(::jalankan) }

    private val kini = Contoh.jam("beranda")

    /** Beranda dengan saldo yang disamakan [menitLalu]. Tanpa transaksi apa pun. */
    private fun catatan(vararg sama: Triple<Akun, Long, Long>): Kendali {
        val isi = sama.mapIndexed { i, (akun, menitLalu, angka) -> Penyamaan(i + 1L, akun, kini - menitLalu * MENIT, angka) }
        return Contoh.kendali(Keadaan(Catatan(nomor = isi.size.toLong(), sama = isi), Aku(), Kenalan(selesai = true), Tempat()), kini, jamSentuh = { aturan.mainClock.currentTime })
    }

    private val sehari = 24 * 60L
    private fun keadaanSatu() = kendali("catat lupa ")
    private fun keadaanTiga() = catatan(Triple(Akun.GOPAY, sehari, 100_000), Triple(Akun.GOPAY, 124, 80_000), Triple(Akun.GOPAY, 14, 80_000))
        .lalu(Aksi.KeCatat, Aksi.CatatNominal("20000"), Aksi.CatatToko("Parkir stasiun"), Aksi.CatatAkun(Akun.GOPAY))
    private fun keadaanDua() = catatan(Triple(Akun.GOPAY, sehari, 200_000), Triple(Akun.DANA, sehari, 50_000), Triple(Akun.GOPAY, 40, 150_000), Triple(Akun.DANA, 25, 100_000))
        .lalu(Aksi.KeCatat, Aksi.CatatNominal("50000"), Aksi.CatatJenis(Jenis.PINDAH), Aksi.CatatAkun(Akun.GOPAY), Aksi.CatatKe(Akun.DANA))

    // ---- jari

    private fun tekan(n: SemanticsNodeInteraction) {
        aturan.mainClock.advanceTimeBy(600) // melewati penjaga ketukan ganda
        n.performTouchInput { click() }
        aturan.waitForIdle()
    }

    private fun tekan(teks: String) = tekan(aturan.onNodeWithText(teks))
    private fun sebutan(teks: String) = aturan.onNodeWithContentDescription(teks)
    private fun isian(petunjuk: String) = aturan.onNode(SemanticsMatcher.expectValue(SemanticsProperties.HintText, petunjuk))
    private fun isi(petunjuk: String) = isian(petunjuk).fetchSemanticsNode().config[SemanticsProperties.EditableText].text
    private fun ketik(petunjuk: String, teks: String) { tekan(isian(petunjuk)); isian(petunjuk).performTextReplacement(teks); aturan.waitForIdle() }

    private val Kendali.catat get() = keadaan.tempat.catat!!
    private fun buka(k: Kendali, ukur: Ukur = a55) = k.also { pasang(it, ukur); aturan.waitForIdle() }

    // ---- alur

    @Test fun `K11 tiket dicatat sendiri dari tombol Catat di Beranda`() {
        val k = buka(catatan(Triple(Akun.GOPAY, sehari, 150_000)))
        tekan("Catat")
        assertEquals(Layar.CATAT, k.keadaan.layar)
        aturan.onNodeWithText("Isi nominalnya dulu").assertIsNotEnabled()
        ketik("Nominal", "5000")
        ketik("Toko", "Go Transit")
        aturan.onNodeWithText("Pilih akunnya dulu").assertIsNotEnabled()
        tekan("GoPay")
        aturan.onNodeWithText("GoPay").assertDoesNotExist()
        tekan(sebutan("Kelompok, boleh dilewati"))
        tekan("Transport")
        sebutan("Kelompok, Transport").assertExists()
        tekan("Simpan")
        assertEquals(Layar.BERANDA, k.keadaan.layar)
        assertEquals(145_000L, k.keadaan.catatan.saldo(Akun.GOPAY))
        val x = k.keadaan.catatan.tx.single()
        assertEquals(listOf(Status.SELESAI, "Go Transit", Kelompok.TRANSPORT, 5_000L), listOf(x.status, x.toko, x.kel, x.n))
        assertEquals(5_000L, k.keadaan.catatan.keluar().total)
        aturan.onNodeWithText("GoPay sekarang 145.000").assertExists()
    }

    @Test fun `K12 tarik tunai dengan biaya admin`() {
        val k = buka(catatan(Triple(Akun.BRIMO, sehari, 1_000_000)))
        tekan("Catat")
        ketik("Nominal", "300000")
        ketik("Biaya admin", "7500")
        tekan("BRImo")
        tekan(sebutan("Kelompok, boleh dilewati"))
        tekan("Tarik tunai")
        tekan("Simpan")
        assertEquals(692_500L, k.keadaan.catatan.saldo(Akun.BRIMO))
        assertEquals(307_500L, k.keadaan.catatan.keluar().total)
        assertEquals(Kelompok.TUNAI, k.keadaan.catatan.tx.single().kel)
    }

    /** 12.00 terpotong tanpa dicatat, 12.03 disamakan, 12.04 dicatat tanpa menyentuh Waktu. */
    private fun tiketTelat(): Kendali {
        val k = buka(catatan(Triple(Akun.GOPAY, sehari, 150_000), Triple(Akun.GOPAY, 1, 145_000)))
        tekan("Catat")
        ketik("Nominal", "5000")
        tekan("GoPay")
        aturan.onNodeWithText("Sebelum atau sesudah?").assertIsNotEnabled()
        return k
    }

    @Test fun `K13 dijawab sebelum, saldonya tetap`() {
        val k = tiketTelat()
        sebutan("Sebelum GoPay disamakan").assertIsNotSelected()
        tekan(sebutan("Sebelum GoPay disamakan"))
        sebutan("Sebelum GoPay disamakan").assertIsSelected()
        assertEquals("menjawab belum menyimpan", Layar.CATAT, k.keadaan.layar)
        tekan("Simpan")
        assertEquals(listOf(145_000L, 0L, 5_000L), k.keadaan.catatan.run { listOf(saldo(Akun.GOPAY), tidakTercatat(), keluar().total) })
    }

    @Test fun `K14 jawabannya diganti jadi sesudah`() {
        val k = tiketTelat()
        tekan(sebutan("Sebelum GoPay disamakan"))
        tekan(sebutan("Sesudah GoPay disamakan"))
        sebutan("Sebelum GoPay disamakan").assertIsNotSelected()
        tekan("Simpan")
        assertEquals(listOf(140_000L, 5_000L, 5_000L), k.keadaan.catatan.run { listOf(saldo(Akun.GOPAY), tidakTercatat(), keluar().total) })
    }

    @Test fun `Barusan yang ditekan sendiri tidak ditanya`() {
        val k = tiketTelat()
        tekan(sebutan("Waktu, barusan"))
        tekan("Barusan")
        sebutan("Sebelum GoPay disamakan").assertDoesNotExist()
        tekan("Simpan")
        assertEquals(140_000L, k.keadaan.catatan.saldo(Akun.GOPAY))
    }

    @Test fun `pindah antarakun, tujuannya terbuka sendiri`() {
        val k = buka(catatan(Triple(Akun.GOPAY, sehari, 200_000), Triple(Akun.DANA, sehari, 50_000)))
        tekan("Catat")
        ketik("Nominal", "50000")
        tekan("Pindah")
        aturan.onNodeWithText("boleh kosong", useUnmergedTree = true).assertDoesNotExist()
        tekan("GoPay")
        sebutan("Ke akun, pilih dulu").assertExists()
        assertEquals("yang tersisa cuma di barisnya sendiri", 0, aturan.onAllNodesWithText("GoPay").fetchSemanticsNodes().size)
        tekan("DANA")
        tekan("Simpan")
        assertEquals(listOf(150_000L, 100_000L, 0L), k.keadaan.catatan.run { listOf(saldo(Akun.GOPAY), saldo(Akun.DANA), keluar().total) })
    }

    @Test fun `dua pertanyaan pindah dijawab satu per satu`() {
        val k = buka(keadaanDua())
        tekan(sebutan("Sebelum GoPay disamakan"))
        aturan.onNodeWithText("Sebelum atau sesudah?").assertIsNotEnabled()
        tekan(sebutan("Sebelum DANA disamakan"))
        tekan("Simpan")
        assertEquals(listOf(150_000L, 100_000L), k.keadaan.catatan.run { listOf(saldo(Akun.GOPAY), saldo(Akun.DANA)) })
    }

    @Test fun `uang masuk tanpa biaya admin dan kelompok`() {
        val k = buka(catatan(Triple(Akun.DANA, sehari, 50_000)))
        tekan("Catat")
        tekan("Masuk")
        isian("Biaya admin").assertDoesNotExist()
        ketik("Nominal", "250000")
        ketik("Dari siapa", "Budi Contoh")
        tekan("DANA")
        sebutan("Kelompok, boleh dilewati").assertDoesNotExist()
        tekan("Simpan")
        assertEquals(listOf(300_000L, 0L), k.keadaan.catatan.run { listOf(saldo(Akun.DANA), keluar().total) })
        assertEquals("Budi Contoh", k.keadaan.catatan.tx.single().toko)
    }

    @Test fun `Lupa jam dan Kemarin mengganti waktunya`() {
        val k = buka(kendali("catat:kelompok"))
        tekan(sebutan("Waktu, Hari ini, 10.15"))
        tekan("Lupa jam")
        assertEquals(PilihanWaktu.LUPA, k.catat.waktu)
        sebutan("Waktu, hari ini, lupa jamnya").assertExists()
        tekan(sebutan("Waktu, hari ini, lupa jamnya"))
        aturan.onNodeWithText("Lupa jam").assertIsSelected()
        tekan("Kemarin")
        assertEquals(PilihanWaktu.KEMARIN, k.catat.waktu)
    }

    // ---- tanggal

    private fun dialog(): Dialog = ShadowDialog.getLatestDialog()
    private fun AlertDialog.tekan(tombol: Int) { aturan.runOnUiThread { getButton(tombol).performClick() }; shadowOf(Looper.getMainLooper()).idle(); aturan.waitForIdle() }
    private fun jam(tgl: Int, jam: Int, menit: Int) = LocalDateTime.of(2026, 12, tgl, jam, menit).atZone(ZoneId.of("Asia/Jakarta")).toInstant().toEpochMilli()

    private fun bukaTanggal(k: Kendali): DatePickerDialog {
        tekan(aturan.onNode(hasContentDescription("Waktu, ", substring = true)))
        tekan(sebutan("Pilih tanggal dan jam"))
        assertEquals("belum ada yang berubah", BarisCatat.WAKTU, k.catat.buka)
        return dialog() as DatePickerDialog
    }

    @Test fun `tanggal dan jam dipilih lewat dialog Android`() {
        val k = buka(kendali("catat:kelompok"))
        val d = bukaTanggal(k)
        assertEquals("mulai dari waktu yang tampil", listOf(2026, 11, 27), d.datePicker.run { listOf(year, month, dayOfMonth) })
        val batas = java.time.Instant.ofEpochMilli(d.datePicker.maxDate).atZone(ZoneId.systemDefault()).toLocalDate()
        assertEquals("paling akhir hari ini", java.time.LocalDate.of(2026, 12, 27), batas)
        aturan.runOnUiThread { d.updateDate(2026, 11, 20) }
        d.tekan(DialogInterface.BUTTON_POSITIVE)
        val j = dialog() as TimePickerDialog
        aturan.runOnUiThread { j.updateTime(9, 5) }
        j.tekan(DialogInterface.BUTTON_POSITIVE)
        assertEquals(PilihanWaktu.PASTI to jam(20, 9, 5), k.catat.waktu to k.catat.t)
        sebutan("Waktu, 20 Des, 09.05").assertExists()
        assertNull("barisnya tertutup lagi", k.catat.buka)
        assertFalse(d.isShowing || j.isShowing)
    }

    @Test fun `tanggal yang dibatalkan tidak mengubah apa pun`() {
        val k = buka(kendali("catat:sendiri"))
        val d = bukaTanggal(k)
        val dulu = k.keadaan
        d.tekan(DialogInterface.BUTTON_NEGATIVE)
        assertEquals(dulu, k.keadaan)
        assertFalse(d.isShowing)
        // Batal di jamnya juga membatalkan tanggalnya.
        tekan(sebutan("Pilih tanggal dan jam"))
        (dialog() as DatePickerDialog).run { aturan.runOnUiThread { updateDate(2026, 11, 20) }; tekan(DialogInterface.BUTTON_POSITIVE) }
        (dialog() as TimePickerDialog).tekan(DialogInterface.BUTTON_NEGATIVE)
        assertEquals(dulu, k.keadaan)
    }

    @Test fun `jam yang belum lewat diberi tahu, lalu ditanyakan lagi`() {
        val k = buka(kendali("catat:kelompok"))
        bukaTanggal(k).tekan(DialogInterface.BUTTON_POSITIVE)
        val dulu = k.keadaan
        val satu = dialog() as TimePickerDialog
        aturan.runOnUiThread { satu.updateTime(23, 30) }
        satu.tekan(DialogInterface.BUTTON_POSITIVE)
        assertEquals("Jam itu belum lewat" to dulu, ShadowToast.getTextOfLatestToast() to k.keadaan)
        val dua = dialog() as TimePickerDialog
        assertTrue("ditanyakan lagi", dua !== satu && dua.isShowing)
        aturan.runOnUiThread { dua.updateTime(9, 5) }
        dua.tekan(DialogInterface.BUTTON_POSITIVE)
        assertEquals(PilihanWaktu.PASTI to jam(27, 9, 5), k.catat.waktu to k.catat.t)
    }

    @Test fun `dialog tanggal ikut tertutup kalau layarnya hilang`() {
        val k = buka(kendali("catat:kelompok"))
        val d = bukaTanggal(k)
        assertTrue(d.isShowing)
        ubah { k.jalankan(Aksi.Kembali) }
        aturan.waitForIdle()
        assertFalse(d.isShowing)
    }

    // ---- papan ketik HP

    private fun papanKetik(px: Int) {
        ubah {
            val isi = WindowInsetsCompat.Builder().setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, px)).build()
            ViewCompat.dispatchApplyWindowInsets(adegan.tampilan!!.parent as View, isi)
        }
        aturan.waitForIdle()
    }

    private fun atas(kunci: String) = adegan.cari(kunci)!!.run { tengahY - tinggiKini / 2 }
    private fun bawah(kunci: String) = adegan.cari(kunci)!!.run { tengahY + tinggiKini / 2 }

    @Test fun `selagi papan ketik terbuka cuma Simpan yang naik, lalu bisa langsung ditekan`() {
        val k = buka(kendali("catat:masuk"))
        val y = atas("utama")
        val air = adegan.air.atas.x
        isian("Dari siapa").performTouchInput { click(percentOffset(.999f, .5f)) } // tulisannya rata kanan: kursornya di belakang
        aturan.waitForIdle()
        papanKetik(814) // 310 dp
        val papan = a55.tinggi - 310f / a55.skala
        assertTrue("tombolnya di atas papan ketik", bawah("utama") <= papan - 11f && atas("utama") >= adegan.air.atas.x + 20f)
        assertTrue("kertasnya tidak masuk air", bawah("kartu") <= adegan.air.atas.x - 9f)
        aturan.onNodeWithText("Belanja").assertDoesNotExist()
        sebutan("Masuk ke, DANA").assertDoesNotExist()
        potret("catat-papan-nama")
        isian("Dari siapa").performTextInput(" 2")
        papanKetik(0)
        assertEquals(y, atas("utama"), .5f); assertEquals(air, adegan.air.atas.x, .5f)
        sebutan("Masuk ke, DANA").assertExists()
        papanKetik(814)
        tekan("Simpan")
        assertEquals("Budi Contoh 2", k.keadaan.catatan.tx.last().toko)
        assertEquals(Layar.BERANDA, k.keadaan.layar)
    }

    @Test fun `selagi papan ketik terbuka, Pilih akunnya dulu menutup papan ketiknya`() {
        val k = buka(catatan(Triple(Akun.GOPAY, sehari, 150_000)).lalu(Aksi.KeCatat))
        tekan(isian("Nominal"))
        papanKetik(814)
        aturan.onNodeWithText("Isi nominalnya dulu").assertIsNotEnabled()
        isian("Nominal").performTextInput("5000")
        aturan.waitForIdle()
        tekan("Pilih akunnya dulu")
        isian("Nominal").assertIsNotFocused()
        assertEquals(Layar.CATAT to 0, k.keadaan.layar to k.keadaan.catatan.tx.size)
        papanKetik(0)
        aturan.onNodeWithText("Pilih akunnya dulu").assertIsNotEnabled()
        tekan("GoPay")
        tekan("Simpan")
        assertEquals(145_000L, k.keadaan.catatan.saldo(Akun.GOPAY))
    }

    @Test fun `isian yang diketik tidak tertutup papan ketik setinggi apa pun yang wajar`() {
        for (ukur in listOf(a55, pendek)) for (nama in listOf("catat:sendiri", "membetulkan 27", "catat:masuk", "catat:pindah")) for (dp in 200..320 step 10) {
            val k = Contoh.kendali(nama)
            val s = SusunanCatat(Tampil.catat(k.keadaan, k.kini, k.zona)!!, ukur, dp.toFloat())
            val apa = "$nama, papan ketik $dp di layar ${ukur.tinggiDp}"
            val bawah = s.kertas + s.tinggiKertas
            assertTrue("$apa: kertasnya tertutup, $bawah", bawah <= ukur.tinggi - dp / ukur.skala - 11.9f)
            assertTrue("$apa: kertasnya masuk air, $bawah dan ${s.air}", bawah <= s.air - 9.9f)
            s.papan?.let { assertTrue("$apa: tombolnya tertutup", it.bawah(883f) <= ukur.tinggi - dp / ukur.skala - 11f) }
            assertTrue("$apa: nominalnya menabrak kepala", s.harga >= ukur.atasAman + 43.9f && s.harga + s.tinggiHarga <= s.kertas)
        }
    }

    /** HP yang macet bisa memproses ketikan terakhir dan ketukan Simpan sekaligus. */
    @Test fun `ketikan terakhir ikut tersimpan waktu Simpan ditekan cepat`() {
        val k = buka(catatan(Triple(Akun.GOPAY, sehari, 150_000)).lalu(Aksi.KeCatat, Aksi.CatatNominal("500"), Aksi.CatatAdmin("10"), Aksi.CatatToko("Wa"), Aksi.CatatAkun(Akun.GOPAY)))
        aturan.mainClock.advanceTimeBy(600)
        aturan.mainClock.autoAdvance = false
        fun ketik(petunjuk: String) = isian(petunjuk).fetchSemanticsNode().config[SemanticsActions.SetText].action!!
        val nominal = ketik("Nominal"); val admin = ketik("Biaya admin"); val toko = ketik("Toko")
        val simpan = aturan.onNodeWithText("Simpan").fetchSemanticsNode().config[SemanticsActions.OnClick].action!!
        aturan.runOnUiThread { nominal(AnnotatedString("5000")); admin(AnnotatedString("1000")); toko(AnnotatedString("Warung")); simpan() }
        aturan.mainClock.autoAdvance = true
        aturan.waitForIdle()
        val x = k.keadaan.catatan.tx.single()
        assertEquals(listOf(5_000L, 1_000L, "Warung"), listOf(x.n, x.admin, x.toko))
    }

    @Test fun `ketuk ganda pada Simpan cuma menyimpan satu`() {
        val k = buka(catatan(Triple(Akun.GOPAY, sehari, 150_000)).lalu(Aksi.KeCatat, Aksi.CatatNominal("5000"), Aksi.CatatAkun(Akun.GOPAY)))
        val tengah = aturan.onNodeWithText("Simpan").fetchSemanticsNode().boundsInRoot.center
        aturan.mainClock.advanceTimeBy(600)
        aturan.mainClock.autoAdvance = false
        repeat(3) { aturan.onRoot().performTouchInput { click(tengah) }; ubah {}; aturan.mainClock.advanceTimeBy(80) }
        assertEquals(1, k.keadaan.catatan.tx.size)
        assertEquals("ketukan lebihnya tidak menekan apa pun di Beranda", Layar.BERANDA, k.keadaan.layar)
    }

    // ---- Betulkan

    @Test fun `baris waktu di Transaksi membuka Betulkan, dan yang disimpan kembali ke transaksinya`() {
        val k = buka(kendali("transaksi:selesai"))
        val id = k.keadaan.tempat.txId
        tekan(aturan.onNode(hasContentDescription("betulkan waktu dan jenisnya", substring = true)))
        assertEquals(Layar.CATAT to id, k.keadaan.layar to k.catat.id)
        aturan.onNodeWithText("Betulkan").assertExists()
        ketik("Biaya admin", "1500")
        tekan("Simpan")
        assertEquals(Layar.TRANSAKSI, k.keadaan.layar)
        assertEquals(1_500L, k.keadaan.catatan.tx.single { it.id == id }.admin)
        aturan.onNode(hasContentDescription("ditambah biaya admin 1.500", substring = true)).assertExists()
    }

    @Test fun `ditutup tanpa menyimpan tidak mengubah apa pun`() {
        val k = buka(kendali("transaksi:selesai"))
        val dulu = k.keadaan.catatan
        tekan(aturan.onNode(hasContentDescription("betulkan waktu dan jenisnya", substring = true)))
        ketik("Nominal", "77777")
        tekan("Masuk")
        tekan(sebutan("Tutup tanpa menyimpan"))
        assertEquals(Layar.TRANSAKSI, k.keadaan.layar)
        assertEquals(dulu, k.keadaan.catatan)
    }

    @Test fun `status yang Dibatalkan bisa dibolak-balik`() {
        val k = buka(kendali("membetulkan 15"))
        tekan(sebutan("Status Dibatalkan, ganti"))
        assertEquals(Status.SELESAI, k.catat.status)
        tekan(sebutan("Status Selesai, ganti"))
        assertEquals(Status.DIBATALKAN, k.catat.status)
    }

    @Test fun `Hapus perlu dua tekan yang terpisah`() {
        val k = buka(kendali("membetulkan 27"))
        fun ketuk(teks: String) { aturan.onNodeWithText(teks).performTouchInput { click() }; ubah {}; aturan.mainClock.advanceTimeBy(48) }
        aturan.mainClock.advanceTimeBy(600)
        aturan.mainClock.autoAdvance = false
        ketuk("Hapus")
        ketuk("Yakin hapus?")
        assertTrue("ketukan beruntun tidak menghapus", k.keadaan.catatan.tx.any { it.id == 27L })
        aturan.mainClock.advanceTimeBy(600)
        ketuk("Yakin hapus?")
        assertTrue("terhapus", k.keadaan.catatan.tx.none { it.id == 27L })
        assertEquals(Layar.BERANDA, k.keadaan.layar)
    }

    @Test fun `ekor koma yang dibuang tidak membatalkan Yakin hapus`() {
        val k = buka(kendali("membetulkan 27"))
        ketik("Nominal", "25000,5")
        assertEquals("25.000,5", isi("Nominal"))
        tekan("Hapus")
        assertTrue(k.keadaan.tempat.yakin)
        assertEquals("25.000", isi("Nominal"))
        assertEquals(25_000L, nilaiUang(k.catat.nominal))
    }

    private fun isianDiketik() = simpul().mapNotNull { it.config.getOrNull(SemanticsProperties.EditableText)?.text }

    @Test fun `nominal dan admin lama buram, dan jelas selama diketik`() {
        val k = buka(samar("membetulkan 27"))
        val dulu = k.keadaan.tempat.catat
        for ((sebut, angka) in listOf("Nominal disembunyikan, bisa dibetulkan" to "150.000", "Biaya admin, disembunyikan" to "2.500")) {
            assertFalse(isianDiketik().any { angka in it })
            tekan(sebutan(sebut))
            papanKetik(814)
            sebutan(sebut).assertDoesNotExist()
            assertTrue("${isianDiketik()}", angka in isianDiketik())
            papanKetik(0) // ditutup dengan gerakan kembali: isiannya masih dipegang
            sebutan(sebut).assertExists()
            sebutan(sebut).performSemanticsAction(SemanticsActions.OnClick)
            aturan.waitForIdle()
            assertTrue("dibuka lewat pembaca layar", angka in isianDiketik())
        }
        assertEquals("melihat saja tidak mengubah isian", dulu, k.keadaan.tempat.catat)
        tekan(sebutan("Tampilkan nominal"))
        assertTrue("150.000" in isianDiketik() && "2.500" in isianDiketik())
    }

    @Test fun `mencatat yang baru tidak punya tombol mata maupun Hapus`() {
        buka(samar("catat:kelompok"))
        sebutan("Tampilkan nominal").assertDoesNotExist()
        aturan.onNodeWithText("Hapus").assertDoesNotExist()
        assertTrue("50.000" in isianDiketik())
    }

    // ---- pembaca layar

    @Test fun `yang dibaca pembaca layar`() {
        buka(kendali("catat:kelompok"))
        aturan.onNode(hasContentDescription("Kelompok, Transfer ke orang") and hasStateDescription("terbuka")).assertExists()
        aturan.onNode(hasContentDescription("Dari akun, BRImo") and hasStateDescription("tertutup")).assertExists()
        aturan.onNodeWithText("Transfer ke orang").assertIsSelected()
        aturan.onNodeWithText("Tarik tunai").assertIsNotSelected()
        aturan.onNodeWithText("Transfer").assertIsSelected()
        assertEquals("tanpa tombol yang tidak punya bacaan", 0, simpul().count { n ->
            n.config.getOrNull(SemanticsActions.OnClick) != null && n.config.getOrNull(SemanticsProperties.EditableText) == null && n.config.getOrNull(SemanticsProperties.ContentDescription) == null &&
                n.config.getOrNull(SemanticsProperties.Text) == null && n.children.none { it.config.getOrNull(SemanticsProperties.Text) != null }
        })
        tekan(sebutan("Kelompok, Transfer ke orang"))
        aturan.onNode(hasContentDescription("Kelompok, Transfer ke orang") and hasStateDescription("tertutup")).assertExists()
    }

    // ---- letak

    private fun simpul(): List<SemanticsNode> = aturan.onAllNodes(SemanticsMatcher("semua") { true }).fetchSemanticsNodes()

    private fun periksaLetak(apa: String, ukur: Ukur) {
        val z = aturan.density.density * ukur.skala
        fun Rect.satuan() = Rect(left / z, top / z, right / z, bottom / z)
        fun SemanticsNode.nama() = config.run { getOrNull(SemanticsProperties.ContentDescription) ?: getOrNull(SemanticsProperties.HintText) ?: getOrNull(SemanticsProperties.Text) }.toString()
        // Judulnya tidak bisa ditekan, tetapi juga tidak boleh tertimpa.
        val bisa = simpul().filter { it.config.getOrNull(SemanticsActions.OnClick) != null || it.config.getOrNull(SemanticsProperties.Heading) != null }
            .map { it.nama() to it.boundsInRoot.satuan() }.filter { (_, b) -> b.width > .5f && b.height > .5f }
        assertTrue("$apa: ada isinya", bisa.size >= 9)
        bisa.forEachIndexed { i, (nama, b) ->
            assertTrue("$apa: $nama $b keluar layar", b.left >= -.5f && b.right <= 412.5f && b.top >= ukur.bilahAtas && b.bottom <= ukur.batasBawah + .5f)
            for ((lain, c) in bisa.drop(i + 1)) {
                val tindih = b.intersect(c)
                assertTrue("$apa: $nama $b menimpa $lain $c", tindih.width <= .6f || tindih.height <= .6f)
            }
        }
        val air = adegan.air.atas.x
        assertTrue("$apa: kertas ${bawah("kartu")} masuk air $air", bawah("kartu") <= air - 13f)
        assertTrue("$apa: nominalnya menimpa kertas", bawah("nominal") <= atas("kartu") + .5f)
        assertTrue("$apa: nominalnya menimpa kepala layar", atas("nominal") >= ukur.atasAman + 43.5f)
        assertTrue("$apa: tombolnya di dalam air", atas("utama") >= air + 20f)
    }

    /** Semua contoh, ditambah tiap baris yang dibuka untuk yang barisnya paling banyak, dan pertanyaan terpanjang. */
    private fun semuaLetak(ukur: Ukur) {
        val keadaan = ArrayList<Pair<String, Keadaan>>()
        for (n in Contoh.nama("catat") + Contoh.nama("membetulkan")) keadaan += n to Contoh.keadaan(n)
        for (n in listOf(15, 16, 27)) for (b in BarisCatat.entries) keadaan += "membetulkan $n $b" to kendali("membetulkan $n").lalu(Aksi.BukaBaris(b)).keadaan
        for (b in BarisCatat.entries) keadaan += "Dibatalkan jadi Pindah $b" to kendali("membetulkan 15").lalu(Aksi.CatatJenis(Jenis.PINDAH), Aksi.CatatKe(Akun.DANA), Aksi.BukaBaris(b)).keadaan
        keadaan += "Yakin hapus" to kendali("membetulkan 27").lalu(Aksi.Hapus, Aksi.Mata, Aksi.Hapus).keadaan
        keadaan += "satu tanya" to keadaanSatu().keadaan
        keadaan += "tiga pilihan" to keadaanTiga().keadaan
        keadaan += "dua tanya" to keadaanDua().keadaan
        val sering = listOf(300L, 200, 100, 50).flatMap { listOf(Triple(Akun.GOPAY, it, 100_000L), Triple(Akun.SHOPEE, it, 100_000L)) }.toTypedArray()
        keadaan += "disamakan empat kali di kedua akun" to
            catatan(*sering).lalu(Aksi.KeCatat, Aksi.CatatNominal("1"), Aksi.CatatJenis(Jenis.PINDAH), Aksi.CatatAkun(Akun.GOPAY), Aksi.CatatKe(Akun.SHOPEE)).keadaan

        val kini = mutableStateOf(0)
        aturan.setContent {
            key(kini.value) { adegan = ingatAdegan(); AppSaldo(Contoh.kendali(keadaan[kini.value].second, this.kini), ukur, false, adegan) }
        }
        for (i in keadaan.indices) {
            ubah { kini.value = i }
            aturan.waitForIdle()
            periksaLetak(keadaan[i].first, ukur)
        }
    }

    @Test @Config(qualifiers = KANVAS) fun `tidak ada yang bertumpuk di kanvas`() = semuaLetak(kanvas)
    @Test fun `tidak ada yang bertumpuk di A55`() = semuaLetak(a55)
    @Test @Config(qualifiers = PENDEK) fun `tidak ada yang bertumpuk di layar pendek`() = semuaLetak(pendek)

    @Test @Config(qualifiers = PENDEK) fun `di layar pendek semua pilihan tetap bisa dicapai`() {
        val k = buka(kendali("membetulkan 15"), pendek)
        tekan(aturan.onNode(hasContentDescription("Kelompok, ", substring = true)).gulirKe())
        tekan(aturan.onNodeWithText("Makan").gulirKe())
        assertNull("yang tadinya terpilih jadi dilepas", k.catat.kel)
        tekan(aturan.onNode(hasContentDescription("Kelompok, ", substring = true)).gulirKe())
        tekan(aturan.onNodeWithText("Tarik tunai").gulirKe())
        assertEquals(Kelompok.TUNAI, k.catat.kel)
        tekan("Simpan")
        assertEquals(Kelompok.TUNAI, k.keadaan.catatan.tx.single { it.id == 15L }.kel)
    }

    /** Yang muat tanpa digulir tidak punya apa pun untuk digulir. */
    private fun SemanticsNodeInteraction.gulirKe() = apply {
        if (generateSequence(fetchSemanticsNode().parent) { it.parent }.any { it.config.getOrNull(SemanticsActions.ScrollBy) != null }) performScrollTo()
    }

    /** Judul baris yang sedang bergerak di dalam pilnya. Judulnya tidak berkunci, jadi dicari dari tempat jadinya. */
    private fun judulBaris(pil: Benda): Benda? {
        val aktif = Adegan::class.java.getDeclaredField("aktif").apply { isAccessible = true }.get(adegan) as List<*>
        val tengah = pil.cy - pil.h / 2 + 24f
        return aktif.map { it as Benda }.singleOrNull { it.kunci == null && abs(it.cy - tengah) < 2f && it.cx < 130f }
    }

    /** Pil kacanya selalu memuat pilihannya, juga di tengah gerak. */
    @Test fun `pilihan tidak pernah keluar dari kacanya`() {
        val k = kendali("catat:kelompok")
        aturan.mainClock.autoAdvance = false
        pasang(k, a55)
        aturan.mainClock.advanceTimeBy(3000)
        potret("catat-gerak-0")
        var ke = 0; var judul = 0
        for (b in listOf(BarisCatat.AKUN, BarisCatat.WAKTU, BarisCatat.KELOMPOK, null, BarisCatat.KELOMPOK)) {
            ke++
            ubah { if (b == null) k.jalankan(Aksi.BukaBaris(BarisCatat.KELOMPOK)) else k.jalankan(Aksi.BukaBaris(b)) }
            repeat(45) { bingkai ->
                aturan.mainClock.advanceTimeBy(16)
                if (bingkai == 5 || bingkai == 12 || bingkai == 22) potret("catat-gerak-$ke-${(bingkai + 1) * 16}")
                val pil = adegan.cari("pil")
                if (b == null || pil == null) return@repeat
                if (ke == 5 && pil.pudar.x > .15f) judulBaris(pil)?.let { // pilnya baru mekar dari baris ini
                    judul++
                    val atasPil = pil.tengahY - pil.tinggiKini / 2; val bawahPil = pil.tengahY + pil.tinggiKini / 2
                    assertTrue("judul di bingkai $bingkai: ${it.tengahY}, pilnya $atasPil sampai $bawahPil", it.tengahY - 9f >= atasPil && it.tengahY + 9f <= bawahPil)
                }
                for (i in 0..9) {
                    val o = adegan.cari("opsi-${b.name}-$i") ?: continue
                    if (o.pudar.x < .15f || o.pemilik == null) continue
                    val bawahPil = pil.tengahY + pil.tinggiKini / 2; val atasPil = pil.tengahY - pil.tinggiKini / 2
                    assertTrue("$b pilihan ke-$i bingkai $bingkai: ${o.tengahY + 23} dan $bawahPil", o.tengahY + 23f <= bawahPil + 4f && o.tengahY - 23f >= atasPil + 20f)
                }
            }
            aturan.mainClock.advanceTimeBy(3000)
            assertFalse("sesudah itu diam", adegan.jam.sibuk)
        }
        assertTrue("judulnya terpantau selama bergerak: $judul", judul >= 10)
        val s = SusunanCatat(Tampil.catat(k.keadaan, k.kini, k.zona)!!, a55)
        assertEquals(s.air + 80f + s.baris.last(), atas("pil"), .5f)
        assertEquals(216f, adegan.cari("pil")!!.tinggiKini, .5f)
    }

    /** Dipotret di tengah jalan: tombol Catat, lalu nominal yang keluar dari baris Rincian akun. */
    @Test fun gerakBuka() {
        val k = kendali("beranda")
        aturan.mainClock.autoAdvance = false
        pasang(k, a55)
        aturan.mainClock.advanceTimeBy(4000)
        fun rekam(nama: String, lakukan: () -> Unit) {
            lakukan()
            var lalu = 0L
            for (t in listOf(48L, 144L, 256L, 400L)) { aturan.mainClock.advanceTimeBy(t - lalu); lalu = t; potret("catat-$nama-$t") }
            aturan.mainClock.advanceTimeBy(5000)
            assertFalse(adegan.jam.sibuk)
        }
        rekam("buka") { aturan.onNodeWithText("Catat").performTouchInput { click() }; ubah {} }
        assertEquals(Layar.CATAT, k.keadaan.layar)
        ubah { k.jalankan(Aksi.Kembali); k.jalankan(Aksi.BukaKartu(Akun.DANA)) }
        aturan.mainClock.advanceTimeBy(4000)
        val baris = aturan.onNode(hasContentDescription("Budi Contoh, Selesai, uang masuk", substring = true))
        rekam("dari-rincian") { baris.performTouchInput { click() }; ubah {} }
        assertEquals(17L, k.catat.id)
    }
}
