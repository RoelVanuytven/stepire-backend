# Uitrollen op Oracle Cloud (Always Free)

De backend draait op één gratis ARM-VM met Docker Compose. Alles wat de server nodig heeft,
staat in deze map.

| Bestand | Wat |
|---------|-----|
| `oracle-create.sh` | Maakt netwerk, firewall en VM aan vanuit de Cloud Shell van Oracle |
| `cloud-init.yaml` | Zet een nieuwe VM volledig op (Docker, firewall, geheimen, starten, updates) |
| `update.sh` | Draait elke 5 minuten op de server: nieuwe serverbestanden en nieuwe images ophalen |
| `docker-compose.prod.yml` | De containers op de server: MySQL, MongoDB, auth-, map-, walk- en score-service, gateway, Caddy |
| `Caddyfile` | HTTPS en doorsturen naar de gateway |

Huidige server: `https://152-70-59-254.sslip.io` (regio Amsterdam, 1 OCPU, 6 GB).

## Hoe het werkt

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
- **Straten:** de map-service laadt bij haar eerste start de straten van Balen, Mol en Geel in via
  Overpass en bewaart ze in MySQL. Lukt dat niet meteen (Overpass is vaak overbelast), dan probeert
  ze het elke 10 minuten opnieuw. `GET /map/municipalities` toont welke gemeenten al klaar zijn.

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

## De server vervangen

Verandert `cloud-init.yaml` (wat er op een nieuwe VM geïnstalleerd wordt), dan heeft een bestaande
server daar niets aan: cloud-init draait maar één keer. Vervang de server dan door een nieuwe:

```bash
curl -fsSL https://raw.githubusercontent.com/RoelVanuytven/stepire-backend/main/deploy/oracle-create.sh | REPLACE=1 bash
```

Er komt eerst een nieuwe VM naast de oude (Always Free laat 4 OCPU en 24 GB toe, twee VM's van
1 OCPU en 6 GB passen dus). Pas als de nieuwe antwoordt op `/auth/status`, verwijdert het script
de oude. De nieuwe server heeft een **ander IP-adres en dus een ander adres**, een lege databank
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

## Rooktest: wandelen, scoren, rankings, weer en groepen nakijken (op de server)

`smoke-test.py` bewaart een wandeling langs een echte straat in Balen, kijkt punten, weerbonus,
eigenaar, totalen en rankings na, controleert elke weerbron apart, maakt een groep aan en
verwijdert ze weer, en ruimt alles op. Het script praat binnen het Docker-netwerk met de services,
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
4. Controle: in de rooktest staat bij OpenWeatherMap nu `OK` in plaats van `OVERGESLAGEN`.

## Demodata voor de uitlegvideo en de demo (op de server)

`demo-data.py` vult een bestaand account met wandelingen rond één straat, maakt vier nep-spelers
(`demo-...@example.com`, willekeurig wachtwoord dat nergens bewaard wordt) met eigen wandelingen
en drie groepen. Alles gaat via de gewone services en spelregels (`X-Player-Id`, zoals de
rooktest). Het e-mailadres en de straat geef je mee; ze staan niet in Git.

```bash
curl -fsSLO https://raw.githubusercontent.com/RoelVanuytven/stepire-backend/main/deploy/demo-data.py
sudo python3 demo-data.py --email <e-mail van het account> --street <straat in Balen>
sudo python3 demo-data.py --email <e-mail van het account> --street <straat> --remove   # opruimen
```

## De app tegen de server laten praten

```bash
flutter run --dart-define=API_BASE_URL=https://<ip-met-streepjes>.sslip.io
```
