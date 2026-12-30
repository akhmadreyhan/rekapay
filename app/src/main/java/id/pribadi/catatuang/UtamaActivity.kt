package id.pribadi.catatuang

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.pribadi.catatuang.inti.Aksi
import id.pribadi.catatuang.inti.Penyimpanan
import id.pribadi.catatuang.layar.AppSaldo
import id.pribadi.catatuang.layar.Pembuka
import id.pribadi.catatuang.layar.Tirai
import id.pribadi.catatuang.rupa.Adegan
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class UtamaActivity : ComponentActivity() {
    private lateinit var model: UtamaViewModel
    internal lateinit var pembuka: Pembuka
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false
        val lanjutkan = savedInstanceState != null
        val folder = File(applicationContext.filesDir, "catatan")
        val appLain = AppLainAndroid(applicationContext)
        model = ViewModelProvider(this, viewModelFactory { initializer { UtamaViewModel(Penyimpanan(folder), appLain, lanjutkan) } })[UtamaViewModel::class.java]

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { model.tutup.collect { if (it) { model.sudahTutup(); finish() } } }
                while (true) { // "barusan", sapaan, dan "Hari ini keluar" bergantung pada jam
                    model.kendali.segarkanJam()
                    delay(MENIT - System.currentTimeMillis() % MENIT)
                }
            }
        }
        pembuka = Pembuka(Adegan(), menunggu = !lanjutkan) // yang dilanjutkan Android langsung di layarnya, misalnya sepulang dari app bank
        if (pembuka.menunggu) splashScreen.setOnExitAnimationListener { layar ->
            val ikon = layar.iconView
            val di = IntArray(2)
            ikon?.getLocationInWindow(di)
            val lebar = ikon?.width?.toFloat() ?: 0f
            pembuka.buka(Tirai(di[0] + lebar / 2, di[1] + (ikon?.height ?: 0) / 2f, lebar, layar::remove))
        }
        setContent { AppSaldo(model.kendali, adegan = pembuka.adegan, pembuka = pembuka) }
    }

    override fun onStart() {
        super.onStart()
        model.kendali.jalankan(Aksi.KeDepan)
    }

    override fun onStop() {
        model.keBelakang()
        super.onStop()
    }

    private companion object { const val MENIT = 60_000L }
}
