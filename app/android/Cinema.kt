package br.proedit

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.*
import android.media.*
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import proedit.core.*
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.ShortBuffer
import java.nio.channels.FileChannel
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Pinta textos, figuras e desenhos. A prévia e a exportação usam a mesma. */
class Cima(private val c: Context, val w: Int, val h: Int) {
    val cam = Camada(c, w, h); private val cv = Canvas(cam.bmp); private var negCv: Canvas? = null; private var feita = ""; private val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)
    private fun legenda(x: Peca) = x.palavras
            private val tri = Pintura3D(); private var ampl = 1f
            private val motions = HashMap<String, Cartela>(); private fun ehMotion(x: Peca) = x.tipo == Tipo.FIGURA && x.texto.startsWith("mg:")
    private fun motionDe(x: Peca) = motions[x.texto] ?: Cartela.ler(x.texto.drop(3)).also { if (motions.size > 60) motions.clear(); motions[x.texto] = it }
    /** verdadeiro se a imagem mudou */
    fun faz(f: Filme, ps0: List<Peca>, t: Double, escondida: Int = -1): Boolean {
        val ps = ps0.filter { it.id != escondida }
        val chave = System.identityHashCode(f).toString() + escondida + ps.joinToString("") { x -> val u = t - x.ini; val l = if (x.tipo == Tipo.TEXTO) legenda(x) else null; val anda = x.anima != 0 || x.pontos.isNotEmpty() || l != null && !Textos.eh(x.estilo) && Arte.mexendo(l, Estilos.de(x.estilo), u); " ${x.id}" + if (anda || ehMotion(x) || Objeto.eh(x.texto) && x.tipo == Tipo.FIGURA && !tri.de(x.texto).parado) ":$u" else "" }
        if (chave == feita) return false; feita = chave; adianta(f, t); cam.bmp.eraseColor(0); cam.limpaNeg()
        for (x in ps) { val u = t - x.ini; val q = x.forma(u); if (q.opac <= 0.003) continue; val ops = if (x.tipo == Tipo.TEXTO) ops(x, u) else emptyList(); poe(cv, x, q) { pinta(cv, x, ops, false, u) }; if (ops.any { it is Op.Texto && it.neg }) { val n = cam.abreNeg(); val k = Canvas(n); poe(k, x, q) { pinta(k, x, ops, true, u) } } }
        return true }
    private fun poe(k: Canvas, x: Peca, q: Pose, faz: () -> Unit) { k.save(); if (q.opac < .997) k.saveLayerAlpha(0f, 0f, w.toFloat(), h.toFloat(), (q.opac.coerceIn(0.0, 1.0) * 255).toInt(), 31)
        k.translate(((.5 + q.x) * w).toFloat(), ((.5 + q.y) * h).toFloat()); k.rotate(q.giro.toFloat()); val e = q.esc.toFloat(); ampl = e; val ex = e * x.estica.toFloat(); k.scale(if (x.espH) -ex else ex, if (x.espV) -e else e); k.translate(-w / 2f, -meioDe(x) * h); faz(); if (q.opac < .997) k.restore(); k.restore() }
    /** altura natural do texto: legenda fica embaixo, texto pronto nasce no meio */
    private fun meioDe(x: Peca) = if (x.tipo == Tipo.TEXTO && !Textos.eh(x.estilo)) Estilos.de(x.estilo).pos.toFloat() else .5f
    private fun pronto(x: Peca, caixa: FloatArray? = null) = Textos.desenhar(x.texto, Textos.de(x.estilo), Textos.Mudou(x.corTexto, x.corTexto2, x.cor, x.cor2, x.espLetra, Textos.fonteDe(x.fonte), x.alinha), w, h, 1.0, caixa, cam.pintor.mede)
    private fun ops(x: Peca, u: Double): List<Op> { val l = opsRetas(x, u); if (x.grau != 90.0) for (o in l) if (o is Op.Texto && o.cor2 != null && !o.deitado) o.ang = x.grau; return l }
    private fun jeito(x: Peca) = Visual(if (x.cor == 0) LARANJA else x.cor, if (x.cor2 == 0) null else x.cor2, if (x.corTexto == 0) -1 else x.corTexto, 0.0, 0.0, 0.0, x.espLetra)
    private fun opsRetas(x: Peca, u: Double): List<Op> { if (Textos.eh(x.estilo)) return pronto(x); val l = legenda(x) ?: return emptyList(); return Arte.desenhar(l, Estilos.de(x.estilo), u, w, h, jeito(x), 1.0, cam.pintor.mede) }
    /** a próxima legenda com textura já vai sendo preparada */
    private fun adianta(f: Filme, t: Double) { val x = f.camadas.filter { it.legenda && it.ini > t && it.ini < t + 5 && Brutos.eh(Estilos.de(it.estilo)) }.minByOrNull { it.ini } ?: return; val l = legenda(x) ?: return; Pintor.adianta(c, "${x.id} ${x.estilo} ${x.cor} ${x.corTexto} $w ${l.texto}", w, h) { Brutos.adiante(l, Estilos.de(x.estilo), w, h, jeito(x), 1.0, medeLado) } }
    private val medeLado: (String, Fo, Float, Float) -> Float = Pintor(c).mede
    private fun pinta(k: Canvas, x: Peca, ops: List<Op>, neg: Boolean, u: Double) { if (ehMotion(x)) { val m = motionDe(x); cam.pintor.pinta(k, Motion.desenha(m, m.look, u, x.dur, w, h, m.extra, cam.pintor.mede), neg); return }; when (x.tipo) { Tipo.TEXTO -> cam.pintor.pinta(k, ops, neg); Tipo.FIGURA -> if (Objeto.eh(x.texto)) tri.pinta(k, x.texto, w / 2f, h / 2f, min(w, h) * LADO3D, u, x.cor, ampl, 1f, if (min(w, h) > 900) 720 else 480) else Figuras.pinta(k, p, x.texto, w / 2f, h / 2f, min(w, h) * .26f, if (x.cor == 0) LARANJA else x.cor); else -> for (r in x.tracos) risco(k, p, r, w, h) } }
    /** caixa da peça antes de girar, em volta do centro dela: esquerda, cima, direita, baixo, em fração da tela */
    fun caixa(x: Peca): FloatArray { if (ehMotion(x)) return if (motionDe(x).formato == 1) floatArrayOf(-.5f, .11f, .5f, .5f) else floatArrayOf(-.5f, -.5f, .5f, .5f); if (x.tipo == Tipo.FIGURA) { val a = min(w, h) * if (Objeto.eh(x.texto)) LADO3D / 2 * .94f else .13f; return floatArrayOf(-a / w, -a / h, a / w, a / h) }
        if (x.tipo == Tipo.DESENHO) { var l = 9f; var c = 9f; var r = -9f; var b = -9f; for (q in x.tracos) { var i = 2; while (i + 1 < q.size) { l = min(l, q[i]); r = max(r, q[i]); c = min(c, q[i + 1]); b = max(b, q[i + 1]); i += 2 } }; return if (l > r) floatArrayOf(-.1f, -.1f, .1f, .1f) else floatArrayOf(l - .52f, c - .52f, r - .48f, b - .48f) }
        if (Textos.eh(x.estilo)) { val k = floatArrayOf(0f, 0f, 0f, 0f); pronto(x, k); return if (k[2] <= k[0]) floatArrayOf(-.2f, -.04f, .2f, .04f) else floatArrayOf(k[0] / w - .5f, k[1] / h - .5f, k[2] / w - .5f, k[3] / h - .5f) }
        val e = Estilos.de(x.estilo); val u = legenda(x)?.palavras?.last()?.fim?.let { max(it, 1.2) } ?: 1.0; var l = 1e9f; var c = 1e9f; var r = -1e9f; var b = -1e9f
        for (o in ops(x, u)) if (o is Op.Texto) { l = min(l, o.x); r = max(r, o.x + o.larg); c = min(c, o.y - o.tam * .85f); b = max(b, o.y + o.tam * .22f) }
        for (o in ops(x, u)) if (o is Op.Bruto) { l = min(l, o.l); r = max(r, o.r); c = min(c, o.t); b = max(b, o.b) }
        if (l > r) return floatArrayOf(-.2f, -.04f, .2f, .04f); val m = w * .02f; return floatArrayOf((l - m) / w - .5f, (c - m) / h - e.pos.toFloat(), (r + m) / w - .5f, (b + m) / h - e.pos.toFloat()) }
    fun solta() = cam.solta()
    companion object { const val LADO3D = .42f
        /** traço: cor, grossura, x, y, x, y… */
        fun risco(k: Canvas, p: Paint, r: FloatArray, w: Int, h: Int) { if (r.size < 4) return; p.shader = null; p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND; p.strokeWidth = r[1] * w; p.color = 0xFF000000.toInt() or r[0].toInt()
            val c = Path(); c.moveTo(r[2] * w, r[3] * h); if (r.size < 7) c.lineTo(r[2] * w + .1f, r[3] * h); var i = 4; while (i + 1 < r.size) { val ax = r[i - 2] * w; val ay = r[i - 1] * h; val bx = r[i] * w; val by = r[i + 1] * h; c.quadTo(ax, ay, (ax + bx) / 2, (ay + by) / 2); if (i + 3 >= r.size) c.lineTo(bx, by); i += 2 }; k.drawPath(c, p); p.style = Paint.Style.FILL } }
}

/** Os pintores de texto em uso: um para cada altura entre os vídeos, e um para cada composto. */
class Atelie(private val c: Context) : Placa.Pintura { private class A(val c: Cima, var vez: Long); private val m = HashMap<String, A>(); private var n = 0L; var escondida = -1
    override fun cima(chave: String, f: Filme, ps: List<Peca>, t: Double, w: Int, h: Int): Pair<Camada, Boolean> { n++; val v = m[chave]; val a = if (v != null && v.c.w == w && v.c.h == h) v else { v?.c?.solta(); A(Cima(c, w, h), n).also { m[chave] = it } }; a.vez = n; if (n % 50 == 0L) for (k in m.keys.toList()) if (n - m[k]!!.vez > 600) m.remove(k)!!.c.solta(); return a.c.cam to a.c.faz(f, ps, t, escondida) }
    fun solta() { m.values.forEach { it.c.solta() }; m.clear() } }

object Figuras {
    val EMOJIS = "😂 🤣 😍 🥰 😎 🤩 😱 😭 🤯 🤔 😅 😴 🔥 ✨ 💥 💯 ❤️ 🧡 💛 💚 💙 💜 👏 🙌 👍 👎 👀 🙏 💪 👉 👇 ☝️ 🎉 🎁 🏆 🚀 💡 📌 ⏰ 📸 🎬 🎵 💰 💸 📈 ✅ ❌ ⚠️ ❓ ❗ ⭐ 🌎 ☕ 🍕 🐶 🐱".split(' ')
    val FORMAS = listOf("seta", "circulo", "risco", "coracao", "estrela", "raio", "balao", "certo", "errado", "moldura", "explode", "olha")
    fun pinta(k: Canvas, p: Paint, s: String, x: Float, y: Float, t: Float, cor: Int) {
        p.shader = null; if (!s.startsWith("f:")) { p.style = Paint.Style.FILL; p.typeface = Typeface.DEFAULT; p.textSize = t * .86f; p.textAlign = Paint.Align.CENTER; p.color = -1; k.drawText(s, x, y + t * .30f, p); p.textAlign = Paint.Align.LEFT; return }
        val u = t / 2; p.color = cor; p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND; p.strokeWidth = t * .085f; p.style = Paint.Style.STROKE; val c = Path(); fun m(a: Float, b: Float) = c.moveTo(x + a * u, y + b * u)
        fun l(a: Float, b: Float) = c.lineTo(x + a * u, y + b * u)
        fun q(a: Float, b: Float, d: Float, e: Float) = c.quadTo(x + a * u, y + b * u, x + d * u, y + e * u)
        fun estrela(n: Int, dentro: Double) { for (i in 0 until 2 * n) { val r = if (i % 2 == 0) .95 else dentro; val a = -Math.PI / 2 + i * Math.PI / n; if (i == 0) m((r * cos(a)).toFloat(), (r * sin(a)).toFloat()) else l((r * cos(a)).toFloat(), (r * sin(a)).toFloat()) }; c.close() }
        when (s.drop(2)) { "seta" -> { m(-.85f, .55f); q(-.1f, .75f, .7f, -.45f); m(.18f, -.52f); l(.74f, -.52f); l(.80f, .06f) }; "circulo" -> { m(.55f, -.62f); q(-.3f, -1.05f, -.85f, -.2f); q(-1.05f, .55f, -.1f, .72f); q(.95f, .8f, .92f, .0f); q(.85f, -.7f, -.15f, -.78f) }; "risco" -> { m(-.95f, .05f); q(.1f, -.16f, .95f, -.06f); m(-.6f, .32f); q(.1f, .14f, .7f, .22f) }
            "coracao" -> { p.style = Paint.Style.FILL; m(0f, .85f); c.cubicTo(x - 1.5f * u, y - .1f * u, x - .75f * u, y - 1.15f * u, x, y - .35f * u); c.cubicTo(x + .75f * u, y - 1.15f * u, x + 1.5f * u, y - .1f * u, x, y + .85f * u); c.close() }; "estrela" -> { p.style = Paint.Style.FILL; estrela(5, .42) }; "raio" -> { p.style = Paint.Style.FILL; m(.2f, -.95f); l(-.6f, .15f); l(-.05f, .15f); l(-.25f, .95f); l(.6f, -.2f); l(.05f, -.2f); c.close() }
            "balao" -> { p.style = Paint.Style.FILL; c.addRoundRect(RectF(x - .95f * u, y - .75f * u, x + .95f * u, y + .45f * u), .4f * u, .4f * u, Path.Direction.CW); m(-.45f, .35f); l(-.6f, .95f); l(.1f, .4f); c.close() }; "certo" -> { p.strokeWidth = t * .13f; m(-.7f, .1f); l(-.2f, .6f); l(.75f, -.55f) }; "errado" -> { p.strokeWidth = t * .13f; m(-.6f, -.6f); l(.6f, .6f); m(.6f, -.6f); l(-.6f, .6f) }
            "moldura" -> { m(-.9f, -.45f); l(-.9f, -.9f); l(-.45f, -.9f); m(.45f, -.9f); l(.9f, -.9f); l(.9f, -.45f); m(.9f, .45f); l(.9f, .9f); l(.45f, .9f); m(-.45f, .9f); l(-.9f, .9f); l(-.9f, .45f) }; "explode" -> { p.style = Paint.Style.FILL; estrela(12, .66) }; else -> for (i in 0..2) { val a = -.9f + i * .55f; m(a, -.45f); l(a + .45f, 0f); l(a, .45f) } }
        k.drawPath(c, p); p.style = Paint.Style.FILL }
}

/** Os sons do projeto, abertos em arquivos de trabalho. Cada um é convertido uma vez só. */
object Discoteca {
    private val prontos = HashMap<String, Pcm>(); private val fila = Executors.newSingleThreadExecutor(); private val pedidos = HashSet<String>(); val ondas = HashMap<String, FloatArray>(); var aoAbrir: (() -> Unit)? = null; private val tela = android.os.Handler(android.os.Looper.getMainLooper())
    private class Arq(f: File) : Pcm { private val b: ShortBuffer = RandomAccessFile(f, "r").use { r -> r.channel.map(FileChannel.MapMode.READ_ONLY, 0, r.length()).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer() }; override val quadros = b.capacity() / 2
        private var tmp = ShortArray(0); @Synchronized override fun le(pos: Int, q: Int, out: FloatArray) { java.util.Arrays.fill(out, 0, 2 * q, 0f); val a = max(0, pos); val z = min(quadros, pos + q); if (z <= a) return; val n = 2 * (z - a); if (tmp.size < n) tmp = ShortArray(n); b.position(2 * a); b.get(tmp, 0, n); val d = 2 * (a - pos); for (i in 0 until n) out[d + i] = tmp[i] / 32768f } }
    private val VAZIO = PcmMemoria(FloatArray(0))
    fun arq(c: Context, f: String): File = File(File(c.cacheDir, "som").apply { mkdirs() }, "%x_%d.pcm".format(f.hashCode(), f.length))
    fun acha(f: String): Pcm? = if (f.startsWith("som:")) Sonzinhos.som(f.drop(4).toInt()) else synchronized(prontos) { prontos[f] }
    /** abre no fundo; quando fica pronto avisa a tela */
    fun abre(c: Context, f: String) { if (f.startsWith("som:")) { if (f !in ondas) ondas[f] = onda(Sonzinhos.som(f.drop(4).toInt())); return }; synchronized(prontos) { if (f in prontos || !pedidos.add(f)) return }; val a = c.applicationContext; fila.execute { try { agora(a, f) } catch (_: Throwable) { synchronized(prontos) { prontos[f] = VAZIO } }; tela.post { aoAbrir?.invoke() } } }
    fun agora(c: Context, f: String): Pcm { acha(f)?.let { return it }; val g = arq(c, f); if (!g.exists()) converte(c, f, g); val p = Arq(g); val o = onda(p); synchronized(prontos) { prontos[f] = p; ondas[f] = o }; return p }
    private fun converte(c: Context, f: String, g: File) { val t = File(g.path + "." + Thread.currentThread().id); val rs = arrayOfNulls<Reamostra>(2); var mono = Array(2) { FloatArray(0) }
        try { t.outputStream().buffered(1 shl 17).use { o -> var bs = ByteArray(0); fun grava(a: ShortArray, b: ShortArray) { val n = min(a.size, b.size); if (bs.size < 4 * n) bs = ByteArray(4 * n); for (i in 0 until n) { bs[4 * i] = a[i].toByte(); bs[4 * i + 1] = (a[i].toInt() shr 8).toByte(); bs[4 * i + 2] = b[i].toByte(); bs[4 * i + 3] = (b[i].toInt() shr 8).toByte() }; o.write(bs, 0, 4 * n) }
            LeitorAudio.ler(c, Uri.parse(f)) { pcm, q, can, taxa -> val d = if (can > 1) 1 else 0
                if (taxa == TAXA) grava(ShortArray(q) { pcm[it * can] }, ShortArray(q) { pcm[it * can + d] }) else { if (mono[0].size < q) mono = Array(2) { FloatArray(q) }; for (i in 0 until q) { mono[0][i] = pcm[i * can] / 32768f; mono[1][i] = pcm[i * can + d] / 32768f }; for (k in 0..1) if (rs[k] == null) rs[k] = Reamostra(taxa, TAXA); grava(rs[0]!!.junta(mono[0], q), rs[1]!!.junta(mono[1], q)) }; true }
            if (rs[0] != null) grava(rs[0]!!.junta(FloatArray(0), 0, true), rs[1]!!.junta(FloatArray(0), 0, true)) }; t.renameTo(g) } finally { t.delete() } }
    /** 50 alturas por segundo, para desenhar */
    private fun onda(p: Pcm): FloatArray { val n = TAXA / 50; val b = FloatArray(2 * n); return FloatArray(p.quadros / n) { i -> p.le(i * n, n, b); var m = 0f; for (k in b.indices step 6) m = max(m, abs(b[k])); m } }
    /** volume em dB a cada 10 ms, para achar silêncio */
    fun niveis(p: Pcm): FloatArray { val b = FloatArray(960); return FloatArray(p.quadros / 480) { i -> p.le(i * 480, 480, b); var s = 0.0; for (x in b) s += x * x; (10 * Math.log10(s / 960 + 1e-9)).toFloat() } }
    fun limpa(c: Context) { val v = File(c.cacheDir, "som").listFiles() ?: return; val velho = System.currentTimeMillis() - 5L * 24 * 3600 * 1000; v.filter { it.lastModified() < velho }.forEach { it.delete() } }
}

/** Toca a mistura e diz que horas são: a imagem segue o som, então a boca não descola da voz. */
class Tocador(private val mesa: MesaDeSom, private val de: Double) {
    private val buf = max(AudioTrack.getMinBufferSize(TAXA, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT), 2048 * 4)
    @Suppress("DEPRECATION") private val at = AudioTrack(AudioManager.STREAM_MUSIC, TAXA, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT, buf, AudioTrack.MODE_STREAM); @Volatile private var fim = false; private val ts = AudioTimestamp(); private var t0 = 0L; private var q0 = 0.0
    private val fio = Thread({ android.os.Process.setThreadPriority(-16); var n = Math.round(de * TAXA); val f = FloatArray(2048); val s = ShortArray(2048); mesa.pula()
        try { while (!fim) { mesa.mistura(n, 1024, f); for (i in s.indices) s[i] = (f[i] * 32767f).coerceIn(-32768f, 32767f).toInt().toShort(); var k = 0; while (k < 2048 && !fim) { val r = at.write(s, k, 2048 - k); if (r <= 0) { fim = true; break }; k += r }; n += 1024 } } catch (_: IllegalStateException) {} }, "som").apply { at.play(); start() }
    fun agora(): Double { val hj = Novo.relogio(); var q = try { if (at.getTimestamp(ts) && ts.framePosition > 0) ts.framePosition + (System.nanoTime() - ts.nanoTime) / 1e9 * TAXA else (at.playbackHeadPosition.toLong() and 0xFFFFFFFFL).toDouble() } catch (_: IllegalStateException) { q0 }
        // o celular conta aos pulos; o relógio alisa
        if (t0 != 0L && q0 > 0) { val prev = q0 + (hj - t0) / 1e9 * TAXA; if (abs(q - prev) < TAXA * .12) q = prev + (q - prev) * .06 }; t0 = hj; q0 = max(q, 0.0); return de + q0 / TAXA }
    fun para() { fim = true; try { at.pause(); at.flush() } catch (_: IllegalStateException) {}; try { fio.join(300) } catch (_: InterruptedException) {}; at.release() }
}

/** A prévia do modo manual: um fio próprio desenha na placa de vídeo o mesmo que a exportação vai gravar. */
@SuppressLint("ViewConstructor")
class Cinema(c: Context) : TextureView(c), TextureView.SurfaceTextureListener {
    private val sinal = Object(); private var sup: Surface? = null; private var sw = 0; private var sh = 0; private var trocou = false; private var vivo = true; private var sujo = true; @Volatile private var filme = Filme(); @Volatile var escondida = -1; @Volatile private var alvo = 0.0; @Volatile private var toc: Tocador? = null
    private val mesa = MesaDeSom { Discoteca.acha(it) }; val tocando get() = toc != null; var aoErrar: ((Throwable) -> Unit)? = null; var aoParar: (() -> Unit)? = null; private var avisado = false; @Volatile var quadros = 0
    init { surfaceTextureListener = this; isOpaque = false; Thread({ roda() }, "cinema").start() }
    override fun onSurfaceTextureAvailable(s: SurfaceTexture, w: Int, h: Int) = synchronized(sinal) { sup = Surface(s); sw = w; sh = h; trocou = true; sinal.notifyAll() }
    override fun onSurfaceTextureSizeChanged(s: SurfaceTexture, w: Int, h: Int) = synchronized(sinal) { if (w != sw || h != sh) { sup = Surface(s); sw = w; sh = h; trocou = true; sinal.notifyAll() } }
    override fun onSurfaceTextureDestroyed(s: SurfaceTexture): Boolean { synchronized(sinal) { sup = null; trocou = true; sinal.notifyAll(); val ate = System.currentTimeMillis() + 800; while (trocou && vivo && System.currentTimeMillis() < ate) sinal.wait(100) }; return true }
    override fun onSurfaceTextureUpdated(s: SurfaceTexture) {}
    /** a qualidade da prévia mudou: abre a tela de novo no tamanho certo */
    fun requalifica() { synchronized(sinal) { if (sup != null) { trocou = true }; sujo = true; sinal.notifyAll() } }
    private fun acorda() { synchronized(sinal) { sujo = true; sinal.notifyAll() } }
    /** recebe uma cópia: a tela pode continuar mexendo no projeto sem atrapalhar o desenho */
    fun mostra(f: Filme, t: Double = agora()) { val n = f.copia(); filme = n; mesa.filme = n; if (!tocando) alvo = t; acorda() }
    fun vai(t: Double) { if (tocando) pausa(); alvo = t; acorda() }
    fun agora() = toc?.agora()?.coerceAtMost(filme.total) ?: alvo
    fun toca() { if (tocando || filme.total < .05) return; if (alvo > filme.total - .08) alvo = 0.0; try { toc = Tocador(mesa, alvo) } catch (e: Throwable) { aoErrar?.invoke(e) }; acorda() }
    fun pausa() { val x = toc ?: return; alvo = x.agora().coerceIn(0.0, filme.total); toc = null; x.para(); acorda() }
    fun fecha() { pausa(); synchronized(sinal) { vivo = false; sinal.notifyAll() } }
    private fun falhou(e: Throwable) { if (avisado) return; avisado = true; post { aoErrar?.invoke(e) } }
    private fun roda() { var placa: Placa? = null; var est: Estante? = null; var cima: Atelie? = null; fun larga() { est?.solta(); cima?.solta(); try { placa?.solta() } catch (_: Throwable) {}; est = null; cima = null; placa = null }
        while (true) try { val s: Surface?; val w: Int; val h: Int; val nova: Boolean
            synchronized(sinal) { while (vivo && !trocou && !(sujo && placa != null) && !(tocando && placa != null)) sinal.wait(); if (!vivo) { larga(); return }; s = sup; w = sw; h = sh; nova = trocou; sujo = false; if (nova) larga(); trocou = false; sinal.notifyAll() }
            if (nova) { if (s == null || w < 2 || h < 2) continue; val k = Leve.divide; val lw = max(2, w / k); val lh = max(2, h / k); surfaceTexture?.setDefaultBufferSize(lw, lh); val p = Placa(s, lw, lh, false); placa = p; est = Estante(context, p, false) { acorda() }; cima = Atelie(context) }
            val p = placa ?: continue; val e = est!!; val f = filme; val x = toc; val t = if (x != null) x.agora() else alvo
            if (x != null && t >= f.total) { post { if (toc === x) { pausa(); alvo = 0.0; acorda(); aoParar?.invoke() } }; Thread.sleep(30); continue }
            val tt = min(t, max(0.0, f.total - .001)); e.vira(); val c = cima!!; c.escondida = escondida; val ok = p.quadro(f, tt, c) { q, a, k -> e.pega(q, a, k) }; e.erro?.let { falhou(it); e.erro = null }
            // o próximo clipe já abre antes da hora, para o corte sair sem parar
            e.adianta(f, tt)
            if (ok) { p.manda(); quadros++ } else if (x != null) Thread.sleep(6)
        } catch (e: Throwable) { falhou(e); larga(); synchronized(sinal) { sup = null; if (!vivo) return } } }
}
