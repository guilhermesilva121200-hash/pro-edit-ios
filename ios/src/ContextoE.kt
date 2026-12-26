@file:OptIn(ExperimentalForeignApi::class)
@file:Suppress("unused", "UNUSED_PARAMETER")
package android.content.res
import java.io.*
import kotlinx.cinterop.*
import platform.Foundation.*
object AssetManager { private val base get() = NSBundle.mainBundle.bundlePath + "/assets/"; fun open(n: String): InputStream = FileInputStream(File(base + n))
            fun list(n: String): Array<String>? = File(base + n).list() }
class ColorStateList(val cor: Int) { companion object { fun valueOf(c: Int) = ColorStateList(c) } }
object Resources { val displayMetrics get() = android.util.DisplayMetrics; val configuration = Configuration() }
class Configuration { val fontScale = 1f; val orientation = 1 }
