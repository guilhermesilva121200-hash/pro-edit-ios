package br.proedit

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.view.MotionEvent
import android.view.View
import proedit.core.*
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** O gráfico de suavidade: arrasta as duas alças e a curva muda. Embaixo, uma bolinha anda no ritmo da curva para dar para sentir. */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
class Grafico(c: Context, var curva: DoubleArray) : View(c) {
    /** 0 começou, 1 mexendo, 2 soltou */
    var aoMexer: ((Int) -> Unit)? = null; private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG); private var pega = -1; private var ox = 0f; private var oy = 0f; private var t0 = 0L
    init { contentDescription = "Gráfico de suavidade" }
    override fun onMeasure(a: Int, b: Int) = setMeasuredDimension(MeasureSpec.getSize(a), (250 * dp).toInt())
    private val l get() = 26 * dp; private val r get() = width - 26 * dp; private val t get() = 64 * dp; private val b get() = height - 84 * dp
    private fun x(v: Double) = (l + (r - l) * v).toFloat()
            private fun y(v: Double) = (b - (b - t) * v).toFloat()
    override fun onDraw(cv: Canvas) { if (width == 0) return; p.shader = null; p.style = Paint.Style.FILL; p.color = 0xFF141518.toInt(); cv.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), 14 * dp, 14 * dp, p)
        p.color = 0x12FFFFFF; cv.drawRect(l, t, r, b, p); p.color = 0x1FFFFFFF; for (i in 0..4) { val gx = l + (r - l) * i / 4; val gy = t + (b - t) * i / 4; cv.drawRect(gx - dp / 2, t, gx + dp / 2, b, p); cv.drawRect(l, gy - dp / 2, r, gy + dp / 2, p) }
        // área e linha da curva
        val k = Path(); k.moveTo(x(0.0), y(0.0)); val n = 60; for (i in 1..n) k.lineTo(x(i / n.toDouble()), y(Curva.em(curva, i / n.toDouble()))); val f = Path(k); f.lineTo(r, b); f.lineTo(l, b); f.close(); p.color = -1; p.shader = LinearGradient(0f, t, 0f, b, 0x66EE7514, 0x05EE7514, Shader.TileMode.CLAMP); cv.drawPath(f, p); p.shader = null
        p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND; p.strokeWidth = 1.6f * dp; p.color = 0x99FFFFFF.toInt(); cv.drawLine(x(0.0), y(0.0), x(curva[0]), y(curva[1]), p); cv.drawLine(x(1.0), y(1.0), x(curva[2]), y(curva[3]), p); p.strokeWidth = 3.2f * dp; p.color = LARANJA; cv.drawPath(k, p); p.style = Paint.Style.FILL
        for (i in 0..1) { val a = x(i.toDouble()); val c = y(i.toDouble()); p.color = CLARO; val q = Path(); q.moveTo(a, c - 6 * dp); q.lineTo(a + 6 * dp, c); q.lineTo(a, c + 6 * dp); q.lineTo(a - 6 * dp, c); q.close(); cv.drawPath(q, p) }
        for (i in 0..1) { val a = x(curva[2 * i]); val c = y(curva[2 * i + 1]); p.color = 0x33EE7514; cv.drawCircle(a, c, (if (pega == i) 20 else 15) * dp, p); p.color = -1; cv.drawCircle(a, c, 9 * dp, p); p.color = LARANJA; cv.drawCircle(a, c, 6 * dp, p) }
        // bolinha andando
        val hj = Novo.relogio() / 1_000_000L; if (t0 == 0L) t0 = hj; val u = ((hj - t0) % 1700L) / 1700.0; val s = (u / .62).coerceIn(0.0, 1.0); val e = Curva.em(curva, s); val yy = height - 17 * dp; p.color = 0xFF34373C.toInt(); cv.drawRoundRect(l, yy - 1.5f * dp, r, yy + 1.5f * dp, 2 * dp, 2 * dp, p); p.color = LARANJA2; cv.drawCircle(x(e).coerceIn(8 * dp, width - 8 * dp), yy, 7 * dp, p); if (s < 1) { p.color = CLARO; cv.drawCircle(x(s), y(e), 3.4f * dp, p) }
        postInvalidateDelayed(16) }
    override fun onTouchEvent(e: MotionEvent): Boolean { when (e.actionMasked) {
        MotionEvent.ACTION_DOWN -> { val d = FloatArray(2) { hypot(e.x - x(curva[2 * it]), e.y - y(curva[2 * it + 1])) }; val i = if (d[0] <= d[1]) 0 else 1; if (d[i] < 46 * dp) { pega = i; ox = x(curva[2 * i]) - e.x; oy = y(curva[2 * i + 1]) - e.y; parent.requestDisallowInterceptTouchEvent(true); curva = curva.clone(); aoMexer?.invoke(0) } else return false }
        MotionEvent.ACTION_MOVE -> if (pega >= 0) { val a = ((e.x + ox - l) / (r - l)).toDouble().coerceIn(0.0, 1.0); val c = ((b - e.y - oy) / (b - t)).toDouble().coerceIn(-.5, 1.5); curva[2 * pega] = a; curva[2 * pega + 1] = if (abs(c) < .025) 0.0 else if (abs(c - 1) < .025) 1.0 else c; aoMexer?.invoke(1); invalidate() }
        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> if (pega >= 0) { pega = -1; aoMexer?.invoke(2); invalidate() } }; return true }
}
/** curva pronta, em miniatura */
@SuppressLint("ViewConstructor")
class CurvaPronta(c: Context, private val q: Curva.Pronta, private val on: Boolean) : View(c) { private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG); init { contentDescription = "Curva ${q.nome}" }
    override fun onMeasure(a: Int, b: Int) = setMeasuredDimension((78 * dp).toInt(), (84 * dp).toInt())
    override fun onDraw(cv: Canvas) { val w = width.toFloat(); val h = 60 * dp; p.style = Paint.Style.FILL; p.color = if (on) 0xFF3A2415.toInt() else 0xFF1B1C1F.toInt(); cv.drawRoundRect(dp, dp, w - dp, h, 11 * dp, 11 * dp, p); p.style = Paint.Style.STROKE; p.strokeWidth = (if (on) 2 else 1) * dp; p.color = if (on) LARANJA else 0xFF3A3C41.toInt(); cv.drawRoundRect(dp, dp, w - dp, h, 11 * dp, 11 * dp, p)
        val l = 18 * dp; val r = w - 18 * dp; val t = 17 * dp; val b = h - 15 * dp; val k = Path(); for (i in 0..30) { val u = i / 30.0; val x = (l + (r - l) * u).toFloat(); val y = (b - (b - t) * Curva.em(q.c, u)).toFloat(); if (i == 0) k.moveTo(x, y) else k.lineTo(x, y) }; p.strokeCap = Paint.Cap.ROUND; p.strokeWidth = 2.4f * dp; p.color = if (on) LARANJA2 else CLARO; cv.drawPath(k, p); p.style = Paint.Style.FILL; p.textAlign = Paint.Align.CENTER; p.textSize = 10.5f * dp; p.color = if (on) LARANJA2 else FRACO; cv.drawText(q.nome, w / 2, h + 15 * dp, p) } }

/** O tempo da peça dentro do painel: arrasta para andar, e cada losango é um ponto de animação */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
class Trilho(c: Context, private val dur: Double, private val pontos: List<Double>) : View(c) { var em = 0.0; set(v) { field = v; invalidate() }
    /** tempo dentro da peça; verdadeiro quando soltou */
    var aoAndar: ((Double, Boolean) -> Unit)? = null; private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val m = 16 * dp; init { contentDescription = "Tempo da peça" }
    override fun onMeasure(a: Int, b: Int) = setMeasuredDimension(MeasureSpec.getSize(a), (46 * dp).toInt())
    private fun x(t: Double) = (m + (width - 2 * m) * t / max(.01, dur)).toFloat()
    override fun onDraw(cv: Canvas) { val y = height / 2f; p.style = Paint.Style.FILL; p.color = 0xFF2C2E33.toInt(); cv.drawRoundRect(m - 8 * dp, y - 9 * dp, width - m + 8 * dp, y + 9 * dp, 9 * dp, 9 * dp, p); p.color = 0x40EE7514; cv.drawRoundRect(m - 8 * dp, y - 9 * dp, max(x(em), m), y + 9 * dp, 9 * dp, 9 * dp, p)
        for (t in pontos) if (t > -.01 && t < dur + .01) { val a = x(t); val r = 6 * dp; val k = Path(); k.moveTo(a, y - r); k.lineTo(a + r, y); k.lineTo(a, y + r); k.lineTo(a - r, y); k.close(); p.color = if (abs(t - em) < .05) CLARO else LARANJA2; cv.drawPath(k, p) }
        val a = x(em); p.color = LARANJA; cv.drawRoundRect(a - 1.4f * dp, y - 17 * dp, a + 1.4f * dp, y + 17 * dp, dp, dp, p); cv.drawCircle(a, y - 17 * dp, 4.5f * dp, p) }
    private var dedo = false
    override fun onTouchEvent(e: MotionEvent): Boolean { if (e.actionMasked == MotionEvent.ACTION_DOWN) { dedo = true; parent.requestDisallowInterceptTouchEvent(true) } else if (!dedo) return true; var t = ((e.x - m) / (width - 2 * m) * dur).toDouble().coerceIn(0.0, dur); pontos.minByOrNull { abs(it - t) }?.let { if (abs(x(it) - x(t)) < 9 * dp) t = it.coerceIn(0.0, dur) }; if (t != em) { em = t; aoAndar?.invoke(t, false) }; if (e.actionMasked == MotionEvent.ACTION_UP || e.actionMasked == MotionEvent.ACTION_CANCEL) { dedo = false; aoAndar?.invoke(t, true) }; return true }
}
/** losango ao lado do controle: liga a animação daquele número e marca pontos. 0 parado, 1 animado, 2 tem ponto aqui */
@SuppressLint("ViewConstructor")
class Losango(c: Context, nome: String, private val estado: Int) : View(c) { private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG); init { contentDescription = "Animar $nome" }
    override fun onMeasure(a: Int, b: Int) = setMeasuredDimension((36 * dp).toInt(), (30 * dp).toInt())
    override fun onDraw(cv: Canvas) { val x = width / 2f + 3 * dp; val y = height / 2f; val r = 7 * dp; val k = Path(); k.moveTo(x, y - r); k.lineTo(x + r, y); k.lineTo(x, y + r); k.lineTo(x - r, y); k.close(); if (estado == 2) { p.style = Paint.Style.FILL; p.color = LARANJA; cv.drawPath(k, p) }; p.style = Paint.Style.STROKE; p.strokeWidth = 1.7f * dp; p.strokeJoin = Paint.Join.ROUND; p.color = if (estado == 0) 0xFF8A8F98.toInt() else LARANJA2; cv.drawPath(k, p) } }

/** Roda de cor: puxa a bolinha para a cor que quer somar. Dois toques voltam para o meio. */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
class Roda(c: Context, private val nome: String, private var vx: Double, private var vy: Double) : View(c) { var aoMexer: ((Double, Double, Int) -> Unit)? = null; private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true }; private var ult = 0L; private var x0 = 0f; private var y0 = 0f; private var a0 = 0.0; private var b0 = 0.0; init { contentDescription = "Roda $nome" }
    override fun onMeasure(a: Int, b: Int) { val w = MeasureSpec.getSize(a); setMeasuredDimension(w, w + (22 * dp).toInt()) }
    private val raio get() = width / 2f - 7 * dp
    override fun onDraw(cv: Canvas) { val c = width / 2f; val r = raio; cv.drawBitmap(disco(), null, RectF(c - r, c - r, c + r, c + r), p); p.style = Paint.Style.STROKE; p.strokeWidth = dp; p.color = 0x55FFFFFF; cv.drawCircle(c, c, r, p); p.color = 0x33FFFFFF; cv.drawLine(c - r, c, c + r, c, p); cv.drawLine(c, c - r, c, c + r, p); p.style = Paint.Style.FILL
        val x = c + (vx * r).toFloat(); val y = c - (vy * r).toFloat(); p.color = 0x66000000; cv.drawCircle(x, y, 10 * dp, p); p.color = -1; cv.drawCircle(x, y, 8 * dp, p); p.color = LARANJA; cv.drawCircle(x, y, 5 * dp, p); p.textAlign = Paint.Align.CENTER; p.textSize = 12 * dp; p.color = CLARO; cv.drawText(nome, c, height - 5 * dp, p) }
    override fun onTouchEvent(e: MotionEvent): Boolean { when (e.actionMasked) { MotionEvent.ACTION_DOWN -> { dedo = true; parent.requestDisallowInterceptTouchEvent(true); val h = Novo.relogio() / 1_000_000; aoMexer?.invoke(vx, vy, 0); if (h - ult < 380) { vx = 0.0; vy = 0.0; aoMexer?.invoke(0.0, 0.0, 1) }; ult = h; x0 = e.x; y0 = e.y; a0 = vx; b0 = vy }
        MotionEvent.ACTION_MOVE -> { var a = a0 + (e.x - x0) / raio * .7; var b = b0 - (e.y - y0) / raio * .7; val m = hypot(a, b); if (m > 1) { a /= m; b /= m }; if (hypot(e.x - x0, e.y - y0) > 3 * dp) { vx = a; vy = b; aoMexer?.invoke(a, b, 1) } }
        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> if (dedo) { dedo = false; aoMexer?.invoke(vx, vy, 2) } }; invalidate(); return true }
    private var dedo = false
    companion object { private var d: Bitmap? = null
        private fun disco(): Bitmap = d ?: run { val n = 160; val o = IntArray(n * n); for (j in 0 until n) for (i in 0 until n) { val x = (i + .5 - n / 2) / (n / 2); val y = -(j + .5 - n / 2) / (n / 2); val r = hypot(x, y); val a = ((1 - r) * n / 2).coerceIn(0.0, 1.0); val h = atan2(y, x); fun k(z: Double) = .5 + .5 * cos(h - z)
            val s = min(1.0, r); fun c(z: Double) = (255 * (.20 + (k(z) * .95 - .20) * s * .85).coerceIn(0.0, 1.0)).toInt()
            o[j * n + i] = ((a * 255).toInt() shl 24) or (c(0.0) shl 16) or (c(2.0944) shl 8) or c(-2.0944) }; Bitmap.createBitmap(o, n, n, Bitmap.Config.ARGB_8888).also { d = it } } }
}
/** Curva de cor: cinco pontos que sobem e descem */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
class CurvaCor(c: Context, private val v: DoubleArray, private val i0: Int, private val cor: Int) : View(c) { var aoMexer: ((Int, Double, Int) -> Unit)? = null; private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG); private var pega = -1; private var ult = 0L; private var y0 = 0f; private var v0 = 0.0; init { contentDescription = "Curva de cor" }
    override fun onMeasure(a: Int, b: Int) = setMeasuredDimension(MeasureSpec.getSize(a), (186 * dp).toInt())
    private val m get() = 18 * dp; private fun x(t: Double) = (m + (width - 2 * m) * t).toFloat()
            private fun y(t: Double) = (height - m - (height - 2 * m) * t).toFloat()
    override fun onDraw(cv: Canvas) { p.style = Paint.Style.FILL; p.color = 0xFF141518.toInt(); cv.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), 14 * dp, 14 * dp, p); p.color = 0x1FFFFFFF; for (i in 0..4) { cv.drawRect(x(i / 4.0) - dp / 2, m, x(i / 4.0) + dp / 2, height - m, p); cv.drawRect(m, y(i / 4.0) - dp / 2, width - m, y(i / 4.0) + dp / 2, p) }
        p.style = Paint.Style.STROKE; p.strokeWidth = 1.4f * dp; p.color = 0x55FFFFFF; cv.drawLine(x(0.0), y(0.0), x(1.0), y(1.0), p); val k = Path(); for (i in 0..64) { val t = i / 64.0; val b = y(Cor.curva(v, i0, t)); if (i == 0) k.moveTo(x(t), b) else k.lineTo(x(t), b) }; p.strokeCap = Paint.Cap.ROUND; p.strokeWidth = 3 * dp; p.color = cor; cv.drawPath(k, p); p.style = Paint.Style.FILL
        for (i in 0..4) { val a = x(i / 4.0); val b = y((i / 4.0 + v[i0 + i]).coerceIn(0.0, 1.0)); p.color = 0x44000000; cv.drawCircle(a, b, (if (pega == i) 15 else 11) * dp, p); p.color = -1; cv.drawCircle(a, b, 7.5f * dp, p); p.color = cor; cv.drawCircle(a, b, 5 * dp, p) } }
    override fun onTouchEvent(e: MotionEvent): Boolean { when (e.actionMasked) { MotionEvent.ACTION_DOWN -> { parent.requestDisallowInterceptTouchEvent(true); pega = (0..4).minByOrNull { abs(x(it / 4.0) - e.x) }!!; val h = Novo.relogio() / 1_000_000; aoMexer?.invoke(pega, v[i0 + pega], 0); if (h - ult < 380) { v[i0 + pega] = 0.0; aoMexer?.invoke(pega, 0.0, 1) }; ult = h; y0 = e.y; v0 = v[i0 + pega] }
        MotionEvent.ACTION_MOVE -> if (pega >= 0 && abs(e.y - y0) > 2 * dp) { val z = pega / 4.0; val n = (v0 - (e.y - y0) / (height - 2 * m)).coerceIn(-z, 1 - z).coerceIn(-.5, .5); v[i0 + pega] = if (abs(n) < .012) 0.0 else n; aoMexer?.invoke(pega, v[i0 + pega], 1) }
        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { val i = pega; pega = -1; if (i >= 0) aoMexer?.invoke(i, v[i0 + i], 2) } }; invalidate(); return true }
}
/** amostra de um texto pronto */
@SuppressLint("ViewConstructor")
class AmostraT(c: Context, private val q: Textos.Pronto, private val frase: String, private val on: Boolean) : View(c) { private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG); private var b: Bitmap? = null; init { contentDescription = "Texto ${q.nome}" }
    override fun onMeasure(a: Int, m: Int) { val w = MeasureSpec.getSize(a); setMeasuredDimension(w, (w * .66f).toInt()) }
    override fun onDraw(cv: Canvas) { if (width == 0) return; val ch = "${q.id} $frase $width"; val i = b ?: feitas[ch]?.also { b = it } ?: Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { k -> b = k; feitas[ch] = k; val g = Canvas(k); val r = 12 * dp; val claro = q.id == "t:escuro"; p.style = Paint.Style.FILL; p.color = -1; p.shader = LinearGradient(0f, 0f, 0f, height.toFloat(), if (claro) 0xFF9DA3AC.toInt() else 0xFF4A4E55.toInt(), if (claro) 0xFF6B7079.toInt() else 0xFF1B1C1F.toInt(), Shader.TileMode.CLAMP); g.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), r, r, p); p.shader = null
            // mede num quadro grande e encolhe o conjunto até caber na ficha
            val pi = Pintor(context); val W = 1080; val cx = FloatArray(4); val ops = Textos.desenhar(frase, q, Textos.Mudou(), W, W * 16 / 9, 1.0, cx, pi.mede); val e = min(width * .90f / max(1f, cx[2] - cx[0]), height * .80f / max(1f, cx[3] - cx[1])).coerceAtMost(width / W.toFloat() * 2.1f); g.save(); g.translate(width / 2f, height / 2f); g.rotate(q.gira.toFloat()); g.scale(e, e); g.translate(-(cx[0] + cx[2]) / 2, -(cx[1] + cx[3]) / 2); pi.pinta(g, ops); g.restore() }
        cv.drawBitmap(i, 0f, 0f, null); p.style = Paint.Style.STROKE; p.strokeWidth = (if (on) 3 else 1) * dp; p.color = if (on) LARANJA else 0x22FFFFFF; val m = p.strokeWidth / 2; cv.drawRoundRect(m, m, width - m, height - m, 12 * dp, 12 * dp, p); p.style = Paint.Style.FILL }
    companion object { private val feitas = object : LinkedHashMap<String, Bitmap>(64, .75f, true) { override fun removeEldestEntry(e: MutableMap.MutableEntry<String, Bitmap>?) = size > 90 } }
}
