package com.focustime.app
import android.content.Context
import java.util.Calendar

data class ControlledApp(val id: String, val name: String, val tag: String, val color: Int, val defMin: Int, val pkgs: Set<String>)

object FocusStore {
    private const val PREF = "focustime_prefs"
    val LIMITS = listOf(1, 5, 15, 30)
    val APPS = listOf(
        ControlledApp("ig", "Instagram", "IG", 0xFFFF375F.toInt(), 5, setOf("com.instagram.android")),
        ControlledApp("tt", "TikTok", "TT", 0xFF64D2FF.toInt(), 5, setOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill")),
        ControlledApp("yt", "YouTube", "YT", 0xFFFF453A.toInt(), 15, setOf("com.google.android.youtube")),
        ControlledApp("x", "X", "X", 0xFFF5F5F7.toInt(), 1, setOf("com.twitter.android"))
    )
    private fun sp(c: Context) = c.getSharedPreferences(PREF, Context.MODE_PRIVATE)
    fun byId(id: String) = APPS.firstOrNull { it.id == id }
    fun byPkg(pkg: String) = APPS.firstOrNull { pkg in it.pkgs }
    private fun today(): Int {
        val k = Calendar.getInstance()
        return k.get(Calendar.YEAR) * 10000 + (k.get(Calendar.MONTH) + 1) * 100 + k.get(Calendar.DAY_OF_MONTH)
    }
    fun ensureDay(c: Context) {
        val p = sp(c); val t = today(); val last = p.getInt("last_day", 0)
        if (last == 0) { p.edit().putInt("last_day", t).apply(); return }
        if (t > last) {
            val e = p.edit().putInt("last_day", t).putInt("attempts", 0)
            APPS.forEach { e.putLong("u_${it.id}", 0L) }
            e.apply()
        }
    }
    fun enabled(c: Context, id: String) = sp(c).getBoolean("e_$id", true)
    fun setEnabled(c: Context, id: String, v: Boolean) { sp(c).edit().putBoolean("e_$id", v).apply() }
    fun limitMin(c: Context, id: String) = sp(c).getInt("l_$id", byId(id)?.defMin ?: 5).coerceAtLeast(1)
    fun setLimitMin(c: Context, id: String, m: Int) { sp(c).edit().putInt("l_$id", m.coerceAtLeast(1)).apply() }
    fun usedMs(c: Context, id: String) = sp(c).getLong("u_$id", 0L).coerceAtLeast(0L)
    fun addMs(c: Context, id: String, d: Long): Long {
        if (d <= 0L) return usedMs(c, id)
        val u = (usedMs(c, id) + d).coerceAtMost(limitMin(c, id) * 60_000L)
        sp(c).edit().putLong("u_$id", u).apply()
        return u
    }
    fun blocked(c: Context, id: String) = enabled(c, id) && usedMs(c, id) >= limitMin(c, id) * 60_000L
    fun strict(c: Context) = sp(c).getBoolean("strict", false)
    fun setStrict(c: Context, v: Boolean) { sp(c).edit().putBoolean("strict", v).apply() }
    fun pin(c: Context) = sp(c).getString("pin", "1234") ?: "1234"
    fun setPin(c: Context, v: String) { sp(c).edit().putString("pin", v).apply() }
    fun attempts(c: Context) = sp(c).getInt("attempts", 0)
    fun incAttempts(c: Context) { val p = sp(c); p.edit().putInt("attempts", p.getInt("attempts", 0) + 1).apply() }
    fun resetToday(c: Context) {
        val e = sp(c).edit().putInt("attempts", 0).putInt("last_day", today())
        APPS.forEach { e.putLong("u_${it.id}", 0L) }
        e.apply()
    }
    fun fmt(ms: Long): String {
        val s = (ms / 1000L).coerceAtLeast(0L)
        return "%02d:%02d".format(s / 60L, s % 60L)
    }
}