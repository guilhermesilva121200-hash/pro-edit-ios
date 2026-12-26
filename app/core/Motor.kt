package proedit.core

import java.text.Normalizer
import kotlin.math.max
import kotlin.math.min

/* Decide o que fica no vídeo falado. Não toca em arquivo nenhum: recebe palavras com tempo e devolve
   uma lista de trechos. Tudo que sai continua guardado com o motivo, para a pessoa poder trazer de volta. */

data class Palavra(val texto: String, val ini: Double, val fim: Double, val conf: Double = 1.0)
enum class Motivo { VICIO, GAGUEJO, REPETIDA, RECOMECO, AVISO, MANUAL }
class Corte(val id: Int, val palavras: IntRange, val motivo: Motivo, var ativo: Boolean = true)
data class Trecho(val ini: Double, val fim: Double) { val dur get() = fim - ini }
data class PalavraLegenda(val texto: String, val ini: Double, val fim: Double, val destaque: Boolean, val origem: Int)
data class Legenda(val palavras: List<PalavraLegenda>) {
    val ini get() = palavras.first().ini
    val fim get() = palavras.last().fim
    val texto get() = palavras.joinToString(" ") { it.texto }
}
data class Ajustes(
    val pausaMax: Double = 0.35,      // pausa maior que isso é cortada
    val folgaAntes: Double = 0.08,    // respiro para não comer o começo da fala
    val folgaDepois: Double = 0.14,
    val pausaFrase: Double = 0.45,
    val janelaRepeticao: Double = 45.0,
    val semelhanca: Double = 0.75,
    val tirarVicios: Boolean = true,
    val tirarRepeticoes: Boolean = true,
    val maxPalavras: Int = 4,
    val maxLetras: Int = 20,
    val entreDestaques: Double = 1.2
)

private val ACENTO = Regex("\\p{Mn}+")
private val LIXO = Regex("[^a-z0-9]")
fun normal(s: String) = LIXO.replace(ACENTO.replace(Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD), ""), "")

private val SEMPRE = Regex("^(h+u*m+|a+h*n+|h+a+n*|e{2,}h*|a{2,}h*|u+h+|e+h+|hem|hein)$")
private val ISOLADOS = setOf("ne", "ta", "tipo", "assim", "sabe", "entendeu", "entao", "bom", "enfim", "e", "a", "o")
private val ENFASE = setOf("muito", "nao", "sim", "nunca", "bem", "mais", "super", "vai", "ja", "logo", "tudo", "calma")
private val AVISOS = listOf("vou de novo", "de novo", "errei", "corta", "corta ai", "vou repetir", "repetindo",
    "deixa eu repetir", "pera ai", "perai", "vou comecar de novo", "comecando de novo", "desculpa errei").toSet()
private val NEGA = setOf("nao", "nunca", "jamais", "sem", "nem")
private val NUMERO = ("um uma dois duas tres quatro cinco seis sete oito nove dez onze doze quinze vinte trinta quarenta " +
    "cinquenta sessenta setenta oitenta noventa cem cento mil milhao milhoes primeiro primeira segundo segunda terceiro terceira").split(" ").toSet()
internal val COMUNS = ("a o as os um uma uns umas de do da dos das em no na nos nas por pra para pro com sem sob e ou mas que se " +
    "eu tu ele ela nos eles elas voce voces me te lhe meu minha teu tua seu sua isso isto esse essa este esta aquele aquela aqui ali la " +
    "ser sou e sao foi era ter tem tenho estar esta estou to tava vai vou vamos ir ja so ate como quando onde quem porque entao ai " +
    "ne ta tipo assim muito mais menos bem ao aos pelo pela gente ver fazer faz ha").split(" ").toSet()
internal val FORTES = ("gratis dinheiro segredo erro errado nunca sempre melhor pior maior novo hoje agora resultado vender vendas " +
    "cliente clientes dobro lucro simples rapido facil importante atencao cuidado verdade").split(" ").toSet()

internal fun ehNumero(n: String) = n in NUMERO || n.any { it.isDigit() }

class Motor(val fala: List<Palavra>, val aj: Ajustes = Ajustes()) {
    private val n = fala.map { normal(it.texto) }
    val cortes = mutableListOf<Corte>()

    private fun corta(r: IntRange, m: Motivo) {
        if (r.isEmpty()) return
        cortes += Corte(cortes.size, r, m)
    }
    private fun fora() = BooleanArray(fala.size).also { b -> for (c in cortes) if (c.ativo) for (i in c.palavras) b[i] = true }
    private fun antes(i: Int) = if (i == 0) 9.0 else fala[i].ini - fala[i - 1].fim
    private fun depois(i: Int) = if (i == fala.lastIndex) 9.0 else fala[i + 1].ini - fala[i].fim

    fun analisar(): Motor {
        cortes.clear()
        if (aj.tirarVicios) vicios()
        if (aj.tirarRepeticoes) { gaguejos(); repetidas() }
        return this
    }

    private fun vicios() {
        for (i in fala.indices) {
            val solto = antes(i) > 0.18 && depois(i) > 0.18
            // "é", "a", "o" sozinhos só saem quando são arrastados; curtos podem ser palavra de verdade
            val arrastado = n[i].length > 1 || fala[i].fim - fala[i].ini > 0.32
            if (SEMPRE.matches(n[i]) || (n[i] in ISOLADOS && solto && arrastado)) corta(i..i, Motivo.VICIO)
        }
    }

    /** "a gente a gente vai" -> fica a última vez. Vícios no meio não atrapalham a comparação. */
    private fun gaguejos() {
        var v = fora().let { f -> fala.indices.filter { !f[it] } }
        var k = 8
        while (k >= 1) {
            var i = 0
            while (i + 2 * k <= v.size) {
                val igual = (0 until k).all { n[v[i + it]] == n[v[i + k + it]] }
                val junto = fala[v[i + k]].ini - fala[v[i + k - 1]].fim < 2.5
                if (igual && junto && !(k == 1 && (n[v[i]] in ENFASE || ehNumero(n[v[i]])))) {
                    corta(v[i]..v[i + k - 1], Motivo.GAGUEJO)
                    v = v.subList(0, i) + v.subList(i + k, v.size)
                } else i++
            }
            k--
        }
    }

    private class Frase(val ids: List<Int>, val n: List<String>)

    private fun frases(): List<Frase> {
        val f = fora(); val out = mutableListOf<Frase>(); var cur = mutableListOf<Int>()
        fun fecha() { if (cur.isNotEmpty()) out += Frase(cur, cur.map { n[it] }); cur = mutableListOf() }
        for (i in fala.indices) {
            if (f[i]) continue
            if (cur.isNotEmpty() && fala[i].ini - fala[cur.last()].fim > aj.pausaFrase) fecha()
            cur += i
            if (fala[i].texto.last() in ".?!") fecha()
        }
        fecha(); return out
    }

    private fun comum(a: List<String>, b: List<String>): Int {
        val d = IntArray(b.size + 1)
        for (x in a) { var diag = 0; for (j in b.indices) { val t = d[j + 1]; d[j + 1] = if (x == b[j]) diag + 1 else max(d[j + 1], d[j]); diag = t } }
        return d[b.size]
    }

    /** Mesma ideia dita duas vezes? Se muda número ou negação, o sentido é outro: fica tudo. */
    private fun mesma(a: Frase, b: Frase, avisou: Boolean): Boolean {
        if (min(a.n.size, b.n.size) < 4) return a.n == b.n && a.n.size >= 2
        if (a.n.filter(::ehNumero) != b.n.filter(::ehNumero)) return false
        if (a.n.count { it in NEGA } != b.n.count { it in NEGA }) return false
        if (2.0 * comum(a.n, b.n) / (a.n.size + b.n.size) < aj.semelhanca) return false
        // trocou uma palavra importante por outra ("quer vender mais" / "quer aparecer mais"): é lista, não repetição,
        // a não ser que a pessoa tenha avisado que errou no meio
        return avisou || soDela(a, b) == 0 || soDela(b, a) == 0
    }
    /** palavras importantes que só existem em a; "gravar"/"gravando" contam como a mesma */
    private fun soDela(a: Frase, b: Frase) = a.n.count { x ->
        x !in COMUNS && b.n.none { y -> x == y || (min(x.length, y.length) >= 4 && x.take(4) == y.take(4)) }
    }

    /** a parou no meio e b recomeçou do mesmo jeito e foi até o fim */
    private fun recomeco(a: Frase, b: Frase): Boolean {
        if (a.n.size < 2 || b.n.size <= a.n.size) return false
        val iguais = a.n.zip(b.n).takeWhile { it.first == it.second }.size
        if (iguais == a.n.size) return a.n.size >= 3 || a.n.last() in COMUNS
        // a última palavra pode ter saído pela metade: "eu vou te mos-" / "eu vou te mostrar"
        return iguais == a.n.size - 1 && iguais >= 3 && b.n[iguais].startsWith(a.n.last())
    }

    private fun nota(f: Frase): Double {
        val conf = f.ids.map { fala[it].conf }.average()
        val dur = fala[f.ids.last()].fim - fala[f.ids.first()].ini
        val falando = f.ids.sumOf { fala[it].fim - fala[it].ini }
        val travou = (f.ids.last() - f.ids.first() + 1 - f.ids.size) * 0.12
        val fimSolto = if (f.n.last() in COMUNS) 0.25 else 0.0
        return conf + 0.5 * falando / max(dur, 0.1) - travou - fimSolto
    }

    private fun repetidas() {
        val fs = frases(); val sai = arrayOfNulls<Motivo>(fs.size)
        for (i in fs.indices) if (fs[i].n.joinToString(" ") in AVISOS) sai[i] = Motivo.AVISO
        for (i in fs.indices) {
            if (sai[i] != null) continue
            for (j in i + 1 until fs.size) {
                if (sai[j] != null) continue
                if (fala[fs[j].ids.first()].ini - fala[fs[i].ids.last()].fim > aj.janelaRepeticao) break
                if (recomeco(fs[i], fs[j])) { sai[i] = Motivo.RECOMECO; break }
                if (mesma(fs[i], fs[j], (i + 1 until j).any { sai[it] == Motivo.AVISO })) {
                    // na dúvida vale a última: normalmente é a que a pessoa aprovou
                    if (nota(fs[i]) > nota(fs[j]) + 0.15) sai[j] = Motivo.REPETIDA
                    else { sai[i] = Motivo.REPETIDA; break }
                }
            }
        }
        for (i in fs.indices) sai[i]?.let { corta(fs[i].ids.first()..fs[i].ids.last(), it) }
    }

    /** Trechos do vídeo original que ficam. volume = dB a cada 10 ms (opcional): leva o corte para o ponto mais quieto. */
    fun trechos(volume: FloatArray? = null, duracao: Double = fala.lastOrNull()?.fim?.plus(0.5) ?: 0.0): List<Trecho> {
        val f = fora(); val out = mutableListOf<Trecho>()
        val v = fala.indices.filter { !f[it] }
        var k = 0
        while (k < v.size) {
            var u = k
            while (u + 1 < v.size && v[u + 1] == v[u] + 1 && fala[v[u + 1]].ini - fala[v[u]].fim <= aj.pausaMax) u++
            val a = v[k]; val b = v[u]
            // a folga nunca entra na palavra vizinha que foi cortada
            val pisoA = if (a == 0) 0.0 else fala[a - 1].fim
            val tetoB = if (b == fala.lastIndex) duracao else fala[b + 1].ini
            var ini = max(fala[a].ini - aj.folgaAntes, min(pisoA, fala[a].ini))
            var fim = min(fala[b].fim + aj.folgaDepois, max(tetoB, fala[b].fim))
            // procura o ponto quieto só na ponta de fora da folga: antes ele podia encostar na fala e comer o respiro
            if (volume != null) { ini = quieto(volume, ini, ini + (fala[a].ini - ini) * 0.3, ini); fim = quieto(volume, fim - (fim - fala[b].fim) * 0.3, fim, fim) }
            val ult = out.lastOrNull()
            if (ult != null && ini <= ult.fim) out[out.lastIndex] = Trecho(ult.ini, max(fim, ult.fim)) else out += Trecho(ini, fim)
            k = u + 1
        }
        return out
    }
    private fun quieto(vol: FloatArray, de: Double, ate: Double, padrao: Double): Double {
        val r = (de * 100).toInt().coerceAtLeast(0)..min((ate * 100).toInt(), vol.lastIndex)
        return if (r.isEmpty()) padrao else (r.minByOrNull { vol[it] }!! / 100.0).coerceIn(de, ate)
    }

    fun legendas(tr: List<Trecho>, correcoes: Map<Int, String> = emptyMap()): List<Legenda> {
        val f = fora(); val out = mutableListOf<Legenda>()
        var cur = mutableListOf<PalavraLegenda>(); var letras = 0; var ultDestaque = -9.0
        fun fecha(cheia: Boolean = false) {
            if (cur.isEmpty()) return
            // linha cheia não termina em "o", "de", "que": essa palavra desce para a próxima
            val desce = mutableListOf<PalavraLegenda>()
            if (cheia) while (cur.size > 2 && normal(cur.last().texto) in COMUNS) desce.add(0, cur.removeAt(cur.lastIndex))
            val i = cur.indices.maxByOrNull { peso(cur[it].texto) }!!
            if (peso(cur[i].texto) >= 5 && cur[i].ini - ultDestaque >= aj.entreDestaques) { ultDestaque = cur[i].ini; cur[i] = cur[i].copy(destaque = true) }
            out += Legenda(cur); cur = desce; letras = desce.sumOf { it.texto.length + 1 }
        }
        var t = 0; var base = 0.0
        for (i in fala.indices) {
            if (f[i]) continue
            val meio = (fala[i].ini + fala[i].fim) / 2
            while (t < tr.size && tr[t].fim < meio) { base += tr[t].dur; t++ }
            if (t == tr.size) break
            val txt = correcoes[i] ?: fala[i].texto
            if (txt.isBlank()) continue
            val ini = base + max(fala[i].ini - tr[t].ini, 0.0); val fim = base + min(fala[i].fim, tr[t].fim) - tr[t].ini
            // começa linha nova onde a pessoa respirou, mesmo que a pausa tenha sido cortada
            if (cur.isNotEmpty() && (ini - cur.last().fim > 0.3 || fraseNova(cur.last().origem, i))) fecha()
            if (cur.size >= aj.maxPalavras || (cur.isNotEmpty() && letras + txt.length > aj.maxLetras)) fecha(true)
            cur += PalavraLegenda(txt, ini, fim, false, i); letras += txt.length + 1
            if (txt.last() in ".?!,") fecha()
        }
        fecha(); return out
    }
    private fun fraseNova(a: Int, b: Int) = (a until b).any { fala[it + 1].ini - fala[it].fim > aj.pausaFrase }
    private fun peso(s: String): Int {
        val x = normal(s)
        return when { x in FORTES -> 12; x.any { it.isDigit() } -> 11; x in COMUNS -> 0; ehNumero(x) -> 9; else -> x.length }
    }
}
