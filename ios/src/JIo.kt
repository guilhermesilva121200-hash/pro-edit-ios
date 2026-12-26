@file:OptIn(ExperimentalForeignApi::class)
@file:Suppress("unused", "UNUSED_PARAMETER")
package java.io

import java.lang.*
import java.nio.channels.FileChannel
import kotlinx.cinterop.*
import platform.Foundation.*
import platform.posix.*

open class IOException(m: String? = null, c: Throwable? = null) : Exception(m, c)
class FileNotFoundException(m: String?) : IOException(m)
class EOFException(m: String? = null) : IOException(m)
interface Closeable : AutoCloseable
class File(p: String) : Comparable<File> { val path: String = if (p.length > 1) p.trimEnd('/') else p; constructor(d: File?, n: String) : this(if (d == null) n else d.path.trimEnd('/') + "/" + n.trimStart('/')); constructor(d: String, n: String) : this(File(d), n)
    val name get() = path.substringAfterLast('/'); val parentFile: File? get() = path.substringBeforeLast('/', "").let { if (it.isEmpty()) null else File(it) }; val parent get() = parentFile?.path; val absolutePath get() = path; val extension get() = name.substringAfterLast('.', ""); val nameWithoutExtension get() = name.substringBeforeLast('.')
    private fun <T> st(f: (stat) -> T): T? = memScoped { val s = alloc<stat>(); if (stat(path, s.ptr) == 0) f(s) else null }
    fun exists() = access(path, F_OK) == 0
            fun length(): Long = st { it.st_size } ?: 0L
            fun lastModified(): Long = st { it.st_mtimespec.tv_sec * 1000 + it.st_mtimespec.tv_nsec / 1_000_000 } ?: 0L
    fun setLastModified(t: Long): Boolean = memScoped { val v = allocArray<timeval>(2); for (i in 0..1) { v[i].tv_sec = t / 1000; v[i].tv_usec = (t % 1000 * 1000).toInt() }; utimes(path, v) == 0 }
    val isDirectory get() = st { it.st_mode.toInt() and S_IFMT.toInt() == S_IFDIR.toInt() } ?: false; val isFile get() = exists() && !isDirectory
    fun delete() = remove(path) == 0
            fun mkdir() = mkdir(path, 0x1EDu) == 0
            fun mkdirs(): Boolean = NSFileManager.defaultManager.createDirectoryAtPath(path, true, null, null)
            fun renameTo(f: File) = rename(path, f.path) == 0
    fun list(): Array<String>? = NSFileManager.defaultManager.contentsOfDirectoryAtPath(path, null)?.map { it as String }?.toTypedArray()
            fun listFiles(): Array<File>? = list()?.map { File(this, it) }?.toTypedArray()
            fun listFiles(f: (File) -> Boolean): Array<File>? = listFiles()?.filter(f)?.toTypedArray()
    val usableSpace: Long get() = (NSFileManager.defaultManager.attributesOfFileSystemForPath(path, null)?.get(NSFileSystemFreeSize) as? NSNumber)?.longLongValue ?: 0L
    fun createNewFile(): Boolean { if (exists()) return false; FileOutputStream(this).close(); return true }
    fun deleteRecursively(): Boolean = NSFileManager.defaultManager.removeItemAtPath(path, null)
    override fun toString() = path
            override fun equals(other: Any?) = other is File && other.path == path
            override fun hashCode() = path.hashCode()
            override fun compareTo(other: File) = path.compareTo(other.path)
    fun walk(): List<File> = listOf(this) + (if (isDirectory) listFiles()!!.flatMap { it.walk() } else emptyList()) }
fun File.inputStream() = FileInputStream(this)
fun File.outputStream() = FileOutputStream(this)
fun File.readBytes(): ByteArray = inputStream().use { it.readBytes() }
fun File.writeBytes(b: ByteArray) = outputStream().use { it.write(b) }
fun File.readText(c: Charset = Charsets.UTF_8) = readBytes().decodeToString()
fun File.writeText(s: String, c: Charset = Charsets.UTF_8) = writeBytes(s.encodeToByteArray())
fun File.appendText(s: String) = FileOutputStream(this, true).use { it.write(s.encodeToByteArray()) }
fun File.appendBytes(b: ByteArray) = FileOutputStream(this, true).use { it.write(b) }
fun File.readLines(): List<String> = readText().lines().let { if (it.lastOrNull() == "") it.dropLast(1) else it }
fun <T> File.useLines(f: (Sequence<String>) -> T): T = f(readLines().asSequence())
fun File.forEachLine(f: (String) -> Unit) = readLines().forEach(f)
fun File.copyTo(d: File, porCima: Boolean = false, n: Int = 1 shl 16): File { if (d.exists() && !porCima) throw IOException("já existe"); inputStream().use { i -> d.outputStream().use { i.copyTo(it, n) } }; return d }
fun File.bufferedReader() = inputStream().bufferedReader()

abstract class InputStream : Closeable { open fun read(): Int { val b = ByteArray(1); while (true) { val n = read(b, 0, 1); if (n < 0) return -1; if (n > 0) return b[0].toInt() and 255 } }
    open fun read(b: ByteArray): Int = read(b, 0, b.size)
            abstract fun read(b: ByteArray, de: Int, n: Int): Int; open fun available() = 0
            override fun close() {}
    open fun skip(n: Long): Long { var f = n; val b = ByteArray(8192); while (f > 0) { val k = read(b, 0, minOf(f, 8192L).toInt()); if (k < 0) break; f -= k }; return n - f } }
fun InputStream.copyTo(o: OutputStream, n: Int = 8192): Long { val b = ByteArray(n); var t = 0L; while (true) { val k = read(b); if (k < 0) return t; o.write(b, 0, k); t += k } }
fun InputStream.readBytes(): ByteArray { val o = ByteArrayOutputStream(); copyTo(o, 1 shl 16); return o.toByteArray() }
fun InputStream.buffered(n: Int = 8192) = BufferedInputStream(this, n)
fun InputStream.reader(c: Charset = Charsets.UTF_8) = InputStreamReader(this, c)
fun InputStream.bufferedReader(c: Charset = Charsets.UTF_8) = BufferedReader(InputStreamReader(this, c))
abstract class OutputStream : Closeable { open fun write(b: Int) = write(byteArrayOf(b.toByte()), 0, 1)
            open fun write(b: ByteArray) = write(b, 0, b.size)
            abstract fun write(b: ByteArray, de: Int, n: Int); open fun flush() {}
    override fun close() {} }
fun OutputStream.buffered(n: Int = 8192) = BufferedOutputStream(this, n)
fun OutputStream.bufferedWriter() = PrintWriter(OutputStreamWriter(this))
class ByteArrayInputStream(private val a: ByteArray) : InputStream() { private var p = 0; override fun available() = a.size - p
            override fun read(b: ByteArray, de: Int, n: Int): Int { if (p >= a.size) return if (n == 0) 0 else -1; val k = minOf(n, a.size - p); a.copyInto(b, de, p, p + k); p += k; return k } }
class ByteArrayOutputStream(n: Int = 1024) : OutputStream() { private var a = ByteArray(n); private var p = 0; override fun write(b: ByteArray, de: Int, n: Int) { if (p + n > a.size) a = a.copyOf(maxOf(a.size * 2, p + n)); b.copyInto(a, p, de, de + n); p += n }; fun toByteArray() = a.copyOf(p)
            fun size() = p
            fun reset() { p = 0 } }
class FileInputStream(f: File) : InputStream() { constructor(p: String) : this(File(p)); private var h: CPointer<FILE>? = fopen(f.path, "rb") ?: throw FileNotFoundException("Não abri ${f.path}")
    override fun read(b: ByteArray, de: Int, n: Int): Int { if (n == 0) return 0; val k = b.usePinned { fread(it.addressOf(de), 1u, n.toULong(), h ?: throw IOException("fechado")).toInt() }; return if (k <= 0) -1 else k }
    override fun available(): Int { val x = h ?: return 0; val p = ftello(x); fseeko(x, 0, SEEK_END); val t = ftello(x); fseeko(x, p, SEEK_SET); return (t - p).toInt() }
    override fun skip(n: Long): Long { val k = minOf(n, available().toLong()); fseeko(h, k, SEEK_CUR); return k }
    override fun close() { h?.let { fclose(it) }; h = null } }
class FileOutputStream(f: File, junta: Boolean = false) : OutputStream() { constructor(p: String) : this(File(p)); private var h: CPointer<FILE>? = fopen(f.path, if (junta) "ab" else "wb") ?: throw FileNotFoundException("Não criei ${f.path}")
    override fun write(b: ByteArray, de: Int, n: Int) { if (n == 0) return; val k = b.usePinned { fwrite(it.addressOf(de), 1u, n.toULong(), h ?: throw IOException("fechado")).toInt() }; if (k != n) throw IOException("Faltou espaço (ENOSPC)") }
    override fun flush() { h?.let { if (fflush(it) != 0) throw IOException("Faltou espaço (ENOSPC)") } }
    override fun close() { val x = h ?: return; h = null; if (fclose(x) != 0) throw IOException("Faltou espaço (ENOSPC)") } }
open class FilterInputStream(protected val `in`: InputStream) : InputStream() { override fun read(): Int { val b = ByteArray(1); val n = read(b, 0, 1); return if (n < 0) -1 else b[0].toInt() and 255 }; override fun read(b: ByteArray, de: Int, n: Int) = `in`.read(b, de, n)
            override fun available() = `in`.available()
            override fun close() = `in`.close() }
class BufferedInputStream(private val i: InputStream, n: Int = 8192) : InputStream() { private val a = ByteArray(n); private var p = 0; private var f = 0
    override fun read(b: ByteArray, de: Int, n: Int): Int { if (n == 0) return 0; if (p >= f) { if (n >= a.size) return i.read(b, de, n); f = i.read(a, 0, a.size); p = 0; if (f <= 0) { f = 0; return -1 } }; val k = minOf(n, f - p); a.copyInto(b, de, p, p + k); p += k; return k }
    override fun available() = f - p + i.available()
            override fun close() = i.close() }
open class BufferedOutputStream(private val o: OutputStream, n: Int = 8192) : OutputStream() { private val a = ByteArray(n); private var p = 0; private fun solta() { if (p > 0) { o.write(a, 0, p); p = 0 } }
    override fun write(b: ByteArray, de: Int, n: Int) { if (n >= a.size) { solta(); o.write(b, de, n); return }; if (p + n > a.size) solta(); b.copyInto(a, p, de, de + n); p += n }
    override fun flush() { solta(); o.flush() }
    override fun close() { try { flush() } finally { o.close() } } }
abstract class Reader : Closeable { abstract fun readText(): String; abstract fun readLine(): String? }
class InputStreamReader(internal val i: InputStream, c: Charset = Charsets.UTF_8) : Reader() { private val b = BufferedInputStream(i, 8192); override fun readText() = b.readBytes().decodeToString()
    override fun readLine(): String? { val o = ByteArrayOutputStream(128); var viu = false; while (true) { val c = b.read(); if (c < 0) return if (viu) o.toByteArray().decodeToString() else null; viu = true; if (c == 10) return o.toByteArray().decodeToString().removeSuffix("\r"); o.write(c) } }
    override fun close() = b.close() }
class BufferedReader(private val r: Reader, n: Int = 8192) : Reader() { override fun readText() = r.readText()
            override fun readLine() = r.readLine()
            override fun close() = r.close() }
fun Reader.forEachLine(f: (String) -> Unit) { use { while (true) f(it.readLine() ?: break) } }
fun Reader.readLines(): List<String> { val o = ArrayList<String>(); forEachLine { o += it }; return o }
abstract class Writer : Closeable { abstract fun write(s: String); open fun flush() {}; override fun close() {}
    fun append(s: CharSequence): Writer { write(s.toString()); return this } }
class StringWriter : Writer() { private val b = StringBuilder(); override fun write(s: String) { b.append(s) }; override fun toString() = b.toString() }
class OutputStreamWriter(private val o: OutputStream) : Writer() { override fun write(s: String) = o.write(s.encodeToByteArray())
            override fun flush() = o.flush()
            override fun close() = o.close() }
class PrintWriter(private val w: Writer) : Writer() { override fun write(s: String) = w.write(s)
            fun println(s: Any?) = w.write("$s\n")
            override fun flush() = w.flush()
            override fun close() = w.close() }
/** números em big-endian, como no Java */
class RandomAccessFile(f: File, modo: String) : Closeable { constructor(p: String, m: String) : this(File(p), m); private val arq = f; private var h: CPointer<FILE>? = fopen(f.path, if (modo == "r") "rb" else if (f.exists()) "r+b" else "w+b") ?: throw FileNotFoundException("Não abri ${f.path}"); private fun x() = h ?: throw IOException("fechado")
    fun length(): Long { val p = ftello(x()); fseeko(x(), 0, SEEK_END); val n = ftello(x()); fseeko(x(), p, SEEK_SET); return n }
    fun seek(p: Long) { fseeko(x(), p, SEEK_SET) }
    val filePointer get() = ftello(x())
    fun setLength(n: Long) { fflush(x()); ftruncate(fileno(x()), n) }
    fun read(b: ByteArray, de: Int = 0, n: Int = b.size): Int { if (n == 0) return 0; val k = b.usePinned { fread(it.addressOf(de), 1u, n.toULong(), x()).toInt() }; return if (k <= 0) -1 else k }
    fun readFully(b: ByteArray, de: Int = 0, n: Int = b.size) { if (n > 0 && read(b, de, n) != n) throw EOFException("acabou") }
    fun read(): Int = fgetc(x())
            fun readByte(): Byte { val c = read(); if (c < 0) throw EOFException("acabou"); return c.toByte() }
    fun readInt(): Int { var v = 0; for (i in 0..3) v = (v shl 8) or (readByte().toInt() and 255); return v }
    fun readLong(): Long = (readInt().toLong() shl 32) or (readInt().toLong() and 0xFFFFFFFFL)
    fun write(b: ByteArray, de: Int = 0, n: Int = b.size) { if (n > 0 && b.usePinned { fwrite(it.addressOf(de), 1u, n.toULong(), x()).toInt() } != n) throw IOException("Faltou espaço (ENOSPC)") }
    fun write(b: Int) { fputc(b, x()) }
    fun writeInt(v: Int) = write(byteArrayOf((v ushr 24).toByte(), (v ushr 16).toByte(), (v ushr 8).toByte(), v.toByte()))
    fun writeLong(v: Long) { writeInt((v ushr 32).toInt()); writeInt(v.toInt()) }
    val channel get() = FileChannel(arq, fileno(x()))
    override fun close() { h?.let { fclose(it) }; h = null } }
