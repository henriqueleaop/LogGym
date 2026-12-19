#!/usr/bin/env bash
# Espera os APKs compilados em segundo plano pelo workflow e executa os testes no emulador já iniciado.
# Uma falha de compilação encerra o job com erro, sem executar testes.
set -euo pipefail

resultado="$RUNNER_TEMP/apks.exit"
limite=$((SECONDS + 900))
while [ ! -s "$resultado" ]; do
  if [ "$SECONDS" -ge "$limite" ]; then
    cat "$RUNNER_TEMP/apks.log"
    echo "::error::A compilação dos APKs não terminou em 15 minutos."
    exit 1
  fi
  sleep 2
done

cat "$RUNNER_TEMP/apks.log"
codigo=$(cat "$resultado")
if [ "$codigo" -ne 0 ]; then
  echo "::error::A compilação dos APKs falhou."
  exit "$codigo"
fi

./gradlew connectedDebugAndroidTest --console=plain
