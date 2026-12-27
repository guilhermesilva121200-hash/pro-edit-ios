#!/bin/bash
# monta o programa inteiro no Windows e testa
R=$PWD; P=/c/pe; J="$JAVA_HOME_21_X64"; export PATH="/c/mingw64/bin:$J/bin:$PATH"; W=$(cygpath -w $P)
bash win/pecas.sh $R
echo "== nativo"; D=$P/ProEdit; NUM=$(cat win/num); rm -rf $D; B=$D/base; mkdir -p $B/java $B/nativo $B/recursos
gcc -O2 -shared -D_WIN32_WINNT=0x0A00 -I"$J/include" -I"$J/include/win32" -Iwin/inc -I$P/ff/include nat/av.c nat/gl.c -o $B/nativo/proedit.dll -L$P/ff/lib $P/ang/libEGL.dll $P/ang/libGLESv2.dll -lavcodec -lavformat -lavutil -lswscale -lswresample -lgdi32 -luser32 -static-libgcc -Wl,-Bstatic -lwinpthread -Wl,-Bdynamic 2>&1 | grep -E "error|undefined|cannot" | head -30
strip $B/nativo/proedit.dll; cp $P/ang/*.dll $B/nativo/; cp $P/ff/bin/{avcodec,avformat,avutil,swscale,swresample}*.dll $B/nativo/; cp win/fala.exe win/fala0.exe $P/corte.exe $P/rosto.exe $B/nativo/; ls -la $B/nativo | awk '{print $5,$9}'
cp java/*.jar $B/java/; rmdir $B/recursos; rm -rf /c/pe/rj; mkdir /c/pe/rj; cp -r recursos /c/pe/rj/assets; (cd /c/pe/rj; jar cf0 rec.jar assets); cp /c/pe/rj/rec.jar $B/java/recursos.jar; echo $NUM > $B/num
[ -d $P/run ] || "$J/bin/jlink" --add-modules java.base,java.desktop,java.net.http,java.management,jdk.management,java.naming,java.logging,jdk.crypto.ec,jdk.crypto.mscapi,jdk.unsupported,jdk.charsets,jdk.localedata --include-locales=pt,en --strip-debug --no-header-files --no-man-pages --compress zip-6 --generate-cds-archive --output $P/run
if [ -f win/sombra ]; then echo '== sombreadores'; gcc -O1 -Iwin/inc win/st.c $P/ang/libEGL.dll $P/ang/libGLESv2.dll -o $P/ang/st.exe; $P/ang/st.exe; for f in sombras/*.frag; do r=$($P/ang/st.exe $f 2>&1); c=$?; [ "$c$r" = 0ok ] || echo "$f $c $r"; done | cut -c1-700; fi
P0=1; for t in $(cat win/testes 2>/dev/null); do echo "== $t"; o=${t#*@}; n=${t%%@*}; X="-Dlarg=1600 -Dalt=900 -Dpro.jeito=mesa"; [ "$o" = cel ] && X="-Dpro.jeito=celular"; [ "$o" = nada ] && X="-Dlarg=1600 -Dalt=900"
  mkdir -p $P/out/dados/arquivos; cp testes/* $P/out/ 2>/dev/null; timeout 500 "$P/run/bin/java" -XX:MaxRAMPercentage=50 -Dsun.java2d.d3d=false -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -Dso=$n $X -Dpro.voz="$W\\voz.bin" -Dpro.aqui="$W\\ProEdit" -Dpro.out="C:/pe/out" -Dpro.dados="$W\\out\\dados" -Dpro.publica="$W\\out\\publica" -Dpro.classe=br.proedit.pc.ProvaKt -cp java/partida/partida.jar Partida 2>&1 | cut -c1-900 | tail -80; mkdir -p res/fotos; for f in $P/out/fotos/*.png; do [ -f $f ] && $P/ff/bin/ffmpeg -v error -y -i $f -vf "scale='min(1600,iw)':-1" -q:v 4 res/fotos/$n-$(basename $f .png).jpg; done; rm -rf $P/out/fotos; for h in hs_err*.log; do [ -f $h ] && mv $h res/; done; rm -f *.mdmp; done
[ -f win/pacote ] && bash win/pacote.sh $R && bash win/instalado.sh $R
true
