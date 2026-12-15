.PHONY: setup build test verify lint format up down e2e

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

e2e: ## End-to-end test tegen de draaiende stack (eerst `make up`)
	python3 e2e/e2e_test.py http://localhost:8083

down: ## Alles stoppen
	docker compose down
