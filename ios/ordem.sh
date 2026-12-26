#!/bin/bash
# o que o Mac faz nesta rodada
cd "$(dirname "$0")/.."; xcrun simctl list devicetypes | grep -o "iPhone 17[^(]*\|iPhone Air" | tr '\n' ';'
time bash ios/monta.sh simulador || exit 1
bash ios/testa.sh "iPhone 11" auto
bash ios/testa.sh "iPhone 17 Pro Max" manual
RT=com.apple.CoreSimulator.SimRuntime.iOS-18-5 bash ios/testa.sh "iPhone 11" resto motor
( time bash ios/monta.sh aparelho ) || echo "APARELHO FALHOU"; ls -la saida
