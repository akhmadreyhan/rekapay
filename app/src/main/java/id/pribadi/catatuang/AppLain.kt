package id.pribadi.catatuang

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import id.pribadi.catatuang.inti.Akun

/** App bank dan e-wallet di HP ini. */
internal interface AppLain {
    fun terpasang(): Set<Akun>
    /** false bila semua cara membukanya gagal. */
    fun buka(akun: Akun): Boolean
}

internal class AppLainAndroid(private val konteks: Context) : AppLain {
    override fun terpasang() = Akun.entries.filterTo(mutableSetOf()) { peluncur(it) != null }

    // GoPay langsung ke scanner-nya. Kalau tautannya tidak dikenal versi GoPay yang terpasang, app-nya dibuka biasa.
    override fun buka(akun: Akun): Boolean =
        akun.tautanScan?.let { mulai(Intent(Intent.ACTION_VIEW, Uri.parse(it)).setPackage(akun.paket)) } == true || peluncur(akun)?.let(::mulai) == true

    private fun peluncur(akun: Akun): Intent? = konteks.packageManager.getLaunchIntentForPackage(akun.paket)

    private fun mulai(niat: Intent): Boolean = try {
        konteks.startActivity(niat.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) { // halaman scannernya ada tetapi tidak dibuka untuk app lain
        false
    }
}
