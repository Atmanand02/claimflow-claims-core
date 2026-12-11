# ClaimFlow Claims Core — Project Notes

## Project

This repository is the Month 1 ClaimFlow Phase 1: Claims Core project for the simulated client Sahyadri General Insurance Company Limited.

The requested stack is Java 21, Spring Boot 3, Spring Security, Spring Data JPA, PostgreSQL with Flyway, Redis, RabbitMQ, React 18 with TypeScript and Vite, JUnit 5 with Testcontainers, Docker, GitHub Actions, and Render.

## Work completed

- Added backend feature package folders for `invoice`, `customer`, `tax`, `numbering`, and `auth`.
- Added `controller`, `service`, `service/impl`, `repository`, and `entity` folders under each feature. These are empty placeholders.
- Kept the existing Spring Boot application, security configuration, health controller, application configuration, migration file, and JUnit context test.
- Added Lombok as an optional Maven dependency. Spring Boot already supplies SLF4J; Lombok enables `@Slf4j` in future classes.
- Updated the health endpoint to log a health-check request and return `{"status":"UP"}`.
- Added empty React/TypeScript/Vite placeholder files under `frontend/`.
- Added an empty `.github/workflows/ci.yml` placeholder.
- Updated `.gitignore` to exclude the local `.env` file and `.idea/` settings.
- Left the Postman collection in the repository; Postman is optional for the stated requirements.

## Git

- Branch: `added-empty-package`
- Commit: `b35be63` — `chore: add empty project packages`
- The branch was pushed to `origin` and tracks `origin/added-empty-package`.
- Pull request link: [Open a pull request](https://github.com/Atmanand02/claimflow-claims-core/pull/new/added-empty-package)

For future changes on the branch:

```powershell
git add .
git commit -m "describe your change"
git push
```

## Docker

`docker-compose.yml` defines PostgreSQL, Redis, and RabbitMQ.

Start PostgreSQL and Redis:

```powershell
docker compose up -d postgres redis
```

Start all services, including RabbitMQ:

```powershell
docker compose up -d
```

Check service status and stop services:

```powershell
docker compose ps
docker compose down
```

## Current limitations / next work

- `frontend/` files and `.github/workflows/ci.yml` are empty placeholders, so the frontend and CI workflow are not runnable yet.
- The feature package directories contain no domain implementations.
- `V1__init.sql` currently contains only a placeholder comment.
- The existing JUnit test is a Spring context-load test; it does not start PostgreSQL with Testcontainers, though Testcontainers dependencies are configured.
- A Maven wrapper is not present. `README.md` still needs setup and run instructions.
- No tests were run as part of creating this structure.

Do not share or commit `.env`; it is intended for local settings and is ignored by Git.
