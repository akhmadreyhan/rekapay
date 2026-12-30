package id.pribadi.catatuang.inti

import id.pribadi.catatuang.inti.Akun.BRIMO
import id.pribadi.catatuang.inti.Akun.GOPAY
import org.junit.Assert.assertEquals
import org.junit.Test

class UangTest {
    @Test fun `format rupiah`() = assertEquals(
        listOf("0", "999", "1.000", "10.000", "1.000.000", "-15.000", "-100", "5.999.999.994"),
        listOf<Long>(0, 999, 1_000, 10_000, 1_000_000, -15_000, -100, 5_999_999_994).map(::rupiah),
    )

    // Temuan A14

    @Test fun `tuts 000 yang tidak muat ditolak seluruhnya`() {
        val c = Coba().tekan(Aksi.KeBayar).tuts(1_250_000).tekan(Aksi.Tuts("000"))
        assertEquals("1250000", c.k.tempat.nominal)
        c.tekan(Aksi.Tuts("0"), Aksi.Tuts("0"), Aksi.Tuts("0"))
        assertEquals("Sampai 9 angka tetap boleh", "125000000", c.k.tempat.nominal)
        c.pulang().tekan(Aksi.BukaKartu(GOPAY)).tuts(12_500_000).tekan(Aksi.Tuts("000"))
        assertEquals("12500000", c.k.tempat.angka)
    }

    @Test fun `tempelan yang melewati batas ditolak seluruhnya`() {
        val c = Coba().samakan(GOPAY, 150_000).bayar(GOPAY, 10_000).tekan(Aksi.KetikSisa("140.000"), Aksi.KetikSisa("1.250.000.000"))
        assertEquals("140000", c.k.tempat.sisa)
        c.tekan(Aksi.KetikNominal("1.250.000.000"), Aksi.NominalDitinggal)
        assertEquals(10_000L, c.k.transaksi!!.n)
    }

    @Test fun `nol di depan`() {
        assertEquals(listOf("", "0", "0", "5", "5000"), listOf(tekanTuts("", "0"), tekanTuts("", "0", true), tekanTuts("0", "000", true), tekanTuts("0", "5", true), tekanTuts("5", "000")))
        assertEquals(listOf("", "0", "", "7"), listOf(ketikUang("1", "0"), ketikUang("1", "0", true), ketikUang("1", "", true), ketikUang("", "007")))
        assertEquals("Nol di depan tidak ikut dihitung sebagai angka", "999999999", ketikUang("", "0999999999"))
    }

    // Temuan A15

    @Test fun `sen dibuang, titik adalah ribuan`() = listOf(
        "899.000" to 899_000L, "899.000,50" to 899_000L, "899.000,00" to 899_000L, "Rp899.000,00" to 899_000L, "Rp 899.000" to 899_000L,
        "899,000" to 899_000L, "899,000.00" to 899_000L, "1,250,000" to 1_250_000L, "899000,5" to 899_000L, "899000," to 899_000L, "0,50" to 0L,
        // Menghapus satu angka dari "1.000" menyisakan "1.00", yang berarti seratus.
        "1.00" to 100L,
    ).forEach { (teks, harus) -> assertEquals(teks, harus, nilaiUang(ketikUang("", teks, bolehNol = true))) }

    @Test fun `sen yang diketik satu per satu tidak menempel ke rupiahnya`() {
        val c = Coba().samakan(BRIMO, 909_000).bayar(BRIMO, 10_000)
        for (tombol in "899000,50") c.tekan(Aksi.KetikSisa(c.tampilTransaksi().sisa + tombol))
        assertEquals("899.000,50", c.tampilTransaksi().sisa)
        assertEquals("pas sama catatan", c.tampilTransaksi().ketSisa)
        c.tekan(Aksi.Selesai).cek(BRIMO, 899_000, 0, 10_000)
    }
}
