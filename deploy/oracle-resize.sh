#!/usr/bin/env bash
# Maakt de Stepire-server groter of kleiner (aantal processors en geheugen), binnen Always Free.
#
# Gebruik in de Cloud Shell van Oracle:
#
#   curl -fsSL https://raw.githubusercontent.com/RoelVanuytven/stepire-backend/main/deploy/oracle-resize.sh | bash
#   curl -fsSL .../oracle-resize.sh | OCPUS=1 MEMORY=6 bash      # terug naar 1 OCPU en 6 GB
#
# Standaard: 2 OCPU en 12 GB, nodig voor k3s met Prometheus en Grafana.
#
# Always Free (sinds 15 juni 2026): hoogstens 2 OCPU en 12 GB voor ALLE ARM-VM's samen
# (VM.Standard.A1.Flex). Het script weigert als de nieuwe grootte daarboven zou gaan.
#
# Let op: de VM herstart (±2 minuten onbereikbaar). Het IP-adres blijft hetzelfde.
# Met de hand: Compute > Instances > stepire-server > Edit > Shape > Change shape >
# VM.Standard.A1.Flex met het gewenste aantal OCPU en GB > Save changes.
set -euo pipefail

NAME=stepire-server
OCPUS="${OCPUS:-2}"
MEMORY="${MEMORY:-12}"
FREE_OCPUS=2
FREE_MEMORY=12
COMPARTMENT="${OCI_TENANCY:?Start dit script in de Cloud Shell van Oracle (OCI_TENANCY ontbreekt)}"

INSTANCE="$(oci compute instance list --compartment-id "$COMPARTMENT" --display-name "$NAME" \
  --lifecycle-state RUNNING --query 'data[0].id' --raw-output)"
if [ -z "$INSTANCE" ] || [ "$INSTANCE" = "null" ]; then
  echo "Geen draaiende VM met de naam $NAME gevonden." && exit 1
fi

# Wat gebruiken de andere ARM-VM's (niet verwijderd) al?
read -r OTHER_OCPUS OTHER_MEMORY < <(
  oci compute instance list --compartment-id "$COMPARTMENT" --all \
    --query "data[?shape=='VM.Standard.A1.Flex' && \"lifecycle-state\"!='TERMINATED' && id!='$INSTANCE'].[\"shape-config\".ocpus, \"shape-config\".\"memory-in-gbs\"]" \
    --output json \
    | python3 -c 'import json,sys; d=json.load(sys.stdin) or []; print(sum(r[0] for r in d), sum(r[1] for r in d))'
)
echo "Andere ARM-VM's samen: $OTHER_OCPUS OCPU, $OTHER_MEMORY GB"
if python3 -c "import sys; sys.exit(0 if $OTHER_OCPUS + $OCPUS <= $FREE_OCPUS and $OTHER_MEMORY + $MEMORY <= $FREE_MEMORY else 1)"; then
  echo "Binnen Always Free: $OCPUS OCPU en $MEMORY GB voor $NAME."
else
  echo "GEWEIGERD: samen meer dan $FREE_OCPUS OCPU of $FREE_MEMORY GB, dat is niet meer gratis."
  exit 1
fi

CURRENT="$(oci compute instance get --instance-id "$INSTANCE" \
  --query 'data."shape-config".[ocpus, "memory-in-gbs"]' --output json | tr -d ' \n')"
echo "Nu: $CURRENT (OCPU, GB). Nieuw: [$OCPUS,$MEMORY]. De VM herstart..."
oci compute instance update --instance-id "$INSTANCE" --force \
  --shape-config "{\"ocpus\":$OCPUS,\"memoryInGBs\":$MEMORY}" \
  --wait-for-state RUNNING --max-wait-seconds 900 > /dev/null
oci compute instance get --instance-id "$INSTANCE" \
  --query 'data."shape-config".{ocpus: ocpus, geheugen_gb: "memory-in-gbs"}' --output table
echo "KLAAR. De services starten vanzelf opnieuw (enkele minuten)."
