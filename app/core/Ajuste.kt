package proedit.core

/** As partes da camada de ajuste, na ordem em que são aplicadas de cima para baixo no painel. Cada uma pode ser desligada sozinha. */
object Ajuste {
    class Parte(val nome: String, val quais: List<Int>)
    private fun aj(vararg k: Int) = k.map { Peca.AJ + it }
    val PARTES = listOf(
        Parte("Transformar", listOf(10, 11, 12, 13, 16, 15, Peca.OBT, 107, 108, 109, 112)),
        Parte("Correção básica", aj(0, 1, 2, 3, 4, 5, 6) + listOf(66, 67)), Parte("Criativo e LUT", listOf(22, 23, 68) + aj(7)), Parte("Curvas", (Peca.CURVAS until Peca.CURVAS + 20).toList()), Parte("Rodas de cor", (Peca.RODAS until Peca.RODAS + 9).toList()), Parte("Vinheta", aj(Cor.VINHETA) + listOf(166, 167)),
        Parte("Desfoque gaussiano", listOf(98)), Parte("Desfoque direcional", listOf(99)), Parte("Nitidez e claridade", aj(Cor.NITIDEZ) + listOf(168)), Parte("Brilho", listOf(101)), Parte("Ruído", aj(Cor.GRAO)),
        Parte("Aberração cromática", listOf(103)), Parte("Distorção de lente", listOf(104)), Parte("Mosaico", listOf(105)), Parte("Posterizar tempo", listOf(106)), Parte("Estilizar", listOf(24)),
        Parte("Cada cor separada", (Peca.MISTO until Peca.MISTO + 24).toList()), Parte("Uma cor escolhida", (Peca.UMA until Peca.UMA + 11).toList()))
    /** as partes que mexem na cor, na ordem do painel "Ajuste de cor" */
    val DE_COR = listOf(1, 16, 17, 4, 3, 2, 8, 5, 10)
    /** ordem em que a camada de ajuste mostra as partes */
    val ORDEM = listOf(0, 1, 16, 17, 4, 3, 2, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15)
    /** a parte está mexendo em alguma coisa? */
    fun usada(p: Peca, b: Int) = PARTES[b].quais.any { p.v[it] != Peca.PADRAO[it] || it in p.trilhas } || b == 0 && p.pontos.isNotEmpty()
    fun zera(p: Peca, b: Int) { for (i in PARTES[b].quais) p.v[i] = Peca.PADRAO[i]; p.trilhas = p.trilhas - PARTES[b].quais.toSet(); if (b == 0) p.pontos = emptyList() }
}
