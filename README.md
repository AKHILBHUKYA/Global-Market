# Global Commerce Platform

This repository currently implements a local commerce vertical slice: identity, product catalog, buyer cart/checkout/order history/wishlist APIs, and a React/TypeScript buyer storefront. It does not yet implement the broader AI marketing, seller, enterprise, admin, payment, or campaign platform in the original prompt. See [Known Limitations](KNOWN_LIMITATIONS.md) and [Task Tracker](TASK_TRACKER.md) for verified scope.

## Run locally

Requirements: Docker Desktop, Java 17+, Maven, Node.js/npm. Install web dependencies once:

```powershell
cd web
npm install
cd ..
```

Start from the repository root:

```powershell
.\start-local.ps1
```

Open the storefront and health URLs printed by the script. PostgreSQL defaults to port 5433 and Redis to 6379. Override with `POSTGRES_PORT`, `REDIS_PORT`, and `VITE_PORT` if needed. Local credentials and JWT secret are development-only.

Stop the Java services and storefront with:

```powershell
.\stop-local.ps1
```

The database containers remain up and retain local data. Run `docker compose down` from the repository root to stop them.

## Verify

```powershell
mvn -B test
npm run build --prefix web
```

These checks cover the existing unit/controller tests and production frontend build; they do not replace the pending database integration tests and critical end-to-end journeys listed in the tracker.
