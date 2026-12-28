#!/usr/bin/env bash
# Deixa o Docker disponível. Na nuvem liga o serviço; no PC só confere.
set -euo pipefail

if docker info >/dev/null 2>&1; then
  echo "Docker ligado."
  exit 0
fi

if [ "${CLAUDE_CODE_REMOTE:-}" != "true" ]; then
  echo "Docker desligado. Abra o Docker Desktop e rode de novo." >&2
  exit 1
fi

sudo=""
[ "$(id -u)" -eq 0 ] || sudo="sudo"
$sudo nohup dockerd >/tmp/dockerd.log 2>&1 &

for _ in $(seq 1 30); do
  if docker info >/dev/null 2>&1; then
    echo "Docker ligado."
    exit 0
  fi
  sleep 1
done

echo "O Docker não ligou em 30 segundos. Últimas linhas de /tmp/dockerd.log:" >&2
tail -n 20 /tmp/dockerd.log >&2
exit 1
