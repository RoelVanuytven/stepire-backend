# Stepire – backend

**Wandel. Verover. Regeer.** Stepire is een strategiespel op de echte kaart: je speelt door te
wandelen. Elke straat waar je door wandelt levert punten op; wie de meeste punten in een straat
heeft, kleurt ze in zijn kleur.

Dit is de backend: Java Spring Boot-microservices achter één Spring Cloud Gateway. De Flutter-app
staat in [stepire-app](https://github.com/RoelVanuytven/stepire-app) en spreekt enkel de gateway
aan.

Groepsproject voor *Advanced Programming Topics & Mobile Development* (Thomas More).

## Schema

```text
Flutter-app
    |
    v
api-gateway :8083   (enige ingang: controleert het token en de snelheidsgrens, via Redis)
    |
    |-- /auth/**,
    |   /players/me   --> auth-service    :8081 --> MySQL  (accounts, tokens, profiel)
    |-- /map/**       --> map-service     :8082 --> MySQL  (straten, gemeenten) <-- Overpass (eenmalig)
    |-- /walks/**     --> walk-service    :8084 --> MongoDB (GPS-sporen)
    |                        `--> score-service :8085 --> MySQL (punten, eigenaars)
    |-- /rankings/**  --> score-service          --> + Redis (rankings als sorted sets)
    |-- /weather/**   --> weather-service :8086 --> Redis (cache) <-- LibreWXR, MET Norway (+ reserves)
    `-- /groups/**    --> group-service   :8087 --> MySQL  (groepen, leden)
```

Monitoring: Prometheus haalt elke 15 seconden `/actuator/prometheus` op bij elke service; Grafana
toont het in dashboards. Op de server draait alles in k3s (zie *Online* hieronder).

## Services

| Service | Poort | Databank | Taak | Status |
|---------|-------|----------|------|--------|
| api-gateway | 8083 | – | Enige ingang, controleert tokens, routes naar de services | draait |
| auth-service | 8081 | MySQL | Accounts, inloggen, tokens (eigen auth), eigen profiel | draait |
| map-service | 8082 | MySQL | Straten en deelgemeenten van Balen, Mol en Geel | draait |
| walk-service | 8084 | MongoDB | Wandelingen en GPS-sporen; eigen wandelingen beheren | draait |
| score-service | 8085 | MySQL + Redis | Punten, eigenaar per straat, rankings (Redis) | draait |
| weather-service | 8086 | Redis (cache) | Weerbonus: regen (LibreWXR, reserve OPERA), vrieskou (MET Norway, reserve OpenWeatherMap) | draait |
| group-service | 8087 | MySQL | Groepen: aanmaken, aanpassen, verwijderen, zoeken, aansluiten, verlaten | draait |

Het volledige API-contract staat in [`openapi.yaml`](openapi.yaml).

## Endpoints (via de gateway)

| Methode | Pad | Token nodig | Wat |
|---------|-----|-------------|-----|
| GET | `/auth/status` | nee | Draait de auth-service? |
| POST | `/auth/register` | nee | Account aanmaken; geeft token + profiel |
| POST | `/auth/login` | nee | Inloggen; geeft token + profiel |
| GET | `/players/me` | ja | Eigen profiel |
| PUT | `/players/me` | ja | Spelersnaam of kleur aanpassen |
| DELETE | `/players/me` | ja | Eigen account verwijderen |
| GET | `/map/municipalities` | ja | Ingeladen gemeenten met hun deelgemeenten en middelpunt |
| GET | `/map/streets?bbox=minLon,minLat,maxLon,maxLat` | ja | Straten in een gebied (hoogstens ±7 x 7 km), met naam en kleur van de eigenaar |
| POST | `/walks` | ja | Wandeling doorsturen; geeft punten en veroverde straten |
| GET | `/walks?q=&sort=date\|points` | ja | Eigen wandelingen, zoeken op naam, sorteren |
| GET | `/walks/{walkId}` | ja | Eén eigen wandeling met spoor |
| PUT | `/walks/{walkId}` | ja | Naam en notitie aanpassen |
| DELETE | `/walks/{walkId}` | ja | Wandeling verwijderen (punten blijven) |
| GET | `/rankings/{level}/{areaId}?type=empire\|points&q=` | ja | Ranking van een straat, deelgemeente of gemeente (top 100), met titels |
| GET | `/weather/bonus?lat=&lon=` | ja | Weerbonus van nu (regen of vrieskou: x1,5) |
| GET | `/groups?q=&mine=` | ja | Groepen zoeken op naam, of enkel de eigen groepen |
| POST | `/groups` | ja | Groep aanmaken (jij wordt eigenaar en lid) |
| GET | `/groups/{groupId}` | ja | Eén groep met haar leden |
| PUT | `/groups/{groupId}` | ja | Groep aanpassen (enkel de eigenaar) |
| DELETE | `/groups/{groupId}` | ja | Groep verwijderen (enkel de eigenaar) |
| POST | `/groups/{groupId}/join` | ja | Aansluiten bij een groep |
| DELETE | `/groups/{groupId}/members/me` | ja | Een groep verlaten (niet voor de eigenaar) |

### Hoe inloggen werkt

1. De app stuurt e-mailadres en wachtwoord naar `/auth/login`. De auth-service vergelijkt het
   wachtwoord met de BCrypt-hash en geeft een JWT terug (HS256, 30 dagen geldig).
2. De app stuurt dat token mee bij elk verzoek: `Authorization: Bearer <token>`.
3. De gateway controleert handtekening en vervaldatum. Klopt het niet: 401. Klopt het wel: de
   gateway zet de header `X-Player-Id` (uit het token) en stuurt het verzoek door.
4. De services vertrouwen `X-Player-Id`. Een header die van buiten komt, gooit de gateway weg.
   De services zelf zijn daarom enkel via de gateway bereikbaar.

### Hoe de kaart werkt

1. Bij haar eerste start vraagt de map-service per gemeente één keer alles op bij **Overpass**
   (de zoekdienst van OpenStreetMap): de gemeentegrens, de deelgemeenten en alle wegen met een
   naam. Ze probeert drie servers na elkaar en controleert elk antwoord. Lukt het niet, dan volgt
   elke 10 minuten een nieuwe poging; wat al ingeladen is, blijft staan.
2. Stukken weg met dezelfde naam binnen één deelgemeente worden **één straat**, met een vaste
   sleutel (`balen-olmen-kerkstraat`), haar lengte en de rechthoek eromheen.
3. De app vraagt de straten op per vak van ongeveer 1 km (`bbox`). De map-service zoekt met een
   gewone vergelijking op de rechthoeken; er zijn geen speciale geo-functies nodig.
4. `ownerName` en `ownerColor` vraagt de map-service bij de score-service (wacht hoogstens 2 s;
   anders komen de straten zonder kleur).

### Hoe punten werken

1. De app stuurt de wandeling naar `POST /walks`. De walk-service bewaart ze in MongoDB en vraagt
   de punten aan de score-service. Lukt dat niet, dan krijgt de wandeling `status: PENDING` en
   probeert de walk-service het elke minuut opnieuw. De score-service telt een wandeling nooit
   twee keer.
2. **Valsspelen**: GPS-punten met een nauwkeurigheid slechter dan 25 m, stukken sneller dan 12
   km/u en sprongen van meer dan 100 m tellen niet.
3. Om de 5 m langs het spoor zoekt de score-service de dichtste straat (binnen 20 m).
4. **Punten** per straat: 1 punt per 10 m; +25% als minstens 90% van de straat bewandeld is; de
   eerste keer in een straat dubbel; per dag hoogstens 2 x de lengte van de straat; regen of
   vrieskou tijdens de wandeling x1,5 (zie de weerbonus).
5. **Eigenaar** is wie de meeste punten heeft in de straat; bij een gelijke stand wie er eerst was.

De regels staan in `score-service/src/main/resources/application.yml` (`stepire.score.rules`).

### Hoe de weerbonus werkt

1. Bij `POST /walks` vraagt de walk-service de bonus aan de weather-service (midden van de
   wandeling, begin en einde). Antwoordt die niet, dan is de bonus `NONE`: de wandeling telt
   gewoon.
2. **Regen**: radarbeelden van **LibreWXR** (om de 10 minuten, 2 uur terug). Per beeld één tegel
   van 256 x 256 pixels; een gekleurde pixel = neerslag. Het regende als minstens de helft van de
   beelden tijdens de wandeling neerslag toont. Reserve: het Europese radarbeeld van **EUMETNET
   OPERA** (HDF5-bestand, we lezen één pixel; vanaf 10 dBZ = regen).
3. **Vrieskou**: temperatuur van **MET Norway** (uurvoorspelling), reserve **OpenWeatherMap**
   (enkel met een sleutel op de server). Onder 0 °C = vrieskou.
4. Regen of vrieskou geeft **x1,5** op de punten; hoogstens één bonus, regen gaat voor. Geen bonus
   bij hitte. Een wandeling die pas na meer dan 2 uur binnenkomt, krijgt (bijna) nooit een bonus:
   de radarbeelden en de voorspelling zijn dan te oud.
5. Alles wat de bronnen geven, staat even in Redis (radar 2 min, tegels 3 u, temperatuur 30 min).
   Nooit Open-Meteo, Buienradar of KMI.

Radardata © LibreWXR (CC-BY-4.0) en EUMETNET OPERA; weerdata © MET Norway (CC-BY-4.0).

### Hoe rankings werken

1. Er zijn rankings per **straat**, **deelgemeente** en **gemeente**, elk op **rijk** (meter
   straat in jouw kleur) en op **punten**. De nummer 1 op rijk krijgt de titel: *Eigenaar*
   (straat), *Baron* (deelgemeente), *Burgemeester* (gemeente).
2. MySQL blijft de bron. Na elke wandeling (en na een verwijderd account) rekent de score-service
   de totalen van de geraakte gebieden opnieuw uit en zet ze als **sorted set** in Redis
   (`ranking:district:balen-olmen:empire`). Dat gebeurt pas nadat de punten bewaard zijn.
3. `GET /rankings/...` leest de sorted sets (Redis sorteert, grootste eerst), voegt rijk en punten
   samen en vraagt namen en kleuren aan de auth-service. Staat een ranking niet (meer) in Redis,
   dan wordt ze eerst opnieuw opgebouwd; na een uur vervalt ze vanzelf.

### Hoe rate limiting werkt

1. Elke route op de gateway heeft de filter `RequestRateLimiter` van Spring Cloud Gateway. De
   tellers staan in Redis (`RedisRateLimiter`, token bucket): een verzoek kost tokens, er komen er
   elke seconde bij, en er passen er een beperkt aantal in.
2. **Per speler** (alle paden met token): de sleutel is `player:<X-Player-Id>`, de id die de
   gateway zelf uit het token haalt. 10 per seconde, met een piek tot 50 (de kaart vraagt bij het
   openen 25 vakken tegelijk).
3. **Per IP-adres** (open paden `/auth/**`: registreren, inloggen, status): sleutel `ip:<adres>`.
   10 snel na elkaar, daarna 1 per 2 seconden. Achter Caddy is dat het echte adres van de bezoeker
   (`X-Forwarded-For`).
4. Te veel? **429** in de vaste foutvorm (`TOO_MANY_REQUESTS`), met de headers
   `X-RateLimit-Remaining`, `-Replenish-Rate`, `-Burst-Capacity` en `-Requested-Tokens`.
   `TooManyRequestsHandler` schrijft de fout; de grenzen staan in `api-gateway/.../application.yml`
   (`stepire.rate-limit`). Valt Redis uit, dan laat de gateway alles door.

Kaartgegevens © OpenStreetMap-bijdragers (ODbL).

```bash
curl -X POST http://localhost:8083/auth/register -H "Content-Type: application/json" \
  -d '{"playerName":"StapGraaf42","email":"stap@example.com","password":"wandelen123","isThirteenOrOlder":true}'
curl http://localhost:8083/players/me -H "Authorization: Bearer <token>"
curl "http://localhost:8083/map/streets?bbox=5.16,51.16,5.18,51.17" -H "Authorization: Bearer <token>"
```

## Snel starten

Nodig: JDK 21, Docker met Compose v2.

```bash
git clone https://github.com/RoelVanuytven/stepire-backend.git
cd stepire-backend
./scripts/setup.sh          # maakt .env aan (met eigen JWT_SECRET) en bouwt de jars
docker compose up -d --build
curl http://localhost:8083/auth/status
```

Verwacht antwoord: `{"service":"auth-service","version":"0.0.1-SNAPSHOT","time":"..."}`

Op Windows zonder `make` of bash: voer in de hoofdmap `mvnw.cmd -DskipTests package` uit,
kopieer `.env.example` naar `.env`, vul bij `JWT_SECRET` een eigen tekst van minstens 32 tekens in
en start daarna `docker compose up -d --build`.

### Mock-server

Wil je de app bouwen tegen endpoints die nog niet bestaan?

```bash
docker compose --profile mock up api-mock    # nagemaakte API op http://localhost:4010
```

## Omgevingsvariabelen

Alle variabelen staan met uitleg in [`.env.example`](.env.example). Geheimen komen nooit in Git.

| Variabele | Waar | Standaard | Uitleg |
|-----------|------|-----------|--------|
| `MYSQL_ROOT_PASSWORD` | Compose | – (verplicht) | Wachtwoord van MySQL |
| `JWT_SECRET` | auth-service, api-gateway | – (verplicht, min. 32 tekens) | Geheim om tokens te ondertekenen en te controleren |
| `JWT_VALIDITY_DAYS` | auth-service | 30 | Aantal dagen dat een token geldig blijft |
| `DOCKER_USER` | Compose, Actions | roelvanuytven | Docker Hub-gebruiker van de images |
| `MYSQL_DB_HOST`, `MYSQL_DB_PORT`, `MYSQL_DB_USERNAME`, `MYSQL_DB_PASSWORD` | auth-, map-, score-service | localhost, 3306, root, leeg | Verbinding met MySQL |
| `MYSQL_DB_NAME` | auth-, map-, score-service | stepire_auth, stepire_map, stepire_score | Naam van de eigen databank |
| `AUTH_SERVICE_BASEURL` | api-gateway, score-service | localhost:8081 | Adres van de auth-service |
| `MAP_SERVICE_BASEURL` | api-gateway, score-service | localhost:8082 | Adres van de map-service |
| `WALK_SERVICE_BASEURL` | api-gateway, auth-service | localhost:8084 | Adres van de walk-service |
| `SCORE_SERVICE_BASEURL` | walk-, map-, auth-service | localhost:8085 | Adres van de score-service |
| `MONGO_URI` | walk-service | mongodb://localhost:27017/stepire_walks | Verbinding met MongoDB |
| `MAP_LOAD_ON_STARTUP` | map-service | true | Straten inladen via Overpass bij de start (zet op false zonder internet) |
| `OVERPASS_SERVERS` | map-service | 3 publieke servers | Overpass-servers, gescheiden door komma's, in volgorde van proberen |
| `REDIS_HOST`, `REDIS_PORT` | api-gateway, score-, weather-service | localhost, 6379 | Redis (snelheidsgrenzen, rankings, weercache) |
| `CORS_ALLOWED_ORIGINS` | api-gateway | `http://localhost:*`, `http://127.0.0.1:*` | Webadressen die de gateway mogen aanroepen (web-versie van de app) |

## Commando's

| Doel | Commando |
|------|----------|
| Alles bouwen | `make build` |
| Unit tests | `make test` |
| Unit- en integratietests (Docker nodig) | `make verify` |
| Opmaak en regels controleren | `make lint` |
| Code automatisch opmaken | `make format` |
| Starten / stoppen | `make up` / `make down` |

## Structuur van een service

Elke service heeft dezelfde lagen. Een verzoek loopt altijd controller → service → repository.

```text
auth-service/src/main/java/be/stepire/authservice/
  controller/   enkel HTTP: verzoek ontvangen, service aanroepen
  service/      alle logica
  repository/   enkel data
  model/        entities (gaan nooit naar buiten)
  dto/          ...Request en ...Response
  mapper/       entity <-> DTO
  config/       Spring-configuratie
  exception/    eigen fouten + centrale foutafhandeling
```

Regels: geen logica in controllers, nooit entities teruggeven, één klasse per bestand, hoogstens
250 regels per bestand (Checkstyle bewaakt dit).

## Testen

- **Unit tests** (`*UnitTest`): logica zonder Spring of databank; draaien met `mvn test`.
- **Integratietests** (`*IT`): de hele service met een echte databank in een container
  (Testcontainers); draaien met `mvn verify`.

## CI/CD

[`main-flow.yml`](.github/workflows/main-flow.yml) draait bij elke pull request en bij elke push
naar `main`: lint, bouwen, alle tests en een Docker-image per service. Op `main` gaan de images
naar Docker Hub (secrets `DOCKER_USER` en `DOCKER_PASSWORD`).
De images worden voor **amd64 en arm64** gebouwd (buildx), zodat ze zowel op een gewone pc als op
de ARM-server draaien.

## Online (Oracle Cloud Always Free)

De backend staat online op **<https://152-70-59-254.sslip.io>** (probeer
[`/auth/status`](https://152-70-59-254.sslip.io/auth/status)).

De backend draait op een gratis ARM-VM (2 OCPU, 12 GB) met **k3s** (Kubernetes), achter Caddy met
HTTPS. De server werkt zichzelf elke 5 minuten bij (nieuwe images en nieuwe manifesten). Alles
staat in [`deploy/`](deploy/README.md) en [`deploy/k8s/`](deploy/k8s/README.md).

| Wat | Waar |
|-----|------|
| API (gateway, NodePort 30083) | `https://152-70-59-254.sslip.io/...` |
| Grafana (NodePort 30300, met login) | `https://152-70-59-254.sslip.io/grafana/` |
| Prometheus, services, databanken | enkel binnen de cluster (ClusterIP) |

### Hoe monitoring werkt

1. Elke service toont haar meetwaarden op `/actuator/prometheus` (Micrometer): verzoeken met
   responstijd, fouten, JVM-geheugen. De gateway doet dat op een aparte poort 9083, zodat ze
   niet via het internet te zien zijn.
2. De weather-service meet ook elke weerbron: duur en fouten per aanvraag
   (`stepire_weather_source_seconds`) en welke bron het antwoord gaf, ook de reserve
   (`stepire_weather_answers_total`).
3. Prometheus (in de cluster) haalt alles elke 15 seconden op en bewaart het 15 dagen.
4. Grafana toont 9 dashboards: een overzicht, één per service en één voor de weerbronnen.

## Uitbreidingen (extra's van de opdracht)

Allemaal klaar (+75%):

| Extra | Hoe |
|-------|-----|
| 2.2 Kubernetes-manifesten | `deploy/k8s/` (kustomize), draait met k3s op de Oracle-VM |
| 2.2.1 Prometheus | `/actuator/prometheus` op elke service, Prometheus in de cluster |
| 2.2.1.1 Grafana | 9 dashboards, enkel met login |
| 2.2.2 ClusterIP en NodePort | NodePort voor de gateway en Grafana (achter Caddy), ClusterIP voor al de rest |
| 2.3 Eigen auth-service | JWT in plaats van GCP OAuth2 |
| 2.5 Rate limiting | `RequestRateLimiter` met Redis, per speler en per IP-adres, 429 in de vaste foutvorm |

## Meewerken

Zie [CONTRIBUTING.md](CONTRIBUTING.md). Voor AI-agents: [AGENTS.md](AGENTS.md).

## Licentie

[MIT](LICENSE)
