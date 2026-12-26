@file:OptIn(ExperimentalForeignApi::class)
@file:Suppress("unused", "UNUSED_PARAMETER")
package android.net
import java.io.File
import br.proedit.ios.*
import kotlinx.cinterop.*
import platform.Foundation.*
class Uri private constructor(private val s: String) { override fun toString() = s
            override fun equals(other: Any?) = other is Uri && other.s == s
            override fun hashCode() = s.hashCode()
            val scheme: String? get() = s.substringBefore("://", "").ifEmpty { null }; val path: String? get() = if (s.startsWith("file:")) Pastas.acerta(decode("/" + s.removePrefix("file:").trimStart('/'))) else decode("/" + s.substringAfter("://").substringAfter('/', "")); val lastPathSegment get() = path?.substringAfterLast('/')
    val arquivo: File? get() = when { s.startsWith("content://meios/") -> File(Pastas.meios, nome()); s.startsWith("content://prontos/") -> File(Pastas.prontos, nome()); s.startsWith("content://baixados/") -> File(Pastas.baixados, nome()); s.startsWith("file:") -> File(path!!); s.startsWith("/") -> File(Pastas.acerta(s)); else -> null }
    val url: NSURL? get() = arquivo?.let { NSURL.fileURLWithPath(it.path) }
    private fun nome() = decode(s.substringAfterLast('/'))
            val authority get() = s.substringAfter("://", "").substringBefore('/')
    companion object { val EMPTY = Uri(""); fun parse(s: String) = Uri(s)
            fun fromFile(f: File) = Uri("file://" + encode(f.path, "/"))
            fun encode(s: String, livre: String = ""): String { val o = StringBuilder(); for (b in s.encodeToByteArray()) { val c = (b.toInt() and 255).toChar(); if (c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9' || c in "_-!.~'()*" || c in livre) o.append(c) else o.append('%').append((b.toInt() and 255).toString(16).uppercase().padStart(2, '0')) }; return o.toString() }
        fun decode(s: String): String { if ('%' !in s) return s; val b = s.encodeToByteArray(); val o = ByteArray(b.size); var n = 0; var i = 0; while (i < b.size) { val c = b[i].toInt().toChar(); val h = if (c == '%' && i + 2 < b.size) s0(b, i + 1) else -1; if (h >= 0) { o[n++] = h.toByte(); i += 3 } else o[n++] = b[i++] }; return o.decodeToString(0, n) }
        private fun s0(b: ByteArray, i: Int): Int { val x = b[i].toInt().toChar().digitToIntOrNull(16) ?: return -1; val y = b[i + 1].toInt().toChar().digitToIntOrNull(16) ?: return -1; return x * 16 + y } } }
