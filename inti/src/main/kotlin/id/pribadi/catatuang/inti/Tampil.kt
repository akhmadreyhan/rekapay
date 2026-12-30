package id.pribadi.catatuang.inti

import java.time.ZoneId

// Isi siap gambar tiap layar. Tidak ada piksel di sini. Kalimatnya persis seperti di desain.
// "\n" adalah ganti baris yang memang ada di desain.

/** Tombol dengan tulisan yang berganti. [mati]: tidak bisa ditekan. */
data class Tombol(val label: String, val mati: Boolean = false) : Rahasia()

/** Satu pilihan yang bisa ditekan. [sebut] untuk pembaca layar. */
data class Pilihan(val nama: String, val terpilih: Boolean, val aksi: Aksi, val sebut: String = nama) : Rahasia()

/** [nama] ditebalkan dan ikut berpindah ke Kenalan. Kosong bila namanya belum diisi. */
data class Sapaan(val depan: String, val nama: String, val ujung: String) : Rahasia() {
    val teks get() = depan + nama + ujung
    val sebut get() = teks + (if (teks.endsWith("?")) "" else ".") + " Ganti nama, umur, atau kerja"
}

/** Kertas hitam transaksi Menunggu, di Beranda dan di Samakan. */
data class TampilMenunggu(val id: Long, val judul: String, val ket: String, val sebut: String, val aksi: Aksi) : Rahasia()

/** Kartu akun di Beranda. [uang] kosong bila belum diisi. [perlu] memunculkan stiker "perlu disamakan". */
data class TampilKartu(
    val akun: Akun, val nama: String, val uang: Long?, val saldo: String, val kapan: String, val perlu: Boolean,
    val sebut: String, val aksi: Aksi,
) : Rahasia()

data class TampilBeranda(
    val sapaan: Sapaan,
    val judulSaldo: String,
    /** Kosong selama semua saldo belum diisi; yang tampil [ajakan]. */
    val total: String?,
    val ajakan: String?,
    val menunggu: List<TampilMenunggu>,
    val kartu: List<TampilKartu>,
    /** "Hari ini keluar". Kosong selama belum ada saldo dan belum ada transaksi, dan tepi airnya di 791 (temuan B12). */
    val hariIniKeluar: String?,
    val pesan: String?,
    val mata: Pilihan?,
) : Rahasia()

data class TampilUbin(val akun: Akun, val nama: String, val saldo: String, val tanda: String?, val mati: Boolean, val sebut: String) : Rahasia()

data class TampilBayar(
    val nominal: String,
    /** Nominalnya masih 0 dan digambar pudar. */
    val kosong: Boolean,
    val petunjuk: List<String>,
    val ubin: List<TampilUbin>,
    val mata: Pilihan?,
) : Rahasia()

data class TampilSaran(val nama: String, val kelompok: String, val aksi: Aksi) : Rahasia()

/** Pertanyaan sebelum atau sesudah disamakan. Di Transaksi (F2.15) satu tekan langsung menyelesaikannya; di Catat (aturan 8) jawabannya masih bisa diganti. */
data class TampilTanya(val kalimat: String, val pilihan: List<Pilihan>) : Rahasia()

data class TampilTransaksi(
    val status: Status,
    /** Isi isian nominal; kosong bila sedang dihapus semua, tampilkan "0" pudar. */
    val nominal: String,
    val toko: String,
    val saran: List<TampilSaran>,
    /** Isian "Sisa saldo sekarang", hanya selagi Menunggu. */
    val sisa: String?,
    val ketSisa: String,
    /** "Dibayar" atau "Dibuka" beserta waktunya, hanya bila bukan Menunggu. Menekannya membuka layar Catat ([Aksi.Betulkan]). */
    val labelWaktu: String?,
    val waktu: String,
    val ketWaktu: String,
    val sebutWaktu: String,
    val akun: Akun,
    /** Bila ada: "[saldoDulu] jadi [saldo]", dengan [saldo] ditebalkan. Bila kosong: [saldo] saja. */
    val saldoDulu: String?,
    val saldo: String,
    /** Kosong bila daftar akunnya tertutup. */
    val pilihanAkun: List<Pilihan>?,
    val adaKelompok: Boolean,
    val ketKelompok: String,
    val kelompokUtama: List<Pilihan>,
    /** Kosong bila belum dibuka. */
    val kelompokLain: List<Pilihan>?,
    val semua: Pilihan,
    /** Selagi ada, tampil di area air menggantikan pilihan kelompok. */
    val tanya: TampilTanya?,
    val kiri: Pilihan,
    val utama: Tombol,
    val aksiUtama: Aksi,
    /** "Hapus" atau "Yakin hapus?"; kosong bila tidak bisa dihapus. */
    val hapus: String?,
    val mata: Pilihan,
) : Rahasia()

enum class Lambang { KELUAR, MASUK, PINDAH, SAMA }

data class TampilBaris(
    val kunci: String, val judul: String, val ket: String, val uang: String, val jam: String,
    val lambang: Lambang, val menunggu: Boolean, val coret: Boolean, val sebut: String, val aksi: Aksi,
) : Rahasia()

/** [hari] bisa kembar bila riwayatnya lebih dari setahun, jadi untuk daftar pakai [kunci]. */
data class TampilHari(val hari: String, val isi: List<TampilBaris>, val kunci: String) : Rahasia()

data class TampilAkun(
    val akun: Akun,
    /** Angka besar di kartu kepala, atau "Belum diisi". */
    val saldo: String,
    val kosong: Boolean,
    val ket: String,
    /** Stiker "perlu disamakan" di depan [ket]. */
    val perlu: Boolean,
    val riwayat: List<TampilHari>,
    /** Tampil bila belum ada transaksi, juga kalau saldo awalnya sudah ada di [riwayat]. */
    val sepi: String?,
    val utama: Tombol,
    val pesan: String?,
    val mata: Pilihan?,
) : Rahasia()

/** Masih ada yang Menunggu (F1.6). Layarnya tidak menampilkan isian angka. */
data class TampilTahan(val ajakan: String, val ket: String, val menunggu: List<TampilMenunggu>, val utama: Pilihan) : Rahasia()

data class TampilSamakan(
    val judul: String,
    val akun: Akun,
    /** Tulisan kecil dan angka di kartu yang dipegang di atas. */
    val ketKartu: String,
    val saldoKartu: String,
    val tahan: TampilTahan?,
    val tanya: String,
    val angka: String,
    /** Belum diketik: "0" digambar pudar. */
    val kosong: Boolean,
    /** Untuk saldo awal, pengganti baris Selisih. */
    val ketAwal: String?,
    val ketSelisih: String,
    val selisih: String,
    /** Selisihnya nol dan sudah diketik. */
    val pas: Boolean,
    val utama: Tombol,
    val bisaDilewati: Boolean,
    val hapus: String?,
    val mata: Pilihan?,
) : Rahasia()

/**
 * Satu baris di atas air di layar Catat. [pilihan] ada bila barisnya terbuka, dan [aksi] membuka atau menutupnya. Baris Status tidak punya
 * pilihan: [aksi]nya langsung membolak-balik.
 */
data class TampilBarisCatat(
    val baris: BarisCatat?,
    val label: String,
    val nilai: String,
    /** Belum diisi, digambar redup. */
    val kosong: Boolean,
    /** Untuk titik warnanya. */
    val akun: Akun?,
    val pilihan: List<Pilihan>?,
    /** Selagi terbuka, di belakang [pilihan] ada "Tanggal" yang membuka pemilih tanggal dan jam milik Android ([Aksi.CatatTanggal]). */
    val adaTanggal: Boolean,
    val sebut: String,
    val aksi: Aksi,
) : Rahasia()

data class TampilCatat(
    val judul: String,
    /** Isi isian nominal; kosong berarti "0" pudar. */
    val nominal: String,
    /** Nominal lama yang belum diganti ikut disembunyikan tombol mata, selama isiannya tidak sedang dipegang. */
    val nominalSamar: Boolean,
    /** "Toko", "Ke siapa", atau "Dari siapa". Kosong untuk Pindah, yang tidak punya nama. */
    val labelNama: String?,
    val toko: String,
    /** Kosong (null) untuk Masuk, yang tidak punya biaya admin. */
    val admin: String?,
    val adminSamar: Boolean,
    val jenis: List<Pilihan>,
    val baris: List<TampilBarisCatat>,
    /** Hanya selagi tidak ada baris yang terbuka. Untuk Pindah bisa dua. */
    val tanya: List<TampilTanya>,
    val utama: Tombol,
    /** "Hapus" atau "Yakin hapus?", hanya waktu membetulkan catatan lama. */
    val hapus: String?,
    /** Hanya waktu membetulkan: di catatan baru, satu-satunya nominal adalah yang sedang diketik. */
    val mata: Pilihan?,
) : Rahasia()

data class TampilKenalan(
    val langkah: Langkah,
    val judul: String,
    /** Dua baris: "Umur berapa," lalu "Rara?". Baris kedua kosong bila namanya belum diisi. */
    val tanya: List<String>,
    /** Sebutan panah kembali; kosong bila tidak ada panahnya. */
    val sebutKembali: String?,
    val lewatiSemua: Boolean,
    val nama: String,
    val petunjukNama: String,
    val umur: String,
    val umurKosong: Boolean,
    val sebutUmur: String,
    /** Angka yang ditunjuk roda. */
    val umurRoda: Int,
    val kerja: String,
    val kerjaKosong: Boolean,
    val sebutKerja: String,
    /** Isian kerja sedang ditulis sendiri. Di desain daftar pilihannya disembunyikan selama itu. */
    val tulisKerja: String?,
    val pilihanKerja: List<Pilihan>,
    val catatan: String?,
    val kiri: Tombol,
    val sebutKiri: String,
    val utama: Tombol,
    /** Panah untuk Lanjut, centang untuk Beres dan Simpan, tidak ada bila tombolnya mati. */
    val utamaTerakhir: Boolean,
) : Rahasia()

// Tombol mata ada di tiap layar sebagai `mata`: terpilih = nominalnya sedang disembunyikan, kosong = belum ada nominal di layar itu.
// Selagi disembunyikan, tiap nominal di sini diganti [SAMAR]. Yang sedang diketik Reyhan tetap jelas.

object Tampil {
    const val HALO = "Halo. Mulai kenalan"
    const val AJAK_HALO = "Geser ke atas buat mulai"
    const val PERLU = "perlu disamakan"
    private const val TOKO_KOSONG = "Toko belum diisi"
    private val NOMINAL = Regex("""-?\d{1,3}(\.\d{3})*""")

    private fun Keadaan.uang(n: Long) = if (samar) SAMAR else rupiah(n)

    /** Untuk pembaca layar. [apa]: "saldo" atau "nominal". */
    private fun Keadaan.sebut(n: Long, apa: String) = if (samar) "$apa disembunyikan" else rupiah(n)

    private fun mata(k: Keadaan) = Pilihan("Mata", k.samar, Aksi.Mata, if (k.samar) "Tampilkan nominal" else "Sembunyikan nominal")

    /** Kabarnya sudah jadi kalimat waktu disimpan, misalnya "GoPay sekarang 140.000". */
    private fun pesan(k: Keadaan) = k.tempat.pesan.ifEmpty { null }?.let { if (k.samar) it.replace(NOMINAL, SAMAR) else it }

    // Beranda

    fun beranda(k: Keadaan, kini: Long, zona: ZoneId): TampilBeranda {
        val w = Kalender(kini, zona)
        val saldo = Akun.entries.associateWith { k.catatan.saldo(it) }
        val terisi = saldo.values.count { it != null }
        val menunggu = k.catatan.menunggu()
        return TampilBeranda(
            sapaan = sapaan(k, menunggu, terisi == 0, w),
            judulSaldo = if (terisi == 0 || terisi == saldo.size) "Semua saldo" else "Semua saldo, $terisi dari ${saldo.size} akun",
            total = if (terisi == 0) null else k.uang(k.catatan.jumlahSaldo()),
            ajakan = if (terisi == 0) "Isi saldo tiap akun dulu,\nsekali aja" else null,
            menunggu = menunggu.map { x -> kertas(k, x, x.akun.nama + ", " + x.toko.ifEmpty { TOKO_KOSONG.kecilkan() }) },
            kartu = Akun.URUTAN_KARTU.map { kartu(k, it, saldo[it], w) },
            hariIniKeluar = if (terisi == 0 && k.catatan.tx.isEmpty()) null else k.uang(k.catatan.keluar { w.hariLalu(it) == 0 }.total),
            pesan = pesan(k),
            mata = if (terisi == 0 && k.catatan.tx.isEmpty()) null else mata(k),
        )
    }

    private fun kertas(k: Keadaan, x: Transaksi, ket: String) = TampilMenunggu(
        id = x.id, judul = "Menunggu, ${k.uang(x.n)}", ket = ket,
        sebut = "Menunggu, ${k.sebut(x.n, "nominal")} lewat ${x.akun.nama}, " + x.toko.ifEmpty { TOKO_KOSONG.kecilkan() },
        aksi = Aksi.BukaTransaksi(x.id),
    )

    private fun kartu(k: Keadaan, akun: Akun, uang: Long?, w: Kalender): TampilKartu {
        val kapan = k.catatan.penyamaan(akun).lastOrNull()?.let { w.kapan(it.t) }
        val perlu = uang != null && uang < 0
        return TampilKartu(
            akun, akun.nama, uang,
            saldo = if (uang == null) "isi saldonya" else k.uang(uang),
            kapan = kapan ?: "belum diisi",
            perlu = perlu,
            sebut = akun.nama + ", " + if (uang == null) "saldo belum diisi" else k.sebut(uang, "saldo") + ", " + if (perlu) PERLU else "disamakan $kapan",
            aksi = Aksi.BukaKartu(akun),
        )
    }

    /** Sapaan ganti tiap Beranda dibuka lagi. Kalau ada yang Menunggu, kalimatnya soal itu dulu. */
    private fun sapaan(k: Keadaan, menunggu: List<Transaksi>, pertama: Boolean, w: Kalender): Sapaan {
        val nama = k.aku.nama.trim()
        val n = menunggu.size
        val kalimat = when {
            n > 1 -> if (nama.length > 6) "$n belum beres, @" else "Ada $n yang belum beres, @"
            n == 1 -> menunggu.first().t.let { t ->
                val h = w.hariLalu(t)
                when {
                    h < 1 || !w.lewatJam(t, 6) -> "Tadi jadi bayar, @?"
                    h == 1 -> "Kemarin jadi bayar, @?"
                    else -> "Yang ${w.tgl(t)} jadi dibayar, @?"
                }
            }
            pertama -> "Salam kenal, @"
            else -> daftarSapa(w.jamKini).let { it[k.tempat.sapaKe.mod(it.size)] }
        }
        return if (nama.isEmpty()) Sapaan(kalimat.replace(", @", ""), "", "")
        else Sapaan(kalimat.substringBefore('@'), nama, kalimat.substringAfter('@'))
    }

    private fun daftarSapa(jam: Int) = when (jam) {
        in 4..10 -> listOf("Selamat pagi, @", "Udah ngopi, @?", "Udah sarapan, @?")
        in 11..14 -> listOf("Selamat siang, @", "Udah makan siang, @?")
        in 15..17 -> listOf("Selamat sore, @", "Udah sore aja, @")
        in 18..22 -> listOf("Selamat malam, @", "Udah makan, @?")
        else -> listOf("Belum tidur, @?", "Masih melek, @?")
    } + listOf("What's up, @?", "Halo, @", "Apa kabar, @?")

    // Bayar

    fun bayar(k: Keadaan): TampilBayar {
        val n = nilaiUang(k.tempat.nominal) ?: 0
        val takAda = k.tempat.takAda
        return TampilBayar(
            nominal = rupiah(n),
            kosong = n == 0L,
            petunjuk = when {
                k.tempat.gagalSimpan -> listOf("Catatannya gagal disimpan", "Coba lagi")
                takAda != null -> listOf("App ${takAda.namaApp} nggak ada di HP ini", "Pilih akun lain")
                n > 0 -> listOf("Tekan akunnya,", "app-nya langsung kebuka")
                else -> listOf("Ketik nominalnya,", "baru pilih akun")
            },
            ubin = Akun.URUTAN_KARTU.map { a ->
                val uang = k.catatan.saldo(a)
                val kurang = n > 0 && uang != null && uang < n
                TampilUbin(
                    a, a.nama,
                    saldo = if (uang == null) "belum diisi" else k.uang(uang),
                    tanda = if (a == takAda) "app nggak ada" else if (kurang) "nggak cukup" else null,
                    mati = n == 0L,
                    sebut = when {
                        n == 0L -> "${a.nama}, ketik nominalnya dulu"
                        a == takAda -> "${a.nama}, app-nya nggak ada di HP ini"
                        else -> "Bayar ${rupiah(n)} lewat ${a.nama}" +
                            if (uang == null) ", saldo belum diisi" else ", saldo ${sebutSamar(k.uang(uang))}" + if (kurang) ", nggak cukup" else ""
                    },
                )
            },
            mata = if (Akun.entries.all { k.catatan.saldo(it) == null }) null else mata(k),
        )
    }

    // Transaksi

    /** Null bila transaksinya sudah tidak ada. */
    fun transaksi(k: Keadaan, kini: Long, zona: ZoneId): TampilTransaksi? {
        val t = k.tempat
        val c = Perilaku.catatanTampak(k)
        val x = c.transaksi(t.txId) ?: return null
        val w = Kalender(kini, zona)
        val menunggu = x.status == Status.MENUNGGU
        val batal = x.status == Status.DIBATALKAN
        val saldo = c.saldo(x.akun)
        val akhir = c.penyamaan(x.akun).lastOrNull()
        val lewat = akhir != null && akhir.tx != x.id && !c.sesudah(x, akhir)
        val sisa = nilaiUang(t.sisa)
        // Selagi Menunggu dan akunnya sudah disamakan, hasilnya bergantung pada jawaban F2.15, jadi belum ditulis.
        val belumPasti = menunggu && lewat
        val nanti = if (saldo == null || belumPasti) null else saldo - x.n - x.admin
        val kosong = t.nominalTx == ""
        val kelompok = c.kelompok(x)
        val otomatis = c.tebakan(x) != null
        fun pilihan(it: Kelompok) = Pilihan(it.nama, it == kelompok, Aksi.PilihKelompok(it))
        val labelWaktu = if (menunggu) null else if (batal) "Dibuka" else "Dibayar"
        val waktu = w.harinya(x.t) + ", " + jamnya(x, w)

        return TampilTransaksi(
            status = x.status,
            nominal = if (k.samar) SAMAR else t.nominalTx?.let(::tampilUang) ?: rupiah(x.n),
            toko = x.toko,
            saran = if (t.mengetikToko) saran(c, x) else emptyList(),
            sisa = if (!menunggu) null else if (k.samar && sisa != null) SAMAR else tampilUang(t.sisa),
            ketSisa = when {
                sisa == null -> "boleh kosong"
                saldo == null -> "jadi saldo awal ${x.akun.nama}"
                nanti == null -> "selisihnya dihitung sesudah Selesai"
                nanti > sisa -> "${k.uang(nanti - sisa)} masuk Tidak tercatat"
                nanti < sisa -> "lebih ${k.uang(sisa - nanti)} dari catatan"
                else -> "pas sama catatan"
            },
            labelWaktu = labelWaktu,
            waktu = waktu,
            ketWaktu = when {
                menunggu || batal -> ""
                lewat -> (if (x.admin > 0) "admin ${k.uang(x.admin)}" else "sebelum disamakan") + ", saldo tetap"
                else -> if (x.admin > 0) "ditambah biaya admin ${k.uang(x.admin)}" else ""
            },
            sebutWaktu = if (labelWaktu == null) "" else "$labelWaktu $waktu, betulkan waktu dan jenisnya",
            akun = x.akun,
            saldoDulu = if (menunggu && saldo != null && (sisa != null || nanti != null)) k.uang(saldo) else null,
            saldo = when {
                menunggu && sisa != null -> if (saldo == null) "jadi ${k.uang(sisa)}" else k.uang(sisa)
                saldo == null -> "saldo belum diisi"
                menunggu && nanti != null -> k.uang(nanti)
                batal -> "tetap ${k.uang(saldo)}"
                else -> "sekarang ${k.uang(saldo)}"
            },
            pilihanAkun = if (t.pilihAkun) Akun.URUTAN_KARTU.map { Pilihan(it.nama, it == x.akun, Aksi.PilihAkun(it)) } else null,
            adaKelompok = !batal,
            ketKelompok = when {
                otomatis -> "Kepilih sendiri, dari ${x.toko}"
                kelompok != Kelompok.BELUM -> "Buat apa?"
                menunggu -> "Buat apa? Boleh dilewati"
                else -> "Belum dikelompokkan"
            },
            kelompokUtama = Kelompok.UTAMA.map(::pilihan),
            kelompokLain = if (t.semuaKelompok) Kelompok.LAIN.map(::pilihan) else null,
            semua = Pilihan(
                if (t.semuaKelompok) "Tutup" else if (kelompok in Kelompok.LAIN) kelompok.nama else "Semua",
                terpilih = !t.semuaKelompok && kelompok in Kelompok.LAIN, Aksi.BukaSemuaKelompok,
            ),
            tanya = if (menunggu && t.bertanya) c.disamakanSesudah(x).ifEmpty { null }?.let { sama -> tanya(x.akun, sama, w, null) { Aksi.JawabTanya(it) } } else null,
            kiri = if (menunggu) Pilihan("Batalkan", false, Aksi.Batalkan) else Pilihan(if (batal) "Jadi Selesai" else "Jadi Dibatalkan", false, Aksi.BalikStatus),
            utama = when {
                !menunggu -> Tombol("Beres")
                kosong -> Tombol("Isi nominalnya dulu", mati = true)
                t.bertanya -> Tombol("Sebelum atau sesudah?", mati = true)
                else -> Tombol("Selesai")
            },
            aksiUtama = if (menunggu) Aksi.Selesai else Aksi.Kembali,
            hapus = if (menunggu) null else hapus(t),
            mata = mata(k),
        )
    }

    private fun jamnya(x: Transaksi, w: Kalender) = if (x.kapan == Kapan.LUPA || x.kapan == Kapan.KEMARIN) "lupa jam" else w.pukul(x.t)

    private fun hapus(t: Tempat) = if (t.yakin) "Yakin hapus?" else "Hapus"

    /** F2.10: nama yang pernah dipakai, dicocokkan dari awal kata, yang terbaru di atas. */
    private fun saran(c: Catatan, x: Transaksi): List<TampilSaran> {
        val ketikan = rapi(x.toko).ifEmpty { return emptyList() }
        return c.tx.asSequence().filter { it.id != x.id && it.toko.isNotBlank() && it.jenis != Jenis.MASUK && it.jenis != Jenis.PINDAH }
            .sortedByDescending { it.t }.map { it.toko.trim() }.distinctBy(::rapi)
            .filter { toko -> rapi(toko).let { it != ketikan && (it.startsWith(ketikan) || it.split(' ').any { kata -> kata.startsWith(ketikan) }) } }
            .take(3).map { TampilSaran(it, (c.tebak(it) ?: Kelompok.BELUM).nama, Aksi.PilihSaran(it)) }.toList()
    }

    /**
     * Satu penyamaan: dua tombol. Dua: tiga tombol. Lebih: satu tombol per celah, celah tengahnya diberi jam.
     * [aksi] menerima nomor penyamaan yang tepat mendahului transaksinya, atau null bila sebelum yang pertama.
     */
    private fun tanya(milik: Akun, sama: List<Penyamaan>, w: Kalender, jawaban: JawabanUrutan?, aksi: (Long?) -> Aksi): TampilTanya {
        val akun = milik.nama
        fun pilihan(nama: String, sesudah: Long?, sebut: String) = Pilihan(nama, jawaban != null && jawaban.sesudah == sesudah, aksi(sesudah), sebut)
        val hariIni = sama.all { w.hariLalu(it.t) == 0 }
        fun sebut(s: Penyamaan) = (if (hariIni) "" else w.kecil(s.t) + " ") + "jam " + w.pukul(s.t)
        val jam = if (hariIni) "jam " + rangkai(sama.map { w.pukul(it.t) }) else rangkai(sama.map(::sebut))
        val tengah = sama.zipWithNext { a, b ->
            fun saat(s: Penyamaan) = (if (hariIni) "" else w.kecil(s.t) + " ") + w.pukul(s.t)
            val nama = if (sama.size == 2) "Di antaranya" else saat(a) + " sampai " + if (w.hariLalu(a.t) == w.hariLalu(b.t)) w.pukul(b.t) else saat(b)
            pilihan(nama, a.id, "Sesudah $akun disamakan ${sebut(a)}, sebelum ${sebut(b)}")
        }
        return TampilTanya(
            "Sebelum atau sesudah $akun disamakan $jam?",
            listOf(pilihan("Sebelum", null, "Sebelum $akun disamakan")) + tengah + pilihan("Sesudah", sama.last().id, "Sesudah $akun disamakan"),
        )
    }

    private fun rangkai(isi: List<String>) = when (isi.size) {
        1 -> isi[0]
        2 -> isi[0] + " dan " + isi[1]
        else -> isi.dropLast(1).joinToString(", ") + ", dan " + isi.last()
    }

    // Rincian akun

    fun akun(k: Keadaan, kini: Long, zona: ZoneId): TampilAkun {
        val w = Kalender(kini, zona)
        val c = k.catatan
        val akun = k.tempat.akun
        val saldo = c.saldo(akun)
        val sama = c.penyamaan(akun)
        val tx = c.tx.filter { it.akun == akun || (it.jenis == Jenis.PINDAH && it.ke == akun) }
        val baris = tx.map { Triple(it.t, it.id, barisTx(k, it, akun, w)) } + sama.mapIndexed { i, s -> Triple(s.t, s.id, barisSama(k, s, i == 0, w)) }
        val perlu = saldo != null && saldo < 0
        return TampilAkun(
            akun = akun,
            saldo = if (saldo == null) "Belum diisi" else k.uang(saldo),
            kosong = saldo == null,
            ket = if (saldo == null) "Isi dulu biar ikut kehitung" else w.kapan(sama.last().t).let { if (perlu) it else "Disamakan $it" },
            perlu = perlu,
            riwayat = baris.sortedWith(compareByDescending<Triple<Long, Long, TampilBaris>> { it.first }.thenByDescending { it.second })
                .groupBy { tanggal(it.first, zona) }.map { (tgl, isi) -> TampilHari(w.harinya(isi[0].first), isi.map { it.third }, "hari-$tgl") },
            sepi = if (tx.isEmpty()) "Belum ada transaksi. Nanti muncul di sini\nsesudah kamu bayar." else null,
            utama = Tombol(if (saldo == null) "Isi saldo awal" else "Samakan saldo"),
            pesan = pesan(k),
            mata = if (saldo == null && tx.isEmpty()) null else mata(k),
        )
    }

    private fun barisTx(k: Keadaan, x: Transaksi, akun: Akun, w: Kalender): TampilBaris {
        val masuk = x.jenis == Jenis.MASUK || (x.jenis == Jenis.PINDAH && x.ke == akun)
        val judul = when (x.jenis) {
            Jenis.PINDAH -> if (masuk) "Dari ${x.akun.nama}" else "Ke ${x.ke?.nama.orEmpty()}"
            Jenis.MASUK -> x.toko.ifEmpty { "Pengirim belum diisi" }
            Jenis.TRANSFER -> x.toko.ifEmpty { "Penerima belum diisi" }
            Jenis.BELANJA -> x.toko.ifEmpty { TOKO_KOSONG }
        }
        val kelompok = k.catatan.kelompok(x)
        val ket = x.status.nama + when (x.jenis) {
            Jenis.TRANSFER -> ", transfer"
            Jenis.PINDAH -> ", pindah"
            Jenis.MASUK -> ", uang masuk"
            Jenis.BELANJA -> if (x.status == Status.SELESAI && kelompok != Kelompok.BELUM) ", ${kelompok.nama}" else ""
        }
        val n = x.n + if (masuk) 0 else x.admin
        val tanda = if (masuk) "+" else "-"
        val uang = tanda + k.uang(n)
        val jam = jamnya(x, w)
        return TampilBaris(
            "tx-${x.id}", judul, ket, uang, jam,
            lambang = if (masuk) Lambang.MASUK else if (x.jenis == Jenis.PINDAH) Lambang.PINDAH else Lambang.KELUAR,
            menunggu = x.status == Status.MENUNGGU, coret = x.status == Status.DIBATALKAN,
            sebut = "$judul, $ket, ${if (k.samar) k.sebut(n, "nominal") else uang}, jam $jam", aksi = Aksi.BukaTransaksi(x.id),
        )
    }

    private fun barisSama(k: Keadaan, s: Penyamaan, awal: Boolean, w: Kalender): TampilBaris {
        val beda = k.catatan.selisih(s)
        val judul = if (awal) "Saldo awal" else "Disamakan"
        val ket = when {
            awal -> "diisi pertama kali"
            beda > 0 -> "${k.uang(beda)} tidak tercatat"
            beda < 0 -> "lebih ${k.uang(-beda)}"
            else -> "pas sama catatan"
        }
        val uang = "jadi ${k.uang(s.angka)}"
        val jam = w.pukul(s.t)
        val sebut = if (!k.samar) "$ket, $uang" else (if (awal || beda == 0L) ket else if (beda > 0) "ada yang tidak tercatat" else "lebih dari catatan") + ", saldo disembunyikan"
        return TampilBaris("sama-${s.id}", judul, ket, uang, jam, Lambang.SAMA, menunggu = false, coret = false, "$judul, $sebut, jam $jam", Aksi.BukaPenyamaan(s.id))
    }

    // Samakan

    fun samakan(k: Keadaan, kini: Long, zona: ZoneId): TampilSamakan {
        val w = Kalender(kini, zona)
        val t = k.tempat
        val c = k.catatan
        val akun = t.akun
        val lama = c.sama.firstOrNull { it.id == t.samaId }
        val catat = if (lama == null) c.saldo(akun) else c.tercatat(lama)
        val awal = if (lama == null) c.penyamaan(akun).isEmpty() else catat == null
        val angka = nilaiUang(t.angka)
        val beda = if (catat == null || angka == null) 0 else catat - angka
        val menunggu = if (lama == null) c.menunggu(akun) else emptyList()
        val hariIni = lama != null && w.hariLalu(lama.t) == 0
        return TampilSamakan(
            judul = when {
                lama != null -> if (awal) "Saldo awal" else "Betulkan saldo"
                !awal -> "Samakan ${akun.nama}"
                t.berurut != null -> "Saldo awal, ${urutanIsi(t.berurut).indexOf(akun) + 1} dari ${Akun.entries.size}"
                else -> "Saldo awal"
            },
            akun = akun,
            ketKartu = when {
                awal -> if (lama == null) "belum diisi" else "saldo sekarang"
                lama == null -> "saldo catatan"
                else -> "saldo catatan " + if (hariIni) "jam ${w.pukul(lama.t)}" else w.tgl(lama.t)
            },
            saldoKartu = (if (awal && lama != null) c.saldo(akun) else catat)?.let { k.uang(it) }.orEmpty(),
            tahan = if (menunggu.isEmpty()) null else TampilTahan(
                "Beresin yang masih\nMenunggu dulu", "Biar nominalnya nggak kehitung dua kali.",
                menunggu.map { x -> kertas(k, x, x.toko.ifEmpty { TOKO_KOSONG.kecilkan() } + ", " + if (w.hariLalu(x.t) > 0) w.tgl(x.t) else w.pukul(x.t)) },
                Pilihan("Beresin sekarang", false, Aksi.BukaTransaksi(menunggu.first().id)),
            ),
            tanya = when {
                lama != null -> (if (hariIni) "Tadi jam ${w.pukul(lama.t)}" else "Tanggal ${w.tgl(lama.t)}") + " saldo ${akun.nama} berapa?"
                awal -> "Saldo ${akun.nama} sekarang berapa?"
                else -> "Saldo asli di app ${akun.namaApp} berapa?"
            },
            angka = if (k.samar && lama != null && !t.angkaDiketik) SAMAR else rupiah(angka ?: 0),
            kosong = angka == null,
            ketAwal = when {
                !awal -> null
                lama != null -> "Ini saldo waktu pertama diisi. Buat saldo sekarang, pakai Samakan saldo."
                else -> "Buka app ${akun.namaApp}, lihat saldonya, lalu ketik di sini. " + if (t.berurut != null) "Belum sempat? Lewati aja, bisa nanti." else "Cukup sekali."
            },
            ketSelisih = when {
                angka == null -> "kehitung begitu diketik"
                beda > 0 -> "masuk Tidak tercatat"
                beda < 0 -> "ada uang masuk yang nggak dicatat"
                else -> "pas sama catatan"
            },
            selisih = if (angka == null) "" else k.uang(kotlin.math.abs(beda)),
            pas = !awal && menunggu.isEmpty() && angka != null && beda == 0L,
            utama = if (angka == null) Tombol("Ketik saldonya dulu", mati = true) else Tombol(if (awal || lama != null) "Simpan" else "Samakan"),
            bisaDilewati = t.berurut != null,
            hapus = if (lama != null && c.bolehDihapus(lama)) hapus(t) else null,
            // Mengisi saldo awal: yang ada di layar cuma yang sedang diketik.
            mata = if (awal && lama == null && menunggu.isEmpty()) null else mata(k),
        )
    }

    // Catat

    private val NAMA_JENIS = listOf(Jenis.BELANJA to "Belanja", Jenis.TRANSFER to "Transfer", Jenis.PINDAH to "Pindah", Jenis.MASUK to "Masuk")

    /** Null bila isiannya tidak ada. */
    fun catat(k: Keadaan, kini: Long, zona: ZoneId): TampilCatat? {
        val i = k.tempat.catat ?: return null
        val c = k.catatan
        val w = Kalender(kini, zona)
        val lama = c.transaksi(i.id)
        val pindah = i.jenis == Jenis.PINDAH
        val kurang = c.kurangnya(i, kini, zona)
        val kelompok = i.kel ?: c.tebakan(i)
        // Yang belum terisi terbuka sendiri, jadi mencatat cukup nominal, akun, lalu Simpan.
        val buka = i.buka ?: if (i.akun == null) BarisCatat.AKUN else if (pindah && i.ke == null) BarisCatat.KE else null

        fun baris(b: BarisCatat, label: String, nilai: String?, kosong: String, pilihan: List<Pilihan>, akun: Akun? = null) = TampilBarisCatat(
            b, label, nilai ?: kosong, nilai == null, akun, pilihan.takeIf { buka == b }, adaTanggal = b == BarisCatat.WAKTU && buka == b,
            sebut = "$label, ${nilai ?: kosong}", aksi = Aksi.BukaBaris(b),
        )
        fun waktu(nama: String, p: PilihanWaktu) = Pilihan(nama, i.waktu == p || p == PilihanWaktu.BARUSAN && i.waktu == PilihanWaktu.DIAM, Aksi.CatatWaktu(p))
        val teksWaktu = when (i.waktu) {
            PilihanWaktu.DIAM, PilihanWaktu.BARUSAN -> "barusan"
            PilihanWaktu.LUPA -> w.kecil(i.t) + ", lupa jamnya"
            PilihanWaktu.KEMARIN -> w.kecil(i.t)
            PilihanWaktu.PASTI, PilihanWaktu.DICATAT -> w.harinya(i.t) + ", " + w.pukul(i.t)
        }
        val labelAkun = when (i.jenis) { Jenis.BELANJA -> "Lewat"; Jenis.TRANSFER, Jenis.PINDAH -> "Dari akun"; Jenis.MASUK -> "Masuk ke" }
        return TampilCatat(
            judul = if (i.id == null) "Catat sendiri" else "Betulkan",
            nominal = tampilUang(i.nominal),
            nominalSamar = k.samar && lama != null && nilaiUang(i.nominal) == lama.n,
            labelNama = when (i.jenis) { Jenis.BELANJA -> "Toko"; Jenis.TRANSFER -> "Ke siapa"; Jenis.MASUK -> "Dari siapa"; Jenis.PINDAH -> null },
            toko = i.toko,
            admin = if (i.jenis == Jenis.MASUK) null else tampilUang(i.admin),
            adminSamar = k.samar && lama != null && lama.admin > 0 && nilaiUang(i.admin) == lama.admin,
            jenis = NAMA_JENIS.map { (j, nama) -> Pilihan(nama, j == i.jenis, Aksi.CatatJenis(j)) },
            baris = listOfNotNull(
                if (lama?.status != Status.DIBATALKAN) null
                else TampilBarisCatat(null, "Status", "${i.status.nama}, ganti", false, null, null, false, "Status ${i.status.nama}, ganti", Aksi.CatatStatus),
                baris(BarisCatat.AKUN, labelAkun, i.akun?.nama, "pilih dulu", Akun.URUTAN_KARTU.map { Pilihan(it.nama, it == i.akun, Aksi.CatatAkun(it)) }, i.akun),
                if (!pindah) null
                else baris(BarisCatat.KE, "Ke akun", i.ke?.nama, "pilih dulu", (Akun.URUTAN_KARTU - listOfNotNull(i.akun).toSet()).map { Pilihan(it.nama, it == i.ke, Aksi.CatatKe(it)) }, i.ke),
                baris(BarisCatat.WAKTU, "Waktu", teksWaktu, "", listOf(waktu("Barusan", PilihanWaktu.BARUSAN), waktu("Lupa jam", PilihanWaktu.LUPA), waktu("Kemarin", PilihanWaktu.KEMARIN))),
                if (!i.jenis.berkelompok) null
                else baris(BarisCatat.KELOMPOK, "Kelompok", kelompok?.nama, "boleh dilewati", (Kelompok.UTAMA + Kelompok.LAIN).map { Pilihan(it.nama, it == kelompok, Aksi.CatatKelompok(it)) }),
            ),
            tanya = if (buka != null) emptyList() else c.perluDitanya(i, kini, zona).map { q ->
                tanya(q.akun, q.sama, w, i.urutan.firstOrNull { it.akun == q.akun }) { Aksi.CatatUrutan(q.akun, it) }
            },
            utama = when (kurang) {
                null -> Tombol("Simpan")
                KurangCatat.NOMINAL -> Tombol("Isi nominalnya dulu", mati = true)
                KurangCatat.AKUN -> Tombol("Pilih akunnya dulu", mati = true)
                KurangCatat.URUTAN -> Tombol("Sebelum atau sesudah?", mati = true)
                KurangCatat.BENTROK -> Tombol("Jawabannya nggak cocok", mati = true)
            },
            hapus = if (lama == null) null else hapus(k.tempat),
            mata = if (lama == null) null else mata(k),
        )
    }

    // Kenalan

    fun kenalan(k: Keadaan): TampilKenalan {
        val t = k.tempat
        val aku = k.akuTampak
        val ubah = t.kartu != null
        val i = t.langkah
        val nama = aku.nama.trim()
        val umur = aku.umur ?: UMUR_USULAN.takeIf { i == Langkah.UMUR && !ubah }
        val sendiri = t.tulisKerja || (aku.kerja.isNotEmpty() && aku.kerja !in KERJA)
        val mati = !ubah && (i == Langkah.NAMA && nama.isEmpty() || i == Langkah.KERJA && aku.kerja.isBlank())
        val teksUmur = umur?.let { "$it tahun" } ?: "belum diisi"
        val teksKerja = aku.kerja.ifEmpty { "belum diisi" }
        fun panggil(awal: String) = if (nama.isEmpty()) listOf("$awal?") else listOf("$awal,", "$nama?")
        return TampilKenalan(
            langkah = i,
            judul = if (ubah) "Kartu kamu" else "Kenalan, ${i.ordinal + 1} dari ${Langkah.entries.size}",
            tanya = when (i) { Langkah.NAMA -> listOf("Namanya siapa?"); Langkah.UMUR -> panggil("Umur berapa"); Langkah.KERJA -> panggil("Kerja apa") },
            sebutKembali = if (!ubah && i == Langkah.NAMA) null else if (t.tulisKerja || !ubah) "Kembali" else "Tutup tanpa menyimpan",
            lewatiSemua = !ubah && i != Langkah.KERJA,
            nama = aku.nama,
            petunjukNama = if (i == Langkah.NAMA) "Nama kamu" else "belum diisi",
            umur = teksUmur,
            umurKosong = umur == null,
            sebutUmur = "Umur, $teksUmur, ganti",
            umurRoda = aku.umur ?: UMUR_USULAN,
            kerja = teksKerja,
            kerjaKosong = aku.kerja.isEmpty(),
            sebutKerja = "Kerja, $teksKerja, ganti",
            tulisKerja = if (i == Langkah.KERJA && t.tulisKerja) aku.kerja else null,
            pilihanKerja = if (i != Langkah.KERJA) emptyList()
            else KERJA.map { Pilihan(it, !t.tulisKerja && aku.kerja == it, Aksi.PilihKerja(it)) } + Pilihan("Tulis sendiri", sendiri, Aksi.TulisKerja),
            catatan = if (i == Langkah.NAMA) "Cuma disimpan di HP ini, nggak dikirim ke mana-mana." else null,
            kiri = Tombol(
                if (ubah) "Kosongkan" else "Lewati",
                mati = ubah && when (i) { Langkah.NAMA -> aku.nama.isEmpty(); Langkah.UMUR -> aku.umur == null; Langkah.KERJA -> aku.kerja.isEmpty() && !t.tulisKerja },
            ),
            sebutKiri = (if (ubah) "Kosongkan " else "Lewati ") + when (i) { Langkah.NAMA -> "nama"; Langkah.UMUR -> "umur"; Langkah.KERJA -> "kerja" },
            utama = Tombol(
                when {
                    ubah -> "Simpan"
                    mati -> if (i == Langkah.NAMA) "Isi namanya dulu" else if (t.tulisKerja) "Tulis dulu" else "Pilih dulu"
                    i == Langkah.KERJA -> "Beres"
                    else -> "Lanjut"
                },
                mati,
            ),
            utamaTerakhir = ubah || i == Langkah.KERJA,
        )
    }

    val KERJA = listOf("Karyawan", "PNS", "Usaha sendiri", "Freelance", "Kuliah", "Sekolah", "Lagi nyari kerja")

    private fun String.kecilkan() = replaceFirstChar { it.lowercaseChar() }
}
