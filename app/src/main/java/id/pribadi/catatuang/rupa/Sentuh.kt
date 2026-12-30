package id.pribadi.catatuang.rupa

import android.os.SystemClock
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.SuspendingPointerInputModifierNode
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.node.SemanticsModifierNode
import androidx.compose.ui.node.invalidateSemantics
import androidx.compose.ui.node.requireDensity
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Satu ketukan yang sudah sah, untuk penjaga ketukan (300 dan 450 ms).
 * [jamSentuh] = saat jari MENYENTUH (jam SystemClock.uptimeMillis), bukan saat ketukannya diproses. [x], [y] = letak jari, satuan desain.
 */
@Immutable
data class Ketukan(val jamSentuh: Long, val x: Float, val y: Float, val dariJari: Boolean = true)

/** Penghubung antara yang disentuh ([ketuk]) dan yang mengecil ([benda]). */
@Stable
class Tekan internal constructor(internal val kecil: Float, internal val angkat: Float, private val respon: Float) {
    internal val benda = ArrayList<BendaNode>()

    internal fun turun(a: Adegan) {
        if (!a.hidup) return
        for (n in benda) {
            val b = n.benda
            if (angkat == 0f) b.tekan.ke(kecil, respon, Gerak.TEKAN_REDAM)
            else if (abs(b.y.x) <= 12f) b.y.ke(-angkat, .2f, .7f) // tumpukannya masih naik: biarkan sampai dulu
            else continue
            a.gerakkan(b)
        }
    }

    internal fun lepas(a: Adegan) {
        if (!a.hidup) return
        for (n in benda) {
            val b = n.benda
            if (angkat == 0f) b.tekan.ke(1f, Gerak.LEPAS, Gerak.LEPAS_REDAM) else if (b.y.t != 0f) b.y.ke(0f, .46f, .36f) else continue
            a.gerakkan(b)
        }
    }
}

/** [kecil]: .95 tombol biasa, .97 tombol lebar, .92 tuts. [angkat]: kartu yang ditekan terangkat, bukan mengecil. */
@Composable
fun ingatTekan(kecil: Float = .95f, angkat: Float = 0f, respon: Float = Gerak.TEKAN): Tekan =
    remember(kecil, angkat, respon) { Tekan(kecil, angkat, respon) }

/**
 * Bisa ditekan. Tulis SEBELUM [benda]: yang dihitung letak jadinya, bukan letak yang sedang goyang.
 * Ketukan dianggap sah kalau jarinya tidak bergeser lebih dari 24 satuan, tidak lebih dari 900 ms, dan diangkat di tombol yang sama.
 * Jari kedua diabaikan, kecuali untuk [tuts] supaya mengetik dua jempol tetap cepat.
 * [sebutan] menggantikan semua tulisan di dalamnya bagi pembaca layar, jadi harus lengkap; tanpa sebutan yang dibaca tulisannya.
 */
@Composable
fun Modifier.ketuk(
    tekan: Tekan,
    sebutan: String? = null,
    aktif: Boolean = true,
    tuts: Boolean = false,
    terpilih: Boolean? = null,
    keadaan: String? = null,
    padaTekan: (() -> Unit)? = null,
    padaKetuk: (Ketukan) -> Unit,
): Modifier = this then KetukElement(LocalAdegan.current, tekan, sebutan, aktif, tuts, terpilih, keadaan, padaTekan, padaKetuk)

private data class KetukElement(
    val adegan: Adegan, val tekan: Tekan, val sebutan: String?, val aktif: Boolean, val tuts: Boolean, val terpilih: Boolean?, val keadaan: String?,
    val padaTekan: (() -> Unit)?, val padaKetuk: (Ketukan) -> Unit,
) : ModifierNodeElement<KetukNode>() {
    override fun create() = KetukNode(this)
    override fun update(node: KetukNode) = node.ganti(this)
    override fun InspectorInfo.inspectableProperties() { name = "ketuk"; properties["sebutan"] = sebutan }
}

private class KetukNode(private var p: KetukElement) : DelegatingNode(), PointerInputModifierNode, SemanticsModifierNode {
    private val jari = delegate(SuspendingPointerInputModifierNode { dengarkan() })
    override val shouldMergeDescendantSemantics: Boolean get() = true

    // Seperti aria-label: sebutannya menggantikan isinya. Tanpa ini pembaca layar membaca keduanya.
    override val shouldClearDescendantSemantics: Boolean get() = p.sebutan != null

    fun ganti(baru: KetukElement) {
        val ubah = p.sebutan != baru.sebutan || p.aktif != baru.aktif || p.terpilih != baru.terpilih || p.keadaan != baru.keadaan
        if (p.aktif && !baru.aktif) jari.resetPointerInputHandler()
        p = baru
        if (ubah) invalidateSemantics()
    }

    override fun onPointerEvent(pointerEvent: PointerEvent, pass: PointerEventPass, bounds: IntSize) = jari.onPointerEvent(pointerEvent, pass, bounds)
    override fun onCancelPointerInput() = jari.onCancelPointerInput()

    private fun diLayar(l: Offset): Offset {
        val d = requireDensity().density
        val akar = p.adegan.koordinat ?: return l / d
        return akar.localPositionOf(requireLayoutCoordinates(), l) / d
    }

    private suspend fun PointerInputScope.dengarkan() = awaitEachGesture {
        val turun = awaitFirstDown()
        val a = p.adegan
        if (!p.aktif || !p.tuts && a.jumlahJari > 1) return@awaitEachGesture
        turun.consume()
        val sentuh = diLayar(turun.position)
        val tengah = diLayar(Offset(size.width / 2f, size.height / 2f))
        a.sumberX = tengah.x; a.sumberY = tengah.y; a.sumberPada = turun.uptimeMillis
        val tekan = p.tekan
        tekan.turun(a)
        p.padaTekan?.invoke()
        var sah = false
        try {
            while (true) {
                val c = awaitPointerEvent().changes.firstOrNull { it.id == turun.id } ?: break
                if (c.isConsumed) break // dipakai menggulir
                val dx = c.position.x - turun.position.x; val dy = c.position.y - turun.position.y
                if (hypot(dx, dy) > 24 * density) break
                if (!c.pressed) {
                    val lega = extendedTouchPadding
                    sah = c.uptimeMillis - turun.uptimeMillis <= 900 &&
                        c.position.x >= -lega.width && c.position.y >= -lega.height &&
                        c.position.x <= size.width + lega.width && c.position.y <= size.height + lega.height
                    c.consume()
                    break
                }
                // Daftar yang menggulir baru memakai jarinya sesudah giliran ini, jadi kelihatannya di giliran terakhir.
                if (awaitPointerEvent(PointerEventPass.Final).changes.any { it.id == turun.id && it.isConsumed }) break
            }
        } finally {
            tekan.lepas(a)
        }
        if (sah && p.aktif && isAttached) p.padaKetuk(Ketukan(turun.uptimeMillis, sentuh.x, sentuh.y))
    }

    override fun SemanticsPropertyReceiver.applySemantics() {
        val e = p
        role = Role.Button
        e.sebutan?.let { contentDescription = it }
        e.keadaan?.let { stateDescription = it }
        e.terpilih?.let { selected = it }
        if (!e.aktif) disabled()
        onClick {
            val s = p
            if (!s.aktif) return@onClick false
            val c = requireLayoutCoordinates().size
            val t = diLayar(Offset(c.width / 2f, c.height / 2f))
            s.adegan.sumberX = t.x; s.adegan.sumberY = t.y; s.adegan.sumberPada = SystemClock.uptimeMillis()
            s.padaKetuk(Ketukan(SystemClock.uptimeMillis(), t.x, t.y, dariJari = false))
            true
        }
    }
}

/** Di seluruh [Panggung]: menghitung jari, dan menyentuh airnya mengirim gelombang dari ujung jari dan membuat kartunya mengangguk. Tidak memakai sentuhannya. */
internal class JariNode(var adegan: Adegan) : Modifier.Node(), PointerInputModifierNode {
    override fun onPointerEvent(pointerEvent: PointerEvent, pass: PointerEventPass, bounds: IntSize) {
        if (pass != PointerEventPass.Initial) return
        val d = requireDensity().density
        var n = 0
        val semua = pointerEvent.changes
        for (i in semua.indices) {
            val c = semua[i]
            if (c.pressed) n++
            if (c.changedToDownIgnoreConsumed() && adegan.air.sentuh(c.position.x / d, c.position.y / d)) adegan.angguk(26f)
        }
        adegan.jumlahJari = n
    }

    override fun onCancelPointerInput() { adegan.jumlahJari = 0 }
}

internal data class JariElement(val adegan: Adegan) : ModifierNodeElement<JariNode>() {
    override fun create() = JariNode(adegan)
    override fun update(node: JariNode) { node.adegan = adegan }
    override fun InspectorInfo.inspectableProperties() { name = "jari" }
}
