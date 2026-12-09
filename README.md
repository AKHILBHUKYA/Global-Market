# Global Market

**Connect products, creators, and customers across borders.**

Global Market is a commerce and creator-marketing platform concept that helps product owners and startups discover marketing partners, while giving creators a place to find brand collaborations. This repository brings together the storefront experience and the commerce services currently present in the codebase.

> The diagrams and feature descriptions below describe the repository's current documented scope. Integrations that require credentials or external providers must be configured separately.

## Contents

- [What the platform does](#what-the-platform-does)
- [Architecture](#architecture)
- [Core user journeys](#core-user-journeys)
- [Technology](#technology)
- [Run locally](#run-locally)
- [Verify](#verify)
- [Configuration](#configuration)
- [Current scope and next steps](#current-scope-and-next-steps)
- [Author](#author)

## What the platform does

Global Market is designed around three participants:

- **Product owners and startups** present products and reach audiences through creator and marketing partnerships.
- **Creators and influencers** discover brands and collaboration opportunities.
- **Customers** explore products and use buyer commerce flows such as cart, checkout, orders, and saved items.

The storefront provides a visual introduction to the platform and its products. The backend contains commerce APIs for identity, catalog, cart, checkout, order history, and wishlist. A direct messaging or campaign workflow is a platform goal; use the current API and tracker to distinguish implemented flows from planned integrations.

## Architecture

~~~mermaid
flowchart LR
  B[Buyer / visitor] --> W[React + TypeScript storefront]
  S[Startup / product owner] --> W
  C[Creator / influencer] --> W
  W -->|HTTP API| API[Java REST backend]
  API --> ID[Identity]
  API --> CAT[Product catalog]
  API --> CART[Cart and checkout]
  API --> ORD[Orders]
  API --> WL[Wishlist]
  API --> DB[(PostgreSQL)]
  API --> CACHE[(Redis)]
~~~

### Request and data flow

1. A visitor explores the storefront in the browser.
2. The web client calls the backend REST API for supported commerce operations.
3. The backend applies application rules and persists data in PostgreSQL; Redis is available for cache/session-oriented use in the local stack.
4. The client renders the resulting catalog and buyer account state.

## Core user journeys

### Buyer

1. Browse the product catalog.
2. Add products to a cart and manage cart contents.
3. Complete the supported checkout flow.
4. Review order history and save products to a wishlist.

### Brand and creator collaboration

The product direction connects startups and product owners directly with creators and marketing partners so they can find affordable, relevant promotion opportunities. The storefront can communicate this journey; any live matching, chat, campaign execution, payment, or social-platform connection depends on the corresponding implementation and provider configuration.

## Technology

| Layer | Technology |
| --- | --- |
| Web client | React, TypeScript, Vite |
| Backend | Java, Spring Boot, Maven |
| Persistent data | PostgreSQL |
| Cache service | Redis |
| Local services | Docker Compose |

## Run locally

### Requirements

- Docker Desktop
- Java 17 or newer
- Maven
- Node.js and npm

Install frontend packages once:

~~~powershell
cd web
npm install
cd ..
~~~

Start the local stack from the repository root:

~~~powershell
.\start-local.ps1
~~~

Open the storefront and health-check URLs printed by the script. PostgreSQL uses port 5433 and Redis uses port 6379 by default. Set POSTGRES_PORT, REDIS_PORT, or VITE_PORT to override local ports.

Stop the Java services and storefront:

~~~powershell
.\stop-local.ps1
~~~

The database containers stay running and retain local data. To stop those containers too, run docker compose down at the repository root.

## Verify

Run backend tests and build the frontend:

~~~powershell
mvn -B test
npm run build --prefix web
~~~

These checks cover the repository's existing tests and frontend production build. They do not replace end-to-end testing of every user journey or database integration coverage.

## Configuration

Local defaults and development credentials are for local development only. Before deploying, configure environment-specific database settings, strong secrets, CORS and allowed origins, and any external provider keys in the deployment environment. Never commit production credentials or .env secrets.

## Current scope and next steps

This repository contains a local commerce vertical slice: identity, product catalog, buyer cart/checkout/order-history/wishlist APIs, and a React/TypeScript buyer storefront. The broader product vision also includes creator-brand discovery, direct collaboration, campaign management, marketing automation, enterprise administration, and payment-provider integrations. Treat those as implemented only where corresponding working code and configured integrations are present. Review the repository's task tracker and known-limitations documentation for current status and remaining work.

## Author

**Akhil Bhukya**  
[LinkedIn](https://www.linkedin.com/in/akhil-bhukya-a42422353/)

---

*Global Market — bringing products and people together across the world.*
