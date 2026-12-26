@file:OptIn(ExperimentalForeignApi::class, ExperimentalNativeApi::class)
@file:Suppress("unused")
package java.nio

import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.ref.createCleaner
import kotlinx.cinterop.*
import platform.posix.*

class ByteOrder private constructor(val nome: String) { companion object { val LITTLE_ENDIAN = ByteOrder("L"); val BIG_ENDIAN = ByteOrder("B"); fun nativeOrder() = LITTLE_ENDIAN } }
/** dono: segura a memória viva enquanto alguém usa */
abstract class Buffer(val dono: Any?, protected val cap: Int) { var carga: Any? = null; protected var pos = 0; protected var lim = cap; fun capacity() = cap
            fun position() = pos
            fun limit() = lim
            fun remaining() = lim - pos
            fun hasRemaining() = pos < lim
    protected fun anda(n: Int): Int { if (pos + n > lim) throw IndexOutOfBoundsException("buffer: $pos+$n > $lim"); val p = pos; pos += n; return p }
    abstract val aqui: COpaquePointer? }
typealias MappedByteBuffer = ByteBuffer
class ByteBuffer(private val p: CPointer<ByteVar>?, cap: Int, dono: Any?, private val a: ByteArray? = null) : Buffer(dono, cap) { private var big = true; override val aqui: COpaquePointer? get() = p + pos; val ini get() = p
    fun array(): ByteArray = a ?: throw UnsupportedOperationException("sem array")
    fun order(o: ByteOrder): ByteBuffer { big = o === ByteOrder.BIG_ENDIAN; return this }
    fun position(n: Int): ByteBuffer { pos = n; return this }
    fun limit(n: Int): ByteBuffer { lim = n; if (pos > n) pos = n; return this }
    fun clear(): ByteBuffer { pos = 0; lim = cap; return this }
    fun rewind(): ByteBuffer { pos = 0; return this }
    fun flip(): ByteBuffer { lim = pos; pos = 0; return this }
    fun get(): Byte = p!![anda(1)]
            operator fun get(i: Int): Byte = p!![i]
            fun put(b: Byte): ByteBuffer { p!![anda(1)] = b; return this }
    fun put(i: Int, b: Byte): ByteBuffer { p!![i] = b; return this }
    fun get(b: ByteArray, de: Int = 0, n: Int = b.size): ByteBuffer { val i = anda(n); if (n > 0) b.usePinned { memcpy(it.addressOf(de), p + i, n.toULong()) }; return this }
    fun put(b: ByteArray, de: Int = 0, n: Int = b.size): ByteBuffer { val i = anda(n); if (n > 0) b.usePinned { memcpy(p + i, it.addressOf(de), n.toULong()) }; return this }
    fun put(o: ByteBuffer): ByteBuffer { val n = o.remaining(); val i = anda(n); memcpy(p + i, o.aqui, n.toULong()); o.position(o.limit()); return this }
    private fun le(i: Int, n: Int): Long { var v = 0L; for (k in 0 until n) { val b = p!![i + k].toLong() and 255; v = if (big) (v shl 8) or b else v or (b shl (8 * k)) }; return v }
    private fun poe(i: Int, n: Int, v: Long) { for (k in 0 until n) p!![i + k] = (v ushr (8 * if (big) n - 1 - k else k)).toByte() }
    fun getInt() = le(anda(4), 4).toInt()
            val int get() = getInt(); fun getInt(i: Int) = le(i, 4).toInt()
            fun getShort() = le(anda(2), 2).toShort()
            val short get() = getShort(); fun getLong() = le(anda(8), 8)
            val long get() = getLong(); fun getFloat() = Float.fromBits(getInt())
            val float get() = getFloat()
    fun putInt(v: Int): ByteBuffer { poe(anda(4), 4, v.toLong()); return this }
    fun putInt(i: Int, v: Int): ByteBuffer { poe(i, 4, v.toLong()); return this }
    fun putShort(v: Short): ByteBuffer { poe(anda(2), 2, v.toLong()); return this }
    fun putLong(v: Long): ByteBuffer { poe(anda(8), 8, v); return this }
    fun putFloat(v: Float) = putInt(v.toRawBits())
    fun slice() = ByteBuffer(p + pos, remaining(), this)
    fun duplicate() = ByteBuffer(p, cap, this).also { it.big = big; it.pos = pos; it.lim = lim }
    fun asFloatBuffer() = FloatBuffer((p + pos)?.reinterpret(), remaining() / 4, this)
            fun asShortBuffer() = ShortBuffer((p + pos)?.reinterpret(), remaining() / 2, this)
            fun asIntBuffer() = IntBuffer((p + pos)?.reinterpret(), remaining() / 4, this)
    companion object { fun allocate(n: Int) = wrap(ByteArray(n))
            fun allocateDirect(n: Int) = wrap(ByteArray(n))
        fun wrap(b: ByteArray): ByteBuffer { if (b.isEmpty()) return ByteBuffer(null, 0, b, b); val f = b.pin(); return ByteBuffer(f.addressOf(0), b.size, Preso(f), b) }
        fun wrap(b: ByteArray, de: Int, n: Int) = wrap(b).position(de).limit(de + n) } }
private class Preso(f: Pinned<ByteArray>) { private val c = createCleaner(f) { it.unpin() } }
class ShortBuffer(private val p: CPointer<ShortVar>?, cap: Int, dono: Any?) : Buffer(dono, cap) { override val aqui: COpaquePointer? get() = p + pos; fun position(n: Int): ShortBuffer { pos = n; return this }; fun limit(n: Int): ShortBuffer { lim = n; return this }; operator fun get(i: Int): Short = p!![i]
            fun get(): Short = p!![anda(1)]
    fun get(b: ShortArray, de: Int = 0, n: Int = b.size): ShortBuffer { val i = anda(n); if (n > 0) b.usePinned { memcpy(it.addressOf(de), p + i, n.toULong() * 2u) }; return this }
    fun put(b: ShortArray, de: Int = 0, n: Int = b.size): ShortBuffer { val i = anda(n); if (n > 0) b.usePinned { memcpy(p + i, it.addressOf(de), n.toULong() * 2u) }; return this }
    fun put(i: Int, v: Short): ShortBuffer { p!![i] = v; return this } }
class FloatBuffer(private val p: CPointer<FloatVar>?, cap: Int, dono: Any?) : Buffer(dono, cap) { override val aqui: COpaquePointer? get() = p + pos; fun position(n: Int): FloatBuffer { pos = n; return this }; operator fun get(i: Int): Float = p!![i]
            fun get(): Float = p!![anda(1)]
    fun put(b: FloatArray, de: Int = 0, n: Int = b.size): FloatBuffer { val i = anda(n); if (n > 0) b.usePinned { memcpy(p + i, it.addressOf(de), n.toULong() * 4u) }; return this }
    fun get(b: FloatArray, de: Int = 0, n: Int = b.size): FloatBuffer { val i = anda(n); if (n > 0) b.usePinned { memcpy(it.addressOf(de), p + i, n.toULong() * 4u) }; return this }
    fun put(i: Int, v: Float): FloatBuffer { p!![i] = v; return this } }
class IntBuffer(private val p: CPointer<IntVar>?, cap: Int, dono: Any?) : Buffer(dono, cap) { override val aqui: COpaquePointer? get() = p + pos; fun position(n: Int): IntBuffer { pos = n; return this }; operator fun get(i: Int): Int = p!![i]
    fun get(b: IntArray, de: Int = 0, n: Int = b.size): IntBuffer { val i = anda(n); if (n > 0) b.usePinned { memcpy(it.addressOf(de), p + i, n.toULong() * 4u) }; return this }
    fun put(b: IntArray): IntBuffer { val i = anda(b.size); if (b.isNotEmpty()) b.usePinned { memcpy(p + i, it.addressOf(0), b.size.toULong() * 4u) }; return this } }
