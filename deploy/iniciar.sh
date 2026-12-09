#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
ROOT="$PWD"
: "${CORS_ALLOWED_ORIGINS:?Informe a origem exata do frontend}"
: "${ADMIN_EMAIL:?Informe ADMIN_EMAIL}"
: "${ADMIN_PASSWORD:?Informe ADMIN_PASSWORD}"
: "${DB_PASSWORD:?Informe DB_PASSWORD}"
: "${RABBITMQ_PASSWORD:?Informe RABBITMQ_PASSWORD}"
: "${JWT_SECRET:?Informe JWT_SECRET em Base64 com pelo menos 32 bytes}"
export SPRING_PROFILES_ACTIVE=prod CORS_ALLOWED_ORIGINS ADMIN_EMAIL ADMIN_PASSWORD RABBITMQ_PASSWORD JWT_SECRET
export DB_CARRO_URL='jdbc:mysql://localhost:3306/raynara?allowPublicKeyRetrieval=true&sslMode=DISABLED'
export DB_USUARIO_URL="$DB_CARRO_URL" DB_LOG_URL="$DB_CARRO_URL"
export DB_CARRO_USER=aluno DB_USUARIO_USER=aluno DB_LOG_USER=aluno
export DB_CARRO_PASSWORD="$DB_PASSWORD" DB_USUARIO_PASSWORD="$DB_PASSWORD" DB_LOG_PASSWORD="$DB_PASSWORD"
export RABBITMQ_HOST=localhost RABBITMQ_PORT=5672 RABBITMQ_USER="${RABBITMQ_USER:-aluno}"
export RABBITMQ_QUEUE=raynara.logs RABBITMQ_REPLY_QUEUE=raynara.logs.resposta.adm
export USUARIO_API_URL=http://localhost:8081 USUARIO_PORT=8081 UPLOAD_DIR="$ROOT/IMG"
mkdir -p logs pids IMG
for port in 8080 8081 8082; do
  if (echo >/dev/tcp/127.0.0.1/$port) 2>/dev/null; then echo "Porta $port ocupada; abortando."; exit 1; fi
done
start() {
  local name="$1" jar="$2" port="$3" marker="$4"
  nohup java -jar "$ROOT/backend/$jar" --server.port="$port" >"logs/$name.log" 2>&1 </dev/null &
  local pid=$!
  echo "$pid" >"pids/$name.pid"
  for ((i=0;i<120;i++)); do
    if ! kill -0 "$pid" 2>/dev/null; then tail -40 "logs/$name.log"; return 1; fi
    if grep -q "$marker" "logs/$name.log" && (echo >/dev/tcp/127.0.0.1/$port) 2>/dev/null; then echo "$name iniciado"; return 0; fi
    sleep 1
  done
  echo "Tempo limite: $name. Consulte logs/$name.log"; return 1
}
for jar in MicroservicoLog-0.0.1-SNAPSHOT.jar loja-usuario-0.0.1-SNAPSHOT.jar loja-carro-app-0.0.1-SNAPSHOT.jar; do test -f "backend/$jar" || { echo "JAR ausente: $jar"; exit 1; }; done
start mensageria MicroservicoLog-0.0.1-SNAPSHOT.jar 8082 'Started MicroservicoLogApplication'
start usuario loja-usuario-0.0.1-SNAPSHOT.jar 8081 'Started LojaUsuarioApplication'
start carro loja-carro-app-0.0.1-SNAPSHOT.jar 8080 'Started LojaCarroApplication'
echo 'Backends iniciados. Frontend deve ser servido separadamente.'
