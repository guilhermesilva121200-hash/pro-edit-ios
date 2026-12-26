package br.proedit

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.*
import android.view.View
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** A cor do carregamento: laranja quase o tempo todo, e no final vai virando verde */
object Pressa { fun cor(pct: Float): Int { val k = ((pct - 60f) / 40f).coerceIn(0f, 1f); val s = k * k * (3 - 2 * k); return Color.HSVToColor(floatArrayOf(26f + 114f * s, .90f - .22f * s, .95f - .06f * s)) } }

/** Fundo de todas as telas de espera: manchas de luz laranja, quase transparentes, girando em órbita atrás do texto */
class Orbita(c: Context) : View(c) {
    var pct = 0f; private var vista = 0f; private val p = Paint(Paint.FILTER_BITMAP_FLAG); private val r = RectF(0f, 0f, 0f, 0f)
    // a mancha é desenhada uma vez, pequena; depois a tela só estica: não rouba força da exportação
    private val mancha: Bitmap = Bitmap.createBitmap(160, 160, Bitmap.Config.ARGB_8888).also { b -> val q = Paint(Paint.ANTI_ALIAS_FLAG); q.shader = RadialGradient(80f, 80f, 80f, intArrayOf(-1, 0x8CFFFFFF.toInt(), 0x33FFFFFF, 0x00FFFFFF), floatArrayOf(0f, .32f, .66f, 1f), Shader.TileMode.CLAMP); Canvas(b).drawRect(0f, 0f, 160f, 160f, q) }
    private fun poe(cv: Canvas, x: Double, y: Double, raio: Float, cor: Int, alfa: Int) { p.colorFilter = PorterDuffColorFilter(cor or 0xFF000000.toInt(), PorterDuff.Mode.SRC_IN); p.alpha = alfa; r.set((x - raio).toFloat(), (y - raio).toFloat(), (x + raio).toFloat(), (y + raio).toFloat()); cv.drawBitmap(mancha, null, r, p) }
    override fun onDraw(cv: Canvas) { val w = width.toDouble(); val h = height.toDouble(); val s = Novo.relogio() / 1e9; vista += (pct - vista) * .06f; val c = Pressa.cor(vista); cv.drawColor(0xFF0D0D0F.toInt()); val a = s * .42
        poe(cv, w / 2 + cos(a) * w * .52, h / 2 + sin(a) * h * .40, (w * .78).toFloat(), c, 74); poe(cv, w / 2 + cos(a + PI * .86) * w * .56, h / 2 + sin(a + PI * .86) * h * .44, (w * .66).toFloat(), 0xFFB8430A.toInt(), 58); poe(cv, w / 2 + cos(-a * .7 + 2.1) * w * .40, h / 2 + sin(-a * .7 + 2.1) * h * .34, (w * .48).toFloat(), c, 34); postInvalidateDelayed(33) }
}

/** A bolinha que vai de um lado para o outro, macia, com um rastro de luz. Estica quando corre e arredonda quando para */
class Bolinha(c: Context) : View(c) {
    var pct = 0f; private var vista = 0f; private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val r = RectF(0f, 0f, 0f, 0f)
    override fun onMeasure(a: Int, b: Int) = setMeasuredDimension((210 * dp).toInt(), (64 * dp).toInt())
    override fun onDraw(cv: Canvas) { val s = Novo.relogio() / 1e9; vista += (pct - vista) * .05f; val c = Pressa.cor(vista); val rgb = c and 0xFFFFFF; val cx = width / 2f; val cy = height / 2f; val largo = width / 2f - 24 * dp; val w = 2.1; fun x(t: Double) = cx + (sin(t * w) * largo).toFloat()
            p.style = Paint.Style.FILL
        p.color = 0x1AFFFFFF; cv.drawRoundRect(24 * dp, cy - dp, width - 24 * dp, cy + dp, dp, dp, p)
        for (k in 9 downTo 1) { p.color = ((46 - k * 4) shl 24) or rgb; cv.drawCircle(x(s - k * .032), cy, (9.5f - k * .62f) * dp, p) }
        val v = abs(cos(s * w)).toFloat(); val raio = 10 * dp; val ex = raio * (1 + .28f * v); val ey = raio * (1 - .14f * v); val q = x(s); for (k in 3 downTo 1) { p.color = (18 shl 24) or rgb; cv.drawCircle(q, cy, raio * (1.1f + k * .42f), p) }
        p.color = c; r.set(q - ex, cy - ey, q + ex, cy + ey); cv.drawOval(r, p); p.color = 0x66FFFFFF; cv.drawCircle(q - ex * .28f, cy - ey * .34f, raio * .22f, p); postInvalidateOnAnimation() }
}

/** barra fina de quanto falta, na mesma cor da bolinha; sem porcentagem ela só respira */
class Falta(c: Context) : View(c) {
    var pct = -1; set(v) { field = v; invalidate() }; private var vista = 0f; private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onMeasure(a: Int, b: Int) = setMeasuredDimension(MeasureSpec.getSize(a), (10 * dp).toInt())
    override fun onDraw(cv: Canvas) { val y = height / 2f; val g = 2.5f * dp; p.style = Paint.Style.FILL; p.color = 0x24FFFFFF; cv.drawRoundRect(0f, y - g, width.toFloat(), y + g, g, g, p); if (pct < 0) return; vista += (pct - vista) * .12f; p.color = Pressa.cor(vista); cv.drawRoundRect(0f, y - g, width * min(1f, vista / 100f), y + g, g, g, p); if (abs(vista - pct) > .1f) postInvalidateOnAnimation() }
}
