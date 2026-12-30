package id.pribadi.catatuang.layar

import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import id.pribadi.catatuang.Kendali
import id.pribadi.catatuang.rupa.Adegan
import id.pribadi.catatuang.rupa.Ukur
import id.pribadi.catatuang.rupa.ingatAdegan
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Ukuran kertas foto desain: hasilnya 824 x 1830, bisa ditumpuk langsung di atas fotonya. */
const val KANVAS = "w412dp-h915dp-xhdpi"

/** Dasar tes layar. Tanpa anotasi, ukurannya Galaxy A55; dengan `@Config(qualifiers = KANVAS)` ukurannya kanvas desain. */
@RunWith(RobolectricTestRunner::class)
abstract class PotretLayar {
    @get:Rule val aturan: ComposeContentTestRule = createComposeRule()
    protected val a55 = Ukur(1079 / 2.625f, 2339 / 2.625f, 34f, 48f)
    protected val kanvas = Ukur(412f, 915f)
    protected lateinit var adegan: Adegan

    protected fun pasang(kendali: Kendali, ukur: Ukur, gelap: Boolean = false) =
        aturan.setContent { adegan = ingatAdegan(); AppSaldo(kendali, ukur, gelap, adegan) }

    protected fun ubah(f: () -> Unit) { aturan.runOnUiThread { f(); Snapshot.sendApplyNotifications() } }

    protected fun potret(nama: String) = aturan.onRoot().captureRoboImage("build/potret/$nama.png")

    /** Satu keadaan contoh, langsung diam di tempatnya. */
    protected fun foto(contoh: String, nama: String, ukur: Ukur, gelap: Boolean = false) { pasang(Contoh.kendali(contoh), ukur, gelap); potret(nama) }
}
