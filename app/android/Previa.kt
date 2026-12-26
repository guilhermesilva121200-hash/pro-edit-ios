package br.proedit

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import proedit.core.*
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Prévia completa da automática: LUT, música, efeitos sonoros e legenda, tudo tocando junto pelo mesmo motor da edição manual */
@SuppressLint("ViewConstructor")
class Previa(private val a: Main, private val pr: Projeto, private val meio: Meio, private val troca: (Passagem) -> Int) : FrameLayout(a) {
    private fun faz() = Filme.doAutomatico(pr, meio, troca).also { f -> val x = sem; if (x != null) { f.camadas.removeAll { it.tipo != Tipo.SOM }; for (p in f.principal) x(p) } else if (limpo || pr.grade.v[Peca.UMA + 10] > .5) f.camadas.removeAll { it.tipo != Tipo.SOM }; if (semCor) for (p in f.principal) { p.filtro = 0; for (i in Cor.TUDO) p.v[i] = Peca.PADRAO[i] } }
    /** enquanto o dedo mexe na cor, a legenda e as cartelas saem da frente */
    var limpo = false
    private var sem: ((Peca) -> Unit)? = null; private var aoCor: ((Int) -> Unit)? = null; val pegando get() = aoCor != null
    /** espera um toque no vídeo e devolve a cor que está ali. x = o que desligar na imagem enquanto a pessoa escolhe */
    fun pega(x: ((Peca) -> Unit)?, ao: ((Int) -> Unit)?) { if (cine.tocando) pausa(); sem = x; aoCor = ao; capa.visibility = if (ao == null) VISIBLE else INVISIBLE; mudou() }
    private fun tocou(x: Float, y: Float) { val f = aoCor ?: return; var a = x; var b = y; var v: View = cine; while (v !== this) { a -= v.left; b -= v.top; v = v.parent as? View ?: break }; if (a < 0 || b < 0 || a >= cine.width || b >= cine.height) return; val m = cine.getBitmap(108, 108 * max(1, cine.height) / max(1, cine.width)); pega(null, null); if (m != null) f(Conta.media(m, a.toDouble() / cine.width, b.toDouble() / cine.height)) }
    private var tx = 0f; private var ty = 0f
    @SuppressLint("ClickableViewAccessibility") override fun onTouchEvent(e: MotionEvent): Boolean { if (aoCor != null) { if (e.actionMasked == MotionEvent.ACTION_UP) tocou(e.x, e.y); return true }; tx = e.x; ty = e.y; return super.onTouchEvent(e) }
    private var semCor = false; private var filme = faz(); private val cine = Cinema(a); private val dp = resources.displayMetrics.density; var aoAndar: (() -> Unit)? = null; var aoSom: (() -> Unit)? = null
    /** play pequeno no canto, para não tampar o que está sendo ajustado */
    var canto = false
    private val capa = object : View(a) { private val p = Paint(Paint.ANTI_ALIAS_FLAG); override fun onDraw(cv: Canvas) { if (cine.tocando) return; val r = if (canto) 17 * dp else min(34 * dp, width * .2f); val x = if (canto) r + 8 * dp else width / 2f; val y = if (canto) r + 8 * dp else height / 2f; p.style = Paint.Style.FILL; p.color = 0x99000000.toInt(); cv.drawCircle(x, y, r, p); p.color = LARANJA; val q = Path(); q.moveTo(x - r * .32f, y - r * .46f); q.lineTo(x + r * .52f, y); q.lineTo(x - r * .32f, y + r * .46f); q.close(); cv.drawPath(q, p) } }
    val tocando get() = cine.tocando; val total get() = filme.total
    init { addView(Moldura(a, filme, cine, capa)); contentDescription = "Prévia do vídeo"; cine.aoErrar = { a.avisa("A prévia parou: ${it.message ?: "o celular não abriu o vídeo"}") }; cine.aoParar = { capa.invalidate(); aoAndar?.invoke() }; setOnClickListener { if (cine.tocando) pausa() else toca() }; Discoteca.aoAbrir = { cine.mostra(filme); aoSom?.invoke() }; mudou() }
    private val anda = object : Runnable { override fun run() { if (!cine.tocando) { capa.invalidate(); return }; aoAndar?.invoke(); postOnAnimation(this) } }
    fun agora() = cine.agora()
    fun mudou() { filme = faz(); for (p in filme.principal + filme.camadas) if (p.fonte.isNotEmpty() && (p.video || p.tipo == Tipo.SOM)) Discoteca.abre(a, p.fonte); cine.mostra(filme) }
    fun toca(de: Double = -1.0) { if (de >= 0) cine.vai(de); cine.toca(); capa.invalidate(); removeCallbacks(anda); postOnAnimation(anda) }
    fun pausa() { cine.pausa(); capa.invalidate(); aoAndar?.invoke() }
    fun vai(t: Double) { cine.vai(t); capa.invalidate(); aoAndar?.invoke() }
    /** enquanto segura, mostra sem o LUT */
    fun original(on: Boolean) { semCor = on; filme = faz(); cine.mostra(filme) }
    fun fecha() { removeCallbacks(anda); Discoteca.aoAbrir = null; cine.fecha() }
}

/** quadradinhos com o LUT já aplicado num quadro do vídeo */
object Tintura { fun faz(base: Bitmap, quais: List<Int>): List<Pair<Int, Bitmap>> { val w = 84; val h = w * base.height / base.width; val m = Bitmap.createScaledBitmap(base, w, h, true); val px = IntArray(w * h); m.getPixels(px, 0, w, 0, 0, w, h); val x = Peca(0, Tipo.VIDEO); val c = DoubleArray(3)
        return quais.map { i -> x.filtro = i; val o = IntArray(px.size); for (k in px.indices) { val g = px[k]; c[0] = (g shr 16 and 255) / 255.0; c[1] = (g shr 8 and 255) / 255.0; c[2] = (g and 255) / 255.0; Cor.pinta(c, x); o[k] = 0xFF000000.toInt() or ((c[0] * 255).toInt() shl 16) or ((c[1] * 255).toInt() shl 8) or (c[2] * 255).toInt() }; i to Bitmap.createBitmap(o, w, h, Bitmap.Config.ARGB_8888) } } }

/** A música inteira desenhada; a parte acesa é a que toca no vídeo. Arrastar escolhe outra parte */
@SuppressLint("ViewConstructor")
class FaixaMusica(c: Context, private val onda: FloatArray, private val dur: Double, private val total: Double, var de: Double, private val aoMexer: (Double, Int) -> Unit) : View(c) {
    private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG); var agora = -1.0; set(v) { field = v; invalidate() }; private var x0 = 0f; private var d0 = 0.0; private var pega = false; private val m = 12 * dp
    init { contentDescription = "Parte da música" }
    override fun onMeasure(a: Int, b: Int) = setMeasuredDimension(MeasureSpec.getSize(a), (84 * dp).toInt())
    private fun px(t: Double) = m + ((width - 2 * m) * (t / max(.1, dur))).toFloat().coerceIn(0f, width - 2 * m)
    override fun onDraw(cv: Canvas) { val y = height / 2f; val passo = 4 * dp; val n = ((width - 2 * m) / passo).toInt().coerceAtLeast(1); val a = px(de); val b = px(min(dur, de + total)); p.style = Paint.Style.FILL; p.color = 0x33EE7514; cv.drawRoundRect(a, 6 * dp, b, height - 6 * dp, 8 * dp, 8 * dp, p); var pico = .05f; for (v in onda) if (v > pico) pico = v
        for (i in 0 until n) { val x = m + (i + .5f) * passo; val k0 = (onda.size * i.toLong() / n).toInt(); val k1 = max(k0 + 1, (onda.size * (i + 1L) / n).toInt()); var s = 0f; var q = 0; for (k in k0 until min(k1, onda.size)) { s += onda[k]; q++ }; val h = 2 * dp + (if (q > 0) s / q / pico else 0f) * 27 * dp; p.color = if (x in a..b) LARANJA else 0xFF55585E.toInt(); cv.drawRoundRect(x - 1.2f * dp, y - h, x + 1.2f * dp, y + h, 1.2f * dp, 1.2f * dp, p) }
        p.style = Paint.Style.STROKE; p.strokeWidth = 2 * dp; p.color = LARANJA; cv.drawRoundRect(a, 6 * dp, b, height - 6 * dp, 8 * dp, 8 * dp, p); if (agora >= 0) { p.style = Paint.Style.FILL; p.color = -1; val x = px((de + agora).coerceAtMost(dur)); cv.drawRoundRect(x - dp, 4 * dp, x + dp, height - 4 * dp, dp, dp, p) } }
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean { val fim = max(0.0, dur - min(total, dur)); fun poe(t: Double, f: Int) { de = t.coerceIn(0.0, fim); invalidate(); aoMexer(de, f) }
        when (e.actionMasked) { MotionEvent.ACTION_DOWN -> { x0 = e.x; d0 = de; pega = false }
            MotionEvent.ACTION_MOVE -> { if (!pega && abs(e.x - x0) > 6 * dp) { pega = true; parent.requestDisallowInterceptTouchEvent(true); aoMexer(de, 0) }; if (pega) poe(d0 + (e.x - x0) / (width - 2 * m) * dur, 1) }
            MotionEvent.ACTION_UP -> if (pega) poe(de, 2) else { aoMexer(de, 0); poe((e.x - m) / (width - 2 * m) * dur - min(total, dur) / 2, 2) }; MotionEvent.ACTION_CANCEL -> if (pega) poe(de, 2) }; return true }
}
