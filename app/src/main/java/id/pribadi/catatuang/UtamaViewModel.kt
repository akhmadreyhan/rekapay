package id.pribadi.catatuang

import androidx.lifecycle.ViewModel
import id.pribadi.catatuang.inti.Aksi
import id.pribadi.catatuang.inti.Efek
import id.pribadi.catatuang.inti.GagalMenulis
import id.pribadi.catatuang.inti.Penyimpanan
import id.pribadi.catatuang.inti.Perilaku
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Memegang keadaan selama prosesnya hidup, dan menjalankan efeknya satu per satu menurut urutan datangnya. */
internal class UtamaViewModel(
    simpanan: Penyimpanan,
    private val appLain: AppLain,
    lanjutkan: Boolean,
    private val utasTulis: CoroutineDispatcher = Dispatchers.IO,
    utama: CoroutineDispatcher = Dispatchers.Main.immediate,
    jam: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    private class Antrean(val nomor: Long, val efek: List<Efek>)

    private val penulis = Penulis(simpanan::tulis)
    private val antrean = Channel<Antrean>(Channel.UNLIMITED)
    private var nomor = 0L

    val kendali = Kendali(Perilaku.mulai(simpanan.baca(), lanjutkan), appLain::terpasang, jam) { antrean.trySend(Antrean(++nomor, it)) }

    private val _tutup = MutableStateFlow(false)
    /** true = Activity-nya diminta menutup diri. */
    val tutup: StateFlow<Boolean> = _tutup

    init {
        // Bukan viewModelScope: kalau app ditutup, tulisan yang masih antre tetap harus selesai.
        CoroutineScope(SupervisorJob() + utama).launch { for (a in antrean) kerjakan(a) }
    }

    private suspend fun kerjakan(a: Antrean) {
        val buka = a.efek.filterIsInstance<Efek.BukaApp>().firstOrNull()
        for (e in a.efek) when (e) {
            is Efek.Simpan -> try {
                withContext(utasTulis) { penulis.tulis(a.nomor, e.isi) }
            } catch (_: GagalMenulis) {
                // Catatannya belum aman, jadi app pembayarannya tidak boleh dibuka.
                kendali.jalankan(Aksi.GagalSimpan(buka?.idTransaksi))
                return
            }
            is Efek.BukaApp -> if (!appLain.buka(e.akun)) kendali.jalankan(Aksi.AppGagalDibuka(e.idTransaksi))
            Efek.TutupApp -> _tutup.value = true
        }
    }

    /** Dari onStop. Tulisannya selesai sebelum kembali, karena sesudah ini Android boleh mematikan prosesnya kapan saja. */
    fun keBelakang() {
        kendali.jalankan(Aksi.KeBelakang)
        try {
            penulis.tulis(++nomor, kendali.keadaan.simpanan())
        } catch (_: GagalMenulis) {
            kendali.jalankan(Aksi.GagalSimpan())
        }
    }

    fun sudahTutup() { _tutup.value = false }

    override fun onCleared() { antrean.close() }
}
