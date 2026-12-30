package id.pribadi.catatuang.inti

import kotlin.math.abs

/** Paling besar 999.999.999. */
const val MAKS_ANGKA = 9

/** 1.000.000 dan -15.000. */
fun rupiah(n: Long): String = (if (n < 0) "-" else "") + abs(n).toString().reversed().chunked(3).joinToString(".").reversed()

/**
 * Pengganti nominal selagi disembunyikan (tombol mata). Bentuknya mengikuti "000.000" tetapi bukan angka, dan panjangnya selalu sama, jadi
 * besarnya tidak bisa ditebak. Layar menggambarnya sebagai angka yang buram; nominal aslinya tidak pernah sampai ke sana.
 */
const val SAMAR = "\uE000\uE000\uE000\uE001\uE000\uE000\uE000"

/** Untuk mengukur tempat [SAMAR] di layar. */
fun bentukSamar(teks: String): String = teks.replace('\uE000', '0').replace('\uE001', '.')

/** Untuk pembaca layar. */
fun sebutSamar(teks: String): String = teks.replace(SAMAR, "disembunyikan")

private val GAYA_INGGRIS = Regex("""\d{1,3}(,\d{3})+(\.\d{0,2})?""")
private fun String.angkanya() = filter { it in '0'..'9' }

/**
 * Isian uang dari papan ketik HP, juga yang ditempel. Hasilnya angka polos, boleh diikuti ekor koma: "899000,5".
 * Ekornya tetap tampil selagi diketik tetapi tidak pernah dihitung (temuan A15). Kalau komanya langsung dibuang,
 * angka 5 yang diketik sesudahnya akan menempel ke rupiahnya.
 * Yang melewati batas ditolak seluruhnya dan [lama] dikembalikan (temuan A14).
 */
fun ketikUang(lama: String, teks: String, bolehNol: Boolean = false): String {
    val bersih = teks.filter { it in '0'..'9' || it == ',' || it == '.' }
    val inggris = GAYA_INGGRIS.matches(bersih)
    val utuh = bersih.substringBefore(if (inggris) '.' else ',').angkanya()
    val ekor = if (inggris || ',' !in bersih) "" else "," + bersih.substringAfter(',').angkanya().take(2)
    val angka = utuh.trimStart('0')
    return when {
        angka.length > MAKS_ANGKA -> lama
        angka.isNotEmpty() -> angka + ekor
        bolehNol && utuh.isNotEmpty() -> "0$ekor"
        else -> ""
    }
}

/** Tuts angka milik app. Tuts 000 yang tidak muat ditolak seluruhnya, tidak masuk sebagian. */
fun tekanTuts(lama: String, tuts: String, bolehNol: Boolean = false): String {
    val gabung = (lama + tuts).angkanya()
    val angka = gabung.trimStart('0')
    return when {
        angka.length > MAKS_ANGKA -> lama
        angka.isEmpty() -> if (bolehNol && gabung.isNotEmpty()) "0" else ""
        else -> angka
    }
}

/** Null bila isiannya kosong. */
fun nilaiUang(isian: String): Long? = isian.substringBefore(',').toLongOrNull()

fun tampilUang(isian: String): String =
    nilaiUang(isian)?.let { rupiah(it) + if (',' in isian) "," + isian.substringAfter(',') else "" }.orEmpty()
