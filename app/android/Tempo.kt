package br.proedit

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.*
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import proedit.core.*
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Quadrinhos dos vídeos para a linha do tempo, tirados no fundo e guardados na memória. */
object Miniaturas {
    private const val ALT = 132; private val feitas = object : LinkedHashMap<String, Bitmap>(64, .75f, true) { override fun removeEldestEntry(e: MutableMap.MutableEntry<String, Bitmap>?) = size > 260 }
    private val pedidas = HashSet<String>(); private val fila = Executors.newSingleThreadExecutor(); private var aberto: MediaMetadataRetriever? = null; private var qual = ""; private val tela = android.os.Handler(android.os.Looper.getMainLooper()); var aoChegar: (() -> Unit)? = null
    fun pega(c: Context, p: Peca, s: Double): Bitmap? { if (p.fonte.startsWith("som:")) return null; val t = if (p.tipo == Tipo.FOTO) 0 else max(0, s.toInt()); val k = "$t ${p.fonte}"; feitas[k]?.let { return it }; if (pedidas.size > 40 || !pedidas.add(k)) return null; val a = c.applicationContext; val foto = p.tipo == Tipo.FOTO; val f = p.fonte
        fila.execute { val b = try { if (foto) BitmapFactory.decodeFile(Uri.parse(f).path, BitmapFactory.Options().apply { inSampleSize = 4 }) else { if (qual != f) { aberto?.release(); aberto = null; qual = ""; aberto = MediaMetadataRetriever().also { it.setDataSource(a, Uri.parse(f)) }; qual = f }; aberto?.getFrameAtTime(t * 1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC) } } catch (_: Throwable) { null }
            val m = b?.let { val e = ALT.toFloat() / it.height; Bitmap.createScaledBitmap(it, max(1, (it.width * e).toInt()), ALT, true) }; tela.post { pedidas.remove(k); if (m != null) feitas[k] = m; aoChegar?.invoke() } }
        return null }
}

/** A linha do tempo do modo manual. O ponteiro fica parado no meio e o filme corre por baixo dele.
 *  Cada camada mora numa linha: quem está mais em cima na tela cobre quem está embaixo. Segurar uma peça tira ela do lugar. */
@SuppressLint("ViewConstructor")
class Regua(c: Context, private val f: Filme) : View(c) {
    var agora = 0.0; set(v) { field = v; invalidate() }
    var sel = -1; set(v) { if (v != field) { field = v; mostraSel = true }; invalidate() }
    /** várias escolhidas ao mesmo tempo */
    val varias = LinkedHashSet<Int>(); var modoVarias = false; set(v) { field = v; varias.clear(); invalidate() }
    var aoAndar: ((Double) -> Unit)? = null; var aoEscolher: ((Int) -> Unit)? = null; var aoEmenda: ((Int) -> Unit)? = null; var aoMais: (() -> Unit)? = null; var aoSom: (() -> Unit)? = null; var aoVarias: (() -> Unit)? = null; var aoAbrir: ((Int) -> Unit)? = null; var aoPousar: ((Int) -> Unit)? = null; var aoErro: ((Throwable) -> Unit)? = null
    /** fase 0 = começou a mexer numa peça, 1 = mexendo, 2 = soltou */
    var aoMexer: ((Int) -> Unit)? = null
    private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true }; private val letra = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    private var pps = 58 * dp; private var sobe = 0f; private var alt = 0f; private var acima = 0f; private var mexeuAltura = false; private var mostraSel = false
    private class Faixa(val p: Peca, val y0: Float, val y1: Float); private class Lin(val som: Boolean, val pista: Int, val y0: Float, val y1: Float)
    private val faixas = ArrayList<Faixa>(); private val linhas = ArrayList<Lin>(); private var ym0 = 0f; private var ym1 = 0f; private var ys0 = 0f; private val emendas = ArrayList<Pair<Int, Float>>()
    private fun x(t: Double) = (width / 2 + (t - agora) * pps).toFloat()
    private fun t(x: Float) = agora + (x - width / 2) / pps

    /** de cima para baixo: as linhas de imagem e texto, a faixa principal e as linhas de som */
    private fun arruma() { faixas.clear(); linhas.clear(); val e = 5 * dp; var y = 26 * dp - sobe
        for (k in f.linhasDeCima downTo 1) { val ps = f.camadas.filter { it.tipo != Tipo.SOM && it.pista == k }; val h = if (ps.any { it.imagem }) 40 * dp else 27 * dp; linhas += Lin(false, k, y, y + h); for (q in ps) faixas += Faixa(q, y, y + h); y += h + e }
        y += 3 * dp; ym0 = y; ym1 = y + 56 * dp; temV = f.principal.any { f.somJunto(it) }; yv1 = if (temV) ym1 + 36 * dp else ym1; y = yv1 + (if (temV) 6 else 9) * dp; ys0 = y
        for (k in 1..f.linhasDeSom) { val h = 34 * dp; linhas += Lin(true, k, y, y + h); for (q in f.camadas) if (q.tipo == Tipo.SOM && q.pista == k) faixas += Faixa(q, y, y + h); y += h + e }
        if (f.linhasDeSom == 0) y += 34 * dp; alt = y + sobe + 26 * dp }
    override fun onDraw(cv: Canvas) {
        if (width == 0) return; arruma(); val lim = max(0f, alt - height); val emCima = ym0 + sobe; if (leva == null) { val s = if (!mexeuAltura && (acima == 0f || (sel == -1 && !modoVarias))) (yv1 + sobe + 48 * dp - height).coerceIn(0f, lim) else if (acima > 0 && emCima != acima) (sobe + emCima - acima).coerceIn(0f, lim) else sobe; if (s != sobe) { sobe = s; arruma() }; acima = emCima }
        if (mostraSel && leva == null) { mostraSel = false; caixaDe(sel)?.let { z -> val d = if (z[1] < 24 * dp) z[1] - 24 * dp else if (z[3] > height - 6 * dp) z[3] - height + 6 * dp else 0f; if (d != 0f) { sobe = (sobe + d).coerceIn(0f, lim); arruma() } } }
        if (sobe > lim) { sobe = lim; arruma() }; val w = width.toFloat(); val total = f.total; val lv = leva
        // tempo
        p.typeface = letra; p.textSize = 10.5f * dp; p.textAlign = Paint.Align.CENTER; val passo = doubleArrayOf(.5, 1.0, 2.0, 5.0, 10.0, 30.0, 60.0).first { it * pps > 54 * dp || it == 60.0 }; var q = max(0.0, Math.floor(t(0f) / passo) * passo)
        p.style = Paint.Style.FILL; while (q <= t(w) + passo && q <= total + 60) { p.color = FRACO; cv.drawText(if (passo < 1) "%d:%04.1f".format((q / 60).toInt(), q % 60) else "%d:%02d".format((q / 60).toInt(), (q % 60).toInt()), x(q), 13 * dp, p); p.color = FIO; cv.drawCircle(x(q + passo / 2), 9.5f * dp, 1.2f * dp, p); q += passo }
        cv.save(); cv.clipRect(0f, 19 * dp, w, height.toFloat()); val a0 = x(0.0); val zt = max(x(total), a0 + 1)
        // cada linha tem seu trilho, para dar para ver onde soltar
        p.color = 0x0DFFFFFF; for (l in linhas) cv.drawRoundRect(max(a0, -9 * dp), l.y0, min(max(zt, w), w + 9 * dp), l.y1, 8 * dp, 8 * dp, p); p.color = 0x16FFFFFF; cv.drawRoundRect(a0, ym0, zt, ym1, 9 * dp, 9 * dp, p)
        if (f.principal.isNotEmpty() && f.linhasDeSom == 0) { p.color = 0x12FFFFFF; val a = max(a0, 8 * dp); cv.drawRoundRect(a, ys0, max(a + 150 * dp, min(x(total), w - 8 * dp)), ys0 + 34 * dp, 9 * dp, 9 * dp, p); Tracos.faz(cv, p, Tracos.MUSICA, a + 19 * dp, ys0 + 17 * dp, 15 * dp, FRACO, 1.4f * dp); p.style = Paint.Style.FILL; p.textAlign = Paint.Align.LEFT; p.textSize = 13 * dp; p.color = FRACO; cv.drawText("Colocar som", a + 34 * dp, ys0 + 21.5f * dp, p) }
        for (i in f.principal.indices) clipe(cv, f.principal[i], x(f.inicio(f.principal[i])), ym0, ym1, true)
        somDoVideo(cv)
        for (z in faixas) if (z.p.id != sel) peca(cv, z)
        if (lv != null) { p.style = Paint.Style.FILL; p.color = 0xB3151618.toInt(); for (id in lv.ids) caixaDe(id)?.let { cv.drawRoundRect(it[0], it[1], it[2], it[3], 9 * dp, 9 * dp, p) } } else divisorias(cv, w)
        faixas.firstOrNull { it.p.id == sel }?.let { if (lv == null) peca(cv, it) }; if (lv == null && !modoVarias) caixaDe(sel)?.let { alcas(cv, it) }
        if (modoVarias && lv == null) for (id in varias) caixaDe(id)?.let { k -> p.style = Paint.Style.FILL; p.color = 0x33EE7514; cv.drawRoundRect(k[0], k[1], k[2], k[3], 9 * dp, 9 * dp, p); p.style = Paint.Style.STROKE; p.strokeWidth = 2.4f * dp; p.color = LARANJA; cv.drawRoundRect(k[0], k[1], k[2], k[3], 9 * dp, 9 * dp, p); p.style = Paint.Style.FILL; val cx = min(k[2], w) - 12 * dp; val cy = k[1] + 12 * dp; if (k[2] - k[0] > 24 * dp) { cv.drawCircle(cx, cy, 8 * dp, p); Tracos.faz(cv, p, Tracos.OK, cx, cy, 11 * dp, -1, 1.8f * dp); p.style = Paint.Style.FILL } }
        // mais clipes, sempre depois do último
        val xm = if (f.principal.isEmpty()) w / 2 else x(total) + (if (f.principal.lastOrNull()?.id == sel) 42 else 28) * dp; val ymm = (ym0 + ym1) / 2; if (lv == null && !modoVarias) { p.style = Paint.Style.FILL; p.color = -1; p.shader = LinearGradient(0f, ymm - 17 * dp, 0f, ymm + 17 * dp, 0xFFFF8F2E.toInt(), 0xFFDD6209.toInt(), Shader.TileMode.CLAMP); cv.drawRoundRect(xm - 17 * dp, ymm - 17 * dp, xm + 17 * dp, ymm + 17 * dp, 11 * dp, 11 * dp, p); p.shader = null; Tracos.faz(cv, p, Tracos.MAIS, xm, ymm, 17 * dp, -1, 2.2f * dp) }; mais = xm; p.style = Paint.Style.FILL
        if (lv != null) voando(cv, lv, w); corrente(cv)
        cv.restore()
        // ponteiro
        val m = w / 2; p.style = Paint.Style.FILL; p.color = LARANJA2; cv.drawRoundRect(m - 1.1f * dp, 16 * dp, m + 1.1f * dp, height.toFloat(), dp, dp, p); val k = Path(); k.moveTo(m, 10 * dp); k.lineTo(m + 6.5f * dp, 16.5f * dp); k.lineTo(m, 23 * dp); k.lineTo(m - 6.5f * dp, 16.5f * dp); k.close(); p.color = LARANJA; cv.drawPath(k, p)
        if (gruda >= 0) { p.color = 0xFFFFE0C2.toInt(); cv.drawRect(x(gruda) - .6f * dp, 19 * dp, x(gruda) + .6f * dp, height.toFloat(), p) }
        if (lim > 0) { p.color = 0x33FFFFFF; val h = height - 24 * dp; val g = h * height / alt; val y = 22 * dp + (h - g) * sobe / lim; cv.drawRoundRect(w - 4 * dp, y, w - 1.5f * dp, y + g, dp, dp, p) } }
    /** linha de som do vídeo, logo embaixo dele: mesmo corte, mesmo tempo, porque é a mesma peça */
    private var temV = false; private var yv1 = 0f; var aoVincular: (() -> Unit)? = null
    private fun somDoVideo(cv: Canvas) { if (!temV) return; val y0 = ym1 + 4 * dp; for (q in f.principal) { if (!f.somJunto(q)) continue; val a = x(f.inicio(q)); val b = a + (q.dur * pps).toFloat(); if (b < 0 || a > width) continue; cv.save(); cv.clipRect(a, y0, b, yv1); p.style = Paint.Style.FILL; p.color = -1; p.shader = LinearGradient(a, y0, a, yv1, 0xFF2B2118.toInt(), 0xFF46301C.toInt(), Shader.TileMode.CLAMP); cv.drawRoundRect(a + dp, y0, b - dp, yv1, 8 * dp, 8 * dp, p); p.shader = null; onda(cv, q, a, b, y0 + 3 * dp, yv1 - 2 * dp, LARANJA); if (q.id == sel || q.id in varias) { p.style = Paint.Style.STROKE; p.strokeWidth = 2 * dp; p.color = LARANJA; cv.drawRoundRect(a + dp, y0 + dp, b - dp, yv1 - dp, 8 * dp, 8 * dp, p); p.style = Paint.Style.FILL }; cv.restore() } }
    /** corrente presa na beira: liga e desliga o vínculo entre som e imagem */
    private fun corrente(cv: Canvas) { if (!temCorrente()) return; val on = f.principal.none { f.solto(it) }; val y = yc(); val cx = 21 * dp; p.style = Paint.Style.FILL; p.color = if (on) LARANJA else 0xFF2A2C31.toInt(); cv.drawRoundRect(cx - 16 * dp, y - 15 * dp, cx + 16 * dp, y + 15 * dp, 9 * dp, 9 * dp, p); p.style = Paint.Style.STROKE; p.strokeWidth = dp; p.color = if (on) LARANJA2 else 0xFF6A6E75.toInt(); cv.drawRoundRect(cx - 16 * dp, y - 15 * dp, cx + 16 * dp, y + 15 * dp, 9 * dp, 9 * dp, p); Tracos.faz(cv, p, if (on) Tracos.VINCULO else Tracos.SOLTO, cx, y, 19 * dp, if (on) -1 else CLARO, 1.8f * dp); p.style = Paint.Style.FILL }
    private fun temCorrente() = leva == null && !modoVarias && yc() in 30 * dp..height - 12 * dp && f.principal.any { f.somJunto(it) || f.sonsDe(it).isNotEmpty() }
    private fun yc() = if (temV) (ym1 + 4 * dp + yv1) / 2 else ys0 + 17 * dp
    private var mais = 0f; private val VAZIA = FloatArray(0)
    /** a pecinha clara em cima de cada corte: toque para escolher a transição. Laranja = já tem uma, e a faixa mostra quanto ela dura */
    private fun divisorias(cv: Canvas, w: Float) { emendas.clear(); if (modoVarias) return; for (i in 1 until f.principal.size) { val b = f.principal[i]; if (b.cauda) continue; val xx = x(f.inicio(b)); if (xx < -30 * dp || xx > w + 30 * dp || min(b.dur, f.principal[i - 1].dur) * pps < 17 * dp) continue; emendas += i to xx; val y = (ym0 + ym1) / 2; val on = b.trans > 0
            if (on) { val d = (f.duraTroca(i) / 2 * pps).toFloat(); p.style = Paint.Style.FILL; p.color = 0x59EE7514; cv.drawRect(xx - d, ym0, xx + d, ym1, p); p.color = LARANJA2; cv.drawRect(xx - d, ym0, xx - d + 1.4f * dp, ym1, p); cv.drawRect(xx + d - 1.4f * dp, ym0, xx + d, ym1, p) }
            val r = 12.5f * dp; p.style = Paint.Style.FILL; p.color = 0x59000000; cv.drawRoundRect(xx - r - dp, y - r - dp, xx + r + dp, y + r + 2 * dp, 7 * dp, 7 * dp, p); p.color = if (on) LARANJA else 0xFFF4F2EF.toInt(); cv.drawRoundRect(xx - r, y - r, xx + r, y + r, 6.5f * dp, 6.5f * dp, p)
            if (on) Tracos.faz(cv, p, Tracos.TROCA, xx, y, 16 * dp, -1, 1.7f * dp) else { p.color = 0xFF1B1C1F.toInt(); cv.drawRoundRect(xx - 1.2f * dp, y - 6 * dp, xx + 1.2f * dp, y + 6 * dp, dp, dp, p) }; p.style = Paint.Style.FILL } }
    private fun clipe(cv: Canvas, q: Peca, a: Float, y0: Float, y1: Float, principal: Boolean) {
        val b = a + (q.dur * pps).toFloat(); if (b < 0 || a > width) return; val r = 9 * dp; val g = if (principal) 1 * dp else 0f; cv.save(); val c = Path(); c.addRoundRect(RectF(a + g, y0, b - g, y1), r, r, Path.Direction.CW); cv.clipPath(c); p.style = Paint.Style.FILL; p.color = if (q.tipo == Tipo.VAZIO) 0xFF101113.toInt() else 0xFF2A2C30.toInt(); cv.drawRect(a, y0, b, y1, p); if (q.tipo == Tipo.VAZIO) { p.color = 0x14FFFFFF; p.strokeWidth = 2 * dp; var x = max(a, -20 * dp); x -= (x - a) % (12 * dp); while (x < min(b + y1 - y0, width + y1 - y0)) { cv.drawLine(x, y1, x + (y1 - y0) * .6f, y0, p); x += 12 * dp }; cv.restore(); return }
        val h = y1 - y0; val m = f.meios[q.fonte]; val prop = if (m != null && m.h > 0) m.w.toFloat() / m.h else .5625f; val l = (h * prop).coerceIn(h * .5f, h * 1.8f); var i = max(0, ((-a) / l).toInt()); while (a + i * l < min(b, width.toFloat())) { val x0 = a + i * l; val bm = f.rosto(q, q.noArquivo(((i * l + l / 2) / pps.toDouble()).coerceIn(0.0, q.dur)))?.let { (z, t) -> Miniaturas.pega(context, z, t) }; if (bm != null) cv.drawBitmap(bm, null, RectF(x0, y0, x0 + l + 1, y1), p); i++ }
        if (!principal && q.video && !q.mudo) { p.color = 0x73000000; val yb = y1 - 13 * dp; cv.drawRect(a, yb, b, y1, p); onda(cv, q, a, b, yb, y1 - 1.5f * dp, 0xE6FFFFFF.toInt()) }
        val marcas = listOfNotNull(if (q.recorta) "só na de baixo" else null, if (q.gente == 1) "só a pessoa" else if (q.gente == 2) "só o fundo" else null, if (q.tipo == Tipo.COMPOSTO) q.texto else null, if (abs(q.vel - 1) > .01) "%.1fx".format(q.vel) else null, if (q.filtro > 0) Cor.FILTROS[q.filtro].nome else null, if (q.fx > 0) Efeito.LISTA[q.fx].first else null, if (q.mudo) "sem som" else null)
        if (marcas.isNotEmpty() && b - a > 44 * dp) { p.textAlign = Paint.Align.LEFT; p.textSize = 10 * dp; val s = marcas.joinToString(" · "); val xs = max(a, 0f) + 7 * dp; p.color = 0x99000000.toInt(); cv.drawRoundRect(xs - 3 * dp, y0 + 4 * dp, xs + p.measureText(s) + 4 * dp, y0 + 18 * dp, 5 * dp, 5 * dp, p); p.color = -1; cv.drawText(s, xs, y0 + 14.5f * dp, p) }
        // composto: uma peça só, com a borda dupla de quem guarda coisas dentro
        if (q.tipo == Tipo.COMPOSTO) { p.color = LARANJA; cv.drawRect(a, y0, b, y0 + 3 * dp, p) }
        cv.restore(); pontos(cv, q, a, (y0 + y1) / 2)
        if (q.tipo == Tipo.COMPOSTO && q.id == sel && !modoVarias && leva == null) abrir(max(a, 0f), min(b, width.toFloat()), y0, y1)?.let { k -> p.style = Paint.Style.FILL; p.color = LARANJA; cv.drawRoundRect(k[0], k[1], k[2], k[3], 9 * dp, 9 * dp, p); p.color = -1; p.textAlign = Paint.Align.CENTER; p.textSize = 13 * dp; cv.drawText("Abrir", (k[0] + k[2]) / 2, (k[1] + k[3]) / 2 + 4.6f * dp, p) } }
    /** onde fica o botão Abrir em cima do composto escolhido */
    private fun abrir(a: Float, b: Float, y0: Float, y1: Float): FloatArray? { if (b - a < 78 * dp) return null; val m = (a + b) / 2; val y = (y0 + y1) / 2 + 3 * dp; return floatArrayOf(m - 32 * dp, y - 14 * dp, m + 32 * dp, y + 14 * dp) }
    private fun pontos(cv: Canvas, q: Peca, a: Float, y: Float) { for (k in q.instantes) { val x = a + (k * pps).toFloat(); val r = 5 * dp; val c = Path(); c.moveTo(x, y - r); c.lineTo(x + r, y); c.lineTo(x, y + r); c.lineTo(x - r, y); c.close(); p.style = Paint.Style.FILL; p.color = LARANJA2; cv.drawPath(c, p); p.style = Paint.Style.STROKE; p.strokeWidth = dp; p.color = 0xFF20120A.toInt(); cv.drawPath(c, p); p.style = Paint.Style.FILL } }
    private fun onda(cv: Canvas, q: Peca, a: Float, b: Float, y0: Float, y1: Float, cor: Int) { val comp = f.miolo(q) != null; val o0 = Discoteca.ondas[q.fonte] ?: if (comp) VAZIA else return; var o = o0; p.color = cor; val passo = 3 * dp; var i = max(0, ((-a) / passo).toInt()); while (a + i * passo < min(b, width.toFloat())) { var t0 = q.noArquivo(i * passo / pps.toDouble()); var t1 = q.noArquivo((i + 1) * passo / pps.toDouble()); var m = 0f; if (comp) { val r = f.rosto(q, t0); o = r?.let { Discoteca.ondas[it.first.fonte] } ?: VAZIA; if (r != null) { t0 = r.second; t1 = t0 + passo / pps } }; for (k in (t0 * 50).toInt()..max((t0 * 50).toInt(), (t1 * 50).toInt() - 1)) if (k in o.indices) m = max(m, o[k]); val h = max(1.2f * dp, (y1 - y0) * min(1f, Math.pow(m.toDouble(), .6).toFloat() * 1.1f * min(1.4, q.volume).toFloat())); val x = a + i * passo; cv.drawRect(x, y1 - h, x + 1.8f * dp, y1, p); i++ } }
    private fun peca(cv: Canvas, z: Faixa) { val q = z.p; val a = x(q.ini); val b = a + (q.dur * pps).toFloat(); if (b < 0 || a > width) return; val r = 8 * dp
        if (q.imagem) { clipe(cv, q, a, z.y0, z.y1, false); return }; cv.save(); cv.clipRect(a, z.y0, b, z.y1); p.style = Paint.Style.FILL; p.color = -1
        val (c1, c2) = when { q.tipo == Tipo.SOM -> 0xFF3A2413.toInt() to 0xFF553113.toInt(); q.legenda -> 0xFF33363C.toInt() to 0xFF3D4047.toInt(); q.tipo == Tipo.AJUSTE -> 0xFF35304A.toInt() to 0xFF544A78.toInt(); else -> 0xFF8A430C.toInt() to 0xFFB65A12.toInt() }; p.shader = LinearGradient(a, z.y0, a, z.y1, c1, c2, Shader.TileMode.CLAMP); cv.drawRoundRect(a + .5f * dp, z.y0, b - .5f * dp, z.y1, r, r, p); p.shader = null
        if (q.tipo == Tipo.SOM) onda(cv, q, a, b, z.y0 + 14 * dp, z.y1 - 2 * dp, LARANJA)
        val nome = when (q.tipo) { Tipo.SOM -> q.texto.ifEmpty { "Som" }; Tipo.TEXTO -> q.texto.replace('\n', ' '); Tipo.FIGURA -> if (q.texto.startsWith("mg:")) "Motion: " + Cartela.ler(q.texto.drop(3)).forte.replace('\n', ' ') else if (Objeto.eh(q.texto)) "3D: " + Objetos.de(Objeto.ler(q.texto).id).nome else if (q.texto.startsWith("f:")) "Forma" else q.texto; Tipo.AJUSTE -> "Camada de ajuste" + (if (q.filtro > 0) " · " + Cor.FILTROS[q.filtro].nome else ""); else -> "Desenho" }
        p.textAlign = Paint.Align.LEFT; p.textSize = (if (q.tipo == Tipo.SOM) 10 else 12) * dp; p.color = CLARO; if (q.recorta) { Tracos.faz(cv, p, Tracos.PRENDE, max(a, 0f) + 15 * dp, (z.y0 + z.y1) / 2, 15 * dp, LARANJA2, 1.5f * dp); p.style = Paint.Style.FILL; p.color = CLARO; p.textAlign = Paint.Align.LEFT }; cv.drawText(nome, max(a, 0f) + (if (q.recorta) 26 else 8) * dp, if (q.tipo == Tipo.SOM) z.y0 + 11.5f * dp else (z.y0 + z.y1) / 2 + 4.2f * dp, p); cv.restore(); pontos(cv, q, a, z.y1 - 6 * dp) }
    private fun caixaDe(id: Int): FloatArray? { val q = f.acha(id) ?: return null; val a = x(f.inicio(q)); val b = a + (q.dur * pps).toFloat(); val z = faixas.firstOrNull { it.p.id == id }; return if (z != null) floatArrayOf(a, z.y0, b, z.y1) else floatArrayOf(a, ym0, b, ym1) }
    private fun alcas(cv: Canvas, k: FloatArray) { val g = 13 * dp; p.style = Paint.Style.STROKE; p.strokeWidth = 2.4f * dp; p.color = LARANJA; cv.drawRoundRect(k[0], k[1], k[2], k[3], 9 * dp, 9 * dp, p); p.style = Paint.Style.FILL
        for (l in 0..1) { val a = if (l == 0) k[0] - g else k[2]; p.color = LARANJA; cv.drawRoundRect(a, k[1], a + g, k[3], 6 * dp, 6 * dp, p); p.color = -1; val m = a + g / 2; val y = (k[1] + k[3]) / 2; val h = min(8 * dp, (k[3] - k[1]) * .28f); cv.drawRoundRect(m - 1.1f * dp, y - h, m + 1.1f * dp, y + h, dp, dp, p) }
        val q = f.acha(sel) ?: return; val s = "%.1f s".format(q.dur); p.textSize = 10.5f * dp; p.textAlign = Paint.Align.LEFT; val w = p.measureText(s); if (k[2] - k[0] > w + 14 * dp) { val xs = min(k[2], width.toFloat()) - w - 7 * dp; p.color = 0xB3000000.toInt(); cv.drawRoundRect(xs - 4 * dp, k[1] + 4 * dp, xs + w + 4 * dp, k[1] + 18 * dp, 5 * dp, 5 * dp, p); p.color = LARANJA2; cv.drawText(s, xs, k[1] + 14.5f * dp, p) } }

    // ---------- levar peças ----------
    /** tirada do lugar com o dedo. dx, dy = quanto andou; alvo decide onde cai */
    private class Leva(val ids: Set<Int>, val ancora: Peca, val ini: Double, val pega: Double) { var x = 0f; var y = 0f; var t = ini; var pista = 0; var nova = false; var indice = -1; var saiu = false }
    private var leva: Leva? = null; private var ladoCorre = 0
    private fun tira(id: Int, x: Float, y: Float): Boolean { val q = f.acha(id) ?: return false; val ids = if (modoVarias && id in varias) varias.toSet() else setOf(id); leva = Leva(ids, q, f.inicio(q), t(x) - f.inicio(q)).also { it.x = x; it.y = y; it.pista = if (f.ehPrincipal(id)) 0 else q.pista }; performHapticFeedback(0); aoMexer?.invoke(0); alvo(x, y); return true }
    private fun alvo(x: Float, y: Float) { val l = leva ?: return; val antes = l.pista * 2 + (if (l.nova) 1 else 0) + l.indice * 1000; l.x = x; l.y = y; val q = l.ancora; val som = q.tipo == Tipo.SOM; val pri = f.ehPrincipal(q.id); l.indice = -1; l.nova = false; val g = 6 * dp; var n = max(0.0, t(x) - l.pega)
        val ls = linhas.filter { it.som == som }
        if (!som && q.imagem && y > ym0 - (if (pri && !l.saiu) 12 else 2) * dp) { l.pista = 0; gruda = -1.0; val tt = t(x); var b = 0.0; var d = 1e9; val fim = f.principal.count { !it.cauda }; for (i in 0..fim) { if (abs(b - tt) < d) { d = abs(b - tt); l.indice = i }; if (i < fim) b += f.principal[i].dur } }
        else { l.saiu = true; if (som) { val z = ls.firstOrNull { y >= it.y0 + g && y <= it.y1 - g }; if (z != null) l.pista = z.pista else { l.nova = true; l.pista = ls.count { y > (it.y0 + it.y1) / 2 } + 1 } }
            else { val z = ls.firstOrNull { y >= it.y0 + g && y <= it.y1 - g }; if (z != null) l.pista = z.pista else { l.nova = true; l.pista = ls.count { y < (it.y0 + it.y1) / 2 } + 1 }; if (q.legenda) { l.nova = false; l.pista = q.pista } else f.camadas.filter { it.legenda }.minOfOrNull { it.pista }?.let { m -> if (l.pista >= m) { l.pista = m; l.nova = true } } }
            val a = perto(n, l.ids); if (gruda >= 0) n = a else { val b = perto(n + q.dur, l.ids); if (gruda >= 0) n = max(0.0, b - q.dur) } }
        l.t = n; if (antes != l.pista * 2 + (if (l.nova) 1 else 0) + l.indice * 1000) performHapticFeedback(4); ladoCorre = if (x < 34 * dp) -1 else if (x > width - 34 * dp) 1 else 0; invalidate() }
    /** perto da borda a linha do tempo anda sozinha */
    private val empurra = object : Runnable { override fun run() { val l = leva ?: return; if (ladoCorre != 0) { vaiPara(agora + ladoCorre * 5 * dp / pps); alvo(l.x, l.y) }; val alto = l.y < 30 * dp && sobe > 0; val baixo = l.y > height - 14 * dp && sobe < alt - height; if (alto || baixo) { sobe = (sobe + (if (alto) -4 else 4) * dp).coerceIn(0f, max(0f, alt - height)); mexeuAltura = true; arruma(); alvo(l.x, l.y) }; postOnAnimation(this) } }
    private fun voando(cv: Canvas, l: Leva, w: Float) { val q = l.ancora; val dt = l.t - l.ini; if (l.pista == 0) { val b = f.principal.take(l.indice).sumOf { it.dur }; p.color = LARANJA2; cv.drawRoundRect(x(b) - 2 * dp, ym0 - 5 * dp, x(b) + 2 * dp, ym1 + 5 * dp, 2 * dp, 2 * dp, p) }
        val som = q.tipo == Tipo.SOM; val z = linhas.firstOrNull { it.som == som && it.pista == l.pista }
        if (l.pista > 0 && l.nova) { val ls = linhas.filter { it.som == som }; val y = if (som) (ls.firstOrNull { it.pista == l.pista }?.y0?.minus(2.5f * dp) ?: ls.lastOrNull()?.y1?.plus(3 * dp) ?: (ys0 + 2 * dp)) else (ls.firstOrNull { it.pista == l.pista - 1 }?.y0?.minus(2.5f * dp) ?: (ym0 - 4 * dp)); p.color = LARANJA2; cv.drawRoundRect(0f, y - 1.2f * dp, w, y + 1.2f * dp, dp, dp, p); p.textSize = 10.5f * dp; p.textAlign = Paint.Align.LEFT; val s = "nova linha"; val lw = p.measureText(s); cv.drawRoundRect(8 * dp, y - 8 * dp, 20 * dp + lw, y + 8 * dp, 8 * dp, 8 * dp, p); p.color = 0xFF20120A.toInt(); cv.drawText(s, 14 * dp, y + 3.7f * dp, p) } else if (z != null) { p.color = 0x26FFA04D; cv.drawRoundRect(0f, z.y0, w, z.y1, 8 * dp, 8 * dp, p) }
        // a peça vai junto com o dedo; as outras escolhidas acompanham
        for (id in l.ids) { val o = f.acha(id) ?: continue; val k = caixaDe(id) ?: continue; val h = min(k[3] - k[1], 44 * dp); val a = x(f.inicio(o) + dt); val base = l.y - h / 2 + (if (id == q.id) 0f else (k[1] - (caixaDe(q.id)?.get(1) ?: k[1]))); val y = if (id == q.id && z != null && !l.nova) z.y0 else base; if (o.imagem || o.tipo == Tipo.VAZIO) clipe(cv, o, a, y, y + h, false) else { val i0 = o.ini; o.ini = i0 + dt; peca(cv, Faixa(o, y, y + h)); o.ini = i0 }; p.style = Paint.Style.STROKE; p.strokeWidth = 2 * dp; p.color = LARANJA2; cv.drawRoundRect(a, y, a + (o.dur * pps).toFloat(), y + h, 9 * dp, 9 * dp, p); p.style = Paint.Style.FILL } }
    private fun solta() { val l = leva ?: return; leva = null; ladoCorre = 0; val q = l.ancora; val pri = f.ehPrincipal(q.id); val dosClipes = l.ids.filter { f.ehPrincipal(it) }.toSet(); val dasCamadas = l.ids - dosClipes; val dt = l.t - l.ini
        try {
        if (l.pista == 0) { if (pri) f.reordena(dosClipes, l.indice) else f.desce(dasCamadas, l.indice) }
        else if (pri) { val outras = f.camadas.firstOrNull { it.id in dasCamadas }; val oi = outras?.ini ?: 0.0; f.levanta(dosClipes, q.id, l.t, l.pista, l.nova); if (outras != null) f.move(dasCamadas, outras.id, oi + dt, outras.pista, false) }
        else if (abs(dt) > 1e-6 || l.nova || l.pista != q.pista) { val so = l.nova && f.camadas.none { it.id !in l.ids && (it.tipo == Tipo.SOM) == (q.tipo == Tipo.SOM) && it.pista == q.pista } && l.pista in q.pista..q.pista + 1; f.move(dasCamadas, q.id, l.t, if (so) q.pista else l.pista, l.nova && !so) }
        } catch (x: Throwable) { aoErro?.invoke(x); return }
        mexeuAltura = false; mostraSel = true; aoMexer?.invoke(2); if (!modoVarias) aoPousar?.invoke(q.id) }

    // ---------- dedo ----------
    private var x0 = 0f; private var y0 = 0f; private var t0 = 0.0; private var arrasta = 0   // 0 nada, 1 correndo, 2 levando peças, 3 aparando, 4 pinça, 5 lista para cima e para baixo
    private var foto = ""; private var lado = 0; private var ini0 = 0.0; private var dist0 = 1f; private var pps0 = 1f; private var gruda = -1.0; private var vt: VelocityTracker? = null; private var solto = 0f; private var ultNs = 0L; private var alvoSegura = -1; private var ultToque = 0L; private var ultId = -1
    private fun pegaPeca() { if (tira(alvoSegura, x0, y0)) { arrasta = 2; postOnAnimation(empurra) } }
    private val segura = Runnable { if (arrasta == 0 && alvoSegura >= 0) pegaPeca() }
    private fun quem(x: Float, y: Float): Int { faixas.lastOrNull { y >= it.y0 - 2 * dp && y <= it.y1 + 2 * dp && x >= x(it.p.ini) && x <= x(it.p.ini + it.p.dur) }?.let { return it.p.id }; if (y in ym0..yv1 && t(x) >= 0 && t(x) < f.total) return f.principal[f.em(t(x))].let { if (it.cauda) -1 else it.id }; return -1 }
    private fun perto(t: Double, fora: Set<Int>): Double { var m = t; var d = 9.0 * dp / pps; fun ve(z: Double) { if (abs(z - t) < d) { d = abs(z - t); m = z } }; ve(agora); ve(0.0); var b = 0.0; for (q in f.principal) { b += q.dur; if (!q.cauda) ve(b) }; for (q in f.camadas) if (q.id !in fora) { ve(q.ini); ve(q.ini + q.dur) }; val g = if (m != t) m else -1.0; if (g != gruda && g >= 0) performHapticFeedback(4); gruda = g; return m }
    private val corre = object : Runnable { override fun run() { if (abs(solto) < 40 * dp) { solto = 0f; return }; val n = Novo.relogio(); val dt = min(.05f, (n - ultNs) / 1e9f); ultNs = n; vaiPara(agora - solto * dt / pps); solto *= Math.pow(.04, dt.toDouble()).toFloat(); if (agora <= 0 || agora >= f.total) solto = 0f; postOnAnimation(this) } }
    private fun vaiPara(t: Double) { agora = t.coerceIn(0.0, f.total); aoAndar?.invoke(agora) }
    fun para() { solto = 0f }
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val sl = 7 * dp
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { parent.requestDisallowInterceptTouchEvent(true); solto = 0f; x0 = e.x; y0 = e.y; t0 = agora; arrasta = 0; vt = VelocityTracker.obtain(); vt?.addMovement(e); if (!modoVarias) caixaDe(sel)?.let { k -> if (y0 in k[1] - 8 * dp..k[3] + 8 * dp) { val a = x0 - (k[0] - 6 * dp); val b = x0 - (k[2] + 6 * dp); if (min(abs(a), abs(b)) < 20 * dp) { lado = if (abs(a) < abs(b)) 0 else 1; arrasta = 3; val q = f.acha(sel)!!; ini0 = if (lado == 0) f.inicio(q) else f.fim(q); foto = f.daqui(); aoMexer?.invoke(0) } } }
                if (arrasta == 0) { alvoSegura = quem(x0, y0); postDelayed(segura, 330) } }
            MotionEvent.ACTION_POINTER_DOWN -> if (arrasta in 0..1 && e.pointerCount == 2) { removeCallbacks(segura); arrasta = 4; dist0 = max(20f, abs(e.getX(0) - e.getX(1))); pps0 = pps }
            MotionEvent.ACTION_MOVE -> { vt?.addMovement(e); val dx = e.x - x0; val dy = e.y - y0
                if (arrasta == 0 && (abs(dx) > sl || abs(dy) > sl)) { removeCallbacks(segura); if (modoVarias && alvoSegura in varias) pegaPeca() else { arrasta = if (abs(dy) > abs(dx) * 1.3f && alt > height) 5 else 1; if (arrasta == 1) aoAndar?.invoke(agora) } }
                when (arrasta) { 1 -> vaiPara(t0 - dx / pps); 5 -> { mexeuAltura = true; sobe = (sobe - (e.y - y0)).coerceIn(0f, max(0f, alt - height)); y0 = e.y; invalidate() }
                    4 -> if (e.pointerCount >= 2) { pps = (pps0 * max(20f, abs(e.getX(0) - e.getX(1))) / dist0).coerceIn(6 * dp, 420 * dp); invalidate() }
                    2 -> alvo(e.x, e.y)
                    3 -> { val alvo = ini0 + dx / pps; f.voltar(foto); f.apara(sel, lado, if (lado == 0 && f.ehPrincipal(sel)) alvo else perto(alvo, setOf(sel))); aoMexer?.invoke(1); invalidate() } } }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { removeCallbacks(segura); val a = arrasta; arrasta = 0; gruda = -1.0
                if (a == 2) { removeCallbacks(empurra); if (e.actionMasked == MotionEvent.ACTION_CANCEL) { leva = null; aoMexer?.invoke(2) } else solta() } else if (a == 3) aoMexer?.invoke(2) else if (a == 1) { vt?.computeCurrentVelocity(1000); solto = vt?.xVelocity ?: 0f; ultNs = Novo.relogio(); postOnAnimation(corre) } else if (a == 0 && e.actionMasked == MotionEvent.ACTION_UP) toque(e.x, e.y); vt?.recycle(); vt = null; invalidate() }
        }
        return true }
    private fun toque(x: Float, y: Float) { if (temCorrente() && x < 42 * dp && abs(y - yc()) < 20 * dp) { performHapticFeedback(4); aoVincular?.invoke(); return }; if (!modoVarias && y in ym0 - 4 * dp..ym1 + 4 * dp && abs(x - mais) < 22 * dp) { aoMais?.invoke(); return }
        if (!modoVarias) f.acha(sel)?.takeIf { it.tipo == Tipo.COMPOSTO }?.let { s -> caixaDe(sel)?.let { k -> abrir(max(k[0], 0f), min(k[2], width.toFloat()), k[1], k[3])?.let { b -> if (x in b[0]..b[2] && y in b[1] - 6 * dp..b[3] + 6 * dp) { aoAbrir?.invoke(s.id); return } } } }
        if (y in ym0..ym1) emendas.minByOrNull { abs(it.second - x) }?.let { if (abs(it.second - x) < 16 * dp) { aoEmenda?.invoke(it.first); return } }
        val q = quem(x, y); if (modoVarias) { if (q >= 0) { if (!varias.remove(q)) varias += q; performHapticFeedback(4); aoVarias?.invoke(); invalidate() }; return }
        if (q < 0 && y in ys0..ys0 + 36 * dp && f.principal.isNotEmpty() && f.linhasDeSom == 0) { aoSom?.invoke(); return }
        val n = Novo.relogio() / 1_000_000; if (q >= 0 && q == ultId && n - ultToque < 500 && f.miolo(f.acha(q)!!) != null) { ultId = -1; aoAbrir?.invoke(q); return }; ultToque = n; ultId = q; aoEscolher?.invoke(if (q == sel && f.acha(q)?.tipo != Tipo.COMPOSTO) -1 else q) }
}

/** O que fica por cima do vídeo: a caixa da peça escolhida, o recorte e o lápis. */
@SuppressLint("ViewConstructor")
class Vitrine(c: Context, private val f: Filme) : View(c) {
    enum class Modo { NORMAL, DESENHO, CORTE, COR }
    var modo = Modo.NORMAL; set(v) { field = v; invalidate() }
    var sel = -1; set(v) { field = v; invalidate() }
    /** ids de várias peças escolhidas: arrastar leva todas */
    var varias: Set<Int> = emptySet(); set(v) { field = v; invalidate() }
    private var poses: Map<Int, Pose> = emptyMap()
    var agora: () -> Double = { 0.0 }; var aoTocar: ((Int) -> Unit)? = null; var aoVazio: (() -> Unit)? = null; var aoMexer: ((Int) -> Unit)? = null; var aoEditar: ((Int) -> Unit)? = null; var aoCor: ((Float, Float) -> Unit)? = null
    /** desenho em andamento */
    val tracos = ArrayList<FloatArray>(); var corLapis = LARANJA; var grossura = .014f; var aoRiscar: (() -> Unit)? = null; private var risco = ArrayList<Float>(); var guia = false; set(v) { field = v; invalidate() }
    /** proporção travada no corte (0 = livre), largura sobre altura na tela */
    var prop = 0.0; private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG); private var med: Cima? = null; private val linhas = BooleanArray(2)
    private fun medidor(): Cima { val m = med; val h = max(2, 270 * height / max(1, width)); if (m != null && m.h == h) return m; m?.solta(); return Cima(context, 270, h).also { med = it } }
    /** meia largura e meia altura da peça em pixels desta vista, já com a escala; mais o deslocamento do centro */
    private fun caixa(q: Peca, z: Pose): FloatArray = caixa1(q, z).also { it[0] = it[0] * q.estica.toFloat(); it[2] = it[2] * q.estica.toFloat(); if (q.tipo == Tipo.TEXTO || q.tipo == Tipo.FIGURA) { val g = 7 * dp; it[0] -= g; it[1] -= g; it[2] += g; it[3] += g } }
    private fun caixa1(q: Peca, z: Pose): FloatArray { if (q.tipo == Tipo.AJUSTE) { val x = (width * z.esc / 2).toFloat(); val y = (height * z.esc / 2).toFloat(); return floatArrayOf(-x, -y, x, y) }; if (q.imagem) { val m = f.meios[q.fonte] ?: return floatArrayOf(-50f, -50f, 50f, 50f); val (a, b) = Medida.tamanho(q, m.w, m.h, width, height, q.cheio); val x = (a * z.esc / 2).toFloat(); val y = (b * z.esc / 2).toFloat(); return floatArrayOf(-x, -y, x, y) }; val k = medidor().caixa(q); val e = z.esc.toFloat(); return floatArrayOf(k[0] * width * e, k[1] * height * e, k[2] * width * e, k[3] * height * e) }
    private fun visivel(q: Peca): Double { val u = agora() - f.inicio(q); return if (u >= -1e-6 && u <= q.dur + 1e-6) u.coerceIn(0.0, q.dur) else -1.0 }
    override fun onDraw(cv: Canvas) { val w = width.toFloat(); val h = height.toFloat(); if (w == 0f) return
        if (guia) tela(cv, w, h)
        if (modo == Modo.DESENHO) { for (t in tracos) Cima.risco(cv, p, t, width, height); if (risco.size >= 4) Cima.risco(cv, p, risco.toFloatArray(), width, height); return }
        for (id in varias) f.acha(id)?.let { q -> val u = visivel(q); if (u >= 0 && q.tipo != Tipo.SOM && q.tipo != Tipo.VAZIO) { val z = q.base(u); val k = caixa(q, z); cv.save(); cv.translate((w * (.5 + z.x)).toFloat(), (h * (.5 + z.y)).toFloat()); cv.rotate(z.giro.toFloat()); p.style = Paint.Style.STROKE; p.strokeWidth = 1.8f * dp; p.color = LARANJA; cv.drawRoundRect(k[0] + dp, k[1] + dp, k[2] - dp, k[3] - dp, 5 * dp, 5 * dp, p); cv.restore(); p.style = Paint.Style.FILL } }
        val q = f.acha(sel) ?: return; if (modo == Modo.CORTE) { corte(cv, q); return }; if (modo == Modo.COR || q.tipo == Tipo.SOM || q.tipo == Tipo.VAZIO) return; val u = visivel(q); if (u < 0) return; val z = q.base(u); val k = caixa(q, z)
        p.style = Paint.Style.FILL; p.color = LARANJA; if (linhas[0]) cv.drawRect(w / 2 - dp / 2, 0f, w / 2 + dp / 2, h, p); if (linhas[1]) cv.drawRect(0f, h / 2 - dp / 2, w, h / 2 + dp / 2, p)
        cv.save(); cv.translate((w * (.5 + z.x)).toFloat(), (h * (.5 + z.y)).toFloat()); cv.rotate(z.giro.toFloat()); val g = 1.8f * dp; p.style = Paint.Style.STROKE; p.strokeWidth = g; val inteira = q.imagem && k[2] >= w / 2 - 2; val m = if (inteira) g / 2 else 0f; cv.drawRoundRect(k[0] + m, k[1] + m, k[2] - m, k[3] - m, 5 * dp, 5 * dp, p); p.style = Paint.Style.FILL; cv.restore()
        for (a in alcas(q, z)) { val x = a[1]; val y = a[2]; val on = alca == a[0].toInt(); p.style = Paint.Style.FILL; p.color = 0x55000000; cv.drawCircle(x, y + dp, 8.5f * dp, p)
            if (a[0] < 4) { p.color = -1; cv.drawCircle(x, y, (if (on) 9.5f else 7.5f) * dp, p); p.color = LARANJA; cv.drawCircle(x, y, (if (on) 6.5f else 5f) * dp, p) }
            else if (a[0] < 8) { cv.save(); cv.translate(x, y); cv.rotate(z.giro.toFloat() + if (a[0] < 6) 0f else 90f); p.color = -1; cv.drawRoundRect(-3.4f * dp, -9 * dp, 3.4f * dp, 9 * dp, 3.4f * dp, 3.4f * dp, p); p.color = LARANJA; cv.drawRoundRect(-1.6f * dp, -6.5f * dp, 1.6f * dp, 6.5f * dp, 1.6f * dp, 1.6f * dp, p); cv.restore() }
            else { p.color = if (on) LARANJA else 0xFF1B1C1F.toInt(); cv.drawCircle(x, y, 11 * dp, p); p.style = Paint.Style.STROKE; p.strokeWidth = 1.4f * dp; p.color = LARANJA; cv.drawCircle(x, y, 11 * dp, p); Tracos.faz(cv, p, Tracos.REFAZ, x, y, 13 * dp, -1, 1.6f * dp); p.style = Paint.Style.FILL } } }
    /** as alças da peça escolhida, já na tela: 0 a 3 os cantos (aumentam), 4 e 5 os lados, 6 e 7 em cima e embaixo (esticam), 8 gira. Peça maior que o vídeo: a alça fica presa na beira para dar para pegar */
    private fun alcas(q: Peca, z: Pose): List<FloatArray> { val k = caixa(q, z); val a = Math.toRadians(z.giro); val co = Math.cos(a); val se = Math.sin(a); val cx = width * (.5 + z.x); val cy = height * (.5 + z.y); val m = 13 * dp; val r = ArrayList<FloatArray>()
        fun poe(n: Int, x: Float, y: Float) { r += floatArrayOf(n.toFloat(), (cx + x * co - y * se).toFloat().coerceIn(m, max(m, width - m)), (cy + x * se + y * co).toFloat().coerceIn(m, max(m, height - m))) }
        poe(0, k[0], k[1]); poe(1, k[2], k[1]); poe(2, k[0], k[3]); poe(3, k[2], k[3]); val mx = (k[0] + k[2]) / 2; val my = (k[1] + k[3]) / 2; val estica = q.solta && q.tipo != Tipo.AJUSTE || q.tipo == Tipo.FOTO && !f.ehPrincipal(q.id)
        if (estica) { val o = if (k[3] - k[1] > 54 * dp) 0f else 17 * dp; poe(4, k[0] - o, my); poe(5, k[2] + o, my) }; if (estica && k[2] - k[0] > 54 * dp && k[3] - k[1] > 54 * dp) { poe(6, mx, k[1]); poe(7, mx, k[3]) }; val b = cy + mx * se + (k[3] + 27 * dp) * co; if (b < height - m) poe(8, mx, k[3] + 27 * dp) else poe(8, mx, if (k[1] + cy - 27 * dp > m) k[1] - 27 * dp else (height - cy - 34 * dp).toFloat()); return r }
    /** qual alça está debaixo do dedo. Numa peça pequena o miolo continua servindo para arrastar */
    private fun qualAlca(q: Peca, z: Pose, x: Float, y: Float): Int { val k = caixa(q, z); val a = Math.toRadians(-z.giro); val dx = x - width * (.5 + z.x); val dy = y - height * (.5 + z.y); val rx = dx * Math.cos(a) - dy * Math.sin(a); val ry = dx * Math.sin(a) + dy * Math.cos(a); val hx = (k[2] - k[0]) / 2; val hy = (k[3] - k[1]) / 2; val meio = abs(rx - (k[0] + k[2]) / 2) < hx * .45 && abs(ry - (k[1] + k[3]) / 2) < hy * .45
        var melhor = -1; var d = 1e9f; for (h in alcas(q, z)) { val e = Math.hypot((x - h[1]).toDouble(), (y - h[2]).toDouble()).toFloat(); val lim = (if (h[0] < 4) 25 else if (h[0] < 8) 17 else 21) * dp; if (e < lim && e < d && !(meio && h[0] < 8)) { d = e; melhor = h[0].toInt() } }; return melhor }
    private var alca = -1; private var est0 = 1.0; private var lx0 = 1.0; private var ly0 = 1.0
    private fun puxaAlca(q: Peca, x: Float, y: Float) { val cx = width * (.5 + pose.x); val cy = height * (.5 + pose.y); val dx = x - cx; val dy = y - cy; var s = pose.esc; var g = pose.giro
        if (alca < 4) { s = (pose.esc * Math.hypot(dx, dy) / max(8f * dp, d0)).coerceIn(.05, 12.0); if (q.imagem || q.tipo == Tipo.AJUSTE) { if (abs(s - 1) < .025) s = 1.0 } }
        else if (alca < 8) { val a = Math.toRadians(-pose.giro); val rx = dx * Math.cos(a) - dy * Math.sin(a); val ry = dx * Math.sin(a) + dy * Math.cos(a); if (alca < 6) q.estica = (est0 * max(.02, rx / lx0)).coerceIn(.2, 5.0) else { val k = (max(.02, ry / ly0)).coerceIn(.2 / est0.coerceAtLeast(.2), 8.0); s = (pose.esc * k).coerceIn(.05, 12.0); q.estica = (est0 * pose.esc / s).coerceIn(.2, 5.0) }; if (abs(q.estica - 1) < .03) q.estica = 1.0 }
        else { g = pose.giro + Math.toDegrees(Math.atan2(dy, dx)) - g0; while (g > 180) g -= 360; while (g < -180) g += 360; val r = Math.round(g / 45) * 45.0; if (abs(g - r) < 3) { if (g != r && ultG != r) performHapticFeedback(4); ultG = r; g = r } else ultG = 999.0 }
        q.posiciona(max(0.0, visivel(q)), pose.x, pose.y, s, g, pose.opac); aoMexer?.invoke(1); invalidate() }
    private var ultG = 999.0
    private fun corte(cv: Canvas, q: Peca) { val r = area(q); val a = r[0]; val b = r[1]; val lw = r[2] - r[0]; val lh = r[3] - r[1]; val l = a + (q.cE * lw).toFloat(); val t = b + (q.cC * lh).toFloat(); val d = r[2] - (q.cD * lw).toFloat(); val e = r[3] - (q.cB * lh).toFloat(); p.style = Paint.Style.FILL; p.color = 0xA6000000.toInt(); cv.drawRect(a, b, r[2], t, p); cv.drawRect(a, e, r[2], r[3], p); cv.drawRect(a, t, l, e, p); cv.drawRect(d, t, r[2], e, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = dp; p.color = 0x66FFFFFF; for (i in 1..2) { cv.drawRect(l + (d - l) * i / 3, t, l + (d - l) * i / 3, e, p); cv.drawRect(l, t + (e - t) * i / 3, d, t + (e - t) * i / 3, p) }; p.color = LARANJA; p.strokeWidth = 2 * dp; cv.drawRect(l, t, d, e, p); p.strokeWidth = 4 * dp; val c = 14 * dp
        for (i in 0..3) { val x = if (i % 2 == 0) l else d; val y = if (i < 2) t else e; val sx = if (i % 2 == 0) c else -c; val sy = if (i < 2) c else -c; val k = Path(); k.moveTo(x + sx, y); k.lineTo(x, y); k.lineTo(x, y + sy); cv.drawPath(k, p) }; p.style = Paint.Style.FILL }
    /** onde o vídeo inteiro aparece durante o corte */
    private fun area(q: Peca): FloatArray { val m = f.meios[q.fonte] ?: return floatArrayOf(0f, 0f, 1f, 1f); val e = min(width.toFloat() / m.w, height.toFloat() / m.h) * .92f; val a = m.w * e / 2; val b = m.h * e / 2; return floatArrayOf(width / 2f - a, height / 2f - b, width / 2f + a, height / 2f + b) }
    private fun tela(cv: Canvas, w: Float, h: Float) { val u = w / 100; p.style = Paint.Style.FILL; p.shader = LinearGradient(0f, h * .78f, 0f, h, 0, 0xA6000000.toInt(), Shader.TileMode.CLAMP); p.color = -1; cv.drawRect(0f, h * .78f, w, h, p); p.shader = null; val x = 92 * u; val c = 0xE6FFFFFF.toInt(); Tracos.faz(cv, p, Tracos.ESTRELA, x, h * .60f, 8 * u, c, u); Tracos.faz(cv, p, Tracos.VICIO, x, h * .67f, 8 * u, c, u); Tracos.faz(cv, p, Tracos.PASSAGEM, x, h * .74f, 8 * u, c, u); p.style = Paint.Style.FILL; for (k in -1..1) cv.drawCircle(x + k * 2.6f * u, h * .81f, .8f * u, p); cv.drawCircle(8 * u, h * .885f, 3.6f * u, p); p.textAlign = Paint.Align.LEFT; p.textSize = 4 * u; cv.drawText("seu_perfil", 14 * u, h * .892f, p); p.textSize = 3.6f * u; cv.drawText("Título do seu vídeo aqui… mais", 4.5f * u, h * .93f, p) }

    private var x0 = 0f; private var y0 = 0f; private var mexendo = false; private var alvo = -1; private var pose = Pose(0.0, 0.0, 1.0, 0.0, 1.0); private var d0 = 1f; private var g0 = 0.0; private var dois = false; private var quina = 0; private var c0 = DoubleArray(4); private var ultimo = 0L; private var ultAlvo = -1
    private fun acerta(x: Float, y: Float): Int { val ps = f.camadas.filter { it.tipo != Tipo.SOM && it.tipo != Tipo.AJUSTE }.sortedByDescending { it.pista }; val s = ps.firstOrNull { it.id == sel }; for (q in listOfNotNull(s) + ps) { val u = visivel(q); if (u < 0) continue; val z = q.base(u); val k = caixa(q, z); val a = Math.toRadians(-z.giro); val dx = x - width * (.5 + z.x); val dy = y - height * (.5 + z.y); val rx = dx * Math.cos(a) - dy * Math.sin(a); val ry = dx * Math.sin(a) + dy * Math.cos(a); val m = 10 * dp; if (rx > k[0] - m && rx < k[2] + m && ry > k[1] - m && ry < k[3] + m) return q.id }; return -1 }
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean { when (modo) { Modo.DESENHO -> return desenha(e); Modo.CORTE -> return corta(e); Modo.COR -> { if (e.actionMasked == MotionEvent.ACTION_UP) aoCor?.invoke(e.x / width, e.y / height); return true }; else -> {} }
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { x0 = e.x; y0 = e.y; mexendo = false; dois = false; alca = -1; val s = f.acha(sel)
                if (varias.isEmpty() && s != null && s.tipo != Tipo.SOM && s.tipo != Tipo.VAZIO && visivel(s) >= 0) { val z = s.base(visivel(s)); alca = qualAlca(s, z, x0, y0); if (alca >= 0) { alvo = sel; pose = z; est0 = s.estica; val dx = x0 - width * (.5 + z.x); val dy = y0 - height * (.5 + z.y); d0 = Math.hypot(dx, dy).toFloat(); g0 = Math.toDegrees(Math.atan2(dy, dx)); val a = Math.toRadians(-z.giro); fun longe(v: Double) = if (abs(v) < 6 * dp) (if (v < 0) -6.0 else 6.0) * dp else v
            lx0 = longe(dx * Math.cos(a) - dy * Math.sin(a)); ly0 = longe(dx * Math.sin(a) + dy * Math.cos(a)); ultG = z.giro; parent.requestDisallowInterceptTouchEvent(true); invalidate(); return true } }
                val h = acerta(x0, y0); alvo = if (varias.isNotEmpty()) varias.firstOrNull { i -> f.acha(i)?.let { it.tipo != Tipo.SOM && it.tipo != Tipo.VAZIO && visivel(it) >= 0 } == true } ?: -1 else if (h >= 0) h else if (s != null && s.tipo != Tipo.SOM && s.tipo != Tipo.VAZIO && visivel(s) >= 0) sel else -1; f.acha(alvo)?.let { pose = it.base(max(0.0, visivel(it))) } }
            MotionEvent.ACTION_POINTER_DOWN -> if (e.pointerCount == 2 && alvo >= 0) { alca = -1; comeca(); dois = true; d0 = max(20f, dist(e)); g0 = ang(e); x0 = (e.getX(0) + e.getX(1)) / 2; y0 = (e.getY(0) + e.getY(1)) / 2; f.acha(alvo)?.let { pose = it.base(max(0.0, visivel(it))) } }
            MotionEvent.ACTION_MOVE -> { val q = f.acha(alvo) ?: return true; if (alca >= 0) { if (!mexendo && abs(e.x - x0) + abs(e.y - y0) > 3 * dp) comeca(); if (mexendo) puxaAlca(q, e.x, e.y); return true }; val mx = if (e.pointerCount > 1) (e.getX(0) + e.getX(1)) / 2 else e.x; val my = if (e.pointerCount > 1) (e.getY(0) + e.getY(1)) / 2 else e.y; if (!mexendo && abs(mx - x0) + abs(my - y0) > 9 * dp) comeca(); if (!mexendo || dois && e.pointerCount < 2) return true
                var x = pose.x + (mx - x0) / width; var y = pose.y + (my - y0) / height; var g = pose.giro; var s = pose.esc; if (dois) { s = (pose.esc * dist(e) / d0).coerceIn(.05, 12.0); g = pose.giro + ang(e) - g0; val r = Math.round(g / 90) * 90.0; if (abs(g - r) < 4) g = r; if (q.imagem && abs(s - 1) < .03) s = 1.0 }
                val a = abs(x) < .014; val b = abs(y) < .010; if (a) x = 0.0; if (b) y = 0.0; if (a && !linhas[0] || b && !linhas[1]) performHapticFeedback(4); linhas[0] = a; linhas[1] = b; if (varias.isNotEmpty()) { val ex = x - pose.x; val ey = y - pose.y; for ((i, z) in poses) f.acha(i)?.let { o -> o.posiciona(max(0.0, visivel(o)), z.x + ex, z.y + ey, z.esc, z.giro, z.opac) } } else q.posiciona(max(0.0, visivel(q)), x, y, s, g, pose.opac); aoMexer?.invoke(1); invalidate() }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { linhas[0] = false; linhas[1] = false; val tinha = alca; alca = -1; if (tinha >= 0 && !mexendo) { invalidate(); return true }; if (mexendo) { mexendo = false; aoMexer?.invoke(2) } else if (e.actionMasked == MotionEvent.ACTION_UP) { val h = acerta(e.x, e.y); val n = Novo.relogio() / 1_000_000; if (h >= 0 && h == ultAlvo && n - ultimo < 420) aoEditar?.invoke(h) else if (h >= 0) aoTocar?.invoke(h) else aoVazio?.invoke(); ultimo = n; ultAlvo = h }; invalidate() }
        }
        return true }
    private fun comeca() { if (!mexendo) { mexendo = true; poses = varias.mapNotNull { i -> f.acha(i)?.takeIf { it.tipo != Tipo.SOM && it.tipo != Tipo.VAZIO && visivel(it) >= 0 }?.let { i to it.base(visivel(it)) } }.toMap(); if (varias.isEmpty() && alvo != sel) aoTocar?.invoke(alvo); aoMexer?.invoke(0) } }
    private fun dist(e: MotionEvent) = Math.hypot((e.getX(0) - e.getX(1)).toDouble(), (e.getY(0) - e.getY(1)).toDouble()).toFloat()
    private fun ang(e: MotionEvent) = Math.toDegrees(Math.atan2((e.getY(1) - e.getY(0)).toDouble(), (e.getX(1) - e.getX(0)).toDouble()))
    private fun desenha(e: MotionEvent): Boolean { val x = e.x / width; val y = e.y / height; when (e.actionMasked) { MotionEvent.ACTION_DOWN -> risco = arrayListOf((corLapis and 0xFFFFFF).toFloat(), grossura, x, y)
        MotionEvent.ACTION_MOVE -> { val n = risco.size; if (n >= 4 && abs(x - risco[n - 2]) + abs(y - risco[n - 1]) > .006f) { risco.add(x); risco.add(y) } }
        MotionEvent.ACTION_UP -> { if (risco.size >= 4) tracos += risco.toFloatArray(); risco = ArrayList(); aoRiscar?.invoke() } }; invalidate(); return true }
    private fun corta(e: MotionEvent): Boolean { val q = f.acha(sel) ?: return true; val r = area(q); val lw = r[2] - r[0]; val lh = r[3] - r[1]
        when (e.actionMasked) { MotionEvent.ACTION_DOWN -> { x0 = e.x; y0 = e.y; c0 = doubleArrayOf(q.cE, q.cC, q.cD, q.cB); val l = r[0] + q.cE * lw; val t = r[1] + q.cC * lh; val d = r[2] - q.cD * lw; val b = r[3] - q.cB * lh; val m = 28 * dp; quina = 0; if (abs(x0 - l) < m) quina = quina or 1; if (abs(x0 - d) < m && abs(x0 - d) < abs(x0 - l)) quina = 4; if (abs(y0 - t) < m) quina = quina or 2 else if (abs(y0 - b) < m) quina = quina or 8; if (quina == 0) quina = 16; aoMexer?.invoke(0) }
            MotionEvent.ACTION_MOVE -> { val dx = (e.x - x0) / lw.toDouble(); val dy = (e.y - y0) / lh.toDouble(); val c = c0.clone(); val mn = .08; if (quina == 16) { val a = dx.coerceIn(-c0[0], c0[2]); val b = dy.coerceIn(-c0[1], c0[3]); c[0] += a; c[2] -= a; c[1] += b; c[3] -= b } else { if (quina and 1 != 0) c[0] = (c0[0] + dx).coerceIn(0.0, 1 - c0[2] - mn); if (quina and 4 != 0) c[2] = (c0[2] - dx).coerceIn(0.0, 1 - c0[0] - mn); if (quina and 2 != 0) c[1] = (c0[1] + dy).coerceIn(0.0, 1 - c0[3] - mn); if (quina and 8 != 0) c[3] = (c0[3] - dy).coerceIn(0.0, 1 - c0[1] - mn)
                    if (prop > 0) { val w = (1 - c[0] - c[2]) * lw; val h = min(w / prop, lh.toDouble()) / lh; if (quina and 2 != 0) c[1] = (1 - c[3] - h).coerceAtLeast(0.0) else c[3] = (1 - c[1] - h).coerceAtLeast(0.0); val h2 = (1 - c[1] - c[3]) * lh; val w2 = h2 * prop / lw; if (quina and 1 != 0) c[0] = (1 - c[2] - w2).coerceAtLeast(0.0) else c[2] = (1 - c[0] - w2).coerceAtLeast(0.0) } }
                q.cE = c[0]; q.cC = c[1]; q.cD = c[2]; q.cB = c[3]; aoMexer?.invoke(1); invalidate() }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> aoMexer?.invoke(2) }; return true }
    /** encaixa o corte numa proporção, no meio */
    fun encaixa(q: Peca, r: Double) { prop = r; val m = f.meios[q.fonte] ?: return; if (r <= 0) { invalidate(); return }; val a = m.w.toDouble() / m.h; if (a > r) { val s = (1 - r / a) / 2; q.cE = s; q.cD = s; q.cC = 0.0; q.cB = 0.0 } else { val s = (1 - a / r) / 2; q.cC = s; q.cB = s; q.cE = 0.0; q.cD = 0.0 }; invalidate() }
}

/** guarda a proporção da tela do projeto e põe o vídeo e a vitrine no mesmo lugar */
@SuppressLint("ViewConstructor")
class Moldura(c: Context, private val f: Filme, vararg v: View) : android.view.ViewGroup(c) {
    private val dp = resources.displayMetrics.density
    init { v.forEach { addView(it); it.outlineProvider = object : android.view.ViewOutlineProvider() { override fun getOutline(v: View, o: Outline) = o.setRoundRect(0, 0, v.width, v.height, 12 * dp) }; it.clipToOutline = true } }
    private fun cabe(w: Int, h: Int): Pair<Int, Int> { val (a, b) = f.tela; if (w <= 0 || h <= 0) return 0 to 0; val e = min(w.toFloat() / a, h.toFloat() / b); return (a * e).toInt() / 2 * 2 to (b * e).toInt() / 2 * 2 }
    override fun onMeasure(a: Int, b: Int) { setMeasuredDimension(MeasureSpec.getSize(a), MeasureSpec.getSize(b)); val (w, h) = cabe(measuredWidth - (16 * dp).toInt(), measuredHeight - (4 * dp).toInt()); for (i in 0 until childCount) getChildAt(i).measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY)) }
    override fun onLayout(m: Boolean, l: Int, t: Int, r: Int, b: Int) { for (i in 0 until childCount) { val v = getChildAt(i); val x = (r - l - v.measuredWidth) / 2; val y = (b - t - v.measuredHeight) / 2; v.layout(x, y, x + v.measuredWidth, y + v.measuredHeight) } }
}
