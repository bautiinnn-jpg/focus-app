package com.focustime.app
import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.view.*
import android.widget.*

class BlockOverlayActivity : Activity() {
    private var appId = ""
    override fun onCreate(s: Bundle?) { super.onCreate(s); appId = intent.getStringExtra("app_id") ?: ""; render() }
    override fun onNewIntent(i: Intent?) { super.onNewIntent(i); if (i != null) { setIntent(i); appId = i.getStringExtra("app_id") ?: appId; render() } }

    private fun render() {
        val app = FocusStore.byId(appId)
        val name = app?.name ?: "App"
        val lim = if (app != null) FocusStore.limitMin(this, app.id) else 5
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setBackgroundColor(Ui.BG)
            setPadding(Ui.dp(context, 28), Ui.dp(context, 40), Ui.dp(context, 28), Ui.dp(context, 40))
        }
        root.addView(TextView(this).apply {
            text = "BLOQUEADA \u00b7 FOCUSTIME"; setTextColor(Ui.R); typeface = Typeface.MONOSPACE; textSize = 11f
            background = Ui.box(Ui.RS, Ui.dp(context, 99).toFloat(), 0x55FF3B30, Ui.dp(context, 1))
            setPadding(Ui.dp(context, 14), Ui.dp(context, 6), Ui.dp(context, 14), Ui.dp(context, 6))
        })
        root.addView(TextView(this).apply {
            text = "$name bloqueada"; setTextColor(Ui.T); textSize = 26f; gravity = Gravity.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setPadding(0, Ui.dp(context, 22), 0, Ui.dp(context, 8))
        })
        root.addView(TextView(this).apply {
            text = "Llegaste al l\u00edmite diario de $lim min."; setTextColor(Ui.M); textSize = 15f; gravity = Gravity.CENTER
            setPadding(0, 0, 0, Ui.dp(context, 30))
        })
        fun addBtn(lbl: String, bg: Int, fg: Int, fn: () -> Unit) = Button(this).apply {
            text = lbl; isAllCaps = false; setTextColor(fg); textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            background = Ui.box(bg, Ui.dp(context, 12).toFloat(), Ui.B, Ui.dp(context, 1))
            setPadding(Ui.dp(context, 12), Ui.dp(context, 13), Ui.dp(context, 12), Ui.dp(context, 13))
            setOnClickListener { fn() }
        }
        val full = { m: Int -> LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = Ui.dp(this@BlockOverlayActivity, m) } }
        if (app != null) {
            if (FocusStore.strict(this)) {
                root.addView(addBtn("Desbloquear +5 min con PIN", Ui.RS, Ui.R) {
                    Ui.requirePin(this, "Extender $name") { FocusStore.setLimitMin(this, app.id, lim + 5); finish() }
                }, full(10))
            } else {
                val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = full(10) }
                r.addView(addBtn("+1 min", Ui.S2, Ui.T) { FocusStore.setLimitMin(this, app.id, lim + 1); finish() }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = Ui.dp(this@BlockOverlayActivity, 6) })
                r.addView(addBtn("+5 min", Ui.S2, Ui.T) { FocusStore.setLimitMin(this, app.id, lim + 5); finish() }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = Ui.dp(this@BlockOverlayActivity, 6) })
                root.addView(r)
            }
        }
        root.addView(addBtn("Volver al inicio", Ui.T, Ui.BG) { goHome() }, full(10))
        root.addView(addBtn("Abrir FocusTime", Ui.S, Ui.M) {
            startActivity(Intent(this, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP }); finish()
        }, full(0))
        setContentView(root)
    }

    private fun goHome() {
        startActivity(Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_HOME); flags = Intent.FLAG_ACTIVITY_NEW_TASK }); finish()
    }
    @Suppress("DEPRECATION") override fun onBackPressed() { goHome() }
}