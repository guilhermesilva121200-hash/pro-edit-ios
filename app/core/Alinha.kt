package proedit.core

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Volume em dB a cada 10 ms. Recebe o áudio aos pedaços (16 kHz, mono) para não encher a memória. */
class Niveis(private val taxa: Int = 16000) {
    private var v = FloatArray(6000); private var n = 0
    private var soma = 0.0; private var q = 0; private val passo = taxa / 100
    fun junta(s: ShortArray, qtd: Int = s.size) {
        for (i in 0 until qtd) {
            val x = s[i] / 32768.0; soma += x * x
            if (++q == passo) { poe(); soma = 0.0; q = 0 }
        }
    }
    private fun poe() { if (n == v.size) v = v.copyOf(n * 2); v[n++] = (20 * log10(sqrt(soma / q) + 1e-5)).toFloat() }
    fun fim(): FloatArray { val c = v.copyOf(n); return FloatArray(n) { i -> (c[max(0, i - 1)] + 2 * c[i] + c[min(n - 1, i + 1)]) / 4 } }
}

/** O reconhecedor acerta as palavras, mas estica o tempo delas por cima das pausas. Aqui o tempo é refeito pelo som:
 *  acha os pedaços com voz ("ilhas") e encaixa as palavras neles. Ilha sem palavra vira "ééé" (som que não foi entendido). */
object Alinha {
    class Ilha(val ini: Double, val fim: Double) { val dur get() = fim - ini }
    const val SOM = "ééé"

    fun limiar(vol: FloatArray): Float {
        if (vol.isEmpty()) return -40f
        val o = vol.sortedArray(); val chao = o[o.size / 10]; val voz = o[(o.size * 0.92).toInt().coerceAtMost(o.lastIndex)]
        return chao + max(4f, (voz - chao) * 0.33f)
    }

    fun ilhas(vol: FloatArray, minPausa: Double = 0.20, minSom: Double = 0.05): List<Ilha> {
        val lim = limiar(vol); val cru = mutableListOf<IntArray>(); var i = 0
        while (i < vol.size) {
            if (vol[i] < lim) { i++; continue }
            var j = i; while (j < vol.size && vol[j] >= lim) j++
            val u = cru.lastOrNull()
            if (u != null && (i - u[1]) / 100.0 < minPausa) u[1] = j else cru += intArrayOf(i, j)
            i = j
        }
        return cru.filter { (it[1] - it[0]) / 100.0 >= minSom }.map { Ilha(it[0] / 100.0, it[1] / 100.0) }
    }

    /** quanto a palavra costuma durar */
    private fun espera(s: String) = 0.09 + 0.052 * s.count { it.isLetterOrDigit() }

    fun alinhar(ps: List<Palavra>, vol: FloatArray): List<Palavra> {
        val il = ilhas(vol); val n = ps.size
        if (n == 0 || il.isEmpty()) return ps
        val dur = DoubleArray(n + 1); for (i in 0 until n) dur[i + 1] = dur[i] + espera(ps[i].texto)
        // melhor[k][i]: menor custo usando as k primeiras ilhas para as i primeiras palavras (só guarda a faixa possível)
        val inf = 1e18; val folga = 5.0
        val lo = IntArray(il.size + 1); val hi = IntArray(il.size + 1); hi[0] = 0
        for (k in il.indices) {
            var a = lo[k]; while (a < n && ps[a].fim < il[k].fim - folga) a++
            var b = max(hi[k], a); while (b < n && ps[b].ini < il[k].fim + folga) b++
            lo[k + 1] = min(a, hi[k]); hi[k + 1] = b
        }
        hi[il.size] = n
        // o "fim" que vem do reconhecedor é o começo da palavra seguinte: pausa no meio do caminho não conta, só voz
        val voz = DoubleArray(il.size + 1); for (k in il.indices) voz[k + 1] = voz[k] + il[k].dur
        var kk = 0; val vozAte = DoubleArray(n) { w -> val t = ps[w].fim; while (kk > 0 && il[kk].ini > t) kk--; while (kk < il.lastIndex && il[kk + 1].ini <= t) kk++
            voz[kk] + (t - il[kk].ini).coerceIn(0.0, il[kk].dur) }
        val custo = Array(il.size + 1) { DoubleArray(hi[it] - lo[it] + 1) { inf } }; val volta = Array(il.size + 1) { IntArray(hi[it] - lo[it] + 1) }
        custo[0][0] = 0.0
        for (k in il.indices) {
            val x = il[k]
            for (j in lo[k]..hi[k]) {
                val c0 = custo[k][j - lo[k]]; if (c0 >= inf) continue
                if (j >= lo[k + 1]) grava(custo[k + 1], volta[k + 1], j - lo[k + 1], c0 + vazia(x), j)
                var longe = 0.0
                for (i in j + 1..hi[k + 1]) {
                    val p = ps[i - 1]
                    longe += 2.5 * max(0.0, max(x.ini + 0.04 - p.fim, vozAte[i - 1] - voz[k + 1] - 0.08)) + 0.35 * (p.fim - x.fim - 0.05).coerceIn(0.0, 1.0) + 1.0 * max(0.0, p.ini - x.fim + 0.05)
                    if (longe > 60) break
                    val r = ln((x.dur + 0.05) / (dur[i] - dur[j] + 0.05))   // uma palavra sozinha pode ser arrastada
                    if (i >= lo[k + 1]) grava(custo[k + 1], volta[k + 1], i - lo[k + 1], c0 + longe + (if (i == j + 1 && r > 0) 0.25 else 0.6) * r * r, j)
                }
            }
        }
        if (custo[il.size][n - lo[il.size]] >= inf) return ps
        val out = mutableListOf<Palavra>(); val faixa = arrayOfNulls<IntRange>(il.size); var i = n
        for (k in il.size downTo 1) { val j = volta[k][i - lo[k]]; faixa[k - 1] = j until i; i = j }
        for (k in il.indices) {
            val x = il[k]; val f = faixa[k]!!
            if (f.isEmpty()) { if (x.dur >= 0.18) out += Palavra(SOM, x.ini, x.fim, 0.3); continue }
            var a = x.ini; val total = dur[f.last + 1] - dur[f.first]; val min1 = min(0.05, x.dur / (f.last - f.first + 1) / 2)
            for (w in f) {
                val resta = f.last - w
                val pelaConta = x.ini + x.dur * (dur[w + 1] - dur[f.first]) / total
                val b = if (resta == 0) x.fim else {
                    val t = ps[w].fim; val u = if (abs(t - pelaConta) > 0.8) pelaConta else t
                    vale(vol, u).coerceIn(a + min1, max(a + min1, x.fim - min1 * resta))
                }
                out += Palavra(ps[w].texto, a, b, ps[w].conf); a = b
            }
        }
        return out
    }
    private fun vazia(x: Ilha) = 0.12 + 1.1 * min(x.dur, 1.2)
    private fun grava(c: DoubleArray, v: IntArray, i: Int, x: Double, de: Int) { if (x < c[i]) { c[i] = x; v[i] = de } }
    /** ponto mais quieto a até 60 ms: é onde uma palavra costuma acabar */
    private fun vale(vol: FloatArray, t: Double): Double {
        val c = (t * 100).toInt(); var m = c
        for (i in max(0, c - 6)..min(vol.lastIndex, c + 6)) if (m !in vol.indices || vol[i] < vol[m] - 1f) m = i
        return if (m == c) t else m / 100.0
    }
}
