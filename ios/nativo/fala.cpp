// Transcricao fora da rede: fala <modelo> <pcm s16le 16k mono> <modo de nucleos> <texto-guia>
//                           fala <modelo> medir   -> M <modo> <ms>, para escolher o modo mais rapido do aparelho
// Saida, uma por linha:  C <ms carregar> | P <pct> | W <ini> <fim> <conf> <texto> | T <ms> | OK
#include "whisper.h"
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <string>
#include <vector>
#include <chrono>
#include <algorithm>
#include <cstdarg>
#include <atomic>
#include <sys/sysctl.h>
static long long agora(){ return std::chrono::duration_cast<std::chrono::milliseconds>(std::chrono::steady_clock::now().time_since_epoch()).count(); }
typedef void (*Linha)(void*,const char*);
static thread_local Linha gl; static thread_local void* gu; static std::atomic<int> parar;
static void dize(const char*f,...){ char b[4096]; va_list v; va_start(v,f); vsnprintf(b,sizeof b,f,v); va_end(v); size_t n=strlen(b); while(n&&b[n-1]=='\n') b[--n]=0; gl(gu,b); }
// modo 0 = so os nucleos fortes; os outros usam mais nucleos
static int nucleos(int modo){ int f=2,t=4; size_t z=sizeof f; sysctlbyname("hw.perflevel0.logicalcpu",&f,&z,0,0); z=sizeof t; sysctlbyname("hw.logicalcpu",&t,&z,0,0); return modo==0?std::max(1,f):modo==1?std::min(4,t):std::min(6,t); }
static void quieto(enum ggml_log_level l,const char*t,void*){ if(l==GGML_LOG_LEVEL_ERROR) fputs(t,stderr); }
extern "C" __attribute__((visibility("default"),used)) void pe_fala_para(){ parar=1; }
extern "C" __attribute__((visibility("default"),used)) int pe_fala(int c,const char**a,Linha l,void*u){
    gl=l; gu=u; parar=0;
    bool medir= c>=3&&!strcmp(a[2],"medir"); if(!medir&&c<5){ dize("E uso"); return 2; }
    whisper_log_set(quieto,nullptr);
    std::vector<float> pcm; if(!medir){ FILE*h=fopen(a[2],"rb"); if(!h){ dize("E audio"); return 3; } short b[4096]; size_t n; while((n=fread(b,2,4096,h))>0) for(size_t i=0;i<n;i++) pcm.push_back(b[i]/32768.f); fclose(h); }
    int th=nucleos(medir?0:atoi(a[3]));
    auto t0=agora();
    whisper_context_params cp=whisper_context_default_params(); cp.use_gpu=false; cp.flash_attn=false; cp.dtw_token_timestamps=!medir;
    whisper_context*ctx=nullptr;
    { // cabecalho diz qual modelo e, para o alinhamento certo
        FILE*m=fopen(a[1],"rb"); int hd[6]={0}; if(!m||fread(hd,4,6,m)!=6){ dize("E modelo"); return 4; } fclose(m);
        cp.dtw_aheads_preset= hd[5]<=4?WHISPER_AHEADS_TINY: hd[5]<=6?WHISPER_AHEADS_BASE:WHISPER_AHEADS_SMALL;
    }
    ctx=whisper_init_from_file_with_params(a[1],cp); if(!ctx){ dize("E modelo"); return 4; }
    dize("C %lld %d\n",agora()-t0,th); t0=agora();
    if(medir){
        for(int m=0;m<3;m++){ long long mel=1LL<<60; int q=0; for(int r=0;r<2;r++){ q=nucleos(m); std::vector<float> z(16000*2,0.001f); for(size_t i=0;i<z.size();i++) z[i]=((i*7919)%1000)/50000.f;
            auto p=whisper_full_default_params(WHISPER_SAMPLING_GREEDY); p.n_threads=q; p.language="pt"; p.audio_ctx=384; p.max_tokens=8; p.single_segment=true; p.no_timestamps=true; p.temperature_inc=0; p.print_progress=false; p.no_context=true;
            auto x=agora(); whisper_full(ctx,p,z.data(),(int)z.size()); mel=std::min(mel,agora()-x); } dize("M %d %lld %d\n",m,mel,q); }
        dize("OK"); whisper_free(ctx); return 0; }
    auto p=whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
    p.n_threads=th; p.language="pt"; p.translate=false; p.no_context=true; p.token_timestamps=true; p.initial_prompt=a[4];
    p.suppress_blank=true; p.print_progress=false; p.print_realtime=false; p.print_timestamps=false; p.greedy.best_of=2; p.temperature_inc=0.4f;
    if(c>5) p.carry_initial_prompt=atoi(a[5]);
    p.progress_callback=[](whisper_context*,whisper_state*,int x,void*){ dize("P %d",x); };
    p.abort_callback=[](void*)->bool{ return parar!=0; };
    if(whisper_full(ctx,p,pcm.data(),(int)pcm.size())!=0){ dize("E falhou"); whisper_free(ctx); return 5; }
    const int eot=whisper_token_eot(ctx);
    // fim da palavra = alinhamento do seu ultimo pedaco com letra; comeco = alinhamento do pedaco anterior
    struct P{ std::string s; double i,f,conf; int k; };
    std::vector<P> ps; double ant=0;
    for(int s=0;s<whisper_full_n_segments(ctx);s++) for(int t=0,q=whisper_full_n_tokens(ctx,s);t<q;t++){
        auto d=whisper_full_get_token_data(ctx,s,t); if(d.id>=eot) continue;
        std::string x=whisper_full_get_token_text(ctx,s,t); if(x.empty()) continue;
        double td=d.t_dtw>=0?d.t_dtw/100.0:d.t1/100.0; bool letra=false; for(unsigned char ch:x) if(ch>=0x80||isalnum(ch)) letra=true;
        if(ps.empty()||x[0]==' '||t==0) ps.push_back({x,ant,td,d.p,1});
        else { auto&u=ps.back(); u.s+=x; if(letra){ u.f=td; u.conf+=d.p; u.k++; } }
        ant=td;
    }
    for(auto&x:ps){ size_t o=x.s.find_first_not_of(' '); if(o==std::string::npos) continue; dize("W %.2f %.2f %.3f %s\n",x.i,std::max(x.f,x.i),x.conf/x.k,x.s.c_str()+o); }
    dize("T %lld\n",agora()-t0); dize("OK"); whisper_free(ctx); return 0;
}
