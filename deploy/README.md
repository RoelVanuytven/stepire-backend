# Uitrollen op Oracle Cloud (Always Free)

De backend draait op één gratis ARM-VM. Sinds fase 6 met **k3s** (Kubernetes); daarvoor met Docker
Compose (dat blijft de weg terug, en de start van een nieuwe server). Alles wat de server nodig
heeft, staat in deze map.

| Bestand | Wat |
|---------|-----|
| `oracle-create.sh` | Maakt netwerk, firewall en VM aan vanuit de Cloud Shell van Oracle |
| `oracle-resize.sh` | Maakt de VM groter of kleiner (standaard 2 OCPU, 12 GB), binnen de gratis grens |
| `cloud-init.yaml` | Zet een nieuwe VM volledig op met Docker Compose (Docker, firewall, geheimen, starten, updates) |
| `update.sh` | Draait elke 5 minuten op de server: nieuwe serverbestanden en nieuwe images (Compose of k3s) |
| `docker-compose.prod.yml` | De containers met Docker Compose: MySQL, MongoDB, Redis, de 7 services, Caddy |
| `Caddyfile` | HTTPS en doorsturen naar de gateway (Compose) |
| `k8s/` | Kubernetes-manifesten (zie [`k8s/README.md`](k8s/README.md)), `switch-to-k3s.sh`, `grafana-password.sh`, `Caddyfile` voor k3s |
| `smoke-test.py` | Rooktest op de server, zonder account (Compose en k3s) |
| `map-speed.py` | Meet hoe snel de map-service een kaartscherm vult (25 vakken, ETag/304; k3s) |
| `demo-data.py` | Demodata voor de uitlegvideo en de demo (nep-spelers, wandelingen, groepen) |
| `demo-cleanup.py` | Alle dummydata weg en de punten van een speler opnieuw uit zijn echte wandelingen; toont enkel, wist pas met `--apply` |
| `story-suggestions.py` | Voorstellen voor straatverhalen bekijken en goed- of afkeuren (beheerder) |
| `k8s/firebase-secret.sh` | Sleutelbestand van Firebase op de server zetten (pushmeldingen aan) |

Huidige server: `https://152-70-59-254.sslip.io` (regio Amsterdam, 2 OCPU, 12 GB, k3s).

**Gratis grens** (Always Free, sinds 15 juni 2026): hoogstens **2 OCPU en 12 GB voor alle
ARM-VM's samen**. Onze ene VM gebruikt die volledig; een tweede VM ernaast kan dus niet gratis.
`oracle-create.sh` en `oracle-resize.sh` weigeren alles wat erboven gaat.

## Hoe het werkt met k3s (sinds fase 6)

```text
internet ──443──> Caddy (op de VM, HTTPS) ──┬─ /grafana/ ──> NodePort 30300 ──> Grafana ──> Prometheus
                 enige open poorten:       │                                    (login)    (ClusterIP)
                 80 en 443                 └─ al de rest ─> NodePort 30083 ──> api-gateway
k3s-cluster (namespace stepire):                                                  │
  api-gateway ──> auth-, map-, walk-, score-, weather-, group-service (ClusterIP) ─┘
  services ──> mysql (StatefulSet + schijf), mongo (StatefulSet + schijf), redis (ClusterIP)
  Prometheus (namespace monitoring) haalt elke 15 s /actuator/prometheus op bij elke service
```

- **Caddy** staat buiten de cluster, als systeemdienst op de VM (`systemctl status caddy`), en
  stuurt door naar de **NodePorts**. Al de rest is **ClusterIP**: enkel binnen de cluster.
- **Geheimen**: de Secret `stepire-secrets` is gemaakt uit `/opt/stepire/.env` (zelfde
  `JWT_SECRET`, dus bestaande logins blijven geldig). Het wachtwoord van Grafana kiest de beheerder
  zelf (`grafana-password.sh`). Niets daarvan staat in Git.
- **Updates**: `update.sh` ziet in `/opt/stepire/mode` dat de server op k3s draait. Veranderde er
  iets in `deploy/` op `main`, dan past het de manifesten toe (`kubectl apply -k`). Staat er op
  Docker Hub een nieuw image, dan herstart het die service (`kubectl rollout restart`).
- **Geheugen**: elke pod heeft een grens (`resources.limits`), de JVM's houden hun `-Xmx`. Samen
  hoogstens ±8,4 GB, in de praktijk ±5,5 GB van de 12 GB.

Nakijken op de server:

```bash
sudo k3s kubectl get pods -A                       # draait alles?
sudo k3s kubectl -n stepire get svc                # ClusterIP en NodePort
sudo k3s kubectl -n stepire logs deploy/api-gateway --tail 50
sudo k3s kubectl top pods -A                       # geheugen per pod
sudo tail /var/log/stepire-update.log              # wat deed de laatste update?
```

## Van Docker Compose naar k3s (eenmalig)

1. **VM vergroten** naar 2 OCPU en 12 GB (Cloud Shell; de VM herstart ±2 minuten):
   `curl -fsSL https://raw.githubusercontent.com/RoelVanuytven/stepire-backend/main/deploy/oracle-resize.sh | bash`.
   Met de hand: Compute > Instances > stepire-server > Edit > Shape > 2 OCPU, 12 GB > Save.
2. **Overstappen** op de server:

   ```bash
   ssh -i ~/.ssh/stepire_key ubuntu@<ip>
   curl -fsSLO https://raw.githubusercontent.com/RoelVanuytven/stepire-backend/main/deploy/k8s/switch-to-k3s.sh
   sudo bash switch-to-k3s.sh
   ```

3. **Wachtwoord van Grafana** kiezen: `sudo bash /opt/stepire/k8s/grafana-password.sh`.
4. **Rooktest**: `sudo python3 smoke-test.py` (nu 11 stappen).

Wat `switch-to-k3s.sh` doet, met de hand:

| Stap | Met de hand |
|------|-------------|
| 1. Controles | `free -g` (12 GB?), `cat /opt/stepire/.env` (bestaat?) |
| 2. Firewall | `sudo iptables -I INPUT -s 10.42.0.0/15 -j ACCEPT`, idem `FORWARD -s` en `FORWARD -d`; dezelfde regels in `/etc/iptables/rules.v4` vóór de `REJECT`-regels. Zonder dit weigert de firewall van Oracle het verkeer tussen de pods |
| 3. k3s | `curl -sfL https://get.k3s.io \| INSTALL_K3S_VERSION=v1.37.3+k3s1 INSTALL_K3S_EXEC="server --disable traefik --disable servicelb" sh -`, daarna `sudo k3s kubectl get nodes` (Ready) |
| 4. Geheimen | manifesten kopiëren naar `/opt/stepire/k8s`; `kubectl -n stepire create secret generic stepire-secrets --from-env-file=<bestand met MYSQL_ROOT_PASSWORD, JWT_SECRET>`; `kubectl -n monitoring create configmap stepire-site --from-literal=SITE_ADDRESS=<adres>` |
| 5. Databanken | `kubectl apply -f k8s/databases/` en wachten met `kubectl -n stepire rollout status statefulset/mysql` |
| 6. Gegevens | `docker compose stop <services> caddy`; `docker compose exec -T mysql-auth mysqldump --databases stepire_auth stepire_map stepire_score stepire_group > mysql.sql`; `... mongo-walks mongodump --archive --db stepire_walks > mongo.archive`; terugzetten met `kubectl -n stepire exec -i mysql-0 -- mysql < mysql.sql` en `... mongo-0 -- mongorestore --archive --drop < mongo.archive`; het aantal rijen per tabel vergelijken |
| 7. Starten | `kubectl apply --server-side -k k8s` en `kubectl -n stepire rollout status deployment/<service>` |
| 8. Controle | `curl http://<intern-ip>:30083/auth/status` |
| 9. Caddy | `apt-get install caddy`, `k8s/Caddyfile` naar `/etc/caddy/Caddyfile`, `SITE_ADDRESS` en `NODE_IP` in `/etc/systemd/system/caddy.service.d/stepire.conf`, `docker compose stop caddy`, `systemctl restart caddy`, testen, `docker compose stop`, `echo k3s > /opt/stepire/mode` |

De kopie van de gegevens blijft in `/opt/stepire/backup/<tijdstip>/` (enkel root kan ze lezen).

## De weg terug naar Docker Compose

De Docker-volumes (MySQL, MongoDB, certificaat) blijven bij de overstap staan.

1. Gegevens uit k3s halen (enkel nodig als er sinds de overstap iets veranderde):
   `sudo k3s kubectl -n stepire exec mysql-0 -- sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysqldump -uroot --databases stepire_auth stepire_map stepire_score stepire_group' > mysql.sql`
   en `sudo k3s kubectl -n stepire exec mongo-0 -- mongodump --archive --db stepire_walks > mongo.archive`.
2. Caddy op de VM stoppen: `sudo systemctl disable --now caddy`.
3. k3s stoppen: `sudo systemctl disable --now k3s` (of helemaal weg: `sudo /usr/local/bin/k3s-uninstall.sh`).
4. `echo compose | sudo tee /opt/stepire/mode`.
5. `cd /opt/stepire && sudo docker compose -f docker-compose.prod.yml up -d`.
6. Gegevens terugzetten (uit stap 1): `sudo docker compose -f docker-compose.prod.yml exec -T mysql-auth sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot' < mysql.sql`
   en `sudo docker compose -f docker-compose.prod.yml exec -T mongo-walks mongorestore --archive --drop < mongo.archive`.
7. Testen: `curl https://<adres>/auth/status` en de rooktest. Eventueel de VM weer verkleinen
   (`OCPUS=1 MEMORY=6`).

## Hoe het werkt met Docker Compose (tot fase 6)

```text
internet ──443──> Caddy (HTTPS) ──> api-gateway ──┬─> auth-service ────┐
                 enige open poorten: 80 en 443   ├─> map-service ─────┼─> MySQL (auth, map,
                                                 ├─> score-service ───┤   score, group)
                                                 ├─> group-service ───┘
                                                 ├─> walk-service ──────> MongoDB (walks)
                                                 ├─> weather-service ─┬─> Redis (cache,
                                                 │   (score-service) ─┘    rankings)
                                                 └─ /api/internal/** heeft geen route
```

- **Adres:** `https://<ip-met-streepjes>.sslip.io`. sslip.io vertaalt die naam naar het
  IP-adres, zodat Caddy een echt certificaat kan aanvragen zonder eigen domeinnaam.
- **Geheimen** (`MYSQL_ROOT_PASSWORD`, `JWT_SECRET`) maakt de server zelf aan in
  `/opt/stepire/.env`. Ze staan nergens anders.
- **Updates:** GitHub Actions zet bij elke merge op `main` nieuwe images op Docker Hub (amd64 en
  arm64). De server draait elke 5 minuten `update.sh`: dat haalt `docker-compose.prod.yml`, de
  `Caddyfile` en zichzelf opnieuw op uit deze map (branch `main`) en daarna de nieuwste images.
  Een nieuwe service in `docker-compose.prod.yml` start dus vanzelf, zonder iets op de server te
  doen. Een ongeldig bestand wordt niet gebruikt.
- **Geheugen:** de VM heeft 6 GB. Elke Java-service heeft een vaste grens: `-Xmx384m` voor auth,
  walk en gateway, `-Xmx512m` voor score, `-Xmx768m` voor map (die leest bij de eerste start alle
  straten in), `-Xmx320m` voor weather en group. MongoDB krijgt een cache van 256 MB, Redis
  hoogstens 64 MB (minst gebruikte sleutels vallen weg, niets op schijf). Er draait één MySQL met
  een databank per service (`stepire_auth`, `stepire_map`, `stepire_score`, `stepire_group`).
  Samen ongeveer 4,5 GB.
- **Weer:** de weather-service haalt radar (LibreWXR, OPERA) en temperatuur (MET Norway) zonder
  sleutel. OpenWeatherMap (reserve) werkt enkel als `OPENWEATHERMAP_API_KEY` in
  `/opt/stepire/.env` staat; zonder sleutel wordt die reserve overgeslagen.
- **Services onder elkaar:** walk → weather (weerbonus) en score (punten), score → map (straten)
  en auth (namen), map → score (eigenaars), group → auth (namen), auth → score, walk en group
  (rijk, punten, account wissen). Dat gebeurt via
  `/api/internal/**` in het interne Docker-netwerk; de gateway heeft daar geen route voor.
- **Straten (heel België, sinds 0.17.0):** de map-service haalt bij het starten de lijst van alle
  Belgische gemeenten op en laadt ze daarna één voor één in via Overpass (om de 15 s één gemeente;
  eerst Balen, Mol en Geel, dan in ringen eromheen; waar gespeeld wordt gaat voor). Alles komt in
  MySQL en blijft daar. Een mislukte gemeente wacht 10 min, dan 20, 40 … tot hoogstens 6 uur. Na een
  herstart gaat de rij verder. Volgen: `sudo k3s kubectl -n stepire logs deploy/map-service | grep
  ingeladen` (elke regel zegt hoeveel er nog in de rij staan) of `GET /map/municipalities`
  (`loaded: false` = wacht nog). Heel België duurt ongeveer een nacht en neemt 0,3–0,5 GB in MySQL.

## Nieuwe server opzetten

Een nieuwe server start altijd met Docker Compose (cloud-init); daarna `switch-to-k3s.sh` zoals
hierboven. Zo is er maar één geteste weg naar k3s.

1. Log in op de Oracle Cloud Console en open de **Cloud Shell** (icoon `>_` rechtsboven).
   Let op de gratis grens (2 OCPU, 12 GB voor alle ARM-VM's samen).
2. Plak deze regel en druk Enter:

   ```bash
   curl -fsSL https://raw.githubusercontent.com/RoelVanuytven/stepire-backend/main/deploy/oracle-create.sh | bash
   ```

3. Het script (`oracle-create.sh`) maakt het netwerk, zet poort 80 en 443 open, maakt de VM
   (Ubuntu 24.04, ARM, 2 OCPU, 12 GB) en geeft haar `cloud-init.yaml` mee. Op het einde toont het
   het adres, bv. `https://130-61-1-2.sslip.io`.
4. Wacht ±5 minuten en test: `curl https://<ip-met-streepjes>.sslip.io/auth/status`.

Meldt het script dat Oracle nog niet klaar is of geen vrije capaciteit heeft, dan is de gratis
ARM-capaciteit van de regio even op, of het account is nog in opbouw (fout 429 *Too many requests*).
Het script probeert zelf elke minuut opnieuw; je mag het ook later opnieuw starten (wat al
bestaat, wordt hergebruikt).

## De server vervangen

Verandert `cloud-init.yaml` (wat er op een nieuwe VM geïnstalleerd wordt), dan heeft een bestaande
server daar niets aan: cloud-init draait maar één keer. Vervang de server dan door een nieuwe:

```bash
curl -fsSL https://raw.githubusercontent.com/RoelVanuytven/stepire-backend/main/deploy/oracle-create.sh | REPLACE=1 bash
```

Er komt eerst een nieuwe VM naast de oude. Pas als de nieuwe antwoordt op `/auth/status`,
verwijdert het script de oude. **Gratis grens**: samen hoogstens 2 OCPU en 12 GB. Maak de oude
dus eerst kleiner (`OCPUS=1 MEMORY=6` met `oracle-resize.sh`, en Compose terug, zie hierboven) en
start `oracle-create.sh` met `REPLACE=1 OCPUS=1 MEMORY=6`. Daarna de nieuwe vergroten en
`switch-to-k3s.sh`. De nieuwe server heeft een **ander IP-adres en dus een ander adres**, een lege databank
en nieuwe geheimen: pas het adres aan in de README's en in de app (`API_BASE_URL`).

Met de hand: maak een nieuwe VM zoals hieronder, test ze, en verwijder daarna de oude via
Compute > Instances > (oude VM) > More actions > Terminate (vink *Permanently delete the attached
boot volume* aan).

Liever met de hand? Compute > Instances > Create instance: image Ubuntu 24.04, shape
VM.Standard.A1.Flex, publiek IPv4-adres, en bij Advanced options > Management de inhoud van
`cloud-init.yaml` plakken. Zet daarna in de Default Security List van het VCN poort 80 en 443
open (bron `0.0.0.0/0`, TCP).

## Nakijken op de server (optioneel, via SSH)

`oracle-create.sh` maakt in de Cloud Shell een sleutel aan (`~/.ssh/stepire_key`) en geeft het
publieke deel mee aan de VM. Inloggen kan dus enkel vanuit de Cloud Shell van hetzelfde account.
Maakte je de VM met de hand, kies dan bij *Add SSH keys* voor *Generate a key pair for me* en
bewaar de sleutel.

```bash
ssh -i ~/.ssh/stepire_key ubuntu@<ip>
sudo tail /var/log/stepire-setup.log                                  # verliep het opzetten goed?
cd /opt/stepire && sudo docker compose -f docker-compose.prod.yml ps   # draait alles?
sudo docker compose -f docker-compose.prod.yml logs --tail 50 api-gateway
sudo docker compose -f docker-compose.prod.yml logs map-service | grep -i -E "ingeladen|overpass"
sudo tail /var/log/stepire-update.log                                 # wat deed de laatste update?
free -m                                                               # hoeveel geheugen is er vrij?
```

## Pushmeldingen aanzetten (eenmalig, op de server)

De score-service stuurt meldingen als push via Firebase Cloud Messaging zodra het sleutelbestand
van het Firebase-serviceaccount op de server staat. Zonder sleutel staat push uit; de app werkt
gewoon, met de meldingen in de lijst.

1. Firebase-console → project *stepire* → Projectinstellingen → Serviceaccounts → *Nieuwe
   privésleutel genereren*: je krijgt `stepire-…-firebase-adminsdk-….json`.
2. Laad dat bestand op in de Cloud Shell (menu ⚙ → *Upload*) en hernoem het naar
   `service-account.json`.
3. In de Cloud Shell (het bestand gaat via de invoer naar de server en wordt daarna gewist):

```bash
ssh -i ~/.ssh/stepire_key ubuntu@152.70.59.254 'sudo bash /opt/stepire/k8s/firebase-secret.sh' \
  < service-account.json && shred -u service-account.json
```

Het script zet het bestand in de Secret `firebase-credentials`, herstart de score-service en meldt
*Pushmeldingen staan aan*. Het sleutelbestand komt nooit in Git.

## Straatverhalen: voorstellen goedkeuren (op de server)

De map-service leest elke dag (en 3 minuten na het starten) de etymologie van de straten in uit
OpenStreetMap (`name:etymology:wikidata`, `name:etymology`) en zoekt de naamgever op bij Wikidata
en Wikipedia. Spelers kunnen in de app ook zelf voorstellen naar wie een straat genoemd is. Die
voorstellen keur je goed of af met:

```bash
ssh -i ~/.ssh/stepire_key ubuntu@<ip>
curl -fsSLO https://raw.githubusercontent.com/RoelVanuytven/stepire-backend/main/deploy/story-suggestions.py
sudo python3 story-suggestions.py               # lijst van wat wacht
sudo python3 story-suggestions.py --approve 12  # of --reject 12
```

Manueel (k3s): `IP=$(sudo k3s kubectl -n stepire get svc map-service -o jsonpath={.spec.clusterIP})`,
dan `curl -s http://$IP:8082/api/internal/story-suggestions` en
`curl -s -X POST http://$IP:8082/api/internal/story-suggestions/12/approve`.

## Rooktest: wandelen, scoren, rankings, weer, groepen, rate limiting en monitoring (op de server)

`smoke-test.py` bewaart een wandeling langs een echte straat in Balen, kijkt punten, weerbonus,
eigenaar, totalen en rankings na, controleert elke weerbron apart, maakt een groep aan en
verwijdert ze weer, en ruimt alles op. Daarna: 15 verzoeken snel na elkaar geven 429 (rate
limiting) en, op k3s, haalt Prometheus elke service op en vraagt Grafana een login. Het script
praat rechtstreeks met de services (in k3s via hun ClusterIP, in Compose via het Docker-netwerk),
met een wegwerpspeler (`X-Player-Id: rooktest-...`): er is geen account of wachtwoord nodig.

```bash
ssh -i ~/.ssh/stepire_key ubuntu@<ip>
curl -fsSLO https://raw.githubusercontent.com/RoelVanuytven/stepire-backend/main/deploy/smoke-test.py
sudo python3 smoke-test.py                 # eindigt met GESLAAGD of het aantal fouten
```

Manueel kan hetzelfde met `curl` vanuit een container in hetzelfde netwerk, bijvoorbeeld:

```bash
sudo docker run --rm --network stepire_default curlimages/curl -s \
  "http://map-service:8082/api/internal/streets?bbox=5.164,51.164,5.176,51.172"
sudo docker run --rm --network stepire_default curlimages/curl -s -X POST \
  -H "Content-Type: application/json" -d '{"streetIds":["<streetId>"]}' \
  http://score-service:8085/api/internal/owners
sudo docker run --rm --network stepire_default curlimages/curl -s \
  -H "X-Player-Id: rooktest-1" http://score-service:8085/api/rankings/municipality/balen
sudo docker run --rm --network stepire_default curlimages/curl -s \
  "http://weather-service:8086/api/internal/weather/sources?lat=51.17&lon=5.17"
sudo docker compose -f docker-compose.prod.yml exec redis redis-cli --scan --pattern 'ranking:*'
```

### Een sleutel voor OpenWeatherMap toevoegen (optioneel)

1. Maak een gratis account op openweathermap.org en kopieer de API-sleutel (pagina *API keys*).
2. Op de server: `sudo nano /opt/stepire/.env` en voeg onderaan toe:
   `OPENWEATHERMAP_API_KEY=<sleutel>`.
3. `cd /opt/stepire && sudo docker compose -f docker-compose.prod.yml up -d weather-service`.
   Op k3s: de Secret opnieuw maken uit `.env` en de service herstarten:
   `sudo grep -E '^(MYSQL_ROOT_PASSWORD|JWT_SECRET|OPENWEATHERMAP_API_KEY)=.' /opt/stepire/.env > /tmp/s && sudo k3s kubectl -n stepire create secret generic stepire-secrets --from-env-file=/tmp/s --dry-run=client -o yaml | sudo k3s kubectl apply -f - && sudo rm /tmp/s && sudo k3s kubectl -n stepire rollout restart deployment/weather-service`.
4. Controle: in de rooktest staat bij OpenWeatherMap nu `OK` in plaats van `OVERGESLAGEN`.

## Demodata voor de uitlegvideo en de demo (op de server)

`demo-data.py` vult een bestaand account met wandelingen rond één straat, maakt vier nep-spelers
(`demo-...@example.com`, willekeurig wachtwoord dat nergens bewaard wordt) met eigen wandelingen
en drie groepen. Alles gaat via de gewone services en spelregels (`X-Player-Id`, zoals de
rooktest). Het e-mailadres en de straat geef je mee; ze staan niet in Git.

Daarnaast: een schild, een overgenomen straat, de schatkist van vandaag in een vrije straat
(`--live <straat>` kiest ze zelf), een wandeling langs de dichtste straat met een verhaal en een
demodatum (gebeurtenis van 100 jaar geleden op vandaag) zodat er een jarige straat op de kaart
staat. Neem je de video een andere dag op, draai het script die dag opnieuw: het doet niets
dubbel en zet de demodatum op de nieuwe dag.

```bash
curl -fsSLO https://raw.githubusercontent.com/RoelVanuytven/stepire-backend/main/deploy/demo-data.py
sudo python3 demo-data.py --email <e-mail van het account> --street <straat in Balen>
sudo python3 demo-data.py --email <e-mail van het account> --street <straat> --remove   # opruimen
```

## De app tegen de server laten praten

```bash
flutter run --dart-define=API_BASE_URL=https://<ip-met-streepjes>.sslip.io
```
