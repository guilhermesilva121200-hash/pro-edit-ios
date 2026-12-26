@file:OptIn(ExperimentalForeignApi::class)
@file:Suppress("unused", "UNUSED_PARAMETER")
package android.app
import android.content.*
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.*
import android.widget.*
import br.proedit.ios.*
import java.lang.*
import java.lang.Runnable
import kotlinx.cinterop.ExperimentalForeignApi

open class Application : Context() { open fun onCreate() {} }
open class Activity : Context() { val window get() = Window; val windowManager get() = this; var isFinishing = false; private set; val isDestroyed get() = false; private var tela: View? = null; val intent = Intent("main"); var requestedOrientation = 1; var volumeControlStream = 3; val isChangingConfigurations = false
    protected open fun onCreate(b: Bundle?) {}; protected open fun onDestroy() {}; protected open fun onPause() {}; protected open fun onResume() {}; protected open fun onStart() {}; protected open fun onStop() {}; open fun onBackPressed() {}; protected open fun onActivityResult(p: Int, r: Int, i: Intent?) {}; open fun onRequestPermissionsResult(c: Int, p: Array<out String>, g: IntArray) {}; protected open fun onSaveInstanceState(b: Bundle) {}
    fun setContentView(v: View) { tela?.let { Tela.raiz.removeView(it) }; tela = v; v.parent_?.removeView(v); Tela.raiz.addView(v, 0, FrameLayout.LayoutParams(-1, -1)) }
    fun finish() {}; fun addContentView(v: View, p: ViewGroup.LayoutParams) { Tela.raiz.addView(v, FrameLayout.LayoutParams(p.width, p.height)) }; fun runOnUiThread(r: Runnable) { if (platform.Foundation.NSThread.isMainThread) r.run() else Tela.raiz.post(r) }; fun runOnUiThread(r: () -> Unit) = runOnUiThread(Runnable(r))
            fun startActivityForResult(i: Intent, c: Int) = Fora.abre(i, c)
            fun requestPermissions(p: Array<String>, c: Int) = Permissoes.pede(p) { g -> onRequestPermissionsResult(c, p, g) }
            fun shouldShowRequestPermissionRationale(p: String) = false
            fun getCurrentFocus(): View? = null
    internal fun nasce() { onCreate(null); onStart(); onResume() }; internal fun some() { onPause() }; internal fun volta() { onResume() }; internal fun chega(c: Int, r: Int, i: Intent?) = onActivityResult(c, r, i)
            override val applicationContext: Context get() = Context.Um
    companion object { const val RESULT_OK = -1; const val RESULT_CANCELED = 0 } }
class PendingIntent { companion object { const val FLAG_IMMUTABLE = 0; fun getActivity(c: Context, a: Int, i: Intent, f: Int) = PendingIntent() } }
open class Service : Context() { open fun onBind(i: Intent?): android.os.IBinder? = null
            open fun onStartCommand(i: Intent?, f: Int, id: Int) = 0
            fun startForeground(i: Int, n: Any?) {}; fun stopForeground(b: Boolean) {}; fun stopSelf() {}; companion object { const val START_NOT_STICKY = 2 } }
/** janelinha de pergunta, com a cara do app */
class AlertDialog private constructor(private val b: Builder) : DialogInterface { private var capa: FrameLayout? = null; private var some: DialogInterface.OnDismissListener? = null; val window get() = Window; fun setOnDismissListener(l: DialogInterface.OnDismissListener?) { some = l }; fun setCanceledOnTouchOutside(x: Boolean) { b.canc = x }; val isShowing get() = capa != null; private val bot = HashMap<Int, TextView>(); fun getButton(i: Int): TextView? = bot[i]
    fun show() { if (capa != null) return; val c = b.c; val dp = c.resources.displayMetrics.density; fun d(x: Int) = (x * dp + .5f).toInt()
            val k = FrameLayout(c); capa = k; k.setBackgroundColor(0x99000000.toInt()); k.isClickable = true; k.contentDescription = "Fundo da pergunta"; k.setOnClickListener { _: View -> if (b.canc) { b.aoCanc?.onCancel(this); dismiss() } }
        val q = LinearLayout(c); q.orientation = LinearLayout.VERTICAL; q.background = GradientDrawable().apply { setColor(0xFF232529.toInt()); setCornerRadius(20 * dp); setStroke(d(1), 0xFF383A3F.toInt()) }; q.clipToOutline = true; q.isClickable = true; q.setPadding(0, d(20), 0, d(8)); fun t(s: CharSequence, z: Float, cor: Int) = TextView(c).apply { text = s; textSize = z; setTextColor(cor); setPadding(d(22), 0, d(22), d(12)); setLineSpacing(2 * dp, 1f) }
        b.titulo?.let { x -> q.addView(t(x, 19f, 0xFFF2F0EC.toInt()).apply { typeface = android.graphics.Typeface.create("sans-serif-medium", 0) }) }; b.msg?.let { x -> val s = ScrollView(c); s.addView(t(x, 15f, 0xFFC9CBCF.toInt())); q.addView(s, LinearLayout.LayoutParams(-1, -2, if (x.length > 500) 1f else 0f)) }; b.v?.let { x -> x.parent_?.removeView(x); q.addView(x, LinearLayout.LayoutParams(-1, -2, 0f)) }; b.itens?.let { l -> val s = ScrollView(c); val z = LinearLayout(c); z.orientation = LinearLayout.VERTICAL; for ((i, n) in l.withIndex()) z.addView(t(n, 16f, 0xFFF2F0EC.toInt()).apply { setPadding(d(22), d(13), d(22), d(13)); contentDescription = n.toString(); setOnClickListener { _: View -> dismiss(); b.aoItem?.onClick(this@AlertDialog, i) } }); s.addView(z); q.addView(s) }
        val bs = listOf(Triple(b.neu, b.neuF, -3), Triple(b.neg, b.negF, -2), Triple(b.pos, b.posF, -1)).filter { it.first != null }; val junto = bs.sumOf { it.first!!.length } < 30; val r = LinearLayout(c); r.orientation = if (junto) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL; r.gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL; r.setPadding(d(10), d(4), d(10), 0); for ((n, f, i) in bs) r.addView(TextView(c).apply { text = n!!; textSize = 15f; typeface = android.graphics.Typeface.create("sans-serif-medium", 0); setTextColor(0xFFFF9A3D.toInt()); gravity = Gravity.CENTER; minHeight = d(46); setPadding(d(14), 0, d(14), 0); contentDescription = n.toString(); bot[i] = this; setOnClickListener { _: View -> dismiss(); f?.onClick(this@AlertDialog, i) } }, LinearLayout.LayoutParams(if (junto) -2 else -1, -2, 0f)); if (bs.isNotEmpty()) q.addView(r)
        k.addView(q, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER).apply { setMargins(d(26), d(40), d(26), d(40)) }); abertas += this; Tela.raiz.addView(k, FrameLayout.LayoutParams(-1, -1)); k.alpha = 0f; q.scaleX = .94f; q.scaleY = .94f; k.animate().alpha(1f).setDuration(140); q.animate().scaleX(1f).scaleY(1f).setDuration(160) }
    override fun dismiss() { val k = capa ?: return; capa = null; abertas -= this; Tela.escondeTeclado(); Tela.raiz.removeView(k); some?.onDismiss(this); b.some?.onDismiss(this) }; fun cancel() = dismiss()
            internal fun volta() { if (b.canc) { b.aoCanc?.onCancel(this); dismiss() } }
    class Builder(internal val c: Context, t: Int = 0) { internal var titulo: CharSequence? = null; internal var msg: CharSequence? = null; internal var v: View? = null; internal var canc = true; internal var pos: CharSequence? = null; internal var neg: CharSequence? = null; internal var neu: CharSequence? = null; internal var posF: DialogInterface.OnClickListener? = null; internal var negF: DialogInterface.OnClickListener? = null; internal var neuF: DialogInterface.OnClickListener? = null; internal var itens: List<CharSequence>? = null; internal var aoItem: DialogInterface.OnClickListener? = null; internal var aoCanc: DialogInterface.OnCancelListener? = null; internal var some: DialogInterface.OnDismissListener? = null
        fun setTitle(s: CharSequence?): Builder { titulo = s; return this }; fun setMessage(s: CharSequence?): Builder { msg = s; return this }; fun setView(x: View): Builder { v = x; return this }; fun setCancelable(b: Boolean): Builder { canc = b; return this }; fun setPositiveButton(s: CharSequence, f: DialogInterface.OnClickListener?): Builder { pos = s; posF = f; return this }; fun setNegativeButton(s: CharSequence, f: DialogInterface.OnClickListener?): Builder { neg = s; negF = f; return this }; fun setNeutralButton(s: CharSequence, f: DialogInterface.OnClickListener?): Builder { neu = s; neuF = f; return this }
        fun setPositiveButton(s: CharSequence, f: (DialogInterface, Int) -> Unit) = setPositiveButton(s, DialogInterface.OnClickListener(f))
            fun setNegativeButton(s: CharSequence, f: (DialogInterface, Int) -> Unit) = setNegativeButton(s, DialogInterface.OnClickListener(f))
            fun setNeutralButton(s: CharSequence, f: (DialogInterface, Int) -> Unit) = setNeutralButton(s, DialogInterface.OnClickListener(f))
        fun setItems(l: Array<out CharSequence>, f: DialogInterface.OnClickListener?): Builder { itens = l.toList(); aoItem = f; return this }; fun setItems(l: Array<out CharSequence>, f: (DialogInterface, Int) -> Unit) = setItems(l, DialogInterface.OnClickListener(f))
            fun setOnCancelListener(l: DialogInterface.OnCancelListener?): Builder { aoCanc = l; return this }; fun setOnCancelListener(f: (DialogInterface) -> Unit) = setOnCancelListener(DialogInterface.OnCancelListener(f))
            fun setOnDismissListener(l: DialogInterface.OnDismissListener?): Builder { some = l; return this }; fun create() = AlertDialog(this)
            fun show() = AlertDialog(this).also { it.show() } }
    companion object { internal val abertas = ArrayList<AlertDialog>(); const val BUTTON_POSITIVE = -1; const val BUTTON_NEGATIVE = -2; const val BUTTON_NEUTRAL = -3 } }
