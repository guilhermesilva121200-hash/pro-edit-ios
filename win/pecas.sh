#!/bin/bash
# junta uma vez só o que vem de fora: FFmpeg (LGPL), ANGLE (BSD, do Electron), ncnn (BSD)
P=/c/pe; cd $P; export PATH=/c/mingw64/bin:$PATH
if [ ! -d ff ]; then N=$(gh release view latest -R BtbN/FFmpeg-Builds --json assets -q '.assets[].name' | tee ff.txt | grep 'win64-lgpl-shared' | grep -E '^ffmpeg-n' | sort -V | head -1); grep lgpl-shared ff.txt; echo "ffmpeg $N"; gh release download latest -R BtbN/FFmpeg-Builds -p "$N" -O ff.zip --clobber && rm -rf ff0; 7z x -y -off0 ff.zip > /dev/null && mv ff0/ffmpeg-n* ff; fi
if [ ! -d ang ]; then curl -sL -o el.zip https://github.com/electron/electron/releases/download/v33.4.11/electron-v33.4.11-win32-x64.zip; mkdir ang; 7z e -y -oang el.zip libEGL.dll libGLESv2.dll d3dcompiler_47.dll > /dev/null; ls -la ang; fi
if [ ! -d ncnn ]; then git clone -q --depth 1 -b 20240820 https://github.com/Tencent/ncnn; fi
if [ ! -f nb/src/libncnn.a ]; then cmake -G "MinGW Makefiles" -S ncnn -B nb -DCMAKE_C_COMPILER=gcc -DCMAKE_CXX_COMPILER=g++ -DCMAKE_BUILD_TYPE=Release -DNCNN_VULKAN=OFF -DNCNN_BUILD_TOOLS=OFF -DNCNN_BUILD_EXAMPLES=OFF -DNCNN_BUILD_BENCHMARK=OFF -DNCNN_BUILD_TESTS=OFF -DNCNN_PIXEL=OFF -DNCNN_PIXEL_ROTATE=OFF -DNCNN_PIXEL_AFFINE=OFF -DNCNN_PIXEL_DRAWING=OFF -DNCNN_INT8=OFF -DNCNN_BF16=OFF -DNCNN_DISABLE_RTTI=ON -DNCNN_DISABLE_EXCEPTION=ON -DNCNN_AVX512=OFF -DNCNN_XOP=OFF > nb.log 2>&1; cmake --build nb --target ncnn -j4 >> nb.log 2>&1; tail -2 nb.log; fi
if [ ! -f corte.exe ] || [ $1/win/corte.cpp -nt corte.exe ]; then
  (cd $1/win; windres u.rc -O coff -o /c/pe/u.o); g++ -O2 -static -fopenmp -fno-rtti -fno-exceptions -Incnn/src -Inb/src $1/win/corte.cpp u.o nb/src/libncnn.a -o corte.exe 2>&1 | head -20; strip corte.exe; ls -la corte.exe; fi
if [ ! -f rosto.exe ] || [ $1/win/rosto.cpp -nt rosto.exe ]; then g++ -O2 -static -fopenmp -fno-rtti -fno-exceptions -Incnn/src -Inb/src $1/win/rosto.cpp u.o nb/src/libncnn.a -o rosto.exe 2>&1 | head -20; strip rosto.exe; ls -la rosto.exe; fi
if [ ! -f voz.bin ]; then curl -sL -o voz.bin https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-small-q8_0.bin; ls -la voz.bin; fi
