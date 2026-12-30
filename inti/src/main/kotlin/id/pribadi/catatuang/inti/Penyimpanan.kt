package id.pribadi.catatuang.inti

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.nio.file.StandardOpenOption
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

sealed class HasilBaca {
    /** Belum pernah ada catatan: app baru dipasang. */
    data object Kosong : HasilBaca()
    /** [dariSalinan]: berkas utamanya rusak, jadi perubahan yang paling akhir mungkin tidak ada. */
    data class Ada(val isi: Simpanan, val dariSalinan: Boolean = false) : HasilBaca() {
        override fun toString() = "Ada"
    }
    /** Tidak ada yang bisa dibaca. Berkas aslinya tidak dihapus, hanya dipindah ke [disimpanDi]. */
    data class Rusak(val disimpanDi: List<File>) : HasilBaca()
}

/** Pesannya sengaja tidak memuat isi catatan (T2). */
class GagalMenulis(sebab: Throwable? = null) : IOException("Catatan gagal ditulis", sebab)

/**
 * Satu berkas JSON yang ditulis utuh. [folder] milik app sendiri dan hanya dipakai satu Penyimpanan.
 * Urutan menulisnya: berkas sementara sampai benar-benar di penyimpanan, yang lama jadi salinan, baru yang sementara jadi utama.
 * Mati di titik mana pun, selalu ada satu berkas yang utuh.
 */
class Penyimpanan(private val folder: File) {
    private val utama = File(folder, "catatan.json")
    private val salinan = File(folder, "catatan.sebelumnya.json")
    private val sementara = File(folder, "catatan.baru.json")
    private var terkunci = false

    @Synchronized
    fun baca(): HasilBaca {
        val rusak = mutableListOf<File>()
        // Berkas sementara hanya boleh dipercaya bila berkas utamanya tidak ada: berarti app mati di antara dua ganti nama.
        val urutan = if (utama.exists()) listOf(utama, salinan) else listOf(sementara, salinan)
        for (berkas in urutan) {
            if (!berkas.exists()) continue
            val isi = urai(berkas)
            if (isi != null) {
                rusak.forEach(::kesamping)
                if (berkas == sementara) try { pindah(sementara, utama) } catch (_: IOException) { /* Isinya sudah terbaca, dan tulisan berikutnya mencoba lagi. */ }
                return HasilBaca.Ada(isi, dariSalinan = berkas == salinan)
            }
            // Berkas sementara yang rusak belum pernah selesai ditulis, jadi tidak ada catatan yang hilang karenanya.
            if (berkas != sementara) rusak += berkas
        }
        return if (rusak.isEmpty()) HasilBaca.Kosong else HasilBaca.Rusak(rusak.map(::kesamping))
    }

    /** Selesai berarti sudah aman di penyimpanan. Bila gagal, catatan sebelumnya tetap utuh. */
    @Synchronized
    fun tulis(isi: Simpanan) {
        if (terkunci) throw GagalMenulis()
        try {
            Files.createDirectories(folder.toPath())
            FileOutputStream(sementara).use {
                it.write(FORMAT.encodeToString(Simpanan.serializer(), isi).toByteArray())
                it.fd.sync()
            }
            if (utama.exists()) pindah(utama, salinan)
            pindah(sementara, utama)
            sinkronkanFolder()
        } catch (e: IOException) {
            throw GagalMenulis(e)
        }
    }

    private fun urai(berkas: File): Simpanan? = try {
        val pohon = FORMAT.parseToJsonElement(berkas.readText()).jsonObject
        val versi = pohon["versi"]?.jsonPrimitive?.int
        if (versi == null || versi !in 1..VERSI_FORMAT) null else dariPohon(pohon).nomorAman()
    } catch (_: IOException) {
        null
    } catch (_: IllegalArgumentException) { // termasuk SerializationException, yang pesannya mengutip isi berkas
        null
    }

    /** Layar terakhir boleh hilang, catatan tidak: bentuk Tempat lebih sering berubah antarversi. */
    private fun dariPohon(pohon: JsonObject): Simpanan = try {
        FORMAT.decodeFromJsonElement(Simpanan.serializer(), pohon)
    } catch (_: SerializationException) {
        FORMAT.decodeFromJsonElement(Simpanan.serializer(), JsonObject(pohon - "tempat"))
    }

    private fun Simpanan.nomorAman(): Simpanan {
        val terbesar = maxOf(catatan.tx.maxOfOrNull { it.id } ?: 0, catatan.sama.maxOfOrNull { it.id } ?: 0)
        return if (catatan.nomor >= terbesar) this else copy(catatan = catatan.copy(nomor = terbesar))
    }

    private fun kesamping(berkas: File): File {
        val tujuan = generateSequence(1) { it + 1 }.map { File(folder, "rusak-$it.json") }.first { !it.exists() }
        return try {
            pindah(berkas, tujuan)
            tujuan
        } catch (_: IOException) {
            // Yang rusak masih di tempatnya. Lebih baik tidak bisa menyimpan daripada menimpanya diam-diam.
            terkunci = true
            berkas
        }
    }

    private fun pindah(dari: File, ke: File) { Files.move(dari.toPath(), ke.toPath(), ATOMIC_MOVE, REPLACE_EXISTING) }

    /** Supaya ganti namanya ikut bertahan bila HP mati mendadak. Windows tidak mengizinkannya, dan di sana memang tidak perlu. */
    private fun sinkronkanFolder() {
        try {
            FileChannel.open(folder.toPath(), StandardOpenOption.READ).use { it.force(true) }
        } catch (_: IOException) {
        }
    }

    private companion object {
        @OptIn(ExperimentalSerializationApi::class)
        val FORMAT = Json {
            encodeDefaults = true // nilai bawaan boleh berubah di versi berikutnya tanpa mengubah arti berkas lama
            explicitNulls = false
            ignoreUnknownKeys = true
        }
    }
}
