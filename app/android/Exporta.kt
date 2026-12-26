package br.proedit

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.SurfaceTexture
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.opengl.*
import android.os.Environment
import android.os.Handler
import android.os.HandlerThread
import android.provider.MediaStore
import android.view.Surface
import proedit.core.*
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class Resultado(val uri: Uri, val resumo: String)

/** O que os dois modos usam para gravar: escolher o gravador do celular e guardar na galeria. */
open class Gravador(protected val c: Context, private val compativel: Boolean) {
    protected class Som(val fmt: MediaFormat, val tam: IntArray, val pts: LongArray)
    protected class Escolha(val nome: String, val mime: String, val w: Int, val h: Int)

    /** do melhor para o mais compatível: H.265 de hardware, H.264 de hardware; tamanho original, depois Full HD */
    protected fun escolhas(w: Int, h: Int): List<Escolha> {
        val todos = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.filter { it.isEncoder }
        fun programa(n: String) = n.startsWith("OMX.google.") || n.startsWith("c2.android.") || n.contains(".sw.")
        val esc = min(1.0, 1920.0 / max(w, h)); val meio = min(1.0, 2560.0 / max(w, h)); val tamanhos = listOf(w to h, (w * meio).roundToInt() to (h * meio).roundToInt(), (w * esc).roundToInt() to (h * esc).roundToInt()).distinct(); val out = mutableListOf<Escolha>()
        for ((tw, th) in tamanhos) for (soft in listOf(false, true)) for (mime in if (compativel) listOf(MediaFormat.MIMETYPE_VIDEO_AVC) else listOf(MediaFormat.MIMETYPE_VIDEO_HEVC, MediaFormat.MIMETYPE_VIDEO_AVC)) for (i in todos) {
            if (programa(i.name) != soft || (soft && mime == MediaFormat.MIMETYPE_VIDEO_HEVC)) continue
            if (i.supportedTypes.none { it.equals(mime, true) }) continue
            val cap = try { i.getCapabilitiesForType(mime) } catch (_: Throwable) { continue }
            if (MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface !in cap.colorFormats) continue
            val v = cap.videoCapabilities ?: continue; val aw = tw / v.widthAlignment * v.widthAlignment; val ah = th / v.heightAlignment * v.heightAlignment
            if (try { v.isSizeSupported(aw, ah) } catch (_: Throwable) { false }) out += Escolha(i.name, mime, aw, ah)
        }
        return out
    }

    protected fun abreEnc(w: Int, h: Int, fps: Int, taxaOrig: Int, orig: MediaFormat, inteiros: Boolean = false, pede: Int = 0): Triple<MediaCodec, Escolha, Int> {
        var ultimo: Throwable? = null
        for (e in escolhas(w, h)) for (caprichado in listOf(true, false)) {
            val hevc = e.mime == MediaFormat.MIMETYPE_VIDEO_HEVC; val px = e.w.toDouble() * e.h * fps
            // pelo menos tão bom quanto o que saiu da câmera
            var br = if (hevc) max(px * 0.26, taxaOrig * 0.9) else max(px * 0.36, taxaOrig * 1.1); br = min(br, if (hevc) 60e6 else 80e6); if (pede > 0) br = pede * 1e6
            var enc: MediaCodec? = null
            try {
                enc = MediaCodec.createByCodecName(e.nome); val cap = enc.codecInfo.getCapabilitiesForType(e.mime)
                val taxa = cap.videoCapabilities.bitrateRange.clamp(br.toInt())
                val f = MediaFormat.createVideoFormat(e.mime, e.w, e.h); f.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                f.setInteger(MediaFormat.KEY_BIT_RATE, taxa); f.setInteger(MediaFormat.KEY_FRAME_RATE, fps); f.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, if (inteiros) 0 else 1)
                if (caprichado) {
                    if (cap.encoderCapabilities.isBitrateModeSupported(MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR)) f.setInteger(MediaFormat.KEY_BITRATE_MODE, MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR)
                    if (!hevc) cap.profileLevels.filter { it.profile == MediaCodecInfo.CodecProfileLevel.AVCProfileHigh }.maxByOrNull { it.level }?.let { f.setInteger(MediaFormat.KEY_PROFILE, it.profile); f.setInteger("level", it.level) }
                    f.setInteger("color-standard", orig.num("color-standard", 1).let { if (it == 6) 1 else it }); f.setInteger("color-range", 2); f.setInteger("color-transfer", 3)
                }
                enc.configure(f, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                return Triple(enc, e, taxa)
            } catch (x: Throwable) { ultimo = x; enc?.release() }
        }
        throw IOException("Nenhum gravador de vídeo do celular aceitou ${w}x$h.", ultimo)
    }

    protected fun guarda(f: File, nome: String): Uri {
        val v = ContentValues(); v.put("_display_name", nome); v.put("mime_type", if (nome.endsWith(".mov")) "video/quicktime" else "video/mp4"); val r = c.contentResolver
        if (Novo.sdk >= 29) {
            v.put("relative_path", "Movies/Pro Edit"); v.put("is_pending", 1)
            val u = r.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, v) ?: throw IOException("A galeria recusou o vídeo.")
            try { r.openOutputStream(u)!!.use { o -> FileInputStream(f).use { it.copyTo(o, 1 shl 18) } } } catch (e: Throwable) { r.delete(u, null, null); throw IOException("Faltou espaço para guardar o vídeo?", e) }
            v.clear(); v.put("is_pending", 0); r.update(u, v, null, null); return u
        }
        @Suppress("DEPRECATION") val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "Pro Edit"); dir.mkdirs(); val d = File(dir, nome); f.copyTo(d, true)
        v.put("_data", d.path); return r.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, v) ?: throw IOException("A galeria recusou o vídeo.")
    }
    /** o som de um projeto da linha do tempo, com todas as faixas somadas */
    protected fun misturaSom(f: Filme, arq: File, volta: Boolean): Som? {
        val fontes = LinkedHashSet<String>(); fun junta(g: Filme) { for (p in g.principal + g.camadas) if ((p.video || p.tipo == Tipo.SOM) && !p.mudo && p.volume > 0) { val m = g.miolo(p); if (m != null) junta(m) else fontes += p.fonte } }; junta(f); for ((i, x) in fontes.withIndex()) { Tarefa.avisa(i * 5 / fontes.size, "Preparando o som…"); if (!x.startsWith("som:")) try { Discoteca.agora(c, x) } catch (e: IOException) { if (f.meios[x]?.som != false) throw e } }
        val mesa = MesaDeSom { Discoteca.acha(it) }; mesa.filme = f; val total = Math.round(f.total * TAXA); val fl = FloatArray(2048); val info = MediaCodec.BufferInfo(); val tam = ArrayList<Int>(); val pts = ArrayList<Long>(); var fmt: MediaFormat? = null
        // ao contrário: o som inteiro na memória, virado
        val tudo = if (volta) ShortArray((2 * total).toInt()).also { o -> var n = 0L; while (n < total) { mesa.mistura(n, 1024, fl); for (i in 0 until min(1024L, total - n).toInt()) { val d = 2 * (total - 1 - n - i).toInt(); o[d] = (fl[2 * i] * 32767).toInt().toShort(); o[d + 1] = (fl[2 * i + 1] * 32767).toInt().toShort() }; n += 1024 } } else null
        val e = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC); val out = arq.outputStream().buffered(1 shl 16)
        try { val mf = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, TAXA, 2); mf.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC); mf.setInteger(MediaFormat.KEY_BIT_RATE, 256000); mf.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384); e.configure(mf, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE); e.start()
            var n = 0L; var fim = false; var vazias = 0
            while (true) { if (Tarefa.parar) throw Parado()
                if (!fim) { val k = e.dequeueInputBuffer(2000); if (k >= 0) { val b = e.getInputBuffer(k); b.clear(); b.order(ByteOrder.nativeOrder()); val q = min(1024L, total - n).toInt().coerceAtMost(b.remaining() / 4)
                    if (q > 0) { val sb = b.asShortBuffer(); if (tudo != null) sb.put(tudo, (2 * n).toInt(), 2 * q) else { mesa.mistura(n, q, fl); for (i in 0 until 2 * q) sb.put(i, (fl[i] * 32767f).coerceIn(-32768f, 32767f).toInt().toShort()) } }
                    fim = n + q >= total; e.queueInputBuffer(k, 0, q * 4, n * 1_000_000 / TAXA, if (fim) MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0); n += q; if (n % (1024 * 64) == 0L) Tarefa.avisa(5 + (4 * n / max(1, total)).toInt(), "Misturando o som…") } }
                while (true) { val o = e.dequeueOutputBuffer(info, if (fim) 10000 else 0); if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { fmt = e.outputFormat; continue }; if (o < 0) { if (fim && ++vazias > 500) throw IOException("O celular travou gravando o som."); break }; vazias = 0
                    if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) { val b = ByteArray(info.size); e.getOutputBuffer(o).let { it.position(info.offset); it.get(b) }; out.write(b); tam += b.size; pts += info.presentationTimeUs }
                    e.releaseOutputBuffer(o, false); if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) { out.flush(); return Som(fmt ?: throw IOException("O celular não gravou o som."), tam.toIntArray(), pts.toLongArray()) } } }
        } finally { out.close(); try { e.stop() } catch (_: Throwable) {}; e.release() } }

    companion object {
        /** a taxa que o modo automático usa, em Mb/s */
        fun taxaBoa(w: Int, h: Int, fps: Int, h264: Boolean) = Math.round(min(w.toDouble() * h * fps * (if (h264) .36 else .26), if (h264) 80e6 else 60e6) / 1e6).toInt().coerceAtLeast(1)
        fun aceita(w: Int, h: Int, h264: Boolean): Boolean = try { MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.any { i -> i.isEncoder && i.supportedTypes.any { t -> (t.equals(MediaFormat.MIMETYPE_VIDEO_AVC, true) || !h264 && t.equals(MediaFormat.MIMETYPE_VIDEO_HEVC, true)) && i.getCapabilitiesForType(t).videoCapabilities?.let { v -> v.isSizeSupported(w / v.widthAlignment * v.widthAlignment, h / v.heightAlignment * v.heightAlignment) } == true } } } catch (_: Throwable) { true }
    }
}

/** o que a pessoa escolhe na hora de exportar, igual nos três modos. taxa em Mb/s, 0 = automática */
class Saida { var lado = 1080; var fps = 0; var compat = true; var mov = false; var taxa = 0; var lisa = false; fun copia() = Saida().also { it.lado = lado; it.fps = fps; it.compat = compat; it.mov = mov; it.taxa = taxa; it.lisa = lisa } }

class Exporta(c: Context, private val pr: Projeto, private val s: Saida, private val meio: Meio) : Gravador(c, s.compat) {
    private val uri = Uri.parse(pr.video); private val cena = Cena(pr); private val tr = cena.tr; private val mapa = cena.mapa
    private val ti = cena.imagem; private val mi = cena.mapaImagem   // cortes da imagem: iguais aos do som, menos no J-cut

    fun fazer(): Resultado {
        if (tr.isEmpty()) throw IOException("Não sobrou nada no vídeo: traga algum trecho de volta.")
        val t0 = System.nanoTime(); val som = File(c.cacheDir, "som.aac"); val saida = File(c.cacheDir, "pronto.mp4"); saida.delete()
        try {
            Tarefa.avisa(0, "Preparando o som…")
            val a = if (pr.musica.isEmpty() || pr.musVol <= 0) codificaSom(som) else misturaSom(Filme.doAutomatico(pr, meio), som, false) ?: codificaSom(som)
            val v = video(a, som, saida); if (s.mov) Mov.marca(saida)
            Tarefa.avisa(99, "Guardando na galeria…")
            val nome = "ProEdit_" + java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(java.util.Date()) + if (s.mov) ".mov" else ".mp4"
            val mb = saida.length() / 1e6; val u = guarda(saida, nome)
            val g = (System.nanoTime() - t0) / 1e9
            return Resultado(u, "$v\n%.0f MB, %.0f Mb/s de média\nExportou em %d min %02d s".format(mb, mb * 8 / mapa.total, (g / 60).toInt(), (g % 60).toInt()))
        } finally { som.delete(); saida.delete() }
    }

    // ---------- som ----------

    private fun codificaSom(arq: File): Som {
        var enc: MediaCodec? = null; var corta: CortaSom? = null; var fmt: MediaFormat? = null; val info = MediaCodec.BufferInfo()
        val tam = ArrayList<Int>(); val pts = ArrayList<Long>(); var quadros = 0L; var taxaFinal = 48000; var can = 2
        val out = arq.outputStream().buffered(1 shl 16)
        try {
            fun escoa(fim: Boolean) { val e = enc ?: return; var vazias = 0
                while (true) { val o = e.dequeueOutputBuffer(info, if (fim) 10000 else 0)
                    if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { fmt = e.outputFormat; continue }
                    if (o < 0) { if (o == MediaCodec.INFO_TRY_AGAIN_LATER) { if (!fim) return; if (++vazias > 500) throw IOException("O celular travou gravando o som.") }; continue }
                    if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) { val b = ByteArray(info.size); e.getOutputBuffer(o).let { it.position(info.offset); it.get(b) }; out.write(b); tam += b.size; pts += info.presentationTimeUs }
                    e.releaseOutputBuffer(o, false); if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return } }
            fun poe(x: ShortArray, qtd: Int, fim: Boolean) { val e = enc!!; var i = 0
                while (i < qtd || fim) { val k = e.dequeueInputBuffer(10000); escoa(false); if (Tarefa.parar) throw Parado(); if (k < 0) continue
                    val b = e.getInputBuffer(k); b.clear(); b.order(ByteOrder.nativeOrder()); val q = min((qtd - i) / can, b.remaining() / 2 / can) * can
                    b.asShortBuffer().put(x, i, q); e.queueInputBuffer(k, 0, q * 2, quadros * 1_000_000 / taxaFinal, if (fim) MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0)
                    quadros += q / can; i += q; if (fim) return } }
            var dois = ShortArray(0); var lidos = 0L; var sonoros: Sonoros? = null; var foram = 0L
            LeitorAudio.ler(c, uri) { pcm, q, canais, taxa ->
                if (enc == null) {
                    taxaFinal = taxa; can = min(canais, 2); corta = CortaSom(tr, taxa, can); if (cena.golpes.isNotEmpty()) sonoros = Sonoros(cena.golpes, taxa, can)
                    val f = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, taxa, can); f.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                    f.setInteger(MediaFormat.KEY_BIT_RATE, if (can == 2) 256000 else 128000); f.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 65536)
                    enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).also { it.configure(f, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE); it.start() }
                }
                var x = pcm
                if (canais > 2) { if (dois.size < q * 2) dois = ShortArray(q * 2); for (i in 0 until q) { dois[2 * i] = pcm[i * canais]; dois[2 * i + 1] = pcm[i * canais + 1] }; x = dois }
                val y = corta!!.junta(x, q); if (y.isNotEmpty()) { sonoros?.mistura(y, y.size / can, foram); foram += y.size / can; poe(y, y.size, false) }
                lidos += q; Tarefa.avisa((8.0 * lidos / taxa / max(1.0, pr.duracao)).toInt().coerceIn(0, 8)); !corta!!.acabou
            }
            poe(ShortArray(0), 0, true); escoa(true); out.flush()
            return Som(fmt ?: throw IOException("O celular não gravou o som."), tam.toIntArray(), pts.toLongArray())
        } finally { out.close(); try { enc?.stop() } catch (_: Throwable) {}; enc?.release() }
    }

    // ---------- imagem ----------
    /** anda pelo vídeo pronto no FPS pedido: para cada instante acha o quadro do original, desenha e entrega ao gravador */
    private fun video(som: Som, arqSom: File, saida: File): String {
        val k0 = s.lado.toDouble() / min(meio.w, meio.h); val w = (meio.w * k0 / 2).roundToInt() * 2; val h = (meio.h * k0 / 2).roundToInt() * 2; val fps = s.fps; val (enc, esc, taxa) = abreEnc(w, h, fps, 0, MediaFormat(), false, s.taxa)
        var placa: Placa? = null; var est: Estante? = null; var camada: Camada? = null; var mux: MediaMuxer? = null; var muxou = false; val lido = RandomAccessFile(arqSom, "r")
        try {
            val p = Placa(enc.createInputSurface(), esc.w, esc.h, true); placa = p; enc.start(); val e = Estante(c, p, true) {}; est = e; e.exportaEm(fps, s.lisa); e.fpsDe = { meio.fps }; val cam = Camada(c, esc.w, esc.h); camada = cam; val fonte = Peca(1, Tipo.VIDEO).also { it.fonte = pr.video; it.ate = meio.dur }
            val m = MediaMuxer(saida.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4); mux = m; var fv = -1; var fa = -1; var ia = 0; val info = MediaCodec.BufferInfo(); val ib = MediaCodec.BufferInfo(); var bs = ByteBuffer.allocate(8192)
            fun somAte(us: Long) { while (ia < som.tam.size && som.pts[ia] <= us) { val n = som.tam[ia]; if (bs.capacity() < n) bs = ByteBuffer.allocate(n * 2); bs.clear(); lido.readFully(bs.array(), 0, n); bs.limit(n); ib.set(0, n, som.pts[ia], MediaCodec.BUFFER_FLAG_KEY_FRAME); m.writeSampleData(fa, bs, ib); ia++ } }
            fun escoa(fim: Boolean) { var vazias = 0
                while (true) { val o = enc.dequeueOutputBuffer(info, if (fim) 10000 else 0)
                    if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { if (!muxou) { fv = m.addTrack(enc.outputFormat); fa = m.addTrack(som.fmt); m.start(); muxou = true }; continue }
                    if (o == MediaCodec.INFO_TRY_AGAIN_LATER) { if (!fim) return; if (++vazias > 1000) throw IOException("O celular travou gravando o vídeo."); continue }; if (o < 0) continue
                    if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) { if (!muxou) throw IOException("O gravador de vídeo não informou o formato."); val b = enc.getOutputBuffer(o); b.position(info.offset); b.limit(info.offset + info.size); somAte(info.presentationTimeUs); m.writeSampleData(fv, b, info) }
                    val ult = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0; enc.releaseOutputBuffer(o, false); if (ult) return } }
            val n = max(1, (mi.total * fps).roundToInt()); var k = 0; var feita = -2; val tinta = pr.tinta
            for (q in 0 until n) { if (Tarefa.parar) throw Parado(); val t = min(q.toDouble() / fps, max(0.0, mi.total - .001)); while (k < ti.lastIndex && t >= mi.base[k + 1] - 1e-6) k++; val x = (ti[k].ini + t - mi.base[k]).coerceIn(0.0, max(0.0, meio.dur - .001))
                e.vira(); val im = e.pega(fonte, x, "") ?: throw IOException("Um quadro do vídeo não chegou."); e.erro?.let { throw it }; val z = cena.ef.em(t); val chave = cena.chave(t); val nova = chave < 0 || chave != feita; if (nova) { cam.faz(cena.ops(t, esc.w, esc.h, cam.pintor.mede)); feita = chave }
                p.automatico(im, t, z.zoom, z.tx(esc.w) / esc.w, z.ty(esc.w, esc.h) / esc.h, cena.m.pb, if (k > 0) z.mistura else 0.0, pr.op.suave && ti[k].fim - x < max(.09, 1.6 / fps), cam, nova, tinta)
                p.manda(q * 1_000_000_000L / fps); escoa(false); Tarefa.avisa(8 + 90 * q / n, "Gravando o vídeo…") }
            enc.signalEndOfInputStream(); escoa(true); somAte(Long.MAX_VALUE); m.stop(); muxou = false
            return "${if (esc.mime == MediaFormat.MIMETYPE_VIDEO_HEVC) "H.265" else "H.264"} ${esc.w}x${esc.h}, $fps quadros, alvo de ${taxa / 1_000_000} Mb/s"
        } finally { try { enc.stop() } catch (_: Throwable) {}; enc.release(); est?.solta(); camada?.solta(); try { placa?.solta() } catch (_: Throwable) {}; lido.close(); try { if (muxou) mux?.stop() } catch (_: Throwable) {}; try { mux?.release() } catch (_: Throwable) {} } }
}
