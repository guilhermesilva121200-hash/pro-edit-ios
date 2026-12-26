package proedit.core

import kotlin.math.*

/** Os momentos fortes da fala, e o que acontece neles: a câmera se mexe e um efeito sonoro toca. Fora deles a imagem fica na escala normal e em silêncio. */
object Impacto {
    /** t = quando a palavra forte começa, no vídeo pronto; fim = quando a legenda dela acaba */
    class M(val t: Double, val fim: Double, val v: Double, val motivo: Int, val palavra: String)
    /** t = quando o som começa; volume já com a escolha da pessoa */
    class Golpe(val t: Double, val som: Int, val volume: Double)

    /** com legenda misturada valem as animadas; com um estilo só, as falas mais fortes */
    fun momentos(p: Projeto, pl: Enfase.Plano): List<M> { val ls = pl.legs; if (ls.isEmpty()) return emptyList(); val ns = Enfase.notas(ls, p.fala, p.vol, p.ondes); val an = if (p.misto) pl.animadas else Enfase.escolhe(ls, ns, .22, emptyMap())
        return ls.indices.filter { an[it] }.map { i -> val l = ls[i].palavras; val d = l.indexOfFirst { it.destaque }; val w = l[if (d >= 0) d else ns[i].palavra.coerceIn(0, l.lastIndex)]; M(w.ini, l.last().fim, ns[i].v, ns[i].motivo, normal(w.texto)) } }

    private enum class Jeito { IN, EMPURRA, OUT, SOCO }
    private const val PARTE = .54   // quanto do vídeo fica com ênfase; o resto fica na escala normal
    /** todas as falas com a nota de cada uma: t = palavra mais forte, fim = onde a frase dela acaba. As legendas animadas valem mais */
    fun enfases(p: Projeto, pl: Enfase.Plano): List<M> { val ls = pl.legs; if (ls.isEmpty()) return emptyList(); val ns = Enfase.notas(ls, p.fala, p.vol, p.ondes); val fortes = if (p.misto) pl.animadas else Enfase.escolhe(ls, ns, .22, emptyMap())
        return ls.indices.map { i -> val l = ls[i].palavras; val d = l.indexOfFirst { it.destaque }; val w = l[if (d >= 0 && pl.animadas[i]) d else ns[i].palavra.coerceIn(0, l.lastIndex)]; var k = i; while (k < ls.lastIndex && ls[k].palavras.last().let { u -> u.texto.lastOrNull()?.let { it in ".?!" } != true && ls[k + 1].palavras.first().ini - u.fim < .5 && ls[k + 1].palavras.last().fim - w.ini < 4.6 }) k++
            M(w.ini, max(l.last().fim, ls[k].palavras.last().fim), ns[i].v + if (fortes[i]) .5 else 0.0, ns[i].motivo, normal(w.texto)) } }

    /** pontos do zoom (tempo, escala). As falas mais fortes ganham ênfase primeiro, até dar perto de metade do vídeo; entre uma e outra a câmera descansa na escala normal.
     *  O jeito depende da fala: aproxima com o que está sendo dito, dá um soco na palavra muito forte, e abre quando a ideia termina. Quando dá, a volta se esconde num corte */
    fun zoom(ms: List<M>, cortes: DoubleArray, total: Double, op: Opcoes): List<DoubleArray> { if (op.zoom == 0 || ms.isEmpty() || total < 1.5) return emptyList(); val alto = op.zoomMax; class J(val a: Double, val f: Double, val corte: Boolean, val m: M); val js = ArrayList<J>(); var soma = 0.0; val folga = .9
        fun janela(m: M, longa: Boolean): J? { val a = max(.05, m.t - .08); if (a > total - 1.2) return null; var f = m.fim.coerceIn(a + 1.5, a + if (longa) 4.8 else 3.4); val c = cortes.filter { it > a + 1.1 && it < total - .3 && it > f - .8 && it < f + 1.1 }.minByOrNull { abs(it - f) }; if (c != null) f = c; if (f > total - .7) f = total; return J(a, f, c != null, m) }
        for (longa in listOf(false, true)) for (m in ms.sortedByDescending { it.v }) { if (soma >= PARTE * total - .4) break; if (m.v < .05 || js.any { it.m === m }) continue; val j = janela(m, longa) ?: continue; val d = j.f - j.a; if (soma + d * .6 > PARTE * total && js.isNotEmpty()) continue; if (js.any { j.a < it.f + folga && it.a < j.f + folga }) continue; js += j; soma += d }
        if (js.isEmpty()) return emptyList(); js.sortBy { it.a }; val vs = js.map { it.m.v }.sorted(); val muito = vs[((vs.size - 1) * .7).toInt()]; val out = ArrayList<DoubleArray>(); fun no(t: Double, z: Double) { val u = out.lastOrNull(); if (u == null || t > u[0] + 1e-6) out += doubleArrayOf(t, z) }; no(0.0, 1.0); var ult: Jeito? = null; var igual = 0; var giro = 0
        for (j in js) { val op1 = when { op.zoom == 3 -> Jeito.OUT; j.m.motivo == 1 && op.zoom == 1 -> Jeito.OUT; j.m.v >= muito && giro++ % 2 == 0 -> Jeito.SOCO; else -> if (ult == Jeito.IN) Jeito.EMPURRA else Jeito.IN }
            val x = if (op1 == ult && igual >= 1 && op.zoom != 3) (if (op.zoom == 1 && op1 != Jeito.OUT) Jeito.OUT else Jeito.IN) else op1; igual = if (x == ult) igual + 1 else 0; ult = x; val a = j.a; val f = j.f; val d = f - a; val noFim = f >= total - .001
            fun volta(z: Double) { if (noFim) no(total, z) else if (j.corte) { no(f - .001, z); no(f, 1.0) } else { no(f - .55, z); no(f, 1.0) } }
            when (x) {
                Jeito.IN -> { no(a, 1.0); no(a + min(.7, d * .4), alto); volta(alto) }
                Jeito.EMPURRA -> { no(a, 1.0); no(if (j.corte || noFim) f - .002 else f - .56, alto); volta(alto) }
                Jeito.SOCO -> { no(a, 1.0); no(a + .14, 1 + (alto - 1) * .85); volta(1 + (alto - 1) * .85) }
                Jeito.OUT -> { val c = cortes.lastOrNull { it > .5 && it <= j.m.t + .02 && it > a - .4 && it > out.last()[0] + .3 }; if (c != null) { no(c - .001, 1.0); no(c, alto) } else { no(a, 1.0); no(a + .16, alto) }; no(f, 1.0) } } }
        if (out.last()[0] < total - .001) no(total, out.last()[1]); return out }

    /** onde há cartela, a passagem do modelo naquele corte não acontece: uma transição por vez */
    fun tapado(ps: List<Motion.Posta>) = ps.map { (it.ini - .45)..(it.fim + .45) }
    private val DINHEIRO = setOf("dinheiro", "real", "reais", "lucro", "faturar", "vender", "venda", "vendas", "ganhar", "desconto", "promocao", "preco", "milhao", "milhoes", "economizar", "investir").map { normal(it) }.toSet()
    /** quanto o som demora para chegar no ponto forte dele */
    fun avanco(som: Int) = when (som) { 0 -> .22; 1 -> .28; else -> .01 }
    private fun nivel(som: Int) = when (som) { 0 -> .42; 1 -> .50; 2 -> .45; 3 -> .42; 6 -> .22; 7 -> .28; 8 -> .42; 11 -> .32; 13 -> .22; else -> .35 }
    private fun golpe(t: Double, som: Int, quanto: Double) = Golpe(max(0.0, t - avanco(som)), som, nivel(som) * .62 * quanto / 50.0)
    /** um som em cada passagem do modelo, e nas legendas de impacto um que combine com o que foi dito. Sempre com folga entre eles, e sem repetir o mesmo em seguida */
    fun sons(ms: List<M>, passagens: List<Pair<Double, Passagem>>, quanto: Int, voz: Double = 1.0, cartelas: List<Motion.Posta> = emptyList()): List<Golpe> { val out = ArrayList<Golpe>(); if (quanto <= 0) return out
        for ((t, p) in passagens) out += golpe(t, when (p) { Passagem.FLASH -> 11; Passagem.CLARAO, Passagem.LUZ, Passagem.TREMOR -> 1; else -> 0 }, quanto * voz)
        // cada cartela entra com um sopro, mais baixo que o das transições; perto dela nenhum outro efeito toca
        for ((i, c) in cartelas.withIndex()) out += golpe(c.ini + Motion.ENTRA * .45, if (i % 2 == 0) 0 else 1, quanto * voz * .75)
        val vs = ms.map { it.v }.sorted(); fun corte(q: Double) = if (vs.isEmpty()) 0.0 else vs[((vs.size - 1) * q).toInt()]
            val minimo = corte(.35); val forte = corte(.75); var ult = -9.0; var uSom = -1; var batida = -99.0; var sino = -99.0; var gira = 0
        for (m in ms) { if (m.v < minimo || m.t - ult < 2.4 || passagens.any { abs(it.first - m.t) < 1.1 } || cartelas.any { m.t > it.ini - .9 && m.t < it.fim + .4 }) continue
            var s = when { m.palavra in DINHEIRO -> 7; m.motivo == 3 -> 3; m.motivo == 1 && m.t - sino > 18 -> 6; m.v >= forte && m.t - batida > 11 -> 8; else -> listOf(0, 2, 3)[gira++ % 3] }; if (s == uSom) s = listOf(0, 2, 3).first { it != uSom }
            if (s == 8) batida = m.t; if (s == 6) sino = m.t; ult = m.t; uSom = s; out += golpe(m.t, s, quanto * voz) }
        return out.sortedBy { it.t } }
}

/** Soma os efeitos sonoros por cima da fala já cortada, em qualquer taxa e número de canais */
class Sonoros(private val gs: List<Impacto.Golpe>, private val taxa: Int, private val canais: Int) { private val m = FloatArray(4)
    /** y = som intercalado que começa no quadro pos do vídeo pronto */
    fun mistura(y: ShortArray, quadros: Int, pos: Long) { for (g in gs) { val pcm = Sonzinhos.som(g.som); val a = Math.round(g.t * taxa); val n = pcm.quadros.toLong() * taxa / TAXA; val i0 = max(a, pos); val i1 = min(a + n, pos + quadros); for (i in i0 until i1) { val x = (i - a).toDouble() * TAXA / taxa; val k = x.toInt(); val f = (x - k).toFloat(); pcm.le(k, 2, m); val e = (m[0] + (m[2] - m[0]) * f) * g.volume; val d = (m[1] + (m[3] - m[1]) * f) * g.volume; val o = ((i - pos) * canais).toInt()
        if (canais == 1) y[o] = (y[o] + (e + d) * 16383).roundToInt().coerceIn(-32768, 32767).toShort() else { y[o] = (y[o] + e * 32767).roundToInt().coerceIn(-32768, 32767).toShort(); y[o + 1] = (y[o + 1] + d * 32767).roundToInt().coerceIn(-32768, 32767).toShort() } } } }
}
