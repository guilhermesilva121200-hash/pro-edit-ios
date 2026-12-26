package br.proedit

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import proedit.core.*
import java.io.IOException
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Assiste cada take do evento num tamanho pequeno e anota o que vale: foco, câmera firme, movimento, luz e rostos. */
object Olheiro {
    private val vistos = HashMap<String, Tomada>()
    private fun lado(w: Int, h: Int): Pair<Int, Int> { val e = 480.0 / max(w, h); return max(64, (w * e / 8).toInt() * 8) to max(64, (h * e / 8).toInt() * 8) }
    /** quando o take foi gravado, para a festa sair na ordem em que aconteceu */
    fun quando(c: Context, m: Meio, foto: Boolean, i: Int): Long { val t = try { if (foto) null else { val r = MediaMetadataRetriever(); try { r.setDataSource(c, Uri.parse(m.fonte)); r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DATE) } finally { r.release() } } } catch (_: Throwable) { null }; val d = t?.filter { it.isDigit() }?.take(14); val a = d?.take(4)?.toIntOrNull() ?: 0; return if (d != null && d.length == 14 && a in 1995..2100) d.toLong() * 1000 + i else -1L }
    fun olha(c: Context, m: Meio, ordem: Long, avisa: (Double) -> Unit): Tomada { vistos[m.fonte]?.let { return Tomada(m.fonte, ordem, it.amostras, it.foto) }
        val foto = m.dur > 1e8; val l = ArrayList<Amostrinha>(); val (w, h) = lado(m.w, m.h); val olho = Olho(w, h)
        if (foto) { val o = BitmapFactory.Options(); o.inSampleSize = max(1, max(m.w, m.h) / 900); val b = BitmapFactory.decodeFile(Uri.parse(m.fonte).path, o) ?: throw IOException("Não abri uma das fotos."); val q = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); Canvas(q).drawBitmap(b, null, RectF(0f, 0f, w.toFloat(), h.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG)); val x = IntArray(w * h); q.getPixels(x, 0, w, 0, 0, w, h); val px = ByteArray(w * h * 3); for (i in x.indices) { px[3 * i] = (x[i] shr 16).toByte(); px[3 * i + 1] = (x[i] shr 8).toByte(); px[3 * i + 2] = x[i].toByte() }; val a = olho.ve(0.0, px, .1); a.rostos = rostos(px, w, h); l += a }
        else { val v = Filmado(c, m.fonte); try { v.abre(w, h, 0.0); val passo = if (m.dur > 240) .2 else .1; var ant = -1.0; var fala = -9.0; while (true) { val us = v.proximo() ?: break; val s = us / 1e6; v.pula(us + (passo * 1e6).toLong() - 6000); val px = v.pega(); val a = olho.ve(s, px, if (ant < 0) passo else s - ant); ant = s; if (s - fala >= .6) { a.rostos = rostos(px, w, h); fala = s } else a.rostos = l.lastOrNull()?.rostos ?: 0; l += a; avisa((s / max(.1, m.dur)).coerceIn(0.0, 1.0)) } } finally { v.fecha() } }
        return Tomada(m.fonte, ordem, l, foto).also { vistos[m.fonte] = it } }
    /** quantos rostos de frente aparecem. O celular já traz esse detector */
    private fun rostos(px: ByteArray, w: Int, h: Int): Int = try { val x = IntArray(w * h) { 0xFF000000.toInt() or (px[3 * it].toInt() and 255 shl 16) or (px[3 * it + 1].toInt() and 255 shl 8) or (px[3 * it + 2].toInt() and 255) }; val b = Bitmap.createBitmap(x, w, h, Bitmap.Config.ARGB_8888).copy(Bitmap.Config.RGB_565, false); android.media.FaceDetector(w, h, 6).findFaces(b, arrayOfNulls(6)) } catch (_: Throwable) { 0 }
}

/** fita de takes embaixo da tela: a foto de cada um, com o sinal de quem está no vídeo e de quem saiu */
@SuppressLint("ViewConstructor")
class Quadrinho(c: Context, private val m: Momento, private val prop: Float) : View(c) {
    var on = false; set(v) { field = v; invalidate() }; var estado = 0; set(v) { field = v; invalidate() }
    private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true }; private val peca = Peca(0, if (m.foto) Tipo.FOTO else Tipo.VIDEO).also { it.fonte = m.fonte }
    override fun onMeasure(a: Int, b: Int) { val h = 92 * dp; setMeasuredDimension((h * prop.coerceIn(.56f, 1.4f)).toInt(), h.toInt()) }
    override fun onDraw(cv: Canvas) { val w = width.toFloat(); val h = height.toFloat(); val r = 9 * dp; val c = android.graphics.Path(); c.addRoundRect(RectF(0f, 0f, w, h), r, r, android.graphics.Path.Direction.CW); cv.save(); cv.clipPath(c); p.style = Paint.Style.FILL; p.color = 0xFF17181A.toInt(); cv.drawRect(0f, 0f, w, h, p); Miniaturas.pega(context, peca, m.pico)?.let { val e = max(w / it.width, h / it.height); val x = (w - it.width * e) / 2; val y = (h - it.height * e) / 2; p.color = -1; cv.drawBitmap(it, null, RectF(x, y, x + it.width * e, y + it.height * e), p) }
        if (estado == 2) { p.color = 0xB3151618.toInt(); cv.drawRect(0f, 0f, w, h, p) }; cv.restore(); p.style = Paint.Style.STROKE; p.strokeWidth = (if (on) 3 else 1) * dp; p.color = if (on) LARANJA else 0x33FFFFFF; val k = p.strokeWidth / 2; cv.drawRoundRect(k, k, w - k, h - k, r, r, p)
        if (estado > 0) { p.style = Paint.Style.FILL; p.color = if (estado == 1) LARANJA else 0xFF5A2B26.toInt(); cv.drawCircle(w - 13 * dp, 13 * dp, 9 * dp, p); Tracos.faz(cv, p, if (estado == 1) Tracos.OK else Tracos.LIXO, w - 13 * dp, 13 * dp, 11.5f * dp, -1, 1.7f * dp) } }
}

/** Recap: resumo de evento. Primeiro os pedidos, depois a escolha dos takes que ficaram de fora, e o vídeo abre na edição manual. */
class Resumo(private val a: Main) {
    private val p = Pedido(); private val meios = ArrayList<Pair<Meio, Boolean>>(); private var durMusica = 0.0; private var usaTrocas = false; private var grupo = 0; private var provas: Provas? = null; private val fitas = HashMap<Int, List<Bitmap>>(); private var fitasDe = ""; private val vivos = HashMap<Int, CromoVivo>(); private var rola: ScrollView? = null
    private val dur = listOf(15.0, 30.0, 60.0, 90.0, 9999.0); private fun d(x: Int) = a.d(x)
    fun pausa() { cine?.pausa() }
    fun fecha() { provas?.para(); provas = null; cine?.fecha(); cine = null }
    private fun LinearLayout.fichas(nomes: List<String>, atual: Int, faz: (Int) -> Unit) = addView(a.linha { nomes.forEachIndexed { i, n -> addView(a.botao(n, BOTAO, if (i == atual) CLARO else FRACO) { faz(i) }.apply { textSize = 13.5f; minHeight = d(42); setPadding(d(3), d(6), d(3), d(6)); if (i == atual) background = a.vidro(true) }, a.lp(0, a.CABE, 1f, if (i == 0) 0 else 7)) } }, a.lp(a.TUDO, a.CABE, 0f, 0, 8))
    private fun LinearLayout.titulo(s: String) = addView(a.titulo(s, 18f), a.lp(a.TUDO, a.CABE, 0f, 2, 22, 0, 2))
    private fun LinearLayout.nota(s: String) = addView(a.texto(s, 13f, FRACO), a.lp(a.TUDO, a.CABE, 0f, 3, 7, 3))

    // ---------- pedidos ----------
    fun abre() { cine?.fecha(); cine = null; a.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); val y = rola?.scrollY ?: 0; vivos.clear(); val col = a.coluna { setPadding(d(16), d(6), d(16), d(24)) }
        val nv = meios.count { !it.second }; val nf = meios.size - nv; val total = meios.filter { !it.second }.sumOf { it.first.dur }
        col.addView(a.grupo(a.opcaoSeta(Tracos.GALERIA, "Vídeos e fotos do evento", if (meios.isEmpty()) "Escolha todos de uma vez" else listOfNotNull(if (nv > 0) "$nv ${if (nv == 1) "vídeo" else "vídeos"} · ${a.tempo(total)}" else null, if (nf > 0) "$nf ${if (nf == 1) "foto" else "fotos"}" else null).joinToString(" · ") + " · toque para adicionar") { pegaMeios() }, a.opcaoSeta(Tracos.MUSICA, "Música", if (p.musica.isEmpty()) "Os cortes seguem a batida dela" else "${p.nomeMusica} · ${a.tempo(durMusica)}") { pegaMusica() }), a.lp(a.TUDO, a.CABE))
        if (meios.isNotEmpty()) col.addView(HorizontalScrollView(a).apply { isHorizontalScrollBarEnabled = false; addView(a.linha { for ((m, foto) in meios.toList()) addView(Quadrinho(a, Momento(0, m.fonte, 0, min(1.0, m.dur / 2), 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, FloatArray(0), foto), m.w.toFloat() / max(1, m.h)).apply { contentDescription = "Tirar este take"; setOnClickListener { android.app.AlertDialog.Builder(a).setMessage("Tirar este take do recap?").setPositiveButton("Tirar") { _, _ -> meios.removeAll { it.first.fonte == m.fonte }; abre() }.setNegativeButton("Voltar", null).show() } }, a.lp(a.CABE, a.CABE, 0f, 0, 0, 7)) }) }, a.lp(a.TUDO, a.CABE, 0f, 0, 10))
        col.titulo("Duração"); col.fichas(listOf("15 s", "30 s", "1 min", "1:30", "Música"), dur.indexOf(p.alvo)) { p.alvo = dur[it]; abre() }
        col.titulo("Ritmo dos cortes"); col.addView(a.cartoes(listOf(Triple(23, Ritmo.BPM.nome, "Sempre no mesmo passo"), Triple(22, Ritmo.DINAMICO.nome, "Acelera com a música"), Triple(24, Ritmo.MISTO.nome, "Rápidos e planos longos")), Ritmo.values().indexOf(p.ritmo), 46) { p.ritmo = Ritmo.values()[it]; abre() }, a.lp(a.TUDO, a.CABE, 0f, 0, 8))
        if (p.ritmo == Ritmo.BPM) { val qs = listOf(0, 1, 2, 4); col.nota("Trocar de take a cada"); col.fichas(listOf("Automático", "1 batida", "2 batidas", "4 batidas"), qs.indexOf(p.passo)) { p.passo = qs[it]; abre() } }
        fun ligaTrocas(on: Boolean) { usaTrocas = on; if (on && p.transicoes.isEmpty()) p.transicoes = Trocas.LISTA.indices.filter { it > 0 && Trocas.LISTA[it].grupo == Trocas.GRUPOS[1] }.take(3); if (!on) p.sons = false }
        col.addView(a.grupo(*listOfNotNull(a.opcao(Tracos.TROCA, "Transições", if (usaTrocas) (if (p.transicoes.isEmpty()) "Escolha os estilos aqui embaixo" else "${p.transicoes.size} ${if (p.transicoes.size == 1) "estilo escolhido" else "estilos misturados"}") else "Desligado, é tudo corte seco", usaTrocas) { ligaTrocas(!usaTrocas); abre() },
            a.opcao(Tracos.SOM, "Efeitos sonoros", if (p.sons) "Um som em cada transição, junto com a música" else if (usaTrocas) "Som de passagem em cada transição" else "Liga as transições junto", p.sons) { p.sons = !p.sons; if (p.sons && !usaTrocas) ligaTrocas(true); abre() }, if (p.sons) a.desliza(Tracos.VOLUME, "Volume dos efeitos", p.volSons / 50.0 - 1, { "%.0f%%".format((it + 1) * 50) }) { v, _ -> p.volSons = Math.round((v + 1) * 50).toInt() } else null).toTypedArray()), a.lp(a.TUDO, a.CABE, 0f, 0, 18)); if (usaTrocas) trocas(col)
        col.addView(a.maisOpcoes("recap", "Mais opções", "Formato do vídeo, 3 telas, zoom e som dos takes") { abre() }, a.lp(a.TUDO, a.CABE, 0f, 0, 18)); val mais = a.abertas("recap"); if (mais) {
        col.titulo("Formato"); col.fichas(listOf("9:16", "4:5", "1:1", "16:9"), p.formato - 1) { p.formato = it + 1; abre() }
        col.addView(a.grupo(a.opcao(Tracos.FORMATO, "Deitados em 3 telas", "Take horizontal vira três faixas no vídeo em pé", p.tresTelas) { p.tresTelas = !p.tresTelas; abre() }, a.opcao(Tracos.ZOOM, "Zoom leve em alguns planos", "Dá vida aos planos mais parados", p.zoom) { p.zoom = !p.zoom; abre() }, a.opcao(Tracos.VOLUME, "Som dos takes ao fundo", "Baixinho, por baixo da música", p.somDosTakes) { p.somDosTakes = !p.somDosTakes; abre() }), a.lp(a.TUDO, a.CABE, 0f, 0, 16))
        }
        val sc = ScrollView(a).apply { addView(col) }; rola = sc; val pode = meios.size > 0
        a.mostra(a.coluna { addView(a.linha(Redondo(a, Tracos.DESFAZ + 100, "Voltar").apply { setOnClickListener { sai() } }, a.coluna(a.titulo("Recap", 24f), a.texto("Resumo de evento no ritmo da música", 13f, FRACO))) { setPadding(d(6), d(8), d(14), d(8)); getChildAt(1).layoutParams = a.lp(0, a.CABE, 1f, 4) }, a.lp(a.TUDO, a.CABE)); addView(sc, a.lp(a.TUDO, 0, 1f)); addView(a.botao("◆  Criar o recap", if (pode) LARANJA else BOTAO, if (pode) CLARO else FRACO) { cria() }, a.lp(a.TUDO, a.CABE, 0f, 16, 8, 16, 14)) }) { sai() }; sc.post { sc.scrollTo(0, y) } }
    private fun sai() { fecha(); a.inicio() }
    private fun pegaMeios() { val c = a.applicationContext; a.traz(4, "video/*", "image/*") { us -> a.demora("Trazendo os arquivos", { us.mapIndexedNotNull { i, u -> Tarefa.avisa(100 * i / us.size, "${i + 1} de ${us.size}"); try { if (Traz.ehFoto(c, u)) Traz.foto(c, u) to true else Traz.video(c, u).let { if (it.w > 0) it to false else null } } catch (e: IOException) { null } } }, { l -> for (x in l) if (meios.none { it.first.fonte == x.first.fonte }) meios += x; Miniaturas.aoChegar = { rola?.let(::redesenha) }; fitasDe = ""; abre(); if (l.size < us.size) a.avisa("${us.size - l.size} arquivos não abriram e ficaram de fora.") }, { e -> abre(); a.falhou(e) }) } }
    private fun redesenha(v: View) { if (v is Quadrinho) v.invalidate(); if (v is android.view.ViewGroup) for (i in 0 until v.childCount) redesenha(v.getChildAt(i)) }
    private fun pegaMusica() { val c = a.applicationContext; a.traz(4, "audio/*", "video/*", varios = false) { us -> a.demora("Abrindo a música", { Tarefa.avisa(-1, "Lendo o som…"); val u = us[0].toString(); val x = Discoteca.agora(c, u); if (x.quadros < TAXA * 6) throw IOException("Essa música é curta demais."); Triple(u, Transcreve.nome(c, us[0]).substringBeforeLast('.'), x.quadros / TAXA.toDouble()) }, { (u, n, t) -> p.musica = u; p.nomeMusica = n; durMusica = t; abre() }, { e -> abre(); a.falhou(e) }) } }

    private fun trocas(col: LinearLayout) { col.addView(a.desliza(Tracos.TROCA, "Uma transição", (p.aCada - 1.0) / 11 * 2 - 1, { v -> cada(v).let { if (it == 1) "em todo corte" else "a cada $it takes" } }, padrao = 3.0 / 11 * 2 - 1) { v, _ -> p.aCada = cada(v) }.also { it.background = a.vidro(false, 14) }, a.lp(a.TUDO, a.CABE, 0f, 0, 10))
        col.nota("Toque em quantos estilos quiser: ele vai misturando. Depois dá para trocar qualquer uma na edição manual.")
        col.addView(HorizontalScrollView(a).apply { isHorizontalScrollBarEnabled = false; addView(a.linha { Trocas.GRUPOS.forEachIndexed { k, n -> val q = p.transicoes.count { Trocas.LISTA[it].grupo == n }; addView(a.botao(if (q > 0) "$n · $q" else n, BOTAO, if (k == grupo) CLARO else FRACO) { grupo = k; abre() }.apply { textSize = 13.5f; minHeight = d(38); setPadding(d(13), d(5), d(13), d(5)); if (k == grupo) background = a.vidro(true) }, a.lp(a.CABE, a.CABE, 0f, if (k == 0) 0 else 7)) } }) }, a.lp(a.TUDO, a.CABE, 0f, 0, 10))
        val ts = Trocas.LISTA.indices.filter { it > 0 && Trocas.LISTA[it].grupo == Trocas.GRUPOS[grupo] }; for (k in ts.indices step 4) col.addView(a.linha { setGravity(Gravity.TOP); for (z in k until k + 4) { val t = ts.getOrNull(z); if (t == null) addView(View(a), a.lp(0, 1, 1f, if (z == k) 0 else 8)) else addView(CromoVivo(a, Trocas.LISTA[t].nome, t in p.transicoes).apply { vivos[t] = this; fitas[t]?.let { fotos = it }; setOnClickListener { p.transicoes = if (t in p.transicoes) p.transicoes - t else p.transicoes + t; abre() } }, a.lp(0, a.CABE, 1f, if (z == k) 0 else 8)) } }, a.lp(a.TUDO, a.CABE, 0f, 0, 9))
        col.addView(a.linha { addView(a.botao(if (ts.all { it in p.transicoes }) "Tirar todas daqui" else "Marcar todas daqui") { p.transicoes = if (ts.all { it in p.transicoes }) p.transicoes - ts.toSet() else (p.transicoes + ts).distinct(); abre() }.apply { textSize = 14f }, a.lp(0, a.CABE, 1f)); addView(a.botao("Limpar tudo", BOTAO, FRACO) { p.transicoes = emptyList(); abre() }.apply { textSize = 14f }, a.lp(0, a.CABE, 1f, 8)) }, a.lp(a.TUDO, a.CABE, 0f, 0, 10)); amostras(0) }
    private fun cada(v: Double) = Math.round((v + 1) / 2 * 11).toInt() + 1
    /** as amostras usam dois takes do próprio evento */
    private fun amostras(tenta: Int) { if (!usaTrocas) return; fun foto(i: Int): Bitmap? = meios.getOrNull(i)?.let { (m, f) -> Miniaturas.pega(a, Peca(0, if (f) Tipo.FOTO else Tipo.VIDEO).also { it.fonte = m.fonte }, min(1.0, m.dur / 2)) }
        val ch = "${meios.size} ${meios.firstOrNull()?.first?.fonte}"; if (ch == fitasDe && (provas != null || fitas.size >= Trocas.LISTA.size - 1)) return; val x = foto(0); val y = foto(meios.size / 2); if ((x == null || y == null) && meios.isNotEmpty() && tenta < 12) { rola?.postDelayed({ amostras(tenta + 1) }, 250); return }
        val nada = { c: Int -> Bitmap.createBitmap(IntArray(64) { c }, 8, 8, Bitmap.Config.ARGB_8888) }; fitas.clear(); fitasDe = ch; provas?.para(); provas = Provas(x ?: nada(0xFF8A430C.toInt()), y ?: nada(0xFF3D4047.toInt())) { k, l -> fitas[k] = l; vivos[k]?.fotos = l } }

    // ---------- assistir, ouvir e escolher ----------
    private var musica: Musica? = null; private var musicaDe = ""; private var ms: List<Momento> = emptyList(); private var plano: Recap.Plano? = null
    private fun mapa() = meios.associate { it.first.fonte to it.first }
    private fun cria() { if (meios.isEmpty()) { a.avisa("Escolha os vídeos do evento primeiro."); return }; if (usaTrocas && p.transicoes.isEmpty()) { a.avisa("Escolha pelo menos um estilo de transição, ou desligue as transições."); return }
        val ped = Pedido().also { it.alvo = if (p.alvo > 9000 && p.musica.isEmpty()) 60.0 else p.alvo; it.ritmo = p.ritmo; it.passo = p.passo; it.formato = p.formato; it.tresTelas = p.tresTelas; it.zoom = p.zoom; it.somDosTakes = p.somDosTakes; it.transicoes = if (usaTrocas) p.transicoes else emptyList(); it.aCada = p.aCada; it.sons = p.sons && usaTrocas; it.volSons = p.volSons; it.musica = p.musica; it.nomeMusica = p.nomeMusica }; pedido = ped
        val c = a.applicationContext; val l = meios.toList(); val tot = l.sumOf { if (it.second) .4 else it.first.dur }; val velha = musica.takeIf { musicaDe == p.musica && p.musica.isNotEmpty() }; provas?.para(); provas = null
        a.demora("Montando o recap", { val mu = velha ?: if (ped.musica.isEmpty()) Musica.parada(ped.alvo + 5) else { Tarefa.avisa(0, "Ouvindo a música…"); Batida.ouve(Discoteca.agora(c, ped.musica)) { Tarefa.avisa((it * 8).toInt(), "Ouvindo a música…") } }
            val qd = l.mapIndexed { i, (m, foto) -> Triple(m, foto, Olheiro.quando(c, m, foto, i)) }; val sem = qd.count { it.third < 0 }; val ord = if (sem == 0) qd.sortedBy { it.third } else qd   // sem a data de todos, vale a ordem em que foram escolhidos
            var feito = 0.0; val t0 = System.nanoTime(); val ts = ArrayList<Tomada>(); for ((i, x) in ord.withIndex()) { val d = if (x.second) .4 else x.first.dur; fun diz(k: Double) { val g = (feito + d * k) / tot; val gasto = (System.nanoTime() - t0) / 1e9; val falta = gasto / max(.01, g) * (1 - g); Tarefa.avisa(8 + (g * 90).toInt(), "Assistindo o take ${i + 1} de ${ord.size}" + if (gasto > 6 && falta > 4) " · faltam " + (if (falta > 90) "uns ${Math.round(falta / 60)} min" else "${(Math.round(falta / 5) * 5).coerceAtLeast(5)} s") else "") }; diz(0.0); try { ts += Olheiro.olha(c, x.first, i.toLong(), ::diz) } catch (e: IOException) { if (ord.size == 1) throw e }; feito += d }
            Tarefa.avisa(99, "Escolhendo os melhores momentos…"); val mo = Recap.momentos(ts); if (mo.isEmpty()) throw IOException("Não achei nenhum momento nítido e estável nesses vídeos."); Triple(mu, mo, Recap.planeja(mo, mu, ped)) },
            { (mu, mo, pl) -> musica = mu; musicaDe = ped.musica; ms = mo; plano = pl; dentro.clear(); dentro += pl.momentos.map { it.id }; fora.clear(); lista = mo.filter { it.id !in dentro }.sortedWith(compareBy({ it.tomada }, { it.pico })); aba = if (lista.isEmpty()) 1 else 0; vez = 0; escolha() }, { e -> abre(); a.falhou(e) }) }
    private var pedido = Pedido()

    // ---------- takes que ficaram de fora ----------
    private val dentro = LinkedHashSet<Int>(); private val fora = HashSet<Int>(); private var lista: List<Momento> = emptyList(); private var aba = 0; private var vez = 0; private var cine: Cinema? = null; private val ver = Filme(); private var mold: Moldura? = null; private var pintaTudo: (() -> Unit)? = null
    private fun daAba(): List<Momento> = if (aba == 0) lista else plano!!.momentos
    @SuppressLint("ClickableViewAccessibility")
    private fun escolha() { cine?.fecha(); a.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); val cn = Cinema(a); cine = cn; cn.aoParar = { cn.post { if (cine === cn) { cn.vai(0.0); cn.toca() } } }; val md = Moldura(a, ver, cn); mold = md; val fita = a.linha { setPadding(d(14), 0, d(14), 0) }; val hs = HorizontalScrollView(a).apply { isHorizontalScrollBarEnabled = false; addView(fita) }; val conta = a.texto("", 13f, FRACO).apply { gravity = Gravity.CENTER }; val abas = a.linha {}; val vai = a.botao("", LARANJA) { monta() }; val qs = ArrayList<Quadrinho>(); Miniaturas.aoChegar = { for (q in qs) q.invalidate() }
        val sim = Redondo(a, Tracos.OK, "Colocar no vídeo", true); val nao = Redondo(a, Tracos.LIXO, "Deixar de fora", true)
        fun estado(m: Momento) = if (m.id in dentro) 1 else if (m.id in fora) 2 else 0
        fun pinta() { val l = daAba(); val m = l.getOrNull(vez); qs.forEachIndexed { i, q -> q.on = i == vez; q.estado = estado(l[i]) }; sim.ligado = m != null && m.id in dentro; conta.text = if (m == null) "Nenhum take aqui" else "${vez + 1} de ${l.size}  ·  " + listOfNotNull(if (m.nitidez > .42) "bem nítido" else if (m.nitidez > .30) "nítido" else "foco suave", if (m.foto) "foto" else if (m.calma > .75) "firme" else if (m.calma < .35) "câmera mexida" else null, if (m.rostos >= .9) "gente de frente" else if (m.rostos > .3) "um rosto" else null).joinToString(" · ")
            val n = dentro.size; val novos = lista.count { it.id in dentro }; val tirados = plano!!.momentos.count { it.id !in dentro }; vai.text = "◆  Montar com $n takes" + (if (novos + tirados > 0) "  (" + listOfNotNull(if (novos > 0) "+$novos" else null, if (tirados > 0) "−$tirados" else null).joinToString(" ") + ")" else "")
            abas.removeAllViews(); listOf("Ficaram de fora · ${lista.size}", "No vídeo · ${plano!!.momentos.size}").forEachIndexed { i, s -> abas.addView(a.botao(s, BOTAO, if (i == aba) CLARO else FRACO) { if (aba != i) { aba = i; vez = 0; pintaTudo?.invoke() } }.apply { textSize = 14f; minHeight = d(40); if (i == aba) background = a.vidro(true) }, a.lp(0, a.CABE, 1f, if (i == 0) 0 else 8)) } }
        fun mostraTake() { val m = daAba().getOrNull(vez); ver.principal.clear(); if (m != null) { val me = mapa()[m.fonte]!!; ver.meios[m.fonte] = me; ver.principal += ver.nova(if (m.foto) Tipo.FOTO else Tipo.VIDEO).apply { fonte = m.fonte; mudo = true; if (m.foto) ate = 3.0 else { val x = max(1.6, m.ate - m.de); de = max(0.0, min(m.de, m.pico - .8)); ate = min(me.dur, de + x) } } }; ver.arruma(); md.requestLayout(); cn.pausa(); cn.mostra(ver, 0.0); cn.vai(0.0); if (m != null && !m.foto) cn.toca(); qs.getOrNull(vez)?.let { q -> hs.post { hs.smoothScrollTo(max(0, q.left - (hs.width - q.width) / 2), 0) } }; pinta() }
        fun troca(k: Int) { val l = daAba(); if (l.isEmpty()) return; vez = k.coerceIn(0, l.size - 1); mostraTake() }
        fun marca(por: Boolean) { val l = daAba(); val m = l.getOrNull(vez) ?: return; if (!por && dentro.size <= 1 && m.id in dentro) { a.avisa("Precisa sobrar pelo menos um take."); return }; if (por) { dentro += m.id; fora -= m.id } else { dentro -= m.id; fora += m.id }; if (vez < l.size - 1) troca(vez + 1) else pinta() }
        sim.setOnClickListener { marca(true) }; nao.setOnClickListener { marca(false) }
        pintaTudo = { fita.removeAllViews(); qs.clear(); daAba().forEachIndexed { i, m -> val me = mapa()[m.fonte]!!; val q = Quadrinho(a, m, me.w.toFloat() / max(1, me.h)); q.contentDescription = "Take ${i + 1}"; q.setOnClickListener { troca(i) }; qs += q; fita.addView(q, a.lp(a.CABE, a.CABE, 0f, if (i == 0) 0 else 7)) }; mostraTake() }
        var x0 = 0f; md.setOnTouchListener { _, e -> if (e.actionMasked == MotionEvent.ACTION_DOWN) x0 = e.x else if (e.actionMasked == MotionEvent.ACTION_UP) { val z = e.x - x0; if (abs(z) > 50 * a.dp) troca(vez + if (z < 0) 1 else -1) else if (cn.tocando) cn.pausa() else cn.toca() }; true }
        a.mostra(a.coluna { addView(a.linha(Redondo(a, Tracos.DESFAZ + 100, "Voltar").apply { setOnClickListener { abre() } }, a.titulo("Takes", 22f), nao, sim) { setPadding(d(6), d(6), d(12), d(4)); getChildAt(1).layoutParams = a.lp(0, a.CABE, 1f, 4); getChildAt(3).layoutParams = a.lp(a.CABE, a.CABE, 0f, 8) }, a.lp(a.TUDO, a.CABE)); addView(abas, a.lp(a.TUDO, a.CABE, 0f, 14, 2, 14, 8)); addView(md, a.lp(a.TUDO, 0, 1f, 14, 0, 14)); addView(conta, a.lp(a.TUDO, a.CABE, 0f, 14, 9, 14, 9)); addView(hs, a.lp(a.TUDO, a.CABE)); addView(vai, a.lp(a.TUDO, a.CABE, 0f, 16, 12, 16, 14)) }) { abre() }; pintaTudo?.invoke() }

    /** a lista fechou: a música decide de novo cada corte e o vídeo abre na edição manual */
    private fun monta() { val mu = musica!!; val pl = plano!!; val igual = dentro == pl.momentos.map { it.id }.toSet(); val x = if (igual) pl else Recap.refaz(ms.filter { it.id in dentro }, mu, pedido); val f = try { Recap.monta(x, mu, pedido, mapa(), pedido.musica.isNotEmpty(), somDa = { k -> when (Trocas.LISTA[k].grupo) { "Digital" -> 13; "Luz" -> 11; "3D", "Dissolver" -> 1; else -> 0 } }) } catch (e: Throwable) { a.falhou(e); return }; f.nome = "Recap " + java.text.SimpleDateFormat("dd/MM HH:mm", java.util.Locale.US).format(java.util.Date()); if (pedido.musica.isNotEmpty()) f.meios[pedido.musica] = Meio(pedido.musica, 0, 0, durMusica, 30, true); fecha(); a.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); a.recebeProjeto(f); a.avisa("Recap pronto: ${x.momentos.size} takes em ${a.tempo(f.total)}. Ajuste o que quiser e exporte.") }
}
