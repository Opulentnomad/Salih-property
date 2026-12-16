package app.thawani

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

sealed interface KDest {
    data object Home : KDest
    data class LessonD(val id: String) : KDest
    data object Album : KDest
    data object Parent : KDest
}

/** حالة وضع الأطفال. كل شيء محفوظ على الجهاز فقط. */
class KidState(val prefs: Prefs) {
    val stack = mutableStateListOf<KDest>(KDest.Home)
    val current: KDest get() = stack.last()
    var name by mutableStateOf(prefs.kget("name")); private set
    var addr by mutableStateOf(prefs.kget("addr")); private set
    var phone by mutableStateOf(prefs.kget("phone")); private set
    var pass by mutableStateOf(prefs.kget("pass")); private set
    var sound by mutableStateOf(prefs.ksound); private set
    val stars = mutableStateMapOf<String, Int>().apply { Kids.lessons.forEach { put(it.id, prefs.kStars(it.id)) } }
    val stepIdx = mutableStateMapOf<String, Int>()
    val mist = mutableStateMapOf<String, Int>()
    var gate by mutableStateOf(false)
    var help by mutableStateOf(false)

    val cardReady: Boolean get() = name.isNotBlank() && phone.isNotBlank()
    val doneCount: Int get() = stars.values.count { it > 0 }
    val allDone: Boolean get() = doneCount == Kids.lessons.size
    val next: KLesson? get() = Kids.lessons.firstOrNull { (stars[it.id] ?: 0) == 0 }

    fun setCard(k: String, v: String) {
        val t = v.trim()
        when (k) { "name" -> name = t; "addr" -> addr = t; "phone" -> phone = t; "pass" -> pass = t }
        prefs.kset(k, t)
    }
    fun updSound(v: Boolean) { sound = v; prefs.ksound = v }
    fun finish(id: String, s: Int) { if (s > (stars[id] ?: 0)) { stars[id] = s; prefs.setKStars(id, s) } }
    fun resetProgress() { prefs.kReset(Kids.lessons.map { it.id }); Kids.lessons.forEach { stars[it.id] = 0 } }

    fun start(id: String) { stepIdx[id] = 0; mist[id] = 0; stack.add(KDest.LessonD(id)) }
    fun go(d: KDest) { stack.add(d) }
    fun back() { if (stack.size > 1) stack.removeAt(stack.lastIndex) }
    fun reset() { stack.clear(); stack.add(KDest.Home); gate = false; help = false }
}
