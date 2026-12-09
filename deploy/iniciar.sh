#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"
ROOT="$PWD"

command -v java >/dev/null || {
  echo "Java nao encontrado."
  exit 1
}

test -f "$ROOT/backend/config/application.properties" || {
  echo "Arquivo de configuracao ausente."
  exit 1
}

for jar in MicroservicoLog-0.0.1-SNAPSHOT.jar loja-usuario-0.0.1-SNAPSHOT.jar loja-carro-app-0.0.1-SNAPSHOT.jar; do
  test -f "$ROOT/backend/$jar" || {
    echo "JAR ausente: $jar"
    exit 1
  }
done

mkdir -p "$ROOT/logs" "$ROOT/pids" "$ROOT/backend/IMG"

chmod 600 "$ROOT/backend/config/application.properties"

for port in 8080 8081 8082; do
  if (echo >/dev/tcp/127.0.0.1/$port) 2>/dev/null; then
    echo "Porta $port ocupada; abortando."
    exit 1
  fi
done

cd "$ROOT/backend"

start() {
  local name="$1" jar="$2" port="$3" marker="$4"

  echo "Iniciando $name na porta $port..."

  nohup java -jar "$ROOT/backend/$jar" \
    --server.port="$port" \
    >"$ROOT/logs/$name.log" 2>&1 </dev/null &

  local pid=$!
  echo "$pid" >"$ROOT/pids/$name.pid"

  for ((i=0;i<120;i++)); do
    if ! kill -0 "$pid" 2>/dev/null; then
      tail -40 "$ROOT/logs/$name.log"
      return 1
    fi

    if grep -q "$marker" "$ROOT/logs/$name.log" &&
       (echo >/dev/tcp/127.0.0.1/$port) 2>/dev/null; then
      echo "$name iniciado com sucesso."
      return 0
    fi

    sleep 1
  done

  echo "Tempo limite: $name."
  echo "Consulte logs/$name.log"
  return 1
}

start mensageria MicroservicoLog-0.0.1-SNAPSHOT.jar 8082 'Started MicroservicoLogApplication'
start usuario loja-usuario-0.0.1-SNAPSHOT.jar 8081 'Started LojaUsuarioApplication'
start carro loja-carro-app-0.0.1-SNAPSHOT.jar 8080 'Started LojaCarroApplication'

echo "Todos os backends foram iniciados."
echo "Frontend deve ser servido separadamente."
