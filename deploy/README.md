# Uitrollen op Oracle Cloud (Always Free)

De backend draait op één gratis ARM-VM met Docker Compose. Alles wat de server nodig heeft,
staat in deze map.

| Bestand | Wat |
|---------|-----|
| `oracle-create.sh` | Maakt netwerk, firewall en VM aan vanuit de Cloud Shell van Oracle |
| `cloud-init.yaml` | Zet een nieuwe VM volledig op (Docker, firewall, geheimen, starten, updates) |
| `docker-compose.prod.yml` | De containers op de server: MySQL, auth-service, gateway, Caddy |
| `Caddyfile` | HTTPS en doorsturen naar de gateway |

Huidige server: `https://158-101-210-174.sslip.io` (regio Amsterdam, 1 OCPU, 6 GB).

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

1. Log in op de Oracle Cloud Console en open de **Cloud Shell** (icoon `>_` rechtsboven).
2. Plak deze regel en druk Enter:

   ```bash
   curl -fsSL https://raw.githubusercontent.com/RoelVanuytven/stepire-backend/main/deploy/oracle-create.sh | bash
   ```

3. Het script (`oracle-create.sh`) maakt het netwerk, zet poort 80 en 443 open, maakt de VM
   (Ubuntu 24.04, ARM, 1 OCPU, 6 GB) en geeft haar `cloud-init.yaml` mee. Op het einde toont het
   het adres, bv. `https://130-61-1-2.sslip.io`.
4. Wacht ±5 minuten en test: `curl https://<ip-met-streepjes>.sslip.io/auth/status`.

Meldt het script dat Oracle nog niet klaar is of geen vrije capaciteit heeft, dan is de gratis
ARM-capaciteit van de regio even op, of het account is nog in opbouw (fout 429 *Too many requests*).
Het script probeert zelf elke minuut opnieuw; je mag het ook later opnieuw starten (wat al
bestaat, wordt hergebruikt).

Liever met de hand? Compute > Instances > Create instance: image Ubuntu 24.04, shape
VM.Standard.A1.Flex, publiek IPv4-adres, en bij Advanced options > Management de inhoud van
`cloud-init.yaml` plakken. Zet daarna in de Default Security List van het VCN poort 80 en 443
open (bron `0.0.0.0/0`, TCP).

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
