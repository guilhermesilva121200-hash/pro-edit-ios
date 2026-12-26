@file:OptIn(ExperimentalForeignApi::class, ExperimentalNativeApi::class, kotlin.native.runtime.NativeRuntimeApi::class)
@file:Suppress("unused", "UNUSED_PARAMETER", "NOTHING_TO_INLINE", "FunctionName")
package java.lang

import kotlin.concurrent.AtomicInt
import kotlin.contracts.*
import kotlin.concurrent.Volatile
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.identityHashCode
import kotlinx.cinterop.*
import platform.Foundation.*
import platform.posix.*

// ---- travas ----
class Tranca { private val a = nativeHeap.alloc<pthread_mutex_t>(); private val c = nativeHeap.alloc<pthread_cond_t>()
    init { memScoped { val t = alloc<pthread_mutexattr_t>(); pthread_mutexattr_init(t.ptr); pthread_mutexattr_settype(t.ptr, PTHREAD_MUTEX_RECURSIVE.toInt()); pthread_mutex_init(a.ptr, t.ptr) }; pthread_cond_init(c.ptr, null) }
    fun fecha() { pthread_mutex_lock(a.ptr) }
    fun abre() { pthread_mutex_unlock(a.ptr) }
    fun espera(ms: Long) { if (ms <= 0) pthread_cond_wait(c.ptr, a.ptr) else memScoped { val t = alloc<timespec>(); t.tv_sec = ms / 1000; t.tv_nsec = ms % 1000 * 1_000_000; pthread_cond_timedwait_relative_np(c.ptr, a.ptr, t.ptr) } }
    fun acorda() { pthread_cond_broadcast(c.ptr) }
    fun solta() { pthread_cond_destroy(c.ptr); pthread_mutex_destroy(a.ptr); nativeHeap.free(a); nativeHeap.free(c) } }
/** cada objeto usado como trava cai numa destas; objetos de Object() têm a sua própria */
object Trancas { private val t = Array(2048) { Tranca() }; fun de(x: Any): Tranca = if (x is Object) x.tranca else t[(x.identityHashCode() ushr 3) and 2047] }
open class Object { val tranca = Tranca(); private val limpa = kotlin.native.ref.createCleaner(tranca) { it.solta() }
    fun wait() = tranca.espera(0)
    fun wait(ms: Long) = tranca.espera(kotlin.math.max(1L, ms))
    fun notifyAll() = tranca.acorda()
    fun notify() = tranca.acorda() }
@OptIn(ExperimentalContracts::class) inline fun <R> synchronized(x: Any, faz: () -> R): R { contract { callsInPlace(faz, InvocationKind.EXACTLY_ONCE) }; val t = Trancas.de(x); t.fecha(); try { return faz() } finally { t.abre() } }

// ---- fios ----
fun interface Runnable { fun run() }
fun Runnable(f: () -> Unit): Runnable = object : Runnable { override fun run() = f() }
open class Thread(private val r: Runnable?, var name: String) : Runnable { constructor(r: Runnable?) : this(r, "fio"); constructor() : this(null, "fio"); constructor(f: () -> Unit, n: String = "fio") : this(object : Runnable { override fun run() = f() }, n)
    val id: Long = conta.addAndGet(1).toLong(); var isDaemon = true; var priority = 5; @Volatile private var vivo = false; private val fimT = Object(); val isAlive get() = vivo; @Volatile private var int = false
    fun setPriority_(p: Int) { priority = p }
    override fun run() { r?.run() }
    fun interrupt() { int = true }
    fun start() { vivo = true; val t = NSThread { atual[pthread_self().toLong()] = this; try { autoreleasepool { run() } } catch (e: Throwable) { val m = padrao; if (m != null) m.uncaughtException(this, e) else { println("fio $name caiu: " + e.stackTraceToString()); throw e } } finally { atual.tira(pthread_self().toLong()); synchronized(fimT) { vivo = false; fimT.notifyAll() } } }
        t.name = name; t.stackSize = 4uL * 1024u * 1024u; t.qualityOfService = if (priority >= 5) NSQualityOfServiceUserInitiated else NSQualityOfServiceUtility; t.start() }
    fun join(ms: Long = 0) { val ate = System.nanoTime() + ms * 1_000_000; synchronized(fimT) { while (vivo) { if (ms > 0) { val f = (ate - System.nanoTime()) / 1_000_000; if (f <= 0) return; fimT.wait(f) } else fimT.wait() } } }
    fun interface UncaughtExceptionHandler { fun uncaughtException(t: Thread, e: Throwable) }
    class Mapa { private val m = HashMap<Long, Thread>(); private val t = Object(); operator fun get(k: Long) = synchronized(t) { m[k] }
        operator fun set(k: Long, v: Thread) { synchronized(t) { m[k] = v } }
        fun tira(k: Long) { synchronized(t) { m.remove(k) } } }
    companion object { private val conta = AtomicInt(1); private val atual = Mapa(); private var padrao: UncaughtExceptionHandler? = null; private val tela by lazy { Thread(null, "main") }
        const val NORM_PRIORITY = 5; const val MIN_PRIORITY = 1; const val MAX_PRIORITY = 10
        fun currentThread(): Thread = atual[pthread_self().toLong()] ?: if (NSThread.isMainThread) tela else Thread(null, "outro").also { atual[pthread_self().toLong()] = it }
        fun sleep(ms: Long) { NSThread.sleepForTimeInterval(ms / 1000.0) }
        fun getDefaultUncaughtExceptionHandler() = padrao
        fun setDefaultUncaughtExceptionHandler(h: UncaughtExceptionHandler?) { padrao = h } } }
internal fun pthread_t?.toLong(): Long = this?.rawValue?.toLong() ?: 0L
fun thread(start: Boolean = true, isDaemon: Boolean = false, name: String? = null, priority: Int = -1, block: () -> Unit): Thread = Thread(block, name ?: "fio").also { if (priority > 0) it.priority = priority; if (start) it.start() }

// ---- System, Math e companhia ----
object System { fun nanoTime(): Long = clock_gettime_nsec_np(CLOCK_UPTIME_RAW.toUInt()).toLong()
    fun currentTimeMillis(): Long = (NSDate().timeIntervalSince1970 * 1000).toLong()
    fun identityHashCode(x: Any?): Int = x?.identityHashCode() ?: 0
    fun gc() = kotlin.native.runtime.GC.schedule()
    fun <T> arraycopy(a: Array<T>, i: Int, b: Array<T>, j: Int, n: Int) { a.copyInto(b, j, i, i + n) }
    fun arraycopy(a: ByteArray, i: Int, b: ByteArray, j: Int, n: Int) { a.copyInto(b, j, i, i + n) }
    fun arraycopy(a: ShortArray, i: Int, b: ShortArray, j: Int, n: Int) { a.copyInto(b, j, i, i + n) }
    fun arraycopy(a: IntArray, i: Int, b: IntArray, j: Int, n: Int) { a.copyInto(b, j, i, i + n) }
    fun arraycopy(a: FloatArray, i: Int, b: FloatArray, j: Int, n: Int) { a.copyInto(b, j, i, i + n) }
    fun arraycopy(a: DoubleArray, i: Int, b: DoubleArray, j: Int, n: Int) { a.copyInto(b, j, i, i + n) } }
object Math { const val PI = kotlin.math.PI; const val E = kotlin.math.E
    fun abs(a: Int) = kotlin.math.abs(a)
            fun abs(a: Long) = kotlin.math.abs(a)
            fun abs(a: Float) = kotlin.math.abs(a)
            fun abs(a: Double) = kotlin.math.abs(a)
    fun max(a: Int, b: Int) = kotlin.math.max(a, b)
            fun max(a: Long, b: Long) = kotlin.math.max(a, b)
            fun max(a: Float, b: Float) = kotlin.math.max(a, b)
            fun max(a: Double, b: Double) = kotlin.math.max(a, b)
    fun min(a: Int, b: Int) = kotlin.math.min(a, b)
            fun min(a: Long, b: Long) = kotlin.math.min(a, b)
            fun min(a: Float, b: Float) = kotlin.math.min(a, b)
            fun min(a: Double, b: Double) = kotlin.math.min(a, b)
    fun round(a: Double): Long = if (a.isNaN()) 0L else kotlin.math.floor(a + .5).toLong()
            fun round(a: Float): Int = if (a.isNaN()) 0 else kotlin.math.floor(a + .5f).toInt()
    fun sin(a: Double) = kotlin.math.sin(a)
            fun cos(a: Double) = kotlin.math.cos(a)
            fun tan(a: Double) = kotlin.math.tan(a)
            fun tanh(a: Double) = kotlin.math.tanh(a)
            fun atan2(a: Double, b: Double) = kotlin.math.atan2(a, b)
            fun sqrt(a: Double) = kotlin.math.sqrt(a)
            fun pow(a: Double, b: Double) = a.pow_(b)
    fun exp(a: Double) = kotlin.math.exp(a)
            fun log(a: Double) = kotlin.math.ln(a)
            fun log10(a: Double) = kotlin.math.log10(a)
            fun floor(a: Double) = kotlin.math.floor(a)
            fun ceil(a: Double) = kotlin.math.ceil(a)
            fun hypot(a: Double, b: Double) = kotlin.math.hypot(a, b)
            fun signum(a: Double) = kotlin.math.sign(a)
            fun signum(a: Float) = kotlin.math.sign(a)
    fun toDegrees(a: Double) = a * 180.0 / kotlin.math.PI
            fun toRadians(a: Double) = a / 180.0 * kotlin.math.PI
            fun random() = kotlin.random.Random.nextDouble()
    private fun Double.pow_(b: Double) = platform.posix.pow(this, b) }
class Runtime { fun availableProcessors(): Int = NSProcessInfo.processInfo.activeProcessorCount.toInt()
            fun maxMemory(): Long = 512L shl 20
            companion object { private val r = Runtime(); fun getRuntime() = r } }
class InterruptedException(m: String? = null) : Exception(m); class SecurityException(m: String? = null) : RuntimeException(m)
fun Throwable.printStackTrace(p: java.io.PrintWriter) { p.write(stackTraceToString()) }

// ---- texto ----
class Charset(val nome: String)
object Charsets { val UTF_8 = Charset("UTF-8"); val US_ASCII = Charset("US-ASCII"); val ISO_8859_1 = Charset("ISO-8859-1") }
fun String(b: ByteArray, c: Charset = Charsets.UTF_8): String = if (c === Charsets.ISO_8859_1) b.map { (it.toInt() and 255).toChar() }.joinToString("") else b.decodeToString()
fun String(b: ByteArray, de: Int, n: Int, c: Charset = Charsets.UTF_8): String = b.copyOfRange(de, de + n).let { String(it, c) }
fun ByteArray.toString(c: Charset) = String(this, c)
fun <T> MutableList<T>.shuffle(r: java.util.Random) { for (i in size downTo 2) { val j = r.nextInt(i); val x = this[i - 1]; this[i - 1] = this[j]; this[j] = x } }
fun <T> Iterable<T>.shuffled(r: java.util.Random): List<T> = toMutableList().also { it.shuffle(r) }
fun String.toByteArray(c: Charset = Charsets.UTF_8): ByteArray = if (c === Charsets.ISO_8859_1) ByteArray(length) { this[it].code.toByte() } else encodeToByteArray()
fun String.lowercase(l: java.util.Locale) = lowercase()
fun String.uppercase(l: java.util.Locale) = uppercase()
fun String.format(l: java.util.Locale?, vararg a: Any?): String = Forma.faz(this, a)
fun String.format(vararg a: Any?): String = Forma.faz(this, a)
object Forma { fun faz(f: String, a: Array<out Any?>): String { val o = StringBuilder(); var i = 0; var k = 0
        while (i < f.length) { val c = f[i]; if (c != '%') { o.append(c); i++; continue }; var j = i + 1; var zero = false; var mais = false; var esq = false; var virg = false; var alt = false
            while (j < f.length && f[j] in "0+-, #") { when (f[j]) { '0' -> zero = true; '+' -> mais = true; '-' -> esq = true; ',' -> virg = true; '#' -> alt = true }; j++ }
            var larg = 0; while (j < f.length && f[j].isDigit()) { larg = larg * 10 + (f[j] - '0'); j++ }; if (j < f.length && f[j] == '$') { k = larg - 1; larg = 0; j++; while (j < f.length && f[j] in "0+-,") { when (f[j]) { '0' -> zero = true; '+' -> mais = true; '-' -> esq = true; ',' -> virg = true }; j++ }; while (j < f.length && f[j].isDigit()) { larg = larg * 10 + (f[j] - '0'); j++ } }
            var prec = -1; if (j < f.length && f[j] == '.') { j++; prec = 0; while (j < f.length && f[j].isDigit()) { prec = prec * 10 + (f[j] - '0'); j++ } }
            val t = f[j]; i = j + 1; if (t == '%') { o.append('%'); continue }; if (t == 'n') { o.append('\n'); continue }; val v = a[k++]
            var s = when (t) { 'd' -> { val s = (v as Number).toLong().toString(); if (virg) milhar(s) else s }; 'x' -> hex(v); 'X' -> hex(v).uppercase(); 'f' -> { val s = fixo((v as Number).toDouble(), if (prec < 0) 6 else prec); if (virg) milhar(s) else s }; 'e' -> v.toString(); 'c' -> if (v is Int) v.toChar().toString() else v.toString(); 'b' -> v.toString(); else -> v.toString().let { if (prec >= 0) it.take(prec) else it } }
            if (mais && t in "df" && !s.startsWith("-")) s = "+$s"
            if (s.length < larg) s = if (esq) s.padEnd(larg) else if (zero && t != 's') { val sinal = if (s[0] in "+-") s.take(1) else ""; sinal + s.drop(sinal.length).padStart(larg - sinal.length, '0') } else s.padStart(larg); o.append(s) }
        return o.toString() }
    private fun hex(v: Any?): String = when (v) { is Byte -> (v.toInt() and 255).toString(16); is Short -> (v.toInt() and 0xffff).toString(16); is Int -> v.toUInt().toString(16); is Long -> v.toULong().toString(16); else -> v.toString() }
    private fun milhar(s: String): String { val n = if (s.startsWith("-")) 1 else 0; val p = s.indexOf('.').let { if (it < 0) s.length else it }; val o = StringBuilder(s.take(n)); for (i in n until p) { if (i > n && (p - i) % 3 == 0) o.append(','); o.append(s[i]) }; return o.append(s.substring(p)).toString() }
    /** arredonda como o Java: meio para cima, em cima do número escrito em decimal */
    fun fixo(d: Double, n: Int): String { if (d.isNaN()) return "NaN"; if (d.isInfinite()) return if (d > 0) "Infinity" else "-Infinity"; val neg = d < 0 || (d == 0.0 && 1 / d < 0); var t = kotlin.math.abs(d).toString(); var e = 0; val pe = t.indexOfFirst { it == 'E' || it == 'e' }; if (pe >= 0) { e = t.substring(pe + 1).toInt(); t = t.substring(0, pe) }
        val pp = t.indexOf('.'); var ds = t.replace(".", ""); var pt = (if (pp < 0) t.length else pp) + e; if (pt <= 0) { ds = "0".repeat(1 - pt) + ds; pt = 1 }; if (ds.length < pt) ds = ds.padEnd(pt, '0'); val quer = pt + n; val dig: String
        if (ds.length <= quer) dig = ds.padEnd(quer, '0') else { val c = ds.take(quer).toCharArray(); if (ds[quer] >= '5') { var i = quer - 1; while (i >= 0) { if (c[i] == '9') { c[i] = '0'; i-- } else { c[i] = c[i] + 1; break } }; if (i < 0) { dig = "1" + c.concatToString(); pt += 1 } else dig = c.concatToString() } else dig = c.concatToString() }
        var int = dig.take(pt).trimStart('0'); if (int.isEmpty()) int = "0"; val fr = dig.drop(pt); return (if (neg) "-" else "") + int + if (n > 0) ".$fr" else "" } }

// ---- programa à parte: no iPhone roda como um fio dentro do próprio app ----
abstract class Process { abstract val inputStream: java.io.InputStream; abstract val outputStream: java.io.OutputStream; abstract fun waitFor(): Int; abstract fun destroy() }
class ProcessBuilder(private val a: List<String>) { constructor(vararg s: String) : this(s.toList()); fun redirectErrorStream(b: Boolean) = this
            fun start(): Process = br.proedit.ios.Programas.abre(a) }

inline fun <reified T> T?.javaNome(): String = T::class.simpleName ?: "?"
val Throwable.stackTrace get() = getStackTrace()
fun DoubleArray.clone() = copyOf()
            fun FloatArray.clone() = copyOf()
            fun IntArray.clone() = copyOf()
            fun ByteArray.clone() = copyOf()
            fun ShortArray.clone() = copyOf()
            fun LongArray.clone() = copyOf()
            fun BooleanArray.clone() = copyOf()
            inline fun <reified T> Array<T>.clone(): Array<T> = copyOf()
fun <K : Comparable<K>, V> Map<out K, V>.toSortedMap(): Map<K, V> { val o = LinkedHashMap<K, V>(); for (k in keys.sorted()) @Suppress("UNCHECKED_CAST") o.put(k, (this as Map<K, V>)[k] as V); return o }
