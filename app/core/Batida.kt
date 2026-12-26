package proedit.core

import kotlin.math.*

/** O que o app ouviu numa música: o instante de cada batida, o quanto cada uma é forte e onde a música cresce. */
class Musica(val bpm: Double, val batidas: DoubleArray, val forca: DoubleArray, val energia: DoubleArray, val tempo1: Int, val entrada: Double, val dur: Double) {
    /** instante de uma posição em batidas; meia batida cai no meio de duas */
    fun em(b: Double): Double { if (batidas.size < 2) return b * .5; val i = floor(b).toInt().coerceIn(0, batidas.size - 2); return batidas[i] + (batidas[i + 1] - batidas[i]) * (b - i) }
    fun batidaEm(t: Double): Int { var a = 0; var b = batidas.size; while (a < b) { val m = (a + b) / 2; if (batidas[m] < t) a = m + 1 else b = m }; return if (a > 0 && (a == batidas.size || t - batidas[a - 1] < batidas[a] - t)) a - 1 else a }
    companion object {
        /** sem música: um pulso parado de 110 por minuto */
        fun parada(dur: Double, bpm: Double = 110.0): Musica { val n = (dur * bpm / 60).toInt() + 8; return Musica(bpm, DoubleArray(n) { it * 60 / bpm }, DoubleArray(n) { .5 }, DoubleArray(n) { val k = it % 32; if (k < 8) .35 else if (k < 24) .6 else .8 }, 0, 0.0, dur + 5) }
    }
}

object Batida {
    private const val N = 1024; private const val PULO = 512
    fun ouve(p: Pcm, avisa: (Double) -> Unit = {}): Musica { val n = p.quadros / PULO - 2; val dur = p.quadros / TAXA.toDouble(); if (n < 400) return Musica.parada(dur)
        val han = FloatArray(N) { (.5 - .5 * cos(2 * PI * it / N)).toFloat() }; val buf = FloatArray(2 * N); val re = FloatArray(N); val im = FloatArray(N); val faixas = intArrayOf(1, 4, 9, 20, 45, 110, 300); val antes = FloatArray(6); val fluxo = DoubleArray(n); val grave = DoubleArray(n); val rms = DoubleArray(n)
        for (i in 0 until n) { p.le(i * PULO, N, buf); var s = 0.0; for (k in 0 until N) { val x = (buf[2 * k] + buf[2 * k + 1]) * .5f; s += x * x; re[k] = x * han[k]; im[k] = 0f }; rms[i] = sqrt(s / N); fft(re, im)
            for (b in 0 until 6) { var e = 0f; for (k in faixas[b] until faixas[b + 1]) e += sqrt(re[k] * re[k] + im[k] * im[k]); val l = ln(1f + 20f * e / (faixas[b + 1] - faixas[b])); val d = max(0f, l - antes[b]); antes[b] = l; if (i > 0) { fluxo[i] += d.toDouble() * (if (b == 0) 1.6 else 1.0); if (b < 2) grave[i] += d.toDouble() } }; if (i % 2000 == 0) avisa(i.toDouble() / n) }
        // tira a média em volta: sobra só o ataque
        val q = TAXA.toDouble() / PULO; fun limpa(x: DoubleArray): DoubleArray { val r = (q * .35).toInt(); val ac = DoubleArray(n + 1); for (i in 0 until n) ac[i + 1] = ac[i] + x[i]; val y = DoubleArray(n) { val a = max(0, it - r); val z = min(n, it + r + 1); max(0.0, x[it] - (ac[z] - ac[a]) / (z - a)) }; val m = sqrt(y.sumOf { it * it } / n) + 1e-9; return DoubleArray(n) { y[it] / m } }
        val o = limpa(fluxo); val og = limpa(grave)
        // de quanto em quanto tempo os ataques se repetem
        fun repete(l: Double): Double { val a = floor(l).toInt(); val f = l - a; if (a + 1 >= n) return 0.0; var s = 0.0; var i = 0; val z = n - a - 1; while (i < z) { s += o[i] * (o[i + a] * (1 - f) + o[i + a + 1] * f); i++ }; return s / z }
        var melhor = 0.0; var l0 = q * .5; var b = 65.0; while (b <= 190) { val l = q * 60 / b; val v = (repete(l) + .5 * repete(2 * l) + .25 * repete(4 * l)) * exp(-.5 * (ln(b / 118) / ln(2.0) / .75).pow(2)); if (v > melhor) { melhor = v; l0 = l }; b += .5 }
        var l = l0; var pas = l0 * .004; repeat(3) { var m = -1.0; var ml = l; for (k in -6..6) { val x = l + k * pas; val v = repete(x) + repete(2 * x) + repete(4 * x) + repete(8 * x); if (v > m) { m = v; ml = x } }; l = ml; pas /= 4 }
        // melhor caminho de batidas: cai em ataques e anda sempre no mesmo passo
        val c = DoubleArray(n); val de = IntArray(n) { -1 }; val sd = max(1.0, l / 24); val lis = DoubleArray(n) { i -> var s = 0.0; for (k in -3..3) if (i + k in 0 until n) s += o[i + k] * exp(-.5 * (k / 1.5).pow(2)); s }
        for (i in 0 until n) { var m = 0.0; var mj = -1; val a = i - (l * 1.6).toInt(); val z = i - (l * .6).toInt(); for (j in max(0, a)..z) { val v = c[j] - 90 * ln((i - j) / l).pow(2); if (mj < 0 || v > m) { m = v; mj = j } }; if (mj >= 0 && m > 0) { c[i] = lis[i] + m; de[i] = mj } else c[i] = lis[i] }
        var f = (max(0, n - (l * 1.5).toInt()) until n).maxByOrNull { c[it] } ?: (n - 1); val bs = ArrayList<Int>(); while (f >= 0) { bs += f; f = de[f] }; bs.reverse(); if (bs.size < 8) return Musica.parada(dur)
        // alisa o tremelique de um quadro para o outro sem perder música que acelera
        val t = DoubleArray(bs.size) { i -> val a = max(0, i - 4); val z = min(bs.size - 1, i + 4); var sx = 0.0; var sy = 0.0; var xx = 0.0; var xy = 0.0; val k = z - a + 1; for (j in a..z) { sx += j; sy += bs[j]; xx += j.toDouble() * j; xy += j.toDouble() * bs[j] }; val d = k * xx - sx * sx; val an = (k * xy - sx * sy) / d; (((sy - an * sx) / k + an * i) * PULO + N * .5) / TAXA }
        val fo = DoubleArray(t.size) { i -> var m = 0.0; for (k in -3..3) { val j = bs[i] + k; if (j in 0 until n) m = max(m, o[j]) }; m }; val fm = fo.sorted()[(fo.size * .95).toInt().coerceAtMost(fo.size - 1)] + 1e-9; for (i in fo.indices) fo[i] = min(1.0, fo[i] / fm)
        val gr = DoubleArray(4); for (i in t.indices) { var m = 0.0; for (k in -2..2) { val j = bs[i] + k; if (j in 0 until n) m = max(m, og[j]) }; gr[i % 4] += m }; val t1 = gr.indices.maxByOrNull { gr[it] } ?: 0
        val eb = DoubleArray(t.size) { i -> val a = bs[i]; val z = min(n, a + l.toInt()); var s = 0.0; for (j in a until z) s += rms[j]; s / max(1, z - a) }; val es = DoubleArray(t.size) { i -> var s = 0.0; var k = 0; for (j in i - 3..i + 4) if (j in eb.indices) { s += eb[j]; k++ }; s / k }; val or = es.sorted(); val e0 = or[or.size / 20]; val e1 = max(e0 + 1e-6, or[or.size * 19 / 20]); val achat = (e1 - e0) / (e1 + 1e-9) < .25; val en = DoubleArray(t.size) { if (achat) .6 else ((es[it] - e0) / (e1 - e0)).coerceIn(0.0, 1.0) }
        // a entrada forte: onde a música mais cresce no começo
        var ent = -1; var cresce = .22; for (i in 8 until min(t.size - 8, t.size * 45 / 100)) { if ((i - t1) % 4 != 0) continue; fun md(a: Int, z: Int): Double { var s = 0.0; for (j in a until z) s += eb[j]; return s / (z - a) / e1 }; val d = md(i, i + 8) - md(i - 8, i); if (d > cresce) { cresce = d; ent = i } }
        return Musica(60 * q / l, t, fo, en, t1, if (ent >= 0) t[ent] else -1.0, dur) }
    private val cs = FloatArray(N / 2) { cos(2 * PI * it / N).toFloat() }; private val sn = FloatArray(N / 2) { sin(2 * PI * it / N).toFloat() }
    private fun fft(re: FloatArray, im: FloatArray) { var j = 0; for (i in 1 until N) { var b = N shr 1; while (j and b != 0) { j = j xor b; b = b shr 1 }; j = j xor b; if (i < j) { val x = re[i]; re[i] = re[j]; re[j] = x; val y = im[i]; im[i] = im[j]; im[j] = y } }
        var l = 2; while (l <= N) { val h = l / 2; val p = N / l; var i = 0; while (i < N) { for (k in 0 until h) { val c = cs[k * p]; val s = -sn[k * p]; val a = i + k; val b = a + h; val x = re[b] * c - im[b] * s; val y = re[b] * s + im[b] * c; re[b] = re[a] - x; im[b] = im[a] - y; re[a] += x; im[a] += y }; i += l }; l *= 2 } }
}
