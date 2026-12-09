# Known Limitations

Updated: 2026-12-09

This repository contains a working local commerce vertical slice, not the complete global commerce and AI marketing ecosystem described in `Project Prompt/prompt for project.txt`. The scope-based completion estimate is 35%.

## Implemented scope

- Identity registration/login and JWT-protected buyer profile.
- Active catalog search, category/price filtering, product/category APIs, and buyer wishlist/cart/order APIs.
- Checkout with database-derived prices, transactional stock decrement, idempotency, buyer order history, and cancellation/restock for unpaid orders.
- React/TypeScript buyer storefront.
- Local PostgreSQL/Redis setup and scripts to build, start, health-check, and stop the three backend services and web app.

## Functional gaps

- No seller, business, enterprise, or admin dashboards; seller onboarding, verification, organization membership, roles/permissions, tenant isolation, and seller-owned listings are absent.
- No payment provider/sandbox flow, refunds, payouts, shipping, fulfillment, returns, service booking, or digital delivery.
- No AI analysis/content generation, campaigns, approvals, scheduling, provider integrations, CRM/leads, communications, analytics, reviews, disputes, or platform moderation.
- Catalog product writes require authentication but are not yet scoped to verified seller roles/ownership. Do not expose the current API as a public production seller marketplace.
- Checkout creates an unpaid `CREATED` order and reserves stock. It does not collect payment or fulfill an order.

## Verification gaps

- `mvn -B test`: 20 unit/controller tests pass across identity (5), catalog (9), and order (6).
- `npm run build --prefix web` and `mvn -B package -DskipTests` pass.
- Local Postgres and Redis start; all three service health endpoints report UP. Identity login/profile, authenticated order-history retrieval, catalog browse/search, storefront, and its catalog proxy have live smoke coverage.
- Repeatable database integration tests are still needed for full migrations, catalog writes, checkout rollback/idempotency/concurrency, cart checkout/clearing, and cancellation stock restoration. Critical browser journeys have not been automated.
- No CI pipeline, production deployment, gateway routing, OpenAPI documentation, or production observability configuration has been verified.

## Operational and security notes

- `start-local.ps1` uses local-only database credentials and a development JWT secret. Replace these through secure environment configuration before deployment; never reuse them in production.
- The services share a local PostgreSQL database for development. Production database/schema ownership and cross-service event contracts are not yet separated.
- Payment/marketing provider credentials and approvals are not configured. The application must not claim an external action succeeded without provider confirmation.
- The project has no Git metadata in the supplied directory, so branch history and preexisting changes cannot be reviewed.
