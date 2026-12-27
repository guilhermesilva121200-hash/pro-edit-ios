#include <jni.h>
#include <EGL/egl.h>
#include <EGL/eglext.h>
#include <GLES2/gl2.h>
#include <stdlib.h>
#include <string.h>
#include <stdint.h>
#define G(r,n) JNIEXPORT r JNICALL Java_android_opengl_GLES20_##n
#define A JNIEnv*e,jclass c
static void*P(JNIEnv*e,jobject b){return b?(*e)->GetDirectBufferAddress(e,b):0;}
G(void,glActiveTexture)(A,jint a){glActiveTexture(a);} G(void,glAttachShader)(A,jint a,jint b){glAttachShader(a,b);} G(void,glBindFramebuffer)(A,jint a,jint b){glBindFramebuffer(a,b);}
G(void,glBindTexture)(A,jint a,jint b){glBindTexture(a==0x8D65?GL_TEXTURE_2D:a,b);} G(void,glBlendFunc)(A,jint a,jint b){glBlendFunc(a,b);} G(jint,glCheckFramebufferStatus)(A,jint a){return glCheckFramebufferStatus(a);}
G(void,glClear)(A,jint a){glClear(a);} G(void,glClearColor)(A,jfloat a,jfloat b,jfloat d,jfloat f){glClearColor(a,b,d,f);} G(void,glCompileShader)(A,jint a){glCompileShader(a);}
G(jint,glCreateProgram)(A){return glCreateProgram();} G(jint,glCreateShader)(A,jint a){return glCreateShader(a);} G(void,glDisable)(A,jint a){glDisable(a);} G(void,glEnable)(A,jint a){glEnable(a);}
G(void,glDrawArrays)(A,jint a,jint b,jint d){glDrawArrays(a,b,d);} G(void,glEnableVertexAttribArray)(A,jint a){glEnableVertexAttribArray(a);} G(void,glFramebufferTexture2D)(A,jint a,jint b,jint d,jint f,jint g){glFramebufferTexture2D(a,b,d,f,g);}
static void ia(JNIEnv*e,jintArray v,jint o,int n,GLint*x){(*e)->SetIntArrayRegion(e,v,o,n,(jint*)x);}
G(void,glGenFramebuffers)(A,jint n,jintArray v,jint o){GLuint x[8];glGenFramebuffers(n,x);ia(e,v,o,n,(GLint*)x);} G(void,glGenTextures)(A,jint n,jintArray v,jint o){GLuint x[8];glGenTextures(n,x);ia(e,v,o,n,(GLint*)x);}
G(void,glDeleteTextures)(A,jint n,jintArray v,jint o){jint x[8];(*e)->GetIntArrayRegion(e,v,o,n,x);glDeleteTextures(n,(GLuint*)x);}
static int loc(JNIEnv*e,jint p,jstring s,int u){const char*x=(*e)->GetStringUTFChars(e,s,0);int r=u?glGetUniformLocation(p,x):glGetAttribLocation(p,x);(*e)->ReleaseStringUTFChars(e,s,x);return r;}
G(jint,glGetAttribLocation)(A,jint p,jstring s){return loc(e,p,s,0);} G(jint,glGetUniformLocation)(A,jint p,jstring s){return loc(e,p,s,1);}
G(jstring,glGetProgramInfoLog)(A,jint p){char b[4096]="";glGetProgramInfoLog(p,4095,0,b);return (*e)->NewStringUTF(e,b);} G(jstring,glGetShaderInfoLog)(A,jint p){char b[4096]="";glGetShaderInfoLog(p,4095,0,b);return (*e)->NewStringUTF(e,b);}
G(void,glGetProgramiv)(A,jint p,jint q,jintArray v,jint o){GLint x=0;glGetProgramiv(p,q,&x);ia(e,v,o,1,&x);} G(void,glGetShaderiv)(A,jint p,jint q,jintArray v,jint o){GLint x=0;glGetShaderiv(p,q,&x);ia(e,v,o,1,&x);}
G(void,glLinkProgram)(A,jint a){glLinkProgram(a);} G(void,glPixelStorei)(A,jint a,jint b){glPixelStorei(a,b);} G(void,sh)(A,jint s,jstring t){const char*x=(*e)->GetStringUTFChars(e,t,0);glShaderSource(s,1,&x,0);(*e)->ReleaseStringUTFChars(e,t,x);}
G(void,glTexImage2D)(A,jint a,jint b,jint d,jint w,jint h,jint f,jint g,jint i,jobject p){glTexImage2D(a,b,d,w,h,f,g,i,P(e,p));} G(void,sub)(A,jint w,jint h,jobject p){glTexSubImage2D(GL_TEXTURE_2D,0,0,0,w,h,GL_RGBA,GL_UNSIGNED_BYTE,P(e,p));}
G(void,glTexParameteri)(A,jint a,jint b,jint d){glTexParameteri(a==0x8D65?GL_TEXTURE_2D:a,b,d);} G(void,glUniform1f)(A,jint l,jfloat a){glUniform1f(l,a);} G(void,glUniform1i)(A,jint l,jint a){glUniform1i(l,a);} G(void,glUniform2f)(A,jint l,jfloat a,jfloat b){glUniform2f(l,a,b);}
G(void,glUniform3f)(A,jint l,jfloat a,jfloat b,jfloat d){glUniform3f(l,a,b,d);} G(void,glUniform4f)(A,jint l,jfloat a,jfloat b,jfloat d,jfloat f){glUniform4f(l,a,b,d,f);}
G(void,glUniformMatrix3fv)(A,jint l,jint n,jboolean t,jfloatArray v,jint o){jfloat x[9];(*e)->GetFloatArrayRegion(e,v,o,9,x);glUniformMatrix3fv(l,n,t,x);} G(void,glUseProgram)(A,jint a){glUseProgram(a);} G(void,glViewport)(A,jint a,jint b,jint d,jint f){glViewport(a,b,d,f);}
G(void,vap)(A,jint i,jint n,jint t,jboolean z,jint s,jobject b,jint off){glVertexAttribPointer(i,n,t,z,s,(char*)P(e,b)+off);} G(void,glReadPixels)(A,jint w,jint h,jobject b){glReadPixels(0,0,w,h,GL_RGBA,GL_UNSIGNED_BYTE,P(e,b));} G(void,rp)(A,jint x,jint y,jint w,jint h,jobject b){glReadPixels(x,y,w,h,GL_RGBA,GL_UNSIGNED_BYTE,P(e,b));} G(void,glDeleteFramebuffers)(A,jint n,jintArray v,jint o){jint x[8];(*e)->GetIntArrayRegion(e,v,o,n,x);glDeleteFramebuffers(n,(GLuint*)x);} G(jint,glGetError)(A){return glGetError();}

static EGLDisplay D;static EGLConfig C;
static void abreTela(void){
#ifdef _WIN32
D=eglGetDisplay(EGL_DEFAULT_DISPLAY);
#else
D=eglGetPlatformDisplay(EGL_PLATFORM_SURFACELESS_MESA,EGL_DEFAULT_DISPLAY,0);
#endif
}
#define E(r,n) JNIEXPORT r JNICALL Java_android_opengl_EGL14_##n
E(jboolean,ini)(A){abreTela();EGLint a,b,n=0;if(!eglInitialize(D,&a,&b))return 0;EGLint q[]={EGL_SURFACE_TYPE,EGL_PBUFFER_BIT,EGL_RENDERABLE_TYPE,EGL_OPENGL_ES2_BIT,EGL_RED_SIZE,8,EGL_GREEN_SIZE,8,EGL_BLUE_SIZE,8,EGL_ALPHA_SIZE,8,EGL_NONE};eglBindAPI(EGL_OPENGL_ES_API);return eglChooseConfig(D,q,&C,1,&n)&&n>0;}
E(jlong,ctx)(A){eglBindAPI(EGL_OPENGL_ES_API);EGLint q[]={EGL_CONTEXT_CLIENT_VERSION,2,EGL_NONE};return (jlong)eglCreateContext(D,C,0,q);} E(jlong,sup)(A,jint w,jint h){EGLint q[]={EGL_WIDTH,w,EGL_HEIGHT,h,EGL_NONE};return (jlong)eglCreatePbufferSurface(D,C,q);}
E(jboolean,cur)(A,jlong s,jlong x){eglBindAPI(EGL_OPENGL_ES_API);return eglMakeCurrent(D,(EGLSurface)s,(EGLSurface)s,(EGLContext)x);} E(void,del)(A,jlong s,jlong x){if(s)eglDestroySurface(D,(EGLSurface)s);if(x)eglDestroyContext(D,(EGLContext)x);} E(void,flush)(A){glFinish();}

/* o que esta desenhado agora, em pe, do jeito que a tela do Java quer (0xAARRGGBB) */
E(void,quadro)(A,jint w,jint h,jintArray o){size_t n=(size_t)w*h;uint32_t*t=malloc(n*4);glBindFramebuffer(GL_FRAMEBUFFER,0);glPixelStorei(GL_PACK_ALIGNMENT,4);glReadPixels(0,0,w,h,GL_RGBA,GL_UNSIGNED_BYTE,t);uint32_t*d=(*e)->GetPrimitiveArrayCritical(e,o,0);for(int y=0;y<h;y++){uint32_t*a=t+(size_t)(h-1-y)*w,*b=d+(size_t)y*w;for(int x=0;x<w;x++){uint32_t v=a[x];b[x]=0xff000000u|(v&255)<<16|(v&0xff00)|(v>>16&255);}}(*e)->ReleasePrimitiveArrayCritical(e,o,d,0);free(t);}
E(jstring,placa)(A){const char*r=(const char*)glGetString(GL_RENDERER);return (*e)->NewStringUTF(e,r?r:"");}
G(void,textura)(A,jint w,jint h,jintArray p,jboolean novo){jint*d=(*e)->GetPrimitiveArrayCritical(e,p,0);size_t n=(size_t)w*h;uint32_t*t=malloc(n*4);for(size_t i=0;i<n;i++){uint32_t c=(uint32_t)d[i];t[i]=(c&0xff00ff00u)|(c>>16&255)|(c&255)<<16;}(*e)->ReleasePrimitiveArrayCritical(e,p,d,JNI_ABORT);if(novo)glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA,w,h,0,GL_RGBA,GL_UNSIGNED_BYTE,t);else glTexSubImage2D(GL_TEXTURE_2D,0,0,0,w,h,GL_RGBA,GL_UNSIGNED_BYTE,t);free(t);}

/* a barra de título escura do Windows 10 e 11 */
#ifdef _WIN32
#include <windows.h>
#endif
JNIEXPORT void JNICALL Java_pc_Janela_escura(JNIEnv *e, jclass c, jstring t, jboolean s) {
#ifdef _WIN32
    const jchar *w = (*e)->GetStringChars(e, t, 0); jsize n = (*e)->GetStringLength(e, t); WCHAR b[128]; if (n > 127) n = 127; for (jsize i = 0; i < n; i++) b[i] = w[i]; b[n] = 0; (*e)->ReleaseStringChars(e, t, w);
    HWND h = FindWindowW(L"SunAwtFrame", b); HMODULE d = LoadLibraryW(L"dwmapi.dll"); if (!h || !d) return; typedef HRESULT(WINAPI * F)(HWND, DWORD, LPCVOID, DWORD); F f = (F)(void *)GetProcAddress(d, "DwmSetWindowAttribute"); BOOL v = s ? TRUE : FALSE; if (f && f(h, 20, &v, sizeof v) != 0) f(h, 19, &v, sizeof v);
#endif
}
JNIEXPORT jboolean JNICALL Java_pc_Janela_avx2(JNIEnv *e, jclass c) { __builtin_cpu_init(); return __builtin_cpu_supports("avx2") && __builtin_cpu_supports("fma"); }
