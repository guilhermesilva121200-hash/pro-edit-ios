// Recorta um objeto apontado por uma caixa. Modelo: MobileSAM (Chaoning Zhang e outros, Apache-2.0), convertido para o ncnn.
// uso: corte objeto <e.param> <e.bin> <d.param> <d.bin> <ponto.bin> <fios>
// pedido: caixa (4 float, 0 a 1), modo (int), [modo 1: a mascara anterior, 128x128], imagem RGB 512x512
// resposta: modo 0 = 4 notas (float) e 4 mascaras 128x128; modo 1 = qual (int), nota (float) e a transparencia 512x512
#include <math.h>
#include <algorithm>
namespace ob { const int L = 512, S = 32, M = 128, N = L * L;
static float gm[2][128], pt[2][256], nm[256];
static void onda(float x, float y, float* o){ x = 2 * x - 1; y = 2 * y - 1; for (int i = 0; i < 128; i++) { float v = 6.2831853f * (x * gm[0][i] + y * gm[1][i]); o[i] = sinf(v); o[i + 128] = cosf(v); } }
static void media(const float* a, float* o, float* t, int r){ // media em volta, em duas passadas
  for (int y = 0; y < L; y++) { const float* s = a + y * L; float* d = t + y * L; float v = 0; int c = 0; for (int x = 0; x < r; x++) { v += s[x]; c++; } for (int x = 0; x < L; x++) { if (x + r < L) { v += s[x + r]; c++; } if (x - r - 1 >= 0) { v -= s[x - r - 1]; c--; } d[x] = v / c; } }
  std::vector<float> v(L, 0.f); int c = 0; for (int y = 0; y < r; y++) { for (int x = 0; x < L; x++) v[x] += t[y * L + x]; c++; } for (int y = 0; y < L; y++) { if (y + r < L) { const float* s = t + (y + r) * L; for (int x = 0; x < L; x++) v[x] += s[x]; c++; } if (y - r - 1 >= 0) { const float* s = t + (y - r - 1) * L; for (int x = 0; x < L; x++) v[x] -= s[x]; c--; } float k = 1.f / c; for (int x = 0; x < L; x++) o[y * L + x] = v[x] * k; } }
static float cub(float a, float b, float c, float d, float t){ return b + .5f * t * (c - a + t * (2 * a - 5 * b + 4 * c - d + t * (3 * (b - c) + d - a))); }
static int roda(int n, char** a){ if (n < 8) return 2; ncnn::set_cpu_powersave(getenv("PE_TODOS") ? 0 : 2); ncnn::Net e, d; for (ncnn::Net* q : {&e, &d}) { q->opt.num_threads = atoi(a[7]); q->opt.use_vulkan_compute = false; q->opt.lightmode = true; }
  if (e.load_param(a[2]) || e.load_model(a[3]) || d.load_param(a[4]) || d.load_model(a[5])) return 6; FILE* f = fopen(a[6], "rb"); if (!f) return 4; bool bom = fread(gm, 4, 256, f) == 256 && fread(pt, 4, 512, f) == 512 && fread(nm, 4, 256, f) == 256; fclose(f); if (!bom) return 4;
  ncnn::Mat pe(S, S, 256); { float o[256]; for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) { onda((x + .5f) / S, (y + .5f) / S, o); for (int c = 0; c < 256; c++) pe.channel(c).row(y)[x] = o[c]; } }
  static const float me[3] = {123.675f, 116.28f, 103.53f}, de[3] = {1 / 58.395f, 1 / 57.12f, 1 / 57.375f}; std::vector<unsigned char> px(N * 3), an(M * M), sai(N); std::vector<float> I(N), P(N), mI(N), mP(N), t1(N), t2(N), A(N), B(N), tmp(N); const unsigned char ok = 'K'; if (!manda(&ok, 1)) return 0;
  float cx[4]; int modo; while (le((unsigned char*)cx, 16)) { if (!le((unsigned char*)&modo, 4) || (modo == 1 && !le(an.data(), an.size())) || !le(px.data(), px.size())) return 0; timespec z0, z1; clock_gettime(CLOCK_MONOTONIC, &z0);
    ncnn::Mat g(L, L, 3); for (int c = 0; c < 3; c++) { float* o = g.channel(c); const unsigned char* s = px.data() + c; for (int i = 0; i < N; i++) o[i] = (s[3 * i] - me[c]) * de[c]; }
    ncnn::Mat m; { ncnn::Extractor x = e.create_extractor(); x.input("in0", g); if (x.extract("out0", m)) return 7; } for (int c = 0; c < 256; c++) { float* o = m.channel(c); for (int i = 0; i < S * S; i++) o[i] += nm[c]; }
    ncnn::Mat p(256, 2); for (int i = 0; i < 2; i++) { float* o = p.row(i); onda(cx[2 * i], cx[2 * i + 1], o); for (int c = 0; c < 256; c++) o[c] += pt[i][c]; }
    ncnn::Mat r, nt; { ncnn::Extractor x = d.create_extractor(); x.input("in0", m); x.input("in1", p); x.input("in2", pe); if (x.extract("out0", r) || x.extract("out1", nt)) return 7; } if (r.w != M || r.c != 4) return 8; float no[4]; for (int i = 0; i < 4; i++) no[i] = ((const float*)nt)[i];
    if (modo == 0) { std::vector<unsigned char> o(4 * M * M); for (int c = 0; c < 4; c++) { const float* s = r.channel(c); for (int i = 0; i < M * M; i++) o[c * M * M + i] = (unsigned char)(255.f / (1.f + expf(-std::min(20.f, std::max(-20.f, s[i])))) + .5f); } if (!manda((unsigned char*)no, 16) || !manda(o.data(), o.size())) return 0; }
    else { int q = 0; float mel = -1; for (int c = 0; c < 4; c++) { const float* s = r.channel(c); int j = 0, u = 0; for (int i = 0; i < M * M; i++) { bool x = s[i] > 0, y = an[i] > 127; j += x && y; u += x || y; } float v = u ? (float)j / u : 0; v += .05f * no[c]; if (v > mel) { mel = v; q = c; } }
      const float* s = r.channel(q); auto em = [&](int x, int y) { return s[std::min(M - 1, std::max(0, y)) * M + std::min(M - 1, std::max(0, x))]; };
      for (int y = 0; y < L; y++) { float v = (y + .5f) / 4 - .5f; int j = (int)floorf(v); float ty = v - j; for (int x = 0; x < L; x++) { float w = (x + .5f) / 4 - .5f; int i = (int)floorf(w); float tx = w - i, k[4]; for (int l = -1; l < 3; l++) k[l + 1] = cub(em(i - 1, j + l), em(i, j + l), em(i + 1, j + l), em(i + 2, j + l), tx); float z = cub(k[0], k[1], k[2], k[3], ty); int o = y * L + x; P[o] = 1.f / (1.f + expf(-std::min(20.f, std::max(-20.f, z)))); I[o] = (px[3 * o] * .30f + px[3 * o + 1] * .59f + px[3 * o + 2] * .11f) / 255.f; } }
      // a beirada segue o desenho da imagem (filtro guiado)
      const int R = 5; const float ep = 2e-4f; media(I.data(), mI.data(), tmp.data(), R); media(P.data(), mP.data(), tmp.data(), R); for (int i = 0; i < N; i++) { t1[i] = I[i] * I[i]; t2[i] = I[i] * P[i]; } media(t1.data(), A.data(), tmp.data(), R); media(t2.data(), B.data(), tmp.data(), R);
      for (int i = 0; i < N; i++) { float va = A[i] - mI[i] * mI[i], co = B[i] - mI[i] * mP[i], k = co / (va + ep); A[i] = k; B[i] = mP[i] - k * mI[i]; } media(A.data(), t1.data(), tmp.data(), R); media(B.data(), t2.data(), tmp.data(), R);
      for (int i = 0; i < N; i++) { float v = t1[i] * I[i] + t2[i]; v = (v - .5f) * 1.7f + .5f; v = std::min(1.f, std::max(0.f, v)); sai[i] = (unsigned char)(v * 255.f + .5f); }
      if (!manda((unsigned char*)&q, 4) || !manda((unsigned char*)&no[q], 4) || !manda(sai.data(), sai.size())) return 0; }
    clock_gettime(CLOCK_MONOTONIC, &z1); if (getenv("PE_TEMPO")) fprintf(stderr, "%.0f ms\n", (z1.tv_sec - z0.tv_sec) * 1e3 + (z1.tv_nsec - z0.tv_nsec) / 1e6); }
  return 0; } }
