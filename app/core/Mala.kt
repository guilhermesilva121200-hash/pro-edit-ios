package proedit.core

/** O texto de um projeto sem depender do celular em que foi feito: cada arquivo de fora vira um número. Serve para o modo automático e para o manual. */
object Mala {
    private fun vaga(i: Int) = "@pe/$i/"
    /** arquivos de fora que o projeto usa, sem repetir */
    fun fontes(s: String): List<String> = if (s.startsWith("proedit manual")) { val f = Filme.abrir(s); val l = LinkedHashSet<String>(); fun v(g: Filme) { for (p in g.principal + g.camadas) { val m = g.miolo(p); if (m != null) v(m) else if ("://" in p.fonte || p.fonte.startsWith("file:")) l += p.fonte } }; v(f); l.toList() } else Projeto.abrir(s).let { listOf(it.video, it.musica) }.filter { it.isNotEmpty() }.distinct()
    fun guarda(s: String, fs: List<String>): String { var r = s; for ((i, f) in fs.withIndex().sortedByDescending { it.value.length }) r = r.replace(Peca.prende(f), vaga(i)); return if (r.startsWith("proedit manual")) r.lines().filter { !(it.startsWith("g ") && "@pe/" !in it && ("://" in it || " file:" in it)) }.joinToString("\n") else r }
    fun solta(s: String, novas: List<String>): String { var r = s; for ((i, f) in novas.withIndex()) r = r.replace(vaga(i), Peca.prende(f)); return r }
}
