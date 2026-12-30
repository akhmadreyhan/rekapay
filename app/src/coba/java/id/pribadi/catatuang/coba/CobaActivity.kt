package id.pribadi.catatuang.coba

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import id.pribadi.catatuang.rupa.ingatAdegan
import id.pribadi.catatuang.rupa.ingatUkur
import kotlinx.coroutines.launch

/** Uji kinerja gerak di HP. Cuma ada di APK coba, dan tidak membaca catatan apa pun. */
class CobaActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val pengukur = Pengukur(window)
        setContent {
            val adegan = ingatAdegan()
            val k = remember { KeadaanCoba(adegan) }
            val jalan = rememberCoroutineScope()
            LayarCoba(
                k, ingatUkur(),
                padaMulai = {
                    if (!k.berjalan) jalan.launch {
                        k.tersalin = false
                        pengukur.mulai()
                        k.jalankan()
                        k.hasil = pengukur.selesai(k.hemat, display?.refreshRate ?: 0f)
                        k.susunan = Susunan.UJI
                    }
                },
                padaSalin = {
                    k.hasil?.let {
                        getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Uji gerak", it.teks()))
                        k.tersalin = true
                    }
                },
            )
        }
    }
}
