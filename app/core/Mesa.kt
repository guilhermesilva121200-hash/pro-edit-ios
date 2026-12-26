package proedit.core

import kotlin.math.*

const val TAXA = 48000

/** som já aberto, em 48 mil amostras por segundo, dois canais */
interface Pcm { val quadros: Int; /** põe q quadros a partir de pos em out (fora do arquivo = silêncio) */ fun le(pos: Int, q: Int, out: FloatArray) }
class PcmMemoria(private val d: FloatArray) : Pcm { override val quadros = d.size / 2; override fun le(pos: Int, q: Int, out: FloatArray) { for (i in 0 until 2 * q) { val k = 2 * pos + i; out[i] = if (k >= 0 && k < d.size) d[k] else 0f } } }

/** Muda a velocidade sem mudar o tom (cola pedaços que combinam) e muda o tom sem mudar a velocidade. */
class Estica(private val pcm: Pcm, private var pos: Double, private val vel: Double, private val tom: Double) {
    private val passo = 960; private val janela = 2 * passo; private val busca = 480
    private val han = FloatArray(janela) { (0.5 - 0.5 * cos(2 * PI * it / janela)).toFloat() }
    private val sobra = FloatArray(2 * passo); private val pronto = FloatArray(2 * passo + 4); private var usado = passo.toDouble(); private var primeiro = true; private var natural = 0
    private val ult = FloatArray(2); private val a = FloatArray(2 * (janela + 2 * busca)); private val b = FloatArray(2 * janela)
    private val anda = vel / tom
    private fun bloco() {
        val alvo = pos.roundToInt(); var melhor = busca
        pcm.le(alvo - busca, janela + 2 * busca, a)
        if (!primeiro) { pcm.le(natural, passo, b); var nota = -1e30
            fun mede(k: Int, pulo: Int): Double { var s = 0.0; var e = 1e-6; var i = 0; while (i < passo) { val x = (a[2 * (k + i)] + a[2 * (k + i) + 1]).toDouble(); val y = (b[2 * i] + b[2 * i + 1]).toDouble(); s += x * y; e += x * x; i += pulo }; return s / sqrt(e) }
            var k = 0; while (k <= 2 * busca) { val n = mede(k, 8); if (n > nota) { nota = n; melhor = k }; k += 8 }; val c = melhor; nota = -1e30; for (q in max(0, c - 8)..min(2 * busca, c + 8) step 2) { val n = mede(q, 4); if (n > nota) { nota = n; melhor = q } } }
        for (i in 0 until passo) for (c in 0..1) pronto[2 * i + c] = if (primeiro) a[2 * (melhor + i) + c] else sobra[2 * i + c] + a[2 * (melhor + i) + c] * han[i]
        for (i in 0 until passo) for (c in 0..1) sobra[2 * i + c] = a[2 * (melhor + passo + i) + c] * han[passo + i]
        natural = alvo - busca + melhor + passo; pos += passo * anda; primeiro = false }
    fun le(q: Int, out: FloatArray) { for (i in 0 until q) { while (usado >= passo) { if (!primeiro) { ult[0] = pronto[2 * passo - 2]; ult[1] = pronto[2 * passo - 1] }; bloco(); usado -= passo }
        val k = floor(usado).toInt(); val f = (usado - k).toFloat(); for (c in 0..1) { val x = if (k == 0) ult[c] else pronto[2 * (k - 1) + c]; out[2 * i + c] = x + (pronto[2 * k + c] - x) * f }; usado += tom } }
}

/** filtro de graves, agudos ou faixa */
class Biquad(tipo: Int, f: Double, q: Double, ganho: Double = 0.0) {
    private val b0: Double; private val b1: Double; private val b2: Double; private val a1: Double; private val a2: Double; private var x1 = 0.0; private var x2 = 0.0; private var y1 = 0.0; private var y2 = 0.0
    init { val w = 2 * PI * f / TAXA; val s = sin(w); val c = cos(w); val al = s / (2 * q); val g = 10.0.pow(ganho / 40); val n: DoubleArray
        n = when (tipo) { 0 -> doubleArrayOf((1 - c) / 2, 1 - c, (1 - c) / 2, 1 + al, -2 * c, 1 - al); 1 -> doubleArrayOf((1 + c) / 2, -(1 + c), (1 + c) / 2, 1 + al, -2 * c, 1 - al); else -> doubleArrayOf(1 + al * g, -2 * c, 1 - al * g, 1 + al / g, -2 * c, 1 - al / g) }   // 0 deixa grave, 1 deixa agudo, 2 realça
        b0 = n[0] / n[3]; b1 = n[1] / n[3]; b2 = n[2] / n[3]; a1 = n[4] / n[3]; a2 = n[5] / n[3] }
    fun passa(x: Double): Double { val y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2; x2 = x1; x1 = x; y2 = y1; y1 = if (abs(y) < 1e-20) 0.0 else y; return y }
}

/** o som de uma peça, do ponto em que começou a tocar para a frente */
class Canal(private val p: Peca, private val pcm: Pcm, u0: Double) {
    private val tom = (if (p.tomFixo) 1.0 else p.vel) * when (p.fxSom) { 1 -> 0.78; 2 -> 1.38; 3 -> 0.62; else -> 1.0 }
    private var pos = Math.round(p.noArquivo(u0) * TAXA).toInt(); private val est = if (abs(p.vel - 1) < 1e-6 && abs(tom - 1) < 1e-6) null else Estica(pcm, p.noArquivo(u0) * TAXA, p.vel, tom)
    private val eq = Array(2) { mutableListOf<Biquad>().also { l -> if (p.voz > 0) { l += Biquad(1, 85.0, .7); l += Biquad(2, 240.0, 1.0, -3.0 * p.voz); l += Biquad(2, 3400.0, .9, 4.5 * p.voz); l += Biquad(2, 9000.0, .8, 2.5 * p.voz) }
        when (p.fxSom) { 4 -> { l += Biquad(1, 420.0, .8); l += Biquad(0, 3000.0, .8); l += Biquad(2, 1500.0, 1.2, 7.0) }; 5 -> { l += Biquad(1, 700.0, .7); l += Biquad(0, 5200.0, .7) }; 8 -> l += Biquad(0, 750.0, .8) } } }
    private val atraso = if (p.fxSom == 6 || p.fxSom == 7) FloatArray(2 * TAXA) else null; private var ia = 0; private var env = 0.0; private var piso = 0.02; private var porta = 1.0; private var fase = 0.0
    fun le(q: Int, out: FloatArray) {
        if (est != null) est.le(q, out) else { pcm.le(pos, q, out); pos += q }
        if (p.voz <= 0 && p.fxSom < 4) return
        for (i in 0 until q) { var l = out[2 * i].toDouble(); var r = out[2 * i + 1].toDouble(); for (f in eq[0]) l = f.passa(l); for (f in eq[1]) r = f.passa(r)
            if (p.voz > 0) { val m = max(abs(l), abs(r)); env = if (m > env) env + (m - env) * .02 else env + (m - env) * .0004; piso = if (env < piso) piso + (env - piso) * .001 else piso * 1.000002
                // o chiado do fundo abaixa entre as falas; fala baixa sobe e fala alta segura
                val alvo = if (env > piso * 3.2 + .0012) 1.0 else 1 - .8 * p.voz; porta += (alvo - porta) * if (alvo > porta) .01 else .0003; val db = 20 * log10(env + 1e-5); val g = 10.0.pow(((-17 - db).coerceIn(-10.0, 9.0) * .5 * p.voz) / 20); val k = if (env > .006) g else 1.0; l *= porta * k; r *= porta * k }
            when (p.fxSom) { 4 -> { l = tanh(l * 3) * .55; r = tanh(r * 3) * .55 }; 5 -> { l = tanh(l * 6) * .4; r = tanh(r * 6) * .4 }; 8 -> { l *= 1.6; r *= 1.6 }; 9 -> { fase += 2 * PI * 55 / TAXA; val c = cos(fase); l = l * .35 + l * c * 1.1; r = r * .35 + r * c * 1.1 } }
            if (atraso != null) { val n = atraso.size / 2; fun at(ms: Int, c: Int) = atraso[2 * ((ia - ms * 48 + 4 * n) % n) + c].toDouble()
                if (p.fxSom == 6) { val a = at(280, 0); val b = at(280, 1); atraso[2 * ia] = (l + b * .42).toFloat(); atraso[2 * ia + 1] = (r + a * .42).toFloat(); l += a * .5; r += b * .5 }
                else { val a = at(29, 0) * .30 + at(43, 1) * .27 + at(61, 0) * .24 + at(83, 1) * .22; val b = at(31, 1) * .30 + at(47, 0) * .27 + at(59, 1) * .24 + at(79, 0) * .22; atraso[2 * ia] = (l * .6 + a * .8).toFloat(); atraso[2 * ia + 1] = (r * .6 + b * .8).toFloat(); l = l * .8 + a; r = r * .8 + b }
                ia = (ia + 1) % n }
            out[2 * i] = l.toFloat(); out[2 * i + 1] = r.toFloat() } }
    companion object { val NOMES = listOf("Nenhum", "Grave", "Fino", "Monstro", "Telefone", "Rádio velho", "Eco", "Igreja", "Atrás da porta", "Robô") }
}

/** Junta todos os sons do filme. A prévia e a exportação usam este mesmo caminho: o que se ouve é o que sai. */
class MesaDeSom(private val acha: (String) -> Pcm?) {
    @Volatile var filme: Filme = Filme()
    /** o som de um clipe composto é outra mesa, tocando o miolo dele */
    private class Dentro(acha: (String) -> Pcm?) : Pcm { val m = MesaDeSom(acha); override val quadros get() = (m.filme.total * TAXA).toInt(); override fun le(pos: Int, q: Int, out: FloatArray) { if (pos + q <= 0) { java.util.Arrays.fill(out, 0, 2 * q, 0f); return }; if (pos >= 0) m.mistura(pos.toLong(), q, out) else { val f = -pos; val t = FloatArray(2 * (q - f)); m.mistura(0, q - f, t); java.util.Arrays.fill(out, 0, 2 * f, 0f); System.arraycopy(t, 0, out, 2 * f, t.size) } } }
    private class Vivo(val c: Canal, val jeito: String, var prox: Long, val s: Pcm)
    private val vivos = HashMap<Int, Vivo>(); private var tmp = FloatArray(0)
    fun pula() { vivos.clear() }
    /** mistura q quadros a partir do quadro n da linha do tempo */
    fun mistura(n: Long, q: Int, out: FloatArray) {
        java.util.Arrays.fill(out, 0, 2 * q, 0f); if (tmp.size < 2 * q) tmp = FloatArray(2 * q); val f = filme; val usados = HashSet<Int>()
        var t = 0.0; for (p in f.principal) { if (p.video) toca(f, p, t, n, q, out, usados); t += p.dur }
        for (p in f.camadas) if (p.tipo == Tipo.VIDEO || p.tipo == Tipo.SOM) toca(f, p, p.ini, n, q, out, usados)
        vivos.keys.retainAll(usados)
        for (i in 0 until 2 * q) { val x = out[i]; val a = abs(x); if (a > .8f) out[i] = sign(x) * (.8f + .2f * tanh((a - .8f) / .2f)) } }
    private fun toca(f: Filme, p: Peca, ini: Double, n: Long, q: Int, out: FloatArray, usados: MutableSet<Int>) {
        if (p.mudo || p.volume <= 0) return; val a = Math.round(ini * TAXA); val b = Math.round(min(ini + p.dur, if (p.tipo == Tipo.SOM) f.total else 1e9) * TAXA); if (n + q <= a || n >= b) return
        val sub = f.miolo(p); val s = if (sub == null) acha(p.fonte) ?: return else (vivos[p.id]?.s as? Dentro ?: Dentro(acha)).also { it.m.filme = sub }; val x = max(0L, a - n).toInt(); val y = min(q.toLong(), b - n).toInt(); if (y <= x) return
        val jeito = "${p.fonte} ${p.de} ${p.vel} ${p.fxSom} ${p.voz} ${p.tomFixo} $ini"; var v = vivos[p.id]; if (v == null || v.jeito != jeito || v.prox != n + x) { v = Vivo(Canal(p, s, (n + x - a) / TAXA.toDouble()), jeito, n + x, s); vivos[p.id] = v }
        usados += p.id; v.c.le(y - x, tmp); v.prox = n + y; val e = max(0.006, p.entraSom) * TAXA; val z = max(0.006, p.saiSom) * TAXA; val vol = p.volume.toFloat()
        for (i in 0 until y - x) { val k = n + x + i; val g = vol * min(1.0, min((k - a) / e, (b - 1 - k) / z)).toFloat(); out[2 * (x + i)] += tmp[2 * i] * g; out[2 * (x + i) + 1] += tmp[2 * i + 1] * g } }
}

/** Efeitos de som feitos por conta: nada de arquivo de terceiros, então pode usar em qualquer vídeo. */
object Sonzinhos {
    val NOMES = listOf("Vento" to "passagem rápida", "Vento grave" to "passagem pesada", "Estalo" to "texto surgindo", "Bolha" to "pop leve", "Clique" to "botão", "Tecla" to "digitando", "Sino" to "acertou", "Moeda" to "dinheiro", "Impacto" to "batida de filme", "Subida" to "tensão antes do corte", "Queda" to "desceu", "Obturador" to "foto", "Erro" to "resposta errada", "Falha" to "glitch", "Coração" to "duas batidas", "Relógio" to "tique-taque", "Risco" to "disco parando", "Brilho" to "mágica")
    private val feitos = HashMap<Int, PcmMemoria>()
    @Synchronized fun som(i: Int): PcmMemoria = feitos.getOrPut(i) { faz(i) }
    private fun faz(n: Int): PcmMemoria { val dur = doubleArrayOf(.55, .8, .12, .16, .06, .09, 1.4, .7, 1.6, 1.8, .7, .32, .55, .5, .9, 2.0, .6, 1.3)[n]; val q = (dur * TAXA).toInt(); val o = FloatArray(2 * q); val rnd = java.util.Random(7L + n); var lp = 0.0; var lp2 = 0.0; var f1 = 0.0; var f2 = 0.0; var seg = 0.0
        fun s(f: Double, t: Double) = sin(2 * PI * f * t)
            fun cai(t: Double, k: Double) = if (t < 0) 0.0 else exp(-t * k)
            fun sobe(t: Double, a: Double) = min(1.0, t / a)
        for (i in 0 until q) { val t = i.toDouble() / TAXA; val u = t / dur; val r = rnd.nextGaussian() * .33; var pan = 0.0
            val x = when (n) {
                0 -> { val c = sin(PI * u.pow(.8)); lp += (r - lp) * (.03 + .35 * c * c); lp2 += (lp - lp2) * .015; pan = (u - .5) * 1.6; (lp - lp2) * c * c * 2.6 }
                1 -> { val c = sin(PI * u.pow(.7)); lp += (r - lp) * (.012 + .07 * c); lp2 += (lp - lp2) * (.012 + .07 * c); pan = (u - .5) * 1.2; lp2 * c * c * 7 }
                2 -> { f1 += (420 + 900 * cai(t, 60.0)) / TAXA; sin(2 * PI * f1) * cai(t, 38.0) * .8 + r * cai(t, 300.0) * .5 }
                3 -> { f1 += (330 + 760 * u) / TAXA; sin(2 * PI * f1) * sin(PI * min(1.0, u * 1.1)) * cai(t, 9.0) * .8 }
                4 -> r * cai(t, 420.0) * 1.1 + s(2400.0, t) * cai(t, 160.0) * .35
                5 -> { lp += (r - lp) * .45; lp * cai(t, 130.0) * 1.8 + lp * cai(t - .045, 170.0) * .8 + s(190.0, t) * cai(t, 90.0) * .4 }
                6 -> (s(1046.5, t) * cai(t, 3.2) + s(1568.0, t) * cai(t, 4.2) * .5 + s(2093.0, t) * cai(t, 6.0) * .35 + s(3140.0, t) * cai(t, 11.0) * .2) * sobe(t, .002) * .42
                7 -> { val z = t - .075; ((if (z < 0) s(987.8, t) * sobe(t, .002) else s(1318.5, z) * cai(z, 6.5)) * .5 + (if (z < 0) s(1975.5, t) else s(2637.0, z) * cai(z, 9.0)) * .16) }
                8 -> { f1 += (38 + 120 * cai(t, 16.0)) / TAXA; lp += (r - lp) * .08; tanh((sin(2 * PI * f1) * cai(t, 2.8) * 1.3 + lp * cai(t, 9.0) * 2.2) * 1.4) * .85 }
                9 -> { f1 += (110 + 900 * u * u) / TAXA; lp += (r - lp) * (.02 + .5 * u * u); val fim = min(1.0, (1 - u) * 60); (sin(2 * PI * f1) * .25 + lp * .9) * u * u * 1.2 * fim }
                10 -> { f1 += (900 * exp(-3.2 * u) + 60) / TAXA; sin(2 * PI * f1) * (1 - u) * sobe(t, .004) * .6 }
                11 -> { val z = t - .12; r * cai(t, 210.0) * 1.1 + s(1700.0, t) * cai(t, 120.0) * .3 + (if (z > 0) r * cai(z, 150.0) * .9 + s(1200.0, z) * cai(z, 110.0) * .3 else 0.0) }
                12 -> { val on = if (t < .18 || t > .24) 1.0 else 0.0; (sign(s(155.0, t)) * .22 + sign(s(158.0, t)) * .2) * on * min(1.0, (dur - t) * 40) }
                13 -> { if (t >= seg) { seg = t + .018 + rnd.nextDouble() * .05; f2 = if (rnd.nextDouble() < .3) 0.0 else 120 + rnd.nextDouble() * 2600; lp2 = rnd.nextDouble() * 1.4 - .7 }; pan = lp2; f1 += f2 / TAXA; (if (f2 == 0.0) r * .5 else sign(sin(2 * PI * f1)) * .28 + r * .18) * min(1.0, (dur - t) * 30) }
                14 -> { fun b(z: Double) = if (z < 0) 0.0 else sin(2 * PI * (52 * z + 1.6 * (1 - exp(-z * 30)))) * cai(z, 15.0)
            b(t) * .95 + b(t - .24) * .7 }
                15 -> { val k = (t / .5).toInt(); val z = t - k * .5; val f = if (k % 2 == 0) 2300.0 else 1750.0; (s(f, z) * cai(z, 130.0) + r * cai(z, 500.0)) * .5 }
                16 -> { f1 += (700 * (1 - u) * (1 - u) + 30) * (1 + .5 * sin(2 * PI * 9 * t)) / TAXA; lp += (r - lp) * .3; (sign(sin(2 * PI * f1)) * .18 + lp * .5) * (1 - u) }
                else -> { var z = 0.0; for (k in 0..8) { val a = t - k * .055; if (a > 0) z += s(1400.0 * 2.0.pow(intArrayOf(0, 4, 7, 12, 16, 19, 24, 28, 31)[k] / 12.0), a) * cai(a, 7.0) * sobe(a, .002) }; pan = sin(t * 14) * .5; z * .16 }
            }.coerceIn(-1.0, 1.0) * .8 * min(1.0, (q - i) / 240.0)
            o[2 * i] = (x * min(1.0, 1 - pan)).toFloat(); o[2 * i + 1] = (x * min(1.0, 1 + pan)).toFloat() }
        return PcmMemoria(o) }
}
