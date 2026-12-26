package proedit.core

import kotlin.math.*

/** Desenhos em traço que ilustram o que está sendo dito. Cada um tem as palavras que chamam por ele. Folha de 24 por 24:
 *  "x,y x,y" linha · "o x,y,r" círculo · "a x,y,r,começo,fim" arco em graus · "p x,y" ponto */
object Desenhos {
    class D(val id: String, val nome: String, val chama: Set<String>, val riscos: List<FloatArray>)
    private fun d(id: String, nome: String, chama: String, s: String) = D(id, nome, chama.split(' ').filter { it.isNotEmpty() }.toSet(), s.split(';').map { q0 -> val q = q0.trim(); val k = q[0]; val ns = q.trimStart('o', 'a', 'p', 's', ' ').split(' ', ',').filter { it.isNotEmpty() }.map { it.toFloat() }
        when (k) { 'o' -> arco(ns[0], ns[1], ns[2], -90f, 270f); 'a' -> arco(ns[0], ns[1], ns[2], ns[3], ns[4]); 's' -> liso(ns); 'p' -> floatArrayOf(ns[0], ns[1], ns[0] + .02f, ns[1]); else -> ns.toFloatArray() } })
    /** curva macia passando por todos os pontos */
    private fun liso(n: List<Float>): FloatArray { val k = n.size / 2; fun x(i: Int) = n[2 * i.coerceIn(0, k - 1)]
            fun y(i: Int) = n[2 * i.coerceIn(0, k - 1) + 1]
            val o = ArrayList<Float>(); for (i in 0 until k - 1) for (j in 0 until 6) { val t = j / 6f; val a = t * t; val b = a * t; fun c(p: Float, q: Float, r: Float, s: Float) = .5f * (2 * q + (r - p) * t + (2 * p - 5 * q + 4 * r - s) * a + (3 * q - p - 3 * r + s) * b)
            o += c(x(i - 1), x(i), x(i + 1), x(i + 2)); o += c(y(i - 1), y(i), y(i + 1), y(i + 2)) }; o += x(k - 1); o += y(k - 1); return o.toFloatArray() }
    private fun arco(x: Float, y: Float, r: Float, a: Float, b: Float): FloatArray { val n = max(4, (abs(b - a) / 9).toInt()); return FloatArray(2 * (n + 1)) { i -> val t = Math.toRadians((a + (b - a) * (i / 2) / n).toDouble()); if (i % 2 == 0) x + r * cos(t).toFloat() else y + r * sin(t).toFloat() } }
    val TODOS = listOf(
        d("dinheiro", "Dinheiro", "dinheir real reais lucr gran pag prec cust car barat fatur mone valor invest econom desconto", "o12,12,9; 15,8.6 13.6,7.6 12,7.3 10.3,7.6 9.2,8.7 9.2,10.1 10.4,11.3 12,12 13.7,12.7 14.9,13.9 14.9,15.3 13.8,16.4 12,16.8 10.2,16.5 8.9,15.4; 12,5.6 12,18.4"),
        d("sobe", "Crescimento", "cresc aument sub result evolu melhor mais maior alcanc", "3,3 3,21 21,21; 6,17 10,12.5 13.5,15 20,6.5; 15.5,6.3 20.2,6.3 20.2,11"),
        d("barras", "Gráfico", "dado numer porcent estatist pesquis analis relator compar", "3,21 21,21; 5,21 5,14 8.5,14 8.5,21; 10.2,21 10.2,9.5 13.8,9.5 13.8,21; 15.5,21 15.5,4 19,4 19,21"),
        d("cai", "Queda", "cair caiu perd prejuiz diminu menos pior baix", "3,3 3,21 21,21; 6,6 10,11 13.5,8.8 20,17; 20.2,12.4 20.2,17.2 15.5,17.2"),
        d("relogio", "Tempo", "temp hora minut segund demor praz rapid agor hoje velh antig esper", "o12,12,9; 12,6.5 12,12 15.8,14.4"),
        d("celular", "Celular", "celular telefon aplicativ app tela iphone android", "7,2.5 17,2.5 18,3.5 18,20.5 17,21.5 7,21.5 6,20.5 6,3.5 7,2.5; 10.5,18.8 13.5,18.8; 9,6.5 15,6.5; 9,9.5 13,9.5"),
        d("computador", "Computador", "computador notebook sistem program site softwar comput digit", "3,4 21,4 21,16 3,16 3,4; 12,16 12,20; 7.5,20 16.5,20; 8,8 6,10 8,12; 16,8 18,10 16,12; 13,7.5 11,12.5"),
        d("camera", "Vídeo", "video grav camer film cen edi edic conteud reels", "3,6.5 15,6.5 15,17.5 3,17.5 3,6.5; 15,11 21,7.5 21,16.5 15,13; o7,10.3,1.3"),
        d("ideia", "Ideia", "ideia idei criativ pens dica criar cria invent imagin solu", "a12,9.5,6,140,400; 9.2,15.5 9.2,17.5 14.8,17.5 14.8,15.5; 9.8,20 14.2,20; 10,10 12,12 14,10; 12,12 12,15"),
        d("coracao", "Coração", "amor gost ador saud corac paix carinh querid famil", "s12,20.4 5,13.2 3,9.4 4.1,6 7.2,4.4 10.2,5.2 12,7.6; s12,7.6 13.8,5.2 16.8,4.4 19.9,6 21,9.4 19,13.2 12,20.4"),
        d("alvo", "Objetivo", "objetiv meta foc alvo acert precis certeir estrateg", "o11,13,8; o11,13,4.4; o11,13,1; 11,13 20,4; 17,4 20,4 20,7"),
        d("certo", "Certo", "cert pront feit garant sim consegu funcion aprov correto verdad", "o12,12,9; 7.5,12.4 10.8,15.6 16.6,8.8"),
        d("errado", "Errado", "err erro erra nao nunca problem ruim falh mentir jamais", "o12,12,9; 8.5,8.5 15.5,15.5; 15.5,8.5 8.5,15.5"),
        d("alerta", "Atenção", "cuidad atenc perig risc import alert urgent", "12,3 21.5,20 2.5,20 12,3; 12,9.5 12,14.5; p12,17.2"),
        d("pergunta", "Pergunta", "pergunt duvid sera quem qual porque", "o12,12,9.5; 9.2,9.4 9.7,7.8 11,6.9 12.6,6.8 14.2,7.6 14.9,9.2 14.4,10.8 12.8,12 12,13 12,14.4; p12,17.4"),
        d("pessoas", "Pessoas", "pesso gent client equip public seguidor amig time todos comun turm", "o9,8,3.4; a9,20,6.4,180,360; a16.4,8.2,2.8,-110,110; a16.6,20,5,-88,0"),
        d("pessoa", "Pessoa", "voce algu alguem homem mulher mim", "o12,7.8,4; a12,21,8,180,360"),
        d("foguete", "Foguete", "lanc comec inici foguet decol novo nova aceler impuls", "12,2.5 15.4,6.4 16.2,11 15,16 9,16 7.8,11 8.6,6.4 12,2.5; o12,9,1.7; 8,11.5 4.8,15 5.2,18.6 9,16; 16,11.5 19.2,15 18.8,18.6 15,16; 10.6,18 12,22 13.4,18"),
        d("engrenagem", "Processo", "automat process configur maquin funciona engren tecnic metod pass", "o12,12,3.2; 10.6,2.8 13.4,2.8 13.9,5.4 16.1,6.4 18.3,4.9 20.2,6.9 18.7,9 19.6,11.1 21.6,11.6 21.6,13.6 19.4,14.2 18.6,16.2 19.9,18.4 17.9,20.3 15.8,18.9 13.8,19.6 13.3,21.4 10.7,21.4 10.1,19.5 8.2,18.8 6.1,20.2 4.1,18.2 5.4,16.1 4.5,14 2.4,13.4 2.4,10.7 4.6,10.2 5.4,8.2 4.1,6.1 6,4.1 8.1,5.5 10.1,4.8 10.6,2.8"),
        d("chip", "Inteligência", "inteligenc artific ia rob claude cerebr algoritm tecnolog", "6.5,6.5 17.5,6.5 17.5,17.5 6.5,17.5 6.5,6.5; 9.8,9.8 14.2,9.8 14.2,14.2 9.8,14.2 9.8,9.8; 9.5,6.5 9.5,3; 14.5,6.5 14.5,3; 9.5,21 9.5,17.5; 14.5,21 14.5,17.5; 6.5,9.5 3,9.5; 6.5,14.5 3,14.5; 21,9.5 17.5,9.5; 21,14.5 17.5,14.5"),
        d("nuvem", "Nuvem", "nuv cloud clima tempo", "a7.5,14.5,4.5,90,250; a12,9.8,5.6,190,335; a17.6,14.4,4.6,-85,90; 7.5,19 17.6,19"),
        d("musica", "Música", "music som audi cant ritm toc ouvi", "9,18 9,5 19,3 19,16; o6.5,18,2.5; o16.5,16,2.5"),
        d("casa", "Casa", "casa lar mora morar imovel aluguel", "3,11.5 12,4 21,11.5; 5.5,9.6 5.5,20 18.5,20 18.5,9.6; 10,20 10,14.5 14,14.5 14,20"),
        d("predio", "Empresa", "empres negoc escritor corpor marca contab", "5,21 5,4 14,4 14,21; 14,9.5 19.5,9.5 19.5,21; 2.5,21 21.5,21; 8,8 11,8; 8,12 11,12; 8,16 11,16; p16.8,13; p16.8,17"),
        d("carrinho", "Compra", "compr loj vend vende produt pedid", "2.5,4 5.5,4 8,15 18.5,15 20.8,7.5 6.4,7.5; o9.3,19,1.6; o17,19,1.6"),
        d("presente", "Presente", "present promoc bonus gratis brind ganh surpres natal", "4,9 20,9 20,12.5 4,12.5 4,9; 5.5,12.5 5.5,21 18.5,21 18.5,12.5; 12,9 12,21; s12,9 8.4,8.4 7.2,6 9,4.2 11,5.8 12,9; s12,9 13,5.8 15,4.2 16.8,6 15.6,8.4 12,9"),
        d("trofeu", "Vitória", "venc vitor campea premi sucess conquist ouro lider", "7.5,3.5 16.5,3.5 16.5,9 15.4,12 12,13.8 8.6,12 7.5,9 7.5,3.5; 7.5,5 4,5 4.4,8.4 7.8,10; 16.5,5 20,5 19.6,8.4 16.2,10; 12,13.8 12,18; 8,20.5 16,20.5; 9.5,18 14.5,18"),
        d("estrela", "Destaque", "qualidad incri perfeit top excel especial favorit estrel destac", "12,2.8 14.8,8.9 21.4,9.6 16.5,14 17.9,20.6 12,17.2 6.1,20.6 7.5,14 2.6,9.6 9.2,8.9 12,2.8"),
        d("cadeado", "Segredo", "segred segur seguranc senh protec privad exclus", "5,11 19,11 19,21 5,21 5,11; 8,11 8,7.4; a12,7.4,4,180,360; 16,7.4 16,11; o12,15,1.4; 12,16.4 12,18.2"),
        d("olho", "Olhar", "ver olha olhar assist vej repar observ enxerg", "s2,12 6.4,7.4 12,5.6 17.6,7.4 22,12; s22,12 17.6,16.6 12,18.4 6.4,16.6 2,12; o12,12,3.2"),
        d("mensagem", "Conversa", "coment mensag fal fala whatsap respond convers diz dizer legend", "4,4.5 20,4.5 20,16 11,16 7,20 7,16 4,16 4,4.5; p8.4,10.3; p12,10.3; p15.6,10.3"),
        d("curtir", "Curtir", "curt like joinh aprov", "3,10.5 6.8,10.5 6.8,20.5 3,20.5 3,10.5; 6.8,11 10.6,3.4 12.6,3.6 13.4,5.4 12.6,9 19.4,9 20.8,10.6 19,19 17.4,20.5 6.8,20.5"),
        d("rede", "Compartilhar", "compartilh rede social posta conect divulg", "o18,5.5,2.7; o6,12,2.7; o18,18.5,2.7; 8.4,10.7 15.6,6.8; 8.4,13.3 15.6,17.2"),
        d("livro", "Aprender", "aprend estud curs aula ensin livr conhec profess escol", "12,6 9.4,4.6 3,4.6 3,18.6 9.4,18.6 12,20 14.6,18.6 21,18.6 21,4.6 14.6,4.6 12,6; 12,6 12,20; 5.6,8.6 9.4,8.6; 5.6,12 9.4,12; 14.6,8.6 18.4,8.6; 14.6,12 18.4,12"),
        d("lugar", "Lugar", "lugar cidad local brasil endere viag region", "s12,21.5 6.2,14 5,9.6 7,4.8 12,2.6 17,4.8 19,9.6 17.8,14 12,21.5; o12,9.6,2.6"),
        d("mundo", "Mundo", "mund global internet web planet pais", "o12,12,9; 3,12 21,12; s12,3 8.9,6.8 7.8,12 8.9,17.2 12,21; s12,3 15.1,6.8 16.2,12 15.1,17.2 12,21"),
        d("calendario", "Data", "dia dias seman mes meses ano anos data agend natal amanh", "3.5,5.5 20.5,5.5 20.5,20.5 3.5,20.5 3.5,5.5; 3.5,10 20.5,10; 8,3 8,7; 16,3 16,7; p8,14; p12,14; p16,14; p8,17.4; p12,17.4"),
        d("lapis", "Criação", "escrev text desenh projet planej anot", "4,20 5.4,14.6 16.6,3.4 20.6,7.4 9.4,18.6 4,20; 14,6 18,10; 5.4,14.6 9.4,18.6"),
        d("tesoura", "Corte", "cort tesour recort", "o6,6,3; o6,18,3; 8.4,7.8 21,18; 8.4,16.2 21,6"),
        d("raio", "Energia", "energ forc poder impact fort potenc intens", "13.5,2.5 5,13.5 11.2,13.5 9.8,21.5 19,9.8 12.8,9.8 13.5,2.5"),
        d("fogo", "Fogo", "viral quent bomb fog explod hype", "s12,2.5 15.8,7 18.6,12.4 17.6,18.2 12,21.5; s12,21.5 6.6,18.4 5.6,13.6 8,9.4; s8,9.4 9.4,11.6; s9.4,11.6 11.2,7.6 12,2.5; s12,21.2 9.6,18.4 12,13.6 14.4,18.4 12,21.2"),
        d("chave", "Solução", "resolv chav abr descobr", "o8,16,4.4; 11.2,12.8 20.5,3.5; 17,7 20,10; 14.4,9.6 16.6,11.8"),
        d("camadas", "Completo", "camad complet elabor profission recurs", "12,3 21.5,8 12,13 2.5,8 12,3; 2.5,12.4 12,17.4 21.5,12.4; 2.5,16.6 12,21.6 21.5,16.6"),
        d("mao", "Aceno", "ola oi bem-vind fala tchau", "7,12.4 7,6.4 8.4,5.2 9.8,6.4 9.8,11; 9.8,11 9.8,4 11.2,2.8 12.6,4 12.6,11; 12.6,11 12.6,5 14,3.8 15.4,5 15.4,12; 15.4,12 15.4,8.4 16.8,7.4 18.2,8.6 18.2,15 16.6,19.2 13,21.4 9.6,20.6 6.6,17.2 4,13.2 4.6,11.6 6,11.6 7,12.8"),
        d("aspas", "Citação", "frase disse citac palavr", "4,7 10,7 10,13 7,17.4; 4,7 4,13 10,13; 14,7 20,7 20,13 17,17.4; 14,7 14,13 20,13"),
        d("brilho", "Brilho", "linda bonit legal novidad magi", "12,2.5 13.8,9 20.5,11 13.8,13 12,19.5 10.2,13 3.5,11 10.2,9 12,2.5; 19,16 19.8,18.4 22,19 19.8,19.8 19,22 18.2,19.8 16,19 18.2,18.4 19,16"))
    private val porId = TODOS.associateBy { it.id }
    fun de(id: String) = porId[id]
    /** desenho que combina com as palavras; as do fim da lista (a mais forte) valem mais */
    fun combina(palavras: List<String>, forte: Int, pergunta: Boolean): String { var m = ""; var mv = 0.0; for ((i, w) in palavras.withIndex()) { val n = normal(w); if (n.length < 2 || n in Desligadas) continue; for (x in TODOS) for (c in x.chama) if (n == c || c.length >= 3 && n.startsWith(c)) { val v = c.length * .1 + (if (i == forte) .9 else 0.0) + (if (n == c) .25 else 0.0) - abs(i - forte) * .03; if (v > mv) { mv = v; m = x.id } } }; if (mv < .45) m = ""; return if (m.isEmpty() && pergunta) "pergunta" else m }
    private val Desligadas = "e o a os as de da do em um uma que para pra por com na no me te se eu tu ela ele isso esse essa aqui ali vai vou ser ter foi era".split(' ').toSet()
}
