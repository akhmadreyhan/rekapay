package id.pribadi.catatuang.rupa

import android.animation.ValueAnimator
import androidx.compose.runtime.Stable
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.channels.Channel
import kotlin.math.min

/** Sesuatu yang bergerak dengan pegas. [langkah] mengembalikan false kalau sudah diam. */
interface Bergerak {
    fun langkah(dt: Float): Boolean
}

/**
 * Satu putaran untuk semua pegas. Berhenti sendiri begitu semuanya diam, jadi layar yang tidak disentuh tidak menggambar apa pun.
 */
@Stable
class Jam(private val paksaHidup: Boolean? = null) {
    private val peserta = ArrayList<Bergerak>()
    private val pintu = Channel<Unit>(Channel.CONFLATED)
    private var t0 = 0L

    /** Nomor bingkai, untuk membedakan "baru saja" dari "sudah lewat". */
    var nomor = 0L
        private set

    /** false kalau animasi dimatikan di pengaturan HP: semua langsung ke keadaan akhir. */
    val hidup: Boolean get() = paksaHidup ?: (ValueAnimator.getDurationScale() > 0f)

    val sibuk: Boolean get() = peserta.isNotEmpty()

    fun bangun(siapa: Bergerak) {
        if (siapa !in peserta) peserta += siapa
        pintu.trySend(Unit)
    }

    /** Dijalankan sekali oleh [Panggung]. */
    suspend fun jalan() {
        for (x in pintu) {
            t0 = 0L
            while (peserta.isNotEmpty()) withFrameNanos(bingkai)
        }
    }

    private val bingkai: (Long) -> Unit = { kini ->
        val lambat = if (paksaHidup == null) ValueAnimator.getDurationScale() else 1f
        val dt = if (t0 == 0L) 1f / 120 else min(.05f, (kini - t0) / 1e9f)
        t0 = kini
        nomor++
        // Yang bangun di tengah putaran ikut dilangkahkan di ujung daftar.
        var i = 0
        while (i < peserta.size) {
            val p = peserta[i]
            if (p.langkah(if (lambat > 0f) dt / lambat else 1f)) i++ else peserta.removeAt(i)
        }
    }
}
