@file:OptIn(ExperimentalForeignApi::class)
@file:Suppress("unused", "UNUSED_PARAMETER")
package android.os
import java.io.File
import java.lang.*
import java.lang.Runnable
import br.proedit.ios.*
import kotlinx.cinterop.*
import platform.Foundation.*
import platform.UIKit.*
import platform.darwin.*

object Build { val MANUFACTURER = "Apple"; val HARDWARE = "ios"; val DEVICE = "iPhone"; val MODEL: String by lazy { memScoped { val u = alloc<platform.posix.utsname>(); platform.posix.uname(u.ptr); (NSProcessInfo.processInfo.environment["SIMULATOR_MODEL_IDENTIFIER"] as? String) ?: u.machine.toKString() } }
    object VERSION { val SDK_INT = 33; val RELEASE: String get() = UIDevice.currentDevice.systemVersion }; object VERSION_CODES { const val Q = 29; const val M = 23 } }
interface Parcelable; interface IBinder
class Bundle { internal val m = HashMap<String, Any?>(); fun putInt(k: String, v: Int) { m[k] = v }; fun putString(k: String, v: String?) { m[k] = v }; fun getString(k: String): String? = m[k] as? String }
class Looper internal constructor(internal val fio: Fila?) { companion object { private val tela = Looper(null); fun getMainLooper() = tela
            fun myLooper(): Looper? = if (NSThread.isMainThread) tela else null } }
/** fila de um fio que não é o da tela */
internal class Fila { private class I(val r: Runnable, val em: Long, val n: Long); private val q = ArrayList<I>(); private val t = Object(); private var fim = false; private var n = 0L
    fun poe(r: Runnable, ms: Long) { synchronized(t) { val i = I(r, System.nanoTime() + ms * 1_000_000, n++); var k = q.size; while (k > 0 && q[k - 1].em > i.em) k--; q.add(k, i); t.notifyAll() } }
    fun tira(r: Runnable?) { synchronized(t) { q.removeAll { r == null || it.r === r } } }
    fun acaba() { synchronized(t) { fim = true; t.notifyAll() } }
    fun roda() { while (true) { val i: I; synchronized(t) { while (true) { if (fim) return; val a = q.firstOrNull(); if (a == null) t.wait() else { val f = a.em - System.nanoTime(); if (f <= 0) break; t.wait(f / 1_000_000 + 1) } }; i = q.removeAt(0) }; autoreleasepool { i.r.run() } } } }
/** o fio da tela: cada tarefa espera a arrumação da tela que já estava pedida, como no Android */
internal object Principal { private class I(val r: Runnable) { var vale = true }; private val vivos = ArrayList<I>()
    fun poe(r: Runnable, ms: Long, dono: Any?) { val i = I(r); synchronized(vivos) { vivos += i }; val f: () -> Unit = { val vai = synchronized(vivos) { vivos.remove(i); i.vale }; if (vai) { br.proedit.ios.Tela.arruma(); r.run() } }; if (ms <= 0) dispatch_async(dispatch_get_main_queue(), f) else dispatch_after(dispatch_time(DISPATCH_TIME_NOW, ms * 1_000_000), dispatch_get_main_queue(), f) }
    fun tira(r: Runnable) { synchronized(vivos) { vivos.removeAll { (it.r === r).also { s -> if (s) it.vale = false } } } } }
class Handler(private val l: Looper) { constructor() : this(Looper.getMainLooper()); private val meus = ArrayList<Runnable>(); val looper get() = l
    fun post(r: Runnable): Boolean = postDelayed(r, 0)
            fun post(r: () -> Unit) = postDelayed(Runnable(r), 0)
            fun postDelayed(r: () -> Unit, ms: Long) = postDelayed(Runnable(r), ms)
    fun postDelayed(r: Runnable, ms: Long): Boolean { val f = l.fio; if (f != null) f.poe(r, ms) else Principal.poe(r, ms, this); return true }
    fun removeCallbacks(r: Runnable) { l.fio?.tira(r) ?: Principal.tira(r) }
    fun removeCallbacksAndMessages(x: Any?) { l.fio?.tira(null) } }
class HandlerThread(n: String) { private val f = Fila(); private val t = Thread({ f.roda() }, n); val looper = Looper(f); fun start() = t.start()
            fun quit(): Boolean { f.acaba(); return true }; fun quitSafely() = quit()
            fun join() = t.join() }
object PowerManager { const val PARTIAL_WAKE_LOCK = 1; class WakeLock { private var id = UIBackgroundTaskInvalid; fun acquire(ms: Long) { id = UIApplication.sharedApplication.beginBackgroundTaskWithExpirationHandler { release() } }; fun release() { if (id != UIBackgroundTaskInvalid) { UIApplication.sharedApplication.endBackgroundTask(id); id = UIBackgroundTaskInvalid } }; val isHeld get() = id != UIBackgroundTaskInvalid }; fun newWakeLock(k: Int, n: String) = WakeLock() }
object Vibrator { fun vibrate(ms: Long) { Tela.vibra() } }
object Process { const val THREAD_PRIORITY_AUDIO = -16; const val THREAD_PRIORITY_URGENT_AUDIO = -19; const val THREAD_PRIORITY_BACKGROUND = 10; const val THREAD_PRIORITY_DISPLAY = -4; fun setThreadPriority(p: Int) { NSThread.currentThread.qualityOfService = if (p < 0) NSQualityOfServiceUserInteractive else NSQualityOfServiceUtility }; fun myPid() = platform.posix.getpid() }
object Environment { const val DIRECTORY_MOVIES = "Movies"; const val DIRECTORY_DOWNLOADS = "Download"; fun getExternalStoragePublicDirectory(t: String) = File(Pastas.baixados, t) }
object SystemClock { fun uptimeMillis() = System.nanoTime() / 1_000_000
            fun elapsedRealtime() = uptimeMillis() }
