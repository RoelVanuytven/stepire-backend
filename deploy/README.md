# Uitrollen op Oracle Cloud (Always Free)

De backend draait op één gratis ARM-VM met Docker Compose. Alles wat de server nodig heeft,
staat in deze map.

| Bestand | Wat |
|---------|-----|
| `cloud-init.yaml` | Zet een nieuwe VM volledig op (Docker, firewall, geheimen, starten, updates) |
| `docker-compose.prod.yml` | De containers op de server: MySQL, auth-service, gateway, Caddy |
| `Caddyfile` | HTTPS en doorsturen naar de gateway |

## Hoe het werkt

```text
internet ──443──> Caddy (HTTPS, Let's Encrypt) ──> api-gateway ──> auth-service ──> MySQL
                    enige open poorten: 80 en 443
```

- **Adres:** `https://<ip-met-streepjes>.sslip.io`. sslip.io vertaalt die naam naar het
  IP-adres, zodat Caddy een echt certificaat kan aanvragen zonder eigen domeinnaam.
- **Geheimen** (`MYSQL_ROOT_PASSWORD`, `JWT_SECRET`) maakt de server zelf aan in
  `/opt/stepire/.env`. Ze staan nergens anders.
- **Updates:** GitHub Actions zet bij elke merge op `main` nieuwe images op Docker Hub (amd64 en
  arm64). De server kijkt elke 5 minuten of er nieuwe zijn en herstart dan vanzelf.

## Nieuwe server opzetten

1. Oracle Cloud Console > Compute > Instances > **Create instance**.
2. Image: **Ubuntu 24.04**; shape: **VM.Standard.A1.Flex** (Ampere, 1 OCPU, 6 GB is ruim genoeg).
3. Netwerk: nieuw VCN met publiek subnet, **Assign a public IPv4 address** aan.
4. SSH-sleutel: laat Oracle er een maken en bewaar de private sleutel (enkel nodig om later zelf
   op de server te kijken).
5. Advanced options > Management > **Initialization script**: plak de inhoud van
   `cloud-init.yaml`.
6. Na het aanmaken: Networking > Virtual cloud networks > het VCN > Security Lists > Default
   Security List > **Add Ingress Rules**: bron `0.0.0.0/0`, TCP, poorten `80` en `443`.
7. Wacht ±5 minuten en test: `curl https://<ip-met-streepjes>.sslip.io/auth/status`.

## Nakijken op de server (optioneel, via SSH)

```bash
ssh -i <sleutel> ubuntu@<ip>
sudo tail /var/log/stepire-setup.log                                  # verliep het opzetten goed?
cd /opt/stepire && sudo docker compose -f docker-compose.prod.yml ps   # draait alles?
sudo docker compose -f docker-compose.prod.yml logs --tail 50 api-gateway
```

## De app tegen de server laten praten

```bash
flutter run --dart-define=API_BASE_URL=https://<ip-met-streepjes>.sslip.io
```
