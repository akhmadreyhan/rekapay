package id.pribadi.catatuang.inti

import java.time.ZoneId

// Catat sendiri (F6): dari isian ke catatan, dan aturan 8 untuk waktu yang tidak pasti.

internal val Jenis.berkelompok get() = this == Jenis.BELANJA || this == Jenis.TRANSFER

/** Penyamaan [akun] di hari transaksinya, dari yang paling awal. Reyhan harus bilang transaksinya terjadi di sela yang mana. */
internal class PerluDitanya(val akun: Akun, val sama: List<Penyamaan>)

/** Aturan 8. Untuk Pindah, akun tujuannya ikut ditanyakan. */
internal fun Catatan.perluDitanya(i: IsianCatat, zona: ZoneId): List<PerluDitanya> {
    if (i.waktu.pasti) return emptyList()
    val hari = tanggal(i.t, zona)
    // Transaksi yang punya isian "sisa saldo" pasti terjadi sebelum penyamaannya sendiri, jadi juga sebelum semua yang sesudahnya.
    val milikku = i.id?.let { milik[it] }
    return listOfNotNull(i.akun, i.ke.takeIf { i.jenis == Jenis.PINDAH }).distinct().mapNotNull { akun ->
        val sama = penyamaan(akun).filter {
            tanggal(it.t, zona) == hari && (milikku == null || URUTAN_SAMA.compare(it, milikku) < 0) &&
                // Yang disamakan sesudah dicatat sudah pasti sesudahnya. Dilihat dari nomornya, karena jam HP bisa mundur.
                (i.waktu != PilihanWaktu.DICATAT || i.id == null || it.id < i.id)
        }
        if (sama.isEmpty()) null else PerluDitanya(akun, sama)
    }
}

/** Transaksinya terjadi sejak [bawah] dan sebelum [atas]. */
internal class Batas(private val bawah: Long?, private val atas: Long?) {
    /** Jawaban untuk dua akun bisa saling bertentangan. */
    val cocok get() = bawah == null || atas == null || bawah < atas

    /** Untuk [Transaksi.urut]. Sebelum yang pertama berarti tepat sebelumnya, supaya tetap sesudah penyamaan hari-hari sebelumnya. */
    val waktuHitung get() = bawah ?: (atas!! - 1)
}

/** Null bila masih ada yang belum dijawab. */
internal fun IsianCatat.batas(tanya: List<PerluDitanya>): Batas? {
    var bawah: Long? = null
    var atas: Long? = null
    for (q in tanya) {
        val jawaban = urutan.firstOrNull { it.akun == q.akun } ?: return null
        val ke = if (jawaban.sesudah == null) -1 else q.sama.indexOfFirst { it.id == jawaban.sesudah }.also { if (it < 0) return null }
        q.sama.getOrNull(ke)?.saat?.let { bawah = maxOf(bawah ?: it, it) }
        q.sama.getOrNull(ke + 1)?.saat?.let { atas = minOf(atas ?: it, it) }
    }
    return Batas(bawah, atas)
}

/** Yang membuat Simpan belum bisa ditekan. */
internal enum class KurangCatat { NOMINAL, AKUN, URUTAN, BENTROK }

internal fun Catatan.kurangnya(i: IsianCatat, zona: ZoneId): KurangCatat? {
    if ((nilaiUang(i.nominal) ?: 0) <= 0) return KurangCatat.NOMINAL
    if (i.akun == null || i.jenis == Jenis.PINDAH && (i.ke == null || i.ke == i.akun)) return KurangCatat.AKUN
    val tanya = perluDitanya(i, zona).ifEmpty { return null }
    val batas = i.batas(tanya) ?: return KurangCatat.URUTAN
    return if (batas.cocok) null else KurangCatat.BENTROK
}

/**
 * F6.5: kelompok yang terpilih sendiri, dari nama tokonya. Transfer yang namanya belum dikenal masuk Transfer ke orang, seperti di desain,
 * tetapi sebagai tebakan: yang diingat untuk nama itu tetap cuma pilihan Reyhan (F4.5).
 * Null bila Reyhan sudah memilih, sengaja melepas, atau jenisnya tanpa kelompok.
 */
internal fun Catatan.tebakan(i: IsianCatat): Kelompok? {
    if (i.kel != null || !i.jenis.berkelompok || i.lepas == rapi(i.toko)) return null
    val lama = transaksi(i.id)
    // Transaksi lama yang tokonya tidak diganti tetap memakai tebakannya sendiri, seperti di [tebakan] untuk transaksi.
    val dariNama = if (lama?.status == Status.SELESAI && lama.jenis == i.jenis && rapi(lama.toko) == rapi(i.toko)) lama.kelTebak else tebak(i.toko)
    return dariNama ?: Kelompok.ORANG.takeIf { i.jenis == Jenis.TRANSFER }
}

/** Isian untuk membetulkan [x]. [akun] bisa akun baru yang dipilih di layar Transaksi, dan untuk itu belum ada jawabannya. */
internal fun Catatan.isianDari(x: Transaksi, akun: Akun, zona: ZoneId): IsianCatat {
    val i = IsianCatat(
        id = x.id, nominal = x.n.toString(), toko = x.toko, admin = if (x.admin > 0) x.admin.toString() else "", jenis = x.jenis, akun = akun, ke = x.ke,
        waktu = when (x.kapan) {
            null -> PilihanWaktu.PASTI
            Kapan.BARUSAN -> PilihanWaktu.DICATAT
            Kapan.LUPA -> PilihanWaktu.LUPA
            Kapan.KEMARIN -> PilihanWaktu.KEMARIN
        },
        t = x.t, kel = x.kel, lepas = x.lepas, status = x.status,
    )
    // Yang dulu sudah dijawab tidak ditanya lagi.
    return i.copy(
        urutan = perluDitanya(i, zona).filter { it.akun == x.akun || it.akun == x.ke }
            .map { q -> JawabanUrutan(q.akun, q.sama.lastOrNull { sesudah(x, it) }?.id) },
    )
}

/** Catatan sesudah [i] disimpan, dan transaksinya. Null bila isiannya belum lengkap. */
internal fun Catatan.simpan(i: IsianCatat, zona: ZoneId): Pair<Catatan, Transaksi>? {
    val lama = transaksi(i.id)
    if (i.id != null && lama == null || kurangnya(i, zona) != null) return null
    val akun = i.akun!!
    val n = nilaiUang(i.nominal)!!
    val t = i.t
    val kapan = when (i.waktu) {
        PilihanWaktu.DIAM, PilihanWaktu.DICATAT -> Kapan.BARUSAN
        PilihanWaktu.LUPA -> Kapan.LUPA
        PilihanWaktu.KEMARIN -> Kapan.KEMARIN
        PilihanWaktu.BARUSAN, PilihanWaktu.PASTI -> null
    }
    val tanya = perluDitanya(i, zona)
    val urut = when {
        tanya.isNotEmpty() -> i.batas(tanya)!!.waktuHitung
        lama != null && t == lama.t && kapan == lama.kapan -> lama.urut // waktunya tidak disentuh, jadi jawaban F2.15 tetap berlaku
        i.waktu == PilihanWaktu.DIAM || i.waktu == PilihanWaktu.BARUSAN -> urutBaru(t)
        else -> null
    }
    fun isi(x: Transaksi) = x.copy(
        t = t, akun = akun, n = n, jenis = i.jenis, status = if (lama == null) Status.SELESAI else i.status,
        toko = if (i.jenis == Jenis.PINDAH) "" else i.toko.trim(), ke = i.ke.takeIf { i.jenis == Jenis.PINDAH },
        admin = if (i.jenis == Jenis.MASUK) 0 else nilaiUang(i.admin) ?: 0,
        kel = i.kel.takeIf { i.jenis.berkelompok }, kelTebak = tebakan(i), lepas = i.lepas.takeIf { i.jenis.berkelompok }, urut = urut, kapan = kapan,
    )
    val c = if (lama == null) tambah { isi(Transaksi(it, t, akun, n)) } else gantiAkun(lama, akun).ganti(isi(lama))
    val x = c.transaksi(i.id ?: c.nomor)!!
    // Membetulkan yang lain di transaksi lama tidak boleh menimpa pilihan kelompok yang lebih baru (temuan C10).
    val ingat = x.status == Status.SELESAI &&
        (lama == null || x.kel != lama.kel || rapi(x.toko) != rapi(lama.toko) || lama.status != Status.SELESAI && c.tebak(x.toko) == null)
    return (if (ingat) c.ingatkan(x) else c) to x
}
