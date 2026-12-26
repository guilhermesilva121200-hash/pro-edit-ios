package br.proedit

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.*
import android.view.Gravity
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import proedit.core.*
import kotlin.math.abs
import kotlin.math.max

/** quem abriga o painel "Ajuste de cor": o clipe da edição manual ou o vídeo inteiro da automática */
interface CasaCor {
    /** a peça que está sendo ajustada, com os números como estão agora */
    fun peca(): Peca?
    fun valor(i: Int): Double
    fun poe(i: Int, x: Double)
    /** 0 vai começar a arrastar, 1 andando, 2 soltou */
    fun fase(k: Int)
    fun muda(faz: (Peca) -> Unit)
    fun refaz()
    /** um botão a mais ao lado do nome do controle (o losango que anima) */
    fun extra(i: Int, nome: String): View? = null
    /** a pessoa toca no vídeo e volta a cor que está ali. sem = o que desligar na imagem enquanto ela escolhe */
    fun pega(sem: (Peca) -> Unit, ao: (Int) -> Unit)
    val pegando: Boolean
    /** um quadro pequeno do vídeo, sem cor nenhuma aplicada */
    fun quadro(): Bitmap?
    fun chave(b: Int): View? = null
    fun luts(c: LinearLayout)
}

/** Ajuste de cor completo, em partes que abrem e fecham. O mesmo painel vale na automática, no clipe, no vídeo todo e na camada de ajuste. */
class Grade(private val a: Main, private val casa: CasaCor) {
    var parte = 1; private var canal = 0; private var familia = 0; private var abriu = -9; private var histo: Histo? = null
    /** cabeçalho que acabou de abrir, para a tela rolar até ele */
    var rolaPara: View? = null
    private val T get() = a.TUDO; private val W get() = a.CABE; private fun d(v: Int) = a.d(v)
    private val num = { v: Double -> "%+.0f".format(v * 100).let { if (it == "+0" || it == "-0") "0" else it } }
    private fun LinearLayout.junta(vararg v: View) = addView(a.grupo(*v), a.lp(T, W, 0f, 0, 8))
    private fun LinearLayout.nota(s: String) = addView(a.texto(s, 13f, FRACO), a.lp(T, W, 0f, 4, 9, 4))
    private fun um(ic: Int, nome: String, i: Int, menos: String = "−", mais: String = "+", diz: (Double) -> String = num): View = a.desliza(ic, nome, casa.valor(i).coerceIn(-1.0, 1.0), diz, menos, mais, extra = casa.extra(i, nome)) { v, k -> if (k == 0) casa.fase(0) else { casa.poe(i, v); casa.fase(k); histo?.muda(casa.peca()) } }
    private fun LinearLayout.botoes(vararg b: Pair<String, () -> Unit>) = addView(a.linha { b.forEachIndexed { i, (n, f) -> addView(a.botao(n) { f() }.apply { textSize = 13.5f; minHeight = d(42); setPadding(d(4), d(6), d(4), d(6)); contentDescription = n }, a.lp(0, W, 1f, if (i == 0) 0 else 7)) } }, a.lp(T, W, 0f, 0, 8))

    /** o painel inteiro: gráfico das luzes, dois acertos rápidos e as partes */
    fun monta(c: LinearLayout) { val p = casa.peca() ?: return; val h = Histo(a); histo = h; c.addView(h, a.lp(T, d(58), 0f, 0, 6)); h.poe(casa.quadro(), p)
        c.botoes("Automático" to { automatico() }, (if (casa.pegando) "Toque no vídeo…" else "Acertar o branco") to { branco() })
        for (b in Ajuste.DE_COR) secao(c, b)
        if (Ajuste.DE_COR.any { usada(it) }) c.addView(a.botao("Zerar o ajuste de cor") { casa.muda { x -> for (b in Ajuste.DE_COR) zera(x, b) }; casa.refaz() }, a.lp(T, W, 0f, 0, 10)) }
    /** o LUT tem a aba dele: zerar o ajuste não tira o filme escolhido */
    private fun zera(p: Peca, b: Int) { val f = p.filtro; val k = p.fForca; Ajuste.zera(p, b); if (b == 2) { p.filtro = f; p.fForca = k }; p.desliga = p.desliga and (1 shl b).inv() }
    private fun usada(b: Int): Boolean { val p = casa.peca() ?: return false; return if (b == 2) Ajuste.PARTES[2].quais.any { it != 22 && it != 23 && (p.v[it] != Peca.PADRAO[it] || it in p.trilhas) } else Ajuste.usada(p, b) }
    fun secao(c: LinearLayout, b: Int) { val aberta = parte == b; val nome = NOMES[b] ?: Ajuste.PARTES[b].nome; val p = casa.peca() ?: return; val on = p.desliga shr b and 1 == 0; val acesa = usada(b) && on; val ch = if (usada(b)) casa.chave(b) else null
        val v = a.linha(Icone(a, ICO[b] ?: Tracos.COR, if (acesa) LARANJA else FRACO), a.texto(nome, 16f, CLARO, true)) { setPadding(d(12), d(8), d(10), d(8)); background = a.vidro(aberta); contentDescription = nome; getChildAt(1).layoutParams = a.lp(0, W, 1f, 12, 0, 8); if (ch != null) addView(ch); addView(a.texto(if (aberta) "−" else "+", 21f, FRACO), a.lp(W, W, 0f, 10, 0, 6)); setOnClickListener { parte = if (aberta) -1 else b; abriu = parte; casa.refaz() } }
        c.addView(v, a.lp(T, W, 0f, 0, 8)); if (aberta && abriu == b) { rolaPara = v; abriu = -9 }; if (aberta) miolo(c, b) }
    /** os controles de uma parte */
    fun miolo(c: LinearLayout, b: Int) { val J = Peca.AJ; val p = casa.peca() ?: return
        when (b) {
            1 -> c.junta(um(Tracos.COR, "Temperatura", J + 3), um(Tracos.COR, "Tom", J + 4), um(Tracos.OPACO, "Exposição", J), um(Tracos.MASCARA, "Contraste", J + 1), um(Tracos.OPACO, "Áreas claras", J + 5), um(Tracos.OPACO, "Sombras", J + 6), um(Tracos.OPACO, "Brancos", 66), um(Tracos.OPACO, "Pretos", 67), um(Tracos.FILTRO, "Saturação", J + 2), um(Tracos.FILTRO, "Vibração", 68))
            2 -> { casa.luts(c); c.junta(um(Tracos.SUAVE, "Filme desbotado", J + 7)) }
            3 -> { val cs = intArrayOf(CLARO, 0xFFFF4A4A.toInt(), 0xFF3DDC6E.toInt(), 0xFF4F8DFF.toInt()); fichas(c, listOf("Geral", "Vermelho", "Verde", "Azul"), canal) { canal = it; casa.refaz() }; c.addView(CurvaCor(a, p.v, Peca.CURVAS + canal * 5, cs[canal]).apply { aoMexer = { _, _, k -> casa.fase(k); if (k > 0) histo?.muda(casa.peca()); if (k == 2) casa.refaz() } }, a.lp(T, W, 0f, 0, 8)); c.nota("À esquerda ficam as sombras, à direita os claros. Dois toques num ponto voltam ele.") }
            4 -> { c.addView(a.linha { listOf("Sombras", "Meios-tons", "Claros").forEachIndexed { k, n -> val i = Peca.RODAS + k * 3; addView(Roda(a, n, p.v[i], p.v[i + 1]).apply { aoMexer = { x, y, z -> if (z == 0) casa.fase(0) else { casa.peca()?.let { it.v[i] = x; it.v[i + 1] = y }; casa.fase(z); histo?.muda(casa.peca()); if (z == 2) casa.refaz() } } }, a.lp(0, W, 1f, if (k == 0) 0 else 8)) } }, a.lp(T, W, 0f, 0, 8)); c.junta(um(Tracos.OPACO, "Luz das sombras", Peca.RODAS + 2), um(Tracos.OPACO, "Luz dos meios-tons", Peca.RODAS + 5), um(Tracos.OPACO, "Luz dos claros", Peca.RODAS + 8)) }
            5 -> c.junta(um(Tracos.MASCARA, "Vinheta", J + Cor.VINHETA), um(Tracos.TAMANHO, "Tamanho", 166), um(Tracos.SUAVE, "Suavidade", 167))
            8 -> c.junta(um(Tracos.EFEITO, "Nitidez", J + Cor.NITIDEZ), um(Tracos.EFEITO, "Claridade", 168))
            10 -> c.junta(a.desliza(Tracos.SOM, "Ruído de filme", (casa.valor(J + Cor.GRAO).coerceIn(0.0, 1.0)) * 2 - 1, { "%.0f".format((it + 1) * 50) }, padrao = -1.0, extra = casa.extra(J + Cor.GRAO, "Ruído de filme")) { v, k -> if (k == 0) casa.fase(0) else { casa.poe(J + Cor.GRAO, (v + 1) / 2); casa.fase(k) } })
            16 -> cadaCor(c, p); 17 -> umaCor(c, p) } }
    private fun fichas(c: LinearLayout, ns: List<String>, at: Int, faz: (Int) -> Unit) = c.addView(a.linha { ns.forEachIndexed { i, n -> addView(a.botao(n, BOTAO, if (i == at) CLARO else FRACO) { faz(i) }.apply { textSize = 13.5f; minHeight = d(42); setPadding(d(3), d(6), d(3), d(6)); if (i == at) background = a.vidro(true) }, a.lp(0, W, 1f, if (i == 0) 0 else 7)) } }, a.lp(T, W, 0f, 0, 8))

    // ---------- cada cor separada ----------
    private fun cadaCor(c: LinearLayout, p: Peca) { val fs = Cor.FAMILIAS; val h = HorizontalScrollView(a).apply { isHorizontalScrollBarEnabled = false }; val vs = ArrayList<View>()
        h.addView(a.linha { fs.forEachIndexed { i, (n, _, k) -> val mexeu = (0..2).any { p.v[Peca.MISTO + i * 3 + it] != 0.0 }; addView(a.coluna(Tinta(a, k, null, i == familia), a.texto(if (mexeu) "•" else " ", 13f, LARANJA2, true).apply { gravity = Gravity.CENTER; includeFontPadding = false }) { setGravity(Gravity.CENTER_HORIZONTAL); contentDescription = "Família $n"; setOnClickListener { familia = i; casa.refaz() }; vs += this }) } }); h.post { h.scrollTo(max(0, (vs.getOrNull(familia)?.left ?: 0) - d(110)), 0) }; c.addView(h, a.lp(T, W, 0f, 0, 8))
        val (n, _, _) = fs[familia]; val i = Peca.MISTO + familia * 3; c.addView(a.texto(n, 16f, CLARO, true), a.lp(T, W, 0f, 6, 2)); c.junta(um(Tracos.COR, "Matiz", i), um(Tracos.FILTRO, "Saturação", i + 1), um(Tracos.OPACO, "Luz", i + 2))
        c.botoes("Tirar esta cor" to { casa.muda { it.v[i + 1] = -1.0 }; casa.refaz() }, (if (casa.pegando) "Toque no vídeo…" else "Achar no vídeo") to { achar() }); c.nota("Mexe só nas partes do vídeo com essa cor. Se uma cor está forte demais, baixe a saturação dela.") }
    private fun achar() { casa.pega({ p -> for (i in Peca.MISTO until Peca.UMA + 11) p.v[i] = 0.0 }) { k -> val z = de(k); if (z[1] < .06) a.avisa("Esse ponto quase não tem cor. Tente outro.") else { var m = 0; var md = 999.0; Cor.FAMILIAS.forEachIndexed { i, f -> var x = abs(f.second - z[0]) % 360; if (x > 180) x = 360 - x; if (x < md) { md = x; m = i } }; familia = m }; casa.refaz() }; casa.refaz() }
    private fun de(k: Int) = Cor.hsl((k shr 16 and 255) / 255.0, (k shr 8 and 255) / 255.0, (k and 255) / 255.0)

    // ---------- uma cor escolhida no vídeo ----------
    private fun umaCor(c: LinearLayout, p: Peca) { val u = Peca.UMA; val on = p.v[u] > .5; if (!on) c.nota("Toque numa cor do vídeo e mude só ela: a camiseta, a parede, o céu."); c.addView(a.linha { if (on) { val q = p.v; addView(Tinta(a, tela(q[u + 1], q[u + 2], q[u + 3]), null, false)) }; addView(a.botao(if (casa.pegando) "Toque no vídeo…" else if (on) "Escolher outra cor" else "Pegar a cor no vídeo", if (on) BOTAO else LARANJA) { casa.pega({ x -> x.v[u] = 0.0 }) { k -> val z = de(k); casa.muda { x -> x.v[u] = 1.0; x.v[u + 1] = z[0]; x.v[u + 2] = z[1]; x.v[u + 3] = z[2] }; casa.refaz() }; casa.refaz() }, a.lp(0, W, 1f, if (on) 6 else 0)) }, a.lp(T, W, 0f, 0, 8))
        if (!on) return; val q = p.v; c.botoes("Tirar a cor" to { casa.muda { it.v[u + 7] = -1.0; it.v[u + 9] = 0.0 }; casa.refaz() }, "Enfraquecer" to { casa.muda { it.v[u + 7] = -.45; it.v[u + 9] = 0.0 }; casa.refaz() }, "Deixar só ela" to { casa.muda { it.v[u + 7] = -1.0; it.v[u + 9] = 1.0 }; casa.refaz() })
        c.junta(um(Tracos.COR, "Trocar a cor", u + 6) { "%+.0f°".format(it * 180).let { s -> if (s == "+0°" || s == "-0°") "0°" else s } }, um(Tracos.FILTRO, "Saturação da cor", u + 7), um(Tracos.OPACO, "Luz da cor", u + 8), um(Tracos.AJUSTE, "Alcance", u + 4), um(Tracos.SUAVE, "Borda suave", u + 5))
        c.junta(a.opcao(Tracos.TROCAR, "Mudar todo o resto", "A cor escolhida fica, o que muda é o que não é ela", q[u + 9] > .5) { casa.muda { it.v[u + 9] = if (it.v[u + 9] > .5) 0.0 else 1.0 }; casa.refaz() }, a.opcao(Tracos.MASCARA, "Ver a área", "O que fica cinza não vai mudar. Não sai no vídeo", q[u + 10] > .5) { casa.peca()?.let { it.v[u + 10] = if (it.v[u + 10] > .5) 0.0 else 1.0 }; casa.fase(1); casa.refaz() })
        c.addView(a.botao("Soltar esta cor") { casa.muda { for (i in u until u + 11) it.v[i] = 0.0 }; casa.refaz() }, a.lp(T, W, 0f, 0, 8)) }
    private fun tela(h: Double, s: Double, l: Double) = Color.HSVToColor(floatArrayOf(h.toFloat(), (if (l <= 0) 0.0 else { val v = l + s * minOf(l, 1 - l); if (v <= 0) 0.0 else 2 * (1 - l / v) }).toFloat().coerceIn(0f, 1f), (l + s * minOf(l, 1 - l)).toFloat().coerceIn(0f, 1f)))

    // ---------- acertos rápidos ----------
    private fun comLut(b: Bitmap): IntArray { val w = 60; val h = max(8, 60 * b.height / b.width); val m = Bitmap.createScaledBitmap(b, w, h, true); val px = IntArray(w * h); m.getPixels(px, 0, w, 0, 0, w, h); val p = casa.peca() ?: return px; if (p.filtro == 0) return px; val x = Peca(0, Tipo.VIDEO); x.filtro = p.filtro; x.fForca = p.fForca; return Histo.passa(px, x) }
    private fun automatico() { val b = casa.quadro(); if (b == null) { a.avisa("O quadro ainda está abrindo. Tente de novo."); return }; val o = Cor.automatico(comLut(b)); if (o.isEmpty()) return; casa.muda { p -> for ((i, x) in o) { p.trilhas = p.trilhas - i; p.v[i] = x } }; parte = 1; casa.refaz(); a.avisa("Acertei luz, contraste e branco. Mexa no que quiser.") }
    private fun branco() { casa.pega({ p -> val e = p.v[Peca.AJ]; for (i in Cor.TUDO) p.v[i] = 0.0; p.v[Peca.AJ] = e }) { k -> val (t, m) = Cor.equilibra((k shr 16 and 255) / 255.0, (k shr 8 and 255) / 255.0, (k and 255) / 255.0); val z = de(k); if (z[2] < .06 || z[2] > .985) a.avisa("Esse ponto está claro ou escuro demais. Toque num branco ou cinza com detalhe.") else { casa.muda { p -> p.v[Peca.AJ + 3] = Math.round(t * 100) / 100.0; p.v[Peca.AJ + 4] = Math.round(m * 100) / 100.0; p.trilhas = p.trilhas - (Peca.AJ + 3) - (Peca.AJ + 4) }; parte = 1 }; casa.refaz() }; a.avisa("Toque numa parte do vídeo que deveria ser branca ou cinza."); casa.refaz() }
    /** ninguém exporta com a área pintada de cinza */
    fun fecha() { casa.peca()?.let { it.v[Peca.UMA + 10] = 0.0 }; histo = null }
    companion object { val NOMES = mapOf(1 to "Luz e cor básica", 2 to "Filme e LUT", 3 to "Curvas", 4 to "Rodas de cor", 5 to "Vinheta", 8 to "Nitidez e claridade", 10 to "Ruído", 16 to "Cada cor separada", 17 to "Uma cor escolhida"); val ICO = mapOf(1 to Tracos.OPACO, 2 to Tracos.FILTRO, 3 to Tracos.GRAFICO, 4 to Tracos.RODAS, 5 to Tracos.MASCARA, 8 to Tracos.EFEITO, 10 to Tracos.SOM, 16 to Tracos.COR, 17 to Tracos.VARINHA) }
}

/** gráfico das luzes do quadro: quanto tem de escuro à esquerda e de claro à direita, em vermelho, verde e azul */
@SuppressLint("ViewConstructor")
class Histo(c: Context) : View(c) { private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG); private var base: IntArray? = null; private var h = Array(3) { FloatArray(64) }; private var estoura = false; private var fecha = false; init { contentDescription = "Gráfico das luzes" }
    fun poe(b: Bitmap?, q: Peca) { if (b == null) return; val w = 54; val a = max(8, 54 * b.height / b.width); val m = Bitmap.createScaledBitmap(b, w, a, true); val px = IntArray(w * a); m.getPixels(px, 0, w, 0, 0, w, a); base = px; muda(q) }
    fun muda(q: Peca?) { val b = base ?: return; if (q == null) return; val o = passa(b, q); val n = Array(3) { FloatArray(64) }; for (k in o) { n[0][(k shr 16 and 255) shr 2]++; n[1][(k shr 8 and 255) shr 2]++; n[2][(k and 255) shr 2]++ }; val t = o.size.toFloat(); estoura = (0..2).any { n[it][63] > t * .06f }; fecha = (0..2).all { n[it][0] > t * .08f }
        h = Array(3) { c -> FloatArray(64) { i -> var s = 0f; var w = 0f; for (d in -2..2) { val j = i + d; if (j in 0..63) { val z = 3f - abs(d); s += n[c][j] * z; w += z } }; s / w / t } }; invalidate() }
    override fun onDraw(cv: Canvas) { val w = width.toFloat(); val a = height.toFloat(); p.style = Paint.Style.FILL; p.color = 0xFF141518.toInt(); cv.drawRoundRect(0f, 0f, w, a, 12 * dp, 12 * dp, p); p.color = 0x18FFFFFF; for (i in 1..3) cv.drawRect(w * i / 4 - dp / 2, 6 * dp, w * i / 4 + dp / 2, a - 6 * dp, p); if (base == null) return
        var pico = .035f; for (c in h) for (i in 2..61) if (c[i] > pico) pico = c[i]; val x0 = 10 * dp; val lg = w - 20 * dp; val y0 = a - 6 * dp; val at = a - 14 * dp;
        for (c in 0..2) { val k = Path(); k.moveTo(x0, y0); for (i in 0..63) k.lineTo(x0 + lg * i / 63, y0 - at * (h[c][i] / pico).coerceAtMost(1f)); k.lineTo(x0 + lg, y0); k.close(); p.color = CORES[c] and 0x99FFFFFF.toInt(); cv.drawPath(k, p); p.style = Paint.Style.STROKE; p.strokeWidth = 1.2f * dp; p.color = CORES[c]; cv.drawPath(k, p); p.style = Paint.Style.FILL }
        if (estoura) { p.color = 0xFFFFD23A.toInt(); cv.drawCircle(w - 8 * dp, 9 * dp, 3 * dp, p) }; if (fecha) { p.color = 0xFF4F8DFF.toInt(); cv.drawCircle(8 * dp, 9 * dp, 3 * dp, p) } }
    companion object { private val CORES = intArrayOf(0xFFE0504A.toInt(), 0xFF3FBF62.toInt(), 0xFF4A7DF0.toInt())
        fun passa(px: IntArray, q: Peca): IntArray { val c = DoubleArray(3); if (Cor.neutra(q)) return px; return IntArray(px.size) { i -> val g = px[i]; c[0] = (g shr 16 and 255) / 255.0; c[1] = (g shr 8 and 255) / 255.0; c[2] = (g and 255) / 255.0; Cor.pinta(c, q); 0xFF000000.toInt() or ((c[0] * 255).toInt() shl 16) or ((c[1] * 255).toInt() shl 8) or (c[2] * 255).toInt() } } } }

object Conta { /** a cor média de um pedacinho da imagem; x e y de 0 a 1 */
    fun media(b: Bitmap, x: Double, y: Double): Int { var r = 0; var g = 0; var z = 0; var n = 0; for (i in -2..2) for (j in -2..2) { val k = b.getPixel(((x * b.width).toInt() + i).coerceIn(0, b.width - 1), ((y * b.height).toInt() + j).coerceIn(0, b.height - 1)); r += k shr 16 and 255; g += k shr 8 and 255; z += k and 255; n++ }; return 0xFF000000.toInt() or (r / n shl 16) or (g / n shl 8) or (z / n) } }
