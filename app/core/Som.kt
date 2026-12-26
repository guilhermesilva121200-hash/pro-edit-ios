package proedit.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin

/** Converte áudio mono de qualquer taxa para 16 kHz, com filtro para não criar chiado. Funciona aos pedaços. */
class Reamostra(private val de: Int, private val para: Int = 16000) {
    private val r = de.toDouble() / para; private val corte = min(1.0, 1 / r) * 0.94
    private val meia = ceil(14 / corte).toInt(); private val fases = 64
    private val tab = Array(fases + 1) { f -> FloatArray(2 * meia) { k ->
        val x = (k - meia + 1) - f / fases.toDouble(); val s = if (abs(x) < 1e-9) corte else sin(PI * x * corte) / (PI * x)
        val u = x / meia; (if (abs(u) >= 1) 0.0 else s * (0.42 + 0.5 * cos(PI * u) + 0.08 * cos(2 * PI * u))).toFloat() } }
    private var buf = FloatArray(8192); private var n = meia; private var base = -meia.toLong(); private var sai = 0L
    fun junta(x: FloatArray, qtd: Int, acabou: Boolean = false): ShortArray {
        val m = n + qtd + if (acabou) meia else 0
        if (m > buf.size) buf = buf.copyOf(m * 2)
        System.arraycopy(x, 0, buf, n, qtd); java.util.Arrays.fill(buf, n + qtd, m, 0f); n = m
        var out = ShortArray(((n / r).toInt() + 2)); var q = 0
        while (true) {
            val pos = sai * r; val i = floor(pos).toLong(); val a = (i - meia + 1 - base).toInt()
            if (a + 2 * meia > n) break
            val c = tab[((pos - i) * fases + 0.5).toInt()]; var s = 0f
            for (k in 0 until 2 * meia) s += buf[a + k] * c[k]
            if (q == out.size) out = out.copyOf(q * 2)
            out[q++] = (s * 32767f).coerceIn(-32768f, 32767f).toInt().toShort(); sai++
        }
        val tira = (floor(sai * r).toLong() - meia - base).coerceIn(0, n.toLong()).toInt()
        System.arraycopy(buf, tira, buf, 0, n - tira); n -= tira; base += tira
        return out.copyOf(q)
    }
}

/** Copia do áudio original só o que fica, com 8 ms de subida e descida em cada emenda para não estalar. */
class CortaSom(tr: List<Trecho>, private val taxa: Int, private val canais: Int) {
    private val a = LongArray(tr.size) { Math.round(tr[it].ini * taxa) }
    private val b = LongArray(tr.size) { i -> a[i] + (Math.round(soma(tr, i + 1) * taxa) - Math.round(soma(tr, i) * taxa)) }
    private fun soma(tr: List<Trecho>, n: Int): Double { var s = 0.0; for (i in 0 until n) s += tr[i].dur; return s }
    private var pos = 0L; private var k = 0; private val rampa = taxa / 120
    val total get() = a.indices.sumOf { b[it] - a[it] }
    val acabou get() = k >= a.size
    /** pcm intercalado; devolve o que ficou */
    fun junta(x: ShortArray, quadros: Int): ShortArray {
        val out = ShortArray(quadros * canais); var q = 0
        for (f in 0 until quadros) {
            while (k < a.size && pos >= b[k]) k++
            if (k < a.size && pos >= a[k]) {
                val g = min(1f, min(pos - a[k] + 1, b[k] - pos).toFloat() / rampa)
                for (c in 0 until canais) out[q++] = (x[f * canais + c] * g).toInt().toShort()
            }
            pos++
        }
        while (k < a.size && pos >= b[k]) k++
        return out.copyOf(q)
    }
}
