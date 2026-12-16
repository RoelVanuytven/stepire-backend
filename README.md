# Stepire – backend

**Wandel. Verover. Regeer.** Stepire is een strategiespel op de echte kaart: je speelt door te
wandelen. Elke straat waar je door wandelt levert punten op; wie de meeste punten in een straat
heeft, kleurt ze in zijn kleur.

Dit is de backend: Java Spring Boot-microservices achter één Spring Cloud Gateway. De Flutter-app
staat in [stepire-app](https://github.com/RoelVanuytven/stepire-app) en spreekt enkel de gateway
aan.

Groepsproject voor *Advanced Programming Topics & Mobile Development* (Thomas More).

## Schema

```mermaid
flowchart LR
  app[Flutter-app] -->|HTTPS + JWT| gw[api-gateway :8083<br/>token + rate limiting]
  gw -->|/auth, /players| auth[auth-service :8081]
  gw -->|/map| map[map-service :8082]
  gw -->|/walks| walk[walk-service :8084]
  gw -->|/rankings, /notifications, /treasure| score[score-service :8085]
  gw -->|/weather| weather[weather-service :8086]
  gw -->|/groups, /group-walks| group[group-service :8087]
  auth --> mysql[(MySQL)]
  map --> mysql
  score --> mysql
  group --> mysql
  walk --> mongo[(MongoDB)]
  gw & score & weather --> redis[(Redis)]
  walk -. punten .-> score
  walk -. weerbonus .-> weather
  walk -. groepsbonus .-> group
  map -. eenmalig .-> osm[Overpass / OpenStreetMap]
  weather -.-> wx[LibreWXR, OPERA, MET Norway, OpenWeatherMap]
```

Monitoring: Prometheus haalt elke 15 seconden `/actuator/prometheus` op bij elke service; Grafana
toont het in dashboards. Op de server draait alles in k3s (zie *Online* hieronder). Meer uitleg
(wie bezit welke gegevens, interne aanroepen, keuzes): [ARCHITECTURE.md](ARCHITECTURE.md).

## Services

| Service | Poort | Databank | Taak | Status |
|---------|-------|----------|------|--------|
| api-gateway | 8083 | – | Enige ingang, controleert tokens, routes naar de services | draait |
| auth-service | 8081 | MySQL | Accounts, inloggen, tokens (eigen auth), eigen profiel, spelersnaam melden | draait |
| map-service | 8082 | MySQL | Straten en deelgemeenten van heel België (wachtrij per gemeente, thuisgebied Balen, Mol en Geel eerst); lusplanner; gemeente downloaden (offline); straatverhalen en jarige straten (OpenStreetMap, Wikidata, Wikipedia) | draait |
| walk-service | 8084 | MongoDB | Wandelingen en GPS-sporen; eigen wandelingen beheren | draait |
| score-service | 8085 | MySQL + Redis | Punten met puntenopbouw, eigenaar per straat, rankings (Redis), meldingen (ook als push via Firebase), 1%-regel en schild, schatkist, badges, gouden en jarige straten | draait |
| weather-service | 8086 | Redis (cache) | Weerbonus: regen (LibreWXR, reserve OPERA), vrieskou (MET Norway, reserve OpenWeatherMap); radarbeeld voor de kaart | draait |
| group-service | 8087 | MySQL | Groepen (CRUD, zoeken, aansluiten, verlaten), groepswandelingen met code en aanwezigheid, verenigingsranking | draait |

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
| POST | `/players/report` | ja | Een ongepaste spelersnaam melden |
| GET | `/map/municipalities` | ja | Ingeladen gemeenten met hun deelgemeenten en middelpunt |
| GET | `/map/streets?bbox=minLon,minLat,maxLon,maxLat` | ja | Straten in een gebied (hoogstens ±7 x 7 km), met naam en kleur van de eigenaar |
| GET | `/map/municipalities/{municipalityId}/streets` | ja | Alle straten van één gemeente (Download mijn gemeente, offline) |
| GET | `/map/loops?lat=&lon=&km=` of `&minPoints=` | ja | Lusplanner: hoogstens 3 lussen rond een plaats, op lengte (bv. 3,7 km) of op een puntendoel, met verwachte punten |
| GET | `/map/streets/{streetId}/story` | ja | Straatverhaal: naar wie de straat genoemd is (op slot tot je er wandelde) |
| POST | `/map/streets/{streetId}/story-suggestions` | ja | Zelf voorstellen naar wie de straat genoemd is (een beheerder keurt goed) |
| POST | `/walks` | ja | Wandeling doorsturen; geeft punten en veroverde straten |
| GET | `/walks?q=&sort=date\|points` | ja | Eigen wandelingen, zoeken op naam, sorteren |
| GET | `/walks/{walkId}` | ja | Eén eigen wandeling met spoor |
| PUT | `/walks/{walkId}` | ja | Naam en notitie aanpassen |
| DELETE | `/walks/{walkId}` | ja | Wandeling verwijderen (punten blijven) |
| GET | `/rankings/{level}/{areaId}?type=empire\|points&q=` | ja | Ranking van een straat, deelgemeente, gemeente, provincie of land (top 100), met titels |
| GET | `/weather/bonus?lat=&lon=` | ja | Weerbonus van nu (regen of vrieskou: x1,5) |
| GET | `/weather/radar` | ja | Het nieuwste radarbeeld (LibreWXR) als kaarttegels |
| GET | `/notifications` | ja | Jouw meldingen (straat verloren, schild, schatkist …), nieuwste eerst |
| POST | `/notifications/read` | ja | Alle meldingen als gelezen markeren |
| POST | `/notifications/devices` | ja | Deze gsm aanmelden voor pushmeldingen (token van Firebase) |
| DELETE | `/notifications/devices/{token}` | ja | Deze gsm afmelden (bij uitloggen) |
| GET | `/badges` | ja | Jouw 10 badges, behaald of niet, met je vordering |
| GET | `/treasure?lat=&lon=` | ja | Jouw schatkist van vandaag (1 per dag, +50) |
| GET | `/groups?q=&mine=` | ja | Groepen zoeken op naam, of enkel de eigen groepen |
| POST | `/groups` | ja | Groep aanmaken (jij wordt eigenaar en lid) |
| GET | `/groups/{groupId}` | ja | Eén groep met haar leden |
| PUT | `/groups/{groupId}` | ja | Groep aanpassen (enkel de eigenaar) |
| DELETE | `/groups/{groupId}` | ja | Groep verwijderen (enkel de eigenaar) |
| POST | `/groups/{groupId}/join` | ja | Aansluiten bij een groep |
| DELETE | `/groups/{groupId}/members/me` | ja | Een groep verlaten (niet voor de eigenaar) |
| GET | `/groups/rankings?type=month\|empire` | ja | Ranking van de verenigingen (maandscore of kaartstand) |
| POST | `/groups/{groupId}/walks` | ja | Groepswandeling starten: code van 6 tekens + link voor de QR-code |
| POST | `/group-walks/join` | ja | Ik wandel mee: aansluiten met de code |
| GET | `/group-walks/{groupWalkId}` | ja | Een groepswandeling: wie wandelt mee, wie is aanwezig |
| POST | `/group-walks/{groupWalkId}/ping` | ja | Je plaats tijdens een groepswandeling (om de minuut) |
| POST | `/group-walks/{groupWalkId}/end` | ja | Groepswandeling afsluiten (enkel wie ze startte) |

Samen **40 endpoints via de gateway: 19 GET, 13 POST, 3 PUT, 5 DELETE** (opdracht: minstens 3 GET
en 2 POST). Alle paden kunnen 429 geven (rate limiting).

### Hoe inloggen werkt

1. De app stuurt e-mailadres en wachtwoord naar `/auth/login`. De auth-service vergelijkt het
   wachtwoord met de BCrypt-hash en geeft een JWT terug (HS256, 30 dagen geldig).
2. De app stuurt dat token mee bij elk verzoek: `Authorization: Bearer <token>`.
3. De gateway controleert handtekening en vervaldatum. Klopt het niet: 401. Klopt het wel: de
   gateway zet de header `X-Player-Id` (uit het token) en stuurt het verzoek door.
4. De services vertrouwen `X-Player-Id`. Een header die van buiten komt, gooit de gateway weg.
   De services zelf zijn daarom enkel via de gateway bereikbaar.

### Hoe de kaart werkt

1. Bij de start haalt de map-service bij **Overpass** (de zoekdienst van OpenStreetMap) de lijst
   van **alle Belgische gemeenten** op (NIS-code, naam, kader). Daarna laadt een wachtrij ze één
   voor één in, om de 15 s één gemeente: de gemeentegrens, de deelgemeenten en alle wegen met een
   naam. Eerst Balen, Mol en Geel, dan de rest in ringen eromheen; waar iemand speelt, gaat voor.
   Elke vraag begint bij de volgende van de drie servers en elk antwoord wordt gecontroleerd. Een
   mislukte gemeente wacht 10 min, dan 20, 40 … tot 6 uur; de rij gaat intussen verder en gaat na
   een herstart verder waar ze was. Wat ingeladen is, blijft staan.
   - **Grensregel**: een weg hoort enkel bij de gemeente waar zijn midden ligt (5 m speling voor
     wegen óp de grens); de tabel `street_way` (OSM-id als sleutel) laat elke weg maar in één
     gemeente toe.
   - **Kaart nog niet volledig**: `GET /map/streets` geeft de header `X-Map-Complete: false` als er
     in het gebied nog een gemeente wacht. Die gaat dan vooraan; de score-service rekent daar nog
     niet (`MAP_NOT_READY`) en de wandeling blijft PENDING tot de kaart er is.
2. Stukken weg met dezelfde naam binnen één deelgemeente worden **één straat**, met een vaste
   sleutel (`balen-olmen-kerkstraat`), haar lengte en de rechthoek eromheen.
3. De app vraagt de straten op per vak van ongeveer 1 km (`bbox`). De map-service zoekt met een
   gewone vergelijking op de rechthoeken; er zijn geen speciale geo-functies nodig. Dat gebeurt in
   twee stappen: eerst enkel de sleutels via de index `idx_street_bounds` (`FORCE INDEX`), dan de
   straten zelf. Met heel België (±175.000 straten) koos MySQL anders een volledige scan: 1,4 tot
   4,5 s per vak in plaats van ±0,3 s (gemeten met `deploy/map-speed.py`, 16 december).
4. `ownerName` en `ownerColor` vraagt de map-service bij de score-service (wacht hoogstens 2 s;
   anders komen de straten zonder kleur).
5. **ETag** (sinds 0.18.0, `EtagConfig`): `/map/streets`, `/map/municipalities` en
   `/map/municipalities/{id}/streets` krijgen een `ETag` (vingerafdruk van het antwoord). De app
   bewaart elk vak op de gsm en vraagt het opnieuw met `If-None-Match`; is er niets veranderd, dan
   antwoordt de service `304` zonder inhoud. Met traag internet scheelt dat het meeste.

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
   vrieskou tijdens de wandeling x1,5 (zie de weerbonus); samen wandelen x1,2 tot x1,5 (zie
   groepswandelingen).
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

1. Er zijn rankings per **straat**, **deelgemeente**, **gemeente**, **provincie** en **land**, elk op **rijk** (meter
   straat in jouw kleur) en op **punten**. De nummer 1 op rijk krijgt de titel: *Eigenaar*
   (straat), *Baron* (deelgemeente), *Burgemeester* (gemeente), *Gouverneur* (provincie),
   *Koning* (land).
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

### Meldingen, 1%-regel, schild en schatkist

1. **Puntenopbouw**: elke wandeling geeft per straat `breakdown` terug (basis, volledig +25%,
   ontdekken x2, weer x1,5, groep, schatkist) en `coveragePercent` (hoeveel van de straat je
   wandelde).
2. **Meldingen** (score-service, tabel `game_event`): straat verloren, straten vervallen, schild
   verdiend of gebruikt, schatkist gevonden. De tekst komt klaar om te tonen
   (`GET /notifications`). Pushmeldingen via Firebase zijn niet gebouwd (vraagt een
   Firebase-project).
3. **1%-regel en schild**: elke nacht om 03:05 kijkt `DailyRulesJob` naar gisteren. Vanaf 500 m
   in de straten is een dag actief. Wie niet actief was, verliest 1% van de punten in elke straat
   (minstens 1), tenzij hij een schild heeft. 7 actieve dagen op rij = een schild voor één
   inactieve dag. De stand staat in `/players/me` (`shield`).
4. **Schatkist**: één per speler per dag, in een straat binnen 1 km waar je nog niet was. Wie
   ze doorwandelt, krijgt +50 (`breakdown.treasurePoints`).

### Groepswandelingen en verenigingen

1. Een lid start een groepswandeling (`POST /groups/{id}/walks`) en krijgt een **code van 6
   tekens** en een link (`stepire://groepswandeling/<code>`) voor de QR-code. Anderen sluiten aan
   met *Ik wandel mee* (`POST /group-walks/join`) en worden zo ook lid van de groep.
2. Tijdens de wandeling stuurt de app om de minuut de plaats door (`ping`). **Aanwezig** = minstens
   15 minuten binnen 40 m van een andere deelnemer.
3. Bij het bewaren vraagt de walk-service de **groepsbonus**: x1,2 (2 aanwezigen), x1,35 (3),
   x1,5 (4 of meer). De score-service rekent die na de weerbonus. Een groepswandeling loopt na
   6 uur vanzelf af.
4. **Verenigingsranking** (`GET /groups/rankings`): *maand* = gemiddelde punten per deelnemer
   deze maand; *kaartstand* = de straten van alle leden samen.

### Hoe de lusplanner werkt

`GET /map/loops?lat&lon&km` of `GET /map/loops?lat&lon&minPoints` (map-service, eigen algoritme,
geen externe routedienst):

1. Het stratennet uit onze eigen databank wordt een graaf (`StreetGraph`).
2. In 8 richtingen zoekt de planner een driehoek terug naar het vertrekpunt, telkens met
   Dijkstra. Een weg die al gebruikt is, weegt 5 keer zwaarder, zodat de lus niet langs dezelfde
   weg terugkeert.
3. Elke lus krijgt een verwachte score met de gewone spelregels (nieuwe straten x2; daarvoor
   vraagt de map-service aan de score-service welke straten je al kent). De beste 3 gaan terug.
4. Op punten (`minPoints`, sinds 0.15.0) probeert `LoopSelector` 5 lengtes, van "op zijn best"
   (10 m = 2,5 punten) tot "op zijn slechtst" (10 m = 1 punt, +30% marge), binnen 0,5–15 km. De
   kortste lussen die het doel halen gaan terug; haalt geen enkele het, dan die met de meeste
   punten.
5. Sinds contract 0.16.0 krijgt elke lus `instructions` (`TurnInstructions`): START, een afslag bij
   elke nieuwe straat en bij elk kruispunt waar je niet rechtdoor gaat, en FINISH, telkens met
   `atMeters` en het punt. De hoek wordt gemeten over ±20 m voor en na het punt (kleine knikjes in
   de kaart tellen niet); twee afslagen binnen 15 m worden één. De app leest ze voor tijdens het
   wandelen, zodat je gsm in je zak kan blijven.

### Could-items

- **Badges** (score-service, tabel `player_stats`): 10 badges (Ontdekker, Veroveraar, Straatkenner,
  Trouw, Regenridder, IJsbeer, Ploegspeler, Schatzoeker, Goudzoeker, Geschiedschrijver) met je
  vordering.
- **Gouden straat**: elke dag is ongeveer 1 op 150 straten goud en telt x3. Welke straten, volgt
  uit een vaste rekensom op `streetId` en de datum, in de map- én de score-service, zodat beide
  hetzelfde zien zonder iets uit te wisselen (instelling `golden-every`).
- **Provincie en land**: rankings op niveau `province` (titel Gouverneur) en `country/be`
  (Koning).
- **Radar** (`GET /weather/radar`): het nieuwste beeld van LibreWXR als tegeladres voor de kaart.
- **Meldknop** (`POST /players/report`, tabel `player_report`): een ongepaste spelersnaam melden.
- **Pushmeldingen** (score-service, sinds 0.14.0): de app meldt het token van Firebase Cloud
  Messaging aan (tabel `push_device`). `PushJob` stuurt om de 30 seconden de nieuwe meldingen
  als push (kolom `game_event.pushed_at`, een "outbox"), niet tussen 22:00 en 08:00 en niet
  ouder dan 24 uur. Firebase-aanmelding met een eigen ondertekende JWT (RS256) van het
  serviceaccount, zonder extra bibliotheek. Het sleutelbestand staat enkel op de server
  (Secret `firebase-credentials`, `deploy/k8s/firebase-secret.sh`); zonder sleutel staat push uit
  en blijven de meldingen in de app.
- **Straatverhalen en jarige straten** (map-service, sinds 0.13.0): elke dag leest de map-service
  uit OpenStreetMap naar wie of wat een straat genoemd is (`name:etymology:wikidata`, of enkel de
  tekst `name:etymology`), zoekt die naamgever op bij Wikidata (geboorte- en sterfdag, feestdag van
  een heilige, datum van een gebeurtenis) en neemt de inleiding van Wikipedia over (tabellen
  `street_story`, `story_date`). Het verhaal is te lezen zodra je de straat gewandeld hebt. Op de
  verjaardag telt de straat x3, bij een rond jubileum (100, 150, 200 … jaar) x5; goud en jarig
  tellen niet samen. Wie in de gemeente punten heeft, krijgt de dag voor een jubileum een melding.
  Heeft een straat geen verhaal, dan opent de app MapComplete (thema etymologie) om OpenStreetMap
  aan te vullen, of stel je het zelf voor (tabel `story_suggestion`); een beheerder keurt goed met
  `deploy/story-suggestions.py`, waarna je de badge Geschiedschrijver krijgt. De app schrijft zelf
  nooit naar OpenStreetMap.

### Offline

`GET /map/municipalities/{id}/streets` geeft in één keer alle straten van een gemeente met hun
eigenaar. De app bewaart die op de gsm (*Download mijn gemeente*), zodat kaart en opnemen ook
zonder netwerk werken. Een wandeling zonder netwerk wacht in de app en gaat later gewoon via
`POST /walks`.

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
| `MAP_CATALOG_ENABLED` | map-service | true | De lijst van alle Belgische gemeenten ophalen en ze één voor één inladen (false = enkel Balen, Mol en Geel) |
| `WALK_COMPACT_ENABLED` | walk-service | true | Oudere gescoorde wandelingen inkorten (elke 6 uur); nieuwe worden altijd meteen na het scoren ingekort |
| `OVERPASS_SERVERS` | map-service | 3 publieke servers | Overpass-servers, gescheiden door komma's; elke vraag begint bij de volgende |
| `REDIS_HOST`, `REDIS_PORT` | api-gateway, score-, weather-service | localhost, 6379 | Redis (snelheidsgrenzen, rankings, weercache) |
| `WEATHER_SERVICE_BASEURL` | api-gateway, walk-service | localhost:8086 | Adres van de weather-service |
| `GROUP_SERVICE_BASEURL` | api-gateway, auth-, walk-service | localhost:8087 | Adres van de group-service |
| `OPENWEATHERMAP_API_KEY` | weather-service | leeg | Optionele gratis sleutel voor de reserve-temperatuurbron |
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
| End-to-end test (na `make up`) | `make e2e` |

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

- **Unit tests** (`*UnitTest`): logica zonder Spring of databank; draaien met `make test`.
- **Integratietests** (`*IT`): de hele service met een echte databank in een container
  (Testcontainers); draaien met `make verify`.
- **End-to-end**: de hele stack via de gateway (twee spelers, wandeling, groep, groepswandeling,
  rate limiting): [`e2e/`](e2e/README.md), `make e2e`, en in de CI.
- **Testdekking**: JaCoCo; na `make verify` staat per service een rapport in
  `target/site/jacoco/index.html`.
- **Online**: de rooktest [`deploy/smoke-test.py`](deploy/smoke-test.py) op de server (zie
  [`deploy/README.md`](deploy/README.md)).

## CI/CD

[`main-flow.yml`](.github/workflows/main-flow.yml) draait bij elke pull request en bij elke push
naar `main`: lint, bouwen, alle tests en een Docker-image per service. Op `main` gaan de images
naar Docker Hub (secrets `DOCKER_USER` en `DOCKER_PASSWORD`).
De images worden voor **amd64 en arm64** gebouwd (buildx), zodat ze zowel op een gewone pc als op
de ARM-server draaien.

| Job | Wat |
|-----|-----|
| Lint, build and test all services | Checkstyle, Spotless, contract (redocly), unit- en integratietests, JaCoCo |
| End-to-end (Docker Compose) | hele stack starten en [`e2e/e2e_test.py`](e2e/e2e_test.py) draaien |
| Kubernetes manifests | kustomize, kubeconform, promtool, dashboards, `bash -n` op de scripts |
| Container per service | image per service (amd64 + arm64), op `main` naar Docker Hub |
| Security ([`security.yml`](.github/workflows/security.yml)) | gitleaks (geheimen) en Trivy (kwetsbare bibliotheken), ook elke maandag |

Dependabot houdt Maven, GitHub Actions en Docker-images bij (één pull request per week per soort).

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
| Testversie van de app (Android) | [stepire-test.apk](https://github.com/RoelVanuytven/stepire-app/releases/download/test-apk/stepire-test.apk), praat met deze server |

- **Grafana**: log in met gebruiker `admin` (wachtwoord enkel bij het team), start op het
  dashboard *Stepire – Overzicht*.
- **Rooktest** (alles online testen zonder account): zie [`deploy/README.md`](deploy/README.md).
- **Demodata** voor een demo (nep-spelers, wandelingen, groepen):
  `sudo python3 deploy/demo-data.py --email <account> --street <straat>` op de server;
  `--remove` ruimt alles weer op.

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

Eigen inbreng (2.6): 7 services in plaats van 3; MongoDB én MySQL én Redis; weerbonus met vier
open bronnen; lusplanner met een eigen algoritme; groepswandelingen met aanwezigheidscontrole;
end-to-end test en beveiligingsscans in de CI; JaCoCo; volledig gratis online (Oracle Always
Free, sslip.io, Let's Encrypt).

## AI-gebruik

Hoe we agentic AI (Claude) gebruikt hebben, met werkwijze, voorbeelden, controles en grenzen:
[`docs/Stepire-AI-gebruik.docx`](docs/Stepire-AI-gebruik.docx). AI-agents vinden hun afspraken in
[AGENTS.md](AGENTS.md); de agent readiness van deze repo is gemeten met
`npx @kodus/agent-readiness . --no-web`.

## Meewerken

Zie [CONTRIBUTING.md](CONTRIBUTING.md). Voor AI-agents: [AGENTS.md](AGENTS.md).

## Licentie

[MIT](LICENSE)
