package id.pribadi.catatuang.inti

import id.pribadi.catatuang.inti.Akun.DANA
import id.pribadi.catatuang.inti.Akun.GOPAY
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private const val MENIT = 60_000L
private const val JAM = 60 * MENIT
private const val HARI = 24 * JAM

/** Yang harus benar-benar terpakai. Tesnya gagal kalau salah satunya terpakai kurang dari [paling] kali. */
private enum class Cabang(val paling: Int = 100) {
    BARU_BELANJA, BARU_TRANSFER, BARU_PINDAH, BARU_MASUK, BARU_ADMIN, BARU_TANPA_ADMIN,
    BARU_DIAM, BARU_BARUSAN, BARU_LUPA, BARU_KEMARIN, BARU_TANGGAL, TANGGAL_BELUM_LEWAT, AKUN_BELUM_DIISI,
    TANYA_DIAM, TANYA_LUPA, TANYA_KEMARIN, JAWAB_SEBELUM, JAWAB_DI_ANTARA, JAWAB_SESUDAH, TANYA_DUA_AKUN, JAWABAN_BENTROK, PASTI_TIDAK_DITANYA, SIMPAN_DITAHAN,
    BETULKAN_NOMINAL, BETULKAN_AKUN, BETULKAN_JENIS, BETULKAN_STATUS, BETULKAN_BARUSAN, BETULKAN_LUPA, BETULKAN_KEMARIN, BETULKAN_TANGGAL,
    BETULKAN_WAKTU_TETAP, JAWABAN_LAMA_TERPILIH, WAKTU_LEWAT_SISA_SENDIRI(30), SISA_IKUT_PINDAH,
    GANTI_AKUN_LANGSUNG, GANTI_AKUN_DITANYA(50), GANTI_AKUN_BATAL(15),
    HAPUS_DARI_TRANSAKSI, HAPUS_DARI_CATAT, HAPUS_PENYAMAAN, BETULKAN_PENYAMAAN,
    SAMAKAN, SAMAKAN_DITAHAN, BAYAR, SELESAI_DENGAN_SISA, TANYA_F2_15(30), DIBATALKAN, BALIK_STATUS,
    TUTUP_PAKSA, DIMATIKAN_LALU_LANJUT, DITINGGAL_SEJAM(30), GANTI_HARI, TENGAH_MALAM_DI_CATAT(30), MUNDUR_SEHARI_YANG_SAMA, MUNDUR_LEWAT_HARI(30), JAM_SAMA_PERSIS,
}

/**
 * Catat sendiri dipakai acak, dicampur Bayar QRIS dan Samakan, lalu dibandingkan dengan [Buku] sesudah tiap langkah.
 * Buku tahu kapan tiap kejadian sebenarnya terjadi, dan setiap pertanyaan app dijawab menurut itu. PRD bagian 5, F2.4, F2.6, F2.15, F4.4, F4.5, dan F6.
 */
class CatatAcakTest {
    @get:Rule val sementara = TemporaryFolder()

    /** Waktu yang sebenarnya selalu maju, sedangkan jam HP bisa dimundurkan. [nyata]: milidetik sejak app pertama dipakai. */
    private class JamHp(private val mulai: Long) {
        private class Ruas(val dari: Long, val jam: Long)
        private val ruas = mutableListOf(Ruas(0, mulai))
        var nyata = 0L
            private set
        val kini get() = pada(nyata)

        private fun pada(nyata: Long) = ruas.last { it.dari <= nyata }.let { it.jam + nyata - it.dari }
        private fun akhir(i: Int) = ruas.getOrNull(i + 1)?.let { it.dari - 1 } ?: nyata
        fun maju(ms: Long) { nyata += ms }
        fun setel(jam: Long) { nyata++; ruas += Ruas(nyata, maxOf(jam, mulai)) }

        /** Selama kapan saja HP menunjukkan [tanggal]. Lebih dari satu selang berarti tanggal itu sempat terulang. */
        fun selang(tanggal: LocalDate): List<LongRange> {
            val buka = tanggal.atStartOfDay(ZONA).toInstant().toEpochMilli()
            val hasil = mutableListOf<LongRange>()
            ruas.forEachIndexed { i, r ->
                val a = maxOf(r.dari, r.dari + buka - r.jam)
                val b = minOf(akhir(i), r.dari + buka + HARI - 1 - r.jam)
                if (a > b) return@forEachIndexed
                if (hasil.lastOrNull()?.last == a - 1) hasil += hasil.removeAt(hasil.lastIndex).first..b else hasil += a..b
            }
            return hasil
        }

        /** Kapan HP menunjukkan [jam]. Null bila belum pernah, atau jam itu terulang karena jamnya dimundurkan. */
        fun sekali(jam: Long): Long? = ruas.indices.mapNotNull { i -> (ruas[i].dari + jam - ruas[i].jam).takeIf { it in ruas[i].dari..akhir(i) } }.singleOrNull()
    }

    /**
     * [w]: kapan kejadiannya, sepuluh kali [JamHp.nyata] supaya masih ada tempat tepat sebelum dan tepat sesudahnya.
     * [ditulis]: [JamHp.nyata] waktu "barusan", "lupa jam", atau "kemarin"-nya dinyatakan.
     */
    private class Tx(
        var akun: Akun, var n: Long, var t: Long, var w: Long, var ditulis: Long, var jenis: Jenis = Jenis.BELANJA, var status: Status = Status.MENUNGGU, var ke: Akun? = null,
        var admin: Long = 0, var toko: String = "", var kel: Kelompok? = null, var tebak: Kelompok? = null, var lepas: String? = null, var kapan: Kapan? = null,
    )

    private class Sama(var akun: Akun, var angka: Long, val t: Long, val w: Long, val tx: Long?)

    /** Isian layar Catat menurut Buku. [rentang]: kejadiannya di antara kapan dan kapan, bila waktunya baru dinyatakan dan tidak pasti. */
    private class Isian(val id: Long?, val lama: Tx?) {
        var jenis = lama?.jenis ?: Jenis.BELANJA
        var status = lama?.status ?: Status.SELESAI
        var akun = lama?.akun
        var ke = lama?.ke
        var n = lama?.n ?: 0
        var admin = lama?.admin ?: 0
        var toko = lama?.toko ?: ""
        var kel = lama?.kel
        var lepas = lama?.lepas
        var waktu = when {
            lama == null -> PilihanWaktu.DIAM
            lama.kapan == Kapan.BARUSAN -> PilihanWaktu.DICATAT
            lama.kapan == Kapan.LUPA -> PilihanWaktu.LUPA
            lama.kapan == Kapan.KEMARIN -> PilihanWaktu.KEMARIN
            else -> PilihanWaktu.PASTI
        }
        var t = lama?.t ?: 0
        var w = lama?.w ?: 0
        var ditulis = lama?.ditulis ?: 0
        var rentang: LongRange? = null
        /** Akun, jenis, dan waktunya belum disentuh, jadi jawaban lamanya masih berlaku. */
        var utuh = lama != null
        val akunnya get() = listOfNotNull(akun, ke.takeIf { jenis == Jenis.PINDAH })
        val tidakPasti get() = waktu != PilihanWaktu.BARUSAN && waktu != PilihanWaktu.PASTI
    }

    private class Buku(val r: Random, val penyimpanan: Penyimpanan, val terpakai: IntArray) {
        val hp = JamHp(jam(8, tanggal = 20))
        val c = Coba().also { it.kini = hp.kini }
        val tx = sortedMapOf<Long, Tx>()
        val sama = sortedMapOf<Long, Sama>()
        val ingat = mutableMapOf<String, Kelompok>()
        val cerita = mutableListOf<String>()
        var dilewati = 0

        private fun pakai(vararg cabang: Cabang) = cabang.forEach { terpakai[it.ordinal]++ }
        private fun ceritakan(teks: String) { cerita += pukul(c.kini, "dd HH.mm.ss") + " " + teks }
        private fun lewat(ms: Long) { hp.maju(ms); c.kini = hp.kini }
        private fun setel(jam: Long) { hp.setel(jam); c.kini = hp.kini; ceritakan("jam HP disetel") }

        // ---- pembukuannya sendiri

        /** F2.4: yang punya isian sisa saldo selalu terjadi sebelum penyamaannya itu, apa pun jam yang dipilih belakangan. */
        private fun milik(id: Long?) = sama.values.firstOrNull { it.tx != null && it.tx == id }
        private fun saat(id: Long, x: Tx) = milik(id)?.let { minOf(x.w, it.w - 1) } ?: x.w

        private fun pengaruh(x: Tx, akun: Akun): Long {
            if (x.status != Status.SELESAI) return 0
            if (x.jenis == Jenis.MASUK) return if (x.akun == akun) x.n else 0
            val keluar = if (x.akun == akun) x.n + x.admin else 0
            return (if (x.jenis == Jenis.PINDAH && x.ke == akun) x.n else 0) - keluar
        }

        private fun disamakan(akun: Akun) = sama.values.filter { it.akun == akun }.sortedBy { it.w }
        private fun mutasi(akun: Akun, dari: Long, sampai: Long) = tx.entries.filter { (id, x) -> saat(id, x) in dari..sampai }.sumOf { (_, x) -> pengaruh(x, akun) }
        fun saldo(akun: Akun): Long? = disamakan(akun).lastOrNull()?.let { it.angka + mutasi(akun, it.w, Long.MAX_VALUE) }
        private fun selisih(s: Sama): Long {
            val lalu = disamakan(s.akun).lastOrNull { it.w < s.w } ?: return 0
            return lalu.angka + mutasi(s.akun, lalu.w, s.w) - s.angka
        }

        private fun nama(toko: String) = toko.trim().lowercase()
        private val Jenis.punyaKelompok get() = this == Jenis.BELANJA || this == Jenis.TRANSFER
        private fun ingatkan(toko: String, kel: Kelompok?) { if (kel != null && nama(toko) != "") ingat[nama(toko)] = kel }

        private fun keluarPerKelompok(saring: (Tx) -> Boolean = { true }): Map<Kelompok, Long> {
            val hasil = Kelompok.entries.associateWithTo(mutableMapOf()) { 0L }
            for (x in tx.values) if (x.status == Status.SELESAI && x.jenis != Jenis.MASUK && saring(x)) {
                if (x.jenis != Jenis.PINDAH) hasil.merge(x.kel ?: x.tebak ?: Kelompok.BELUM, x.n, Long::plus)
                hasil.merge(Kelompok.ADMIN, x.admin, Long::plus)
            }
            return hasil
        }

        // ---- kapan app harus bertanya (aturan 8 dan F6.7)

        private fun harusDitanya(d: Isian) = if (d.tidakPasti) disamakanHariItu(d) else emptyList()

        private fun disamakanHariItu(d: Isian): List<Pair<Akun, List<Sama>>> {
            val harinya = hari(d.t)
            val punya = milik(d.id)
            return d.akunnya.map { akun ->
                akun to disamakan(akun).filter {
                    // Yang disamakan sesudah "barusan" dicatat sudah pasti sesudahnya.
                    // Begitu juga yang disamakan sesudah isian sisa saldonya sendiri.
                    hari(it.t) == harinya && (punya == null || it.w < punya.w) && (d.waktu != PilihanWaktu.DICATAT || it.w < d.ditulis * 10)
                }
            }.filter { it.second.isNotEmpty() }
        }

        /**
         * Tanggal di HP yang terulang membuat jawaban Reyhan sendiri tidak jelas, jadi tidak dipakai: tidak ada jawaban yang benar untuk dibandingkan.
         * Begitu juga akun tujuan yang disamakan di antara isian sisa saldo dan jam yang dipilih.
         */
        private fun jelas(d: Isian): Boolean {
            val punya = milik(d.id)
            if (d.jenis == Jenis.PINDAH && punya != null && (d.waktu == PilihanWaktu.BARUSAN || d.w > punya.w)) return false
            if (punya != null && d.akun != d.lama!!.akun && terlambatDitanya(punya, d.id!!, d.akun!!)) return false
            return when (d.waktu) {
                PilihanWaktu.BARUSAN, PilihanWaktu.PASTI -> true
                PilihanWaktu.LUPA, PilihanWaktu.KEMARIN -> hp.selang(hari(d.t)).size <= 1
                PilihanWaktu.DIAM, PilihanWaktu.DICATAT -> selangDicatat(d).first.let { awal -> harusDitanya(d).all { (_, s) -> s.all { it.w >= awal * 10 } } }
            }
        }

        /** Hari waktu "barusan"-nya dicatat. */
        private fun selangDicatat(d: Isian) = hp.selang(hari(d.t)).single { d.ditulis in it }

        /** F2.6: penyamaan yang ikut pindah bisa mendarat di hari dan akun transaksi yang waktunya tidak pasti, padahal itu belum pernah ditanyakan. */
        private fun terlambatDitanya(s: Sama, pemilik: Long, akun: Akun) = tx.any { (id, z) ->
            id != pemilik && z.kapan != null && (z.akun == akun || z.jenis == Jenis.PINDAH && z.ke == akun) && hari(z.t) == hari(s.t) && s.w < z.ditulis * 10
        }

        // ---- langkah-langkahnya

        // Kebanyakan tiga akun saja, supaya transaksi dan penyamaannya sering bertemu.
        private fun akunAcak() = if (r.nextInt(6) == 0) Akun.entries.random(r) else Akun.entries[r.nextInt(3)]
        private fun nominal() = 1 + r.nextLong(90_000)
        private fun toko() = listOf("", "Kopi", "kopi ", "Budi", "Go Transit").random(r)
        private fun kelompok() = (Kelompok.UTAMA + Kelompok.LAIN).random(r)

        fun waktuBerjalan() {
            val hariIni = hari(c.kini)
            when (r.nextInt(100)) {
                in 0..5 -> { setel(c.kini - 1 - r.nextLong(3 * JAM)); pakai(if (hari(c.kini) == hariIni) Cabang.MUNDUR_SEHARI_YANG_SAMA else Cabang.MUNDUR_LEWAT_HARI) }
                6 -> { setel(c.kini - r.nextLong(2 * HARI)); pakai(if (hari(c.kini) == hariIni) Cabang.MUNDUR_SEHARI_YANG_SAMA else Cabang.MUNDUR_LEWAT_HARI) }
                in 7..10 -> { setel(c.kini - 1); pakai(Cabang.JAM_SAMA_PERSIS) } // jam kejadian berikutnya sama sampai milidetiknya
                in 11..17 -> lewat(r.nextLong(3 * HARI))
                else -> lewat(1 + r.nextLong(50 * MENIT))
            }
            if (hari(c.kini) > hariIni) pakai(Cabang.GANTI_HARI)
        }

        private fun terjadi() = (hp.nyata * 10).also { lewat(1) }

        fun samakan() {
            val akun = akunAcak()
            val angka = r.nextLong(1_000_000)
            ceritakan("samakan $akun jadi $angka")
            c.tekan(Aksi.BukaKartu(akun))
            if (c.k.layar == Layar.AKUN) c.tekan(Aksi.KeSamakan)
            c.tuts(angka).tekan(Aksi.Samakan)
            if (tx.values.any { it.akun == akun && it.status == Status.MENUNGGU }) pakai(Cabang.SAMAKAN_DITAHAN) // F1.6: harusnya tidak terjadi apa-apa
            else { pakai(Cabang.SAMAKAN); sama[c.idAkhir] = Sama(akun, angka, c.kini, terjadi(), null) }
            c.pulang()
        }

        fun betulkanSama() {
            val id = sama.keys.randomOrNull(r) ?: return
            val s = sama.getValue(id)
            c.tekan(Aksi.BukaKartu(s.akun)).tekan(baris("sama-$id"))
            val boleh = disamakan(s.akun).let { it.size == 1 || it.first() !== s }
            assertEquals("F1.5", boleh, c.tampilSamakan().hapus != null)
            if (r.nextInt(3) == 0) {
                ceritakan("hapus penyamaan $id")
                c.tekan(Aksi.Hapus, Aksi.Hapus)
                if (boleh) { sama -= id; pakai(Cabang.HAPUS_PENYAMAAN) }
            } else {
                s.angka = r.nextLong(1_000_000)
                ceritakan("betulkan penyamaan $id jadi ${s.angka}")
                repeat(9) { c.tekan(Aksi.HapusAngka) }
                c.tuts(s.angka).tekan(Aksi.Samakan)
                pakai(Cabang.BETULKAN_PENYAMAAN)
            }
            c.pulang()
        }

        fun bayar() {
            val akun = akunAcak()
            val n = nominal()
            ceritakan("bayar $n lewat $akun")
            val t = c.kini
            c.bayar(akun, n)
            tx[c.idAkhir] = Tx(akun, n, t, terjadi(), 0)
            pakai(Cabang.BAYAR)
            val id = c.idAkhir
            repeat(r.nextInt(4)) { if (c.k.layar == Layar.TRANSAKSI) urus(id) }
            tinggalkan(id)
            c.pulang()
        }

        /** Dari Beranda ke transaksinya, lewat baris yang memang tampil. */
        private fun buka(id: Long) {
            val x = tx.getValue(id)
            if (x.status == Status.MENUNGGU) c.tekan(c.tampilBeranda().menunggu.single { it.id == id }.aksi)
            else c.tekan(Aksi.BukaKartu(if (x.jenis == Jenis.PINDAH && r.nextBoolean()) x.ke!! else x.akun)).tekan(baris("tx-$id"))
        }

        private fun baris(kunci: String) = c.tampilAkun().riwayat.flatMap { it.isi }.single { it.kunci == kunci }.aksi

        fun bukaTransaksi() {
            // Yang baru lebih sering dibuka, karena masih sehari dengan penyamaan dan transaksi lain.
            val id = tx.keys.toList().takeLast(if (r.nextInt(3) == 0) 60 else 6).randomOrNull(r) ?: return
            buka(id)
            if (c.k.layar == Layar.CATAT) betulkan(id)
            else {
                repeat(1 + r.nextInt(3)) { if (c.k.layar == Layar.TRANSAKSI && c.k.tempat.txId == id) urus(id) }
                tinggalkan(id)
            }
            c.pulang()
        }

        /** Nama toko yang baru dibetulkan di halaman transaksi diingat waktu halamannya ditinggal. */
        private var tokoDiubah = false
        private fun tinggalkan(id: Long) {
            val x = tx[id]
            if (tokoDiubah && x != null) { x.toko = x.toko.trim(); if (x.status == Status.SELESAI) ingatkan(x.toko, x.kel) }
            tokoDiubah = false
        }

        private fun tebakan(x: Tx) = if (x.kel != null || x.lepas == nama(x.toko)) null else ingat[nama(x.toko)]

        /** Satu tindakan di halaman transaksi. */
        private fun urus(id: Long) {
            val x = tx.getValue(id)
            val menunggu = x.status == Status.MENUNGGU
            when (r.nextInt(if (menunggu) 14 else 11)) {
                0, 1, 2 -> gantiAkun(id, x)
                3 -> { x.n = nominal(); ceritakan("nominal $id jadi ${x.n}"); c.tekan(Aksi.KetikNominal(""), Aksi.KetikNominal(x.n.toString()), Aksi.NominalDitinggal) }
                4 -> {
                    val baru = toko()
                    ceritakan("toko $id jadi '$baru'")
                    c.tekan(Aksi.KetikToko(baru))
                    if (nama(baru) != nama(x.toko)) { x.toko = baru; x.tebak = tebakan(x) }
                    x.toko = baru
                    tokoDiubah = true
                }
                5 -> if (x.status != Status.DIBATALKAN) {
                    val k = kelompok()
                    ceritakan("kelompok $id $k")
                    c.tekan(Aksi.PilihKelompok(k))
                    if (x.kel == k) { x.kel = null; x.lepas = nama(x.toko) } else { x.kel = k; x.lepas = null }
                    x.tebak = null
                    if (!menunggu) ingatkan(x.toko, x.kel)
                }
                6 -> if (!menunggu) {
                    ceritakan("balik status $id")
                    c.tekan(Aksi.BalikStatus)
                    x.tebak = x.tebak ?: tebakan(x)
                    x.toko = x.toko.trim()
                    x.status = if (x.status == Status.SELESAI) Status.DIBATALKAN else Status.SELESAI
                    if (x.status == Status.SELESAI && nama(x.toko) !in ingat) ingatkan(x.toko, x.kel)
                    tokoDiubah = false
                    pakai(Cabang.BALIK_STATUS)
                }
                7 -> if (!menunggu && r.nextInt(3) == 0) { ceritakan("hapus $id dari Transaksi"); c.tekan(Aksi.Hapus, Aksi.Hapus); tx -= id; tokoDiubah = false; pakai(Cabang.HAPUS_DARI_TRANSAKSI) }
                8, 9, 10 -> if (!menunggu) { tinggalkan(id); c.tekan(Aksi.Betulkan); betulkan(id) } else selesai(id, x)
                11 -> {
                    ceritakan("batalkan $id")
                    c.tekan(Aksi.Batalkan)
                    x.status = Status.DIBATALKAN; x.toko = x.toko.trim(); x.tebak = tebakan(x)
                    tokoDiubah = false
                    pakai(Cabang.DIBATALKAN)
                }
                else -> selesai(id, x)
            }
        }

        private fun selesai(id: Long, x: Tx) {
            val sisa = if (r.nextBoolean()) r.nextLong(1_000_000) else null
            ceritakan("selesai $id" + if (sisa != null) " sisa $sisa" else "")
            if (sisa != null) c.tekan(Aksi.KetikSisa(sisa.toString()))
            c.tekan(Aksi.Selesai)
            val sesudahnya = disamakan(x.akun).filter { it.w > x.w }
            val tanya = c.tampilTransaksi().tanya
            assertEquals("F2.15 ditanya", sesudahnya.isNotEmpty(), tanya != null)
            if (tanya != null) {
                pakai(Cabang.TANYA_F2_15)
                assertEquals(sesudahnya.size + 1, tanya.pilihan.size)
                val pilih = r.nextInt(tanya.pilihan.size)
                ceritakan("dijawab $pilih")
                c.tekan(tanya.pilihan[pilih].aksi)
                if (pilih > 0) x.w = sesudahnya[pilih - 1].w + 1
            }
            x.status = Status.SELESAI
            x.toko = x.toko.trim()
            x.tebak = tebakan(x)
            ingatkan(x.toko, x.kel)
            tokoDiubah = false
            if (sisa != null) { sama[c.idAkhir] = Sama(x.akun, sisa, c.kini, terjadi(), id); pakai(Cabang.SELESAI_DENGAN_SISA) }
        }

        private fun pindahkan(id: Long, x: Tx, akun: Akun) {
            if (x.akun != akun) milik(id)?.let { it.akun = akun; pakai(Cabang.SISA_IKUT_PINDAH) }
            x.akun = akun
        }

        private fun gantiAkun(id: Long, x: Tx) {
            val akun = akunAcak()
            val d = Isian(id, x).also { it.akun = akun; it.utuh = false }
            if (!jelas(d)) { dilewati++; return }
            ceritakan("ganti akun $id jadi $akun")
            c.tekan(Aksi.BukaPilihanAkun, Aksi.PilihAkun(akun))
            val ditanya = akun != x.akun && harusDitanya(d).isNotEmpty()
            assertEquals("Ganti akun ditanya", if (ditanya) Layar.CATAT else Layar.TRANSAKSI, c.k.layar)
            if (!ditanya) { pindahkan(id, x, akun); if (x.status != Status.MENUNGGU) pakai(Cabang.GANTI_AKUN_LANGSUNG); return }
            tinggalkan(id)
            d.toko = x.toko
            jawab(d)
            if (r.nextInt(4) == 0) { ceritakan("batal"); c.tekan(Aksi.Kembali); pakai(Cabang.GANTI_AKUN_BATAL) } else { simpan(d); pakai(Cabang.GANTI_AKUN_DITANYA) }
        }

        // ---- layar Catat

        fun catatBaru() {
            c.tekan(Aksi.KeCatat)
            val d = Isian(null, null)
            d.t = c.kini; d.ditulis = hp.nyata
            val akun = akunAcak()
            val ke = (Akun.entries - akun).let { semua -> if (r.nextInt(5) == 0) semua.random(r) else semua.take(2).random(r) }
            val langkah = mutableListOf({ aturNominal(d) }, { aturAkun(d, akun, ke) }, { aturWaktu(d) })
            if (r.nextInt(4) > 0) langkah += { aturJenis(d, Jenis.entries.random(r)) }
            if (r.nextInt(2) == 0) langkah += { aturAdmin(d) }
            if (r.nextInt(3) > 0) langkah += { aturToko(d) }
            repeat(r.nextInt(3)) { langkah += { aturKelompok(d) } }
            for (l in langkah.shuffled(r)) { l(); if (!jeda()) return }
            aturAkun(d, akun, ke)
            if (!siap(d)) { c.pulang(); return }
            if (saldo(akun) == null) pakai(Cabang.AKUN_BELUM_DIISI)
            jawab(d)
            if (!jeda()) return
            simpan(d)
            pakai(
                Cabang.valueOf("BARU_" + d.jenis.name), if (tx.getValue(c.idAkhir).admin > 0) Cabang.BARU_ADMIN else Cabang.BARU_TANPA_ADMIN,
                Cabang.valueOf("BARU_" + if (d.waktu == PilihanWaktu.PASTI) "TANGGAL" else d.waktu.name),
            )
            c.pulang()
        }

        private fun betulkan(id: Long) {
            val x = tx.getValue(id)
            val d = Isian(id, x)
            assertEquals(Layar.CATAT, c.k.layar)
            if (!jelas(d)) { dilewati++; c.tekan(Aksi.Kembali); return }
            if (r.nextInt(12) == 0) { ceritakan("hapus $id dari Catat"); c.tekan(Aksi.Hapus, Aksi.Hapus); tx -= id; pakai(Cabang.HAPUS_DARI_CATAT); return }
            ceritakan("betulkan $id")
            val langkah = mutableListOf<() -> Unit>()
            var akun = x.akun
            var ke = x.ke ?: (Akun.entries - akun).take(3).random(r)
            var dipakai = listOf<Cabang>()
            if (r.nextInt(3) == 0) { langkah += { aturNominal(d) }; dipakai += Cabang.BETULKAN_NOMINAL }
            if (r.nextInt(3) == 0) { akun = akunAcak(); if (akun == ke || r.nextInt(3) == 0) ke = (Akun.entries - akun).take(3).random(r); if (akun != x.akun) dipakai += Cabang.BETULKAN_AKUN }
            if (r.nextInt(4) == 0) { val j = Jenis.entries.random(r); langkah += { aturJenis(d, j) }; if (j != x.jenis) dipakai += Cabang.BETULKAN_JENIS }
            if (r.nextInt(3) == 0) langkah += { aturWaktu(d) }
            if (x.status == Status.DIBATALKAN && r.nextInt(2) == 0) {
                langkah += { c.tekan(Aksi.CatatStatus); d.status = if (d.status == Status.SELESAI) Status.DIBATALKAN else Status.SELESAI }
                dipakai += Cabang.BETULKAN_STATUS
            }
            if (r.nextInt(5) == 0) langkah += { aturAdmin(d) }
            if (r.nextInt(5) == 0) langkah += { aturToko(d) }
            if (r.nextInt(5) == 0) langkah += { aturKelompok(d) }
            for (l in langkah.shuffled(r)) { l(); if (!jeda()) return }
            aturAkun(d, akun, ke)
            if (!siap(d)) { c.tekan(Aksi.Kembali); return }
            if (d.rentang == null && d.waktu != PilihanWaktu.BARUSAN && d.t == x.t && d.waktu != PilihanWaktu.PASTI) dipakai += Cabang.BETULKAN_WAKTU_TETAP
            jawab(d)
            if (!jeda()) return
            simpan(d)
            pakai(*dipakai.toTypedArray())
            if (milik(id).let { it != null && x.w > it.w }) pakai(Cabang.WAKTU_LEWAT_SISA_SENDIRI)
        }

        private fun aturNominal(d: Isian) { d.n = nominal(); c.tekan(Aksi.CatatNominal(""), Aksi.CatatNominal(d.n.toString())) }

        private fun aturAdmin(d: Isian) {
            if (c.tampilCatat().admin == null) return
            d.admin = if (r.nextInt(4) == 0) 0 else 1 + r.nextLong(9_000)
            c.tekan(Aksi.CatatAdmin(""), Aksi.CatatAdmin(d.admin.toString()))
        }

        private fun aturToko(d: Isian) { if (c.tampilCatat().labelNama != null) { d.toko = toko(); c.tekan(Aksi.CatatToko(d.toko)) } }

        private fun aturKelompok(d: Isian) {
            if (!d.jenis.punyaKelompok) return
            val k = d.kel.takeIf { r.nextInt(3) == 0 } ?: kelompok()
            c.tekan(Aksi.BukaBaris(BarisCatat.KELOMPOK), Aksi.CatatKelompok(k))
            if (d.kel == k) { d.kel = null; d.lepas = nama(d.toko) } else { d.kel = k; d.lepas = null }
        }

        private fun aturJenis(d: Isian, j: Jenis) {
            c.tekan(Aksi.CatatJenis(j))
            if (j == d.jenis) return
            d.jenis = j
            d.utuh = false
            if (j == Jenis.BELANJA && d.kel == Kelompok.ORANG) d.kel = null
        }

        /** Menekan akunnya sampai yang tampil sudah benar. */
        private fun aturAkun(d: Isian, akun: Akun, ke: Akun) {
            fun tampak(b: BarisCatat) = c.tampilCatat().baris.singleOrNull { it.baris == b }?.akun
            if (tampak(BarisCatat.AKUN) != akun) { c.tekan(Aksi.CatatAkun(akun)); d.utuh = false }
            if (d.jenis == Jenis.PINDAH && tampak(BarisCatat.KE) != ke) { c.tekan(Aksi.CatatKe(ke)); d.utuh = false }
            d.akun = akun
            d.ke = ke
        }

        private fun aturWaktu(d: Isian) {
            val batas = milik(d.id)?.let { it.w / 10 } ?: Long.MAX_VALUE // kejadian yang waktunya tidak pasti tidak mungkin sesudah isian sisa saldonya
            val pilih = r.nextInt(if (d.lama == null) 6 else 4)
            when (pilih) {
                0 -> {
                    c.tekan(Aksi.CatatWaktu(PilihanWaktu.BARUSAN))
                    if (d.waktu == PilihanWaktu.BARUSAN) return // sudah terpilih: tidak ada yang berubah
                    d.waktu = PilihanWaktu.BARUSAN; d.t = c.kini; d.ditulis = hp.nyata; d.w = hp.nyata * 10; d.rentang = null
                }
                1, 2 -> {
                    val lupa = pilih == 1
                    if (d.waktu == (if (lupa) PilihanWaktu.LUPA else PilihanWaktu.KEMARIN)) { c.tekan(Aksi.CatatWaktu(d.waktu)); return } // sudah terpilih
                    val harinya = if (lupa) hari(c.kini) else hari(c.kini).minusDays(1)
                    val selang = hp.selang(harinya)
                    val rentang = selang.singleOrNull()?.let { it.first..minOf(it.last, batas - 1) } ?: -2L..-1L
                    if (selang.size > 1 || rentang.isEmpty()) return
                    d.waktu = if (lupa) PilihanWaktu.LUPA else PilihanWaktu.KEMARIN
                    c.tekan(Aksi.CatatWaktu(d.waktu))
                    d.t = if (lupa) c.kini else harinya.atTime(LocalTime.NOON).atZone(ZONA).toInstant().toEpochMilli()
                    d.ditulis = hp.nyata
                    d.rentang = rentang
                }
                3 -> {
                    val (t, nyata) = tanggalLain() ?: return
                    if (t / MENIT == d.t / MENIT) return // menit yang sama dianggap tidak diganti: ada tes tersendiri di CatatTest
                    c.tekan(Aksi.CatatTanggal(t))
                    d.waktu = PilihanWaktu.PASTI
                    d.t = t
                    d.w = nyata * 10 + 5
                    d.rentang = null
                }
                else -> { // tidak disentuh, atau cuma mencoba tanggal yang belum lewat
                    if (pilih == 5) { c.tekan(Aksi.CatatTanggal(c.kini + 1 + r.nextLong(HARI))); pakai(Cabang.TANGGAL_BELUM_LEWAT) }
                    return
                }
            }
            d.utuh = false
            if (d.lama != null) pakai(listOf(Cabang.BETULKAN_BARUSAN, Cabang.BETULKAN_LUPA, Cabang.BETULKAN_KEMARIN, Cabang.BETULKAN_TANGGAL)[pilih])
        }

        /** Tanggal dan jam (bulat ke menit, seperti pemilihnya) di antara kejadian yang sudah ada, dan kapan itu sebenarnya. */
        private fun tanggalLain(): Pair<Long, Long>? {
            val titik = (tx.values.map { it.t } + sama.values.map { it.t }).sorted().takeLast(12).ifEmpty { return null }
            repeat(5) {
                val dari = titik.random(r)
                val t = (dari + r.nextLong(3 * JAM)) / MENIT * MENIT
                val nyata = hp.sekali(t)
                if (t <= c.kini && nyata != null && titik.none { it in t - 1_000..t + 1_000 }) return t to nyata
            }
            return null
        }

        /** Sesudah akun dan waktunya tetap: menentukan kapan kejadiannya, bila Reyhan sendiri tidak menyebut jamnya. */
        private fun siap(d: Isian): Boolean {
            val rentang = if (d.waktu == PilihanWaktu.DIAM) selangDicatat(d).first..d.ditulis else d.rentang
            if (rentang != null) {
                val titik = (listOf(rentang.first, rentang.last) + d.akunnya.flatMap(::disamakan).map { it.w / 10 }.filter { it in rentang }).sorted().distinct()
                val (a, b) = titik.zipWithNext().randomOrNull(r) ?: return false
                d.w = r.nextLong(a, b) * 10 + 5
            }
            return jelas(d).also { if (!it) dilewati++ }
        }

        /** Mencocokkan pertanyaannya, mencoba semua jawaban yang bertentangan, lalu menjawab menurut kejadian sebenarnya. */
        private fun jawab(d: Isian) {
            val harus = harusDitanya(d)
            val tampil = c.tampilCatat()
            assertEquals("Yang ditanyakan", harus.map { (a, s) -> a to s.map { pukul(it.t) } }, tampil.tanya.map { q -> Akun.entries.single { " ${it.nama} " in q.kalimat } to JAM_DI_KALIMAT.findAll(q.kalimat).map { it.value }.toList() })
            assertEquals("Banyak pilihannya", harus.map { it.second.size + 1 }, tampil.tanya.map { it.pilihan.size })
            val benar = harus.map { (_, s) -> s.count { it.w < d.w } }
            assertEquals("Yang sudah dijawab tetap terpilih", benar.map { if (d.utuh) it else -1 }, tampil.tanya.map { q -> q.pilihan.indexOfFirst { it.terpilih } })
            if (harus.isEmpty()) {
                if (disamakanHariItu(d).isNotEmpty()) pakai(Cabang.PASTI_TIDAK_DITANYA)
                assertEquals(Tombol("Simpan"), tampil.utama)
                return
            }
            if (d.utuh) pakai(Cabang.JAWABAN_LAMA_TERPILIH)
            else {
                assertEquals(Tombol("Sebelum atau sesudah?", mati = true), tampil.utama)
                ditolak("Belum dijawab")
                pakai(Cabang.SIMPAN_DITAHAN)
            }
            if (harus.size == 2) {
                pakai(Cabang.TANYA_DUA_AKUN)
                val semua = tampil.tanya[0].pilihan.indices.flatMap { i -> tampil.tanya[1].pilihan.indices.map { j -> i to j } }
                for ((i, j) in semua.shuffled(r).take(12)) {
                    val sela = listOf(harus[0].second to i, harus[1].second to j)
                    val paling = sela.maxOf { (s, ke) -> s.getOrNull(ke - 1)?.w ?: Long.MIN_VALUE } to sela.minOf { (s, ke) -> s.getOrNull(ke)?.w ?: Long.MAX_VALUE }
                    val bentrok = paling.first >= paling.second
                    c.tekan(tampil.tanya[0].pilihan[i].aksi, tampil.tanya[1].pilihan[j].aksi)
                    assertEquals("Jawaban $i dan $j", if (bentrok) Tombol("Jawabannya nggak cocok", mati = true) else Tombol("Simpan"), c.tampilCatat().utama)
                    if (bentrok) { ditolak("Jawabannya bertentangan"); pakai(Cabang.JAWABAN_BENTROK) }
                }
            }
            if (harus.size == 2 || !d.utuh || r.nextBoolean()) for (i in harus.indices.shuffled(r)) c.tekan(tampil.tanya[i].pilihan[benar[i]].aksi)
            ceritakan("dijawab $benar")
            assertEquals(Tombol("Simpan"), c.tampilCatat().utama)
            harus.forEachIndexed { i, (_, s) -> pakai(if (benar[i] == 0) Cabang.JAWAB_SEBELUM else if (benar[i] == s.size) Cabang.JAWAB_SESUDAH else Cabang.JAWAB_DI_ANTARA) }
            pakai(when (d.waktu) { PilihanWaktu.LUPA -> Cabang.TANYA_LUPA; PilihanWaktu.KEMARIN -> Cabang.TANYA_KEMARIN; else -> Cabang.TANYA_DIAM })
        }

        private fun ditolak(sebab: String) {
            val dulu = c.k.catatan
            c.tekan(Aksi.SimpanCatatan)
            assertTrue("$sebab, tetapi tersimpan", c.k.layar == Layar.CATAT && c.k.catatan == dulu)
        }

        private fun simpan(d: Isian) {
            val id = d.id ?: (c.idAkhir + 1)
            val x = d.lama ?: Tx(d.akun!!, d.n, 0, 0, 0)
            ceritakan("simpan $id: ${d.jenis} ${d.akunnya} ${d.n}+${d.admin} ${d.waktu} t=${pukul(d.t, "dd HH.mm")} '${d.toko}' ${d.kel}")
            c.tekan(Aksi.SimpanCatatan)
            assertNull("Isiannya dibuang sesudah disimpan", c.k.tempat.catat)
            assertEquals("Tidak membuka app pembayaran", emptyList<Efek>(), c.efek.filterIsInstance<Efek.BukaApp>())
            lewat(1)

            // F4.4: tebakan transaksi lama tidak ikut berubah selama tokonya tidak diganti.
            val toko = if (d.jenis == Jenis.PINDAH) "" else d.toko.trim()
            val lamaTetap = d.lama != null && x.status == Status.SELESAI && x.jenis == d.jenis && nama(x.toko) == nama(d.toko)
            val tebak = if (d.kel != null || !d.jenis.punyaKelompok || d.lepas == nama(d.toko)) null
            else (if (lamaTetap) x.tebak else ingat[nama(d.toko)]) ?: Kelompok.ORANG.takeIf { d.jenis == Jenis.TRANSFER }
            val kel = d.kel.takeIf { d.jenis.punyaKelompok }
            // F4.5: pilihan yang tidak berubah tidak menimpa ingatan yang lebih baru.
            val diingat = d.status == Status.SELESAI && d.jenis.punyaKelompok && (d.lama == null || kel != x.kel || nama(toko) != nama(x.toko) || x.status != Status.SELESAI && nama(toko) !in ingat)

            pindahkan(id, x, d.akun!!)
            x.n = d.n; x.jenis = d.jenis; x.status = d.status; x.toko = toko; x.ke = d.ke.takeIf { d.jenis == Jenis.PINDAH }
            x.admin = if (d.jenis == Jenis.MASUK) 0 else d.admin
            x.t = d.t; x.w = d.w; x.ditulis = d.ditulis
            x.kapan = when (d.waktu) { PilihanWaktu.DIAM, PilihanWaktu.DICATAT -> Kapan.BARUSAN; PilihanWaktu.LUPA -> Kapan.LUPA; PilihanWaktu.KEMARIN -> Kapan.KEMARIN; else -> null }
            x.kel = kel; x.tebak = tebak; x.lepas = d.lepas.takeIf { d.jenis.punyaKelompok }
            tx[id] = x
            if (diingat) ingatkan(toko, kel)
            if (c.k.layar == Layar.BERANDA || c.k.layar == Layar.AKUN) assertEquals(saldo(x.akun)?.let { "${x.akun.nama} sekarang ${rupiah(it)}" } ?: "Udah kecatat", c.k.tempat.pesan)
        }

        /** Selagi layar Catat terbuka: waktu berjalan, jam HP mundur, atau app dimatikan. Salah bila isiannya sudah hilang. */
        private fun jeda(): Boolean {
            val hariIni = hari(c.kini)
            when (r.nextInt(16)) {
                in 0..3 -> lewat(r.nextLong(40 * MENIT))
                4 -> r.nextLong(20 * MENIT).let { if (hari(c.kini - it) == hariIni) setel(c.kini - it) }
                5 -> if (r.nextInt(4) == 0) return dimatikan(r.nextLong(80 * MENIT))
            }
            if (hari(c.kini) > hariIni) pakai(Cabang.TENGAH_MALAM_DI_CATAT)
            return true
        }

        private fun dimatikan(selama: Long): Boolean {
            val isi = c.tekan(Aksi.KeBelakang).k.tempat.catat
            ceritakan("dimatikan Android")
            bacaUlang(lanjutkan = true)
            lewat(selama)
            c.tekan(Aksi.KeDepan)
            if (selama >= JAM) { assertEquals(Layar.BERANDA to null, c.k.layar to c.k.tempat.catat); pakai(Cabang.DITINGGAL_SEJAM); return false }
            assertEquals("Isiannya pulih", Layar.CATAT to isi, c.k.layar to c.k.tempat.catat)
            pakai(Cabang.DIMATIKAN_LALU_LANJUT)
            return true
        }

        fun tutupPaksa() { ceritakan("ditutup paksa"); if (c.berkas != null) { bacaUlang(lanjutkan = false); pakai(Cabang.TUTUP_PAKSA) } }

        /** Yang terakhir ditulis app benar-benar masuk berkas, lalu app mulai lagi dari berkas itu. */
        private fun bacaUlang(lanjutkan: Boolean) {
            penyimpanan.tulis(c.berkas!!)
            c.k = Perilaku.mulai(penyimpanan.baca(), lanjutkan)
        }

        // ---- perbandingannya

        fun cek() {
            val k = c.k.catatan
            assertEquals(Layar.BERANDA, c.k.layar)
            assertEquals("saldo", Akun.entries.map(::saldo), Akun.entries.map(c::saldo))
            val selisih = sama.mapValues { selisih(it.value) }
            assertEquals("selisih", selisih, k.sama.associate { it.id to k.selisih(it) })
            assertEquals("tidak tercatat", selisih.values.sumOf { maxOf(it, 0) }, c.tidakTercatat)
            val kelompok = keluarPerKelompok()
            assertEquals("kelompok", kelompok, k.keluar().kelompok.mapValues { it.value.jumlah })
            assertEquals("total keluar", kelompok.values.sum(), c.totalKeluar)
            assertEquals("penyamaan", sama.mapValues { (_, s) -> listOf(s.akun, s.angka, s.t) }, k.sama.associate { it.id to listOf(it.akun, it.angka, it.t) })
            assertEquals("transaksi", tx.mapValues { (_, x) -> listOf(x.akun, x.ke, x.n, x.admin, x.jenis, x.status, x.toko, x.t, x.kapan) }, k.tx.associate { it.id to listOf(it.akun, it.ke, it.n, it.admin, it.jenis, it.status, it.toko, it.t, it.kapan) })
            if (tx.isNotEmpty() || sama.isNotEmpty()) assertEquals("hari ini keluar", rupiah(keluarPerKelompok { hari(it.t) == hari(c.kini) }.values.sum()), c.tampilBeranda().hariIniKeluar)
            cekRincian(akunAcak())
        }

        private fun cekRincian(akun: Akun) {
            if (c.tekan(Aksi.BukaKartu(akun)).k.layar == Layar.AKUN) {
                val harus = tx.filterValues { it.akun == akun || it.jenis == Jenis.PINDAH && it.ke == akun }.map { (id, x) ->
                    val masuk = x.jenis == Jenis.MASUK || x.akun != akun
                    Triple(x.t, id, listOf("tx-$id", (if (masuk) "+" else "-") + rupiah(if (masuk) x.n else x.n + x.admin), if (x.kapan == Kapan.LUPA || x.kapan == Kapan.KEMARIN) "lupa jam" else pukul(x.t)))
                } + sama.filterValues { it.akun == akun }.map { (id, s) -> Triple(s.t, id, listOf("sama-$id", "jadi ${rupiah(s.angka)}", pukul(s.t))) }
                assertEquals("rincian $akun", harus.sortedWith(compareByDescending<Triple<Long, Long, List<String>>> { it.first }.thenByDescending { it.second }).map { it.third }, c.tampilAkun().riwayat.flatMap { it.isi }.map { listOf(it.kunci, it.uang, it.jam) })
            }
            c.pulang()
        }
    }

    @Test fun `saldo, selisih, dan total keluar selalu cocok dengan kejadian yang sebenarnya`() {
        val pakai = IntArray(Cabang.entries.size)
        var dilewati = 0
        repeat(PUTARAN) { putaran ->
            val b = Buku(Random(putaran), Penyimpanan(File(sementara.root, "$putaran")), pakai)
            repeat(LANGKAH) { langkah ->
                try {
                    b.waktuBerjalan()
                    when (b.r.nextInt(20)) { in 0..3 -> b.samakan(); in 4..6 -> b.bayar(); in 7..11 -> b.catatBaru(); in 12..17 -> b.bukaTransaksi(); 18 -> b.betulkanSama(); else -> if (b.r.nextInt(3) == 0) b.tutupPaksa() }
                    b.cek()
                } catch (e: Throwable) {
                    throw AssertionError("putaran $putaran langkah $langkah: ${e.message}\n" + b.cerita.takeLast(60).joinToString("\n"), e)
                }
            }
            dilewati += b.dilewati
        }
        val jumlah = Cabang.entries.associateWith { pakai[it.ordinal] }
        assertEquals("Nyaris tidak terpakai", emptyMap<Cabang, Int>(), jumlah.filter { (c, n) -> n < c.paling })
        assertTrue("Terlalu banyak yang dilewati: $dilewati", dilewati < PUTARAN * LANGKAH / 20)
    }

    // ---- contoh terpendek dari yang ditemukan tes acak di atas

    @Test fun `barusan yang sudah dijawab tetap berlaku walau Simpan ditekan lewat tengah malam`() {
        val c = Coba().pada(8, tanggal = 26).samakan(GOPAY, 150_000).pada(23, 50).samakan(GOPAY, 145_000).pada(23, 59).catat(GOPAY, 5_000).jawab(GOPAY, "Sebelum")
        c.pada(0, 1, 28).tekan(Aksi.SimpanCatatan).cek(GOPAY, 145_000, 0, 5_000)
    }

    @Test fun `jam HP mundur, akun baru tetap ditanya`() {
        val c = Coba().pada(8, tanggal = 26).samakan(GOPAY, 100_000).samakan(DANA, 100_000).pada(12, 5).samakan(DANA, 90_000)
        c.pada(12, 0).catat(GOPAY, 10_000).simpan().pada(12, 10).buka(c.idAkhir).tekan(Aksi.PilihAkun(DANA))
        assertEquals("Sebelum atau sesudah DANA disamakan jam 12.05?", c.k.tempat.catat?.let { c.tampilCatat().tanya.single().kalimat })
    }

    private companion object {
        const val PUTARAN = 400
        const val LANGKAH = 60

        val JAM_DI_KALIMAT = Regex("""\d\d\.\d\d""")
        fun hari(t: Long): LocalDate = Instant.ofEpochMilli(t).atZone(ZONA).toLocalDate()
        fun pukul(t: Long, bentuk: String = "HH.mm"): String = LocalDateTime.ofInstant(Instant.ofEpochMilli(t), ZONA).format(DateTimeFormatter.ofPattern(bentuk))
    }
}
