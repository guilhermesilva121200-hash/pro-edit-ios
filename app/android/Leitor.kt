package br.proedit

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.SurfaceTexture
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Handler
import android.os.HandlerThread
import android.view.Surface
import proedit.core.*
import java.io.File
import java.io.IOException
import kotlin.math.max

/** Abre um vídeo e entrega o quadro de qualquer instante. Decodifica num fio próprio, para a prévia não engasgar. */
class Leitor(private val c: Context, val fonte: String, val tex: Int, private val exporta: Boolean = false, private val acorda: () -> Unit) {
    private val st = SurfaceTexture(tex); private val sup = Surface(st); private val trava = Object(); private var pedido = -1.0; private var feito = -2.0; private var fim = false; private var mandados = 0; private var chegou = 0; private var usados = 0
    private var serie = 0; private var serieFeita = 0; private var exige = 1; private var mandadosFeito = 0
    var dono = ""; var marcado = 0L; private var novo = true; @Volatile var erro: Throwable? = null; @Volatile var w = 0; @Volatile var h = 0; @Volatile var gira = 0; private val mt = FloatArray(16)
    private val ex = MediaExtractor(); private var dec: MediaCodec? = null; private var acabou = false; private var entrou = false; private var pend = -1; private var pendUs = 0L; private var atual = -1L; private val info = MediaCodec.BufferInfo()
    private val aviso = HandlerThread("quadros").apply { start() }
    init { st.setOnFrameAvailableListener({ synchronized(trava) { chegou++; trava.notifyAll() }; acorda() }, Handler(aviso.looper)); Thread({ roda() }, "leitor").start() }
    val perto get() = pedido
    fun pede(t: Double) = synchronized(trava) { if (t != pedido) { pedido = t; serie++; trava.notifyAll() } }
    /** passa a servir outro clipe do mesmo arquivo: o que está na tela não vale mais */
    fun troca(d: String) = synchronized(trava) { dono = d; novo = true; exige = serie + 1; pedido = -1.0 }
    /** só na exportação: espera o quadro certo chegar */
    fun espera(t: Double) { pede(t); synchronized(trava) { val ate = System.nanoTime() + 15_000_000_000L; while (erro == null && (feito != t || chegou < mandados)) { if (Tarefa.parar) throw Parado(); if (System.nanoTime() > ate) throw IOException("Um quadro do vídeo não chegou."); trava.wait(200) } }; erro?.let { throw it } }
    /** na placa de vídeo: pega o que chegou. Falso = ainda não tem imagem deste clipe */
    fun atualiza(): Boolean { val n: Int; synchronized(trava) { n = chegou; if (novo && serieFeita >= exige && chegou >= mandadosFeito && mandados > 0) novo = false }; while (usados < n) { st.updateTexImage(); usados++ }; if (usados == 0 || novo) return false; st.getTransformMatrix(mt); return true }
    fun imagem() = Imagem(tex, true, mt, gira, w, h, false, us)
    /** instante, no arquivo, do quadro que está na textura agora (microssegundos) */
    val us get() = st.timestamp / 1000
    fun fecha() { synchronized(trava) { fim = true; trava.notifyAll() } }

    private fun roda() {
        try { abre(); while (true) { val t: Double; val q: Int; synchronized(trava) { while (!fim && (pedido < 0 || pedido == feito)) trava.wait(); t = pedido; q = serie; if (fim) return }; val r = leva(t); synchronized(trava) { feito = r; serieFeita = q; mandadosFeito = mandados; trava.notifyAll() }; acorda() }
        } catch (e: Throwable) { if (!fim) { erro = e; synchronized(trava) { trava.notifyAll() }; acorda() } }
        finally { try { dec?.stop() } catch (_: Throwable) {}; dec?.release(); ex.release(); sup.release(); st.release(); aviso.quit() }
    }
    private fun abre() {
        try { ex.setDataSource(c, Uri.parse(if (exporta) fonte else Leve.troca(fonte)), null) } catch (e: Exception) { throw IOException("Não consegui abrir um dos vídeos do projeto. Ele foi apagado ou movido?") }; val f = ex.acha("video/"); if (f < 0) throw IOException("Esse arquivo não tem imagem."); ex.selectTrack(f); val fmt = ex.getTrackFormat(f)
        val g = ((fmt.num(MediaFormat.KEY_ROTATION, 0) % 360) + 360) % 360; val a = fmt.getInteger(MediaFormat.KEY_WIDTH); val b = fmt.getInteger(MediaFormat.KEY_HEIGHT); gira = g; if (g == 90 || g == 270) { w = b; h = a } else { w = a; h = b }
        fmt.setInteger(MediaFormat.KEY_ROTATION, 0); if (fmt.num("color-transfer", 3).let { it == 6 || it == 7 }) fmt.setInteger("color-transfer-request", 3)
        val d = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME)); dec = d; d.configure(fmt, sup, null, 0); d.start() }
    private fun leva(t0: Double): Double {
        val d = dec!!; var t = t0; var alvo = Math.round(t * 1e6) + 2000; var cand = -1; var candUs = 0L; var mostrou = atual >= 0
        if (atual < 0 || alvo < atual || alvo > max(atual, if (pend >= 0) pendUs else 0) + 1_200_000) { if (atual >= 0 || pend >= 0) { d.flush(); pend = -1 }; ex.seekTo(alvo, MediaExtractor.SEEK_TO_PREVIOUS_SYNC); entrou = false; acabou = false; mostrou = false }
        while (true) {
            synchronized(trava) { if (fim) return t; val p = pedido; if (p > t && p < t + 1) { t = p; alvo = Math.round(t * 1e6) + 2000 } }
            if (pend < 0) { if (acabou || !tira()) break }
            if (pendUs <= alvo) { if (cand >= 0) d.releaseOutputBuffer(cand, false); cand = pend; candUs = pendUs; pend = -1 } else break }
        if (cand < 0 && !mostrou && pend >= 0) { cand = pend; candUs = pendUs; pend = -1 }
        if (cand >= 0) { synchronized(trava) { mandados++ }; d.releaseOutputBuffer(cand, true); atual = candUs } else if (!mostrou && atual < 0) throw IOException("O celular não conseguiu ler a imagem desse vídeo.")
        return t }
    /** próximo quadro decodificado; falso quando o arquivo acaba */
    private fun tira(): Boolean { val d = dec!!; var parado = 0
        while (true) { if (fim) return false
            if (!entrou) { val i = d.dequeueInputBuffer(0); if (i >= 0) { val n = ex.readSampleData(d.getInputBuffer(i), 0); if (n < 0) { d.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); entrou = true } else { d.queueInputBuffer(i, 0, n, ex.sampleTime, 0); ex.advance() } } }
            val o = d.dequeueOutputBuffer(info, 4000); if (o == MediaCodec.INFO_TRY_AGAIN_LATER) { if (++parado > 1500) throw IOException("O celular travou lendo o vídeo."); continue }; if (o < 0) continue; parado = 0
            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) acabou = true
            if (info.size <= 0) { d.releaseOutputBuffer(o, false); if (acabou) return false; continue }
            pend = o; pendUs = info.presentationTimeUs; return true } }
}

/** Os vídeos e fotos abertos agora. Fica no fio da placa de vídeo. */
class Estante(private val c: Context, private val placa: Placa, private val exporta: Boolean, private val acorda: () -> Unit) {
    private val leitores = ArrayList<Leitor>(); private class F(val i: Imagem, var marcado: Long); private val fotos = HashMap<String, F>(); private var n = 0L; var erro: Throwable? = null
    private var leve = Leve.versao
    fun vira() { n++; if (!exporta && leve != Leve.versao) { leve = Leve.versao; for (l in leitores.toList()) larga(l) }; val velhos = leitores.filter { n - it.marcado > 45 }; for (l in velhos) larga(l); fotos.entries.removeAll { (_, f) -> (n - f.marcado > 400).also { if (it) placa.apaga(f.i.id) } } }
    private fun larga(l: Leitor) { l.fecha(); leitores.remove(l); placa.apaga(l.tex) }
    private fun leitor(dono: String, p: Peca, s: Double): Leitor { leitores.firstOrNull { it.dono == dono && it.fonte == p.fonte }?.let { return it }
        // aproveita um que já esteja aberto no mesmo arquivo e que ninguém usou neste quadro
        leitores.filter { it.fonte == p.fonte && n - it.marcado > 1 && it.erro == null }.minByOrNull { val d = s - it.perto; if (d in -.05..1.0) 0.0 else 1.0 }?.let { it.troca(dono); return it }
        while (leitores.size >= 5) { val v = leitores.minByOrNull { it.marcado }!!; if (n - v.marcado < 1) break; larga(v) }
        return Leitor(c, p.fonte, placa.textura(true), exporta, acorda).also { it.dono = dono; leitores += it } }
    /** abre antes da hora o que vai aparecer. s = segundo do arquivo (ou do miolo, se for composto) */
    fun prepara(f: Filme, p: Peca, s: Double, caminho: String = "") { val sub = f.miolo(p); if (sub != null) { val t = s.coerceIn(0.0, max(0.0, sub.total - .001)); val c = "$caminho/${p.id}"; sub.principal.getOrNull(sub.em(t))?.let { q -> prepara(sub, q, max(0.0, q.noArquivo(t - sub.inicio(q))), c) }; for (q in sub.camadas) if (q.imagem && t >= q.ini && t < q.ini + q.dur) prepara(sub, q, q.noArquivo(t - q.ini), c); return }
        if (p.tipo == Tipo.VIDEO) leitor("$caminho/${p.id}", p, s).let { it.marcado = n; it.pede(s) } else if (p.tipo == Tipo.FOTO) foto(p.fonte) }
    /** o próximo clipe e as próximas camadas já abrem antes da hora, também dentro dos compostos: assim nenhum corte segura a imagem */
    fun adianta(f: Filme, t: Double, caminho: String = "") { if (f.principal.isEmpty()) return; val k = f.em(t); val q = f.principal[k]; val a = f.inicio(q); val falta = a + q.dur - t
        f.principal.getOrNull(k + 1)?.let { x -> val d = f.duraTroca(k + 1) / 2; if (falta - d in 0.0..1.0) prepara(f, x, max(0.0, x.noArquivo(-d)), caminho) }
        for (z in f.camadas) if (z.imagem && z.ini > t && z.ini - t < 1.0) prepara(f, z, z.de, caminho)
        f.miolo(q)?.let { adianta(it, q.noArquivo(t - a).coerceIn(0.0, max(0.0, it.total - .001)), "$caminho/${q.id}") }; for (z in f.camadas) if (t >= z.ini && t < z.ini + z.dur) f.miolo(z)?.let { adianta(it, z.noArquivo(t - z.ini).coerceIn(0.0, max(0.0, it.total - .001)), "$caminho/${z.id}") } }
    fun pega(p: Peca, s: Double, caminho: String): Imagem? { if (p.tipo == Tipo.FOTO) return foto(p.fonte)
        val l = leitor("$caminho/${p.id}", p, s); l.marcado = n; if (exporta && (lisas > 0 || p.lisa)) lisa(l, p, s)?.let { return it }; if (exporta) l.espera(s) else l.pede(s); l.erro?.let { erro = it; return Imagem(foto("").id, false, null, 0, 16, 16) }; return if (l.atualiza()) l.imagem().let { i -> val pedido = (s * 1e6).toLong(); if (p.gente > 0 && !exporta && kotlin.math.abs(i.us - pedido) > 700_000L) Imagem(i.id, i.ext, i.st, i.gira, i.w, i.h, i.daPlaca, pedido) else i } else null }
    /** quadros por segundo da exportação lisa: 0 desligado. Só calcula quadro novo quando o vídeo tem menos quadros do que a exportação pede */
    var lisas = 0; var fpsDe: (Peca) -> Int = { 30 }; private var saida = 30; fun exportaEm(fps: Int, tudo: Boolean) { saida = fps; lisas = if (tudo) fps else 0 }
    private class Dupla(val a: String, val b: String) { var ta = -1L; var tb = -1L; var troca = false; var acabou = false; val na get() = if (troca) b else a; val nb get() = if (troca) a else b; var ia: IntArray? = null; var ib: IntArray? = null; var w = 0; var h = 0 }
    private val duplas = HashMap<String, Dupla>(); private val suave = Suave(placa)
    /** o quadro que estaria entre dois quadros do vídeo, seguindo o movimento de cada parte da imagem. Nulo = não precisa */
    private fun lisa(l: Leitor, p: Peca, s: Double): Imagem? { val fps = fpsDe(p).coerceAtLeast(10); if (saida <= fps * p.vel * 1.08) return null; val passo = 1.0 / fps; val us = Math.round(s * 1e6); val d = duplas.getOrPut(l.dono) { Dupla("la${l.dono}", "lb${l.dono}") }
        fun le(t: Double): Long { l.espera(t); l.erro?.let { throw it }; if (!l.atualiza()) throw java.io.IOException("Um quadro do vídeo não chegou."); return l.us }
        fun copia(nome: String): IntArray { val i = l.imagem(); d.w = i.w; d.h = i.h; return suave.copia(i, nome) }
        fun proximo() { var t = d.ta / 1e6 + passo; d.acabou = true; d.tb = -1; for (k in 0 until 6) { val u = le(t); if (u > d.ta + 500) { d.tb = u; d.ib = copia(d.nb); d.acabou = false; break }; t += passo * .5 } }
        val dentro = d.ta in 0..us + 1500 && (d.acabou && us < d.ta + 300_000 || us < d.tb); if (!dentro) { if (d.ta >= 0 && !d.acabou && us >= d.tb && us < d.tb + (passo * 1.5e6).toLong()) { d.troca = !d.troca; d.ta = d.tb; val x = d.ia; d.ia = d.ib; d.ib = x; proximo(); if (!d.acabou && us >= d.tb) d.ta = -1 } else d.ta = -1 }
        if (d.ta < 0) { d.ta = le(s); d.ia = copia(d.na); proximo() }
        val a = d.ia!!; suave.usa(d.na, a); val b = d.ib; if (d.acabou || b == null || d.tb - d.ta > 125_000) return Imagem(a[1], false, null, 0, d.w, d.h, true, d.ta); suave.usa(d.nb, b); val t = (us - d.ta).toDouble() / (d.tb - d.ta)
        return if (t < .04) Imagem(a[1], false, null, 0, d.w, d.h, true, d.ta) else if (t > .96) Imagem(b[1], false, null, 0, d.w, d.h, true, d.tb) else Imagem(suave.meio(a, b, t, "lm${l.dono}")[1], false, null, 0, d.w, d.h, true, us) }
    private fun foto(f: String): Imagem { fotos[f]?.let { it.marcado = n; return it.i }; val b = (if (f.isEmpty()) null else BitmapFactory.decodeFile(Uri.parse(f).path)) ?: Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888); val i = Imagem(placa.foto(b), false, null, 0, b.width, b.height); b.recycle(); fotos[f] = F(i, n); return i }
    fun solta() { leitores.toList().forEach { it.fecha() }; leitores.clear() }
}
