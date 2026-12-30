package id.pribadi.catatuang.coba

import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.FrameMetrics
import android.view.Window
import java.util.Locale
import kotlin.math.max

/** Angka kinerja satu kali uji. Semua lama dalam ms. */
data class HasilUji(
    val hemat: Int,
    val hertz: Float,
    val bingkai: Int,
    val selangRata: Float,
    val selang95: Float,
    val kerjaRata: Float,
    val kerja95: Float,
    val gpuRata: Float,
    val gpu95: Float,
    val telat120: Int,
    val telat60: Int,
) {
    private fun ms(x: Float) = String.format(Locale.forLanguageTag("id-ID"), "%.1f ms", x)
    private fun persen(n: Int) = if (bingkai == 0) "0%" else String.format(Locale.forLanguageTag("id-ID"), "%.1f%%", n * 100f / bingkai)

    val baris: List<Pair<String, String>>
        get() = listOf(
            "Tingkat hemat" to if (hemat == 0) "penuh" else hemat.toString(),
            "Layar" to "${hertz.toInt()} Hz, $bingkai bingkai",
            "Jarak antarbingkai" to "${ms(selangRata)}, p95 ${ms(selang95)}",
            "Kerja per bingkai" to "${ms(kerjaRata)}, p95 ${ms(kerja95)}",
            "Kerja GPU" to "${ms(gpuRata)}, p95 ${ms(gpu95)}",
            "Telat untuk 120 Hz" to "$telat120 (${persen(telat120)})",
            "Telat untuk 60 Hz" to "$telat60 (${persen(telat60)})",
        )

    /** Yang disalin: tipe HP dan angka kinerja saja. */
    fun teks(): String = buildString {
        append("UJI GERAK SALDO\nHP: ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n")
        baris.forEach { (a, b) -> append(a).append(": ").append(b).append('\n') }
    }
}

/** Mencatat FrameMetrics selama uji. Array-nya disiapkan di depan supaya mencatatnya tidak ikut membebani. */
class Pengukur(private val jendela: Window) {
    private val vsync = LongArray(MUAT)
    private val kerja = LongArray(MUAT)
    private val gpu = LongArray(MUAT)
    private var n = 0

    private val pendengar = Window.OnFrameMetricsAvailableListener { _, m, _ ->
        if (n < MUAT && m.getMetric(FrameMetrics.FIRST_DRAW_FRAME) == 0L) {
            vsync[n] = m.getMetric(FrameMetrics.VSYNC_TIMESTAMP)
            kerja[n] = m.getMetric(FrameMetrics.TOTAL_DURATION)
            gpu[n] = m.getMetric(FrameMetrics.GPU_DURATION)
            n++
        }
    }

    fun mulai() {
        n = 0
        jendela.addOnFrameMetricsAvailableListener(pendengar, Handler(Looper.getMainLooper()))
    }

    fun selesai(hemat: Int, hertz: Float): HasilUji {
        jendela.removeOnFrameMetricsAvailableListener(pendengar)
        return hitung(vsync.copyOf(n), kerja.copyOf(n), gpu.copyOf(n), hemat, hertz)
    }

    companion object {
        private const val MUAT = 4096

        fun hitung(vsync: LongArray, kerja: LongArray, gpu: LongArray, hemat: Int, hertz: Float): HasilUji {
            val selang = if (vsync.size < 2) LongArray(0) else LongArray(vsync.size - 1) { vsync[it + 1] - vsync[it] }
            // Bingkai dianggap telat kalau jaraknya dari bingkai sebelumnya lebih dari satu setengah kali jatahnya.
            return HasilUji(
                hemat, hertz, vsync.size, rata(selang), p95(selang), rata(kerja), p95(kerja), rata(gpu), p95(gpu),
                telat120 = selang.count { it > 1.5e9 / 120 }, telat60 = selang.count { it > 1.5e9 / 60 },
            )
        }

        private fun rata(a: LongArray) = if (a.isEmpty()) 0f else (a.average() / 1e6).toFloat()
        private fun p95(a: LongArray): Float {
            if (a.isEmpty()) return 0f
            val u = a.sortedArray()
            return u[max(0, (u.size * 95 + 99) / 100 - 1)] / 1e6f
        }
    }
}
