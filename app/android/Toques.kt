package br.proedit

import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import proedit.core.*

/** Toca os efeitos sonoros na prévia do modo automático, por cima do vídeo */
class Toques { private val ts = HashMap<Int, AudioTrack>()
    private fun faixa(k: Int): AudioTrack = ts.getOrPut(k) { val p = Sonzinhos.som(k); val f = FloatArray(2 * p.quadros); p.le(0, p.quadros, f); val s = ShortArray(f.size) { (f[it] * 32767).toInt().coerceIn(-32768, 32767).toShort() }; AudioTrack(AudioManager.STREAM_MUSIC, TAXA, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT, s.size * 2, AudioTrack.MODE_STATIC).also { it.write(s, 0, s.size) } }
    /** deixa pronto antes, para o som não atrasar na primeira vez */
    fun prepara(ks: Set<Int>) { try { for (k in ks) faixa(k) } catch (_: Throwable) {} }
    fun toca(k: Int, volume: Double) { try { val t = faixa(k); t.stop(); t.reloadStaticData(); t.setVolume(volume.toFloat().coerceIn(0f, 1f)); t.play() } catch (_: Throwable) {} }
    fun cala() { for (t in ts.values) try { t.stop() } catch (_: Throwable) {} }
    fun solta() { for (t in ts.values) try { t.release() } catch (_: Throwable) {}; ts.clear() }
}
