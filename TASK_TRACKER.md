# Task Tracker

Updated: 2026-12-09
Estimated project completion: 35% (scope-based estimate against the broad global commerce prompt; not a promise that every prompt feature exists).

## Implemented and verified
- [x] Added a recruiter-facing Global Market overview near the top of the storefront explaining the four-step brand/startup and influencer collaboration journey, with a working section link.
- [x] Added optional HTTPS product image URLs to the catalog API and storefront rendering, plus additive Flyway migration and repeatable demo seed files (8 sample products, 4 categories). Build and live migration/seed verification are in progress.
- [x] Buyer storefront supports order history with unpaid cancellation, category filtering, safe catalog sort options, and page navigation. `npm run build --prefix web` passed.
- [x] Audited the original 49-file scaffold and created the recovery archive.
- [x] Identity service: persistent registration/login, BCrypt, signed JWT validation, authenticated current-user profile API (GET /api/v1/auth/me), UUID-aligned persistence, Flyway migrations, and anonymization password invalidation. Registration now returns conflict when concurrent signups collide with the authoritative case-insensitive unique email index, and email length is validated against the database column.
- [x] Catalog service: paginated public ACTIVE product search across name/description/SKU with optional category and minimum/maximum price filtering, bounded pagination, and safe name/price/date sorting, authenticated product/category CRUD, duplicate SKU checks, category cycle prevention, and DTOs that omit private cost/raw attributes. Public direct lookup also returns 404 for non-active products; update/delete continue to find inactive products for existing management behavior.
- [x] Catalog persistence alignment: UUID entity IDs, category membership primary key, JSONB mapping, and additive timestamp/column migrations.
- [x] Order service added: JWT-protected buyer checkout, database-derived prices, transactional stock decrement, order/item persistence, idempotency key, and buyer-owned order reads, safe cancellation of unpaid created orders with transactional stock restoration, and persistent buyer cart read/update/remove/checkout APIs. Checkout retries serialize by buyer, normalize keys, and acquire product locks in stable order; order listing closes the ID query before loading details.
- [x] Separate Flyway history tables configured for catalog and order to avoid version collisions with identity.
- [x] Root Maven aggregator builds and tests identity, catalog, and order with one `mvn -B package` command; the full reactor succeeded twice using the available dependency cache. Catalog/order include Actuator health endpoints, and the order health endpoint is public.
- [x] Tests passed: identity 5/5, catalog 9/9, order 7/7. Catalog tests cover active-only browsing and reject public status requests for inactive listings. The focused tests pass across all modules (21 total); frontend TypeScript production build also passes.

- [x] Identity current-user profile endpoint returns only public account fields for the authenticated JWT subject; identity tests pass (5 tests).

- [x] Catalog discovery accepts optional minPrice/maxPrice filters; negative bounds and inverted ranges return HTTP 400. Full reactor build/test passed after this change (15 total tests).

- [x] Product category assignment API (PUT /api/v1/catalog/products/{id}/categories) validates referenced categories and transactionally replaces associations. Catalog tests pass (9 tests).

- [x] Buyer wishlist persistence and API: authenticated list/add/remove endpoints, active-product validation, duplicate-safe inserts, and Flyway schema migration. Wishlist controller tests pass (3); order tests pass (6).

- [x] React/TypeScript buyer storefront with registration/login, catalog search, category and price filters, cart, checkout, wishlist, order history, and cancellation of unpaid orders; Vite dev proxy and setup instructions included. `npm run build --prefix web` passed. This is a partial frontend, not complete coverage of requested user roles.
- [x] Expanded the buyer storefront into a responsive, long-scroll editorial commerce experience with a Global Market brand, interactive campaign hero, discovery/category stories, product collection presentation, shopping-journey links, and responsive layouts while retaining live catalog and buyer actions. `npm run build --prefix web` passed.
- [x] Applied the requested Global Market visual refresh: globe mark, three-slide auto-advancing hero with 3840px Unsplash source images and manual slide controls, looping editorial image strip, high-resolution image-led collection/story sections, long-scroll reveal transitions, reduced-motion support, premium responsive buttons, and removal of decorative arrow/spark glyphs. `npm run build` in `web` passed (TypeScript + Vite; 27 modules).

- [x] Local development stack: Docker Compose PostgreSQL 16 and Redis 7, plus `start-local.ps1`/`stop-local.ps1` for dependency startup, backend packaging, health-checked service startup, and the Vite storefront. Ports are selected dynamically when defaults are occupied; logs and process IDs go under `work/`. Startup/stop clean up only Java jars and Vite/esbuild workers scoped to this project to avoid orphaned servers.
- [x] Local runtime smoke verification: identity, catalog, and order Actuator health report UP; storefront and catalog proxy respond HTTP 200; empty browse and text search both return HTTP 200 against PostgreSQL. Identity login/profile and authenticated buyer order-history retrieval also respond successfully against the local database. Latest rebuild/restart after cart stock validation passed all three health checks; order transaction workflows still need live integration coverage.
- [x] Corrected PostgreSQL empty-search handling: blank search now binds as an empty string instead of an untyped null (which PostgreSQL treated as bytea in `LOWER()`); aligned unit tests and verified all 20 Maven tests pass. `npm run build --prefix web` also passes.
- [x] Cart updates now lock the active product row, reject quantities above current stock with HTTP 409, and keep checkout as the final inventory validation. Its regression test passes; the full Maven reactor passes all 21 tests (5 identity, 9 catalog, 7 order).
- [x] Checkout validates every requested item before acquiring product locks or attempting inventory updates. Full Maven test reactor passes (21 tests).
- [x] Rebuilt/restarted the local stack after checkout validation; all three backend health checks, storefront, and catalog proxy returned healthy/HTTP 200. Frontend production build passed.
- [x] Added a root quick-start README and refreshed the baseline audit, changelog, and known limitations so their build/runtime claims match the current verified state.

- [x] Corrected the hero call-to-action label so it remains visibly readable at the responsive mobile width; confirmed in the live local browser after refresh. `npm run build` in `web` passed (TypeScript + Vite; 27 modules).
- [x] Latest local-stack run: `start-local.ps1` packaged the existing Java services with Maven `-B package -DskipTests` and reported `BUILD SUCCESS` using the dependencies available locally; storefront and identity/catalog/order health endpoints returned HTTP 200, and the service health statuses were UP. This run skipped tests, as configured by the startup script. Catalog database and Redis health were UP; Eureka registry connection was not established.
- [x] Updated the Global Market hero with clear brand/startup and creator imagery, worldwide budget-friendly campaign messaging, and a medium-sized DEMO button. Expanded the recruiter overview into a four-step visual collaboration journey (product owner → creator discovery → direct conversation → campaign launch). Frontend production build passed with TypeScript + Vite.
- [x] Refined the Global Market header to show “Global Marketing” with the globe mark, removed the tagline, restyled the Discover/Bag/Saved/Orders navigation and sign-in control, and centered the Explore/DEMO hero actions with an animated DEMO emphasis. `npm run build` passed (TypeScript + Vite; 28 modules).

## Pending / not verified
- [ ] Add repeatable database-backed integration tests for migrations, catalog CRUD, inventory locking, checkout rollback/idempotency, cancellation and stock restoration, and cart checkout/clearing. Local database migrations, identity profile, and catalog browse/search have live smoke coverage; full order transactions do not yet have repeatable DB integration coverage.
- [ ] Add payment provider sandbox flow and payment state reconciliation. No provider adapter or sandbox credentials exist.
- [ ] Implement seller, business, marketing, CRM, and admin dashboards; those journeys are not implemented.
- [ ] Implement tenant administration/RLS, seller onboarding, inventory administration, campaigns/AI marketing, CRM, analytics, admin moderation, integrations, and notifications.
- [ ] Add gateway routes, CI, and full end-to-end journeys across registration, catalog management, cart, checkout, and cancellation. Eureka registry connectivity was not established during the latest local-stack run.
- [ ] Add OpenAPI and a complete `API_ENDPOINTS.md`; add remaining deployment, environment, integration, testing, and operations guides required by the full prompt.

Build/package success proves these three service modules compile and package; it does not prove database-backed runtime behavior or completion of the wider platform prompt.

- [x] Final header alignment correction: explicitly centered Discover/Bag/Saved/Orders labels in the navigation pills and centered both hero CTA labels inside fixed-height buttons; scoped the change to the header and hero CTAs. Browser visual review and production build pending.
- [x] Final header/hero button review completed in the live browser: all four navigation labels, account action, Explore label, and DEMO label are visible and centered. `npm run build --prefix web` passed (TypeScript + Vite; 28 modules).
- [x] Refined the header per browser feedback: slimmer navigation outline, wider gaps and tap targets, cinematic shaded globe mark, professional serif wordmark, and a warm light sign-in control. Added a restrained attention animation to DEMO with reduced-motion support. Production build and browser review pending.
- [x] Verified the refreshed header/logo/sign-in styles and visible DEMO pulse in the live browser. `npm run build --prefix web` passed (TypeScript + Vite; 28 modules).
