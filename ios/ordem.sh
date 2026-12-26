#!/bin/bash
# o que o Mac faz nesta rodada
cd "$(dirname "$0")/.."; time RAPIDO=1 bash ios/monta.sh simulador || exit 1
bash ios/testa.sh "iPhone 11" auto paineis
( time bash ios/monta.sh aparelho ) || echo "APARELHO FALHOU"; ls -la saida
