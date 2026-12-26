#!/bin/bash
# o que o Mac faz nesta rodada
cd "$(dirname "$0")/.."; xcrun simctl list runtimes | grep iOS; xcrun simctl list devicetypes | grep -i iphone | tail -14
time RAPIDO=1 bash ios/monta.sh simulador || exit 1
bash ios/testa.sh "iPhone 11" auto recap
( time bash ios/monta.sh aparelho ) || echo "APARELHO FALHOU"; ls -la saida
