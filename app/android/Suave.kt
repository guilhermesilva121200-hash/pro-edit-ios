package br.proedit

import android.opengl.GLES11Ext
import android.opengl.GLES20
import java.nio.ByteBuffer
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Inventa o quadro que faltou entre dois quadros do vídeo. Para cada pedacinho procura para onde ele andou (primeiro na imagem bem pequena, depois refinando)
 *  e monta o meio do caminho puxando os dois quadros para lá. Tudo na placa de vídeo. */
class Suave(private val p: Placa) {
    fun usa(nome: String, t: IntArray) { p.tela(nome, t[2], t[3]) }
    /** guarda o quadro atual em pé, no máximo do tamanho da saída */
    fun copia(i: Imagem, nome: String): IntArray { val e = min(1.0, max(p.largura, p.altura).toDouble() / max(i.w, i.h)); val o = p.tela(nome, (i.w * e / 2).roundToInt() * 2, (i.h * e / 2).roundToInt() * 2); p.alvo(o); GLES20.glDisable(GLES20.GL_BLEND)
        p.usa(p.prog("ergue${i.ext}") { (if (i.ext) "#extension GL_OES_EGL_image_external : require\n" else "") + "precision highp float; varying vec2 u; uniform ${if (i.ext) "samplerExternalOES" else "sampler2D"} s; uniform mat3 m; void main(){ gl_FragColor = vec4(texture2D(s, (m * vec3(u, 1.)).xy).rgb, 1.); }" })
        p.tex(0, "s", if (i.ext) GLES11Ext.GL_TEXTURE_EXTERNAL_OES else GLES20.GL_TEXTURE_2D, i.id); GLES20.glUniformMatrix3fv(p.lu("m"), 1, false, p.mapa(Placa.NEUTRA, i), 0); p.desenha(p.toda); return o }
    private fun reduz(x: IntArray, nome: String, w0: Int, h0: Int): List<IntArray> { var a = x; while (a[2] >= w0 * 2) { val b = p.tela("$nome m${a[2]}", a[2] / 2, a[3] / 2); p.passa4(a, b); a = b }; val l = ArrayList<IntArray>(); var w = w0; var h = h0; for (k in 0 until NIVEIS) { val b = p.tela("$nome n$k", w, h); p.passa4(a, b); l += b; a = b; w = max(8, w / 2); h = max(8, h / 2) }; return l }
    private val ler = "vec2 D(vec4 c){ return (vec2(c.r * 65280. + c.g * 255., c.b * 65280. + c.a * 255.) / 65535. - .5) * .8; } vec4 E(vec2 v){ vec2 k = floor(clamp(v / .8 + .5, 0., 1.) * 65535. + .5); vec2 a = floor(k / 256.); return vec4(a.x, k.x - a.x * 256., a.y, k.y - a.y * 256.) / 255.; }\n"
    // diferença entre o pedacinho do primeiro quadro, andando para trás, e o do segundo, andando para a frente
    private val custo = "float C(vec2 v){ vec2 p = u - v * t; vec2 q = u + v * (1. - t); float s = 0.; for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) { vec2 o = vec2(float(x), float(y)) * px * 1.5; vec3 d = abs(texture2D(a, p + o).rgb - texture2D(b, q + o).rgb); s += min(d.r + d.g + d.b, .9); } vec2 f = max(max(-p, p - 1.), max(-q, q - 1.)); return s + step(0., max(f.x, f.y)) * 1.5; }\n"
    fun meio(a: IntArray, b: IntArray, t: Double, nome: String): IntArray {
        GLES20.glDisable(GLES20.GL_BLEND); val e = 480.0 / max(a[2], a[3]); val w0 = min(a[2], (a[2] * e).roundToInt()); val h0 = min(a[3], (a[3] * e).roundToInt()); val la = reduz(a, "fa", w0, h0); val lb = reduz(b, "fb", w0, h0); var antes: IntArray? = null
        for (k in NIVEIS - 1 downTo 0) { val x = la[k]; val y = lb[k]; val o = p.tela("fluxo$k", x[2], x[3]); p.alvo(o); GLES20.glDisable(GLES20.GL_BLEND); val pai = antes
            if (pai == null) { p.usa(p.prog("anda0") { "precision highp float; varying vec2 u; uniform sampler2D a; uniform sampler2D b; uniform vec2 px; uniform float t;\n$ler$custo void main(){ vec2 m = vec2(0.); float c = C(m) - .06; for (int y = -6; y <= 6; y++) for (int x = -6; x <= 6; x++) { vec2 v = vec2(float(x), float(y)) * px; float d = C(v) + length(vec2(float(x), float(y))) * .012; if (d < c) { c = d; m = v; } } gl_FragColor = E(m); }" }) }
            else { p.usa(p.prog("anda1") { "precision highp float; varying vec2 u; uniform sampler2D a; uniform sampler2D b; uniform sampler2D f; uniform vec2 px; uniform vec2 pf; uniform float t;\n$ler$custo vec2 F(vec2 o){ return D(texture2D(f, (floor(u / pf) + .5 + o) * pf)); }\n" +
                "void main(){ vec2 m = F(vec2(0.)); vec2 g = m; float c = C(m) - .05; float d; vec2 v; for (int i = 0; i < 9; i++) { if (i < 8) { float w = float(i); vec2 o = i < 4 ? vec2(w < 1.5 ? w * 2. - 1. : 0., w > 1.5 ? w * 2. - 5. : 0.) : vec2(mod(w, 2.) * 2. - 1., w > 5.5 ? 1. : -1.); v = F(o); } else v = vec2(0.); d = C(v) + .01; if (d < c) { c = d; m = v; } }\n" +
                " g = m; for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) { v = g + vec2(float(x), float(y)) * px; d = C(v) + .012 * length(vec2(float(x), float(y))); if (d < c) { c = d; m = v; } } g = m; for (int i = 0; i < 4; i++) { float w = float(i); v = g + vec2(w < 1.5 ? w * 2. - 1. : 0., w > 1.5 ? w * 2. - 5. : 0.) * px * .5; d = C(v) + .008; if (d < c) { c = d; m = v; } } gl_FragColor = E(m); }" }); p.tex(2, "f", GLES20.GL_TEXTURE_2D, pai[1]); p.u("pf", 1.0 / pai[2], 1.0 / pai[3]) }
            p.tex(0, "a", GLES20.GL_TEXTURE_2D, x[1]); p.tex(1, "b", GLES20.GL_TEXTURE_2D, y[1]); p.u("px", 1.0 / x[2], 1.0 / x[3]); p.u("t", t); p.desenha(p.porBaixo)
            // tira os pedacinhos que discordam de todos os vizinhos
            var m = o; for (v in 0 until 2) { val z = p.tela("fluxo$k$v", x[2], x[3]); p.alvo(z); p.usa(p.prog("acalma") { "precision highp float; varying vec2 u; uniform sampler2D f; uniform vec2 px;\n$ler void main(){ vec2 v[9]; for (int i = 0; i < 9; i++) { float y = floor(float(i) / 3.); v[i] = D(texture2D(f, u + vec2(float(i) - y * 3. - 1., y - 1.) * px)); } vec2 m = v[4]; float c = 1e9; for (int i = 0; i < 9; i++) { float s = i == 4 ? -.0004 : 0.; for (int j = 0; j < 9; j++) s += distance(v[i], v[j]); if (s < c) { c = s; m = v[i]; } } gl_FragColor = E(m); }" }); p.tex(0, "f", GLES20.GL_TEXTURE_2D, m[1]); p.u("px", 1.0 / x[2], 1.0 / x[3]); p.desenha(p.porBaixo); m = z }
            antes = m }
        val f = antes!!; if (perdido(la[2], lb[2], t, f)) return if (t < .5) a else b
        val o = p.tela(nome, a[2], a[3]); p.alvo(o); p.usa(p.prog("junta meio") { "precision highp float; varying vec2 u; uniform sampler2D a; uniform sampler2D b; uniform sampler2D f; uniform vec2 pf; uniform float t;\n$ler vec2 F(vec2 g){ return D(texture2D(f, (g + .5) * pf)); }\n" +
            "void main(){ vec2 g = u / pf - .5; vec2 i = floor(g); vec2 r = g - i; vec2 v = mix(mix(F(i), F(i + vec2(1., 0.)), r.x), mix(F(i + vec2(0., 1.)), F(i + vec2(1., 1.)), r.x), r.y); vec2 p = u - v * t; vec2 q = u + v * (1. - t); vec3 x = texture2D(a, p).rgb; vec3 y = texture2D(b, q).rgb; float d = dot(abs(x - y), vec3(.34)); float e = 0.; for (int j = 0; j < 8; j++) { float w = float(j) * .785; vec2 o = vec2(cos(w), sin(w)) * pf * (j / 2 * 2 == j ? 1.2 : 2.6); e += dot(abs(texture2D(a, p + o).rgb - texture2D(b, q + o).rgb), vec3(.0425)); } float k = mix(t, step(.5, t), smoothstep(.10, .24, d) * (1. - smoothstep(.05, .11, e)));\n" +
            " vec2 fp = max(-p, p - 1.); vec2 fq = max(-q, q - 1.); if (max(fp.x, fp.y) > 0.) k = 1.; else if (max(fq.x, fq.y) > 0.) k = 0.; vec3 z = mix(texture2D(a, u).rgb, texture2D(b, u).rgb, t); gl_FragColor = vec4(mix(mix(x, y, k), z, smoothstep(.07, .16, e)), 1.); }" }); p.tex(0, "a", GLES20.GL_TEXTURE_2D, a[1]); p.tex(1, "b", GLES20.GL_TEXTURE_2D, b[1]); p.tex(2, "f", GLES20.GL_TEXTURE_2D, f[1]); p.u("pf", 1.0 / f[2], 1.0 / f[3]); p.u("t", t); p.desenha(p.porBaixo); return o }
    private var buf: ByteBuffer? = null
    /** os dois quadros não combinam nem depois de andar: é troca de cena, e aí não se inventa nada */
    private fun perdido(a: IntArray, b: IntArray, t: Double, f: IntArray): Boolean { val o = p.tela("sobra", 32, 32); p.alvo(o); p.usa(p.prog("sobra") { "precision highp float; varying vec2 u; uniform sampler2D a; uniform sampler2D b; uniform sampler2D f; uniform vec2 pf; uniform float t;\n$ler void main(){ vec2 v = D(texture2D(f, (floor(u / pf) + .5) * pf)); vec3 d = abs(texture2D(a, u - v * t).rgb - texture2D(b, u + v * (1. - t)).rgb); gl_FragColor = vec4(dot(d, vec3(.3333))); }" })
        p.tex(0, "a", GLES20.GL_TEXTURE_2D, a[1]); p.tex(1, "b", GLES20.GL_TEXTURE_2D, b[1]); p.tex(2, "f", GLES20.GL_TEXTURE_2D, f[1]); p.u("pf", 1.0 / f[2], 1.0 / f[3]); p.u("t", t); p.desenha(p.porBaixo); val q = buf ?: ByteBuffer.allocateDirect(4096).also { buf = it }; q.clear(); GLES20.glReadPixels(0, 0, 32, 32, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, q); var s = 0; for (i in 0 until 1024) s += q.get(4 * i).toInt() and 255; return s / 1024.0 / 255 > .13 }
    companion object { private const val NIVEIS = 4 }
}
