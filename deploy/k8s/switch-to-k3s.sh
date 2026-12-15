#!/bin/bash
# Zet Stepire op de server over van Docker Compose naar k3s (Kubernetes), zonder gegevens te
# verliezen. Eén keer uitvoeren op de VM (via SSH vanuit de Cloud Shell):
#
#   curl -fsSLO https://raw.githubusercontent.com/RoelVanuytven/stepire-backend/main/deploy/k8s/switch-to-k3s.sh
#   sudo bash switch-to-k3s.sh
#
# Wat het doet (elke stap staat ook met de hand uitgelegd in deploy/README.md):
#   1. controleren: genoeg geheugen (12 GB), .env aanwezig
#   2. firewall van de VM: verkeer van de pods (10.42.0.0/16) en services (10.43.0.0/16) toelaten
#   3. k3s installeren (zonder Traefik en servicelb: Caddy blijft de ingang)
#   4. manifesten ophalen; Secret en ConfigMap aanmaken uit /opt/stepire/.env (nooit in Git)
#   5. MySQL, MongoDB en Redis starten in k3s
#   6. de app even stilleggen, de gegevens kopiëren (mysqldump, mongodump) en vergelijken
#   7. alle services, Prometheus en Grafana starten in k3s
#   8. controleren via de NodePort van de gateway
#   9. Caddy omschakelen: van een Docker-container naar Caddy op de VM, die naar de NodePort stuurt;
#      daarna Docker Compose stoppen (de volumes blijven: dat is de weg terug)
#
# Gaat iets mis vóór stap 9, dan draait de oude server (Docker Compose) gewoon verder of start
# het script hem opnieuw. De kopieën van de gegevens staan in /opt/stepire/backup/<tijdstip>/.
set -euo pipefail

K3S_VERSION="${K3S_VERSION:-v1.37.3+k3s1}"
REPO=RoelVanuytven/stepire-backend
DIR=/opt/stepire
COMPOSE="docker compose -f $DIR/docker-compose.prod.yml"
KUBECTL="k3s kubectl"
BACKUP="$DIR/backup/$(date +%Y%m%d-%H%M%S)"
APPS="api-gateway auth-service map-service walk-service score-service weather-service group-service"

step() { echo; echo "== $*"; }
fail() { echo "FOUT: $*"; exit 1; }

[ "$(id -u)" = 0 ] || fail "start met sudo"
cd "$DIR" || fail "$DIR bestaat niet"
[ -f .env ] || fail "$DIR/.env ontbreekt"

# update.sh (cron, elke 5 minuten) mag intussen niets herstarten: we nemen zijn slot.
exec 9> /tmp/stepire-update.lock
flock 9

# Waarden uit .env, zonder de rest van het script te vervuilen.
env_value() { grep -E "^$1=" .env | head -1 | cut -d= -f2-; }
SITE_ADDRESS="$(env_value SITE_ADDRESS)"
NODE_IP="$(hostname -I | awk '{print $1}')"

step "1/9 Controles"
MEM_GB="$(awk '/MemTotal/ {printf "%d", $2 / 1024 / 1024 + 0.5}' /proc/meminfo)"
echo "Geheugen: $MEM_GB GB, intern IP-adres: $NODE_IP, adres: $SITE_ADDRESS"
[ "$MEM_GB" -ge 11 ] || fail "minstens 12 GB nodig; vergroot eerst de VM (deploy/oracle-resize.sh)"
[ -n "$SITE_ADDRESS" ] || fail "SITE_ADDRESS ontbreekt in .env"

step "2/9 Firewall van de VM: pods en services van k3s toelaten"
# De Ubuntu-images van Oracle weigeren alles wat niet uitdrukkelijk mag (REJECT in INPUT en
# FORWARD). k3s heeft verkeer nodig tussen de pods (10.42.0.0/16), naar de services
# (10.43.0.0/16) en van de pods naar de VM zelf. 10.42.0.0/15 dekt beide netwerken.
for rule in "INPUT -s 10.42.0.0/15 -j ACCEPT" "FORWARD -s 10.42.0.0/15 -j ACCEPT" \
            "FORWARD -d 10.42.0.0/15 -j ACCEPT"; do
  # shellcheck disable=SC2086
  iptables -C $rule 2> /dev/null || iptables -I $rule
done
# Ook na een herstart: in /etc/iptables/rules.v4, net vóór de REJECT-regels.
if ! grep -q "10.42.0.0/15" /etc/iptables/rules.v4; then
  cp /etc/iptables/rules.v4 "/etc/iptables/rules.v4.voor-k3s"
  sed -i '0,/^-A INPUT -j REJECT/s//-A INPUT -s 10.42.0.0\/15 -j ACCEPT\n&/' /etc/iptables/rules.v4
  sed -i '0,/^-A FORWARD -j REJECT/s//-A FORWARD -s 10.42.0.0\/15 -j ACCEPT\n-A FORWARD -d 10.42.0.0\/15 -j ACCEPT\n&/' /etc/iptables/rules.v4
fi
grep -n "10.42.0.0/15\|REJECT" /etc/iptables/rules.v4 || true

step "3/9 k3s installeren ($K3S_VERSION)"
if ! command -v k3s > /dev/null; then
  curl -sfL https://get.k3s.io | INSTALL_K3S_VERSION="$K3S_VERSION" \
    INSTALL_K3S_EXEC="server --disable traefik --disable servicelb --write-kubeconfig-mode 600" sh -
fi
for _ in $(seq 1 60); do
  $KUBECTL get nodes 2> /dev/null | grep -q " Ready" && break
  sleep 5
done
$KUBECTL get nodes

step "4/9 Manifesten ophalen, Secret en ConfigMap aanmaken"
TMP="$(mktemp -d)"
curl -fsSL "https://codeload.github.com/$REPO/tar.gz/main" | tar xz -C "$TMP" --strip-components=1
rm -rf "$DIR/k8s" && cp -r "$TMP/deploy/k8s" "$DIR/k8s" && rm -rf "$TMP"
$KUBECTL apply -f "$DIR/k8s/namespaces.yaml"
# De geheimen komen uit .env (gemaakt door cloud-init.yaml) en gaan rechtstreeks in een Secret.
# Via een tijdelijk bestand, zodat ze nergens op een opdrachtregel verschijnen.
SECRETS="$(mktemp)"
chmod 600 "$SECRETS"
grep -E "^(MYSQL_ROOT_PASSWORD|JWT_SECRET|OPENWEATHERMAP_API_KEY)=." .env > "$SECRETS"
$KUBECTL -n stepire create secret generic stepire-secrets --from-env-file="$SECRETS" \
  --dry-run=client -o yaml | $KUBECTL apply -f -
rm -f "$SECRETS"
$KUBECTL -n monitoring create configmap stepire-site --from-literal=SITE_ADDRESS="$SITE_ADDRESS" \
  --dry-run=client -o yaml | $KUBECTL apply -f -

step "5/9 MySQL, MongoDB en Redis starten in k3s"
$KUBECTL apply -f "$DIR/k8s/databases/"
$KUBECTL -n stepire rollout status statefulset/mysql --timeout=10m
$KUBECTL -n stepire rollout status statefulset/mongo --timeout=10m
$KUBECTL -n stepire rollout status deployment/redis --timeout=5m

step "6/9 Gegevens overzetten (de app ligt nu even stil)"
# MySQL- en Mongo-opdrachten in Docker en in k3s. Het wachtwoord staat al in de container
# (MYSQL_ROOT_PASSWORD) en komt zo niet op de opdrachtregel van de VM.
mysql_in() {  # $1 = in_docker_mysql of in_k3s_mysql, daarna opties voor mysql
  local runner="$1"
  shift
  # shellcheck disable=SC2016
  "$runner" sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -uroot "$@"' sh "$@"
}
in_docker_mysql() { $COMPOSE exec -T mysql-auth "$@"; }
in_k3s_mysql() { $KUBECTL -n stepire exec -i mysql-0 -- "$@"; }
in_docker_mongo() { $COMPOSE exec -T mongo-walks "$@"; }
in_k3s_mongo() { $KUBECTL -n stepire exec -i mongo-0 -- "$@"; }
COUNT_SQL="SELECT CONCAT(table_schema, '.', table_name) FROM information_schema.tables
  WHERE table_schema LIKE 'stepire%' AND table_type = 'BASE TABLE' ORDER BY 1"
count_rows() {  # $1 = in_docker_mysql of in_k3s_mysql
  for table in $(echo "$COUNT_SQL" | mysql_in "$1" -N); do
    echo "$table $(echo "SELECT COUNT(*) FROM $table" | mysql_in "$1" -N)"
  done
}
MONGO_COUNT='const d = db.getSiblingDB("stepire_walks");
  d.getCollectionNames().sort().forEach(c => print("stepire_walks." + c, d[c].countDocuments()))'

# shellcheck disable=SC2086
$COMPOSE stop $APPS caddy
mkdir -p "$BACKUP"
chmod 700 "$DIR/backup" "$BACKUP"
DBS="$(echo "SHOW DATABASES LIKE 'stepire%'" | mysql_in in_docker_mysql -N | tr '\n' ' ')"
echo "Databanken: $DBS"
# shellcheck disable=SC2016,SC2086
in_docker_mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysqldump -uroot --single-transaction \
  --routines --triggers --databases "$@"' sh $DBS > "$BACKUP/mysql.sql"
in_docker_mongo mongodump --quiet --archive --db stepire_walks > "$BACKUP/mongo.archive"
ls -lh "$BACKUP"

mysql_in in_k3s_mysql < "$BACKUP/mysql.sql"
in_k3s_mongo mongorestore --quiet --archive --drop < "$BACKUP/mongo.archive"

count_rows in_docker_mysql > "$BACKUP/count-docker.txt"
in_docker_mongo mongosh --quiet --eval "$MONGO_COUNT" >> "$BACKUP/count-docker.txt"
count_rows in_k3s_mysql > "$BACKUP/count-k3s.txt"
in_k3s_mongo mongosh --quiet --eval "$MONGO_COUNT" >> "$BACKUP/count-k3s.txt"
if ! diff "$BACKUP/count-docker.txt" "$BACKUP/count-k3s.txt"; then
  echo "De aantallen verschillen: de oude server start opnieuw."
  # shellcheck disable=SC2086
  $COMPOSE start $APPS caddy
  fail "gegevens niet gelijk (zie $BACKUP)"
fi
echo "Gelijk: $(wc -l < "$BACKUP/count-k3s.txt") tabellen en collecties"
column -t "$BACKUP/count-k3s.txt"

step "7/9 Services, Prometheus en Grafana starten in k3s"
$KUBECTL apply --server-side --force-conflicts -k "$DIR/k8s"
for app in $APPS; do
  $KUBECTL -n stepire rollout status "deployment/$app" --timeout=10m
done
$KUBECTL -n monitoring rollout status deployment/prometheus --timeout=5m
$KUBECTL get pods -A -o wide

step "8/9 Controle via de NodePort van de gateway"
for _ in $(seq 1 30); do
  curl -fsS --max-time 5 "http://$NODE_IP:30083/auth/status" && break
  sleep 5
done
echo
curl -fsS --max-time 5 "http://$NODE_IP:30083/auth/status" > /dev/null || {
  # shellcheck disable=SC2086
  $COMPOSE start $APPS caddy
  fail "de gateway in k3s antwoordt niet; de oude server draait weer"
}

step "9/9 Caddy omschakelen naar de VM zelf"
if ! command -v caddy > /dev/null; then
  apt-get update -q
  DEBIAN_FRONTEND=noninteractive apt-get install -y -q caddy || {
    # shellcheck disable=SC2086
    $COMPOSE start $APPS caddy
    fail "Caddy niet te installeren; de oude server draait weer"
  }
fi
systemctl stop caddy || true
# Het certificaat van de Docker-Caddy overnemen, zodat er geen nieuw aangevraagd moet worden.
OLD_CERTS=/var/lib/docker/volumes/stepire_caddy_data/_data/caddy
if [ -d "$OLD_CERTS" ] && [ ! -d /var/lib/caddy/.local/share/caddy/certificates ]; then
  mkdir -p /var/lib/caddy/.local/share
  cp -a "$OLD_CERTS" /var/lib/caddy/.local/share/
  chown -R caddy:caddy /var/lib/caddy/.local
fi
cp "$DIR/k8s/Caddyfile" /etc/caddy/Caddyfile
mkdir -p /etc/systemd/system/caddy.service.d
printf '[Service]\nEnvironment=SITE_ADDRESS=%s\nEnvironment=NODE_IP=%s\n' \
  "$SITE_ADDRESS" "$NODE_IP" > /etc/systemd/system/caddy.service.d/stepire.conf
systemctl daemon-reload
systemctl enable --now caddy
systemctl restart caddy
OK=0
for _ in $(seq 1 24); do
  if curl -fsS --max-time 10 "https://$SITE_ADDRESS/auth/status"; then OK=1; break; fi
  sleep 5
done
echo
if [ "$OK" != 1 ]; then
  systemctl stop caddy
  # shellcheck disable=SC2086
  $COMPOSE start $APPS caddy
  fail "https://$SITE_ADDRESS antwoordt niet via k3s; de oude server draait weer"
fi

# Docker Compose stoppen (niet verwijderen: de volumes zijn de weg terug).
$COMPOSE stop
echo k3s > "$DIR/mode"
cp "$DIR/k8s/Caddyfile" "$DIR/Caddyfile.k3s"

echo
echo "KLAAR: Stepire draait in k3s. https://$SITE_ADDRESS/auth/status antwoordt."
echo "Kopie van de gegevens: $BACKUP"
echo "Volgende stap: een wachtwoord voor Grafana kiezen:"
echo "  sudo bash $DIR/k8s/grafana-password.sh"
