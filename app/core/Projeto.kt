package proedit.core

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** Tudo que a pessoa pode mudar num vídeo. Não conhece Android: dá para testar no computador. */
class Projeto(val fala: List<Palavra>, volume: FloatArray, val duracao: Double) {
    val vol = FloatArray(volume.size) { (volume[it] * 2).toInt() / 2f }   // mesma precisão do arquivo salvo: o que se vê é o que se exporta
    var video = ""; var nome = ""
    var motor = Motor(fala); private set
    val correcoes = mutableMapOf<Int, String>()
    val pontaIni = mutableMapOf<Int, Double>()     // 1ª palavra do trecho -> segundos (negativo = começa antes)
    val pontaFim = mutableMapOf<Int, Double>()     // última palavra do trecho -> segundos (positivo = termina depois)
    /** cor do destaque: 0 a do modelo, depois as cores prontas, depois os degradês. corTexto: 0 branco, depois as cores prontas. */
    var cor = 0; var corTexto = 0; var tamanho = 0.0; var altura = 0.0; var lado = 0.0; var espaco = 0.0; var legendaLigada = true
    var segundosTranscricao = 0.0
    var modelo = "normal"; var estilo = ""       // estilo vazio = o do modelo
    /** legenda básica misturada com animada: estilos de cada lado (quantos quiser), quanto do tempo é animado (0 a 100), em que momentos, e o que a pessoa marcou à mão */
    var misto = false; var basicas: List<String> = emptyList(); var fortes: List<String> = emptyList(); var quanto = 35; var ondes = Enfase.TODOS; val forca = mutableMapOf<Int, Int>()
    /** 0 só básica, 1 só animada, 2 mistura das duas */
    val modo get() = if (misto) 2 else if (estilo.ifEmpty { mod.legenda } in Enfase.BASICOS) 0 else 1
    /** estilo que este modelo usa em cada jeito; vazio = o próprio do modelo */
    fun estiloNoModo(m: Modelo, k: Int): String = when (k) { 0 -> if (m.legenda in Enfase.BASICOS && m.fortes.isEmpty()) "" else m.calma?.takeIf { it in Enfase.BASICOS } ?: "simples"; else -> if (m.legenda in Enfase.ANIMADOS) "" else m.fortes.firstOrNull { it in Enfase.ANIMADOS } ?: "destaque" }
    fun poeModo(k: Int) { if (k == 2) ligaMisto() else { misto = false; estilo = estiloNoModo(mod, k) } }
    /** troca o modelo sem mudar o jeito da legenda que a pessoa escolheu */
    fun usaNoModo(id: String) { val k = modo; modelo = Modelos.de(id).id; if (k == 2) { estilo = ""; basicas = emptyList(); fortes = emptyList(); ligaMisto() } else { misto = false; estilo = estiloNoModo(mod, k) } }
    /** LUT do vídeo inteiro: não toca na legenda */
    var lut = 0; var lutForca = 0.0
    /** o ajuste de cor do vídeo inteiro: os mesmos números da edição manual */
    val grade = Peca(0, Tipo.VIDEO); val corMexida get() = lut > 0 || Cor.mexida(grade)
    /** LUT e ajuste numa peça só */
    val tinta get() = grade.copia().also { it.filtro = lut; it.fForca = lutForca }
    /** música de fundo: arquivo, de que ponto dela começa, volume na tela e quanto demora para entrar e sair */
    var musica = ""; var nomeMusica = ""; var musDur = 0.0; var musDe = 0.0; var musVol = 30; var musEntra = 1.0; var musSai = 2.5; var musNivel = -14.0
    /** volume da fala em dB, nas partes em que a pessoa está mesmo falando; música e efeitos se ajustam a ela */
    val nivelVoz: Double by lazy { val l = vol.filter { it > -75 }.sorted(); if (l.size < 50) -20.0 else l[(l.size * .85).toInt()].toDouble().coerceIn(-45.0, -8.0) }
    val escalaVoz get() = 10.0.pow((nivelVoz + 18) / 20).coerceIn(.12, 1.3)
    val volumeMusica get() = MusicaDeFundo.volume(musVol, nivelVoz, musNivel)
    fun trilhaSonora(total: Double) = if (musica.isEmpty() || musVol <= 0) emptyList() else MusicaDeFundo.partes(musDur, musDe, total, musEntra, musSai)
    /** motion graphics: as cartelas, o jeito que vale para todas (menos as que a pessoa mudou uma a uma) e se a legenda sai enquanto elas aparecem */
    val motion = ArrayList<Cartela>(); var motionLook = Look(); var motionLigado = true; var motionVisto = false; var motionQuanto = 0; var motionSemLegenda = true
    /** cor escolhida à mão (0 = vale a lista): destaque, segunda cor do degradê, direção dele, e cor do texto básico */
    var livre = 0; var livre2 = 0; var grau = 90.0; var livreTexto = 0
    /** efeitos sonoros nas transições e nas legendas de impacto; volume de 0 a 100 */
    var sons = false; var volSons = 50
    fun ligaMisto() { misto = true; if (basicas.isEmpty()) basicas = listOf(mod.calma?.takeIf { it in Enfase.BASICOS } ?: "simples"); if (fortes.isEmpty()) fortes = (mod.fortes + mod.legenda + (if (estilo.isEmpty()) emptyList() else listOf(estilo)) + listOf("destaque", "marca", "elegante")).filter { it in Enfase.ANIMADOS }.distinct().take(3) }
    /** legendas prontas para desenhar, cada uma com o estilo dela */
    fun plano(tr: List<Trecho>): Enfase.Plano { val ls = legendas(tr); if (misto) return Enfase.plano(ls, fala, vol, quanto / 100.0, ondes, forca, basicas, fortes); return Enfase.Plano(ls, Arte.estilos(ls, mod, estilo), BooleanArray(ls.size), IntArray(ls.size)) }
    /** antes de montar: frases de exemplo, no estilo escolhido, para ver no próprio vídeo como a legenda vai ficar. Elas dão a volta enquanto o vídeo toca */
    fun exemplos(ate: Double): List<Pair<Legenda, Estilo>> { if (!legendaLigada) return emptyList(); val o = ArrayList<Pair<Legenda, Estilo>>(); var t = .15; var n = 0; while (t < ate && n < 400) { val (s, f) = FRASES[n % FRASES.size]; val ws = s.split(' '); val l = Legenda(ws.mapIndexed { i, w -> PalavraLegenda(w, t + i * .30, t + i * .30 + .27, i == f, n * 5 + i) }); o += l to l.estiloDeExemplo(f >= 0, n); t += ws.size * .30 + .60; n++ }; return o }
    private fun Legenda.estiloDeExemplo(forte: Boolean, n: Int): Estilo = if (misto) (if (forte) Estilos.de((fortes.ifEmpty { mod.fortes }.ifEmpty { listOf(mod.legenda) }).let { it[n / 2 % it.size] }) else Estilos.de(basicas.firstOrNull() ?: "simples")) else if (estilo.isNotEmpty()) Estilos.de(estilo) else Estilos.de(if (mod.fortes.isEmpty()) mod.legenda else if (forte) mod.fortes[n / 2 % mod.fortes.size] else mod.calma ?: mod.legenda)
    /** o exemplo que está na tela em t segundos */
    fun exemplo(t: Double, w: Int, h: Int, mede: (String, Fo, Float, Float) -> Float): List<Op> { val ls = exemplos(volta + .1); if (ls.isEmpty()) return emptyList(); val u = t % volta; val i = Arte.qual(ls.map { it.first }, u); if (i < 0) return emptyList(); return Arte.desenhar(ls[i].first, ls[i].second, u, w, h, visual, 1.0, mede) }
    /** a legenda onde esta palavra aparece está animada? */
    fun animada(i: Int): Boolean { val x = plano(pedacos().map { it.t }); val k = x.legs.indexOfFirst { l -> l.palavras.any { it.origem == i } }; return k >= 0 && x.animadas[k] }
    /** a pessoa decidiu: anima (com esta palavra em destaque) ou deixa básica */
    fun anima(i: Int, sim: Boolean) { val x = legendas(pedacos().map { it.t }).firstOrNull { l -> l.palavras.any { it.origem == i } }; x?.palavras?.forEach { forca.remove(it.origem) }; forca[i] = if (sim) 1 else -1 }
    val mod get() = Modelos.de(modelo)
    /** ainda sem edição: a pessoa está escolhendo como quer, e o vídeo aparece inteiro, sem corte nem legenda */
    val cru get() = fala.isEmpty()
    /** traz para este projeto, já transcrito, tudo que foi escolhido antes */
    fun aplica(plano: Projeto) { video = plano.video; nome = plano.nome; plano.escolhas().lines().filter { it.isNotEmpty() && it[0] != 'b' }.forEach(::linha); refazMotor(); liga(); motion.clear(); motionVisto = true; if (motionQuanto > 0) motion += Motion.sugere(this, motionQuanto) }
    private val deg get() = Arte.DEGRADES.getOrNull(cor - Arte.CORES.size)?.second
    val corDest get() = if (livre != 0) livre else deg?.first ?: Arte.CORES[cor.coerceIn(0, Arte.CORES.lastIndex)].let { if (it == 0) mod.cor else it }
    val visual get() = Visual(corDest, if (livre != 0) livre2.takeIf { it != 0 } else deg?.second, if (livreTexto != 0) livreTexto else if (corTexto == 0) -1 else Arte.CORES[corTexto.coerceIn(1, Arte.CORES.lastIndex)], tamanho, altura, lado, espaco, grau)

    class Pedaco(val t: Trecho, val primeira: Int, val ultima: Int)

    var op = Opcoes(); private set
    fun analisar() { motor = Motor(fala, op.ajustes).analisar(); liga() }
    /** troca as opções guardando os cortes feitos à mão, as correções e as pontas */
    fun opcoes(o: Opcoes) { val antes = op; op = o; refazMotor(); if (antes.repeticoes != o.repeticoes || antes.vicios != o.vicios) liga() }
    private fun refazMotor() { val c = motor.cortes.toList(); motor = Motor(fala, op.ajustes); motor.cortes += c }
    private fun liga() { for (c in motor.cortes) when (c.motivo) { Motivo.MANUAL -> {}; Motivo.VICIO -> c.ativo = op.vicios; else -> c.ativo = op.repeticoes } }
    fun usa(id: String) { modelo = Modelos.de(id).id; estilo = ""; misto = false }
    fun fora(i: Int) = motor.cortes.any { it.ativo && i in it.palavras }
    fun motivo(i: Int) = motor.cortes.firstOrNull { it.ativo && i in it.palavras }?.motivo

    fun cortar(r: IntRange) { motor.cortes += Corte(motor.cortes.size, r, Motivo.MANUAL) }
    /** traz de volta o corte inteiro onde a palavra está; devolve o que voltou */
    fun trazer(i: Int): IntRange? {
        val cs = motor.cortes.filter { it.ativo && i in it.palavras }; if (cs.isEmpty()) return null
        cs.forEach { it.ativo = false }
        return cs.minOf { it.palavras.first }..cs.maxOf { it.palavras.last }
    }

    fun pedacos(): List<Pedaco> {
        if (cru) return listOf(Pedaco(Trecho(0.0, duracao), 0, -1))
        val base = motor.trechos(if (op.silencios) vol else null, duracao); val fica = fala.indices.filter { !fora(it) }
        val out = mutableListOf<Pedaco>(); var k = 0
        for (t in base) {
            val a = k; while (k < fica.size && meio(fica[k]) <= t.fim) k++
            if (k > a) out += Pedaco(t, fica[a], fica[k - 1])
        }
        junta(out)
        val ini = DoubleArray(out.size); val fim = DoubleArray(out.size)
        for (i in out.indices) { val p = out[i]   // a ponta nunca passa do meio da palavra que fica
            ini[i] = (p.t.ini + (pontaIni[p.primeira] ?: 0.0)).coerceIn(0.0, max(0.0, meio(p.primeira) - 0.02))
            fim[i] = (p.t.fim + (pontaFim[p.ultima] ?: 0.0)).coerceIn(meio(p.ultima) + 0.02, max(meio(p.ultima) + 0.02, duracao))
        }
        val r = mutableListOf<Pedaco>()
        for (i in out.indices) {
            val u = r.lastOrNull()
            // duas pontas que se cruzam viram um trecho só: nada toca duas vezes
            if (u != null && ini[i] <= u.t.fim + 0.02) r[r.lastIndex] = Pedaco(Trecho(u.t.ini, max(u.t.fim, fim[i])), u.primeira, out[i].ultima)
            else r += Pedaco(Trecho(ini[i], fim[i]), out[i].primeira, out[i].ultima)
        }
        return r
    }
    /** desfaz os cortes de pausa que só picotam: os que tiram quase nada e os que deixam um trecho curtinho. Corte de palavra nunca é desfeito. */
    private fun junta(l: MutableList<Pedaco>) {
        if (!op.silencios) return
        fun une(i: Int) { val a = l[i]; val b = l.removeAt(i + 1); l[i] = Pedaco(Trecho(a.t.ini, b.t.fim), a.primeira, b.ultima) }
        fun soPausa(i: Int) = l[i + 1].primeira == l[i].ultima + 1
        fun tira(i: Int) = l[i + 1].t.ini - l[i].t.fim
        var i = 0; while (i < l.size - 1) if (soPausa(i) && tira(i) < op.minimo) une(i) else i++
        while (true) { val c = l.indices.filter { l[it].t.dur < op.curto }.flatMap { listOf(it - 1, it) }.filter { it in 0 until l.size - 1 && soPausa(it) && tira(it) < 1.0 }.minByOrNull { tira(it) } ?: break; une(c) }
    }
    private fun meio(i: Int) = (fala[i].ini + fala[i].fim) / 2
    /** a transcrição em blocos, uma frase por bloco, no máximo umas 14 palavras */
    val blocos: List<IntRange> by lazy {
        val out = mutableListOf<IntRange>(); var a = 0
        for (i in fala.indices) { val n = i - a + 1; val fim = i == fala.lastIndex; val pausa = if (fim) 9.0 else fala[i + 1].ini - fala[i].fim; val f = fala[i].texto.last()
            if (fim || f in ".?!" && n >= 3 || pausa > 0.6 && n >= 4 || n >= 9 && (f == ',' || pausa > 0.25) || n >= 14) { out += a..i; a = i + 1 } }
        out }
    fun texto(i: Int) = correcoes[i] ?: fala[i].texto
    /** palavras do bloco que aparecem na legenda (nem cortadas, nem apagadas) */
    fun visiveis(b: IntRange) = b.filter { !fora(it) && texto(it).isNotBlank() }

    /** de qual palavra falada é cada palavra escrita. Quem não casa fica com a vizinha. */
    fun casa(ids: List<Int>, novas: List<String>): IntArray {
        val n = ids.size; val m = novas.size; if (n == 0 || m == 0) return IntArray(m) { -1 }
        val a = ids.map { normal(texto(it)) }; val b = novas.map(::normal); val c = Array(n + 1) { IntArray(m + 1) }
        fun troca(x: String, y: String) = if (x == y) 0 else if (x.isNotEmpty() && y.isNotEmpty() && (x[0] == y[0] || x.last() == y.last())) 3 else 4
        for (i in 0..n) for (j in 0..m) c[i][j] = if (i == 0) j * 3 else if (j == 0) i * 3 else minOf(c[i - 1][j - 1] + troca(a[i - 1], b[j - 1]), c[i - 1][j] + 3, c[i][j - 1] + 3)
        val r = IntArray(m) { -1 }; var i = n; var j = m
        while (j > 0) { if (i > 0 && c[i][j] == c[i - 1][j - 1] + troca(a[i - 1], b[j - 1])) { r[--j] = ids[--i] } else if (i > 0 && c[i][j] == c[i - 1][j] + 3) i-- else j-- }
        for (k in 1 until m) if (r[k] < 0) r[k] = r[k - 1]; for (k in m - 2 downTo 0) if (r[k] < 0) r[k] = r[k + 1]
        if (r[0] < 0) r.fill(ids[0]); return r
    }
    /** a pessoa escreveu direto no bloco: passa o texto novo para as palavras. O tempo de cada uma não muda; palavra apagada só some da legenda. */
    fun escreve(ids: List<Int>, novo: String): IntArray {
        if (ids.isEmpty()) return IntArray(0)
        val ns = novo.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }; val r = casa(ids, ns); val junta = ids.associateWith { mutableListOf<String>() }
        ns.forEachIndexed { k, s -> junta[r[k]]!! += s }
        for ((i, l) in junta) { val t = l.joinToString(" "); if (t == fala[i].texto) correcoes.remove(i) else correcoes[i] = t }
        return r
    }
    fun legendas(tr: List<Trecho>) = motor.legendas(tr, correcoes)

    fun salvar(): String = buildString {
        append("proedit 1\n"); append("v ").append(video).append('\n'); append("n ").append(limpo(nome)).append('\n')
        append("d $duracao $segundosTranscricao\n");
        for (p in fala) append("w ${p.ini} ${p.fim} ${p.conf} ${limpo(p.texto)}\n")
        append(estado())
        append("s "); for (x in vol) append((x * 2).toInt()).append(' '); append('\n')
    }
    private fun escolhas() = "m $modelo ${estilo.ifEmpty { "-" }}\no ${op.salvar()}\na $cor $corTexto $tamanho $altura $lado $espaco ${if (legendaLigada) 1 else 0}\nx ${if (misto) 1 else 0} $quanto $ondes ${basicas.joinToString(",").ifEmpty { "-" }} ${fortes.joinToString(",").ifEmpty { "-" }}\nz ${if (sons) 1 else 0} $volSons\nl $lut $lutForca\ng ${Cor.TUDO.filter { grade.v[it] != 0.0 && it != Peca.UMA + 10 }.joinToString(" ") { "$it=${grade.v[it]}" }}\nk $livre $livre2 $grau $livreTexto\ny $musDe $musDur $musVol $musEntra $musSai $musNivel ${Peca.prende(musica).ifEmpty { "-" }} ${limpo(nomeMusica)}\nh ${if (motionLigado) 1 else 0} ${if (motionVisto) 1 else 0} $motionQuanto ${if (motionSemLegenda) 1 else 0} ${motionLook.salvar()}\n" + motion.joinToString("") { "b ${limpo(it.salvar())}\n" }
    /** tudo que muda na edição: é também o que o "desfazer" guarda */
    fun estado(): String = buildString {
        append(escolhas())
        for (c in motor.cortes) append("c ${c.palavras.first} ${c.palavras.last} ${c.motivo} ${if (c.ativo) 1 else 0}\n")
        for ((i, t) in correcoes) append("t $i ${limpo(t)}\n")
        for ((i, d) in pontaIni) append("i $i $d\n"); for ((i, d) in pontaFim) append("f $i $d\n"); for ((i, d) in forca) append("r $i $d\n")
    }
    fun voltar(e: String) { motor.cortes.clear(); correcoes.clear(); pontaIni.clear(); pontaFim.clear(); forca.clear(); motion.clear(); e.lines().forEach(::linha); refazMotor() }
    private fun linha(l: String) {
        val p = l.split(' ')
        when (p[0]) {
            "m" -> { modelo = Modelos.de(p[1]).id; estilo = p[2].takeIf { it != "-" } ?: "" }
            "o" -> op = Opcoes.ler(l.drop(2))
            "a" -> { cor = p[1].toInt(); corTexto = p[2].toInt(); val q = p.subList(3, 7).map { it.toDouble().coerceIn(-1.0, 1.0) }; tamanho = q[0]; altura = q[1]; lado = q[2]; espaco = q[3]; legendaLigada = p[7] == "1" }
            "e" -> { cor = p[1].toInt(); tamanho = doubleArrayOf(-0.32, 0.0, 0.25)[p[2].toInt().coerceIn(0, 2)]; legendaLigada = p[4] == "1" }   // versões até a 0.5
            "c" -> motor.cortes += Corte(motor.cortes.size, p[1].toInt()..p[2].toInt(), Motivo.valueOf(p[3]), p[4] == "1")
            "t" -> correcoes[p[1].toInt()] = l.split(' ', limit = 3)[2]
            "i" -> pontaIni[p[1].toInt()] = p[2].toDouble()
            "x" -> { misto = p[1] == "1"; quanto = p[2].toInt().coerceIn(0, 100); ondes = p[3].toInt(); fun l(s: String) = s.split(',').filter { q -> Estilos.todos.any { it.id == q } }
            basicas = l(p[4]); fortes = l(p[5]) }
            "z" -> { sons = p[1] == "1"; volSons = p[2].toInt().coerceIn(0, 100) }
            "h" -> { motionLigado = p[1] == "1"; motionVisto = p[2] == "1"; motionQuanto = p[3].toInt(); motionSemLegenda = p[4] == "1"; motionLook = Look.ler(p[5]) }
            "b" -> motion += Cartela.ler(l.drop(2))
            "l" -> { lut = p[1].toInt().coerceIn(0, Cor.FILTROS.lastIndex); lutForca = p[2].toDouble().coerceIn(-1.0, 1.0) }
            "g" -> { for (i in Cor.TUDO) grade.v[i] = 0.0; for (x in p.drop(1)) if ('=' in x) { val i = x.substringBefore('=').toInt(); if (i in Cor.TUDO) grade.v[i] = x.substringAfter('=').toDouble() } }
            "k" -> { livre = p[1].toInt(); livre2 = p[2].toInt(); grau = p[3].toDouble(); livreTexto = p[4].toInt() }
            "y" -> { musDe = p[1].toDouble(); musDur = p[2].toDouble(); musVol = p[3].toInt().coerceIn(0, 100); musEntra = p[4].toDouble(); musSai = p[5].toDouble(); musNivel = p[6].toDouble(); musica = if (p[7] == "-") "" else Peca.solta(p[7]); nomeMusica = p.drop(8).joinToString(" ") }
            "r" -> forca[p[1].toInt()] = p[2].toInt()
            "f" -> pontaFim[p[1].toInt()] = p[2].toDouble()
        }
    }
    companion object {
        private val FRASES = listOf("É assim que a tua" to -1, "legenda vai ficar" to 0, "Muda o estilo" to 2, "e vê aqui na hora" to -1); private val volta = FRASES.sumOf { it.first.split(' ').size * .30 + .60 }
        private fun limpo(s: String) = s.replace('\n', ' ').replace('\r', ' ')
        fun abrir(s: String): Projeto {
            val ls = s.lines(); require(ls[0] == "proedit 1") { "projeto de outra versão" }
            val ws = mutableListOf<Palavra>(); var vol = FloatArray(0); var d = listOf("0", "0"); var v = ""; var n = ""
            for (l in ls) when {
                l.startsWith("w ") -> l.split(' ', limit = 5).let { ws += Palavra(it[4], it[1].toDouble(), it[2].toDouble(), it[3].toDouble()) }
                l.startsWith("s ") -> vol = l.drop(2).trim().split(' ').filter { it.isNotEmpty() }.let { q -> FloatArray(q.size) { q[it].toFloat() / 2 } }
                l.startsWith("d ") -> d = l.drop(2).split(' ')
                l.startsWith("v ") -> v = l.drop(2)
                l.startsWith("n ") -> n = l.drop(2)
            }
            return Projeto(ws, vol, d[0].toDouble()).apply {
                video = v; nome = n; segundosTranscricao = d[1].toDouble();
                ls.forEach { if (it.length > 1 && it[0] in "moaectifxrzlkyhbg" && it[1] == ' ') linha(it) }; refazMotor()
            }
        }
    }
}

/** tempo do vídeo pronto -> tempo do original, e o contrário */
class Mapa(val tr: List<Trecho>) {
    val base = DoubleArray(tr.size + 1).also { b -> tr.forEachIndexed { i, t -> b[i + 1] = b[i] + t.dur } }
    val total get() = base.last()
    fun original(t: Double): Double {
        if (tr.isEmpty()) return 0.0
        var i = 0; while (i < tr.lastIndex && t >= base[i + 1]) i++
        return min(tr[i].ini + t - base[i], tr[i].fim)
    }
    fun pronto(o: Double): Double { for (i in tr.indices) { if (o < tr[i].ini) return base[i]; if (o < tr[i].fim) return base[i] + o - tr[i].ini }; return total }
}
