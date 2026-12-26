package br.proedit

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Seletor de cor como o dos programas de computador: um quadro com claro e escuro, e a faixa das cores embaixo */
@SuppressLint("ViewConstructor")
class Paleta(c: Context, cor: Int, private val aoMexer: (Int, Int) -> Unit) : View(c) {
    private val hsv = ultima?.takeIf { Color.HSVToColor(it) == cor }?.clone() ?: FloatArray(3).also { Color.colorToHSV(cor or 0xFF000000.toInt(), it) }; private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG); private var onde = 0; private val m = 12 * dp
    val cor get() = Color.HSVToColor(hsv)
    fun poe(c: Int) { val h = hsv[0]; Color.colorToHSV(c or 0xFF000000.toInt(), hsv); if (hsv[1] < .01f) hsv[0] = h; invalidate() }
    init { contentDescription = "Seletor de cor" }
    private companion object { var ultima: FloatArray? = null }
    private val alto get() = 150 * dp
    override fun onMeasure(a: Int, b: Int) = setMeasuredDimension(MeasureSpec.getSize(a), (206 * dp).toInt())
    override fun onDraw(cv: Canvas) { val w = width - m; val r = 12 * dp; p.style = Paint.Style.FILL; val puro = Color.HSVToColor(floatArrayOf(hsv[0], 1f, 1f)); p.color = -1; p.shader = LinearGradient(m, 0f, w, 0f, -1, puro, Shader.TileMode.CLAMP); cv.drawRoundRect(m, m / 2, w, m / 2 + alto, r, r, p); p.shader = LinearGradient(0f, m / 2, 0f, m / 2 + alto, 0x00000000, 0xFF000000.toInt(), Shader.TileMode.CLAMP); cv.drawRoundRect(m, m / 2, w, m / 2 + alto, r, r, p)
        val y = m / 2 + alto + 26 * dp; val g = 9 * dp; p.shader = LinearGradient(m, 0f, w, 0f, IntArray(7) { Color.HSVToColor(floatArrayOf(it * 60f, 1f, 1f)) }, null, Shader.TileMode.CLAMP); cv.drawRoundRect(m, y - g, w, y + g, g, g, p); p.shader = null
        fun bola(x: Float, y: Float, k: Int, raio: Float) { p.color = 0x55000000; cv.drawCircle(x, y, raio + 3.5f * dp, p); p.color = -1; cv.drawCircle(x, y, raio + 2.5f * dp, p); p.color = k; cv.drawCircle(x, y, raio, p) }
        bola(m + (w - m) * hsv[1], m / 2 + alto * (1 - hsv[2]), cor, 9 * dp); bola(m + g + (w - m - 2 * g) * hsv[0] / 360f, y, puro, 9 * dp) }
    override fun onTouchEvent(e: MotionEvent): Boolean { val w = width - m
        fun pega() { if (onde == 1) { hsv[1] = ((e.x - m) / (w - m)).coerceIn(0f, 1f); hsv[2] = 1 - ((e.y - m / 2) / alto).coerceIn(0f, 1f) } else { val g = 9 * dp; hsv[0] = ((e.x - m - g) / (w - m - 2 * g)).coerceIn(0f, .9999f) * 360f; if (hsv[1] < .05f) { hsv[1] = 1f; if (hsv[2] < .1f) hsv[2] = 1f } }; ultima = hsv.clone(); invalidate() }
        when (e.actionMasked) { MotionEvent.ACTION_DOWN -> { onde = if (e.y < m / 2 + alto + 8 * dp) 1 else 2; parent.requestDisallowInterceptTouchEvent(true); aoMexer(cor, 0); pega(); aoMexer(cor, 1) }; MotionEvent.ACTION_MOVE -> { pega(); aoMexer(cor, 1) }; MotionEvent.ACTION_UP -> { pega(); aoMexer(cor, 2); onde = 0 }; MotionEvent.ACTION_CANCEL -> { aoMexer(cor, 2); onde = 0 } }; return true }
}

/** amostra do degradê numa direção, com a letra dentro */
@SuppressLint("ViewConstructor")
class Rampa(c: Context, private val a: Int, private val b: Int, private val ang: Double, private val on: Boolean, private val letra: String = "Aa") : View(c) {
    private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onMeasure(x: Int, y: Int) = setMeasuredDimension(MeasureSpec.getSize(x), (54 * dp).toInt())
    override fun onDraw(cv: Canvas) { val w = width.toFloat(); val h = height.toFloat(); val r = 12 * dp; p.style = Paint.Style.FILL; p.shader = null; p.color = 0xFF17181A.toInt(); cv.drawRoundRect(0f, 0f, w, h, r, r, p); val an = Math.toRadians(ang); val co = cos(an).toFloat(); val se = sin(an).toFloat(); p.typeface = Typeface.create("sans-serif-black", Typeface.BOLD); p.textSize = 30 * dp; p.textAlign = Paint.Align.CENTER; val lw = p.measureText(letra) / 2; val lh = 12 * dp; val k = abs(co) * lw + abs(se) * lh; p.color = -1; p.shader = LinearGradient(w / 2 - co * k, h / 2 - se * k, w / 2 + co * k, h / 2 + se * k, a, b, Shader.TileMode.CLAMP); cv.drawText(letra, w / 2, h / 2 + 11 * dp, p); p.shader = null
        p.style = Paint.Style.STROKE; p.strokeWidth = (if (on) 2.5f else 1f) * dp; p.color = if (on) LARANJA else 0x33FFFFFF; val z = p.strokeWidth / 2; cv.drawRoundRect(z, z, w - z, h - z, r, r, p) }
}

/** bolinha com todas as cores: abre o seletor. dupla = mostra que é para degradê */
@SuppressLint("ViewConstructor")
class Arcoiris(c: Context, private val dupla: Boolean, private val on: Boolean) : View(c) {
    private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onMeasure(x: Int, y: Int) = setMeasuredDimension((44 * dp).toInt(), (44 * dp).toInt())
    override fun onDraw(cv: Canvas) { val c = 22 * dp; val r = 14 * dp; p.style = Paint.Style.FILL; p.color = -1; val k = IntArray(7) { Color.HSVToColor(floatArrayOf(it * 60f, .85f, 1f)) }; p.shader = if (dupla) LinearGradient(c - r, c - r, c + r, c + r, k, null, Shader.TileMode.CLAMP) else SweepGradient(c, c, k, null); cv.drawCircle(c, c, r, p); p.shader = null; p.color = 0xB3000000.toInt(); cv.drawCircle(c, c, 8.5f * dp, p); Tracos.faz(cv, p, Tracos.MAIS, c, c, 13 * dp, -1, 1.8f * dp)
        p.style = Paint.Style.STROKE; p.strokeWidth = (if (on) 2.5f else 1f) * dp; p.color = if (on) LARANJA2 else 0x33FFFFFF; cv.drawCircle(c, c, if (on) r + 4 * dp else r, p) }
}
