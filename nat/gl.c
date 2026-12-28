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

/* No Windows cada contexto tem a própria ligação com a placa (um aparelho D3D11 só dele): o ANGLE não aguenta dois fios desenhando no mesmo. No Linux uma serve para todos */
#ifdef _WIN32
#include <windows.h>
#endif
typedef struct{EGLContext c;EGLDisplay d;EGLConfig f;void*dc;void*w;}Liga;static Liga ligas[64];static __thread EGLDisplay D;static __thread EGLConfig C;static EGLDisplay D0;static EGLConfig C0;
static int prepara(EGLDisplay d,EGLConfig*c){EGLint a,b,n=0;if(!d||!eglInitialize(d,&a,&b))return 0;EGLint q[]={EGL_SURFACE_TYPE,EGL_PBUFFER_BIT,EGL_RENDERABLE_TYPE,EGL_OPENGL_ES2_BIT,EGL_RED_SIZE,8,EGL_GREEN_SIZE,8,EGL_BLUE_SIZE,8,EGL_ALPHA_SIZE,8,EGL_NONE};eglBindAPI(EGL_OPENGL_ES_API);return eglChooseConfig(d,q,c,1,&n)&&n>0;}
#ifdef _WIN32
static CRITICAL_SECTION sec;static volatile LONG temSec;
static void tranca(void){if(InterlockedCompareExchange(&temSec,1,0)==0){InitializeCriticalSection(&sec);temSec=2;}while(temSec!=2)Sleep(0);EnterCriticalSection(&sec);}
#define SOLTA LeaveCriticalSection(&sec)
#else
#include <pthread.h>
static pthread_mutex_t sec=PTHREAD_MUTEX_INITIALIZER;
#define tranca() pthread_mutex_lock(&sec)
#define SOLTA pthread_mutex_unlock(&sec)
#endif
#define E(r,n) JNIEXPORT r JNICALL Java_android_opengl_EGL14_##n
E(jboolean,ini)(A){
#ifdef _WIN32
return 1;
#else
tranca();if(!D0){EGLDisplay d=eglGetPlatformDisplay(EGL_PLATFORM_SURFACELESS_MESA,EGL_DEFAULT_DISPLAY,0);if(prepara(d,&C0))D0=d;}SOLTA;return D0!=0;
#endif
}
E(jlong,ctx)(A){void*dc=0;void*jan=0;tranca();
#ifdef _WIN32
D=0;/* o ANGLE só abre um aparelho separado para a tela de uma janela de verdade: cada contexto ganha uma escondida */
for(int k=0;k<3&&!D;k++){jan=CreateWindowExA(0,"STATIC","",WS_POPUP,0,0,8,8,0,0,0,0);dc=GetDC(jan);EGLAttrib q[]={0x3203,0x3208,0x3209,k==1?0x320B:0x320A,EGL_NONE};EGLDisplay d=k==2?eglGetDisplay(EGL_DEFAULT_DISPLAY):eglGetPlatformDisplay(0x3202,dc,q);if(prepara(d,&C))D=d;else{ReleaseDC(jan,dc);DestroyWindow(jan);dc=0;jan=0;}}
#else
D=D0;C=C0;
#endif
if(!D){SOLTA;return 0;}EGLint q[]={EGL_CONTEXT_CLIENT_VERSION,2,EGL_NONE};eglBindAPI(EGL_OPENGL_ES_API);EGLContext x=eglCreateContext(D,C,0,q);/* o ANGLE dá o mesmo número (1, 2…) a contextos de aparelhos diferentes: quem identifica é a posição na lista, nunca o número dele */
int n=-1;if(x)for(int i=0;i<64;i++)if(!ligas[i].c){ligas[i]=(Liga){x,D,C,dc,jan};n=i;break;}SOLTA;return n+1;}
static Liga*de(jlong x){return x>0&&x<=64&&ligas[x-1].c?&ligas[x-1]:0;}
void*pe_contexto(jlong x){Liga*l=de(x);return l?l->c:0;}
E(jlong,sup)(A,jint w,jint h){EGLint q[]={EGL_WIDTH,w,EGL_HEIGHT,h,EGL_NONE};return (jlong)eglCreatePbufferSurface(D,C,q);}
E(jboolean,cur)(A,jlong s,jlong x){tranca();Liga*l=de(x);EGLContext k=l?l->c:0;if(l){D=l->d;C=l->f;}SOLTA;if(!D)return x==0;eglBindAPI(EGL_OPENGL_ES_API);return eglMakeCurrent(D,l?(EGLSurface)s:0,l?(EGLSurface)s:0,k);}
E(void,del)(A,jlong s,jlong x){tranca();Liga*l=de(x);EGLDisplay q=l?l->d:D;if(s&&q)eglDestroySurface(q,(EGLSurface)s);if(l){eglDestroyContext(l->d,l->c);
#ifdef _WIN32
eglTerminate(l->d);if(l->dc)ReleaseDC(l->w,l->dc);if(l->w)DestroyWindow(l->w);if(D==l->d)D=0;
#endif
l->c=0;}SOLTA;} E(void,flush)(A){glFinish();}

/* o que esta desenhado agora, em pe, do jeito que a tela do Java quer (0xAARRGGBB) */
E(void,quadro)(A,jint w,jint h,jintArray o){size_t n=(size_t)w*h;uint32_t*t=malloc(n*4);glBindFramebuffer(GL_FRAMEBUFFER,0);glPixelStorei(GL_PACK_ALIGNMENT,4);glReadPixels(0,0,w,h,GL_RGBA,GL_UNSIGNED_BYTE,t);uint32_t*d=(*e)->GetPrimitiveArrayCritical(e,o,0);for(int y=0;y<h;y++){uint32_t*a=t+(size_t)(h-1-y)*w,*b=d+(size_t)y*w;for(int x=0;x<w;x++){uint32_t v=a[x];b[x]=0xff000000u|(v&255)<<16|(v&0xff00)|(v>>16&255);}}(*e)->ReleasePrimitiveArrayCritical(e,o,d,0);free(t);}
E(jstring,placa)(A){const char*r=(const char*)glGetString(GL_RENDERER);return (*e)->NewStringUTF(e,r?r:"");}
G(void,textura)(A,jint w,jint h,jintArray p,jboolean novo){jint*d=(*e)->GetPrimitiveArrayCritical(e,p,0);size_t n=(size_t)w*h;uint32_t*t=malloc(n*4);for(size_t i=0;i<n;i++){uint32_t c=(uint32_t)d[i];t[i]=(c&0xff00ff00u)|(c>>16&255)|(c&255)<<16;}(*e)->ReleasePrimitiveArrayCritical(e,p,d,JNI_ABORT);if(novo)glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA,w,h,0,GL_RGBA,GL_UNSIGNED_BYTE,t);else glTexSubImage2D(GL_TEXTURE_2D,0,0,0,w,h,GL_RGBA,GL_UNSIGNED_BYTE,t);free(t);}

/* a barra de título escura do Windows 10 e 11 */
JNIEXPORT void JNICALL Java_pc_Janela_escura(JNIEnv *e, jclass c, jstring t, jboolean s) {
#ifdef _WIN32
    const jchar *w = (*e)->GetStringChars(e, t, 0); jsize n = (*e)->GetStringLength(e, t); WCHAR b[128]; if (n > 127) n = 127; for (jsize i = 0; i < n; i++) b[i] = w[i]; b[n] = 0; (*e)->ReleaseStringChars(e, t, w);
    HWND h = FindWindowW(L"SunAwtFrame", b); HMODULE d = LoadLibraryW(L"dwmapi.dll"); if (!h || !d) return; typedef HRESULT(WINAPI * F)(HWND, DWORD, LPCVOID, DWORD); F f = (F)(void *)GetProcAddress(d, "DwmSetWindowAttribute"); BOOL v = s ? TRUE : FALSE; if (f && f(h, 20, &v, sizeof v) != 0) f(h, 19, &v, sizeof v); SetWindowPos(h, 0, 0, 0, 0, 0, SWP_NOMOVE | SWP_NOSIZE | SWP_NOZORDER | SWP_NOACTIVATE | SWP_FRAMECHANGED);
#endif
}
JNIEXPORT jboolean JNICALL Java_pc_Janela_avx2(JNIEnv *e, jclass c) { __builtin_cpu_init(); return __builtin_cpu_supports("avx2") && __builtin_cpu_supports("fma"); }

#ifdef _WIN32
#define COBJMACROS
#include <initguid.h>
#include <shobjidl.h>
#include <shlobj.h>
static wchar_t *largo(JNIEnv *e, jstring s) { int n = (*e)->GetStringLength(e, s); wchar_t *w = calloc(n + 1, sizeof *w); (*e)->GetStringRegion(e, s, 0, n, (jchar *)w); return w; }
/** a janela deste programa com esse título (pode haver outra igual, de outro processo) */
static HWND minha(const wchar_t *t) { HWND h = 0; while ((h = FindWindowExW(0, h, 0, t))) { DWORD p = 0; GetWindowThreadProcessId(h, &p); if (p == GetCurrentProcessId() && IsWindowVisible(h)) return h; } return 0; }
JNIEXPORT jobjectArray JNICALL Java_pc_Janela_arquivos(JNIEnv *e, jclass k, jstring dona, jstring tit, jstring nome, jstring finais, jstring pasta, jboolean varios) {
    HRESULT ci = CoInitializeEx(0, COINIT_APARTMENTTHREADED | COINIT_DISABLE_OLE1DDE); IFileOpenDialog *d = 0; jobjectArray r = 0; jclass S = (*e)->FindClass(e, "java/lang/String");
    if (SUCCEEDED(CoCreateInstance(&CLSID_FileOpenDialog, 0, CLSCTX_INPROC_SERVER, &IID_IFileOpenDialog, (void **)&d))) {
        wchar_t *wd = largo(e, dona), *wt = largo(e, tit), *wn = largo(e, nome), *wf = largo(e, finais), *wp = largo(e, pasta); DWORD o = 0; IFileOpenDialog_GetOptions(d, &o); IFileOpenDialog_SetOptions(d, o | FOS_FORCEFILESYSTEM | FOS_FILEMUSTEXIST | FOS_PATHMUSTEXIST | (varios ? FOS_ALLOWMULTISELECT : 0)); IFileOpenDialog_SetTitle(d, wt);
        if (*wf) { COMDLG_FILTERSPEC fs[2] = {{wn, wf}, {L"Todos os arquivos", L"*.*"}}; IFileOpenDialog_SetFileTypes(d, 2, fs); IFileOpenDialog_SetFileTypeIndex(d, 1); }
        if (*wp) { IShellItem *i = 0; if (SUCCEEDED(SHCreateItemFromParsingName(wp, 0, &IID_IShellItem, (void **)&i))) { IFileOpenDialog_SetFolder(d, i); IShellItem_Release(i); } }
        HRESULT h = IFileOpenDialog_Show(d, *wd ? minha(wd) : 0);
        if (SUCCEEDED(h)) { IShellItemArray *l = 0; DWORD n = 0; if (SUCCEEDED(IFileOpenDialog_GetResults(d, &l))) { IShellItemArray_GetCount(l, &n); r = (*e)->NewObjectArray(e, n, S, 0); for (DWORD j = 0; j < n; j++) { IShellItem *i = 0; wchar_t *c = 0; if (SUCCEEDED(IShellItemArray_GetItemAt(l, j, &i))) { if (SUCCEEDED(IShellItem_GetDisplayName(i, SIGDN_FILESYSPATH, &c))) { jstring x = (*e)->NewString(e, (jchar *)c, (jsize)wcslen(c)); (*e)->SetObjectArrayElement(e, r, j, x); (*e)->DeleteLocalRef(e, x); CoTaskMemFree(c); } IShellItem_Release(i); } } IShellItemArray_Release(l); } }
        else if (h == HRESULT_FROM_WIN32(ERROR_CANCELLED)) r = (*e)->NewObjectArray(e, 0, S, 0);
        free(wd); free(wt); free(wn); free(wf); free(wp); IFileOpenDialog_Release(d); }
    if (SUCCEEDED(ci)) CoUninitialize(); return r; }
#endif
