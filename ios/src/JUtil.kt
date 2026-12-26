@file:OptIn(ExperimentalForeignApi::class)
@file:Suppress("unused", "UNUSED_PARAMETER")
package java.util

import java.lang.*
import kotlinx.cinterop.*
import platform.Foundation.*

class Locale(val language: String, val country: String = "") { companion object { val ROOT = Locale(""); val US = Locale("en", "US"); private var p = Locale("pt", "BR"); fun setDefault(l: Locale) { p = l }; fun getDefault() = p } }
class Date(val time: Long = System.currentTimeMillis())
fun interface Comparator2<T> { fun compare(a: T, b: T): Int }
object Arrays { fun fill(a: FloatArray, v: Float) = a.fill(v)
            fun fill(a: FloatArray, i: Int, j: Int, v: Float) = a.fill(v, i, j)
            fun fill(a: IntArray, v: Int) = a.fill(v)
            fun fill(a: ByteArray, v: Byte) = a.fill(v)
            fun fill(a: ShortArray, i: Int, j: Int, v: Short) = a.fill(v, i, j)
            fun fill(a: DoubleArray, v: Double) = a.fill(v)
            fun hashCode(a: IntArray) = a.contentHashCode() }
/** o mesmo sorteio do Java: a mesma semente dá a mesma sequência */
class Random(semente: Long = System.nanoTime()) { private var s = (semente xor 0x5DEECE66DL) and ((1L shl 48) - 1); private var g = Double.NaN
    private fun next(b: Int): Int { s = (s * 0x5DEECE66DL + 0xBL) and ((1L shl 48) - 1); return (s ushr (48 - b)).toInt() }
    fun nextInt() = next(32)
    fun nextInt(n: Int): Int { var r = next(31); val m = n - 1; if (n and m == 0) return ((n * r.toLong()) shr 31).toInt(); var u = r; while (true) { r = u % n; if (u - r + m >= 0) return r; u = next(31) } }
    fun nextInt(a: Int, b: Int) = a + nextInt(b - a)
    fun nextLong() = (next(32).toLong() shl 32) + next(32)
            fun nextBoolean() = next(1) != 0
            fun nextFloat() = next(24) / (1 shl 24).toFloat()
            fun nextDouble() = ((next(26).toLong() shl 27) + next(27)) * 1.1102230246251565E-16
            fun nextDouble(a: Double, b: Double) = a + nextDouble() * (b - a)
    fun nextGaussian(): Double { if (!g.isNaN()) { val x = g; g = Double.NaN; return x }; while (true) { val a = 2 * nextDouble() - 1; val b = 2 * nextDouble() - 1; val q = a * a + b * b; if (q < 1 && q != 0.0) { val m = kotlin.math.sqrt(-2 * kotlin.math.ln(q) / q); g = b * m; return a * m } } } }
/** mapa que esquece o mais antigo, como o LinkedHashMap do Java com removeEldestEntry */
open class MapaLRU<K, V>(cap: Int = 16, f: Float = .75f, private val acesso: Boolean = false) : AbstractMutableMap<K, V>() { private val m = LinkedHashMap<K, V>()
    override val entries get() = m.entries; override val size get() = m.size; override fun containsKey(key: K) = m.containsKey(key)
            override fun remove(key: K) = m.remove(key)
            override fun clear() = m.clear()
            override val keys get() = m.keys; override val values get() = m.values
    override operator fun get(key: K): V? { val v = m[key] ?: return null; if (acesso) { m.remove(key); m[key] = v }; return v }
    override fun put(key: K, value: V): V? { val a = if (acesso) m.remove(key) else m[key]; m[key] = value; val e = m.entries.first(); if (removeEldestEntry(e)) m.remove(e.key); return a }
    protected open fun removeEldestEntry(e: MutableMap.MutableEntry<K, V>?): Boolean = false }
