# Meewerken aan stepire-backend

## Werkwijze

1. Maak per taak een branch vanaf `main`: `feature/<korte-naam>` of `fix/<korte-naam>`.
2. Werk in kleine commits met een duidelijke boodschap (wat en waarom).
3. Controleer lokaal voor je pusht: `make format`, `make lint`, `make test`.
4. Open een pull request naar `main`. De CI moet groen zijn voor je merget.

## Branch protection

`main` is een beschermde branch (protected branch) volgens deze afspraak; een regel in de
GitHub-instellingen is (nog) niet nodig. Er wordt nooit rechtstreeks op `main` gepusht: elke
wijziging komt via een pull request en wordt pas gemerged als alle checks groen zijn:

| Check | Workflow |
|-------|----------|
| Lint, build and test all services (unit + integratie) | `main-flow.yml` |
| End-to-end (Docker Compose) | `main-flow.yml` |
| Kubernetes manifests | `main-flow.yml` |
| Container per service (amd64 + arm64) | `main-flow.yml` |
| Secrets scan (gitleaks), Dependency scan (Trivy) | `security.yml` |

Een review is niet verplicht (team van twee); wie merget, kijkt de checks na. Met
squash-merge blijft de geschiedenis op `main` één commit per pull request.

## Code-afspraken

- Lagen: controller (enkel HTTP) → service (alle logica) → repository (enkel data).
- Entities gaan nooit naar buiten: gebruik `...Request`- en `...Response`-DTO's en een mapper.
- Eén klasse per bestand, hoogstens 250 regels; wordt het groter, splits het dan.
- Elke klasse krijgt een korte Javadoc: wat doet ze en waarom bestaat ze.
- Opmaak: google-java-format via Spotless (`make format`).
- Geen geheimen in de code of in Git; instellingen via omgevingsvariabelen (zie `.env.example`).

## Tests

- Logica (punten, eigenaar, GPS aan straat koppelen) krijgt unit tests: `*UnitTest`, opbouw
  Arrange / Act / Assert.
- Elke service krijgt integratietests met Testcontainers: `*IT`.
- De hele stack samen: end-to-end test in [`e2e/`](e2e/README.md) (`make e2e`).
- Testdekking: JaCoCo, rapport per service in `target/site/jacoco/index.html` na `make verify`.

## Nieuwe service toevoegen

1. Genereer het project op start.spring.io (Maven, Java 21, zelfde Spring Boot-versie).
2. Maak de acht mappen aan zoals in `auth-service`.
3. Zet de hoofd-`pom.xml` als parent en voeg de service toe aan `<modules>`.
4. Voeg de service toe aan `docker-compose.yml`, de matrix in
   `.github/workflows/main-flow.yml`, de routes van de gateway en de tabel in de README.
