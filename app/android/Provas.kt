package br.proedit

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.*
import android.view.Surface
import android.view.View
import proedit.core.*
import kotlin.math.max
import kotlin.math.min

/** Amostras animadas das transições, feitas na placa de vídeo com os dois clipes daquele corte, num fio à parte. */
class Provas(private val a: Bitmap, private val b: Bitmap, private val cada: (Int, List<Bitmap>) -> Unit) {
    @Volatile private var fim = false; private val tela = android.os.Handler(android.os.Looper.getMainLooper())
    private fun vira(x: Bitmap): Bitmap { val m = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888); val c = Canvas(m); val e = max(W.toFloat() / x.width, H.toFloat() / x.height); c.scale(1f, -1f); c.translate(0f, -H.toFloat()); val l = x.width * e; val t = x.height * e; c.drawBitmap(x, null, RectF((W - l) / 2, (H - t) * .35f, (W + l) / 2, (H - t) * .35f + t), Paint(Paint.FILTER_BITMAP_FLAG)); return m }
    init { Thread({ var p: Placa? = null; try { val st = SurfaceTexture(0); st.setDefaultBufferSize(W, H); p = Placa(Surface(st), W, H, false); val ta = p.foto(vira(a)); val tb = p.foto(vira(b))
        for (i in Trocas.LISTA.indices) { if (fim || i == 0) continue; val q = (0 until N).map { p.amostra(i, ta, tb, (it + .5) / N).let { x -> val y = x.copy(Bitmap.Config.RGB_565, false) ?: x; y } }; tela.post { if (!fim) cada(i, q) } } } catch (_: Throwable) {} finally { try { p?.solta() } catch (_: Throwable) {} } }, "provas").apply { priority = Thread.MIN_PRIORITY; start() } }
    fun para() { fim = true }
    companion object { const val W = 108; const val H = 136; const val N = 11 }
}
/** quadradinho que passa a amostra sem parar: um respiro no clipe que sai, a transição, um respiro no que entra */
@SuppressLint("ViewConstructor")
class CromoVivo(c: Context, private val nome: String, var on: Boolean, oque: String = "Transição") : View(c) {
    var fotos: List<Bitmap> = emptyList(); set(v) { field = v; invalidate() }
    private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true }; private val vazio = nome == "Nenhuma" && oque == "Transição"
    init { contentDescription = "$oque $nome" }
    override fun onMeasure(a: Int, m: Int) { val w = MeasureSpec.getSize(a); setMeasuredDimension(w, (w * 1.02f + 31 * dp).toInt()) }
    override fun onDraw(cv: Canvas) { val w = width.toFloat(); val h = height - 31 * dp; val r = 11 * dp; val c = Path(); c.addRoundRect(RectF(0f, 0f, w, h), r, r, Path.Direction.CW); cv.save(); cv.clipPath(c); p.style = Paint.Style.FILL; p.color = 0xFF17181A.toInt(); cv.drawRect(0f, 0f, w, h, p)
        if (fotos.isNotEmpty()) { val n = fotos.size; val k = ((Novo.relogio() / 1_000_000L) % 1900L) / 1900f; val i = ((k - .2f) / .55f * n).toInt().coerceIn(0, n - 1); val b = fotos[i]; val e = max(w / b.width, h / b.height); val x = (w - b.width * e) / 2; val y = (h - b.height * e) / 2; cv.drawBitmap(b, null, RectF(x, y, x + b.width * e, y + b.height * e), p) }
        cv.restore(); if (vazio) Tracos.faz(cv, p, Tracos.TROCA, w / 2, h / 2, 26 * dp, 0xFF5A5E66.toInt(), 1.8f * dp)
        p.style = Paint.Style.STROKE; p.strokeWidth = (if (on) 3 else 1) * dp; p.color = if (on) LARANJA else 0x33FFFFFF; val m = p.strokeWidth / 2; cv.drawRoundRect(m, m, w - m, h - m, r, r, p); p.style = Paint.Style.FILL; p.textAlign = Paint.Align.CENTER; p.textSize = 11 * dp; p.color = if (on) LARANJA2 else CLARO
        // nome em até duas linhas
        val ps = nome.split(' '); var l1 = nome; var l2 = ""; if (p.measureText(nome) > w) { var k = ps.size - 1; while (k > 1 && p.measureText(ps.take(k).joinToString(" ")) > w) k--; l1 = ps.take(k).joinToString(" "); l2 = ps.drop(k).joinToString(" ") }; cv.drawText(l1, w / 2, h + 13 * dp, p); if (l2.isNotEmpty()) cv.drawText(l2, w / 2, h + 25 * dp, p)
        if (fotos.size > 1) postInvalidateDelayed(66) }
}
