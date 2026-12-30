@file:OptIn(ExperimentalSerializationApi::class)

package id.pribadi.catatuang.inti

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.KeepGeneratedSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.elementNames
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonTransformingSerializer
import kotlinx.serialization.json.jsonObject

/** Naikkan bila bentuk berkas berubah sampai APK lama salah membacanya. Menambah field yang punya nilai bawaan tidak perlu. */
const val VERSI_FORMAT = 1

/** T2: isi catatan tidak boleh ikut tercetak lewat toString, misalnya di pesan galat. */
abstract class Rahasia {
    final override fun toString(): String = javaClass.simpleName
}

@Serializable
enum class Status(val nama: String) {
    @SerialName("menunggu") MENUNGGU("Menunggu"),
    @SerialName("selesai") SELESAI("Selesai"),
    @SerialName("dibatalkan") DIBATALKAN("Dibatalkan"),
}

/** Bayar QRIS selalu [BELANJA]. Yang lain dari Catat sendiri (F6.3). */
@Serializable
enum class Jenis {
    @SerialName("belanja") BELANJA,
    @SerialName("transfer") TRANSFER,
    @SerialName("pindah") PINDAH,
    @SerialName("masuk") MASUK,
}

@Serializable
enum class Kelompok(val nama: String) {
    @SerialName("makan") MAKAN("Makan"),
    @SerialName("transport") TRANSPORT("Transport"),
    @SerialName("belanja") BELANJA("Belanja"),
    @SerialName("lainnya") LAINNYA("Lainnya"),
    @SerialName("tagihan") TAGIHAN("Tagihan"),
    @SerialName("hiburan") HIBURAN("Hiburan"),
    @SerialName("kesehatan") KESEHATAN("Kesehatan"),
    @SerialName("orang") ORANG("Transfer ke orang"),
    /** Uangnya dihitung keluar waktu ditarik; belanja dengan uang kertasnya tidak dicatat lagi (aturan 11). */
    @SerialName("tunai") TUNAI("Tarik tunai"),
    @SerialName("admin") ADMIN("Biaya admin"),
    @SerialName("belum") BELUM("Belum dikelompokkan");

    companion object {
        /** F2.13: yang langsung terlihat, lalu yang muncul sesudah Semua ditekan. Biaya admin tidak pernah ditawarkan. */
        val UTAMA = listOf(MAKAN, TRANSPORT, BELANJA, LAINNYA)
        val LAIN = listOf(TAGIHAN, HIBURAN, KESEHATAN, ORANG, TUNAI)
    }
}

/** Waktu yang tidak pasti (aturan 8). Disimpan di transaksi, supaya app masih bisa bertanya kalau akunnya diganti belakangan. */
@Serializable
enum class Kapan {
    /** "barusan" yang tidak disentuh (F6.7). [Transaksi.t] adalah jam dicatatnya, dan kejadiannya tidak mungkin sesudah itu. */
    @SerialName("barusan") BARUSAN,
    @SerialName("lupa") LUPA,
    @SerialName("kemarin") KEMARIN,
}

internal val TANPA_LAIN = JsonObject(emptyMap())

/** Field yang tidak dikenal dititipkan di `lain`, lalu ditulis kembali di tempat asalnya, jadi tidak ada data yang hilang. */
abstract class JagaYangLain<T : Any>(asli: KSerializer<T>) : JsonTransformingSerializer<T>(asli) {
    private val kenal = asli.descriptor.elementNames.toSet() - LAIN

    override fun transformDeserialize(element: JsonElement): JsonElement {
        val isi = element as? JsonObject ?: return element
        val asing = isi.filterKeys { it !in kenal }
        return if (asing.isEmpty()) isi else JsonObject(isi.filterKeys { it in kenal } + (LAIN to JsonObject(asing)))
    }

    override fun transformSerialize(element: JsonElement): JsonElement {
        val isi = element.jsonObject
        val asing = isi[LAIN] as? JsonObject ?: return isi
        return JsonObject(isi - LAIN + asing)
    }

    private companion object { const val LAIN = "lain" }
}

/**
 * [t] adalah jam app pembayaran dibuka: dipakai untuk jam yang tampil dan bulannya (aturan 3 dan 9), tidak pernah diubah.
 * [urut] adalah waktu hitung bila berbeda dari [t]: jawaban F2.15 dan aturan 8 (lihat [waktuHitung]), atau jam HP sedang mundur.
 * [lepas] adalah nama toko (sudah dirapikan) yang kelompoknya sengaja dilepas Reyhan, jadi tebakan untuk toko itu tidak boleh mengisinya lagi.
 */
@KeepGeneratedSerializer
@Serializable(with = JagaTransaksi::class)
data class Transaksi(
    val id: Long,
    val t: Long,
    val akun: Akun,
    val n: Long,
    val jenis: Jenis = Jenis.BELANJA,
    val status: Status = Status.MENUNGGU,
    val toko: String = "",
    val ke: Akun? = null,
    val admin: Long = 0,
    val kel: Kelompok? = null,
    val kelTebak: Kelompok? = null,
    val lepas: String? = null,
    val urut: Long? = null,
    val kapan: Kapan? = null,
    val ref: List<String> = emptyList(),
    val lain: JsonObject = TANPA_LAIN,
) : Rahasia()

object JagaTransaksi : JagaYangLain<Transaksi>(Transaksi.generatedSerializer())

/** [tx]: transaksi asalnya, bila datang dari isian "sisa saldo sekarang" (F2.4). [urut]: waktu hitung, bila jam HP sedang mundur. */
@KeepGeneratedSerializer
@Serializable(with = JagaPenyamaan::class)
data class Penyamaan(
    val id: Long,
    val akun: Akun,
    val t: Long,
    val angka: Long,
    val tx: Long? = null,
    val urut: Long? = null,
    val lain: JsonObject = TANPA_LAIN,
) : Rahasia()

object JagaPenyamaan : JagaYangLain<Penyamaan>(Penyamaan.generatedSerializer())

/** [nomor]: nomor urut terakhir, dipakai bersama oleh transaksi dan penyamaan. [ingat]: kelompok pilihan terakhir tiap toko. */
@KeepGeneratedSerializer
@Serializable(with = JagaCatatan::class)
data class Catatan(
    val nomor: Long = 0,
    val tx: List<Transaksi> = emptyList(),
    val sama: List<Penyamaan> = emptyList(),
    val ingat: Map<String, Kelompok> = emptyMap(),
    val lain: JsonObject = TANPA_LAIN,
) : Rahasia() {
    internal val milik: Map<Long, Penyamaan> by lazy {
        buildMap { sama.sortedWith(URUTAN_SAMA).forEach { s -> s.tx?.let { putIfAbsent(it, s) } } }
    }
}

object JagaCatatan : JagaYangLain<Catatan>(Catatan.generatedSerializer())

@KeepGeneratedSerializer
@Serializable(with = JagaAku::class)
data class Aku(
    val nama: String = "",
    val umur: Int? = null,
    val kerja: String = "",
    val lain: JsonObject = TANPA_LAIN,
) : Rahasia()

object JagaAku : JagaYangLain<Aku>(Aku.generatedSerializer())

@Serializable
enum class Langkah {
    @SerialName("nama") NAMA,
    @SerialName("umur") UMUR,
    @SerialName("kerja") KERJA,
}

/** F5.6: pertanyaan terakhir yang tampil. Selama belum [selesai], [langkah] kosong berarti masih di layar halo. */
@KeepGeneratedSerializer
@Serializable(with = JagaKenalan::class)
data class Kenalan(val selesai: Boolean = false, val langkah: Langkah? = null, val lain: JsonObject = TANPA_LAIN) : Rahasia()

object JagaKenalan : JagaYangLain<Kenalan>(Kenalan.generatedSerializer())

/** Semua yang ditulis ke berkas. */
@KeepGeneratedSerializer
@Serializable(with = JagaSimpanan::class)
data class Simpanan(
    val versi: Int = VERSI_FORMAT,
    val catatan: Catatan = Catatan(),
    val aku: Aku = Aku(),
    val kenalan: Kenalan = Kenalan(),
    val tempat: Tempat? = null,
    /** Semua nominal disembunyikan. Tetap berlaku sesudah app ditutup. */
    val samar: Boolean = false,
    val lain: JsonObject = TANPA_LAIN,
) : Rahasia()

object JagaSimpanan : JagaYangLain<Simpanan>(Simpanan.generatedSerializer())
