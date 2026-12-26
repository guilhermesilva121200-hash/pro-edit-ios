@file:OptIn(ExperimentalForeignApi::class, ExperimentalNativeApi::class)
@file:Suppress("unused", "UNUSED_PARAMETER", "MemberVisibilityCanBePrivate")
package android.graphics

import android.content.res.AssetManager
import java.io.*
import java.lang.*
import kotlin.experimental.ExperimentalNativeApi
import kotlin.math.*
import kotlin.native.ref.createCleaner
import kotlinx.cinterop.*
import platform.CoreFoundation.*
import platform.CoreGraphics.*
import platform.CoreText.*
import platform.Foundation.*
import platform.UIKit.*

internal val SRGB: CGColorSpaceRef? = CGColorSpaceCreateWithName(kCGColorSpaceSRGB)
internal fun Float.g(): Double = toDouble()
internal fun Int.r1() = (this shr 16 and 255) / 255.0
internal fun Int.g1() = (this shr 8 and 255) / 255.0
internal fun Int.b1() = (this and 255) / 255.0
internal fun Int.a1() = (this ushr 24) / 255.0
internal fun corCG(c: Int, al: Double = 1.0): CGColorRef? = memScoped { val v = allocArray<DoubleVar>(4); v[0] = c.r1(); v[1] = c.g1(); v[2] = c.b1(); v[3] = c.a1() * al; CGColorCreate(SRGB, v) }

object Color { const val TRANSPARENT = 0; const val BLACK = 0xFF000000.toInt(); const val WHITE = -1; fun red(c: Int) = c shr 16 and 255
            fun green(c: Int) = c shr 8 and 255
            fun blue(c: Int) = c and 255
            fun alpha(c: Int) = c ushr 24
            fun argb(a: Int, r: Int, g: Int, b: Int) = (a shl 24) or (r shl 16) or (g shl 8) or b
            fun rgb(r: Int, g: Int, b: Int) = argb(255, r, g, b)
    fun HSVToColor(v: FloatArray) = HSVToColor(255, v)
    fun HSVToColor(a: Int, v: FloatArray): Int { val h = ((v[0] % 360) + 360) % 360 / 60f; val s = v[1].coerceIn(0f, 1f); val k = v[2].coerceIn(0f, 1f); val i = h.toInt() % 6; val f = h - h.toInt(); val p = k * (1 - s); val q = k * (1 - s * f); val t = k * (1 - s * (1 - f)); val (r, g, b) = when (i) { 0 -> Triple(k, t, p); 1 -> Triple(q, k, p); 2 -> Triple(p, k, t); 3 -> Triple(p, q, k); 4 -> Triple(t, p, k); else -> Triple(k, p, q) }; return argb(a, (r * 255).roundToInt(), (g * 255).roundToInt(), (b * 255).roundToInt()) }
    fun colorToHSV(c: Int, o: FloatArray) { val r = red(c) / 255f; val g = green(c) / 255f; val b = blue(c) / 255f; val mx = max(r, max(g, b)); val mn = min(r, min(g, b)); val d = mx - mn; o[2] = mx; o[1] = if (mx <= 0) 0f else d / mx; o[0] = if (d <= 0) 0f else (if (mx == r) ((g - b) / d + 6) % 6 else if (mx == g) (b - r) / d + 2 else (r - g) / d + 4) * 60f }
    fun parseColor(s: String) = s.removePrefix("#").toLong(16).let { if (s.length <= 7) (it or 0xFF000000L).toInt() else it.toInt() } }
class Point(var x: Int = 0, var y: Int = 0)
class PointF(var x: Float = 0f, var y: Float = 0f)
class Rect(var left: Int, var top: Int, var right: Int, var bottom: Int) { constructor() : this(0, 0, 0, 0); fun width() = right - left
            fun height() = bottom - top
            fun set(l: Int, t: Int, r: Int, b: Int) { left = l; top = t; right = r; bottom = b }; fun contains(x: Int, y: Int) = x in left until right && y in top until bottom }
class RectF(var left: Float, var top: Float, var right: Float, var bottom: Float) { constructor() : this(0f, 0f, 0f, 0f); constructor(o: RectF) : this(o.left, o.top, o.right, o.bottom); fun width() = right - left
            fun height() = bottom - top
            fun centerX() = (left + right) / 2
            fun centerY() = (top + bottom) / 2
            fun set(l: Float, t: Float, r: Float, b: Float) { left = l; top = t; right = r; bottom = b }; fun set(o: RectF) = set(o.left, o.top, o.right, o.bottom)
            fun contains(x: Float, y: Float) = x >= left && x < right && y >= top && y < bottom
            fun offset(x: Float, y: Float) { left += x; right += x; top += y; bottom += y }; fun inset(x: Float, y: Float) { left += x; right -= x; top += y; bottom -= y }
    internal fun cg() = CGRectMake(left.g(), top.g(), (right - left).g(), (bottom - top).g()) }

/** imagem na memória: vermelho, verde, azul, transparência, já multiplicados, como no Android */
class Bitmap internal constructor(val width: Int, val height: Int, internal val alfa: Boolean = true) { enum class Config { ARGB_8888, RGB_565, ALPHA_8 }; enum class CompressFormat { JPEG, PNG }
    internal class Mem(n: Long) { val p: CPointer<ByteVar> = platform.posix.calloc(n.toULong(), 1u)!!.reinterpret(); val ctx = arrayOfNulls<CGContextRef>(1); val img = arrayOfNulls<CGImageRef>(1) }
    internal val passo = width * 4; private var mem: Mem? = Mem(max(1, passo.toLong() * height)); private val limpa = createCleaner(mem!!) { solta(it) }; var isRecycled = false; private set; val byteCount get() = passo * height; val config = Config.ARGB_8888; internal var versao = 0
    internal val px: CPointer<ByteVar> get() = (mem ?: throw IllegalStateException("bitmap já jogado fora")).p
    internal val ctx: CGContextRef get() { val m = mem ?: throw IllegalStateException("bitmap já jogado fora"); m.ctx[0]?.let { return it }; val c = CGBitmapContextCreate(m.p, width.toULong(), height.toULong(), 8u, passo.toULong(), SRGB, CGImageAlphaInfo.kCGImageAlphaPremultipliedLast.value or kCGBitmapByteOrder32Big) ?: throw IllegalStateException("sem memória para a imagem ${width}x$height"); CGContextTranslateCTM(c, 0.0, height.toDouble()); CGContextScaleCTM(c, 1.0, -1.0); CGContextSetInterpolationQuality(c, kCGInterpolationMedium); m.ctx[0] = c; return c }
    fun hasAlpha() = alfa
    fun recycle() { isRecycled = true }
    fun eraseColor(c: Int) { versao++; if (c == 0) platform.posix.memset(px, 0, byteCount.toULong()) else { val g = ctx; CGContextSaveGState(g); CGContextSetBlendMode(g, CGBlendMode.kCGBlendModeCopy); CGContextSetRGBFillColor(g, c.r1(), c.g1(), c.b1(), c.a1()); CGContextFillRect(g, CGRectMake(0.0, 0.0, width.toDouble(), height.toDouble())); CGContextRestoreGState(g) } }
    private fun desfaz(i: Int): Int { val p = px; val a = p[i + 3].toInt() and 255; var r = p[i].toInt() and 255; var g = p[i + 1].toInt() and 255; var b = p[i + 2].toInt() and 255; if (a in 1..254) { r = min(255, (r * 255 + a / 2) / a); g = min(255, (g * 255 + a / 2) / a); b = min(255, (b * 255 + a / 2) / a) }; return (a shl 24) or (r shl 16) or (g shl 8) or b }
    fun getPixel(x: Int, y: Int) = desfaz(y * passo + x * 4)
    fun getPixels(o: IntArray, de: Int, st: Int, x: Int, y: Int, w: Int, h: Int) { for (j in 0 until h) for (i in 0 until w) o[de + j * st + i] = desfaz((y + j) * passo + (x + i) * 4) }
    fun setPixels(o: IntArray, de: Int, st: Int, x: Int, y: Int, w: Int, h: Int) { versao++; val p = px; for (j in 0 until h) for (i in 0 until w) { val c = o[de + j * st + i]; val a = c ushr 24; val k = (y + j) * passo + (x + i) * 4; fun m(v: Int) = ((v * a + 127) / 255).toByte()
            p[k] = m(c shr 16 and 255); p[k + 1] = m(c shr 8 and 255); p[k + 2] = m(c and 255); p[k + 3] = a.toByte() } }
    fun copy(c: Config, muda: Boolean): Bitmap { val b = Bitmap(width, height, alfa); platform.posix.memcpy(b.px, px, byteCount.toULong()); return b }
    private var img: CGImageRef? = null; private var imgDe = -1
    /** cópia congelada, para desenhar em outro lugar; quem pede solta. A mesma serve enquanto os pontos não mudam */
    internal fun imagem(): CGImageRef? = synchronized(this) { if (imgDe != versao || img == null) { img?.let { CGImageRelease(it) }; img = CGBitmapContextCreateImage(ctx); imgDe = versao; mem?.let { it.img[0] = img } }; CGImageRetain(img) }
    fun compress(f: CompressFormat, q: Int, o: OutputStream): Boolean { val i = imagem() ?: return false; val u = UIImage.imageWithCGImage(i); val d = (if (f == CompressFormat.JPEG) UIImageJPEGRepresentation(u, q / 100.0) else UIImagePNGRepresentation(u)); CGImageRelease(i); if (d == null) return false; o.write(d.bytes_()); return true }
    companion object { internal fun solta(m: Mem) { m.img[0]?.let { CGImageRelease(it) }; m.img[0] = null; m.ctx[0]?.let { CGContextRelease(it) }; m.ctx[0] = null; platform.posix.free(m.p) }
        fun createBitmap(w: Int, h: Int, c: Config): Bitmap { require(w > 0 && h > 0) { "imagem $w x $h" }; return Bitmap(w, h) }
        fun createBitmap(p: IntArray, w: Int, h: Int, c: Config) = Bitmap(w, h).also { it.setPixels(p, 0, w, 0, 0, w, h) }
        fun createBitmap(b: Bitmap, x: Int, y: Int, w: Int, h: Int) = createBitmap(b, x, y, w, h, null, true)
        fun createBitmap(b: Bitmap, x: Int, y: Int, w: Int, h: Int, m: Matrix?, f: Boolean): Bitmap { val t = CGRectApplyAffineTransform(CGRectMake(0.0, 0.0, w.toDouble(), h.toDouble()), (m ?: Matrix()).cg()); t.useContents { val o = Bitmap(max(1, size.width.roundToInt()), max(1, size.height.roundToInt()), b.alfa); val k = Canvas(o); k.translate(-origin.x.toFloat(), -origin.y.toFloat()); CGContextConcatCTM(k.g, (m ?: Matrix()).cg()); k.drawBitmap(b, Rect(x, y, x + w, y + h), RectF(0f, 0f, w.toFloat(), h.toFloat()), null); return o } }
        fun createScaledBitmap(b: Bitmap, w: Int, h: Int, f: Boolean): Bitmap { val o = Bitmap(w, h, b.alfa); CGContextSetInterpolationQuality(o.ctx, kCGInterpolationHigh); Canvas(o).drawBitmap(b, null, RectF(0f, 0f, w.toFloat(), h.toFloat()), null); return o }
        internal fun de(i: CGImageRef, w: Int, h: Int, orient: UIImageOrientation? = null): Bitmap { val o = Bitmap(w, h); val g = o.ctx; CGContextSetInterpolationQuality(g, kCGInterpolationHigh); if (orient == null) { CGContextSaveGState(g); CGContextTranslateCTM(g, 0.0, h.toDouble()); CGContextScaleCTM(g, 1.0, -1.0); CGContextDrawImage(g, CGRectMake(0.0, 0.0, w.toDouble(), h.toDouble()), i); CGContextRestoreGState(g) } else { UIGraphicsPushContext(g); UIImage.imageWithCGImage(i, 1.0, orient).drawInRect(CGRectMake(0.0, 0.0, w.toDouble(), h.toDouble())); UIGraphicsPopContext() }; return o } } }
fun NSData.bytes_(): ByteArray { val n = length.toInt(); val b = ByteArray(n); if (n > 0) b.usePinned { platform.posix.memcpy(it.addressOf(0), bytes, n.toULong()) }; return b }
fun ByteArray.nsdata(): NSData = if (isEmpty()) NSData() else usePinned { NSData.dataWithBytes(it.addressOf(0), size.toULong()) }
object BitmapFactory { class Options { var inJustDecodeBounds = false; var inSampleSize = 1; var outWidth = 0; var outHeight = 0; var inPreferredConfig = Bitmap.Config.ARGB_8888; var inMutable = false }
    // como no Android: não gira pela marca da câmera; quem gira é o app, com o ExifInterface
    private fun abre(s: CGImageSourceRef_?, o: Options?): Bitmap? { val i = s?.i ?: return null; val w = CGImageGetWidth(i).toInt(); val h = CGImageGetHeight(i).toInt(); if (o != null) { o.outWidth = w; o.outHeight = h; if (o.inJustDecodeBounds) return null }; val k = max(1, o?.inSampleSize ?: 1); return Bitmap.de(i, max(1, w / k), max(1, h / k)) }
    private class CGImageSourceRef_(val u: UIImage) { val i get() = u.CGImage }
    fun decodeFile(p: String?, o: Options? = null): Bitmap? = if (p == null) null else autoreleasepool { abre(UIImage.imageWithContentsOfFile(p)?.let { CGImageSourceRef_(it) }, o) }
    fun decodeStream(i: InputStream?): Bitmap? = i?.let { decodeByteArray(it.readBytes()) }
    fun decodeByteArray(b: ByteArray, de: Int = 0, n: Int = b.size): Bitmap? = autoreleasepool { abre(UIImage.imageWithData(b.nsdata())?.let { CGImageSourceRef_(it) }, null) } }
class Matrix { internal var a = 1.0; internal var b = 0.0; internal var c = 0.0; internal var d = 1.0; internal var tx = 0.0; internal var ty = 0.0; internal fun cg() = CGAffineTransformMake(a, b, c, d, tx, ty)
    /** depois do que já tem */
    private fun pos(a2: Double, b2: Double, c2: Double, d2: Double, x: Double, y: Double): Boolean { val na = a * a2 + b * c2; val nb = a * b2 + b * d2; val nc = c * a2 + d * c2; val nd = c * b2 + d * d2; val nx = tx * a2 + ty * c2 + x; val ny = tx * b2 + ty * d2 + y; a = na; b = nb; c = nc; d = nd; tx = nx; ty = ny; return true }
    fun postRotate(g: Float): Boolean { val r = g * PI / 180; return pos(cos(r), sin(r), -sin(r), cos(r), 0.0, 0.0) }
    fun postScale(x: Float, y: Float) = pos(x.g(), 0.0, 0.0, y.g(), 0.0, 0.0)
            fun postTranslate(x: Float, y: Float) = pos(1.0, 0.0, 0.0, 1.0, x.g(), y.g())
            fun setScale(x: Float, y: Float) { reset(); postScale(x, y) }; fun reset() { a = 1.0; b = 0.0; c = 0.0; d = 1.0; tx = 0.0; ty = 0.0 } }

abstract class Shader { enum class TileMode { CLAMP, REPEAT, MIRROR }; internal abstract val cores: IntArray; internal abstract val pos: FloatArray?
    private val grad: CGGradientRef? by lazy { memScoped { val n = cores.size; val v = allocArray<DoubleVar>(4 * n); val l = allocArray<DoubleVar>(n); for (i in 0 until n) { val c = cores[i]; v[4 * i] = c.r1(); v[4 * i + 1] = c.g1(); v[4 * i + 2] = c.b1(); v[4 * i + 3] = c.a1(); l[i] = pos?.get(i)?.toDouble() ?: (i / max(1.0, n - 1.0)) }; CGGradientCreateWithColorComponents(SRGB, v, l, n.toULong()) } }
    private val fim = createCleaner(Any()) { }
    protected fun g() = grad
            internal abstract fun pinta(k: CGContextRef); protected val TUDO = kCGGradientDrawsBeforeStartLocation or kCGGradientDrawsAfterEndLocation }
class LinearGradient(private val x0: Float, private val y0: Float, private val x1: Float, private val y1: Float, override val cores: IntArray, override val pos: FloatArray?, t: TileMode) : Shader() { constructor(x0: Float, y0: Float, x1: Float, y1: Float, a: Int, b: Int, t: TileMode) : this(x0, y0, x1, y1, intArrayOf(a, b), null, t)
    override fun pinta(k: CGContextRef) { if (x0 == x1 && y0 == y1) { val c = cores.last(); CGContextSetRGBFillColor(k, c.r1(), c.g1(), c.b1(), c.a1()); CGContextFillRect(k, CGContextGetClipBoundingBox(k)) } else CGContextDrawLinearGradient(k, g(), CGPointMake(x0.g(), y0.g()), CGPointMake(x1.g(), y1.g()), TUDO) } }
class RadialGradient(private val x: Float, private val y: Float, private val r: Float, override val cores: IntArray, override val pos: FloatArray?, t: TileMode) : Shader() { constructor(x: Float, y: Float, r: Float, a: Int, b: Int, t: TileMode) : this(x, y, r, intArrayOf(a, b), null, t)
    override fun pinta(k: CGContextRef) { val c = CGPointMake(x.g(), y.g()); CGContextDrawRadialGradient(k, g(), c, 0.0, c, max(.01, r.g()), TUDO) } }
class SweepGradient(private val x: Float, private val y: Float, override val cores: IntArray, override val pos: FloatArray?) : Shader() {
    private fun cor(t: Double): Int { val n = cores.size; if (n == 1) return cores[0]; fun p(i: Int) = pos?.get(i)?.toDouble() ?: (i / (n - 1.0))
            var i = 0; while (i < n - 2 && t > p(i + 1)) i++; val u = ((t - p(i)) / max(1e-9, p(i + 1) - p(i))).coerceIn(0.0, 1.0); val a = cores[i]; val b = cores[i + 1]; fun m(s: Int) = ((a ushr s and 255) + ((b ushr s and 255) - (a ushr s and 255)) * u).roundToInt() shl s
            return m(24) or m(16) or m(8) or m(0) }
    override fun pinta(k: CGContextRef) { val q = CGContextGetClipBoundingBox(k); val r = q.useContents { hypot(max(abs(origin.x - x), abs(origin.x + size.width - x)), max(abs(origin.y - y), abs(origin.y + size.height - y))) } + 2; val n = 180; CGContextSetShouldAntialias(k, false); for (i in 0 until n) { val a = 2 * PI * i / n; val b = 2 * PI * (i + 1.15) / n; val c = cor((i + .5) / n); CGContextSetRGBFillColor(k, c.r1(), c.g1(), c.b1(), c.a1()); CGContextBeginPath(k); CGContextMoveToPoint(k, x.g(), y.g()); CGContextAddLineToPoint(k, x + r * cos(a), y + r * sin(a)); CGContextAddLineToPoint(k, x + r * cos(b), y + r * sin(b)); CGContextClosePath(k); CGContextFillPath(k) }; CGContextSetShouldAntialias(k, true) } }
abstract class MaskFilter
class BlurMaskFilter(internal val r: Float, b: Blur) : MaskFilter() { enum class Blur { NORMAL, SOLID, OUTER, INNER } }
abstract class PathEffect
class DashPathEffect(internal val v: FloatArray, internal val fase: Float) : PathEffect()
abstract class ColorFilter
class PorterDuff { enum class Mode { CLEAR, SRC, DST_IN, SRC_IN, DST_OUT, SRC_OVER, SRC_ATOP, MULTIPLY, SCREEN } }
class PorterDuffColorFilter(internal val cor: Int, internal val m: PorterDuff.Mode) : ColorFilter()
class ColorMatrix(internal val v: FloatArray) { constructor() : this(floatArrayOf(1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)); val array get() = v; fun set(o: FloatArray) { o.copyInto(v) }
    fun setSaturation(s: Float) { val i = 1 - s; val r = .213f * i; val g = .715f * i; val b = .072f * i; floatArrayOf(r + s, g, b, 0f, 0f, r, g + s, b, 0f, 0f, r, g, b + s, 0f, 0f, 0f, 0f, 0f, 1f, 0f).copyInto(v) }
    private fun mult(a: FloatArray, b: FloatArray): FloatArray { val o = FloatArray(20); for (j in 0..3) for (i in 0..4) { var s = if (i == 4) a[j * 5 + 4] else 0f; for (k in 0..3) s += a[j * 5 + k] * b[k * 5 + i]; o[j * 5 + i] = s }; return o }
    fun postConcat(o: ColorMatrix) { mult(o.v, v.copyOf()).copyInto(v) }
    fun preConcat(o: ColorMatrix) { mult(v.copyOf(), o.v).copyInto(v) } }
class ColorMatrixColorFilter(internal val m: FloatArray) : ColorFilter() { constructor(c: ColorMatrix) : this(c.v.copyOf()) }
abstract class Xfermode
class PorterDuffXfermode(internal val m: PorterDuff.Mode) : Xfermode()

class Typeface internal constructor(internal val nome: String, private val faz: (Double) -> CTFontRef?) { private val feitas = HashMap<Int, CTFontRef>()
    internal fun em(t: Float): CTFontRef = synchronized(feitas) { val k = t.toRawBits(); feitas[k]?.let { return it }; if (feitas.size > 200) { feitas.values.forEach { CFRelease(it) }; feitas.clear() }; (faz(max(.1, t.g())) ?: sistema(t.g(), 0.0)!!).also { feitas[k] = it } }
    companion object { const val NORMAL = 0; const val BOLD = 1; const val ITALIC = 2; const val BOLD_ITALIC = 3
        private fun sistema(t: Double, peso: Double): CTFontRef? = CFBridgingRetain(UIFont.systemFontOfSize(t, peso))?.let { @Suppress("UNCHECKED_CAST") (it as CTFontRef) }
        val DEFAULT = Typeface("normal") { sistema(it, UIFontWeightRegular) }; private val MEDIA = Typeface("média") { sistema(it, UIFontWeightMedium) }; val DEFAULT_BOLD = Typeface("negrito") { sistema(it, UIFontWeightBold) }; val MONOSPACE = Typeface("mono") { t -> CFBridgingRetain(UIFont.monospacedSystemFontOfSize(t, UIFontWeightRegular))?.let { @Suppress("UNCHECKED_CAST") (it as CTFontRef) } }
        fun create(f: String?, e: Int): Typeface = if (e and 1 != 0) DEFAULT_BOLD else if (f == "sans-serif-medium") MEDIA else if (f == "monospace") MONOSPACE else DEFAULT
        fun create(f: Typeface?, e: Int): Typeface = if (e and 1 != 0 && (f == null || f === DEFAULT || f === MEDIA)) DEFAULT_BOLD else f ?: DEFAULT
        fun createFromAsset(a: AssetManager, n: String): Typeface { val d = a.open(n).use { it.readBytes() }.nsdata(); val p = CGDataProviderCreateWithCFData(CFBridgingRetain(d)?.let { @Suppress("UNCHECKED_CAST") (it as CFDataRef) }); val g = CGFontCreateWithDataProvider(p) ?: throw RuntimeException("Font asset not found $n"); return Typeface(n) { CTFontCreateWithGraphicsFont(g, it, null, null) } } } }

open class Paint(f: Int = 0) { constructor(o: Paint) : this() { set(o) }
    enum class Style { FILL, STROKE, FILL_AND_STROKE }; enum class Cap { BUTT, ROUND, SQUARE }; enum class Join { MITER, ROUND, BEVEL }; enum class Align { LEFT, CENTER, RIGHT }
    class FontMetrics { var top = 0f; var ascent = 0f; var descent = 0f; var bottom = 0f; var leading = 0f }
    var color = 0xFF000000.toInt(); var alpha: Int get() = color ushr 24; set(v) { color = (color and 0xFFFFFF) or (v.coerceIn(0, 255) shl 24) }
    var style = Style.FILL; var strokeWidth = 0f; var strokeCap = Cap.BUTT; var strokeJoin = Join.MITER; var strokeMiter = 4f; var isAntiAlias = f and 1 != 0; var isFilterBitmap = true; var isDither = false; var isSubpixelText = true; var isFakeBoldText = false; var isUnderlineText = false
    var shader: Shader? = null; var maskFilter: MaskFilter? = null; var colorFilter: ColorFilter? = null; var pathEffect: PathEffect? = null; var xfermode: Xfermode? = null; internal var diferenca = false; internal var sombra = 0f; internal var sx = 0f; internal var sy = 0f; internal var corS = 0
    var textSize = 12f; var typeface: Typeface? = null; var textAlign = Align.LEFT; var letterSpacing = 0f; var textSkewX = 0f; var textScaleX = 1f
    fun set(o: Paint) { color = o.color; style = o.style; strokeWidth = o.strokeWidth; strokeCap = o.strokeCap; strokeJoin = o.strokeJoin; shader = o.shader; maskFilter = o.maskFilter; colorFilter = o.colorFilter; pathEffect = o.pathEffect; xfermode = o.xfermode; diferenca = o.diferenca; sombra = o.sombra; sx = o.sx; sy = o.sy; corS = o.corS; textSize = o.textSize; typeface = o.typeface; textAlign = o.textAlign; letterSpacing = o.letterSpacing; textSkewX = o.textSkewX }
    fun reset() = set(Paint())
            fun setShadowLayer(r: Float, x: Float, y: Float, c: Int) { sombra = r; sx = x; sy = y; corS = c }
    fun clearShadowLayer() { sombra = 0f }
    fun inverte() { diferenca = true }
    internal val fonte get() = (typeface ?: Typeface.DEFAULT).em(textSize)
    fun measureText(s: String): Float = Linhas.de(s, this).larg.toFloat()
            fun measureText(s: CharSequence, a: Int, b: Int) = measureText(s.subSequence(a, b).toString())
    fun ascent() = -CTFontGetAscent(fonte).toFloat()
            fun descent() = CTFontGetDescent(fonte).toFloat()
            fun getFontMetrics(): FontMetrics = FontMetrics().also { it.ascent = ascent(); it.descent = descent(); it.top = it.ascent; it.bottom = it.descent }
            val fontMetrics get() = getFontMetrics(); val fontSpacing get() = descent() - ascent()
    fun getTextBounds(s: String, a: Int, b: Int, r: Rect) { val l = Linhas.de(s.substring(a, b), this); val k = CTLineGetBoundsWithOptions(l.l, kCTLineBoundsUseGlyphPathBounds); k.useContents { r.set(floor(origin.x).toInt(), floor(-origin.y - size.height).toInt(), ceil(origin.x + size.width).toInt(), ceil(-origin.y).toInt()) } }
    companion object { const val ANTI_ALIAS_FLAG = 1; const val FILTER_BITMAP_FLAG = 2; const val DITHER_FLAG = 4; const val SUBPIXEL_TEXT_FLAG = 128 } }
/** linhas de texto já montadas: medir e desenhar a mesma palavra não refaz a conta */
internal object Linhas { class L(val l: CTLineRef, val larg: Double, val esp: Double) { private val fim = createCleaner(l) { CFRelease(it) } }; private data class K(val s: String, val f: Typeface, val t: Float, val e: Float); private val m = object : java.util.MapaLRU<K, L>(512, .75f, true) { override fun removeEldestEntry(e: MutableMap.MutableEntry<K, L>?) = size > 900 }
    fun de(s: String, p: Paint): L = synchronized(this) { val f = p.typeface ?: Typeface.DEFAULT; val k = K(s, f, p.textSize, p.letterSpacing); m[k] ?: faz(s, f.em(p.textSize), p.letterSpacing * p.textSize.toDouble()).also { m[k] = it } }
    private fun faz(s: String, f: CTFontRef, esp: Double): L { @Suppress("UNCHECKED_CAST") val d = CFDictionaryCreateMutable(null, 4, kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr); CFDictionarySetValue(d, kCTFontAttributeName, f); CFDictionarySetValue(d, kCTForegroundColorFromContextAttributeName, kCFBooleanTrue)
        if (esp != 0.0) memScoped { val v = alloc<DoubleVar>(); v.value = esp; val n = CFNumberCreate(null, kCFNumberDoubleType, v.ptr); CFDictionarySetValue(d, kCTKernAttributeName, n); CFRelease(n) }
        val t = CFStringCreateWithCString(null, s, kCFStringEncodingUTF8); val a = CFAttributedStringCreate(null, t, d); val l = CTLineCreateWithAttributedString(a)!!; CFRelease(a); CFRelease(t); CFRelease(d); return L(l, CTLineGetTypographicBounds(l, null, null, null), esp) } }

class Path() { internal val p: CGMutablePathRef = CGPathCreateMutable()!!; private val fim = createCleaner(p) { CGPathRelease(it) }; constructor(o: Path) : this() { CGPathAddPath(p, null, o.p) }; enum class Direction { CW, CCW }; enum class FillType { WINDING, EVEN_ODD }; var fillType = FillType.WINDING
    private fun tem() = !CGPathIsEmpty(p)
            fun moveTo(x: Float, y: Float) = CGPathMoveToPoint(p, null, x.g(), y.g())
            fun lineTo(x: Float, y: Float) { if (tem()) CGPathAddLineToPoint(p, null, x.g(), y.g()) else { moveTo(0f, 0f); CGPathAddLineToPoint(p, null, x.g(), y.g()) } }
    fun quadTo(a: Float, b: Float, x: Float, y: Float) { if (!tem()) moveTo(0f, 0f); CGPathAddQuadCurveToPoint(p, null, a.g(), b.g(), x.g(), y.g()) }
    fun cubicTo(a: Float, b: Float, c: Float, d: Float, x: Float, y: Float) { if (!tem()) moveTo(0f, 0f); CGPathAddCurveToPoint(p, null, a.g(), b.g(), c.g(), d.g(), x.g(), y.g()) }
    fun close() { if (tem()) CGPathCloseSubpath(p) }
    fun addRect(l: Float, t: Float, r: Float, b: Float, d: Direction) = CGPathAddRect(p, null, CGRectMake(l.g(), t.g(), (r - l).g(), (b - t).g()))
            fun addOval(r: RectF, d: Direction) = CGPathAddEllipseInRect(p, null, r.cg())
            fun addCircle(x: Float, y: Float, r: Float, d: Direction) = CGPathAddEllipseInRect(p, null, CGRectMake((x - r).g(), (y - r).g(), 2 * r.g(), 2 * r.g()))
            fun addPath(o: Path) = CGPathAddPath(p, null, o.p)
    fun addRoundRect(r: RectF, x: Float, y: Float, d: Direction) = redondo(p, r.left, r.top, r.right, r.bottom, x, y)
    fun addArc(r: RectF, a: Float, v: Float) { val t = CGAffineTransformScale(CGAffineTransformMakeTranslation(r.centerX().g(), r.centerY().g()), r.width() / 2.0, r.height() / 2.0); t.usePinned_ { CGPathMoveToPoint(p, it, cos(a * PI / 180), sin(a * PI / 180)); CGPathAddRelativeArc(p, it, 0.0, 0.0, 1.0, a * PI / 180, v * PI / 180) } }
    fun arcTo(r: RectF, a: Float, v: Float) { val t = CGAffineTransformScale(CGAffineTransformMakeTranslation(r.centerX().g(), r.centerY().g()), r.width() / 2.0, r.height() / 2.0); t.usePinned_ { CGPathAddRelativeArc(p, it, 0.0, 0.0, 1.0, a * PI / 180, v * PI / 180) } }
    val isEmpty get() = !tem() }
internal inline fun CValue<CGAffineTransform>.usePinned_(f: (CValuesRef<CGAffineTransform>) -> Unit) = f(this)
internal fun redondo(p: CGMutablePathRef, l: Float, t: Float, r: Float, b: Float, x: Float, y: Float) { val w = r - l; val h = b - t; if (w <= 0 || h <= 0) return; val a = min(x, w / 2).coerceAtLeast(0f); val c = min(y, h / 2).coerceAtLeast(0f); CGPathAddRoundedRect(p, null, CGRectMake(l.g(), t.g(), w.g(), h.g()), a.g(), c.g()) }

/** desenha com as mesmas contas do Android: origem em cima à esquerda, em pixels */
class Canvas internal constructor(private val abre: () -> CGContextRef, private val dono: Bitmap?) { constructor(b: Bitmap) : this({ b.ctx }, b); internal var usou = false; internal val g: CGContextRef by lazy { usou = true; abre() }; private class N(val camada: Boolean); private val pilha = ArrayList<N>(); val width get() = dono?.width ?: CGBitmapContextGetWidth(g).toInt(); val height get() = dono?.height ?: CGBitmapContextGetHeight(g).toInt()
    private fun mexe() { dono?.let { it.versao++ } }
    fun save(): Int { CGContextSaveGState(g); pilha += N(false); return pilha.size }
    fun saveLayerAlpha(l: Float, t: Float, r: Float, b: Float, a: Int, f: Int = 31): Int { CGContextSaveGState(g); CGContextSetAlpha(g, a / 255.0); CGContextBeginTransparencyLayer(g, null); pilha += N(true); return pilha.size }
    fun saveLayerAlpha(r: RectF?, a: Int) = saveLayerAlpha(0f, 0f, 0f, 0f, a)
            fun saveLayer(r: RectF?, p: Paint?) = saveLayerAlpha(0f, 0f, 0f, 0f, p?.alpha ?: 255)
            fun saveLayer(l: Float, t: Float, r: Float, b: Float, p: Paint?) = saveLayer(null, p)
    fun restore() { val n = pilha.removeLastOrNull() ?: return; if (n.camada) CGContextEndTransparencyLayer(g); CGContextRestoreGState(g) }
    fun restoreToCount(n: Int) { while (pilha.size >= n && pilha.isNotEmpty()) restore() }
    fun translate(x: Float, y: Float) = CGContextTranslateCTM(g, x.g(), y.g())
            fun scale(x: Float, y: Float) = CGContextScaleCTM(g, x.g(), y.g())
            fun scale(x: Float, y: Float, a: Float, b: Float) { translate(a, b); scale(x, y); translate(-a, -b) }
    fun rotate(r: Float) = CGContextRotateCTM(g, r * PI / 180)
            fun rotate(r: Float, x: Float, y: Float) { translate(x, y); rotate(r); translate(-x, -y) }
    fun skew(x: Float, y: Float) = CGContextConcatCTM(g, CGAffineTransformMake(1.0, y.g(), x.g(), 1.0, 0.0, 0.0))
            fun concat(m: Matrix) = CGContextConcatCTM(g, m.cg())
    fun clipRect(l: Float, t: Float, r: Float, b: Float): Boolean { CGContextClipToRect(g, CGRectMake(l.g(), t.g(), max(0.0, (r - l).g()), max(0.0, (b - t).g()))); return r > l && b > t }
    fun clipRect(r: RectF) = clipRect(r.left, r.top, r.right, r.bottom)
            fun clipRect(l: Int, t: Int, r: Int, b: Int) = clipRect(l.toFloat(), t.toFloat(), r.toFloat(), b.toFloat())
    fun clipPath(p: Path): Boolean { CGContextBeginPath(g); CGContextAddPath(g, p.p); if (p.isEmpty) CGContextClipToRect(g, CGRectMake(0.0, 0.0, 0.0, 0.0)) else CGContextClip(g); return !p.isEmpty }
    // ---- o que vale para tudo ----
    private fun arruma(p: Paint) { mexe(); CGContextSetShouldAntialias(g, p.isAntiAlias || p.style != Paint.Style.FILL); if (p.diferenca) CGContextSetBlendMode(g, CGBlendMode.kCGBlendModeDifference); (p.xfermode as? PorterDuffXfermode)?.let { CGContextSetBlendMode(g, when (it.m) { PorterDuff.Mode.CLEAR -> CGBlendMode.kCGBlendModeClear; PorterDuff.Mode.SRC -> CGBlendMode.kCGBlendModeCopy; PorterDuff.Mode.DST_IN -> CGBlendMode.kCGBlendModeDestinationIn; PorterDuff.Mode.SRC_IN -> CGBlendMode.kCGBlendModeSourceIn; PorterDuff.Mode.DST_OUT -> CGBlendMode.kCGBlendModeDestinationOut; PorterDuff.Mode.SRC_ATOP -> CGBlendMode.kCGBlendModeSourceAtop; PorterDuff.Mode.MULTIPLY -> CGBlendMode.kCGBlendModeMultiply; PorterDuff.Mode.SCREEN -> CGBlendMode.kCGBlendModeScreen; else -> CGBlendMode.kCGBlendModeNormal }) }
        val c = p.color; CGContextSetRGBFillColor(g, c.r1(), c.g1(), c.b1(), c.a1()); CGContextSetRGBStrokeColor(g, c.r1(), c.g1(), c.b1(), c.a1())
        if (p.style != Paint.Style.FILL) { CGContextSetLineWidth(g, if (p.strokeWidth <= 0) fio() else p.strokeWidth.g()); CGContextSetLineCap(g, when (p.strokeCap) { Paint.Cap.BUTT -> CGLineCap.kCGLineCapButt; Paint.Cap.ROUND -> CGLineCap.kCGLineCapRound; Paint.Cap.SQUARE -> CGLineCap.kCGLineCapSquare }); CGContextSetLineJoin(g, when (p.strokeJoin) { Paint.Join.MITER -> CGLineJoin.kCGLineJoinMiter; Paint.Join.ROUND -> CGLineJoin.kCGLineJoinRound; Paint.Join.BEVEL -> CGLineJoin.kCGLineJoinBevel }); CGContextSetMiterLimit(g, p.strokeMiter.g()); (p.pathEffect as? DashPathEffect)?.let { d -> memScoped { val v = allocArray<DoubleVar>(d.v.size); for (i in d.v.indices) v[i] = d.v[i].g(); CGContextSetLineDash(g, d.fase.g(), v, d.v.size.toULong()) } } }
        if (p.sombra > 0) { val e = escala(); val al = if (p.corS ushr 24 == 255) p.color.a1() else 1.0; val k = corCG(p.corS, al); CGContextSetShadowWithColor(g, CGSizeMake(p.sx * e, -p.sy * e), sigma(p.sombra) * 2 * e, k); CGColorRelease(k) } }
    private fun sigma(r: Float) = r * .57735 + .5
    private fun escala(): Double = CGContextGetCTM(g).useContents { sqrt(abs(a * d - b * c)) }
    private fun fio() = 1.0 / max(1e-6, escala())
    /** borrado: desenha a forma longe, fora da imagem, e só a sombra dela cai no lugar certo */
    private inline fun borrado(p: Paint, faz: () -> Unit) { val m = p.maskFilter as? BlurMaskFilter; if (m == null || m.r <= 0) { faz(); return }; val longe = 20000.0; val c = p.shader?.cores?.let { it[it.size / 2] }?.let { x -> if (p.color ushr 24 < 255) (x and 0xFFFFFF) or (((x ushr 24) * (p.color ushr 24) / 255) shl 24) else x } ?: p.color; val k = corCG(c); CGContextSetShadowWithColor(g, CGSizeMake(longe, 0.0), sigma(m.r) * 2 * escala(), k); CGColorRelease(k); val s = p.shader; val o = p.color; p.shader = null; p.color = o or 0xFF000000.toInt(); CGContextSetRGBFillColor(g, 0.0, 0.0, 0.0, 1.0); CGContextSetRGBStrokeColor(g, 0.0, 0.0, 0.0, 1.0)
        val t = CGContextGetCTM(g); val inv = CGAffineTransformInvert(t); CGContextConcatCTM(g, inv); CGContextTranslateCTM(g, -longe, 0.0); CGContextConcatCTM(g, t); try { faz() } finally { p.shader = s; p.color = o } }
    private inline fun com(p: Paint, faz: () -> Unit) { CGContextSaveGState(g); try { arruma(p); borrado(p, faz) } finally { CGContextRestoreGState(g) } }
    /** o caminho já está no contexto */
    private fun aplica(p: Paint, par: Boolean = false) { val s = p.shader; if (s == null) { CGContextDrawPath(g, when (p.style) { Paint.Style.FILL -> if (par) CGPathDrawingMode.kCGPathEOFill else CGPathDrawingMode.kCGPathFill; Paint.Style.STROKE -> CGPathDrawingMode.kCGPathStroke; else -> CGPathDrawingMode.kCGPathFillStroke }); return }
        val sombra = p.sombra > 0; if (sombra) CGContextBeginTransparencyLayer(g, null); if (p.style != Paint.Style.FILL) CGContextReplacePathWithStrokedPath(g); if (par) CGContextEOClip(g) else CGContextClip(g); if (p.color ushr 24 < 255) CGContextSetAlpha(g, p.color.a1()); s.pinta(g); if (sombra) CGContextEndTransparencyLayer(g) }
    fun drawPath(k: Path, p: Paint) { if (k.isEmpty) return; com(p) { CGContextBeginPath(g); CGContextAddPath(g, k.p); aplica(p, k.fillType == Path.FillType.EVEN_ODD) } }
    fun drawRect(l: Float, t: Float, r: Float, b: Float, p: Paint) { if (r <= l || b <= t) { if (p.style == Paint.Style.FILL) return }; com(p) { CGContextBeginPath(g); CGContextAddRect(g, CGRectMake(l.g(), t.g(), (r - l).g(), (b - t).g())); aplica(p) } }
    fun drawRect(r: RectF, p: Paint) = drawRect(r.left, r.top, r.right, r.bottom, p)
            fun drawRect(r: Rect, p: Paint) = drawRect(r.left.toFloat(), r.top.toFloat(), r.right.toFloat(), r.bottom.toFloat(), p)
    fun drawRoundRect(l: Float, t: Float, r: Float, b: Float, x: Float, y: Float, p: Paint) { if (r <= l || b <= t) return; val k = CGPathCreateMutable()!!; redondo(k, l, t, r, b, x, y); com(p) { CGContextBeginPath(g); CGContextAddPath(g, k); aplica(p) }; CGPathRelease(k) }
    fun drawRoundRect(r: RectF, x: Float, y: Float, p: Paint) = drawRoundRect(r.left, r.top, r.right, r.bottom, x, y, p)
    fun drawCircle(x: Float, y: Float, r: Float, p: Paint) { if (r > 0) drawOval(RectF(x - r, y - r, x + r, y + r), p) }
    fun drawOval(r: RectF, p: Paint) = com(p) { CGContextBeginPath(g); CGContextAddEllipseInRect(g, r.cg()); aplica(p) }
    fun drawArc(r: RectF, a: Float, v: Float, centro: Boolean, p: Paint) { val k = Path(); if (centro) { k.moveTo(r.centerX(), r.centerY()); k.arcTo(r, a, v); k.close() } else k.addArc(r, a, v); drawPath(k, p) }
    fun drawLine(a: Float, b: Float, c: Float, d: Float, p: Paint) { val s = p.style; if (s == Paint.Style.FILL) p.style = Paint.Style.STROKE; com(p) { CGContextBeginPath(g); CGContextMoveToPoint(g, a.g(), b.g()); CGContextAddLineToPoint(g, c.g(), d.g()); aplica(p) }; p.style = s }
    fun drawColor(c: Int) { mexe(); CGContextSaveGState(g); CGContextSetRGBFillColor(g, c.r1(), c.g1(), c.b1(), c.a1()); CGContextFillRect(g, CGContextGetClipBoundingBox(g)); CGContextRestoreGState(g) }
    fun drawPaint(p: Paint) = com(p) { CGContextBeginPath(g); CGContextAddRect(g, CGContextGetClipBoundingBox(g)); aplica(p) }
    fun drawText(s: CharSequence, a: Int, b: Int, x: Float, y: Float, p: Paint) = drawText(s.subSequence(a, b).toString(), x, y, p)
    fun drawText(s: String, x: Float, y: Float, p: Paint) { if (s.isEmpty()) return; val l = Linhas.de(s, p); val dx = when (p.textAlign) { Paint.Align.LEFT -> 0.0; Paint.Align.CENTER -> -l.larg / 2; else -> -l.larg } + l.esp / 2
        com(p) { CGContextSetTextMatrix(g, CGAffineTransformMake(1.0, 0.0, p.textSkewX.g(), -1.0, 0.0, 0.0)); val s2 = p.shader; if (s2 == null) { CGContextSetTextDrawingMode(g, when (p.style) { Paint.Style.FILL -> CGTextDrawingMode.kCGTextFill; Paint.Style.STROKE -> CGTextDrawingMode.kCGTextStroke; else -> CGTextDrawingMode.kCGTextFillStroke }); CGContextSetTextPosition(g, x + dx, y.g()); CTLineDraw(l.l, g) } else { val sm = p.sombra > 0; if (sm) CGContextBeginTransparencyLayer(g, null); CGContextSetTextDrawingMode(g, if (p.style == Paint.Style.FILL) CGTextDrawingMode.kCGTextClip else CGTextDrawingMode.kCGTextStrokeClip); CGContextSetTextPosition(g, x + dx, y.g()); CTLineDraw(l.l, g); if (p.color ushr 24 < 255) CGContextSetAlpha(g, p.color.a1()); s2.pinta(g); if (sm) CGContextEndTransparencyLayer(g) } } }
    fun drawBitmap(b: Bitmap, x: Float, y: Float, p: Paint?) = drawBitmap(b, null, RectF(x, y, x + b.width, y + b.height), p)
    fun drawBitmap(b: Bitmap, de: Rect?, r: Rect, p: Paint?) = drawBitmap(b, de, RectF(r.left.toFloat(), r.top.toFloat(), r.right.toFloat(), r.bottom.toFloat()), p)
    fun drawBitmap(b: Bitmap, m: Matrix, p: Paint?) { save(); concat(m); drawBitmap(b, 0f, 0f, p); restore() }
    fun drawBitmap(b: Bitmap, de: Rect?, r: RectF, p: Paint?) { if (r.width() <= 0 || r.height() <= 0) return; mexe(); val f = p?.colorFilter; val fonte = if (f is ColorMatrixColorFilter) filtra(b, f.m) else b; var i = fonte.imagem() ?: return; if (de != null && (de.left != 0 || de.top != 0 || de.width() != b.width || de.height() != b.height)) { val c = CGImageCreateWithImageInRect(i, CGRectMake(de.left.toDouble(), de.top.toDouble(), de.width().toDouble(), de.height().toDouble())); CGImageRelease(i); i = c ?: return }
        CGContextSaveGState(g); if (p != null) arruma(p); if (p != null && p.color ushr 24 < 255) CGContextSetAlpha(g, p.color.a1()); CGContextTranslateCTM(g, r.left.g(), r.bottom.g()); CGContextScaleCTM(g, 1.0, -1.0); val q = CGRectMake(0.0, 0.0, r.width().g(), r.height().g())
        if (f is PorterDuffColorFilter) { val c = f.cor; CGContextClipToMask(g, q, i); CGContextSetRGBFillColor(g, c.r1(), c.g1(), c.b1(), c.a1()); CGContextFillRect(g, q) } else CGContextDrawImage(g, q, i); CGContextRestoreGState(g); CGImageRelease(i) }
    private fun filtra(b: Bitmap, m: FloatArray): Bitmap { synchronized(filtradas) { filtradas.firstOrNull { it.b === b && it.v == b.versao && it.m.contentEquals(m) }?.let { return it.o } }; val o = Bitmap(b.width, b.height, b.alfa); val s = b.px; val d = o.px; val n = b.width * b.height * 4; var i = 0; while (i < n) { val a = s[i + 3].toInt() and 255; if (a > 0) { val k = 255f / a; val r = (s[i].toInt() and 255) * k; val g = (s[i + 1].toInt() and 255) * k; val z = (s[i + 2].toInt() and 255) * k; fun c(l: Int) = ((m[l] * r + m[l + 1] * g + m[l + 2] * z + m[l + 3] * a + m[l + 4]).coerceIn(0f, 255f) * a / 255f + .5f).toInt().toByte()
            d[i] = c(0); d[i + 1] = c(5); d[i + 2] = c(10); d[i + 3] = a.toByte() }; i += 4 }
        synchronized(filtradas) { filtradas.addLast(F(b, b.versao, m.copyOf(), o)); var t = filtradas.sumOf { it.o.byteCount.toLong() }; while (filtradas.size > 24 || t > 24_000_000 && filtradas.size > 1) t -= filtradas.removeFirst().o.byteCount }; return o }
    private class F(val b: Bitmap, val v: Int, val m: FloatArray, val o: Bitmap); companion object { private val filtradas = ArrayDeque<F>(); const val ALL_SAVE_FLAG = 31 } }

/** textura que recebe quadros: de um vídeo, da câmera do app ou da tela */
open class SurfaceTexture(internal val tex: Int) { fun interface OnFrameAvailableListener { fun onFrameAvailable(s: SurfaceTexture) }
    internal var tela: android.view.TextureView? = null; private var ouve: OnFrameAvailableListener? = null; private var fio: android.os.Handler? = null; private val t = Object(); internal class Q(val img: platform.CoreVideo.CVPixelBufferRef, val ns: Long); private val fila = ArrayDeque<Q>(); private var solto = false; private var atual: Q? = null; var timestamp = 0L; private set; internal var larg = 0; internal var alto = 0; internal val gl = br.proedit.ios.TexturaVideo(this)
    fun setOnFrameAvailableListener(l: OnFrameAvailableListener?, h: android.os.Handler? = null) { ouve = l; fio = h }
    fun setDefaultBufferSize(w: Int, h: Int) { larg = w; alto = h }
    /** quem decodifica entrega aqui; a imagem vem retida e a textura solta depois */
    internal fun chega(i: platform.CoreVideo.CVPixelBufferRef, ns: Long) { synchronized(t) { if (solto) { platform.CoreVideo.CVPixelBufferRelease(i); return }; fila.addLast(Q(i, ns)) }; val o = ouve ?: return; val h = fio; if (h != null) h.post { o.onFrameAvailable(this) } else o.onFrameAvailable(this) }
    fun updateTexImage() { val q = synchronized(t) { fila.removeFirstOrNull() } ?: return; timestamp = q.ns; gl.usa(q.img); atual?.let { platform.CoreVideo.CVPixelBufferRelease(it.img) }; atual = q }
    /** a imagem do iPhone tem a primeira linha em cima; o Android entrega essa virada na matriz */
    fun getTransformMatrix(m: FloatArray) { m.fill(0f); m[0] = 1f; m[5] = -1f; m[10] = 1f; m[13] = 1f; m[15] = 1f }
    fun release() { synchronized(t) { solto = true; while (fila.isNotEmpty()) platform.CoreVideo.CVPixelBufferRelease(fila.removeFirst().img) }; gl.solta(); atual?.let { platform.CoreVideo.CVPixelBufferRelease(it.img) }; atual = null } }
class Outline { internal var raio = 0f; internal var tem = false; fun setRoundRect(l: Int, t: Int, r: Int, b: Int, x: Float) { raio = x; tem = true }; fun setOval(l: Int, t: Int, r: Int, b: Int) { raio = min(r - l, b - t) / 2f; tem = true }; fun setRect(l: Int, t: Int, r: Int, b: Int) { raio = 0f; tem = true } }
