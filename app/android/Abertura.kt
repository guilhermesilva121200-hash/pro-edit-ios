package br.proedit

import android.content.Context
import android.graphics.*
import android.view.View
import proedit.core.Fo
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/** Abertura do app: a logo cresce, um brilho laranja passa, o nome aparece letra por letra e a assinatura fecha embaixo. Dura menos de 2 segundos; tocar pula. */
class Abertura(c: Context) : View(c) {
    var aoAcabar: (() -> Unit)? = null; private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true }; private var t0 = 0L; private var foi = false; private val logo = Letreiro.logo(c); private var m: Bitmap? = null
    init { setOnClickListener { acaba() }; contentDescription = "Abrindo o Pro Edit" }
    private fun acaba() { if (!foi) { foi = true; aoAcabar?.invoke() } }
    private fun sai(x: Double) = x.coerceIn(0.0, 1.0).let { 1 - (1 - it) * (1 - it) * (1 - it) }
    /** a logo com uma faixa de luz passando só por dentro dela */
    private fun brilho(cv: Canvas, r: RectF, k: Double) { if (k <= 0 || k >= 1) return; val b = m ?: Bitmap.createBitmap(logo.width, logo.height, Bitmap.Config.ARGB_8888).also { m = it }; b.eraseColor(0); val q = Canvas(b); val w = logo.width.toFloat(); val h = logo.height.toFloat(); val x = (-.6 + 2.0 * k).toFloat() * w; p.alpha = 255; p.shader = LinearGradient(x, 0f, x + w * .5f, h * .35f, intArrayOf(0x00FF9A3C, 0xE6FF9A3C.toInt(), 0x00FF9A3C), null, Shader.TileMode.CLAMP); q.drawRect(0f, 0f, w, h, p); p.shader = null; p.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN); q.drawBitmap(logo, 0f, 0f, p); p.xfermode = null; cv.drawBitmap(b, null, r, p) }
    override fun onDraw(cv: Canvas) {
        val n = Novo.relogio(); if (t0 == 0L) t0 = n; val t = (n - t0) / 1e9; val w = width.toFloat(); val h = height.toFloat(); val x = w / 2; val y = h * .43f
        val g = sai((t - .05) / .8); p.style = Paint.Style.FILL; p.color = -1; p.shader = RadialGradient(x, y - 30 * dp, 210 * dp, intArrayOf(((g * 88).toInt() shl 24) or 0xEE7514, ((g * 26).toInt() shl 24) or 0xEE7514, 0x00EE7514), floatArrayOf(0f, .45f, 1f), Shader.TileMode.CLAMP); cv.drawRect(0f, 0f, w, h, p); p.shader = null
        // logo
        val e = if (t <= 0) 0.0 else 1 - exp(-6.5 * t) * cos(8.0 * t); val a = 116 * dp * (.72 + .28 * e).toFloat(); val l = a * logo.width / logo.height; val r = RectF(x - l / 2, y - 62 * dp - a / 2, x + l / 2, y - 62 * dp + a / 2); p.alpha = (sai(t / .35) * 255).toInt(); cv.drawBitmap(logo, null, r, p); brilho(cv, r, (t - .42) / .75)
        // nome
        val ps = listOf(Triple("P", Fo.GO, CLARO), Triple("r", Fo.SE, CLARO), Triple("o", Fo.SE, CLARO), Triple(" ", Fo.SE, CLARO), Triple("E", Fo.GO, LARANJA), Triple("d", Fo.SE, LARANJA), Triple("i", Fo.SE, LARANJA), Triple("t", Fo.SE, LARANJA)); val tam = 46 * dp; var tot = 0f; for ((s, f, _) in ps) { p.typeface = Pintor.letra(context, f); p.textSize = tam * if (f == Fo.GO) .92f else 1f; tot += p.measureText(s) }; var xx = x - tot / 2; p.textAlign = Paint.Align.LEFT
        ps.forEachIndexed { i, (s, f, c) -> val k = sai((t - .30 - i * .045) / .38); p.typeface = Pintor.letra(context, f); p.textSize = tam * if (f == Fo.GO) .92f else 1f; p.color = c; p.alpha = (k * 255).toInt(); cv.drawText(s, xx, y + 52 * dp + ((1 - k) * 16 * dp).toFloat(), p); xx += p.measureText(s) }
        // carregando: a barra e o losango da marca na ponta
        val k = sai((t - .15) / 1.35); val bw = 120 * dp; val by = y + 88 * dp; val al = sai((t - .1) / .3); p.color = 0xFF33363B.toInt(); p.alpha = (al * 255).toInt(); cv.drawRoundRect(x - bw / 2, by - 1.5f * dp, x + bw / 2, by + 1.5f * dp, 2 * dp, 2 * dp, p); val fx = x - bw / 2 + (bw * k).toFloat(); p.color = LARANJA; p.alpha = (al * 255).toInt(); cv.drawRoundRect(x - bw / 2, by - 1.5f * dp, fx, by + 1.5f * dp, 2 * dp, 2 * dp, p); val d = 5 * dp; val c = Path(); c.moveTo(fx, by - d); c.lineTo(fx + d, by); c.lineTo(fx, by + d); c.lineTo(fx - d, by); c.close(); cv.drawPath(c, p)
        // marca d'água
        val f = sai((t - .55) / .5); val qs = listOf(Triple("by ", Fo.SE, FRACO), Triple("G", Fo.GO, CLARO), Triple("uilherme ", Fo.SE, CLARO), Triple("E", Fo.GO, CLARO), Triple("rhardt", Fo.SE, CLARO)); val ts = 17 * dp; tot = 0f; for ((s, q, _) in qs) { p.typeface = Pintor.letra(context, q); p.textSize = ts * if (q == Fo.GO) .92f else 1f; tot += p.measureText(s) }; xx = x - tot / 2; for ((s, q, o) in qs) { p.typeface = Pintor.letra(context, q); p.textSize = ts * if (q == Fo.GO) .92f else 1f; p.color = o; p.alpha = (f * 215).toInt(); cv.drawText(s, xx, h - 40 * dp, p); xx += p.measureText(s) }; p.alpha = 255
        if (t < 1.75) postInvalidateOnAnimation() else post { acaba() }
    }
}
