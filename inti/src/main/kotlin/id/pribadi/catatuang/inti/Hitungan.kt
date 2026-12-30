package id.pribadi.catatuang.inti

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// PRD bagian 5. Semua angka dihitung ulang dari catatan, tidak ada saldo jadi yang disimpan.

/** Waktu hitung: menentukan mana yang terjadi duluan. Yang tampil dan yang menentukan bulan tetap [Transaksi.t] dan [Penyamaan.t]. */
internal val Transaksi.saat get() = urut ?: t
internal val Penyamaan.saat get() = urut ?: t

internal val URUTAN_SAMA = compareBy<Penyamaan>({ it.saat }, { it.id })

/** Aturan 2, 6, 7: hanya yang Selesai mengubah saldo; biaya admin ditanggung akun asal. */
fun Transaksi.pengaruh(akun: Akun): Long = when {
    status != Status.SELESAI -> 0
    jenis == Jenis.MASUK -> if (this.akun == akun) n else 0
    else -> (if (this.akun == akun) -(n + admin) else 0) + (if (jenis == Jenis.PINDAH && ke == akun) n else 0)
}

fun Catatan.penyamaan(akun: Akun): List<Penyamaan> = sama.filter { it.akun == akun }.sortedWith(URUTAN_SAMA)

/** Apakah transaksi [x] dihitung terjadi sesudah penyamaan [s]. */
fun Catatan.sesudah(x: Transaksi, s: Penyamaan): Boolean {
    // Penyamaan dari isian sisa saldo milik x selalu terjadi sesudah x, apa pun jam x (F2.4, temuan A2).
    val milikX = milik[x.id]
    if (milikX != null && milikX.akun == s.akun && URUTAN_SAMA.compare(s, milikX) >= 0) return false
    if (x.urut != null) return x.urut >= s.saat
    return x.t > s.saat || (x.t == s.saat && x.id > s.id)
}

/** Null bila akunnya belum diisi. */
fun Catatan.saldo(akun: Akun): Long? {
    val s = penyamaan(akun).lastOrNull() ?: return null
    return s.angka + tx.sumOf { if (sesudah(it, s)) it.pengaruh(akun) else 0L }
}

/** Saldo catatan tepat sebelum penyamaan [s]; null bila [s] adalah saldo awal. */
fun Catatan.tercatat(s: Penyamaan): Long? {
    val semua = penyamaan(s.akun)
    val lalu = semua.getOrNull(semua.indexOfFirst { it.id == s.id } - 1) ?: return null
    return lalu.angka + tx.sumOf { if (sesudah(it, lalu) && !sesudah(it, s)) it.pengaruh(s.akun) else 0L }
}

/** Aturan 5. Positif: uang keluar yang tidak tercatat. Negatif: uang masuk yang tidak tercatat. */
fun Catatan.selisih(s: Penyamaan): Long = tercatat(s)?.minus(s.angka) ?: 0

fun Catatan.jumlahSaldo(): Long = Akun.entries.sumOf { saldo(it) ?: 0L }

/** Hanya selisih positif, tidak saling mengurangi. [saring] menerima waktu penyamaannya (aturan 9). */
fun Catatan.tidakTercatat(saring: (Long) -> Boolean = { true }): Long =
    sama.sumOf { if (saring(it.t)) selisih(it).coerceAtLeast(0) else 0L }

class IsiKelompok(val jumlah: Long, val isi: List<Transaksi>)

class Keluar(val kelompok: Map<Kelompok, IsiKelompok>) {
    val total: Long = kelompok.values.sumOf { it.jumlah }
}

/** Total keluar per kelompok, yang terbaru di depan. Pindah hanya menyumbang biaya adminnya. */
fun Catatan.keluar(saring: (Long) -> Boolean = { true }): Keluar {
    val isi = Kelompok.entries.associateWith { mutableListOf<Transaksi>() }
    val jumlah = Kelompok.entries.associateWithTo(mutableMapOf()) { 0L }
    fun masuk(k: Kelompok, x: Transaksi, uang: Long) { isi.getValue(k) += x; jumlah[k] = jumlah.getValue(k) + uang }
    tx.filter { it.status == Status.SELESAI && it.jenis != Jenis.MASUK && saring(it.t) }
        .sortedWith(compareByDescending<Transaksi> { it.t }.thenByDescending { it.id })
        .forEach { x ->
            if (x.jenis != Jenis.PINDAH) masuk(kelompok(x), x, x.n)
            if (x.admin != 0L) masuk(Kelompok.ADMIN, x, x.admin)
        }
    return Keluar(Kelompok.entries.associateWith { IsiKelompok(jumlah.getValue(it), isi.getValue(it)) })
}

fun rapi(toko: String): String = toko.trim().lowercase()

/** F4.4: dari pilihan sebelumnya untuk toko yang namanya sama. */
fun Catatan.tebak(toko: String): Kelompok? = ingat[rapi(toko)]

/**
 * Tebakan yang berlaku untuk [x]; null bila Reyhan sudah memilih atau sengaja melepas.
 * Selama Menunggu selalu dihitung ulang dari ingatan terbaru (temuan B11). Sesudah itu memakai tebakan yang tersimpan,
 * supaya transaksi lama tidak ikut berubah saat ingatannya berubah.
 */
fun Catatan.tebakan(x: Transaksi): Kelompok? = when {
    x.kel != null || x.lepas == rapi(x.toko) -> null
    x.status == Status.MENUNGGU -> tebak(x.toko)
    else -> x.kelTebak
}

fun Catatan.kelompok(x: Transaksi): Kelompok = x.kel ?: tebakan(x) ?: Kelompok.BELUM

fun Catatan.menunggu(akun: Akun? = null): List<Transaksi> =
    tx.filter { it.status == Status.MENUNGGU && (akun == null || it.akun == akun) }
        .sortedWith(compareByDescending<Transaksi> { it.t }.thenByDescending { it.id })

/** F2.15: penyamaan di akun [x] yang terjadi sesudah [x] dibuat dan bukan miliknya sendiri. */
fun Catatan.disamakanSesudah(x: Transaksi): List<Penyamaan> =
    penyamaan(x.akun).filter { it.tx != x.id && !sesudah(x, it) }

/** F1.5: saldo awal hanya boleh dihapus selama akunnya belum pernah disamakan lagi. */
fun Catatan.bolehDihapus(s: Penyamaan): Boolean {
    val semua = penyamaan(s.akun)
    return semua.first().id != s.id || semua.size == 1
}

// Perubahan catatan

internal fun Catatan.transaksi(id: Long?): Transaksi? = tx.firstOrNull { it.id == id }

internal fun Catatan.ganti(x: Transaksi): Catatan = copy(tx = tx.map { if (it.id == x.id) x else it })

internal fun Catatan.tambah(buat: (id: Long) -> Transaksi): Catatan = copy(nomor = nomor + 1, tx = tx + buat(nomor + 1))

/** Pembayaran dan penyamaan baru selalu terjadi sesudah semua yang sudah tercatat, juga bila jam HP mundur. Null bila jamnya memang sudah lebih akhir. */
internal fun Catatan.urutBaru(kini: Long): Long? {
    val akhir = maxOf(tx.maxOfOrNull { it.saat } ?: 0, sama.maxOfOrNull { it.saat } ?: 0)
    return if (kini > akhir) null else akhir + 1
}

internal fun Catatan.samakan(akun: Akun, angka: Long, kini: Long, tx: Long? = null): Catatan =
    copy(nomor = nomor + 1, sama = sama + Penyamaan(nomor + 1, akun, kini, angka, tx, urutBaru(kini)))

/** F2.6: penyamaan dari isian sisa saldo ikut pindah. Jawaban F2.15 tetap berlaku, karena kapan dibayarnya tidak ikut berubah. */
internal fun Catatan.gantiAkun(x: Transaksi, akun: Akun): Catatan =
    if (x.akun == akun) this
    else ganti(x.copy(akun = akun)).let { c -> c.copy(sama = c.sama.map { if (it.tx == x.id) it.copy(akun = akun) else it }) }

/** F4.5: hanya pilihan Reyhan yang diingat, bukan tebakan. */
internal fun Catatan.ingatkan(x: Transaksi): Catatan =
    if (x.kel == null || rapi(x.toko).isEmpty() || x.jenis == Jenis.PINDAH || x.jenis == Jenis.MASUK) this
    else copy(ingat = ingat + (rapi(x.toko) to x.kel))

// Kalender

internal fun tanggal(t: Long, zona: ZoneId): LocalDate = Instant.ofEpochMilli(t).atZone(zona).toLocalDate()

/** Aturan 9. Nomor bulan yang berurutan melewati pergantian tahun. */
fun kodeBulan(t: Long, zona: ZoneId): Int = tanggal(t, zona).let { it.year * 12 + it.monthValue - 1 }
