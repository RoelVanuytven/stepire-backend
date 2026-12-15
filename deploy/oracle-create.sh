#!/usr/bin/env bash
# Maakt de Stepire-server aan op Oracle Cloud: netwerk, firewall en de VM, in één keer.
#
# Gebruik: open in de Oracle Cloud Console de Cloud Shell (icoon >_ rechtsboven) en plak:
#
#   curl -fsSL https://raw.githubusercontent.com/RoelVanuytven/stepire-backend/main/deploy/oracle-create.sh | bash
#
# Het script is veilig om opnieuw te starten: wat al bestaat, wordt hergebruikt.
#
# De server vervangen door een nieuwe (bv. na een wijziging aan cloud-init.yaml):
#
#   curl -fsSL https://raw.githubusercontent.com/RoelVanuytven/stepire-backend/main/deploy/oracle-create.sh | REPLACE=1 bash
#
# Dan komt er eerst een nieuwe VM naast de oude; pas als de nieuwe antwoordt, verdwijnt de oude.
# Let op: de nieuwe server heeft een ander IP-adres en dus een ander adres, en begint met een
# lege databank en nieuwe geheimen.
#
# Gratis blijven (Always Free, sinds 15 juni 2026): hoogstens 2 OCPU en 12 GB voor ALLE ARM-VM's
# samen (VM.Standard.A1.Flex). Een nieuwe VM krijgt standaard 2 OCPU en 12 GB (nodig voor k3s met
# Prometheus en Grafana); kiezen kan met OCPUS=1 MEMORY=6. Het script weigert als het samen met
# de bestaande ARM-VM's boven de gratis grens zou gaan. Vervangen (REPLACE=1) kan dus enkel als
# de oude VM eerst kleiner gemaakt wordt (deploy/oracle-resize.sh met OCPUS=1 MEMORY=6) en de
# nieuwe ook 1 OCPU en 6 GB krijgt; daarna de nieuwe vergroten en switch-to-k3s.sh draaien.
# Er staan geen geheimen in dit script; de server maakt die zelf aan (zie cloud-init.yaml).
set -euo pipefail

RAW=https://raw.githubusercontent.com/RoelVanuytven/stepire-backend/main/deploy
NAME=stepire
SHAPE=VM.Standard.A1.Flex
COMPARTMENT="${OCI_TENANCY:?Start dit script in de Cloud Shell van Oracle (OCI_TENANCY ontbreekt)}"
REPLACE="${REPLACE:-0}"
OCPUS="${OCPUS:-2}"
MEMORY="${MEMORY:-12}"
FREE_OCPUS=2
FREE_MEMORY=12

# Geeft het id terug van iets dat al bestaat, of niets.
find_id() {
  local id
  id="$("$@" --query 'data[0].id' --raw-output 2>/dev/null || true)"
  if [ -n "$id" ] && [ "$id" != "null" ]; then echo "$id"; fi
}

echo "1/6 Netwerk (VCN)"
VCN="$(find_id oci network vcn list --compartment-id "$COMPARTMENT" --display-name "$NAME-vcn")"
if [ -z "$VCN" ]; then
  VCN="$(oci network vcn create --compartment-id "$COMPARTMENT" --cidr-blocks '["10.0.0.0/16"]' \
    --display-name "$NAME-vcn" --dns-label "$NAME" --wait-for-state AVAILABLE \
    --query 'data.id' --raw-output)"
fi

echo "2/6 Toegang tot het internet (internet gateway + route)"
IGW="$(find_id oci network internet-gateway list --compartment-id "$COMPARTMENT" --vcn-id "$VCN")"
if [ -z "$IGW" ]; then
  IGW="$(oci network internet-gateway create --compartment-id "$COMPARTMENT" --vcn-id "$VCN" \
    --is-enabled true --display-name "$NAME-igw" --wait-for-state AVAILABLE \
    --query 'data.id' --raw-output)"
fi
ROUTE_TABLE="$(oci network vcn get --vcn-id "$VCN" --query 'data."default-route-table-id"' --raw-output)"
oci network route-table update --rt-id "$ROUTE_TABLE" --force \
  --route-rules "[{\"destination\":\"0.0.0.0/0\",\"destinationType\":\"CIDR_BLOCK\",\"networkEntityId\":\"$IGW\"}]" \
  > /dev/null

echo "3/6 Firewall van Oracle: poort 22 (SSH), 80 en 443 (web) open"
SECURITY_LIST="$(oci network vcn get --vcn-id "$VCN" --query 'data."default-security-list-id"' --raw-output)"
port_rule() {
  echo "{\"protocol\":\"6\",\"source\":\"0.0.0.0/0\",\"isStateless\":false,\"tcpOptions\":{\"destinationPortRange\":{\"min\":$1,\"max\":$1}}}"
}
oci network security-list update --security-list-id "$SECURITY_LIST" --force \
  --ingress-security-rules "[$(port_rule 22),$(port_rule 80),$(port_rule 443)]" > /dev/null

echo "4/6 Subnet"
SUBNET="$(find_id oci network subnet list --compartment-id "$COMPARTMENT" --vcn-id "$VCN")"
if [ -z "$SUBNET" ]; then
  SUBNET="$(oci network subnet create --compartment-id "$COMPARTMENT" --vcn-id "$VCN" \
    --cidr-block 10.0.0.0/24 --display-name "$NAME-subnet" --dns-label web \
    --wait-for-state AVAILABLE --query 'data.id' --raw-output)"
fi

echo "5/6 Image (Ubuntu 24.04 voor ARM) en opstartscript ophalen"
IMAGE="$(oci compute image list --compartment-id "$COMPARTMENT" --operating-system "Canonical Ubuntu" \
  --operating-system-version "24.04" --shape "$SHAPE" --sort-by TIMECREATED --sort-order DESC \
  --query 'data[0].id' --raw-output)"
if [ -z "$IMAGE" ] || [ "$IMAGE" = "null" ]; then
  echo "Geen Ubuntu 24.04-image voor $SHAPE gevonden in deze regio." && exit 1
fi
CLOUD_INIT="$(mktemp)"
curl -fsSL "$RAW/cloud-init.yaml" -o "$CLOUD_INIT"

# SSH-sleutel om later op de server te kunnen kijken. De sleutel wordt hier in de Cloud Shell
# gemaakt en blijft hier staan (~/.ssh/stepire_key); enkel het publieke deel gaat naar de VM.
KEY="$HOME/.ssh/stepire_key"
if [ ! -f "$KEY" ]; then
  mkdir -p "$HOME/.ssh"
  # RSA en geen ED25519: de Cloud Shell draait in FIPS-modus en weigert ED25519-sleutels.
  ssh-keygen -q -t rsa -b 4096 -N "" -f "$KEY" -C stepire-cloudshell
fi

echo "6/6 De VM aanmaken ($OCPUS OCPU, $MEMORY GB, Always Free)"
INSTANCE="$(find_id oci compute instance list --compartment-id "$COMPARTMENT" \
  --display-name "$NAME-server" --lifecycle-state RUNNING)"
OLD_INSTANCE=""
if [ -n "$INSTANCE" ] && [ "$REPLACE" = "1" ]; then
  echo "   Vervangen: er komt een nieuwe VM naast de bestaande."
  OLD_INSTANCE="$INSTANCE"
  INSTANCE=""
fi
if [ -z "$INSTANCE" ]; then
  # Gratis grens: wat gebruiken de bestaande ARM-VM's (niet verwijderd) al?
  read -r USED_OCPUS USED_MEMORY < <(
    oci compute instance list --compartment-id "$COMPARTMENT" --all \
      --query "data[?shape=='$SHAPE' && \"lifecycle-state\"!='TERMINATED'].[\"shape-config\".ocpus, \"shape-config\".\"memory-in-gbs\"]" \
      --output json \
      | python3 -c 'import json,sys; d=json.load(sys.stdin) or []; print(sum(r[0] for r in d), sum(r[1] for r in d))'
  )
  if ! python3 -c "import sys; sys.exit(0 if $USED_OCPUS + $OCPUS <= $FREE_OCPUS and $USED_MEMORY + $MEMORY <= $FREE_MEMORY else 1)"; then
    echo "GEWEIGERD: de ARM-VM's gebruiken al $USED_OCPUS OCPU en $USED_MEMORY GB; met deze nieuwe"
    echo "VM ($OCPUS OCPU, $MEMORY GB) samen meer dan $FREE_OCPUS OCPU / $FREE_MEMORY GB = niet meer gratis."
    echo "Maak de bestaande VM eerst kleiner (deploy/oracle-resize.sh) of kies OCPUS=1 MEMORY=6."
    exit 1
  fi
  ADS="$(oci iam availability-domain list --compartment-id "$COMPARTMENT" --query 'data[].name' --raw-output \
    | tr -d '[]", ' | grep -v '^$')"
  # Lukt het niet meteen (zie hieronder), dan proberen we het vanzelf opnieuw.
  for attempt in $(seq 1 40); do
    for AD in $ADS; do
      if INSTANCE="$(oci compute instance launch --compartment-id "$COMPARTMENT" \
        --availability-domain "$AD" --shape "$SHAPE" \
        --shape-config "{\"ocpus\":$OCPUS,\"memoryInGBs\":$MEMORY}" --image-id "$IMAGE" --subnet-id "$SUBNET" \
        --assign-public-ip true --display-name "$NAME-server" --user-data-file "$CLOUD_INIT" \
        --ssh-authorized-keys-file "$KEY.pub" \
        --wait-for-state RUNNING --query 'data.id' --raw-output 2> /tmp/stepire-launch.err)"; then
        break 2
      fi
      INSTANCE=""
      # Twee fouten zijn tijdelijk en lossen zichzelf op: te weinig vrije capaciteit, en
      # "TooManyRequests" (429), wat Oracle ook geeft bij een account dat nog in opbouw is.
      if ! grep -qiE "capacity|TooManyRequests|\"status\": 429" /tmp/stepire-launch.err; then
        echo "Aanmaken mislukt:" && cat /tmp/stepire-launch.err && exit 1
      fi
    done
    echo "   Oracle is nog niet klaar of heeft geen vrije capaciteit (poging $attempt/40)."
    echo "   Opnieuw over 90 seconden..."
    sleep 90
  done
fi
if [ -z "$INSTANCE" ]; then
  echo "Na 40 pogingen nog geen capaciteit. Start het script later opnieuw." && exit 1
fi

IP="$(oci compute instance list-vnics --instance-id "$INSTANCE" --query 'data[0]."public-ip"' --raw-output)"
ADDRESS="https://${IP//./-}.sslip.io"
echo
echo "KLAAR. De server start nu op en installeert alles zelf (ongeveer 5 minuten)."
echo "Publiek IP-adres : $IP"
echo "Adres van de API : $ADDRESS"
echo "Test             : curl $ADDRESS/auth/status"
echo "Inloggen (SSH)   : ssh -i ~/.ssh/stepire_key ubuntu@$IP   (enkel vanuit deze Cloud Shell)"

if [ -n "$OLD_INSTANCE" ]; then
  echo
  echo "Wachten tot de nieuwe server antwoordt (hoogstens 15 minuten)..."
  READY=0
  for attempt in $(seq 1 60); do
    if curl -fsS --max-time 10 "$ADDRESS/auth/status" > /dev/null 2>&1; then
      READY=1
      break
    fi
    sleep 15
  done
  if [ "$READY" = 1 ]; then
    oci compute instance terminate --instance-id "$OLD_INSTANCE" --force > /dev/null
    echo "De nieuwe server antwoordt. De oude server is verwijderd."
    echo "NIEUW ADRES: $ADDRESS"
  else
    echo "De nieuwe server antwoordt nog niet; de oude server blijft staan."
    echo "Test later zelf: curl $ADDRESS/auth/status"
    echo "Werkt het dan, verwijder de oude met:"
    echo "  oci compute instance terminate --instance-id $OLD_INSTANCE --force"
  fi
fi
