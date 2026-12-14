# AGENTS.md – context voor AI-agents

Stepire-backend: Spring Boot 4.2 (Java 21, Maven) microservices achter Spring Cloud Gateway.
De hoofd-`pom.xml` bevat de gedeelde instellingen; elke module is één service.

## Commando's

- Bouwen: `make build` · Unit tests: `make test` · Alles incl. integratietests: `make verify`
- Lint: `make lint` · Opmaken: `make format`
- Eén service: `./mvnw -B -pl <service> verify`

## Regels

- Lagen strikt: `controller` → `service` → `repository`; daarnaast `model`, `dto`, `mapper`,
  `config`, `exception`. Geen logica in controllers; nooit entities teruggeven.
- Eén klasse per bestand, max. 250 regels, Javadoc op elke klasse (Checkstyle faalt anders).
- Draai `make format` voor elke commit; CI controleert Spotless en Checkstyle.
- Het contract in `openapi.yaml` is leidend: pas het eerst aan, dan de code.
- Publieke paden lopen via de gateway (`/auth/**`); services gebruiken intern `/api/<naam>/**`.
- Weerbronnen: LibreWXR, MET Norway, OpenWeatherMap (reserve), EUMETNET OPERA (reserve).
  Nooit Open-Meteo, Buienradar of KMI.
- Geen geheimen in Git. Branch + pull request per taak.
