package br.proedit

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs

/** O deslizante do Pro Edit: vai de -1 a 1, o padrão fica no meio. Dois toques na bolinha voltam para o meio, e perto do meio ela gruda com um toque de vibração. */
class Barra(c: Context, private val alto: Int = 44) : View(c) {
    var valor = 0.0; set(v) { field = v.coerceIn(-1.0, 1.0); invalidate() }
    /** onde fica o padrão: no meio quase sempre; numa ponta para o que só aumenta ou só diminui */
    var padrao = 0.0; set(v) { field = v; invalidate() }
    /** fase: 0 começou, 1 andando, 2 soltou */
    var aoMexer: ((Double, Int) -> Unit)? = null
    private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val m = 14 * dp
    private var x0 = 0f; private var y0 = 0f; private var v0 = 0.0; private var pega = false; private var naBola = false; private var ultimo = -1000L
    override fun onMeasure(a: Int, b: Int) = setMeasuredDimension(MeasureSpec.getSize(a), (alto * dp).toInt())
    private fun px(v: Double) = (m + (width - 2 * m) * (v + 1) / 2).toFloat()
    override fun onDraw(cv: Canvas) { val y = height / 2f; val e = 2 * dp; val x = px(valor); val c = px(padrao); p.style = Paint.Style.FILL
        p.color = 0xFF45484E.toInt(); cv.drawRoundRect(m, y - e, width - m, y + e, e, e, p); p.color = 0xFF6A6E75.toInt(); cv.drawRoundRect(c - dp, y - 5 * dp, c + dp, y + 5 * dp, dp, dp, p)
        p.color = LARANJA; cv.drawRoundRect(minOf(x, c), y - e, maxOf(x, c), y + e, e, e, p)
        p.color = 0x33EE7514; cv.drawCircle(x, y, (if (pega) 18 else 13) * dp, p); p.color = -1; cv.drawCircle(x, y, 10 * dp, p); p.color = LARANJA; cv.drawCircle(x, y, 7 * dp, p) }
    private fun poe(v: Double, fase: Int) { val antes = valor; valor = if (abs(v - padrao) < 0.045) padrao else v; if (valor == padrao && antes != padrao) performHapticFeedback(4); aoMexer?.invoke(valor, fase) }
    fun passo(d: Double) { aoMexer?.invoke(valor, 0); var v = valor + d; if ((valor - padrao) * (v - padrao) < 0) v = padrao; valor = Math.round(v * 100) / 100.0; aoMexer?.invoke(valor, 2) }
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { x0 = e.x; y0 = e.y; v0 = valor; naBola = abs(e.x - px(valor)) < 26 * dp; pega = false; if (naBola) parent.requestDisallowInterceptTouchEvent(true) }
            MotionEvent.ACTION_MOVE -> { if (!pega && abs(e.x - x0) > 5 * dp && abs(e.x - x0) > abs(e.y - y0)) { pega = true; x0 = e.x; parent.requestDisallowInterceptTouchEvent(true); aoMexer?.invoke(valor, 0) }
                if (pega) poe((if (naBola) v0 else valorEm(x0)) + (e.x - x0) / (width - 2 * m) * 2, 1) }
            MotionEvent.ACTION_UP -> { if (pega) { pega = false; aoMexer?.invoke(valor, 2) } else if (abs(e.y - y0) < 20 * dp) { val t = Novo.relogio() / 1_000_000
                    if (naBola) { if (t - ultimo < 450) { aoMexer?.invoke(valor, 0); valor = padrao; performHapticFeedback(4); aoMexer?.invoke(padrao, 2); ultimo = -1000L } else ultimo = t }
                    else { aoMexer?.invoke(valor, 0); poe(valorEm(e.x), 2); ultimo = -1000L } }; invalidate() }
            MotionEvent.ACTION_CANCEL -> { if (pega) aoMexer?.invoke(valor, 2); pega = false; invalidate() }
        }
        return true
    }
    private fun valorEm(x: Float) = ((x - m) / (width - 2 * m) * 2 - 1).toDouble().coerceIn(-1.0, 1.0)
}

/** chave de ligar e desligar */
class Chave(c: Context, val on: Boolean) : View(c) {
    private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    init { contentDescription = if (on) "Ligado" else "Desligado" }
    override fun onMeasure(a: Int, b: Int) = setMeasuredDimension((50 * dp).toInt(), (32 * dp).toInt())
    override fun onDraw(cv: Canvas) { val l = 2 * dp; val r = 48 * dp; val t = 3 * dp; val b = 29 * dp; val q = 13 * dp
        if (on) { p.color = 0x33EE7514; cv.drawRoundRect(0f, dp, 50 * dp, 31 * dp, 15 * dp, 15 * dp, p); p.color = -1; p.shader = LinearGradient(l, 0f, r, 0f, 0xFFC95605.toInt(), 0xFFFF8F2E.toInt(), Shader.TileMode.CLAMP); cv.drawRoundRect(l, t, r, b, q, q, p); p.shader = null } else { p.color = 0xFF45484E.toInt(); cv.drawRoundRect(l, t, r, b, q, q, p) }
        p.color = if (on) -1 else 0xFFD9DBDF.toInt(); cv.drawCircle(if (on) r - q else l + q, (t + b) / 2, 9.5f * dp, p) }
}

/** foto do vídeo na lista do início */
@SuppressLint("ViewConstructor")
class Foto(c: Context) : View(c) {
    var b: Bitmap? = null; set(v) { field = v; invalidate() }
    private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true }
    override fun onMeasure(a: Int, m: Int) = setMeasuredDimension((52 * dp).toInt(), (68 * dp).toInt())
    override fun onDraw(cv: Canvas) { val w = width.toFloat(); val h = height.toFloat(); val r = 9 * dp; p.style = Paint.Style.FILL; p.color = 0xFF17181A.toInt(); cv.drawRoundRect(0f, 0f, w, h, r, r, p)
        b?.let { val e = maxOf(w / it.width, h / it.height); val sw = (w / e).toInt(); val sh = (h / e).toInt(); val x = (it.width - sw) / 2; val y = (it.height - sh) / 3; val k = Path(); k.addRoundRect(RectF(0f, 0f, w, h), r, r, Path.Direction.CW); cv.save(); cv.clipPath(k); cv.drawBitmap(it, Rect(x, y, x + sw, y + sh), RectF(0f, 0f, w, h), p); cv.restore() }
        p.style = Paint.Style.STROKE; p.strokeWidth = dp; p.color = 0x22FFFFFF; cv.drawRoundRect(dp / 2, dp / 2, w - dp / 2, h - dp / 2, r, r, p) }
}

/** bolinha de cor: uma cor só ou degradê */
@SuppressLint("ViewConstructor")
class Tinta(c: Context, private val a: Int, private val b: Int?, private val on: Boolean) : View(c) {
    private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onMeasure(x: Int, y: Int) = setMeasuredDimension((44 * dp).toInt(), (44 * dp).toInt())
    override fun onDraw(cv: Canvas) { val c = 22 * dp; val r = 14 * dp; p.style = Paint.Style.FILL; p.color = if (b == null) a else -1; if (b != null) p.shader = LinearGradient(0f, c - r, 0f, c + r, a, b, Shader.TileMode.CLAMP); cv.drawCircle(c, c, r, p); p.shader = null
        p.style = Paint.Style.STROKE; p.strokeWidth = (if (on) 2.5f else 1f) * dp; p.color = if (on) LARANJA2 else 0x33FFFFFF; cv.drawCircle(c, c, if (on) r + 4 * dp else r, p) }
}

/** botão redondo só com desenho */
@SuppressLint("ViewConstructor")
class Redondo(c: Context, private val qual: Int, nome: String, private val vidro: Boolean = false, private val onde: Float = 0f) : View(c) {
    var ligado = false; set(v) { field = v; invalidate() }
    var apagado = false; set(v) { field = v; invalidate() }
    /** segurar o dedo chama com verdadeiro, soltar com falso; toque curto continua sendo toque */
    var aoSegurar: ((Boolean) -> Unit)? = null; private var segurou = false; private val espera = Runnable { segurou = true; performHapticFeedback(4); aoSegurar?.invoke(true) }
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean { val f = aoSegurar ?: return super.onTouchEvent(e); when (e.actionMasked) { MotionEvent.ACTION_DOWN -> { segurou = false; postDelayed(espera, 280) }; MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { removeCallbacks(espera); if (segurou) f(false) else if (e.actionMasked == MotionEvent.ACTION_UP) performClick(); segurou = false } }; return true }
    private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    init { contentDescription = nome; setOnLongClickListener { android.widget.Toast.makeText(c, nome, android.widget.Toast.LENGTH_SHORT).show(); true } }
    override fun onMeasure(a: Int, b: Int) = setMeasuredDimension((48 * dp).toInt(), (48 * dp).toInt())
    override fun onDraw(cv: Canvas) { val x = width / 2f; val y = height / 2f + onde * dp; p.style = Paint.Style.FILL; p.color = if (vidro) 0x99000000.toInt() else BOTAO; cv.drawCircle(x, y, 18 * dp, p); p.style = Paint.Style.STROKE; p.strokeWidth = dp; p.color = if (ligado) LARANJA else FIO; cv.drawCircle(x, y, 17.5f * dp, p)
        if (qual == LUT) { p.style = Paint.Style.FILL; p.textAlign = Paint.Align.CENTER; p.textSize = 11 * dp; p.typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD); p.color = if (ligado) LARANJA2 else CLARO; cv.drawText("LUT", x, y + 4 * dp, p); return }
        Tracos.faz(cv, p, qual, x, y, 18 * dp, if (apagado) 0xFF5A5E66.toInt() else if (ligado) LARANJA2 else CLARO, 1.8f * dp) }
    companion object { const val LUT = -7 }
}

/** ícone laranja num quadradinho escuro, como nas linhas do painel */
@SuppressLint("ViewConstructor")
class Icone(c: Context, private val qual: Int, private val cor: Int, private val caixa: Boolean = true) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val dp = resources.displayMetrics.density; private val T = (if (caixa) 38 else 22) * dp
    override fun onMeasure(a: Int, b: Int) = setMeasuredDimension(T.toInt(), T.toInt())
    override fun onDraw(cv: Canvas) { if (caixa) { p.style = Paint.Style.FILL; p.color = -1; p.shader = LinearGradient(0f, 0f, 0f, T, 0xFF141517.toInt(), 0xFF2B2019.toInt(), Shader.TileMode.CLAMP); cv.drawRoundRect(0f, 0f, T, T, 10 * dp, 10 * dp, p); p.shader = null }
        Tracos.faz(cv, p, qual, T / 2, T / 2, 20 * dp, cor, 1.7f * dp) }
}

object Tracos {
    const val SILENCIO = 0; const val REPETE = 1; const val VICIO = 2; const val ZOOM = 3; const val JCUT = 4; const val SUAVE = 5; const val PASSAGEM = 6; const val LEGENDA = 7; const val TAMANHO = 8; const val ALTURA = 9; const val LADO = 10; const val ESPACO = 11
    const val COR = 12; const val DESFAZ = 13; const val LIXO = 14; const val ESTRELA = 15; const val GUIA = 16; const val RESPIRO = 17; const val VIDEO = 18
    const val MUSICA = 19; const val MIC = 20; const val SOM = 21; const val TEXTO = 22; const val FIGURA = 23; const val PINCEL = 24; const val SOBREPOR = 25; const val AJUSTE = 26; const val FILTRO = 27; const val FUNDO = 28; const val FORMATO = 29; const val ORDEM = 30; const val COLAR = 31; const val DIVIDIR = 32; const val VOLUME = 33; const val VELOC = 34; const val EFEITO = 35; const val CROP = 36; const val MOVER = 37; const val ESPELHO = 38; const val MASCARA = 39; const val OPACO = 40; const val TROCAR = 41; const val COPIAR = 42; const val DUPLICAR = 43; const val DESLIZAR = 44; const val EXTRAIR = 45; const val VOZFX = 46; const val FADE = 47; const val CONGELAR = 48; const val REVERTER = 49; const val VERDE = 50; const val MELHORA = 51; const val EDITAR = 52; const val PONTO = 53; const val REFAZ = 54; const val EXPANDE = 55; const val MAIS = 56; const val ANIMA = 57; const val GALERIA = 58; const val VARINHA = 59; const val TESOURA = 60; const val OK = 61; const val MUDO = 62; const val ANINHAR = 63; const val VARIOS = 64; const val SOBE = 65; const val DESCE = 66; const val TROCA = 67; const val ABRIR = 68; const val MARCA = 69; const val CAMADA = 70; const val GRAFICO = 71; const val OBTURA = 72; const val FONTE = 73; const val RODAS = 74; const val VINCULO = 75; const val SOLTO = 76; const val PRENDE = 77; const val GENTE = 78; const val CASA = 79; const val ENVIA = 80; const val ABRE = 81; const val RECOLHE = 82; const val DUVIDA = 83; const val CUBO = 84
    /** desenhos feitos só de linhas e círculos (o x,y,raio), numa folha de 24 por 24 */
    private val MAIS_DESENHOS = listOf(
        "9,18 9,5 19,3 19,16; o6.5,18,2.5; o16.5,16,2.5",
        "9,6 9,11 10,13.2 12,14 14,13.2 15,11 15,6 14,3.8 12,3 10,3.8 9,6; 5.5,11 6.5,15 9,17.3 12,18 15,17.3 17.5,15 18.5,11; 12,18 12,21.5",
        "12,3 12,7; 12,17 12,21; 3,12 7,12; 17,12 21,12; 5.6,5.6 8.4,8.4; 15.6,15.6 18.4,18.4; 5.6,18.4 8.4,15.6; 15.6,8.4 18.4,5.6",
        "5,7 5,4.5 19,4.5 19,7; 12,4.5 12,19.5; 9,19.5 15,19.5",
        "o12,12,9; 8.2,14 10,16.2 12,16.9 14,16.2 15.8,14; 9,9 9,9.8; 15,9 15,9.8",
        "4,20 6,14 17,3 21,7 10,18 4,20; 14.5,5.5 18.5,9.5",
        "3,3 15,3 15,15 3,15 3,3; 9,19 9,21 21,21 21,9 19,9",
        "4,7 12.5,7; 17.5,7 20,7; o15,7,2.5; 4,17 6.5,17; 11.5,17 20,17; o9,17,2.5",
        "o12,8.5,5; o8,15,5; o16,15,5",
        "3,4 21,4 21,20 3,20 3,4; 3,14 13,4; 3,20 19,4; 10,20 21,9",
        "7,3 17,3 17,21 7,21 7,3; 3,8 3,16; 21,8 21,16",
        "3,7 9,7 9,17 3,17 3,7; 15,7 21,7 21,17 15,17 15,7; 11.5,12 12.5,12",
        "8,5 5,5 5,21 19,21 19,5 16,5; 8,3 16,3 16,7 8,7 8,3",
        "9,5 3,5 3,19 9,19; 15,5 21,5 21,19 15,19; 12,2.5 12,21.5",
        "3,9.5 7,9.5 12,5 12,19 7,14.5 3,14.5 3,9.5; 15.5,9 16.8,12 15.5,15; 18.3,6.3 20.7,12 18.3,17.7",
        "4.5,18 3,14 3.6,9.5 6.5,5.8 12,4 17.5,5.8 20.4,9.5 21,14 19.5,18; 12,14 16,9",
        "13,3 15.2,8.2 20.8,8.7 16.5,12.4 17.9,18 13,15 8.1,18 9.5,12.4 5.2,8.7 10.8,8.2 13,3; 3,14 5,13; 3,19 5.5,17.5",
        "6,2 6,18 22,18; 2,6 18,6 18,22",
        "12,3 12,21; 3,12 21,12; 9,6 12,3 15,6; 9,18 12,21 15,18; 6,9 3,12 6,15; 18,9 21,12 18,15",
        "12,3 12,21; 9,6 3,18 9,18 9,6; 15,6 21,18 15,18 15,6",
        "3,3 21,3 21,21 3,21 3,3; o12,12,5",
        "o12,12,8.5; 12,3.5 12,20.5; 15,7 18.7,7; 15,12 20.4,12; 15,17 18.7,17",
        "4,8 20,8; 16,4 20,8 16,12; 20,16 4,16; 8,12 4,16 8,20",
        "8,8 20,8 20,20 8,20 8,8; 4,16 4,4 16,4",
        "3,8 15,8 15,20 3,20 3,8; 9,4 21,4 21,16 19,16; 9,11 9,17; 6,14 12,14",
        "3,6 3,18; 21,6 21,18; 6,12 18,12; 9,9 6,12 9,15; 15,9 18,12 15,15",
        "8,18 8,7 14,6; o5.5,18,2.5; 18,20 18,9; 15,12 18,9 21,12",
        "3,9.5 6,9.5 10,6 10,18 6,14.5 3,14.5 3,9.5; 17,5 17,11; 14,8 20,8; 17.5,14.5 17.5,18.5; 15.5,16.5 19.5,16.5",
        "3,19 21,19; 3,19 9,7 15,7 21,19; 9,19 9,11; 12,19 12,9; 15,19 15,11",
        "12,3 12,21; 4.2,7.5 19.8,16.5; 19.8,7.5 4.2,16.5; 10,4.5 12,6.5 14,4.5; 10,19.5 12,17.5 14,19.5",
        "11,6 4,12 11,18 11,6; 20,6 13,12 20,18 20,6",
        "3,8 3,3 8,3; 16,3 21,3 21,8; 21,16 21,21 16,21; 8,21 3,21 3,16; o12,9.5,2.6; 7,17.5 8,14.8 12,13.8 16,14.8 17,17.5",
        "7,6 7,11 8.5,13.5 10,14 11.5,13.5 13,11 13,6 11.5,3.6 8.5,3.6 7,6; 4,11 5,15 10,17.5 15,15; 10,17.5 10,21; 18.5,3 18.5,8; 16,5.5 21,5.5",
        "4,20 4.8,16 16.5,4.3 19.7,7.5 8,19.2 4,20; 14,6.8 17.2,10",
        "12,4 20,12 12,20 4,12 12,4",
        "16,4 20.5,8.5 16,13; 20,8.5 10,8.5 6,9.8 4,13 4.6,16.5 7,19 10,19.8 14,19.8",
        "9,3 3,3 3,9; 15,3 21,3 21,9; 21,15 21,21 15,21; 9,21 3,21 3,15",
        "12,4 12,20; 4,12 20,12",
        "3,8 8,8; 2,12 7,12; 3,16 8,16; o15.5,12,5.5",
        "3,4 21,4 21,20 3,20 3,4; 3,17 9,11 13,15 16,12 21,17; o15.5,8.5,1.5",
        "4,20 14,10; 17,3 17,8; 14.5,5.5 19.5,5.5; 20,11 20,14; 18.5,12.5 21.5,12.5; 8,3 8,6; 6.5,4.5 9.5,4.5",
        "o6,6,3; o6,18,3; 8.4,7.8 21,18; 8.4,16.2 21,6",
        "4.5,12.5 10,18 20,6.5",
        "3,9.5 7,9.5 12,5 12,19 7,14.5 3,14.5 3,9.5; 16,9.5 21,14.5; 21,9.5 16,14.5",
        "3,3 14,3 14,14 3,14 3,3; 10,10 21,10 21,21 10,21 10,10; 15.5,13 15.5,18; 13,15.5 18,15.5",
        "4,4 11,4 11,11 4,11 4,4; 13,13 20,13 20,20 13,20 13,13; 14.5,7.5 16.5,9.5 20.5,4.5; 4,17 6,19 10,14",
        "12,20 12,8; 7,13 12,8 17,13; 5,4 19,4",
        "12,4 12,16; 7,11 12,16 17,11; 5,20 19,20",
        "3,5 12,12 3,19 3,5; 21,5 12,12 21,19 21,5",
        "3,9 3,20 21,20 21,9; 12,16 12,3; 7,8 12,3 17,8",
        "4,7 20,7; 4,17 11,17; 13,13.5 21,13.5 21,20.5 13,20.5 13,13.5",
        "12,3 21,8 12,13 3,8 12,3; 3,12.5 12,17.5 21,12.5; 3,17 12,22 21,17",
        "3,3 3,21 21,21; 5,18.5 8,18 10.5,16 12,12.5 13.5,9 16,7 20,6.5; o5,18.5,1.4; o20,6.5,1.4",
        "o12,12,9; 12,3 16.5,10.5; 20,8 13,13.5 ; 20,16.5 11.5,15; 12,21 8,13; 4,16.5 11,10.5; 4,8 12.5,9",
        "4,19 9.5,5 11.5,5 17,19; 6.3,14 14.7,14; 18,8 21,5 21,12",
        "o12,8,5.5; o7.5,15.5,5.5; o16.5,15.5,5.5",
        "10,8 7,8 4.5,9.2 3.5,12 4.5,14.8 7,16 10,16; 14,8 17,8 19.5,9.2 20.5,12 19.5,14.8 17,16 14,16; 8.5,12 15.5,12",
        "9,8 6.5,8 4,9.2 3,12 4,14.8 6.5,16 9,16; 15,8 17.5,8 20,9.2 21,12 20,14.8 17.5,16 15,16; 13.5,4 10.5,20",
        "3,14 12,18.5 21,14 12,9.5 3,14; 5,9 5,3 14,3; 5,9 3,7; 5,9 7,7",
        "o12,8,3.6; 5,20.5 5.4,17 7.5,14.6 12,13.6 16.5,14.6 18.6,17 19,20.5; 2.5,6 2.5,3 5.5,3; 21.5,6 21.5,3 18.5,3",
        "3.5,11.5 12,4 20.5,11.5; 6,9.5 6,20 18,20 18,9.5; 10,20 10,14.5 14,14.5 14,20",
        "o18,5.5,2.7; o6,12,2.7; o18,18.5,2.7; 8.4,10.7 15.6,6.8; 8.4,13.3 15.6,17.2",
        "5,8.5 12,15.5 19,8.5",
        "5,15.5 12,8.5 19,15.5",
        "8,8.7 8.6,6.4 10.2,5 12,4.6 13.9,5 15.4,6.5 15.8,8.6 15,10.6 12.6,12.4 12,13.6 12,15; 12,19 12,19.2",
        "12,2.8 20,7.2 20,16.8 12,21.2 4,16.8 4,7.2 12,2.8; 4,7.2 12,11.8 20,7.2; 12,11.8 12,21.2").map { s -> s.split(';').map { q -> val c = q.trim().startsWith("o"); c to q.trim().removePrefix("o").split(' ', ',').filter { it.isNotEmpty() }.map { it.toFloat() }.toFloatArray() } }
    fun faz(cv: Canvas, p: Paint, qual: Int, cx: Float, cy: Float, tam: Float, cor: Int, grossura: Float) { val u = tam / 24; p.style = Paint.Style.STROKE; p.strokeWidth = grossura; p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND; p.color = cor
        fun l(vararg f: Float) { val q = Path(); q.moveTo(cx + (f[0] - 12) * u, cy + (f[1] - 12) * u); for (i in 2 until f.size step 2) q.lineTo(cx + (f[i] - 12) * u, cy + (f[i + 1] - 12) * u); cv.drawPath(q, p) }
        fun o(x: Float, y: Float, r: Float) = cv.drawCircle(cx + (x - 12) * u, cy + (y - 12) * u, r * u, p)
        if (qual == DESFAZ + 100) { l(14.5f, 5.5f, 8f, 12f, 14.5f, 18.5f); return }
        if (qual >= 19) { for ((c, v) in MAIS_DESENHOS[qual - 19]) if (c) o(v[0], v[1], v[2]) else l(*v); return }
        when (qual) {
            SILENCIO -> { l(3f, 9f, 3f, 15f); l(6.5f, 5f, 6.5f, 19f); l(10f, 12f, 14f, 12f); l(17.5f, 5f, 17.5f, 19f); l(21f, 9f, 21f, 15f) }
            REPETE -> { l(5f, 11f, 5f, 8f, 19f, 8f); l(16f, 5f, 19f, 8f, 16f, 11f); l(19f, 13f, 19f, 16f, 5f, 16f); l(8f, 13f, 5f, 16f, 8f, 19f) }
            VICIO -> { l(4f, 5f, 20f, 5f, 20f, 16f, 11f, 16f, 7f, 20f, 7f, 16f, 4f, 16f, 4f, 5f); l(8f, 10.5f, 8.1f, 10.5f); l(12f, 10.5f, 12.1f, 10.5f); l(16f, 10.5f, 16.1f, 10.5f) }
            ZOOM -> { o(10.5f, 10.5f, 6.5f); l(15.5f, 15.5f, 20.5f, 20.5f); l(10.5f, 7.8f, 10.5f, 13.2f); l(7.8f, 10.5f, 13.2f, 10.5f) }
            JCUT -> { l(3f, 6f, 14f, 6f, 14f, 11f, 3f, 11f, 3f, 6f); l(17f, 6f, 21f, 6f, 21f, 11f, 17f, 11f); l(3f, 17f, 7f, 17f); l(10f, 14.5f, 21f, 14.5f, 21f, 19.5f, 10f, 19.5f, 10f, 14.5f) }
            SUAVE -> { l(3f, 5f, 14f, 5f, 14f, 16f, 3f, 16f, 3f, 5f); l(17f, 8f, 21f, 8f, 21f, 19f, 10f, 19f); l(8f, 12f, 11f, 9f) }
            PASSAGEM -> { l(13f, 3f, 5f, 13f, 11f, 13f, 10f, 21f, 19f, 10f, 13f, 10f, 13f, 3f) }
            LEGENDA -> { l(3f, 5f, 21f, 5f, 21f, 19f, 3f, 19f, 3f, 5f); l(7f, 12f, 11f, 12f); l(14f, 12f, 17f, 12f); l(7f, 15.5f, 15f, 15.5f) }
            TAMANHO -> { l(2f, 19f, 7.5f, 5f, 13f, 19f); l(4f, 14.5f, 11f, 14.5f); l(15f, 19f, 18.5f, 10f, 22f, 19f); l(16.2f, 16f, 20.8f, 16f) }
            ALTURA -> { l(12f, 3f, 12f, 21f); l(8f, 7f, 12f, 3f, 16f, 7f); l(8f, 17f, 12f, 21f, 16f, 17f) }
            LADO -> { l(3f, 12f, 21f, 12f); l(7f, 8f, 3f, 12f, 7f, 16f); l(17f, 8f, 21f, 12f, 17f, 16f) }
            ESPACO -> { l(3f, 5f, 3f, 19f); l(21f, 5f, 21f, 19f); l(8f, 17f, 12f, 7f, 16f, 17f); l(9.6f, 13.5f, 14.4f, 13.5f) }
            COR -> { val q = Path(); q.moveTo(cx, cy - 9 * u); q.cubicTo(cx + 3 * u, cy - 5 * u, cx + 6.5f * u, cy - u, cx + 6.5f * u, cy + 3 * u); q.cubicTo(cx + 6.5f * u, cy + 11 * u, cx - 6.5f * u, cy + 11 * u, cx - 6.5f * u, cy + 3 * u); q.cubicTo(cx - 6.5f * u, cy - u, cx - 3 * u, cy - 5 * u, cx, cy - 9 * u); cv.drawPath(q, p) }
            DESFAZ -> { l(8f, 4f, 3.5f, 8.5f, 8f, 13f); val q = Path(); q.moveTo(cx - 8 * u, cy - 3.5f * u); q.lineTo(cx + 2 * u, cy - 3.5f * u); q.cubicTo(cx + 11 * u, cy - 3.5f * u, cx + 11 * u, cy + 8 * u, cx + 2 * u, cy + 8 * u); q.lineTo(cx - 2 * u, cy + 8 * u); cv.drawPath(q, p) }
            LIXO -> { l(4f, 6.5f, 20f, 6.5f); l(9f, 6.5f, 9f, 3.5f, 15f, 3.5f, 15f, 6.5f); l(6f, 6.5f, 7f, 20.5f, 17f, 20.5f, 18f, 6.5f); l(10f, 10.5f, 10.4f, 16.5f); l(14f, 10.5f, 13.6f, 16.5f) }
            ESTRELA -> { val f = FloatArray(22); for (i in 0..10) { val r = if (i % 2 == 0) 9.5 else 4.2; val an = -Math.PI / 2 + i * Math.PI / 5; f[2 * i] = (12 + r * Math.cos(an)).toFloat(); f[2 * i + 1] = (12.6 + r * Math.sin(an)).toFloat() }; l(*f) }
            GUIA -> { l(7f, 2.5f, 17f, 2.5f, 17f, 21.5f, 7f, 21.5f, 7f, 2.5f); l(10f, 18f, 13f, 18f); l(14.2f, 10f, 14.2f, 14f) }
            RESPIRO -> { l(3f, 8f, 3f, 16f); l(21f, 8f, 21f, 16f); l(6.5f, 12f, 17.5f, 12f); l(9.5f, 9f, 6.5f, 12f, 9.5f, 15f); l(14.5f, 9f, 17.5f, 12f, 14.5f, 15f) }
            else -> { l(3f, 6f, 15f, 6f, 15f, 18f, 3f, 18f, 3f, 6f); l(15f, 11f, 21f, 7.5f, 21f, 16.5f, 15f, 13f) }
        } }
}
