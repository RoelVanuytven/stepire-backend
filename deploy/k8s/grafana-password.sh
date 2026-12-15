#!/bin/bash
# Kies (of wijzig) het wachtwoord van Grafana. Op de server, na switch-to-k3s.sh:
#
#   sudo bash /opt/stepire/k8s/grafana-password.sh
#
# Je typt het wachtwoord twee keer; het verschijnt niet op het scherm en komt nergens in een
# bestand of in Git. Het gaat rechtstreeks in de Kubernetes-Secret "grafana-admin" (namespace
# monitoring). Daarna start Grafana (opnieuw). Inloggen: https://<adres>/grafana/ met gebruiker
# "admin" en dit wachtwoord.
#
# Met de hand kan hetzelfde met:
#   kubectl -n monitoring create secret generic grafana-admin --from-literal=password=... \
#     --dry-run=client -o yaml | kubectl apply -f -
#   kubectl -n monitoring rollout restart deployment/grafana
# (maar dan staat het wachtwoord in de geschiedenis van de shell).
set -euo pipefail
KUBECTL="k3s kubectl"
[ "$(id -u)" = 0 ] || { echo "Start met sudo"; exit 1; }

read -r -s -p "Nieuw wachtwoord voor Grafana (minstens 12 tekens): " PASSWORD
echo
read -r -s -p "Nog een keer: " AGAIN
echo
[ "$PASSWORD" = "$AGAIN" ] || { echo "De twee wachtwoorden verschillen. Niets gewijzigd."; exit 1; }
[ "${#PASSWORD}" -ge 12 ] || { echo "Te kort (minstens 12 tekens). Niets gewijzigd."; exit 1; }

FILE="$(mktemp)"
chmod 600 "$FILE"
printf 'password=%s\n' "$PASSWORD" > "$FILE"
unset PASSWORD AGAIN
$KUBECTL -n monitoring create secret generic grafana-admin --from-env-file="$FILE" \
  --dry-run=client -o yaml | $KUBECTL apply -f - > /dev/null
rm -f "$FILE"

# Grafana bewaart niets op schijf: bij een herstart neemt ze het nieuwe wachtwoord over.
$KUBECTL -n monitoring rollout restart deployment/grafana > /dev/null
$KUBECTL -n monitoring rollout status deployment/grafana --timeout=5m
SITE="$($KUBECTL -n monitoring get configmap stepire-site -o jsonpath='{.data.SITE_ADDRESS}')"
echo "KLAAR. Grafana: https://$SITE/grafana/  (gebruiker: admin)"
