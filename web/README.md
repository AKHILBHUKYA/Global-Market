# Web application

React 18, TypeScript, and Vite buyer storefront for the current identity, catalog, cart, order, and wishlist APIs.

## Run locally

1. Install Docker Desktop, Java 17+, Maven, and Node.js/npm. From this `web/` directory run `npm install` once.
2. From the repository root run `powershell -ExecutionPolicy Bypass -File .\start-local.ps1`. It starts PostgreSQL 16 and Redis 7, packages and starts the three Spring services, waits for health checks, and launches Vite. Open the storefront URL printed by the script; service health URLs are printed too. Defaults are PostgreSQL `localhost:5433` and Redis `localhost:6379`.
3. Stop the Java services and storefront with `powershell -ExecutionPolicy Bypass -File .\stop-local.ps1`. PostgreSQL and Redis remain running so local data is retained; stop the containers with `docker compose down` from the repository root when finished.
4. To create a production build run `npm run build`; serve the generated `dist/` directory with a static web server.

The local database credentials and JWT secret in the startup script are development-only. Configure production secrets and database settings before deployment. Set `POSTGRES_PORT`, `REDIS_PORT`, and `VITE_PORT` to override local defaults.

The Vite development server proxies API paths to the local service ports. The UI provides registration/login, product search, category and price filters, sorting, pagination, persistent cart, checkout, wishlist, and buyer order history with unpaid cancellation. Payment processing, seller tools, and marketing/admin dashboards are not part of this initial storefront.

