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
#ifndef _GNU_SOURCE
#define _GNU_SOURCE
#endif
#include <io.h>
#include <fcntl.h>
#include <windows.h>
static long long agora(){ return std::chrono::duration_cast<std::chrono::milliseconds>(std::chrono::steady_clock::now().time_since_epoch()).count(); }
// Nucleo economico (A53/A55/A510...) misturado com forte pode atrapalhar; a frequencia engana (no Helio G96 os dois batem ~2 GHz),
// entao a escolha e pelo tipo do nucleo. modo 0 = so fortes, 1 = fortes + economicos ate 4, 2 = todos (ate 8)
static int nucleos(int modo){ SYSTEM_INFO i; GetSystemInfo(&i); int n=(int)i.dwNumberOfProcessors; int k= modo==0? n/2 : modo==1? n*3/4 : n; return std::max(1,std::min(k,16)); }
static void quieto(enum ggml_log_level l,const char*t,void*){ if(l==GGML_LOG_LEVEL_ERROR) fputs(t,stderr); }
int main(int c,char**a){
    setvbuf(stdout,nullptr,_IONBF,0); _setmode(1,_O_BINARY); SetPriorityClass(GetCurrentProcess(),BELOW_NORMAL_PRIORITY_CLASS);
    bool medir= c>=3&&!strcmp(a[2],"medir"); if(!medir&&c<5){ puts("E uso"); return 2; }
    whisper_log_set(quieto,nullptr);
    std::vector<float> pcm; if(!medir){ FILE*h=fopen(a[2],"rb"); if(!h){ puts("E audio"); return 3; } short b[4096]; size_t n; while((n=fread(b,2,4096,h))>0) for(size_t i=0;i<n;i++) pcm.push_back(b[i]/32768.f); fclose(h); }
    int th=nucleos(medir?0:atoi(a[3]));
    auto t0=agora();
    whisper_context_params cp=whisper_context_default_params(); cp.use_gpu=false; cp.flash_attn=false; cp.dtw_token_timestamps=!medir;
    // modo rapido (so para achar os assuntos num video longo): sem alinhamento fino e sem segunda tentativa
    const bool rapido= !medir&&c>6&&atoi(a[6])==1; if(rapido){ cp.dtw_token_timestamps=false; cp.flash_attn=true; }
    whisper_context*ctx=nullptr;
    { // cabecalho diz qual modelo e, para o alinhamento certo
        FILE*m=fopen(a[1],"rb"); int hd[6]={0}; if(!m||fread(hd,4,6,m)!=6){ puts("E modelo"); return 4; } fclose(m);
        cp.dtw_aheads_preset= hd[5]<=4?WHISPER_AHEADS_TINY: hd[5]<=6?WHISPER_AHEADS_BASE:WHISPER_AHEADS_SMALL;
    }
    ctx=whisper_init_from_file_with_params(a[1],cp); if(!ctx){ puts("E modelo"); return 4; }
    printf("C %lld %d\n",agora()-t0,th); t0=agora();
    if(medir){
        for(int m=0;m<3;m++){ long long mel=1LL<<60; int q=0; for(int r=0;r<2;r++){ q=nucleos(m); std::vector<float> z(16000*2,0.001f); for(size_t i=0;i<z.size();i++) z[i]=((i*7919)%1000)/50000.f;
            auto p=whisper_full_default_params(WHISPER_SAMPLING_GREEDY); p.n_threads=q; p.language="pt"; p.audio_ctx=384; p.max_tokens=8; p.single_segment=true; p.no_timestamps=true; p.temperature_inc=0; p.print_progress=false; p.no_context=true;
            auto x=agora(); whisper_full(ctx,p,z.data(),(int)z.size()); mel=std::min(mel,agora()-x); } printf("M %d %lld %d\n",m,mel,q); }
        puts("OK"); whisper_free(ctx); return 0; }
    auto p=whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
    p.n_threads=th; p.language="pt"; p.translate=false; p.no_context=true; p.token_timestamps=true; p.initial_prompt=a[4];
    p.suppress_blank=true; p.print_progress=false; p.print_realtime=false; p.print_timestamps=false; p.greedy.best_of=2; p.temperature_inc=0.4f;
    if(c>5) p.carry_initial_prompt=atoi(a[5]);
    if(rapido){ p.greedy.best_of=1; p.temperature_inc=0; }
    p.progress_callback=[](whisper_context*,whisper_state*,int x,void*){ printf("P %d\n",x); };
    if(whisper_full(ctx,p,pcm.data(),(int)pcm.size())!=0){ puts("E falhou"); return 5; }
    const int eot=whisper_token_eot(ctx);
    // fim da palavra = alinhamento do seu ultimo pedaco com letra; comeco = alinhamento do pedaco anterior
    struct P{ std::string s; double i,f,conf; int k; };
    std::vector<P> ps; double ant=0;
    for(int s=0;s<whisper_full_n_segments(ctx);s++) for(int t=0,q=whisper_full_n_tokens(ctx,s);t<q;t++){
        auto d=whisper_full_get_token_data(ctx,s,t); if(d.id>=eot) continue;
        std::string x=whisper_full_get_token_text(ctx,s,t); if(x.empty()) continue;
        double td=d.t_dtw>=0&&!rapido?d.t_dtw/100.0:d.t1/100.0; bool letra=false; for(unsigned char ch:x) if(ch>=0x80||isalnum(ch)) letra=true;
        if(rapido&&t==0) ant=whisper_full_get_segment_t0(ctx,s)/100.0;
        if(ps.empty()||x[0]==' '||t==0) ps.push_back({x,ant,td,d.p,1});
        else { auto&u=ps.back(); u.s+=x; if(letra){ u.f=td; u.conf+=d.p; u.k++; } }
        ant=td;
    }
    for(auto&x:ps){ size_t o=x.s.find_first_not_of(' '); if(o==std::string::npos) continue; printf("W %.2f %.2f %.3f %s\n",x.i,std::max(x.f,x.i),x.conf/x.k,x.s.c_str()+o); }
    printf("T %lld\n",agora()-t0); puts("OK"); if(getenv("TEMPOS")){ whisper_log_set([](enum ggml_log_level,const char*t,void*){fputs(t,stderr);},nullptr); whisper_print_timings(ctx);} whisper_free(ctx); return 0;
}
