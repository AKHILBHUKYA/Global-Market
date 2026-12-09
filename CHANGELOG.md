# Changelog

## 2026-12-09
- Audited the original 49-file scaffold and created a recovery archive.
- Implemented persistent identity registration/login, BCrypt password storage, JWT validation, security configuration, and identity migrations.
- Implemented catalog product/category APIs, public DTOs, authenticated writes, duplicate SKU checks, and category cycle prevention.
- Aligned catalog UUID/JSONB/entity persistence with PostgreSQL, added additive migrations, and isolated its Flyway history table.
- Added order-service checkout and buyer-owned order APIs with authenticated identity, live catalog pricing, transactional inventory decrement, order persistence, idempotency key support, and an isolated Flyway history table.
- Identity/catalog/order package builds succeeded. Tests passed: 4 identity, 4 catalog, 1 order.
- PostgreSQL-backed migrations and business workflows remain unverified. Payment integration and the larger platform areas/frontend remain pending.

- Hardened order checkout retry serialization and normalized idempotency keys; sorted product lock acquisition to reduce checkout deadlocks; changed order listing to avoid nested queries on an open result set. Order Maven package/test passed.
- Identity registration now gracefully reports a duplicate email conflict if concurrent requests race the database unique constraint, and validates email size against the schema. Identity Maven package/test passed.
- Public catalog browsing now returns only ACTIVE products and rejects requests to browse other statuses; public ID lookup hides inactive products. Existing update/delete lookup behavior for inactive products is preserved. Catalog Maven package/test passed (5 tests).
- Added buyer-owned cancellation for unpaid CREATED orders; stock restoration and status transition run transactionally, duplicate cancellation is idempotent, and unsupported lifecycle states return conflict. Order Maven package/test passed (2 tests).
- Added a root Maven reactor for one-command builds across all three services and enabled Actuator health endpoints for catalog/order. Full `mvn -B package` reactor passed after the change.
- Added persistent buyer cart storage and authenticated read, quantity upsert, item removal, and checkout endpoints. Cart checkout calls the same price/stock/idempotency order path and clears the cart in the enclosing transaction. Controller test added; root Maven reactor passed (12 focused tests total).
- Catalog discovery now supports case-insensitive active-product keyword search across name, description, and SKU, with 100-character query bounds and a safe allowlist for name/price/creation-time sorting. Catalog and full Maven reactor passed (14 focused tests total).
- Catalog discovery also supports filtering active search results by category ID; the full Maven reactor passed after the change.

- Added authenticated identity profile retrieval at GET /api/v1/auth/me. Focused identity tests passed (5 tests).

- Catalog search now supports minimum and maximum price filters, rejecting negative prices and inverted ranges.

- Added authenticated product category assignment with category existence checks and transactional association replacement. Catalog tests pass (9 tests).

- Added persistent buyer wishlist storage and authenticated list/add/remove APIs with active product validation; wishlist controller tests pass.

- Added initial React/TypeScript buyer storefront integrated with authentication, catalog discovery, shopping cart, checkout, and wishlist; production Vite build passed.

- Added buyer order-history listing and cancellation controls for unpaid orders, plus storefront category filtering backed by the catalog API. Frontend TypeScript and production Vite build passed.

- Catalog storefront now exposes category filters, safe sort options, and API-backed pagination alongside order history/cancellation. Frontend production build passed.
- Added Docker Compose PostgreSQL/Redis plus local startup and stop scripts with health-checked service startup, dynamic ports, per-project process cleanup, and concise service URLs. Updated storefront quick-start instructions, audit, task tracker, and limitations against the current implementation.
- Fixed PostgreSQL blank catalog search by binding an empty string rather than an untyped null; corrected matching Mockito expectations. Full Maven tests pass (20 total), and the storefront production build passes.
- Rebuilt and restarted the local stack successfully. Identity, catalog, and order report healthy; catalog browse/search, storefront home, and Vite API proxy returned HTTP 200.
- Cart quantity updates now lock the active product row and return HTTP 409 when requested quantity exceeds stock; the regression test and full Maven reactor pass (21 tests total).
- Rebuilt and restarted the local stack with the cart stock validation change. Identity, catalog, and order health returned UP; the storefront and catalog API proxy returned HTTP 200.
- Moved checkout item validation ahead of product locking and inventory updates. Full Maven test reactor passes (21 tests).
- Rebuilt/restarted the local stack and confirmed all backend health endpoints are UP, storefront and catalog proxy return HTTP 200, and the frontend production build passes.
- Redesigned the buyer storefront as a responsive long-scroll editorial commerce experience based on the supplied references, with a premium campaign hero, discovery/category storytelling, live product collection, and guided paths to existing saved items, bag, and order history. Replaced the unapproved storefront brand label with neutral Marketplace wording. Frontend production build passed.

- Redesigned the storefront as Global Market with a globe identity, three-slide campaign hero, looping editorial image strip, image-led long-scroll sections, responsive premium controls, and reduced-motion handling; removed decorative arrow/spark symbols. Verified with 
pm run build in web (TypeScript and Vite build passed).
