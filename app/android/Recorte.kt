package br.proedit

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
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
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.util.zip.Deflater
import java.util.zip.Inflater
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** As máscaras de um arquivo, guardadas no celular: para cada quadro, o quanto cada ponto é pessoa.
 *  Quem faz a conta é o programa "corte" (Robust Video Matting rodando no ncnn), quadro a quadro, lembrando dos anteriores. */
class Recorte private constructor(private val arq: File, val w: Int, val h: Int) {
    private class E(val us: Long, val onde: Long, val tam: Int); private val quadros = ArrayList<E>(); private val feitos = ArrayList<DoubleArray>()
    private val lido = RandomAccessFile(arq, "rw"); private var fim = 16L; private val inf = Inflater(); private val def = Deflater(1)
    private var ultima: ByteArray? = null; private var ultimaDe = -1L; private var outra: ByteArray? = null; private var outraDe = -1L
    init { if (lido.length() < 16) { lido.setLength(0); lido.writeInt(MARCA); lido.writeInt(w); lido.writeInt(h); lido.writeInt(0) }; val tam = lido.length()
        while (fim + 13 <= tam) { lido.seek(fim); val t = lido.readByte().toInt(); val a = lido.readLong(); val n = lido.readInt(); if (n < 0 || fim + 13 + n > tam) break; if (t == 1) quadros += E(a, fim + 13, n) else if (t == 2 && n == 8) feitos += doubleArrayOf(a / 1e6, lido.readLong() / 1e6) else break; fim += 13 + n }
        quadros.sortBy { it.us } }
    /** do segundo a até o b já está tudo recortado? */
    @Synchronized fun tem(a: Double, b: Double): Boolean { var x = a; for (f in feitos.sortedBy { it[0] }) if (f[0] <= x + .05 && f[1] > x) x = f[1]; return x >= b - .05 }
    @Synchronized private fun pronto(a: Double, b: Double) { val v = ByteBuffer.allocate(8).putLong((b * 1e6).toLong()).array(); escreve(2, (a * 1e6).toLong(), v, 8); feitos += doubleArrayOf(a, b) }
    private fun escreve(t: Int, us: Long, b: ByteArray, n: Int) { val c = ByteBuffer.allocate(13).put(t.toByte()).putLong(us).putInt(n).array(); lido.seek(fim); lido.write(c); lido.write(b, 0, n); fim += 13 + n }
    private val rasc = ByteArray(w * h + 4096); private val dif = ByteArray(w * h)
    @Synchronized private fun guarda(us: Long, m: ByteArray) { if (quadros.any { it.us == us }) return; var p = 0; for (y in 0 until h) { var a = 0; for (x in 0 until w) { val v = m[p].toInt(); dif[p++] = (v - a).toByte(); a = v } }; def.reset(); def.setInput(dif); def.finish(); val n = def.deflate(rasc); if (!def.finished()) return; val o = fim + 13; escreve(1, us, rasc, n); var i = quadros.size; while (i > 0 && quadros[i - 1].us > us) i--; quadros.add(i, E(us, o, n)) }
    private fun abre(e: E): ByteArray { if (e.us == ultimaDe) return ultima!!; if (e.us == outraDe) return outra!!; val c = ByteArray(e.tam); lido.seek(e.onde); lido.readFully(c); val o = outra ?: ByteArray(w * h); inf.reset(); inf.setInput(c); var n = 0; while (n < o.size) { val k = inf.inflate(o, n, o.size - n); if (k <= 0) break; n += k }
        var p = 0; for (y in 0 until h) { var a = 0; for (x in 0 until w) { a += o[p]; o[p++] = a.toByte() } }; outra = ultima; outraDe = ultimaDe; ultima = o; ultimaDe = e.us; return o }
    /** a máscara de um instante. Entre dois quadros recortados, a média dos dois. Nulo = essa parte ainda não foi feita */
    @Synchronized fun mascara(us: Long): ByteArray? { if (quadros.isEmpty()) return null; var a = 0; var b = quadros.size; while (a < b) { val m = (a + b) / 2; if (quadros[m].us < us) a = m + 1 else b = m }
        val d = quadros.getOrNull(a); val e = quadros.getOrNull(a - 1); val fd = if (d == null) Long.MAX_VALUE else d.us - us; val fe = if (e == null) Long.MAX_VALUE else us - e.us
        if (min(fd, fe) > PERTO) return null; if (fd < 3000 || fe > PERTO) return abre(d!!); if (fe < 3000 || fd > PERTO) return abre(e!!)
        val x = abre(e!!); val y = abre(d!!); val k = (256 * fe / (fe + fd)).toInt(); val o = ByteArray(x.size); for (i in o.indices) o[i] = (((x[i].toInt() and 255) * (256 - k) + (y[i].toInt() and 255) * k) shr 8).toByte(); return o }
    @Synchronized private fun fecha() { try { lido.close() } catch (_: Throwable) {}; inf.end(); def.end() }

    companion object {
        private const val MARCA = 0x50454731; private const val PERTO = 130_000L; private var pasta: File? = null; private val abertos = HashMap<String, Recorte?>()
        fun liga(c: Context) { if (pasta == null) pasta = File(c.applicationContext.filesDir, "recortes").apply { mkdirs() } }
        private fun nome(fonte: String) = File(pasta, "%08x_%d.rec".format(fonte.hashCode(), fonte.length))
        @Synchronized fun de(fonte: String): Recorte? = abertos.getOrPut(fonte) { if (pasta == null) return null; val a = nome(fonte); if (a.length() < 16) null else try { val r = RandomAccessFile(a, "r").use { if (it.readInt() != MARCA) null else it.readInt() to it.readInt() }; if (r == null) null else Recorte(a, r.first, r.second) } catch (_: IOException) { null } }
        @Synchronized private fun novo(fonte: String, w: Int, h: Int): Recorte { de(fonte)?.let { return it }; val r = Recorte(nome(fonte), w, h); abertos[fonte] = r; return r }
        @Synchronized fun apaga(fonte: String) { abertos.remove(fonte)?.fecha(); nome(fonte).delete() }
        /** para levar no arquivo de projeto e para receber de um */
        fun arquivoDe(fonte: String): File? = if (pasta == null) null else nome(fonte).takeIf { it.length() > 16 }
        @Synchronized fun recebe(fonte: String, a: File) { apaga(fonte); a.copyTo(nome(fonte), true) }
        val ocupa get() = pasta?.listFiles()?.sumOf { it.length() } ?: 0L
        /** joga fora os recortes de arquivos que projeto nenhum usa mais */
        @Synchronized fun limpa(usadas: Set<String>) { val ns = usadas.map { nome(it).name }.toSet(); for (a in pasta?.listFiles() ?: return) if (a.name !in ns && a.lastModified() < System.currentTimeMillis() - 24L * 3600 * 1000 && abertos.values.none { it?.arq == a }) a.delete() }

        fun feito(p: Peca) = p.gente == 0 || (de(p.fonte)?.let { if (p.tipo == Tipo.FOTO) it.tem(0.0, 0.0) else it.tem(max(0.0, p.de), p.ate) } ?: false)
        /** tudo que ainda falta recortar num projeto, também dentro dos compostos */
        fun falta(f: Filme): List<Peca> { val l = ArrayList<Peca>(); fun v(g: Filme) { for (p in g.principal + g.camadas) { val m = g.miolo(p); if (m != null) v(m) else if (p.imagem && !feito(p)) l += p } }; v(f); return l }
        fun garante(c: Context, f: Filme) { val l = falta(f); for ((i, p) in l.withIndex()) faz(c, p, f.meios[p.fonte], if (l.size > 1) "${i + 1} de ${l.size}: " else "") }

        /** tamanho pequeno em que o modelo olha a imagem: 512 no lado maior, em múltiplos de 16 */
        fun medida(w: Int, h: Int): Pair<Int, Int> { val e = 512.0 / max(w, h); fun r(x: Int) = (Math.round(x * e / 16) * 16).toInt().coerceIn(160, 512)
            return r(w) to r(h) }
        private fun arquivo(c: Context, n: String): File { val a = File(c.filesDir, n); val d = c.assets.open(n); val t = d.available(); d.use { if (a.length() != t.toLong()) { val z = File(c.filesDir, "$n.part"); z.outputStream().use { o -> it.copyTo(o) }; if (!z.renameTo(a)) throw IOException("Não consegui preparar o recorte.") } }; return a }
        fun faz(c: Context, p: Peca, m: Meio?, antes: String = "") { liga(c); val foto = p.tipo == Tipo.FOTO; Tarefa.avisa(0, "${antes}preparando o recorte…"); val v = if (foto) null else Filmado(c, p.fonte); var prog: Process? = null
            try { val b0 = if (foto) BitmapFactory.decodeFile(Uri.parse(p.fonte).path) ?: throw IOException("Não abri essa foto.") else null; val (sw, sh) = medida(b0?.width ?: v!!.w, b0?.height ?: v!!.h); val w = 2 * sw; val h = 2 * sh; de(p.fonte)?.let { if (it.w != w || it.h != h) apaga(p.fonte) }
                val r = novo(p.fonte, w, h); val pr = ProcessBuilder(File(c.applicationInfo.nativeLibraryDir, "libcorte.so").path, arquivo(c, "rvm.param").path, arquivo(c, "rvm.bin").path, "$sw", "$sh", "${fios()}").start(); prog = pr; Tarefa.aoParar = { pr.destroy() }; if (Tarefa.parar) throw Parado()
                val sai = pr.outputStream; val ent = pr.inputStream; fun le(b: ByteArray, k: Int) { var n = 0; while (n < k) { val q = ent.read(b, n, k - n); if (q < 0) { if (Tarefa.parar) throw Parado(); throw IOException("O recorte parou (código ${try { pr.waitFor() } catch (_: Throwable) { -1 }}). Feche outros apps e tente de novo.") }; n += q } }
                le(ByteArray(1), 1); val al = ByteArray(w * h); fun conta(px: ByteArray): ByteArray { try { sai.write(px); sai.flush() } catch (e: IOException) { if (Tarefa.parar) throw Parado(); throw IOException("O recorte parou. Feche outros apps e tente de novo.", e) }; le(al, al.size); return al }
                if (b0 != null) { val q = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); Canvas(q).drawBitmap(b0, null, RectF(0f, 0f, w.toFloat(), h.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG)); val x = IntArray(w * h); q.getPixels(x, 0, w, 0, 0, w, h); val px = ByteArray(w * h * 3); for (i in x.indices) { px[3 * i] = (x[i] shr 16).toByte(); px[3 * i + 1] = (x[i] shr 8).toByte(); px[3 * i + 2] = x[i].toByte() }; for (k in 0 until 6) { conta(px); Tarefa.avisa(15 * (k + 1), "${antes}recortando a pessoa…") }; r.guarda(0, al); r.pronto(0.0, 1.0); return }
                // começa um pouco antes, para o modelo já chegar conhecendo a cena
                val a = max(0.0, p.de - .15); val z = p.ate + .15; v!!.abre(w, h, max(0.0, a - .4)); var passo = 0; val pula = if (v.fps > 45) 2 else 1; var ini = -1.0; var ult = a; var n = 0; val t0 = System.nanoTime(); var marca = a
                while (true) { val us = v.proximo() ?: break; val s = us / 1e6; if (s > z + .03) break; if (passo++ % pula != 0) continue; conta(v.pega()); if (s < a) continue; if (ini < 0) ini = s; r.guarda(us, al); ult = s; n++
                    if (s - marca > 2) { r.pronto(marca, s); marca = s }; val k = ((s - a) / (z - a)).coerceIn(.001, 1.0); val gasto = (System.nanoTime() - t0) / 1e9; val falta = gasto / k * (1 - k)
                    Tarefa.avisa((k * 100).toInt().coerceAtMost(99), antes + "recortando a pessoa…" + if (n > 12) " faltam " + (if (falta > 90) "uns ${Math.round(falta / 60)} min" else "${(Math.round(falta / 5) * 5).coerceAtLeast(5)} s") else "") }
                if (n == 0) throw IOException("O celular não conseguiu ler a imagem desse vídeo."); r.pronto(marca, max(z, ult))
            } finally { Tarefa.aoParar = null; prog?.destroy(); v?.fecha() } }
        /** núcleos rápidos do celular: usar os lentos junto atrasa todo mundo */
        private fun fios(): Int { val l = (0 until Runtime.getRuntime().availableProcessors()).map { try { File("/sys/devices/system/cpu/cpu$it/cpufreq/cpuinfo_max_freq").readText().trim().toLong() } catch (_: Throwable) { 0L } }; val m = l.maxOrNull() ?: 0L; return if (m == 0L) min(4, l.size) else l.count { it == m }.coerceIn(1, 4) }
    }
}

/** Lê um vídeo em ordem, um quadro de cada vez, já em pé e no tamanho pedido, em RGB. */
class Filmado(private val c: Context, private val fonte: String) {
    private val ex = MediaExtractor(); private val fmt: MediaFormat; val w: Int; val h: Int; val fps: Int; private val gira: Int
    private var placa: Placa? = null; private var st: SurfaceTexture? = null; private var sup: Surface? = null; private var dec: MediaCodec? = null; private val fio = HandlerThread("recorte").apply { start() }; private val trava = Object(); private var chegou = 0; private var tex = 0; private val mt = FloatArray(16); private var falso: SurfaceTexture? = null; private var ow = 0; private var oh = 0
    private val info = MediaCodec.BufferInfo(); private var entrou = false; private var acabou = false
    init { try { ex.setDataSource(c, Uri.parse(fonte), null) } catch (e: Exception) { throw IOException("Não consegui abrir esse vídeo. Ele foi apagado ou movido?") }; val i = ex.acha("video/"); if (i < 0) throw IOException("Esse arquivo não tem imagem."); ex.selectTrack(i); fmt = ex.getTrackFormat(i)
        gira = ((fmt.num(MediaFormat.KEY_ROTATION, 0) % 360) + 360) % 360; val a = fmt.getInteger(MediaFormat.KEY_WIDTH); val b = fmt.getInteger(MediaFormat.KEY_HEIGHT); if (gira % 180 == 0) { w = a; h = b } else { w = b; h = a }; fps = fmt.num(MediaFormat.KEY_FRAME_RATE, 30) }
    fun abre(lw: Int, lh: Int, de: Double) { ow = lw; oh = lh; val f = SurfaceTexture(0); f.setDefaultBufferSize(16, 16); falso = f; val p = Placa(Surface(f), 16, 16, false); placa = p; tex = p.textura(true); val s = SurfaceTexture(tex); st = s; s.setOnFrameAvailableListener({ synchronized(trava) { chegou++; trava.notifyAll() } }, Handler(fio.looper)); val u = Surface(s); sup = u
        fmt.setInteger(MediaFormat.KEY_ROTATION, 0); if (fmt.num("color-transfer", 3).let { it == 6 || it == 7 }) fmt.setInteger("color-transfer-request", 3); val d = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME)); dec = d; d.configure(fmt, u, null, 0); d.start(); ex.seekTo((de * 1e6).toLong(), MediaExtractor.SEEK_TO_PREVIOUS_SYNC) ; desde = (de * 1e6).toLong() }
    private var desde = 0L
    /** decodifica o próximo quadro e devolve o instante dele; nulo quando acaba */
    fun proximo(): Long? { val d = dec!!; var parado = 0; while (true) { if (Tarefa.parar) throw Parado(); if (acabou) return null
        if (!entrou) { val i = d.dequeueInputBuffer(0); if (i >= 0) { val n = ex.readSampleData(d.getInputBuffer(i), 0); if (n < 0) { d.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); entrou = true } else { d.queueInputBuffer(i, 0, n, ex.sampleTime, 0); ex.advance() } } }
        val o = d.dequeueOutputBuffer(info, 4000); if (o == MediaCodec.INFO_TRY_AGAIN_LATER) { if (++parado > 2000) throw IOException("O celular travou lendo o vídeo."); continue }; if (o < 0) continue; parado = 0; if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) acabou = true
        val us = info.presentationTimeUs; if (info.size <= 0 || us < desde - 1000) { d.releaseOutputBuffer(o, false); continue }; val antes = synchronized(trava) { chegou }; d.releaseOutputBuffer(o, true); synchronized(trava) { val ate = System.nanoTime() + 10_000_000_000L; while (chegou == antes) { if (Tarefa.parar) throw Parado(); if (System.nanoTime() > ate) throw IOException("Um quadro do vídeo não chegou."); trava.wait(200) } }; st!!.updateTexImage(); st!!.getTransformMatrix(mt); return us } }
    /** pula, sem desenhar, tudo que vem antes deste instante */
    fun pula(ate: Long) { desde = ate }
    fun pega(): ByteArray = placa!!.pontos(Imagem(tex, true, mt, gira, w, h), ow, oh)
    fun fecha() { try { dec?.stop() } catch (_: Throwable) {}; dec?.release(); ex.release(); sup?.release(); try { st?.release() } catch (_: Throwable) {}; try { placa?.solta() } catch (_: Throwable) {}; fio.quit() }
}
