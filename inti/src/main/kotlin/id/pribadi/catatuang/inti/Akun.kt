package id.pribadi.catatuang.inti

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * T7: daftar akun. Nama paket mudah diganti di sini saja. Urutannya sama dengan AKUN di mesin.js.
 * Nama di SerialName tertulis di berkas, jadi tidak boleh diganti.
 */
@Serializable
enum class Akun(val id: String, val nama: String, val namaApp: String, val paket: String, val tautanScan: String? = null) {
    @SerialName("gopay") GOPAY("gopay", "GoPay", "GoPay", "com.gojek.gopay", "gopay://scanqr"),
    @SerialName("shopee") SHOPEE("shopee", "ShopeePay", "ShopeePay", "com.shopeepay.id"),
    @SerialName("dana") DANA("dana", "DANA", "DANA", "id.dana"),
    @SerialName("brimo") BRIMO("brimo", "BRImo", "BRImo", "id.co.bri.brimo"),
    @SerialName("livin") LIVIN("livin", "Livin'", "Livin'", "id.bmri.livin"),
    @SerialName("bsi") BSI("bsi", "BSI", "BYOND", "co.id.bankbsi.superapp");

    companion object {
        /** Urutan kartu di Beranda dan ubin di Bayar, dari atas ke bawah. */
        val URUTAN_KARTU = listOf(BSI, LIVIN, BRIMO, DANA, SHOPEE, GOPAY)
    }
}
