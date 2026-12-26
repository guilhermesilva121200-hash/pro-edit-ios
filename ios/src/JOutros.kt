@file:OptIn(ExperimentalForeignApi::class)
@file:Suppress("unused")
package java.text
import kotlinx.cinterop.*
import platform.Foundation.*
import java.util.*
object Normalizer { enum class Form { NFD, NFC }; fun normalize(s: CharSequence, f: Form): String { @Suppress("CAST_NEVER_SUCCEEDS") val n = s.toString() as NSString; return if (f == Form.NFD) n.decomposedStringWithCanonicalMapping else n.precomposedStringWithCanonicalMapping } }
class SimpleDateFormat(private val f: String, private val l: Locale = Locale.US) { fun format(d: Date): String { val x = NSDateFormatter(); x.locale = NSLocale(if (l.language == "pt") "pt_BR" else "en_US_POSIX"); x.dateFormat = f; return x.stringFromDate(NSDate.dateWithTimeIntervalSince1970(d.time / 1000.0)) } }
