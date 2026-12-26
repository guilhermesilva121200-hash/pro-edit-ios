package br.proedit

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.MotionEvent
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import kotlin.math.max
import kotlin.math.min

/** O vídeo que acabou de sair, no formato dele e no meio da tela. Um toque toca, outro pausa; a barra de baixo anda pelo vídeo. */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
class Exibe(c: Context, private val uri: Uri) : ViewGroup(c), TextureView.SurfaceTextureListener {
    private val dp = resources.displayMetrics.density; private var mp: MediaPlayer? = null; private var sup: Surface? = null; private var pronto = false; private var vw = 9; private var vh = 16; private var onde = 0; private var falhou = false; private var puxa = false; private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tex = TextureView(c).also { it.surfaceTextureListener = this }
    private val capa = object : View(c) { override fun onDraw(cv: Canvas) { val w = width.toFloat(); val h = height.toFloat(); if (w == 0f) return; val m = mp; val toca = tocando
        if (!toca && !puxa) { val r = min(34 * dp, w * .2f); p.style = Paint.Style.FILL; p.color = 0x99000000.toInt(); cv.drawCircle(w / 2, h / 2, r, p); if (falhou) { p.color = -1; p.textAlign = Paint.Align.CENTER; p.textSize = 13 * dp; cv.drawText("Abra pela galeria", w / 2, h / 2 + r + 22 * dp, p) }; p.color = -1; val k = android.graphics.Path(); k.moveTo(w / 2 - r * .28f, h / 2 - r * .42f); k.lineTo(w / 2 + r * .46f, h / 2); k.lineTo(w / 2 - r * .28f, h / 2 + r * .42f); k.close(); cv.drawPath(k, p) }
        if (pronto && m != null) { val t = max(1, m.duration); val x = w * min(1f, m.currentPosition.toFloat() / t); p.style = Paint.Style.FILL; p.color = 0x59FFFFFF; cv.drawRect(0f, h - 4 * dp, w, h, p); p.color = LARANJA; cv.drawRect(0f, h - 4 * dp, x, h, p) }; if (toca) postInvalidateDelayed(50) } }
    private val tocando get() = try { mp?.isPlaying == true } catch (_: IllegalStateException) { false }
    init { for (v in listOf(tex, capa)) { addView(v); v.outlineProvider = object : android.view.ViewOutlineProvider() { override fun getOutline(v: View, o: android.graphics.Outline) = o.setRoundRect(0, 0, v.width, v.height, 14 * dp) }; v.clipToOutline = true }; capa.contentDescription = "Tocar o vídeo pronto"; capa.setOnClickListener { alterna() }
        capa.setOnTouchListener { v, e -> if (e.actionMasked == MotionEvent.ACTION_DOWN) puxa = pronto && e.y > v.height - 34 * dp; if (!puxa) false else { val m = mp; if (m != null && pronto) { m.pause(); Novo.buscaExata(m, (m.duration * (e.x / max(1, v.width)).coerceIn(0f, 1f)).toInt()) }; if (e.actionMasked == MotionEvent.ACTION_UP || e.actionMasked == MotionEvent.ACTION_CANCEL) puxa = false; v.invalidate(); true } } }
    private fun alterna() { val m = mp ?: return; if (!pronto) return; try { if (m.isPlaying) m.pause() else m.start() } catch (_: IllegalStateException) {}; capa.contentDescription = if (tocando) "Pausar o vídeo pronto" else "Tocar o vídeo pronto"; capa.invalidate() }
    fun pausa() { try { if (mp?.isPlaying == true) mp?.pause() } catch (_: IllegalStateException) {}; capa.invalidate() }
    override fun onSurfaceTextureAvailable(s: SurfaceTexture, w: Int, h: Int) { val u = Surface(s); sup = u; val m = MediaPlayer(); mp = m; try { m.setDataSource(context, uri); m.setSurface(u)
        m.setOnVideoSizeChangedListener { _, x, y -> if (x > 0 && y > 0 && (vw != x || vh != y)) { vw = x; vh = y; requestLayout() } }; m.setOnPreparedListener { pronto = true; Novo.buscaExata(it, onde); capa.invalidate() }; m.setOnSeekCompleteListener { capa.invalidate() }; m.setOnErrorListener { _, _, _ -> pronto = false; falhou = true; capa.invalidate(); true }; m.prepareAsync() } catch (_: Exception) { falhou = true; capa.invalidate() } }
    override fun onSurfaceTextureSizeChanged(s: SurfaceTexture, w: Int, h: Int) {}
    override fun onSurfaceTextureUpdated(s: SurfaceTexture) {}
    override fun onSurfaceTextureDestroyed(s: SurfaceTexture): Boolean { onde = try { if (pronto) mp?.currentPosition ?: 0 else 0 } catch (_: IllegalStateException) { 0 }; pronto = false; mp?.release(); mp = null; sup?.release(); sup = null; return true }
    override fun onMeasure(a: Int, b: Int) { setMeasuredDimension(MeasureSpec.getSize(a), MeasureSpec.getSize(b)); val w = measuredWidth - (32 * dp).toInt(); val h = measuredHeight; val e = if (w <= 0 || h <= 0) 0f else min(w.toFloat() / vw, h.toFloat() / vh); for (v in listOf<View>(tex, capa)) v.measure(MeasureSpec.makeMeasureSpec(max(1, (vw * e).toInt()), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(max(1, (vh * e).toInt()), MeasureSpec.EXACTLY)) }
    override fun onLayout(m: Boolean, l: Int, t: Int, r: Int, b: Int) { for (v in listOf<View>(tex, capa)) { val x = (r - l - v.measuredWidth) / 2; val y = (b - t - v.measuredHeight) / 2; v.layout(x, y, x + v.measuredWidth, y + v.measuredHeight) } }
}
