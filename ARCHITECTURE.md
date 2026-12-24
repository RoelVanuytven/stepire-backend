# Architectuur van stepire-backend

Kort overzicht voor wie (mens of AI-agent) iets wil aanpassen. Details per onderwerp staan in de
[README](README.md), het contract in [`openapi.yaml`](openapi.yaml) en de serverkant in
[`deploy/`](deploy/README.md).

## Componenten

```mermaid
flowchart LR
  app[Flutter-app] -->|HTTPS + JWT| caddy[Caddy op de VM]
  caddy -->|NodePort 30083| gw[api-gateway :8083]
  caddy -->|NodePort 30300| graf[Grafana]
  gw --> auth[auth-service :8081]
  gw --> map[map-service :8082]
  gw --> walk[walk-service :8084]
  gw --> score[score-service :8085]
  gw --> weather[weather-service :8086]
  gw --> group[group-service :8087]
  gw -. rate limiting .-> redis[(Redis)]
  auth --> mysql[(MySQL)]
  map --> mysql
  score --> mysql
  group --> mysql
  walk --> mongo[(MongoDB)]
  score --> redis
  weather --> redis
  map -. heel België via een wachtrij + etymologie per gemeente .-> overpass[Overpass / OpenStreetMap]
  map -. straatverhalen .-> wiki[Wikidata, Wikipedia]
  weather -.-> bronnen[LibreWXR, OPERA, MET Norway, OpenWeatherMap]
  score -. push .-> fcm[Firebase Cloud Messaging]
  prom[Prometheus] -. elke 15 s .-> gw & auth & map & walk & score & weather & group
  graf --> prom
```

## Wie bezit welke gegevens

Elke service heeft haar eigen databank of collectie en praat nooit rechtstreeks met die van een
andere service. Koppelen gebeurt met vaste sleutels (`playerId`, `streetId`, `groupId`), nooit
met databank-id's.

| Service | Opslag | Bezit |
|---------|--------|-------|
| auth-service | MySQL `stepire_auth` | spelers (naam, e-mail, BCrypt-hash, kleur), meldingen van spelersnamen |
| map-service | MySQL `stepire_map` | alle Belgische gemeenten (met de stand van de wachtrij), deelgemeenten, straten (uit Overpass), `street_way` (welke OSM-weg bij welke gemeente), straatverhalen en hun dagen (Wikidata/Wikipedia), voorstellen |
| walk-service | MongoDB `stepire_walks` | wandelingen: ruwe GPS-punten tot het scoren, daarna enkel het ingekorte spoor (Douglas-Peucker, 3 m; 2dsphere) |
| score-service | MySQL `stepire_score` + Redis | punten per straat, eigenaars, dagstand, schild, meldingen, schatkist, badges; rankings in Redis |
| weather-service | Redis (cache) | niets blijvends; antwoorden van de weerbronnen even bewaard |
| group-service | MySQL `stepire_group` | groepen, leden, groepswandelingen, aanwezigheid |

## Hoe een verzoek loopt

1. De app stuurt elk verzoek naar de gateway, met `Authorization: Bearer <JWT>` (behalve
   `/auth/**`).
2. De gateway controleert het token (HS256, `JWT_SECRET`), telt het verzoek in Redis (rate
   limiting), gooit een meegestuurde `X-Player-Id` weg en zet de echte, en herschrijft het pad
   (`/walks/x` → `/api/walks/x`).
3. De service doet het werk in drie lagen: `controller` (enkel HTTP) → `service` (logica) →
   `repository` (data). DTO's en mappers zorgen dat entities nooit naar buiten gaan; fouten gaan
   via `StepireException` naar de `GlobalExceptionHandler` in één vaste vorm.

## Interne aanroepen

Services roepen elkaar aan met `RestClient` op `/api/internal/**`. Die paden hebben geen route op
de gateway en zijn dus van buiten onbereikbaar. Een service die niet antwoordt, breekt nooit de
hoofdtaak: een wandeling wordt dan `PENDING` (later opnieuw), een profiel toont 0, een kaart
komt zonder kleuren.

| Van → naar | Waarvoor |
|------------|----------|
| walk → score | punten van een wandeling |
| walk → weather | weerbonus (regen of vrieskou) |
| walk → group | groepsbonus van een groepswandeling |
| score → map | straten in een gebied |
| score → auth | namen en kleuren voor rankings en meldingen |
| map → score | eigenaars van straten, gekende straten (lusplanner) |
| auth → score, walk, group | totalen in het profiel; alles wissen bij account verwijderen |
| group → auth, score | namen van leden; maandscores voor de verenigingsranking |

## Uitrol

| Waar | Hoe |
|------|-----|
| Lokaal | `docker-compose.yml` (images uit de jars, één MySQL met een databank per service) |
| Server | k3s op een Oracle Cloud Always Free-VM (ARM, 2 OCPU / 12 GB), manifesten in `deploy/k8s/` (kustomize). NodePort voor de gateway en Grafana, ClusterIP voor al de rest |
| Updates | GitHub Actions bouwt per service een image (amd64 + arm64) naar Docker Hub; `deploy/update.sh` op de server haalt elke 5 minuten nieuwe images en manifesten op |

## Belangrijke keuzes

| Keuze | Waarom |
|-------|--------|
| Eigen auth-service met JWT | extra 2.3 van de opdracht; geen externe dienst nodig |
| Tokencontrole enkel op de gateway | één plek; services vertrouwen `X-Player-Id` |
| MySQL voor relaties, MongoDB voor GPS-sporen | sporen zijn grote documenten met veel punten |
| Redis voor rankings, cache en rate limiting | gesorteerde sets en tellers zonder extra databank |
| Contract eerst (`openapi.yaml`) | app en backend bouwen tegen hetzelfde contract (mock-server) |
| Gratis hosting (Oracle Always Free + sslip.io) | schoolproject, mag niets kosten |
| Heel België vooraf inladen, gemeente per gemeente | niemand valt op een lege kaart; de gratis Overpass-servers krijgen één vraag tegelijk (0.17.0) |
| Ruwe GPS-punten enkel tot het scoren | het resultaat staat in de wandeling; het ingekorte spoor volstaat voor de kaart (±110 kB → ±3 kB per uur) |
| ETag op straten en gemeenten (0.18.0) | de app bewaart elk vak op de gsm en vraagt enkel of er iets veranderd is: 304 zonder inhoud, ook met traag internet snel |
| Privacyzone telt mee (0.19.0) | de app stuurt ook de GPS-punten rond je huis door, gemerkt met `hidden`: ze tellen voor afstand en punten, maar komen nooit in het bewaarde spoor (`TrackBuilder`, `WalkCompactor`) en verdwijnen met de ruwe punten na het scoren |
| Geen dubbele wandeling (0.20.0) | krijgt de app het antwoord op `POST /walks` niet meer (traag net), dan stuurt ze de wandeling later opnieuw; de walk-service herkent ze aan speler + `startedAt` en geeft de al bewaarde wandeling terug, zodat ze niet twee keer in de lijst staat of twee keer scoort |
| Straten zoeken via de index, in twee stappen | met heel België koos MySQL zelf een volledige scan; `FORCE INDEX` op enkel de sleutels: kaartscherm 8,4 s → 0,8 s |

## Tests

| Soort | Waar | Draait |
|-------|------|--------|
| Unit tests (`*UnitTest`) | elke service, logica zonder Spring | `make test` |
| Integratietests (`*IT`, Testcontainers) | elke service met echte MySQL/MongoDB/Redis | `make verify` (CI) |
| End-to-end | [`e2e/e2e_test.py`](e2e/README.md), hele stack via de gateway | job *End-to-end* in de CI |
| Rooktest online | [`deploy/smoke-test.py`](deploy/smoke-test.py) op de server | met de hand |
| Kaartsnelheid online | [`deploy/map-speed.py`](deploy/map-speed.py) op de server | met de hand |
| Testdekking | JaCoCo, `target/site/jacoco/` per service | `make verify` |
