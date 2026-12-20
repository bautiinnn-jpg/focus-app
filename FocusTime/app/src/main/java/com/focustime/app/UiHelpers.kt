package com.focustime.app
import android.app.AlertDialog
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputFilter
import android.text.InputType
import android.view.Gravity
import android.widget.*

object Ui {
    val BG = 0xFF08080A.toInt(); val S = 0xFF121216.toInt(); val S2 = 0xFF1A1A21.toInt()
    val B = 0xFF26262F.toInt(); val T = 0xFFF5F5F7.toInt(); val M = 0xFF8A8A99.toInt()
    val R = 0xFFFF3B30.toInt(); val RS = 0x24FF3B30; val G = 0xFF30D158.toInt()
    fun dp(c: Context, v: Int) = (v * c.resources.displayMetrics.density).toInt()
    fun box(fill: Int, rad: Float, stroke: Int = 0, sw: Int = 0) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE; setColor(fill); cornerRadius = rad; if (sw > 0) setStroke(sw, stroke)
    }
    fun requirePin(c: Context, title: String, ok: () -> Unit) {
        if (!FocusStore.strict(c)) { ok(); return }
        askPin(c, title) { p -> if (p == FocusStore.pin(c)) ok() else Toast.makeText(c, "PIN incorrecto", Toast.LENGTH_SHORT).show() }
    }
    fun askPin(c: Context, title: String, onDone: (String) -> Unit) {
        val inp = EditText(c).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            filters = arrayOf(InputFilter.LengthFilter(4)); gravity = Gravity.CENTER; hint = "****"
            setTextColor(T); setHintTextColor(M); typeface = Typeface.MONOSPACE; textSize = 20f
            background = box(S2, dp(c, 10).toFloat(), B, dp(c, 1))
            setPadding(dp(c, 14), dp(c, 10), dp(c, 14), dp(c, 10))
        }
        val wrap = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(c, 20), dp(c, 10), dp(c, 20), dp(c, 4)); addView(inp)
        }
        AlertDialog.Builder(c, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(title).setMessage("PIN de 4 d\u00edgitos:").setView(wrap)
            .setPositiveButton("OK") { _, _ -> onDone(inp.text.toString().trim()) }
            .setNegativeButton("Cancelar", null).show()
    }
}