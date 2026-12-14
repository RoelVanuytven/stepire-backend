#!/usr/bin/env bash
# Eerste installatie: maakt .env aan en bouwt alle services.
set -euo pipefail
cd "$(dirname "$0")/.."

if [ ! -f .env ]; then
  cp .env.example .env
  # Elk toestel krijgt zijn eigen willekeurige JWT-geheim; het komt nooit in Git.
  secret="$(head -c 48 /dev/urandom | base64 | tr -d '\n/+=')"
  sed -i.bak "s|^JWT_SECRET=.*|JWT_SECRET=${secret}|" .env && rm -f .env.bak
  echo ".env aangemaakt met een eigen JWT_SECRET: pas MYSQL_ROOT_PASSWORD aan."
fi

echo "Bouwen van alle services"
./mvnw -q -B -DskipTests package

echo "Klaar. Start alles met: docker compose up -d --build"
