package br.proedit

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.view.View
import proedit.core.*
import java.io.File
import java.io.IOException
import kotlin.math.max
import kotlin.math.min

/** Edição leve: prévia em resolução menor e cópias pequenas dos vídeos (proxy). Só vale para a tela: a exportação usa sempre o arquivo original. */
object Leve {
    /** por quanto a resolução da prévia é dividida: 1 cheia, 2 metade, 4 um quarto */
    @Volatile var divide = 1; private set
    @Volatile var proxy = false; private set
    /** muda quando uma cópia fica pronta ou o proxy liga: quem está com o vídeo aberto troca de arquivo */
    @Volatile var versao = 0; private set
    private var pasta: File? = null; const val LADO = 540
    fun liga(c: Context) { if (pasta != null) return; pasta = File(c.applicationContext.cacheDir, "proxy").apply { mkdirs() }; val aj = c.getSharedPreferences("aj", 0); divide = aj.getInt("previa", 1).let { if (it == 2 || it == 4) it else 1 }; proxy = aj.getInt("proxy", 0) == 1 }
    fun poeDivide(c: Context, k: Int) { divide = k; c.getSharedPreferences("aj", 0).edit().putInt("previa", k).apply() }
    fun poeProxy(c: Context, on: Boolean) { proxy = on; versao++; c.getSharedPreferences("aj", 0).edit().putInt("proxy", if (on) 1 else 0).apply() }
    fun arq(fonte: String) = File(pasta, "%08x_%d.mp4".format(fonte.hashCode(), fonte.length))
    fun tem(fonte: String) = pasta != null && arq(fonte).length() > 1000
    /** o endereço que a prévia deve abrir */
    fun troca(fonte: String) = if (proxy && tem(fonte)) Uri.fromFile(arq(fonte)).toString() else fonte
    /** vale a pena para este vídeo? Os que já são pequenos ficam como estão */
    fun pesa(m: Meio) = min(m.w, m.h) > LADO * 5 / 4 && !m.fonte.startsWith("comp:") && m.dur < 1e8
    fun pesado(m: Meio) = min(m.w, m.h) > 1100 || min(m.w, m.h) >= 1000 && m.fps > 45
    fun videos(f: Filme): List<Meio> { val o = LinkedHashMap<String, Meio>(); fun v(g: Filme) { for (p in g.principal + g.camadas) { val s = g.miolo(p); if (s != null) v(s) else if (p.tipo == Tipo.VIDEO) g.meios[p.fonte]?.let { o[p.fonte] = it } } }; v(f); return o.values.toList() }
    fun faltam(f: Filme) = videos(f).filter { pesa(it) && !tem(it.fonte) }
    fun faz(c: Context, ms: List<Meio>) { liga(c); val livre = pasta!!.usableSpace; if (livre in 1..300_000_000L) throw IOException("Falta espaço no celular para criar os arquivos leves."); for ((i, m) in ms.withIndex()) { val f = Filme(); f.meios[m.fonte] = m; f.principal += f.nova(Tipo.VIDEO).apply { fonte = m.fonte; ate = m.dur; mudo = true }; val t = File(arq(m.fonte).path + ".part"); try { Revela(c, f, LADO, m.fps.coerceIn(24, 30), true, 5).copiaLeve(t, if (ms.size > 1) "Vídeo ${i + 1} de ${ms.size}" else "Fazendo a cópia leve"); if (!t.renameTo(arq(m.fonte))) throw IOException("Não consegui guardar a cópia leve.") } finally { t.delete() }; versao++ } }
    val ocupa get() = pasta?.listFiles()?.sumOf { it.length() } ?: 0L
    fun apaga() { pasta?.listFiles()?.forEach { it.delete() }; versao++ }
    /** cópia que ninguém abre há uma semana sai sozinha */
    fun limpa(c: Context) { liga(c); val v = System.currentTimeMillis() - 7L * 24 * 3600 * 1000; pasta?.listFiles()?.filter { it.lastModified() < v }?.forEach { it.delete() } }
}

/** botão da linha do tempo que diz como está a prévia e abre as opções dela */
@SuppressLint("ViewConstructor")
class BotaoLeve(c: Context) : View(c) { private val dp = resources.displayMetrics.density; private val p = Paint(Paint.ANTI_ALIAS_FLAG); init { atualiza() }
    private fun nome() = when (Leve.divide) { 2 -> "Prévia 1/2"; 4 -> "Prévia 1/4"; else -> "Prévia cheia" } + if (Leve.proxy) " · proxy" else ""
    fun atualiza() { contentDescription = "Qualidade da prévia"; requestLayout(); invalidate() }
    private fun letra() { p.textSize = 12 * dp; p.typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL); p.textAlign = Paint.Align.LEFT }
    override fun onMeasure(a: Int, b: Int) { letra(); setMeasuredDimension((p.measureText(nome()) + 46 * dp).toInt(), (34 * dp).toInt()) }
    override fun onDraw(cv: Canvas) { val w = width.toFloat(); val h = height.toFloat(); val on = Leve.divide > 1 || Leve.proxy; val r = h / 2; p.style = Paint.Style.FILL; p.color = -1; p.shader = LinearGradient(0f, 0f, w, h, if (on) 0xFF6B3610.toInt() else 0xFF2C2E33.toInt(), if (on) 0xFF3B2414.toInt() else 0xFF232529.toInt(), Shader.TileMode.CLAMP); cv.drawRoundRect(dp, dp, w - dp, h - dp, r, r, p); p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = 1.3f * dp; p.color = if (on) LARANJA else 0xFF55595F.toInt(); cv.drawRoundRect(dp, dp, w - dp, h - dp, r, r, p)
        // velocímetro: quanto mais leve, mais o ponteiro anda
        val x = 20 * dp; val y = h / 2 + 3.5f * dp; val q = 7.5f * dp; p.strokeCap = Paint.Cap.ROUND; p.strokeWidth = 1.8f * dp; p.color = if (on) LARANJA2 else CLARO; val k = android.graphics.Path(); for (i in 0..12) { val z = Math.PI + Math.PI * i / 12; val a = (x + q * Math.cos(z)).toFloat(); val b = (y + q * Math.sin(z)).toFloat(); if (i == 0) k.moveTo(a, b) else k.lineTo(a, b) }; cv.drawPath(k, p); val z = Math.PI + Math.PI * (when (Leve.divide) { 2 -> .62; 4 -> .85; else -> if (Leve.proxy) .62 else .3 }); cv.drawLine(x, y, (x + q * .72 * Math.cos(z)).toFloat(), (y + q * .72 * Math.sin(z)).toFloat(), p)
        p.style = Paint.Style.FILL; letra(); p.color = if (on) 0xFFFFD9B8.toInt() else CLARO; cv.drawText(nome(), 34 * dp, h / 2 + 4.3f * dp, p) } }
