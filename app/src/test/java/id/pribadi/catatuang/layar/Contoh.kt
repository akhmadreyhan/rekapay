package id.pribadi.catatuang.layar

import id.pribadi.catatuang.Kendali
import id.pribadi.catatuang.inti.Aksi
import id.pribadi.catatuang.inti.Aku
import id.pribadi.catatuang.inti.Akun
import id.pribadi.catatuang.inti.BarisCatat
import id.pribadi.catatuang.inti.Catatan
import id.pribadi.catatuang.inti.Efek
import id.pribadi.catatuang.inti.IsianCatat
import id.pribadi.catatuang.inti.JawabanUrutan
import id.pribadi.catatuang.inti.Jenis
import id.pribadi.catatuang.inti.Keadaan
import id.pribadi.catatuang.inti.Kelompok
import id.pribadi.catatuang.inti.Kenalan
import id.pribadi.catatuang.inti.Langkah
import id.pribadi.catatuang.inti.Layar
import id.pribadi.catatuang.inti.Penyamaan
import id.pribadi.catatuang.inti.PilihanWaktu
import id.pribadi.catatuang.inti.Status
import id.pribadi.catatuang.inti.Tempat
import id.pribadi.catatuang.inti.Transaksi
import java.time.ZoneId
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.longOrNull

/**
 * Keadaan yang sama persis dengan foto desain, dari tampil.json. Nama keadaannya sama dengan pilihan di coba-desain.html,
 * misalnya "beranda:menunggu", "transaksi:sisa", "kenalan:umur". Semua isinya karangan.
 */
object Contoh {
    private val zona = ZoneId.of("Asia/Jakarta")
    private val semua by lazy {
        Json.parseToJsonElement(Contoh::class.java.getResource("/tampil.json")!!.readText()).jsonObject.getValue("keadaan").jsonArray
            .map { it.jsonObject }.associateBy { it["nama"].teks()!! }
    }

    /** Dengan jam yang diam di waktu contoh. [efek] menampung semua yang diminta Perilaku. */
    fun kendali(nama: String, terpasang: Set<Akun> = Akun.entries.toSet(), efek: MutableList<Efek> = mutableListOf(), jamSentuh: () -> Long = { android.os.SystemClock.uptimeMillis() }): Kendali {
        val o = semua[nama] ?: error("Tidak ada keadaan $nama. Yang ada: ${semua.keys.take(60)}")
        return kendali(keadaan(o), o.getValue("kini").jsonPrimitive.long, terpasang, efek, jamSentuh)
    }

    fun kendali(k: Keadaan, kini: Long, terpasang: Set<Akun> = Akun.entries.toSet(), efek: MutableList<Efek> = mutableListOf(), jamSentuh: () -> Long = { android.os.SystemClock.uptimeMillis() }) =
        Kendali(k, { terpasang }, { kini }, jamSentuh, { zona }) { efek += it }

    /** App yang baru dipasang: layar Halo. */
    fun baru(kini: Long = jam("beranda")) = kendali(Keadaan(Catatan(), Aku(), Kenalan(), Tempat(layar = Layar.HALO)), kini)

    /** Nama semua keadaan yang diawali [awalan]. */
    fun nama(awalan: String): List<String> = semua.keys.filter { it.startsWith(awalan) }

    fun jam(nama: String): Long = semua.getValue(nama).getValue("kini").jsonPrimitive.long
    fun keadaan(nama: String): Keadaan = keadaan(semua.getValue(nama))

    fun Kendali.lakukan(vararg aksi: Aksi) = apply { aksi.forEach(::jalankan) }

    private fun JsonElement?.teks() = this?.jsonPrimitive?.contentOrNull
    private fun akun(e: JsonElement?) = e.teks()?.let { id -> Akun.entries.single { it.id == id } }
    private fun kel(e: JsonElement?) = e.teks()?.let { Kelompok.valueOf(it.uppercase()) }
    /** Di desain "barusan" selalu berarti belum disentuh, dan yang ditanyakan cuma penyamaan terakhir di hari itu. */
    private fun isianCatat(p: JsonObject, sama: List<List<JsonElement>>): IsianCatat {
        val urutan = p.getValue("urutan").jsonObject
        return IsianCatat(
            p["id"]?.jsonPrimitive?.longOrNull, p["n"].teks().orEmpty(), p["toko"].teks().orEmpty(), p["admin"].teks().orEmpty(), Jenis.valueOf(p["jenis"].teks()!!.uppercase()), akun(p["akun"]), akun(p["ke"]),
            when (p["kapan"].teks()) { "barusan" -> PilihanWaktu.DIAM; "lupa" -> PilihanWaktu.LUPA; "kemarin" -> PilihanWaktu.KEMARIN; else -> PilihanWaktu.PASTI },
            p.getValue("t").jsonPrimitive.long, urutan.map { (a, j) -> JawabanUrutan(Akun.entries.single { it.id == a }, if (j.teks() == "sesudah") sama.filter { it[1].teks() == a }.maxBy { it[2].jsonPrimitive.long }[0].jsonPrimitive.long else null) },
            kel(p["kel"]), null, Status.valueOf(p["status"].teks()!!.uppercase()), p["buka"].teks()?.let { BarisCatat.valueOf(if (it == "kel") "KELOMPOK" else it.uppercase()) },
        )
    }

    private fun keadaan(o: JsonObject): Keadaan {
        val t = o.getValue("tempat").jsonObject
        fun ya(k: String) = t.getValue(k).jsonPrimitive.boolean
        fun teks(k: String) = t[k].teks().orEmpty()
        val aku = o.getValue("aku").jsonObject.let { Aku(it["nama"].teks().orEmpty(), it["umur"]?.jsonPrimitive?.intOrNull, it["kerja"].teks().orEmpty()) }
        val layar = Layar.valueOf(teks("layar").uppercase().replace("PERIKSA", "CATAT"))
        return Keadaan(
            Catatan(
                nomor = o.getValue("seq").jsonPrimitive.long,
                tx = o.getValue("tx").jsonArray.map { it.jsonArray }.map {
                    Transaksi(
                        it[0].jsonPrimitive.long, it[1].jsonPrimitive.long, akun(it[2])!!, it[3].jsonPrimitive.long, Jenis.valueOf(it[4].teks()!!.uppercase()),
                        Status.valueOf(it[5].teks()!!.uppercase()), it[10].teks()!!, akun(it[6]), it[7].jsonPrimitive.long, kel(it[8]), kel(it[9]),
                    )
                },
                sama = o.getValue("sama").jsonArray.map { it.jsonArray }.map { Penyamaan(it[0].jsonPrimitive.long, akun(it[1])!!, it[2].jsonPrimitive.long, it[3].jsonPrimitive.long, it[4].jsonPrimitive.longOrNull) },
                ingat = o.getValue("ingat").jsonObject.mapValues { kel(it.value)!! },
            ),
            aku, Kenalan(selesai = layar != Layar.KENALAN || ya("ubah"), langkah = if (layar == Layar.KENALAN && !ya("ubah")) Langkah.entries[t.getValue("langkah").jsonPrimitive.int] else null),
            Tempat(
                layar = layar, akun = akun(t["akun"])!!, txId = t["txId"]?.jsonPrimitive?.longOrNull, samaId = t["samaId"]?.jsonPrimitive?.longOrNull, berurut = akun(t["berurut"]),
                nominal = teks("nominal"), angka = teks("angka"), sisa = teks("sisa"), langkah = Langkah.entries[t.getValue("langkah").jsonPrimitive.int],
                kartu = if (ya("ubah")) aku else null, tulisKerja = ya("tulis"), mengetikToko = ya("ketik"), pilihAkun = ya("pilihAkun"), semuaKelompok = ya("semuaKel"),
                yakin = ya("yakin"), takAda = akun(t["gagal"]), pesan = teks("pesan"), sapaKe = t.getValue("sapaKe").jsonPrimitive.int,
                catat = t["catat"]?.jsonObject?.let { p -> isianCatat(p, o.getValue("sama").jsonArray.map { it.jsonArray }) },
            ),
        )
    }
}
