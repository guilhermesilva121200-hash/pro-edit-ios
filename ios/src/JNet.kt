@file:OptIn(ExperimentalForeignApi::class)
@file:Suppress("unused", "UNUSED_PARAMETER")
package java.net
import java.io.*
import java.lang.*
import kotlinx.cinterop.*
import platform.Foundation.*
import platform.darwin.NSObject
import platform.posix.memcpy

class URL(val s: String) { fun openConnection(): HttpURLConnection = HttpURLConnection(s) }
class HttpURLConnection(private val s: String) { var connectTimeout = 20000; var readTimeout = 30000; var instanceFollowRedirects = true; private val cab = ArrayList<Pair<String, String>>(); private val t = Object(); private val fila = ArrayDeque<ByteArray>(); private var guardado = 0L; private var parado = false; private var resp: NSHTTPURLResponse? = null; private var erro: String? = null; private var fim = false; private var tarefa: NSURLSessionDataTask? = null; private var sess: NSURLSession? = null
    fun setRequestProperty(k: String, v: String) { cab += k to v }
    private inner class Ouve : NSObject(), NSURLSessionDataDelegateProtocol {
        override fun URLSession(session: NSURLSession, dataTask: NSURLSessionDataTask, didReceiveResponse: NSURLResponse, completionHandler: (NSURLSessionResponseDisposition) -> Unit) { synchronized(t) { resp = didReceiveResponse as? NSHTTPURLResponse; t.notifyAll() }; completionHandler(NSURLSessionResponseAllow) }
        override fun URLSession(session: NSURLSession, dataTask: NSURLSessionDataTask, didReceiveData: NSData) { val n = didReceiveData.length.toInt(); if (n == 0) return; val b = ByteArray(n); b.usePinned { memcpy(it.addressOf(0), didReceiveData.bytes, n.toULong()) }; synchronized(t) { fila.addLast(b); guardado += n; if (guardado > 8_000_000 && !parado) { parado = true; dataTask.suspend() }; t.notifyAll() } }
        override fun URLSession(session: NSURLSession, task: NSURLSessionTask, didCompleteWithError: NSError?) { synchronized(t) { erro = didCompleteWithError?.localizedDescription; fim = true; t.notifyAll() } } }
    private fun vai() { if (tarefa != null) return; val r = NSMutableURLRequest(NSURL.URLWithString(s)!!); for ((k, v) in cab) r.setValue(v, k); val c = NSURLSessionConfiguration.ephemeralSessionConfiguration; c.timeoutIntervalForRequest = readTimeout / 1000.0; c.waitsForConnectivity = false; val q = NSOperationQueue(); q.maxConcurrentOperationCount = 1; val x = NSURLSession.sessionWithConfiguration(c, Ouve(), q); sess = x; tarefa = x.dataTaskWithRequest(r).also { it.resume() } }
    val responseCode: Int get() { vai(); synchronized(t) { while (resp == null && !fim) t.wait(1000); return resp?.statusCode?.toInt() ?: throw IOException(erro ?: "sem resposta") } }
    fun getHeaderField(k: String): String? { responseCode; return resp?.valueForHTTPHeaderField(k) }
    val inputStream: InputStream get() { responseCode; return object : InputStream() { private var a = ByteArray(0); private var p = 0
        override fun read(b: ByteArray, de: Int, n: Int): Int { if (p >= a.size) synchronized(t) { while (fila.isEmpty() && !fim) t.wait(1000); if (fila.isEmpty()) { erro?.let { throw IOException(it) }; return -1 }; a = fila.removeFirst(); p = 0; guardado -= a.size; if (parado && guardado < 2_000_000) { parado = false; tarefa?.resume() } }; val k = minOf(n, a.size - p); a.copyInto(b, de, p, p + k); p += k; return k } } }
    fun disconnect() { tarefa?.cancel(); sess?.invalidateAndCancel() } }
