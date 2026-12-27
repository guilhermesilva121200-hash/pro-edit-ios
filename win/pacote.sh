#!/bin/bash
# programa de instalar + lista da atualização
R=$1; P=/c/pe; J="$JAVA_HOME_21_X64"; VER=$(cat $R/win/versao); NUM=$(cat $R/win/num); BASE=$(cat $R/win/base); cd $P; echo "== pacote $VER ($NUM, base $BASE)"
rm -rf im; "$J/bin/jpackage" --type app-image --dest im --name ProEdit --input $R/java/partida --main-jar partida.jar --main-class Partida --runtime-image run --icon $R/win/ProEdit.ico --app-version $VER --vendor "Guilherme Erhardt" --description "Pro Edit" --copyright "Guilherme Erhardt" --java-options "-XX:MaxRAMPercentage=55" --java-options "-Dsun.java2d.d3d=false" --java-options "-XX:+UseG1GC" --java-options "-Xms256m" --java-options "-XX:+UseStringDeduplication" 2>&1 | tail -5
cp -r ProEdit/base im/ProEdit/; cp $R/win/ProEdit.ico im/ProEdit/; ls im/ProEdit; du -sh im/ProEdit; cp $R/win/instala.iss .; iscc="/c/Program Files (x86)/Inno Setup 6/ISCC.exe"; [ -f "$iscc" ] || choco install innosetup -y --no-progress | tail -1
rm -rf sai; mkdir sai; "$iscc" //Q //DVERSAO=$VER instala.iss 2>&1 | tail -5; ls -la sai
# a lista: soma, tamanho, endereço e nome de cada peça
U=https://github.com/$GITHUB_REPOSITORY/releases/download/windows; rm -rf env; mkdir env; { echo "num $NUM"; echo "versao $VER"; echo "base $BASE"; echo "instala ProEdit-Instalar.exe"; sed 's/^/novo /' $R/win/novo.txt; } > env/windows.txt
poe() { s=$(sha256sum "$1" | cut -d' ' -f1); t=$(stat -c %s "$1"); n=$3; [ -n "$n" ] || { n=${s:0:10}-$(basename "$2"); cp "$1" env/$n; }; echo "arq $s $t $U/$n $2" >> env/windows.txt; }
(cd im/ProEdit/base; find . -type f | sed 's#^\./##' | sort) | while read f; do poe im/ProEdit/base/$f $f; done; cp sai/ProEdit-Instalar.exe env/; poe sai/ProEdit-Instalar.exe ProEdit-Instalar.exe ProEdit-Instalar.exe; cat env/windows.txt | cut -c1-200
