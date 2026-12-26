package br.proedit

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.*
import android.view.View
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Os desenhos animados dos botões do início. 0 automática: celular com a legenda aparecendo sozinha; 1 manual: linha do tempo sendo cortada; 2 recap: fotos passando no ritmo, a melhor ganha destaque */
@SuppressLint("ViewConstructor")
class Vinheta(c: Context, private val qual: Int, private val forte: Boolean) : View(c) {
    private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val r = RectF(0f, 0f, 0f, 0f); private val cor = if (forte) 0xFFFFFFFF.toInt() else LARANJA; private val claro = if (forte) 0xFFFFE3CC.toInt() else 0xFFF1EDE8.toInt(); private val vidro = if (forte) 0x33000000 else 0xFF17181A.toInt(); private val fio = if (forte) 0x66FFFFFF else 0xFF5A4A3E.toInt()
    private fun caixa(cv: Canvas, x0: Float, y0: Float, x1: Float, y1: Float, raio: Float, k: Int, traco: Boolean = false, grossura: Float = 1.6f) { p.shader = null; p.style = if (traco) Paint.Style.STROKE else Paint.Style.FILL; p.strokeWidth = grossura * dp; p.color = k; r.set(x0, y0, x1, y1); cv.drawRoundRect(r, raio * dp, raio * dp, p) }
    private fun alfa(k: Int, a: Float) = (k and 0xFFFFFF) or ((((k ushr 24) * a.coerceIn(0f, 1f)).toInt()) shl 24)
    /** 0 a 1 entre a e b, começando e parando macio */
    private fun vai(t: Float, a: Float, b: Float): Float { val x = ((t - a) / (b - a)).coerceIn(0f, 1f); return x * x * (3 - 2 * x) }
    override fun onDraw(cv: Canvas) { val s = Novo.relogio() / 1e9; when (qual) { 0 -> fala(cv, s); 1 -> linha(cv, s); else -> momentos(cv, s) }; postInvalidateDelayed(33) }

    private fun fala(cv: Canvas, s: Double) { val h = height - 22 * dp; val w = h * .60f; val x = width / 2f - w / 2; val y = 11 * dp; caixa(cv, x, y, x + w, y + h, 11f, if (forte) 0x40000000 else vidro); cv.save(); val m = Path(); m.addRoundRect(RectF(x, y, x + w, y + h), 11 * dp, 11 * dp, Path.Direction.CW); cv.clipPath(m)
        // a pessoa falando, só a silhueta
        val b = (sin(s * 2.1) * 1.2).toFloat() * dp; val cx = x + w / 2; p.style = Paint.Style.FILL; p.color = if (forte) 0x59FFFFFF else 0xFF4A3A2E.toInt(); cv.drawCircle(cx, y + h * .33f + b, w * .185f, p); r.set(cx - w * .36f, y + h * .53f + b * .5f, cx + w * .36f, y + h * 1.25f); cv.drawRoundRect(r, w * .3f, w * .3f, p); val boca = (abs(sin(s * 9.0)) * abs(sin(s * 2.3))).toFloat(); p.color = if (forte) 0xB3B84B05.toInt() else 0xFF17181A.toInt(); r.set(cx - w * .05f, y + h * .385f + b, cx + w * .05f, y + h * .385f + b + (1.2f + 3.4f * boca) * dp); cv.drawRoundRect(r, 2 * dp, 2 * dp, p)
        // as palavras entram uma a uma, a da vez fica acesa
        val ls = arrayOf(floatArrayOf(.26f, .34f), floatArrayOf(.40f, .20f), floatArrayOf(.22f, .22f, .16f)); val t = (s / 1.9); val ql = t.toLong().mod(3); val u = (t - Math.floor(t)).toFloat(); val q = ls[ql]; val tot = q.sum() * w + (q.size - 1) * 4 * dp; var px = cx - tot / 2; val sai = 1 - vai(u, .9f, 1f)
        for ((i, z) in q.withIndex()) { val a = .06f + i * .24f; val e = vai(u, a, a + .12f); val lz = z * w; val vez = u >= a && (i == q.lastIndex || u < a + .24f); val yy = y + h * .735f + (1 - e) * 6 * dp; if (e > 0) { val g = if (vez) 1.4f * dp else 0f; caixa(cv, px - g, yy - g, px + lz + g, yy + 8 * dp + g, 3.5f, alfa(if (vez) cor else claro, e * sai * if (vez) 1f else .75f)) }; px += lz + 4 * dp }
        cv.restore(); caixa(cv, x, y, x + w, y + h, 11f, if (forte) 0xD9FFFFFF.toInt() else 0xFF8A6A4E.toInt(), true) }

    private fun linha(cv: Canvas, s: Double) { val x0 = 10 * dp; val x1 = width - 16 * dp; val w = x1 - x0; val a = 19 * dp; val vao = 7 * dp; val y0 = (height - 3 * a - 2 * vao) / 2 + 3 * dp; val t = ((s / 4.2) - Math.floor(s / 4.2)).toFloat(); val corte = x0 + w * .52f
        for (k in 0..2) caixa(cv, x0, y0 + k * (a + vao), x1, y0 + k * (a + vao) + a, 6f, vidro)
        // em cima o texto, no meio o vídeo, embaixo o som
        val e = vai(t, .62f, .74f); caixa(cv, x0 + w * (.62f - .10f * e), y0, x0 + w * (.62f - .10f * e) + w * .30f, y0 + a, 6f, alfa(claro, .75f)); val ym = y0 + a + vao; val abre = vai(t, .36f, .44f); val some = vai(t, .50f, .60f); val fecha = vai(t, .62f, .74f); val volta = vai(t, .93f, 1f)
        val g = 5 * dp * abre * (1 - fecha); caixa(cv, x0, ym, corte - g / 2, ym + a, 6f, cor); val largo = w * .16f; if (some < 1) caixa(cv, corte + g / 2, ym + some * 10 * dp, corte + largo - 1 * dp, ym + a + some * 10 * dp, 6f, alfa(if (abre > .5f) 0xFFE8432E.toInt() else cor, 1 - some)); val ini = corte + largo - (largo - 2 * dp) * fecha; caixa(cv, ini + g / 2, ym, ini + w * .32f, ym + a, 6f, cor); if (volta > 0) caixa(cv, x0, ym, x1 - w * .0f, ym + a, 6f, alfa(vidro or 0xFF000000.toInt(), volta))
        val ys = y0 + 2 * (a + vao); p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND; p.strokeWidth = 2 * dp; p.color = alfa(cor, .65f); var i = 0; var xx = x0 + 6 * dp; while (xx < x1 - 5 * dp) { val v = (.25f + .75f * abs(sin(i * 1.7) * sin(i * .53 + 1)).toFloat()) * a * .36f; cv.drawLine(xx, ys + a / 2 - v, xx, ys + a / 2 + v, p); xx += 4.6f * dp; i++ }
        // a agulha anda, para no corte e segue
        val ag = if (t < .36f) x0 + (corte - x0) * vai(t, .0f, .34f) else if (t < .74f) corte else corte + (x1 - corte) * vai(t, .74f, 1f); p.color = claro; p.strokeWidth = 2 * dp; cv.drawLine(ag, y0 - 9 * dp, ag, ys + a + 5 * dp, p); p.style = Paint.Style.FILL; cv.drawCircle(ag, y0 - 9 * dp, 3.6f * dp, p); val tz = vai(t, .30f, .36f) * (1 - vai(t, .44f, .52f)); if (tz > 0) { p.color = alfa(cor, tz); cv.drawCircle(ag, ym - 3 * dp, 9.5f * dp * tz, p); Tracos.faz(cv, p, Tracos.TESOURA, ag, ym - 3 * dp, 12 * dp * tz, alfa(-1, tz), 1.4f * dp) } }

    private fun momentos(cv: Canvas, s: Double) { val passo = .62; val k = Math.floor(s / passo).toLong(); val u = (s / passo - k).toFloat(); val cx = width / 2f - 3 * dp; val ch = height * .50f; val cw = ch * .72f; val cy = 13 * dp + ch / 2; val anda = vai(u, .0f, .55f)
        // as fotos correm para a esquerda; a que chega no meio cresce na batida
        cv.save(); cv.clipRect(4 * dp, 0f, width - 8 * dp, height.toFloat()); for (j in 3 downTo -3) { val pos = j + 1 - anda; val perto = max(0f, 1 - abs(pos)); val esc = .70f + .30f * perto; val x = cx + pos * cw * .92f; val hw = cw * esc / 2; val hh = ch * esc / 2; val n = (k + j).mod(5); val ap = 1 - min(1f, max(0f, abs(pos) - 1f)) * .75f; foto(cv, x, cy, hw, hh, n, ap, perto) }; cv.restore()
        // a batida
        val by = height - 15 * dp; val nb = 15; val passoX = (width - 34 * dp) / nb; for (i in 0 until nb) { val f = abs(sin(i * 1.31 + k * 2.17) * sin(i * .77 + k * .9)).toFloat(); val v = (2.5f + 12f * f * (1 - u) * (if (i % 4 == 0) 1.15f else .8f) + 2.2f * f) * dp; val x = 14 * dp + passoX * (i + .5f); caixa(cv, x - 1.6f * dp, by - v, x + 1.6f * dp, by, 1.6f, alfa(cor, .45f + .55f * (1 - u))) } }
    private fun foto(cv: Canvas, x: Float, y: Float, hw: Float, hh: Float, n: Int, a: Float, perto: Float) { val rr = 6f; caixa(cv, x - hw, y - hh, x + hw, y + hh, rr, alfa(0xFF17181A.toInt(), a)); cv.save(); val m = Path(); m.addRoundRect(RectF(x - hw, y - hh, x + hw, y + hh), rr * dp, rr * dp, Path.Direction.CW); cv.clipPath(m); val fu = longArrayOf(0xFF5B3A20, 0xFF3D4047, 0xFF6B4021, 0xFF4A3A2E, 0xFF50443B)[n]; p.style = Paint.Style.FILL; p.color = alfa(fu.toInt(), a); cv.drawRect(x - hw, y - hh, x + hw, y + hh, p); p.color = alfa(claro, a * (.45f + .45f * perto))
        when (n) { 0, 3 -> for (d in if (n == 0) floatArrayOf(-.36f, .36f) else floatArrayOf(0f)) { val g = if (n == 0) .8f else 1.15f; cv.drawCircle(x + d * hw, y - hh * .12f, hw * .26f * g, p); r.set(x + d * hw - hw * .42f * g, y + hh * .22f, x + d * hw + hw * .42f * g, y + hh * 1.5f); cv.drawRoundRect(r, hw * .4f, hw * .4f, p) }
            1 -> { val q = Path(); for (d in floatArrayOf(-1f, 1f)) { q.moveTo(x + d * hw * .10f, y - hh * .42f); q.lineTo(x + d * hw * .58f, y - hh * .55f); q.lineTo(x + d * hw * .50f, y - hh * .02f); q.lineTo(x + d * hw * .30f, y + hh * .08f); q.close() }; cv.drawPath(q, p); p.style = Paint.Style.STROKE; p.strokeWidth = 1.6f * dp; for (d in floatArrayOf(-1f, 1f)) cv.drawLine(x + d * hw * .34f, y + hh * .02f, x + d * hw * .52f, y + hh * .60f, p); p.style = Paint.Style.FILL }
            2 -> { r.set(x - hw * .62f, y + hh * .12f, x + hw * .62f, y + hh * .66f); cv.drawRoundRect(r, 3 * dp, 3 * dp, p); for (d in floatArrayOf(-.32f, 0f, .32f)) { cv.drawRect(x + d * hw - dp, y - hh * .22f, x + d * hw + dp, y + hh * .12f, p); cv.drawCircle(x + d * hw, y - hh * .32f, 2.1f * dp, p) } }
            else -> { cv.drawCircle(x - hw * .18f, y + hh * .34f, hw * .26f, p); cv.drawRect(x + hw * .02f, y - hh * .50f, x + hw * .02f + 1.8f * dp, y + hh * .34f, p); r.set(x + hw * .02f, y - hh * .50f, x + hw * .46f, y - hh * .26f); cv.drawRoundRect(r, 2 * dp, 2 * dp, p) } }
        cv.restore(); caixa(cv, x - hw, y - hh, x + hw, y + hh, rr, if (perto > .5f) alfa(cor, a) else alfa(fio, a), true, 1f + 1.4f * perto); if (perto > .75f) { val e = (perto - .75f) * 4; p.style = Paint.Style.FILL; p.color = cor; cv.drawCircle(x + hw - 1 * dp, y - hh + 2 * dp, 8 * dp * e, p); Tracos.faz(cv, p, Tracos.OK, x + hw - 1 * dp, y - hh + 2 * dp, 10.5f * dp * e, -1, 1.8f * dp) } }
}
