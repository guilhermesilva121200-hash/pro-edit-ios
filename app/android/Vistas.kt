package br.proedit

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.MotionEvent
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import proedit.core.*
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// as cores do Pro Edit
const val FUNDO = 0xFF151618.toInt(); const val PAINEL = 0xFF232528.toInt(); const val BOTAO = 0xFF2D3034.toInt(); const val FIO = 0xFF3B3E43.toInt()
const val CLARO = 0xFFF1F1F4.toInt(); const val FRACO = 0xFFA4A8AE.toInt(); const val LARANJA = 0xFFEE7514.toInt(); const val LARANJA2 = 0xFFFFA04D.toInt(); const val VERMELHO = 0xFFFF7A7A.toInt()

/** "Pro Edit" e "by Guilherme Erhardt" com a logo e as letras góticas */
@SuppressLint("ViewConstructor")
class Letreiro(c: Context, private val partes: List<Triple<String, Fo, Int>>, private val tam: Float, private val meio: Boolean = false) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val dp = resources.displayMetrics.density; private val T = tam * dp
    private fun larg(): Float { var w = T * 1.62f; for ((s, f, _) in partes) { p.typeface = Pintor.letra(context, f); p.textSize = T * (if (f == Fo.GO) 0.92f else 1f); w += p.measureText(s) }; return w }
    override fun onMeasure(a: Int, b: Int) { val w = larg().toInt() + 2; setMeasuredDimension(if (MeasureSpec.getMode(a) == MeasureSpec.EXACTLY) MeasureSpec.getSize(a) else w, (T * 1.7f).toInt()) }
    override fun onDraw(cv: Canvas) {
        var x = if (meio) (width - larg()) / 2 else 0f; val b = logo(context); val h = T * 1.45f; val w = h * b.width / b.height; p.isFilterBitmap = true
        cv.drawBitmap(b, null, android.graphics.RectF(x, (height - h) / 2, x + w, (height + h) / 2), p); x += T * 1.62f
        for ((s, f, k) in partes) { p.typeface = Pintor.letra(context, f); p.textSize = T * (if (f == Fo.GO) 0.92f else 1f); p.color = k; cv.drawText(s, x, height / 2f + T * 0.32f, p); x += p.measureText(s) }
    }
    companion object { private var b: android.graphics.Bitmap? = null; fun logo(c: Context) = b ?: c.assets.open("ge.png").use { android.graphics.BitmapFactory.decodeStream(it) }.also { b = it }
        fun marca(c: Context, t: Float) = Letreiro(c, listOf(Triple("P", Fo.GO, CLARO), Triple("ro ", Fo.SE, CLARO), Triple("E", Fo.GO, LARANJA), Triple("dit", Fo.SE, LARANJA)), t)
        fun assina(c: Context) = Letreiro(c, listOf(Triple("by ", Fo.SE, FRACO), Triple("G", Fo.GO, CLARO), Triple("uilherme ", Fo.SE, CLARO), Triple("E", Fo.GO, CLARO), Triple("rhardt", Fo.SE, CLARO)), 14f, true) }
}

/** Amostra de um modelo ou de um estilo de legenda, desenhada uma vez só */
@SuppressLint("ViewConstructor")
class Amostra(c: Context, private val e: Estilo, private val cor: Int, private val frase: String, private val f1: Int, private val f2: Int, private val prop: Float) : View(c) {
    companion object { private val feitas = object : LinkedHashMap<String, android.graphics.Bitmap>(64, .75f, true) { override fun removeEldestEntry(e: MutableMap.MutableEntry<String, android.graphics.Bitmap>?) = size > 110 } }
    private var b: android.graphics.Bitmap? = null; private val p = Paint(Paint.ANTI_ALIAS_FLAG); var escolhido = false; private val dp = resources.displayMetrics.density
    override fun onMeasure(a: Int, m: Int) { val w = MeasureSpec.getSize(a); setMeasuredDimension(w, (w * prop).toInt()) }
    override fun onDraw(cv: Canvas) {
        if (width == 0) return
        val chave = "${e.id} $cor $frase $width $height $f1"; val i = b ?: feitas[chave]?.also { b = it } ?: android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888).also { k -> b = k; feitas[chave] = k; val q = Canvas(k); val r = 12 * dp; p.color = -1; p.style = Paint.Style.FILL
            p.shader = android.graphics.LinearGradient(0f, 0f, 0f, height.toFloat(), f1, f2, android.graphics.Shader.TileMode.CLAMP); q.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), r, r, p); p.shader = null
            val cam = Camada(context, width, height); cam.faz(Cena.amostra(e, cor, frase, width, height, cam.pintor.mede)); if (cam.temNeg) q.drawBitmap(cam.neg, 0f, 0f, Negativo); q.drawBitmap(cam.bmp, 0f, 0f, null); cam.solta() }
        cv.drawBitmap(i, 0f, 0f, null)
        p.style = Paint.Style.STROKE; p.strokeWidth = if (escolhido) 3 * dp else dp; p.color = if (escolhido) LARANJA else 0x22FFFFFF; val m = p.strokeWidth / 2; cv.drawRoundRect(m, m, width - m, height - m, 12 * dp, 12 * dp, p); p.style = Paint.Style.FILL
    }
}

/** barra de tempo da prévia: tocar ou arrastar pula para o lugar */
class Linha(c: Context) : View(c) {
    var pos = 0.0; var total = 1.0; var aoMexer: ((Double, Boolean) -> Unit)? = null; private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val dp = resources.displayMetrics.density
    override fun onMeasure(a: Int, b: Int) { setMeasuredDimension(MeasureSpec.getSize(a), (40 * dp).toInt()) }
    override fun onDraw(cv: Canvas) { val m = 12 * dp; val y = height / 2f; val w = width - 2 * m; val x = m + w * (pos / total).coerceIn(0.0, 1.0).toFloat(); val e = 2.5f * dp
        p.color = FIO; cv.drawRoundRect(m, y - e, m + w, y + e, e, e, p); p.color = LARANJA; cv.drawRoundRect(m, y - e, x, y + e, e, e, p); p.color = CLARO; cv.drawCircle(x, y, 8 * dp, p) }
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean { val m = 12 * dp; val t = ((e.x - m) / (width - 2 * m)).coerceIn(0f, 1f) * total; if (e.actionMasked == MotionEvent.ACTION_DOWN) parent.requestDisallowInterceptTouchEvent(true); pos = t; invalidate(); aoMexer?.invoke(t, e.actionMasked == MotionEvent.ACTION_UP || e.actionMasked == MotionEvent.ACTION_CANCEL); return true }
}

/** Vídeo com as escolhas aplicadas, na proporção certa. São dois tocadores: enquanto um toca, o outro já espera parado no começo do próximo trecho.
 *  No corte eles trocam de lugar, então a prévia não trava e um trecho se dissolve no outro. Se o celular não aguentar dois, segue com um. */
@SuppressLint("ViewConstructor")
class Palco(c: Context, private val pr: Projeto) : ViewGroup(c) {
    private val dp = resources.displayMetrics.density
    private var vw = 9; private var vh = 16; private var k = 0; private var a = 0; private var dois = true; private var feita = -2; private var tinta1 = ""
    var tr: List<Trecho> = emptyList(); private var cena = Cena(pr); private val toques = Toques(); private var ouviu = -1.0; private var cam: Camada? = null
    var tocando = false; private set
    /** arrastar a legenda no vídeo: (andou x, andou y em fração do quadro, fase 0 começou, 1 andando, 2 soltou) */
    var aoArrastar: ((Double, Double, Int) -> Unit)? = null; var guia = false; set(v) { field = v; mostra() }
    var linhaMeio = false; private var tx = 0f; private var ty = 0f; private var puxa = false
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val f = aoArrastar ?: return super.onTouchEvent(e); val w = max(1, quadro.width); val h = max(1, quadro.height); val x = (e.x - tx).toDouble() / w; val y = (e.y - ty).toDouble() / h
        when (e.actionMasked) { MotionEvent.ACTION_DOWN -> { tx = e.x; ty = e.y; puxa = false }
            MotionEvent.ACTION_MOVE -> { if (!puxa && max(abs(e.x - tx), abs(e.y - ty)) > 8 * dp) { puxa = true; pausa(); f(0.0, 0.0, 0) }; if (puxa) f(x, y, 1) }
            MotionEvent.ACTION_UP -> if (puxa) { puxa = false; linhaMeio = false; f(x, y, 2); mostra() } else performClick(); MotionEvent.ACTION_CANCEL -> if (puxa) { puxa = false; linhaMeio = false; f(x, y, 2) } }
        return true
    }
    private fun tela(cv: Canvas, w: Float, h: Float) {   // onde ficam os botões e o texto do Reels: serve para a legenda não cair embaixo deles
        val u = w / 100; val q = tinta; q.style = Paint.Style.FILL; q.shader = android.graphics.LinearGradient(0f, h * .78f, 0f, h, 0, 0xA6000000.toInt(), android.graphics.Shader.TileMode.CLAMP); q.color = -1; cv.drawRect(0f, h * .78f, w, h, q); q.shader = null
        val x = 92 * u; val g = 1.0f * u; val c = 0xE6FFFFFF.toInt(); Tracos.faz(cv, q, Tracos.ESTRELA, x, h * .60f, 8 * u, c, g); Tracos.faz(cv, q, Tracos.VICIO, x, h * .67f, 8 * u, c, g); Tracos.faz(cv, q, Tracos.PASSAGEM, x, h * .74f, 8 * u, c, g); q.style = Paint.Style.FILL; for (k in -1..1) cv.drawCircle(x + k * 2.6f * u, h * .81f, .8f * u, q)
        cv.drawCircle(8 * u, h * .885f, 3.6f * u, q); q.typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL); q.textSize = 4 * u; cv.drawText("seu_perfil", 14 * u, h * .892f, q); q.textSize = 3.6f * u; cv.drawText("Título do seu vídeo aqui… mais", 4.5f * u, h * .93f, q); cv.drawText("Áudio original", 4.5f * u, h * .96f, q) }
    private val t9 = Novo.relogio(); var semPlay = false; private var quer = false; private var espera = false; private var ate = Double.MAX_VALUE; private var pos = 0.0; private var t0 = 0L; private var p0 = 0.0; private var some = -1L
    var aoAndar: (() -> Unit)? = null; var aoFalhar: ((String) -> Unit)? = null; private val tinta = Paint(Paint.ANTI_ALIAS_FLAG)

    private inner class Toca(val i: Int) : TextureView.SurfaceTextureListener {
        val tex = TextureView(context).also { it.surfaceTextureListener = this }; var mp: MediaPlayer? = null; var sup: Surface? = null; var pronto = false; var busca = false; var pend = -1.0; var em = -1.0
        fun vai(t: Double) { if (!pronto || busca) { pend = t; return }; busca = true; em = t; mp?.let { it.setVolume(0f, 0f); Novo.buscaExata(it, (t * 1000).toInt()) } }
        val parado get() = pronto && !busca && pend < 0
        fun pausa() { try { if (mp?.isPlaying == true) mp?.pause() } catch (_: IllegalStateException) {} }
        fun toca() { mp?.let { it.setVolume(1f, 1f); it.start() } }
        override fun onSurfaceTextureAvailable(s: SurfaceTexture, w: Int, h: Int) {
            if (i == 1 && !dois) return
            val u = Surface(s); sup = u; val m = MediaPlayer(); mp = m
            try {
                m.setDataSource(context, Uri.parse(pr.video)); m.setSurface(u)
                m.setOnVideoSizeChangedListener { _, x, y -> if (x > 0 && y > 0 && (vw != x || vh != y)) { vw = x; vh = y; requestLayout(); post { mostra() } } }
                m.setOnPreparedListener { pronto = true; abriu(this) }
                m.setOnSeekCompleteListener { busca = false; if (pend >= 0) { val p = pend; pend = -1.0; vai(p) } else chegou(this) }
                m.setOnErrorListener { _, x, y -> fecha(); if (i == 1 || a != i) { dois = false; if (espera) { espera = false; ativo.vai(pos) } } else { tocando = false; aoFalhar?.invoke("O celular não conseguiu tocar esse vídeo ($x/$y).") }; true }
                m.prepareAsync()
            } catch (e: Exception) { if (i == 1) dois = false else aoFalhar?.invoke("Não consegui abrir o vídeo. Ele foi apagado ou movido?") }
        }
        override fun onSurfaceTextureSizeChanged(s: SurfaceTexture, w: Int, h: Int) {}
        override fun onSurfaceTextureUpdated(s: SurfaceTexture) {}
        override fun onSurfaceTextureDestroyed(s: SurfaceTexture): Boolean { if (i == a) tocando = false; fecha(); return true }
        fun fecha() { pronto = false; busca = false; pend = -1.0; em = -1.0; mp?.release(); mp = null; sup?.release(); sup = null }
    }
    private val ts = arrayOf(Toca(0), Toca(1)); private val ativo get() = ts[a]; private val outro get() = ts[1 - a]

    /** etapa Estilo antes de montar: mostra uma legenda de exemplo em cima do vídeo */
    var exemplo = false; set(v) { field = v; feita = -2; leg.invalidate() }
    private val medeLado: (String, Fo, Float, Float) -> Float by lazy { Pintor(context).mede }
    private val leg = object : View(c) { override fun onDraw(cv: Canvas) {
        if (width == 0) return; if (exemplo && pr.cru) { val b = cam?.takeIf { it.w == width && it.h == height } ?: Camada(context, width, height).also { cam?.solta(); cam = it }; b.faz(pr.exemplo((Novo.relogio() - t9) / 1e9, width, height, b.pintor.mede)); if (b.temNeg) cv.drawBitmap(b.neg, 0f, 0f, Negativo); cv.drawBitmap(b.bmp, 0f, 0f, null); feita = -2; postInvalidateOnAnimation() }
        val t = cena.mapa.pronto(pos); if (cena.tr.any { pos >= it.ini - 0.05 && pos <= it.fim + 0.05 }) {
            val b = cam?.takeIf { it.w == width && it.h == height } ?: Camada(context, width, height).also { cam?.solta(); cam = it; feita = -2 }
            val ch = cena.chave(t); if (ch < 0 || ch != feita) { b.faz(cena.ops(t, width, height, b.pintor.mede)); feita = ch; cena.adiante(t, width, height, medeLado)?.let { Pintor.adianta(context, it.first, width, height, it.second) } }
            if (b.temNeg) cv.drawBitmap(b.neg, 0f, 0f, Negativo); cv.drawBitmap(b.bmp, 0f, 0f, null) }
        if (guia) tela(cv, width.toFloat(), height.toFloat()); if (linhaMeio) { tinta.style = Paint.Style.FILL; tinta.color = LARANJA; cv.drawRect(width / 2f - dp / 2, 0f, width / 2f + dp / 2, height.toFloat(), tinta) }
        if (!tocando && !quer && !semPlay && !puxa) { val canto = aoArrastar != null || exemplo && pr.cru; val r = if (canto) 17 * dp else min(34 * dp, width * .2f); val x = if (canto) r + 8 * dp else width / 2f; val y = if (canto) r + 8 * dp else height / 2f; tinta.style = Paint.Style.FILL; tinta.color = 0x99000000.toInt(); cv.drawCircle(x, y, r, tinta); tinta.color = LARANJA; val q = android.graphics.Path(); q.moveTo(x - r * .32f, y - r * .46f); q.lineTo(x + r * .52f, y); q.lineTo(x - r * .32f, y + r * .46f); q.close(); cv.drawPath(q, tinta) }
    } }
    private val quadro = android.widget.FrameLayout(c).apply { addView(ts[0].tex); addView(ts[1].tex); addView(leg) }

    init { addView(quadro); quadro.outlineProvider = object : android.view.ViewOutlineProvider() { override fun getOutline(v: View, o: android.graphics.Outline) = o.setRoundRect(0, 0, v.width, v.height, 14 * dp) }; quadro.clipToOutline = true; ts[1].tex.alpha = 0f; setOnClickListener { if (tocando || quer) pausa() else toca() } }
    override fun onMeasure(a: Int, b: Int) { setMeasuredDimension(MeasureSpec.getSize(a), MeasureSpec.getSize(b)); val (w, h) = cabe(measuredWidth - (16 * dp).toInt(), measuredHeight - (6 * dp).toInt()); quadro.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY)) }
    private fun cabe(w: Int, h: Int): Pair<Int, Int> { if (w <= 0 || h <= 0) return 0 to 0; val e = min(w.toFloat() / vw, h.toFloat() / vh); return max(1, (vw * e).toInt()) to max(1, (vh * e).toInt()) }
    override fun onLayout(m: Boolean, l: Int, t: Int, r: Int, b: Int) { val x = (r - l - quadro.measuredWidth) / 2; val y = (b - t - quadro.measuredHeight) / 2; quadro.layout(x, y, x + quadro.measuredWidth, y + quadro.measuredHeight); mostra() }

    /** mudou alguma escolha: refaz tudo e continua de onde estava */
    fun mudou() { cena = Cena(pr); tr = cena.tr; ouviu = -1.0; if (cena.golpes.isNotEmpty()) toques.prepara(cena.golpes.map { it.som }.toSet()); feita = -2; k = trechoDe(pos)
        val tt = pr.tinta; val ch = "${cena.m.pb} ${pr.lut} ${pr.lutForca} ${Cor.chave(tt)}"; if (ch != tinta1) { tinta1 = ch; val m = android.graphics.ColorMatrix(); if (cena.m.pb) m.setSaturation(0f); if (!Cor.neutra(tt)) { val k = Cor.matriz(tt); m.postConcat(android.graphics.ColorMatrix(FloatArray(20) { val l = it / 5; val c = it % 5; if (l == 3) (if (c == 3) 1f else 0f) else if (c == 3) 0f else if (c == 4) (k[l * 4 + 3] * 255).toFloat() else k[l * 4 + c].toFloat() })) }
            val liso = !cena.m.pb && Cor.neutra(tt); for (t in ts) t.tex.setLayerType(LAYER_TYPE_HARDWARE, if (liso) null else Paint().apply { colorFilter = android.graphics.ColorMatrixColorFilter(m) }) }
        if (!espera) prepara(); mostra() }
    private fun trechoDe(t: Double) = tr.indexOfFirst { t < it.fim - 0.02 }.let { if (it < 0) max(0, tr.lastIndex) else it }
    private fun mostra() { val q = cena.ef.em(cena.mapa.pronto(pos)); for (t in ts) { val x = t.tex; val w = x.width; val h = x.height; if (w > 0) { x.pivotX = w * .5f; x.pivotY = h * .4f; x.scaleX = q.zoom.toFloat(); x.scaleY = q.zoom.toFloat(); x.translationX = q.tx(w).toFloat(); x.translationY = q.ty(w, h).toFloat() } }; leg.invalidate() }
    /** o de baixo é sempre o 0: mostrar o 1 é aparecer por cima; mostrar o 0 é o 1 sumir */
    private fun alfa(quanto: Float) { ts[1].tex.alpha = if (a == 1) quanto else 1 - quanto }
    fun posicao() = pos
    /** parado, vai para um ponto com a legenda inteira na tela, para dar para ver o que se está ajustando */
    fun comLegenda(forte: Boolean = false) { if (tocando || quer) return; val t = tempoPronto(); if (forte) { val k = cena.legs.indices.filter { i -> cena.animadas[i] && cena.legs[i].palavras.size > 1 }; val i = k.firstOrNull { cena.legs[it].palavras.last().fim > t + .1 } ?: k.lastOrNull(); if (i != null) { vai(original(max(cena.legs[i].palavras.first().ini, cena.legs[i].palavras.last().fim - .06))); return } }; val l = cena.legs.firstOrNull { it.palavras.last().fim > t + 0.1 && it.palavras.size > 1 } ?: cena.legs.lastOrNull() ?: return; vai(original(max(l.palavras.first().ini, l.palavras.last().fim - 0.06))) }
    fun tempoPronto() = cena.mapa.pronto(pos)
    fun total() = cena.mapa.total
    fun original(t: Double) = cena.mapa.original(t)
    fun fecha() { tocando = false; quer = false; espera = false; ts.forEach { it.fecha() }; toques.solta() }

    private fun prepara() { if (dois && some < 0 && k < tr.lastIndex && abs(outro.em - tr[k + 1].ini) > 0.001) outro.vai(tr[k + 1].ini) }
    private fun abriu(t: Toca) { if (t === ativo) vai(if (pos > 0) pos else tr.firstOrNull()?.ini ?: 0.0) else prepara() }
    private fun marca(p: Double) { p0 = p; t0 = Novo.relogio() }
    private fun chegou(t: Toca) {
        if (espera && t === outro) { espera = false; troca() } else if (t === ativo) { if (tocando) { t.toca(); marca(pos) } else if (quer) { quer = false; toca() }; prepara() }
    }
    /** o que estava esperando assume; o outro fica com o último quadro parado enquanto some */
    private fun troca() { ativo.pausa(); a = 1 - a; if (tocando) ativo.toca(); marca(tr[k].ini); pos = tr[k].ini; if (pr.op.suave) { some = Novo.relogio(); alfa(0f) } else { some = -1; alfa(1f); prepara() } }

    /** toca um pouquinho antes do primeiro efeito sonoro, para a pessoa ouvir o que ligou */
    fun mostraSom() { val g = cena.golpes.firstOrNull() ?: return; pausa(); toca(original(max(0.0, g.t - 1.0))) }
    private fun efeitos() { val t = tempoPronto(); if (ouviu >= 0 && t > ouviu && t - ouviu < .6) for (g in cena.golpes) if (g.t > ouviu && g.t <= t || ouviu == 0.0 && g.t == 0.0) toques.toca(g.som, g.volume); ouviu = t }
    fun vai(t: Double) { ouviu = -1.0; pos = t; k = trechoDe(t); espera = false; some = -1; alfa(1f); if (tocando) ativo.pausa(); ativo.vai(t); mostra(); aoAndar?.invoke() }
    /** toca de onde está; fim = parar nesse tempo do original. Se o vídeo ainda está abrindo, toca assim que abrir. */
    fun toca(de: Double = pos, fim: Double = Double.MAX_VALUE) {
        if (tr.isEmpty()) return
        val d = if (de >= tr.last().fim - 0.05) tr[0].ini else tr.firstOrNull { de < it.fim - 0.02 }?.let { max(de, it.ini) } ?: tr[0].ini; ate = fim
        if (!ativo.pronto) { pos = d; quer = true; leg.invalidate(); return }
        tocando = true; if (abs(d - pos) > 0.03 || tr.isNotEmpty() && ativo.em < 0) vai(d) else { k = trechoDe(d); if (ativo.parado) { ativo.toca(); marca(pos) } }
        prepara(); removeCallbacks(passo); postOnAnimation(passo); aoAndar?.invoke()
    }
    fun pausa() { quer = false; if (!tocando) return; tocando = false; toques.cala(); espera = false; if (some >= 0) { some = -1; alfa(1f) }; ts.forEach { it.pausa() }; leg.invalidate(); aoAndar?.invoke() }
    private val passo = object : Runnable { override fun run() {
        if (!tocando) return; val m = ativo.mp
        if (m == null) { tocando = false; return }
        if (some >= 0) { val u = (Novo.relogio() - some) / 1e9 / max(0.02, pr.op.tempoMistura); if (u >= 1) { some = -1; alfa(1f); prepara() } else alfa((u * u * (3 - 2 * u)).toFloat()) }
        if (!espera && ativo.parado && k <= tr.lastIndex) {
            // o tocador só conta o tempo aos pulos; o relógio do celular preenche o meio, e o zoom anda liso
            val lido = m.currentPosition / 1000.0; var est = p0 + (Novo.relogio() - t0) / 1e9
            if (abs(lido - est) > 0.18) { est = lido; marca(lido) } else { val c = (lido - est) * 0.04; p0 += c; est += c }
            pos = max(if (est < pos && pos - est < 0.25) pos else est, tr[k].ini)
            if (pos >= ate) { pausa(); return }
            if (pos >= tr[k].fim - 0.012) {
                if (k == tr.lastIndex) { pausa(); vai(tr[0].ini); return }
                k++; pos = tr[k].ini
                if (dois && outro.parado && abs(outro.em - tr[k].ini) < 0.001) troca()
                else if (dois && outro.pronto && some < 0) { espera = true; ativo.pausa(); outro.vai(tr[k].ini) } else { some = -1; alfa(1f); ativo.pausa(); ativo.vai(tr[k].ini) }
            } else if (!m.isPlaying && pos >= pr.duracao - 0.15) { pausa(); return }
            mostra(); efeitos(); aoAndar?.invoke()
        }
        postOnAnimation(this) } }
}

/** O caminho da edição: quatro bolinhas com desenho, ligadas por uma linha. As feitas ficam cheias, a de agora acende, as próximas esperam apagadas. */
@SuppressLint("ViewConstructor")
class Trilha(c: Context, private val agora: Int, private val fim: String = "Exportar", private val aoTocar: (Int) -> Unit) : View(c) {
    private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val nomes = listOf("Cortes", "Estilo", "Motion", "Cor", "Música", fim); private val clara = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
    init { contentDescription = "Etapa ${agora + 1} de 6: ${nomes[agora]}" }
    override fun onMeasure(a: Int, b: Int) = setMeasuredDimension(MeasureSpec.getSize(a), (62 * dp).toInt())
    private fun cx(i: Int) = width * (i + 0.5f) / 6
    override fun onDraw(cv: Canvas) {
        val y = 23 * dp; val r = 15 * dp; val g = 4 * dp
        for (i in 0 until 5) { p.style = Paint.Style.FILL; p.color = if (i < agora) LARANJA else FIO; cv.drawRoundRect(cx(i) + r + g, y - 1.25f * dp, cx(i + 1) - r - g, y + 1.25f * dp, 2 * dp, 2 * dp, p) }
        for (i in 0..5) { val x = cx(i); p.style = Paint.Style.FILL
            if (i == agora) { p.color = 0x2EEE7514; cv.drawCircle(x, y, r + 5 * dp, p) }
            if (i <= agora) { p.color = -1; p.shader = android.graphics.LinearGradient(x - r, y - r, x + r, y + r, 0xFFC95605.toInt(), 0xFFFF8F2E.toInt(), android.graphics.Shader.TileMode.CLAMP); cv.drawCircle(x, y, r, p); p.shader = null }
            else { p.color = PAINEL; cv.drawCircle(x, y, r, p); p.style = Paint.Style.STROKE; p.strokeWidth = 1.2f * dp; p.color = FIO; cv.drawCircle(x, y, r - .6f * dp, p) }
            desenho(cv, i, x, y, if (i <= agora) -1 else FRACO)
            p.style = Paint.Style.FILL; p.textAlign = Paint.Align.CENTER; p.textSize = 11 * dp; p.typeface = clara; p.color = if (i == agora) LARANJA2 else if (i < agora) CLARO else FRACO; cv.drawText(nomes[i], x, y + r + 18 * dp, p) }
    }
    private fun desenho(cv: Canvas, i: Int, x: Float, y: Float, cor: Int) {
        val u = 17 * dp / 24; p.style = Paint.Style.STROKE; p.strokeWidth = 1.7f * dp; p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND; p.color = cor
        fun l(vararg f: Float) { val q = android.graphics.Path(); q.moveTo(x + (f[0] - 12) * u, y + (f[1] - 12) * u); for (k in 2 until f.size step 2) q.lineTo(x + (f[k] - 12) * u, y + (f[k + 1] - 12) * u); cv.drawPath(q, p) }
        fun o(a: Float, b: Float, z: Float) = cv.drawCircle(x + (a - 12) * u, y + (b - 12) * u, z * u, p)
        when (i) { 0 -> { o(6f, 6f, 3f); o(6f, 18f, 3f); l(8.4f, 7.8f, 21f, 18f); l(8.4f, 16.2f, 21f, 6f) }
            1 -> { l(3f, 4f, 10f, 4f, 10f, 11f, 3f, 11f, 3f, 4f); l(14f, 4f, 21f, 4f, 21f, 11f, 14f, 11f, 14f, 4f); l(3f, 15f, 10f, 15f, 10f, 21f, 3f, 21f, 3f, 15f); l(14f, 15f, 21f, 15f, 21f, 21f, 14f, 21f, 14f, 15f) }
            2 -> Tracos.faz(cv, p, Tracos.ANIMA, x, y, 17 * dp, cor, 1.7f * dp); 3 -> Tracos.faz(cv, p, Tracos.FILTRO, x, y, 17 * dp, cor, 1.7f * dp); 4 -> Tracos.faz(cv, p, Tracos.MUSICA, x, y, 17 * dp, cor, 1.7f * dp)
            9 -> { l(4f, 7f, 4f, 4f, 20f, 4f, 20f, 7f); l(12f, 4f, 12f, 20f); l(9f, 20f, 15f, 20f) }
            else -> { l(12f, 15f, 12f, 3f); l(7.5f, 7.5f, 12f, 3f, 16.5f, 7.5f); l(4f, 14f, 4f, 20f, 20f, 20f, 20f, 14f) } }
    }
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean { if (e.actionMasked == MotionEvent.ACTION_UP) { val i = (e.x / width * 6).toInt().coerceIn(0, 5); if (i != agora) aoTocar(i) }; return true }
}

/** botão redondo de voltar */
class Voltar(c: Context) : View(c) {
    private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    init { contentDescription = "Voltar" }
    override fun onMeasure(a: Int, b: Int) = setMeasuredDimension((52 * dp).toInt(), (62 * dp).toInt())
    override fun onDraw(cv: Canvas) { val x = 28 * dp; val y = 23 * dp; p.style = Paint.Style.FILL; p.color = BOTAO; cv.drawCircle(x, y, 18 * dp, p); p.style = Paint.Style.STROKE; p.strokeWidth = dp; p.color = FIO; cv.drawCircle(x, y, 17.5f * dp, p)
        p.strokeWidth = 2.2f * dp; p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND; p.color = CLARO; val q = android.graphics.Path(); q.moveTo(x + 2.5f * dp, y - 6.5f * dp); q.lineTo(x - 4 * dp, y); q.lineTo(x + 2.5f * dp, y + 6.5f * dp); cv.drawPath(q, p) }
}

/** Ondas do som em volta de uma emenda: à esquerda onde o trecho termina, à direita onde o próximo começa. Arrastar muda a ponta. */
@SuppressLint("ViewConstructor")
class Onda(c: Context, private val vol: FloatArray, private val fala: List<Palavra>) : View(c) {
    var fim: Double? = null; var ini: Double? = null       // null = começo ou fim do vídeo, só existe um lado
    var aoArrastar: ((lado: Int, seg: Double, soltou: Boolean) -> Unit)? = null
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val dp = resources.displayMetrics.density; private val lim = Alinha.limiar(vol); private val janela = 1.6
    private var lado = -1; private var x0 = 0f; private var centro0 = 0.0; private var centros = doubleArrayOf(0.0, 0.0)
    fun centra() { centros = doubleArrayOf(fim ?: 0.0, ini ?: 0.0); invalidate() }
    private fun area(l: Int): Pair<Float, Float> { val dois = fim != null && ini != null; val m = 6 * dp; return if (!dois) 0f to width.toFloat() else if (l == 0) 0f to width / 2f - m else width / 2f + m to width.toFloat() }
    override fun onDraw(cv: Canvas) { if (fim != null) metade(cv, 0, fim!!); if (ini != null) metade(cv, 1, ini!!) }
    private fun metade(cv: Canvas, l: Int, corte: Double) {
        val (a, b) = area(l); val c = centros[l]; val baixo = height - 20 * dp
        fun x(t: Double) = (a + (t - c + janela / 2) / janela * (b - a)).toFloat()
        fun t(x: Float) = c - janela / 2 + (x - a) / (b - a) * janela
        cv.save(); cv.clipRect(a, 0f, b, height.toFloat()); p.style = Paint.Style.FILL; p.color = BOTAO; cv.drawRoundRect(a, 0f, b, baixo, 8 * dp, 8 * dp, p)
        val passo = 4 * dp; var q = a + 2 * dp
        while (q < b) { val i = (t(q) * 100).toInt(); if (i in vol.indices) {
            val fica = if (l == 0) t(q) <= corte else t(q) >= corte; val alt = (((vol[i] + 62) / 55f).coerceIn(0.03f, 1f)) * (baixo - 10 * dp)
            p.color = if (fica) (if (vol[i] >= lim) CLARO else FRACO) else 0xFF565C69.toInt(); cv.drawRoundRect(q, (baixo - alt) / 2, q + 2.4f * dp, (baixo + alt) / 2, dp, dp, p) }; q += passo }
        p.textSize = 12 * dp; p.textAlign = Paint.Align.CENTER; var livre = -1e9f
        for (w in fala) { if (w.fim < c - janela) continue; if (w.ini > c + janela) break; val m = x((w.ini + w.fim) / 2); val larg = p.measureText(w.texto) / 2; if (m - larg < livre) continue
            p.color = if (if (l == 0) (w.ini + w.fim) / 2 <= corte else (w.ini + w.fim) / 2 >= corte) CLARO else FRACO; cv.drawText(w.texto, m, height - 5 * dp, p); livre = m + larg + 6 * dp }
        p.color = LARANJA; val cx = x(corte); cv.drawRect(cx - 1.5f * dp, 0f, cx + 1.5f * dp, baixo, p); cv.drawRoundRect(cx - 7 * dp, baixo / 2 - 14 * dp, cx + 7 * dp, baixo / 2 + 14 * dp, 7 * dp, 7 * dp, p); cv.restore()
    }
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { lado = if (fim == null) 1 else if (ini == null) 0 else if (e.x < width / 2f) 0 else 1; x0 = e.x; centro0 = (if (lado == 0) fim else ini) ?: return false; parent.requestDisallowInterceptTouchEvent(true) }
            MotionEvent.ACTION_MOVE -> { val (a, b) = area(lado); aoArrastar?.invoke(lado, centro0 + (e.x - x0) / (b - a) * janela, false) }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { val (a, b) = area(lado); aoArrastar?.invoke(lado, centro0 + (e.x - x0) / (b - a) * janela, true); lado = -1 }
        }
        return true
    }
}
