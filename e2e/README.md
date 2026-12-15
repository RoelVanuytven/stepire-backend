# End-to-end test

`e2e_test.py` test de **hele backend samen**, enkel via de API-gateway, zoals de app ze gebruikt:
7 services, MySQL, MongoDB en Redis uit `docker-compose.yml`.

| Stap | Wat wordt getest |
|------|------------------|
| 1 | Twee nieuwe spelers registreren en inloggen (auth-service, JWT) |
| 2 | Profiel met en zonder token (401 in de vaste foutvorm), kleur aanpassen, gemeenten |
| 3 | Wandeling bewaren, zoeken, aanpassen, met spoor opvragen, verwijderen (walk → score → weather) |
| 4 | Ranking (ook een ongeldige: 400), meldingen, weerbonus van nu |
| 5 | Groep aanmaken, zoeken, aanpassen (403 voor een ander), aansluiten, groepswandeling met code, verenigingsranking, verlaten, verwijderen |
| 6 | Beide accounts wissen; daarna is het profiel weg |
| 7 | Rate limiting: snel na elkaar `/auth/status` geeft 429 `TOO_MANY_REQUESTS` |

## Lokaal draaien

```bash
make build
MAP_LOAD_ON_STARTUP=false docker compose up -d --build   # zonder Overpass: start sneller
make e2e                                                  # = python3 e2e/e2e_test.py
docker compose down -v
```

Exitcode 0 = `GESLAAGD`. De test maakt zelf wegwerpaccounts aan en ruimt ze op; er is geen
wachtwoord van iemand nodig.

## In de CI

De job **End-to-end (Docker Compose)** in [`main-flow.yml`](../.github/workflows/main-flow.yml)
bouwt de images uit de jars van de job *build-test*, start de stack met een willekeurig
`JWT_SECRET` en databankwachtwoord, draait deze test en toont bij een fout de logs.

## En online?

Op de server draait de rooktest [`deploy/smoke-test.py`](../deploy/smoke-test.py): die werkt zonder
account (via `X-Player-Id` binnen de cluster) en test ook het scoren op echte straten, Prometheus
en Grafana. Zie [`deploy/README.md`](../deploy/README.md).
