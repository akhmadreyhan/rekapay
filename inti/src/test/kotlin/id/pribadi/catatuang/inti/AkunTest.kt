package id.pribadi.catatuang.inti

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class AkunTest {
    @Test fun `nama paket dan cara membukanya sesuai PRD`() {
        assertEquals(
            mapOf(
                "ShopeePay" to "com.shopeepay.id", "GoPay" to "com.gojek.gopay", "BRImo" to "id.co.bri.brimo",
                "Livin'" to "id.bmri.livin", "DANA" to "id.dana", "BYOND" to "co.id.bankbsi.superapp",
            ),
            Akun.entries.associate { it.namaApp to it.paket },
        )
        assertEquals(mapOf(Akun.GOPAY to "gopay://scanqr"), Akun.entries.filter { it.tautanScan != null }.associateWith { it.tautanScan })
    }

    @Test fun `semua akun ada di urutan kartu`() = assertEquals(Akun.entries.toSet(), Akun.URUTAN_KARTU.toSet())

    /** Nama-nama ini tertulis di berkas Reyhan. Menambah boleh; menggantinya membuat catatan lama tidak terbaca (T8). */
    @Test fun `nama di berkas tidak berubah`() {
        assertEquals("""["gopay","shopee","dana","brimo","livin","bsi"]""", Json.encodeToString(Akun.entries.toList()))
        assertEquals("""["menunggu","selesai","dibatalkan"]""", Json.encodeToString(Status.entries.toList()))
        assertEquals("""["belanja","transfer","pindah","masuk"]""", Json.encodeToString(Jenis.entries.toList()))
        assertEquals("""["makan","transport","belanja","lainnya","tagihan","hiburan","kesehatan","orang","tunai","admin","belum"]""", Json.encodeToString(Kelompok.entries.toList()))
        assertEquals("""["barusan","lupa","kemarin"]""", Json.encodeToString(Kapan.entries.toList()))
        assertEquals("""["nama","umur","kerja"]""", Json.encodeToString(Langkah.entries.toList()))
    }
}
