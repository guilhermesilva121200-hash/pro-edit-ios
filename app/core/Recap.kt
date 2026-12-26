package proedit.core

import kotlin.math.*

/** Um instante de um take: nitidez da parte mais em foco (0 a 1), tremida da câmera, câmera andando, gente se mexendo, luz, rostos e um resumo da imagem */
class Amostrinha(val t: Double, val nitidez: Double, val dx: Double, val dy: Double, val mov: Double, val luz: Double, var rostos: Int, val marca: FloatArray)
class Tomada(val fonte: String, val ordem: Long, val amostras: List<Amostrinha>, val foto: Boolean = false)
/** Um pedaço bom de um take. pico = o melhor instante; de e ate = até onde continua bom */
class Momento(val id: Int, val fonte: String, val tomada: Int, val pico: Double, val de: Double, val ate: Double, val nota: Double, val nitidez: Double, val calma: Double, val mov: Double, val rostos: Double, val marca: FloatArray, val foto: Boolean)
enum class Ritmo(val nome: String, val conta: String) { BPM("No BPM", "Corta sempre no mesmo passo da música"), DINAMICO("Dinâmico", "Rápido, muda de passo conforme a música cresce"), MISTO("Misto", "Mistura cortes rápidos com planos que respiram") }
class Pedido { var alvo = 60.0; var ritmo = Ritmo.MISTO; var passo = 0; var formato = 1; var tresTelas = true; var zoom = true; var somDosTakes = false; var transicoes: List<Int> = emptyList(); var aCada = 4; var musica = ""; var nomeMusica = ""; var sons = false; var volSons = 50 }

/** Olha um quadro pequeno por vez e mede o que importa. Entra RGB, de cima para baixo. */
class Olho(private val w: Int, private val h: Int) {
    private val g = FloatArray(w * h); private val b = FloatArray(w * h); private var col: FloatArray? = null; private var lin: FloatArray? = null; private var mini: FloatArray? = null; private val mw = w / 8; private val mh = h / 8
    fun zera() { col = null; lin = null; mini = null }
    fun ve(t: Double, px: ByteArray, passo: Double): Amostrinha { var s = 0.0; for (i in 0 until w * h) { val v = (px[3 * i].toInt() and 255) * .299f + (px[3 * i + 1].toInt() and 255) * .587f + (px[3 * i + 2].toInt() and 255) * .114f; g[i] = v; s += v }; val luz = s / (w * h) / 255
        // nitidez: borra um pouco e vê quanto detalhe some. Imagem já borrada quase não muda. Vale a parte mais em foco, então fundo desfocado não atrapalha
        for (y in 0 until h) for (x in 0 until w) { var v = 0f; for (k in -3..3) v += g[y * w + (x + k).coerceIn(0, w - 1)]; b[y * w + x] = v / 7 }; val tw = 6; val th = 8; val al = DoubleArray(tw * th); val pe = DoubleArray(tw * th)
        for (y in 0 until h) { val ty = y * th / h; for (x in 1 until w) { val d = abs(g[y * w + x] - g[y * w + x - 1]); val e = abs(b[y * w + x] - b[y * w + x - 1]); val k = ty * tw + x * tw / w; pe[k] += d.toDouble(); if (d > e) al[k] += (d - e).toDouble() } }; val area = w * h / (tw * th).toDouble()
        val r = (0 until tw * th).filter { pe[it] / area > 1.6 }.map { al[it] / pe[it] * min(1.0, pe[it] / area / 4) }.sortedDescending(); val nit = if (r.size < 4) (r.firstOrNull() ?: 0.0) * .5 else { val n = max(4, tw * th / 6).coerceAtMost(r.size); r.take(n).average() }
        val c = FloatArray(w); val l = FloatArray(h); for (y in 0 until h) for (x in 0 until w) { val v = g[y * w + x]; c[x] += v / h; l[y] += v / w }; fun anda(a: FloatArray?, z: FloatArray): Double { if (a == null) return 0.0; val n = z.size; val m = n / 7; fun er(k: Int): Double { var q = 0.0; var da = 0.0; var i = m; while (i < n - m) { da += z[i + k] - a[i]; i++ }; da /= n - 2 * m; i = m; while (i < n - m) { q += abs(z[i + k] - a[i] - da); i++ }; return q }
            var me = Double.MAX_VALUE; var mk = 0; for (k in -m..m) { val e = er(k) * (1 + .002 * abs(k)); if (e < me) { me = e; mk = k } }; if (abs(mk) == m) return mk.toDouble(); val e0 = er(mk - 1); val e1 = er(mk); val e2 = er(mk + 1); val d = e0 - 2 * e1 + e2; return mk + if (d > 1e-6) (.5 * (e0 - e2) / d).coerceIn(-.5, .5) else 0.0 }
        val dx = anda(col, c); val dy = anda(lin, l); col = c; lin = l; val mi = FloatArray(mw * mh); for (y in 0 until mh * 8) for (x in 0 until mw * 8) mi[y / 8 * mw + x / 8] += g[y * w + x] / 64
        var mov = 0.0; mini?.let { a -> val ix = Math.round(dx / 8).toInt(); val iy = Math.round(dy / 8).toInt(); var n = 0; for (y in 0 until mh) for (x in 0 until mw) { val u = x + ix; val v = y + iy; if (u in 0 until mw && v in 0 until mh) { val d = abs(mi[v * mw + u] - a[y * mw + x]); if (d > 7) mov += min(d, 60f) / 60.0; n++ } }; mov /= max(1, n) }; mini = mi
        val ma = FloatArray(48); for (y in 0 until mh) for (x in 0 until mw) ma[y * 8 / mh * 6 + x * 6 / mw] += mi[y * mw + x] / 255 / (mh / 8f) / (mw / 6f); val e = .1 / max(.01, passo); return Amostrinha(t, nit, dx / h * e, dy / h * e, mov * min(1.0, e), luz, 0, ma) }
}

object Recap {
    const val BORRADO = .21
    private fun sobe(x: Double, a: Double, b: Double) = ((x - a) / (b - a)).coerceIn(0.0, 1.0)
    /** nota de cada instante, olhando meio segundo para cada lado */
    private class Nota(val v: Double, val nit: Double, val cal: Double, val mov: Double, val ros: Double)
    private fun notas(t: Tomada, n0: Double, n1: Double): List<Nota> { val a = t.amostras; val raio = 5; return a.indices.map { i -> val z = a.subList(max(0, i - raio), min(a.size, i + raio + 1)); val nit = z.map { it.nitidez }.sorted().let { it[it.size / 3] }; var tr = 0.0; var c = 0; for (k in max(1, i - raio)..min(a.size - 2, i + raio)) { tr += hypot(a[k + 1].dx - a[k].dx, a[k + 1].dy - a[k].dy); c++ }; tr /= max(1, c); val pan = z.map { hypot(it.dx, it.dy) }.average(); val cal = 1 - sobe(tr, .002, .014); val mov = z.map { it.mov }.average(); val m = min(1.0, .25 + sobe(mov, .0, .07) * .75 + sobe(pan, .002, .01) * .2); val ros = min(1.0, z.maxOf { it.rostos } / 2.0); val luz = z.map { it.luz }.average(); val l = sobe(luz, .04, .16) * (1 - sobe(luz, .86, .97))
        val n = sobe(nit, n0, n1); var v = .36 * n + .22 * cal + .20 * m + .14 * ros + .08; v *= .35 + .65 * l; v *= 1 - .6 * sobe(pan, .035, .08); if (nit < BORRADO) v *= .3 + .5 * nit / BORRADO; if (cal < .1) v *= .7; Nota(v, nit, cal, mov, ros) } }
    fun difere(a: FloatArray, b: FloatArray): Double { var s = 0.0; for (i in a.indices) s += abs(a[i] - b[i]); return s / a.size }

    /** separa os pedaços bons de todos os takes. O que está todo desfocado, escuro demais ou tremendo muito nem entra */
    fun momentos(ts: List<Tomada>): List<Momento> { val todas = ts.flatMap { t -> t.amostras.map { it.nitidez } }.sorted(); if (todas.isEmpty()) return emptyList(); val n0 = max(BORRADO * .9, todas[todas.size / 10]); val n1 = max(n0 + .08, todas[todas.size * 9 / 10]); val r = ArrayList<Momento>()
        for ((q, t) in ts.withIndex()) { if (t.amostras.isEmpty()) continue; val ns = notas(t, n0, n1); if (t.foto) { val x = ns[0]; if (x.nit >= BORRADO) r += Momento(r.size, t.fonte, q, 1.0, 0.0, 6.0, x.v * .9, x.nit, 1.0, 0.0, x.ros, t.amostras[0].marca, true); continue }
            val livre = BooleanArray(ns.size) { true }; val dur = t.amostras.last().t - t.amostras.first().t; var k = 0; val limite = (dur / 3.5).toInt() + 1
            while (k < min(40, limite)) { val i = ns.indices.filter { livre[it] }.maxByOrNull { ns[it].v - .04 * (if (it < 3 || it > ns.size - 4) 1 else 0) } ?: break; val x = ns[i]; if (x.v < .24 || x.nit < BORRADO) break; var a = i; var z = i; while (a > 0 && livre[a - 1] && ns[a - 1].v > x.v * .74 && ns[a - 1].nit >= BORRADO && t.amostras[i].t - t.amostras[a - 1].t < 3) a--; while (z < ns.size - 1 && livre[z + 1] && ns[z + 1].v > x.v * .74 && ns[z + 1].nit >= BORRADO && t.amostras[z + 1].t - t.amostras[i].t < 3) z++
                val m = Momento(r.size, t.fonte, q, t.amostras[i].t, t.amostras[a].t, t.amostras[z].t, x.v, x.nit, x.cal, x.mov, x.ros, t.amostras[i].marca, false); for (j in ns.indices) if (t.amostras[j].t > m.de - .8 && t.amostras[j].t < m.ate + .8) livre[j] = false
                if (m.ate - m.de >= .5 || dur < 1.2) r += m; k++ } }
        return r }

    // ---------- cortes ----------
    private val RAPIDO = listOf(doubleArrayOf(1.0, 1.0, 1.0, 1.0), doubleArrayOf(1.0, 1.0, .5, .5, 1.0), doubleArrayOf(1.0, 1.0, 2.0), doubleArrayOf(1.0, 1.0, 1.0, 1.0), doubleArrayOf(.5, .5, .5, .5, 1.0, 1.0), doubleArrayOf(1.5, 1.5, 1.0)); private val MEDIO = listOf(doubleArrayOf(1.0, 2.0, 1.0), doubleArrayOf(1.5, 1.5, 1.0), doubleArrayOf(1.0, 1.0, 2.0), doubleArrayOf(1.0, 1.0, 1.0, 1.0)); private val CALMO = listOf(doubleArrayOf(2.0, 2.0), doubleArrayOf(2.0, 1.0, 1.0), doubleArrayOf(1.5, 1.5, 1.0))
    private val MIX_A = listOf(doubleArrayOf(1.0, 1.0, 2.0), doubleArrayOf(2.0, 1.0, 1.0), doubleArrayOf(1.5, 1.5, 1.0), doubleArrayOf(.5, .5, .5, .5, 2.0), doubleArrayOf(3.0, 1.0), doubleArrayOf(1.0, 1.0, 1.0, 1.0)); private val MIX_M = listOf(doubleArrayOf(2.0, 2.0), doubleArrayOf(1.5, 1.5, 1.0), doubleArrayOf(3.0, 1.0), doubleArrayOf(2.0, 1.0, 1.0)); private val MIX_B = listOf(doubleArrayOf(4.0), doubleArrayOf(3.0, 3.0, 2.0), doubleArrayOf(2.0, 2.0, 4.0), doubleArrayOf(3.0, 2.0, 3.0))
    /** onde a música começa a tocar no vídeo: uns 4 segundos antes da entrada forte, sempre num tempo 1 */
    fun comeco(m: Musica, sobra: Double): Int { if (m.batidas.size < 12) return 0; val e = if (m.entrada > 0) m.batidaEm(m.entrada) else -1; if (e < 0) return m.tempo1.coerceAtMost(m.batidas.size - 1); val volta = Math.round(4.0 * m.bpm / 60 / 4).toInt().coerceAtLeast(1) * 4; val i = max(0, e - volta); return if (m.dur - m.batidas[i] < sobra) max(0, m.batidaEm(max(0.0, m.dur - sobra)).let { it - (it - m.tempo1).mod(4) }) else i }
    /** os instantes dos cortes, em segundos da música, contados pela batida. Para em alvo segundos ou, se n > 0, em exatamente n planos. lento = estica tudo (2 = metade dos cortes) */
    fun cortes(m: Musica, p: Pedido, alvo: Double, n: Int = 0, lento: Double = 1.0, sorte: Int = 7): DoubleArray { val b0 = comeco(m, min(alvo, m.dur)); val r = java.util.Random(sorte.toLong()); val l = ArrayList<Double>(); var b = b0.toDouble(); val fimM = m.batidas.size - 1.0; val t0 = m.em(b); l += t0; val passo = 60 / m.bpm; val esc = (if (passo < .40) 2.0 else if (passo > .80) .5 else 1.0) * lento
        fun cheio() = if (n > 0) l.size > n else l.last() - t0 >= alvo - passo
            fun corta(d: Double) { if (cheio()) return; var x = b + d; if (x > fimM) x = fimM; if (x - b < .2) return; b = x; l += m.em(x) }
        val e = if (m.entrada > 0) m.batidaEm(m.entrada) else -1; if (p.ritmo != Ritmo.BPM) { if (e > b0 + 5 && m.em(e.toDouble()) - t0 < 7.5) { val f = (e - b0).toDouble(); corta(f / 2); corta(f / 4); corta(f / 4) } else corta(4.0 * max(1.0, esc / 1.0).coerceAtMost(1.5)) }
        var ult = -1; var ultRajada = false; var trava = 0; while (!cheio() && b < fimM - .3 && trava++ < 4000) { val i = b.toInt().coerceIn(0, m.energia.size - 1); val en = m.energia[i]
            if (p.ritmo == Ritmo.BPM) { val q = if (p.passo > 0) p.passo.toDouble() else if (passo < .45) 4.0 else if (passo < .9) 2.0 else 1.0; corta(q * lento); continue }
            val ps = if (p.ritmo == Ritmo.DINAMICO) (if (en > .55) RAPIDO else if (en > .3) MEDIO else CALMO) else if (en > .62) MIX_A else if (en > .3) MIX_M else MIX_B; var k = r.nextInt(ps.size); if (k == ult || ultRajada && ps[k].count { it < 1 } > 2) k = (k + 1) % ps.size; ult = k; ultRajada = ps[k].count { it < 1 } > 2; val q = if (ps[k].minOf { it } * esc * passo < .24) esc * 2 else esc; for (d in ps[k]) corta(d * q) }
        if (n > 0 && l.size > n + 1) while (l.size > n + 1) l.removeAt(l.lastIndex); return l.toDoubleArray() }

    // ---------- escolha ----------
    /** escolhe n momentos: nota alta, todo o evento coberto, sem repetir cena. Abertura forte do começo da festa, final forte do fim dela */
    fun escolhe(ms: List<Momento>, n: Int, obrigados: Set<Int> = emptySet(), fora: Set<Int> = emptySet()): List<Momento> { val p = ms.filter { it.id !in fora }; if (p.isEmpty()) return emptyList(); val nt = (p.maxOf { it.tomada } + 1).toDouble(); val l = ArrayList<Momento>(); fun poe(m: Momento?) { if (m != null && m !in l) l += m }
        for (m in p) if (m.id in obrigados) poe(m); fun ros(m: Momento) = m.nota + .15 * m.rostos + .05 * m.mov
            if (l.size < n) poe(p.filter { it.tomada < max(1.0, nt * .25) && it !in l }.maxByOrNull(::ros)); if (l.size < n) poe(p.filter { it.tomada >= nt * .82 && it !in l }.maxByOrNull(::ros))
        val vagas = p.filter { it !in l }.toMutableList(); while (l.size < n && vagas.isNotEmpty()) { val m = vagas.maxByOrNull { c -> var v = c.nota; for (x in l) { if (x.tomada == c.tomada) { v -= .10; if (difere(x.marca, c.marca) < .05) v -= .08 } else if (abs(x.tomada - c.tomada) < nt / (n * 1.5)) v -= .03; if (difere(x.marca, c.marca) < .025) v -= .06 }; v }!!; l += m; vagas.remove(m) }
        return ordena(l) }
    fun ordena(l: List<Momento>): List<Momento> { val o = l.sortedWith(compareBy({ it.tomada }, { it.pico })); if (o.size < 4) return o; val nt = o.last().tomada + 1.0; fun ros(m: Momento) = m.nota + .15 * m.rostos + .05 * m.mov
            val a = o.filter { it.tomada <= nt * .25 }.maxByOrNull(::ros) ?: o[0]; val z = o.filter { it !== a && it.tomada >= nt * .8 }.maxByOrNull(::ros) ?: o.last { it !== a }; return listOf(a) + o.filter { it !== a && it !== z } + z }

    class Plano(val momentos: List<Momento>, val cortes: DoubleArray)
    /** primeira montagem: a duração manda no número de cortes; se faltar momento bom, corta mais devagar, e só então encurta */
    fun planeja(ms: List<Momento>, m: Musica, p: Pedido): Plano { val alvo = min(p.alvo, m.dur - .3); val bons = ms.filter { it.nota > .34 }.ifEmpty { ms }; var c = cortes(m, p, alvo); if (c.size - 1 > bons.size) for (l in listOf(1.5, 2.0)) { c = cortes(m, p, alvo, 0, l); if (c.size - 1 <= bons.size) break }; val n = min(c.size - 1, bons.size); if (n < c.size - 1) c = c.copyOf(n + 1); return Plano(escolhe(bons, n), c) }
    /** remontagem com a lista que a pessoa fechou: todos entram, e a música decide de novo cada corte */
    fun refaz(l: List<Momento>, m: Musica, p: Pedido): Plano { val o = ordena(l); var c = cortes(m, p, m.dur, o.size); if (c.size - 1 < o.size) c = cortes(m, p, m.dur, o.size, .5); if (c.size - 1 < o.size) { val a = c[0]; val z = min(m.dur, m.batidas.last()); c = DoubleArray(o.size + 1) { a + (z - a) * it / o.size } }; return Plano(o, c) }

    // ---------- montagem ----------
    private const val FORA3 = .0254
    fun monta(pl: Plano, m: Musica, p: Pedido, meios: Map<String, Meio>, temMusica: Boolean, sorte: Int = 7, somDa: (Int) -> Int = { 0 }): Filme { val f = Filme(); f.formato = p.formato; val c = pl.cortes; val o = pl.momentos; if (o.isEmpty()) return f; for (x in o) meios[x.fonte]?.let { f.meios[x.fonte] = it }; val (tw, th) = f.tela; val empe = th > tw; val r = java.util.Random(sorte.toLong()); val t0 = c[0]; val passo = 60 / m.bpm; val total = ArrayList<Peca>(); val tres = HashSet<Int>()
        for ((i, x) in o.withIndex()) { val me = meios[x.fonte] ?: continue; var d = c[i + 1] - c[i]; if (i == o.lastIndex && o.size > 2) { d = max(d, 2.6).coerceAtMost(max(d, m.dur - c[i])); if (!x.foto) d = min(d, max(c[i + 1] - c[i], me.dur / .5)) }; val q = f.nova(if (x.foto) Tipo.FOTO else Tipo.VIDEO); q.fonte = x.fonte; q.mudo = !p.somDosTakes; if (p.somDosTakes) q.volume = .22; q.cheio = true
            if (x.foto) { q.de = 0.0; q.ate = d } else { val v = if (me.dur < d + .1) max(.12, (me.dur - .05) / d) else 1.0; val g = d * v; var a = x.pico - g * .45; if (g <= x.ate - x.de) a = a.coerceIn(x.de, x.ate - g) else a = min(a, x.de); a = a.coerceIn(0.0, max(0.0, me.dur - g - .02)); q.de = a; q.vel = v; q.ate = a + d * v }
            val deitado = me.w > me.h * 1.2; if (deitado && empe && p.tresTelas && d > passo * 1.4 && tw * 16 < th * 10) { q.cheio = false; q.cE = FORA3; q.cD = FORA3; tres += i } else if (!empe && me.h > me.w * 1.2) { q.cheio = false; q.fundo = 2 } else if (p.zoom && (x.foto || i % 4 == 2) && d > .5) Zooms.faz(q, if (i % 8 == 6) 1 else 0, if (x.foto) 1.12 else 1.08, 0.0, d, .5, .42)
            f.principal += q; total += q }
        // a imagem apaga junto com a música
        total.lastOrNull()?.let { q -> val d = q.dur; if (d > 1.4 && q.pontos.isEmpty()) q.pontos = listOf(doubleArrayOf(d - .8, q.x, q.y, q.esc, q.giro, 1.0), doubleArrayOf(d, q.x, q.y, q.esc, q.giro, 0.0)) }
        // três telas: a do meio entra primeiro, depois a de cima e a de baixo, meia batida entre elas
        for (i in tres) { val q = total[i]; val a = f.inicio(q); for ((k, y) in listOf(-1.0 / 3, 1.0 / 3).withIndex()) { val at = passo * .5 * (k + 1); if (at > q.dur - .2) continue; val z = f.nova(q.tipo); q.v.copyInto(z.v); z.fonte = q.fonte; z.pontos = emptyList(); z.y = y; z.ini = a + at; z.de = q.de + at * q.vel; z.ate = q.ate; z.mudo = true; z.trans = 0; f.camadas += z } }
        if (p.transicoes.isNotEmpty()) { var ult = -1; var falta = p.aCada; for (i in 1 until total.size) { falta--; if (falta > 0) continue; val a = total[i - 1]; val b = total[i]; if (i in tres || i - 1 in tres || a.dur < .36 || b.dur < .36) continue; var k = p.transicoes[r.nextInt(p.transicoes.size)]; if (k == ult && p.transicoes.size > 1) k = p.transicoes[(p.transicoes.indexOf(k) + 1) % p.transicoes.size]; ult = k; b.trans = k; b.transDur = min(.34, min(a.dur, b.dur) * .7); falta = p.aCada } }
        if (temMusica) { val s = f.nova(Tipo.SOM); s.fonte = p.musica; s.texto = p.nomeMusica; s.de = t0; s.ate = min(m.dur, t0 + f.total); s.saiSom = min(1.5, s.dur / 4); s.ini = 0.0; f.camadas += s }
        // cada transição ganha o som dela; o mesmo não toca duas vezes seguidas
        if (p.sons && p.volSons > 0) { var ult = -1; for (b in f.principal.toList()) if (b.trans > 0) { var k = somDa(b.trans); if (k == ult && k in 0..1) k = 1 - k; ult = k; val dur = Sonzinhos.som(k).quadros / TAXA.toDouble(); f.camadas += f.nova(Tipo.SOM).apply { fonte = "som:$k"; texto = Sonzinhos.NOMES[k].first; ini = max(0.0, f.inicio(b) - Impacto.avanco(k)); ate = dur; volume = (if (k == 13) .20 else if (k == 11) .27 else .40) * p.volSons / 50.0 } } }
        f.arruma(); return f }
}
