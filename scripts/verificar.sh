#!/usr/bin/env bash
# Roda todas as verificações e para no primeiro erro.
set -euo pipefail
cd "$(dirname "$0")/.."

passo() { printf '\n==> %s\n' "$1"; }

passo "Docker"
bash scripts/preparar-ambiente.sh

passo "Backend: compilação, testes (MySQL em contêiner) e pacote"
(
  cd backend
  if command -v mvn >/dev/null 2>&1; then
    mvn -B -q verify
  else
    ./mvnw -B -q verify
  fi
)

cd frontend
passo "Frontend: dependências"
npm ci --no-audit --no-fund
passo "Frontend: tipos"
npm run tipos
passo "Frontend: lint"
npm run lint
passo "Frontend: testes"
npm test
passo "Frontend: build"
npm run build

passo "Testes de tela (Playwright)"
# Banco e e-mail descartáveis, em portas próprias para não mexer no ambiente de desenvolvimento.
export MYSQL_HOST=127.0.0.1 MYSQL_PORTA=13306 MYSQL_BANCO=financas MYSQL_USUARIO=financas
export SMTP_HOST=127.0.0.1 SMTP_PORTA=11025 MAILPIT_PORTA_WEB=18025 SMTP_USUARIO='' SMTP_SENHA=''
export SMTP_AUTH=false SMTP_STARTTLS=false
export MYSQL_SENHA="t$RANDOM$RANDOM$RANDOM"
APP_JWT_SEGREDO="$(head -c 48 /dev/urandom | base64 | tr -d '\n')"
export APP_JWT_SEGREDO

# Máquina com Chromium já instalado (como a da nuvem): usa esse navegador.
if [ -z "${CHROMIUM_CAMINHO:-}" ] && [ -x /opt/pw-browsers/chromium ]; then
  export CHROMIUM_CAMINHO=/opt/pw-browsers/chromium
fi

compose() { docker compose -p financas-verificar -f ../docker-compose.yml "$@"; }
trap 'compose down -v >/dev/null 2>&1' EXIT
compose down -v >/dev/null 2>&1
compose up -d --wait
npm run e2e

passo "Tudo certo"
