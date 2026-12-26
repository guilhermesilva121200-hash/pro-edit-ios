package br.proedit

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Context
import android.graphics.*
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import proedit.core.*
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Uma cartela de motion em miniatura, parada no momento em que tudo já entrou */
@SuppressLint("ViewConstructor")
class Cartaz(c: Context, private val ca: Cartela, private val look: Look, private val prop: Float, private val on: Boolean, private val apagado: Boolean = false) : View(c) {
    private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG); private var b: Bitmap? = null
    override fun onMeasure(a: Int, m: Int) { val w = MeasureSpec.getSize(a); setMeasuredDimension(w, (w * prop).toInt()) }
    override fun onDraw(cv: Canvas) { val w = width; val h = height; if (w < 4) return; val k = "$w ${look.salvar()} ${ca.formato} ${ca.icone} ${ca.cima}|${ca.forte}|${ca.baixo}"; val i = b ?: feitas[k] ?: Camada(context, w, h).let { m -> m.faz(Motion.desenha(ca, look, 1.9, 3.4, w, h, .4, m.pintor.mede)); m.bmp.also { feitas[k] = it } }; b = i; val r = 11 * dp; val q = Path(); q.addRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), r, r, Path.Direction.CW); cv.save(); cv.clipPath(q); p.style = Paint.Style.FILL; p.color = 0xFF3D4047.toInt(); cv.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p); p.color = -1; cv.drawBitmap(i, 0f, 0f, p); if (apagado) { p.color = 0xB3151618.toInt(); cv.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p) }; cv.restore()
        p.style = Paint.Style.STROKE; p.strokeWidth = (if (on) 3 else 1) * dp; p.color = if (on) LARANJA else 0x33FFFFFF; val z = p.strokeWidth / 2; cv.drawRoundRect(z, z, w - z, h - z, r, r, p) }
    private companion object { val feitas = object : LinkedHashMap<String, Bitmap>(64, .75f, true) { override fun removeEldestEntry(e: MutableMap.MutableEntry<String, Bitmap>?) = size > 90 } }
}

/** mostra um jeito de entrar, de sair ou de animar a letra, repetindo sem parar */
@SuppressLint("ViewConstructor")
class Movimento(c: Context, private val base: Look, private val qual: Int, valor: String, private val nome: String, private val on: Boolean) : View(c) {
    private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val pintor = Pintor(c); private val ca = Cartela(0, 0).apply { forte = "Aa"; if (qual == 2) forte = "Texto" }; private val look = base.copia().apply { padrao = "LISO"; altura = 0.0; escala = if (qual == 2) .0 else .2; entra = if (qual == 0) valor else if (qual == 1) "CORTE" else "CORTE"; sai = if (qual == 1) valor else "CORTE"; if (qual == 2) letra = valor }; private val t0 = Novo.relogio()
    override fun onMeasure(a: Int, b: Int) = setMeasuredDimension(MeasureSpec.getSize(a), (94 * dp).toInt())
    override fun onDraw(cv: Canvas) { val w = width; val h = (height - 20 * dp).toInt(); val r = 10 * dp; val u = ((Novo.relogio() - t0) / 1e9) % 2.0; val q = Path(); q.addRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), r, r, Path.Direction.CW); cv.save(); cv.clipPath(q); p.style = Paint.Style.FILL; p.color = 0xFF3D4047.toInt(); cv.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p); pintor.tw = w; pintor.th = h; val t = when (qual) { 0 -> u; 1 -> u + 1.35; else -> u }; val dur = if (qual == 1) 2.6 else 9.0; if (t < dur) pintor.pinta(cv, Motion.desenha(ca, look, t, dur, w, h, .1, pintor.mede)); cv.restore()
        p.style = Paint.Style.STROKE; p.strokeWidth = (if (on) 2.5f else 1f) * dp; p.color = if (on) LARANJA else 0x33FFFFFF; val z = p.strokeWidth / 2; cv.drawRoundRect(z, z, w - z, h - z, r, r, p); p.style = Paint.Style.FILL; p.textAlign = Paint.Align.CENTER; p.textSize = 11.5f * dp; p.typeface = Typeface.DEFAULT; p.color = if (on) LARANJA2 else FRACO; cv.drawText(nome, w / 2f, height - 5 * dp, p); postInvalidateDelayed(33) }
}

/** a cartela inteira, no tamanho do vídeo, entrando e saindo sem parar: mostra o jeito escolhido antes de existir edição */
@SuppressLint("ViewConstructor")
class Ensaio(c: Context, private val ca: Cartela, private val prop: Float) : View(c) { var look = Look(); set(v) { field = v; invalidate() }; private val pintor = Pintor(c); private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG); private val t0 = Novo.relogio(); init { contentDescription = "Amostra do motion" }
    override fun onDraw(cv: Canvas) { val h = height - 8 * dp; val w = min(width - 24 * dp, h / prop); if (w < 20) return; val x = (width - w) / 2; val r = 14 * dp; val q = Path(); q.addRoundRect(RectF(x, 0f, x + w, w * prop), r, r, Path.Direction.CW); cv.save(); cv.clipPath(q); p.style = Paint.Style.FILL; p.color = -1; p.shader = LinearGradient(0f, 0f, 0f, w * prop, 0xFF4A4E55.toInt(), 0xFF1B1C1F.toInt(), Shader.TileMode.CLAMP); cv.drawRect(x, 0f, x + w, w * prop, p); p.shader = null; cv.translate(x, 0f); pintor.tw = w.toInt(); pintor.th = (w * prop).toInt(); val t = ((Novo.relogio() - t0) / 1e9) % 3.9 - .25; if (t in 0.0..3.2) pintor.pinta(cv, Motion.desenha(ca, look, t, 3.2, w.toInt(), (w * prop).toInt(), .4, pintor.mede)); cv.restore(); postInvalidateDelayed(33) } }

/** um dos desenhos que ilustram a fala */
@SuppressLint("ViewConstructor")
class DesenhoFicha(c: Context, private val id: String, private val on: Boolean) : View(c) {
    private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onMeasure(a: Int, b: Int) = setMeasuredDimension((56 * dp).toInt(), (56 * dp).toInt())
    override fun onDraw(cv: Canvas) { val w = width.toFloat(); val r = 12 * dp; p.style = Paint.Style.FILL; p.color = if (on) 0xFF4A2A14.toInt() else 0xFF17181A.toInt(); cv.drawRoundRect(0f, 0f, w, w, r, r, p); p.style = Paint.Style.STROKE; p.strokeWidth = (if (on) 2.5f else 1f) * dp; p.color = if (on) LARANJA else 0x33FFFFFF; val z = p.strokeWidth / 2; cv.drawRoundRect(z, z, w - z, w - z, r, r, p); val k = 30 * dp / 24; val cor = if (on) LARANJA2 else CLARO; p.color = cor; p.strokeWidth = 1.8f * dp; p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND
        val d = Desenhos.de(id); if (d == null) { cv.drawCircle(w / 2, w / 2, 10 * dp, p); cv.drawLine(w / 2 - 7 * dp, w / 2 + 7 * dp, w / 2 + 7 * dp, w / 2 - 7 * dp, p); return }; for (q in d.riscos) { val h = Path(); h.moveTo(w / 2 + (q[0] - 12) * k, w / 2 + (q[1] - 12) * k); for (i in 2 until q.size step 2) h.lineTo(w / 2 + (q[i] - 12) * k, w / 2 + (q[i + 1] - 12) * k); cv.drawPath(h, p) } }
}

/** Os painéis que editam uma cartela. A etapa automática e a edição manual usam os mesmos.
 *  muda = uma escolha pronta (ver = mostrar a animação de novo); arrasta = fase 0 começou, 1 andando, 2 soltou */
class OficinaMotion(private val a: Main, private val muda: (Boolean, () -> Unit) -> Unit, private val arrasta: (Int, () -> Unit) -> Unit, private val refaz: () -> Unit) {
    private fun d(x: Int) = a.d(x)
            private val TUDO = a.TUDO; private val CABE = a.CABE; private var grupo = -1; private var parte = 0; private var rolagem = HashMap<String, Int>()
    private fun LinearLayout.titulo(s: String) = addView(a.titulo(s, 18f), a.lp(TUDO, CABE, 0f, 2, 16, 0, 7))
    private fun LinearLayout.fita(nome: String, vs: List<Pair<View, Int>>) { val h = HorizontalScrollView(a).apply { isHorizontalScrollBarEnabled = false }; h.addView(a.linha { setGravity(Gravity.TOP); for ((v, w) in vs) addView(v, a.lp(if (w > 0) d(w) else CABE, CABE, 0f, 0, 0, 8)) }); for ((v, _) in vs) { val f = v; f.setOnTouchListener { _, _ -> rolagem[nome] = h.scrollX; false } }; h.post { h.scrollTo(rolagem[nome] ?: 0, 0) }; addView(h, a.lp(TUDO, CABE)) }
    fun fichas(c: LinearLayout, nomes: List<String>, atual: Int, faz: (Int) -> Unit) = c.addView(a.linha { nomes.forEachIndexed { i, n -> addView(a.botao(n, BOTAO, if (i == atual) CLARO else FRACO) { faz(i) }.apply { textSize = 13f; minHeight = d(42); setPadding(d(3), d(6), d(3), d(6)); if (i == atual) background = a.vidro(true) }, a.lp(0, CABE, 1f, if (i == 0) 0 else 7)) } }, a.lp(TUDO, CABE))

    // ---------- escrita e desenho ----------
    fun escrita(c: LinearLayout, ca: Cartela, aoEscrever: () -> Unit) { fun campo(dica: String, v: String, grande: Boolean, poe: (String) -> Unit) = EditText(a).apply { setText(v); hint = dica; setHintTextColor(0xFF6F747C.toInt()); setTextColor(CLARO); textSize = if (grande) 19f else 15.5f; background = a.vidro(grande); setPadding(d(14), d(if (grande) 11 else 9), d(14), d(if (grande) 11 else 9)); contentDescription = dica
            addTextChangedListener(object : TextWatcher { override fun beforeTextChanged(s: CharSequence?, i: Int, n: Int, k: Int) {}; override fun onTextChanged(s: CharSequence?, i: Int, n: Int, k: Int) {}; override fun afterTextChanged(s: Editable?) { poe(s.toString()); aoEscrever() } }) }
        c.titulo("O que está escrito"); c.addView(campo("Em cima", ca.cima, false) { ca.cima = it }, a.lp(TUDO, CABE)); c.addView(campo("Palavra forte", ca.forte, true) { ca.forte = it }, a.lp(TUDO, CABE, 0f, 0, 7)); c.addView(campo("Embaixo", ca.baixo, false) { ca.baixo = it }, a.lp(TUDO, CABE, 0f, 0, 7))
        c.titulo("Desenho"); c.fita("desenho", (listOf("-") + Desenhos.TODOS.map { it.id }.let { l -> if (ca.icone in l) listOf(ca.icone) + (l - ca.icone) else l }).map { id -> val on = id == ca.icone || id == "-" && Desenhos.de(ca.icone) == null && !Objeto.eh(ca.icone); a.coluna(DesenhoFicha(a, id, on), a.texto(Desenhos.de(id)?.nome ?: "Nenhum", 11f, if (on) LARANJA2 else FRACO).apply { gravity = Gravity.CENTER; maxLines = 1; setPadding(0, d(3), 0, 0) }) { contentDescription = "Desenho ${Desenhos.de(id)?.nome ?: "Nenhum"}"; setOnClickListener { muda(false) { ca.icone = id }; refaz() } } to 58 })
        val o3 = if (Objeto.eh(ca.icone)) Objeto.ler(ca.icone).id else ""; c.titulo("Ou um objeto 3D"); c.fita("objetos", Objetos.TODOS.let { l -> l.filter { it.id == o3 } + l.filter { it.id != o3 } }.map { o -> a.coluna(Ficha3D(a, o.id, o.id == o3), a.texto(o.nome, 11f, if (o.id == o3) LARANJA2 else FRACO).apply { gravity = Gravity.CENTER; maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END; setPadding(0, d(3), 0, 0) }) { contentDescription = "Objeto ${o.nome}"; setOnClickListener { muda(false) { ca.icone = Objeto(o.id).also { it.mat = o.mat }.salvar() }; refaz() } } to 74 })
        c.titulo("Lugar na tela"); fichas(c, listOf("Tela cheia", "Metade", "Transparente"), ca.formato) { muda(true) { ca.formato = it }; refaz() } }

    // ---------- modelos ----------
    private val prefs get() = a.getSharedPreferences("aj", 0)
    private fun meus(): List<Pair<String, String>> = (prefs.getString("motions", "") ?: "").lines().filter { '\t' in it }.map { it.substringBefore('\t') to it.substringAfter('\t') }
    private fun guardaMeus(l: List<Pair<String, String>>) = prefs.edit().putString("motions", l.joinToString("\n") { it.first.replace('\t', ' ').replace('\n', ' ') + "\t" + it.second }).apply()
    fun modelos(c: LinearLayout, ca: Cartela, look: Look, prop: Float, poe: (Look) -> Unit) { val ms = meus(); val abas = listOf("Todos") + (if (ms.isEmpty()) emptyList() else listOf("Meus")) + Motion.GRUPOS; if (grupo < 0 || grupo > abas.lastIndex) grupo = 0
        c.addView(HorizontalScrollView(a).apply { isHorizontalScrollBarEnabled = false; val h = this; addView(a.linha { abas.forEachIndexed { i, n -> addView(a.botao(n, BOTAO, if (i == grupo) CLARO else FRACO) { grupo = i; rolagem["abas"] = h.scrollX; refaz() }.apply { textSize = 13.5f; minHeight = d(38); setPadding(d(13), d(5), d(13), d(5)); if (i == grupo) background = a.vidro(true) }, a.lp(CABE, CABE, 0f, if (i == 0) 0 else 7)) } }); post { scrollTo(rolagem["abas"] ?: 0, 0) } }, a.lp(TUDO, CABE, 0f, 0, 10, 0, 9))
        val atual = look.salvar(); class M(val nome: String, val l: Look, val meu: Int); val aba = abas[grupo]; val l = (if (aba == "Todos" || aba == "Meus") ms.mapIndexed { i, (n, s) -> M(n, Look.ler(s), i) } else emptyList()) + (if (aba == "Meus") emptyList() else Motion.TODOS.filter { aba == "Todos" || it.grupo == aba }.map { M(it.nome, Look(it.id), -1) })
        for (k in l.indices step 3) c.addView(a.linha { setGravity(Gravity.TOP); for (z in k until k + 3) { val m = l.getOrNull(z); val esp = if (z == k) 0 else 8; if (m == null) addView(View(a), a.lp(0, 1, 1f, esp)) else { val on = if (m.meu >= 0) m.l.salvar() == atual else look.modelo == m.l.modelo && ms.none { it.second == atual }; val x = ca.copia().also { it.formato = 0; if (it.forte.isBlank()) it.forte = "Impacto" }
            addView(a.coluna(Cartaz(a, x, m.l, prop, on), a.texto(m.nome, 12.5f, if (on) LARANJA2 else CLARO).apply { gravity = Gravity.CENTER; maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END; setPadding(0, d(4), 0, d(8)) }) { contentDescription = "Motion ${m.nome}"; setOnClickListener { poe(m.l.copia()) }; if (m.meu >= 0) setOnLongClickListener { AlertDialog.Builder(a).setMessage("Apagar o estilo \"${m.nome}\"?").setPositiveButton("Apagar") { _, _ -> guardaMeus(meus().filterIndexed { i, _ -> i != m.meu }); refaz() }.setNegativeButton("Voltar", null).show(); true } }, a.lp(0, CABE, 1f, esp)) } } }, a.lp(TUDO, CABE))
        c.addView(a.texto("Mude o que quiser em Ajustes e toque em \"Salvar como meu estilo\": ele aparece aqui em Meus." + (if (ms.isNotEmpty()) " Segure um estilo teu para apagar." else ""), 13f, FRACO), a.lp(TUDO, CABE, 0f, 4, 4, 4)) }

    // ---------- ajustes ----------
    private val LETRAS = listOf(Fo.I8 to "Moderna", Fo.P8 to "Redonda", Fo.C9 to "Larga", Fo.AN to "Alta", Fo.LE to "Fina e alta", Fo.BW to "Gorda", Fo.AL to "Madeira", Fo.ST to "Caixote", Fo.BN to "Cartaz", Fo.SE to "Serifa", Fo.PD to "Clássica", Fo.DM to "Itálica", Fo.CZ to "Romana", Fo.GO to "Gótica", Fo.PM to "Pincel", Fo.BA to "Gibi", Fo.LG to "Divertida", Fo.CH to "Chiclete", Fo.SH to "Anos 70", Fo.LO to "Letreiro", Fo.RI to "Retrô", Fo.OR to "Futuro", Fo.MO to "Código", Fo.PS to "Pixel", Fo.BO to "Estêncil", Fo.BU to "Placa")
    fun ajustes(c: LinearLayout, look: Look) { val t = Motion.tinta(look); val m = Motion.de(look.modelo); c.titulo("Cores"); val caixa = a.coluna { }; fichas(caixa.also { it.setPadding(d(10), d(10), d(10), 0) }, listOf("Fundo", "Texto", "Detalhe"), parte) { parte = it; a.fechaCor(); refaz() }; val lisas = listOf(-1, 0xFF0A0A0A.toInt(), 0xFFEE7514.toInt(), 0xFFFFC400.toInt(), 0xFFFF3B30.toInt(), 0xFFFF4D8D.toInt(), 0xFF7C4DFF.toInt(), 0xFF2F6BFF.toInt(), 0xFF37D5FF.toInt(), 0xFF16D36B.toInt(), 0xFFF3EDE4.toInt(), 0xFF0B2447.toInt())
        val c1 = if (parte == 0) look.c1 else if (parte == 1) look.txt else look.det; val c2 = if (parte == 0) (if (look.c1 != 0) t.c2 ?: 0 else 0) else 0; val padrao = if (parte == 0) m.c1 else if (parte == 1) m.txt else m.det
        a.seletorDeCor(caixa, lisas, padrao, c1, c2, if (look.ang == Look.SEM) m.ang else look.ang, parte == 0, refaz) { x, y, g, f -> val faz = { if (parte == 0) { look.c1 = x; look.c2 = if (x == 0) 0 else if (y == 0) Look.LISA else y; look.ang = if (x == 0) Look.SEM else g } else if (parte == 1) look.txt = x else look.det = x }; if (f < 0) { muda(false, faz); refaz() } else arrasta(f, faz) }; c.addView(a.grupo(caixa), a.lp(TUDO, CABE))
        c.titulo("Entrada"); val e = Motion.entra(look); c.fita("entra", Passa.values().map { v -> Movimento(a, look, 0, v.name, v.nome, v == e).apply { contentDescription = "Entrada ${v.nome}"; setOnClickListener { muda(true) { look.entra = v.name }; refaz() } } to 84 })
        c.titulo("Saída"); val s = Motion.sai(look); c.fita("sai", Passa.values().map { v -> Movimento(a, look, 1, v.name, v.nome, v == s).apply { contentDescription = "Saída ${v.nome}"; setOnClickListener { muda(true) { look.sai = v.name }; refaz() } } to 84 })
        if (look.modelo !in proedit.core.Brutos.MOTION) c.titulo("Animação do texto"); val l = Motion.letra(look); if (look.modelo !in proedit.core.Brutos.MOTION) c.fita("letra", Letra.values().map { v -> Movimento(a, look, 2, v.name, v.nome, v == l).apply { contentDescription = "Texto ${v.nome}"; setOnClickListener { muda(true) { look.letra = v.name }; refaz() } } to 100 })
        c.titulo("Letra"); val fo = Motion.fonte(look); c.fita("fonte", LETRAS.map { (f, n) -> a.texto(n, 18f, if (f == fo) LARANJA2 else CLARO).apply { typeface = Pintor.letra(a, f); gravity = Gravity.CENTER; maxLines = 1; minHeight = d(50); setPadding(d(15), d(6), d(15), d(6)); background = a.vidro(f == fo); contentDescription = "Letra $n"; setOnClickListener { muda(false) { look.fonte = f.name }; refaz() } } to 0 })
        c.titulo("Desenho do fundo"); val pd = Motion.padrao(look); c.fita("padrao", Padrao.values().map { v -> val x = look.copia().also { it.padrao = v.name; it.icone = 0.0 }; val on = v == pd; a.coluna(Cartaz(a, Cartela(0, 0).also { it.forte = "Aa" }, x, 1.25f, on), a.texto(v.nome, 11.5f, if (on) LARANJA2 else FRACO).apply { gravity = Gravity.CENTER; maxLines = 1; setPadding(0, d(3), 0, 0) }) { contentDescription = "Fundo ${v.nome}"; setOnClickListener { muda(false) { look.padrao = v.name }; refaz() } } to 76 })
        c.titulo("Tamanho e posição"); fun pc(v: Double) = "%.0f%%".format(100 + (if (v < 0) v * 45 else v * 50))
            c.addView(a.grupo(a.desliza(Tracos.TAMANHO, "Tamanho", look.escala, { pc(it) }) { v, f -> arrasta(f) { look.escala = v } }, a.desliza(Tracos.ALTURA, "Altura", look.altura, { if (it == 0.0) "no meio" else if (it < 0) "sobe %.0f".format(-it * 100) else "desce %.0f".format(it * 100) }, "↑", "↓") { v, f -> arrasta(f) { look.altura = v } }, a.desliza(Tracos.FIGURA, "Tamanho do desenho", if (look.icone < 1) look.icone - 1 else (look.icone - 1) / .8, { v -> "%.0f%%".format((if (v < 0) 1 + v else 1 + v * .8) * 100) }) { v, f -> arrasta(f) { look.icone = if (v < 0) 1 + v else 1 + v * .8 } }), a.lp(TUDO, CABE))
        c.addView(a.botao("Salvar como meu estilo", LARANJA) { salvaMeu(look) }, a.lp(TUDO, CABE, 0f, 0, 16)); if (look.salvar() != Look(look.modelo).salvar()) c.addView(a.botao("Voltar ao modelo ${m.nome}") { muda(false) { val n = Look(look.modelo); look.c1 = 0; look.c2 = 0; look.ang = n.ang; look.txt = 0; look.det = 0; look.fonte = ""; look.entra = ""; look.sai = ""; look.letra = ""; look.padrao = ""; look.escala = 0.0; look.altura = 0.0; look.icone = 1.0 }; refaz() }, a.lp(TUDO, CABE, 0f, 0, 9)) }
    private fun salvaMeu(look: Look) { val n = meus().size + 1; val e = EditText(a); e.setText("Meu estilo $n"); AlertDialog.Builder(a).setTitle("Nome do estilo").setView(e).setPositiveButton("Salvar") { _, _ -> guardaMeus(meus() + (e.text.toString().ifBlank { "Meu estilo $n" } to look.salvar())); a.avisa("Salvo. Ele fica em Modelo, na aba Meus."); refaz() }.setNegativeButton("Voltar", null).show() }
}
