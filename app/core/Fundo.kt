package proedit.core

import kotlin.math.*

/** Música de fundo do vídeo falado: acha a parte que combina com a duração, repete sem emenda quando ela é curta e suaviza as pontas */
object MusicaDeFundo {
    class Parte(val de: Double, val ate: Double, val ini: Double, val entra: Double, val sai: Double)
    private const val DOBRA = 1.2   // quando a música recomeça, uma volta some enquanto a outra entra
    /** volume de 0 a 100 na tela -> quanto multiplicar a música. 30 deixa ela uns 23 dB abaixo da voz e nem 100 passa por cima dela, seja a gravação alta ou baixa */
    fun volume(v: Int, voz: Double, musica: Double): Double = if (v <= 0) 0.0 else 10.0.pow((voz - musica - 38 + 30 * (v / 100.0).coerceIn(0.0, 1.0).pow(.6)) / 20).coerceIn(0.0, 2.0)
    fun partes(dur: Double, de: Double, total: Double, entra: Double, sai: Double): List<Parte> { if (dur < 3 || total < .5) return emptyList(); val out = ArrayList<Parte>(); var t = 0.0; var d = de.coerceIn(0.0, max(0.0, dur - 2.5)); val volta = if (dur - d > dur * .4 && dur - d > 8) d else 0.0
        while (true) { val q = min(dur - d, total - t); val fim = t + q >= total - .01; out += Parte(d, d + q, t, min(if (out.isEmpty()) entra else DOBRA, q / 2), min(if (fim) sai else DOBRA, q / 2)); if (fim || out.size > 200) return out; t += q - DOBRA; d = volta } }
    /** começos bons, do melhor para o pior: em virada de frase, com a música cheia e sem cair no meio do silêncio do final */
    fun sugestoes(m: Musica, total: Double, quantas: Int = 4): List<Double> { val n = m.batidas.size; val primeira = (0 until n).firstOrNull { m.energia.getOrElse(it) { .5 } > .12 }?.let { m.batidas[it] } ?: 0.0; if (n < 24 || total >= m.dur - 1.5) return listOf(if (primeira < 10 && primeira > .3) max(0.0, primeira - .05) else 0.0)
        val soma = DoubleArray(n + 1); for (i in 0 until n) soma[i + 1] = soma[i] + m.energia.getOrElse(i) { .5 }; fun media(a: Int, b: Int): Double { val x = a.coerceIn(0, n); val z = b.coerceIn(x, n); return if (z == x) 0.0 else (soma[z] - soma[x]) / (z - x) }
        val notas = ArrayList<Pair<Double, Double>>(); for (i in 0 until n) { val t = m.batidas[i]; if (t + total > m.dur - .3) break; val k = (i - m.tempo1).mod(16); if (k % 4 != 0) continue; val fim = m.batidaEm(t + total); val cheio = media(i, fim); val pior = (i until fim step 8).minOfOrNull { media(it, min(fim, it + 8)) } ?: cheio; val sobe = (media(i, i + 8) - media(i - 8, i)).coerceIn(-.3, .5)
            notas += t to cheio + .35 * pior + .30 * sobe + (if (k == 0) .10 else if (k == 8) .05 else 0.0) }
        val out = ArrayList<Double>(); val longe = max(6.0, min(total * .35, (m.dur - total) / (quantas + 1))); for ((t, _) in notas.sortedByDescending { it.second }) { if (out.none { abs(it - t) < longe }) out += max(0.0, t - .03); if (out.size == quantas) break }; return out.ifEmpty { listOf(0.0) } }
}
