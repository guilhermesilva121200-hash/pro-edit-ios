@file:OptIn(ExperimentalForeignApi::class)
@file:Suppress("unused")
package java.util.zip
import java.io.*
import kotlinx.cinterop.*
import platform.zlib.*

class Deflater(private val nivel: Int = 6, private val cru: Boolean = false) { private val z = nativeHeap.alloc<z_stream>(); private var ent: Pinned<ByteArray>? = null; private var fim = false; private var acabou = false
    init { z.zalloc = null; z.zfree = null; z.opaque = null; deflateInit2_(z.ptr, nivel, Z_DEFLATED, if (cru) -15 else 15, 8, Z_DEFAULT_STRATEGY, zlibVersion()?.toKString(), sizeOf<z_stream>().toInt()) }
    fun setInput(b: ByteArray, de: Int = 0, n: Int = b.size) { ent?.unpin(); ent = null; if (n > 0) { val p = b.pin(); ent = p; z.next_in = p.addressOf(de).reinterpret() }; z.avail_in = n.toUInt() }
    fun needsInput() = z.avail_in == 0u
    fun setLevel(n: Int) { deflateParams(z.ptr, n, Z_DEFAULT_STRATEGY) }
    fun finish() { fim = true }
    fun finished() = acabou
    fun reset() { deflateReset(z.ptr); fim = false; acabou = false; z.avail_in = 0u }
    fun deflate(o: ByteArray, de: Int = 0, n: Int = o.size - de): Int = o.usePinned { p -> z.next_out = p.addressOf(de).reinterpret(); z.avail_out = n.toUInt(); val r = platform.zlib.deflate(z.ptr, if (fim) Z_FINISH else Z_NO_FLUSH); if (r == Z_STREAM_END) acabou = true; n - z.avail_out.toInt() }
    fun end() { ent?.unpin(); ent = null; deflateEnd(z.ptr); nativeHeap.free(z) } }
class Inflater(cru: Boolean = false) { private val z = nativeHeap.alloc<z_stream>(); private var ent: Pinned<ByteArray>? = null; private var acabou = false
    init { z.zalloc = null; z.zfree = null; z.opaque = null; z.next_in = null; z.avail_in = 0u; inflateInit2_(z.ptr, if (cru) -15 else 15, zlibVersion()?.toKString(), sizeOf<z_stream>().toInt()) }
    fun setInput(b: ByteArray, de: Int = 0, n: Int = b.size) { ent?.unpin(); ent = null; if (n > 0) { val p = b.pin(); ent = p; z.next_in = p.addressOf(de).reinterpret() }; z.avail_in = n.toUInt() }
    val sobra get() = z.avail_in.toInt(); fun needsInput() = z.avail_in == 0u
            fun finished() = acabou
    fun inflate(o: ByteArray, de: Int = 0, n: Int = o.size - de): Int { if (n == 0) return 0; return o.usePinned { p -> z.next_out = p.addressOf(de).reinterpret(); z.avail_out = n.toUInt(); val r = platform.zlib.inflate(z.ptr, Z_NO_FLUSH); if (r == Z_STREAM_END) acabou = true else if (r != Z_OK && r != Z_BUF_ERROR) throw ZipException("arquivo compactado com defeito ($r)"); n - z.avail_out.toInt() } }
    fun reset() { inflateReset(z.ptr); acabou = false; z.avail_in = 0u }
    fun end() { ent?.unpin(); ent = null; inflateEnd(z.ptr); nativeHeap.free(z) } }
class ZipException(m: String) : IOException(m)
class ZipEntry(val name: String) { var crc = 0L; var tam = 0L; var comp = 0L; internal var onde = 0L; val isDirectory get() = name.endsWith("/") }
private fun soma(c: Long, b: ByteArray, de: Int, n: Int): Long = if (n == 0) c else b.usePinned { crc32(c.toULong(), it.addressOf(de).reinterpret(), n.toUInt()).toLong() }
/** o mesmo formato do Java: compactado, com os tamanhos depois do conteúdo, e zip64 quando passa de 4 GB */
class ZipOutputStream(private val o: OutputStream) : OutputStream() { private var p = 0L; private var e: ZipEntry? = null; private val def = Deflater(6, true); private var nivel = 6; private var mudou = false; private val feitas = ArrayList<ZipEntry>(); private val sai = ByteArray(1 shl 16); private var acabou = false
    private fun n(v: Long, k: Int) { o.write(ByteArray(k) { (v ushr (8 * it)).toByte() }); p += k }
    fun setLevel(n: Int) { if (n != nivel) { nivel = n; mudou = true } }
    fun putNextEntry(x: ZipEntry) { closeEntry(); x.onde = p; e = x; def.reset(); if (mudou) { def.setLevel(nivel); mudou = false }; val nm = x.name.encodeToByteArray(); n(0x04034b50, 4); n(20, 2); n(0x0808, 2); n(8, 2); n(0, 2); n(0x5C99, 2); n(0, 4); n(0, 4); n(0, 4); n(nm.size.toLong(), 2); n(0, 2); o.write(nm); p += nm.size }
    private fun solta() { while (true) { val k = def.deflate(sai); if (k > 0) { o.write(sai, 0, k); p += k; e!!.comp += k }; if (k < sai.size) break } }
    override fun write(b: ByteArray, de: Int, n: Int) { val x = e ?: throw IOException("sem entrada"); if (n == 0) return; x.crc = soma(x.crc, b, de, n); x.tam += n; def.setInput(b, de, n); solta() }
    fun closeEntry() { val x = e ?: return; def.setInput(ByteArray(0)); def.finish(); while (!def.finished()) solta(); n(0x08074b50, 4); n(x.crc, 4); val g = if (x.tam > 0xFFFFFFFFL || x.comp > 0xFFFFFFFFL) 8 else 4; n(x.comp, g); n(x.tam, g); feitas += x; e = null }
    private fun acaba() { if (acabou) return; acabou = true; closeEntry(); val ini = p; for (x in feitas) { val nm = x.name.encodeToByteArray(); val M = 0xFFFFFFFFL; val g = x.tam > M || x.comp > M || x.onde > M; n(0x02014b50, 4); n(if (g) 45 else 20, 2); n(if (g) 45 else 20, 2); n(0x0808, 2); n(8, 2); n(0, 2); n(0x5C99, 2); n(x.crc, 4); n(if (g) M else x.comp, 4); n(if (g) M else x.tam, 4); n(nm.size.toLong(), 2); n(if (g) 28 else 0, 2); n(0, 2); n(0, 2); n(0, 2); n(0, 4); n(if (g) M else x.onde, 4); o.write(nm); p += nm.size; if (g) { n(1, 2); n(24, 2); n(x.tam, 8); n(x.comp, 8); n(x.onde, 8) } }
        val t = p - ini; if (p > 0xFFFFFFFFL) { val z = p; n(0x06064b50, 4); n(44, 8); n(45, 2); n(45, 2); n(0, 4); n(0, 4); n(feitas.size.toLong(), 8); n(feitas.size.toLong(), 8); n(t, 8); n(ini, 8); n(0x07064b50, 4); n(0, 4); n(z, 8); n(1, 4) }
        n(0x06054b50, 4); n(0, 4); n(feitas.size.toLong(), 2); n(feitas.size.toLong(), 2); n(minOf(t, 0xFFFFFFFFL), 4); n(minOf(ini, 0xFFFFFFFFL), 4); n(0, 2); def.end() }
    fun finish() { acaba(); o.flush() }
    override fun flush() = o.flush()
    override fun close() { try { acaba() } finally { o.close() } } }
class ZipInputStream(private val i: InputStream) : InputStream() { private val b = ByteArray(1 shl 16); private var p = 0; private var f = 0; private var inf: Inflater? = null; private var e: ZipEntry? = null; private var modo = 0; private var resta = 0L; private var desc = false; private var acabou = true
    private fun enche(): Boolean { f = i.read(b, 0, b.size); p = 0; if (f <= 0) { f = 0; return false }; return true }
    private fun um(): Int { if (p >= f && !enche()) return -1; return b[p++].toInt() and 255 }
    private fun n(k: Int): Long { var v = 0L; for (q in 0 until k) { val c = um(); if (c < 0) throw EOFException("zip cortado"); v = v or (c.toLong() shl (8 * q)) }; return v }
    val nextEntry: ZipEntry? get() { closeEntry(); val c = um(); if (c < 0) return null; val s = c.toLong() or (n(3) shl 8); if (s != 0x04034b50L) return null; n(2); val fl = n(2).toInt(); modo = n(2).toInt(); n(4); val crc = n(4); var comp = n(4); var tam = n(4); val nn = n(2).toInt(); val nx = n(2).toInt(); val nm = ByteArray(nn) { n(1).toByte() }.decodeToString(); val x = ByteArray(nx) { n(1).toByte() }
        fun g(a: Int, k: Int): Long { var v = 0L; for (q in 0 until k) v = v or ((x[a + q].toLong() and 255) shl (8 * q)); return v }
        var q = 0; while (q + 4 <= nx) { val id = g(q, 2); val t = g(q + 2, 2).toInt(); if (id == 1L) { var a = q + 4; if (tam == 0xFFFFFFFFL) { tam = g(a, 8); a += 8 }; if (comp == 0xFFFFFFFFL) comp = g(a, 8) }; q += 4 + t }
        desc = fl and 8 != 0; acabou = false; resta = comp; if (modo == 8) inf = Inflater(true) else if (modo != 0 || desc) throw IOException("tipo de zip que não conheço"); lidos = 0L; return ZipEntry(nm).also { it.crc = crc; it.tam = tam; it.comp = comp; e = it } }
    private var lidos = 0L; private var gastos = 0L
    override fun read(b: ByteArray, de: Int, n: Int): Int { if (acabou || e == null) return -1; if (n == 0) return 0
        if (modo == 0) { if (resta <= 0) { fecha(); return -1 }; if (p >= f && !enche()) throw EOFException("zip cortado"); val k = minOf(n.toLong(), resta, (f - p).toLong()).toInt(); this.b.copyInto(b, de, p, p + k); p += k; resta -= k; return k }
        val x = inf!!; while (true) { if (x.finished()) { fecha(); return -1 }; if (p >= f && !enche()) throw EOFException("zip cortado"); x.setInput(this.b, p, f - p); val k = x.inflate(b, de, n); val s = x.sobra; gastos += f - p - s; p = f - s; if (k > 0) { lidos += k; return k } } }
    private fun fecha() { if (acabou) return; acabou = true; inf?.end(); inf = null; if (desc) { val a = n(4); if (a == 0x08074b50L) n(4); val g = if (gastos > 0xFFFFFFFFL || lidos > 0xFFFFFFFFL) 8 else 4; n(g); n(g) }; gastos = 0; e = null }
    fun closeEntry() { if (e != null && !acabou) { val t = ByteArray(1 shl 16); while (read(t, 0, t.size) >= 0) {} } }
    override fun close() { inf?.end(); inf = null; i.close() } }
