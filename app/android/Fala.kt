package br.proedit

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.provider.OpenableColumns
import proedit.core.*
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

fun MediaExtractor.acha(tipo: String): Int = (0 until trackCount).firstOrNull { getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith(tipo) == true } ?: -1
fun MediaFormat.num(k: String, padrao: Int) = try { if (containsKey(k)) getInteger(k) else padrao } catch (e: ClassCastException) { try { getFloat(k).toInt() } catch (_: ClassCastException) { padrao } }

/** Decodifica o áudio inteiro em ordem. Buraco no arquivo vira silêncio, para o som nunca andar em relação à imagem. */
object LeitorAudio {
    /** cada(pcm intercalado, quadros, canais, taxa); devolva false para parar */
    fun ler(c: Context, uri: Uri, cada: (ShortArray, Int, Int, Int) -> Boolean) {
        val ex = MediaExtractor(); var dec: MediaCodec? = null
        try {
            ex.setDataSource(c, uri, null)
            val f = ex.acha("audio/"); if (f < 0) throw IOException("Esse vídeo não tem áudio.")
            ex.selectTrack(f); val fmt = ex.getTrackFormat(f)
            val d = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME)); dec = d
            d.configure(fmt, null, null, 0); d.start()
            var taxa = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE); var canais = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT); var real = false
            val info = MediaCodec.BufferInfo(); var entrou = false; var feitos = 0L; var pcm = ShortArray(0); var vazias = 0
            while (true) {
                if (!entrou) { val i = d.dequeueInputBuffer(5000); if (i >= 0) {
                    val n = ex.readSampleData(d.getInputBuffer(i), 0)
                    if (n < 0) { d.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); entrou = true } else { d.queueInputBuffer(i, 0, n, ex.sampleTime, 0); ex.advance() } } }
                val o = d.dequeueOutputBuffer(info, 5000)
                if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { val x = d.outputFormat; taxa = x.num(MediaFormat.KEY_SAMPLE_RATE, taxa); canais = x.num(MediaFormat.KEY_CHANNEL_COUNT, canais); real = x.num("pcm-encoding", 2) == 4 }
                if (o < 0) { if (entrou && ++vazias > 600) throw IOException("O celular travou lendo o áudio."); continue }
                vazias = 0
                if (info.size > 0) {
                    val b = d.getOutputBuffer(o); b.position(info.offset); b.limit(info.offset + info.size); b.order(java.nio.ByteOrder.nativeOrder())
                    val n = info.size / if (real) 4 else 2; if (pcm.size < n) pcm = ShortArray(n)
                    if (real) { val r = b.asFloatBuffer(); for (i in 0 until n) pcm[i] = (r.get(i) * 32767f).coerceIn(-32768f, 32767f).toInt().toShort() } else b.asShortBuffer().get(pcm, 0, n)
                    d.releaseOutputBuffer(o, false)
                    val falta = info.presentationTimeUs * taxa / 1_000_000 - feitos
                    if (falta > taxa / 20 && falta < taxa * 600L) { var r = falta; val z = ShortArray(4096 * canais); while (r > 0) { val q = minOf(r, 4096L).toInt(); if (!cada(z, q, canais, taxa)) return; r -= q }; feitos += falta }
                    if (!cada(pcm, n / canais, canais, taxa)) return
                    feitos += n / canais
                } else d.releaseOutputBuffer(o, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
            }
        } finally { try { dec?.stop() } catch (_: Throwable) {}; dec?.release(); ex.release() }
    }
}

object Voz {
    const val URL_OFICIAL = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-small-q8_0.bin"
    private const val SHA1 = "bcad8a2083f4e53d648d586b7dbc0cd673d8afad"
    fun arq(c: Context) = File(c.filesDir, "voz.bin")
    fun tem(c: Context) = arq(c).length() > 50_000_000
    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }

    fun baixar(c: Context) {
        val p = File(c.filesDir, "voz.part"); var tentativas = 0
        while (true) try { baixa(p); break } catch (e: IOException) { if (Tarefa.parar) throw Parado(); if (++tentativas > 4) throw IOException("A internet caiu durante o download. Tente de novo: ele continua de onde parou.", e); Thread.sleep(2000L * tentativas) }
        Tarefa.avisa(100, "Conferindo o arquivo…")
        val md = MessageDigest.getInstance("SHA-1"); p.inputStream().use { i -> val b = ByteArray(1 shl 16); while (true) { val n = i.read(b); if (n < 0) break; md.update(b, 0, n) } }
        if (hex(md.digest()) != SHA1) { p.delete(); throw IOException("O arquivo de voz chegou com defeito. Baixe de novo.") }
        if (!p.renameTo(arq(c))) throw IOException("Não consegui guardar o arquivo de voz.")
    }
    private fun baixa(p: File) {
        val tenho = p.length(); val h = URL(URL_OFICIAL).openConnection() as HttpURLConnection
        try {
            h.connectTimeout = 20000; h.readTimeout = 30000; h.instanceFollowRedirects = true; h.setRequestProperty("Accept-Encoding", "identity")
            if (tenho > 0) h.setRequestProperty("Range", "bytes=$tenho-")
            val r = h.responseCode
            if (r == 416) return
            if (r != 200 && r != 206) throw IOException("O site respondeu $r")
            val de = if (r == 206) tenho else 0L; val total = de + h.getHeaderField("Content-Length").let { it?.toLongOrNull() ?: 0L }
            h.inputStream.use { i -> FileOutputStream(p, r == 206).use { o -> copia(i, o, de, total) } }
            if (total > de && p.length() < total) throw IOException("download incompleto")
        } finally { h.disconnect() }
    }
    private fun copia(i: InputStream, o: FileOutputStream, de: Long, total: Long) {
        val b = ByteArray(1 shl 16); var f = de
        while (true) { val n = i.read(b); if (n < 0) break; o.write(b, 0, n); f += n; Tarefa.avisa(if (total > 0) (f * 100 / total).toInt() else -1, if (total > 0) "%d de %d MB".format(f / 1_000_000, total / 1_000_000) else "%d MB".format(f / 1_000_000)) }
    }
    fun importar(c: Context, u: Uri) {
        val p = File(c.filesDir, "voz.part")
        (c.contentResolver.openInputStream(u) ?: throw IOException("Não abri esse arquivo.")).use { i -> FileOutputStream(p).use { o -> copia(i, o, 0, 0) } }
        val cab = ByteArray(8); p.inputStream().use { it.read(cab) }; val b = java.nio.ByteBuffer.wrap(cab).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        if (b.int != 0x67676d6c || b.int < 51865) { p.delete(); throw IOException("Esse não é o arquivo de voz (ggml-small-q8_0.bin).") }
        if (!p.renameTo(arq(c))) throw IOException("Não consegui guardar o arquivo de voz.")
    }
}

object Transcreve {
    // o texto-guia faz o reconhecedor escrever as hesitações em vez de escondê-las: é o que permite cortar
    private const val GUIA = "Hum, é... ééé, ã, né, tipo, eu eu quero, quer dizer, hum, vou de novo."

    private fun programa(c: Context): String {
        val cpu = try { File("/proc/cpuinfo").readText() } catch (_: Throwable) { "" }
        val rapido = cpu.contains("asimddp") && cpu.contains("asimdhp")
        return File(c.applicationInfo.nativeLibraryDir, if (rapido) "libfala82.so" else "libfala8.so").path
    }
    private fun roda(c: Context, vararg a: String, linha: (String) -> Unit) {
        val p = ProcessBuilder(listOf(programa(c)) + a).redirectErrorStream(true).start(); Tarefa.aoParar = { p.destroy() }
        if (Tarefa.parar) p.destroy()
        var ok = false; val outras = StringBuilder()
        p.inputStream.bufferedReader(Charsets.UTF_8).forEachLine { if (it == "OK") ok = true else if (it.length > 1 && it[0] in "WPCTM" && it[1] == ' ') linha(it) else if (outras.length < 2000) outras.append(it).append('\n') }
        val cod = p.waitFor(); Tarefa.aoParar = null
        if (Tarefa.parar) throw Parado()
        if (!ok) throw IOException(if (cod == 137 || cod == 9) "O celular encerrou a transcrição (pouca memória ou app em segundo plano). Feche outros apps e deixe o Pro Edit aberto." else "A transcrição parou (código $cod). $outras")
    }

    fun nome(c: Context, u: Uri): String = try { c.contentResolver.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } } catch (_: Throwable) { null } ?: "vídeo"

    fun fazer(c: Context, u: Uri): Projeto {
        val prefs = c.getSharedPreferences("aj", 0); val arq = File(c.cacheDir, "fala.pcm")
        try {
            Tarefa.avisa(-1, "Separando a voz do vídeo…")
            val niv = Niveis(); var re: Reamostra? = null; var total = 0L; var mono = FloatArray(0)
            BufferedOutputStream(FileOutputStream(arq), 1 shl 16).use { o ->
                fun grava(s: ShortArray) { niv.junta(s); total += s.size; val b = ByteArray(s.size * 2); for (i in s.indices) { b[2 * i] = s[i].toByte(); b[2 * i + 1] = (s[i].toInt() shr 8).toByte() }; o.write(b) }
                LeitorAudio.ler(c, u) { pcm, q, can, taxa ->
                    if (mono.size < q) mono = FloatArray(q)
                    for (i in 0 until q) { var s = 0f; for (k in 0 until can) s += pcm[i * can + k]; mono[i] = s / can / 32768f }
                    val r = re ?: Reamostra(taxa).also { re = it }
                    grava(r.junta(mono, q)); if (Tarefa.parar) throw Parado(); true
                }
                re?.let { grava(it.junta(FloatArray(0), 0, true)) }
            }
            val dur = total / 16000.0; if (dur < 0.5) throw IOException("O áudio desse vídeo é curto demais.")
            var modo = prefs.getInt("modo", -1); val modelo = Voz.arq(c).path
            if (modo < 0) {
                Tarefa.avisa(-1, "Só na primeira vez: medindo a velocidade do celular…")
                var melhor = Long.MAX_VALUE; val m = StringBuilder()
                roda(c, modelo, "medir") { l -> val p = l.split(' '); if (p[0] == "M") { val ms = p[2].toLong(); m.append("modo ${p[1]}: $ms ms com ${p[3]} núcleos\n"); if (ms < melhor) { melhor = ms; modo = p[1].toInt() } } }
                prefs.edit().putInt("modo", modo).putString("medida", m.toString()).apply()
            }
            Tarefa.avisa(0, "Entendendo a fala…")
            val ps = mutableListOf<Palavra>(); val t0 = System.nanoTime()
            roda(c, modelo, arq.path, modo.toString(), GUIA) { l ->
                if (l[0] == 'P') Tarefa.avisa(l.drop(2).trim().toIntOrNull()?.coerceIn(0, 100) ?: 0)
                if (l[0] == 'W') l.split(' ', limit = 5).let { if (it.size == 5) ps += Palavra(it[4], it[1].toDouble(), it[2].toDouble(), it[3].toDouble()) }
            }
            val seg = (System.nanoTime() - t0) / 1e9
            // "[música]", "(risos)" e pontuação solta não são fala
            val limpas = ps.filter { p -> p.texto.any { it.isLetterOrDigit() } && p.texto[0] !in "[(*♪" }
            if (limpas.isEmpty()) throw IOException("Não encontrei fala nesse vídeo.")
            Tarefa.avisa(100, "Escolhendo os cortes…")
            val vol = niv.fim()
            return Projeto(Alinha.alinhar(limpas, vol), vol, dur).apply { video = u.toString(); nome = nome(c, u); segundosTranscricao = seg; analisar() }
        } finally { arq.delete() }
    }
}
