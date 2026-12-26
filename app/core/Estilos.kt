package proedit.core

import kotlin.math.*

enum class Fo(val arq: String, val desce: Float = 0f) { I2("i200"), I3("i300"), I4("i400"), I5("i500"), I6("i600"), I7("i700"), I8("i800"), I9("i900"), L9("l900"), L8("l800"), L7("l700"), M8("m800"), C9("c900"), C7("c700"), S9("s900"), S7("s700"),
    MI5("mi5"), MI8("mi8"), P3("p3"), P6("p6"), P8("p8"), DM("dm"), SE("se"), SEI("sei"), GV("gv"), MO("mo"), GO("go"),
    AN("an"), BN("bn"), PA("pa"), LO("lo"), PM("pm"), BA("ba"), LG("lg"), MT("mt"), PS("ps"), PD("pd"), RI("ri"), CB("cb"), SH("sh"), BU("bu"), BS("bs"), AF("af"), SL("sl"), BO("bo"), OR("or"), CZ("cz"), RG("rg"), CH("ch"), LE("le"), BW("bw"), AL("al"), ST("st") }
enum class Forma { LINHA, PILHA, ESCADA, UMA, ENCHE, MISTO }
enum class Entra(val d: Double) { SURGE(0.14), SOBE(0.30), PULA(0.26), FOCO(0.34), ESCREVE(0.30), ONDA(0.42), CAI(0.42), ESTAMPA(0.22), GLITCH(0.34), CORTA(0.34), ESTICA(0.34), LADO(0.34), CLAREIA(0.45), RAPIDO(0.16), DESCE(0.28), VARRE(0.5), ABRE(0.6) }
enum class Pinta { NADA, CHEIA, CAIXA, MARCA, NEON, BRILHO, DEGRADE, VERTICAL, CLARO, CINZA, PALETA, TUDO, ETIQUETA, METAL, PREENCHE, ANDA, ACENDE, FOCO, NEG }

/** b = letra de apoio, f = letra da palavra forte; tamanhos em fração da largura */
class Estilo(val id: String, val nome: String, val b: Fo, val bt: Double, val f: Fo? = null, val ft: Double = 0.0, val forma: Forma = Forma.LINHA, val entra: Entra = Entra.SOBE, val pinta: Pinta = Pinta.CHEIA,
    val pos: Double = 0.735, val esp: Double = -0.03, val lead: Double = 1.0, val alta: Int = 0, val juntas: Boolean = false, val porLinha: Int = 12, val gira: Double = 0.0, val x: String = "")   // alta: 1 maiúsculas, 2 só a forte, -1 minúsculas

object Estilos {
    private val P = Forma.PILHA; private val G = Forma.ESCADA; private val U = Forma.UMA
    val todos = listOf(
        // básicas
        Estilo("simples", "Simples", Fo.I5, .052, entra = Entra.SURGE, pinta = Pinta.NADA, pos = .72, juntas = true), Estilo("limpa", "Limpa", Fo.I7, .058, pinta = Pinta.NADA, pos = .73),
        Estilo("discreta", "Discreta", Fo.I6, .056, entra = Entra.FOCO, pinta = Pinta.NADA, pos = .72), Estilo("soma", "Vai somando", Fo.I5, .054, entra = Entra.CLAREIA, pinta = Pinta.NADA, pos = .72),
        Estilo("acompanha", "Acompanha a fala", Fo.I6, .056, entra = Entra.SURGE, pinta = Pinta.ACENDE, pos = .72, juntas = true, x = "branco"), Estilo("cinza", "Cinza e branco", Fo.I6, .056, entra = Entra.SURGE, pinta = Pinta.CINZA, pos = .72),
        Estilo("rodape", "Rodapé", Fo.I5, .044, entra = Entra.SURGE, pinta = Pinta.NADA, pos = .82, juntas = true, x = "faixa"), Estilo("cinema", "Cinema", Fo.I5, .036, entra = Entra.FOCO, pinta = Pinta.NADA, pos = .80, esp = .2, alta = 1, lead = 1.3),
        Estilo("minima", "Sussurro", Fo.P3, .050, entra = Entra.CLAREIA, pinta = Pinta.NADA, pos = .73, alta = -1, esp = .02, lead = 1.2),
        // uma por vez
        Estilo("uma", "Uma por vez", Fo.I9, .140, forma = U, entra = Entra.PULA, pos = .71), Estilo("umaleve", "Palavra leve", Fo.I6, .090, forma = U, entra = Entra.SURGE, pinta = Pinta.NADA, pos = .72),
        Estilo("umafina", "Palavra fina", Fo.P3, .100, forma = U, entra = Entra.FOCO, pinta = Pinta.NADA, pos = .72, alta = -1), Estilo("umaserifa", "Palavra em serifa", Fo.SE, .125, forma = U, entra = Entra.CLAREIA, pinta = Pinta.NADA, pos = .72, esp = -.02),
        Estilo("etiqueta", "Palavra na etiqueta", Fo.I7, .064, forma = U, entra = Entra.SURGE, pinta = Pinta.ETIQUETA, pos = .73),
        // destaque
        Estilo("destaque", "Destaque", Fo.I8, .060, Fo.I9, .146, P, lead = .96), Estilo("caixa", "Caixa", Fo.I9, .072, entra = Entra.PULA, pinta = Pinta.CAIXA, alta = 1, lead = 1.28), Estilo("contorno", "Contorno", Fo.C9, .092, Fo.C9, .175, P, Entra.PULA, alta = 1, esp = 0.0, lead = .92, x = "contorno"),
        Estilo("faixa", "Faixa", Fo.I7, .056, entra = Entra.SURGE, pinta = Pinta.CAIXA, pos = .76, juntas = true, lead = 1.3, x = "faixa segue"), Estilo("elegante", "Elegante", Fo.I6, .050, Fo.SE, .155, P, Entra.FOCO, lead = .92), Estilo("manuscrita", "Manuscrita", Fo.I8, .062, Fo.GV, .185, P, Entra.FOCO, esp = 0.0, lead = .9),
        Estilo("marca", "Marca-texto", Fo.I8, .066, pinta = Pinta.MARCA, lead = 1.24), Estilo("tarja", "Tarja", Fo.S7, .058, entra = Entra.SURGE, pos = .80, juntas = true, esp = 0.0, lead = 1.2, x = "tarja"), Estilo("neon", "Neon", Fo.I8, .060, Fo.I9, .140, P, Entra.FOCO, Pinta.NEON, lead = .98),
        Estilo("vazada", "Vazada", Fo.I9, .070, Fo.I9, .135, P, esp = 0.0, alta = 1, x = "vazada"), Estilo("maquina", "Máquina", Fo.MO, .060, entra = Entra.ESCREVE, esp = -.02, lead = 1.2), Estilo("onda", "Onda", Fo.I9, .076, entra = Entra.ONDA, lead = 1.1),
        Estilo("queda", "Queda", Fo.I8, .060, Fo.I9, .146, P, Entra.CAI), Estilo("carimbo", "Carimbo", Fo.C9, .080, Fo.C9, .185, P, Entra.ESTAMPA, alta = 1, esp = 0.0, gira = -4.0, lead = .92), Estilo("glitch", "Glitch", Fo.I8, .062, Fo.I9, .136, P, Entra.GLITCH, Pinta.NADA, alta = 1),
        Estilo("cartaz", "Recortes", Fo.I9, .072, entra = Entra.PULA, pinta = Pinta.NADA, alta = 1, lead = 1.5, x = "cartao"), Estilo("revela", "Cortina", Fo.I8, .072, entra = Entra.CORTA), Estilo("sublinha", "Sublinhado", Fo.I8, .070, pinta = Pinta.NADA, lead = 1.2, x = "risco"),
        Estilo("relevo", "Relevo", Fo.I9, .068, Fo.I9, .148, P, Entra.ESTICA, alta = 1, x = "relevo"), Estilo("degrade", "Degradê", Fo.I7, .058, Fo.I9, .146, P, Entra.LADO, Pinta.DEGRADE), Estilo("acende", "Acende", Fo.I8, .068, entra = Entra.SURGE, pinta = Pinta.ACENDE, juntas = true, lead = 1.12),
        Estilo("bolha", "Mensagem", Fo.I6, .052, entra = Entra.SURGE, pinta = Pinta.NADA, juntas = true, pos = .72, lead = 1.2, x = "bolha"), Estilo("vidro", "Vidro", Fo.I7, .054, entra = Entra.FOCO, pos = .76, lead = 1.2, x = "vidro"), Estilo("gigante", "Gigante", Fo.I9, .120, forma = Forma.ENCHE, entra = Entra.CORTA, alta = 1, esp = -.05, lead = .88),
        // com brilho e contraste
        Estilo("brilho", "Rabisco", Fo.I6, .054, Fo.PM, .130, P, Entra.PULA, lead = 1.02, esp = -.02, x = "rabisco"), Estilo("expandida", "Expandida", Fo.I4, .052, Fo.L9, .122, P, Entra.FOCO, Pinta.BRILHO, alta = 1, esp = -.02), Estilo("contraste", "Fina e grossa", Fo.I3, .090, Fo.I8, .106, G, Entra.CLAREIA, lead = .98, esp = -.045),
        Estilo("camadas", "Camadas", Fo.I2, .108, Fo.I8, .136, G, Entra.FOCO, lead = .88, esp = -.05, porLinha = 10), Estilo("colada", "Empilhada", Fo.L8, .082, Fo.L9, .112, G, Entra.CORTA, lead = .98, esp = -.035, porLinha = 10, alta = 1), Estilo("dourada", "Dourada", Fo.I9, .096, Fo.I9, .146, G, Entra.RAPIDO, Pinta.CLARO, lead = .88, esp = -.05, porLinha = 11),
        Estilo("riscada", "Riscada", Fo.I4, .056, Fo.I8, .136, P, Entra.CLAREIA, Pinta.NADA, x = "risco"), Estilo("circulo", "Círculo à mão", Fo.I7, .070, pinta = Pinta.NADA, lead = 1.5, x = "circulo"), Estilo("pincel", "Pincel", Fo.DM, .080, Fo.DM, .146, P, Entra.FOCO, Pinta.NADA, lead = 1.08, esp = -.02, x = "pincel"),
        Estilo("papel", "Papel", Fo.MO, .062, forma = G, entra = Entra.ESCREVE, pinta = Pinta.NADA, lead = 1.5, esp = -.03, porLinha = 13, x = "papel"), Estilo("selecao", "Seleção", Fo.I6, .064, Fo.I8, .108, G, Entra.ESCREVE, lead = 1.14, porLinha = 14, x = "selecao"), Estilo("redonda", "Redonda", Fo.P3, .066, Fo.P6, .066, Forma.MISTO, Entra.SURGE, lead = 1.12),
        Estilo("preenche", "Preenche", Fo.M8, .082, entra = Entra.SURGE, pinta = Pinta.PREENCHE, alta = 1, esp = -.01, lead = 1.1), Estilo("rampa", "Rampa", Fo.P6, .070, Fo.P8, .142, P, Entra.RAPIDO, gira = -8.0, esp = -.05),
        // assinaturas: desenhadas para o Pro Edit
        Estilo("negativa", "Avesso", Fo.P3, .070, Fo.P8, .176, P, Entra.LADO, Pinta.NEG, alta = -1, lead = .92, esp = -.05, x = "neg"), Estilo("larganeg", "Cobertura", Fo.I4, .034, Fo.CZ, .108, P, Entra.CLAREIA, alta = 1, esp = .04, lead = 1.46, x = "filete"), Estilo("capa", "Manchete", Fo.MO, .036, Fo.C9, .270, P, Entra.CORTA, lead = 1.0, esp = -.01, alta = 1, x = "ponto"),
        Estilo("colorida", "Feira", Fo.RI, .076, Fo.RI, .142, G, Entra.PULA, Pinta.PALETA, lead = .98, esp = -.01, porLinha = 10, gira = -3.0), Estilo("azul", "Maré", Fo.P3, .064, Fo.P6, .124, P, Entra.ONDA, Pinta.VERTICAL, lead = 1.0, esp = -.045, alta = -1, x = "ondinha"), Estilo("ouro", "Brasa", Fo.I5, .050, Fo.PD, .142, P, Entra.SOBE, Pinta.VERTICAL, lead = 1.0, esp = -.025, x = "fagulha"),
        Estilo("noir", "Meia-noite", Fo.SEI, .078, Fo.AF, .150, P, Entra.CLAREIA, Pinta.BRILHO, lead = 1.02, esp = -.015, alta = -1, x = "ponto"), Estilo("suica", "Enquadre", Fo.I5, .044, Fo.L9, .118, P, Entra.FOCO, Pinta.NADA, lead = 1.12, esp = -.03, alta = 1, x = "colchete"), Estilo("amarela", "Farol", Fo.S9, .070, entra = Entra.SURGE, pinta = Pinta.TUDO, pos = .74, alta = 1, juntas = true, esp = .0, lead = 1.06, x = "regua"),
        Estilo("neonita", "Arquivo", Fo.SL, .058, Fo.SL, .112, P, Entra.ESCREVE, esp = -.03, lead = 1.12, x = "rec"), Estilo("editorial", "Constelação", Fo.I5, .046, Fo.SEI, .176, P, Entra.CLAREIA, lead = 1.0, esp = -.02, x = "estrelas"),
        // luz e movimento
        Estilo("dacena", "Holofote", Fo.I5, .046, Fo.BN, .200, P, Entra.CLAREIA, alta = 2, lead = 1.0, esp = .0, x = "cone"), Estilo("metal", "Título de metal", Fo.L7, .042, Fo.L9, .120, P, Entra.ABRE, Pinta.METAL, alta = 1, esp = .02, lead = 1.04), Estilo("pilula", "Pílula que anda", Fo.I7, .062, entra = Entra.SURGE, pinta = Pinta.ANDA, pos = .72, juntas = true, lead = 1.45),
        Estilo("blocos", "Blocos de cor", Fo.S9, .082, Fo.S9, .124, G, Entra.CORTA, Pinta.NADA, alta = 1, esp = -.01, lead = 1.22, porLinha = 13, x = "blocos"), Estilo("poster", "Pôster", Fo.C9, .130, Fo.SE, .150, Forma.ENCHE, Entra.CORTA, alta = 0, esp = -.02, lead = .86), Estilo("suspiro", "Suspiro", Fo.SE, .076, Fo.GV, .205, P, Entra.CLAREIA, Pinta.BRILHO, alta = -1, esp = 0.0, lead = .88),
        Estilo("trilho", "Abertura de filme", Fo.L7, .044, entra = Entra.ABRE, pos = .74, alta = 1, esp = .16, lead = 1.5, x = "trilho"), Estilo("flui", "Luz na fala", Fo.I7, .064, entra = Entra.SURGE, pinta = Pinta.PREENCHE, pos = .72, juntas = true, lead = 1.12), Estilo("eco", "Eco", Fo.I7, .054, Fo.L9, .112, P, Entra.SURGE, alta = 2, lead = 1.05, x = "eco"),
        Estilo("foco", "Foco na palavra", Fo.I7, .064, entra = Entra.SURGE, pinta = Pinta.FOCO, pos = .73, juntas = true, lead = 1.12),
        // brutalismo: blocos de cartaz no meio da tela
        Estilo("derretida", "Derretida", Fo.I9, .13, pos = .50, x = "bruto:derretida"), Estilo("lambe", "Lambe-lambe", Fo.LE, .20, pos = .50, alta = 1, x = "bruto:lambe"), Estilo("tipos", "Caixa de tipos", Fo.AN, .16, pos = .50, alta = 1, x = "bruto:tipos"), Estilo("paredao", "Paredão", Fo.AN, .18, pos = .50, alta = 1, x = "bruto:paredao"), Estilo("rolo", "Rolo de tinta", Fo.LE, .16, pos = .50, alta = 1, x = "bruto:rolo"), Estilo("estencil", "Muro", Fo.AN, .18, pos = .50, alta = 1, x = "bruto:estencil"),
        Estilo("xerox", "Xerox", Fo.I9, .14, pos = .50, alta = 1, x = "bruto:xerox"), Estilo("retalho", "Retalho", Fo.BW, .11, pos = .50, alta = 1, x = "bruto:retalho"), Estilo("grito", "Grito", Fo.LE, .30, forma = U, pos = .50, alta = 1, x = "bruto:grito"), Estilo("caixote", "Caixote", Fo.ST, .14, pos = .50, alta = 1, x = "bruto:caixote"))
    /** a ordem das listas: os de rua primeiro */
    val vitrine = todos.sortedBy { if (Brutos.eh(it)) 0 else 1 }
    private val por = todos.associateBy { it.id }
    fun de(id: String) = por[id] ?: por["destaque"]!!
}

/** O que a tela e a exportação desenham. Medidas em pixels; x = esquerda, y = linha de base. */
sealed class Op {
    class Texto(val s: String, val fo: Fo, val x: Float, val y: Float, val tam: Float, val esp: Float, val cor: Int, val alfa: Float = 1f, val traco: Float = 0f, val borra: Float = 0f, val sombra: Float = 0f, val corSombra: Int = 0, val cor2: Int? = null, val deitado: Boolean = false,
        val gira: Float = 0f, val ex: Float = 1f, val ey: Float = 1f, val larg: Float = 0f, val corte: FloatArray? = null, val neg: Boolean = false, val inclina: Boolean = false, val cores: IntArray? = null, var ang: Double = 90.0) : Op()   // gira e escala em volta do centro; corte = l,t,r,b
    class Caixa(val l: Float, val t: Float, val r: Float, val b: Float, val raio: Float, val cor: Int, val alfa: Float = 1f, val gira: Float = 0f, val traco: Float = 0f, val cor2: Int? = null, var ang: Double = 0.0) : Op()
    /** polígono cheio */
    class Forma(val pts: FloatArray, val cor: Int, val alfa: Float = 1f) : Op()
    /** tudo entre Abre e Fecha anda junto: recorte (pedaços que aparecem; vazio = nada), posição, tamanho, giro e transparência */
    class Abre(val recorte: List<FloatArray>?, val dx: Float = 0f, val dy: Float = 0f, val esc: Float = 1f, val alfa: Float = 1f, val gira: Float = 0f, val cx: Float = -1f, val cy: Float = -1f) : Op()
    object Fecha : Op()
    class Risco(val pts: FloatArray, val larg: Float, val cor: Int, val alfa: Float = 1f, val pontilhado: Boolean = false) : Op()
    /** letra com textura de impressão: o texto s ocupa a caixa (do pé ao topo das maiúsculas). s vazio = só o papel ou a pincelada. env = quanto cada canto sobe ou desce */
    class Bruto(val s: String, val fo: Fo, val l: Float, val t: Float, val r: Float, val b: Float, val cor: Int, val rude: Rude, val k: Int, val cap: Float = b - t, val esp: Float = 0f, val jogo: Boolean = false, val env: FloatArray? = null, val inclina: Float = 0f, val sombra: Float = 0f, val alfa: Float = 1f) : Op()
    /** papel áspero por cima da cor lisa */
    class Papel(val l: Float, val t: Float, val r: Float, val b: Float, val lado: Float, val alfa: Float) : Op()
    /** objeto 3D: s = o texto dele, tam = lado, u = segundos desde que entrou */
    class Solido(val s: String, val x: Float, val y: Float, val tam: Float, val u: Double, val cor: Int = 0) : Op()
    class Bola(val x: Float, val y: Float, val r: Float, val cor: Int, val alfa: Float, val furo: Boolean = false) : Op()   // furo = escurece tudo menos o círculo
}

/** aparência da legenda, já com os controles aplicados. x, y, tam e esp vão de -1 a 1; 0 é o padrão do estilo */
class Visual(val cor: Int, val cor2: Int? = null, val base: Int = -1, val tam: Double = 0.0, val y: Double = 0.0, val x: Double = 0.0, val esp: Double = 0.0, val ang: Double = 90.0)

object Arte {
    /** degradês prontos */
    val DEGRADES = listOf("Ouro" to (0xFFFFF0B0.toInt() to 0xFFE09A10.toInt()), "Laranja" to (0xFFFFC27A.toInt() to 0xFFEE5A0C.toInt()), "Vermelho" to (0xFFFF6A55.toInt() to 0xFFB80D12.toInt()), "Azul e rosa" to (0xFF4FC3FF.toInt() to 0xFFFF5FB4.toInt()), "Pôr do sol" to (0xFFFFC44D.toInt() to 0xFFFF3D77.toInt()), "Roxo" to (0xFFD9A6FF.toInt() to 0xFF7A35E8.toInt()), "Oceano" to (0xFF8CF0FF.toInt() to 0xFF1668E0.toInt()), "Verde neon" to (0xFFE6FF7A.toInt() to 0xFF16D36B.toInt()), "Prata" to (0xFFFFFFFF.toInt() to 0xFF8E949E.toInt()))
    val CORES = intArrayOf(0, 0xFFEE7514.toInt(), 0xFFFFC400.toInt(), 0xFF3DF07A.toInt(), 0xFF37D5FF.toInt(), 0xFFFF4D8D.toInt(), 0xFFFF3B30.toInt(), 0xFFFFFFFF.toInt())   // 0 = a do modelo
    private val PALETA = intArrayOf(0xFFFF9A1F.toInt(), 0xFF4FD1FF.toInt(), 0xFFFF5FA2.toInt(), 0xFF7CF05A.toInt(), 0xFFFFE14A.toInt(), 0xFFB58CFF.toInt())
    private const val LARANJA_PE = 0xFFFF7A1A.toInt(); private const val BRANCO = -1; private const val TINTA = 0xFF141518.toInt(); private const val PRETO = 0xFF000000.toInt()
    fun fimNaTela(ls: List<Legenda>, i: Int): Double { val f = ls[i].fim; val p = ls.getOrNull(i + 1)?.ini ?: return f + 0.35; return if (p - f < 0.7) p else f + 0.35 }
    fun qual(ls: List<Legenda>, t: Double): Int {
        var a = 0; var b = ls.lastIndex; var r = -1; while (a <= b) { val m = (a + b) / 2; if (ls[m].ini - 0.04 <= t) { r = m; a = m + 1 } else b = m - 1 }
        return if (r >= 0 && t < fimNaTela(ls, r)) r else -1
    }
    /** estilo de cada legenda: os modelos misturam um calmo na fala comum com os chamativos na palavra forte */
    fun estilos(ls: List<Legenda>, m: Modelo, fixo: String): List<Estilo> { if (fixo.isNotEmpty()) { val e = Estilos.de(fixo); return ls.map { e } }
        var n = 0; return ls.map { l -> Estilos.de(if (m.fortes.isEmpty()) m.legenda else if (l.palavras.any { it.destaque }) m.fortes[n++ % m.fortes.size] else m.calma ?: m.legenda) } }
    fun mexendo(l: Legenda, e: Estilo, t: Double): Boolean = if (Brutos.eh(e)) Brutos.mexendo(l, e, t) else e.pinta == Pinta.PREENCHE || e.pinta == Pinta.ANDA || e.x.contains("eco") || e.x.contains("rec") || e.x.contains("ondinha") || e.x.contains("fagulha") || e.x.contains("estrelas") || t < l.palavras.last().ini + e.entra.d + 0.12 && (!e.juntas || e.pinta == Pinta.ACENDE || e.pinta == Pinta.FOCO || e.x.contains("segue") || t < l.ini + 0.4)

    private class Pal(val i: Int, val s: String, val fo: Fo, var tam: Double, var w: Double, val hl: Boolean, val forte: Boolean) { var x = 0.0; var y = 0.0; var li = 0 }
    private class Lin(val ps: MutableList<Pal> = mutableListOf(), var w: Double = 0.0, var forte: Boolean = false) { val tam get() = ps.maxOf { it.tam } }

    private fun mist(a: Int, b: Int, k: Double): Int { fun c(s: Int) = ((a shr s and 255) * (1 - k) + (b shr s and 255) * k).roundToInt().coerceIn(0, 255)
        return PRETO or (c(16) shl 16) or (c(8) shl 8) or c(0) }
    private fun claro(c: Int) = (0.299 * (c shr 16 and 255) + 0.587 * (c shr 8 and 255) + 0.114 * (c and 255)) > 150
    private fun acaso(n: Int): Double { val v = sin(n * 91.7 + 4.3) * 15731.743; return v - floor(v) }
    private fun sai3(u: Double) = 1 - (1 - u.coerceIn(0.0, 1.0)).pow(3)
    private fun mola(u: Double): Double { if (u <= 0) return 0.0; if (u >= 1) return 1.0; return 1 - exp(-6.0 * u) * cos(8.5 * u) }

    fun desenhar(l: Legenda, e: Estilo, t: Double, W: Int, H: Int, vis: Visual, escala: Double = 1.0, mede: (String, Fo, Float, Float) -> Float): List<Op> { if (Brutos.eh(e)) return Brutos.legenda(l, e, t, W, H, vis, escala, mede)
        val corDest = vis.cor; val pw = l.palavras; val n = pw.size; val U = min(W.toDouble(), H * 0.62) * entre(vis.tam, 0.5, 1.0, 1.8) * escala; val eEsp = (e.esp + entre(vis.esp, -0.08, 0.0, 0.30)).coerceAtLeast(-0.14); val max = W * (0.86 - 0.42 * abs(vis.x))   // para ir para o lado o texto estreita
        val hl = pw.indexOfFirst { it.destaque }; val x = e.x; val out = mutableListOf<Op>()
        fun caso(s: String, forte: Boolean): String { val q = s.trimEnd('.', ',', ';', ':', '…').ifEmpty { s }; return if (e.alta == 1 || e.alta == 2 && forte) q.uppercase() else if (e.alta == -1) q.lowercase() else q }
        fun pal(i: Int, forte: Boolean): Pal { val f = forte && e.f != null; val fo = if (f) e.f!! else e.b; val tam = U * if (f) e.ft else e.bt; val s = caso(pw[i].texto, forte); return Pal(i, s, fo, tam, mede(s, fo, tam.toFloat(), eEsp.toFloat()).toDouble(), i == hl, f) }
        val lin = mutableListOf<Lin>()
        fun linha(ids: List<Int>, forte: (Int) -> Boolean, larg: Double = max) { var q = Lin(); for (i in ids) { val p = pal(i, forte(i)); val sp = p.tam * 0.25; if (q.ps.isNotEmpty() && q.w + sp + p.w > larg) { lin += q; q = Lin() }; if (q.ps.isNotEmpty()) q.w += sp; p.x = q.w; q.w += p.w; q.ps += p; if (p.forte) q.forte = true }; if (q.ps.isNotEmpty()) lin += q }
        val todas = (0 until n).toList(); val agora = pw.indexOfLast { it.ini - 0.03 <= t }.coerceAtLeast(0); val pilha = e.forma == Forma.PILHA && hl >= 0
        when {
            e.forma == Forma.UMA -> linha(listOf(agora), { false })
            pilha -> { linha(todas.subList(0, hl), { false }); linha(listOf(hl), { true }); linha(todas.subList(hl + 1, n), { false }) }
            e.forma == Forma.MISTO -> linha(todas, { it == hl })
            e.forma == Forma.ESCADA -> { var g = mutableListOf<Int>(); var c = 0; for (i in todas) { val k = pw[i].texto.length; if (g.isNotEmpty() && (i == hl || g.last() == hl || c + k > e.porLinha && k > 3)) { val gg = g; linha(gg, { it == hl }); g = mutableListOf(); c = 0 }; g.add(i); c += k + 1 }; linha(g, { it == hl }) }
            e.forma == Forma.ENCHE -> { var g = mutableListOf<Int>(); for (i in todas) { g.add(i); if (pw[i].texto.length > 3 || g.size == 3 || i == n - 1) { linha(g, { it == hl && e.f != null }, 1e9); g = mutableListOf() } }
                for (q in lin) { val k = min((max - W * 0.02) / q.w, U * 0.27 / q.tam); q.w *= k; q.ps.forEach { it.tam *= k; it.w *= k; it.x *= k } } }
            else -> linha(todas, { false })
        }
        for (q in lin) if (q.w > max) { val k = max / q.w; q.w = max; q.ps.forEach { it.tam *= k; it.w *= k; it.x *= k } }
        var larg = lin.maxOf { it.w }; var y = 0.0; if (e.forma == Forma.ESCADA && lin.size > 1) larg = min(max, larg * 1.1); val zig = doubleArrayOf(0.0, 1.0, 0.35, 0.8, 0.15)
        lin.forEachIndexed { k, q -> val a = q.tam * (if (x.contains("orbita") && q.forte) 1.15 else e.lead) * (if (pilha && !q.forte) 1.08 else 1.0)
            val dx = if (e.forma == Forma.ESCADA && lin.size > 1) (larg - q.w) * zig[(k + if (hl % 2 == 1) 1 else 0) % 5] else if (!pilha || q.forte || q.w > larg * 0.75) (larg - q.w) / 2 else if (k == 0) larg * 0.03 else larg * 0.97 - q.w
            q.ps.forEach { it.x += dx - larg / 2; it.y = y + a / 2 + q.tam * 0.355; it.li = k }; y += a }
        var alt = y; val teto = H * if (escala > 1) 0.8 else if (vis.tam > 0) 0.30 + 0.25 * vis.tam else 0.30; val kt = if (alt > teto) teto / alt else 1.0; if (kt < 1) { alt *= kt; larg *= kt; lin.forEach { q -> q.w *= kt; q.ps.forEach { it.tam *= kt; it.w *= kt; it.x *= kt; it.y *= kt } } }
        val cx = (W * (0.5 + vis.x * 0.42)).let { c -> val m = larg / 2 + W * 0.04; if (m >= W / 2.0) W / 2.0 else c.coerceIn(m, W - m) }
        val cy = (H * (if (vis.y < 0) e.pos + vis.y * (e.pos - 0.10) else e.pos + vis.y * (0.93 - e.pos))).coerceIn(alt / 2 + H * 0.03, H * 0.97 - alt / 2) - alt / 2
        val rad = e.gira * PI / 180; lin.forEach { q -> q.ps.forEach { val px = it.x + it.w / 2; val py = it.y - alt / 2; if (e.gira != 0.0) { it.x = px * cos(rad) - py * sin(rad) - it.w / 2; it.y = px * sin(rad) + py * cos(rad) + alt / 2 }; it.x += cx; it.y += cy } }
        var ps = lin.flatMap { it.ps }; if (x.contains("sobre")) ps = ps.sortedByDescending { it.forte }
        val surge = sai3((t - l.ini + 0.04) / 0.14); val linF = lin.map { q -> doubleArrayOf(q.ps.minOf { it.x }, q.ps.maxOf { it.x + it.w }, q.ps[0].y - q.tam * 0.92, q.ps[0].y + q.tam * 0.28) }
        fun cx(l: Double, t: Double, r: Double, b: Double, raio: Double, cor: Int, a: Double = 1.0, g: Double = 0.0, tr: Double = 0.0, c2: Int? = null) { out += Op.Caixa(l.toFloat(), t.toFloat(), r.toFloat(), b.toFloat(), raio.toFloat(), cor, a.toFloat(), g.toFloat(), tr.toFloat(), c2) }
        // fundo da legenda inteira
        val z = lin.maxOf { it.tam }; val fl = linF.minOf { it[0] }; val fr = linF.maxOf { it[1] }; val ft = linF.first()[2]; val fb = linF.last()[3]
        if (x.contains("faixa")) cx(fl - z * .45, ft - z * .28, fr + z * .45, fb + z * .24, z * .38, 0xFF0C0C10.toInt(), .72 * surge)
        if (x.contains("tarja")) { cx(fl - z * .5, ft - z * .25, fr + z * .5, fb + z * .2, 0.0, BRANCO, surge); cx(fl - z * .72, ft - z * .25, fl - z * .5, fb + z * .2, 0.0, corDest, surge) }
        if (x.contains("regua")) { val u = sai3((t - l.ini + .04) / .3); val yy = (ft + fb) / 2; cx(fl - z * .52, yy - (yy - ft + z * .1) * u, fl - z * .36, yy + (fb - yy + z * .04) * u, z * .08, corDest) }
        if (x.contains("cone") && hl >= 0) { val h = ps.first { it.i == hl }; val u = sai3((t - pw[hl].ini + .10) / .35); val mx = h.x + h.w / 2; val topo = h.y - h.tam * 2.3; val base = h.y + h.tam * .14; if (u > 0) { for (k in 0..3) { val f = 1 - k * .22; out += Op.Forma(floatArrayOf((mx - h.tam * .10 * f).toFloat(), topo.toFloat(), (mx + h.tam * .10 * f).toFloat(), topo.toFloat(), (mx + (h.w * .60 + h.tam * .10) * f).toFloat(), base.toFloat(), (mx - (h.w * .60 + h.tam * .10) * f).toFloat(), base.toFloat()), corDest, (.10 * u).toFloat()) }; out += Op.Bola(mx.toFloat(), topo.toFloat(), (h.tam * .34).toFloat(), corDest, (.45 * u).toFloat()) } }
        if (x.contains("rec")) { val yy = ft - z * .16; val tt = z * .30; out += Op.Bola((fl + tt * .38).toFloat(), (yy - tt * .36).toFloat(), (tt * .34).toFloat(), 0xFFFF3B30.toInt(), if ((t * 1.6) % 1.0 < .6 || t > l.palavras.last().fim) surge.toFloat().coerceAtLeast(.5f) else .5f); out += Op.Texto("REC", Fo.MO, (fl + tt * .95).toFloat(), yy.toFloat(), tt.toFloat(), .04f, BRANCO, surge.toFloat(), sombra = (tt * .1).toFloat(), corSombra = 0x99000000.toInt()) }
        if (x.contains("bolha")) cx(fl - z * .6, ft - z * .35, fr + z * .6, fb + z * .32, z * .8, corDest, surge)
        if (x.contains("vidro")) { cx(fl - z * .5, ft - z * .35, fr + z * .5, fb + z * .32, z * .5, BRANCO, .20 * surge); cx(fl - z * .5, ft - z * .35, fr + z * .5, fb + z * .32, z * .5, BRANCO, .55 * surge, tr = z * .035) }
        if (x.contains("blocos")) linF.forEachIndexed { k, f -> val u = sai3((t - pw[lin[k].ps[0].i].ini + .06) / .24); val c = if (lin[k].forte || lin.size == 1) corDest else TINTA; if (u > 0) cx(f[0] - z * .16, f[2] - z * .02, f[0] - z * .16 + (f[1] - f[0] + z * .32) * u, f[3] - z * .02, 0.0, c) }
        if (x.contains("papel")) linF.forEachIndexed { k, f -> val u = sai3((t - pw[lin[k].ps[0].i].ini + .06) / .2); if (u > 0) cx(f[0] - z * .3, f[2] - z * .14, f[0] - z * .3 + (f[1] - f[0] + z * .6) * u, f[3] + z * .1, z * .04, if (lin[k].ps.any { it.hl }) corDest else 0xFFF4F0E6.toInt(), 1.0, (acaso(k + n) - .5) * 3) }
        if (x.contains("trilho")) { val u = sai3((t - l.ini) / .7); for (yy in listOf(ft - z * .7, fb + z * .6)) cx(cx - W * .36 * u, yy, cx + W * .36 * u, yy + z * .06, 0.0, corDest, .9) }
        if (e.pinta == Pinta.ANDA) { val a = ps.first { it.i == agora }; val v = ps.firstOrNull { it.i == agora - 1 } ?: a; val u = if (v.li == a.li) sai3((t - pw[agora].ini + .03) / .16) else 1.0; val li = v.x + (a.x - v.x) * u; val re = v.x + v.w + (a.x + a.w - v.x - v.w) * u; cx(li - a.tam * .26, a.y - a.tam * .98, re + a.tam * .26, a.y + a.tam * .3, a.tam * .64, corDest, surge) }

        for (p in ps) {
            val w = pw[p.i]; val ini = if (e.juntas) l.ini else w.ini; val en = if (p.hl || e.f == null) e.entra else if (e.entra in listOf(Entra.ESTAMPA, Entra.CAI, Entra.GLITCH, Entra.VARRE, Entra.ABRE)) Entra.FOCO else e.entra
            val u = (t - ini + .04) / en.d; if (u <= 0) continue; val o = sai3(u)
            var a = min(1.0, u * 2.5); var dx = 0.0; var dy = 0.0; var ex = 1.0; var ey = 1.0; var g = e.gira; var borra = 0.0; var corte: FloatArray? = null; var txt = p.s; val T = p.tam
            fun abre(l: Double, tt: Double, r: Double, b: Double) { corte = floatArrayOf(l.toFloat(), tt.toFloat(), r.toFloat(), b.toFloat()) }
            if (u < 1) when (en) {
                Entra.SURGE -> a = o; Entra.SOBE -> { dy = T * .45 * (1 - o) }; Entra.DESCE -> dy = -T * .4 * (1 - o); Entra.LADO -> dx = -T * .8 * (1 - o); Entra.CLAREIA -> { a = o; borra = T * .04 * (1 - o) }
                Entra.PULA -> { val m = .55 + .45 * mola(u); ex = m; ey = m }; Entra.RAPIDO -> { val m = 1.18 - .18 * o; ex = m; ey = m }; Entra.FOCO -> { borra = T * .16 * (1 - o); val m = 1.06 - .06 * o; ex = m; ey = m; a = o }
                Entra.ESCREVE -> { txt = p.s.take(ceil(p.s.length * u).toInt().coerceIn(1, p.s.length)); a = 1.0 }; Entra.ONDA -> { dy = -T * .35 * sin(PI * u) * (1 - u * .4); g += 5 * sin(2 * PI * u) * (1 - u) }
                Entra.CAI -> { dy = -T * 1.6 * (1 - (if (u < .55) (u / .55).pow(2) else 1 - .12 * sin(PI * (u - .55) / .45))) }; Entra.ESTAMPA -> { val m = 1 + 1.1 * (1 - o); ex = m; ey = m; a = min(1.0, u * 1.6) }
                Entra.GLITCH -> { dx = T * .12 * (1 - u) * sin(u * 40) }; Entra.CORTA -> { dy = T * .9 * (1 - o); a = 1.0; abre(p.x - T * .2, p.y - T * 1.0, p.x + p.w + T * .3, p.y + T * .3) }
                Entra.ESTICA -> { ex = 1.0; ey = .2 + .8 * mola(u) }; Entra.VARRE -> { a = 1.0; abre(p.x - T, p.y - T * 1.3, p.x - T * .1 + (p.w + T * .3) * o, p.y + T * .5) }; Entra.ABRE -> { a = o; abre(p.x + p.w / 2 - (p.w / 2 + T * .1) * o, p.y - T * 1.3, p.x + p.w / 2 + (p.w / 2 + T * .1) * o, p.y + T * .5) }
            }
            val fechado = x.contains("tarja") || x.contains("papel") || x.contains("cartao") || x.contains("blocos") || x.contains("bolha"); val forte = if (e.f == null) p.hl else p.forte || e.forma == Forma.MISTO && p.hl || e.f != null && p.hl
            var cor = vis.base; var cor2: Int? = null; var deit = false; var neg = false; var som = T * .10; var cs = 0x99000000.toInt(); val mol = T * .16
            fun fundo(cc: Int, raio: Double, folga: Double = .16, g2: Double = 0.0) = cx(p.x - T * folga + dx, p.y - T * .90 + dy, p.x + p.w + T * folga + dx, p.y + T * .22 + dy, raio, cc, a, g2)
            when (e.pinta) {
                Pinta.NADA -> {}; Pinta.CHEIA -> if (forte || e.forma == Forma.UMA && p.hl) cor = corDest; Pinta.TUDO -> cor = corDest; Pinta.CINZA -> cor = if (p.hl || hl < 0) BRANCO else 0xFFB2B5BB.toInt()
                Pinta.CAIXA -> { val on = if (x.contains("segue")) p.i == agora else p.hl; if (on) { fundo(corDest, T * .16); cor = if (claro(corDest)) TINTA else BRANCO; som = 0.0 } }
                Pinta.MARCA -> if (p.hl) { val k = sai3((t - w.ini - .06) / .26); cx(p.x - T * .1, p.y - T * .82, p.x - T * .1 + (p.w + T * .2) * k, p.y + T * .18, T * .06, corDest, 1.0, -1.0); if (claro(corDest) && k > .5) { cor = TINTA; som = 0.0 } }
                Pinta.NEON -> if (forte) { out += Op.Texto(txt, p.fo, (p.x + dx).toFloat(), (p.y + dy).toFloat(), T.toFloat(), eEsp.toFloat(), corDest, (a * .9).toFloat(), (T * .05).toFloat(), (T * .13).toFloat(), larg = p.w.toFloat()); cor = mist(corDest, BRANCO, .72); som = T * .10; cs = corDest }
                Pinta.BRILHO -> if (forte) { out += Op.Texto(txt, p.fo, (p.x + dx).toFloat(), (p.y + dy).toFloat(), T.toFloat(), eEsp.toFloat(), corDest, (a * .8).toFloat(), 0f, (T * .15).toFloat(), larg = p.w.toFloat(), corte = corte); if (vis.cor2 != null) cor = corDest else { cor = mist(corDest, BRANCO, .25); cor2 = corDest } }
                Pinta.DEGRADE -> if (forte) { cor = corDest; cor2 = mist(corDest, 0xFFFF3D77.toInt(), .75); deit = true }; Pinta.VERTICAL -> if (forte) { cor = mist(corDest, BRANCO, .62); cor2 = corDest; cs = (corDest and 0xFFFFFF) or 0x99000000.toInt(); som = T * .16 }
                Pinta.CLARO -> if (forte) { cor = mist(corDest, BRANCO, .55); cor2 = corDest }; Pinta.METAL -> if (forte) { cor = 0xFFFDFDFD.toInt(); cor2 = mist(corDest, 0xFF6E7178.toInt(), .45) }
                Pinta.PALETA -> if (p.hl || w.texto.length > 6) cor = if (p.hl) corDest else PALETA[(w.origem + p.i) % PALETA.size]
                Pinta.ETIQUETA -> { fundo(BRANCO, T * .24, .34); cor = TINTA; som = 0.0 }
                Pinta.ACENDE -> { val on = w.ini - .03 <= t; if (!on) a *= .38 else if (!x.contains("branco") && p.i == agora) cor = corDest }
                Pinta.FOCO -> if (p.i != agora) { borra = max(borra, T * .035); a *= .55 } else cor = corDest
                Pinta.ANDA -> if (p.i == agora) { cor = if (claro(corDest)) TINTA else BRANCO; som = 0.0 }
                Pinta.NEG -> if (forte) { neg = true; som = 0.0 }; Pinta.PREENCHE -> {}
            }
            if (x.contains("tarja")) { cor = if (p.hl) corDest else TINTA; som = 0.0 }; if (x.contains("papel")) { cor = 0xFF16161A.toInt(); som = 0.0 }; if (x.contains("bolha")) { cor = if (claro(corDest)) TINTA else BRANCO; som = 0.0 }
            if (x.contains("blocos")) { cor = if ((lin[p.li].forte || lin.size == 1) && claro(corDest)) TINTA else BRANCO; som = 0.0 }
            if (x.contains("cartao")) { val c = when ((p.i + w.origem) % 3) { 0 -> corDest; 1 -> BRANCO; else -> TINTA }; g += (acaso(w.origem) - .5) * 9; val f = (1 - ex) * p.w / 2; cx(p.x - T * .2 + f, p.y - T * .95 + f * .3, p.x + p.w + T * .2 - f, p.y + T * .24 - f * .3, 0.0, c, a, g); cor = if (claro(c)) TINTA else BRANCO; som = 0.0 }
            val uf = ((t - w.ini - .10) / .32).coerceIn(0.0, 1.0); val dec = sai3(uf)
            if (p.hl && uf > 0) {
                if (x.contains("risco")) out += Op.Risco(floatArrayOf(p.x.toFloat(), (p.y + T * .16).toFloat(), (p.x + p.w * dec).toFloat(), (p.y + T * .13).toFloat()), (T * .075).toFloat(), corDest)
                if (x.contains("pincel")) { val q = FloatArray(26); for (i in 0..12) { q[2 * i] = (p.x - T * .12 + (p.w + T * .24) * dec * i / 12).toFloat(); q[2 * i + 1] = (p.y - T * .28 + T * .05 * sin(i * 1.7)).toFloat() }; out += Op.Risco(q, (T * .62).toFloat(), corDest, .92f); if (claro(corDest)) { cor = TINTA; som = 0.0 } }
                if (x.contains("circulo")) { val m = 44; val q = FloatArray(2 * (m + 1)); for (i in 0..m) { val an = -2.4 + 6.9 * dec * i / m; val r = 1 + .05 * sin(an * 2.3) + .03 * i / m; q[2 * i] = (p.x + p.w / 2 + (p.w / 2 + T * .34) * r * cos(an)).toFloat(); q[2 * i + 1] = (p.y - T * .33 + T * .72 * r * sin(an)).toFloat() }; out += Op.Risco(q, (T * .07).toFloat(), corDest) }
                if (x.contains("selecao")) { cx(p.x - T * .08, p.y - T * .92, p.x - T * .08 + (p.w + T * .16) * dec, p.y + T * .24, 0.0, corDest, .28); if (uf >= 1) for (q in listOf(p.x - T * .08 to p.y - T * .92, p.x + p.w + T * .08 to p.y + T * .24)) out += Op.Bola(q.first.toFloat(), q.second.toFloat(), (T * .075).toFloat(), corDest, 1f) }
                if (x.contains("orbita")) { val m = 60; val q = FloatArray(2 * (m + 1)); for (i in 0..m) { val an = -1.2 + 2 * PI * dec * i / m; val px = (p.w / 2 + T * .30) * cos(an); val py = T * .62 * sin(an); q[2 * i] = (p.x + p.w / 2 + px * .985 + py * .17).toFloat(); q[2 * i + 1] = (p.y - T * .32 - px * .10 + py).toFloat() }; out += Op.Risco(q, (T * .022).toFloat(), BRANCO, .9f, true); out += Op.Bola(q[2 * m], q[2 * m + 1], (T * .05).toFloat(), corDest, 1f) }
                if (x.contains("eco")) for (k in 1..3) { val v = ((t - w.ini - .05 * k) / .7).coerceIn(0.0, 1.0); val af = (1 - v) * .8 + .12; for (s in listOf(-1, 1)) out += Op.Texto(txt, p.fo, p.x.toFloat(), (p.y + s * k * T * .30 * sai3(v)).toFloat(), T.toFloat(), eEsp.toFloat(), corDest, (af / k).toFloat(), (T * .018).toFloat(), larg = p.w.toFloat()) }
                val E = T.toFloat(); val meioX = p.x + p.w / 2; val quique = mola(uf)
                // o ponto da marca, que pula no fim da palavra
                if (x.contains("ponto")) out += Op.Bola((p.x + p.w + T * .13).toFloat(), (p.y - T * .075 - T * .5 * sin(PI * min(1.0, uf * 1.15)) * (1 - uf)).toFloat(), (T * .085 * min(1.0, uf * 4)).toFloat(), if (e.id == "noir") corDest else LARANJA_PE, 1f)
                // cantos de visor de câmera que fecham em volta da palavra
                if (x.contains("colchete")) { val f = T * (.24 + .5 * (1 - dec)); val c = T * .24; val l = p.x - f; val r = p.x + p.w + f; val a0 = p.y - T * .76 - f * .8; val b0 = p.y + T * .06 + f * .8; for ((sx, sy) in listOf(1 to 1, -1 to 1, 1 to -1, -1 to -1)) { val qx = if (sx > 0) l else r; val qy = if (sy > 0) a0 else b0; out += Op.Risco(floatArrayOf(qx.toFloat(), (qy + sy * c).toFloat(), qx.toFloat(), qy.toFloat(), (qx + sx * c).toFloat(), qy.toFloat()), E * .036f, corDest, dec.toFloat()) } }
                if (x.contains("filete")) { val yy = p.y + T * .30; val m = p.w * .5 * dec; val g0 = T * .16; if (m > g0) for (sx in listOf(-1, 1)) out += Op.Risco(floatArrayOf((meioX + sx * g0).toFloat(), yy.toFloat(), (meioX + sx * m).toFloat(), yy.toFloat()), E * .022f, corDest); val z = T * .075 * dec; out += Op.Forma(floatArrayOf(meioX.toFloat(), (yy - z).toFloat(), (meioX + z).toFloat(), yy.toFloat(), meioX.toFloat(), (yy + z).toFloat(), (meioX - z).toFloat(), yy.toFloat()), corDest) }
                if (x.contains("ondinha")) { val m = 40; val q = FloatArray(2 * (m + 1)); for (i in 0..m) { val k = i / m.toDouble() * dec; q[2 * i] = (p.x + p.w * k).toFloat(); q[2 * i + 1] = (p.y + T * .27 + T * .055 * sin(k * p.w / T * 7 - t * 5)).toFloat() }; out += Op.Risco(q, E * .055f, corDest, .95f) }
                if (x.contains("rabisco")) { val m = 36; val q = FloatArray(2 * (m + 1)); for (i in 0..m) { val k = i / m.toDouble() * dec * 3; val v = k.toInt(); val fr = (k - v).let { if (v % 2 == 0) it else 1 - it }; q[2 * i] = (p.x - T * .04 + (p.w + T * .08) * (fr * (1 - .10 * v) + .06 * v)).toFloat(); q[2 * i + 1] = (p.y + T * (.17 + .085 * k + .02 * sin(k * 9))).toFloat() }; out += Op.Risco(q, E * .05f, corDest) }
                if (x.contains("fagulha")) for (k in 0..6) { val v = ((t - w.ini - .06 * k) / 1.1); if (v <= 0 || v >= 1) continue; val a1 = acaso(k * 7 + w.origem); out += Op.Bola((p.x + p.w * (.08 + .84 * a1) + T * .10 * sin(v * 6 + k)).toFloat(), (p.y - T * .35 - T * 1.0 * v).toFloat(), (T * (.030 + .022 * acaso(k + 3)) * (1 - v)).toFloat(), if (k % 2 == 0) corDest else 0xFFFFE2A0.toInt(), (1 - v).toFloat().coerceAtLeast(.5f)) }
                if (x.contains("estrelas")) { val pp = listOf(Triple(.66, -1.10, .10), Triple(1.0, -.94, .16), Triple(.0, .20, .09), Triple(.12, .40, .055)); val px = pp.map { (p.x + p.w * it.first).toFloat() to (p.y + T * it.second).toFloat() }; if (dec > .3) out += Op.Risco(floatArrayOf(px[0].first, px[0].second, px[0].first + (px[1].first - px[0].first) * dec.toFloat(), px[0].second + (px[1].second - px[0].second) * dec.toFloat()), E * .013f, corDest, .7f, true); pp.forEachIndexed { k, q -> val v = mola((t - w.ini - .10 - k * .09) / .5); if (v > 0) { val r = T * q.third * v * (1 + .10 * sin(t * 3 + k * 2)); val i0 = r * .22; val fs = FloatArray(16); for (j in 0..7) { val an = PI / 4 * j; val rr = if (j % 2 == 0) r else i0; fs[2 * j] = (px[k].first + rr * cos(an)).toFloat(); fs[2 * j + 1] = (px[k].second + rr * sin(an)).toFloat() }; out += Op.Forma(fs, corDest) } } }
            }
            val X = (p.x + dx).toFloat(); val Y = (p.y + dy).toFloat(); val TT = T.toFloat(); val EE = eEsp.toFloat(); val gg = g.toFloat(); val exx = ex.toFloat(); val eyy = ey.toFloat(); val ww = p.w.toFloat(); val aa = a.toFloat()
            fun texto(c: Int, al: Float = aa, tr: Double = 0.0, ddx: Double = 0.0, ddy: Double = 0.0, s: Double = 0.0, ss: Int = 0, c2: Int? = null, ct: FloatArray? = corte) { out += Op.Texto(txt, p.fo, X + ddx.toFloat(), Y + ddy.toFloat(), TT, EE, c, al, tr.toFloat(), borra.toFloat(), s.toFloat(), ss, c2, deit, gg, exx, eyy, ww, ct, neg, x.contains("inclina") && forte) }
            if (x.contains("contorno")) { texto(PRETO, tr = T * .17, s = T * .08, ss = cs); som = 0.0 }
            if (x.contains("relevo")) { val f = mist(cor, PRETO, .62); for (k in 7 downTo 1) texto(f, ddx = T * .011 * k, ddy = T * .013 * k); som = 0.0 }
            if (en == Entra.GLITCH && p.hl) { val v = if (u < 1) T * .10 * (1 - u) else T * .022; texto(0xFF00E5FF.toInt(), aa * .8f, ddx = -v); texto(0xFFFF2D6B.toInt(), aa * .8f, ddx = v); som = 0.0 }
            if (e.pinta == Pinta.PREENCHE) { val k = ((t - w.ini) / max(.12, w.fim - w.ini)).coerceIn(0.0, 1.0); texto(BRANCO, aa * (if (e.juntas) .5f else .85f), s = mol, ss = cs); if (k > 0) texto(corDest, 1f, ct = floatArrayOf((p.x - T * .1).toFloat(), (p.y - T * 1.2).toFloat(), (p.x + p.w * k + (if (k >= 1) T * .2 else 0.0)).toFloat(), (p.y + T * .5).toFloat())) }
            else if (x.contains("vazada") && !forte) texto(cor, tr = T * .035, s = som, ss = cs)
            else if (vis.cor2 != null && cor == corDest) { texto(corDest, s = if (fechado) 0.0 else som, ss = cs, c2 = vis.cor2); (out.last() as? Op.Texto)?.ang = vis.ang } else texto(cor, s = if (fechado) 0.0 else som, ss = cs, c2 = cor2)
        }
        return out
    }
    fun assenta(l: Legenda) = l.palavras.last().ini + 1.5

    /** o que cobre o quadro: passagens e barras de cinema (fica embaixo da legenda) */
    fun cobre(q: Quadro, m: Modelo, W: Int, H: Int): List<Op> { val out = mutableListOf<Op>(); val w = W.toFloat(); val h = H.toFloat(); val some = (1 - q.p).toFloat(); val sai = sai3(q.p).toFloat()
        when (q.passagem) {
            Passagem.FLASH -> out += Op.Caixa(0f, 0f, w, h, 0f, BRANCO, .85f * some * some); Passagem.CLARAO -> out += Op.Caixa(0f, 0f, w, h, 0f, mist(m.cor, BRANCO, .55), .6f * some)
            Passagem.LUZ -> { val c = w * (-.3f + 1.6f * q.p.toFloat()); for (k in 3 downTo 1) out += Op.Bola(c, h * .38f, w * .30f * k, if (k == 1) 0xFFFFE2B8.toInt() else 0xFFFF9A45.toInt(), .20f * sin(PI * q.p).toFloat()) }
            Passagem.VARRE -> { val a = w * (-.4f + 1.8f * sai); out += Op.Caixa(a, 0f, a + w * .4f * some + 2, h, 0f, m.cor, .95f) }
            Passagem.IRIS -> out += Op.Bola(w / 2, h * .42f, hypot(w, h) * .62f * sai, PRETO, 1f, true)
            Passagem.CORTINA -> { out += Op.Caixa(0f, 0f, w / 2 * some * some, h, 0f, PRETO); out += Op.Caixa(w - w / 2 * some * some, 0f, w, h, 0f, PRETO) }
            Passagem.PERSIANA -> for (k in 0 until 8) out += Op.Caixa(0f, h * k / 8, w, h * k / 8 + h / 8 * some, 0f, TINTA); else -> {}
        }
        if (m.barras) { val b = h * if (H > W) .085f else .11f; out += Op.Caixa(0f, 0f, w, b, 0f, PRETO); out += Op.Caixa(0f, h - b, w, h, 0f, PRETO) }
        return out }
}
