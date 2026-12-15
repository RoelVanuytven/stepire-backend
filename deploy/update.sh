#!/bin/bash
# Werkt de Stepire-server bij. Draait elke 5 minuten (cron, zie cloud-init.yaml).
#
# Twee standen, volgens /opt/stepire/mode:
#   compose (standaard, of als het bestand ontbreekt): Docker Compose
#     1. docker-compose.prod.yml en de Caddyfile opnieuw ophalen uit de publieke GitHub-repo (main)
#     2. de nieuwste images ophalen van Docker Hub en enkel herstarten wat veranderd is
#   k3s (na deploy/k8s/switch-to-k3s.sh): Kubernetes
#     1. veranderde er iets in deploy/ op main? Dan de manifesten ophalen en toepassen
#        (kubectl apply -k), en de Caddyfile van Caddy op de VM bijwerken
#     2. per service het nieuwste image ophalen; is het nieuw, dan de service herstarten
# In beide standen ververst het script zichzelf voor de volgende keer.
#
# Een bestand dat niet volledig binnenkomt of niet klopt, wordt niet gebruikt: de server blijft
# dan draaien met wat hij had.
cd /opt/stepire || exit 1

# Nooit twee keer tegelijk: duurt een update langer dan 5 minuten, dan slaat de volgende over.
exec 9> /tmp/stepire-update.lock
flock -n 9 || exit 0

REPO=RoelVanuytven/stepire-backend
RAW=https://raw.githubusercontent.com/$REPO/main/deploy
MODE="$(cat mode 2> /dev/null || echo compose)"

# Haalt $1 op naar $1.new. Geeft 0 terug als er een nieuwe, andere versie klaarstaat.
fetch() {
  rm -f "$1.new"
  if curl -fsSL --max-time 30 "$RAW/$1" -o "$1.new" && [ -s "$1.new" ] && ! cmp -s "$1.new" "$1"; then
    return 0
  fi
  rm -f "$1.new"
  return 1
}

update_compose() {
  local compose="docker compose -f docker-compose.prod.yml"
  if fetch docker-compose.prod.yml; then
    if docker compose -f docker-compose.prod.yml.new config -q 2> /dev/null; then
      mv docker-compose.prod.yml.new docker-compose.prod.yml
      echo "$(date -Is) docker-compose.prod.yml bijgewerkt"
    else
      rm -f docker-compose.prod.yml.new
      echo "$(date -Is) nieuwe docker-compose.prod.yml is ongeldig en wordt niet gebruikt"
    fi
  fi

  local caddy_changed=0
  if fetch Caddyfile; then
    mv Caddyfile.new Caddyfile
    caddy_changed=1
    echo "$(date -Is) Caddyfile bijgewerkt"
  fi

  $compose pull -q
  $compose up -d --remove-orphans
  if [ "$caddy_changed" = 1 ]; then
    $compose restart caddy
  fi
  docker image prune -f > /dev/null
}

update_k3s() {
  local kubectl="k3s kubectl"
  # 1. Manifesten: enkel als er op main iets veranderde in deploy/ (één kleine vraag aan GitHub).
  local sha
  sha="$(curl -fsS --max-time 20 "https://api.github.com/repos/$REPO/commits?path=deploy&per_page=1" \
    | python3 -c 'import json,sys; print(json.load(sys.stdin)[0]["sha"])' 2> /dev/null)"
  if [ -n "$sha" ] && [ "$sha" != "$(cat k8s.sha 2> /dev/null)" ]; then
    local tmp
    tmp="$(mktemp -d)"
    if curl -fsSL --max-time 60 "https://codeload.github.com/$REPO/tar.gz/$sha" \
      | tar xz -C "$tmp" --strip-components=1 \
      && $kubectl apply --server-side --force-conflicts --dry-run=server -k "$tmp/deploy/k8s" > /dev/null; then
      rm -rf k8s.old && mv k8s k8s.old && cp -r "$tmp/deploy/k8s" k8s
      $kubectl apply --server-side --force-conflicts -k k8s | grep -v unchanged
      echo "$sha" > k8s.sha
      echo "$(date -Is) manifesten toegepast ($sha)"
      if ! cmp -s k8s/Caddyfile /etc/caddy/Caddyfile \
        && SITE_ADDRESS=x NODE_IP=127.0.0.1 caddy validate --adapter caddyfile --config k8s/Caddyfile > /dev/null 2>&1; then
        cp k8s/Caddyfile /etc/caddy/Caddyfile
        systemctl reload caddy
        echo "$(date -Is) Caddyfile bijgewerkt"
      fi
    else
      echo "$(date -Is) manifesten van $sha niet geldig of niet op te halen; niets gewijzigd"
    fi
    rm -rf "$tmp"
  fi

  # 2. Nieuwe images: per service het image ophalen en vergelijken met wat er draait.
  local app image newest running
  for app in $($kubectl -n stepire get deployments -o name | cut -d/ -f2); do
    image="$($kubectl -n stepire get deployment "$app" -o jsonpath='{.spec.template.spec.containers[0].image}')"
    case "$image" in */roelvanuytven/*) ;; *) continue ;; esac
    k3s crictl pull "$image" > /dev/null 2>&1 || continue
    newest="$(k3s crictl inspecti -o go-template --template '{{index .status.repoDigests 0}}' "$image" 2> /dev/null)"
    running="$($kubectl -n stepire get pods -l "app=$app" -o jsonpath='{.items[0].status.containerStatuses[0].imageID}')"
    if [ -n "$newest" ] && [ -n "$running" ] && [ "${newest#*@}" != "${running#*@}" ]; then
      $kubectl -n stepire rollout restart "deployment/$app"
      echo "$(date -Is) $app herstart met een nieuw image (${newest#*@})"
    fi
  done
  k3s crictl rmi --prune > /dev/null 2>&1 || true
}

if [ "$MODE" = k3s ]; then
  update_k3s
else
  update_compose
fi

if fetch update.sh; then
  if bash -n update.sh.new; then
    chmod 755 update.sh.new
    mv update.sh.new update.sh
    echo "$(date -Is) update.sh bijgewerkt"
  else
    rm -f update.sh.new
  fi
fi
