package br.proedit

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.os.Build

/** O app é compilado contra a biblioteca do Android 6; o que veio depois é chamado por aqui. */
object Novo {
    var relogio: () -> Long = { System.nanoTime() }
    fun buscaExata(mp: MediaPlayer, ms: Int) {
        try { MediaPlayer::class.java.getMethod("seekTo", Long::class.javaPrimitiveType, Int::class.javaPrimitiveType).invoke(mp, ms.toLong(), 3) }   // 3 = SEEK_CLOSEST
        catch (e: NoSuchMethodException) { mp.seekTo(ms) }
    }
    fun iniciaServico(c: Context, i: Intent) { Context::class.java.getMethod("startForegroundService", Intent::class.java).invoke(c, i) }
    fun aviso(c: Context, texto: String): Notification.Builder {
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val k = Class.forName("android.app.NotificationChannel")
        val canal = k.getConstructor(String::class.java, CharSequence::class.java, Int::class.javaPrimitiveType).newInstance("trabalho", "Trabalho em andamento", 2)
        NotificationManager::class.java.getMethod("createNotificationChannel", k).invoke(nm, canal)
        val b = Notification.Builder::class.java.getConstructor(Context::class.java, String::class.java).newInstance(c, "trabalho") as Notification.Builder
        return b.setSmallIcon(android.R.drawable.stat_sys_download).setContentTitle("Pro Edit").setContentText(texto).setOngoing(true)
    }
    /** pede que o próximo quadro gravado não dependa dos outros */
    fun quadroInteiro(e: android.media.MediaCodec) { val b = android.os.Bundle(); b.putInt("request-sync", 0); try { e.setParameters(b) } catch (_: IllegalStateException) {} }
    val sdk get() = Build.VERSION.SDK_INT
}

/** letra que inverte as cores do que está atrás (Android 10 em diante); sem isso ela sai branca */
val Negativo: android.graphics.Paint = android.graphics.Paint().also { p ->
    try { val k = Class.forName("android.graphics.BlendMode"); val v = k.getField("DIFFERENCE").get(null); android.graphics.Paint::class.java.getMethod("setBlendMode", k).invoke(p, v) } catch (_: Throwable) {}
}
