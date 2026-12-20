package com.focustime.app
import android.app.Activity
import android.content.*
import android.graphics.Typeface
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.*

class MainActivity : Activity() {
    private data class Row(val card: LinearLayout, val t: TextView, val tm: TextView, val sw: Switch, val fBar: View, val eBar: View, val chips: Map<Int, TextView>)
    private lateinit var root: LinearLayout
    private lateinit var stCard: LinearLayout
    private lateinit var stTxt: TextView
    private lateinit var stBtn: Button
    private lateinit var kUsed: TextView
    private lateinit var kBlk: TextView
    private lateinit var strictSw: Switch
    private val rows = mutableMapOf<String, Row>()
    private val h = Handler(Looper.getMainLooper())
    private val loop = object : Runnable { override fun run() { refresh(); h.postDelayed(this, 1000L) } }

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(Ui.dp(context, 18), Ui.dp(context, 22), Ui.dp(context, 18), Ui.dp(context, 30))
        }
        setContentView(ScrollView(this).apply { setBackgroundColor(Ui.BG); isFillViewport = true; addView(root) })
        build(); refresh()
    }
    override fun onResume() { super.onResume(); FocusStore.ensureDay(this); refresh(); h.removeCallbacks(loop); h.postDelayed(loop, 1000L) }
    override fun onPause() { h.removeCallbacks(loop); super.onPause() }

    private fun a11yOn() = try {
        if (Settings.Secure.getInt(contentResolver, Settings.Secure.ACCESSIBILITY_ENABLED, 0) != 1) false
        else {
            val s = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: ""
            val cn = ComponentName(this, FocusAccessibilityService::class.java)
            s.split(':').any { it.equals(cn.flattenToString(), true) || it.equals(cn.flattenToShortString(), true) }
        }
    } catch (_: Exception) { false }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(Ui.dp(context, 14), Ui.dp(context, 14), Ui.dp(context, 14), Ui.dp(context, 14))
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = Ui.dp(context, 11) }
    }
    private fun btn(lbl: String, fg: Int, bg: Int, fn: () -> Unit) = Button(this).apply {
        text = lbl; isAllCaps = false; textSize = 13f; setTextColor(fg)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        background = Ui.box(bg, Ui.dp(context, 10).toFloat(), Ui.B, Ui.dp(context, 1))
        setPadding(Ui.dp(context, 12), Ui.dp(context, 10), Ui.dp(context, 12), Ui.dp(context, 10))
        setOnClickListener { fn() }
    }

    private fun build() {
        root.addView(TextView(this).apply { text = "FocusTime."; setTextColor(Ui.T); textSize = 28f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) })
        root.addView(TextView(this).apply { text = "MOTOR MONOTONICO \u00b7 ANDROID NATIVO"; setTextColor(Ui.M); typeface = Typeface.MONOSPACE; textSize = 10f; setPadding(0, 0, 0, Ui.dp(context, 14)) })

        stTxt = TextView(this).apply { typeface = Typeface.MONOSPACE; textSize = 11f; setPadding(0, 0, 0, Ui.dp(context, 8)) }
        stBtn = btn("Accesibilidad", Ui.BG, Ui.T) { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        stCard = card().apply { addView(stTxt); addView(stBtn) }
        root.addView(stCard)

        val kr = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = Ui.dp(context, 14) } }
        fun kpi(lbl: String): Pair<LinearLayout, TextView> {
            val v = TextView(this).apply { text = "--"; setTextColor(Ui.T); typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD); textSize = 21f }
            val b = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; background = Ui.box(Ui.S, Ui.dp(context, 14).toFloat(), Ui.B, Ui.dp(context, 1))
                setPadding(Ui.dp(context, 14), Ui.dp(context, 12), Ui.dp(context, 14), Ui.dp(context, 12))
                addView(TextView(context).apply { text = lbl; setTextColor(Ui.M); typeface = Typeface.MONOSPACE; textSize = 10f })
                addView(v)
            }
            return b to v
        }
        val (uBox, uV) = kpi("USO HOY"); val (bBox, bV) = kpi("BLOQ. / INTENTOS"); kUsed = uV; kBlk = bV
        kr.addView(uBox, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = Ui.dp(this@MainActivity, 5) })
        kr.addView(bBox, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = Ui.dp(this@MainActivity, 5) })
        root.addView(kr)

        for (a in FocusStore.APPS) {
            lateinit var tv: TextView; lateinit var tm: TextView; lateinit var sw: Switch; lateinit var fb: View; lateinit var eb: View
            val cmap = mutableMapOf<Int, TextView>()
            val c = card().apply {
                val top = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
                top.addView(TextView(context).apply {
                    text = a.tag; gravity = Gravity.CENTER; setTextColor(a.color); textSize = 13f
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    background = Ui.box(Ui.S2, Ui.dp(context, 12).toFloat(), Ui.B, Ui.dp(context, 1))
                    layoutParams = LinearLayout.LayoutParams(Ui.dp(context, 42), Ui.dp(context, 42)).apply { marginEnd = Ui.dp(context, 12) }
                })
                tv = TextView(context).apply { setTextColor(Ui.T); textSize = 15f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
                tm = TextView(context).apply { typeface = Typeface.MONOSPACE; textSize = 11f }
                top.addView(LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f); addView(tv); addView(tm) })
                sw = Switch(context).apply {
                    setOnClickListener {
                        val was = FocusStore.enabled(this@MainActivity, a.id); val want = isChecked
                        if (!want && was && FocusStore.strict(this@MainActivity)) {
                            isChecked = true; Ui.requirePin(this@MainActivity, "Desactivar ${a.name}") { FocusStore.setEnabled(this@MainActivity, a.id, false); refresh() }
                        } else { FocusStore.setEnabled(this@MainActivity, a.id, want); refresh() }
                    }
                }
                top.addView(sw); addView(top)

                fb = View(context); eb = View(context)
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL; weightSum = 100f
                    background = Ui.box(0xFF202028.toInt(), Ui.dp(context, 99).toFloat())
                    layoutParams = LinearLayout.LayoutParams(-1, Ui.dp(context, 5)).apply { topMargin = Ui.dp(context, 12); bottomMargin = Ui.dp(context, 10) }
                    addView(fb); addView(eb)
                })
                val cr = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
                FocusStore.LIMITS.forEach { m ->
                    val ch = TextView(context).apply {
                        text = "${m}m"; gravity = Gravity.CENTER; textSize = 12f
                        setPadding(0, Ui.dp(context, 7), 0, Ui.dp(context, 7))
                        layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { if (m != 30) marginEnd = Ui.dp(context, 6) }
                        setOnClickListener {
                            val cur = FocusStore.limitMin(this@MainActivity, a.id)
                            if (m == cur) return@setOnClickListener
                            if (FocusStore.strict(this@MainActivity) && m > cur)
                                Ui.requirePin(this@MainActivity, "Subir l\u00edmite ${a.name}") { FocusStore.setLimitMin(this@MainActivity, a.id, m); refresh() }
                            else { FocusStore.setLimitMin(this@MainActivity, a.id, m); refresh() }
                        }
                    }
                    cmap[m] = ch; cr.addView(ch)
                }
                addView(cr)
            }
            rows[a.id] = Row(c, tv, tm, sw, fb, eb, cmap); root.addView(c)
        }

        val sc = card().apply {
            background = Ui.box(Ui.S, Ui.dp(context, 16).toFloat(), Ui.B, Ui.dp(context, 1))
            val r = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            r.addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                addView(TextView(context).apply { text = "Modo Estricto (PIN inicial: 1234)"; setTextColor(Ui.T); textSize = 14f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) })
                addView(TextView(context).apply { text = "Bloquea subir l\u00edmites, apagar apps o resetear."; setTextColor(Ui.M); textSize = 12f })
            })
            strictSw = Switch(context).apply {
                setOnClickListener {
                    if (!isChecked && FocusStore.strict(this@MainActivity)) {
                        isChecked = true; Ui.requirePin(this@MainActivity, "Desactivar Estricto") { FocusStore.setStrict(this@MainActivity, false); refresh() }
                    } else { FocusStore.setStrict(this@MainActivity, isChecked); refresh() }
                }
            }
            r.addView(strictSw); addView(r)
            val br = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = Ui.dp(context, 12) } }
            br.addView(btn("Cambiar PIN", Ui.T, Ui.S2) {
                Ui.requirePin(this@MainActivity, "PIN actual") {
                    Ui.askPin(this@MainActivity, "Nuevo PIN") { np ->
                        if (np.matches(Regex("^\\d{4}$"))) { FocusStore.setPin(this@MainActivity, np); Toast.makeText(this@MainActivity, "PIN actualizado", Toast.LENGTH_SHORT).show() }
                        else Toast.makeText(this@MainActivity, "4 d\u00edgitos", Toast.LENGTH_SHORT).show()
                    }
                }
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = Ui.dp(this@MainActivity, 5) })
            br.addView(btn("Resetear hoy", Ui.R, Ui.RS) {
                Ui.requirePin(this@MainActivity, "Resetear d\u00eda") { FocusStore.resetToday(this@MainActivity); refresh() }
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = Ui.dp(this@MainActivity, 5) })
            addView(br)
        }
        root.addView(sc)
    }

    private fun refresh() {
        FocusStore.ensureDay(this)
        val on = a11yOn()
        stCard.background = Ui.box(Ui.S, Ui.dp(this, 16).toFloat(), if (on) 0x5530D158 else 0x55FF3B30, Ui.dp(this, 1))
        stTxt.text = if (on) "ACCESIBILIDAD: ACTIVA" else "ACCESIBILIDAD: DESACTIVADA (requerida para bloquear)"
        stTxt.setTextColor(if (on) Ui.G else Ui.R)
        stBtn.text = if (on) "Ajustes de Accesibilidad" else "Activar ahora en Accesibilidad"
        kUsed.text = FocusStore.fmt(FocusStore.APPS.sumOf { FocusStore.usedMs(this, it.id) })
        kBlk.text = "${FocusStore.APPS.count { FocusStore.blocked(this, it.id) }} / ${FocusStore.attempts(this)}"
        strictSw.isChecked = FocusStore.strict(this)
        for (a in FocusStore.APPS) {
            val r = rows[a.id] ?: continue
            val en = FocusStore.enabled(this, a.id); val lm = FocusStore.limitMin(this, a.id); val u = FocusStore.usedMs(this, a.id)
            val blk = en && u >= lm * 60_000L; val pct = (u.toFloat() / (lm * 60_000f)).coerceIn(0f, 1f) * 100f
            r.card.background = Ui.box(Ui.S, Ui.dp(this, 16).toFloat(), if (blk) 0x66FF3B30 else Ui.B, Ui.dp(this, 1))
            r.t.text = "${a.name} [${if (!en) "OFF" else if (blk) "BLOQUEADA" else "ACTIVA"}]"
            r.tm.text = "${FocusStore.fmt(u)} / %02d:00".format(lm)
            r.tm.setTextColor(if (!en) Ui.M else if (blk) Ui.R else Ui.G)
            r.sw.isChecked = en
            r.fBar.layoutParams = LinearLayout.LayoutParams(0, -1, pct); r.eBar.layoutParams = LinearLayout.LayoutParams(0, -1, 100f - pct)
            r.fBar.background = Ui.box(if (pct >= 80f && en) Ui.R else Ui.T, Ui.dp(this, 99).toFloat())
            r.chips.forEach { (m, ch) ->
                val act = lm == m
                ch.typeface = Typeface.create(Typeface.MONOSPACE, if (act) Typeface.BOLD else Typeface.NORMAL)
                ch.setTextColor(if (act) Ui.BG else Ui.M)
                ch.background = Ui.box(if (act) Ui.T else Ui.S2, Ui.dp(this, 8).toFloat(), if (act) Ui.T else Ui.B, Ui.dp(this, 1))
            }
        }
    }
}