package br.proedit

import android.graphics.Bitmap
import android.opengl.*
import android.view.Surface
import proedit.core.*
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** uma imagem pronta para a placa: quadro de vídeo (ext) ou foto. w e h já são os de quem olha, depois de girar */
class Imagem(val id: Int, val ext: Boolean, val st: FloatArray?, val gira: Int, val w: Int, val h: Int, val daPlaca: Boolean = false, val us: Long = 0, val ori: Imagem? = null)

object Efeito {
    /** nome e a conta que cada efeito faz com o ponto p (0 a 1, de cima para baixo). t = segundos, k = força */
    val LISTA = listOf("Nenhum" to "return le(p);",
        "Tremor" to "p = (p - .5) / (1. + .05 * k) + .5 + vec2(sin(t * 47.) + sin(t * 31.3), cos(t * 53.) + sin(t * 37.)) * .007 * k; return le(p);",
        "Batida" to "p = (p - .5) / (1. + .13 * k * exp(-6. * fract(t * 2.))) + .5; return le(p);",
        "Falha" to "float q = floor(t * 11.); float on = step(.45, h(vec2(q, 3.))); float l = floor(p.y * 22.); float d = (h(vec2(l, q)) - .5) * step(.72, h(vec2(l, q + 9.))) * .22 * k * on; float s = .010 * k * (.3 + on); return vec4(le(p + vec2(d + s, 0.)).r, le(p + vec2(d, 0.)).g, le(p + vec2(d - s, 0.)).b, le(p).a);",
        "Cores soltas" to "vec2 d = vec2(cos(t * 1.7), sin(t * 2.3)) * .012 * k; return vec4(le(p + d).r, le(p).g, le(p - d).b, le(p).a);",
        "Fita antiga" to "float w = sin(p.y * 40. + t * 5.) * .0012 + (h(vec2(floor(p.y * 240.), floor(t * 24.))) - .5) * .004; float b = smoothstep(.06, 0., abs(p.y - fract(t * .13))) * .03; p.x += (w + b * (h(vec2(p.y * 90., t)) - .3)) * k; vec4 c = le(p); c.r = le(p + vec2(.006 * k, 0.)).r; c.b = le(p - vec2(.006 * k, 0.)).b; c.rgb = c.rgb * (1. - .13 * k * step(.5, fract(p.y * 240.))) + (h(p * 700. + t) - .5) * .09 * k; return c;",
        "Desfoque" to "vec4 c = vec4(0.); for (int i = 0; i < 24; i++) { float f = float(i); float r = sqrt((f + .5) / 24.) * .022 * k; float a = f * 2.39996; c += le(p + vec2(cos(a) / asp, sin(a)) * r); } return c / 24.;",
        "Velocidade" to "vec4 c = vec4(0.); vec2 d = (p - .5) * .20 * k; float j = h(p * 900.) / 16.; for (int i = 0; i < 16; i++) c += le(p - d * (float(i) / 16. + j)); return c / 16.;",
        "Quadradinhos" to "float n = mix(130., 26., clamp(k * .5, 0., 1.)); vec2 g = vec2(n, floor(n / asp + .5)); return le((floor(p * g) + .5) / g);",
        "Pisca" to "vec4 c = le(p); float f = pow(1. - fract(t * 2.5), 5.) * .75 * k; c.rgb = mix(c.rgb, vec3(1.), min(f, 1.) * c.a); return c;",
        "Luz vazando" to "vec4 c = le(p); vec2 q = vec2(.5 + .75 * sin(t * .8), .5 + .6 * cos(t * .55)); float a = smoothstep(.95, 0., length((p - q) * vec2(asp, 1.))); float b = smoothstep(.7, 0., length((p - 1. + q) * vec2(asp, 1.))); vec3 l = (a * vec3(1., .42, .10) + b * vec3(1., .16, .30)) * .62 * k; c.rgb = 1. - (1. - c.rgb) * (1. - clamp(l, 0., 1.)); return c;",
        "Ondas" to "p.x += sin(p.y * 16. + t * 4.) * .012 * k; p.y += cos(p.x * 12. + t * 3.) * .008 * k; return le(p);",
        "Espelho" to "p.x = .5 - abs(p.x - .5) * mix(1., .9, clamp(k - 1., 0., 1.)); return le(p);",
        "Filme antigo" to "float q = floor(t * 16.); p.y += (h(vec2(q, 1.)) - .5) * .006 * k; vec4 c = le(p); float y = dot(c.rgb, vec3(.3, .59, .11)); c.rgb = mix(c.rgb, y * vec3(1.08, .96, .78), .65 * min(k, 1.)); c.rgb *= 1. - .10 * k * h(vec2(q, 5.)); float r = h(vec2(q, 7.)); c.rgb += smoothstep(.0016, 0., abs(p.x - r)) * .35 * k * step(.5, h(vec2(q, 8.))); vec2 s = floor(p * vec2(90. * asp, 90.)); c.rgb -= step(.9994, h(s + q)) * .7 * k; c.rgb *= 1. - .5 * min(k, 1.5) * dot(p - .5, p - .5) * 1.6; return c;",
        "Olho de peixe" to "vec2 q = (p - .5) * vec2(asp, 1.); float r = length(q); float n = r * (1. + .9 * k * r * r) / (1. + .22 * k); return le(q / max(r, 1e-4) * n / vec2(asp, 1.) + .5);",
        "Brilho" to "vec4 c = le(p); vec3 g = vec3(0.); for (int i = 0; i < 24; i++) { float f = float(i); float r = sqrt((f + .5) / 24.) * .05; float a = f * 2.39996; g += max(le(p + vec2(cos(a) / asp, sin(a)) * r).rgb - .42, 0.); } g = g / 24. * 1.5 * k; c.rgb = 1. - (1. - c.rgb) * (1. - clamp(g, 0., 1.)); return c;",
        "Três telas" to "return le(vec2(p.x, fract(p.y * 3.) / 3. + mix(.333, .20, clamp(k - 1., -1., 1.) * .5 + .5)));",
        "Traço" to "vec2 e = vec2(.0016 / asp, .0016); vec3 a = le(p + vec2(e.x, 0.)).rgb - le(p - vec2(e.x, 0.)).rgb; vec3 b = le(p + vec2(0., e.y)).rgb - le(p - vec2(0., e.y)).rgb; float g = clamp((length(a) + length(b)) * 2.6, 0., 1.); vec4 c = le(p); c.rgb = mix(c.rgb, vec3(.05) + g * vec3(1., .52, .12), min(k, 1.)); return c;")
    val MASCARAS = listOf("Nenhuma", "Círculo", "Quadro", "Faixa", "Metade", "Coração", "Estrela"); val MISTURAS = listOf("Normal", "Multiplicar", "Tela", "Somar", "Sobrepor", "Luz suave", "Luz direta", "Subexposição", "Superexposição", "Escurecer", "Clarear", "Diferença", "Cor", "Luminosidade")
    /** as quatro primeiras a placa faz sozinha; as outras precisam olhar o que está embaixo */
    const val MISTURA_LIDA = 4
    val ANIMAS = listOf("Nenhuma", "Surgir", "Pular", "Subir", "Correr", "Pulsar", "Balançar", "Girar", "Flutuar")
}

/** A placa de vídeo do celular. Tudo que aparece no modo manual é desenhado aqui: na prévia a saída é a tela, na exportação é o gravador. */
class Placa(private val saida: Surface, val largura: Int, val altura: Int, gravar: Boolean) {
    /** tamanho do que está sendo montado agora: muda quando entra num composto */
    private var w = largura; private var h = altura; private var ligada: IntArray? = null; private var vez = 0L; private val usadaEm = HashMap<String, Long>()
    private val dis = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY); private var ctx = EGL14.EGL_NO_CONTEXT; private var sup = EGL14.EGL_NO_SURFACE
    private val quina = ByteBuffer.allocateDirect(64).order(ByteOrder.nativeOrder()).asFloatBuffer()
    private val progs = HashMap<String, Int>(); private val tabelas = LinkedHashMap<String, Int>(); private val telas = HashMap<String, IntArray>();
    private class Pele { val t = IntArray(2); val tem = BooleanArray(2); var vez = 0L }
    private val peles = HashMap<String, Pele>(); private var geral = Peca(0, Tipo.VIDEO)
    init {
        val v = IntArray(2); if (!EGL14.eglInitialize(dis, v, 0, v, 1)) throw IOException("A placa de vídeo não abriu.")
        val cfg = arrayOfNulls<EGLConfig>(1); val n = IntArray(1); val q = intArrayOf(EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8, EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT)
        EGL14.eglChooseConfig(dis, q + (if (gravar) intArrayOf(0x3142, 1) else intArrayOf()) + intArrayOf(EGL14.EGL_NONE), 0, cfg, 0, 1, n, 0); if (n[0] < 1) throw IOException("A placa de vídeo não aceitou o formato.")
        ctx = EGL14.eglCreateContext(dis, cfg[0], EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0); sup = EGL14.eglCreateWindowSurface(dis, cfg[0], saida, intArrayOf(EGL14.EGL_NONE), 0)
        if (!EGL14.eglMakeCurrent(dis, sup, sup, ctx)) throw IOException("A placa de vídeo não ligou (${EGL14.eglGetError()}).")
        GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1)
    }
    fun textura(ext: Boolean): Int { val t = IntArray(1); GLES20.glGenTextures(1, t, 0); filtro(if (ext) GLES11Ext.GL_TEXTURE_EXTERNAL_OES else GLES20.GL_TEXTURE_2D, t[0]); return t[0] }
    fun foto(b: Bitmap): Int { val t = textura(false); GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, t); GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, b, 0); return t }
    fun apaga(t: Int) = GLES20.glDeleteTextures(1, intArrayOf(t), 0)
    private fun filtro(a: Int, id: Int) { GLES20.glBindTexture(a, id); GLES20.glTexParameteri(a, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR); GLES20.glTexParameteri(a, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR); GLES20.glTexParameteri(a, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE); GLES20.glTexParameteri(a, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE) }
    internal fun prog(nome: String, frag: () -> String): Int = progs.getOrPut(nome) {
        fun sh(t: Int, s: String): Int { val x = GLES20.glCreateShader(t); GLES20.glShaderSource(x, s); GLES20.glCompileShader(x); val r = IntArray(1); GLES20.glGetShaderiv(x, GLES20.GL_COMPILE_STATUS, r, 0); if (r[0] == 0) throw IOException("Placa de vídeo ($nome): " + GLES20.glGetShaderInfoLog(x)); return x }
        val p = GLES20.glCreateProgram(); GLES20.glAttachShader(p, sh(GLES20.GL_VERTEX_SHADER, "attribute vec2 v; attribute vec2 c; varying vec2 u; void main(){ gl_Position = vec4(v, 0., 1.); u = c; }")); GLES20.glAttachShader(p, sh(GLES20.GL_FRAGMENT_SHADER, frag())); GLES20.glLinkProgram(p)
        val r = IntArray(1); GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, r, 0); if (r[0] == 0) throw IOException("Placa de vídeo ($nome): " + GLES20.glGetProgramInfoLog(p)); p }
    private var agora = 0
    internal fun usa(p: Int) { agora = p; GLES20.glUseProgram(p) }
    internal fun lu(n: String) = GLES20.glGetUniformLocation(agora, n)
    internal fun u(n: String, a: Double) = GLES20.glUniform1f(lu(n), a.toFloat())
    internal fun u(n: String, a: Double, b: Double) = GLES20.glUniform2f(lu(n), a.toFloat(), b.toFloat())
    internal fun u(n: String, a: Double, b: Double, c: Double) = GLES20.glUniform3f(lu(n), a.toFloat(), b.toFloat(), c.toFloat())
    internal fun u(n: String, a: Double, b: Double, c: Double, d: Double) = GLES20.glUniform4f(lu(n), a.toFloat(), b.toFloat(), c.toFloat(), d.toFloat())
    internal fun tex(onde: Int, nome: String, alvo: Int, id: Int) { GLES20.glActiveTexture(GLES20.GL_TEXTURE0 + onde); GLES20.glBindTexture(alvo, id); GLES20.glUniform1i(lu(nome), onde) }
    /** quatro cantos: x, y na tela da placa (-1 a 1) e o ponto da imagem */
    internal fun desenha(q: FloatArray) { quina.position(0); quina.put(q); val a = GLES20.glGetAttribLocation(agora, "v"); val b = GLES20.glGetAttribLocation(agora, "c")
        quina.position(0); GLES20.glEnableVertexAttribArray(a); GLES20.glVertexAttribPointer(a, 2, GLES20.GL_FLOAT, false, 16, quina); quina.position(2); GLES20.glEnableVertexAttribArray(b); GLES20.glVertexAttribPointer(b, 2, GLES20.GL_FLOAT, false, 16, quina); GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4) }
    internal val toda = floatArrayOf(-1f, 1f, 0f, 0f, 1f, 1f, 1f, 0f, -1f, -1f, 0f, 1f, 1f, -1f, 1f, 1f)          // de cima para baixo
    internal val porBaixo = floatArrayOf(-1f, 1f, 0f, 1f, 1f, 1f, 1f, 1f, -1f, -1f, 0f, 0f, 1f, -1f, 1f, 0f)      // imagem que a própria placa desenhou
    /** tela escondida: devolve fbo e textura */
    internal fun tela(nome0: String, tw: Int, th: Int): IntArray { val nome = "$nome0 $tw $th"; usadaEm[nome] = vez; return telas.getOrPut(nome) { val t = textura(false); GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, tw, th, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null); val f = IntArray(1); GLES20.glGenFramebuffers(1, f, 0); GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, f[0])
        GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, t, 0); if (GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER) != GLES20.GL_FRAMEBUFFER_COMPLETE) throw IOException("A placa de vídeo ficou sem memória."); intArrayOf(f[0], t, tw, th) } }
    /** solta as telas escondidas e os textos que ninguém usa há um tempo */
    private fun faxina() { vez++; if (vez % 60 != 0L) return; for (k in telas.keys.toList()) if (vez - (usadaEm[k] ?: 0) > 150) { val t = telas.remove(k)!!; GLES20.glDeleteFramebuffers(1, t, 0); apaga(t[1]) }; for (k in capas.keys.toList()) if (vez - capas[k]!!.vez > 150) apaga(capas.remove(k)!!.t); for (k in peles.keys.toList()) if (vez - peles[k]!!.vez > 150) peles.remove(k)!!.t.forEach { if (it > 0) apaga(it) } }
    internal fun alvo(t: IntArray?) { GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, t?.get(0) ?: 0); GLES20.glViewport(0, 0, t?.get(2) ?: largura, t?.get(3) ?: altura) }

    private fun tabela(p: Peca): Int { val g = geral; if (Cor.neutra(p) && Cor.neutra(g)) return 0; val k = Cor.chave(p) + "|" + Cor.chave(g); tabelas.remove(k)?.let { tabelas[k] = it; return it }
        while (tabelas.size > 24) { val v = tabelas.keys.first(); apaga(tabelas.remove(v)!!) }
        val b = Bitmap.createBitmap(Cor.tabela(p, g), Cor.L * Cor.L, Cor.L, Bitmap.Config.ARGB_8888); val t = foto(b); b.recycle(); tabelas[k] = t; return t }
    private fun frag(ext: Boolean, fx: Int) = (if (ext) "#extension GL_OES_EGL_image_external : require\n" else "") + "precision highp float; varying vec2 u; uniform ${if (ext) "samplerExternalOES" else "sampler2D"} s; uniform mat3 m; uniform sampler2D lut; uniform float temLut; uniform float al; uniform float t; uniform float k; uniform float asp; uniform vec2 px; uniform vec3 fim; uniform vec3 vi; uniform float aa; uniform vec4 ch; uniform vec4 ma; uniform vec3 mb;\n" +
        "float h(vec2 a){ a = fract(a * vec2(123.34, 456.21)); a += dot(a, a + 45.32); return fract(a.x * a.y); }\n" +
        "vec4 le(vec2 p){ p = clamp(p, vec2(.001), vec2(.999)); vec4 c = texture2D(s, (m * vec3(p, 1.)).xy); ${if (ext) "c.a = 1.;" else "c.rgb /= max(c.a, .004);"} return c; }\n" +
        "vec4 fx(vec2 p){ ${Efeito.LISTA.getOrElse(fx) { Efeito.LISTA[0] }.second} }\n" +
        "vec3 cor(vec3 c){ c = clamp(c, 0., 1.); float b = c.b * 31.; float f = floor(b); float g = min(f + 1., 31.); vec2 q = vec2(c.r * 31. + .5, (c.g * 31. + .5) / 32.); return mix(texture2D(lut, vec2((q.x + f * 32.) / 1024., q.y)).rgb, texture2D(lut, vec2((q.x + g * 32.) / 1024., q.y)).rgb, b - f); }\n" +
        "float forma(vec2 q, float r){ if (ma.x < 1.5) return length(q) - r; if (ma.x < 2.5) { vec2 d = abs(q) - vec2(r * min(asp, 1.) * 1.15, r) + .06 * r; return length(max(d, 0.)) + min(max(d.x, d.y), 0.) - .06 * r; } if (ma.x < 3.5) return abs(q.y) - r * .6; if (ma.x < 4.5) return q.y;\n" +
        " if (ma.x < 5.5) { q = vec2(abs(q.x), -q.y) / (r * 1.7) + vec2(0., .52); return (q.x + q.y > 1. ? length(q - vec2(.25, .75)) - .35355 : sqrt(min(dot(q - vec2(0., 1.), q - vec2(0., 1.)), dot(q - .5 * max(q.x + q.y, 0.), q - .5 * max(q.x + q.y, 0.)))) * sign(q.x - q.y)) * r * 1.7; }\n" +
        " q.y = -q.y; r *= 1.25; vec2 v = vec2(.809017, -.587785); vec2 w = vec2(-v.x, v.y); q.x = abs(q.x); q -= 2. * max(dot(v, q), 0.) * v; q -= 2. * max(dot(w, q), 0.) * w; q.x = abs(q.x); q.y -= r; vec2 b = .45 * vec2(-v.y, v.x) - vec2(0., 1.); float g = clamp(dot(q, b) / dot(b, b), 0., r); return length(q - b * g) * sign(q.y * b.x - q.x * b.y); }\n" +
        "void main(){ vec4 c = fx(u); if (fim.x != 0.) { vec3 v = (le(u + vec2(px.x, 0.)).rgb + le(u - vec2(px.x, 0.)).rgb + le(u + vec2(0., px.y)).rgb + le(u - vec2(0., px.y)).rgb) * .25; vec3 d = le(u).rgb - v; c.rgb += d * fim.x; }\n" +
        " if (vi.z != 0.) { vec2 q = vec2(.030, .030 * asp); vec3 v = (le(u + vec2(q.x, 0.)).rgb + le(u - vec2(q.x, 0.)).rgb + le(u + vec2(0., q.y)).rgb + le(u - vec2(0., q.y)).rgb + le(u + q * .7).rgb + le(u - q * .7).rgb + le(u + vec2(q.x, -q.y) * .7).rgb + le(u + vec2(-q.x, q.y) * .7).rgb + le(u + q * .33).rgb + le(u - q * .33).rgb + le(u + vec2(q.x, -q.y) * .33).rgb + le(u + vec2(-q.x, q.y) * .33).rgb) / 12.; float y = dot(c.rgb, vec3(.2126, .7152, .0722)); float d = clamp(y - dot(v, vec3(.2126, .7152, .0722)), -.22, .22); c.rgb += d * vi.z * (1. - .75 * abs(2. * y - 1.)); }\n" +
        " if (ch.w > .5) { vec2 q = vec2(dot(c.rgb, vec3(-.169, -.331, .5)), dot(c.rgb, vec3(.5, -.419, -.081))); float d = distance(q, ch.xy); float a = smoothstep(ch.z, ch.z + mb.z + .02, d); float sobra = 1. - smoothstep(ch.z, ch.z + .22, d); float y = dot(c.rgb, vec3(.3, .59, .11)); c.rgb = mix(c.rgb, vec3(y), sobra * .85); c.a *= a; }\n" +
        " if (temLut > .5) c.rgb = cor(c.rgb);\n vec2 o = u - .5; if (fim.y != 0.) c.rgb = fim.y > 0. ? c.rgb * (1. - fim.y * smoothstep(vi.x, vi.y, dot(o, o) * 1.5)) : mix(c.rgb, vec3(1.), -fim.y * smoothstep(vi.x, vi.y, dot(o, o) * 1.5)); if (fim.z > 0.) c.rgb += (h(u * vec2(913., 1721.) + fract(t * 7.3)) - .5) * fim.z * .18;\n" +
        " float a = c.a * al; if (ma.x > .5) { vec2 q = (o - mb.xy) * vec2(asp, 1.); float g = floor(ma.w); float gi = (ma.w - g) * 6.28318; q = mat2(cos(gi), sin(gi), -sin(gi), cos(gi)) * q; float d = forma(q, ma.y); float z = 1. - smoothstep(-ma.z, ma.z, d); a *= g > .5 ? 1. - z : z; }\n" +
        " if (aa > .5) { vec2 e = min(u, 1. - u) / px; a *= clamp(min(e.x, e.y) + .5, 0., 1.); }\n gl_FragColor = vec4(clamp(c.rgb, 0., 1.) * a, a); }"

    /** leva o ponto que a pessoa vê (0 a 1, de cima para baixo) até o ponto da textura */
    internal fun mapa(p: Peca, i: Imagem): FloatArray {
        // x' = a x + b y + c ; y' = d x + e y + f
        var a = 1 - p.cE - p.cD; var b = 0.0; var c = p.cE; var d = 0.0; var e = 1 - p.cC - p.cB; var f = p.cC; if (p.espH) { c += a; a = -a }; if (p.espV) { f += e; e = -e }
        fun troca(q: DoubleArray) { val x = doubleArrayOf(q[0] * a + q[1] * d, q[0] * b + q[1] * e, q[0] * c + q[1] * f + q[2], q[3] * a + q[4] * d, q[3] * b + q[4] * e, q[3] * c + q[4] * f + q[5]); a = x[0]; b = x[1]; c = x[2]; d = x[3]; e = x[4]; f = x[5] }
        when (i.gira) { 90 -> troca(doubleArrayOf(0.0, 1.0, 0.0, -1.0, 0.0, 1.0)); 180 -> troca(doubleArrayOf(-1.0, 0.0, 1.0, 0.0, -1.0, 1.0)); 270 -> troca(doubleArrayOf(0.0, -1.0, 1.0, 1.0, 0.0, 0.0)) }
        val s = i.st; if (i.daPlaca) troca(doubleArrayOf(1.0, 0.0, 0.0, 0.0, -1.0, 1.0)); if (i.ext && s != null) { troca(doubleArrayOf(1.0, 0.0, 0.0, 0.0, -1.0, 1.0)); troca(doubleArrayOf(s[0].toDouble(), s[4].toDouble(), s[12].toDouble(), s[1].toDouble(), s[5].toDouble(), s[13].toDouble())) }
        return floatArrayOf(a.toFloat(), d.toFloat(), 0f, b.toFloat(), e.toFloat(), 0f, c.toFloat(), f.toFloat(), 1f) }

    /** desenha uma peça (vídeo ou foto) na tela atual, com cor, efeito, máscara e posição */
    private fun camada(p: Peca, i: Imagem, t: Double, pose: Pose, tw: Int, th: Int, cobre: Boolean = p.cheio, limpo: Boolean = false) {
        val (lw, lh) = Medida.tamanho(p, i.w, i.h, tw, th, cobre); val mw = lw * pose.esc * p.estica; val mh = lh * pose.esc; if (mw < 1 || mh < 1 || pose.opac <= 0) return
        val tb = if (limpo) 0 else tabela(p); val fx = if (limpo) 0 else p.fx; usa(prog("v${i.ext}$fx") { frag(i.ext, fx) })
        val cx = (.5 + pose.x) * tw; val cy = (.5 + pose.y) * th; val g = Math.toRadians(pose.giro); val co = cos(g); val se = sin(g)
        fun canto(x: Double, y: Double, o: FloatArray, k: Int) { val a = x * mw / 2; val b = y * mh / 2; o[k] = ((cx + a * co - b * se) / tw * 2 - 1).toFloat(); o[k + 1] = (1 - (cy + a * se + b * co) / th * 2).toFloat(); o[k + 2] = ((x + 1) / 2).toFloat(); o[k + 3] = ((y + 1) / 2).toFloat() }
        val q = FloatArray(16); canto(-1.0, -1.0, q, 0); canto(1.0, -1.0, q, 4); canto(-1.0, 1.0, q, 8); canto(1.0, 1.0, q, 12)
        tex(0, "s", if (i.ext) GLES11Ext.GL_TEXTURE_EXTERNAL_OES else GLES20.GL_TEXTURE_2D, i.id); u("temLut", if (tb > 0) 1.0 else 0.0); tex(1, "lut", GLES20.GL_TEXTURE_2D, tb)
        GLES20.glUniformMatrix3fv(lu("m"), 1, false, mapa(p, i), 0); u("al", pose.opac.coerceIn(0.0, 1.0)); u("t", t % 60.0); u("k", 1 + p.fxForca); u("asp", mw / mh); u("px", 1 / mw, 1 / mh)
        val gr = geral; if (limpo) u("fim", 0.0, 0.0, 0.0) else u("fim", (p.ajuste(Cor.NITIDEZ) + gr.ajuste(Cor.NITIDEZ)).let { if (it > 0) it * 2.2 else it.coerceAtLeast(-1.0) }, (p.ajuste(Cor.VINHETA) + gr.ajuste(Cor.VINHETA)).coerceIn(-1.0, 1.0) * .9, max(0.0, p.ajuste(Cor.GRAO) + gr.ajuste(Cor.GRAO)))
        val vt = p.v[166] + gr.v[166]; val vs = p.v[167] + gr.v[167]; val vm = .37 + .30 * vt; val vh = .25 * (1 + .85 * vs.coerceIn(-1.0, 1.0)); u("vi", max(0.0, vm - vh), max(.03, vm + vh), if (limpo) 0.0 else (p.v[168] + gr.v[168]).let { if (it > 0) it * 1.35 else it * .9 })
        val inteira = pose.giro == 0.0 && pose.x == 0.0 && pose.y == 0.0 && mw >= tw - 1.5 && mh >= th - 1.5; u("aa", if (inteira) 0.0 else 1.0)
        val c = p.chaveCor; val r = (c shr 16 and 255) / 255.0; val v = (c shr 8 and 255) / 255.0; val b = (c and 255) / 255.0; val chave = p.chave && !limpo
        u("ch", -.169 * r - .331 * v + .5 * b, .5 * r - .419 * v - .081 * b, entre(p.chaveTol, .04, .17, .42), if (chave) 1.0 else 0.0)
        val mt = if (limpo) 0 else p.masc; u("ma", mt.toDouble(), entre(p.mTam, .05, .32, .9), entre(p.mSuave, .002, .01, .35), (if (p.mInv) 1.0 else 0.0) + ((p.mGiro / 2 + 1) % 1.0).coerceAtMost(.9999)); u("mb", p.mX * .5, p.mY * .5, if (chave) entre(p.chaveSuave, .01, .08, .30) else 0.0)
        GLES20.glEnable(GLES20.GL_BLEND); funde(p.mistura); desenha(q) }

    private fun cor(c: Int) = floatArrayOf((c shr 16 and 255) / 255f, (c shr 8 and 255) / 255f, (c and 255) / 255f)
    /** um clipe da faixa principal inteiro, com o fundo dele */
    private fun cena(p: Peca, i: Imagem?, u0: Double, t: Double, onde: IntArray?, fundoLimpo: Boolean) {
        if (i == null) { alvo(onde); GLES20.glDisable(GLES20.GL_BLEND); GLES20.glClearColor(0f, 0f, 0f, if (fundoLimpo) 0f else 1f); GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT); return }
        val pose = p.forma(u0); val (lw, lh) = Medida.tamanho(p, i.w, i.h, w, h, p.cheio); val tapa = pose.giro == 0.0 && pose.opac >= 1 && !p.chave && p.masc == 0 && !(i.ext.not()) && kotlin.math.abs(pose.x) * w * 2 <= lw * pose.esc * p.estica - w + 1 && kotlin.math.abs(pose.y) * h * 2 <= lh * pose.esc - h + 1
        val borrado = if (!tapa && p.fundo == 2) { val a = tela("b1", max(36, w / 14), max(36, h / 14)); val b = tela("b2", a[2], a[3]); alvo(a); camada(p, i.ori ?: i, t, Pose(0.0, 0.0, if (i.ori != null) 1.06 else 1.25, 0.0, 1.0), a[2], a[3], true, true)
            for (k in 0..2) { borra(a, b, 1.0 / a[2], 0.0); borra(b, a, 0.0, 1.0 / a[3]) }; a } else null
        alvo(onde); GLES20.glDisable(GLES20.GL_BLEND); val c = cor(p.fundoCor); GLES20.glClearColor(c[0], c[1], c[2], 1f); GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        if (!tapa && p.fundo == 1) { usa(prog("deg") { "precision highp float; varying vec2 u; uniform vec3 a; uniform vec3 b; void main(){ gl_FragColor = vec4(mix(a, b, clamp(u.y * .8 + u.x * .2, 0., 1.)), 1.); }" }); val d = cor(p.fundoCor2); u("a", c[0].toDouble(), c[1].toDouble(), c[2].toDouble()); u("b", d[0].toDouble(), d[1].toDouble(), d[2].toDouble()); desenha(toda) }
        if (borrado != null) { copia(borrado[1], if (i.ori != null) .92 else .72) }
        comRastro(p, i, t, u0, pose, onde) }
    private fun borra(de: IntArray, para: IntArray, x: Double, y: Double) { alvo(para); GLES20.glDisable(GLES20.GL_BLEND); usa(prog("borra") { "precision highp float; varying vec2 u; uniform sampler2D s; uniform vec2 d; void main(){ vec3 c = texture2D(s, u).rgb * .227; c += (texture2D(s, u + d * 1.385).rgb + texture2D(s, u - d * 1.385).rgb) * .3162; c += (texture2D(s, u + d * 3.231).rgb + texture2D(s, u - d * 3.231).rgb) * .0703; gl_FragColor = vec4(c, 1.); }" }); tex(0, "s", GLES20.GL_TEXTURE_2D, de[1]); u("d", x, y); desenha(porBaixo) }
    private fun copia(t: Int, luz: Double) { GLES20.glDisable(GLES20.GL_BLEND); usa(prog("copia") { "precision highp float; varying vec2 u; uniform sampler2D s; uniform float l; void main(){ gl_FragColor = vec4(texture2D(s, u).rgb * l, 1.); }" }); tex(0, "s", GLES20.GL_TEXTURE_2D, t); u("l", luz); desenha(porBaixo) }

    /** quem pinta textos: recebe uma chave que não muda entre quadros, o projeto, as peças seguidas daquela altura, o instante e o tamanho */
    interface Pintura { fun cima(chave: String, f: Filme, ps: List<Peca>, t: Double, w: Int, h: Int): Pair<Camada, Boolean> }
    private class Falta : RuntimeException() { override fun fillInStackTrace() = this }
    /** desenha o instante t. pega(peça, segundo do arquivo, caminho) devolve a imagem, ou null se ainda não chegou: aí devolve falso e não mostra nada pela metade */
    fun quadro(f: Filme, t: Double, pinta: Pintura, pega: (Peca, Double, String) -> Imagem?): Boolean { faxina(); w = largura; h = altura; return try { monta(f, t, null, "", pinta, pega); true } catch (_: Falta) { false } finally { w = largura; h = altura } }
    private fun imagem(f: Filme, p: Peca, u: Double, caminho: String, pinta: Pintura, pega: (Peca, Double, String) -> Imagem?): Imagem? {
        if (p.tipo == Tipo.VAZIO) return null; val s = max(0.0, p.noArquivo(u)); val sub = f.miolo(p) ?: return (pega(p, s, caminho) ?: throw Falta()).let { if (p.gente > 0) soGente(p, it, caminho) else it }
        // um composto é montado inteiro numa tela escondida e depois entra como se fosse um vídeo
        val aw = w; val ah = h; val g = geral; val (fw, fh) = f.tela; val (sw, sh) = sub.tela; val e = min(w.toDouble() / fw, h.toDouble() / fh); w = max(2, (sw * e / 2).toInt() * 2); h = max(2, (sh * e / 2).toInt() * 2); val c = "$caminho/${p.id}"; val o = tela("c$c", w, h)
        try { monta(sub, min(s, max(0.0, sub.total - .001)), o, c, pinta, pega) } finally { w = aw; h = ah; geral = g }; return Imagem(o[1], false, null, 0, sw, sh, true) }
    private fun monta(f: Filme, t0: Double, onde: IntArray?, caminho: String, pinta: Pintura, pega: (Peca, Double, String) -> Imagem?) {
        if (f.principal.isEmpty()) { alvo(onde); GLES20.glClearColor(0f, 0f, 0f, if (onde == null) 1f else 0f); GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT); return }
        val cimas = f.camadas.filter { it.tipo != Tipo.SOM && t0 >= it.ini && t0 < it.ini + it.dur }.sortedBy { it.pista }.map { it.naHora(t0 - it.ini) }
        // posterizar tempo: o que está abaixo da camada de ajuste anda em menos quadros por segundo
        fun hora(pista: Int): Double { var t = t0; for (c in cimas) if (c.tipo == Tipo.AJUSTE && c.postT > .5 && c.pista > pista) t = min(t, kotlin.math.floor(t0 * c.postT + 1e-6) / c.postT); return t }
        val t = hora(0).coerceAtLeast(0.0); val k = f.em(t); val p = f.principal[k]; val u0 = (t - f.inicio(p)).coerceIn(0.0, p.dur); val tr = f.troca(t); val dentro = onde != null; val us = cimas.map { (hora(it.pista) - it.ini).coerceIn(0.0, it.dur) }
        // primeiro junta todas as imagens (um composto usa as mesmas telas), depois desenha
        val ia: Imagem?; val ib: Imagem?; if (tr != null) { ia = imagem(f, f.principal[tr.i - 1], tr.ua, caminho, pinta, pega); ib = imagem(f, f.principal[tr.i], tr.ub, caminho, pinta, pega) } else { ia = null; ib = imagem(f, p, u0, caminho, pinta, pega) }
        val is2 = cimas.mapIndexed { n, it -> if (it.imagem) imagem(f, it, us[n], caminho, pinta, pega) else null }
        // camada presa: só aparece dentro da que está logo abaixo. As presas seguidas formam um grupo com a mesma base
        val base = cimas.map { c -> if (c.recorta) f.apoio(c) else -1 }; val noChao = cimas.indices.filter { base[it] == 0 }; val soltas = cimas.indices.filter { base[it] < 0 }; fun presas(i: Int) = if (cimas[i].tipo == Tipo.AJUSTE) emptyList() else cimas.indices.filter { base[it] == cimas[i].pista }
        // quem precisa olhar o que está embaixo não pode desenhar direto na tela
        val le = noChao.isNotEmpty() || soltas.any { cimas[it].tipo == Tipo.AJUSTE || lida(cimas[it]) }; var cur: IntArray? = if (le) tela("aj0", w, h) else onde; val vazado = dentro || noChao.isNotEmpty()
        geral = f.geral; if (tr != null) { val a = f.principal[tr.i - 1].let { it.naHora(tr.ua) }; val b = f.principal[tr.i].let { it.naHora(tr.ub) }; val ta = tela("ta", w, h); val tb = tela("tb", w, h); cena(a, ia, min(a.dur, tr.ua), t, ta, vazado); cena(b, ib, max(0.0, tr.ub), t, tb, vazado); alvo(cur); GLES20.glDisable(GLES20.GL_BLEND); mistura(b.trans, ta[1], tb[1], tr.s, w.toDouble() / h) } else cena(p.naHora(u0), ib, u0, t, cur, vazado)
        geral = NEUTRA; var n = 0
        fun solta(i: Int, onde: IntArray?, c: Peca) = if (c.imagem) comRastro(c, is2[i]!!, t, us[i], c.forma(us[i]), onde) else { val ch = "$caminho:${n++}"; val (cam, nova) = pinta.cima(ch, f, cimas.subList(i, i + 1), t, w, h); cobre(ch, cam, nova, onde) }
        fun prende(quais: List<Int>, chao: IntArray): IntArray { var g = chao; for (i in quais) { val c = cimas[i]; g = if (c.tipo == Tipo.AJUSTE) try { ajusta(c, us[i], t, g) } catch (e: IOException) { g } else { val o = tela("solo", w, h); alvo(o); limpa(); val z = c.copia(); z.mistura = 0; solta(i, o, z); junta(g, o, c.mistura, true) } }; return g }
        if (noChao.isNotEmpty()) cur = prende(noChao, cur!!)
        var k2 = 0; while (k2 < soltas.size) { val i = soltas[k2]; val c = cimas[i]; val dela = presas(i)
            if (dela.isNotEmpty()) { segura = cur; try { var g = tela("grupo", w, h); alvo(g); limpa(); val z = c.copia(); z.mistura = 0; solta(i, g, z); g = prende(dela, g); segura = null; val m = c.mistura
                if (lida(c)) cur = junta(cur!!, g, m, false) else { alvo(cur); GLES20.glEnable(GLES20.GL_BLEND); funde(m); passa(g) } } finally { segura = null }; k2++ }
            else if (c.tipo == Tipo.AJUSTE) { val x = cur!!; cur = try { ajusta(c, us[i], t, x) } catch (e: IOException) { x }; k2++ }
            else if (c.imagem || lida(c)) { if (lida(c)) { val o = tela("solo", w, h); alvo(o); limpa(); val m = c.mistura; val z = c.copia(); z.mistura = 0; solta(i, o, z); cur = junta(cur!!, o, m, false) } else solta(i, cur, c); k2++ }
            else { val l = ArrayList<Peca>(); while (k2 < soltas.size) { val q = cimas[soltas[k2]]; if (q.imagem || lida(q) || q.tipo == Tipo.AJUSTE || presas(soltas[k2]).isNotEmpty()) break; l += q; k2++ }; val ch = "$caminho:${n++}"; val (cam, nova) = pinta.cima(ch, f, l, t, w, h); cobre(ch, cam, nova, cur) } }
        if (le) { alvo(onde); if (!dentro) { GLES20.glClearColor(0f, 0f, 0f, 1f); GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT); GLES20.glEnable(GLES20.GL_BLEND); funde(0) } else GLES20.glDisable(GLES20.GL_BLEND); passa(cur!!) } }
    /** mistura que precisa olhar o que está embaixo. Texto e figura vêm prontos numa imagem à parte, então neles é sempre assim */
    private fun lida(c: Peca) = c.tipo != Tipo.AJUSTE && (if (c.imagem) c.mistura >= Efeito.MISTURA_LIDA else c.mistura > 0)
    /** o que já está montado e não pode ser usado de rascunho enquanto um grupo é feito */
    private var segura: IntArray? = null
    private fun passa(de: IntArray) { usa(prog("passa") { "precision highp float; varying vec2 u; uniform sampler2D s; void main(){ gl_FragColor = texture2D(s, u); }" }); tex(0, "s", GLES20.GL_TEXTURE_2D, de[1]); desenha(porBaixo) }

    // ---------- recorte de gente ----------
    private class Capa(val t: Int, var qual: String = "", var w: Int = 0, var h: Int = 0, var vez: Long = 0); private val capas = HashMap<String, Capa>(); private var bufCapa: ByteBuffer? = null
    /** só a pessoa (ou só o fundo) do quadro. A máscara vem pronta do disco; onde ela ainda não foi feita, o quadro passa inteiro */
    private fun soGente(p: Peca, i: Imagem, caminho: String): Imagem { val ch = "$caminho/${p.id}"; val r = Recorte.de(p.fonte) ?: return i; val k = capas.getOrPut(ch) { Capa(textura(false)) }; k.vez = vez; val q = "${p.fonte} ${i.us}"
        if (k.qual != q) { val m = r.mascara(i.us) ?: return i; var b = bufCapa; if (b == null || b.capacity() < m.size) { b = ByteBuffer.allocateDirect(m.size); bufCapa = b }; b!!.clear(); b.put(m); b.position(0); GLES20.glActiveTexture(GLES20.GL_TEXTURE0); GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, k.t); if (k.w == r.w && k.h == r.h) GLES20.glTexSubImage2D(GLES20.GL_TEXTURE_2D, 0, 0, 0, r.w, r.h, GLES20.GL_LUMINANCE, GLES20.GL_UNSIGNED_BYTE, b) else { GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_LUMINANCE, r.w, r.h, 0, GLES20.GL_LUMINANCE, GLES20.GL_UNSIGNED_BYTE, b); k.w = r.w; k.h = r.h }; k.qual = q }
        val e = min(1.0, max(w.toDouble() / i.w, h.toDouble() / i.h) * max(1.0, p.esc)); val tw = max(16, (i.w * e).toInt()); val th = max(16, (i.h * e).toInt()); val o = tela("gente$ch", tw, th); alvo(o); GLES20.glDisable(GLES20.GL_BLEND)
        usa(prog("gente${i.ext}") { (if (i.ext) "#extension GL_OES_EGL_image_external : require\n" else "") + "precision highp float; varying vec2 u; uniform ${if (i.ext) "samplerExternalOES" else "sampler2D"} s; uniform mat3 m; uniform sampler2D k; uniform vec2 px; uniform float inv; uniform vec2 bo;\n" +
            "vec3 le(vec2 p){ return texture2D(s, (m * vec3(clamp(p, vec2(.001), vec2(.999)), 1.)).xy).rgb; } float a(vec2 p){ float z = texture2D(k, p).r; return inv > .5 ? 1. - z : z; }\n" +
            // na beirada a cor do fundo antigo se mistura com a da pessoa: troca pela cor de dentro dela
            "void main(){ float z = a(u); vec3 c = le(u); if (z > .004 && z < .985) { vec4 d = vec4(0.); for (int i = 0; i < 12; i++) { float g = float(i) * 2.39996; vec2 q = u + vec2(cos(g), sin(g)) * px * (1. + float(i) * .55); float f = a(q); f *= f; f *= f; d += vec4(le(q) * f, f); } if (d.a > .02) c = mix(c, d.rgb / d.a, (1. - z) * min(1., d.a * 2.) * .85); } z = clamp((z - bo.x) / (bo.y - bo.x), 0., 1.); gl_FragColor = vec4(c * z, z); }" })
        tex(0, "s", if (i.ext) GLES11Ext.GL_TEXTURE_EXTERNAL_OES else GLES20.GL_TEXTURE_2D, i.id); tex(1, "k", GLES20.GL_TEXTURE_2D, k.t); GLES20.glUniformMatrix3fv(lu("m"), 1, false, mapa(NEUTRA, i), 0); u("px", 1.6 / r.w, 1.6 / r.h); u("inv", if (p.gente == 2) 1.0 else 0.0); val z = p.gBorda.coerceIn(-1.0, 1.0); u("bo", if (z > 0) .02 + z * .75 else .02, if (z < 0) .98 + z * .75 else .98); desenha(toda); return Imagem(o[1], false, null, 0, i.w, i.h, true, i.us, i) }
    internal fun limpa() { GLES20.glClearColor(0f, 0f, 0f, 0f); GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT) }

    // ---------- rastro do movimento (obturador) ----------
    /** posições da peça durante o tempo em que o obturador fica aberto, em volta do instante. 180 graus = metade de um quadro de 30 por segundo */
    private fun rastro(u: Double, obt: Double, pose: (Double) -> Pose): Array<Pose> { val a = obt / 360 / 30; return Array(RASTRO + 1) { pose(u + a * (it.toDouble() / RASTRO - .5)) } }
    private fun anda(q: Array<Pose>): Boolean { val a = q[0]; val b = q[RASTRO]; val m = q[RASTRO / 2]; fun d(x: Pose, y: Pose) = kotlin.math.abs(x.x - y.x) * w + kotlin.math.abs(x.y - y.y) * h + kotlin.math.abs(x.esc / max(.01, y.esc) - 1) * h / 2 + kotlin.math.abs(x.giro - y.giro) * h / 115
            return d(a, b) + d(a, m) > 1.2 }
    /** redesenha uma imagem inteira mexida. beira: 0 espelha, 1 some, 2 deixa o original */
    private fun mexe(fonte: Int, q: Array<Pose>, e0: Double, beira: Int, ax: Double, ay: Double, incl: Double, estica: Double, comOpac: Boolean) {
        val n = if (q.size == 1) 1 else RASTRO; val nome = if (n == 1) "mexe1" else "mexe"
        usa(prog(nome) { "precision highp float; varying vec2 u; uniform sampler2D s; uniform vec4 q[${n + 1}]; uniform float o[${n + 1}]; uniform vec3 an; uniform float asp; uniform float be; uniform float es;\n" +
            "float h(vec2 a){ a = fract(a * vec2(123.34, 456.21)); a += dot(a, a + 45.32); return fract(a.x * a.y); }\n" +
            "void main(){ vec2 p = vec2(u.x, 1. - u.y); vec4 c = vec4(0.); float j = ${if (n == 1) "0." else "h(p * 731.)"}; vec4 ori = texture2D(s, u);\n for (int i = 0; i < $n; i++) { vec4 z = mix(q[i], q[i + 1], j); float al = mix(o[i], o[i + 1], j); vec2 d = (p - .5 - an.xy - z.xy) * vec2(asp, 1.); float g = -z.w; d = mat2(cos(g), sin(g), -sin(g), cos(g)) * d; d.x -= d.y * an.z; d /= z.z; d.x /= es; vec2 e = d / vec2(asp, 1.) + .5 + an.xy;\n" +
            "  vec2 m = abs(mod(e + 1., 2.) - 1.); vec4 k = texture2D(s, vec2(m.x, 1. - m.y)); if (be > .5) { vec2 f = step(vec2(0.), e) * step(e, vec2(1.)); float v = f.x * f.y; k = be > 1.5 ? mix(ori, k, v) : k * v; } c += k * al; }\n gl_FragColor = c / $n.; }" })
        tex(0, "s", GLES20.GL_TEXTURE_2D, fonte); for (i in 0..n) { val z = q[min(i, q.lastIndex)]; u("q[$i]", z.x, z.y, z.esc / e0, Math.toRadians(z.giro)); u("o[$i]", if (comOpac) z.opac.coerceIn(0.0, 1.0) else 1.0) }; u("an", ax, ay, incl); u("asp", w.toDouble() / h); u("be", beira.toDouble()); u("es", estica); desenha(porBaixo) }
    /** a peça na posição dela; se ela está em movimento e tem obturador, sai com o rastro */
    private fun comRastro(p: Peca, i: Imagem, t: Double, uu: Double, pose: Pose, onde: IntArray?) {
        if (p.obt > 0) { val q = rastro(uu, p.obt) { x -> p.forma(x.coerceIn(0.0, p.dur)) }; if (anda(q)) { val (lw, lh) = Medida.tamanho(p, i.w, i.h, w, h, p.cheio); val e0 = min(1.0, min(w / max(1.0, lw * p.estica), h / max(1.0, lh))); val o = tela("mov", w, h); alvo(o); limpa(); val m = p.mistura; val z = p.copia(); z.mistura = 0; camada(z, i, t, Pose(0.0, 0.0, e0, 0.0, 1.0), w, h); alvo(onde); GLES20.glEnable(GLES20.GL_BLEND); funde(m); mexe(o[1], q, e0, 1, 0.0, 0.0, 0.0, 1.0, true); return } }
        alvo(onde); camada(p, i, t, pose, w, h) }
    private fun funde(m: Int) = when (m) { 1 -> GLES20.glBlendFunc(GLES20.GL_DST_COLOR, GLES20.GL_ONE_MINUS_SRC_ALPHA); 2 -> GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_COLOR); 3 -> GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE); else -> GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA) }

    // ---------- camada de ajuste ----------
    /** uma tela livre: nenhuma das que ainda estão em uso */
    private fun livre(vararg uso: IntArray): IntArray { var k = 1; while (true) { val x = tela("aj${k++}", w, h); if (uso.none { it[0] == x[0] } && segura?.get(0) != x[0]) return x } }
    /** desfoque gaussiano de verdade em qualquer tamanho: diminui, borra e aumenta. s = quantos pixels borra */
    private fun gauss(de: IntArray, s: Double, uso: IntArray): IntArray { var k = 1; while (s / k > 5 && k < 32) k *= 2; var a = de; var z = 2; while (z <= k) { val b = tela("g$z", max(4, w / z), max(4, h / z)); passa4(a, b); a = b; z *= 2 }
        val x: IntArray; val y: IntArray; if (k == 1) { x = livre(de, uso); y = livre(de, uso, x) } else { x = tela("h$k", a[2], a[3]); y = a }; val n = max(1, kotlin.math.ceil((s / k / 2.6) * (s / k / 2.6)).toInt()).coerceAtMost(4); val m = s / k / kotlin.math.sqrt(n.toDouble()) / 1.75
        var ori = a; for (i in 0 until n) { borraA(ori, x, m / a[2], 0.0); borraA(x, y, 0.0, m / a[3]); ori = y }; return y }
    internal fun passa4(de: IntArray, para: IntArray) { alvo(para); GLES20.glDisable(GLES20.GL_BLEND); usa(prog("p4") { "precision highp float; varying vec2 u; uniform sampler2D s; uniform vec2 d; void main(){ gl_FragColor = (texture2D(s, u + d) + texture2D(s, u - d) + texture2D(s, u + vec2(d.x, -d.y)) + texture2D(s, u + vec2(-d.x, d.y))) * .25; }" }); tex(0, "s", GLES20.GL_TEXTURE_2D, de[1]); u("d", .5 / de[2], .5 / de[3]); desenha(porBaixo) }
    private fun borraA(de: IntArray, para: IntArray, x: Double, y: Double) { alvo(para); GLES20.glDisable(GLES20.GL_BLEND); usa(prog("borraA") { "precision highp float; varying vec2 u; uniform sampler2D s; uniform vec2 d; vec4 g(float k){ return texture2D(s, u + d * k) + texture2D(s, u - d * k); } void main(){ gl_FragColor = texture2D(s, u) * .227 + g(1.385) * .3162 + g(3.231) * .0703; }" }); tex(0, "s", GLES20.GL_TEXTURE_2D, de[1]); u("d", x, y); desenha(porBaixo) }
    /** põe em cima do que já estava montado, com qualquer modo de mistura. aj = camada de ajuste: não aparece onde embaixo está vazio */
    private fun junta(baixo: IntArray, cima: IntArray, modo: Int, aj: Boolean): IntArray { val o = livre(baixo, cima); alvo(o); GLES20.glDisable(GLES20.GL_BLEND); usa(prog("junta") { "precision highp float; varying vec2 u; uniform sampler2D a; uniform sampler2D b; uniform float m; uniform float aj;\n" +
        "float lu(vec3 c){ return dot(c, vec3(.3, .59, .11)); } vec3 poe(vec3 c, float l){ c += l - lu(c); float y = lu(c); float n = min(c.r, min(c.g, c.b)); float x = max(c.r, max(c.g, c.b)); if (n < 0.) c = y + (c - y) * y / max(y - n, 1e-4); if (x > 1.) c = y + (c - y) * (1. - y) / max(x - y, 1e-4); return c; }\n" +
        "vec3 dura(vec3 x, vec3 y){ return mix(2. * x * y, 1. - 2. * (1. - x) * (1. - y), step(.5, y)); }\n" +
        "vec3 B(vec3 x, vec3 y){ if (m < .5) return y; if (m < 1.5) return x * y; if (m < 2.5) return 1. - (1. - x) * (1. - y); if (m < 3.5) return min(x + y, 1.); if (m < 4.5) return dura(y, x); if (m < 5.5) return (1. - 2. * y) * x * x + 2. * y * x; if (m < 6.5) return dura(x, y); if (m < 7.5) return 1. - min((1. - x) / max(y, vec3(.004)), 1.); if (m < 8.5) return min(x / max(1. - y, vec3(.004)), 1.); if (m < 9.5) return min(x, y); if (m < 10.5) return max(x, y); if (m < 11.5) return abs(x - y); if (m < 12.5) return poe(y, lu(x)); return poe(x, lu(y)); }\n" +
        "void main(){ vec4 x = texture2D(a, u); vec4 y = texture2D(b, u); vec3 cx = x.rgb / max(x.a, .004); vec3 cy = y.rgb / max(y.a, .004); vec3 z = clamp(B(cx, cy), 0., 1.); if (aj > .5) { float k = clamp(y.a / max(x.a, .004), 0., 1.); gl_FragColor = vec4(mix(x.rgb, z * x.a, k), x.a); } else gl_FragColor = vec4(y.rgb * (1. - x.a) + x.rgb * (1. - y.a) + z * x.a * y.a, y.a + x.a * (1. - y.a)); }" })
        tex(0, "a", GLES20.GL_TEXTURE_2D, baixo[1]); tex(1, "b", GLES20.GL_TEXTURE_2D, cima[1]); u("m", modo.toDouble()); u("aj", if (aj) 1.0 else 0.0); desenha(porBaixo); return o }
    /** aplica a camada de ajuste em tudo que já foi desenhado. p já vem com os valores do instante */
    private fun ajusta(p: Peca, uu: Double, t: Double, baixo: IntArray): IntArray { var x = baixo; val pose = p.forma(uu); if (pose.opac <= .001) return baixo; fun nova() = livre(baixo, x).also { alvo(it); GLES20.glDisable(GLES20.GL_BLEND) }
        val q = if (p.obt > 0) rastro(uu, p.obt) { v -> p.forma(v.coerceIn(0.0, p.dur)) } else null; val corre = q != null && anda(q); val mexido = kotlin.math.abs(pose.x) > 1e-4 || kotlin.math.abs(pose.y) > 1e-4 || kotlin.math.abs(pose.esc - 1) > 1e-4 || kotlin.math.abs(pose.giro) > .01 || p.incl != 0.0 || p.estica != 1.0
        if (corre || mexido || p.espH || p.espV) { val o = nova(); mexe(x[1], if (corre) q!! else arrayOf(pose), 1.0, if (p.beira) 2 else 0, p.ancX, p.ancY, kotlin.math.tan(Math.toRadians(p.incl * 45)), p.estica, false); x = o }
        if (p.lente != 0.0 || p.aberr > 0 || p.mosaico > 0) { val o = nova(); usa(prog("lente") { "precision highp float; varying vec2 u; uniform sampler2D s; uniform float l; uniform float c; uniform float m; uniform float asp; vec2 M(vec2 p){ return abs(mod(p + 1., 2.) - 1.); }\nvoid main(){ vec2 p = u; if (m > 0.) { vec2 g = vec2(floor(m * asp + .5), m); p = (floor(p * g) + .5) / g; } vec2 q = (p - .5) * vec2(asp, 1.); float r2 = dot(q, q); float e = l > 0. ? (1. + l * r2 * 2.6) / (1. + l * .82) : 1. / (1. - l * r2 * 2.2) * (1. - l * .10); vec2 z = q * e / vec2(asp, 1.); vec2 k = z * c * (.35 + r2 * 2.); vec4 a = texture2D(s, M(z + .5)); if (c > 0.) { a.r = 0.; a.b = 0.; for (int i = 0; i < 5; i++) { float f = .5 + float(i) * .125; a.r += texture2D(s, M(z + k * f + .5)).r * .2; a.b += texture2D(s, M(z - k * f + .5)).b * .2; } } gl_FragColor = a; }" }); tex(0, "s", GLES20.GL_TEXTURE_2D, x[1]); u("l", p.lente); u("c", p.aberr * .16); u("m", if (p.mosaico > 0) 6 + 180 * (1 - p.mosaico) * (1 - p.mosaico) else 0.0); u("asp", w.toDouble() / h); desenha(porBaixo); x = o }
        if (p.desf > .002) x = gauss(x, p.desf * p.desf * h * .055 + p.desf * h * .012, baixo).let { g -> if (g[2] == w && g[3] == h) g else nova().also { o -> copiaA(g, o) } }
        if (p.dirC > .002) { val o = nova(); usa(prog("dir") { "precision highp float; varying vec2 u; uniform sampler2D s; uniform vec2 d; float h(vec2 a){ a = fract(a * vec2(123.34, 456.21)); a += dot(a, a + 45.32); return fract(a.x * a.y); }\nvec2 M(vec2 p){ return abs(mod(p + 1., 2.) - 1.); }\nvoid main(){ vec4 c = vec4(0.); float j = h(u * 811.); for (int i = 0; i < 28; i++) c += texture2D(s, M(u + d * ((float(i) + j) / 28. - .5))); gl_FragColor = c / 28.; }" }); tex(0, "s", GLES20.GL_TEXTURE_2D, x[1]); val a = Math.toRadians(p.dirA * 90); val l = p.dirC * .32; u("d", cos(a) * l * h / w, -sin(a) * l); desenha(porBaixo); x = o }
        if (p.brilho > .002) { val m = tela("luz", w / 2, h / 2); alvo(m); GLES20.glDisable(GLES20.GL_BLEND); usa(prog("so luz") { "precision highp float; varying vec2 u; uniform sampler2D s; void main(){ vec4 c = texture2D(s, u); float y = max(c.r, max(c.g, c.b)); c.rgb *= smoothstep(.50, .95, y); gl_FragColor = c; }" }); tex(0, "s", GLES20.GL_TEXTURE_2D, x[1]); desenha(porBaixo); val aw = w; val ah = h; val g = try { w = m[2]; h = m[3]; gauss(m, ah * .5 * entre(p.brilhoR, .010, .035, .09), m) } finally { w = aw; h = ah }
            val o = nova(); usa(prog("com luz") { "precision highp float; varying vec2 u; uniform sampler2D s; uniform sampler2D g; uniform float k; void main(){ vec4 c = texture2D(s, u); vec3 l = texture2D(g, u).rgb * k; c.rgb = c.a - (c.a - c.rgb) * (1. - clamp(l, 0., 1.)); gl_FragColor = c; }" }); tex(0, "s", GLES20.GL_TEXTURE_2D, x[1]); tex(1, "g", GLES20.GL_TEXTURE_2D, g[1]); u("k", p.brilho * 1.5); desenha(porBaixo); x = o }
        // cor, nitidez, vinheta, ruído, estilo, máscara e opacidade: a mesma conta dos clipes
        val z = p.copia(); z.cE = 0.0; z.cC = 0.0; z.cD = 0.0; z.cB = 0.0; z.espH = false; z.espV = false; z.chave = false; z.mistura = 0; z.estica = 1.0; val o = livre(baixo, x); alvo(o); limpa(); camada(z, Imagem(x[1], false, null, 0, w, h, true), t, Pose(0.0, 0.0, 1.0, 0.0, pose.opac), w, h, true); return junta(baixo, o, p.mistura, true) }
    internal fun copiaA(de: IntArray, para: IntArray) { alvo(para); GLES20.glDisable(GLES20.GL_BLEND); usa(prog("passa") { "precision highp float; varying vec2 u; uniform sampler2D s; void main(){ gl_FragColor = texture2D(s, u); }" }); tex(0, "s", GLES20.GL_TEXTURE_2D, de[1]); desenha(porBaixo) }
    /** a conta da transição. As texturas são o que a própria placa desenhou, ou fotos (amostra) */
    private val naoDeu = HashSet<Int>()
    /** transição que a placa deste celular recusar vira um dissolver, em vez de parar o vídeo */
    private fun mistura(qual: Int, a: Int, b: Int, s: Double, asp: Double) { val q = if (qual in Trocas.LISTA.indices && qual !in naoDeu) qual else 1
        try { trocaCom(q, a, b, s, asp) } catch (e: IOException) { if (q == 1) throw e; naoDeu += q; trocaCom(1, a, b, s, asp) } }
    private fun trocaCom(q: Int, a: Int, b: Int, s: Double, asp: Double) {
        usa(prog("t$q") { "precision highp float; varying vec2 u; uniform sampler2D a; uniform sampler2D b; uniform float s; uniform float asp;\n" + Trocas.AJUDA + "vec3 f(vec2 p){ ${Trocas.LISTA[q].conta} }\nvoid main(){ gl_FragColor = vec4(clamp(f(u), 0., 1.), 1.); }" }); tex(0, "a", GLES20.GL_TEXTURE_2D, a); tex(1, "b", GLES20.GL_TEXTURE_2D, b); u("s", s.coerceIn(0.0, 1.0)); u("asp", asp); desenha(porBaixo) }
    /** amostra de uma transição entre duas fotos, em tamanho pequeno. As fotos entram de cabeça para baixo para casar com o y para cima. */
    fun amostra(qual: Int, a: Int, b: Int, s: Double): Bitmap { val o = tela("am", largura, altura); alvo(o); GLES20.glDisable(GLES20.GL_BLEND); mistura(qual, a, b, s, largura.toDouble() / altura); val bb = ByteBuffer.allocateDirect(largura * altura * 4).order(ByteOrder.nativeOrder()); GLES20.glReadPixels(0, 0, largura, altura, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, bb); val x = IntArray(largura * altura); bb.asIntBuffer().get(x)
        val y = IntArray(x.size); for (l in 0 until altura) for (c in 0 until largura) { val v = x[(altura - 1 - l) * largura + c]; y[l * largura + c] = 0xFF000000.toInt() or (v and 0xFF shl 16) or (v and 0xFF00) or (v shr 16 and 0xFF) }; return Bitmap.createBitmap(y, largura, altura, Bitmap.Config.ARGB_8888) }
    /** textos, figuras e desenhos, que o celular pinta numa imagem à parte */
    private fun cobre(chave: String, cam: Camada, nova: Boolean, onde: IntArray?) { val e = peles.getOrPut(chave) { Pele() }; e.vez = vez
        fun sobe(i: Int, b: Bitmap) { if (e.t[i] == 0) e.t[i] = textura(false); GLES20.glActiveTexture(GLES20.GL_TEXTURE0); GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, e.t[i]); if (e.tem[i]) GLUtils.texSubImage2D(GLES20.GL_TEXTURE_2D, 0, 0, 0, b) else { GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, b, 0); e.tem[i] = true } }
        if (nova || !e.tem[0]) { sobe(0, cam.bmp); if (cam.temNeg) sobe(1, cam.neg) }; alvo(onde); GLES20.glEnable(GLES20.GL_BLEND); usa(prog("cima") { "precision mediump float; varying vec2 u; uniform sampler2D s; void main(){ gl_FragColor = texture2D(s, u); }" })
        if (cam.temNeg) { if (!e.tem[1]) sobe(1, cam.neg); GLES20.glBlendFunc(GLES20.GL_ONE_MINUS_DST_COLOR, GLES20.GL_ONE_MINUS_SRC_COLOR); tex(0, "s", GLES20.GL_TEXTURE_2D, e.t[1]); desenha(toda) }
        GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA); tex(0, "s", GLES20.GL_TEXTURE_2D, e.t[0]); desenha(toda) }
    fun manda(ns: Long = -1) { if (ns >= 0) EGLExt.eglPresentationTimeANDROID(dis, sup, ns); if (!EGL14.eglSwapBuffers(dis, sup)) throw IOException("A placa de vídeo parou (${EGL14.eglGetError()}).") }
    /** um quadro do modo automático: a imagem com o zoom e o balanço dela, o resto do trecho anterior dissolvendo por cima e a legenda no fim */
    private val solo = Peca(0, Tipo.VIDEO).also { it.cheio = true }
    fun automatico(i: Imagem, t: Double, zoom: Double, tx: Double, ty: Double, pb: Boolean, resto: Double, guarda: Boolean, cam: Camada, nova: Boolean, tinta: Peca? = null) { if (tinta != null) { solo.filtro = tinta.filtro; solo.fForca = tinta.fForca; for (k in Cor.TUDO) solo.v[k] = tinta.v[k] }; faxina(); w = largura; h = altura; geral = NEUTRA; val o = tela("auto", w, h); alvo(o); GLES20.glClearColor(0f, 0f, 0f, 1f); GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT); if (pb) solo.ajusta(2, -1.0) else if (tinta == null) solo.ajusta(2, 0.0); camada(solo, i, t, Pose(tx, .1 * (zoom - 1) + ty, zoom, 0.0, 1.0), w, h, true); val u = tela("resto", w, h)
        if (resto > .004) { alvo(o); GLES20.glEnable(GLES20.GL_BLEND); GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA); usa(prog("resto") { "precision highp float; varying vec2 u; uniform sampler2D s; uniform float a; void main(){ gl_FragColor = vec4(texture2D(s, u).rgb, 1.) * a; }" }); tex(0, "s", GLES20.GL_TEXTURE_2D, u[1]); u("a", resto); desenha(porBaixo) }
        if (guarda) copiaA(o, u); cobre("auto", cam, nova, o); alvo(null); GLES20.glDisable(GLES20.GL_BLEND); passa(o) }
    /** o que está desenhado na saída agora, só um pedaço */
    fun foto(x: Int, y: Int, lw: Int, lh: Int): Bitmap { alvo(null); val b = ByteBuffer.allocateDirect(lw * lh * 4).order(ByteOrder.nativeOrder()); GLES20.glReadPixels(x, altura - y - lh, lw, lh, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, b); val q = IntArray(lw * lh); b.asIntBuffer().get(q); val r = IntArray(q.size); for (l in 0 until lh) for (c in 0 until lw) { val v = q[(lh - 1 - l) * lw + c]; r[l * lw + c] = 0xFF000000.toInt() or (v and 0xFF shl 16) or (v and 0xFF00) or (v shr 16 and 0xFF) }; val m = Bitmap.createBitmap(r, lw, lh, Bitmap.Config.ARGB_8888); return m.copy(Bitmap.Config.RGB_565, false) ?: m }
    /** um quadro em pé, no tamanho pedido, em bytes: vermelho, verde, azul, de cima para baixo */
    private var lidos: ByteBuffer? = null; private var rgba = ByteArray(0)
    fun pontos(i: Imagem, lw: Int, lh: Int): ByteArray { val o = tela("pontos", lw, lh); alvo(o); GLES20.glDisable(GLES20.GL_BLEND); usa(prog("pontos${i.ext}") { (if (i.ext) "#extension GL_OES_EGL_image_external : require\n" else "") + "precision highp float; varying vec2 u; uniform ${if (i.ext) "samplerExternalOES" else "sampler2D"} s; uniform mat3 m; uniform vec2 d; vec3 l(vec2 p){ return texture2D(s, (m * vec3(clamp(p, 0., 1.), 1.)).xy).rgb; } void main(){ gl_FragColor = vec4((l(u + d) + l(u - d) + l(u + vec2(d.x, -d.y)) + l(u + vec2(-d.x, d.y))) * .25, 1.); }" })
        tex(0, "s", if (i.ext) GLES11Ext.GL_TEXTURE_EXTERNAL_OES else GLES20.GL_TEXTURE_2D, i.id); GLES20.glUniformMatrix3fv(lu("m"), 1, false, mapa(NEUTRA, i), 0); u("d", .25 / lw, .25 / lh); desenha(porBaixo); val n = lw * lh; var b = lidos; if (b == null || b.capacity() != n * 4) { b = ByteBuffer.allocateDirect(n * 4); lidos = b; rgba = ByteArray(n * 4) }; b!!.clear(); GLES20.glReadPixels(0, 0, lw, lh, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, b); b.position(0); b.get(rgba); val r = ByteArray(n * 3); for (k in 0 until n) { r[3 * k] = rgba[4 * k]; r[3 * k + 1] = rgba[4 * k + 1]; r[3 * k + 2] = rgba[4 * k + 2] }; return r }
    fun solta() { EGL14.eglMakeCurrent(dis, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT); EGL14.eglDestroySurface(dis, sup); EGL14.eglDestroyContext(dis, ctx); EGL14.eglReleaseThread(); try { saida.release() } catch (_: Throwable) {} }
    companion object { internal val NEUTRA = Peca(0, Tipo.VIDEO); const val RASTRO = 16 }
}

object Medida {
    /** tamanho da peça na tela com escala 1: camada principal cabe inteira (ou cobre tudo); a sobreposta ocupa 60% da largura */
    fun tamanho(p: Peca, iw: Int, ih: Int, tw: Int, th: Int, cobre: Boolean): Pair<Double, Double> { val w = iw * (1 - p.cE - p.cD); val h = ih * (1 - p.cC - p.cB); if (w <= 0 || h <= 0) return 0.0 to 0.0; val e = if (cobre) max(tw / w, th / h) else min(tw / w, th / h); return w * e to h * e }
}
