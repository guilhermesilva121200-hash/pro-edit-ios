@file:OptIn(ExperimentalForeignApi::class)
@file:Suppress("unused", "UNUSED_PARAMETER", "MemberVisibilityCanBePrivate")
package android.view

import android.content.Context
import android.graphics.*
import android.graphics.drawable.Drawable
import br.proedit.ios.Tela
import br.proedit.ios.CamadaGl
import java.lang.*
import java.lang.Runnable
import kotlin.math.*
import kotlinx.cinterop.*
import platform.CoreGraphics.*
import platform.QuartzCore.*
import platform.UIKit.*

interface ViewParent { fun requestDisallowInterceptTouchEvent(b: Boolean); fun requestLayout(); val parent: ViewParent? }
class MotionEvent internal constructor(val action: Int, internal val xs: FloatArray, internal val ys: FloatArray, internal val ids: IntArray, val eventTime: Long, internal val rx: Float, internal val ry: Float, val downTime: Long = eventTime, val actionIndex: Int = 0) { constructor(a: Int, x: Float, y: Float) : this(a, floatArrayOf(x), floatArrayOf(y), intArrayOf(0), android.os.SystemClock.uptimeMillis(), x, y)
    val actionMasked get() = action; val pointerCount get() = xs.size; val x get() = xs[0]; val y get() = ys[0]; val rawX get() = rx; val rawY get() = ry; fun getX(i: Int) = xs[i]
            fun getY(i: Int) = ys[i]
            fun getPointerId(i: Int) = ids[i]
            fun findPointerIndex(id: Int) = ids.indexOf(id)
    internal fun para(dx: Float, dy: Float) = MotionEvent(action, FloatArray(xs.size) { xs[it] - dx }, FloatArray(ys.size) { ys[it] - dy }, ids, eventTime, rx, ry, downTime, actionIndex)
            internal fun como(a: Int) = MotionEvent(a, xs, ys, ids, eventTime, rx, ry, downTime, actionIndex)
    internal fun pontos(f: (Float, Float) -> Pair<Float, Float>): MotionEvent { val a = FloatArray(xs.size); val b = FloatArray(xs.size); for (i in xs.indices) { val (x, y) = f(xs[i], ys[i]); a[i] = x; b[i] = y }; return MotionEvent(action, a, b, ids, eventTime, rx, ry, downTime, actionIndex) }
    companion object { const val ACTION_DOWN = 0; const val ACTION_UP = 1; const val ACTION_MOVE = 2; const val ACTION_CANCEL = 3; const val ACTION_POINTER_DOWN = 5; const val ACTION_POINTER_UP = 6 } }
class VelocityTracker { private class P(val t: Long, val x: Float, val y: Float); private val ps = ArrayDeque<P>(); var xVelocity = 0f; private set; var yVelocity = 0f; private set; fun addMovement(e: MotionEvent) { ps.addLast(P(e.eventTime, e.rawX, e.rawY)); while (ps.size > 2 && ps.last().t - ps.first().t > 100) ps.removeFirst() }
    fun computeCurrentVelocity(u: Int) { val a = ps.firstOrNull(); val b = ps.lastOrNull(); val d = if (a == null || b == null) 0L else b.t - a.t; if (d < 5) { xVelocity = 0f; yVelocity = 0f } else { xVelocity = (b!!.x - a!!.x) / d * u; yVelocity = (b.y - a.y) / d * u } }; fun clear() = ps.clear()
            fun recycle() = ps.clear()
            companion object { fun obtain() = VelocityTracker() } }
class ViewConfiguration { companion object { fun getLongPressTimeout() = 500
            fun get(c: Context) = ViewConfiguration() }; val scaledTouchSlop get() = (8 * android.util.DisplayMetrics.density).toInt() }
class HapticFeedbackConstants { companion object { const val CLOCK_TICK = 4; const val LONG_PRESS = 0; const val VIRTUAL_KEY = 1; const val KEYBOARD_TAP = 3 } }
class Gravity { companion object { const val NO_GRAVITY = 0; const val LEFT = 3; const val RIGHT = 5; const val TOP = 48; const val BOTTOM = 80; const val CENTER_VERTICAL = 16; const val CENTER_HORIZONTAL = 1; const val CENTER = 17; const val START = 0x800003; const val END = 0x800005; const val FILL = 119; const val FILL_HORIZONTAL = 7 } }
abstract class ViewOutlineProvider { abstract fun getOutline(v: View, o: Outline); companion object { val BACKGROUND: ViewOutlineProvider = object : ViewOutlineProvider() { override fun getOutline(v: View, o: Outline) { o.setRoundRect(0, 0, v.width, v.height, v.background?.raio ?: 0f) } } } }
class Surface(internal val st: SurfaceTexture?) { internal var grava: br.proedit.ios.Gravadora? = null; val isValid get() = true; fun release() { grava = null } }

/** cada peça da tela é uma UIView; o desenho de cada uma vira uma imagem pronta que o iPhone só move */
open class View(val context: Context) { internal val ui: UIView = novaUi(); internal open fun novaUi(): UIView = UIView(CGRectMake(0.0, 0.0, 0.0, 0.0)).also { it.userInteractionEnabled = true; it.opaque = false }
    val resources get() = android.content.res.Resources; var parent_: ViewGroup? = null; internal set; open val parent: ViewParent get() = parent_ ?: SemPai; var tag: Any? = null
    var left = 0; private set; var top = 0; private set; var right = 0; private set; var bottom = 0; private set; val width get() = right - left; val height get() = bottom - top; var measuredWidth = 0; private set; var measuredHeight = 0; private set
    var paddingLeft = 0; private set; var paddingTop = 0; private set; var paddingRight = 0; private set; var paddingBottom = 0; private set; fun setPadding(l: Int, t: Int, r: Int, b: Int) { if (l == paddingLeft && t == paddingTop && r == paddingRight && b == paddingBottom) return; paddingLeft = l; paddingTop = t; paddingRight = r; paddingBottom = b; requestLayout(); invalidate() }
    var layoutParams: ViewGroup.LayoutParams? = null; set(v) { field = v; requestLayout() }
    fun getLayoutParams_() = layoutParams
    var minimumHeight = 0; set(v) { field = v; requestLayout() }; var minimumWidth = 0; set(v) { field = v; requestLayout() }
    open var background: Drawable? = null; set(v) { field = v; invalidate(); if (clipToOutline) recorta() }
    fun setBackgroundColor(c: Int) { background = if (c ushr 24 == 0) null else android.graphics.drawable.ColorDrawable(c) }
    var visibility = VISIBLE; set(v) { if (field == v) return; val g = field == GONE || v == GONE; field = v; ui.hidden = v != VISIBLE; if (v == VISIBLE) invalidate(); if (g) requestLayout() else parent_?.requestLayout() }
    var isEnabled = true; var isClickable = false; var isLongClickable = false; var isFocusable = false; var isFocusableInTouchMode = false; var isSelected = false; var isActivated = false; var isHapticFeedbackEnabled = true; var keepScreenOn = false; var isSaveEnabled = true; var importantForAccessibility = 0; var overScrollMode = 0; var isVerticalScrollBarEnabled = true; var isHorizontalScrollBarEnabled = true; var isFillViewport_ = false
    var contentDescription: CharSequence? = null; set(v) { field = v; ui.accessibilityLabel = v?.toString(); ui.isAccessibilityElement = v != null }
    // ---- transformação ----
    var alpha = 1f; set(v) { field = v; ui.alpha = v.toDouble() }; var translationX = 0f; set(v) { field = v; poe() }; var translationY = 0f; set(v) { field = v; poe() }; var scaleX = 1f; set(v) { field = v; poe() }; var scaleY = 1f; set(v) { field = v; poe() }; var rotation = 0f; set(v) { field = v; poe() }
    private var px = Float.NaN; private var py = Float.NaN; var pivotX: Float get() = if (px.isNaN()) width / 2f else px; set(v) { px = v; poe() }; var pivotY: Float get() = if (py.isNaN()) height / 2f else py; set(v) { py = v; poe() }; var elevation = 0f; var translationZ = 0f; val x get() = left + translationX; val y get() = top + translationY
    private fun poe() { val e = 1.0 / resources.displayMetrics.density; val w = width; val h = height; ui.setBounds(ui.bounds.useContents { CGRectMake(origin.x, origin.y, w * e, h * e) }); ui.center = CGPointMake((left + w / 2.0) * e, (top + h / 2.0) * e)
        if (translationX == 0f && translationY == 0f && scaleX == 1f && scaleY == 1f && rotation == 0f) { if (torto) { torto = false; ui.transform = CGAffineTransformMakeScale(1.0, 1.0) }; return }; torto = true; val dx = (pivotX - w / 2.0) * e; val dy = (pivotY - h / 2.0) * e
        var t = CGAffineTransformMakeTranslation(translationX * e + dx, translationY * e + dy); if (rotation != 0f) t = CGAffineTransformRotate(t, rotation * PI / 180); t = CGAffineTransformScale(t, scaleX.toDouble().let { if (it == 0.0) 1e-4 else it }, scaleY.toDouble().let { if (it == 0.0) 1e-4 else it }); t = CGAffineTransformTranslate(t, -dx, -dy); ui.transform = t }
    private var torto = false
    /** ponto do pai para dentro desta peça */
    internal fun dentro(x: Float, y: Float): Pair<Float, Float> { var a = x - left; var b = y - top; if (torto) { a -= translationX + pivotX; b -= translationY + pivotY; if (rotation != 0f) { val r = -rotation * PI / 180; val c = (a * cos(r) - b * sin(r)).toFloat(); b = (a * sin(r) + b * cos(r)).toFloat(); a = c }; a /= if (scaleX == 0f) 1e-4f else scaleX; b /= if (scaleY == 0f) 1e-4f else scaleY; a += pivotX; b += pivotY }; return a to b }
    // ---- recorte redondo ----
    var clipToOutline = false; set(v) { field = v; recorta() }; var outlineProvider: ViewOutlineProvider? = ViewOutlineProvider.BACKGROUND; set(v) { field = v; recorta() }; internal open val cortaFilhos get() = false
    internal fun recorta() { val e = resources.displayMetrics.density; if (clipToOutline) { val o = Outline(); outlineProvider?.getOutline(this, o); ui.layer.cornerRadius = (o.raio / e).toDouble(); ui.layer.masksToBounds = true } else { ui.layer.cornerRadius = 0.0; ui.layer.masksToBounds = cortaFilhos } }
    fun invalidateOutline() = recorta()
    // ---- medir e arrumar ----
    private var pedeArrumar = true; private var lw = Int.MIN_VALUE; private var lh = Int.MIN_VALUE; internal val pedida_ get() = pedeArrumar
    open fun requestLayout() { pedeArrumar = true; lw = Int.MIN_VALUE; val p = parent_; if (p != null) { if (!p.pedida_) p.requestLayout() } else if (this is Tela.Raiz) Tela.pede() }
    fun forceLayout() { pedeArrumar = true; lw = Int.MIN_VALUE }
    fun measure(w: Int, h: Int) { if (w == lw && h == lh && !medeSempre) return; lw = w; lh = h; onMeasure(w, h) }
    private var medeSempre = false
    protected open fun onMeasure(w: Int, h: Int) { setMeasuredDimension(padrao(max(minimumWidth, 0), w), padrao(minimumHeight, h)) }
    private fun padrao(t: Int, s: Int) = if (MeasureSpec.getMode(s) == MeasureSpec.UNSPECIFIED) t else MeasureSpec.getSize(s)
    protected fun getSuggestedMinimumHeight() = minimumHeight
            protected fun getDefaultSize(t: Int, s: Int) = padrao(t, s)
    protected fun setMeasuredDimension(w: Int, h: Int) { measuredWidth = w; measuredHeight = h }
    fun layout(l: Int, t: Int, r: Int, b: Int) { val mudou = l != left || t != top || r != right || b != bottom; val ow = width; val oh = height; left = l; top = t; right = r; bottom = b; if (mudou) { poe(); if (ow != width || oh != height) { invalidate(); onSizeChanged(width, height, ow, oh); if (clipToOutline) recorta(); naMedida() } }; if (mudou || pedeArrumar) { pedeArrumar = false; onLayout(mudou, l, t, r, b) } }
    internal open fun naMedida() {}
    protected open fun onLayout(m: Boolean, l: Int, t: Int, r: Int, b: Int) {}
    protected open fun onSizeChanged(w: Int, h: Int, a: Int, b: Int) {}
    fun offsetTopAndBottom(d: Int) { top += d; bottom += d; poe() }; fun offsetLeftAndRight(d: Int) { left += d; right += d; poe() }
    // ---- desenhar ----
    internal var suja = true; internal var ligada = false
    open fun invalidate() { suja = true; if (ligada) Tela.pinta(this) }
    fun postInvalidate() { if (platform.Foundation.NSThread.isMainThread) invalidate() else post { invalidate() } }
    fun postInvalidateOnAnimation() = Tela.noQuadro(Runnable { invalidate() })
            fun postInvalidateDelayed(ms: Long) { postDelayed({ invalidate() }, ms) }
    protected open fun onDraw(c: Canvas) {}
    internal open val pintaSozinha get() = false
    internal fun pintaJa() { suja = false; val w = width; val h = height; if (w <= 0 || h <= 0 || pintaSozinha) { if (temImagem) { ui.layer.contents = null; temImagem = false }; return }
        var ctx: CGContextRef? = null; val c = Canvas({ CGBitmapContextCreate(null, w.toULong(), h.toULong(), 8u, 0u, SRGB, CGImageAlphaInfo.kCGImageAlphaPremultipliedFirst.value or kCGBitmapByteOrder32Little)!!.also { ctx = it; CGContextTranslateCTM(it, 0.0, h.toDouble()); CGContextScaleCTM(it, 1.0, -1.0) } }, null)
        background?.pinta(c, w, h); if (scrollX != 0 || scrollY != 0) c.also { it.save(); it.translate(-scrollX.toFloat(), -scrollY.toFloat()) }; onDraw(c); dispatchDraw(c); val g = ctx; if (g == null) { if (temImagem) { ui.layer.contents = null; temImagem = false }; return }
        val i = CGBitmapContextCreateImage(g); CGContextRelease(g); val e = resources.displayMetrics.density.toDouble(); ui.layer.contentsScale = e; ui.layer.contentsGravity = kCAGravityResize; ui.layer.contents = platform.Foundation.CFBridgingRelease(i); temImagem = true }
    private var temImagem = false; protected open fun dispatchDraw(c: Canvas) {}
    internal fun esquece() { if (temImagem) { ui.layer.contents = null; temImagem = false; suja = true } }
    fun draw(c: Canvas) { background?.pinta(c, width, height); onDraw(c); if (this is ViewGroup) for (i in 0 until childCount) { val v = getChildAt(i); if (v.visibility == VISIBLE) { c.save(); c.translate(v.left + v.translationX - scrollX, v.top + v.translationY - scrollY); v.draw(c); c.restore() } } }
    fun setWillNotDraw(b: Boolean) {}; open fun setLayerType(t: Int, p: Paint?) {}
    var scrollX = 0; internal set; var scrollY = 0; internal set
    // ---- na tela ou fora ----
    val isAttachedToWindow get() = ligada; val isShown: Boolean get() { var v: View? = this; while (v != null) { if (v.visibility != VISIBLE) return false; if (v is Tela.Raiz) return true; v = v.parent_ }; return false }; val windowToken get() = Tela.Ficha; val rootView: View get() { var v = this; while (true) v = v.parent_ ?: return v }
    internal open fun liga() { if (ligada) return; ligada = true; suja = true; Tela.pinta(this); onAttachedToWindow() }
    internal open fun desliga() { if (!ligada) return; ligada = false; onDetachedFromWindow() }
    protected open fun onAttachedToWindow() {}; protected open fun onDetachedFromWindow() {}
    fun getLocationInWindow(o: IntArray) { var x = 0f; var y = 0f; var v: View? = this; while (v != null) { x += v.left + v.translationX; y += v.top + v.translationY; val p = v.parent_; if (p != null) { x -= p.scrollX; y -= p.scrollY }; v = p }; o[0] = x.toInt(); o[1] = y.toInt() }
    fun getLocationOnScreen(o: IntArray) = getLocationInWindow(o)
            fun getGlobalVisibleRect(r: Rect): Boolean { val o = IntArray(2); getLocationInWindow(o); r.set(o[0], o[1], o[0] + width, o[1] + height); return true }
    // ---- recados ----
    fun post(r: Runnable): Boolean { android.os.Principal.poe(r, 0, this); return true }; fun post(r: () -> Unit) = post(Runnable(r))
            fun postDelayed(r: Runnable, ms: Long): Boolean { android.os.Principal.poe(r, ms, this); return true }; fun postDelayed(r: () -> Unit, ms: Long) = postDelayed(Runnable(r), ms)
            fun removeCallbacks(r: Runnable?): Boolean { if (r != null) { android.os.Principal.tira(r); Tela.tiraQuadro(r) }; return true }; fun postOnAnimation(r: Runnable) = Tela.noQuadro(r)
            fun postOnAnimation(r: () -> Unit) = Tela.noQuadro(Runnable(r))
    fun performHapticFeedback(k: Int): Boolean { Tela.vibra(k); return true }; fun animate() = Anima(this)
    // ---- toque ----
    fun interface OnClickListener { fun onClick(v: View) }; fun interface OnLongClickListener { fun onLongClick(v: View): Boolean }; fun interface OnTouchListener { fun onTouch(v: View, e: MotionEvent): Boolean }; fun interface OnScrollChangeListener { fun onScrollChange(v: View, x: Int, y: Int, ox: Int, oy: Int) }; fun interface OnLayoutChangeListener { fun onLayoutChange(v: View, l: Int, t: Int, r: Int, b: Int, ol: Int, ot: Int, or: Int, ob: Int) }; fun interface OnFocusChangeListener { fun onFocusChange(v: View, f: Boolean) }
    private var click: OnClickListener? = null; private var longo: OnLongClickListener? = null; private var ouveToque: OnTouchListener? = null; protected var ouveRola: OnScrollChangeListener? = null; var onFocusChangeListener: OnFocusChangeListener? = null
    fun setOnClickListener(l: OnClickListener?) { click = l; isClickable = l != null || isClickable }; fun setOnClickListener(l: (View) -> Unit) = setOnClickListener(OnClickListener(l))
            fun setOnLongClickListener(l: OnLongClickListener?) { longo = l; if (l != null) isLongClickable = true }; fun setOnLongClickListener(l: (View) -> Boolean) = setOnLongClickListener(OnLongClickListener(l))
            fun setOnTouchListener(l: OnTouchListener?) { ouveToque = l }; fun setOnTouchListener(l: (View, MotionEvent) -> Boolean) = setOnTouchListener(OnTouchListener(l))
            fun setOnScrollChangeListener(l: OnScrollChangeListener?) { ouveRola = l }; fun setOnScrollChangeListener(l: (View, Int, Int, Int, Int) -> Unit) = setOnScrollChangeListener(OnScrollChangeListener(l))
    fun hasOnClickListeners() = click != null
    open fun performClick(): Boolean { val c = click ?: return false; c.onClick(this); return true }; open fun performLongClick(): Boolean = longo?.onLongClick(this) ?: false
            fun callOnClick() = performClick()
    var isPressed = false; set(v) { if (field == v) return; field = v; aperta(v) }
    /** o brilho do toque */
    private fun aperta(s: Boolean) { val c = background?.toque ?: 0; if (c == 0) return; val r = (background?.raio ?: 0f) / resources.displayMetrics.density; if (s) { val l = CALayer(); val k = corCG(c, if (c ushr 24 > 90) .5 else 1.0); l.backgroundColor = k; CGColorRelease(k); l.cornerRadius = r.toDouble(); l.frame = ui.bounds; ui.layer.insertSublayer(l, 0u); brilho = l } else { val l = brilho; brilho = null; if (l != null) { CATransaction.begin(); CATransaction.setAnimationDuration(.18); CATransaction.setCompletionBlock { l.removeFromSuperlayer() }; l.opacity = 0f; CATransaction.commit() } } }
    private var brilho: CALayer? = null; private var fezLongo = false; private var espLongo: Runnable? = null; private var espAperta: Runnable? = null
    private fun cancelaEsperas() { espLongo?.let { removeCallbacks(it) }; espLongo = null; espAperta?.let { removeCallbacks(it) }; espAperta = null }
    open fun dispatchTouchEvent(e: MotionEvent): Boolean { if (isEnabled && ouveToque?.onTouch(this, e) == true) return true; return onTouchEvent(e) }
    open fun onTouchEvent(e: MotionEvent): Boolean { val pega = isClickable || isLongClickable; if (!isEnabled) return pega; if (!pega) return false
        when (e.actionMasked) { MotionEvent.ACTION_DOWN -> { fezLongo = false; val a = Runnable { isPressed = true }; espAperta = a; if (naRola()) postDelayed(a, 90) else a.run(); if (isLongClickable) { val l = Runnable { if (performLongClick()) { fezLongo = true; performHapticFeedback(0); isPressed = false } }; espLongo = l; postDelayed(l, 500) } }
            MotionEvent.ACTION_MOVE -> { val s = 8 * resources.displayMetrics.density; if (e.x < -s || e.y < -s || e.x > width + s || e.y > height + s) { cancelaEsperas(); isPressed = false; fora = true } }
            MotionEvent.ACTION_UP -> { val ap = isPressed; val esp = espAperta != null; cancelaEsperas(); if (!fezLongo && !fora && isClickable) { if (!ap && esp) { isPressed = true; postDelayed({ isPressed = false }, 80) } else isPressed = false; Tela.toca { performClick() } } else isPressed = false; fora = false }
            MotionEvent.ACTION_CANCEL -> { cancelaEsperas(); isPressed = false; fora = false } }; return true }
    private var fora = false; private fun naRola(): Boolean { var p = parent_; while (p != null) { if (p.rola) return true; p = p.parent_ }; return false }
    open fun requestFocus(): Boolean = false
            open fun clearFocus() {}; open val isFocused get() = false; fun hasFocus() = isFocused
            fun bringToFront() { val p = parent_ ?: return; p.traz(this) }; @Suppress("UNCHECKED_CAST") fun <T : View> findViewById(i: Int): T? = null
    internal open fun acha(f: (View) -> Boolean): View? = if (f(this)) this else null
    object SemPai : ViewParent { override fun requestDisallowInterceptTouchEvent(b: Boolean) {}; override fun requestLayout() {}; override val parent: ViewParent? get() = null }
    object MeasureSpec { const val UNSPECIFIED = 0; const val EXACTLY = 1 shl 30; const val AT_MOST = 2 shl 30; fun getMode(s: Int) = s and (3 shl 30)
            fun getSize(s: Int) = s and (3 shl 30).inv()
            fun makeMeasureSpec(t: Int, m: Int) = (t and (3 shl 30).inv()) or m }
    companion object { const val VISIBLE = 0; const val INVISIBLE = 4; const val GONE = 8; const val LAYER_TYPE_NONE = 0; const val LAYER_TYPE_SOFTWARE = 1; const val LAYER_TYPE_HARDWARE = 2; const val OVER_SCROLL_NEVER = 2; const val OVER_SCROLL_ALWAYS = 0; const val IMPORTANT_FOR_ACCESSIBILITY_NO = 2; const val IMPORTANT_FOR_ACCESSIBILITY_YES = 1; const val SYSTEM_UI_FLAG_FULLSCREEN = 4; const val SYSTEM_UI_FLAG_HIDE_NAVIGATION = 2; const val SYSTEM_UI_FLAG_IMMERSIVE_STICKY = 4096; const val SYSTEM_UI_FLAG_LAYOUT_STABLE = 256
        fun resolveSize(t: Int, s: Int) = when (MeasureSpec.getMode(s)) { MeasureSpec.EXACTLY -> MeasureSpec.getSize(s); MeasureSpec.AT_MOST -> min(t, MeasureSpec.getSize(s)); else -> t } } }
/** view.animate(): alfa, posição e tamanho */
class Anima(private val v: View) { private var a: Float? = null; private var ty: Float? = null; private var tx: Float? = null; private var sx: Float? = null; private var sy: Float? = null; private var ms = 300L; private var esp = 0L; private var fim: Runnable? = null; init { v.post { vai() } }; fun alpha(x: Float): Anima { a = x; return this }; fun translationY(x: Float): Anima { ty = x; return this }; fun translationX(x: Float): Anima { tx = x; return this }; fun scaleX(x: Float): Anima { sx = x; return this }; fun scaleY(x: Float): Anima { sy = x; return this }; fun setDuration(x: Long): Anima { ms = x; return this }; fun setStartDelay(x: Long): Anima { esp = x; return this }; fun withEndAction(r: Runnable): Anima { fim = r; return this }; fun withEndAction(r: () -> Unit) = withEndAction(Runnable(r))
            fun start() {}; fun cancel() { parou = true }; private var parou = false
    private fun vai() { val a0 = v.alpha; val y0 = v.translationY; val x0 = v.translationX; val s0 = v.scaleX; val r0 = v.scaleY; val t0 = System.nanoTime() + esp * 1_000_000; val r = object : Runnable { override fun run() { if (parou) return; val u = ((System.nanoTime() - t0) / 1e6 / ms).coerceIn(0.0, 1.0); val k = (.5 - .5 * cos(PI * u)).toFloat(); a?.let { v.alpha = a0 + (it - a0) * k }; ty?.let { v.translationY = y0 + (it - y0) * k }; tx?.let { v.translationX = x0 + (it - x0) * k }; sx?.let { v.scaleX = s0 + (it - s0) * k }; sy?.let { v.scaleY = r0 + (it - r0) * k }; if (u < 1) Tela.noQuadro(this) else fim?.run() } }; r.run() } }

abstract class ViewGroup(c: Context) : View(c), ViewParent { open class LayoutParams(var width: Int, var height: Int) { constructor(o: LayoutParams) : this(o.width, o.height); companion object { const val MATCH_PARENT = -1; const val WRAP_CONTENT = -2; const val FILL_PARENT = -1 } }
    open class MarginLayoutParams(w: Int, h: Int) : LayoutParams(w, h) { var leftMargin = 0; var topMargin = 0; var rightMargin = 0; var bottomMargin = 0; fun setMargins(l: Int, t: Int, r: Int, b: Int) { leftMargin = l; topMargin = t; rightMargin = r; bottomMargin = b } }
    private val fs = ArrayList<View>(); val childCount get() = fs.size; open fun getChildAt(i: Int): View = fs[i]
            fun indexOfChild(v: View) = fs.indexOf(v)
            internal open val rola get() = false; override val cortaFilhos: Boolean get() = clipChildren && (parent_?.clipChildren ?: true); var clipChildren = true; set(v) { field = v; for (f in fs) f.recorta(); recorta() }; var clipToPadding = true; var layoutTransition: Any? = null; var descendantFocusability = 0; var isMotionEventSplittingEnabled = true
    init { ui.layer.masksToBounds = true }
    internal open val palcoFilhos: UIView get() = ui; protected open fun padraoLp(): LayoutParams = LayoutParams(-2, -2)
            protected open fun trocaLp(p: LayoutParams): LayoutParams = p
    open fun addView(v: View?) = addView(v!!, -1, v.layoutParams ?: padraoLp())
            open fun addView(v: View, i: Int) = addView(v, i, v.layoutParams ?: padraoLp())
            open fun addView(v: View, p: LayoutParams) = addView(v, -1, p)
            fun addView(v: View, w: Int, h: Int) = addView(v, -1, padraoLp().also { it.width = w; it.height = h })
    open fun addView(v: View, i: Int, p: LayoutParams) { check(v.parent_ == null) { "The specified child already has a parent." }; v.layoutParams = trocaLp(p); val k = if (i < 0) fs.size else i; fs.add(k, v); v.parent_ = this; if (k == fs.size - 1) palcoFilhos.addSubview(v.ui) else palcoFilhos.insertSubview(v.ui, belowSubview = fs[k + 1].ui); v.recorta(); if (ligada) v.liga(); requestLayout(); onViewAdded(v) }
    protected open fun onViewAdded(v: View) {}
    open fun removeView(v: View?) { if (v == null || !fs.remove(v)) return; solta(v); requestLayout() }; fun removeViewAt(i: Int) = removeView(fs[i])
            private fun solta(v: View) { if (alvo === v) alvo = null; v.ui.removeFromSuperview(); v.parent_ = null; v.desliga() }; open fun removeAllViews() { val l = fs.toList(); fs.clear(); for (v in l) solta(v); if (l.isNotEmpty()) requestLayout() }
    internal fun traz(v: View) { if (fs.remove(v)) { fs += v; palcoFilhos.bringSubviewToFront(v.ui); requestLayout() } }
    override fun liga() { if (ligada) return; super.liga(); for (v in fs.toList()) v.liga() }; override fun desliga() { if (!ligada) return; super.desliga(); for (v in fs.toList()) v.desliga() }
    override fun acha(f: (View) -> Boolean): View? { if (f(this)) return this; for (v in fs) v.acha(f)?.let { return it }; return null }
    // ---- medir ----
    protected fun getChildMeasureSpec(s: Int, pad: Int, d: Int): Int { val m = MeasureSpec.getMode(s); val t = max(0, MeasureSpec.getSize(s) - pad); return if (d >= 0) MeasureSpec.makeMeasureSpec(d, MeasureSpec.EXACTLY) else when (m) { MeasureSpec.EXACTLY -> MeasureSpec.makeMeasureSpec(t, if (d == -1) MeasureSpec.EXACTLY else MeasureSpec.AT_MOST); MeasureSpec.AT_MOST -> MeasureSpec.makeMeasureSpec(t, MeasureSpec.AT_MOST); else -> MeasureSpec.makeMeasureSpec(t, MeasureSpec.UNSPECIFIED) } }
    protected fun mar(v: View) = v.layoutParams as? MarginLayoutParams
    protected fun measureChildWithMargins(v: View, w: Int, uw: Int, h: Int, uh: Int) { val p = v.layoutParams!!; val m = mar(v); v.measure(getChildMeasureSpec(w, paddingLeft + paddingRight + (m?.leftMargin ?: 0) + (m?.rightMargin ?: 0) + uw, p.width), getChildMeasureSpec(h, paddingTop + paddingBottom + (m?.topMargin ?: 0) + (m?.bottomMargin ?: 0) + uh, p.height)) }
    protected fun measureChild(v: View, w: Int, h: Int) = measureChildWithMargins(v, w, 0, h, 0)
            protected fun measureChildren(w: Int, h: Int) { for (v in fs) if (v.visibility != GONE) measureChild(v, w, h) }
    // ---- toque ----
    internal var alvo: View? = null; private var naoPega = false; override fun requestDisallowInterceptTouchEvent(b: Boolean) { naoPega = b; parent_?.requestDisallowInterceptTouchEvent(b) }
    open fun onInterceptTouchEvent(e: MotionEvent) = false
    private fun manda(v: View, e: MotionEvent): Boolean = v.dispatchTouchEvent(e.pontos { x, y -> v.dentro(x + scrollX, y + scrollY) })
    override fun dispatchTouchEvent(e: MotionEvent): Boolean { val a = e.actionMasked; if (a == MotionEvent.ACTION_DOWN) { alvo = null; naoPega = false }; if (!isEnabled && false) return false
        val pega = if (a == MotionEvent.ACTION_DOWN || alvo != null) !naoPega && onInterceptTouchEvent(e) else true
        if (a == MotionEvent.ACTION_DOWN && !pega) for (i in fs.indices.reversed()) { val v = fs.getOrNull(i) ?: continue; if (v.visibility != VISIBLE) continue; val (x, y) = v.dentro(e.x + scrollX, e.y + scrollY); if (x < 0 || y < 0 || x >= v.width || y >= v.height) continue; if (manda(v, e)) { alvo = v; return true } }
        val t = alvo; if (t == null) return super.dispatchTouchEvent(e); if (pega && a != MotionEvent.ACTION_DOWN) { manda(t, e.como(MotionEvent.ACTION_CANCEL)); alvo = null; if (a != MotionEvent.ACTION_UP && a != MotionEvent.ACTION_CANCEL) return true; return true }
        val r = manda(t, e); if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) alvo = null; return r } }

/** tela que mostra vídeo: a camada é da placa de vídeo ou do tocador */
open class TextureView(c: Context) : View(c) { interface SurfaceTextureListener { fun onSurfaceTextureAvailable(s: SurfaceTexture, w: Int, h: Int); fun onSurfaceTextureSizeChanged(s: SurfaceTexture, w: Int, h: Int); fun onSurfaceTextureDestroyed(s: SurfaceTexture): Boolean; fun onSurfaceTextureUpdated(s: SurfaceTexture) }
    var surfaceTextureListener: SurfaceTextureListener? = null; set(v) { field = v; if (ligada) naMedida() }; var surfaceTexture: SurfaceTexture? = null; private set; var isOpaque = true; set(v) { field = v; camada?.opaque = v }; internal var camada: CALayer? = null; internal var cor: ColorFilter? = null; val isAvailable get() = surfaceTexture != null
    override val pintaSozinha get() = true
    override fun setLayerType(t: Int, p: Paint?) { cor = p?.colorFilter; tocador?.pintaCom(cor) }; internal var tocador: android.media.MediaPlayer? = null
    override fun naMedida() { if (width <= 0 || height <= 0 || !ligada) return; val s = surfaceTexture; CATransaction.begin(); CATransaction.setDisableActions(true); camada?.frame = ui.bounds.useContents { CGRectMake(0.0, 0.0, size.width, size.height) }; CATransaction.commit(); if (s == null) { val l = surfaceTextureListener ?: return; val n = SurfaceTexture(0); n.tela = this; n.larg = width; n.alto = height; surfaceTexture = n; CamadaGl.de(this); l.onSurfaceTextureAvailable(n, width, height) } else if (s.larg != width || s.alto != height) { s.larg = width; s.alto = height; CamadaGl.de(this); surfaceTextureListener?.onSurfaceTextureSizeChanged(s, width, height) } }
    override fun liga() { super.liga(); naMedida() }
    override fun desliga() { super.desliga(); val s = surfaceTexture ?: return; surfaceTexture = null; surfaceTextureListener?.onSurfaceTextureDestroyed(s); camada?.removeFromSuperlayer(); camada = null; tocador = null; CamadaGl.larga(this) }
    /** quem desenha nesta tela repinta quando pedirem uma foto dela */
    var repinta: (() -> Unit)? = null; fun getBitmap(w: Int, h: Int): Bitmap? = CamadaGl.fotografa(this, w, h); fun getBitmap() = getBitmap(width, height)
    internal fun poeCamada(l: CALayer) { CATransaction.begin(); CATransaction.setDisableActions(true); camada?.removeFromSuperlayer(); camada = l; l.frame = ui.bounds.useContents { CGRectMake(0.0, 0.0, size.width, size.height) }; ui.layer.addSublayer(l); CATransaction.commit() } }

class WindowManager { class LayoutParams { companion object { const val FLAG_KEEP_SCREEN_ON = 128; const val FLAG_FULLSCREEN = 1024; const val FLAG_SECURE = 8192; const val FLAG_LAYOUT_NO_LIMITS = 512; const val SOFT_INPUT_ADJUST_RESIZE = 16 } } }
object Window { fun addFlags(f: Int) { if (f and 128 != 0) UIApplication.sharedApplication.idleTimerDisabled = true }; fun clearFlags(f: Int) { if (f and 128 != 0) UIApplication.sharedApplication.idleTimerDisabled = false }; val decorView: View get() = Tela.raiz; var statusBarColor = 0; var navigationBarColor = 0; fun setSoftInputMode(m: Int) {}; fun setBackgroundDrawable(d: Drawable?) {} }
