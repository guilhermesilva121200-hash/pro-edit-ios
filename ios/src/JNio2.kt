@file:OptIn(ExperimentalForeignApi::class, kotlin.experimental.ExperimentalNativeApi::class)
@file:Suppress("unused")
package java.nio.channels
import java.io.*
import java.nio.ByteBuffer
import kotlin.native.ref.createCleaner
import kotlinx.cinterop.*
import platform.posix.*
class FileChannel(private val f: File, private val fd: Int) { enum class MapMode { READ_ONLY, READ_WRITE }
    private class Mapa(val p: COpaquePointer, val n: ULong)
    private class Dono(m: Mapa) { private val c = createCleaner(m) { munmap(it.p, it.n) } }
    fun map(m: MapMode, de: Long, n: Long): ByteBuffer { if (n == 0L) return ByteBuffer(null, 0, null); val folga = de % 16384; val t = (n + folga).toULong(); val p = mmap(null, t, PROT_READ, MAP_PRIVATE, fd, de - folga); if (p == null || p == MAP_FAILED) throw IOException("mmap $errno"); return ByteBuffer(p.reinterpret<ByteVar>() + folga, n.toInt(), Dono(Mapa(p, t))) } }
