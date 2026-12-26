@file:Suppress("unused")
package java.util.concurrent
import java.lang.*
fun interface ThreadFactory { fun newThread(r: Runnable): Thread }
class ExecutorService(private val f: ThreadFactory?) { private val q = ArrayDeque<Runnable>(); private val t = Object(); private var fim = false; private var fio: Thread? = null
    private fun roda() { while (true) { val r: Runnable; synchronized(t) { while (q.isEmpty() && !fim) t.wait(); if (q.isEmpty()) return; r = q.removeFirst() }; r.run() } }
    fun execute(r: Runnable) { synchronized(t) { q.addLast(r); if (fio == null) { val x = object : Runnable { override fun run() = roda() }; fio = (f?.newThread(x) ?: Thread(x, "fila")).also { it.start() } }; t.notifyAll() } }
    fun execute(r: () -> Unit) = execute(object : Runnable { override fun run() = r() })
    fun shutdown() { synchronized(t) { fim = true; t.notifyAll() } } }
object Executors { fun newSingleThreadExecutor(f: ThreadFactory? = null) = ExecutorService(f) }
