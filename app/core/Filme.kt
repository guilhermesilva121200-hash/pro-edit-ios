package proedit.core

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** VIDEO, FOTO e COMPOSTO podem estar na faixa principal ou por cima dela; VAZIO só na principal; o resto sempre tem começo próprio.
 *  AJUSTE não tem imagem: muda a cor, o foco e a posição de tudo que está nas linhas de baixo.
 *  COMPOSTO é um projeto dentro do projeto: várias peças que viraram uma só. */
enum class Tipo { VIDEO, FOTO, TEXTO, FIGURA, DESENHO, SOM, VAZIO, COMPOSTO, AJUSTE }

class Pose(val x: Double, val y: Double, val esc: Double, val giro: Double, val opac: Double)

/** Um pedaço da edição manual. Os números ficam numa lista só, o que deixa copiar, salvar e desfazer simples. */
class Peca(val id: Int, val tipo: Tipo) {
    var fonte = ""; var texto = ""; var estilo = ""
    /** tempo de cada palavra (começo, fim), contado do começo da peça; só legenda automática tem */
    var tempos = DoubleArray(0)
    /** pontos de animação: tempo, x, y, escala, giro, opacidade e a curva até o próximo (x1, y1, x2, y2; sem ela vale a suave) */
    var pontos: List<DoubleArray> = emptyList()
    /** qualquer outro número animado: posição dele em v -> pontos de tempo, valor e curva */
    var trilhas: Map<Int, List<DoubleArray>> = emptyMap()
    /** desenho à mão: cor, grossura e os pontos de 0 a 1 */
    var tracos: List<FloatArray> = emptyList()
    val v = PADRAO.clone()
    private class N(val i: Int) { operator fun getValue(p: Peca, k: Any?) = p.v[i]
            operator fun setValue(p: Peca, k: Any?, x: Double) { p.v[i] = x } }
    private class B(val i: Int) { operator fun getValue(p: Peca, k: Any?) = p.v[i] > .5
            operator fun setValue(p: Peca, k: Any?, x: Boolean) { p.v[i] = if (x) 1.0 else 0.0 } }
    private class I(val i: Int) { operator fun getValue(p: Peca, k: Any?) = p.v[i].toLong().toInt()
            operator fun setValue(p: Peca, k: Any?, x: Int) { p.v[i] = x.toDouble() } }
    var ini by N(0)      // onde começa na linha do tempo; na faixa principal quem manda é a ordem
    var de by N(1); var ate by N(2); var vel by N(3); var volume by N(4); var entraSom by N(5); var saiSom by N(6); var fxSom by I(7); var voz by N(8); var tomFixo by B(9)
    var x by N(10); var y by N(11); var esc by N(12); var giro by N(13); var opac by N(14); var espH by B(15); var espV by B(16); var cheio by B(17)
    var cE by N(18); var cC by N(19); var cD by N(20); var cB by N(21)          // corte: quanto sai de cada lado, 0 a 0,45
    var filtro by I(22); var fForca by N(23); var fx by I(24); var fxForca by N(25)
    var fundo by I(26); var fundoCor by I(27); var fundoCor2 by I(28)           // 0 cor, 1 degradê, 2 o próprio vídeo desfocado
    var masc by I(29); var mTam by N(30); var mSuave by N(31); var mInv by B(32); var mX by N(33); var mY by N(34); var mGiro by N(35)
    var mistura by I(36); var chave by B(37); var chaveCor by I(38); var chaveTol by N(39); var chaveSuave by N(40)
    var trans by I(41); var transDur by N(42)                                    // passagem entre este clipe e o anterior
    var anima by I(43); var legenda by B(44); var cor by I(45); var corTexto by I(46); var espLetra by N(47); var mudo by B(48)
    /** qual palavra vai em destaque: 0 o app escolhe, -1 nenhuma, senão a posição dela contando de 1 */
    var forte by I(49)
    /** segunda cor do destaque (0 = cor lisa); linha em que a peça está, contando de 1 para longe da principal; vazio que só segura o fim do vídeo */
    var cor2 by I(Cor.AJUSTES.size + 50); var pista by I(Cor.AJUSTES.size + 51); var cauda by B(Cor.AJUSTES.size + 52)
    /** ângulo do obturador: quanto do movimento borra (0 nada, 180 cinema, 360 o quadro inteiro) */
    var obt by N(OBT)
    /** cor avançada: áreas brancas e pretas, vibração; três rodas (sombras, meios, claros: x, y e luz); quatro curvas (geral, vermelho, verde, azul) de cinco pontos */
    var brancos by N(66); var pretos by N(67); var vibra by N(68)
    /** só da camada de ajuste: desfoque, desfoque numa direção, brilho, cores soltas, lente, mosaico, quadros por segundo; âncora e inclinação do movimento */
    var desf by N(98); var dirC by N(99); var dirA by N(100); var brilho by N(101); var brilhoR by N(102); var aberr by N(103); var lente by N(104); var mosaico by N(105); var postT by N(106); var ancX by N(107); var ancY by N(108); var incl by N(109)
    /** partes da camada de ajuste desligadas, uma por bit; alinhamento do texto; esticada na largura; na beira do movimento aparece o original em vez do espelho; segunda cor da letra */
    var desliga by I(110); var alinha by I(111); var estica by N(112); var beira by B(113); var corTexto2 by I(114)
    /** som separado: de qual clipe ele saiu, se anda preso nele, e quanto está adiantado ou atrasado */
    var par by I(115); var preso by B(116); var desloc by N(117)
    /** só vale na camada logo abaixo; recorte de gente: 0 nada, 1 só a pessoa, 2 só o fundo; quanto a borda do recorte entra ou sai; câmera lenta com quadros calculados */
    var recorta by B(118); var gente by I(119); var gBorda by N(120); var lisa by B(121)
    /** direção do degradê da letra e do destaque, em graus: 90 de cima para baixo, 0 da esquerda para a direita */
    var grau by N(122)
    /** ajustes de imagem, de -1 a 1, na ordem de Cor.AJUSTES */
    fun ajuste(i: Int) = v[AJ + i]
    fun ajusta(i: Int, x: Double) { v[AJ + i] = x }
    val ajustes get() = DoubleArray(Cor.AJUSTES.size) { v[AJ + it] }

    val dur get() = (ate - de) / vel
    val video get() = tipo == Tipo.VIDEO || tipo == Tipo.COMPOSTO; val imagem get() = video || tipo == Tipo.FOTO; val livre get() = tipo == Tipo.FOTO || tipo == Tipo.VAZIO || solta; val solta get() = tipo == Tipo.TEXTO || tipo == Tipo.FIGURA || tipo == Tipo.DESENHO || tipo == Tipo.AJUSTE
    /** tempo da peça -> tempo do arquivo */
    fun noArquivo(u: Double) = de + u * vel

    fun base(u: Double): Pose {
        val p = pontos; if (p.isEmpty()) return Pose(x, y, esc, giro, opac); val k = Curva.valor(p, 5, u); return Pose(k[0], k[1], k[2], k[3], k[4]) }
    /** a peça como ela está em u: números animados no valor da hora e partes desligadas zeradas */
    fun naHora(u: Double): Peca { if (trilhas.isEmpty() && desliga == 0) return this; val r = copia(); for ((i, t) in trilhas) if (i in r.v.indices && t.isNotEmpty()) r.v[i] = Curva.valor(t, 1, u)[0]; for ((b, s) in Ajuste.PARTES.withIndex()) if (desliga shr b and 1 == 1) { for (i in s.quais) r.v[i] = PADRAO[i]; if (b == 0) r.pontos = emptyList() }; return r }
    fun valor(i: Int, u: Double) = trilhas[i]?.takeIf { it.isNotEmpty() }?.let { Curva.valor(it, 1, u)[0] } ?: v[i]
    /** muda um número; se ele está animado, a mudança vira um ponto neste instante */
    fun poe(i: Int, u: Double, x: Double) { val t = trilhas[i]; if (t == null) v[i] = x else trilhas = trilhas + (i to Curva.poe(t, 1, u, doubleArrayOf(x))) }
    /** liga ou desliga a animação de um número (o cronômetro) */
    fun cronometro(i: Int, u: Double) { val t = trilhas[i]; if (t == null) trilhas = trilhas + (i to listOf(doubleArrayOf(u, v[i]))) else { v[i] = valor(i, u); trilhas = trilhas - i } }
    /** todos os instantes que têm ponto, para desenhar na linha do tempo */
    val instantes get() = (pontos.map { it[0] } + trilhas.values.flatMap { t -> t.map { it[0] } }).sorted().fold(mutableListOf<Double>()) { l, t -> if (l.isEmpty() || t - l.last() > .02) l += t; l }
    /** posição já com a animação pronta (surgir, pular, girar…) */
    fun forma(u: Double): Pose {
        val f = base(u); if (anima == 0) return f
        val e = (u / 0.35).coerceIn(0.0, 1.0); val s = ((dur - u) / 0.25).coerceIn(0.0, 1.0); val se = 1 - (1 - e) * (1 - e) * (1 - e); val mola = if (e >= 1) 1.0 else 1 - exp(-6 * e) * cos(9 * e)
        return when (anima) { 1 -> Pose(f.x, f.y, f.esc, f.giro, f.opac * min(se, s)); 2 -> Pose(f.x, f.y, f.esc * max(.01, mola) * (.4 + .6 * s), f.giro, f.opac * min(1.0, s * 2)); 3 -> Pose(f.x, f.y + (1 - se) * .25 + (1 - s) * .15, f.esc, f.giro, f.opac * min(se, s))
            4 -> Pose(f.x - (1 - se) * .6 + (1 - s) * .6, f.y, f.esc, f.giro, f.opac * min(se, s)); 5 -> Pose(f.x, f.y, f.esc * (1 + .07 * sin(u * 7)), f.giro, f.opac); 6 -> Pose(f.x, f.y, f.esc, f.giro + 9 * sin(u * 6), f.opac)
            7 -> Pose(f.x, f.y, f.esc, f.giro + u * 90, f.opac); else -> Pose(f.x, f.y + .015 * sin(u * 3), f.esc, f.giro, f.opac) }
    }
    /** muda a posição; se a peça já tem pontos de animação, a mudança vira um ponto neste instante */
    fun posiciona(u: Double, nx: Double, ny: Double, ne: Double, ng: Double, no: Double) {
        if (pontos.isEmpty()) { x = nx; y = ny; esc = ne; giro = ng; opac = no } else marca(u, doubleArrayOf(u, nx, ny, ne, ng, no)) }
    fun pontoEm(u: Double) = pontos.indexOfFirst { abs(it[0] - u) < 0.05 }
    fun marca(u: Double, p: DoubleArray? = null) { val f = base(u); val n = p ?: doubleArrayOf(u, f.x, f.y, f.esc, f.giro, f.opac); pontos = Curva.poe(pontos, 5, u, n.copyOfRange(1, 6)) }
    fun desmarca(i: Int) { val q = pontos[i]; pontos = pontos.filterIndexed { k, _ -> k != i }; if (pontos.isEmpty()) { x = q[1]; y = q[2]; esc = q[3]; giro = q[4]; opac = q[5] } }

    fun copia(novo: Int = id) = Peca(novo, tipo).also { it.fonte = fonte; it.texto = texto; it.estilo = estilo; it.tempos = tempos.clone(); it.pontos = pontos.map { p -> p.clone() }; it.trilhas = if (trilhas.isEmpty()) trilhas else trilhas.mapValues { (_, t) -> t.map { p -> p.clone() } }; it.tracos = tracos; v.copyInto(it.v) }
    /** a peça como legenda, para os mesmos estilos do modo automático desenharem */
    val palavras: Legenda? get() {
        val ps = texto.split(Regex("\\s+")).filter { it.isNotEmpty() }; if (ps.isEmpty()) return null; val qual = if (forte == 0 || forte > ps.size) (if (ps.size > 1) ps.indices.maxByOrNull { i -> ps[i].count { c -> c.isLetterOrDigit() } * 10 + i }!! else -1) else forte - 1
        val real = tempos.size == ps.size * 2; val passo = min(0.12, dur * 0.5 / ps.size)
        return Legenda(ps.mapIndexed { i, s -> if (real) PalavraLegenda(s, tempos[2 * i], tempos[2 * i + 1], i == qual, i) else PalavraLegenda(s, i * passo, if (i == ps.lastIndex) max(dur, (i + 1) * passo) else (i + 1) * passo, i == qual, i) }) }
    companion object {
        const val AJ = 50; const val OBT = 65; const val RODAS = 69; const val CURVAS = 78; const val MISTO = 130; const val UMA = 154; const val TAM = 176
        val PADRAO = DoubleArray(TAM).also { it[112] = 1.0; it[122] = 90.0; it[2] = 3.0; it[3] = 1.0; it[4] = 1.0; it[9] = 1.0; it[12] = 1.0; it[14] = 1.0; it[23] = 0.0; it[27] = 0xFF000000.toInt().toDouble(); it[28] = 0xFF3A2010.toInt().toDouble(); it[42] = 0.5; it[38] = 0xFF00D83A.toInt().toDouble() }
        /** cada tipo só salva o que mudou */
        fun ler(l: String): Peca { val p = l.split('\t'); val r = Peca(p[0].toInt(), Tipo.valueOf(p[1])); r.fonte = solta(p[2]); r.texto = solta(p[3]); r.estilo = p[4]
            p[5].split(' ').forEach { if (it.isNotEmpty()) { val (a, b) = it.split('='); if (a.toInt() < r.v.size) r.v[a.toInt()] = b.toDouble() } }
            r.tempos = nums(p[6]); r.pontos = p[7].split(';').filter { it.isNotEmpty() }.map(::nums); r.tracos = p[8].split(';').filter { it.isNotEmpty() }.map { s -> nums(s).let { q -> FloatArray(q.size) { i -> q[i].toFloat() } } }; if (p.size > 9 && p[9].isNotEmpty()) r.trilhas = p[9].split('|').associate { t -> t.substringBefore(':').toInt() to t.substringAfter(':').split(';').map(::nums) }; return r }
        private fun nums(s: String) = s.split(' ').filter { it.isNotEmpty() }.let { q -> DoubleArray(q.size) { q[it].toDouble() } }
        fun solta(s: String) = s.replace("\\n", "\n").replace("\\t", "\t").replace("\\b", "\\")
        fun prende(s: String) = s.replace("\\", "\\b").replace("\n", "\\n").replace("\t", "\\t").replace("\r", "")
    }
    fun salvar() = listOf(id, tipo, prende(fonte), prende(texto), estilo, v.indices.filter { v[it] != PADRAO[it] && it != UMA + 10 }.joinToString(" ") { "$it=${v[it]}" }, tempos.joinToString(" "), pontos.joinToString(";") { it.joinToString(" ") }, tracos.joinToString(";") { it.joinToString(" ") }, trilhas.entries.joinToString("|") { (i, t) -> "$i:" + t.joinToString(";") { it.joinToString(" ") } }).joinToString("\t")
}

class Meio(val fonte: String, val w: Int, val h: Int, val dur: Double, val fps: Int, val som: Boolean)

/** O projeto da edição manual. Não conhece Android. raiz = o projeto de fora, quando este é o miolo de um clipe composto. */
class Filme(private val raiz: Filme? = null) {
    var nome = "Sem título"; var formato = 0          // 0 = igual ao primeiro vídeo
    val principal = mutableListOf<Peca>(); val camadas = mutableListOf<Peca>(); val meios: LinkedHashMap<String, Meio> = raiz?.meios ?: LinkedHashMap(); private var prox = 1
    /** os clipes compostos do projeto inteiro, pelo nome que as peças usam em "fonte" */
    val compostos: LinkedHashMap<String, Filme> = raiz?.compostos ?: LinkedHashMap(); private var tw = 0; private var th = 0
    /** ajuste, filtro e força que valem para o vídeo inteiro */
    var geral = Peca(0, Tipo.VIDEO)
    private fun novoId(): Int = raiz?.novoId() ?: prox++
    fun nova(t: Tipo) = Peca(novoId(), t)
    fun acha(id: Int) = principal.firstOrNull { it.id == id } ?: camadas.firstOrNull { it.id == id }
    fun ehPrincipal(id: Int) = principal.any { it.id == id }
    val total get() = principal.sumOf { it.dur }
    fun inicio(p: Peca): Double { var t = 0.0; for (q in principal) { if (q.id == p.id) return t; t += q.dur }; return p.ini }
    fun fim(p: Peca) = inicio(p) + p.dur
    /** qual clipe está na tela em t */
    fun em(t: Double): Int { var b = 0.0; for (i in principal.indices) { b += principal[i].dur; if (t < b - 1e-9) return i }; return principal.lastIndex }

    val tela: Pair<Int, Int> get() { if (tw > 0) return tw to th; val f = FORMATOS.getOrNull(formato)?.second; if (f != null && f.first > 0) return f
        val m = principal.firstNotNullOfOrNull { meios[it.fonte] } ?: camadas.firstNotNullOfOrNull { if (it.imagem) meios[it.fonte] else null } ?: return 1080 to 1920; if (m.w <= 0 || m.h <= 0) return 1080 to 1920
        val e = 1080.0 / min(m.w, m.h); val w = (m.w * e).toInt(); val h = (m.h * e).toInt(); val lim = 1920.0 / max(w, h); return if (lim < 1) par(w * lim) to par(h * lim) else par(w.toDouble()) to par(h.toDouble()) }
    private fun par(x: Double) = (x / 2).toInt() * 2

    // ---------- o tempo anda junto: o que vem depois acompanha ----------
    /** abre espaço de d segundos no ponto p para tudo que vem depois */
    private fun abre(p: Double, d: Double) { for (c in camadas) if (c.ini >= p - 1e-6) c.ini += d }
    /** tira o pedaço a..b: legenda que estava ali some, o resto encosta */
    private fun fecha(a: Double, b: Double) { if (b - a < 1e-9) return
        camadas.removeAll { it.legenda && it.ini >= a - 1e-6 && it.ini + it.dur / 2 < b }
        for (c in camadas) if (c.ini >= b - 1e-6) c.ini -= b - a else if (c.ini > a) c.ini = a }
    private fun muda(p: Peca, faz: () -> Unit) { val a = fim(p); faz(); val b = fim(p); if (b > a) abre(a, b - a) else fecha(b, a) }

    fun insere(i0: Int, p: Peca) { val i = if (i0 >= principal.size && principal.lastOrNull()?.cauda == true) principal.lastIndex else i0; val t = if (i >= principal.size) total else inicio(principal[i]); if (i < principal.size) abre(t, p.dur); principal.add(i.coerceIn(0, principal.size), p) }
    fun exclui(id: Int) { acha(id)?.let { camadas.removeAll(presos(it)) }; val p = principal.firstOrNull { it.id == id }; if (p == null) { camadas.removeAll { it.id == id }; return }; val a = inicio(p); val b = a + p.dur; principal.remove(p); fecha(a, b); principal.firstOrNull()?.trans = 0 }
    /** divide no instante t da linha do tempo; devolve o pedaço da direita */
    fun divide(id: Int, t: Double): Peca? {
        val p = acha(id) ?: return null; val u = t - inicio(p); if (u < 0.08 || p.dur - u < 0.08) return null
        val d = p.copia(novoId()); val meio = p.noArquivo(u); d.ini = p.ini + u; if (p.livre) { val total = p.dur; p.ate = p.de + u; d.de = 0.0; d.ate = total - u } else { p.ate = meio; d.de = meio }
        d.trans = 0; d.entraSom = 0.0; p.saiSom = 0.0
        if (p.pontos.isNotEmpty()) Curva.divide(p.pontos, 5, u).let { p.pontos = it.first; d.pontos = it.second }
        if (p.trilhas.isNotEmpty()) { val t = p.trilhas.mapValues { Curva.divide(it.value, 1, u) }; p.trilhas = t.mapValues { it.value.first }; d.trilhas = t.mapValues { it.value.second } }
        if (p.tempos.isNotEmpty()) { val ps = p.texto.split(Regex("\\s+")).filter { it.isNotEmpty() }; val tt = p.tempos; val n = min(ps.size, tt.size / 2); val k = (0 until n).count { (tt[2 * it] + tt[2 * it + 1]) / 2 < u }.coerceIn(1, max(1, n - 1)); if (n >= 2) { val fo = p.forte; if (fo > 0) { p.forte = if (fo <= k) fo else -1; d.forte = if (fo > k) fo - k else -1 }; p.texto = ps.take(k).joinToString(" "); d.texto = ps.drop(k).joinToString(" "); p.tempos = tt.copyOfRange(0, 2 * k); d.tempos = DoubleArray(2 * (n - k)) { max(0.0, tt[2 * k + it] - u) } } }
        if (ehPrincipal(id)) principal.add(principal.indexOf(p) + 1, d) else camadas.add(camadas.indexOf(p) + 1, d)
        for (s in presos(p)) { if (s.ini >= t - .08) s.par = d.id else if (s.ini + s.dur > t + .08) divide(s.id, t)?.let { it.par = d.id } }
        return d }
    /** puxa uma ponta. lado 0 = começo, 1 = fim; t = novo instante da ponta na linha do tempo */
    fun apara(id: Int, lado: Int, t: Double) { val q = acha(id) ?: return; val l = presos(q); val d0 = q.de; val a0 = q.ate; aparaSo(id, lado, t); val m = meios[q.fonte]?.dur ?: 1e9
        for (s in l) { if (lado == 0) s.de = (s.de + q.de - d0).coerceIn(0.0, s.ate - .1) else s.ate = (s.ate + q.ate - a0).coerceIn(s.de + .1, max(s.de + .1, m)) }; if (l.isNotEmpty()) segue() }
    private fun aparaSo(id: Int, lado: Int, t: Double) {
        val p = acha(id) ?: return; val a = inicio(p); val max = meios[p.fonte]?.dur ?: 1e9; val livre = p.livre
        if (lado == 1) { var n = p.de + max(0.1, t - a) * p.vel; if (!livre) n = min(n, max); if (ehPrincipal(id)) muda(p) { p.ate = n } else p.ate = n; return }
        var d = min(t - a, p.dur - 0.1)
        if (livre) { if (ehPrincipal(id)) muda(p) { p.ate = p.de + p.dur - d } else { if (p.ini + d < 0) d = -p.ini; p.ini += d; p.ate -= d; if (p.tempos.isNotEmpty()) p.tempos = DoubleArray(p.tempos.size) { max(0.0, p.tempos[it] - d) } }; andaPontos(p, d); return }
        d = max(d, -p.de / p.vel); if (!ehPrincipal(id)) d = max(d, -p.ini)
        if (ehPrincipal(id)) { if (d > 0) { p.de += d * p.vel; fecha(a, a + d) } else { p.de += d * p.vel; abre(a + 1e-5, -d) } } else { p.de += d * p.vel; p.ini += d }
        andaPontos(p, d) }
    private fun andaPontos(p: Peca, d: Double) = tempoDosPontos(p) { it - d }
    private fun tempoDosPontos(p: Peca, faz: (Double) -> Double) { fun m(l: List<DoubleArray>) = l.map { q -> q.clone().also { it[0] = faz(it[0]) } }
        if (p.pontos.isNotEmpty()) p.pontos = m(p.pontos); if (p.trilhas.isNotEmpty()) p.trilhas = p.trilhas.mapValues { m(it.value) } }
    fun velocidade(id: Int, nova: Double) { val p = acha(id) ?: return; val k = p.vel / nova; if (abs(k - 1) < 1e-9) return; for (s in presos(p)) { s.vel = nova; s.desloc *= k }; val a = inicio(p); val velho = p.dur; tempoDosPontos(p) { it * k }
        if (!ehPrincipal(id)) { p.vel = nova; return }
        for (c in camadas) if (c.ini >= a + velho - 1e-6) c.ini += velho * k - velho else if (c.ini > a) { c.ini = a + (c.ini - a) * k; if (c.legenda) { c.ate = c.de + (c.ate - c.de) * k; c.tempos = DoubleArray(c.tempos.size) { c.tempos[it] * k } } }
        p.vel = nova }
    /** leva o clipe para outra posição; legendas, textos e figuras que estão em cima dele vão junto */
    fun leva(de: Int, para: Int) { if (de !in principal.indices || para !in principal.indices || de == para) return
        val donos = camadas.filter { it.tipo != Tipo.SOM && it.ini < total }.map { c -> val p = principal[em(c.ini + 1e-6)]; Triple(c, p, c.ini - inicio(p)) }
        val p = principal.removeAt(de); principal.add(para, p); principal[0].trans = 0; for ((c, q, u) in donos) c.ini = inicio(q) + u }
    fun duplica(id: Int): Peca? { val p = acha(id) ?: return null; val n = p.copia(novoId()); n.trans = 0; if (ehPrincipal(id)) insere(principal.indexOf(p) + 1, n) else { n.ini = p.ini + p.dur; camadas += n }; for (s in presos(p)) camadas += s.copia(novoId()).apply { par = n.id; pista = 0 }; return n }
    fun cola(p: Peca, t: Double, naPrincipal: Boolean): Peca { val n = p.copia(novoId()); n.trans = 0; if (naPrincipal) insere(if (principal.isEmpty()) 0 else em(t) + 1, n) else { n.ini = t; n.legenda = false; camadas += n }; return n }
    /** troca um clipe pelos trechos que ficaram (tempos do arquivo) */
    fun fatia(id: Int, tr: List<Trecho>) { val p = principal.firstOrNull { it.id == id } ?: return; if (tr.isEmpty()) return; presos(p).let { if (it.isNotEmpty()) { camadas.removeAll(it); p.mudo = false } }; var a = p.de; val i = principal.indexOf(p); val base = inicio(p)
        // de trás para a frente, para o que já foi tirado não mudar a conta do resto
        val buracos = mutableListOf<Trecho>(); for (t in tr) { if (t.ini - a > 0.02) buracos += Trecho(a, t.ini); a = t.fim }; if (p.ate - a > 0.02) buracos += Trecho(a, p.ate)
        for (b in buracos.reversed()) fecha(base + (b.ini - p.de) / p.vel, base + (b.fim - p.de) / p.vel)
        val novos = tr.mapIndexed { k, t -> val q = if (k == 0) p.copia() else p.copia(novoId()); q.de = max(p.de, t.ini); q.ate = min(p.ate, t.fim); if (k > 0) { q.trans = 0; q.entraSom = 0.0 }; if (k < tr.lastIndex) q.saiSom = 0.0; q.pontos = emptyList(); if (q.trilhas.isNotEmpty()) { val z = p.naHora((q.de - p.de) / p.vel); for (i in q.trilhas.keys) q.v[i] = z.v[i]; q.trilhas = emptyMap() }; q }
        if (p.pontos.isNotEmpty()) for (q in novos) { val f = p.base((q.de - p.de) / p.vel); q.x = f.x; q.y = f.y; q.esc = f.esc; q.giro = f.giro; q.opac = f.opac }
        principal.removeAt(i); principal.addAll(i, novos) }

    // ---------- linhas ----------
    private fun grupo(som: Boolean) = camadas.filter { (it.tipo == Tipo.SOM) == som }
    private fun cruza(a: Peca, b: Peca) = a !== b && a.ini < b.ini + b.dur - 1e-3 && b.ini < a.ini + a.dur - 1e-3
    val linhasDeCima get() = grupo(false).maxOfOrNull { it.pista } ?: 0; val linhasDeSom get() = grupo(true).maxOfOrNull { it.pista } ?: 0
    /** dá linha para quem é novo, separa quem se cruzou e tira linha vazia. Legenda automática tem uma linha só dela. */
    // legenda automática fica sempre na linha mais alta: take nenhum tapa a fala
    /** onde uma camada presa se apoia: a linha mais alta, abaixo dela, que tenha alguma peça solta no mesmo tempo. 0 = o vídeo principal. Camada de ajuste não tem imagem própria, então não serve de apoio */
    fun apoio(p: Peca): Int = camadas.filter { it.tipo != Tipo.SOM && it.tipo != Tipo.AJUSTE && !it.recorta && it.pista < p.pista && it.ini < p.ini + p.dur - 1e-3 && it.ini + it.dur > p.ini + 1e-3 }.maxOfOrNull { it.pista } ?: 0
    fun arrumaPistas() { for (som in listOf(false, true)) { val g = grupo(som)
        for (p in g) if (p.pista <= 0) { if (p.legenda) { p.pista = g.firstOrNull { it.legenda && it.pista > 0 }?.pista ?: ((g.maxOfOrNull { it.pista } ?: 0) + 1) } else { var k = (g.filter { it.pista > 0 && cruza(p, it) }.maxOfOrNull { it.pista } ?: 0) + 1; while (g.any { it.pista == k && (it.legenda || cruza(p, it)) }) k++; p.pista = k } }
        val linhas = g.groupBy { it.pista }.toSortedMap(); var sobe = 0; for ((k, ps) in linhas) { for (p in ps) p.pista = k + sobe; val fim = mutableListOf(-1.0); for (p in ps.sortedBy { it.ini }) { var q = fim.indexOfFirst { it <= p.ini + 1e-3 }; if (q < 0) { fim += 0.0; q = fim.lastIndex }; fim[q] = p.ini + p.dur; p.pista += q }; sobe += fim.size - 1 }
        val usadas = g.map { it.pista }.distinct().sortedWith(compareBy({ k -> g.any { it.pista == k && it.legenda } }, { it })); for (p in g) p.pista = usadas.indexOf(p.pista) + 1 } }
    /** a faixa principal vai até o fim do último vídeo ou foto de cima: o que falta vira vazio, e some quando não precisa mais */
    fun completa() { principal.dropLast(1).forEach { it.cauda = false }; val c = principal.lastOrNull()?.takeIf { it.cauda }; val base = total - (c?.dur ?: 0.0); val falta = (camadas.filter { it.imagem }.maxOfOrNull { it.ini + it.dur } ?: 0.0) - base
        if (falta > .02) { if (c != null) { if (abs(c.dur - falta) > 1e-6) { c.vel = 1.0; c.de = 0.0; c.ate = falta } } else principal += nova(Tipo.VAZIO).apply { cauda = true; ate = falta } } else if (c != null) principal.remove(c); principal.firstOrNull()?.trans = 0 }
    /** deixa tudo em ordem depois de qualquer mudança */
    fun arruma() { completa(); segue(); arrumaPistas() }

    // ---------- som vinculado ----------
    fun sonsDe(p: Peca) = camadas.filter { it.tipo == Tipo.SOM && it.par == p.id && it.fonte == p.fonte }
    private fun presos(p: Peca) = sonsDe(p).filter { it.preso }
    /** onde o som fica quando está certinho com a imagem */
    private fun certo(p: Peca, s: Peca) = inicio(p) + (s.de - p.de) / p.vel
    /** o som preso vai para onde o clipe foi */
    private fun segue() { for (s in camadas) if (s.preso) { val p = acha(s.par); if (p == null || p.fonte != s.fonte) { s.preso = false; continue }; var t = certo(p, s) + s.desloc; if (t < 0) { val d = -t; if (s.dur - d > .1) s.de += d * s.vel; t = 0.0 }; s.ini = t } }
    /** o clipe tem som próprio, ainda junto da imagem? */
    fun somJunto(p: Peca) = p.video && !p.mudo && meios[p.fonte]?.som != false
    fun solto(p: Peca) = sonsDe(p).any { !it.preso }
    /** tira o som de dentro do clipe e põe numa linha livre */
    fun desvincula(p: Peca) { sonsDe(p).forEach { it.preso = false }; if (!somJunto(p)) return; camadas += nova(Tipo.SOM).apply { fonte = p.fonte; texto = "Som do clipe"; ini = inicio(p); de = p.de; ate = p.ate; vel = p.vel; volume = p.volume; voz = p.voz; fxSom = p.fxSom; tomFixo = p.tomFixo; entraSom = p.entraSom; saiSom = p.saiSom; par = p.id }; p.mudo = true }
    /** prende de novo. Som que não saiu do lugar volta para dentro do clipe; o que foi mexido fica como está e passa a andar junto */
    fun vincula(p: Peca) { val l = sonsDe(p); if (l.isEmpty()) return; val s = l[0]
        if (l.size == 1 && !s.mudo && abs(s.ini - certo(p, s)) < .03 && abs(s.de - p.de) < .03 && abs(s.ate - p.ate) < .03 && abs(s.vel - p.vel) < 1e-6) { p.mudo = false; p.volume = s.volume; p.voz = s.voz; p.fxSom = s.fxSom; p.tomFixo = s.tomFixo; p.entraSom = s.entraSom; p.saiSom = s.saiSom; camadas.remove(s) } else for (x in l) { x.preso = true; x.desloc = x.ini - certo(p, x) } }
    /** põe as peças movidas numa linha sem atropelar quem já estava lá: se cruzar, nasce uma linha nova logo acima */
    private fun encaixa(ps: List<Peca>, nova: Int) { for (som in listOf(false, true)) { val m = ps.filter { (it.tipo == Tipo.SOM) == som }; if (m.isEmpty()) continue; val outros = grupo(som).filter { it !in m }
        if (nova > 0) for (o in outros) if (o.pista >= nova) o.pista++
        for (k in m.map { it.pista }.distinct().sortedDescending()) { val aqui = m.filter { it.pista == k }; if (aqui.any { a -> outros.any { it.pista == k && (cruza(a, it) || it.legenda != a.legenda) } }) { for (o in outros) if (o.pista > k) o.pista++; for (a in m) if (a.pista >= k) a.pista++ } } } }
    /** leva camadas para outro instante e outra linha. pista = linha da âncora; nova = criar uma linha ali em vez de usar a que existe */
    fun move(ids: Set<Int>, ancora: Int, t: Double, pista: Int, nova: Boolean) { val ps = camadas.filter { it.id in ids }; val q = ps.firstOrNull { it.id == ancora } ?: return; val dt = max(t - q.ini, -ps.minOf { it.ini }); val dp = max(1, pista) - q.pista; val som = q.tipo == Tipo.SOM
        val nv = if (nova) max(1, pista) else 0; for (p in ps) { p.ini += dt; if ((p.tipo == Tipo.SOM) == som) p.pista = max(1, p.pista + dp) }; encaixa(ps, nv); arruma() }
    /** tira clipes da faixa principal e põe por cima dela. A principal encosta; as legendas do clipe vão com ele. */
    fun levanta(ids: Set<Int>, ancora: Int, t: Double, pista: Int, nova: Boolean) { val ps = principal.filter { it.id in ids && it.tipo != Tipo.VAZIO }; val q = ps.firstOrNull { it.id == ancora } ?: ps.firstOrNull() ?: return; val velhos = ps.associateWith { inicio(it) }; val dt = max(t - velhos[q]!!, -velhos.values.min())
        val dentro = ps.associateWith { p -> camadas.filter { it.legenda && it.ini >= velhos[p]!! - 1e-6 && it.ini < velhos[p]!! + p.dur - 1e-6 }.map { it to it.ini - velhos[p]!! } }; val sobra = principal.any { it.id !in ids && it.tipo != Tipo.VAZIO }
        for (p in ps) { val a = inicio(p); val i = principal.indexOf(p); if (sobra) { principal.removeAt(i); val meus = dentro[p]!!.map { it.first }; for (c in camadas) if (c !in meus) { if (c.ini >= a + p.dur - 1e-6) c.ini -= p.dur } } else { principal[i] = nova(Tipo.VAZIO).apply { ate = p.dur } } }
        for (p in ps) { p.ini = velhos[p]!! + dt; p.trans = 0; p.fundo = 0; p.pista = max(1, pista); for ((c, u) in dentro[p]!!) c.ini = p.ini + u; camadas += p }; encaixa(ps, if (nova) max(1, pista) else 0); arruma() }
    /** põe camadas de imagem na faixa principal, a partir da posição i */
    fun desce(ids: Set<Int>, i: Int) { val ps = camadas.filter { it.id in ids && it.imagem }.sortedBy { it.ini }; camadas.removeAll(ps); var k = min(i, principal.size); for (p in ps) { p.trans = 0; p.mistura = 0; p.anima = 0; p.pista = 0; if (principal.size == 1 && principal[0].tipo == Tipo.VAZIO && principal[0].cauda) k = 0; insere(k++, p) }; tiraVazio(); arruma() }
    private fun tiraVazio() { if (principal.any { it.tipo != Tipo.VAZIO }) principal.removeAll { it.cauda } }
    /** leva um grupo de clipes para antes do clipe que hoje está na posição i */
    fun reordena(ids: Set<Int>, i: Int) { val donos = camadas.filter { it.tipo != Tipo.SOM && it.ini < total }.map { c -> val p = principal[em(c.ini + 1e-6)]; Triple(c, p, c.ini - inicio(p)) }; val m = principal.filter { it.id in ids }; val antes = principal.take(i).count { it.id !in ids }; val r = principal.filter { it.id !in ids }; if (m.isEmpty()) return
        principal.clear(); principal += r.take(antes) + m + r.drop(antes); principal[0].trans = 0; for ((c, q, u) in donos) c.ini = inicio(q) + u; arruma() }

    // ---------- clipe composto ----------
    fun miolo(p: Peca): Filme? = if (p.fonte.startsWith("comp:")) compostos[p.fonte] else null
    /** junta as peças escolhidas numa só. Clipes da principal: o que estiver no meio deles vai junto. */
    fun aninha(ids0: Set<Int>): Peca? { val ids = ids0 + ids0.mapNotNull { acha(it) }.flatMap { presos(it) }.map { it.id }
        val pri = principal.indices.filter { principal[it].id in ids && !principal[it].cauda }; val cam = camadas.filter { it.id in ids }; if (pri.isEmpty() && cam.isEmpty()) return null
        val (w, h) = tela; val sub = Filme(raiz ?: this); sub.tw = w; sub.th = h; val nome = "comp:${novoId()}"; val n = compostos.size + 1; val c: Peca
        fun meio() { meios[nome] = Meio(nome, w, h, sub.total, (sub.principal + sub.camadas).maxOfOrNull { if (it.imagem) meios[it.fonte]?.fps ?: 0 else 0 }?.takeIf { it > 0 } ?: 30, true) }
        if (pri.isNotEmpty()) { var lo = pri.first(); var hi = pri.last(); val vis = cam.filter { it.tipo != Tipo.SOM }
            // nada é cortado: se uma camada escolhida passa da ponta, os clipes que estão embaixo dela entram junto
            vis.minOfOrNull { it.ini }?.let { while (lo > 0 && inicio(principal[lo]) > it + 1e-3) lo-- }; vis.maxOfOrNull { it.ini + it.dur }?.let { while (hi < principal.lastIndex && fim(principal[hi]) < it - 1e-3) hi++ }
            val a = inicio(principal[lo]); val b = fim(principal[hi]); val ultimo = hi == principal.lastIndex
            // som que passa do trecho fica inteiro do lado de fora
            val dentro = vis + cam.filter { it.tipo == Tipo.SOM && (it.preso || it.ini >= a - 1e-3 && (ultimo || it.ini + it.dur <= b + .05)) }
            val meus = principal.slice(lo..hi); c = nova(Tipo.COMPOSTO); c.trans = meus[0].trans; c.transDur = meus[0].transDur; sub.principal += meus.filter { !it.cauda }; sub.principal[0].trans = 0; camadas.removeAll(dentro); for (p in dentro) { p.ini = max(0.0, p.ini - a); sub.camadas += p }; principal.removeAll(meus); principal.add(lo, c)
        } else { val a = cam.minOf { it.ini }; val b = cam.maxOf { it.ini + it.dur }; val vis = cam.filter { it.tipo != Tipo.SOM }; c = nova(if (vis.isEmpty()) Tipo.SOM else Tipo.COMPOSTO); c.ini = a; c.pista = (vis.ifEmpty { cam }).minOf { it.pista }; sub.principal += nova(Tipo.VAZIO).apply { ate = b - a }; camadas.removeAll(cam); for (p in cam) { p.ini -= a; sub.camadas += p }; camadas += c }
        sub.arruma(); compostos[nome] = sub; meio(); c.fonte = nome; c.texto = "Composto $n"; c.de = 0.0; c.ate = sub.total; arruma(); return c }
    /** devolve as peças de um composto para fora. Só com a velocidade normal. */
    fun desaninha(id: Int): Set<Int>? { val c = acha(id) ?: return null; val sub = miolo(c) ?: return null; if (abs(c.vel - 1) > 1e-6) return null; val g = Filme(raiz ?: this); val novos = HashMap<Int, Int>(); fun cp(x: Peca) = x.copia(novoId()).also { novos[x.id] = it.id }
        g.principal += sub.principal.map { cp(it) }; g.camadas += sub.camadas.sortedBy { it.pista }.map { cp(it) }; for (x in g.camadas) novos[x.par]?.let { x.par = it }; g.recorta(c.de, c.ate); g.principal.removeAll { it.cauda }
        val t = inicio(c); val cs = g.camadas.toList(); if (ehPrincipal(id) && g.principal.isNotEmpty()) { val i = principal.indexOf(c); g.principal[0].trans = c.trans; g.principal[0].transDur = c.transDur; val d = c.dur - g.total; principal.removeAt(i); principal.addAll(i, g.principal); if (d > 1e-3) fecha(t + g.total, t + g.total + d) } else { camadas.remove(c); for (p in g.principal) if (p.tipo != Tipo.VAZIO) { p.ini = t + g.inicio(p); p.trans = 0; p.pista = 0; camadas += p; arrumaPistas() } }
        for (p in cs) { p.ini += t; p.pista = 0; camadas += p; arrumaPistas() }; arruma(); return (g.principal.filter { it.tipo != Tipo.VAZIO } + cs).map { it.id }.toSet() }
    /** fica só com o pedaço a..b */
    private fun recorta(a: Double, b: Double) { fun corta(t: Double) { principal.getOrNull(em(t))?.let { divide(it.id, t) }; for (c in camadas.toList()) divide(c.id, t) }
        if (a > .01) { corta(a); val fora = principal.filter { fim(it) <= a + .081 }; principal.removeAll(fora); camadas.removeAll { it.ini + it.dur <= a + 1e-3 }; for (c in camadas) c.ini = max(0.0, c.ini - a) }
        val z = b - a; if (total > z + .01) { corta(z); val fora = principal.filter { inicio(it) >= z - .081 }; principal.removeAll(fora); camadas.removeAll { it.ini >= z - 1e-3 } } }
    /** o miolo de um composto mudou de tamanho: as peças que usam ele acompanham, de dentro para fora */
    fun acertaCompostos() { val dono = raiz ?: this; val vistos = HashSet<String>(); val todos = listOf(dono) + compostos.values
        fun visita(f: Filme) { for (p in f.principal + f.camadas) { val s = miolo(p) ?: continue; if (!vistos.add(p.fonte)) continue; visita(s); s.arruma(); val m = meios[p.fonte] ?: continue; val n = max(.1, s.total); if (abs(m.dur - n) < 1e-6) continue; meios[p.fonte] = Meio(m.fonte, m.w, m.h, n, m.fps, m.som)
            for (g in todos) for (q in (g.principal + g.camadas).filter { it.fonte == p.fonte }) { val z = if (abs(q.ate - m.dur) < 1e-3) n else min(q.ate, n); val faz = { q.ate = z; if (q.de > z - .1) q.de = 0.0 }; if (g.ehPrincipal(q.id)) g.muda(q, faz) else faz() } } }
        visita(dono); dono.arruma() }
    private fun usados(): Set<String> { val r = LinkedHashSet<String>(); fun v(f: Filme) { for (p in f.principal + f.camadas) if (p.fonte.startsWith("comp:") && r.add(p.fonte)) compostos[p.fonte]?.let { v(it) } }; v(raiz ?: this); return r }
    /** o vídeo ou foto que aparece numa peça naquele instante, entrando nos compostos: serve para as fotinhos da linha do tempo */
    fun rosto(p: Peca, s: Double): Pair<Peca, Double>? { val f = miolo(p) ?: return if (p.tipo == Tipo.VAZIO) null else p to s; val t = s.coerceIn(0.0, max(0.0, f.total - 1e-3)); val q = f.principal.getOrNull(f.em(t)); val o = if (q != null && q.tipo != Tipo.VAZIO) q else f.camadas.filter { it.imagem }.let { l -> l.firstOrNull { t >= it.ini && t < it.ini + it.dur } ?: l.firstOrNull() } ?: return null; return f.rosto(o, o.noArquivo((t - f.inicio(o)).coerceIn(0.0, o.dur))) }

    // ---------- transição ----------
    /** i = clipe que entra; s = 0 a 1; ua e ub = tempo dentro do clipe que sai e do que entra (passam das pontas: usam a sobra do arquivo) */
    class Troca(val i: Int, val s: Double, val ua: Double, val ub: Double)
    fun duraTroca(i: Int): Double { val a = principal.getOrNull(i - 1) ?: return 0.0; val b = principal[i]; return if (b.trans <= 0) 0.0 else min(b.transDur, min(a.dur, b.dur) * .9) }
    /** a transição fica centrada no corte, metade para cada lado */
    fun troca(t: Double): Troca? { var c = 0.0; for (i in 1 until principal.size) { c += principal[i - 1].dur; val d = duraTroca(i); if (d > 0 && abs(t - c) < d / 2) return Troca(i, (t - c) / d + .5, principal[i - 1].dur + t - c, t - c); if (c > t + 6) break }; return null }

    // ---------- guardar ----------
    fun salvar(): String = buildString { append("proedit manual 1\nn ").append(nome.replace('\n', ' ')).append("\nd $total 0\nv ").append(rostos()).append('\n')
        for (m in meios.values) append("g ${m.w} ${m.h} ${m.dur} ${m.fps} ${if (m.som) 1 else 0} ${m.fonte}\n"); append(estado()) }
    private fun rostos() = principal.firstNotNullOfOrNull { p -> rosto(p, p.de)?.first?.fonte } ?: camadas.firstOrNull { it.imagem }?.let { rosto(it, it.de)?.first?.fonte } ?: ""
    private fun meuMiolo(): String = buildString { append("f $formato $prox $tw $th\nz ").append(geral.salvar()).append('\n'); for (p in principal) append("P ").append(p.salvar()).append('\n'); for (p in camadas) append("C ").append(p.salvar()).append('\n') }
    /** só o que está nesta altura, sem abrir os compostos */
    fun daqui() = meuMiolo()
    fun estado(): String = buildString { append(meuMiolo()); for (k in usados()) compostos[k]?.let { append("K ").append(k).append('\t').append(Peca.prende(it.meuMiolo())).append('\n') } }
    fun voltar(e: String) { principal.clear(); camadas.clear(); e.lines().forEach(::linha) }
    private fun copiaMiolo(n: Filme) { n.nome = nome; n.formato = formato; n.tw = tw; n.th = th; n.geral = geral.copia(); n.principal += principal.map { it.copia() }; n.camadas += camadas.map { it.copia() }; n.prox = prox }
    fun copia() = Filme().also { n -> n.meios.putAll(meios); for ((k, v) in compostos) n.compostos[k] = Filme(n).also { v.copiaMiolo(it) }; copiaMiolo(n) }
    private fun linha(l: String) { if (l.length < 2) return; val r = l.substring(2)
        when (l[0]) { 'n' -> nome = r; 'f' -> r.split(' ').let { formato = it[0].toInt(); prox = max(prox, it[1].toInt()); if (it.size > 3) { tw = it[2].toInt(); th = it[3].toInt() } }; 'z' -> geral = Peca.ler(r); 'P' -> principal += Peca.ler(r); 'C' -> camadas += Peca.ler(r)
            'K' -> { val k = r.substringBefore('\t'); compostos.getOrPut(k) { Filme(raiz ?: this) }.voltar(Peca.solta(r.substringAfter('\t'))) }
            'g' -> r.split(' ', limit = 6).let { meios[it[5]] = Meio(it[5], it[0].toInt(), it[1].toInt(), it[2].toDouble(), it[3].toInt(), it[4] == "1") } } }
    companion object {
        val FORMATOS = listOf("Original" to (0 to 0), "9:16" to (1080 to 1920), "4:5" to (1080 to 1350), "1:1" to (1080 to 1080), "16:9" to (1920 to 1080))
        fun abrir(s: String): Filme { val ls = s.lines(); require(ls[0] == "proedit manual 1") { "projeto de outra versão" }; return Filme().apply { ls.drop(1).forEach(::linha); acertaCompostos() } }
        /** passa um vídeo do modo automático para o manual: os cortes viram clipes e a legenda vira texto */
        /** a edição automática inteira vira peças: cortes, som adiantado, zooms, transições do modelo e legendas. troca = posição da transição que imita cada passagem do modelo */
        fun doAutomatico(p: Projeto, m: Meio, troca: (Passagem) -> Int = { 1 }): Filme { val f = Filme(); f.nome = p.nome.substringBeforeLast('.'); f.meios[p.video] = m; val tr = p.pedacos().map { it.t }; val im = Efeitos.imagem(tr, p.op.desloca); val plano = p.plano(tr); val fortes = Impacto.momentos(p, plano); val mapa = Mapa(tr); val postas = Motion.posta(p, plano.legs, Mapa(im).base, mapa.total); val ef = Efeitos(p.mod, im, p.op, Impacto.enfases(p, plano), Impacto.tapado(postas))
            im.forEachIndexed { i, t -> f.principal += f.nova(Tipo.VIDEO).apply { fonte = p.video; de = max(0.0, t.ini); ate = min(t.fim, max(m.dur, t.ini + .1)); filtro = p.lut; fForca = p.lutForca; for (k in Cor.TUDO) v[k] = p.grade.v[k]; if (p.mod.pb) ajusta(2, -1.0); if (ef.passaEm(i)) { trans = troca(p.mod.passagem); transDur = .4 } else if (i > 0 && p.op.suave) { trans = 1; transDur = p.op.tempoMistura } } }
            // a imagem troca um pouco antes ou depois do som: o som vai para a linha dele
            if (p.op.desloca != 0.0 && tr.size > 1 && m.som) for ((i, q) in f.principal.toList().withIndex()) { f.desvincula(q); f.camadas.lastOrNull { it.tipo == Tipo.SOM && it.par == q.id }?.apply { ini = mapa.base[i]; de = tr[i].ini; ate = min(tr[i].fim, m.dur) } }
            // o zoom do automático atravessa os cortes: cada clipe leva o pedaço dele, com pontos que dá para mexer
            if (ef.nos.size > 1) { val c = doubleArrayOf(.5, .0, .5, 1.0); val l0 = ef.nos.map { (t, z) -> DoubleArray(10).also { it[0] = t; it[2] = .1 * (z - 1); it[3] = z; it[5] = 1.0; c.copyInto(it, 6) } }; for (q in f.principal) { val a = f.inicio(q); val b = a + q.dur
                // onde o zoom pula escondido no corte há dois pontos colados: o de antes é do clipe que sai, o de depois é do que entra
                val l = l0.filterIndexed { i, n -> !(i > 0 && n[0] - l0[i - 1][0] < .002 && n[0] > b - .0005) && !(i < l0.lastIndex && l0[i + 1][0] - n[0] < .002 && n[0] < a + .0005) }.map { it.clone() }; val ps = if (a < 1e-6) l else Curva.divide(l, 5, a).second; val x = Curva.divide(ps, 5, q.dur).first; if (x.any { abs(it[3] - 1) > .002 }) q.pontos = x } }
            if (p.mod.barras) { val (bw, bh) = f.tela; val k = if (bh > bw) .085f else .11f; val g = k * bh / bw; f.camadas += f.nova(Tipo.DESENHO).apply { ini = 0.0; ate = f.total; tracos = listOf(floatArrayOf(0f, g, -.3f, k / 2, 1.3f, k / 2), floatArrayOf(0f, g, -.3f, 1 - k / 2, 1.3f, 1 - k / 2)) } }
            if (p.legendaLigada) { val pl = plano; val ex = if (p.cru) p.exemplos(f.total) else emptyList(); val ls = if (p.cru) ex.map { it.first } else pl.legs; val est = if (p.cru) ex.map { it.second } else pl.estilos; f.poe(ls, 0.0, 1.0) { i -> est[i].id }; val vis = p.visual; for (c in f.camadas) { c.cor2 = vis.cor2 ?: 0; c.grau = vis.ang; c.esc = entre(p.tamanho, .5, 1.0, 1.8); val pos = c.y + .5; c.y = (if (p.altura < 0) pos + p.altura * (pos - .10) else pos + p.altura * (.93 - pos)) - .5; c.x = p.lado * .42; c.cor = p.corDest; c.corTexto = p.visual.base; c.espLetra = p.espaco } }
            // a cartela diz o que está sendo falado: a legenda sai enquanto ela está na tela
            if (p.motionSemLegenda) for (k in postas) for (c in f.camadas.filter { it.legenda }) { val a = c.ini; val b = a + c.dur; if (b <= k.ini + .01 || a >= k.fim - .01) continue; if (a < k.ini - .25) c.ate = c.de + k.ini - a else if (b > k.fim + .25) { val d = k.fim - a; c.ini = k.fim; c.ate = c.de + b - k.fim; c.tempos = DoubleArray(c.tempos.size) { c.tempos[it] - d } } else f.camadas.remove(c) }
            for (k in postas) f.camadas += f.nova(Tipo.FIGURA).apply { texto = "mg:" + k.c.copia().also { it.look = k.look.copia(); it.proprio = true; it.extra = k.forteEm }.salvar(); ini = k.ini; ate = k.dur; cor = 0 }
            for (q in p.trilhaSonora(f.total)) f.camadas += f.nova(Tipo.SOM).apply { fonte = p.musica; texto = p.nomeMusica; ini = q.ini; de = q.de; ate = q.ate; volume = p.volumeMusica; entraSom = q.entra; saiSom = q.sai }
            if (p.sons) for (g in Impacto.sons(fortes, ef.passagens, p.volSons, p.escalaVoz, postas)) f.camadas += f.nova(Tipo.SOM).apply { fonte = "som:${g.som}"; texto = Sonzinhos.NOMES[g.som].first; ini = g.t; ate = Sonzinhos.som(g.som).quadros / TAXA.toDouble(); volume = g.volume }
            f.arruma(); return f }
    }
    /** transforma legendas prontas em peças de texto. ini = onde o clipe começa; vel = velocidade dele */
    fun poe(ls: List<Legenda>, ini: Double, vel: Double, estilo: (Int) -> String) { ls.forEachIndexed { i, l -> val e = Estilos.de(estilo(i)); val a = l.palavras.first().ini / vel; val prox = ls.getOrNull(i + 1)?.let { it.palavras.first().ini / vel }; val b = l.palavras.last().fim / vel; val fim = if (prox != null && prox - b < .7) prox else b + .35
        camadas += nova(Tipo.TEXTO).apply { legenda = true; forte = l.palavras.indexOfFirst { it.destaque }.let { if (it < 0) -1 else it + 1 }; texto = l.palavras.joinToString(" ") { it.texto.replace(' ', '\u00A0') }; this.estilo = e.id; this.ini = ini + a; ate = max(.1, fim - a); y = e.pos - .5; tempos = DoubleArray(l.palavras.size * 2) { k -> val w = l.palavras[k / 2]; (if (k % 2 == 0) w.ini else w.fim) / vel - a } } } }
    /** legenda automática de um clipe: fala = o que a transcrição achou no arquivo inteiro */
    fun legenda(p: Peca, fala: List<Palavra>, estilo: String) { val dentro = fala.filter { ((it.ini + it.fim) / 2) in p.de..p.ate }; if (dentro.isEmpty()) return; poe(Motor(dentro).legendas(listOf(Trecho(p.de, p.ate))), inicio(p), p.vel) { estilo }; semCruzar() }
    /** uma legenda sai quando a próxima entra */
    fun semCruzar() { val ls = camadas.filter { it.legenda }.sortedBy { it.ini }; for (i in ls.indices) { val fim = min(ls.getOrNull(i + 1)?.ini ?: 1e9, max(total, ls[i].ini + .1)); if (ls[i].ini + ls[i].dur > fim && fim - ls[i].ini > .05) ls[i].ate = ls[i].de + fim - ls[i].ini } }
}

/** acha as pausas pelo volume. vol = um valor em dB a cada 10 ms do arquivo inteiro */
fun semSilencio(vol: FloatArray, de: Double, ate: Double, minimo: Double, folga: Double): List<Trecho> {
    val lim = Alinha.limiar(vol); val a = (de * 100).toInt(); val b = min((ate * 100).toInt(), vol.size); val out = mutableListOf<Trecho>(); var i = a
    while (i < b) { while (i < b && vol[i] < lim) i++; if (i >= b) break; var j = i; var f = i; while (j < b && j - f < minimo * 100) { if (vol[j] >= lim) f = j; j++ }
        val x = max(de, i / 100.0 - folga); val y = min(ate, (f + 1) / 100.0 + folga); if (f - i >= 6) { val u = out.lastOrNull(); if (u != null && x <= u.fim + .02) out[out.lastIndex] = Trecho(u.ini, y) else out += Trecho(x, y) }; i = max(j, f + 1) }
    return out }
