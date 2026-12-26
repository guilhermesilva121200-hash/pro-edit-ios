package br.proedit

import android.content.Context
import android.graphics.*
import proedit.core.Fo
import proedit.core.Op
import proedit.core.Textura

/** Desenha as peças da legenda e das passagens. A prévia, a galeria e o vídeo exportado passam por aqui, então saem iguais. */
class Pintor(private val c: Context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply { strokeJoin = Paint.Join.ROUND }; private val m = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)
    val mede: (String, Fo, Float, Float) -> Float = { s, f, t, e -> m.typeface = letra(c, f); m.textSize = t; m.letterSpacing = e; m.measureText(s) }
    private val tri by lazy { Pintura3D() }
    /** tamanho da tela onde pinta: o zoom de um grupo é em volta do meio dela */
    var tw = 0; var th = 0; private val abertos = ArrayList<Int>()
    private fun limpa() { p.shader = null; p.maskFilter = null; p.clearShadowLayer(); p.pathEffect = null; p.textSkewX = 0f; p.style = Paint.Style.FILL; p.strokeCap = Paint.Cap.ROUND }
    private fun a(cor: Int, alfa: Float) { p.color = cor; p.alpha = (alfa.coerceIn(0f, 1f) * 255).toInt() }
    fun pinta(cv: Canvas, ops: List<Op>, neg: Boolean = false) {
        for (o in ops) { if ((o is Op.Texto && o.neg) != neg) continue; limpa()
            when (o) {
                is Op.Texto -> { cv.save(); o.corte?.let { cv.clipRect(it[0], it[1], it[2], it[3]) }
                    if (o.gira != 0f || o.ex != 1f || o.ey != 1f) { val x = o.x + o.larg / 2; val y = o.y - o.tam * 0.35f; cv.translate(x, y); cv.rotate(o.gira); cv.scale(o.ex, o.ey); cv.translate(-x, -y) }
                    p.typeface = letra(c, o.fo); p.textSize = o.tam; p.letterSpacing = o.esp; if (o.inclina) p.textSkewX = -0.22f
                    if (o.traco > 0) { p.style = Paint.Style.STROKE; p.strokeWidth = o.traco }
                    if (o.borra > 0.4f) p.maskFilter = BlurMaskFilter(o.borra, BlurMaskFilter.Blur.NORMAL)
                    if (o.sombra > 0.4f) p.setShadowLayer(o.sombra, 0f, o.sombra * 0.3f, o.corSombra)
                    val c2 = o.cor2; val cs = o.cores; if (cs != null) p.shader = if (o.deitado) LinearGradient(o.x, 0f, o.x + o.larg, 0f, cs, null, Shader.TileMode.CLAMP) else LinearGradient(0f, o.y - o.tam * 0.76f, 0f, o.y + o.tam * 0.04f, cs, null, Shader.TileMode.CLAMP) else if (c2 != null && !o.deitado && o.ang != 90.0) { val an = Math.toRadians(o.ang); val co = kotlin.math.cos(an).toFloat(); val se = kotlin.math.sin(an).toFloat(); val mx = o.x + o.larg / 2; val my = o.y - o.tam * .33f; val k = (kotlin.math.abs(co) * o.larg + kotlin.math.abs(se) * o.tam * .82f) / 2; p.shader = LinearGradient(mx - co * k, my - se * k, mx + co * k, my + se * k, o.cor, c2, Shader.TileMode.CLAMP) } else if (c2 != null) p.shader = if (o.deitado) LinearGradient(o.x, 0f, o.x + o.larg, 0f, o.cor, c2, Shader.TileMode.CLAMP) else LinearGradient(0f, o.y - o.tam * 0.74f, 0f, o.y + o.tam * 0.08f, o.cor, c2, Shader.TileMode.CLAMP)
                    a(o.cor, o.alfa); cv.drawText(o.s, o.x, o.y, p); cv.restore() }
                is Op.Caixa -> { cv.save(); if (o.gira != 0f) cv.rotate(o.gira, (o.l + o.r) / 2, (o.t + o.b) / 2); o.cor2?.let { p.shader = if (o.ang == 0.0) LinearGradient(o.l, 0f, o.r, 0f, o.cor, it, Shader.TileMode.CLAMP) else { val an = Math.toRadians(o.ang); val co = kotlin.math.cos(an).toFloat(); val se = kotlin.math.sin(an).toFloat(); val mx = (o.l + o.r) / 2; val my = (o.t + o.b) / 2; val k = (kotlin.math.abs(co) * (o.r - o.l) + kotlin.math.abs(se) * (o.b - o.t)) / 2; LinearGradient(mx - co * k, my - se * k, mx + co * k, my + se * k, o.cor, it, Shader.TileMode.CLAMP) } }; a(o.cor, o.alfa); if (o.traco > 0) { p.style = Paint.Style.STROKE; p.strokeWidth = o.traco }
                    if (o.raio > 0) cv.drawRoundRect(o.l, o.t, o.r, o.b, o.raio, o.raio, p) else cv.drawRect(o.l, o.t, o.r, o.b, p); cv.restore() }
                is Op.Risco -> { p.style = Paint.Style.STROKE; p.strokeWidth = o.larg; a(o.cor, o.alfa); if (o.pontilhado) p.pathEffect = DashPathEffect(floatArrayOf(o.larg * 0.1f, o.larg * 4), 0f)
                    val k = Path(); k.moveTo(o.pts[0], o.pts[1]); for (i in 2 until o.pts.size step 2) k.lineTo(o.pts[i], o.pts[i + 1]); cv.drawPath(k, p) }
                is Op.Forma -> { a(o.cor, o.alfa); val k = Path(); k.moveTo(o.pts[0], o.pts[1]); for (i in 2 until o.pts.size step 2) k.lineTo(o.pts[i], o.pts[i + 1]); k.close(); cv.drawPath(k, p) }
                is Op.Abre -> { var n = 1; cv.save(); o.recorte?.let { l -> if (l.isEmpty()) cv.clipRect(0f, 0f, 0f, 0f) else { val k = Path(); for (q in l) { k.moveTo(q[0], q[1]); for (i in 2 until q.size step 2) k.lineTo(q[i], q[i + 1]); k.close() }; cv.clipPath(k) } }
                    if (o.alfa < .997f) { cv.saveLayerAlpha(-10f, -10f, 9000f, 9000f, (o.alfa.coerceIn(0f, 1f) * 255).toInt(), 31); n++ }; cv.translate(o.dx, o.dy); if (o.gira != 0f) cv.rotate(o.gira, o.cx, o.cy); if (o.esc != 1f) { val x = if (o.cx < 0) tw / 2f else o.cx; val y = if (o.cy < 0) th / 2f else o.cy; cv.translate(x, y); cv.scale(o.esc, o.esc); cv.translate(-x, -y) }; abertos += n }
                Op.Fecha -> if (abertos.isNotEmpty()) repeat(abertos.removeAt(abertos.size - 1)) { cv.restore() }
                is Op.Bruto -> bruto(cv, o)
                is Op.Papel -> { val b = papel ?: Bitmap.createBitmap(Textura.papel(), 256, 256, Bitmap.Config.ARGB_8888).also { papel = it }; p.isFilterBitmap = true; p.alpha = (o.alfa * 255).toInt().coerceIn(0, 255); var y = o.t; while (y < o.b) { var x = o.l; while (x < o.r) { cv.drawBitmap(b, null, RectF(x, y, x + o.lado + .5f, y + o.lado + .5f), p); x += o.lado }; y += o.lado }; p.alpha = 255 }
                is Op.Solido -> tri.pinta(cv, o.s, o.x, o.y, o.tam, o.u, o.cor)
                is Op.Bola -> { a(o.cor, o.alfa); if (o.furo) { val g = 6000f; p.style = Paint.Style.STROKE; p.strokeWidth = g; cv.drawCircle(o.x, o.y, o.r + g / 2, p) } else { if (o.alfa < 0.5f) p.shader = RadialGradient(o.x, o.y, maxOf(o.r, 1f), o.cor, o.cor and 0xFFFFFF, Shader.TileMode.CLAMP); cv.drawCircle(o.x, o.y, o.r, p) } }
            } }
    }
    // ---------- letra com textura ----------
    class Molde(val b: Bitmap, val mx: Float, val my: Float, val e: Float) { var vez = 0L }
    private fun bruto(cv: Canvas, o: Op.Bruto) { val w = o.r - o.l; val h = o.b - o.t; if (w < 2 || h < 2) return; val ch = chave(o, w, h); val m = acha(ch) ?: molde(o, w, h).also { guarda(ch, it) }
        p.isFilterBitmap = true; p.alpha = (o.alfa.coerceIn(0f, 1f) * 255).toInt(); cv.drawBitmap(m.b, null, RectF(o.l - m.mx, o.t - m.my, o.l - m.mx + m.b.width / m.e, o.t - m.my + m.b.height / m.e), p); p.alpha = 255 }
    private fun chave(o: Op.Bruto, w: Float, h: Float) = "${o.s}|${o.fo}|${(w * 2).toInt()}|${(h * 2).toInt()}|${o.cor}|${o.rude}|${o.k}|${o.sombra}|${o.env?.joinToString { it.toString().take(5) }}|${if (tw > 900) 2 else if (tw > 330) 1 else 0}"
    private fun molde(o: Op.Bruto, w: Float, h: Float): Molde { val cap = o.cap; val texto = o.s.isNotEmpty(); val ev = o.env?.let { x -> maxOf(kotlin.math.abs(x[0]), kotlin.math.abs(x[1]), kotlin.math.abs(x[2]), kotlin.math.abs(x[3])) } ?: 0f; val mx = cap * (if (texto) .30f else .16f); val my = if (texto) h * (.36f + ev) else cap * .16f; val mb = if (texto) h * (if (o.rude == proedit.core.Rude.SPRAY) .52f + ev else .34f + ev) else cap * .22f
        // a textura é calculada num tamanho que o celular aguenta sem engasgar; na exportação ela é maior
        val teto = if (tw > 900) 640_000f else if (tw > 330) 190_000f else 60_000f; val e = kotlin.math.min(kotlin.math.max(1f, 80f / cap).coerceAtMost(4f), kotlin.math.sqrt(teto / ((w + 2 * mx) * (h + my + mb)))); val bw = kotlin.math.ceil((w + 2 * mx) * e).toInt().coerceAtLeast(2); val bh = kotlin.math.ceil((h + my + mb) * e).toInt().coerceAtLeast(2); val b = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888); val g = Canvas(b); limpa(); a(-1, 1f)
        if (!texto) g.drawRect(mx * e, my * e, (mx + w) * e, (my + h) * e, p) else { p.letterSpacing = o.esp; val alto = h * e; val pe = (my + h) * e
            if (o.jogo) { val fs = JOGO; var tot = 0f; val n = o.s.length; val larg = FloatArray(n); fun a(i: Int, z: Int) = proedit.core.Textura.grao(i * 5 + o.s[i].code, z, o.k)
            val altos = FloatArray(n) { alto * (.86f + .26f * a(it, 1)) }; val fo = Array(n) { fs[(a(it, 2) * fs.size * .999f).toInt()] }; for (i in 0 until n) { p.letterSpacing = 0f; p.typeface = letra(c, fo[i]); p.textSize = altos[i] / proedit.core.Brutos.cap(fo[i]); larg[i] = p.measureText(o.s.substring(i, i + 1)); tot += larg[i] }; val sx = w * e / tot; var x = mx * e
                for (i in 0 until n) { p.typeface = letra(c, fo[i]); p.textSize = altos[i] / proedit.core.Brutos.cap(fo[i]); g.save(); g.translate(x, pe - alto * .5f + altos[i] * .5f + alto * .09f * (a(i, 3) - .5f)); g.rotate((a(i, 4) - .5f) * 7f); g.scale(sx, 1f); g.drawText(o.s.substring(i, i + 1), 0f, 0f, p); g.restore(); x += larg[i] * sx } }
            else { p.typeface = letra(c, o.fo); val fs = alto / proedit.core.Brutos.cap(o.fo); p.textSize = fs; if (o.inclina != 0f) p.textSkewX = o.inclina; val nat = kotlin.math.max(1f, p.measureText(o.s) - fs * o.esp); g.save(); g.translate(mx * e, pe); g.scale(w * e / nat, 1f); g.drawText(o.s, 0f, 0f, p); g.restore(); p.textSkewX = 0f } }
        val px = IntArray(bw * bh); b.getPixels(px, 0, bw, 0, 0, bw, bh); proedit.core.Textura.pinta(px, bw, bh, cap * e, o.rude, o.k, o.cor, o.sombra, o.env, floatArrayOf(mx * e, my * e, (mx + w) * e, (my + h) * e)); b.setPixels(px, 0, bw, 0, 0, bw, bh); limpa(); return Molde(b, mx, my, e) }
    companion object { private val moldes = HashMap<String, Molde>(); private var pontos = 0; private var vezes = 0L; private fun acha(k: String): Molde? = synchronized(moldes) { moldes[k]?.also { it.vez = ++vezes } }
        private val fila = java.util.concurrent.Executors.newSingleThreadExecutor(); private var pedido = ""; private var ajuda: Pintor? = null
        private fun guarda(k: String, m: Molde) { synchronized(moldes) { m.vez = ++vezes; val v = moldes.put(k, m); if (v != null) pontos -= v.b.width * v.b.height; pontos += m.b.width * m.b.height; while (pontos > 12_000_000 && moldes.size > 4) { val e = moldes.entries.minByOrNull { it.value.vez } ?: break; val q = e.key; val x = e.value; if (x === m) break; pontos -= x.b.width * x.b.height; moldes.remove(q) } } }
        /** prepara no fundo as letras com textura da próxima legenda, para o vídeo não engasgar quando ela entrar */
        fun adianta(c: Context, id: String, tw: Int, th: Int, ops: () -> List<Op>) { if (id == pedido) return; pedido = id; val a = c.applicationContext; fila.execute { try { val q = ajuda ?: Pintor(a).also { ajuda = it }; q.tw = tw; q.th = th; for (o in ops()) if (o is Op.Bruto) { if (id != pedido) break; val w = o.r - o.l; val h = o.b - o.t; if (w < 2 || h < 2) continue; val k = q.chave(o, w, h); if (acha(k) == null) guarda(k, q.molde(o, w, h)) } } catch (_: Throwable) {} } }
        private val JOGO = arrayOf(Fo.AN, Fo.LE, Fo.AL, Fo.BW, Fo.BN, Fo.C9); private var papel: Bitmap? = null
        private val cache = arrayOfNulls<Typeface>(Fo.values().size)
        fun letra(c: Context, f: Fo): Typeface = cache[f.ordinal] ?: Typeface.createFromAsset(c.assets, "f/${f.arq}.ttf").also { cache[f.ordinal] = it }
    }
}

/** A imagem que vai por cima do vídeo. As letras em negativo ficam numa segunda, porque se misturam de outro jeito. */
class Camada(c: Context, val w: Int, val h: Int) {
    val pintor = Pintor(c).also { it.tw = w; it.th = h }; val bmp: Bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); private val cv = Canvas(bmp); private var nb: Bitmap? = null; var temNeg = false; private set; val neg get() = nb!!
    fun faz(ops: List<Op>) { bmp.eraseColor(0); pintor.pinta(cv, ops); temNeg = ops.any { it is Op.Texto && it.neg }
        if (temNeg) { val b = nb ?: Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { nb = it }; b.eraseColor(0); pintor.pinta(Canvas(b), ops, true) } }
    fun limpaNeg() { temNeg = false }
    /** segunda imagem, limpa na primeira vez que alguém usa neste quadro */
    fun abreNeg(): Bitmap { val b = nb ?: Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { nb = it }; if (!temNeg) { b.eraseColor(0); temNeg = true }; return b }
    fun solta() { bmp.recycle(); nb?.recycle() }
}
