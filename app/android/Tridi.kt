package br.proedit

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.*
import android.os.Handler
import android.os.Looper
import android.view.View
import proedit.core.*
import java.util.concurrent.Executors
import kotlin.math.max
import kotlin.math.min

/** Pinta um objeto 3D num quadro do vídeo. Cada pintor tem o seu estúdio, porque a prévia e a exportação andam em linhas diferentes. */
class Pintura3D { private val est = Estudio(); private var b: Bitmap? = null; private var px = IntArray(0); private val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG); private var feito = ""; private val lidos = HashMap<String, Objeto>()
    fun de(s: String) = lidos[s] ?: Objeto.ler(s).also { if (lidos.size > 80) lidos.clear(); lidos[s] = it }
    /** x, y = meio; t = tamanho na folha; esc = quanto a folha ainda vai ser ampliada */
    fun pinta(k: Canvas, s: String, x: Float, y: Float, t: Float, u: Double, cor: Int, esc: Float = 1f, alfa: Float = 1f, teto: Int = 640) { if (t < 2) return; val o = de(s); val q = o.pose(u); val lado = ((t * esc / 8).toInt() * 8 + 8).coerceIn(48, teto); var bm = b; if (bm == null || bm.width != lado) { bm?.recycle(); bm = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888); b = bm; feito = "" }; if (px.size < lado * lado) px = IntArray(lado * lado)
        val f = "$s $cor $u"; if (f != feito || !o.parado) { est.foto(Objetos.malha(o.id), px, lado, q.y, q.x, q.z, cor and 0xFFFFFF, o.mat, q.larg, q.alt); bm!!.setPixels(px, 0, lado, 0, 0, lado, lado); feito = f }
        val m = t / 2; val yy = y - (q.sobe * t).toFloat() + ((1 - q.alt) * m * .8).toFloat()
        if (o.sombra) { val e = (1 - q.sobe * 1.3).toFloat().coerceIn(.45f, 1.1f); k.save(); k.translate(x, y + m * .97f); k.scale(1f, .20f); p.shader = RadialGradient(0f, 0f, m * .72f * e, intArrayOf((150 * alfa * e).toInt() shl 24, (70 * alfa * e).toInt() shl 24, 0), floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP); k.drawCircle(0f, 0f, m * .72f * e, p); p.shader = null; k.restore() }
        p.alpha = (alfa.coerceIn(0f, 1f) * 255).toInt(); k.drawBitmap(bm!!, null, RectF(x - m, yy - m, x + m, yy + m), p); p.alpha = 255 } }

/** Fotos pequenas dos objetos para as listas, tiradas no fundo e guardadas */
object Fotos3D { private val prontas = HashMap<String, Bitmap>(); private val pedidas = HashSet<String>(); private val fila = Executors.newSingleThreadExecutor(); private val tela = Handler(Looper.getMainLooper()); private val est by lazy { Estudio() }
    fun de(id: String, cor: Int, mat: Int, aoChegar: () -> Unit): Bitmap? { val k = "$id $cor $mat"; synchronized(prontas) { prontas[k]?.let { return it }; if (!pedidas.add(k)) { tela.postDelayed({ aoChegar() }, 220); return null } }
        fila.execute { try { val o = Objetos.de(id); val l = 176; val px = IntArray(l * l); est.foto(Objetos.malha(id), px, l, o.y, o.x, .0, cor and 0xFFFFFF, mat); val b = Bitmap.createBitmap(l, l, Bitmap.Config.ARGB_8888); b.setPixels(px, 0, l, 0, 0, l, l); synchronized(prontas) { if (prontas.size > 220) prontas.clear(); prontas[k] = b } } catch (_: Throwable) {}; synchronized(prontas) { pedidas.remove(k) }; tela.post { aoChegar() } }; return null } }

@SuppressLint("ViewConstructor")
class Ficha3D(c: Context, private val id: String, private val on: Boolean, private val cor: Int = 0, private val mat: Int = Objetos.de(id).mat, private val prop: Float = 1f) : View(c) { private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    override fun onMeasure(a: Int, b: Int) { val w = MeasureSpec.getSize(a); setMeasuredDimension(w, (w * prop).toInt()) }
    override fun onDraw(cv: Canvas) { val w = width.toFloat(); val h = height.toFloat(); val r = 12 * dp; p.style = Paint.Style.FILL; p.color = -1; p.shader = LinearGradient(0f, 0f, 0f, h, if (on) 0xFF6B3610.toInt() else 0xFF3A3D43.toInt(), if (on) 0xFF2E1D12.toInt() else 0xFF232529.toInt(), Shader.TileMode.CLAMP); cv.drawRoundRect(dp, dp, w - dp, h - dp, r, r, p); p.shader = null
        val b = Fotos3D.de(id, cor, mat) { invalidate() }; if (b != null) { val m = min(w, h) * .43f; cv.drawBitmap(b, null, RectF(w / 2 - m, h / 2 - m, w / 2 + m, h / 2 + m), p) }
        p.style = Paint.Style.STROKE; p.strokeWidth = (if (on) 2f else 1f) * dp; p.color = if (on) LARANJA else 0xFF484C53.toInt(); cv.drawRoundRect(dp, dp, w - dp, h - dp, r, r, p); p.style = Paint.Style.FILL } }
