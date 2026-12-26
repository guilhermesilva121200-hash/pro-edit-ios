@file:OptIn(ExperimentalForeignApi::class)
@file:Suppress("unused", "UNUSED_PARAMETER")
package android.util
import kotlinx.cinterop.*
import platform.UIKit.UIScreen
object DisplayMetrics { val density: Float by lazy { UIScreen.mainScreen.scale.toFloat() }; val scaledDensity get() = density; val densityDpi get() = (density * 160).toInt(); val widthPixels: Int get() = br.proedit.ios.Tela.larg; val heightPixels: Int get() = br.proedit.ios.Tela.alto }
class Range<T : Comparable<T>>(val lower: T, val upper: T) { fun clamp(v: T): T = if (v < lower) lower else if (v > upper) upper else v
            fun contains(v: T) = v >= lower && v <= upper }
object Log { fun d(a: String, b: String) = 0
            fun e(a: String, b: String) { println("$a: $b") }; fun w(a: String, b: String) { println("$a: $b") } }
class Size(val width: Int, val height: Int)
object TypedValue { const val COMPLEX_UNIT_PX = 0; const val COMPLEX_UNIT_SP = 2; const val COMPLEX_UNIT_DIP = 1 }
