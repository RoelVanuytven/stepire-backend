# Kubernetes-manifesten (k3s)

Dezelfde backend als in `docker-compose.prod.yml`, maar als Kubernetes-manifesten. Op de server
draaien ze met **k3s** (een lichte Kubernetes) op dezelfde Oracle-VM. Alles samen met kustomize:

```bash
kubectl kustomize deploy/k8s                 # tonen wat er aangemaakt wordt
kubectl apply --server-side -k deploy/k8s    # aanmaken of bijwerken
```

| Map / bestand | Wat |
|---------------|-----|
| `namespaces.yaml` | Namespaces `stepire` (app) en `monitoring` (Prometheus, Grafana) |
| `databases/` | MySQL en MongoDB als StatefulSet met eigen schijf (PVC, `local-path`), Redis als Deployment |
| `services/` | Eén bestand per Java-service: Deployment + Service. Geheugengrens (`resources`) = `-Xmx` + ruimte voor de JVM |
| `monitoring/prometheus.yaml`, `prometheus.yml` | Prometheus haalt elke 15 s `/actuator/prometheus` van elke service op, bewaart 15 dagen |
| `monitoring/grafana.yaml`, `grafana/` | Grafana met Prometheus als bron en 9 dashboards (`make_dashboards.py` maakt de JSON) |
| `kustomization.yaml` | Brengt alles samen; maakt ConfigMaps van de configuratiebestanden |
| `Caddyfile` | Caddy op de VM (buiten de cluster): HTTPS → NodePort van gateway en Grafana |

## ClusterIP en NodePort

| Service | Type | Poort | Waarom |
|---------|------|-------|--------|
| `api-gateway` | **NodePort** | 30083 | Enige ingang voor de app: Caddy (op de VM, buiten de cluster) stuurt het HTTPS-verkeer hierheen |
| `grafana` | **NodePort** | 30300 | Dashboards voor mensen, via Caddy op `/grafana/`, achter een wachtwoord |
| `api-gateway-management` | ClusterIP | 9083 | Health en meetwaarden van de gateway, enkel voor Prometheus |
| auth-, map-, walk-, score-, weather-, group-service | ClusterIP | 8081–8087 | Enkel de gateway en de services onder elkaar |
| `mysql`, `mongo`, `redis` | ClusterIP | 3306, 27017, 6379 | Enkel de services |
| `prometheus` | ClusterIP | 9090 | Enkel Grafana leest hem |

De NodePorts zijn niet van het internet bereikbaar: de firewalls (Security List bij Oracle en
`iptables` op de VM) laten enkel 22, 80 en 443 binnen.

## Niet in Git

`switch-to-k3s.sh` maakt deze op de server aan:

- Secret `stepire-secrets` (namespace `stepire`): `MYSQL_ROOT_PASSWORD`, `JWT_SECRET`,
  optioneel `OPENWEATHERMAP_API_KEY`, overgenomen uit `/opt/stepire/.env`.
- ConfigMap `stepire-site` (namespace `monitoring`): `SITE_ADDRESS`.
- Secret `grafana-admin` (namespace `monitoring`): het wachtwoord van Grafana, dat de beheerder
  zelf intypt met `grafana-password.sh`.
- Secret `firebase-credentials` (namespace `stepire`, optioneel): het sleutelbestand van het
  Firebase-serviceaccount voor pushmeldingen, gezet met `firebase-secret.sh` (zie
  `deploy/README.md`). De score-service start ook zonder; dan staat push uit.

## Dashboards aanpassen

`monitoring/grafana/make_dashboards.py` aanpassen, `python3 make_dashboards.py` draaien en de JSON
mee committen. De CI controleert dat de JSON overeenkomt met het script.
