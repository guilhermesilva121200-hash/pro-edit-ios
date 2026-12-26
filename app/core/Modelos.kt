package proedit.core

import kotlin.math.abs
import kotlin.math.min

/** Um modelo de edição: legenda, cores e passagens. Cortes, zoom e J-cut são escolha da pessoa (Opcoes) e não mudam com o modelo. */
enum class Passagem { SECO, FLASH, CLARAO, LUZ, ZOOM, TREMOR, CHICOTE, VARRE, IRIS, CORTINA, PERSIANA }
class Modelo(val id: String, val nome: String, val desc: String, val grupo: String, val legenda: String, val cor: Int, val frase: String, val f1: Int, val f2: Int,
    val passagem: Passagem = Passagem.SECO, val aCada: Int = 0,
    val calma: String? = null, val fortes: List<String> = emptyList(), val pb: Boolean = false, val barras: Boolean = false)

object Modelos {
    private fun c(s: String) = (0xFF000000 or s.toLong(16)).toInt()
    private const val R = "Referências"; private const val E = "Essenciais"; private const val V = "Vendas"; private const val H = "Histórias"; private const val D = "Divertidos"
    val todos = listOf(
        Modelo("normal", "Normal", "Reels falado, limpo e com ritmo", E, "destaque", c("ffc400"), "Isso muda tudo", c("2a2a30"), c("0e0e12"), passagem = Passagem.FLASH, aCada = 6),
        Modelo("basico", "Básico", "Legenda simples e cortes limpos", E, "simples", c("ffffff"), "Simples assim", c("5b626c"), c("16181c")),
        Modelo("limpo", "Limpo", "Só os cortes, sem efeitos", E, "limpa", c("ffffff"), "Sem distração", c("6b6f76"), c("1b1d20")),
        Modelo("palavra", "Palavra por palavra", "Uma palavra leve de cada vez", E, "umaleve", c("ffffff"), "Uma de cada vez", c("6e6a63"), c("1a1917")),
        Modelo("icones", "Elegante", "Legenda discreta em cinza e branco", E, "cinza", c("ffffff"), "Menos e melhor", c("4c5a57"), c("101413"), calma = "simples", fortes = listOf("cinza", "umaserifa")),
        Modelo("podcast", "Podcast", "Conversa com corte de câmera e J-cut", E, "faixa", c("7c5cff"), "E aí eu percebi", c("4a3aa8"), c("12101f")),
        Modelo("aula", "Aula", "Explicação calma e clara", E, "limpa", c("35c2ff"), "Passo número um", c("1f6f9c"), c("0d1b26")),
        Modelo("rcapa", "Capa de revista", "Palavra gigante com itálico colado nela", R, "capa", c("ffe2a8"), "O melhor bairro", c("93a4b8"), c("1a2029"), passagem = Passagem.VARRE, aCada = 5, calma = "discreta", fortes = listOf("capa")),
        Modelo("rouro", "Viral aceso", "Itálico maiúsculo com a linha forte brilhando", R, "ouro", c("ffb52e"), "Se você ainda faz legenda", c("3a3427"), c("08080a"), passagem = Passagem.CLARAO, aCada = 4),
        Modelo("rnegativo", "Letra negativa", "Itálico enorme com as cores invertidas", R, "negativa", c("ffffff"), "A gente faz diferente", c("8fa38c"), c("1c211f"), passagem = Passagem.ZOOM, aCada = 5, calma = "minima", fortes = listOf("negativa", "larganeg")),
        Modelo("rluxo", "Alto padrão", "Título largo em negativo e legenda miúda", R, "larganeg", c("f1e4c8"), "Feito para morar", c("b9ab94"), c("1b1a18"), passagem = Passagem.LUZ, aCada = 5, calma = "discreta", fortes = listOf("larganeg", "negativa")),
        Modelo("rcores", "Palavras coloridas", "Letras redondas, cada ideia de uma cor", R, "colorida", c("ff9a1f"), "Essa é a chave da sorte", c("a3b3ab"), c("28302c"), passagem = Passagem.CHICOTE, aCada = 4),
        Modelo("rdoc", "Documentário", "Condensada branca com itálico neon", R, "neonita", c("b6ff3b"), "A maior empresa do Brasil", c("55604f"), c("0d100c"), passagem = Passagem.TREMOR, aCada = 5),
        Modelo("ramarelo", "Amarelo direto", "Legenda larga amarela", R, "amarela", c("ffd21f"), "O que ninguém explica", c("4d4a38"), c("0f0e0a"), passagem = Passagem.IRIS, aCada = 5, calma = "amarela", fortes = listOf("dourada")),
        Modelo("rsuico", "Suíço", "Contraste de tamanho, sem enfeite", R, "suica", c("ffffff"), "Você nunca vai", c("6a5a4c"), c("141110"), calma = "discreta", fortes = listOf("suica")),
        Modelo("rnoir", "Podcast noir", "Serifa fina, vermelho aceso, clima de cinema", R, "noir", c("ff2d2d"), "O preço do silêncio", c("4a1a16"), c("080404"), passagem = Passagem.LUZ, aCada = 5, calma = "minima", fortes = listOf("noir")),
        Modelo("razul", "Fina e acesa", "Linha fina branca e palavra azul que entra em foco", R, "azul", c("3d7bff"), "Encontre bons fornecedores", c("33456b"), c("0a0d16"), passagem = Passagem.CLARAO, aCada = 6, calma = "discreta", fortes = listOf("azul")),
        Modelo("reditorial", "Editorial", "Serifa itálica com órbita pontilhada", R, "editorial", c("6f92ff"), "O poder da narrativa", c("2f55d8"), c("0b1233"), passagem = Passagem.CORTINA, aCada = 5, calma = "minima", fortes = listOf("editorial")),
        Modelo("rminimo", "Mínimo", "Poucas palavras pequenas e muito espaço", R, "minima", c("ffffff"), "Menos é mais", c("8a8f96"), c("22252a")),
        Modelo("rcena", "Cena", "A luz revela a palavra em serifa acesa", R, "dacena", c("ffb52b"), "O método chama-se análise", c("6d5a3c"), c("0d0b08"), passagem = Passagem.ZOOM, aCada = 5),
        Modelo("podluz", "Podcast com brilho", "Legenda fina com a palavra forte acesa", R, "brilho", c("ffc928"), "Só a razão decide", c("5a4630"), c("0c0a08"), passagem = Passagem.CLARAO, aCada = 5, calma = "discreta", fortes = listOf("brilho", "expandida", "contraste")),
        Modelo("anuncio", "Anúncio", "Direto, sem respiro", V, "caixa", c("ff3b30"), "Só até sexta", c("ff5a36"), c("7a0c0c"), passagem = Passagem.ZOOM, aCada = 3),
        Modelo("produto", "Produto", "Marca-texto nos detalhes que vendem", V, "marca", c("00d1b2"), "Olha esse acabamento", c("15a08b"), c("071a17"), passagem = Passagem.CHICOTE, aCada = 3),
        Modelo("imovel", "Imóvel", "Elegante, no ritmo de um tour", V, "elegante", c("e8c27a"), "Três suítes com vista", c("c9a66b"), c("2b2419"), passagem = Passagem.LUZ, aCada = 5),
        Modelo("lancamento", "Lançamento", "Letras grandes coladas e números gigantes", V, "colada", c("ffd66b"), "Se procuras terreno", c("7d9a6a"), c("14201a"), passagem = Passagem.VARRE, aCada = 5, calma = "redonda", fortes = listOf("colada", "dourada", "camadas")),
        Modelo("institucional", "Institucional", "Palavra leve em cima, forte embaixo, risco de cor", V, "riscada", c("ff6b1a"), "Feito para durar", c("4b5563"), c("0d1016"), passagem = Passagem.CORTINA, aCada = 6, calma = "discreta", fortes = listOf("riscada", "contraste", "selecao")),
        Modelo("noticia", "Notícia", "Tarja de jornal", V, "tarja", c("d7263d"), "O que muda agora", c("1d3f72"), c("0a1526")),
        Modelo("historia", "Storytelling", "Gancho forte, suspense e virada", H, "uma", c("ff9f43"), "Ninguém esperava", c("b34700"), c("160c05"), passagem = Passagem.FLASH, aCada = 5),
        Modelo("depoimento", "Depoimento", "Emoção, pausas naturais e L-cut", H, "elegante", c("f3d9b1"), "Mudou a minha vida", c("8a6a4f"), c("1d1612")),
        Modelo("cinema", "Cinematográfico", "Barras de cinema, luz de filme e ritmo lento", H, "cinema", c("f2e3c6"), "Onde tudo começou", c("3b4a54"), c("0b0f12"), passagem = Passagem.LUZ, aCada = 3, barras = true),
        Modelo("motivacional", "Motivacional", "Preto e branco, frases grandes, impacto", H, "uma", c("ffffff"), "Levanta", c("555555"), c("050505"), passagem = Passagem.TREMOR, aCada = 3, pb = true),
        Modelo("humor", "Humor", "Tremor e zoom na cara", D, "contorno", c("ffe600"), "Não acredito nisso", c("ffcf33"), c("8a3ffc"), passagem = Passagem.TREMOR, aCada = 4),
        Modelo("vice", "Neon City", "Pôr do sol, neon e clima de jogo", D, "neon", c("ff4fa3"), "Missão cumprida", c("ff6a88"), c("3a1c71"), passagem = Passagem.ZOOM, aCada = 4),
        Modelo("colagem", "Colagem", "Papel, caneta e pincel", D, "papel", c("f2c230"), "A história real", c("a8a49a"), c("2a2824"), passagem = Passagem.PERSIANA, aCada = 5, calma = "circulo", fortes = listOf("papel", "pincel", "cartaz")))
    val grupos = listOf(E, R, V, H, D)
    fun de(id: String) = todos.firstOrNull { it.id == id } ?: todos[0]
}

/** Todo controle deslizante vai de -1 a 1 e tem o padrão no meio (0). Aqui vira o valor de verdade. */
fun entre(v: Double, menor: Double, padrao: Double, maior: Double) = if (v < 0) padrao + (padrao - menor) * v.coerceAtLeast(-1.0) else padrao + (maior - padrao) * v.coerceAtMost(1.0)

/** O que a pessoa escolhe na etapa 1. zoom: 0 sem, 1 in e out, 2 só in, 3 só out. */
data class Opcoes(val silencios: Boolean = true, val repeticoes: Boolean = true, val vicios: Boolean = true, val zoom: Int = 1, val suave: Boolean = true, val doModelo: Boolean = false, val jcut: Boolean = false,
    val respiro: Double = 0.0, val forca: Double = 0.0, val mistura: Double = 0.0, val adianta: Double = 0.0) {
    /** respiro: para a esquerda corta mais seco, para a direita deixa mais pausa. A folga é o que sobra antes e depois da fala. */
    val ajustes get() = if (!silencios) Ajustes(pausaMax = 1e9, folgaAntes = 5.0, folgaDepois = 5.0, entreDestaques = 0.4)
        else Ajustes(pausaMax = entre(respiro, 0.30, 0.80, 1.80), folgaAntes = entre(respiro, 0.07, 0.20, 0.36), folgaDepois = entre(respiro, 0.12, 0.32, 0.60), entreDestaques = 0.4)
    /** corte que tira menos que isso não vale o pulo na imagem */
    val minimo get() = entre(respiro, 0.08, 0.35, 0.60)
    /** trecho mais curto que isso se junta ao vizinho, se a pausa entre eles não for longa */
    val curto get() = entre(respiro, 0.0, 1.6, 2.4)
    val zoomMax get() = entre(forca, 1.05, 1.15, 1.30)
    val tempoMistura get() = if (suave) entre(mistura, 0.08, 0.20, 0.50) else 0.0
    val desloca get() = if (jcut) entre(adianta, 0.05, 0.14, 0.35) else 0.0
    fun salvar() = "3 " + listOf(silencios, repeticoes, vicios, suave, doModelo, jcut).joinToString(" ") { if (it) "1" else "0" } + " $zoom $respiro $forca $mistura $adianta"
    companion object { fun ler(s: String): Opcoes { val p = s.trim().split(' ')
        fun b(i: Int) = p[i] == "1"
        fun d(i: Int) = p[i].toDouble().coerceIn(-1.0, 1.0)
        if (p[0] == "3" && p.size >= 12) return Opcoes(b(1), b(2), b(3), p[7].toInt().coerceIn(0, 3), b(4), b(5), b(6), d(8), d(9), d(10), d(11))
        if (p.size < 8) return Opcoes()   // versões 0.4 e 0.5
        return Opcoes(b(0), b(1), b(2), p[5].toInt().coerceIn(0, 3), p[7] != "0", p[7] == "2", b(3), if (p.size > 8) doubleArrayOf(0.0, -0.5, -1.0)[p[4].toInt().coerceIn(0, 2)] else 0.0, doubleArrayOf(-0.6, 0.0, 0.5)[p[6].toInt().coerceIn(0, 2)]) } }
}

/** O que acontece com a imagem num instante do vídeo pronto. mistura = quanto do último quadro do trecho anterior ainda aparece */
class Quadro(z: Double, val dx: Double, val dy: Double, val passagem: Passagem, val p: Double, val mistura: Double = 0.0) { val zoom = z.coerceIn(1.0, 3.0) }   // dx e dy em fração da largura; p = 0..1 dentro da passagem
class Efeitos(private val m: Modelo, tr: List<Trecho>, private val op: Opcoes, momentos: List<Impacto.M>, private val tapado: List<ClosedFloatingPointRange<Double>> = emptyList()) {
    /** pontos do zoom: perto de metade do vídeo na escala normal, e ênfase nas falas mais fortes */
    private val mapa = Mapa(tr); private val n = tr.size; val nos = Impacto.zoom(momentos, mapa.base, mapa.total, op)
    private fun suave(x: Double) = x.coerceIn(0.0, 1.0).let { it * it * it * (it * (it * 6 - 15) + 10) }   // começa e termina parado
    private fun zoom(t: Double): Double {
        if (nos.isEmpty()) return 1.0; var i = 0; while (i < nos.size - 2 && t >= nos[i + 1][0]) i++
        val a = nos[i]; val b = nos[min(i + 1, nos.lastIndex)]; val d = b[0] - a[0]; return if (d <= 0) b[1] else a[1] + (b[1] - a[1]) * suave((t - a[0]) / d)
    }
    private fun dura(p: Passagem) = when (p) { Passagem.SECO -> 0.0; Passagem.FLASH -> 0.35; Passagem.CLARAO -> 0.5; Passagem.LUZ -> 0.8; Passagem.ZOOM -> 0.45; Passagem.TREMOR -> 0.35; Passagem.CHICOTE -> 0.32; else -> 0.42 }
    /** em quais trechos o modelo põe a passagem dele */
    fun passaEm(i: Int) = op.doModelo && m.passagem != Passagem.SECO && m.aCada > 0 && i > 0 && i % m.aCada == 0 && tapado.none { mapa.base[i] in it }
    fun em(t: Double): Quadro {
        if (n == 0) return Quadro(1.0, 0.0, 0.0, Passagem.SECO, 1.0)
        var a = 0; var b = n - 1; while (a < b) { val q = (a + b + 1) / 2; if (mapa.base[q] <= t + 1e-9) a = q else b = q - 1 }
        val dt = t - mapa.base[a]; var z = zoom(t); val mist = if (a > 0 && dt < op.tempoMistura) 1 - suave(dt / op.tempoMistura) else 0.0
        val usa = passaEm(a); val du = dura(m.passagem); if (!usa || dt >= du) return Quadro(z, 0.0, 0.0, Passagem.SECO, 1.0, mist)
        val p = dt / du; var dx = 0.0; var dy = 0.0; val some = 1 - suave(p)
        when (m.passagem) {
            Passagem.ZOOM -> z *= 1 + 0.16 * some
            Passagem.TREMOR -> { z *= 1 + 0.05 * (1 - p); dx = 0.018 * (1 - p) * kotlin.math.sin(p * 30); dy = 0.014 * (1 - p) * kotlin.math.cos(p * 24) }
            Passagem.CHICOTE -> { z *= 1 + 0.22 * some; dx = -0.10 * some }
            else -> {}
        }
        return Quadro(z, dx, dy, m.passagem, p, mist)
    }
    /** quando cada passagem do modelo acontece, no vídeo pronto */
    val passagens: List<Pair<Double, Passagem>> get() = (1 until n).filter { passaEm(it) }.map { mapa.base[it] to m.passagem }
    fun movendo(t: Double) = em(t).passagem != Passagem.SECO
    companion object {
        /** J-cut e L-cut: a troca da imagem anda um pouco em relação à troca do som. A duração total é a mesma. */
        fun imagem(tr: List<Trecho>, s: Double): List<Trecho> {
            if (s == 0.0 || tr.size < 2) return tr
            val d = DoubleArray(tr.size + 1); for (i in 1 until tr.size) { val lim = kotlin.math.min(tr[i - 1].dur, tr[i].dur) * 0.3; val q = kotlin.math.min(kotlin.math.abs(s), lim); d[i] = if (s > 0) kotlin.math.min(q, tr[i].ini - tr[i - 1].fim + q) else -q }
            return tr.mapIndexed { i, t -> Trecho(t.ini + d[i], t.fim + d[i + 1]) }
        }
    }
}

/** deslocamento em pixels já limitado para nunca aparecer borda; o zoom é em volta de (50%, 40%) do quadro, onde costuma estar o rosto */
fun Quadro.tx(w: Int) = (dx * w).coerceIn(-(zoom - 1) * 0.5 * w, (zoom - 1) * 0.5 * w)
fun Quadro.ty(w: Int, h: Int) = (dy * w).coerceIn(-(zoom - 1) * 0.6 * h, (zoom - 1) * 0.4 * h)

/** O vídeo pronto, em qualquer instante. A prévia e a exportação perguntam tudo para cá. */
class Cena(private val pr: Projeto) {
    val m = pr.mod; val tr = pr.pedacos().map { it.t }; val mapa = Mapa(tr); private val pl = pr.plano(tr); val legs = pl.legs; private val est = pl.estilos; val animadas = pl.animadas
    /** cortes da imagem: iguais aos do som, menos no J-cut */
    val imagem = Efeitos.imagem(tr, pr.op.desloca); val mapaImagem = Mapa(imagem); private val fortes = Impacto.momentos(pr, pl); val postas = Motion.posta(pr, legs, mapaImagem.base, mapa.total); val ef = Efeitos(m, imagem, pr.op, Impacto.enfases(pr, pl), Impacto.tapado(postas))
    /** efeitos sonoros do vídeo pronto; vazio quando a pessoa não ligou */
    val golpes = if (pr.sons) Impacto.sons(fortes, ef.passagens, pr.volSons, pr.escalaVoz, postas) else emptyList()
    /** a mesma imagem serve enquanto a chave não muda; -1 = está se mexendo */
    private fun cartela(t: Double) = postas.firstOrNull { t >= it.ini && t < it.fim }
    fun chave(t: Double): Int { if (ef.movendo(t) || cartela(t) != null) return -1; val i = if (pr.legendaLigada) Arte.qual(legs, t) else -1; return if (i < 0) 0 else if (Arte.mexendo(legs[i], est[i], t)) -1 else i + 1 }
    fun ops(t: Double, w: Int, h: Int, mede: (String, Fo, Float, Float) -> Float): List<Op> {
        val k = cartela(t); val i = if (pr.legendaLigada && (k == null || !pr.motionSemLegenda)) Arte.qual(legs, t) else -1
        return Arte.cobre(ef.em(t), m, w, h) + (if (k == null) emptyList() else Motion.desenha(k.c, k.look, t - k.ini, k.dur, w, h, k.forteEm, mede)) + if (i < 0) emptyList() else Arte.desenhar(legs[i], est[i], t, w, h, pr.visual, 1.0, mede)
    }
    companion object {
        /** amostra parada de um modelo ou estilo, para a galeria */
        fun amostra(e: Estilo, cor: Int, frase: String, w: Int, h: Int, mede: (String, Fo, Float, Float) -> Float): List<Op> {
            val p = frase.split(' '); val f = p.indices.reversed().maxByOrNull { p[it].length }!!
            val l = Legenda(p.mapIndexed { i, s -> PalavraLegenda(s, i.toDouble(), i + 0.9, i == f, i) })
            return Arte.desenhar(l, e, if (e.forma == Forma.UMA) f + 0.95 else p.size + 2.0, w, h, Visual(cor, y = e.pos.let { p0 -> (0.54 - p0) / (p0 - 0.10) }), min(3.0, 1.9 * w / min(w.toDouble(), h * 0.62)), mede)
        }
    }
}
