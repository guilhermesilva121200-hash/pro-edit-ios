package br.proedit

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Desenhos que explicam uma escolha sem precisar ler. 0 só básica; 1 básica com animada; 2 só animada; 10 a 12 pouco, equilibrado, bastante; 20 a 24 ritmo calmo, equilibrado, dinâmico, na batida e misto; 30 em diante é um ícone grande */
@SuppressLint("ViewConstructor")
class Ilustra(c: Context, private val qual: Int, private val on: Boolean, private val alto: Int = 92) : View(c) {
    private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val r = RectF(0f, 0f, 0f, 0f); private val cor = if (on) LARANJA else 0xFFB4672F.toInt(); private val claro = if (on) 0xFFF1EDE8.toInt() else 0xFFA9A49E.toInt()
    override fun onMeasure(a: Int, b: Int) = setMeasuredDimension(MeasureSpec.getSize(a), (alto * dp).toInt())
    private fun caixa(cv: Canvas, x0: Float, y0: Float, x1: Float, y1: Float, raio: Float, k: Int, traco: Boolean = false) { p.style = if (traco) Paint.Style.STROKE else Paint.Style.FILL; p.strokeWidth = 1.4f * dp; p.color = k; r.set(x0, y0, x1, y1); cv.drawRoundRect(r, raio * dp, raio * dp, p) }
    private fun alfa(k: Int, a: Float) = (k and 0xFFFFFF) or ((((k ushr 24) * a.coerceIn(0f, 1f)).toInt()) shl 24)
    private fun letra(cv: Canvas, s: String, x: Float, y: Float, tam: Float, k: Int, contorno: Boolean) { p.typeface = Typeface.create("sans-serif-medium", Typeface.BOLD); p.textAlign = Paint.Align.CENTER; p.textSize = tam; if (contorno) { p.style = Paint.Style.STROKE; p.strokeWidth = 3 * dp; p.strokeJoin = Paint.Join.ROUND; p.color = 0xFF17110C.toInt(); cv.drawText(s, x, y, p) }; p.style = Paint.Style.FILL; p.color = k; cv.drawText(s, x, y, p) }
    override fun onDraw(cv: Canvas) { val s = Novo.relogio() / 1e9; when { qual < 10 -> { celular(cv, s); if (on) postInvalidateDelayed(33) }; qual < 20 -> nivel(cv, qual - 10); qual < 30 -> ritmo(cv, qual - 20); else -> Tracos.faz(cv, p, qual - 30, width / 2f, height / 2f, 27 * dp, if (on) LARANJA2 else FRACO, 1.9f * dp) } }

    /** celular com a pessoa e a legenda. No misto ele alterna: fala comum pequena, palavra forte grande */
    private fun celular(cv: Canvas, s: Double) { val h = height - 8 * dp; val w = h * .60f; val x = width / 2f - w / 2; val y = 4 * dp; caixa(cv, x, y, x + w, y + h, 9f, 0xFF141517.toInt()); cv.save(); val m = Path(); m.addRoundRect(RectF(x, y, x + w, y + h), 9 * dp, 9 * dp, Path.Direction.CW); cv.clipPath(m); val cx = x + w / 2; val b = if (on) (sin(s * 2.1) * dp).toFloat() else 0f
        p.style = Paint.Style.FILL; p.color = 0xFF4A3A2E.toInt(); cv.drawCircle(cx, y + h * .30f + b, w * .19f, p); r.set(cx - w * .37f, y + h * .50f + b * .5f, cx + w * .37f, y + h * 1.25f); cv.drawRoundRect(r, w * .3f, w * .3f, p); cv.restore(); caixa(cv, x, y, x + w, y + h, 9f, if (on) 0xFF8A6A4E.toInt() else 0xFF45484E.toInt(), true)
        val t = s / 1.5; val vez = if (on) t.toLong().mod(3) else 2; val u = (t - Math.floor(t)).toFloat(); val yb = y + h * .76f
        if (qual == 0) { val fs = arrayOf("a tua fala", "do começo", "ao fim"); letra(cv, fs[vez], cx, yb + 3 * dp, 10.5f * dp, claro, true) }
        else if (qual == 1 && vez < 2) letra(cv, if (vez == 0) "a tua fala" else "na hora do", cx, yb + 3 * dp, 9.5f * dp, claro, true)
        else { val e = if (on) min(1f, u / .16f).let { 1 + .35f * (1 - it) * (1 - it) } else 1f; cv.save(); cv.scale(e, e, cx, yb); cv.rotate(-5f, cx, yb); val k = w * .60f; caixa(cv, cx - k, yb - 12 * dp, cx + k, yb + 9 * dp, 5f, cor); letra(cv, if (qual == 1 || !on) "IMPACTO" else arrayOf("AGORA", "TUDO", "IMPACTO")[vez], cx, yb + 4 * dp, 15 * dp, -1, false); cv.restore() } }

    /** barrinhas: as laranjas são as legendas animadas */
    private fun nivel(cv: Canvas, n: Int) { val acesas = listOf(setOf(3, 8), setOf(1, 4, 6, 9), setOf(0, 2, 3, 5, 7, 8, 10), emptySet<Int>())[n]; val q = 11; val passo = min(8 * dp, (width - 16 * dp) / q); val x0 = width / 2f - passo * (q - 1) / 2; val m = height / 2f; p.strokeCap = Paint.Cap.ROUND; for (i in 0 until q) { val a = i in acesas; p.style = Paint.Style.STROKE; p.strokeWidth = passo * .5f; p.color = if (a) cor else if (on) 0xFF7C756E.toInt() else 0xFF55585E.toInt(); val z = height * (if (a) .34f else .13f); cv.drawLine(x0 + i * passo, m - z, x0 + i * passo, m + z, p) } }

    /** pedaços de vídeo: calmo tem poucos e folgados, dinâmico tem muitos e colados */
    private fun ritmo(cv: Canvas, n: Int) { val ps = listOf(listOf(.44f, .44f), listOf(.30f, .22f, .34f), listOf(.17f, .12f, .20f, .11f, .16f, .15f), listOf(.17f, .17f, .17f, .17f, .17f), listOf(.32f, .10f, .10f, .28f, .10f))[n]; val vao = listOf(.12f, .07f, .018f, .035f, .022f)[n]; val x0 = 10 * dp; val w = width - 20 * dp; var x = 0f; val m = height / 2f; for ((i, z) in ps.withIndex()) { val a = listOf(9f, 10f, if (i % 2 == 0) 13f else 9f, 11f, if (z > .2f) 9f else 13f)[n] * dp; caixa(cv, x0 + x * w, m - a, x0 + min(1f, x + z) * w, m + a, 4f, if (i % 2 == 0) cor else alfa(cor, .62f)); x += z + vao } }
}

/** O vídeo inteiro numa faixa: cada risco é uma legenda, os altos e laranjas são os momentos animados. Tocar leva até ela */
@SuppressLint("ViewConstructor")
class MapaLegendas(c: Context) : View(c) {
    private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG); var ini = DoubleArray(0); var fim = DoubleArray(0); var animada = BooleanArray(0); var total = 1.0; var agora = 0.0; set(v) { field = v; invalidate() }; var escolhida = -1; set(v) { field = v; invalidate() }; var aoTocar: ((Int) -> Unit)? = null
    init { contentDescription = "Mapa das legendas do vídeo" }
    override fun onMeasure(a: Int, b: Int) = setMeasuredDimension(MeasureSpec.getSize(a), (62 * dp).toInt())
    private fun px(t: Double) = (10 * dp + (width - 20 * dp) * (t / max(.1, total)).coerceIn(0.0, 1.0)).toFloat()
    override fun onDraw(cv: Canvas) { val m = height / 2f; p.style = Paint.Style.FILL; for (i in ini.indices) { val a = px(ini[i]); val b = max(a + 1.6f * dp, px(fim[i]) - 1.2f * dp); val z = (if (animada[i]) 20 else 6) * dp; p.color = if (animada[i]) LARANJA else 0xFF676B72.toInt(); if (i == escolhida) p.color = if (animada[i]) LARANJA2 else CLARO; val q = min(2.5f * dp, (b - a) / 2); cv.drawRoundRect(a, m - z, b, m + z, q, q, p) }
        val x = px(agora); p.color = -1; cv.drawRoundRect(x - dp, 4 * dp, x + dp, height - 4 * dp, dp, dp, p); cv.drawCircle(x, 5 * dp, 3.4f * dp, p) }
    private fun pega(x: Float): Int { var k = -1; var d = 1e9f; for (i in ini.indices) { val a = px(ini[i]); val b = px(fim[i]); val z = if (x < a) a - x else if (x > b) x - b else 0f; val v = z - (if (animada[i]) 2 * dp else 0f); if (v < d) { d = v; k = i } }; return k }
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean { if (e.actionMasked == MotionEvent.ACTION_DOWN) return true; if (e.actionMasked == MotionEvent.ACTION_UP) { val k = pega(e.x); if (k >= 0) { escolhida = k; aoTocar?.invoke(k) } }; return true }
}
