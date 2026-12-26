package br.proedit

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.SurfaceTexture
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.view.Surface
import proedit.core.*
import java.util.concurrent.Executors
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/** Uma amostra: o que muda no projeto e em que instantes tirar os quadros (contados do começo da peça). Um instante só = parada. */
class Opcao(val tempos: List<Double>, val inteira: Boolean = false, val muda: (Filme, Peca) -> Unit)

/** Desenha o próprio projeto, pequenininho, com cada opção já aplicada. Usa a mesma placa da prévia e da exportação, num fio à parte e sem prender leitor de vídeo:
 *  cada clipe aparece parado no quadro em que o ponteiro está, e o que anda é o efeito. */
class Amostras(private val c: Context, private val f: Filme, private val id: Int, private val hora: Double, private val cenas: List<Pair<Int, Opcao>>, private val cada: (Int, List<Bitmap>) -> Unit) {
    @Volatile private var fim = false; private val tela = android.os.Handler(android.os.Looper.getMainLooper())
    private var placa: Placa? = null; private var cima: Atelie? = null; private val postas = HashMap<String, Imagem>(); private val quando = HashMap<String, Double>(); private var tw = 0; private var th = 0; private var alvoX = .5; private var alvoY = .5
    init { fila.execute { if (!fim) try { roda() } catch (_: Throwable) {} finally { larga() } } }
    fun para() { fim = true }
    private fun larga() { cima?.solta(); cima = null; try { placa?.solta() } catch (_: Throwable) {}; placa = null; postas.clear() }
    private fun arma(w: Int, h: Int) { if (placa != null && w == tw && h == th) return; larga(); val s = SurfaceTexture(0); s.setDefaultBufferSize(w, h); placa = Placa(Surface(s), w, h, false); cima = Atelie(c); tw = w; th = h }
    private fun roda() { val p = f.acha(id); val cheio = if (p == null) 1.0 else tamanho(p)
        for ((i, z) in cenas) { if (fim) return; val g = f.copia(); val q = g.acha(id); if (q == null) { z.muda(g, g.geral) } else z.muda(g, q); g.arruma(); val (fw, fh) = g.tela; val aumenta = if (z.inteira) 1.0 else (.92 / cheio).coerceIn(1.0, 2.6)
            val e = (if (z.inteira) min(W.toDouble() / fw, H.toDouble() / fh) else max(W.toDouble() / fw, H.toDouble() / fh)) * aumenta; arma(max(16, ceil(fw * e).toInt()), max(16, ceil(fh * e).toInt())); val l = ArrayList<Bitmap>(); val a = if (q == null) 0.0 else g.inicio(q)
            for (u in z.tempos) { if (fim) return; val t = (if (q == null) hora else a + u.coerceIn(0.0, max(0.0, q.dur - .002))).coerceIn(0.0, max(0.0, g.total - .001)); if (!placa!!.quadro(g, t, cima!!) { x, s, k -> pega(x, s, k) }) continue
                val cw = min(W, tw); val ch = min(H, th); val x = (alvoX * tw - cw / 2).toInt().coerceIn(0, tw - cw); val y = (alvoY * th - ch / 2).toInt().coerceIn(0, th - ch); val b = placa!!.foto(x, y, cw, ch); l += if (!z.inteira) b else Bitmap.createBitmap(W, H, Bitmap.Config.RGB_565).also { m -> android.graphics.Canvas(m).run { drawRect(0f, 0f, W.toFloat(), H.toFloat(), android.graphics.Paint().apply { color = 0xFF2A2D31.toInt() }); drawBitmap(b, (W - cw) / 2f, (H - ch) / 2f, null) } } }
            tela.post { if (!fim) cada(i, l) } } }
    /** quanto da tela a peça ocupa, e onde está o meio dela */
    private fun tamanho(p: Peca): Double { val (fw, fh) = f.tela; val u = (hora - f.inicio(p)).coerceIn(0.0, p.dur); val z = p.base(u); if (p.tipo == Tipo.AJUSTE || f.ehPrincipal(p.id)) { alvoY = .45; return 1.0 }; alvoX = (.5 + z.x).coerceIn(0.0, 1.0); alvoY = (.5 + z.y).coerceIn(0.0, 1.0)
        val m = f.meios[p.fonte]; return if (p.imagem && m != null) { val (lw, lh) = Medida.tamanho(p, m.w, m.h, fw, fh, p.cheio); max(lw * z.esc / fw, min(1.0, lh * z.esc / fh)) } else if (p.tipo == Tipo.FIGURA) (if (Objeto.eh(p.texto)) .5 else .36) * z.esc else if (p.tipo == Tipo.DESENHO) 1.0 else .9 }
    private fun pega(p: Peca, s0: Double, caminho: String): Imagem? { val ch = "$caminho/${p.id} ${p.fonte}"; val s = quando.getOrPut(ch) { val u = if (caminho.isEmpty()) (hora - f.inicio(f.acha(p.id) ?: p)).coerceIn(0.0, max(0.0, p.dur - .04)) else -1.0; if (u < 0) s0 else max(0.0, p.noArquivo(u)) }
        return postas.getOrPut(ch) { val b = quadro(p, s) ?: Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888); Imagem(placa!!.foto(b), false, null, 0, f.meios[p.fonte]?.w?.takeIf { it > 0 } ?: b.width, f.meios[p.fonte]?.h?.takeIf { it > 0 } ?: b.height, false, if (p.tipo == Tipo.FOTO) 0L else (s * 1e6).toLong()) } }
    private fun quadro(p: Peca, s: Double): Bitmap? { val k = "${p.fonte} ${(s * 20).toInt()}"; synchronized(guardados) { guardados[k]?.let { return it } }; val b = try { if (p.tipo == Tipo.FOTO) { val o = BitmapFactory.Options(); o.inJustDecodeBounds = true; BitmapFactory.decodeFile(Uri.parse(p.fonte).path, o); var n = 1; while (max(o.outWidth, o.outHeight) / n > 1100) n *= 2; BitmapFactory.decodeFile(Uri.parse(p.fonte).path, BitmapFactory.Options().apply { inSampleSize = n }) } else { val r = MediaMetadataRetriever(); try { r.setDataSource(c, Uri.parse(p.fonte)); r.getFrameAtTime((s * 1e6).toLong(), MediaMetadataRetriever.OPTION_CLOSEST) } finally { r.release() } } } catch (_: Throwable) { null } ?: return null
        val e = min(1f, 720f / max(b.width, b.height)); val m = if (e < 1f) Bitmap.createScaledBitmap(b, max(1, (b.width * e).toInt()), max(1, (b.height * e).toInt()), true) else b; synchronized(guardados) { guardados[k] = m }; return m }
    companion object { const val W = 168; const val H = 188; private val fila = Executors.newSingleThreadExecutor { r -> Thread(r, "amostras").apply { priority = Thread.MIN_PRIORITY; isDaemon = true } }
        private val guardados = object : LinkedHashMap<String, Bitmap>(16, .75f, true) { override fun removeEldestEntry(e: MutableMap.MutableEntry<String, Bitmap>?) = size > 12 } }
}
