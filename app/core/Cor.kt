package proedit.core

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** Cor: os ajustes e os filtros viram uma tabela que a placa de vídeo consulta. A prévia e o vídeo exportado usam a mesma. */
object Cor {
    /** os três últimos não são cor: a placa de vídeo faz olhando os vizinhos */
    val AJUSTES = listOf("Luz", "Contraste", "Saturação", "Temperatura", "Tom", "Áreas claras", "Sombras", "Desbotado", "Nitidez", "Vinheta", "Granulado")
    const val NITIDEZ = 8; const val VINHETA = 9; const val GRAO = 10
    /** a = ajustes na ordem acima; sombra e luz = cor somada nas partes escuras e claras */
    class Filtro(val nome: String, val grupo: String, vararg val a: Double, val sombra: Int = 0x808080, val luz: Int = 0x808080, val pb: Boolean = false, val filme: Pelicula? = null)
    val FILTROS = listOf(Filtro("Nenhum", ""),
        Filtro("Brasa", "Quentes", .05, .16, .10, .35, .04, -.10, .05, sombra = 0x7A7884, luz = 0x948270), Filtro("Fim de tarde", "Quentes", .06, .06, .16, .55, .10, .05, .10, .08, luz = 0x9A846C), Filtro("Mel", "Quentes", .08, -.04, .08, .42, -.02, .05, .15, .12), Filtro("Café", "Quentes", -.02, .12, -.30, .30, .0, -.08, .06, .14, sombra = 0x887C74),
        Filtro("Cinema", "Filme", -.02, .20, .02, .06, .0, -.14, -.04, sombra = 0x6C8490, luz = 0x968674), Filtro("Película", "Filme", .02, .10, -.08, .14, .03, -.12, .10, .26, sombra = 0x7C8486, luz = 0x8A8478), Filtro("Noite azul", "Filme", -.12, .18, -.12, -.40, .02, .0, -.05, sombra = 0x6E7C96), Filtro("Verde oliva", "Filme", .0, .12, -.18, .10, -.22, -.08, .04, .10, sombra = 0x788476),
        Filtro("Pele limpa", "Retrato", .10, -.04, .04, .06, .03, .04, .20), Filtro("Pêssego", "Retrato", .12, -.06, .06, .16, .14, .08, .14, .06), Filtro("Estúdio", "Retrato", .08, .16, .04, -.03, .0, .08, -.02), Filtro("Suave", "Retrato", .08, -.18, -.08, .06, .04, -.04, .22, .16),
        Filtro("Vibrante", "Vivos", .04, .18, .42, .04, .02), Filtro("Neon", "Vivos", -.02, .24, .50, -.18, .22, .06, -.06, sombra = 0x746C98, luz = 0x927A90), Filtro("Praia", "Vivos", .10, .08, .28, -.10, -.06, .08, .12, luz = 0x88847C),
        Filtro("Gelo", "Frios", .08, .06, -.14, -.42, -.02, .06, .08), Filtro("Aço", "Frios", -.02, .24, -.46, -.20, -.02, .02, -.06), Filtro("Preto e branco", "Sem cor", .02, .14, pb = true), Filtro("Noir", "Sem cor", -.06, .46, .0, .0, .0, .06, -.18, pb = true), Filtro("Prata", "Sem cor", .08, -.06, .0, .0, .0, -.04, .16, .16, pb = true), Filtro("Sépia", "Sem cor", .03, .06, .0, .0, .0, -.05, .08, .12, sombra = 0x8A7E70, luz = 0x92866E, pb = true)) + Pelicula.TODAS.map { (n, g, p) -> Filtro(n, g, filme = p) }
    /** abas do painel de LUTs; os grupos antigos entram nas abas novas */
    val ABAS = listOf("Kodak", "Fujifilm", "Outros filmes", "Cinema", "Preto e branco", "Retrato", "Quentes", "Frios", "Vivos")
    fun aba(f: Filtro) = when (f.grupo) { "Filme" -> "Cinema"; "Sem cor" -> "Preto e branco"; else -> f.grupo }

    fun aplica(c: DoubleArray, a: DoubleArray, sombra: Int = 0x808080, luz: Int = 0x808080, pb: Boolean = false) {
        fun g(i: Int) = if (i < a.size) a[i] else 0.0
        var r = c[0]; var v = c[1]; var b = c[2]
        if (g(0) != 0.0) { val k = 2.0.pow(-g(0) * 1.1); r = r.pow(k); v = v.pow(k); b = b.pow(k) }
        if (g(3) != 0.0 || g(4) != 0.0) { val t = g(3) * .16; val m = g(4) * .12; r *= 1 + t + m * .5; b *= 1 - t + m * .5; v *= 1 - m }
        var y = .2126 * r + .7152 * v + .0722 * b
        if (g(5) != 0.0 || g(6) != 0.0) { val yy = y.coerceIn(0.0, 1.0); val d = g(5) * .34 * yy * yy * (1.15 - .55 * yy) + g(6) * .34 * (1 - yy) * (1 - yy) * min(1.0, yy * 5 + .15); val k = if (y > 1e-4) max(0.0, y + d) / y else 1.0; r = r * (k + 1) / 2 + d / 2; v = v * (k + 1) / 2 + d / 2; b = b * (k + 1) / 2 + d / 2 }
        if (g(1) != 0.0) { val k = g(1); fun s(x: Double): Double { val z = x.coerceIn(0.0, 1.0); return if (k > 0) z + (z * z * (3 - 2 * z) - z) * k * 1.5 else z + (.5 - z) * -k * .6 }; r = s(r); v = s(v); b = s(b) }
        y = .2126 * r + .7152 * v + .0722 * b; val s = if (pb) 0.0 else if (g(2) < 0) 1 + g(2) else 1 + g(2) * 1.1; r = y + (r - y) * s; v = y + (v - y) * s; b = y + (b - y) * s
        if (sombra != 0x808080 || luz != 0x808080) { val yy = y.coerceIn(0.0, 1.0); val e = (1 - yy) * (1 - yy) * min(1.0, yy * 4 + .25); val l = yy * yy; fun p(x: Double, q: Int) = x + ((sombra shr q and 255) - 128) / 255.0 * e * 1.6 + ((luz shr q and 255) - 128) / 255.0 * l * 1.4
            r = p(r, 16); v = p(v, 8); b = p(b, 0) }
        if (g(7) != 0.0) { val k = g(7); if (k > 0) { r = r * (1 - .22 * k) + .16 * k; v = v * (1 - .22 * k) + .16 * k; b = b * (1 - .22 * k) + .17 * k } else { val z = .10 * -k; r = (r - z) / (1 - z); v = (v - z) / (1 - z); b = (b - z) / (1 - z) } }
        c[0] = r.coerceIn(0.0, 1.0); c[1] = v.coerceIn(0.0, 1.0); c[2] = b.coerceIn(0.0, 1.0)
    }
    /** força do filtro vem de -1 a 1 com o meio valendo 80% */
    /** a transformação 3x4 mais parecida com o LUT (mínimos quadrados): serve para a prévia leve, que só aceita matriz */
    fun matriz(p: Peca): DoubleArray { val a = Array(4) { DoubleArray(7) }; for (i in 0..5) for (j in 0..5) for (k in 0..5) { val e = doubleArrayOf(i / 5.0, j / 5.0, k / 5.0, 1.0); val o = doubleArrayOf(e[0], e[1], e[2]); pinta(o, p); for (l in 0..3) { for (c in 0..3) a[l][c] += e[l] * e[c]; for (c in 0..2) a[l][4 + c] += e[l] * o[c] } }
        for (i in 0..3) { val d = a[i][i]; for (c in 0..6) a[i][c] /= d; for (l in 0..3) if (l != i) { val f = a[l][i]; for (c in 0..6) a[l][c] -= f * a[i][c] } }; return DoubleArray(12) { a[it % 4][4 + it / 4] } }
    fun forca(v: Double) = entre(v, 0.0, .8, 1.0)
    fun pinta(c: DoubleArray, p: Peca) { val f = FILTROS.getOrNull(p.filtro) ?: FILTROS[0]; if (p.filtro > 0) { val o = c.clone(); if (f.filme != null) f.filme.faz(c) else aplica(c, f.a, f.sombra, f.luz, f.pb); val k = forca(p.fForca); for (i in 0..2) c[i] = o[i] + (c[i] - o[i]) * k }; aplica(c, p.ajustes); if (temMais(p)) mais(c, p) }
    private val MAIS = (66 until Peca.CURVAS + 20).toList() + (Peca.MISTO until Peca.UMA + 11).toList()
    /** todos os números que o painel "Ajuste de cor" mexe (sem o LUT) */
    val TUDO = Ajuste.DE_COR.flatMap { Ajuste.PARTES[it].quais }.filter { it != 22 && it != 23 }
    fun mexida(p: Peca) = TUDO.any { p.v[it] != Peca.PADRAO[it] }
    /** as oito famílias de cor, em graus na roda, e a cor de cada uma na tela */
    val FAMILIAS = listOf(Triple("Vermelho", 0.0, 0xFFF0413A.toInt()), Triple("Laranja e pele", 28.0, 0xFFFF9340.toInt()), Triple("Amarelo", 56.0, 0xFFFFD23A.toInt()), Triple("Verde", 118.0, 0xFF3CCB5A.toInt()), Triple("Ciano", 178.0, 0xFF2FD0D6.toInt()), Triple("Azul", 222.0, 0xFF3C74FF.toInt()), Triple("Roxo", 272.0, 0xFF9656F5.toInt()), Triple("Rosa", 322.0, 0xFFFF55A8.toInt()))
    private fun liso(a: Double, b: Double, x: Double): Double { val u = ((x - a) / (b - a)).coerceIn(0.0, 1.0); return u * u * (3 - 2 * u) }
    /** cor -> matiz em graus, saturação e luz */
    fun hsl(r: Double, g: Double, b: Double): DoubleArray { val mx = max(r, max(g, b)); val mn = min(r, min(g, b)); val l = (mx + mn) / 2; val d = mx - mn; if (d < 1e-5) return doubleArrayOf(0.0, 0.0, l); val s = d / (1 - kotlin.math.abs(2 * l - 1)).coerceAtLeast(1e-4); val h = if (mx == r) ((g - b) / d + 6) % 6 else if (mx == g) (b - r) / d + 2 else (r - g) / d + 4; return doubleArrayOf(h * 60, min(1.0, s), l) }
    private fun rgb(h: Double, s: Double, l: Double, c: DoubleArray) { val q = (1 - kotlin.math.abs(2 * l - 1)) * s; val z = ((h % 360) + 360) % 360 / 60; val x = q * (1 - kotlin.math.abs(z % 2 - 1)); val m = l - q / 2; val k = z.toInt(); c[0] = m + (if (k == 0 || k == 5) q else if (k == 1 || k == 4) x else 0.0); c[1] = m + (if (k == 1 || k == 2) q else if (k == 0 || k == 3) x else 0.0); c[2] = m + (if (k == 3 || k == 4) q else if (k == 2 || k == 5) x else 0.0) }
    /** muda matiz, saturação e luz de um ponto, com peso w; a luz mexe sem lavar a cor */
    private fun vira(c: DoubleArray, z: DoubleArray, w: Double, dh: Double, ds: Double, dl: Double) { val s = if (ds < 0) z[1] * (1 + ds * w) else z[1] + (1 - z[1]) * z[1] * ds * w * 1.3; rgb(z[0] + dh * w, s.coerceIn(0.0, 1.0), z[2], c); if (dl != 0.0) { val y0 = .2126 * c[0] + .7152 * c[1] + .0722 * c[2]; val k = 1 + dl * w * (if (dl > 0) .75 * (1 - y0) + .15 else .8); for (i in 0..2) c[i] = c[i] * k } }
    /** cada família de cor com o seu matiz, saturação e luz. Entre duas famílias o efeito vai passando de uma para a outra */
    private fun misto(c: DoubleArray, v: DoubleArray) { val z = hsl(c[0], c[1], c[2]); val cr = max(c[0], max(c[1], c[2])) - min(c[0], min(c[1], c[2])); val peso = liso(.015, .14, cr); if (peso <= 0) return; val n = FAMILIAS.size; var a = n - 1; for (i in 0 until n) if (z[0] >= FAMILIAS[i].second) a = i; val b = (a + 1) % n; val h0 = FAMILIAS[a].second; val h1 = FAMILIAS[b].second + if (b == 0) 360 else 0; val t = liso(0.0, 1.0, ((z[0] - h0) / (h1 - h0)).coerceIn(0.0, 1.0)); fun m(k: Int) = v[Peca.MISTO + a * 3 + k] * (1 - t) + v[Peca.MISTO + b * 3 + k] * t
        val dh = m(0) * 34; val ds = m(1); val dl = m(2); if (dh == 0.0 && ds == 0.0 && dl == 0.0) return; vira(c, z, peso, dh, ds, dl) }
    /** quanto um ponto pertence à cor escolhida, de 0 a 1 */
    fun daCor(c: DoubleArray, v: DoubleArray): Double { val u = Peca.UMA; val z = hsl(c[0], c[1], c[2]); val h0 = v[u + 1]; val s0 = v[u + 2]; val l0 = v[u + 3]; val al = entre(v[u + 4], 7.0, 24.0, 75.0); val su = entre(v[u + 5], .15, .6, 1.6); val cr = max(c[0], max(c[1], c[2])) - min(c[0], min(c[1], c[2]))
        val w = if (s0 < .09) (1 - liso(.05 + al / 400, .05 + al / 400 + .10 * su, cr)) * (1 - liso(.10 + al / 200, .10 + al / 200 + .25 * su, kotlin.math.abs(z[2] - l0))) else { var d = kotlin.math.abs(z[0] - h0) % 360; if (d > 180) d = 360 - d; (1 - liso(al, al + al * su, d)) * liso(.03, .03 + .13 * min(1.0, s0 * 1.6), cr) * (1 - .85 * liso(.30 + al / 130, .55 + al / 110, kotlin.math.abs(z[2] - l0))) }; return if (v[u + 9] > .5) 1 - w else w }
    private fun uma(c: DoubleArray, v: DoubleArray) { val u = Peca.UMA; val w = daCor(c, v); if (v[u + 10] > .5) { val y = .2126 * c[0] + .7152 * c[1] + .0722 * c[2]; for (i in 0..2) c[i] = c[i] * w + (y * .30 + .10) * (1 - w); return }; if (w <= 0) return; vira(c, hsl(c[0], c[1], c[2]), w, v[u + 6] * 180, v[u + 7], v[u + 8]) }
    /** temperatura e tom que deixam esta cor sem cor (cinza ou branca). c = 0 a 1 */
    fun equilibra(r: Double, g: Double, b: Double): Pair<Double, Double> { val a = r; val b1 = .5 * r + g; val c1 = g - r; val d = -b; val e = .5 * b + g; val f = g - b; val det = a * e - b1 * d; if (kotlin.math.abs(det) < 1e-6) return 0.0 to 0.0; val t = (c1 * e - b1 * f) / det; val m = (a * f - c1 * d) / det; return (t / .16).coerceIn(-1.0, 1.0) to (m / .12).coerceIn(-1.0, 1.0) }
    /** olha a imagem e propõe exposição, claros, pretos e o branco certo. px = um quadro pequeno, já com o LUT */
    fun automatico(px: IntArray): Map<Int, Double> { val n = px.size; if (n < 50) return emptyMap(); val ys = DoubleArray(n); var sr = 0.0; var sg = 0.0; var sb = 0.0; var sw = 0.0; for (i in 0 until n) { val r = (px[i] shr 16 and 255) / 255.0; val g = (px[i] shr 8 and 255) / 255.0; val b = (px[i] and 255) / 255.0; val y = .2126 * r + .7152 * g + .0722 * b; ys[i] = y; val cr = max(r, max(g, b)) - min(r, min(g, b)); val w = (1 - liso(.06, .26, cr)) * liso(.08, .25, y) * (1 - liso(.90, .99, y)); sr += r * w; sg += g * w; sb += b * w; sw += w }
        ys.sort(); val lo = ys[n / 100]; val hi = ys[n - 1 - n / 100]; val med = ys[n / 2].coerceIn(.06, .94); val o = HashMap<Int, Double>(); val J = Peca.AJ; val alvo = .45 + (med - .45) * .35; val k = kotlin.math.ln(alvo) / kotlin.math.ln(med); val e = (-kotlin.math.ln(k) / kotlin.math.ln(2.0) / 1.1).coerceIn(-.55, .55); o[J] = e; val p = 2.0.pow(-e * 1.1); val h2 = hi.coerceAtLeast(.01).pow(p); val l2 = lo.coerceAtLeast(0.0).pow(p); o[66] = ((1 - h2 / .97) / .28).coerceIn(0.0, .8); if (h2 > .985) o[J + 5] = -.28; o[67] = (((.025 - l2) / (1 - l2)) / .16).coerceIn(-.8, 0.0); o[68] = .14
        if (sw > n * .03) { val (t, m) = equilibra((sr / sw).pow(p), (sg / sw).pow(p), (sb / sw).pow(p)); o[J + 3] = (t * .7).coerceIn(-.6, .6); o[J + 4] = (m * .7).coerceIn(-.6, .6) }; return o.mapValues { (_, x) -> Math.round(x * 100) / 100.0 } }
    private fun temMais(p: Peca) = MAIS.any { p.v[it] != 0.0 }
    /** brancos, pretos, vibração, rodas e curvas */
    private fun mais(c: DoubleArray, p: Peca) { var r = c[0]; var g = c[1]; var b = c[2]
        if (p.brancos != 0.0 || p.pretos != 0.0) { val w = 1 - p.brancos * .28; val k = p.pretos * .16; fun n(x: Double): Double { val z = (x / w).coerceAtLeast(0.0); return if (k < 0) (z + k * (1 - z).coerceAtLeast(0.0)).coerceAtLeast(0.0) else z + k * (1 - z).coerceAtLeast(0.0) * (1 - z).coerceAtLeast(0.0) }; r = n(r); g = n(g); b = n(b) }
        if (p.vibra != 0.0) { val mx = max(r, max(g, b)); val mn = min(r, min(g, b)); val s = if (mx > 1e-4) (mx - mn) / mx else 0.0; val pele = if (r > g && g > b) .55 else 1.0; val k = 1 + p.vibra * (if (p.vibra > 0) (1 - s) * (1 - s) * 1.5 * pele else 1.0 * (1 - s * .4)); val y = .2126 * r + .7152 * g + .0722 * b; r = y + (r - y) * k; g = y + (g - y) * k; b = y + (b - y) * k }
        for (z in 0..2) { val i = Peca.RODAS + z * 3; val x = p.v[i]; val q = p.v[i + 1]; val l = p.v[i + 2]; if (x == 0.0 && q == 0.0 && l == 0.0) continue; val y = (.2126 * r + .7152 * g + .0722 * b).coerceIn(0.0, 1.0); val w = when (z) { 0 -> (1 - y) * (1 - y); 1 -> 4 * y * (1 - y); else -> y * y }
            // x para a direita = vermelho; as outras duas cores ficam a 120 graus
            val dr = x; val dg = -.5 * x + .866 * q; val db = -.5 * x - .866 * q; r += w * (dr * .22 + l * .24); g += w * (dg * .22 + l * .24); b += w * (db * .22 + l * .24) }
        fun cv(n: Int, x: Double) = curva(p.v, Peca.CURVAS + n * 5, x.coerceIn(0.0, 1.0))
            r = cv(1, cv(0, r)); g = cv(2, cv(0, g)); b = cv(3, cv(0, b)); c[0] = r.coerceIn(0.0, 1.0); c[1] = g.coerceIn(0.0, 1.0); c[2] = b.coerceIn(0.0, 1.0)
        val m0 = Peca.MISTO; var usa = false; for (i in m0 until m0 + 24) if (p.v[i] != 0.0) { usa = true; break }; if (usa) { misto(c, p.v); for (i in 0..2) c[i] = c[i].coerceIn(0.0, 1.0) }; if (p.v[Peca.UMA] > .5) { uma(c, p.v); for (i in 0..2) c[i] = c[i].coerceIn(0.0, 1.0) } }
    /** curva de cinco pontos (0, 25, 50, 75 e 100%), cada um com o quanto sobe ou desce; passa macia por todos */
    fun curva(v: DoubleArray, i: Int, x: Double): Double { if (v[i] == 0.0 && v[i + 1] == 0.0 && v[i + 2] == 0.0 && v[i + 3] == 0.0 && v[i + 4] == 0.0) return x; val k = min(3, (x * 4).toInt()); val t = x * 4 - k; fun y(n: Int) = n / 4.0 + v[i + n]
            val a = y(k); val b = y(k + 1)
        fun d(n: Int): Double { if (n == 0) return y(1) - y(0); if (n == 4) return y(4) - y(3); val e = y(n) - y(n - 1); val f = y(n + 1) - y(n); return if (e * f <= 0) 0.0 else 2 * e * f / (e + f) }
        val t2 = t * t; val t3 = t2 * t; return ((2 * t3 - 3 * t2 + 1) * a + (t3 - 2 * t2 + t) * d(k) + (-2 * t3 + 3 * t2) * b + (t3 - t2) * d(k + 1)).coerceIn(0.0, 1.0) }
    fun neutra(p: Peca) = p.filtro == 0 && (0 until NITIDEZ).all { p.ajuste(it) == 0.0 } && !temMais(p)
    fun chave(p: Peca) = "${p.filtro} ${p.fForca} " + (0 until NITIDEZ).joinToString(" ") { "${p.ajuste(it)}" } + (if (temMais(p)) MAIS.joinToString(" ", " ") { "${p.v[it]}" } else "")
    const val L = 32
    /** tabela de L x L x L: L quadradinhos lado a lado, vermelho na horizontal, verde na vertical, azul de um para outro */
    fun tabela(p: Peca, geral: Peca): IntArray { val o = IntArray(L * L * L); val c = DoubleArray(3); val n = (L - 1).toDouble()
        for (b in 0 until L) for (g in 0 until L) for (r in 0 until L) { c[0] = r / n; c[1] = g / n; c[2] = b / n; if (!neutra(p)) pinta(c, p); if (!neutra(geral)) pinta(c, geral); o[g * L * L + b * L + r] = 0xFF000000.toInt() or ((c[0] * 255 + .5).toInt() shl 16) or ((c[1] * 255 + .5).toInt() shl 8) or (c[2] * 255 + .5).toInt() }
        return o }
}
