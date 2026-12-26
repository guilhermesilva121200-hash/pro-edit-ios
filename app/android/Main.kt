package br.proedit

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.TextWatcher
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StrikethroughSpan
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import proedit.core.*
import java.io.File
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

class Main : Activity() {
    val dp by lazy { resources.displayMetrics.density }
    fun d(x: Int) = (x * dp + 0.5f).toInt()
    private val pasta by lazy { File(filesDir, "projetos").apply { mkdirs() } }
    private var manual: Manual? = null; private var pr: Projeto? = null; private var arq: File? = null; private var palco: Palco? = null
    private val desfazer = ArrayList<String>(); private var aposModelo: Uri? = null; private var voltar: (() -> Unit)? = null

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        if (Novo.sdk >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 9)
        if (Tarefa.rodando) { andamento()   // a tela foi recriada no meio do trabalho: espera acabar e mostra a lista
            val v = window.decorView; v.postDelayed(object : Runnable { override fun run() { if (Tarefa.rodando) v.postDelayed(this, 500) else if (pr == null && manual == null && resumo == null) inicio() } }, 500) } else abertura()
        val e = File(filesDir, "erro.txt"); if (e.exists()) { val t = e.readText(); e.delete(); relato("O app fechou sozinho da última vez", t) }
    }
    private var previa: Previa? = null
    private fun fechaPrevias() { palco?.fecha(); palco = null; previa?.fecha(); previa = null }
    override fun onPause() { super.onPause(); palco?.pausa(); previa?.pausa(); manual?.pausa(); resumo?.pausa(); exibe?.pausa(); if (pr != null) salva() }
    override fun onDestroy() { Tarefa.escuta = null; fechaPrevias(); manual?.fecha(); resumo?.fecha(); super.onDestroy() }
    @Deprecated("Deprecated in Java") override fun onBackPressed() { val v = voltar; if (v != null) v() else super.onBackPressed() }

    // ---------- peças ----------
    fun fundo(cor: Int, raio: Int = 12) = GradientDrawable().apply { setColor(cor); setCornerRadius(raio * dp) }
    fun texto(s: CharSequence, t: Float = 15f, cor: Int = CLARO, forte: Boolean = false) = TextView(this).apply { text = s; textSize = t; setTextColor(cor); if (forte) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) }
    fun vidro(on: Boolean, raio: Int = 12) = GradientDrawable(GradientDrawable.Orientation.TL_BR, if (on) intArrayOf(0xFF1E1610.toInt(), 0xFF6B3610.toInt()) else intArrayOf(0xFF17181A.toInt(), 0xFF2A221C.toInt())).apply { setCornerRadius(raio * dp); setStroke(if (on) d(2) else d(1), if (on) 0xFFFF8A2A.toInt() else 0xFF383A3F.toInt()) }
    /** um botão cheio por tela (o que leva adiante); o resto é de vidro escuro */
    fun botao(s: String, cor: Int = BOTAO, letra: Int = CLARO, faz: () -> Unit) = texto(s, 15f, letra, true).apply {
        gravity = Gravity.CENTER; minHeight = d(48); setPadding(d(14), d(8), d(14), d(8)); setOnClickListener { faz() }
        background = RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), if (cor == LARANJA) GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0xFFFF8F2E.toInt(), 0xFFDD6209.toInt())).apply { setCornerRadius(14 * dp) } else if (cor == BOTAO) vidro(false) else fundo(cor), null) }
    fun titulo(s: String, t: Float = 22f) = texto(s, t).apply { typeface = Pintor.letra(this@Main, Fo.SE) }
    /** grupo de linhas num cartão só, separadas por um fio */
    fun grupo(vararg v: View) = coluna { background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0xFF27292D.toInt(), 0xFF26211D.toInt())).apply { setCornerRadius(16 * dp); setStroke(d(1), 0xFF383A3F.toInt()) }
        v.forEachIndexed { i, x -> if (i > 0) addView(View(this@Main).apply { setBackgroundColor(0xFF35373B.toInt()) }, lp(TUDO, max(1, d(1)))); addView(x) } }
    fun opcao(ic: Int, nome: String, sub: String, on: Boolean, faz: () -> Unit) = linha(Icone(this, ic, if (on) LARANJA else FRACO), coluna(texto(nome, 16f, CLARO, true), texto(sub, 13f, FRACO)), Chave(this, on)) { setPadding(d(12), d(11), d(10), d(11)); getChildAt(1).layoutParams = lp(0, CABE, 1f, 12, 0, 8); contentDescription = nome; setOnClickListener { faz() } }
    /** linha que leva para outro lugar */
    fun opcaoSeta(ic: Int, nome: String, sub: String, faz: () -> Unit) = linha(Icone(this, ic, LARANJA), coluna(texto(nome, 16f, CLARO, true), texto(sub, 13f, FRACO)), texto("›", 24f, FRACO)) { setPadding(d(12), d(11), d(16), d(11)); getChildAt(1).layoutParams = lp(0, CABE, 1f, 12, 0, 8); contentDescription = nome; setOnClickListener { faz() } }
    fun escolha(nomes: List<String>, atual: Int, faz: (Int) -> Unit) = linha { setPadding(d(12), d(8), d(12), d(10)); nomes.forEachIndexed { i, t -> addView(botao(t, BOTAO, if (i == atual) CLARO else FRACO) { faz(i) }.apply { textSize = 14f; minHeight = d(42); setPadding(d(4), d(6), d(4), d(6)); if (i == atual) background = vidro(true) }, lp(0, CABE, 1f, if (i == 0) 0 else 7)) } }
    /** controle deslizante do painel: nome, valor na etiqueta, menos, barra e mais. fase 0 = vai começar, 1 = andando, 2 = soltou */
    fun desliza(ic: Int, nome: String, valor: Double, mostra: (Double) -> String, menos: String = "−", mais: String = "+", lista: MutableList<() -> Unit>? = null, le: (() -> Double)? = null, junto: Boolean = false, padrao: Double = 0.0, extra: View? = null, faz: (Double, Int) -> Unit): View {
        val et = texto(mostra(valor), if (junto) 12f else 13f, LARANJA2, true).apply { setPadding(d(if (junto) 8 else 10), d(if (junto) 2 else 3), d(if (junto) 8 else 10), d(if (junto) 2 else 3)); background = fundo(0xFF3B2A1D.toInt(), 12) }; val b = Barra(this, if (junto) 40 else 44).apply { this.padrao = padrao; this.valor = valor; contentDescription = nome }
        b.aoMexer = { v, f -> et.text = mostra(v); faz(v, f) }; lista?.add { if (le != null) { b.valor = le(); et.text = mostra(b.valor) } }
        fun ponta(t: String, x: Double) = botao(t) { b.passo(if (junto) x / 2 else x) }.apply { minHeight = d(if (junto) 34 else 40); textSize = 18f; setPadding(0, 0, 0, d(2)); contentDescription = "$nome $t" }
        val q = d(if (junto) 34 else 40); return coluna(linha(Icone(this, ic, LARANJA, false), texto(nome, if (junto) 14f else 15f).apply { maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END }, et) { getChildAt(1).layoutParams = lp(0, CABE, 1f, 7, 0, 4); if (extra != null) addView(extra) }, linha(ponta(menos, -0.1), b, ponta(mais, 0.1)) { getChildAt(0).layoutParams = lp(q, q); b.layoutParams = lp(0, CABE, 1f, if (junto) 0 else 4, 0, if (junto) 0 else 4); getChildAt(2).layoutParams = lp(q, q) }) { if (junto) setPadding(d(9), d(8), d(9), d(4)) else setPadding(d(12), d(10), d(12), d(6)) }
    }
    /** a parte avançada: um botão largo que já diz o que tem dentro e lembra se ficou aberto */
    fun abertas(id: String, padrao: Boolean = false) = getSharedPreferences("aj", 0).getString("mais_$id", if (padrao) "1" else "0") == "1"
    fun maisOpcoes(id: String, nome: String, tem: String, padrao: Boolean = false, refaz: () -> Unit): View { val on = abertas(id, padrao); return linha(Icone(this, Tracos.AJUSTE, LARANJA), coluna(texto(nome, 16f, CLARO, true), texto(tem, 13f, 0xFFD9B28F.toInt())), Icone(this, if (on) Tracos.RECOLHE else Tracos.ABRE, LARANJA2, false)) { setPadding(d(12), d(12), d(14), d(12)); getChildAt(1).layoutParams = lp(0, CABE, 1f, 12, 0, 8); contentDescription = nome; background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0xFF33241A.toInt(), 0xFF4A2A14.toInt())).apply { setCornerRadius(16 * dp); setStroke(d(1), if (on) LARANJA else 0xFF8A5027.toInt()) }; setOnClickListener { getSharedPreferences("aj", 0).edit().putString("mais_$id", if (on) "0" else "1").apply(); refaz(); if (!on) window.decorView.postDelayed({ sobeAte(nome) }, 80) } } }
    private var naTela: View? = null
    /** rola a tela até o botão que acabou de abrir ficar em cima, para o conteúdo dele aparecer */
    private fun sobeAte(nome: String) { fun acha(v: View): View? { if (v.contentDescription == nome) return v; if (v is android.view.ViewGroup) for (i in 0 until v.childCount) acha(v.getChildAt(i))?.let { return it }; return null }; val v = acha(naTela ?: return) ?: return; var y = 0; var q: View = v; while (true) { val pai = q.parent as? View ?: return; if (pai is ScrollView) { pai.smoothScrollTo(0, max(0, y + q.top - d(6))); return }; y += q.top; q = pai } }
    /** escolhas com desenho em cima do nome */
    fun cartoes(itens: List<Triple<Int, String, String>>, atual: Int, alto: Int = 92, faz: (Int) -> Unit) = linha { setGravity(Gravity.TOP); itens.forEachIndexed { i, (q, n, sub) -> val on = i == atual; addView(coluna(Ilustra(this@Main, q, on, alto), texto(n, 14f, if (on) CLARO else 0xFFD0CBC5.toInt(), true).apply { gravity = Gravity.CENTER; maxLines = 1 }, texto(sub, 11.5f, FRACO).apply { gravity = Gravity.CENTER; setMinLines(if (itens.size > 2 && alto in 44..60) 2 else 1); if (sub.isEmpty()) visibility = View.GONE }) { setPadding(d(5), d(8), d(5), d(9)); getChildAt(2).layoutParams = lp(TUDO, CABE, 0f, 0, 2); background = vidro(on, 16); contentDescription = n; setOnClickListener { faz(i) } }, lp(0, CABE, 1f, if (i == 0) 0 else 8)) } }
    fun pct(v: Double, menor: Double, maior: Double) = "%.0f%%".format(entre(v, menor, 1.0, maior) * 100)
    fun coluna(vararg v: View, faz: LinearLayout.() -> Unit = {}) = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; v.forEach { addView(it) }; faz() }
    fun linha(vararg v: View, faz: LinearLayout.() -> Unit = {}) = LinearLayout(this).apply { setGravity(Gravity.CENTER_VERTICAL); v.forEach { addView(it) }; faz() }
    fun lp(w: Int, h: Int, peso: Float = 0f, e: Int = 0, c: Int = 0, dd: Int = 0, b: Int = 0) = LinearLayout.LayoutParams(w, h, peso).apply { setMargins(d(e), d(c), d(dd), d(b)) }
    val TUDO = ViewGroup.LayoutParams.MATCH_PARENT; val CABE = ViewGroup.LayoutParams.WRAP_CONTENT
    fun avisa(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
    fun tempo(s: Double) = "%d:%02d".format(s.toInt() / 60, s.toInt() % 60)
    fun mostra(v: View, aoVoltar: (() -> Unit)?) { voltar = aoVoltar; v.background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0xFF24272B.toInt(), 0xFF141517.toInt())); setContentView(v); naTela = v }
    fun relato(titulo: String, t: String) { AlertDialog.Builder(this).setTitle(titulo).setMessage(t.lines().take(4).joinToString("\n")).setPositiveButton("Copiar relato") { _, _ -> (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("erro", t)); avisa("Copiado. Cole na conversa com o Claude.") }.setNegativeButton("Fechar", null).show() }
    fun falhou(e: Throwable) { if (e is Parado) return; if (e is java.io.IOException && e.cause == null) AlertDialog.Builder(this).setTitle("Não deu certo").setMessage(e.message).setPositiveButton("Entendi", null).setNeutralButton("Ver detalhes") { _, _ -> relato("Detalhes", App.relato(e)) }.show() else relato(e.message ?: "Não deu certo", App.relato(e)) }

    // ---------- abertura ----------
    private fun abertura() {
        val v = Abertura(this); mostra(v) { inicio() }; var foi = false; v.aoAcabar = { if (!foi) { foi = true; if (voltar != null && manual == null && pr == null) { inicio(); val nova = naTela
            // a logo cresce e some enquanto o início sobe no lugar dela
            if (nova != null && nova !== v) { (v.parent as? android.view.ViewGroup)?.removeView(v); nova.alpha = 0f; addContentView(v, android.view.ViewGroup.LayoutParams(TUDO, TUDO)); val t0 = Novo.relogio(); val passo = object : Runnable { override fun run() { val k = ((Novo.relogio() - t0) / 1e9 / .62).coerceIn(0.0, 1.0); val q = (k * k * (3 - 2 * k)).toFloat(); v.alpha = 1 - q; v.scaleX = 1 + .10f * q; v.scaleY = 1 + .10f * q; nova.alpha = q; nova.translationY = (1 - q) * 22 * dp; if (k < 1) nova.postOnAnimation(this) else (v.parent as? android.view.ViewGroup)?.removeView(v) } }; nova.postOnAnimation(passo) } } } }
        // enquanto a logo aparece, já deixa pronto o que as telas vão usar
        Recorte.liga(applicationContext); Leve.liga(applicationContext); Thread { try { for (x in listOf(Fo.SE, Fo.GO, Fo.I8, Fo.I9)) Pintor.letra(this, x); Discoteca.limpa(applicationContext); limpaMeios(); limpaRecortes(); Leve.limpa(applicationContext) } catch (_: Throwable) {} }.start()
    }
    /** recortes de vídeos que nenhum projeto usa mais */
    private fun limpaRecortes() { val u = HashSet<String>(); pasta.listFiles()?.filter { it.name.endsWith(".txt") }?.forEach { f -> f.forEachLine { l -> for (t in l.split('\t', ' ')) if ("://" in t || t.startsWith("file:")) u += Peca.solta(t) } }; Recorte.limpa(u) }
    /** fotos, gravações e clipes invertidos que nenhum projeto usa mais */
    private fun limpaMeios() { val fs = Traz.pasta(applicationContext).listFiles() ?: return; if (fs.isEmpty()) return; val usados = pasta.listFiles()?.filter { it.name.endsWith(".txt") }?.joinToString("") { f -> f.useLines { l -> if (l.firstOrNull() == "proedit manual 1") l.joinToString("\n") else "" } } ?: ""; val velho = System.currentTimeMillis() - 24L * 3600 * 1000; fs.filter { it.lastModified() < velho && it.name !in usados }.forEach { it.delete() } }

    // ---------- início ----------
    /** botão grande do início: nome e resumo à esquerda, um desenho que não para à direita */
    private fun cartao(qual: Int, nome: String, sub: String, forte: Boolean, faz: () -> Unit) = linha(coluna(titulo(nome, 23f), texto(sub, 13.5f, if (forte) 0xFFFFE3CC.toInt() else FRACO).apply { setLineSpacing(0f, 1.08f) }) { setPadding(d(18), d(12), d(4), d(12)); getChildAt(1).layoutParams = lp(TUDO, CABE, 0f, 0, 5) }, Vinheta(this, qual, forte)) { minimumHeight = d(140); getChildAt(0).layoutParams = lp(0, CABE, 1.12f); getChildAt(1).layoutParams = lp(0, d(140), 1f); contentDescription = nome
        background = RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), GradientDrawable(GradientDrawable.Orientation.TL_BR, if (forte) intArrayOf(0xFFFF8F2E.toInt(), 0xFFB84B05.toInt()) else intArrayOf(0xFF222427.toInt(), 0xFF3B2414.toInt())).apply { setCornerRadius(20 * dp); if (!forte) setStroke(d(1), 0xFF6B4021.toInt()) }, null); setOnClickListener { faz() } }
    private var exibe: Exibe? = null; private var resumo: Resumo? = null
    fun recebeProjeto(m: Filme) { val f = File(pasta, "${System.currentTimeMillis()}.txt"); f.writeText(m.salvar()); resumo = null; entra(m, f) }
    fun inicio() {
        resumo?.fecha(); resumo = null; manual?.fecha(); manual = null; Miniaturas.aoChegar = null; Discoteca.aoAbrir = null; fechaPrevias(); pr = null; arq = null; window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); Tarefa.escuta = null
        val col = coluna { setPadding(d(16), d(20), d(16), d(24)) }; col.addView(linha(Letreiro.marca(this, 34f), View(this), Redondo(this, Tracos.DUVIDA, "Como funciona").apply { setOnClickListener { comoFunciona() } }) { getChildAt(1).layoutParams = lp(0, 1, 1f) }, lp(TUDO, CABE, 0f, 2)); col.addView(titulo("Bora editar, Guilherme?", 26f), lp(TUDO, CABE, 0f, 2, 20, 0, 12))
        if (getSharedPreferences("aj", 0).getString("guia", null) == null) col.addView(linha(Icone(this, Tracos.DUVIDA, LARANJA), coluna(texto("Primeira vez aqui?", 16f, CLARO, true), texto("Veja qual modo combina com o teu vídeo", 13f, FRACO)), texto("›", 24f, FRACO)) { setPadding(d(12), d(11), d(16), d(11)); getChildAt(1).layoutParams = lp(0, CABE, 1f, 12, 0, 8); background = vidro(false, 16); contentDescription = "Primeira vez aqui?"; setOnClickListener { comoFunciona() } }, lp(TUDO, CABE, 0f, 0, 0, 0, 11))
        col.addView(cartao(0, "Automática", "Corta, legenda e anima um vídeo de fala. Tu só revisa.", true) { comeca(0) }, lp(TUDO, CABE))
        col.addView(cartao(1, "Manual", "Linha do tempo, camadas, som, texto e efeitos.", false) { comeca(1) }, lp(TUDO, CABE, 0f, 0, 11))
        col.addView(cartao(2, "Recap", "Resumo de eventos: os melhores momentos no ritmo da música.", false) { comeca(2) }, lp(TUDO, CABE, 0f, 0, 11))
        fun peq(ic: Int, n: String, faz: () -> Unit) = linha(Icone(this, ic, LARANJA, false), texto(n, 14.5f, CLARO, true).apply { maxLines = 1 }) { setGravity(Gravity.CENTER); minimumHeight = d(54); setPadding(d(8), 0, d(10), 0); getChildAt(1).layoutParams = lp(CABE, CABE, 0f, 6); background = RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), vidro(false, 16), null); contentDescription = n; setOnClickListener { faz() } }
        col.addView(peq(Tracos.DESCE, "Importar projeto") { importa() }, lp(TUDO, d(54), 0f, 0, 11))
        val fs = pasta.listFiles()?.filter { it.name.endsWith(".txt") }?.sortedByDescending { it.lastModified() } ?: emptyList()
        if (fs.isNotEmpty()) col.addView(titulo("Seus vídeos"), lp(TUDO, CABE, 0f, 2, 28, 0, 10))
        for (f in fs) {
            val cab = try { f.useLines { l -> l.take(5).toList() } } catch (_: Throwable) { emptyList<String>() }; val man = cab.firstOrNull() == "proedit manual 1"; fun acha(k: String) = cab.firstOrNull { it.startsWith(k) }?.drop(2)
            val nome = acha("n ")?.ifBlank { null } ?: "vídeo"
            val dur = acha("d ")?.substringBefore(' ')?.toDoubleOrNull(); val foto = Foto(this); fotoDe(f, acha("v "), foto)
            val quando = android.text.format.DateUtils.getRelativeTimeSpanString(f.lastModified())
            col.addView(linha(foto, coluna(texto(nome, 16f, CLARO, true).apply { maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.MIDDLE }, linha(Icone(this, if (man) Tracos.TESOURA else Tracos.VARINHA, LARANJA, false), texto((if (man) "Manual" else "Automática") + (dur?.let { "  ·  " + tempo(it) } ?: ""), 13f, FRACO)) { getChildAt(1).layoutParams = lp(CABE, CABE, 0f, 5) }, texto(quando, 13f, FRACO)), Redondo(this, Tracos.SOBE, "Mandar $nome").apply { setOnClickListener { mandaProjeto(f, nome) { inicio() } } }, Redondo(this, Tracos.LIXO, "Apagar $nome").apply {
                setOnClickListener { AlertDialog.Builder(this@Main).setMessage("Apagar a edição de \"$nome\"? O vídeo original continua no celular.").setPositiveButton("Apagar") { _, _ -> f.delete(); miniatura(f).delete(); inicio() }.setNegativeButton("Voltar", null).show() } }) {
                setPadding(d(10), d(10), d(4), d(10)); background = GradientDrawable().apply { setColor(PAINEL); setCornerRadius(16 * dp); setStroke(d(1), 0xFF383A3F.toInt()) }; getChildAt(1).layoutParams = lp(0, CABE, 1f, 12, 0, 6); setOnClickListener { if (man) abreManual(f) else abre(f) } }, lp(TUDO, CABE, 0f, 0, 0, 0, 8))
        }
        mostra(coluna { addView(ScrollView(this@Main).apply { addView(col) }, lp(TUDO, 0, 1f)); addView(Letreiro.assina(this@Main).apply { setOnClickListener { val a = getSharedPreferences("aj", 0); relato("Sobre este celular", "Pro Edit 1.5 | ${android.os.Build.MODEL}\n${a.getString("medida", "ainda sem medidas")}\n${a.getString("ultima", "")}") } }, lp(TUDO, CABE, 0f, 0, 6, 0, 10)) }, null)
    }
    private fun comeca(k: Int) { when (k) { 0 -> escolhe(1, "video/*"); 1 -> traz(3, "video/*", "image/*"); else -> resumo = Resumo(this).also { it.abre() } } }
    /** os três modos explicados em três passos cada */
    private fun comoFunciona() { getSharedPreferences("aj", 0).edit().putString("guia", "visto").apply(); val col = coluna { setPadding(d(16), d(4), d(16), d(24)) }
        val ms = listOf(Triple("Automática", "Para vídeo de gente falando. Ideal se tu nunca editou.", listOf("Escolha o vídeo e defina cortes, estilo, motion, cor e música", "Toque em Montar: o app corta, legenda e aplica tudo", "Ajuste o que quiser e exporte")), Triple("Manual", "Controle total, como num programa de computador: camadas, cor, máscara, tirar o fundo, gráfico de velocidade, efeitos.", listOf("Escolha vídeos ou fotos", "Toque num clipe: as ferramentas dele aparecem embaixo", "Toque em Exportar")), Triple("Recap", "Para festa, evento e bastidor, com vários takes.", listOf("Escolha os takes e uma música", "O app separa os melhores momentos no ritmo", "Troque o que quiser e exporte")))
        ms.forEachIndexed { k, (n, sub, ps) -> col.addView(coluna(linha(coluna(titulo(n, 23f), texto(sub, 13.5f, FRACO)), Vinheta(this, k, false)) { getChildAt(0).layoutParams = lp(0, CABE, 1.35f); getChildAt(1).layoutParams = lp(0, d(118), 1f) }) { setPadding(d(16), d(10), d(12), d(14)); background = vidro(false, 20)
            ps.forEachIndexed { i, t -> addView(linha(texto("${i + 1}", 14f, LARANJA2, true).apply { gravity = Gravity.CENTER; background = fundo(0xFF3B2A1D.toInt(), 13) }, texto(t, 14.5f)) { getChildAt(0).layoutParams = lp(d(26), d(26)); getChildAt(1).layoutParams = lp(0, CABE, 1f, 10) }, lp(TUDO, CABE, 0f, 0, 7, 4)) }
            addView(botao("Começar", if (k == 0) LARANJA else BOTAO) { comeca(k) }.apply { contentDescription = "Começar $n" }, lp(TUDO, CABE, 0f, 0, 14, 4)) }, lp(TUDO, CABE, 0f, 0, 0, 0, 12)) }
        col.addView(texto("O que sai de um modo abre no outro: a automática e o Recap podem ir para a linha do tempo quando quiser ajustar mais.\n\nSegure o dedo em qualquer botão redondo para ver o nome dele.", 13.5f, FRACO), lp(TUDO, CABE, 0f, 4, 4, 4))
        mostra(coluna { addView(linha(Redondo(this@Main, Tracos.DESFAZ + 100, "Voltar").apply { setOnClickListener { inicio() } }, titulo("Como funciona", 24f)) { setPadding(d(6), d(8), d(14), d(8)); getChildAt(1).layoutParams = lp(0, CABE, 1f, 4) }); addView(ScrollView(this@Main).apply { addView(col) }, lp(TUDO, 0, 1f)) }) { inicio() } }
    // ---------- arquivo de projeto ----------
    /** pergunta se vai com os vídeos ou só a edição, grava em Downloads e oferece mandar */
    fun mandaProjeto(f: File, nome: String, volta: () -> Unit) { val c = applicationContext; val t = try { f.readText() } catch (e: Throwable) { volta(); falhou(e); return }; val mb = try { Pacote.peso(c, t) / 1e6 } catch (e: Throwable) { volta(); falhou(e); return }; val tam = if (mb >= 1000) "%.1f GB".format(mb / 1000) else "%.0f MB".format(maxOf(1.0, mb))
        val col = coluna { setPadding(d(16), d(6), d(16), d(24)) }; col.addView(texto("Quem receber abre em Importar projeto, no início do Pro Edit, e continua a edição de onde tu parou.", 14.5f, FRACO), lp(TUDO, CABE, 0f, 2, 4, 2, 16))
        fun vai(completo: Boolean) { val faz = { demora("Salvando o projeto", { Pacote.salva(c, t, nome, completo) }, { u -> projetoSalvo(u, nome, completo, volta) }, { e -> volta(); falhou(e) }) }; if (Novo.sdk < 29) permite("android.permission.WRITE_EXTERNAL_STORAGE", faz) else faz() }
        fun op(n: String, s: String, forte: Boolean, faz: () -> Unit) = coluna(texto(n, 17f, CLARO, true), texto(s, 13.5f, if (forte) 0xFFFFE3CC.toInt() else FRACO)) { setPadding(d(16), d(14), d(16), d(15)); getChildAt(1).layoutParams = lp(TUDO, CABE, 0f, 0, 4); background = if (forte) RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0xFFFF8F2E.toInt(), 0xFFB84B05.toInt())).apply { setCornerRadius(16 * dp) }, null) else vidro(false, 16); contentDescription = n; setOnClickListener { faz() } }
        col.addView(op("Completo · $tam", "Leva os vídeos, fotos e músicas junto. Abre em qualquer celular com o Pro Edit.", true) { vai(true) }, lp(TUDO, CABE)); col.addView(op("Leve · só a edição", "Bem pequeno. A pessoa precisa ter os mesmos vídeos no celular dela.", false) { vai(false) }, lp(TUDO, CABE, 0f, 0, 11))
        mostra(coluna { addView(linha(Redondo(this@Main, Tracos.DESFAZ + 100, "Voltar").apply { setOnClickListener { volta() } }, coluna(titulo("Mandar o projeto", 24f), texto(nome, 13f, FRACO))) { setPadding(d(6), d(8), d(14), d(8)); getChildAt(1).layoutParams = lp(0, CABE, 1f, 4) }, lp(TUDO, CABE)); addView(ScrollView(this@Main).apply { addView(col) }, lp(TUDO, 0, 1f)) }) { volta() } }
    private fun projetoSalvo(u: Uri, nome: String, completo: Boolean, volta: () -> Unit) { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); mostra(coluna(titulo("Projeto salvo", 28f), texto("${Pacote.limpo(nome)}.proedit está em Downloads, na pasta Pro Edit." + if (completo) "" else "\nLembre de mandar também os vídeos, se a pessoa não tiver.", 15f, FRACO)) { setPadding(d(24), d(40), d(24), d(24)); getChildAt(1).setPadding(0, d(10), 0, d(24))
        addView(botao("Mandar para alguém", LARANJA) { try { startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("application/octet-stream").putExtra(Intent.EXTRA_STREAM, u).apply { clipData = ClipData.newRawUri("", u) }.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Mandar o projeto").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) } catch (e: Exception) { avisa("Nenhum app aceitou o arquivo. Ele está em Downloads, na pasta Pro Edit.") } }, lp(TUDO, CABE)); addView(botao("Voltar") { volta() }, lp(TUDO, CABE, 0f, 0, 10)) }) { volta() } }
    private fun importa() { val c = applicationContext; traz(4, "*/*", varios = false) { us -> demora("Abrindo o projeto", { Pacote.traz(c, us[0]) }, { t -> if (t.faltam.isEmpty()) fechaImporta(t) else religa(t) }, { e -> inicio(); falhou(e) }) } }
    /** projeto leve: mostra o que falta e deixa apontar os arquivos */
    private fun religa(t: Pacote.Trazido) { val c = applicationContext; val f = t.faltam.filter { t.fontes[it.i].isEmpty() }; if (f.isEmpty()) { fechaImporta(t); return }; window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); val col = coluna { setPadding(d(16), d(6), d(16), d(24)) }; col.addView(texto("Esse projeto veio só com a edição. Escolha estes arquivos no teu celular, pode ser todos de uma vez:", 14.5f, FRACO), lp(TUDO, CABE, 0f, 2, 4, 2, 14)); for (x in t.faltam) { val ok = t.fontes[x.i].isNotEmpty(); col.addView(linha(Icone(this, if (ok) Tracos.OK else Tracos.GALERIA, if (ok) LARANJA else FRACO), texto(x.nome, 15f, if (ok) FRACO else CLARO).apply { maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.MIDDLE }) { setPadding(d(12), d(9), d(12), d(9)); getChildAt(1).layoutParams = lp(0, CABE, 1f, 12); background = vidro(false, 14) }, lp(TUDO, CABE, 0f, 0, 0, 0, 7)) }
        mostra(coluna { addView(linha(Redondo(this@Main, Tracos.DESFAZ + 100, "Voltar").apply { setOnClickListener { inicio() } }, titulo(if (f.size == 1) "Falta 1 arquivo" else "Faltam ${f.size} arquivos", 24f)) { setPadding(d(6), d(8), d(14), d(8)); getChildAt(1).layoutParams = lp(0, CABE, 1f, 4) }, lp(TUDO, CABE)); addView(ScrollView(this@Main).apply { addView(col) }, lp(TUDO, 0, 1f)); addView(botao("Escolher os arquivos", LARANJA) { traz(4, "video/*", "image/*", "audio/*") { us -> val antes = f.size; Pacote.casa(c, t, us); val agora = t.fontes.count { it.isEmpty() }; if (agora == antes) avisa("Nenhum desses combina com os que faltam."); religa(t) } }, lp(TUDO, CABE, 0f, 16, 8, 16, 14)) }) { inicio() } }
    private fun fechaImporta(t: Pacote.Trazido) { try { val x = Mala.solta(t.texto, t.fontes); val f = File(pasta, "${System.currentTimeMillis()}.txt"); if (x.startsWith("proedit manual")) { val m = Filme.abrir(x); f.writeText(m.salvar()); entra(m, f) } else { Projeto.abrir(x); f.writeText(x); abre(f) }; avisa("Projeto importado.") } catch (e: Throwable) { inicio(); falhou(java.io.IOException("Não consegui abrir esse projeto. Ele pode ter sido feito numa versão mais nova do app.", e)) } }

    // ---------- modo manual ----------
    private fun abreManual(f: File) { try { val m = Filme.abrir(f.readText()); entra(m, f) } catch (e: Throwable) { falhou(e) } }
    private fun entra(m: Filme, f: File) { fechaPrevias(); pr = null; arq = null; manual = Manual(this, m, f).also { it.abre() } }
    private fun novoManual(us: List<Uri>) { val c = applicationContext; fundo({ us.map { u -> if (Traz.ehFoto(c, u)) Traz.foto(c, u) to true else Traz.video(c, u) to false } }) { ms -> val m = Filme(); m.nome = Transcreve.nome(c, us[0]).substringBeforeLast('.'); for ((x, foto) in ms) { m.meios[x.fonte] = x; m.principal += m.nova(if (foto) Tipo.FOTO else Tipo.VIDEO).apply { fonte = x.fonte; ate = if (foto) 3.0 else x.dur } }; val f = File(pasta, "${System.currentTimeMillis()}.txt"); f.writeText(m.salvar()); entra(m, f) } }
    /** do automático para o manual, com os cortes e a legenda já feitos. O projeto automático continua como está. */
    private fun trocaDe(q: Passagem): Int { val n = when (q) { Passagem.FLASH, Passagem.CLARAO -> "Mergulho no branco"; Passagem.LUZ -> "Film burn clássico"; Passagem.ZOOM -> "Zoom para dentro"; Passagem.TREMOR -> "Impacto"; Passagem.CHICOTE, Passagem.VARRE -> "Chicote"; Passagem.IRIS -> "Íris"; Passagem.CORTINA, Passagem.PERSIANA -> "Cortina suave"; else -> "Dissolver" }; return Trocas.LISTA.indexOfFirst { it.nome == n }.coerceAtLeast(1) }
    private fun levaParaManual() { val p = pr ?: return; salva(); val c = applicationContext; fundo({ Traz.video(c, Uri.parse(p.video)) }) { m -> val f = File(pasta, "${System.currentTimeMillis()}.txt"); val x = Filme.doAutomatico(p, m) { q -> trocaDe(q) }; f.writeText(x.salvar()); entra(x, f); avisa("Tua edição abriu na linha do tempo, com cortes, zooms, legendas, motion, cor e música. A automática continua salva.") } }
    /** trabalho curto fora da tela */
    fun <T> fundo(faz: () -> T, pronto: (T) -> Unit) { Thread { try { val r = faz(); window.decorView.post { pronto(r) } } catch (e: Throwable) { window.decorView.post { falhou(e) } } }.start() }
    /** trabalho demorado, com porcentagem na tela */
    fun <T> demora(nome: String, faz: () -> T, pronto: (T) -> Unit, falha: (Throwable) -> Unit) { if (Tarefa.rodando) return; Tarefa.comeca(this, nome, faz, { r -> window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); Tarefa.escuta = null; terminou { pronto(r) } }, { e -> window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); Tarefa.escuta = null; falha(e) }); andamento() }
    private var recebe: ((List<Uri>) -> Unit)? = null
    fun traz(cod: Int, vararg tipos: String, varios: Boolean = true, faz: ((List<Uri>) -> Unit)? = null) { recebe = faz; try { startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(if (tipos.size == 1) tipos[0] else "*/*").putExtra(Intent.EXTRA_MIME_TYPES, tipos).putExtra(Intent.EXTRA_ALLOW_MULTIPLE, varios), cod) } catch (e: Exception) { avisa("O celular não abriu o seletor de arquivos.") } }
    private var aoPermitir: (() -> Unit)? = null
    fun permite(p: String, faz: () -> Unit) { if (checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED) faz() else { aoPermitir = faz; requestPermissions(arrayOf(p), 6) } }
    fun comVoz(faz: () -> Unit) { if (Voz.tem(this)) faz() else { aposVoz = faz; modelo(null) } }
    private var aposVoz: (() -> Unit)? = null
    private fun miniatura(f: File) = File(f.path.removeSuffix(".txt") + ".jpg")
    /** a foto do vídeo é tirada uma vez, fora da tela, e guardada */
    private fun fotoDe(f: File, uri: String?, v: Foto) { val g = miniatura(f); if (g.exists()) { v.b = android.graphics.BitmapFactory.decodeFile(g.path); return }; if (uri == null) return
        Thread { try { val r = android.media.MediaMetadataRetriever(); try { r.setDataSource(applicationContext, Uri.parse(uri)); val q = r.getFrameAtTime(1_500_000); if (q != null) { val e = 300f / max(q.width, q.height); val m = android.graphics.Bitmap.createScaledBitmap(q, max(1, (q.width * e).toInt()), max(1, (q.height * e).toInt()), true); g.outputStream().use { m.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, it) }; v.post { v.b = m } } } finally { r.release() } } catch (_: Throwable) {} }.start() }
    private fun escolhe(cod: Int, tipo: String) { try { startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(tipo), cod) } catch (e: Exception) { avisa("O celular não abriu o seletor de arquivos.") } }
    override fun onActivityResult(cod: Int, r: Int, i: Intent?) {
        super.onActivityResult(cod, r, i); if (r != RESULT_OK || i == null) return
        if (cod == 3 || cod == 4) { val us = i.clipData?.let { c -> (0 until c.itemCount).map { c.getItemAt(it).uri } } ?: listOfNotNull(i.data); for (u in us) try { contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: SecurityException) {}; if (us.isNotEmpty()) { if (cod == 3) novoManual(us) else recebe?.invoke(us) }; return }
        val u = i.data ?: return
        if (cod == 1) { try { contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: SecurityException) {}; planeja(u) }
        if (cod == 2) { Tarefa.comeca(this, "Guardando o arquivo de voz", { Voz.importar(applicationContext, u) }, { depoisModelo() }, { falhou(it); modelo(aposModelo) }); andamento() }
    }
    private fun abre(f: File) { try { val p = Projeto.abrir(f.readText()); pr = p; arq = f; desfazer.clear(); etapaCortes() } catch (e: Throwable) { falhou(e) } }

    // ---------- arquivo de voz ----------
    private fun modelo(u: Uri?) {
        aposModelo = u
        mostra(coluna(titulo("Falta o arquivo de voz", 28f), texto("É ele que entende português. São 264 MB, baixados uma vez só; depois tudo funciona sem internet e seus vídeos nunca saem do celular.", 16f, FRACO)) {
            setPadding(d(24), d(40), d(24), d(24)); getChildAt(1).setPadding(0, d(10), 0, d(28))
            addView(botao("Baixar agora (264 MB)", LARANJA) { Tarefa.comeca(this@Main, "Baixando o arquivo de voz", { Voz.baixar(applicationContext) }, { depoisModelo() }, { falhou(it); modelo(aposModelo) }); andamento() }, lp(TUDO, CABE))
            addView(botao("Já tenho o arquivo") { escolhe(2, "*/*") }, lp(TUDO, CABE, 0f, 0, 10))
        }) { val m = manual; if (m != null) m.abre() else inicio() }
    }
    private fun depoisModelo() { val u = aposModelo; val v = aposVoz; aposModelo = null; aposVoz = null; if (u != null) transcreve(u) else if (v != null) v() else inicio() }

    // ---------- andamento ----------
    private var esperaDesde = 0L; private var aoTerminar: (() -> Unit)? = null
    /** no fim de um trabalho demorado o verde aparece um instante antes de trocar de tela */
    private fun terminou(faz: () -> Unit) { val f = aoTerminar; aoTerminar = null; if (f == null || Novo.relogio() - esperaDesde < 2_500_000_000L) { faz(); return }; f(); window.decorView.postDelayed({ faz() }, 650) }
    private fun andamento() {
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val t = titulo(Tarefa.titulo, 27f).apply { gravity = Gravity.CENTER }; val s = texto("", 15f, 0xFFD0CBC5.toInt()).apply { gravity = Gravity.CENTER }; val n = texto("", 44f, LARANJA, true).apply { gravity = Gravity.CENTER }; val fundo = Orbita(this); val bola = Bolinha(this); val b = Falta(this)
        val meioTela = coluna(linha(bola) { setGravity(Gravity.CENTER) }, t, n, b, s, texto("Deixe o app aberto até terminar.", 13f, FRACO).apply { gravity = Gravity.CENTER }, botao("Parar") { Tarefa.cancela() }) { setGravity(Gravity.CENTER); setPadding(d(34), 0, d(34), 0); b.layoutParams = lp(TUDO, CABE, 0f, 14, 14, 14, 12); getChildAt(1).layoutParams = lp(TUDO, CABE, 0f, 0, 14, 0, 6); getChildAt(5).layoutParams = lp(TUDO, CABE, 0f, 0, 26, 0, 14) }
        mostra(FrameLayout(this).apply { addView(fundo, FrameLayout.LayoutParams(TUDO, TUDO)); addView(meioTela, FrameLayout.LayoutParams(TUDO, TUDO)) }) { avisa("Toque em Parar para cancelar.") }; esperaDesde = Novo.relogio()
        val at = { t.text = Tarefa.titulo; s.text = Tarefa.detalhe; val q = Tarefa.pct; b.pct = q; val c = if (q < 0) 0f else q.toFloat(); fundo.pct = c; bola.pct = c; n.text = if (q >= 0) "$q%" else ""; n.setTextColor(Pressa.cor(c)) }; aoTerminar = { t.text = "Pronto"; s.text = ""; b.pct = 100; fundo.pct = 100f; bola.pct = 100f; n.text = "100%"; n.setTextColor(Pressa.cor(100f)) }
        Tarefa.escuta = at; at()
    }
    /** automática, primeira parte: só abre o vídeo e deixa a pessoa escolher tudo. Nada é cortado nem escrito ainda */
    private fun planeja(u: Uri) { val c = applicationContext; avisa("Abrindo o vídeo…"); fundo({ val m = Traz.video(c, u); if (!m.som) throw java.io.IOException("Esse vídeo não tem áudio. A automática precisa da tua fala; para ele, use o modo Manual."); val p = Projeto(emptyList(), FloatArray(0), m.dur); p.video = u.toString(); p.nome = Transcreve.nome(c, u); p.motionVisto = true; p.motionQuanto = 2; val f = File(File(c.filesDir, "projetos").apply { mkdirs() }, "${System.currentTimeMillis()}.txt"); f.writeText(p.salvar()); Triple(p, f, m) }) { (p, f, m) -> meioAuto = m; saidaAuto.fps = 0; pr = p; arq = f; desfazer.clear(); abaLegenda = 0; abaMotion = 0; etapaCortes() } }
    /** automática, segunda parte: transcreve e aplica de uma vez o que foi escolhido */
    private fun montar() { val p = pr ?: return; if (Tarefa.rodando) return; salva(); val f = arq ?: return; if (!Voz.tem(this)) { aposVoz = { pr = p; arq = f; montar() }; modelo(null); return }; fechaPrevias(); val c = applicationContext; val copia = Projeto.abrir(p.salvar()); val mexida = musMexida
        Tarefa.comeca(this, "Montando teu vídeo", { val q = Transcreve.fazer(c, Uri.parse(copia.video)); Tarefa.avisa(100, "Aplicando as tuas escolhas…"); q.aplica(copia)
            if (q.musica.isNotEmpty() && !mexida) try { Tarefa.avisa(100, "Encaixando a música…"); val mu = analises[q.musica] ?: Batida.ouve(Discoteca.agora(c, q.musica)); MusicaDeFundo.sugestoes(mu, Mapa(q.pedacos().map { it.t }).total).firstOrNull()?.let { q.musDe = it } } catch (e: java.io.IOException) { q.musica = ""; q.nomeMusica = "" }
            val t = File(f.path + ".tmp"); t.writeText(q.salvar()); t.renameTo(f); q }, { q -> Tarefa.escuta = null; terminou { pr = q; arq = f; desfazer.clear(); qualMotion = -1; confere(); val n = q.motor.cortes.count { it.ativo }; avisa("Montado: de ${tempo(q.duracao)} para ${tempo(Mapa(q.pedacos().map { it.t }).total)}. Volte nas etapas para ajustar o que quiser.") } }, { pr = p; arq = f; confere(); falhou(it) }); andamento() }
    private var musMexida = false
    /** o que foi escolhido, para conferir antes de montar. Tocar numa linha volta para aquela etapa */
    private fun conferePlano() { val p = pr ?: return; val pa = novoPalco(); val o = p.op; val col = coluna { setPadding(d(12), d(4), d(12), d(18)) }; fun l(ic: Int, n: String, s: String, e: Int) = opcaoSeta(ic, n, s) { abreEtapa(e) }
        val ritmo = if (o.respiro < -.4) "Dinâmico" else if (o.respiro > .4) "Calmo" else "Equilibrado"; val tira = listOfNotNull("silêncios".takeIf { o.silencios }, "repetições".takeIf { o.repeticoes }, "vícios".takeIf { o.vicios }); val leg = if (!p.legendaLigada) "Sem legenda" else (if (p.misto || p.estilo.isEmpty()) p.mod.nome else Estilos.de(p.estilo).nome) + listOf(" · só básica", " · só animada", " · mistura")[p.modo]
        col.addView(titulo("Tudo pronto para montar"), lp(TUDO, CABE, 0f, 2, 10, 0, 3)); col.addView(texto("O app ouve a tua fala, corta, legenda e aplica o que tu escolheu. Depois dá para mudar qualquer coisa.", 13.5f, FRACO).apply { setLineSpacing(0f, 1.1f) }, lp(TUDO, CABE, 0f, 2, 0, 2, 10))
        col.addView(grupo(l(Tracos.TESOURA, "Cortes", ritmo + (if (tira.isEmpty()) " · não tira nada" else " · tira ${tira.joinToString(", ")}") + (if (o.zoom > 0) " · com zoom" else "") + (if (p.sons) " · com efeitos" else ""), 0), l(Tracos.LEGENDA, "Estilo", leg, 1), l(Tracos.VARINHA, "Motion", if (p.motionQuanto == 0) "Sem motion" else Motion.de(p.motionLook.modelo).nome + " · " + listOf("", "pouco", "médio", "bastante")[p.motionQuanto], 2), l(Tracos.FILTRO, "Cor", (if (p.lut == 0) (if (p.corMexida) "" else "Cor original") else Cor.FILTROS[p.lut].nome) + (if (Cor.mexida(p.grade)) (if (p.lut > 0) " · com ajuste de cor" else "Com ajuste de cor") else ""), 3), l(Tracos.MUSICA, "Música", p.nomeMusica.ifEmpty { "Sem música" }, 4)), lp(TUDO, CABE))
        mostra(coluna { addView(trilha(5)); addView(moldura(pa, false), lp(TUDO, 0, 3.05f)); addView(ScrollView(this@Main).apply { addView(col) }, lp(TUDO, 0, 6.5f)); addView(rodape(null, "◆  Montar meu vídeo") { montar() }) }) { abreEtapa(4) } }
    private fun transcreve(u: Uri) {
        if (Tarefa.rodando) return
        val c = applicationContext
        Tarefa.comeca(this, "Preparando seu vídeo", { val p = Transcreve.fazer(c, u); val f = File(File(c.filesDir, "projetos").apply { mkdirs() }, "${System.currentTimeMillis()}.txt"); f.writeText(p.salvar())
            c.getSharedPreferences("aj", 0).edit().putString("ultima", "transcrição: %.0f s para um vídeo de %.0f s\n".format(p.segundosTranscricao, p.duracao)).apply(); p to f }, { (p, f) -> Tarefa.escuta = null; terminou {
            pr = p; arq = f; desfazer.clear(); etapaCortes(); avisa("Transcrevi %s de vídeo em %s. Cortes sugeridos: %d.".format(tempo(p.duracao), tempo(p.segundosTranscricao), p.motor.cortes.size)) } }, { inicio(); falhou(it) })
        andamento()
    }
    private fun salva() { val p = pr ?: return; val f = arq ?: return; try { val t = File(f.path + ".tmp"); t.writeText(p.salvar()); t.renameTo(f) } catch (e: Throwable) { avisa("Não consegui salvar: o celular está sem espaço?") } }

    // ---------- etapas ----------
    private fun abreEtapa(n: Int) { salva(); editando = null; when (n) { 0 -> etapaCortes(); 1 -> editor(); 2 -> motion(); 3 -> corDoVideo(); 4 -> trilhaSonora(); else -> if (pr?.cru == true) conferePlano() else confere() } }
    private var botaoDesfaz: View? = null
    /** desfazer fica junto do vídeo, com o nome escrito, e só existe quando há o que desfazer */
    private fun desfazer1() = linha(Icone(this, Tracos.DESFAZ, CLARO, false), texto("Desfazer", 13f, CLARO, true)) { setPadding(d(10), d(5), d(13), d(5)); getChildAt(1).layoutParams = lp(CABE, CABE, 0f, 5); background = GradientDrawable().apply { setColor(0xB3000000.toInt()); setCornerRadius(17 * dp); setStroke(d(1), 0x33FFFFFF) }; contentDescription = "Desfazer"; visibility = if (desfazer.isEmpty()) View.GONE else View.VISIBLE; botaoDesfaz = this; setOnClickListener { desfaz() } }
    /** topo das etapas: voltar uma, o caminho inteiro para pular direto, e desfazer */
    private fun trilha(n: Int) = linha(Voltar(this).apply { setOnClickListener { voltar?.invoke() } }, Trilha(this, n, if (pr?.cru == true) "Montar" else "Exportar") { termina(); abreEtapa(it) }) { setPadding(0, d(8), d(8), d(2)); getChildAt(1).layoutParams = lp(0, CABE, 1f) }
    /** o vídeo com o botão que mostra por cima a tela do Reels */
    private var guia = false; private var aoRefazer: (() -> Unit)? = null
    private fun moldura(v: View, comGuia: Boolean, extra: View? = null) = FrameLayout(this).apply { addView(v); val pa = v as? Palco; if (comGuia && pa != null) { pa.guia = guia; addView(Redondo(this@Main, Tracos.GUIA, "Mostrar a tela do Instagram por cima", true).apply { ligado = guia; setOnClickListener { guia = !guia; ligado = guia; pa.guia = guia } }, FrameLayout.LayoutParams(CABE, CABE, Gravity.BOTTOM or Gravity.RIGHT)) }; if (extra != null) addView(extra, FrameLayout.LayoutParams(CABE, CABE, Gravity.BOTTOM or Gravity.RIGHT)); addView(desfazer1(), FrameLayout.LayoutParams(CABE, CABE, Gravity.BOTTOM or Gravity.LEFT).apply { setMargins(d(10), 0, 0, d(8)) }) }
    /** barra de baixo: sempre no mesmo lugar, com o único botão cheio da tela */
    private fun rodape(info: View?, nome: String, faz: () -> Unit) = linha { setPadding(d(12), d(8), d(12), d(12)); if (info != null) addView(info, lp(CABE, TUDO, 0f, 0, 0, 10)); addView(botao(nome, LARANJA) { faz() }.apply { textSize = 16f; minHeight = d(54) }, lp(0, CABE, 1f)) }
    /** mexida de deslizante: guarda o desfazer quando começa, atualiza o vídeo enquanto anda e salva quando solta */
    private var antesDaBarra = ""
    private fun arrasta(f: Int, pesado: Boolean = false, faz: Projeto.() -> Unit) { val p = pr ?: return; if (f == 0) { antesDaBarra = p.estado(); return }; p.faz(); if (!pesado || f == 2) { palco?.mudou(); previa?.mudou() }; if (f == 2) { if (p.estado() != antesDaBarra) guardaDesfazer(antesDaBarra); salva() } }
    private fun novoPalco(): Palco { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); Tarefa.escuta = null; fechaPrevias(); painel = FrameLayout(this); aoRefazer = null; blocos.clear(); ultBloco = null; val pa = Palco(this, pr!!); palco = pa; pa.exemplo = pr!!.cru; pa.aoFalhar = { avisa(it) }; pa.mudou(); return pa }

    private val provas by lazy { Toques() }
    /** antes de montar ainda não existe corte: toca dois exemplos */
    private fun provaSom() { provas.prepara(setOf(0, 8)); val v = (pr?.volSons ?: 50) / 100.0; provas.toca(0, v); window.decorView.postDelayed({ provas.toca(8, v) }, 520) }
    /** etapa 1: o que sai da fala e como a câmera se mexe */
    private fun etapaCortes() {
        val p = pr ?: return; val pa = novoPalco(); val conta = texto("", 13f, CLARO, true).apply { gravity = Gravity.CENTER; setPadding(d(12), 0, d(12), 0); background = vidro(false, 14) }; val corpo = coluna { setPadding(d(12), 0, d(12), d(16)) }
        fun soma() { conta.text = if (p.cru) "${tempo(p.duracao)}\noriginal" else "${tempo(p.duracao)}\n↓ ${tempo(pa.total())}" }
        fun monta() {
            corpo.removeAllViews(); val o = p.op; soma(); fun usa(n: Opcoes) { mexe { opcoes(n) }; salva() }
            fun barra(ic: Int, nome: String, v: Double, t: (Double) -> String, menos: String = "−", mais: String = "+", poe: (Double) -> Opcoes) = desliza(ic, nome, v, t, menos, mais) { x, f -> arrasta(f, true) { opcoes(poe(x)) }; if (f == 2) soma() }
            val rep = p.motor.cortes.count { it.motivo != Motivo.MANUAL && it.motivo != Motivo.VICIO }; val vic = p.motor.cortes.count { it.motivo == Motivo.VICIO }
            val rs = listOf(o.copy(respiro = .6, forca = -.5, mistura = .3, doModelo = false), o.copy(respiro = 0.0, forca = 0.0, mistura = 0.0, doModelo = false), o.copy(respiro = -.7, forca = .6, mistura = -.4, doModelo = true))
            corpo.addView(titulo("Ritmo do vídeo"), lp(TUDO, CABE, 0f, 2, 12, 0, 8)); corpo.addView(cartoes(listOf(Triple(20, "Calmo", "Respira mais, zoom leve"), Triple(21, "Equilibrado", "Serve para quase tudo"), Triple(22, "Dinâmico", "Cortes secos, mais energia")), rs.indexOf(o), 46) { usa(rs[it]) }, lp(TUDO, CABE))
            corpo.addView(titulo("O que tirar da fala"), lp(TUDO, CABE, 0f, 2, 20, 0, 8)); val a = ArrayList<View>()
            a += opcao(Tracos.SILENCIO, "Silêncios", "Pausas longas saem", o.silencios) { usa(p.op.copy(silencios = !p.op.silencios)) }
            val resp = if (!o.silencios) null else barra(Tracos.RESPIRO, "Respiro entre as falas", o.respiro, { if (it == 0.0) "natural" else if (it < 0) (if (it < -.6) "bem seco" else "mais seco") else if (it > .6) "bem solto" else "mais solto" }) { p.op.copy(respiro = it) }
            a += opcao(Tracos.REPETE, "Repetições", if (p.cru) "Fica só a melhor vez que tu falou" else if (rep == 0) "Nenhuma neste vídeo" else "$rep neste vídeo; fica a melhor", o.repeticoes) { usa(p.op.copy(repeticoes = !p.op.repeticoes)) }
            a += opcao(Tracos.VICIO, "Vícios", if (p.cru) "Né, hum, é, tipo…" else if (vic == 0) "Nenhum neste vídeo" else "$vic neste vídeo: né, hum, é…", o.vicios) { usa(p.op.copy(vicios = !p.op.vicios)) }
            corpo.addView(grupo(*a.toTypedArray()), lp(TUDO, CABE)); corpo.addView(titulo("Nos momentos de impacto"), lp(TUDO, CABE, 0f, 2, 20, 0, 8)); a.clear()
            a += opcao(Tracos.ZOOM, "Zoom", "Nas falas que pedem ênfase, perto de metade do vídeo", o.zoom > 0) { usa(p.op.copy(zoom = if (p.op.zoom > 0) 0 else 1)) }
            a += opcao(Tracos.SOM, "Efeitos sonoros", if (p.sons) "Nas transições e nas legendas de impacto" else "Desligado. Toque para ouvir como fica", p.sons) { mexe { sons = !sons }; salva(); if (p.sons) { if (p.cru) provaSom() else pa.mostraSom() } }
            if (p.sons) a += desliza(Tracos.VOLUME, "Volume dos efeitos", p.volSons / 50.0 - 1, { "%.0f%%".format((it + 1) * 50) }) { x, f -> arrasta(f, true) { volSons = Math.round((x + 1) * 50).toInt() } }
            corpo.addView(grupo(*a.toTypedArray()), lp(TUDO, CABE)); corpo.addView(maisOpcoes("cortes", "Mais opções", "Respiro, corte suave, J-cut, passagens e tipo de zoom") { monta() }, lp(TUDO, CABE, 0f, 0, 14)); if (!abertas("cortes")) return
            corpo.addView(titulo("Passagem entre os cortes"), lp(TUDO, CABE, 0f, 2, 20, 0, 8)); a.clear(); resp?.let { a += it }
            a += opcao(Tracos.SUAVE, "Corte suave", "Um trecho se dissolve no outro", o.suave) { usa(p.op.copy(suave = !p.op.suave)) }
            if (o.suave) a += barra(Tracos.SUAVE, "Duração", o.mistura, { "%.2f s".format(entre(it, .08, .20, .50)) }) { p.op.copy(mistura = it) }
            a += opcao(Tracos.JCUT, "J-cut", "A voz entra antes da imagem; aparece no vídeo exportado", o.jcut) { usa(p.op.copy(jcut = !p.op.jcut)) }
            if (o.jcut) a += barra(Tracos.JCUT, "Voz adiantada", o.adianta, { "%.2f s".format(entre(it, .05, .14, .35)) }) { p.op.copy(adianta = it) }
            a += opcao(Tracos.PASSAGEM, "Passagens do modelo", "Flash, luz e outras, de vez em quando", o.doModelo) { usa(p.op.copy(doModelo = !p.op.doModelo)) }
            corpo.addView(grupo(*a.toTypedArray()), lp(TUDO, CABE)); corpo.addView(titulo("Câmera"), lp(TUDO, CABE, 0f, 2, 20, 0, 8)); a.clear()
            if (o.zoom == 0) a += texto("Ligue o zoom ali em cima para escolher o tipo e a força.", 13.5f, FRACO).apply { setPadding(d(14), d(12), d(14), d(12)) }
            if (o.zoom > 0) { a += escolha(listOf("In e out", "Só in", "Só out"), o.zoom - 1) { usa(p.op.copy(zoom = it + 1)) }; a += barra(Tracos.ZOOM, "Força do zoom", o.forca, { "+%.0f%%".format((entre(it, 1.05, 1.15, 1.30) - 1) * 100) }) { p.op.copy(forca = it) } }
            corpo.addView(grupo(*a.toTypedArray()), lp(TUDO, CABE))
        }
        monta(); aoRefazer = { monta() }
        Discoteca.abre(applicationContext, p.video); mostra(coluna { addView(trilha(0)); addView(moldura(pa, false), lp(TUDO, 0, 3.05f)); addView(ScrollView(this@Main).apply { addView(corpo) }, lp(TUDO, 0, 6.5f)); addView(rodape(conta, "◆  Escolher o estilo") { abreEtapa(1) }) }) { sai() }
    }

    // ---------- etapa 3: legenda e texto em blocos ----------
    private lateinit var rola: ScrollView; private lateinit var lista: LinearLayout; private lateinit var painel: FrameLayout; private lateinit var barra: View
    private class Emenda(val a: Int, val b: Int, val antes: Int, val depois: Int)   // posição no texto; índice dos trechos dos dois lados
    private class Bloco(val r: IntRange, val caixa: LinearLayout, val hora: TextView, val tv: TextView) { val ini = IntArray(r.count()); val fim = IntArray(r.count()); val emendas = ArrayList<Emenda>() }
    private val blocos = ArrayList<Bloco>(); private var pd: List<Projeto.Pedaco> = emptyList(); private val marca = BackgroundColorSpan(0xFF6B3A10.toInt()); private val sel = BackgroundColorSpan(0xFF7A4312.toInt()); private var ultMarca = -1; private var ultBloco: Bloco? = null
    /** bloco com o teclado aberto */
    private class Edicao(val b: Bloco, val e: EditText, val ids: List<Int>, val antes: String, val corr: Map<Int, String?>) { var casa = IntArray(0); var mudou = false }
    private var editando: Edicao? = null

    @SuppressLint("ClickableViewAccessibility")
    private fun editor() { noMapa = -1; mapa = null
        val p = pr ?: return; editando = null; val pa = novoPalco();  val baixo = FrameLayout(this); val abas = linha { }; barra = abas
        lista = coluna { setPadding(d(10), d(4), d(10), d(20)) }
        for (r in p.blocos) {
            val h = texto("", 12f, FRACO); val tv = texto("", 17f).apply { setLineSpacing(d(5).toFloat(), 1f) }; val cx = linha(h, tv) { setGravity(Gravity.TOP); setPadding(d(12), d(11), d(10), d(11)); h.setPadding(0, d(4), 0, 0); h.layoutParams = lp(d(42), CABE); tv.layoutParams = lp(0, CABE, 1f) }
            val b = Bloco(r, cx, h, tv); blocos += b; var tx = 0f; var ty = 0f
            tv.setOnTouchListener { _, e -> if (e.actionMasked == MotionEvent.ACTION_DOWN || e.actionMasked == MotionEvent.ACTION_UP) { tx = e.x; ty = e.y }; false }
            tv.setOnClickListener { toque(b, tv.getOffsetForPosition(tx, ty)) }
            h.setOnClickListener { termina(); val i = r.firstOrNull { !p.fora(it) } ?: r.first; pa.vai(p.fala[i].ini + 0.02) }
            lista.addView(cx, lp(TUDO, CABE, 0f, 0, 0, 0, 7)); fundoBloco(b, false)
        }
        rola = ScrollView(this).apply { addView(lista) }
        val lado = ScrollView(this).apply { visibility = View.GONE; isVerticalScrollBarEnabled = false }; val cima = linha(moldura(pa, true), lado) { getChildAt(0).layoutParams = lp(0, TUDO, 1f); lado.layoutParams = lp(0, TUDO, 1.2f, 0, 4, 12) }
        fun aba() { termina(false); fechaPainel(); abas.removeAllViews(); if (p.cru && abaLegenda > 1) abaLegenda = 0; abas.addView(escolha(if (p.cru) listOf("Modelo", "Ajustes") else listOf("Modelo", "Ajustes", "Texto"), abaLegenda) { abaLegenda = it; aba() }, lp(TUDO, CABE)); baixo.removeAllViews(); pa.aoArrastar = null; aoRefazer = null
            mapa = null; when (abaLegenda) { 0 -> { val (v, ajusta) = galeria(pa); baixo.addView(v); aoRefazer = ajusta; if (!pa.tocando) pa.comLegenda() }; 1 -> { val (v, ajusta) = aparencia(pa, lado); baixo.addView(v); aoRefazer = ajusta; pa.pausa(); pa.comLegenda(true) }; else -> baixo.addView(rola) }; cima.layoutParams = lp(TUDO, 0, if (abaLegenda == 2) 4.6f else 4.5f); baixo.layoutParams = lp(TUDO, 0, if (abaLegenda == 2) 5.4f else 5.5f); pa.invalidate()
            baixo.addView(painel, FrameLayout.LayoutParams(TUDO, CABE, Gravity.BOTTOM)) }
        rodapeTela = rodape(null, "◆  Escolher o motion") { termina(); abreEtapa(2) }
        aba(); mostra(coluna { addView(trilha(1)); addView(cima); addView(abas); addView(baixo); addView(rodapeTela) }) { if (editando != null) termina() else if (painel.childCount > 0) fechaPainel() else abreEtapa(0) }
        pa.aoAndar = { acompanha(); mapa?.agora = pa.tempoPronto() }
        refaz()
    }
    private var abaLegenda = 0; private var rodapeTela: View? = null; private var rolou = 0; private var alvoCor = 0

    /** aba Aparência: estilo, os deslizantes do painel e as cores. A legenda também pode ser arrastada direto no vídeo. */
    private fun aparencia(pa: Palco, lateral: ScrollView): Pair<View, () -> Unit> {
        val p = pr!!; val sv = ScrollView(this); val col = coluna { setPadding(d(12), 0, d(12), d(20)) }; val barras = ArrayList<() -> Unit>()
        fun monta() { col.removeAllViews(); lateral.removeAllViews(); barras.clear(); lateral.visibility = View.GONE; mapa = null
            col.addView(grupo(opcao(Tracos.LEGENDA, "Legendas", if (p.legendaLigada) (if (p.misto) "Básica na fala comum, animada nos momentos fortes" else if (p.estilo.isEmpty()) "Do modelo ${p.mod.nome}" else Estilos.de(p.estilo).nome) else "O vídeo sai sem texto", p.legendaLigada) { mexe { legendaLigada = !legendaLigada }; salva() }), lp(TUDO, CABE)); if (!p.legendaLigada) return
            if (!p.misto) { val tira = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }; val ids = (if (p.modo == 0) Enfase.BASICOS else Enfase.ANIMADOS); val atual = p.estilo.ifEmpty { p.mod.legenda }
            tira.addView(linha { setGravity(Gravity.TOP); for (id in ids) { val e = Estilos.de(id); val on = id == atual; addView(coluna(Amostra(this@Main, e, p.visual.cor, "Muda tudo", 0xFF4A4E55.toInt(), 0xFF17181A.toInt(), 0.62f).apply { escolhido = on }, texto(e.nome, 12f, if (on) LARANJA2 else FRACO).apply { gravity = Gravity.CENTER; maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END; setPadding(0, d(4), 0, 0) }) { contentDescription = "Estilo ${e.nome}"; setOnClickListener { rolou = tira.scrollX; mexe { estilo = if (id == mod.legenda && mod.fortes.isEmpty()) "" else id }; salva(); palco?.let { if (!it.tocando) it.comLegenda() } } }, lp(d(112), CABE, 0f, 0, 0, 8)) } })
            tira.post { tira.scrollTo(rolou, 0) }; col.addView(titulo(if (p.modo == 0) "Legendas básicas" else "Legendas animadas", 19f), lp(TUDO, CABE, 0f, 2, 14, 0, 7)); col.addView(tira, lp(TUDO, CABE)) }
            col.addView(grupo(desliza(Tracos.TAMANHO, "Tamanho", p.tamanho, { pct(it, .5, 1.8) }, lista = barras, le = { p.tamanho }) { v, f -> arrasta(f) { tamanho = v } },
                desliza(Tracos.ALTURA, "Altura", p.altura, { if (it == 0.0) "padrão" else if (it < 0) "sobe %.0f".format(-it * 100) else "desce %.0f".format(it * 100) }, "↑", "↓", barras, { p.altura }) { v, f -> arrasta(f) { altura = v } },
                desliza(Tracos.LADO, "Lado", p.lado, { if (it == 0.0) "meio" else if (it < 0) "esq. %.0f".format(-it * 100) else "dir. %.0f".format(it * 100) }, "←", "→", barras, { p.lado }) { v, f -> arrasta(f) { lado = v } },
                desliza(Tracos.ESPACO, "Espaço", p.espaco, { if (it == 0.0) "normal" else "%+.0f".format(if (it < 0) it * 8 else it * 30) }, lista = barras, le = { p.espaco }) { v, f -> arrasta(f) { espaco = v } }), lp(TUDO, CABE, 0f, 0, 10))
            col.addView(titulo("Cores"), lp(TUDO, CABE, 0f, 2, 18, 0, 8)); val texto0 = alvoCor == 1; val caixa = coluna(escolha(listOf("Destaque", "Texto básico"), alvoCor) { alvoCor = it; criando = 0; monta() }); val v = p.visual
            if (texto0) seletorDeCor(caixa, Arte.CORES.drop(1), -1, if (p.livreTexto != 0) p.livreTexto else if (p.corTexto == 0) 0 else Arte.CORES[p.corTexto], 0, 90.0, false, { monta() }) { c, _, _, f -> if (f < 0) { mexe { corTexto = 0; livreTexto = c }; salva() } else arrasta(f) { corTexto = 0; livreTexto = c } }
            else seletorDeCor(caixa, Arte.CORES.drop(1), p.mod.cor, if (p.livre == 0 && p.cor == 0) 0 else v.cor, v.cor2 ?: 0, p.grau, true, { monta() }) { c, c2, g, f -> if (f < 0) { mexe { cor = 0; livre = c; livre2 = c2; grau = g }; salva() } else arrasta(f) { cor = 0; livre = c; livre2 = c2; grau = g } }
            col.addView(grupo(caixa), lp(TUDO, CABE)); if (p.misto) momentos(col, p)
            col.addView(texto("Dois toques na bolinha voltam ao padrão. A legenda também pode ser arrastada no vídeo.", 13f, FRACO), lp(TUDO, CABE, 0f, 4, 10, 4))
            if (p.tamanho != 0.0 || p.altura != 0.0 || p.lado != 0.0 || p.espaco != 0.0 || p.cor != 0 || p.corTexto != 0 || p.livre != 0 || p.livreTexto != 0 || p.grau != 90.0) col.addView(botao("Voltar tudo ao padrão") { mexe { tamanho = 0.0; altura = 0.0; lado = 0.0; espaco = 0.0; cor = 0; corTexto = 0; livre = 0; livre2 = 0; livreTexto = 0; grau = 90.0 }; salva() }, lp(TUDO, CABE, 0f, 0, 14))
        }
        monta(); var a0 = 0.0; var l0 = 0.0
        pa.aoArrastar = { dx, dy, f -> val pos = Estilos.de(p.estilo.ifEmpty { p.mod.legenda }).pos; if (f == 0) { a0 = if (p.altura < 0) pos + p.altura * (pos - .10) else pos + p.altura * (.93 - pos); l0 = p.lado }
            arrasta(f) { val y = a0 + dy; altura = (if (y < pos) (y - pos) / (pos - .10) else (y - pos) / (.93 - pos)).coerceIn(-1.0, 1.0); lado = (l0 + dx / .42).coerceIn(-1.0, 1.0); if (kotlin.math.abs(lado) < .06) lado = 0.0; if (kotlin.math.abs(altura) < .03) altura = 0.0 }; pa.linhaMeio = f == 1 && p.lado == 0.0; barras.forEach { it() } }
        sv.addView(col); return sv to { monta() }
    }
    private var ladoMisto = 0
    /** legenda básica na fala comum e animada nos momentos fortes: quanto, quando e com quais estilos */
    private var mapa: MapaLegendas? = null; private var noMapa = -1
    private fun mistura(col: LinearLayout, p: Projeto) { fun pl() = p.plano(p.pedacos().map { it.t })
            fun pc(v: Double) = Math.round((v + 1) * 50).toInt()
            val m = MapaLegendas(this); mapa = m; val nota = texto("", 13f, FRACO); val caixa = coluna { }
        fun poe() { val x = pl(); m.total = palco?.total() ?: 1.0; m.ini = DoubleArray(x.legs.size) { x.legs[it].ini }; m.fim = DoubleArray(x.legs.size) { x.legs[it].palavras.last().fim }; m.animada = x.animadas; nota.text = "${x.animadas.count { it }} de ${x.legs.size} legendas animadas, em laranja. Toque no mapa para ver ou trocar uma."; m.escolhida = noMapa; m.invalidate(); caixa.removeAllViews(); val k = noMapa; if (k !in x.legs.indices) return
            val o = x.legs[k].palavras.last().origem; val on = x.animadas[k]; caixa.addView(linha(texto("“${x.legs[k].palavras.joinToString(" ") { it.texto }}”", 15f, CLARO).apply { maxLines = 2 }, botao(if (on) "Deixar básica" else "Animar", BOTAO, LARANJA2) { mexe { anima(o, !on) }; salva() }.apply { textSize = 14f; minHeight = d(40) }) { setPadding(d(14), 0, d(10), d(10)); getChildAt(0).layoutParams = lp(0, CABE, 1f, 0, 0, 10) }) }
        val qs = listOf(18, 35, 60); col.addView(titulo("Quanto animar"), lp(TUDO, CABE, 0f, 2, 18, 0, 8)); col.addView(cartoes(listOf(Triple(10, "Pouco", "Só o mais forte"), Triple(11, "Equilibrado", "O que o app indica"), Triple(12, "Bastante", "Do começo ao fim")), qs.indexOf(p.quanto), 40) { noMapa = -1; mexe { quanto = qs[it] }; salva() }, lp(TUDO, CABE))
        if (p.cru) { col.addView(texto("O app acha os momentos fortes da tua fala e anima a legenda neles.", 13f, FRACO), lp(TUDO, CABE, 0f, 4, 7, 4, 4)); mapa = null; return }
        m.aoTocar = { k -> noMapa = k; val x = pl(); palco?.pausa(); palco?.vai(p.fala[x.legs[k].palavras.last().origem].fim - .05); poe() }; poe(); m.agora = palco?.tempoPronto() ?: 0.0
        col.addView(grupo(coluna(m, caixa)), lp(TUDO, CABE, 0f, 0, 10)); col.addView(nota, lp(TUDO, CABE, 0f, 4, 7, 4))
    }
    /** em que momentos animar e com quais estilos */
    private fun momentos(col: LinearLayout, p: Projeto) { fun pl() = p.plano(p.pedacos().map { it.t })
            fun pc(v: Double) = Math.round((v + 1) * 50).toInt()
        col.addView(grupo(desliza(Tracos.VARINHA, "Quanto do vídeo é animado", p.quanto / 50.0 - 1, { "${pc(it)}%" }, padrao = -.3) { v, f -> noMapa = -1; arrasta(f) { quanto = pc(v) } }), lp(TUDO, CABE, 0f, 0, 18))
        col.addView(titulo("Quando animar"), lp(TUDO, CABE, 0f, 2, 18, 0, 8)); val os = Enfase.ONDES; for (k in listOf(0..1, 2..4)) col.addView(linha { for (i in k) { val on = p.ondes shr i and 1 == 1; addView(botao(os[i], BOTAO, if (on) CLARO else FRACO) { val n = p.ondes xor (1 shl i); if (n == 0) avisa("Deixe pelo menos um momento ligado.") else { mexe { ondes = n }; salva() } }.apply { textSize = 13.5f; minHeight = d(42); setPadding(d(4), d(6), d(4), d(6)); if (on) background = vidro(true) }, lp(0, CABE, if (i == 4) 1.3f else 1f, if (i == k.first) 0 else 7)) } }, lp(TUDO, CABE, 0f, 0, 0, 0, 7))
        col.addView(titulo("Estilos"), lp(TUDO, CABE, 0f, 2, 14, 0, 8)); col.addView(grupo(escolha(listOf("Animadas · ${p.fortes.size}", "Básicas · ${p.basicas.size}"), ladoMisto) { ladoMisto = it; aoRefazer?.invoke() }), lp(TUDO, CABE)); col.addView(texto("Marque quantos quiser: o app vai revezando ao longo do vídeo.", 13f, FRACO), lp(TUDO, CABE, 0f, 4, 7, 4, 9))
        val ids = if (ladoMisto == 0) Enfase.ANIMADOS else Enfase.BASICOS; val tem = if (ladoMisto == 0) p.fortes else p.basicas; fun marca(l: List<String>) { mexe { if (ladoMisto == 0) fortes = l else basicas = l }; salva() }
        for (i in ids.indices step 3) col.addView(linha { setGravity(Gravity.TOP); for (z in i until i + 3) { val id = ids.getOrNull(z); if (id == null) addView(View(this@Main), lp(0, 1, 1f, if (z == i) 0 else 8)) else { val e = Estilos.de(id); val on = id in tem; addView(coluna(Amostra(this@Main, e, p.mod.cor, "Muda tudo", 0xFF4A4E55.toInt(), 0xFF17181A.toInt(), .70f).apply { escolhido = on }, texto((if (on) "✓ " else "") + e.nome, 12f, if (on) LARANJA2 else FRACO).apply { gravity = Gravity.CENTER; maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END; setPadding(0, d(4), 0, 0) }) { contentDescription = "Estilo ${e.nome}"; setOnClickListener { if (on && tem.size == 1) avisa("Deixe pelo menos um estilo marcado.") else { marca(if (on) tem - id else tem + id); if (!on) { val x = p.plano(p.pedacos().map { it.t }); val k = x.estilos.indexOfFirst { it.id == id }; if (k >= 0) { palco?.pausa(); palco?.vai(p.fala[x.legs[k].palavras.last().origem].fim - .05) } } } } }, lp(0, CABE, 1f, if (z == i) 0 else 8)) } } }, lp(TUDO, CABE, 0f, 0, 0, 0, 10))
        if (ladoMisto == 0) col.addView(linha(botao(if (tem.size == ids.size) "Só o primeiro" else "Marcar todos") { marca(if (tem.size == ids.size) tem.take(1) else ids) }) { getChildAt(0).layoutParams = lp(0, CABE, 1f) }, lp(TUDO, CABE)) }
    private fun sai() { termina(); salva(); inicio() }
    private fun fundoBloco(b: Bloco, on: Boolean) { b.caixa.background = GradientDrawable().apply { setColor(if (on) 0xFF2B231D.toInt() else PAINEL); setCornerRadius(14 * dp); setStroke(d(1), if (on) LARANJA else 0xFF35373B.toInt()) } }

    private fun refaz() {
        val p = pr ?: return; pd = p.pedacos(); palco?.mudou(); previa?.mudou(); botaoDesfaz?.visibility = if (desfazer.isEmpty()) View.GONE else View.VISIBLE; aoRefazer?.invoke(); if (blocos.isEmpty()) return
        ultMarca = -1; val fecha = HashMap<Int, Int>(); pd.forEachIndexed { i, x -> fecha[x.ultima] = i }; val mapa = Mapa(pd.map { it.t }); val fortes = HashSet<Int>(); if (p.misto && p.legendaLigada) p.plano(pd.map { it.t }).let { x -> x.legs.forEachIndexed { i, l -> if (x.animadas[i]) l.palavras.forEach { w -> if (w.destaque) fortes += w.origem } } }
        for (b in blocos) {
            val s = SpannableStringBuilder(); b.emendas.clear(); fun cor(a: Int, z: Int, c: Int) = s.setSpan(ForegroundColorSpan(c), a, z, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            fun emenda(antes: Int, depois: Int) { val a = s.length; s.append("\u2009✂\u2009"); b.emendas += Emenda(a, s.length, antes, depois); cor(a, s.length, LARANJA); s.append(' ') }
            if (b.r.first == 0 && pd.isNotEmpty()) emenda(-1, 0)
            for (i in b.r) { val k = i - b.r.first; val f = p.fora(i); val t = p.texto(i); b.ini[k] = s.length; s.append(t.ifBlank { "·" }); b.fim[k] = s.length
                if (f) { cor(b.ini[k], b.fim[k], 0xFFC46A62.toInt()); s.setSpan(StrikethroughSpan(), b.ini[k], b.fim[k], Spannable.SPAN_EXCLUSIVE_EXCLUSIVE) } else if (t.isBlank()) cor(b.ini[k], b.fim[k], FRACO) else if (i in fortes) cor(b.ini[k], b.fim[k], LARANJA2)
                s.append(' '); fecha[i]?.let { emenda(it, if (it < pd.lastIndex) it + 1 else -1) } }
            b.tv.setText(s, TextView.BufferType.SPANNABLE); val v = b.r.firstOrNull { !p.fora(it) }; b.hora.text = if (v == null) "cortado" else tempo(mapa.pronto(p.fala[v].ini))
        }
        palco?.aoAndar?.invoke()
    }
    private fun acompanha() {
        val p = pr ?: return; val t = palco?.posicao() ?: return; if (blocos.isEmpty()) return
        var a = 0; var z = p.fala.lastIndex; while (a < z) { val m = (a + z + 1) / 2; if (p.fala[m].ini <= t + 0.02) a = m else z = m - 1 }
        if (a == ultMarca) return; ultMarca = a; val b = blocos.firstOrNull { a in it.r } ?: return
        if (b !== ultBloco) { ultBloco?.let { fundoBloco(it, false); (it.tv.text as? Spannable)?.removeSpan(marca) }; ultBloco = b; fundoBloco(b, true)
            if (palco?.tocando == true && painel.childCount == 0 && editando == null) rola.smoothScrollTo(0, max(0, b.caixa.top - rola.height / 4)) }
        (b.tv.text as? Spannable)?.setSpan(marca, b.ini[a - b.r.first], b.fim[a - b.r.first], Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
    private fun mexe(faz: Projeto.() -> Unit) { val p = pr ?: return; val antes = p.estado(); p.faz(); if (p.estado() != antes) guardaDesfazer(antes); refaz() }
    private fun guardaDesfazer(e: String) { desfazer += e; botaoDesfaz?.visibility = View.VISIBLE; if (desfazer.size > 60) desfazer.removeAt(0) }
    private fun desfaz() { val p = pr ?: return; termina(); if (desfazer.isEmpty()) { avisa("Nada para desfazer."); return }; p.voltar(desfazer.removeAt(desfazer.size - 1)); fechaPainel(); refaz(); salva() }

    private fun toque(b: Bloco, o: Int) {
        val p = pr ?: return; termina()
        b.emendas.firstOrNull { o >= it.a && o <= it.b }?.let { ponta(it.antes, it.depois); return }
        val k = b.fim.indices.firstOrNull { o <= b.fim[it] } ?: b.fim.lastIndex; val i = b.r.first + k; palco?.pausa()
        if (p.fora(i)) cortada(b, i) else edita(b, i)
    }

    /** escreve direto no bloco: o cursor entra onde a pessoa tocou, o teclado sobe e a legenda muda no vídeo enquanto ela digita */
    private fun edita(b: Bloco, palavra: Int) {
        val p = pr ?: return; fechaPainel(false); val ids = p.visiveis(b.r).ifEmpty { listOf(palavra) }; val txt = ids.joinToString(" ") { p.texto(it) }
        var cur = 0; for (i in ids) { cur += p.texto(i).length; if (i >= palavra) break; cur++ }
        val e = EditText(this).apply { setText(txt); textSize = 17f; setTextColor(CLARO); setLineSpacing(d(5).toFloat(), 1f); setPadding(0, 0, 0, 0); background = null; isFocusableInTouchMode = true; setSelection(min(cur, txt.length)) }
        val ed = Edicao(b, e, ids, p.estado(), ids.associateWith { p.correcoes[it] }); editando = ed; ed.casa = p.casa(ids, txt.split(' '))
        b.caixa.removeView(b.tv); b.caixa.addView(e, lp(0, CABE, 1f)); fundoBloco(b, true); barra.visibility = View.GONE; rodapeTela?.visibility = View.GONE; palco?.semPlay = true
        e.addTextChangedListener(object : TextWatcher { override fun beforeTextChanged(s: CharSequence?, a: Int, c: Int, d: Int) {}; override fun onTextChanged(s: CharSequence?, a: Int, c: Int, d: Int) {}
            override fun afterTextChanged(s: Editable?) { if (editando !== ed) return; val t = s.toString(); if ('\n' in t) { e.post { termina() }; return }
                for ((i, v) in ed.corr) if (v == null) p.correcoes.remove(i) else p.correcoes[i] = v   // sempre a partir do texto de quando o teclado abriu
                ed.casa = p.escreve(ids, t); ed.mudou = true; palco?.mudou() } })
        palco?.vai(p.fala[palavra].ini + 0.02)
        val mistura = if (!p.misto || !p.legendaLigada) null else p.animada(palavra).let { on -> botao(if (on) "Deixar básica" else "Animar") { termina(false); mexe { anima(palavra, !on) }; salva(); palco?.vai(p.fala[palavra].ini + .02); avisa(if (on) "Essa legenda ficou básica." else "Essa legenda ficou animada.") } }
        abrePainel(linha(*listOfNotNull<View>(botao("Cortar palavra", BOTAO, VERMELHO) { cortaSelecao() }, mistura, botao("Ouvir") { palco?.toca(p.fala[ids.first()].ini, p.fala[ids.last()].fim) }, botao("Pronto", LARANJA) { termina() }).toTypedArray()) { for (i in 0 until childCount) { getChildAt(i).layoutParams = lp(0, CABE, if (i == 0) 1.4f else if (childCount == 4 && i == 1) 1.2f else 1f, if (i == 0) 0 else 6); (getChildAt(i) as TextView).textSize = if (childCount == 4) 13f else 14f; if (childCount == 4) getChildAt(i).setPadding(d(4), d(8), d(4), d(8)) } })
        e.requestFocus(); val abre = Runnable { (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showSoftInput(e, 0) }; e.post(abre); e.postDelayed(abre, 150)
        e.postDelayed({ if (editando === ed) rola.smoothScrollTo(0, max(0, b.caixa.top - d(8))) }, 350)
    }
    /** corta do vídeo a palavra do cursor, ou todas as selecionadas */
    private fun cortaSelecao() {
        val ed = editando ?: return; val t = ed.e.text.toString(); val a = min(ed.e.selectionStart, ed.e.selectionEnd).coerceIn(0, t.length); val z = max(ed.e.selectionStart, ed.e.selectionEnd).coerceIn(0, t.length)
        val alvo = ArrayList<Int>(); var n = 0; for (m in Regex("\\S+").findAll(t)) { val x = m.range.first; val y = m.range.last + 1; if (if (a == z) a in x..y else x < z && y > a) ed.casa.getOrNull(n)?.let { alvo += it }; n++ }
        if (alvo.isEmpty()) { avisa("Coloque o cursor na palavra que quer cortar."); return }
        val r = if (a == z) alvo.first()..alvo.first() else alvo.min()..alvo.max(); termina(false); mexe { cortar(r) }
    }
    private fun termina(oferece: Boolean = true) {
        val ed = editando ?: return; val p = pr ?: return; editando = null; (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(ed.e.windowToken, 0)
        ed.b.caixa.removeView(ed.e); ed.b.caixa.addView(ed.b.tv, lp(0, CABE, 1f)); fundoBloco(ed.b, ed.b === ultBloco); barra.visibility = View.VISIBLE; rodapeTela?.visibility = View.VISIBLE; palco?.semPlay = false; fechaPainel(false)
        if (!ed.mudou || p.estado() == ed.antes) { refaz(); return }
        guardaDesfazer(ed.antes); refaz(); salva()
        // uma palavra só mudou e ela aparece em outros lugares: oferece trocar em todos
        val mud = ed.ids.filter { (ed.corr[it] ?: p.fala[it].texto) != p.texto(it) }; val i = mud.singleOrNull() ?: return; val velho = normal(ed.corr[i] ?: p.fala[i].texto); val novo = p.texto(i).trim { it in ",.?!;:" }
        if (!oferece || velho.isEmpty() || novo.isBlank() || novo.contains(' ')) return
        val iguais = p.fala.indices.filter { it != i && normal(p.texto(it)) == velho }; if (iguais.isEmpty()) return
        abrePainel(coluna(texto("Trocar por \"$novo\" também ${if (iguais.size == 1) "na outra vez" else "nas outras ${iguais.size} vezes"}?", 15f)) { addView(linha(botao("Trocar", LARANJA) { mexe { for (k in iguais) correcoes[k] = novo + p.texto(k).takeLastWhile { it in ",.?!;:" } }; fechaPainel(); salva() }, botao("Só essa") { fechaPainel() }) { getChildAt(0).layoutParams = lp(0, CABE, 1f); getChildAt(1).layoutParams = lp(0, CABE, 1f, 8) }, lp(TUDO, CABE, 0f, 0, 10)) })
    }

    private fun abrePainel(v: View) { painel.removeAllViews(); painel.addView(coluna(v) { background = GradientDrawable().apply { setColor(PAINEL); setCornerRadii(floatArrayOf(18 * dp, 18 * dp, 18 * dp, 18 * dp, 0f, 0f, 0f, 0f)) }; setPadding(d(14), d(12), d(14), d(14)); isClickable = true }) }
    private fun fechaPainel(tira: Boolean = true) { painel.removeAllViews(); if (tira) for (b in blocos) (b.tv.text as? Spannable)?.removeSpan(sel) }
    private fun nomeMotivo(m: Motivo?) = when (m) { Motivo.VICIO -> "vício de fala"; Motivo.GAGUEJO -> "gaguejo"; Motivo.REPETIDA -> "frase repetida; ficou a melhor"; Motivo.RECOMECO -> "frase recomeçada"; Motivo.AVISO -> "aviso de erro"; Motivo.MANUAL -> "cortado por você"; null -> "" }

    /** palavra riscada: por que saiu, ouvir e trazer de volta */
    private fun cortada(b: Bloco, i: Int) {
        val p = pr ?: return; val c = p.motor.cortes.first { it.ativo && i in it.palavras }.palavras; (b.tv.text as? Spannable)?.setSpan(sel, b.ini[i - b.r.first], b.fim[i - b.r.first], Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        abrePainel(coluna(linha(texto(c.joinToString(" ") { p.fala[it].texto }, 18f, CLARO, true).apply { maxLines = 2; ellipsize = android.text.TextUtils.TruncateAt.END }, botao("Fechar", PAINEL, FRACO) { fechaPainel() }) { getChildAt(0).layoutParams = lp(0, CABE, 1f) }, texto("Cortado: ${nomeMotivo(p.motivo(i))}", 14f, FRACO)) {
            addView(linha(botao("Trazer de volta", LARANJA) { mexe { trazer(i) }; fechaPainel(); palco?.vai(p.fala[c.first].ini) }, botao("Ouvir") { ouveOriginal(p.fala[c.first].ini - 0.3, p.fala[c.last].fim + 0.3) }) { getChildAt(0).layoutParams = lp(0, CABE, 1f); getChildAt(1).layoutParams = lp(CABE, CABE, 0f, 8) }, lp(TUDO, CABE, 0f, 0, 10)) })
    }
    private fun ouveOriginal(de: Double, ate: Double) { val pa = palco ?: return; val antes = pa.tr; pa.tr = listOf(Trecho(max(0.0, de), min(pr!!.duracao, ate) + 0.2)); pa.toca(max(0.0, de), ate); val fim = object : Runnable { override fun run() { if (pa.tocando) pa.postDelayed(this, 80) else if (pa.tr.size == 1) pa.tr = antes } }; pa.postDelayed(fim, 200) }

    /** painel da emenda: arrasta onde um trecho termina e onde o próximo começa */
    private fun ponta(antes: Int, depois: Int) {
        val p = pr ?: return; palco?.pausa(); if (antes < 0) palco?.vai(pd[0].t.ini)
        val o = Onda(this, p.vol, p.fala); val estado0 = p.estado(); var guardou = false
        val ua = pd.getOrNull(antes)?.ultima ?: -1; val pb = pd.getOrNull(depois)?.primeira ?: -1; val meioA = if (ua >= 0) (p.fala[ua].ini + p.fala[ua].fim) / 2 else 0.0; val meioB = if (pb >= 0) (p.fala[pb].ini + p.fala[pb].fim) / 2 else p.duracao
        var fim = pd.getOrNull(antes)?.t?.fim; var ini = pd.getOrNull(depois)?.t?.ini; o.fim = fim; o.ini = ini; o.post { o.centra() }
        fun poe(lado: Int, s: Double) {
            if (!guardou) { guardou = true; guardaDesfazer(estado0) }
            if (lado == 0) { val f0 = fim ?: return; val n = s.coerceIn(meioA + 0.02, max(meioA + 0.02, (ini ?: p.duracao) - 0.04)); p.pontaFim[ua] = (p.pontaFim[ua] ?: 0.0) + n - f0; fim = n; o.fim = n }
            else { val i0 = ini ?: return; val n = s.coerceIn(min(meioB - 0.02, (fim ?: 0.0) + 0.04), meioB - 0.02); p.pontaIni[pb] = (p.pontaIni[pb] ?: 0.0) + n - i0; ini = n; o.ini = n }
            o.invalidate()
        }
        fun ouve() { val a = fim; val b = ini; if (a != null) palco?.toca(max(pd[antes].t.ini, a - 1.2), if (b != null) b + 1.2 else p.duracao) else if (b != null) palco?.toca(b, b + 1.6) }
        o.aoArrastar = { l, s, soltou -> poe(l, s); if (soltou) { refaz(); o.centra(); ouve() } }
        fun passo(l: Int, x: Double) = botao(if (x < 0) "‹" else "›") { val at = (if (l == 0) fim else ini); if (at != null) { poe(l, at + x); refaz(); o.centra(); ouve() } }
        val titulo = if (antes < 0) "Começo do vídeo" else if (depois < 0) "Fim do vídeo" else "Emenda"
        abrePainel(coluna(linha(texto(titulo, 18f, CLARO, true), botao("Ouvir") { ouve() }, botao("Fechar", PAINEL, FRACO) { fechaPainel() }) { getChildAt(0).layoutParams = lp(0, CABE, 1f) },
            texto("Arraste a barra laranja até a voz aparecer inteira.", 13f, FRACO)) {
            addView(o, lp(TUDO, d(112), 0f, 0, 8, 0, 8))
            addView(linha { if (fim != null) { addView(passo(0, -0.05)); addView(texto("termina", 13f, FRACO).apply { gravity = Gravity.CENTER }, lp(0, CABE, 1f)); addView(passo(0, 0.05)) }
                if (ini != null) { addView(passo(1, -0.05), lp(CABE, CABE, 0f, 12)); addView(texto("começa", 13f, FRACO).apply { gravity = Gravity.CENTER }, lp(0, CABE, 1f)); addView(passo(1, 0.05)) } }) })
    }

    // ---------- modelos ----------
    private var filtro = 0
    private fun galeria(pa: Palco): Pair<View, () -> Unit> { val p = pr!!; val topo = coluna { }; var feito = -1
        fun poeTopo() { topo.removeAllViews(); mapa = null; topo.addView(cartoes(listOf(Triple(0, "Só básica", "Sempre discreta"), Triple(2, "Só animada", "Sempre forte"), Triple(1, "Mistura", "As duas juntas")), p.modo, 76) { k -> if (k != p.modo) { noMapa = -1; mexe { poeModo(k); legendaLigada = true }; salva() } }, lp(TUDO, CABE, 0f, 0, 2)); if (p.modo == 2) mistura(topo, p) }
         val prefs = getSharedPreferences("aj", 0); fun favs() = (prefs.getString("favoritos", "") ?: "").split(' ').filter { it.isNotEmpty() }
        val nome = texto("", 15f, CLARO, true); val desc = texto("", 13f, FRACO).apply { maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END }; val estrela = Redondo(this, Tracos.ESTRELA, "Favorito"); val gal = coluna { }; val chips = linha { setPadding(0, d(4), 0, d(8)) }; val vistos = ArrayList<Triple<Modelo, Amostra, TextView>>(); val rola2 = ScrollView(this)
        fun marca() { nome.text = p.mod.nome; desc.text = p.mod.desc; estrela.ligado = p.modelo in favs(); for ((m, a, t) in vistos) { a.escolhido = m.id == p.modelo; a.invalidate(); t.setTextColor(if (a.escolhido) LARANJA2 else CLARO) } }
        fun monta() { feito = p.modo; gal.removeAllViews(); vistos.clear(); chips.removeAllViews(); val nomes = listOf("Todos", "★ Favoritos") + Modelos.grupos
            nomes.forEachIndexed { i, t -> chips.addView(botao(t, BOTAO, if (i == filtro) CLARO else FRACO) { filtro = i; monta() }.apply { textSize = 14f; minHeight = d(40); setPadding(d(14), d(6), d(14), d(6)); if (i == filtro) background = vidro(true) }, lp(CABE, CABE, 0f, if (i == 0) 0 else 7)) }
            val ms = when (filtro) { 0 -> Modelos.todos; 1 -> favs().mapNotNull { f -> Modelos.todos.firstOrNull { it.id == f } }; else -> Modelos.todos.filter { it.grupo == Modelos.grupos[filtro - 2] } }
            if (ms.isEmpty()) gal.addView(texto("Toque na estrela de um modelo para guardar aqui.", 15f, FRACO).apply { gravity = Gravity.CENTER; setPadding(0, d(28), 0, 0) })
            for (i in ms.indices step 3) gal.addView(linha { setGravity(Gravity.TOP); for (q in 0 until 3) { val m = ms.getOrNull(i + q); val esp = if (q == 0) 0 else 8
                if (m == null) addView(View(this@Main), lp(0, 1, 1f, esp)) else { val a = Amostra(this@Main, Estilos.de((if (p.modo == 2) "" else p.estiloNoModo(m, p.modo)).ifEmpty { m.legenda }), m.cor, m.frase, m.f1, m.f2, 1.1f); val t = texto(m.nome, 13f).apply { gravity = Gravity.CENTER; maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END }; vistos += Triple(m, a, t)
                    addView(coluna(a, t) { t.layoutParams = lp(TUDO, CABE, 0f, 0, 4, 0, 8); setOnClickListener { if (m.id != p.modelo) { noMapa = -1; mexe { usaNoModo(m.id); cor = 0; corTexto = 0; livre = 0; livre2 = 0; livreTexto = 0 } }; salva(); marca(); pa.pausa(); pa.toca(pa.tr.firstOrNull()?.ini ?: 0.0) } }, lp(0, CABE, 1f, esp)) } } }, lp(TUDO, CABE)); marca() }
        estrela.setOnClickListener { val f = favs(); prefs.edit().putString("favoritos", (if (p.modelo in f) f - p.modelo else f + p.modelo).joinToString(" ")).apply(); if (filtro == 1) monta() else marca() }
        poeTopo(); monta(); val col = coluna { setPadding(d(12), 0, d(12), d(18)); addView(topo); addView(linha(coluna(titulo("Modelos", 19f), nome, desc), estrela) { getChildAt(0).layoutParams = lp(0, CABE, 1f, 0, 0, 8) }, lp(TUDO, CABE, 0f, 2, 18)); addView(HorizontalScrollView(this@Main).apply { isHorizontalScrollBarEnabled = false; addView(chips) }); addView(gal) }; rola2.addView(col)
        return rola2 to { poeTopo(); if (feito != p.modo) monta() else marca() }
    }

    // ---------- cores: lisas, degradês e cor livre ----------
    private var criando = 0; private var ponta = 0; fun fechaCor() { criando = 0 }
    /** c1 = 0 é a cor do estilo; c2 = 0 é cor lisa. fase: -1 escolha pronta, 0 começou a arrastar, 1 arrastando, 2 soltou */
    fun seletorDeCor(c: LinearLayout, lisas: List<Int>, doEstilo: Int?, c1: Int, c2: Int, ang: Double, degrade: Boolean, refaz: () -> Unit, poe: (Int, Int, Double, Int) -> Unit) {
        fun rotulo(t: String) = c.addView(texto(t, 14f, FRACO).apply { setPadding(d(14), d(8), d(13), 0) })
            fun fileira(v: List<View>) = c.addView(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(linha { setPadding(d(6), 0, d(6), d(4)); v.forEach { addView(it) } }) })
        fun bola(a: Int, b: Int?, on: Boolean, nome: String, faz: () -> Unit) = Tinta(this, a, b, on).apply { contentDescription = nome; setOnClickListener { criando = 0; faz() } }
            val pronto = c1 in lisas || c1 == 0; val g = Arte.DEGRADES.firstOrNull { it.second.first == c1 && it.second.second == c2 }
        rotulo("Cores lisas"); fileira(listOfNotNull(doEstilo?.let { bola(it, null, c1 == 0, "Do estilo") { poe(0, 0, ang, -1) } }) + lisas.mapIndexed { i, k -> bola(k, null, c1 == k && c2 == 0, "Cor ${i + 1}") { poe(k, 0, ang, -1) } } + Arcoiris(this, false, c2 == 0 && !pronto || criando == 1).apply { contentDescription = "Criar uma cor"; setOnClickListener { criando = if (criando == 1) 0 else 1; if (criando == 1 && c2 != 0) poe(c1, 0, ang, -1) else refaz() } })
        if (criando == 1) c.addView(Paleta(this, if (c1 != 0) c1 else doEstilo ?: -1) { k, f -> poe(k, 0, ang, f); if (f == 2) refaz() }, lp(TUDO, CABE, 0f, 4, 2, 4, 6)); if (!degrade) return
        rotulo("Degradês"); fileira(Arte.DEGRADES.map { (n, q) -> bola(q.first, q.second, n == g?.first, "Degradê $n") { poe(q.first, q.second, ang, -1) } } + Arcoiris(this, true, c2 != 0 && g == null || criando == 2).apply { contentDescription = "Criar um degradê"; setOnClickListener { criando = if (criando == 2) 0 else 2; ponta = 0; if (criando == 2 && c2 == 0) poe(if (c1 != 0) c1 else 0xFFFFC400.toInt(), 0xFFFF3D77.toInt(), ang, -1) else refaz() } })
        if (criando == 2 && c2 != 0) { c.addView(linha { for (i in 0..1) { val k = if (i == 0) c1 else c2; addView(linha(Tinta(this@Main, k, null, ponta == i), texto(if (i == 0) "Começo" else "Fim", 14f, if (ponta == i) CLARO else FRACO, true)) { setGravity(Gravity.CENTER); background = vidro(ponta == i); contentDescription = if (i == 0) "Cor do começo" else "Cor do fim"; setOnClickListener { ponta = i; refaz() } }, lp(0, d(48), 1f, if (i == 0) 0 else 8)) }; addView(Redondo(this@Main, Tracos.TROCAR, "Inverter as cores").apply { setOnClickListener { poe(c2, c1, ang, -1) } }, lp(CABE, CABE, 0f, 4)) }, lp(TUDO, CABE, 0f, 10, 6, 6, 4)); c.addView(Paleta(this, if (ponta == 0) c1 else c2) { k, f -> if (ponta == 0) poe(k, c2, ang, f) else poe(c1, k, ang, f); if (f == 2) refaz() }, lp(TUDO, CABE, 0f, 4, 2, 4, 2)) }
        if (c2 != 0) { rotulo("Direção do degradê"); val ds = listOf(90.0 to "Vertical", 0.0 to "Lateral", 45.0 to "Diagonal para baixo", -45.0 to "Diagonal para cima"); c.addView(linha { ds.forEachIndexed { i, (a, n) -> addView(Rampa(this@Main, c1, c2, a, kotlin.math.abs(ang - a) < 1).apply { contentDescription = n; setOnClickListener { poe(c1, c2, a, -1) } }, lp(0, CABE, 1f, if (i == 0) 0 else 8)) } }, lp(TUDO, CABE, 0f, 10, 6, 10, 2)); c.addView(desliza(Tracos.TROCAR, "Ângulo", ang / 180, { "%.0f°".format(it * 180) }, padrao = .5) { v, f -> poe(c1, c2, Math.round(v * 180).toDouble(), f); if (f == 2) refaz() }) } }

    // ---------- opções de exportar, as mesmas nos três modos ----------
    fun opcoesDeSaida(c: LinearLayout, s: Saida, w: Int, h: Int, total: Double, fpsV: Int, original: Int, lenta: Boolean, refaz: () -> Unit) { val ls = listOf(540, 720, 1080, 1440, 2160); val qs = listOf(24, 25, 30, 50, 60); if (s.fps == 0) s.fps = if (fpsV > 55) 60 else if (fpsV > 45) 50 else if (fpsV == 24 || fpsV == 25) fpsV else 30; val k = s.lado.toDouble() / min(w, h); val x = Math.round(w * k / 2).toInt() * 2; val y = Math.round(h * k / 2).toInt() * 2; val auto = Gravador.taxaBoa(x, y, s.fps, s.compat); val br = if (s.taxa == 0) auto else s.taxa
        fun rotulo(t: String) = c.addView(texto(t, 14f, FRACO).apply { setPadding(d(13), d(9), d(13), d(2)) })
            fun nota(t: String) = c.addView(texto(t, 13f, FRACO), lp(TUDO, CABE, 0f, 4, 10, 4))
        fun fichas(nomes: List<String>, atual: Int, topo: Int = 0, faz: (Int) -> Unit) = c.addView(linha { nomes.forEachIndexed { i, n -> addView(botao(n, BOTAO, if (i == atual) CLARO else FRACO) { faz(i); refaz() }.apply { contentDescription = n; textSize = 13.5f; minHeight = d(42); setPadding(d(4), d(6), d(4), d(6)); if (i == atual) background = vidro(true) }, lp(0, CABE, 1f, if (i == 0) 0 else 7)) } }, lp(TUDO, CABE, 0f, 0, topo))
        val fl = if (fpsV > 55) 60 else if (fpsV > 45) 50 else if (fpsV == 24 || fpsV == 25) fpsV else 30; fun cabe4(l: Int): Boolean { val e = l.toDouble() / min(w, h); return Gravador.aceita(Math.round(w * e / 2).toInt() * 2, Math.round(h * e / 2).toInt() * 2, false) }; val lm = if (cabe4(2160)) 2160 else 1440; val prontos = listOf(Triple(1080, fl, true), Triple(lm, fl, false), Triple(720, min(fl, 30), true))
        c.addView(cartoes(listOf(Triple(30 + Tracos.GUIA, "Redes sociais", "1080p · ${prontos[0].second} FPS"), Triple(30 + Tracos.ESTRELA, "Máxima", "${if (lm == 2160) "4K" else "2K"} · $fl FPS"), Triple(30 + Tracos.ENVIA, "Leve", "${prontos[2].first}p, para mandar")), if (s.taxa == 0 && !s.mov && !s.lisa) prontos.indexOf(Triple(s.lado, s.fps, s.compat)) else -1, 42) { i -> val (l, q, h4) = prontos[i]; s.lado = l; s.fps = q; s.compat = h4; s.mov = false; s.lisa = false; s.taxa = 0; refaz() }, lp(TUDO, CABE, 0f, 0, 4))
        val mb = (br + .256) * total / 8; val fim = "$x x $y · ${s.fps} FPS · ${if (s.mov) "MOV" else "MP4"} · ${tempo(total)} · perto de ${if (mb >= 1000) "%.1f GB".format(mb / 1000) else "%.0f MB".format(max(1.0, mb))}" + (if (Gravador.aceita(x, y, s.compat)) "" else "\nO gravador do teu celular não aceita esse tamanho: vai sair no maior que ele conseguir.") + (if (s.lado > original && original > 0) "\nTeu vídeo original tem ${original}p: acima disso o arquivo cresce, mas não ganha detalhe." else ""); nota(fim)
        c.addView(maisOpcoes("saida", "Mais opções", "Resolução até 4K, 24 a 60 FPS, FPS suave, MP4 ou MOV, H.265 e taxa de bits", lenta) { refaz() }, lp(TUDO, CABE, 0f, 0, 12)); if (!abertas("saida", lenta)) return
        rotulo("Resolução"); fichas(listOf("540p", "720p", "1080p", "2K", "4K"), ls.indexOf(s.lado)) { s.lado = ls[it] }; rotulo("Quadros por segundo"); fichas(qs.map { "$it" }, qs.indexOf(s.fps)) { s.fps = qs[it] }
        c.addView(grupo(opcao(Tracos.DESLIZAR, "FPS suave", if (s.lisa) "Calcula os quadros que faltam para chegar em ${s.fps}. Demora bem mais" else "Cria quadros novos entre os do teu vídeo, para o movimento ficar liso", s.lisa) { s.lisa = !s.lisa; if (s.lisa && s.fps <= fpsV * 1.08) s.fps = 60; refaz() }), lp(TUDO, CABE, 0f, 0, 10))
        if (s.lisa && s.fps <= fpsV * 1.08) nota("Teu vídeo já tem $fpsV quadros. Para o FPS suave fazer diferença, escolha um número maior" + (if (lenta) " ou use em câmera lenta." else "."))
        rotulo("Arquivo"); fichas(listOf("MP4", "MOV"), if (s.mov) 1 else 0) { s.mov = it == 1 }; fichas(listOf("H.265 (menor)", "H.264 (abre em tudo)"), if (s.compat) 1 else 0, 7) { s.compat = it == 1 }
        fun n(v: Double) = Math.round((v + 1) * 50).toInt()
            c.addView(grupo(desliza(Tracos.VOLUME, "Taxa de bits", s.taxa / 50.0 - 1, { v -> n(v).let { if (it == 0) "automática · $auto Mb/s" else "$it Mb/s" } }, padrao = -1.0) { v, z -> s.taxa = n(v); if (z == 2) refaz() }), lp(TUDO, CABE, 0f, 0, 10)) }

    // ---------- assistir antes de exportar ----------
    private val saidaAuto = Saida(); private var meioAuto: Meio? = null
    /** as etapas de cor, música e exportar precisam das medidas do vídeo; elas são lidas uma vez só */
    private var aqui = 0
    private fun comMeio(faz: (Meio) -> Unit) { val p = pr ?: return; val m = meioAuto; if (m != null && m.fonte == p.video) { faz(m); return }; val vez = ++aqui; val c = applicationContext; fundo({ Traz.video(c, Uri.parse(p.video)) }) { x -> meioAuto = x; saidaAuto.fps = 0; if (vez == aqui && pr === p) faz(x) } }
    private fun novaPrevia(m: Meio): Previa { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); Tarefa.escuta = null; fechaPrevias(); painel = FrameLayout(this); aoRefazer = null; blocos.clear(); ultBloco = null; return Previa(this, pr!!, m) { trocaDe(it) }.also { v -> previa = v; val p = pr!!; v.canto = p.legendaLigada && Estilos.de(p.estilo.ifEmpty { p.mod.legenda }).pos > .36 && Estilos.de(p.estilo.ifEmpty { p.mod.legenda }).pos < .64 } }

    // ---------- etapa 3: motion graphics ----------
    private var abaMotion = 0; private var qualMotion = -1; private var oficina: OficinaMotion? = null
    private fun motion() = comMeio { m -> val p = pr!!; if (!p.motionVisto) { p.motionVisto = true; if (p.motion.isEmpty()) { p.motionQuanto = 2; p.motion += Motion.sugere(p, 2) }; salva() }; val pv = novaPrevia(m); pv.canto = true; val abas = linha { }; val col = coluna { setPadding(d(12), 0, d(12), d(18)) }; val sc = ScrollView(this).apply { addView(col) }; val prop = (m.h.toFloat() / m.w).coerceIn(.56f, 1.78f)
        val ens = if (p.cru) Ensaio(this, Cartela(0, 0).also { it.cima = "Tua frase"; it.forte = "Forte"; it.baixo = "aparece aqui" }, prop) else null; fun marcadas() = Cena(p).postas
            fun escolhida() = p.motion.firstOrNull { it.id == qualMotion }
            fun ver(c: Cartela?, toca: Boolean) { ens?.look = p.motionLook; val x = marcadas().firstOrNull { it.c === c } ?: return; if (toca) pv.toca(max(0.0, x.ini - .35)) else { pv.pausa(); pv.vai(x.ini + min(x.dur * .62, x.forteEm + 1.0).coerceAtMost(x.dur - .5)) } }
        if (escolhida() == null) qualMotion = p.motion.firstOrNull()?.id ?: -1; fun olhar() = escolhida()?.takeIf { it.proprio }?.look ?: p.motionLook
            var antesDeEscrever = ""; var escreveu = false
        lateinit var monta: () -> Unit; val of = OficinaMotion(this, { ver, faz -> mexe { faz() }; salva(); ver(escolhida() ?: p.motion.firstOrNull(), ver) }, { f, faz -> arrasta(f) { faz() }; ens?.look = p.motionLook.copia() }, { monta() }); oficina = of
        fun quantas() { col.addView(titulo("Quanto motion"), lp(TUDO, CABE, 0f, 2, 6, 0, 8)); col.addView(cartoes(listOf(Triple(13, "Nenhum", "Só o vídeo"), Triple(10, "Pouco", "Só o mais forte"), Triple(11, "Médio", "De vez em quando"), Triple(12, "Bastante", "O vídeo todo")), p.motionQuanto, 40) { k -> mexe { motionQuanto = k }; salva(); monta() }, lp(TUDO, CABE)); col.addView(texto("Quando montar, o app escolhe os momentos fortes da tua fala e escreve neles o que tu disse, com fundo e transição. Em Modelo e Ajustes tu escolhe a cara deles.", 13.5f, FRACO).apply { setLineSpacing(0f, 1.12f) }, lp(TUDO, CABE, 0f, 4, 12, 4, 0)); if (p.motionQuanto > 0) col.addView(grupo(opcao(Tracos.LEGENDA, "Tirar a legenda durante o motion", "A cartela já mostra o que é dito", p.motionSemLegenda) { mexe { motionSemLegenda = !motionSemLegenda }; salva(); monta() }), lp(TUDO, CABE, 0f, 0, 14)) }
        fun cartelas() { val ps = marcadas(); antesDeEscrever = p.estado(); escreveu = false; col.addView(cartoes(listOf(Triple(13, "Nenhum", ""), Triple(10, "Pouco", ""), Triple(11, "Médio", ""), Triple(12, "Bastante", "")), p.motionQuanto, 30) { k -> mexe { motionQuanto = k; motion.clear(); motion += Motion.sugere(this, k) }; salva(); qualMotion = p.motion.firstOrNull()?.id ?: -1; monta(); ver(escolhida(), true) }, lp(TUDO, CABE, 0f, 0, 2))
            val h = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }; h.addView(linha { setGravity(Gravity.TOP); for (c in p.motion.sortedBy { it.de }) { val x = ps.firstOrNull { it.c === c }; val on = c.id == qualMotion; addView(coluna(Cartaz(this@Main, c, if (c.proprio) c.look else p.motionLook, prop.coerceAtMost(1.5f), on, !c.ligada), texto(if (!c.ligada) "desligada" else if (x == null) "cortada" else tempo(x.ini), 12f, if (on) LARANJA2 else FRACO).apply { gravity = Gravity.CENTER; setPadding(0, d(4), 0, 0) }) { contentDescription = "Cartela ${c.forte}"; setOnClickListener { rolou = h.scrollX; qualMotion = c.id; monta(); ver(c, false) } }, lp(d(78), CABE, 0f, 0, 0, 8)) }
                addView(coluna(linha(Icone(this@Main, Tracos.MAIS, LARANJA2)) { setGravity(Gravity.CENTER); minimumHeight = (d(78) * prop.coerceAtMost(1.5f)).toInt(); background = vidro(false, 11) }, texto("Criar aqui", 12f, FRACO).apply { gravity = Gravity.CENTER; setPadding(0, d(4), 0, 0) }) { contentDescription = "Criar cartela"; setOnClickListener { val n = Motion.em(p, pv.agora(), (p.motion.maxOfOrNull { it.id } ?: 0) + 1); if (n == null) avisa("Não achei fala nesse ponto.") else if (p.motion.any { it.ligada && it.de <= n.ate && n.de <= it.ate }) avisa("Já tem uma cartela nesse ponto. Ande com o vídeo para outro momento.") else { mexe { motion += n }; salva(); qualMotion = n.id; monta(); ver(n, false) } } }, lp(d(78), CABE)) }); h.post { h.scrollTo(rolou, 0) }; col.addView(h, lp(TUDO, CABE, 0f, 0, 14))
            col.addView(texto(if (p.motion.isEmpty()) "Sem motion neste vídeo. Escolha uma quantidade ou ande com o vídeo e toque em Criar aqui." else "O app escolheu os momentos fortes da fala. Toque numa cartela para mudar.", 13f, FRACO), lp(TUDO, CABE, 0f, 4, 8, 4))
            val c = escolhida(); if (c != null) { of.escrita(col, c) { if (!escreveu) { escreveu = true; guardaDesfazer(antesDeEscrever) }; pv.mudou(); salva() }
                col.addView(grupo(desliza(Tracos.RESPIRO, "Tempo na tela", (c.extra / 2).coerceIn(-1.0, 1.0), { v -> if (abs1(v) < .03) "automático" else "%+.1f s".format(v * 2) }) { v, f -> arrasta(f) { c.extra = v * 2 } }, opcao(Tracos.GUIA, "Mostrar esta cartela", if (c.ligada) "Aparece no vídeo" else "Guardada, sem aparecer", c.ligada) { mexe { c.ligada = !c.ligada }; salva(); monta() }), lp(TUDO, CABE, 0f, 0, 14))
                col.addView(linha(botao("Assistir") { ver(c, true) }, botao("Apagar", BOTAO, 0xFFFF7A6B.toInt()) { mexe { motion.remove(c) }; salva(); qualMotion = p.motion.firstOrNull()?.id ?: -1; monta() }) { for (i in 0..1) getChildAt(i).layoutParams = lp(0, CABE, 1f, if (i == 0) 0 else 8) }, lp(TUDO, CABE, 0f, 0, 10)) }
            if (p.motion.isNotEmpty()) col.addView(grupo(opcao(Tracos.LEGENDA, "Tirar a legenda durante o motion", "A cartela já mostra o que é dito", p.motionSemLegenda) { mexe { motionSemLegenda = !motionSemLegenda }; salva(); monta() }), lp(TUDO, CABE, 0f, 0, 14)) }
        fun soEsta() { val c = escolhida() ?: return; col.addView(grupo(opcao(Tracos.VARINHA, "Mudar só esta cartela", if (c.proprio) "\"${c.forte}\" tem um estilo só dela" else "Agora muda todas juntas, para o vídeo ficar harmônico", c.proprio) { mexe { if (c.proprio) c.proprio = false else { c.look = motionLook.copia(); c.proprio = true } }; salva(); monta() }), lp(TUDO, CABE)) }
        val modelo = Cartela(0, 0).also { it.forte = "Impacto"; it.cima = "Palavra de" }
        monta = { val y = sc.scrollY; col.removeAllViews(); abas.removeAllViews(); abas.addView(escolha(listOf(if (p.cru) "Quantidade" else "Cartelas", "Modelo", "Ajustes"), abaMotion) { abaMotion = it; sc.scrollTo(0, 0); monta() }, lp(TUDO, CABE)); ens?.look = p.motionLook.copia(); when (abaMotion) { 0 -> if (p.cru) quantas() else cartelas(); 1 -> { soEsta(); of.modelos(col, escolhida() ?: modelo, olhar(), 1.35f) { l -> mexe { val c = escolhida(); if (c != null && c.proprio) c.look = l else motionLook = l }; salva(); monta(); ver(escolhida(), true) } }; else -> { soEsta(); of.ajustes(col, olhar()) } }; sc.post { sc.scrollTo(0, y) } }
        rolou = 0; monta(); aoRefazer = { monta() }
        mostra(coluna { addView(trilha(2)); addView(moldura(ens ?: pv, false), lp(TUDO, 0, 4.4f)); addView(abas); addView(sc, lp(TUDO, 0, 5.6f)); addView(rodape(null, "◆  Escolher a cor") { termina(); abreEtapa(3) }.also { rodapeTela = it }) }) { abreEtapa(1) }; val c = escolhida(); if (c != null) ver(c, false) else pv.vai(0.0) }
    private fun abs1(x: Double) = kotlin.math.abs(x)

    // ---------- etapa 4: a cor do vídeo ----------
    private var abaLut = 0; private val tinturas = HashMap<String, android.graphics.Bitmap>(); private var abaCor = 0
    private fun corDoVideo() = comMeio { m -> val p = pr!!; val pv = novaPrevia(m); val col = coluna { setPadding(d(12), 0, d(12), d(18)) }; val sc = ScrollView(this).apply { addView(col) }; if (p.lut > 0) abaLut = Cor.ABAS.indexOf(Cor.aba(Cor.FILTROS[p.lut])).coerceAtLeast(0)
        val compara = Redondo(this, Redondo.LUT, "Segure para comparar com o original", true).apply { ligado = p.corMexida; aoSegurar = { on -> pv.original(on) }; setOnClickListener { avisa("Segure para ver sem a cor.") } }; var foto: android.graphics.Bitmap? = null; val base = Peca(0, Tipo.VIDEO).also { it.fonte = p.video }; val vai = rodape(null, "") { abreEtapa(4) }; rodapeTela = vai; val hora = min(m.dur * .35, max(0.0, m.dur - .5)); val vistos = ArrayList<Pair<Int, Cromo>>(); val abas = linha { }
        fun rodapeCerto() { compara.ligado = p.corMexida; ((vai as LinearLayout).getChildAt(0) as TextView).text = if (!p.corMexida) "◆  Seguir sem mexer na cor" else "◆  Escolher a música" }
        fun pinta(tenta: Int) { if (previa !== pv) return; val b = foto ?: Miniaturas.pega(this, base, hora); if (b == null) { if (tenta < 40) sc.postDelayed({ pinta(tenta + 1) }, 200); return }; val novo = foto == null; foto = b; if (novo && abaCor == 1) { aoRefazer?.invoke(); return }; val falta = vistos.filter { it.second.b == null }.map { it.first }; if (falta.isEmpty()) return; fundo({ Tintura.faz(b, falta) }) { l -> if (tinturas.size > 200) tinturas.clear(); for ((i, x) in l) { tinturas["${p.video} $i"] = x; for ((k, v) in vistos) if (k == i) v.b = x } } }
        fun luts() { fun poe(i: Int, c: Cromo) = c.apply { b = tinturas["${p.video} $i"]; vistos += i to this; setOnClickListener { mexe { lut = i }; salva() } }
            if (p.lut > 0) col.addView(grupo(desliza(Tracos.FILTRO, "Força de ${Cor.FILTROS[p.lut].nome}", p.lutForca, { "%.0f%%".format(Cor.forca(it) * 100) }) { v, f -> arrasta(f) { lutForca = v } }), lp(TUDO, CABE, 0f, 0, 8))
            col.addView(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; val h = this; addView(linha { Cor.ABAS.forEachIndexed { i, n -> addView(botao(n, BOTAO, if (i == abaLut) CLARO else FRACO) { abaLut = i; rolou = h.scrollX; aoRefazer?.invoke() }.apply { textSize = 13.5f; minHeight = d(38); setPadding(d(13), d(5), d(13), d(5)); if (i == abaLut) background = vidro(true) }, lp(CABE, CABE, 0f, if (i == 0) 0 else 7)) } }); post { scrollTo(rolou, 0) } }, lp(TUDO, CABE, 0f, 0, 8, 0, 2))
            val ids = listOf(0) + Cor.FILTROS.indices.filter { it > 0 && Cor.aba(Cor.FILTROS[it]) == Cor.ABAS[abaLut] }; for (k in ids.indices step 4) col.addView(linha { setGravity(Gravity.TOP); for (z in k until k + 4) { val i = ids.getOrNull(z); addView(if (i == null) View(this@Main) else poe(i, Cromo(this@Main, if (i == 0) "Original" else Cor.FILTROS[i].nome, 1.2f, p.lut == i)), lp(0, if (i == null) 1 else CABE, 1f, if (z == k) 0 else 7)) } }, lp(TUDO, CABE, 0f, 0, 9)) }
        val casa = object : CasaCor { override fun peca() = p.grade
            override fun valor(i: Int) = p.grade.v[i]
            override fun poe(i: Int, x: Double) { p.grade.v[i] = x }; override fun fase(k: Int) { pv.limpo = k < 2; arrasta(k) { }; if (k > 0) rodapeCerto() }; override fun muda(faz: (Peca) -> Unit) { mexe { faz(grade) }; salva() }; override fun refaz() { aoRefazer?.invoke() }; override val pegando get() = pv.pegando
            override fun pega(sem: (Peca) -> Unit, ao: (Int) -> Unit) { if (pv.pegando) pv.pega(null, null) else pv.pega(sem, ao); refaz() }; override fun quadro() = foto
            override fun luts(c: LinearLayout) { c.addView(grupo(opcaoSeta(Tracos.FILTRO, "LUT", if (p.lut > 0) Cor.FILTROS[p.lut].nome else "Escolher na aba LUTs") { abaCor = 0; sc.scrollTo(0, 0); refaz() }), lp(TUDO, CABE, 0f, 0, 8)) } }
        val grade = Grade(this, casa)
        fun monta() { val y = sc.scrollY; col.removeAllViews(); vistos.clear(); rodapeCerto(); abas.removeAllViews(); abas.addView(escolha(listOf("LUTs", "Ajuste de cor"), abaCor) { if (it != abaCor) { abaCor = it; if (pv.pegando) pv.pega(null, null); p.grade.v[Peca.UMA + 10] = 0.0; pv.mudou(); sc.scrollTo(0, 0); aoRefazer?.invoke() } }, lp(TUDO, CABE))
            if (abaCor == 0) luts() else grade.monta(col); val h = grade.rolaPara; grade.rolaPara = null; pinta(0); sc.post { sc.scrollTo(0, if (h != null) max(0, h.top - d(6)) else y) } }
        rolou = 0; monta(); aoRefazer = { monta() }; fun sai(k: Int) { p.grade.v[Peca.UMA + 10] = 0.0; abreEtapa(k) }
        mostra(coluna { addView(trilha(3)); addView(moldura(pv, false, compara), lp(TUDO, 0, 4.6f)); addView(abas); addView(sc, lp(TUDO, 0, 5.4f)); addView(vai) }) { sai(2) }; pv.vai(min(1.4, pv.total / 3)) }

    // ---------- etapa 5: a música ----------
    private val analises = HashMap<String, Musica>(); private var vezMusica = 0
    private fun pegaMusica() { val c = applicationContext; val p = pr ?: return; val total = Mapa(p.pedacos().map { it.t }).total; traz(4, "audio/*", "application/ogg", "video/*", varios = false) { us -> demora("Preparando a música", { Tarefa.avisa(-1, "Abrindo o arquivo…"); val u = us[0].toString(); val x = Discoteca.agora(c, u); if (x.quadros < TAXA * 5) throw java.io.IOException("Essa música é curta demais."); val mu = Batida.ouve(x) { Tarefa.avisa((it * 100).toInt().coerceIn(0, 100), "Procurando a melhor parte…") }; val nv = Discoteca.niveis(x).filter { it > -60 }.sorted().let { if (it.size < 50) -14.0 else it[it.size * 3 / 4].toDouble() }; Triple(u, Transcreve.nome(c, us[0]).substringBeforeLast('.'), mu to nv) },
        { (u, n, mn) -> val (mu, nv) = mn; analises[u] = mu; vezMusica = 0; val s = MusicaDeFundo.sugestoes(mu, total); val antes = p.estado(); p.musica = u; p.nomeMusica = n; p.musDur = mu.dur; p.musDe = s[0]; p.musNivel = nv; if (p.estado() != antes) guardaDesfazer(antes); salva(); trilhaSonora() }, { e -> trilhaSonora(); falhou(e) }) } }
    private fun trilhaSonora() = comMeio { m -> val p = pr!!; val pv = novaPrevia(m); val col = coluna { setPadding(d(12), d(4), d(12), d(18)) }; val sc = ScrollView(this).apply { addView(col) }; var faixa: FaixaMusica? = null; val vai = rodape(null, "") { abreEtapa(5) }; rodapeTela = vai
        fun monta() { val y = sc.scrollY; col.removeAllViews(); faixa = null; ((vai as LinearLayout).getChildAt(0) as TextView).text = if (p.musica.isEmpty()) "◆  Seguir sem música" else if (p.cru) "◆  Conferir e montar" else "◆  Conferir e exportar"
            if (p.musica.isEmpty()) { col.addView(coluna(linha(Icone(this, Tracos.MUSICA, LARANJA2)) { setGravity(Gravity.CENTER) }, titulo("Música de fundo", 22f).apply { gravity = Gravity.CENTER }, texto("Escolha uma música do celular. O app acha a melhor parte dela para a duração do vídeo, deixa baixinho por baixo da tua voz e suaviza o começo e o fim.", 14f, FRACO).apply { gravity = Gravity.CENTER; setLineSpacing(0f, 1.12f) }, botao("Escolher música", LARANJA) { pegaMusica() }) { setPadding(d(20), d(20), d(20), d(18)); background = vidro(false, 20); getChildAt(1).layoutParams = lp(TUDO, CABE, 0f, 0, 10, 0, 6); getChildAt(3).layoutParams = lp(TUDO, CABE, 0f, 0, 18) }, lp(TUDO, CABE, 0f, 0, 6)); return }
            col.addView(grupo(linha(Icone(this, Tracos.MUSICA, LARANJA), coluna(texto(p.nomeMusica, 16f, CLARO, true).apply { maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END }, texto(tempo(p.musDur) + (if (p.musDur < pv.total) "  ·  repete até o fim do vídeo" else ""), 13f, FRACO)), botao("Trocar", BOTAO, LARANJA2) { pegaMusica() }.apply { textSize = 13.5f; minHeight = d(38); setPadding(d(13), d(5), d(13), d(5)) }, Redondo(this, Tracos.LIXO, "Tirar a música").apply { setOnClickListener { mexe { musica = ""; nomeMusica = "" }; salva() } }) { setPadding(d(12), d(8), d(4), d(8)); getChildAt(1).layoutParams = lp(0, CABE, 1f, 12, 0, 8) }), lp(TUDO, CABE))
            val onda = Discoteca.ondas[p.musica]; if (onda == null) col.addView(texto("Abrindo a música…", 14f, FRACO), lp(TUDO, CABE, 0f, 4, 14, 4)) else { val diz = texto("", 13f, FRACO); fun conta() { diz.text = "Toca de ${tempo(p.musDe)} a ${tempo(min(p.musDur, p.musDe + pv.total))} da música. Arraste para escolher outra parte." }
                val fx = FaixaMusica(this, onda, p.musDur, pv.total, p.musDe) { t, f -> arrasta(f, true) { musDe = t }; musMexida = true; conta(); if (f == 2) pv.toca(0.0) }; faixa = fx; conta(); col.addView(grupo(fx), lp(TUDO, CABE, 0f, 0, 10)); col.addView(diz, lp(TUDO, CABE, 0f, 4, 7, 4)) }
            if (p.musDur > pv.total + 2) col.addView(linha(botao("Melhor parte", BOTAO) { sugere(pv, 0) }, botao("Outra sugestão", BOTAO) { sugere(pv, vezMusica + 1) }) { for (i in 0..1) { getChildAt(i).layoutParams = lp(0, CABE, 1f, if (i == 0) 0 else 8); (getChildAt(i) as TextView).textSize = 14f } }, lp(TUDO, CABE, 0f, 0, 10))
            col.addView(grupo(desliza(Tracos.VOLUME, "Volume da música", p.musVol / 50.0 - 1, { "%.0f%%".format((it + 1) * 50) }, padrao = -.4) { v, f -> arrasta(f) { musVol = Math.round((v + 1) * 50).toInt() } }), lp(TUDO, CABE, 0f, 0, 12))
            fun seg(v: Double, ate: Double) = (v + 1) / 2 * ate
            col.addView(titulo("Esmaecer", 19f), lp(TUDO, CABE, 0f, 2, 16, 0, 7)); col.addView(grupo(desliza(Tracos.FADE, "Entra em", p.musEntra / 5 * 2 - 1, { v -> seg(v, 5.0).let { if (it < .05) "sem esmaecer" else "%.1f s".format(it) } }, padrao = -.6) { v, f -> arrasta(f) { musEntra = seg(v, 5.0) } }, desliza(Tracos.FADE, "Some em", p.musSai / 8 * 2 - 1, { v -> seg(v, 8.0).let { if (it < .05) "sem esmaecer" else "%.1f s".format(it) } }, padrao = -.375) { v, f -> arrasta(f) { musSai = seg(v, 8.0) }; if (f == 2) pv.toca(max(0.0, pv.total - musSaiMais(p))) }), lp(TUDO, CABE)); sc.post { sc.scrollTo(0, y) } }
        monta(); aoRefazer = { monta() }; pv.aoSom = { if (faixa == null && p.musica.isNotEmpty()) monta() }; pv.aoAndar = { faixa?.agora = pv.agora() }
        mostra(coluna { addView(trilha(4)); addView(moldura(pv, false), lp(TUDO, 0, 3.9f)); addView(sc, lp(TUDO, 0, 6.1f)); addView(vai) }) { abreEtapa(3) } }
    private fun musSaiMais(p: Projeto) = p.musSai + 2.0
    /** a parte sugerida número k; sem a análise guardada, ouve a música de novo no fundo */
    private fun sugere(pv: Previa, k: Int) { val p = pr ?: return; val u = p.musica; val mu = analises[u]; if (mu == null) { avisa("Ouvindo a música de novo…"); val c = applicationContext; fundo({ Batida.ouve(Discoteca.agora(c, u)) }) { x -> analises[u] = x; if (previa === pv && p.musica == u) sugere(pv, k) }; return }
        val s = MusicaDeFundo.sugestoes(mu, pv.total); musMexida = k > 0; vezMusica = k.mod(s.size); if (s.size == 1 && k > 0) avisa("Essa é a melhor parte para este tamanho de vídeo."); mexe { musDe = s[vezMusica] }; salva(); pv.toca(0.0) }

    // ---------- etapa 6: conferir e exportar ----------
    private fun confere() = comMeio { m -> val pv = novaPrevia(m); val l = Linha(this); val r = texto("", 14f, FRACO)
        pv.aoAndar = { l.total = max(0.1, pv.total); l.pos = pv.agora(); l.invalidate(); r.text = "${tempo(pv.agora())} / ${tempo(pv.total)}" }
        var ia = false; l.aoMexer = { t, soltou -> if (pv.tocando) { ia = true; pv.pausa() }; pv.vai(t); if (soltou && ia) { ia = false; pv.toca() } }
        val col = coluna { setPadding(d(12), 0, d(12), d(12)) }; val sc = ScrollView(this).apply { addView(col) }
        fun monta() { val y = sc.scrollY; col.removeAllViews(); opcoesDeSaida(col, saidaAuto, m.w, m.h, pv.total, m.fps, min(m.w, m.h), false) { monta() }; col.addView(grupo(opcaoSeta(Tracos.TESOURA, "Ajustar na linha do tempo", "Leva tudo que tu escolheu para a edição manual") { levaParaManual() }), lp(TUDO, CABE, 0f, 0, 12)); sc.post { sc.scrollTo(0, y) } }
        monta(); val quadro = FrameLayout(this).apply { addView(pv) }
        mostra(coluna { addView(trilha(5)); addView(quadro, lp(TUDO, 0, 1f)); addView(linha(l, r) { setPadding(d(4), d(2), d(14), 0); l.layoutParams = lp(0, CABE, 1f) }); addView(sc, lp(TUDO, 0, .95f)); addView(rodape(null, "◆  Exportar vídeo") { exporta() }) }) { abreEtapa(4) }
        pv.aoAndar?.invoke(); pv.toca(0.0) }

    // ---------- exportar ----------
    private fun exporta() {
        if (Novo.sdk < 29 && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) { requestPermissions(arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), 5); return }
        val p = pr ?: return; if (Tarefa.rodando) return; val me = meioAuto ?: run { avisa("Espere o vídeo abrir."); return }; salva(); fechaPrevias(); val f = arq
        // o projeto exportado é uma cópia: nada que aconteça na tela muda o vídeo no meio
        val copia = Projeto.abrir(p.salvar()); val sa = saidaAuto.copia()
        Tarefa.comeca(this, "Exportando o vídeo", { Exporta(applicationContext, copia, sa, me).fazer() }, { r -> Tarefa.escuta = null; terminou { pr = p; arq = f; saiu(r) } }, { pr = p; arq = f; confere(); falhou(it) }); andamento()
    }
    override fun onRequestPermissionsResult(cod: Int, ps: Array<out String>, r: IntArray) { if (cod == 6) { val f = aoPermitir; aoPermitir = null; if (r.firstOrNull() == PackageManager.PERMISSION_GRANTED) f?.invoke() else avisa("Sem essa permissão não dá para continuar. Ela fica nos ajustes do celular, em Pro Edit.") }; if (cod == 5 && r.firstOrNull() == PackageManager.PERMISSION_GRANTED) exporta() }
    fun saiu(r: Resultado, aoFechar: () -> Unit = { confere() }) {
        getSharedPreferences("aj", 0).let { s -> s.edit().putString("ultima", (s.getString("ultima", "") ?: "").lines().take(1).joinToString("") + "\n" + r.resumo).apply() }
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        fun manda(i: Intent) = try { startActivity(i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) } catch (e: Exception) { avisa("Nenhum app abriu o vídeo. Ele está na galeria, em Pro Edit.") }
        val v = Exibe(this, r.uri); exibe = v; fun icone(ic: Int, n: String, forte: Boolean = false, faz: () -> Unit) = coluna(linha(Redondo(this, ic, n, true).apply { ligado = forte; setOnClickListener { v.pausa(); faz() } }) { setGravity(Gravity.CENTER) }, texto(n, 12f, if (forte) LARANJA2 else FRACO).apply { gravity = Gravity.CENTER; setPadding(0, d(3), 0, 0) }) { setGravity(Gravity.CENTER_HORIZONTAL); setOnClickListener { v.pausa(); faz() } }
        val bs = arrayListOf<View>(icone(Tracos.CASA, "Início") { inicio() }, icone(Tracos.ENVIA, "Compartilhar", true) { manda(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("video/*").putExtra(Intent.EXTRA_STREAM, r.uri).apply { clipData = ClipData.newRawUri("", r.uri) }, "Compartilhar")) }, icone(Tracos.GALERIA, "Galeria") { manda(Intent(Intent.ACTION_VIEW).setDataAndType(r.uri, "video/*")) }, icone(Tracos.DESFAZ + 100, "Voltar") { aoFechar() }); if (pr != null && manual == null) bs.add(3, icone(Tracos.CAMADA, "Timeline") { levaParaManual() })
        mostra(coluna { addView(titulo("Pronto, está na galeria", 24f).apply { gravity = Gravity.CENTER }, lp(TUDO, CABE, 0f, 16, 20, 16, 12)); addView(v, lp(TUDO, 0, 1f)); addView(texto(r.resumo.lines().let { l -> l.take(1).joinToString("") + "\n" + l.drop(1).joinToString("  ·  ") }, 12.5f, FRACO).apply { gravity = Gravity.CENTER }, lp(TUDO, CABE, 0f, 16, 12, 16, 14)); addView(linha { for (x in bs) addView(x, lp(0, CABE, 1f)) }, lp(TUDO, CABE, 0f, 12, 0, 12, 22)) }) { aoFechar() }
    }
    init { Locale.setDefault(Locale("pt", "BR")) }
}
