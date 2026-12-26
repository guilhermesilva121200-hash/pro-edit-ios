package br.proedit

import android.app.Application
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        val antes = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try { File(filesDir, "erro.txt").writeText(relato(e)) } catch (_: Throwable) {}
            antes?.uncaughtException(t, e)
        }
    }
    companion object {
        fun relato(e: Throwable): String {
            val w = StringWriter(); e.printStackTrace(PrintWriter(w))
            return "Pro Edit 1.1 | ${Build.MANUFACTURER} ${Build.MODEL} | Android ${Build.VERSION.RELEASE} (${Build.VERSION.SDK_INT}) | ${Build.HARDWARE}\n$w".take(12000)
        }
    }
}

class Parado : RuntimeException("parado pela pessoa")

/** Um trabalho demorado de cada vez (baixar, transcrever, exportar). */
object Tarefa {
    @Volatile var rodando = false; private set
    @Volatile var titulo = ""; private set
    @Volatile var detalhe = ""
    @Volatile var pct = -1
    @Volatile var parar = false; private set
    @Volatile var aoParar: (() -> Unit)? = null
    var escuta: (() -> Unit)? = null
    private val tela = Handler(Looper.getMainLooper())

    fun avisa(p: Int, d: String = detalhe) { if (parar) throw Parado(); if (p != pct || d != detalhe) { pct = p; detalhe = d; tela.post { escuta?.invoke() } } }
    fun cancela() { parar = true; try { aoParar?.invoke() } catch (_: Throwable) {} }

    /** faz() roda fora da tela; pronto() e falhou() voltam para a tela */
    fun <T> comeca(c: Context, nome: String, faz: () -> T, pronto: (T) -> Unit, falhou: (Throwable) -> Unit) {
        if (rodando) return
        rodando = true; parar = false; titulo = nome; detalhe = ""; pct = -1; aoParar = null
        val app = c.applicationContext
        try { Novo.iniciaServico(app, Intent(app, Trabalho::class.java)) } catch (_: Throwable) {}   // sem o aviso o trabalho segue, só fica menos protegido em segundo plano
        val trava = (app.getSystemService(Context.POWER_SERVICE) as PowerManager).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "proedit:trabalho")
        Thread({
            trava.acquire(3 * 60 * 60 * 1000L)
            var r: T? = null; var erro: Throwable? = null
            try { r = faz() } catch (e: Throwable) { erro = if (parar) Parado() else e }
            try { trava.release() } catch (_: Throwable) {}
            tela.post {
                rodando = false; aoParar = null; Trabalho.vivo?.encerra()
                val e = erro; @Suppress("UNCHECKED_CAST") if (e != null) falhou(e) else pronto(r as T)
            }
        }, "trabalho").start()
    }
}

class Trabalho : Service() {
    override fun onBind(i: Intent?): IBinder? = null
    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        vivo = this
        val abre = PendingIntent.getActivity(this, 0, Intent(this, Main::class.java), PendingIntent.FLAG_IMMUTABLE)
        startForeground(1, Novo.aviso(this, Tarefa.titulo).setContentIntent(abre).build())
        if (!Tarefa.rodando) encerra()
        return START_NOT_STICKY
    }
    fun encerra() { stopForeground(true); stopSelf(); vivo = null }
    companion object { var vivo: Trabalho? = null }
}
