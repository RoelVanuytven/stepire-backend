#!/bin/bash
# Zet het sleutelbestand van het Firebase-serviceaccount op de server (pushmeldingen). Het bestand
# komt via de invoer binnen, gaat rechtstreeks in de Kubernetes-Secret "firebase-credentials"
# (namespace stepire) en wordt nergens op de server bewaard. Daarna herstart de score-service.
#
# Vanuit de Cloud Shell, waar je het bestand eerst opgeladen hebt:
#
#   ssh -i ~/.ssh/stepire_key ubuntu@<ip> 'sudo bash /opt/stepire/k8s/firebase-secret.sh' \
#     < service-account.json && shred -u service-account.json
#
# Push weer uitzetten: sudo k3s kubectl -n stepire delete secret firebase-credentials
#                      sudo k3s kubectl -n stepire rollout restart deployment/score-service
set -euo pipefail
KUBECTL="k3s kubectl"
[ "$(id -u)" = 0 ] || { echo "Start met sudo"; exit 1; }

FILE="$(mktemp)"
chmod 600 "$FILE"
trap 'shred -u "$FILE" 2>/dev/null || rm -f "$FILE"' EXIT
cat > "$FILE"
if ! grep -q '"type": *"service_account"' "$FILE" || ! grep -q '"private_key"' "$FILE"; then
  echo "Dit is geen sleutelbestand van een serviceaccount. Niets gewijzigd."
  exit 1
fi
PROJECT="$(grep -o '"project_id": *"[^"]*"' "$FILE" | sed 's/.*: *"\(.*\)"/\1/')"
$KUBECTL -n stepire create secret generic firebase-credentials \
  --from-file=service-account.json="$FILE" --dry-run=client -o yaml | $KUBECTL apply -f - > /dev/null
$KUBECTL -n stepire rollout restart deployment/score-service > /dev/null
$KUBECTL -n stepire rollout status deployment/score-service --timeout=6m
# De oude pod kan nog even antwoorden; wacht tot de nieuwe pod de melding geeft (max. 90 s).
for _ in $(seq 1 18); do
  if $KUBECTL -n stepire logs deploy/score-service 2>/dev/null | grep -q "Pushmeldingen: aan"; then
    echo "KLAAR. Pushmeldingen staan aan (project $PROJECT)."
    exit 0
  fi
  sleep 5
done
{
  echo "Secret gezet, maar de score-service meldt geen 'Pushmeldingen: aan'. Kijk de log na:"
  echo "  sudo k3s kubectl -n stepire logs deploy/score-service | grep -i push"
}
