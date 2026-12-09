# Global Commerce & Marketing Platform: Architectural Proposal

## 1. Vision & Executive Summary

The goal of this platform is to provide a 100% functional, highly scalable, secure, multi-tenant enterprise global commerce and marketing platform. Taking foundational business logic patterns from **Apache OFBiz** (Open For Business), this platform modernizes the architecture into a cloud-native, microservice-driven, API-first ecosystem.

The target audience spans across:
- **Individual Merchants & Creators** (Self-service store setup, digital product selling, lightweight analytics)
- **Product Owners & Startups** (Omnichannel retail, subscription management, growth marketing automation)
- **Small & Medium Businesses (SMBs)** (Inventory synchronization, B2B order routing, multi-currency processing)
- **Enterprises & Multinational Enterprises (MNEs)** (Multi-organization structure, multi-region compliance, custom workflows, high-throughput ERP integration)

---

## 2. Platform Architectural Topology

```
                                  [ Global Clients ]
      (Web App - React/Vite | Mobile Apps - React Native | Pos Terminal | External API Consumers)
                                          │
                                          ▼
                         [ Cloudflare / CDN Edge & WAF ]
                                          │
                                          ▼
                           [ API Gateway / Envoy Proxy ]
            (OAuth2/JWT Auth Validation, Rate Limiting, TLS Termination, Dynamic Routing)
                                          │
     ┌────────────────────────────────────┼────────────────────────────────────┐
     ▼                                    ▼                                    ▼
[ Auth & Identity ]              [ Commerce & Orders ]                [ Marketing & CRM ]
 (OAuth2/OIDC, RBAC)             (Catalog, Cart, Payment)             (Campaigns, Automation)
     │                                    │                                    │
     └────────────────────────────────────┼────────────────────────────────────┘
                                          │
                                          ▼
                          [ Kafka Event Spine / Service Bus ]
           (Order Events, Inventory Movements, Customer Signals, Marketing Triggers)
                                          │
     ┌────────────────────────────────────┼────────────────────────────────────┐
     ▼                                    ▼                                    ▼
[ PostgreSQL Cluster ]              [ Redis Cluster ]               [ Elasticsearch Cluster ]
(Multi-tenant DBs/Schemas)       (Session, Cache, Locks)             (Product & Catalog Search)
```

---

## 3. Modernized Tech Stack

| Layer | Technology | Justification |
| :--- | :--- | :--- |
| **Backend Framework** | Java 17 LTS / Spring Boot 3.x | Enterprise reliability, rich ecosystem, native GraalVM support if needed, robust transaction handling. |
| **API Gateway** | Spring Cloud Gateway / Envoy | High-throughput non-blocking reactive routing, rate-limiting, and centralized JWT security filter chain. |
| **Database** | PostgreSQL 16 (Multi-Tenant) | ACID compliance, JSONB support for flexible attribute definitions, Flyway schema migration management. |
| **Caching & Locks** | Redis Enterprise 7.x | Low-latency caching, Distributed Redlock synchronization for inventory allocations, Session persistence. |
| **Event Streaming** | Apache Kafka 3.x | Event-driven microservices communication, reliable saga orchestration, real-time analytics streaming. |
| **Search & Discovery** | Elasticsearch 8.x | Full-text search, faceted navigation, fuzzy search for product catalogs, customer segments, and audit logs. |
| **Frontend UI** | React 18, TypeScript, Vite, Tailwind CSS | Modern reactive UI, typed contracts, modular design system, fast build cycles, sub-second HMR. |
| **State & Async Data** | Zustand / TanStack Query (React Query) | Efficient global client state, deterministic caching of API queries, automatic retry policies. |
| **Containerization & Deployment** | Docker, Kubernetes, Helm | Immutable deployments, horizontal pod autoscaling (HPA), automated failover, multi-region readiness. |
| **Observability** | Prometheus, Grafana, OpenTelemetry | End-to-end distributed tracing across microservice boundaries, APM metrics, centralized log parsing. |

---

## 4. Key Architectural Patterns & Standards

### 4.1. Domain-Driven Design (DDD)
Each microservice governs a distinct Bounded Context derived from OFBiz core business entity modules (e.g., Party, Product, Order, Accounting).

### 4.2. CQRS (Command Query Responsibility Segregation)
Read-heavy operations (e.g., product catalog browsing, analytics dashboards) route through optimized read replicas and Elasticsearch indexes, while mutation operations (commands like `CreateOrder`, `ReserveInventory`) flow through ACID-compliant transactional DB paths and publish events to Kafka.

### 4.3. Saga Pattern for Distributed Transactions
Cross-service operations (such as Checkout: Order Placement -> Inventory Allocation -> Payment Authorization -> Fulfillment Notification) are implemented using Orchestrated Sagas managed by the Order Orchestration Service.

### 4.4. Enterprise Multi-Tenancy
Supporting three isolation levels:
1. **Pooled (Discriminator Column)**: Cost-effective for Individuals & Startups.
2. **Schema-per-Tenant**: Recommended balance for SMBs and Enterprises.
3. **Database-per-Tenant**: Dedicated isolated DB instances for high-security MNEs.

---

## 5. Security Architecture & RBAC / ABAC

- **Authentication**: OAuth2 / OpenID Connect (OIDC) standard using Spring Security with JSON Web Tokens (JWT) signed via RSA/ECDSA keys.
- **Role-Based Access Control (RBAC)**: Fine-grained permission assignments based on OFBiz `SecurityPermission` and `SecurityGroup` entity mapping:
  - `SUPER_ADMIN`: System-wide cross-tenant governance.
  - `TENANT_ADMIN`: Full administrative capability within a tenant organization.
  - `STORE_MANAGER`: Catalog, inventory, and order management.
  - `MARKETING_MANAGER`: Campaign execution, email templates, lead automation.
  - `CUSTOMER`: Storefront access, order history, profile management.
- **Attribute-Based Access Control (ABAC)**: Dynamic permission checks enforcing tenant boundaries (`tenant_id`), store boundaries (`product_store_id`), and regional data residency constraints.
- **Data Protection**: AES-256 encryption at rest for sensitive customer PII, TLS 1.3 in transit, automated secret rotation via HashiCorp Vault.
