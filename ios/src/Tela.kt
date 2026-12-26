@file:OptIn(ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)
@file:Suppress("unused", "UNUSED_PARAMETER")
package br.proedit.ios

import android.view.*
import android.widget.*
import java.lang.*
import java.lang.Runnable
import kotlin.math.*
import kotlinx.cinterop.*
import platform.CoreGraphics.*
import platform.Foundation.*
import platform.QuartzCore.*
import platform.UIKit.*
import platform.darwin.NSObject

/** a janela do app: arruma, pinta e passa o toque para as peças, uma vez por quadro */
object Tela { object Ficha : android.os.IBinder; var larg = 828; private set; var alto = 1792; private set
    class Raiz : FrameLayout(android.content.Context.Um) { internal fun poeTamanho(w: Int, h: Int) { measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)); layout(0, 0, w, h) } }
    val raiz: Raiz by lazy { Raiz() }; private var pedida = true; private val sujas = LinkedHashSet<View>(); private var quadros = ArrayList<Runnable>(); private var relogio: CADisplayLink? = null; private var arrumando = false; private var ocioso = 0; private var rolagem = false
    private class Alvo : NSObject() { @ObjCAction fun passo() { quadro() } }; private val alvo = Alvo()
    private fun acorda() { ocioso = 0; val r = relogio ?: CADisplayLink.displayLinkWithTarget(alvo, NSSelectorFromString("passo")).also { relogio = it; it.preferredFramesPerSecond = 60; it.addToRunLoop(NSRunLoop.mainRunLoop, NSRunLoopCommonModes) }; if (r.paused) r.paused = false }
    private fun naTela(f: () -> Unit) { if (NSThread.isMainThread) f() else platform.darwin.dispatch_async(platform.darwin.dispatch_get_main_queue(), f) }
    fun pede() { pedida = true; naTela { acorda() } }; fun pinta(v: View) { if (NSThread.isMainThread) { sujas += v; acorda() } else naTela { sujas += v; acorda() } }; fun rolou() { rolagem = true; acorda() }; fun noQuadro(r: Runnable) { naTela { quadros += r; acorda() } }; fun tiraQuadro(r: Runnable) { quadros.removeAll { it === r } }
    fun arruma() { if (!pedida || arrumando || !NSThread.isMainThread || larg <= 0) return; arrumando = true; try { var n = 0; while (pedida && n++ < 5) { pedida = false; raiz.poeTamanho(larg, alto) } } finally { arrumando = false } }
    private val esperam = LinkedHashSet<View>()
    fun quadro() { autoreleasepool { if (quadros.isEmpty() && sujas.isEmpty() && !pedida && !rolagem) { if (++ocioso > 3) relogio?.paused = true; return }; ocioso = 0; val q = quadros; quadros = ArrayList(); for (r in q) r.run(); arruma(); if (rolagem || sujas.isNotEmpty()) { rolagem = false; val l = ArrayList<View>(esperam); esperam.clear(); l += sujas; sujas.clear(); val o = IntArray(2); val m = alto / 2; var feitas = 0; for (v in l) { if (!v.ligada || !v.suja) continue; v.getLocationInWindow(o); val w = v.width; val h = v.height; val perto = o[1] < alto + m && o[1] + h > -m && o[0] < larg + larg && o[0] + w > -larg; val dentro = o[1] < alto && o[1] + h > 0 && o[0] < larg && o[0] + w > 0; if (!perto || !dentro && feitas > 24 || !v.isShown) { esperam += v; if (perto && v.isShown) rolagem = true } else { v.pintaJa(); feitas++ } } } } }
    /** pinta o que falta agora mesmo: usado nas fotos dos testes */
    fun jaja() { var n = 0; do { arruma(); quadro() } while ((sujas.isNotEmpty() || pedida) && n++ < 6) }
    internal inline fun toca(f: () -> Unit) { f() }
    private val h1 by lazy { UISelectionFeedbackGenerator() }; private val h2 by lazy { UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleMedium) }; fun vibra(k: Int = 0) { naTela { if (k == 4) h1.selectionChanged() else h2.impactOccurred() } }
    fun escondeTeclado() { base.endEditing(true) }
    fun recado(s: String, ms: Long) { naTela { recadoAtual?.let { raiz.removeView(it) }; val dp = android.util.DisplayMetrics.density; fun d(x: Int) = (x * dp).toInt()
            val t = TextView(raiz.context); t.text = s; t.textSize = 14f; t.setTextColor(-1); t.gravity = Gravity.CENTER; t.setPadding(d(18), d(11), d(18), d(11)); t.background = android.graphics.drawable.GradientDrawable().apply { setColor(0xF02E3035.toInt()); setCornerRadius(22 * dp) }; recadoAtual = t; ultimoRecado = s; raiz.addView(t, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { setMargins(d(24), 0, d(24), d(84)) }); t.alpha = 0f; t.animate().alpha(1f).setDuration(150); t.postDelayed({ if (recadoAtual === t) { recadoAtual = null; raiz.removeView(t) } }, ms) } }
    private var recadoAtual: TextView? = null; var ultimoRecado = ""
    // ---- a UIView de baixo de tudo ----
    class Base : UIView(CGRectMake(0.0, 0.0, 10.0, 10.0)) { private val dedos = ArrayList<UITouch>(); private var desceu = 0L
        override fun hitTest(point: CValue<CGPoint>, withEvent: UIEvent?): UIView? { val v = super.hitTest(point, withEvent); var u: UIView? = v; while (u != null && u !== this) { if (u is UITextView && u.userInteractionEnabled) return v; u = u.superview }; return if (v == null) null else this }
        private fun manda(a: Int, q: UITouch?) { val e = android.util.DisplayMetrics.density; val r = raiz.ui; val n = dedos.size; if (n == 0) return; val xs = FloatArray(n); val ys = FloatArray(n); for (i in 0 until n) dedos[i].locationInView(r).useContents { xs[i] = (x * e).toFloat(); ys[i] = (y * e).toFloat() }; val t = android.os.SystemClock.uptimeMillis(); if (a == 0) desceu = t; raiz.dispatchTouchEvent(MotionEvent(a, xs, ys, IntArray(n) { it }, t, xs[0], ys[0], desceu, q?.let { dedos.indexOf(it) } ?: 0)) }
        @Suppress("UNCHECKED_CAST") private fun ts(s: Set<*>) = s as Set<UITouch>
        override fun touchesBegan(touches: Set<*>, withEvent: UIEvent?) { for (t in ts(touches)) { dedos += t; manda(if (dedos.size == 1) 0 else 5, t) } }
        override fun touchesMoved(touches: Set<*>, withEvent: UIEvent?) { manda(2, null) }
        override fun touchesEnded(touches: Set<*>, withEvent: UIEvent?) { for (t in ts(touches)) { if (t !in dedos) continue; manda(if (dedos.size == 1) 1 else 6, t); dedos -= t } }
        override fun touchesCancelled(touches: Set<*>, withEvent: UIEvent?) { if (dedos.isNotEmpty()) manda(3, null); dedos.clear() }
        override fun layoutSubviews() { super.layoutSubviews(); mede() }
        override fun safeAreaInsetsDidChange() { super.safeAreaInsetsDidChange(); mede() } }
    val base: Base by lazy { Base().also { b -> b.multipleTouchEnabled = true; b.backgroundColor = UIColor.colorWithRed(16 / 255.0, 17 / 255.0, 19 / 255.0, 1.0); b.addSubview(moldura); moldura.addSubview(raiz.ui); raiz.liga() } }; private val moldura = UIView(CGRectMake(0.0, 0.0, 10.0, 10.0))
    var teclado = 0.0
    fun mede() { val e = android.util.DisplayMetrics.density.toDouble(); val (w, h, t) = base.bounds.useContents { Triple(size.width, size.height, 0.0) }; val (ct, cb) = base.safeAreaInsets.useContents { top to bottom }; val baixo = if (teclado > 0) teclado else cb; val nl = (w * e).roundToInt(); val na = ((h - ct - baixo) * e).roundToInt(); topo = ct; if (nl <= 0 || na <= 0) return; moldura.setFrame(CGRectMake(0.0, ct, nl / e, na / e)); if (nl != larg || na != alto) { larg = nl; alto = na }; pede() }
    var topo = 0.0 }
