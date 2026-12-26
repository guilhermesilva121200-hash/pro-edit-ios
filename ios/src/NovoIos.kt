package br.proedit

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer

/** o que no Android era chamado por fora; no iPhone cada coisa tem o seu jeito */
object Novo {
    var relogio: () -> Long = { java.lang.System.nanoTime() }
    fun buscaExata(mp: MediaPlayer, ms: Int) = mp.seekTo(ms)
    fun iniciaServico(c: Context, i: Intent) {}
    /** pede que o próximo quadro gravado não dependa dos outros */
    fun quadroInteiro(e: android.media.MediaCodec) { val b = android.os.Bundle(); b.putInt("request-sync", 0); e.setParameters(b) }
    val sdk get() = 33
}
/** letra que inverte as cores do que está atrás */
val Negativo: android.graphics.Paint = android.graphics.Paint().also { it.inverte() }
