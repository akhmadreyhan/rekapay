package id.pribadi.catatuang.inti

import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

private val BULAN = listOf("Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus", "September", "Oktober", "November", "Desember")

/** Waktu dalam kalimat, dilihat dari [kini]. */
class Kalender(private val kini: Long, private val zona: ZoneId) {
    val jamKini: Int get() = Instant.ofEpochMilli(kini).atZone(zona).hour

    fun hariLalu(t: Long): Int = ChronoUnit.DAYS.between(tanggal(t, zona), tanggal(kini, zona)).toInt()

    /** "24 Des" */
    fun tgl(t: Long): String = tanggal(t, zona).let { "${it.dayOfMonth} ${BULAN[it.monthValue - 1].take(3)}" }

    /** "08.05" */
    fun pukul(t: Long): String = Instant.ofEpochMilli(t).atZone(zona).let { "%02d.%02d".format(java.util.Locale.ROOT, it.hour, it.minute) }

    /** "barusan", "hari ini", "kemarin", "5 hari lalu" */
    fun kapan(t: Long): String {
        val h = hariLalu(t)
        return when {
            h <= 0 -> if (kini - t < 10 * MENIT) "barusan" else "hari ini"
            h == 1 -> "kemarin"
            else -> "$h hari lalu"
        }
    }

    /** "Hari ini", "Kemarin", "24 Des" */
    fun harinya(t: Long): String = when (hariLalu(t)) { 0 -> "Hari ini"; 1 -> "Kemarin"; else -> tgl(t) }

    fun kecil(t: Long): String = harinya(t).replaceFirstChar { it.lowercaseChar() }

    fun lewatJam(t: Long, jam: Int): Boolean = kini - t >= jam * 60 * MENIT

    private companion object { const val MENIT = 60_000L }
}
