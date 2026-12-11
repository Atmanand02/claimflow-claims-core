# ClaimFlow Claims Core

Motor claims management system scaffold for ClaimFlow Phase 1.

## Team repository

Repository: https://github.com/Atmanand02/claimflow-claims-core

Clone the repository:

```powershell
git clone https://github.com/Atmanand02/claimflow-claims-core.git
cd claimflow-claims-core
```

For every teammate to clone the repository, the repository owner must add each teammate's GitHub account under **Settings → Collaborators and teams** (or grant access through the relevant GitHub team). This permission is managed on GitHub and cannot be set by project code.

## Start local services

Prerequisite: Docker Desktop with Docker Compose.

Start PostgreSQL, Redis, and RabbitMQ:

```powershell
docker compose up -d
```

Check that all services are running and healthy:

```powershell
docker compose ps
```

Stop the services:

```powershell
docker compose down
```

PostgreSQL is exposed on port `5432`, Redis on `6379`, RabbitMQ on `5672`, and the RabbitMQ management UI on `15672`.

## Project status

This repository currently contains the initial backend and frontend structure. The feature package folders, frontend files, and GitHub Actions workflow are placeholders and still need implementation before the application and CI workflow can run.
