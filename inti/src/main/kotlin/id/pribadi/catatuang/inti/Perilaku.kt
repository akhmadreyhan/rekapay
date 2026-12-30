package id.pribadi.catatuang.inti

import id.pribadi.catatuang.inti.Layar.AKUN
import id.pribadi.catatuang.inti.Layar.BAYAR
import id.pribadi.catatuang.inti.Layar.BERANDA
import id.pribadi.catatuang.inti.Layar.CATAT
import id.pribadi.catatuang.inti.Layar.HALO
import id.pribadi.catatuang.inti.Layar.KENALAN
import id.pribadi.catatuang.inti.Layar.SAMAKAN
import id.pribadi.catatuang.inti.Layar.TRANSAKSI
import java.time.LocalTime
import java.time.ZoneId

const val MAKS_NAMA = 12
const val MAKS_KERJA = 24
const val MAKS_TOKO = 40
val UMUR = 10..80
const val UMUR_USULAN = 25
/** Sesudah ditinggal selama ini, app selalu mulai dari Beranda (keputusan Reyhan 30 Des 2026). */
const val LAMA_DITINGGAL = 3_600_000L
private const val GAGAL_SIMPAN = "Catatannya gagal disimpan"
private const val DARI_SALINAN = "Catatan terakhir mungkin belum masuk"

object Perilaku {
    /**
     * [lanjutkan] benar bila Android sendiri yang mematikan app (savedInstanceState ada): layar dan isian terakhir dipulihkan.
     * Dibuka baru dari ikon selalu mulai dari Beranda, atau dari pertanyaan Kenalan yang terakhir (F5.6).
     */
    fun mulai(baca: HasilBaca, lanjutkan: Boolean): Keadaan {
        val isi = (baca as? HasilBaca.Ada)?.isi ?: Simpanan()
        // Kenalan tidak diulang bila catatannya rusak: yang perlu dilihat dulu adalah pemberitahuannya, di Beranda.
        val kenalan = if (baca is HasilBaca.Rusak) Kenalan(selesai = true) else isi.kenalan
        val lama = isi.tempat
        val tempat = if (lanjutkan && lama != null && lama.cocok(isi.catatan, kenalan)) lama.copy(yakin = false)
        else Tempat(
            layar = if (kenalan.selesai) BERANDA else if (kenalan.langkah == null) HALO else KENALAN,
            langkah = kenalan.langkah ?: Langkah.NAMA,
            sapaKe = if (lama == null) 0 else lama.sapaKe + 1,
        )
        val pesan = when {
            baca is HasilBaca.Rusak -> "Catatan lama nggak kebaca, disimpan terpisah"
            baca is HasilBaca.Ada && baca.dariSalinan -> DARI_SALINAN
            else -> tempat.pesan
        }
        return Keadaan(isi.catatan, isi.aku, kenalan, tempat.copy(pesan = pesan), isi.lain, isi.samar)
    }

    /**
     * Satu-satunya jalan mengubah keadaan. [Efek.Simpan] selalu paling depan bila catatan, data Kenalan, kemajuannya, atau tombol matanya berubah.
     * [zona] menentukan apa yang terhitung hari yang sama (aturan 8).
     */
    fun jalankan(keadaan: Keadaan, aksi: Aksi, kini: Long, zona: ZoneId): Hasil {
        // Selesai mati selama nominalnya kosong; jangan sampai nominal lama yang diam-diam dipakai.
        if (aksi === Aksi.Selesai && keadaan.tempat.nominalTx == "") return Hasil(keadaan)
        // Aksi apa pun selain mengetiknya berarti isian nominal sudah ditinggal. Waktu app ke belakang,
        // ketikannya cukup ikut di tempat: angka yang belum selesai tidak boleh masuk catatan.
        val kabar = aksi is Aksi.GagalSimpan || aksi is Aksi.AppGagalDibuka // bukan dari jari Reyhan
        val mengetik = aksi is Aksi.KetikNominal || aksi === Aksi.KeBelakang || aksi === Aksi.KeDepan || kabar
        var k = if (mengetik) keadaan else keadaan.tutupNominal()
        // Isian nominal yang ditinggal karena Hapus ditekan tidak boleh membatalkan "Yakin hapus?"-nya.
        if (aksi !== Aksi.Hapus && aksi !== Aksi.NominalDitinggal && !kabar) k = k.di { copy(yakin = false) }
        val hasil = langkah(k, aksi, kini, zona)
        var baru = hasil.keadaan
        val berubah = baru.catatan != keadaan.catatan || baru.aku != keadaan.aku || baru.kenalan != keadaan.kenalan || baru.samar != keadaan.samar
        if (!berubah && aksi !== Aksi.KeBelakang) return hasil
        // Tulisan ini memuat semuanya, jadi kabar gagal yang lama tidak berlaku lagi. Bila gagal lagi, kabarnya datang lagi.
        if (baru.tempat.pesan == GAGAL_SIMPAN) baru = baru.di { copy(pesan = "") }
        return Hasil(baru, listOf(Efek.Simpan(baru.simpanan())) + hasil.efek)
    }

    private fun langkah(k: Keadaan, aksi: Aksi, kini: Long, zona: ZoneId): Hasil {
        val t = k.tempat
        fun pada(vararg layar: Layar, ubah: Keadaan.() -> Keadaan) = Hasil(if (t.layar in layar) k.ubah() else k)
        fun pada(layar: Layar, syarat: Boolean, ubah: Keadaan.() -> Keadaan) = Hasil(if (t.layar == layar && syarat) k.ubah() else k)
        val x = if (t.layar == TRANSAKSI) k.transaksi else null
        val menunggu = x?.status == Status.MENUNGGU
        val catat = t.catat
        fun catat(ubah: IsianCatat.() -> IsianCatat) = pada(CATAT, catat != null) { di { copy(catat = catat!!.ubah()) } }

        return when (aksi) {
            Aksi.NominalDitinggal -> Hasil(k)
            Aksi.KeBelakang -> Hasil(k.di { copy(ditinggal = kini) })
            Aksi.KeDepan -> Hasil((if (t.ditinggal != null && kini - t.ditinggal >= LAMA_DITINGGAL) k.keBeranda() else k).di { copy(ditinggal = null) })
            Aksi.Kembali -> if (k.kembaliMenutupApp) Hasil(k, listOf(Efek.TutupApp)) else Hasil(k.kembali())

            Aksi.Mata -> pada(BERANDA, BAYAR, TRANSAKSI, AKUN, SAMAKAN, CATAT) { copy(samar = !samar) }

            Aksi.MulaiKenalan -> pada(HALO) { di { copy(layar = KENALAN) }.keLangkah(Langkah.NAMA) }
            is Aksi.KetikNama -> pada(KENALAN) {
                isiAku { copy(nama = aksi.teks.trimStart().potong(MAKS_NAMA)) }.let { if (t.langkah == Langkah.NAMA) it else it.keLangkah(Langkah.NAMA) }
            }
            is Aksi.KeLangkah -> pada(KENALAN) { keLangkah(aksi.langkah) }
            is Aksi.PutarRoda -> pada(KENALAN, t.langkah == Langkah.UMUR) { isiAku { copy(umur = aksi.umur.coerceIn(UMUR)) } }
            is Aksi.PilihKerja -> pada(KENALAN, t.langkah == Langkah.KERJA) { isiAku { copy(kerja = aksi.kerja) }.di { copy(tulisKerja = false) } }
            Aksi.TulisKerja -> pada(KENALAN, t.langkah == Langkah.KERJA) { di { copy(tulisKerja = true) } }
            is Aksi.KetikKerja -> pada(KENALAN, t.tulisKerja) { isiAku { copy(kerja = aksi.teks.trimStart().potong(MAKS_KERJA)) } }
            Aksi.LanjutKenalan -> pada(KENALAN) { lanjutKenalan() }
            Aksi.KiriKenalan -> pada(KENALAN) { if (t.kartu != null) isiAku { kosongkan(t.langkah) }.di { copy(tulisKerja = false) } else lewati(semua = false) }
            Aksi.LewatiSemua -> pada(KENALAN, t.kartu == null) { lewati(semua = true) }

            Aksi.BukaKartuku -> pada(BERANDA) { pergi(KENALAN) { copy(langkah = Langkah.NAMA, kartu = aku) } }
            Aksi.KeBayar -> pada(BERANDA) { pergi(BAYAR) { copy(nominal = "") } }
            Aksi.KeCatat -> pada(BERANDA) { pergi(CATAT) { copy(catat = IsianCatat(t = kini)) } }
            is Aksi.BukaKartu -> pada(BERANDA) { bukaKartu(aksi.akun) }
            is Aksi.BukaTransaksi -> pada(BERANDA, AKUN, SAMAKAN) {
                val y = catatan.transaksi(aksi.id)
                if (y == null) this
                else if (y.jenis == Jenis.BELANJA) pergi(TRANSAKSI) { copy(txId = aksi.id, sisa = "") }
                else pergi(CATAT) { copy(catat = catatan.isianDari(y, y.akun, zona)) }
            }

            is Aksi.Tuts -> pada(BAYAR, SAMAKAN) {
                di {
                    if (layar == BAYAR) copy(nominal = tekanTuts(nominal, aksi.isi), takAda = null, gagalSimpan = false)
                    else copy(angka = tekanTuts(angka, aksi.isi, bolehNol = true), angkaDiketik = true)
                }
            }
            Aksi.HapusAngka -> pada(BAYAR, SAMAKAN) {
                di { if (layar == BAYAR) copy(nominal = nominal.dropLast(1), takAda = null, gagalSimpan = false) else copy(angka = angka.dropLast(1), angkaDiketik = true) }
            }

            is Aksi.BayarLewat -> if (t.layar != BAYAR) Hasil(k) else k.bayar(aksi, kini)
            is Aksi.AppGagalDibuka -> Hasil(k.batalBuka(aksi.idTransaksi) { copy(takAda = it) })
            is Aksi.GagalSimpan -> Hasil(
                if (aksi.idTransaksi != null) k.batalBuka(aksi.idTransaksi) { copy(gagalSimpan = true) }
                else k.di { copy(pesan = GAGAL_SIMPAN) },
            )

            is Aksi.KetikNominal -> pada(TRANSAKSI, x != null) {
                val lama = t.nominalTx ?: x!!.n.toString()
                val baru = ketikUang(lama, aksi.teks)
                if (baru == lama) this else di { copy(nominalTx = baru, bertanya = false) }
            }
            is Aksi.KetikToko -> pada(TRANSAKSI, x != null) { isiToko(x!!, aksi.teks.potong(MAKS_TOKO)).di { copy(mengetikToko = true) } }
            is Aksi.PilihSaran -> pada(TRANSAKSI, x != null) { isiToko(x!!, aksi.toko).di { copy(mengetikToko = false) } }
            is Aksi.KetikSisa -> pada(TRANSAKSI, menunggu) { di { copy(sisa = ketikUang(sisa, aksi.teks, bolehNol = true), bertanya = false) } }
            Aksi.IsianDisentuh -> pada(TRANSAKSI) { di { copy(bertanya = false) } }
            Aksi.BukaPilihanAkun -> pada(TRANSAKSI) { di { copy(pilihAkun = !pilihAkun, semuaKelompok = false, mengetikToko = false, bertanya = false) } }
            is Aksi.PilihAkun -> pada(TRANSAKSI, x != null) {
                // Waktunya tidak pasti dan akun barunya disamakan hari itu: harus ditanya dulu (aturan 8).
                val i = if (x!!.kapan == null || aksi.akun == x.akun) null else catatan.isianDari(x, aksi.akun, zona).takeIf { catatan.kurangnya(it, zona) != null }
                if (i != null) ingatToko().pergi(CATAT) { copy(catat = i) }
                else copy(catatan = catatan.gantiAkun(x, aksi.akun)).di { copy(pilihAkun = false, bertanya = false) }
            }
            Aksi.BukaSemuaKelompok -> pada(TRANSAKSI) { di { copy(semuaKelompok = !semuaKelompok, pilihAkun = false, mengetikToko = false, bertanya = false) } }
            is Aksi.PilihKelompok -> pada(TRANSAKSI, x != null) { pilihKelompok(x!!, aksi.kelompok) }

            Aksi.Selesai -> pada(TRANSAKSI, menunggu) {
                if (catatan.disamakanSesudah(x!!).isEmpty()) selesaikan(x, null, kini) else di { tutup().copy(bertanya = true) }
            }
            is Aksi.JawabTanya -> pada(TRANSAKSI, menunggu && t.bertanya) {
                val pilihan = catatan.disamakanSesudah(x!!).firstOrNull { it.id == aksi.sesudah }
                if (aksi.sesudah != null && pilihan == null) this else selesaikan(x, pilihan?.saat, kini)
            }
            Aksi.Batalkan -> pada(TRANSAKSI, menunggu) {
                copy(catatan = catatan.ganti(x!!.copy(status = Status.DIBATALKAN, toko = x.toko.trim(), kelTebak = catatan.tebakan(x)))).di { tutup().copy(sisa = "") }
            }
            Aksi.BalikStatus -> pada(TRANSAKSI, x != null && !menunggu) { balikStatus(x!!) }
            Aksi.Hapus -> pada(TRANSAKSI, SAMAKAN, CATAT) { hapus() }
            Aksi.Betulkan -> pada(TRANSAKSI, x != null && !menunggu) { ingatToko().run { pergi(CATAT) { copy(catat = catatan.isianDari(transaksi!!, x!!.akun, zona)) } } }

            is Aksi.CatatNominal -> catat { copy(nominal = ketikUang(nominal, aksi.teks)) }
            is Aksi.CatatAdmin -> catat { copy(admin = ketikUang(admin, aksi.teks)) }
            is Aksi.CatatToko -> catat { copy(toko = aksi.teks.potong(MAKS_TOKO)) }
            is Aksi.CatatJenis -> catat { gantiJenis(aksi.jenis) }
            is Aksi.BukaBaris -> catat { copy(buka = if (buka == aksi.baris) null else aksi.baris) }
            is Aksi.CatatAkun -> catat {
                val tukar = jenis == Jenis.PINDAH && aksi.akun == ke
                copy(akun = aksi.akun, ke = if (tukar) akun else ke, urutan = if (aksi.akun == akun) urutan else emptyList(), buka = null)
            }
            is Aksi.CatatKe -> catat { if (aksi.akun == akun) this else copy(ke = aksi.akun, urutan = if (aksi.akun == ke) urutan else emptyList(), buka = null) }
            is Aksi.CatatWaktu -> catat {
                when (aksi.waktu) {
                    waktu -> copy(buka = null) // sudah terpilih: transaksi lama jangan pindah ke hari ini
                    PilihanWaktu.BARUSAN, PilihanWaktu.LUPA -> copy(waktu = aksi.waktu, t = kini, urutan = emptyList(), buka = null)
                    PilihanWaktu.KEMARIN -> {
                        val siang = tanggal(kini, zona).minusDays(1).atTime(LocalTime.NOON).atZone(zona).toInstant().toEpochMilli()
                        copy(waktu = aksi.waktu, t = siang, urutan = emptyList(), buka = null)
                    }
                    else -> this
                }
            }
            is Aksi.CatatTanggal -> catat {
                // Pemilihnya cuma sampai menit. Menit yang sama berarti waktunya tidak diganti, jadi detik dan jawaban lamanya dipertahankan.
                val samaMenit = Math.floorDiv(aksi.t, 60_000L) == Math.floorDiv(this.t, 60_000L)
                when {
                    samaMenit && (waktu == PilihanWaktu.PASTI || waktu == PilihanWaktu.DICATAT) -> copy(buka = null)
                    aksi.t > kini -> this
                    else -> copy(waktu = PilihanWaktu.PASTI, t = if (samaMenit) this.t else aksi.t, urutan = emptyList(), buka = null)
                }
            }
            is Aksi.CatatKelompok -> catat {
                val lepas = kel == aksi.kelompok
                if (!jenis.berkelompok) this else copy(kel = if (lepas) null else aksi.kelompok, lepas = if (lepas) rapi(toko) else null, buka = null)
            }
            is Aksi.CatatUrutan -> catat { copy(urutan = urutan.filter { it.akun != aksi.akun } + JawabanUrutan(aksi.akun, aksi.sesudah)) }
            Aksi.CatatStatus -> pada(CATAT, k.catatan.transaksi(catat?.id)?.status == Status.DIBATALKAN) {
                di { copy(catat = catat!!.copy(status = if (catat.status == Status.SELESAI) Status.DIBATALKAN else Status.SELESAI)) }
            }
            Aksi.SimpanCatatan -> pada(CATAT, catat != null) { simpanCatatan(zona) }

            Aksi.KeSamakan -> pada(AKUN) { pergi(SAMAKAN) { copy(samaId = null, angka = "") } }
            is Aksi.BukaPenyamaan -> pada(AKUN) {
                val s = catatan.sama.firstOrNull { it.id == aksi.id && it.akun == t.akun }
                if (s == null) this else pergi(SAMAKAN) { copy(samaId = s.id, angka = s.angka.toString()) }
            }
            Aksi.Samakan -> pada(SAMAKAN) { samakan(kini) }
            Aksi.LewatiAkun -> pada(SAMAKAN, t.berurut != null) {
                val lanjut = catatan.akunLanjut(t.akun, t.berurut!!)
                di { if (lanjut == null) pulang() else copy(akun = lanjut, angka = "") }
            }
        }
    }

    // Pindah layar

    private inline fun Keadaan.di(ubah: Tempat.() -> Tempat) = copy(tempat = tempat.ubah())

    private fun Tempat.tutup() = copy(
        nominalTx = null, kartu = null, tulisKerja = false, mengetikToko = false, tokoDiubah = false, pilihAkun = false,
        semuaKelompok = false, bertanya = false, yakin = false, angkaDiketik = false, takAda = null, gagalSimpan = false, catat = null,
    )

    /** Hanya Beranda dan Rincian akun yang menampilkan pesan. Kabar tentang berkasnya yang datang di layar lain dibawa sampai ke sana. */
    private val Tempat.kabarTerbawa get() = if (layar != BERANDA && layar != AKUN && (pesan == GAGAL_SIMPAN || pesan == DARI_SALINAN)) pesan else ""

    private fun Keadaan.pergi(ke: Layar, ubah: Tempat.() -> Tempat) = di {
        tutup().copy(
            asal = asal + Jejak(layar, akun, txId, berurut), layar = ke, berurut = null, pesan = kabarTerbawa,
            sapaKe = if (layar == BERANDA) sapaKe + 1 else sapaKe,
        ).ubah()
    }

    private fun Tempat.pulang(): Tempat {
        val j = asal.lastOrNull() ?: Jejak()
        return tutup().copy(
            asal = asal.dropLast(1), layar = j.layar, akun = j.akun, txId = j.txId, berurut = j.berurut,
            nominal = "", angka = "", sisa = "", samaId = null, pesan = kabarTerbawa,
        )
    }

    /**
     * Angka yang belum selesai diketik dibuang, seperti waktu dibuka baru dari ikon. Kabar tentang berkasnya selalu dibawa, karena datangnya
     * bisa selagi app di belakang. Kenalan yang belum selesai tetap di pertanyaan terakhirnya (F5.6).
     */
    private fun Keadaan.keBeranda(): Keadaan = if (!kenalan.selesai || layar == BERANDA) this else ingatToko().di {
        tutup().copy(
            layar = BERANDA, asal = emptyList(), txId = null, berurut = null, nominal = "", angka = "", sisa = "", samaId = null,
            pesan = if (pesan == GAGAL_SIMPAN || pesan == DARI_SALINAN) pesan else "",
        )
    }

    /** Toko yang dibetulkan di transaksi Selesai baru diingat waktu halamannya ditinggal, supaya ketikan setengah jadi tidak ikut diingat. */
    private fun Keadaan.ingatToko(): Keadaan {
        val x = transaksi
        if (tempat.layar != TRANSAKSI || x == null || !tempat.tokoDiubah) return this
        val y = x.copy(toko = x.toko.trim())
        return copy(catatan = catatan.ganti(y).let { if (y.status == Status.SELESAI) it.ingatkan(y) else it })
    }

    private fun Keadaan.kembali(): Keadaan = when (tempat.layar) {
        KENALAN -> when {
            tempat.tulisKerja -> di { copy(tulisKerja = false) }
            tempat.kartu != null -> di { pulang() }
            else -> keLangkah(Langkah.entries[tempat.langkah.ordinal - 1])
        }
        TRANSAKSI -> ingatToko().di { pulang() }
        else -> di { pulang() }
    }

    // Kenalan

    private fun Keadaan.isiAku(ubah: Aku.() -> Aku): Keadaan {
        val kartu = tempat.kartu
        return if (kartu != null) di { copy(kartu = kartu.ubah()) } else copy(aku = aku.ubah())
    }

    private fun Keadaan.keLangkah(ke: Langkah): Keadaan = copy(
        kenalan = if (tempat.kartu != null) kenalan else kenalan.copy(langkah = ke),
        tempat = tempat.copy(langkah = ke, tulisKerja = false),
    )

    private fun Aku.kosongkan(langkah: Langkah) = when (langkah) {
        Langkah.NAMA -> copy(nama = "")
        Langkah.UMUR -> copy(umur = null)
        Langkah.KERJA -> copy(kerja = "")
    }

    private fun Aku.dirapikan() = copy(nama = nama.trim(), kerja = kerja.trim())

    private fun Keadaan.lanjutKenalan(): Keadaan {
        val kartu = tempat.kartu
        return when {
            kartu != null -> copy(aku = kartu.dirapikan()).di { pulang() }
            tempat.langkah == Langkah.NAMA -> if (aku.nama.isBlank()) this else isiAku { dirapikan() }.keLangkah(Langkah.UMUR)
            tempat.langkah == Langkah.UMUR -> isiAku { copy(umur = umur ?: UMUR_USULAN) }.keLangkah(Langkah.KERJA)
            else -> if (aku.kerja.isBlank()) this else sesudahKenal()
        }
    }

    private fun Keadaan.lewati(semua: Boolean): Keadaan {
        val i = tempat.langkah.ordinal
        val kosong = if (semua) Langkah.entries.drop(i) else listOf(tempat.langkah)
        val k = isiAku { kosong.fold(this) { a, l -> a.kosongkan(l) } }
        if (!semua && tempat.langkah != Langkah.KERJA) return k.keLangkah(Langkah.entries[i + 1])
        val z = k.sesudahKenal()
        return if (z.aku.nama.isEmpty() && z.aku.umur == null && z.aku.kerja.isEmpty()) z.di { copy(pesan = "Mau kenalan nanti? Tekan aja sapaannya") } else z
    }

    private fun Keadaan.sesudahKenal() = copy(
        aku = aku.dirapikan(), kenalan = kenalan.copy(selesai = true, langkah = null),
        tempat = tempat.tutup().copy(layar = BERANDA, asal = emptyList(), pesan = tempat.kabarTerbawa),
    )

    // Bayar

    private fun Keadaan.bayar(aksi: Aksi.BayarLewat, kini: Long): Hasil {
        val n = nilaiUang(tempat.nominal) ?: return Hasil(this)
        if (aksi.akun !in aksi.terpasang) return Hasil(di { copy(takAda = aksi.akun, gagalSimpan = false) })
        val c = catatan.tambah { Transaksi(id = it, t = kini, akun = aksi.akun, n = n, urut = catatan.urutBaru(kini)) }
        val k = copy(catatan = c).di { tutup().copy(layar = TRANSAKSI, txId = c.nomor, nominal = "", sisa = "") }
        return Hasil(k, listOf(Efek.BukaApp(aksi.akun, c.nomor)))
    }

    /** F2: bila app-nya tidak jadi terbuka, transaksinya dianggap tidak pernah dibuat dan nominalnya kembali ke layar Bayar. */
    private fun Keadaan.batalBuka(id: Long, sebab: Tempat.(Akun) -> Tempat): Keadaan {
        val x = catatan.transaksi(id)?.takeIf { it.status == Status.MENUNGGU } ?: return this
        val k = copy(catatan = catatan.copy(tx = catatan.tx - x))
        return if (tempat.layar != TRANSAKSI || tempat.txId != id) k
        else k.di { tutup().copy(layar = BAYAR, txId = null, nominal = x.n.toString(), sisa = "").sebab(x.akun) }
    }

    // Transaksi

    private fun Keadaan.tutupNominal(): Keadaan {
        val ketikan = tempat.nominalTx ?: return this
        val x = transaksi
        val n = nilaiUang(ketikan)
        return copy(
            catatan = if (x == null || n == null || n == x.n) catatan else catatan.ganti(x.copy(n = n)),
            tempat = tempat.copy(nominalTx = null),
        )
    }

    /** Catatan seperti yang tampil: nominal yang sedang diketik sudah ikut dihitung, tetapi belum ditulis. */
    internal fun catatanTampak(k: Keadaan): Catatan = k.tutupNominal().catatan

    private fun Keadaan.isiToko(x: Transaksi, toko: String): Keadaan {
        val tebakan = if (rapi(toko) == rapi(x.toko)) x.kelTebak else catatan.tebak(toko).takeIf { x.kel == null && x.lepas != rapi(toko) }
        return copy(catatan = catatan.ganti(x.copy(toko = toko, kelTebak = tebakan))).di { copy(tokoDiubah = true) }
    }

    private fun Keadaan.pilihKelompok(x: Transaksi, kelompok: Kelompok): Keadaan {
        val lepas = x.kel == kelompok
        val y = x.copy(kel = if (lepas) null else kelompok, kelTebak = null, lepas = if (lepas) rapi(x.toko) else null)
        val c = catatan.ganti(y)
        return copy(catatan = if (y.status == Status.SELESAI) c.ingatkan(y) else c)
    }

    private fun Keadaan.selesaikan(x: Transaksi, urut: Long?, kini: Long): Keadaan {
        val y = x.copy(status = Status.SELESAI, toko = x.toko.trim(), kelTebak = catatan.tebakan(x), urut = urut ?: x.urut)
        val c = catatan.ganti(y).ingatkan(y)
        val sisa = nilaiUang(tempat.sisa)
        return copy(catatan = if (sisa == null) c else c.samakan(y.akun, sisa, kini, y.id)).di { tutup().copy(sisa = "") }
    }

    private fun Keadaan.balikStatus(x: Transaksi): Keadaan {
        // Tokonya bisa saja baru dikenal sesudah transaksi ini dibatalkan (F4.4).
        val tebakan = x.kelTebak ?: catatan.tebakan(x.copy(status = Status.MENUNGGU))
        val y = x.copy(status = if (x.status == Status.SELESAI) Status.DIBATALKAN else Status.SELESAI, toko = x.toko.trim(), kelTebak = tebakan)
        val c = catatan.ganti(y)
        // Status transaksi lama yang dibolak-balik tidak boleh menimpa pilihan yang lebih baru (temuan C10).
        val ingat = y.status == Status.SELESAI && c.tebak(y.toko) == null
        return copy(catatan = if (ingat) c.ingatkan(y) else c).di { tutup() }
    }

    private fun Keadaan.hapus(): Keadaan {
        val x = when (tempat.layar) {
            TRANSAKSI -> transaksi.takeIf { it?.status != Status.MENUNGGU }
            CATAT -> catatan.transaksi(tempat.catat?.id)
            else -> null
        }
        val s = catatan.sama.firstOrNull { tempat.layar == SAMAKAN && it.id == tempat.samaId && catatan.bolehDihapus(it) }
        return when {
            x == null && s == null -> this
            !tempat.yakin -> di { copy(yakin = true) }
            x != null -> copy(catatan = catatan.copy(tx = catatan.tx - x)).di {
                copy(asal = asal.filterNot { it.layar == TRANSAKSI && it.txId == x.id }).pulang().copy(pesan = "Transaksinya udah dihapus")
            }
            else -> {
                val awal = catatan.tercatat(s!!) == null
                copy(catatan = catatan.copy(sama = catatan.sama - s)).di { pulang().copy(pesan = if (awal) "Saldo awalnya udah dihapus" else "Penyamaannya udah dihapus") }
            }
        }
    }

    // Catat

    private fun IsianCatat.gantiJenis(baru: Jenis): IsianCatat {
        if (baru == jenis) return copy(buka = null)
        // Akun yang menerima tetap sama: "Ke akun" di Pindah adalah "Masuk ke" di Masuk.
        val (dari, tujuan) = when {
            jenis == Jenis.PINDAH && baru == Jenis.MASUK -> (ke ?: akun) to ke
            jenis == Jenis.MASUK && baru == Jenis.PINDAH -> null to akun
            else -> akun to ke
        }
        val kelompok = kel.takeUnless { baru == Jenis.BELANJA && it == Kelompok.ORANG }
        return copy(jenis = baru, akun = dari, ke = tujuan.takeIf { it != dari }, kel = kelompok, urutan = emptyList(), buka = null)
    }

    private fun Keadaan.simpanCatatan(zona: ZoneId): Keadaan {
        val (c, x) = catatan.simpan(tempat.catat!!, zona) ?: return this
        val uang = c.saldo(x.akun)
        return copy(catatan = c).di {
            // Halaman transaksi hanya untuk Belanja. Yang jenisnya baru diganti pulang ke layar sebelumnya lagi.
            pulang().let { if (it.layar == TRANSAKSI && x.jenis != Jenis.BELANJA) it.pulang() else it }
                .copy(pesan = if (uang == null) "Udah kecatat" else "${x.akun.nama} sekarang ${rupiah(uang)}")
        }
    }

    // Akun dan Samakan

    private fun Keadaan.bukaKartu(akun: Akun): Keadaan {
        val polos = catatan.saldo(akun) == null && catatan.tx.none { it.akun == akun || it.ke == akun }
        val berurut = akun.takeIf { polos && Akun.entries.all { a -> catatan.saldo(a) == null } }
        return if (polos) pergi(SAMAKAN) { copy(akun = akun, samaId = null, angka = "", berurut = berurut) } else pergi(AKUN) { copy(akun = akun) }
    }

    private fun Keadaan.samakan(kini: Long): Keadaan {
        val angka = nilaiUang(tempat.angka) ?: return this
        val akun = tempat.akun
        val lama = catatan.sama.firstOrNull { it.id == tempat.samaId }
        if (lama == null && catatan.menunggu(akun).isNotEmpty()) return this // F1.6
        val c = if (lama == null) catatan.samakan(akun, angka, kini)
        else catatan.copy(sama = catatan.sama.map { if (it.id == lama.id) it.copy(angka = angka) else it })
        val lanjut = tempat.berurut?.let { c.akunLanjut(akun, it) }
        return copy(catatan = c).di {
            if (lanjut != null) copy(akun = lanjut, angka = "")
            else pulang().copy(pesan = "${akun.nama} sekarang ${rupiah(c.saldo(akun)!!)}")
        }
    }
}

/** Layar yang disimpan masih bisa dibuka. */
private fun Tempat.cocok(catatan: Catatan, kenalan: Kenalan): Boolean {
    fun ada(layar: Layar, id: Long?) = layar != TRANSAKSI || catatan.transaksi(id) != null
    val sedangKenalan = layar == HALO || (layar == KENALAN && kartu == null)
    return sedangKenalan != kenalan.selesai && ada(layar, txId) && asal.all { ada(it.layar, it.txId) } &&
        (samaId == null || catatan.sama.any { it.id == samaId }) &&
        (layar == CATAT) == (catat != null) && (catat?.id == null || catatan.transaksi(catat.id) != null)
}

/** Mulai dari kartu yang ditekan duluan, lalu memutar. */
internal fun urutanIsi(mulai: Akun): List<Akun> = Akun.entries.drop(mulai.ordinal) + Akun.entries.take(mulai.ordinal)

private fun Catatan.akunLanjut(sesudah: Akun, mulai: Akun): Akun? =
    urutanIsi(mulai).dropWhile { it != sesudah }.drop(1).firstOrNull { saldo(it) == null }

/** Tidak pernah memotong satu huruf (misalnya emoji) di tengah. */
private fun String.potong(maks: Int): String = take(maks).let { if (it.lastOrNull()?.isHighSurrogate() == true) it.dropLast(1) else it }
