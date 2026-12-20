package com.focustime.app
import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.*
import android.os.*
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager

class FocusAccessibilityService : AccessibilityService() {
    private val h = Handler(Looper.getMainLooper())
    private var actId: String? = null
    private var pausedId: String? = null
    private var lastMono = 0L
    private var screenOn = true
    private var reg = false

    private val tick = object : Runnable {
        override fun run() {
            val id = actId ?: return
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            if (!pm.isInteractive || !screenOn || km.isKeyguardLocked) { pausedId = id; stop(); return }
            FocusStore.ensureDay(this@FocusAccessibilityService)
            if (!FocusStore.enabled(this@FocusAccessibilityService, id)) { stop(); return }
            val now = SystemClock.elapsedRealtime()
            val d = (now - lastMono).coerceAtLeast(0L)
            lastMono = now
            val used = FocusStore.addMs(this@FocusAccessibilityService, id, d)
            if (used >= FocusStore.limitMin(this@FocusAccessibilityService, id) * 60_000L) {
                stop(); FocusStore.incAttempts(this@FocusAccessibilityService); showBlock(id); return
            }
            h.postDelayed(this, 500L)
        }
    }

    private val rcv = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            when (i.action) {
                Intent.ACTION_SCREEN_OFF -> { screenOn = false; if (actId != null) pausedId = actId; stop() }
                Intent.ACTION_SCREEN_ON -> { screenOn = true; lastMono = SystemClock.elapsedRealtime() }
                Intent.ACTION_USER_PRESENT -> {
                    screenOn = true
                    val r = pausedId; pausedId = null
                    if (r != null && actId == null) {
                        FocusStore.ensureDay(this@FocusAccessibilityService)
                        if (FocusStore.enabled(this@FocusAccessibilityService, r)) {
                            if (FocusStore.blocked(this@FocusAccessibilityService, r)) {
                                FocusStore.incAttempts(this@FocusAccessibilityService); showBlock(r)
                            } else start(r)
                        }
                    }
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        screenOn = (getSystemService(Context.POWER_SERVICE) as PowerManager).isInteractive
        if (!reg) {
            val f = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_USER_PRESENT)
            }
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(rcv, f, Context.RECEIVER_NOT_EXPORTED) else registerReceiver(rcv, f)
            reg = true
        }
    }

    override fun onAccessibilityEvent(e: AccessibilityEvent?) {
        if (e == null || e.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = e.packageName?.toString() ?: return
        if (pkg == "com.android.systemui" || isIme(pkg)) return
        FocusStore.ensureDay(this)
        val app = if (pkg == packageName) null else FocusStore.byPkg(pkg)
        if (app == null) { pausedId = null; stop(); return }
        pausedId = null
        if (!FocusStore.enabled(this, app.id)) { stop(); return }
        if (FocusStore.blocked(this, app.id)) { stop(); FocusStore.incAttempts(this); showBlock(app.id); return }
        if (actId != app.id) { stop(); start(app.id) }
    }

    private fun isIme(pkg: String) = try {
        (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).enabledInputMethodList.any { it.packageName == pkg }
    } catch (_: Exception) { false }

    private fun start(id: String) {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        if (!pm.isInteractive || !screenOn || km.isKeyguardLocked) return
        actId = id; lastMono = SystemClock.elapsedRealtime(); h.removeCallbacks(tick); h.postDelayed(tick, 500L)
    }

    private fun stop() {
        h.removeCallbacks(tick)
        val id = actId ?: return
        val d = (SystemClock.elapsedRealtime() - lastMono).coerceAtLeast(0L)
        if (d > 0L && screenOn && FocusStore.enabled(this, id)) FocusStore.addMs(this, id, d)
        actId = null
    }

    private fun showBlock(id: String) {
        startActivity(Intent(this, BlockOverlayActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("app_id", id)
        })
    }

    override fun onInterrupt() { pausedId = null; stop() }
    override fun onDestroy() {
        pausedId = null; stop()
        if (reg) { try { unregisterReceiver(rcv) } catch (_: Exception) {}; reg = false }
        super.onDestroy()
    }
}