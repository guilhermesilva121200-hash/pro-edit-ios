package br.proedit

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.*
import android.net.Uri
import proedit.core.*
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Exporta o projeto manual. lado = menor lado do vídeo (1080, 1440, 2160); fps = 24, 30 ou 60 */
class Revela(c: Context, private val f: Filme, private val lado: Int, private val fps: Int, compativel: Boolean, private val taxa: Int = 0, private val mov: Boolean = false, private val lisa: Boolean = false) : Gravador(c, compativel) {
    private val quadros get() = max(1, (f.total * fps).roundToInt())
    fun fazer(): Resultado {
        if (f.principal.isEmpty()) throw IOException("Não tem nada na linha do tempo ainda."); val t0 = System.nanoTime(); val saida = File(c.cacheDir, "pronto.mp4")
        try { Recorte.garante(c, f); val v = grava(saida, false); if (mov) Mov.marca(saida); Tarefa.avisa(99, "Guardando na galeria…"); val mb = saida.length() / 1e6; val u = guarda(saida, "ProEdit_" + java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(java.util.Date()) + if (mov) ".mov" else ".mp4"); val s = (System.nanoTime() - t0) / 1e9
            return Resultado(u, "$v\n%.0f MB, %.0f Mb/s de média\nExportou em %d min %02d s".format(mb, mb * 8 / f.total, (s / 60).toInt(), (s % 60).toInt())) } finally { saida.delete() }
    }
    /** o mesmo clipe de trás para a frente. Grava uma cópia em que todo quadro é inteiro e depois só inverte a ordem deles. */
    fun aoContrario(destino: File) { val ida = File(c.cacheDir, "ida.mp4"); try { grava(ida, true); Tarefa.avisa(96, "Virando de trás para a frente…"); vira(ida, destino) } catch (e: Throwable) { destino.delete(); throw e } finally { ida.delete() } }

    /** cópia pequena, sem som, só para a prévia */
    fun copiaLeve(destino: File, diz: String) { recado = diz; try { grava(destino, false) } catch (e: Throwable) { destino.delete(); throw e } }
    private var recado = "Gravando o vídeo…"
    private fun grava(saida: File, inteiros: Boolean): String {
        saida.delete(); val aac = File(c.cacheDir, "som.aac"); val s = misturaSom(f, aac, inteiros)!!; val (tw, th) = f.tela; val k = lado.toDouble() / min(tw, th); val w = (tw * k / 2).roundToInt() * 2; val h = (th * k / 2).roundToInt() * 2
        val orig = MediaFormat(); val (enc, esc, taxa) = abreEnc(w, h, fps, if (inteiros) 70_000_000 else 0, orig, inteiros, taxa); var placa: Placa? = null; var est: Estante? = null; var cima: Atelie? = null; var mux: MediaMuxer? = null; var muxou = false; val lido = RandomAccessFile(aac, "r")
        try {
            val p = Placa(enc.createInputSurface(), esc.w, esc.h, true); placa = p; enc.start(); val e = Estante(c, p, true) {}; est = e; e.exportaEm(fps, lisa); e.fpsDe = { q -> f.meios[q.fonte]?.fps ?: 30 }; val cc = Atelie(c); cima = cc
            val m = MediaMuxer(saida.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4); mux = m; var fv = -1; var fa = -1; var ia = 0; val info = MediaCodec.BufferInfo(); val ib = MediaCodec.BufferInfo(); var bs = ByteBuffer.allocate(8192)
            fun somAte(us: Long) { while (ia < s.tam.size && s.pts[ia] <= us) { val n = s.tam[ia]; if (bs.capacity() < n) bs = ByteBuffer.allocate(n * 2); bs.clear(); lido.readFully(bs.array(), 0, n); bs.limit(n); ib.set(0, n, s.pts[ia], MediaCodec.BUFFER_FLAG_KEY_FRAME); m.writeSampleData(fa, bs, ib); ia++ } }
            fun escoa(fim: Boolean) { var vazias = 0
                while (true) { val o = enc.dequeueOutputBuffer(info, if (fim) 10000 else 0)
                    if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { if (!muxou) { fv = m.addTrack(enc.outputFormat); fa = m.addTrack(s.fmt); m.start(); muxou = true }; continue }
                    if (o == MediaCodec.INFO_TRY_AGAIN_LATER) { if (!fim) return; if (++vazias > 1000) throw IOException("O celular travou gravando o vídeo."); continue }; if (o < 0) continue
                    if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) { if (!muxou) throw IOException("O gravador de vídeo não informou o formato."); val b = enc.getOutputBuffer(o); b.position(info.offset); b.limit(info.offset + info.size); somAte(info.presentationTimeUs); m.writeSampleData(fv, b, info) }
                    val ult = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0; enc.releaseOutputBuffer(o, false); if (ult) return } }
            val n = quadros; for (i in 0 until n) { if (Tarefa.parar) throw Parado(); val t = min(i.toDouble() / fps, max(0.0, f.total - .001)); e.vira(); if (!p.quadro(f, t, cc) { q, a, k -> e.pega(q, a, k) }) throw IOException("Um quadro do vídeo não chegou."); e.erro?.let { throw it }
                if (inteiros) Novo.quadroInteiro(enc); p.manda(i * 1_000_000_000L / fps); escoa(false); Tarefa.avisa(9 + 88 * i / n, if (inteiros) "Lendo o clipe…" else recado) }
            enc.signalEndOfInputStream(); escoa(true); somAte(Long.MAX_VALUE); m.stop(); muxou = false
            return "${if (esc.mime == MediaFormat.MIMETYPE_VIDEO_HEVC) "H.265" else "H.264"} ${esc.w}x${esc.h}, $fps quadros, alvo de ${taxa / 1_000_000} Mb/s"
        } finally { try { enc.stop() } catch (_: Throwable) {}; enc.release(); est?.solta(); cima?.solta(); try { placa?.solta() } catch (_: Throwable) {}; lido.close(); aac.delete(); try { if (muxou) mux?.stop() } catch (_: Throwable) {}; try { mux?.release() } catch (_: Throwable) {} } }

    private fun vira(de: File, para: File) {
        val a = MediaExtractor(); val b = MediaExtractor(); val m = MediaMuxer(para.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4); var foi = false
        try { a.setDataSource(de.path); b.setDataSource(de.path); val iv = a.acha("video/"); val ia = b.acha("audio/"); a.selectTrack(iv); val vf = a.getTrackFormat(iv); val fv = m.addTrack(vf); val fa = if (ia >= 0) { b.selectTrack(ia); m.addTrack(b.getTrackFormat(ia)) } else -1; m.start(); foi = true
            val ts = ArrayList<Long>(); while (a.sampleTime >= 0) { if (a.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC == 0) throw IOException("Este celular não consegue gravar o clipe ao contrário."); ts += a.sampleTime; if (!a.advance()) break }
            val bb = ByteBuffer.allocateDirect(max(4_000_000, vf.num(MediaFormat.KEY_MAX_INPUT_SIZE, 0))); val info = MediaCodec.BufferInfo(); var temSom = fa >= 0
            fun somAte(us: Long) { while (temSom && b.sampleTime in 0..us) { bb.clear(); val n = b.readSampleData(bb, 0); if (n < 0) { temSom = false; break }; info.set(0, n, b.sampleTime, MediaCodec.BUFFER_FLAG_KEY_FRAME); m.writeSampleData(fa, bb, info); if (!b.advance()) temSom = false } }
            for (i in ts.indices) { a.seekTo(ts[ts.size - 1 - i], MediaExtractor.SEEK_TO_CLOSEST_SYNC); somAte(ts[i]); bb.clear(); val n = a.readSampleData(bb, 0); if (n < 0) continue; info.set(0, n, ts[i], MediaCodec.BUFFER_FLAG_KEY_FRAME); m.writeSampleData(fv, bb, info) }
            somAte(Long.MAX_VALUE); m.stop(); foi = false
        } finally { a.release(); b.release(); try { if (foi) m.stop() } catch (_: Throwable) {}; try { m.release() } catch (_: Throwable) {} } }
}

/** MOV e MP4 guardam vídeo e som do mesmo jeito por dentro; o que muda é a apresentação, no comecinho do arquivo. */
object Mov { fun marca(f: File) { if (f.length() < 32) return; RandomAccessFile(f, "rw").use { r -> val b = ByteArray(16); r.readFully(b); if (String(b, 4, 4, Charsets.ISO_8859_1) == "ftyp") { r.seek(8); r.write("qt  ".toByteArray()); r.writeInt(0x200) } } } }

/** Traz arquivos de fora para o projeto e tira fotos do vídeo. */
object Traz {
    fun pasta(c: Context) = File(c.filesDir, "meios").apply { mkdirs() }
    private fun novo(c: Context, fim: String) = File(pasta(c), "${System.currentTimeMillis()}_${(Math.random() * 1000).toInt()}.$fim")
    fun ehFoto(c: Context, u: Uri) = (c.contentResolver.getType(u) ?: "").startsWith("image/")
    fun video(c: Context, u: Uri): Meio { val r = MediaMetadataRetriever(); try { r.setDataSource(c, u); fun n(k: Int) = r.extractMetadata(k)?.toDoubleOrNull()
            val g = n(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toInt() ?: 0; val w = n(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toInt() ?: 0; val h = n(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toInt() ?: 0; val d = (n(MediaMetadataRetriever.METADATA_KEY_DURATION) ?: 0.0) / 1000; if (d <= 0) throw IOException("Não consegui ler esse arquivo.")
            var fps = 30; if (w > 0) { val ex = MediaExtractor(); try { ex.setDataSource(c, u, null); val i = ex.acha("video/"); if (i >= 0) fps = ex.getTrackFormat(i).num(MediaFormat.KEY_FRAME_RATE, 30).let { if (it in 10..240) it else 30 } } finally { ex.release() } }
            return Meio(u.toString(), if (g % 180 == 0) w else h, if (g % 180 == 0) h else w, d, fps, r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) != null) } finally { r.release() } }
    /** a foto entra já em pé e num tamanho que a placa de vídeo aguenta */
    fun foto(c: Context, u: Uri): Meio { val t = File(c.cacheDir, "foto.tmp"); try { (c.contentResolver.openInputStream(u) ?: throw IOException("Não abri essa foto.")).use { i -> t.outputStream().use { i.copyTo(it) } }
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeFile(t.path, o); if (o.outWidth <= 0) throw IOException("Não abri essa foto."); var s = 1; while (max(o.outWidth, o.outHeight) / s > 4096) s *= 2
            var b = BitmapFactory.decodeFile(t.path, BitmapFactory.Options().apply { inSampleSize = s }) ?: throw IOException("Não abri essa foto."); val g = try { when (ExifInterface(t.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) { 3 -> 180; 6 -> 90; 8 -> 270; else -> 0 } } catch (_: Throwable) { 0 }
            val e = min(1f, 2560f / max(b.width, b.height)); if (g != 0 || e < 1) b = Bitmap.createBitmap(b, 0, 0, b.width, b.height, Matrix().apply { postScale(e, e); postRotate(g.toFloat()) }, true); return guarda(c, b) } finally { t.delete() } }
    private fun guarda(c: Context, b: Bitmap): Meio { val a = b.hasAlpha(); val f = novo(c, if (a) "png" else "jpg"); f.outputStream().use { b.compress(if (a) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, 95, it) }; return Meio(Uri.fromFile(f).toString(), b.width, b.height, 1e9, 30, false) }
    fun congela(c: Context, fonte: String, t: Double): Meio { val r = MediaMetadataRetriever(); try { r.setDataSource(c, Uri.parse(fonte)); val b = r.getFrameAtTime((t * 1e6).toLong(), MediaMetadataRetriever.OPTION_CLOSEST) ?: throw IOException("O celular não conseguiu tirar esse quadro."); val e = min(1f, 2560f / max(b.width, b.height)); return guarda(c, if (e < 1) Bitmap.createScaledBitmap(b, (b.width * e).toInt(), (b.height * e).toInt(), true) else b) } finally { r.release() } }
    fun contrario(c: Context, f: Filme, p: Peca): Meio { val m = f.meios[p.fonte]!!; val q = Filme(); q.meios.putAll(f.meios); q.principal += q.nova(Tipo.VIDEO).apply { fonte = p.fonte; de = p.de; ate = p.ate }; val d = novo(c, "mp4"); val fps = m.fps.coerceIn(24, 60); Revela(c, q, min(1080, min(m.w, m.h)), fps, true).aoContrario(d); return video(c, Uri.fromFile(d)) }
}

/** Grava a voz pelo microfone, em WAV. */
class Microfone(c: Context) {
    val arq = File(Traz.pasta(c), "voz_${System.currentTimeMillis()}.wav"); @Volatile private var fim = false; @Volatile var nivel = 0f; @Volatile var erro: Throwable? = null; private val buf = max(8192, AudioRecord.getMinBufferSize(TAXA, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT) * 2)
    private val rec = AudioRecord(MediaRecorder.AudioSource.MIC, TAXA, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, buf); @Volatile var amostras = 0L
    private val fio = Thread({ try { RandomAccessFile(arq, "rw").use { o -> o.setLength(0); o.write(ByteArray(44)); val s = ShortArray(2048); val b = ByteArray(4096); rec.startRecording()
            while (!fim) { val n = rec.read(s, 0, s.size); if (n <= 0) { if (!fim) erro = IOException("O microfone parou."); break }; var m = 0; for (i in 0 until n) { b[2 * i] = s[i].toByte(); b[2 * i + 1] = (s[i].toInt() shr 8).toByte(); m = max(m, Math.abs(s[i].toInt())) }; nivel = m / 32768f; o.write(b, 0, 2 * n); amostras += n }
            val t = (amostras * 2).toInt(); val h = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN); h.put("RIFF".toByteArray()).putInt(36 + t).put("WAVEfmt ".toByteArray()).putInt(16).putShort(1).putShort(1).putInt(TAXA).putInt(TAXA * 2).putShort(2).putShort(16).put("data".toByteArray()).putInt(t); o.seek(0); o.write(h.array()) } } catch (e: Throwable) { erro = e } }, "microfone")
    init { if (rec.state != AudioRecord.STATE_INITIALIZED) { rec.release(); throw IOException("Não consegui abrir o microfone. Outro app está usando?") }; fio.start() }
    fun para() { fim = true; try { rec.stop() } catch (_: IllegalStateException) {}; fio.join(1500); rec.release() }
}
