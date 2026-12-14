#!/usr/bin/env bash
# Eerste installatie: maakt .env aan en bouwt alle services.
set -euo pipefail
cd "$(dirname "$0")/.."

if [ ! -f .env ]; then
  cp .env.example .env
  echo ".env aangemaakt: pas MYSQL_ROOT_PASSWORD aan."
fi

echo "Bouwen van alle services"
./mvnw -q -B -DskipTests package

echo "Klaar. Start alles met: docker compose up -d --build"
