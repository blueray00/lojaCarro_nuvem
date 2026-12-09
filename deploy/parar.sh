#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
for name in carro usuario mensageria; do
  file="pids/$name.pid"
  [[ -f "$file" ]] || continue
  pid=$(cat "$file")
  if [[ "$pid" =~ ^[0-9]+$ ]] && kill -0 "$pid" 2>/dev/null; then
    cmd=$(ps -p "$pid" -o args=)
    case "$name" in carro) jar=loja-carro-app;; usuario) jar=loja-usuario;; mensageria) jar=MicroservicoLog;; esac
    if [[ "$cmd" == *"$PWD/backend/$jar-0.0.1-SNAPSHOT.jar"* ]]; then kill "$pid"; else echo "PID $pid nao corresponde ao JAR; ignorado."; continue; fi
  fi
  rm -f "$file"
done
