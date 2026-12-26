// Som do Pro Edit no iPhone: uma saida so, que soma as faixas, e a entrada do microfone.
#include <AudioToolbox/AudioToolbox.h>
#include <stdatomic.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
#include <mach/mach_time.h>
#define VOZES 40
#define X __attribute__((visibility("default"),used))
typedef struct { atomic_int uso, toca; int fixo; long cap; short* b; atomic_long lido, posto; _Atomic float vol; _Atomic long long q0, t0; } Faixa;
static Faixa fs[VOZES]; static AudioUnit sai, ent; static atomic_int ligado, quer; static double taxa = 48000; static _Atomic double atraso;
static double nsPorTique(void) { static double k = 0; if (k == 0) { mach_timebase_info_data_t i; mach_timebase_info(&i); k = (double)i.numer / i.denom; } return k; }
static OSStatus mistura(void* u, AudioUnitRenderActionFlags* fl, const AudioTimeStamp* ts, UInt32 bus, UInt32 n, AudioBufferList* l) {
    float* o = (float*)l->mBuffers[0].mData; memset(o, 0, n * 8); long long hora = (long long)(ts->mHostTime * nsPorTique() + atraso * 1e9);
    for (int k = 0; k < VOZES; k++) { Faixa* f = &fs[k]; if (atomic_load(&f->uso) != 2 || !atomic_load(&f->toca)) continue; long r = atomic_load(&f->lido), w = atomic_load(&f->posto); long q = w - r; if (q > (long)n) q = n; if (q <= 0) continue; float v = f->vol / 32768.f; f->q0 = r; f->t0 = hora;
        for (long i = 0; i < q; i++) { long p = f->fixo ? r + i : (r + i) % f->cap; o[2 * i] += f->b[2 * p] * v; o[2 * i + 1] += f->b[2 * p + 1] * v; } atomic_store(&f->lido, r + q); }
    for (UInt32 i = 0; i < 2 * n; i++) { if (o[i] > 1) o[i] = 1; else if (o[i] < -1) o[i] = -1; } return 0; }
X int pe_som_liga(double lat) { atraso = lat; if (atomic_exchange(&ligado, 1)) { if (sai) AudioOutputUnitStart(sai); return 0; }
    AudioComponentDescription d = { kAudioUnitType_Output, kAudioUnitSubType_RemoteIO, kAudioUnitManufacturer_Apple, 0, 0 }; AudioComponent c = AudioComponentFindNext(0, &d); if (!c || AudioComponentInstanceNew(c, &sai)) { ligado = 0; return -1; }
    AudioStreamBasicDescription f = { taxa, kAudioFormatLinearPCM, kAudioFormatFlagIsFloat | kAudioFormatFlagIsPacked, 8, 1, 8, 2, 32, 0 }; AudioUnitSetProperty(sai, kAudioUnitProperty_StreamFormat, kAudioUnitScope_Input, 0, &f, sizeof f);
    AURenderCallbackStruct cb = { mistura, 0 }; AudioUnitSetProperty(sai, kAudioUnitProperty_SetRenderCallback, kAudioUnitScope_Input, 0, &cb, sizeof cb); UInt32 m = 4096; AudioUnitSetProperty(sai, kAudioUnitProperty_MaximumFramesPerSlice, kAudioUnitScope_Global, 0, &m, sizeof m);
    if (AudioUnitInitialize(sai) || AudioOutputUnitStart(sai)) { AudioComponentInstanceDispose(sai); sai = 0; ligado = 0; return -2; } return 0; }
X void pe_som_desliga(void) { if (sai) AudioOutputUnitStop(sai); }
X void pe_som_religa(void) { if (sai) { AudioUnitUninitialize(sai); AudioUnitInitialize(sai); AudioOutputUnitStart(sai); } }
X int pe_faixa_nova(long quadros, int fixo) { for (int k = 0; k < VOZES; k++) { int z = 0; if (atomic_compare_exchange_strong(&fs[k].uso, &z, 1)) { Faixa* f = &fs[k]; f->cap = quadros < 256 ? 256 : quadros; f->b = calloc(f->cap, 4); f->fixo = fixo; f->lido = 0; f->posto = 0; f->vol = 1; f->toca = 0; f->q0 = 0; f->t0 = 0; atomic_store(&f->uso, 2); return k; } } return -1; }
X long pe_faixa_escreve(int k, const short* s, long q) { Faixa* f = &fs[k]; if (f->fixo) { if (q > f->cap) q = f->cap; memcpy(f->b, s, q * 4); f->posto = q; return q; } long feito = 0; int volta = 0;
    while (feito < q) { long w = f->posto, livre = f->cap - (w - f->lido); if (livre <= 0) { if (!f->toca && ++volta > 40) break; usleep(2500); if (++volta > 800) break; continue; } volta = 0; long n = q - feito < livre ? q - feito : livre; for (long i = 0; i < n; i++) { long p = (w + i) % f->cap; f->b[2 * p] = s[2 * (feito + i)]; f->b[2 * p + 1] = s[2 * (feito + i) + 1]; } atomic_store(&f->posto, w + n); feito += n; } return feito; }
X void pe_faixa_toca(int k, int t) { fs[k].toca = t; }
X void pe_faixa_volta(int k) { fs[k].lido = 0; fs[k].q0 = 0; fs[k].t0 = 0; if (!fs[k].fixo) fs[k].posto = 0; }
X void pe_faixa_vol(int k, float v) { fs[k].vol = v; }
X long long pe_faixa_lido(int k) { return fs[k].lido; }
X long long pe_faixa_q(int k) { return fs[k].q0; }
X long long pe_faixa_t(int k) { return fs[k].t0; }
X void pe_faixa_solta(int k) { fs[k].toca = 0; atomic_store(&fs[k].uso, 3); usleep(30000); free(fs[k].b); fs[k].b = 0; atomic_store(&fs[k].uso, 0); }
// ---- microfone ----
static short* mb; static long mcap; static atomic_long ml, mp;
static OSStatus ouve(void* u, AudioUnitRenderActionFlags* fl, const AudioTimeStamp* ts, UInt32 bus, UInt32 n, AudioBufferList* l) { static short t[8192]; if (n > 8192) return 0; AudioBufferList b; b.mNumberBuffers = 1; b.mBuffers[0].mNumberChannels = 1; b.mBuffers[0].mDataByteSize = n * 2; b.mBuffers[0].mData = t; OSStatus r = AudioUnitRender(ent, fl, ts, bus, n, &b); if (r) return r; long w = mp; if (mcap - (w - ml) < (long)n) return 0; for (UInt32 i = 0; i < n; i++) mb[(w + i) % mcap] = t[i]; atomic_store(&mp, w + n); return 0; }
X int pe_mic_abre(void) { if (ent) return -9; AudioComponentDescription d = { kAudioUnitType_Output, kAudioUnitSubType_RemoteIO, kAudioUnitManufacturer_Apple, 0, 0 }; AudioComponent c = AudioComponentFindNext(0, &d); if (!c || AudioComponentInstanceNew(c, &ent)) return -1; UInt32 um = 1, z = 0; OSStatus r = AudioUnitSetProperty(ent, kAudioOutputUnitProperty_EnableIO, kAudioUnitScope_Input, 1, &um, 4); AudioUnitSetProperty(ent, kAudioOutputUnitProperty_EnableIO, kAudioUnitScope_Output, 0, &z, 4);
    AudioStreamBasicDescription f = { taxa, kAudioFormatLinearPCM, kAudioFormatFlagIsSignedInteger | kAudioFormatFlagIsPacked, 2, 1, 2, 1, 16, 0 }; if (!r) r = AudioUnitSetProperty(ent, kAudioUnitProperty_StreamFormat, kAudioUnitScope_Output, 1, &f, sizeof f); AURenderCallbackStruct cb = { ouve, 0 }; if (!r) r = AudioUnitSetProperty(ent, kAudioOutputUnitProperty_SetInputCallback, kAudioUnitScope_Global, 0, &cb, sizeof cb); mcap = 48000 * 4; mb = calloc(mcap, 2); ml = 0; mp = 0; if (!r) r = AudioUnitInitialize(ent); if (r) { AudioComponentInstanceDispose(ent); ent = 0; free(mb); mb = 0; } return r; }
X int pe_mic_grava(int g) { return ent ? (g ? AudioOutputUnitStart(ent) : AudioOutputUnitStop(ent)) : -1; }
X long pe_mic_le(short* o, long n) { long r = ml, q = mp - r; if (q > n) q = n; for (long i = 0; i < q; i++) o[i] = mb[(r + i) % mcap]; atomic_store(&ml, r + q); return q; }
X void pe_mic_fecha(void) { if (ent) { AudioOutputUnitStop(ent); AudioUnitUninitialize(ent); AudioComponentInstanceDispose(ent); ent = 0; free(mb); mb = 0; } }
