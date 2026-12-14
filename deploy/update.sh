#!/bin/bash
# Werkt de Stepire-server bij. Draait elke 5 minuten (cron, zie cloud-init.yaml).
#
#   1. de serverbestanden opnieuw ophalen uit de publieke GitHub-repo (main): komt er een
#      service bij in docker-compose.prod.yml, dan start de server die vanzelf
#   2. de nieuwste images ophalen van Docker Hub en enkel herstarten wat veranderd is
#   3. dit script zelf verversen voor de volgende keer
#
# Een bestand dat niet volledig binnenkomt of niet klopt, wordt niet gebruikt: de server blijft
# dan draaien met wat hij had.
cd /opt/stepire || exit 1

# Nooit twee keer tegelijk: duurt een update langer dan 5 minuten, dan slaat de volgende over.
exec 9> /tmp/stepire-update.lock
flock -n 9 || exit 0

RAW=https://raw.githubusercontent.com/RoelVanuytven/stepire-backend/main/deploy
COMPOSE="docker compose -f docker-compose.prod.yml"

# Haalt $1 op naar $1.new. Geeft 0 terug als er een nieuwe, andere versie klaarstaat.
fetch() {
  rm -f "$1.new"
  if curl -fsSL --max-time 30 "$RAW/$1" -o "$1.new" && [ -s "$1.new" ] && ! cmp -s "$1.new" "$1"; then
    return 0
  fi
  rm -f "$1.new"
  return 1
}

if fetch docker-compose.prod.yml; then
  if docker compose -f docker-compose.prod.yml.new config -q 2> /dev/null; then
    mv docker-compose.prod.yml.new docker-compose.prod.yml
    echo "$(date -Is) docker-compose.prod.yml bijgewerkt"
  else
    rm -f docker-compose.prod.yml.new
    echo "$(date -Is) nieuwe docker-compose.prod.yml is ongeldig en wordt niet gebruikt"
  fi
fi

CADDY_CHANGED=0
if fetch Caddyfile; then
  mv Caddyfile.new Caddyfile
  CADDY_CHANGED=1
  echo "$(date -Is) Caddyfile bijgewerkt"
fi

$COMPOSE pull -q
$COMPOSE up -d --remove-orphans
if [ "$CADDY_CHANGED" = 1 ]; then
  $COMPOSE restart caddy
fi
docker image prune -f > /dev/null

if fetch update.sh; then
  if bash -n update.sh.new; then
    chmod 755 update.sh.new
    mv update.sh.new update.sh
    echo "$(date -Is) update.sh bijgewerkt"
  else
    rm -f update.sh.new
  fi
fi
