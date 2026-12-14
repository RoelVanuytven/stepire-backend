.PHONY: setup build test verify lint format up down

setup: ## Eerste keer: .env aanmaken en alles bouwen
	./scripts/setup.sh

build: ## Jar per service bouwen (zonder tests)
	./mvnw -q -B -DskipTests package

test: ## Unit tests (JUnit 5, geen Docker nodig)
	./mvnw -B test

verify: ## Unit- en integratietests (Docker nodig voor Testcontainers)
	./mvnw -B verify

lint: ## Opmaak en regels controleren (Checkstyle + Spotless)
	./mvnw -q -B checkstyle:check spotless:check

format: ## Code automatisch opmaken
	./mvnw -q -B spotless:apply

up: build ## Alles starten met Docker Compose
	docker compose up -d --build

down: ## Alles stoppen
	docker compose down
