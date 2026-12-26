@file:OptIn(ExperimentalForeignApi::class)
@file:Suppress("unused", "UNUSED_PARAMETER", "FunctionName", "ObjectPropertyName")
package android.opengl

import android.graphics.Bitmap
import android.view.Surface
import br.proedit.ios.*
import java.nio.Buffer
import kotlinx.cinterop.*
import platform.CoreVideo.*
import platform.EAGL.*
import platform.QuartzCore.*
import platform.gles2.*
import platform.glescommon.*

class EGLContext(internal val c: EAGLContext?); class EGLDisplay; class EGLConfig
class EGLSurface(internal val s: Surface?) { internal var fbo = 0u; internal var rb = 0u; internal var w = 0; internal var h = 0; internal var ns = -1L; internal var dono: EAGLContext? = null }
class GLES11Ext { companion object { const val GL_TEXTURE_EXTERNAL_OES = 0x8D65 } }
object EGLExt { fun eglPresentationTimeANDROID(d: EGLDisplay, s: EGLSurface, ns: Long): Boolean { s.ns = ns; return true } }
/** a "janela" da placa de vídeo: a tela, o gravador ou um cantinho só para fazer conta */
object EGL14 { const val EGL_DEFAULT_DISPLAY = 0; const val EGL_NONE = 0x3038; const val EGL_RED_SIZE = 1; const val EGL_GREEN_SIZE = 2; const val EGL_BLUE_SIZE = 3; const val EGL_ALPHA_SIZE = 4; const val EGL_RENDERABLE_TYPE = 5; const val EGL_OPENGL_ES2_BIT = 4; const val EGL_CONTEXT_CLIENT_VERSION = 0x3098; const val EGL_SUCCESS = 0x3000; val EGL_NO_CONTEXT = EGLContext(null); val EGL_NO_SURFACE = EGLSurface(null); val EGL_NO_DISPLAY = EGLDisplay(); private val dis = EGLDisplay(); private var erro = EGL_SUCCESS
    fun eglGetDisplay(i: Int) = dis
            fun eglInitialize(d: EGLDisplay, a: IntArray, i: Int, b: IntArray, j: Int) = true
            fun eglChooseConfig(d: EGLDisplay, a: IntArray, i: Int, c: Array<EGLConfig?>, j: Int, n: Int, o: IntArray, k: Int): Boolean { c[j] = EGLConfig(); o[k] = 1; return true }; fun eglGetError() = erro
            fun eglReleaseThread() = true
    fun eglCreateContext(d: EGLDisplay, c: EGLConfig?, s: EGLContext, a: IntArray, i: Int): EGLContext = EGLContext(EAGLContext(kEAGLRenderingAPIOpenGLES2))
            fun eglCreateWindowSurface(d: EGLDisplay, c: EGLConfig?, s: Any?, a: IntArray, i: Int) = EGLSurface(s as Surface)
    fun eglMakeCurrent(d: EGLDisplay, a: EGLSurface, b: EGLSurface, c: EGLContext): Boolean { Portao.passa(); val e = c.c; if (e == null) { glFlush(); Atual.sai(); EAGLContext.setCurrentContext(null); return true }; if (!EAGLContext.setCurrentContext(e)) return false; if (a.fbo == 0u && !monta(a, e)) { erro = 0x3003; return false }; glBindFramebuffer(GL_FRAMEBUFFER.toUInt(), a.fbo); Atual.entra(a.fbo); return true }
    private fun monta(s: EGLSurface, c: EAGLContext): Boolean = memScoped { val o = alloc<UIntVar>(); glGenFramebuffers(1, o.ptr); s.fbo = o.value; s.dono = c; glBindFramebuffer(GL_FRAMEBUFFER.toUInt(), s.fbo); val g = s.s?.grava; val v = s.s?.st?.tela; if (g != null) { g.monta(s.fbo, c); s.w = g.w; s.h = g.h } else { glGenRenderbuffers(1, o.ptr); s.rb = o.value; glBindRenderbuffer(GL_RENDERBUFFER.toUInt(), s.rb); if (v != null) { val l = CamadaGl.de(v); s.w = l.w; s.h = l.h; if (!c.renderbufferStorage(GL_RENDERBUFFER.toULong(), l.l)) return@memScoped false } else { val st = s.s?.st; s.w = maxOf(16, st?.larg ?: 0); s.h = maxOf(16, st?.alto ?: 0); glRenderbufferStorage(GL_RENDERBUFFER.toUInt(), GL_RGBA8_OES.toUInt(), s.w, s.h) }; glFramebufferRenderbuffer(GL_FRAMEBUFFER.toUInt(), GL_COLOR_ATTACHMENT0.toUInt(), GL_RENDERBUFFER.toUInt(), s.rb) }; val r = glCheckFramebufferStatus(GL_FRAMEBUFFER.toUInt()); if (r != GL_FRAMEBUFFER_COMPLETE.toUInt()) println("janela da placa: $r"); r == GL_FRAMEBUFFER_COMPLETE.toUInt() }
    fun eglSwapBuffers(d: EGLDisplay, s: EGLSurface): Boolean { Portao.passa(); val g = s.s?.grava; if (g != null) { g.entrega(s.ns); glBindFramebuffer(GL_FRAMEBUFFER.toUInt(), s.fbo); return true }; if (s.s?.st?.tela != null) { CamadaGl.talvezFoto(s.s.st.tela!!, s.w, s.h); glBindRenderbuffer(GL_RENDERBUFFER.toUInt(), s.rb); Portao.dentro { s.dono!!.presentRenderbuffer(GL_RENDERBUFFER.toULong()) }; CATransaction.flush(); CamadaGl.mostrou(s.s.st.tela!!) } else glFlush(); return true }
    fun eglDestroySurface(d: EGLDisplay, s: EGLSurface): Boolean { val c = s.dono ?: return true; val a = EAGLContext.currentContext(); EAGLContext.setCurrentContext(c); memScoped { val o = alloc<UIntVar>(); s.s?.grava?.desmonta(); o.value = s.fbo; glDeleteFramebuffers(1, o.ptr); if (s.rb != 0u) { o.value = s.rb; glDeleteRenderbuffers(1, o.ptr) } }; glFlush(); EAGLContext.setCurrentContext(a); s.fbo = 0u; s.dono = null; return true }
    fun eglDestroyContext(d: EGLDisplay, c: EGLContext): Boolean { TexturaVideo.esquece(c.c); return true } }
@kotlin.native.concurrent.ThreadLocal internal object Atual { private var f = 0u; fun entra(x: UInt) { f = x }; fun sai() { f = 0u }; fun fbo() = f }
object GLES20 { const val GL_TEXTURE_2D = 0x0DE1; const val GL_TEXTURE0 = 0x84C0; const val GL_TEXTURE1 = 0x84C1; const val GL_TEXTURE2 = 0x84C2; const val GL_TEXTURE3 = 0x84C3; const val GL_TEXTURE_MIN_FILTER = 0x2801; const val GL_TEXTURE_MAG_FILTER = 0x2800; const val GL_TEXTURE_WRAP_S = 0x2802; const val GL_TEXTURE_WRAP_T = 0x2803; const val GL_CLAMP_TO_EDGE = 0x812F; const val GL_REPEAT = 0x2901; const val GL_LINEAR = 0x2601; const val GL_NEAREST = 0x2600; const val GL_LINEAR_MIPMAP_LINEAR = 0x2703; const val GL_RGBA = 0x1908; const val GL_RGB = 0x1907; const val GL_ALPHA = 0x1906; const val GL_LUMINANCE = 0x1909; const val GL_LUMINANCE_ALPHA = 0x190A; const val GL_UNSIGNED_BYTE = 0x1401; const val GL_FLOAT = 0x1406; const val GL_FRAMEBUFFER = 0x8D40; const val GL_COLOR_ATTACHMENT0 = 0x8CE0; const val GL_FRAMEBUFFER_COMPLETE = 0x8CD5; const val GL_COLOR_BUFFER_BIT = 0x4000; const val GL_TRIANGLE_STRIP = 5; const val GL_TRIANGLES = 4; const val GL_TRIANGLE_FAN = 6; const val GL_BLEND = 0x0BE2; const val GL_SRC_ALPHA = 0x0302; const val GL_ONE_MINUS_SRC_ALPHA = 0x0303; const val GL_ONE = 1; const val GL_ZERO = 0; const val GL_ONE_MINUS_DST_COLOR = 0x0307; const val GL_ONE_MINUS_SRC_COLOR = 0x0301; const val GL_DST_COLOR = 0x0306; const val GL_SRC_COLOR = 0x0300; const val GL_DST_ALPHA = 0x0304; const val GL_VERTEX_SHADER = 0x8B31; const val GL_FRAGMENT_SHADER = 0x8B30; const val GL_COMPILE_STATUS = 0x8B81; const val GL_LINK_STATUS = 0x8B82; const val GL_UNPACK_ALIGNMENT = 0x0CF5; const val GL_PACK_ALIGNMENT = 0x0D05; const val GL_SCISSOR_TEST = 0x0C11; const val GL_MAX_TEXTURE_SIZE = 0x0D33; const val GL_NO_ERROR = 0
    private fun tx(t: Int) = if (t == 0x8D65) 0x0DE1u else t.toUInt()
            private inline fun <R> ints(n: Int, a: IntArray, i: Int, f: (CPointer<IntVar>) -> R): R = a.usePinned { f(it.addressOf(i)) }
    fun glActiveTexture(t: Int) = platform.gles2.glActiveTexture(t.toUInt())
            fun glAttachShader(p: Int, s: Int) = platform.gles2.glAttachShader(p.toUInt(), s.toUInt())
            fun glBindFramebuffer(t: Int, f: Int) = platform.gles2.glBindFramebuffer(t.toUInt(), if (f == 0) Atual.fbo() else f.toUInt())
            fun glBindTexture(t: Int, i: Int) = platform.gles2.glBindTexture(tx(t), if (t == 0x8D65) TexturaVideo.real(i) else i.toUInt())
    fun glBlendFunc(a: Int, b: Int) = platform.gles2.glBlendFunc(a.toUInt(), b.toUInt())
            fun glBlendFuncSeparate(a: Int, b: Int, c: Int, d: Int) = platform.gles2.glBlendFuncSeparate(a.toUInt(), b.toUInt(), c.toUInt(), d.toUInt())
            fun glCheckFramebufferStatus(t: Int) = platform.gles2.glCheckFramebufferStatus(t.toUInt()).toInt()
            fun glClear(m: Int) = Portao.dentro { platform.gles2.glClear(m.toUInt()) }
            fun glClearColor(r: Float, g: Float, b: Float, a: Float) = platform.gles2.glClearColor(r, g, b, a)
            fun glCompileShader(s: Int) = platform.gles2.glCompileShader(s.toUInt())
            fun glCreateProgram() = platform.gles2.glCreateProgram().toInt()
            fun glCreateShader(t: Int) = platform.gles2.glCreateShader(t.toUInt()).toInt()
            fun glDeleteProgram(p: Int) = platform.gles2.glDeleteProgram(p.toUInt())
            fun glDeleteShader(p: Int) = platform.gles2.glDeleteShader(p.toUInt())
    fun glDeleteFramebuffers(n: Int, a: IntArray, i: Int) = ints(n, a, i) { platform.gles2.glDeleteFramebuffers(n, it.reinterpret()) }
            fun glDeleteTextures(n: Int, a: IntArray, i: Int) = ints(n, a, i) { platform.gles2.glDeleteTextures(n, it.reinterpret()) }
            fun glGenFramebuffers(n: Int, a: IntArray, i: Int) = ints(n, a, i) { platform.gles2.glGenFramebuffers(n, it.reinterpret()) }
            fun glGenTextures(n: Int, a: IntArray, i: Int) = ints(n, a, i) { platform.gles2.glGenTextures(n, it.reinterpret()) }
    fun glDisable(c: Int) = platform.gles2.glDisable(c.toUInt())
            fun glEnable(c: Int) = platform.gles2.glEnable(c.toUInt())
            fun glDrawArrays(m: Int, i: Int, n: Int) = Portao.dentro { platform.gles2.glDrawArrays(m.toUInt(), i, n) }
            fun glEnableVertexAttribArray(i: Int) = platform.gles2.glEnableVertexAttribArray(i.toUInt())
            fun glDisableVertexAttribArray(i: Int) = platform.gles2.glDisableVertexAttribArray(i.toUInt())
            fun glFramebufferTexture2D(a: Int, b: Int, c: Int, t: Int, l: Int) = platform.gles2.glFramebufferTexture2D(a.toUInt(), b.toUInt(), c.toUInt(), t.toUInt(), l)
            fun glFinish() = platform.gles2.glFinish()
            fun glFlush() = platform.gles2.glFlush()
            fun glGetError() = platform.gles2.glGetError().toInt()
            fun glScissor(a: Int, b: Int, c: Int, d: Int) = platform.gles2.glScissor(a, b, c, d)
            fun glGenerateMipmap(t: Int) = platform.gles2.glGenerateMipmap(t.toUInt())
    fun glGetAttribLocation(p: Int, n: String) = platform.gles2.glGetAttribLocation(p.toUInt(), n)
            fun glGetUniformLocation(p: Int, n: String) = platform.gles2.glGetUniformLocation(p.toUInt(), n)
            fun glGetProgramInfoLog(p: Int): String = memScoped { val b = allocArray<ByteVar>(4096); platform.gles2.glGetProgramInfoLog(p.toUInt(), 4095, null, b); b.toKString() }
            fun glGetShaderInfoLog(p: Int): String = memScoped { val b = allocArray<ByteVar>(4096); platform.gles2.glGetShaderInfoLog(p.toUInt(), 4095, null, b); b.toKString() }
    fun glGetProgramiv(p: Int, k: Int, a: IntArray, i: Int) = ints(1, a, i) { platform.gles2.glGetProgramiv(p.toUInt(), k.toUInt(), it) }
            fun glGetShaderiv(p: Int, k: Int, a: IntArray, i: Int) = ints(1, a, i) { platform.gles2.glGetShaderiv(p.toUInt(), k.toUInt(), it) }
            fun glGetIntegerv(k: Int, a: IntArray, i: Int) = ints(1, a, i) { platform.gles2.glGetIntegerv(k.toUInt(), it) }
            fun glLinkProgram(p: Int) = platform.gles2.glLinkProgram(p.toUInt())
            fun glPixelStorei(a: Int, b: Int) = platform.gles2.glPixelStorei(a.toUInt(), b)
            fun glReadPixels(x: Int, y: Int, w: Int, h: Int, f: Int, t: Int, b: Buffer) = Portao.dentro { platform.gles2.glReadPixels(x, y, w, h, f.toUInt(), t.toUInt(), b.aqui) }
    /** o vídeo no iPhone é uma textura comum: tira do programa o que é só do Android */
    fun glShaderSource(s: Int, c: String) = memScoped { val t = c.replace(Regex("#extension\\s+GL_OES_EGL_image_external\\w*\\s*:\\s*\\w+[ \\t]*\\n?"), "").replace("samplerExternalOES", "sampler2D"); val p = alloc<CPointerVar<ByteVar>>(); p.value = t.cstr.ptr; platform.gles2.glShaderSource(s.toUInt(), 1, p.ptr, null) }
    fun glTexImage2D(t: Int, l: Int, i: Int, w: Int, h: Int, b: Int, f: Int, k: Int, p: Buffer?) = platform.gles2.glTexImage2D(t.toUInt(), l, i, w, h, b, f.toUInt(), k.toUInt(), p?.aqui)
            fun glTexSubImage2D(t: Int, l: Int, x: Int, y: Int, w: Int, h: Int, f: Int, k: Int, p: Buffer?) = platform.gles2.glTexSubImage2D(t.toUInt(), l, x, y, w, h, f.toUInt(), k.toUInt(), p?.aqui)
            fun glTexParameteri(t: Int, k: Int, v: Int) = platform.gles2.glTexParameteri(tx(t), k.toUInt(), v)
    fun glUniform1f(l: Int, a: Float) = platform.gles2.glUniform1f(l, a)
            fun glUniform1i(l: Int, a: Int) = platform.gles2.glUniform1i(l, a)
            fun glUniform2f(l: Int, a: Float, b: Float) = platform.gles2.glUniform2f(l, a, b)
            fun glUniform3f(l: Int, a: Float, b: Float, c: Float) = platform.gles2.glUniform3f(l, a, b, c)
            fun glUniform4f(l: Int, a: Float, b: Float, c: Float, d: Float) = platform.gles2.glUniform4f(l, a, b, c, d)
            private fun fs(a: FloatArray, i: Int, f: (CPointer<FloatVar>) -> Unit) = a.usePinned { f(it.addressOf(i)) }
            fun glUniformMatrix3fv(l: Int, n: Int, t: Boolean, a: FloatArray, i: Int) = fs(a, i) { platform.gles2.glUniformMatrix3fv(l, n, 0u, it) }
            fun glUniformMatrix4fv(l: Int, n: Int, t: Boolean, a: FloatArray, i: Int) = fs(a, i) { platform.gles2.glUniformMatrix4fv(l, n, 0u, it) }
            fun glUniform1fv(l: Int, n: Int, a: FloatArray, i: Int) = fs(a, i) { platform.gles2.glUniform1fv(l, n, it) }
            fun glUniform3fv(l: Int, n: Int, a: FloatArray, i: Int) = fs(a, i) { platform.gles2.glUniform3fv(l, n, it) }
            fun glUniform4fv(l: Int, n: Int, a: FloatArray, i: Int) = fs(a, i) { platform.gles2.glUniform4fv(l, n, it) }
            fun glUniform2fv(l: Int, n: Int, a: FloatArray, i: Int) = fs(a, i) { platform.gles2.glUniform2fv(l, n, it) }
    fun glUseProgram(p: Int) = platform.gles2.glUseProgram(p.toUInt())
            fun glVertexAttribPointer(i: Int, n: Int, t: Int, z: Boolean, st: Int, b: Buffer) = platform.gles2.glVertexAttribPointer(i.toUInt(), n, t.toUInt(), if (z) 1u else 0u, st, b.aqui)
            fun glViewport(x: Int, y: Int, w: Int, h: Int) = platform.gles2.glViewport(x, y, w, h) }
object GLUtils { fun texImage2D(t: Int, l: Int, b: Bitmap, k: Int) { platform.gles2.glTexImage2D(t.toUInt(), l, 0x1908, b.width, b.height, 0, 0x1908u, 0x1401u, b.px) }; fun texSubImage2D(t: Int, l: Int, x: Int, y: Int, b: Bitmap) { platform.gles2.glTexSubImage2D(t.toUInt(), l, x, y, b.width, b.height, 0x1908u, 0x1401u, b.px) } }
