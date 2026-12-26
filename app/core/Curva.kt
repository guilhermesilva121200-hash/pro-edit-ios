package proedit.core

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** A curva de suavidade entre dois pontos: a mesma dos gráficos de animação (duas alças, x1 y1 x2 y2). x de 0 a 1; y pode passar um pouco das pontas. */
object Curva {
    val SUAVE = doubleArrayOf(1 / 3.0, 0.0, 2 / 3.0, 1.0)
    class Pronta(val nome: String, vararg val c: Double)
    val PRONTAS = listOf(Pronta("Linear", 1 / 3.0, 1 / 3.0, 2 / 3.0, 2 / 3.0), Pronta("Suave", *SUAVE), Pronta("Bem suave", .65, .0, .35, 1.0), Pronta("Acelera", .55, .0, 1.0, .45), Pronta("Freia", .0, .55, .45, 1.0),
        Pronta("Arranca", .16, 1.0, .30, 1.0), Pronta("Chega forte", .70, .0, .84, .0), Pronta("Estalo", .87, .0, .13, 1.0), Pronta("Passa e volta", .34, 1.45, .64, 1.0), Pronta("Pega impulso", .36, .0, .66, -.45), Pronta("Impulso e volta", .68, -.45, .32, 1.45))
    private fun b(a: Double, c: Double, t: Double) = 3 * a * (1 - t) * (1 - t) * t + 3 * c * (1 - t) * t * t + t * t * t
    /** em que altura da curva (0 a 1) fica o ponto x */
    private fun acha(x1: Double, x2: Double, x: Double): Double { var a = 0.0; var z = 1.0; var t = x; for (k in 0 until 30) { val v = b(x1, x2, t); if (abs(v - x) < 1e-7) break; if (v < x) a = t else z = t; val d = 3 * (1 - t) * (1 - t) * x1 + 6 * (1 - t) * t * (x2 - x1) + 3 * t * t * (1 - x2); val n = if (abs(d) > 1e-5) t - (v - x) / d else -1.0; t = if (n > a && n < z) n else (a + z) / 2 }; return t }
    fun em(c: DoubleArray, x: Double): Double { if (x <= 0) return 0.0; if (x >= 1) return 1.0; return b(c[1], c[3], acha(c[0].coerceIn(0.0, 1.0), c[2].coerceIn(0.0, 1.0), x)) }
    /** a mesma curva partida em duas no ponto x: cada metade vira uma curva inteira */
    fun parte(c: DoubleArray, x: Double): Pair<DoubleArray, DoubleArray> { val t = acha(c[0].coerceIn(0.0, 1.0), c[2].coerceIn(0.0, 1.0), x.coerceIn(.001, .999)); fun l(a: Double, b: Double) = a + (b - a) * t
        val ax = l(0.0, c[0]); val ay = l(0.0, c[1]); val bx = l(c[0], c[2]); val by = l(c[1], c[3]); val cx = l(c[2], 1.0); val cy = l(c[3], 1.0); val dx = l(ax, bx); val dy = l(ay, by); val ex = l(bx, cx); val ey = l(by, cy); val mx = l(dx, ex); val my = l(dy, ey)
        val h = if (abs(my) < 1e-4) 1e-4 else my; val g = if (abs(1 - my) < 1e-4) 1e-4 else 1 - my; val w = max(1e-4, mx); val z = max(1e-4, 1 - mx)
        return doubleArrayOf(ax / w, ay / h, dx / w, dy / h) to doubleArrayOf((ex - mx) / z, (ey - my) / g, (cx - mx) / z, (cy - my) / g) }

    // ---------- listas de pontos: [tempo, valores…, x1, y1, x2, y2]. n = quantos valores; a curva vale do ponto até o próximo ----------
    fun de(k: DoubleArray, n: Int): DoubleArray = if (k.size >= n + 5) k.copyOfRange(n + 1, n + 5) else SUAVE
    fun com(k: DoubleArray, n: Int, c: DoubleArray): DoubleArray = k.copyOf(n + 5).also { c.copyInto(it, n + 1) }
    fun valor(ps: List<DoubleArray>, n: Int, u: Double): DoubleArray { val a = ps[0]; if (u <= a[0] || ps.size == 1) return a.copyOfRange(1, n + 1); for (i in 1 until ps.size) if (u < ps[i][0]) { val p = ps[i - 1]; val q = ps[i]; val k = em(de(p, n), (u - p[0]) / max(1e-6, q[0] - p[0])); return DoubleArray(n) { j -> p[j + 1] + (q[j + 1] - p[j + 1]) * k } }; return ps.last().copyOfRange(1, n + 1) }
    const val PERTO = .05
    /** põe um ponto em u. No meio de um trecho a curva é partida, então o movimento que já existia não muda */
    fun poe(ps: List<DoubleArray>, n: Int, u: Double, v: DoubleArray): List<DoubleArray> { val novo = DoubleArray(n + 1); novo[0] = u; v.copyInto(novo, 1, 0, n); val i = ps.indexOfFirst { abs(it[0] - u) < PERTO }
        if (i >= 0) return ps.mapIndexed { k, p -> if (k != i) p else { val r = if (p.size >= n + 5) com(novo, n, de(p, n)) else novo; r[0] = p[0]; r } }
        val a = ps.indexOfLast { it[0] < u }; if (a < 0 || a == ps.lastIndex) return (ps + listOf(novo)).sortedBy { it[0] }
        val (e, d) = parte(de(ps[a], n), (u - ps[a][0]) / (ps[a + 1][0] - ps[a][0])); return ps.take(a) + listOf(com(ps[a], n, e), com(novo, n, d)) + ps.drop(a + 1) }
    /** corta a lista em u: o que fica antes e o que fica depois (com o tempo recontado) */
    fun divide(ps: List<DoubleArray>, n: Int, u: Double): Pair<List<DoubleArray>, List<DoubleArray>> { val v = valor(ps, n, u); val i = ps.indexOfFirst { abs(it[0] - u) < PERTO }; val c = if (i >= 0) ps.mapIndexed { k, p -> if (k == i) p.clone().also { it[0] = u; v.copyInto(it, 1, 0, n) } else p } else poe(ps, n, u, v)
        return c.filter { it[0] <= u + 1e-9 }.map { it.clone() } to c.filter { it[0] >= u - 1e-9 }.map { q -> q.clone().also { it[0] -= u } } }
}

/** Zooms e movimentos prontos: viram pontos de animação comuns, que dá para mexer depois. */
object Zooms {
    val NOMES = listOf("Zoom in", "Zoom out", "Vai e volta", "Soco", "Soco e volta", "Abre rápido", "Com impacto", "Com giro", "Para a direita", "Para a esquerda", "Subindo", "Descendo", "Pulsar")
    /** curva que combina com cada um */
    private val C = listOf(doubleArrayOf(.65, .0, .35, 1.0), doubleArrayOf(.65, .0, .35, 1.0), doubleArrayOf(.65, .0, .35, 1.0), doubleArrayOf(.16, 1.0, .30, 1.0), doubleArrayOf(.16, 1.0, .30, 1.0), doubleArrayOf(.16, 1.0, .30, 1.0), doubleArrayOf(.34, 1.45, .64, 1.0), doubleArrayOf(.65, .0, .35, 1.0), doubleArrayOf(.45, .0, .55, 1.0), doubleArrayOf(.45, .0, .55, 1.0), doubleArrayOf(.45, .0, .55, 1.0), doubleArrayOf(.45, .0, .55, 1.0), doubleArrayOf(.16, 1.0, .30, 1.0))
    /** qual = posição em NOMES; k = quanto aumenta (1,3 = 130%); a = começo e d = duração, dentro da peça; fx, fy = ponto da tela (0 a 1) que fica parado */
    fun faz(p: Peca, qual: Int, k: Double, a0: Double, d0: Double, fx: Double, fy: Double, parado: Pose = Pose(p.x, p.y, p.esc, p.giro, p.opac)) {
        val a = a0.coerceIn(0.0, max(0.0, p.dur - .1)); val d = min(max(.1, d0), p.dur - a); val b = parado; val c = C[qual]
        val ex = if (qual == 8 || qual == 9) b.x else fx - .5; val ey = if (qual == 10 || qual == 11) b.y else fy - .5
        fun z(m: Double, gi: Double = 0.0, mx: Double = 0.0, my: Double = 0.0) = doubleArrayOf(ex - (ex - b.x) * m + mx, ey - (ey - b.y) * m + my, b.esc * m, b.giro + gi, b.opac)
        fun q(t: Double, v: DoubleArray, cu: DoubleArray? = c) = DoubleArray(if (cu == null) 6 else 10).also { it[0] = t; v.copyInto(it, 1); cu?.copyInto(it, 6) }
            val um = z(1.0); val ma = z(k); val f = a + d; val s = (k - 1) / 2 * .92
        p.pontos = when (qual) { 0 -> listOf(q(a, um), q(f, ma)); 1 -> listOf(q(a, ma), q(f, um)); 2 -> listOf(q(a, um), q(a + d / 2, ma), q(f, um)); 3 -> listOf(q(a, um), q(a + min(d, .28), ma)); 4 -> { val r = min(d / 2, .28); listOf(q(a, um), q(a + r, ma, Curva.SUAVE), q(max(a + r + .1, f - r), ma), q(max(a + r + .2, f), um)) }; 5 -> listOf(q(a, ma), q(a + min(d, .45), um))
            6 -> listOf(q(a, um), q(a + min(d, .5), ma)); 7 -> listOf(q(a, um), q(f, z(k, 5.0))); 8 -> listOf(q(a, z(k, mx = s)), q(f, z(k, mx = -s))); 9 -> listOf(q(a, z(k, mx = -s)), q(f, z(k, mx = s))); 10 -> listOf(q(a, z(k, my = -s)), q(f, z(k, my = s))); 11 -> listOf(q(a, z(k, my = s)), q(f, z(k, my = -s)))
            else -> { val n = max(1, (d / .5).toInt()); val r = mutableListOf<DoubleArray>(); for (i in 0 until n) { val t = a + d * i / n; r += q(t, um); r += q(t + min(.09, d / n * .3), z(1 + (k - 1) * .5), doubleArrayOf(.3, .0, .4, 1.0)) }; r += q(f, um); r } } }
}
