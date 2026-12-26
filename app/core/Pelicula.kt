package proedit.core

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** Emulação de filme, feita aqui a partir do jeito que cada um responde: curva própria para cada cor (pé e ombro), preto e branco que não chegam no fim,
 *  cada tom puxado para o lado dele e cor forte que escurece, como tinta de verdade. São inspiradas nos filmes, não são os LUTs oficiais das marcas.
 *  cont = contraste; pr e br = cor do preto e do branco; gama = meio-tom de cada canal (menor clareia); sat = cor; dens = quanto a cor forte escurece
 *  tom, forca e luz = giro (graus), saturação e claridade de vermelho, amarelo, verde, ciano, azul e magenta; sombra, meio e alta = cor somada */
class Pelicula(val cont: Double = .5, val pr: Int = 0x000000, val br: Int = 0xFFFFFF, val gama: DoubleArray = G1, val sat: Double = 1.0, val dens: Double = .1, val tom: DoubleArray = Z, val forca: DoubleArray = Z, val luz: DoubleArray = Z,
    val sombra: Int = 0x808080, val meio: Int = 0x808080, val alta: Int = 0x808080, val expo: Double = 0.0, val pb: DoubleArray? = null, val especial: Int = 0) {
    private val k = max(.02, cont * 5.2); private val s0 = 1 / (1 + exp(k * PIVO)); private val s1 = 1 / (1 + exp(-k * (1 - PIVO)))
    private fun s(x: Double) = (1 / (1 + exp(-k * (x - PIVO))) - s0) / (s1 - s0)
    private fun h(c: Int, d: Int) = (c shr d and 255) / 255.0
    fun faz(c: DoubleArray) {
        var r = c[0]; var g = c[1]; var b = c[2]
        if (expo != 0.0) { val e = 2.0.pow(-expo); r = r.pow(e); g = g.pow(e); b = b.pow(e) }
        if (pb != null) { val y = (r * pb[0] + g * pb[1] + b * pb[2]).coerceIn(0.0, 1.0); r = y; g = y; b = y }
        else {
            if (especial == 1) { val y = .5 * g + .5 * b; r = r * .96 + .02; g = y; b = y * 1.02 }                       // duas tiras: só vermelho e verde-água
            if (especial == 2) { val y = r; val v = max(0.0, g - max(r, b)); r = min(1.0, r + v * 1.9 + g * .10); g = min(1.0, y * .62 + g * .18 + b * .1); b = min(1.0, b * .55 + g * .35 + v * .25) }   // infravermelho colorido
            // giro, saturação e claridade por tom
            val mx = max(r, max(g, b)); val mn = min(r, min(g, b)); var cr = mx - mn; if (cr > 1e-5) {
                var hu = when (mx) { r -> ((g - b) / cr + 6) % 6; g -> (b - r) / cr + 2; else -> (r - g) / cr + 4 }; val i = hu.toInt() % 6; val f = hu - hu.toInt(); fun m(a: DoubleArray) = a[i] * (1 - f) + a[(i + 1) % 6] * f
                val y0 = .2126 * r + .7152 * g + .0722 * b; hu = ((hu + m(tom) / 60) % 6 + 6) % 6; val cr0 = cr; cr *= (1 + m(forca)).coerceAtLeast(0.0) * sat; val x = cr * (1 - abs(hu % 2 - 1)); var nr = 0.0; var ng = 0.0; var nb = 0.0
                when (hu.toInt()) { 0 -> { nr = cr; ng = x }; 1 -> { nr = x; ng = cr }; 2 -> { ng = cr; nb = x }; 3 -> { ng = x; nb = cr }; 4 -> { nr = x; nb = cr }; else -> { nr = cr; nb = x } }
                val y1 = .2126 * nr + .7152 * ng + .0722 * nb; val y = y0 * (1 + m(luz) * cr0 * 1.4) * (1 - dens * cr0 * .55); r = nr + y - y1; g = ng + y - y1; b = nb + y - y1 } }
        fun t(x0: Double, gm: Double, d: Int): Double { val x = x0.coerceIn(0.0, 1.0).pow(gm); val a = h(pr, d); return a + (h(br, d) - a) * s(x) }
        r = t(r, gama[0], 16); g = t(g, gama[1], 8); b = t(b, gama[2], 0)
        val y = (.2126 * r + .7152 * g + .0722 * b).coerceIn(0.0, 1.0); val e = (1 - y) * (1 - y); val m = 4 * y * (1 - y); val l = y * y * (1 - .35 * y)
        fun p(x: Double, d: Int) = x + (h(sombra, d) - .502) * e * .9 + (h(meio, d) - .502) * m * .5 + (h(alta, d) - .502) * l * .9
        c[0] = p(r, 16).coerceIn(0.0, 1.0); c[1] = p(g, 8).coerceIn(0.0, 1.0); c[2] = p(b, 0).coerceIn(0.0, 1.0) }
    companion object {
        private const val PIVO = .43; private val Z = DoubleArray(6); private val G1 = doubleArrayOf(1.0, 1.0, 1.0)
        private fun d(vararg x: Double) = x
        val TODAS: List<Triple<String, String, Pelicula>> = listOf(
            // ---- Kodak ----                                                                                      vermelho amarelo verde ciano azul magenta
            Triple("Portra 160", "Kodak", Pelicula(.42, 0x0C0E12, 0xFCF8F0, d(.93, .95, 1.0), .90, .08, d(6.0, -4.0, -14.0, 4.0, -10.0, 4.0), d(-.06, -.05, -.28, -.18, -.15, -.10), d(.10, .06, .02, .04, .04, .0), 0x7C8284, 0x84817C, 0x868178)),
            Triple("Portra 400", "Kodak", Pelicula(.50, 0x0E0F10, 0xFDF6E8, d(.90, .95, 1.03), .96, .10, d(8.0, -6.0, -18.0, 2.0, -12.0, 4.0), d(.0, .02, -.30, -.20, -.18, -.12), d(.12, .08, .0, .02, .0, .0), 0x7E8080, 0x88827A, 0x8A8272)),
            Triple("Portra 800", "Kodak", Pelicula(.62, 0x100D0C, 0xFDF3E0, d(.88, .97, 1.06), 1.04, .16, d(10.0, -8.0, -18.0, 0.0, -10.0, 2.0), d(.08, .08, -.24, -.14, -.12, -.06), d(.08, .06, -.04, .0, -.04, .0), 0x827E7E, 0x8A8076, 0x8C8270)),
            Triple("Ektar 100", "Kodak", Pelicula(.72, 0x040506, 0xFFFBF2, d(.96, 1.0, 1.0), 1.22, .24, d(-2.0, -4.0, -8.0, -4.0, -12.0, 0.0), d(.16, .06, .0, .10, .12, .04), d(-.04, .02, -.08, -.04, -.10, .0), 0x7A8084, 0x827F7E, 0x86817A)),
            Triple("Gold 200", "Kodak", Pelicula(.55, 0x14100C, 0xFFF4D8, d(.88, .95, 1.12), 1.06, .14, d(12.0, -8.0, -22.0, -6.0, -10.0, 6.0), d(.06, .16, -.14, -.22, -.22, -.10), d(.06, .10, .0, .0, -.04, .0), 0x86807A, 0x8C8274, 0x928468)),
            Triple("ColorPlus 200", "Kodak", Pelicula(.46, 0x18120F, 0xFAEFD8, d(.90, .97, 1.08), .92, .12, d(10.0, -6.0, -20.0, 0.0, -8.0, 6.0), d(.04, .04, -.22, -.26, -.24, -.08), d(.02, .04, -.02, .0, -.04, .0), 0x8A7E7A, 0x88827A, 0x8C826E)),
            Triple("UltraMax 400", "Kodak", Pelicula(.66, 0x0A0E0E, 0xFFF6E4, d(.92, .96, 1.04), 1.12, .18, d(6.0, -6.0, -14.0, -6.0, -10.0, 2.0), d(.10, .10, -.06, -.04, .02, -.04), d(.02, .06, -.04, .0, -.06, .0), 0x788482, 0x868078, 0x8C8270)),
            Triple("Ektachrome E100", "Kodak", Pelicula(.64, 0x04060A, 0xF9FCFF, d(1.0, .98, .94), 1.10, .16, d(-2.0, 0.0, -4.0, 4.0, 4.0, 0.0), d(.04, .02, .0, .12, .16, .06), d(.0, .02, -.02, .02, -.04, .0), 0x7A8088, 0x7E8082, 0x7E8286)),
            Triple("Kodachrome 64", "Kodak", Pelicula(.84, 0x060404, 0xFFF6E6, d(.94, 1.02, 1.04), 1.12, .30, d(-4.0, -8.0, -10.0, 6.0, 6.0, -4.0), d(.20, .10, -.16, -.10, .06, .04), d(-.10, .04, -.14, -.08, -.18, -.06), 0x7E7E86, 0x867E78, 0x8C8272)),
            Triple("Vision3 250D", "Kodak", Pelicula(.36, 0x100F0F, 0xF6F0E4, d(.92, .94, .98), .90, .12, d(6.0, -4.0, -12.0, 2.0, -8.0, 2.0), d(.02, .0, -.18, -.12, -.10, -.08), d(.04, .04, .0, .0, -.02, .0), 0x7E8282, 0x84807C, 0x868074)),
            Triple("Vision3 500T", "Kodak", Pelicula(.44, 0x0A1014, 0xF4F0E6, d(.96, .95, .92), .94, .16, d(8.0, -4.0, -10.0, 6.0, -14.0, 0.0), d(.06, .0, -.22, .02, .0, -.10), d(.04, .02, -.04, .0, -.06, .0), 0x708488, 0x80817E, 0x888274)),
            Triple("Print 2383", "Kodak", Pelicula(.78, 0x070A0C, 0xFAF2E2, d(.94, .98, 1.04), 1.04, .30, d(6.0, -8.0, -12.0, 8.0, -16.0, 0.0), d(.08, .02, -.16, .0, -.04, -.08), d(.0, .02, -.10, -.04, -.14, -.02), 0x708488, 0x84807A, 0x8E8470)),
            Triple("Print 2393", "Kodak", Pelicula(.96, 0x030507, 0xFFF6E8, d(.95, 1.0, 1.03), 1.14, .36, d(4.0, -8.0, -12.0, 8.0, -14.0, 0.0), d(.10, .04, -.12, .04, .02, -.06), d(-.04, .02, -.12, -.06, -.18, -.04), 0x6E8288, 0x847F7A, 0x8E8472)),
            // ---- Fujifilm ----
            Triple("Pro 400H", "Fujifilm", Pelicula(.40, 0x0E1414, 0xFCFAF4, d(.93, .90, .92), .86, .06, d(-4.0, 4.0, 12.0, -6.0, -8.0, -4.0), d(-.08, -.16, -.22, -.04, -.14, -.02), d(.12, .08, .08, .08, .06, .06), 0x768682, 0x80837F, 0x84827E)),
            Triple("Superia 400", "Fujifilm", Pelicula(.58, 0x0A1010, 0xFBF8EE, d(.98, .94, .97), 1.06, .14, d(-4.0, 6.0, 10.0, -6.0, -6.0, -6.0), d(.08, -.04, .02, .06, .0, .10), d(.0, .02, .0, .0, -.04, .0), 0x748680, 0x81827E, 0x868074)),
            Triple("C200", "Fujifilm", Pelicula(.52, 0x0C1412, 0xF8F8EE, d(1.0, .93, .99), .94, .12, d(-4.0, 8.0, 14.0, -8.0, -8.0, -4.0), d(-.06, -.04, .0, .0, -.12, .0), d(.0, .04, .02, .02, -.02, .0), 0x74887E, 0x80837C, 0x848274)),
            Triple("Reala Ace", "Fujifilm", Pelicula(.48, 0x090C0E, 0xFCFAF4, d(.95, .94, .96), .98, .10, d(0.0, 2.0, 6.0, -2.0, -4.0, -2.0), d(.0, -.04, -.10, -.02, -.04, .02), d(.06, .04, .02, .02, .0, .02), 0x7A8483, 0x82817E, 0x84817C)),
            Triple("Velvia 50", "Fujifilm", Pelicula(.94, 0x030306, 0xFFFDF8, d(.99, 1.0, .98), 1.42, .34, d(-6.0, 2.0, 6.0, 2.0, 6.0, 4.0), d(.12, .08, .16, .08, .16, .18), d(-.06, .02, -.08, -.04, -.14, -.02), 0x827C88, 0x837E81, 0x837F7C)),
            Triple("Provia 100F", "Fujifilm", Pelicula(.62, 0x04060A, 0xFCFDFE, d(.99, .97, .95), 1.08, .16, d(-2.0, 2.0, 4.0, 0.0, 0.0, 0.0), d(.04, .02, .04, .06, .10, .04), d(.0, .02, .0, .0, -.06, .0), 0x7A8088, 0x7F8081, 0x808182)),
            Triple("Astia 100F", "Fujifilm", Pelicula(.42, 0x080A0E, 0xFEFCF8, d(.93, .94, .94), 1.04, .08, d(4.0, 0.0, 4.0, 0.0, 0.0, 2.0), d(-.10, -.04, .04, .06, .08, .04), d(.12, .06, .02, .02, .0, .04), 0x7C8086, 0x83807F, 0x83817E)),
            Triple("Classic Chrome", "Fujifilm", Pelicula(.70, 0x0A0C0E, 0xF6F5F0, d(1.02, 1.0, 1.0), .76, .22, d(6.0, -8.0, -10.0, 8.0, -14.0, 0.0), d(.02, -.16, -.24, .06, .0, -.20), d(-.04, -.04, -.10, -.04, -.10, -.04), 0x7A8285, 0x82807C, 0x848078)),
            Triple("Classic Neg", "Fujifilm", Pelicula(.82, 0x0C1414, 0xF8F2EA, d(.95, .98, 1.02), .90, .22, d(-6.0, -4.0, 16.0, 4.0, -10.0, -8.0), d(.14, -.10, -.18, .0, -.04, .06), d(.0, .02, -.08, -.02, -.08, .0), 0x6E8886, 0x857E7E, 0x8A8076)),
            Triple("Eterna", "Fujifilm", Pelicula(.26, 0x10140F, 0xEDEDE6, d(.98, .95, .97), .72, .10, d(4.0, -2.0, 4.0, 2.0, -8.0, 0.0), d(-.04, -.08, -.12, -.04, -.08, -.12), d(.02, .02, .0, .0, -.02, .0), 0x788483, 0x80817F, 0x838179)),
            Triple("Eterna sem prata", "Fujifilm", Pelicula(1.02, 0x060808, 0xF4F4EE, d(1.02, 1.0, 1.0), .46, .16, d(4.0, -2.0, 4.0, 2.0, -6.0, 0.0), Z, d(.0, .0, -.04, .0, -.06, .0), 0x7A8386, 0x818080, 0x848178)),
            Triple("Nostalgic Neg", "Fujifilm", Pelicula(.58, 0x12100E, 0xFCEFD2, d(.90, .96, 1.08), .98, .20, d(10.0, -8.0, -14.0, -2.0, -8.0, 4.0), d(.08, .06, -.20, -.16, -.10, -.06), d(.0, .04, -.06, -.04, -.08, .0), 0x827F7E, 0x888178, 0x968668)),
            Triple("Print 3513", "Fujifilm", Pelicula(.74, 0x050B0C, 0xF6F6EC, d(1.0, .96, .99), .98, .28, d(2.0, -2.0, 6.0, 2.0, -12.0, -4.0), d(.06, -.04, -.06, .04, .0, -.04), d(.0, .02, -.08, -.02, -.12, .0), 0x6E8886, 0x7F827E, 0x878376)),
            // ---- outros filmes ----
            Triple("CineStill 800T", "Outros filmes", Pelicula(.60, 0x08111A, 0xF6F4F0, d(1.04, .98, .84), 1.04, .18, d(10.0, -6.0, 4.0, 4.0, -8.0, 4.0), d(.18, -.04, -.22, .10, .12, .04), d(.06, .02, -.06, .0, -.04, .0), 0x688492, 0x7C808A, 0x8C7E74)),
            Triple("CineStill 50D", "Outros filmes", Pelicula(.50, 0x0B0C0D, 0xFBF7EE, d(.93, .95, .97), 1.04, .12, d(4.0, -4.0, -8.0, 4.0, -8.0, 0.0), d(.08, .02, -.12, .04, .04, .0), d(.04, .04, .0, .0, -.04, .0), 0x7A8284, 0x84807C, 0x888176)),
            Triple("Agfa Vista 200", "Outros filmes", Pelicula(.64, 0x0E0B0C, 0xFFF8EC, d(.92, .98, 1.02), 1.18, .16, d(-6.0, -4.0, -4.0, 0.0, -4.0, -4.0), d(.28, .08, -.04, .04, .06, .12), d(-.02, .04, -.04, .0, -.06, .0), 0x827E82, 0x867E7A, 0x8A8074)),
            Triple("Polaroid 600", "Outros filmes", Pelicula(.36, 0x1C2422, 0xF8F0D6, d(.96, .92, .98), .80, .08, d(8.0, -4.0, 8.0, -8.0, -16.0, 4.0), d(-.04, -.02, -.20, .0, -.16, -.10), d(.06, .06, .02, .04, .02, .0), 0x6E8A88, 0x82827A, 0x948868)),
            Triple("Polaroid SX-70", "Outros filmes", Pelicula(.34, 0x2A1E1A, 0xF6E6C4, d(.86, .95, 1.10), .82, .10, d(10.0, -8.0, -20.0, -10.0, -10.0, 6.0), d(.02, .06, -.24, -.30, -.30, -.04), d(.04, .06, .0, .0, .0, .0), 0x8C7E78, 0x8C8274, 0x988662)),
            Triple("Processo cruzado", "Outros filmes", Pelicula(1.00, 0x060A1C, 0xFCFCCE, d(1.04, .92, 1.10), 1.30, .16, d(4.0, 6.0, -10.0, -10.0, 8.0, -6.0), d(.06, .20, .14, .06, .08, .0), d(.0, .06, .02, .0, -.10, .0), 0x708098, 0x80867A, 0x8C9060)),
            Triple("Roxo", "Outros filmes", Pelicula(.58, 0x120C1A, 0xFBF6EC, d(.94, 1.02, .94), 1.04, .14, d(6.0, 24.0, 140.0, 60.0, 20.0, 4.0), d(-.02, -.10, -.06, -.04, .06, .06), d(.04, .02, -.06, -.04, -.04, .0), 0x86789A, 0x847C86, 0x88806E)),
            Triple("Infravermelho", "Outros filmes", Pelicula(.62, 0x0A0A10, 0xFFF8F2, d(.96, 1.02, .98), 1.16, .14, Z, d(.06, .0, .0, .04, .08, .10), Z, 0x7C7E8A, 0x847E80, 0x88807A, especial = 2)),
            Triple("Expirado", "Outros filmes", Pelicula(.32, 0x261C2A, 0xF2E6C6, d(.92, .98, 1.02), .76, .08, d(10.0, 4.0, 14.0, -10.0, -14.0, 8.0), d(-.04, -.06, -.16, -.18, -.12, .04), d(.02, .04, .0, .0, .0, .0), 0x8E7A92, 0x84827A, 0x968A64)),
            // ---- cinema ----
            Triple("Teal e laranja", "Cinema", Pelicula(.78, 0x040C10, 0xFFF6E8, d(.94, .98, 1.02), 1.10, .22, d(12.0, -18.0, 46.0, 0.0, -28.0, -20.0), d(.10, .0, -.40, .02, -.06, -.30), d(.06, .02, -.12, -.06, -.12, -.06), 0x5E8894, 0x868078, 0x968672)),
            Triple("Superprodução", "Cinema", Pelicula(.88, 0x03080E, 0xFAF6EE, d(.97, .99, .97), .92, .28, d(10.0, -14.0, 40.0, 6.0, -20.0, -10.0), d(.04, -.08, -.34, .0, -.02, -.24), d(.02, .0, -.14, -.06, -.14, -.06), 0x68828E, 0x80807F, 0x8C8276)),
            Triple("Sem prata", "Cinema", Pelicula(1.18, 0x050606, 0xF8F8F4, d(1.03, 1.02, 1.0), .40, .10, d(6.0, -4.0, 6.0, 2.0, -8.0, 0.0), Z, Z, 0x7B8285, 0x818080, 0x838179)),
            Triple("Dia para noite", "Cinema", Pelicula(.58, 0x02050C, 0xB4C8E0, d(1.36, 1.22, 1.04), .56, .18, d(0.0, 10.0, 30.0, 10.0, 0.0, -10.0), d(-.30, -.34, -.30, .0, .10, -.10), Z, 0x74809A, 0x788090, 0x7A828C)),
            Triple("Duas tiras (1930)", "Cinema", Pelicula(.66, 0x0C0E0E, 0xFBF2DE, d(.94, .98, 1.02), 1.02, .14, d(6.0, .0, .0, .0, .0, .0), d(.06, .0, .0, .06, .0, .0), Z, 0x768484, 0x857F7A, 0x8A8272, especial = 1)),
            Triple("Três tiras (1950)", "Cinema", Pelicula(.86, 0x060405, 0xFFF8EA, d(.96, 1.0, 1.02), 1.48, .34, d(-4.0, -4.0, -4.0, 2.0, 4.0, -2.0), d(.16, .10, .06, .06, .14, .12), d(-.10, .04, -.10, -.06, -.16, -.06), 0x7E7E84, 0x847E7A, 0x8A8274)),
            Triple("Anos 70", "Cinema", Pelicula(.44, 0x1C130E, 0xF8E8C6, d(.86, .96, 1.14), .88, .16, d(12.0, -10.0, -28.0, -20.0, -10.0, 8.0), d(.06, .10, -.24, -.34, -.34, -.06), d(.0, .06, -.04, -.02, -.04, .0), 0x8C7E72, 0x8C8274, 0x968664)),
            Triple("Neo noir", "Cinema", Pelicula(1.06, 0x020609, 0xF2EEE2, d(1.10, 1.10, 1.06), .58, .30, d(8.0, -10.0, 24.0, 4.0, -12.0, 0.0), d(.14, .0, -.36, .0, .0, -.20), d(.0, .0, -.12, -.06, -.12, .0), 0x688288, 0x7F807E, 0x8E836E)),
            Triple("Ficção fria", "Cinema", Pelicula(.72, 0x040A12, 0xF2FAFF, d(1.06, .97, .90), .66, .18, d(4.0, 6.0, 40.0, 6.0, -4.0, -6.0), d(.0, -.26, -.30, .10, .10, -.10), d(.02, .0, -.06, .0, -.04, .0), 0x6A8492, 0x7A8288, 0x7E8488)),
            Triple("Faroeste", "Cinema", Pelicula(.74, 0x120B06, 0xFFECC4, d(.88, .97, 1.16), .84, .22, d(12.0, -10.0, -34.0, -50.0, -30.0, 10.0), d(.04, .10, -.26, -.44, -.46, -.10), d(.0, .08, -.06, -.06, -.08, .0), 0x887E76, 0x90826E, 0x9A8660)),
            Triple("Código verde", "Cinema", Pelicula(.86, 0x040C06, 0xE8F6DC, d(1.12, .92, 1.10), .54, .18, d(10.0, 14.0, 0.0, -20.0, -30.0, 0.0), d(-.20, .0, .0, -.10, -.30, -.30), Z, 0x748C78, 0x7A8874, 0x82887A)),
            Triple("Noite neon", "Cinema", Pelicula(.80, 0x0A0418, 0xFDF2FF, d(.98, 1.08, .90), 1.26, .20, d(-14.0, -24.0, 40.0, 0.0, 8.0, 10.0), d(.10, -.10, -.20, .16, .20, .24), d(.02, .0, -.10, .0, -.04, .04), 0x7C6C9E, 0x867886, 0x80828A)),
            // ---- preto e branco ----
            Triple("Tri-X 400", "Preto e branco", Pelicula(.92, 0x070707, 0xF8F8F6, d(.96, .96, .96), pb = d(.30, .52, .18))), Triple("T-Max 100", "Preto e branco", Pelicula(.66, 0x050505, 0xFCFCFC, d(.96, .96, .96), pb = d(.34, .50, .16))),
            Triple("HP5 Plus", "Preto e branco", Pelicula(.54, 0x0F0F0F, 0xF4F4F2, d(.92, .92, .92), pb = d(.36, .46, .18))), Triple("Delta 3200", "Preto e branco", Pelicula(1.14, 0x0A0A0A, 0xFAFAF8, d(.90, .90, .90), pb = d(.40, .42, .18))),
            Triple("Acros 100", "Preto e branco", Pelicula(.74, 0x040506, 0xFBFCFD, d(1.0, 1.0, .98), sombra = 0x7E8084, pb = d(.22, .56, .22))), Triple("Double-X 5222", "Preto e branco", Pelicula(.80, 0x0B0A09, 0xF4F0E8, d(.98, .99, 1.0), alta = 0x83817C, pb = d(.32, .54, .14))),
            Triple("Filtro vermelho", "Preto e branco", Pelicula(1.00, 0x040404, 0xFCFCFA, d(1.0, 1.0, 1.0), pb = d(.84, .16, .0))), Triple("Selênio", "Preto e branco", Pelicula(.78, 0x0C080E, 0xF6F2EE, d(.97, .99, .97), sombra = 0x867C88, alta = 0x84817C, pb = d(.30, .54, .16))))
    }
}
