# Modern Enterprise Database Strategy & Multi-Tenant Data Architecture

## 1. Executive Summary & Data Storage Philosophy

The Global Commerce & Marketing Platform leverages a **polyglot persistence paradigm**, combining transactional ACID guarantees, low-latency in-memory data structures, full-text search indexes, and high-throughput columnar analytics. Derived from the business entity definitions of **Apache OFBiz**, the storage layer modernizes OFBiz's legacy `entityengine.xml` system into a cloud-native, microservice-isolated database architecture.

### Data Storage Technology Selection Matrix

| Storage Layer | Engine & Version | Primary Responsibilities | Justification & SLAs |
| :--- | :--- | :--- | :--- |
| **Relational OLTP** | PostgreSQL 16 Enterprise | Core transactional data (Party, Catalog, Orders, Inventory, Accounting, Payments) | Sub-millisecond B-tree lookups, native JSONB support, ACID compliance, robust multi-tenant schema isolation. |
| **In-Memory Cache & Locks** | Redis Enterprise 7.x | Session storage, L2 cache, rate limits, inventory distributed locking (Redlock) | Sub-millisecond latency, pub/sub capabilities, geo-replication, clustering support. |
| **Search Engine** | Elasticsearch 8.x | Product catalog search, faceted filtering, customer segment matching, audit logs | Inverted index search performance, fuzzy text matching, aggregation pipelines. |
| **Columnar OLAP** | ClickHouse 24.x | Real-time marketing analytics, telemetry, event log aggregation, revenue reports | Million-row/sec aggregation throughput, vectorized query execution, massive compression ratios. |

---

## 2. Multi-Tenant Database Architecture

The platform provides a flexible, multi-tenant database infrastructure supporting three operational tiers tailored to target client segments.

```
                    ┌─────────────────────────────────────────────────────────┐
                    │               API Gateway / App Layer                   │
                    └────────────────────────────┬────────────────────────────┘
                                                 │
                                 Tenant Router & Context Resolver
                                                 │
        ┌────────────────────────────────────────┼────────────────────────────────────────┐
        ▼                                        ▼                                        ▼
┌───────────────────────┐            ┌───────────────────────┐            ┌───────────────────────┐
│ Tier 1: Shared DB     │            │ Tier 2: Schema / Tenant│            │ Tier 3: DB / Tenant   │
│ (Pooled Discriminator)│            │ (Dedicated Schemas)   │            │ (Isolated PostgreSQL) │
├───────────────────────┤            ├───────────────────────┤            ├───────────────────────┤
│ tenant_id column      │            │ schema_tenant_1001    │            │ tenant_enterprise_db  │
│ Shared PostgreSQL DB  │            │ schema_tenant_1002    │            │ Dedicated Instance    │
│ Target: SMB / Starter │            │ Target: Mid-Market    │            │ Target: Enterprise    │
└───────────────────────┘            └───────────────────────┘            └───────────────────────┘
```

### 2.1. Isolation Strategies & Trade-off Analysis

#### Tier 1: Pooled (Discriminator Column)
- **Target Audience**: Self-service merchants, individual creators, small storefronts.
- **Mechanism**: All tenants share the same PostgreSQL tables. Every query is scoped by `tenant_id`. Row-Level Security (RLS) is enforced via PostgreSQL session variables:
  ```sql
  ALTER TABLE order_header ENABLE ROW LEVEL SECURITY;
  CREATE POLICY tenant_isolation_policy ON order_header
      USING (tenant_id = current_setting('app.current_tenant_id'));
  ```
- **Pros**: Maximum infrastructure density, ultra-low operating cost.
- **Cons**: High noisy-neighbor risk; requires extreme care in SQL query design.

#### Tier 2: Schema-per-Tenant (Recommended Standard)
- **Target Audience**: Growing SMBs, standard multi-channel stores.
- **Mechanism**: A shared PostgreSQL cluster containing distinct database schemas (`tenant_acme_corp`, `tenant_globex`).
- **Spring Routing**: Implemented using Spring's `AbstractRoutingDataSource` combined with Hibernate's `MultiTenantConnectionProvider` and `CurrentTenantIdentifierResolver`.
- **Pros**: Strong physical table isolation, separate backup/restore capability per schema, zero risk of missing `WHERE tenant_id = ?`.
- **Cons**: Connection pool contention managed via HikariCP sizing.

#### Tier 3: Database-per-Tenant (Enterprise Tier)
- **Target Audience**: Large Enterprises, Multinational Corporations (MNEs), regulated banking/medical merchants.
- **Mechanism**: Completely isolated PostgreSQL cluster instances with dedicated compute, storage, and encryption keys.
- **Pros**: Zero noisy-neighbor impact, custom maintenance windows, strict data residency compliance (GDPR/HIPAA).
- **Cons**: Higher operational costs and maintenance overhead.

---

## 3. Core PostgreSQL Database Schemas (OFBiz Entity Mapping)

### 3.1. Party & Identity Schema (`schema_party`)

```sql
CREATE TABLE party (
    party_id VARCHAR(36) PRIMARY KEY,
    party_type_id VARCHAR(30) NOT NULL,
    created_date TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    last_modified_date TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    status_id VARCHAR(30) DEFAULT 'PARTY_ENABLED' NOT NULL,
    tenant_id VARCHAR(36) NOT NULL
);

CREATE TABLE person (
    party_id VARCHAR(36) PRIMARY KEY REFERENCES party(party_id) ON DELETE CASCADE,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    middle_name VARCHAR(100),
    personal_title VARCHAR(30),
    gender CHAR(1),
    birth_date DATE,
    tenant_id VARCHAR(36) NOT NULL
);

CREATE TABLE party_group (
    party_id VARCHAR(36) PRIMARY KEY REFERENCES party(party_id) ON DELETE CASCADE,
    group_name VARCHAR(255) NOT NULL,
    group_name_local VARCHAR(255),
    office_site_name VARCHAR(255),
    annual_revenue NUMERIC(18,4),
    num_employees INT,
    tenant_id VARCHAR(36) NOT NULL
);

CREATE TABLE party_role (
    party_id VARCHAR(36) NOT NULL REFERENCES party(party_id) ON DELETE CASCADE,
    role_type_id VARCHAR(30) NOT NULL,
    created_date TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    tenant_id VARCHAR(36) NOT NULL,
    PRIMARY KEY (party_id, role_type_id)
);

CREATE INDEX idx_party_tenant ON party(tenant_id);
CREATE INDEX idx_person_name ON person(last_name, first_name);
```

### 3.2. Product Catalog & Inventory Schema (`schema_catalog`)

```sql
CREATE TABLE product (
    product_id VARCHAR(36) PRIMARY KEY,
    product_type_id VARCHAR(30) DEFAULT 'FINISHED_GOOD' NOT NULL,
    primary_product_category_id VARCHAR(36),
    product_name VARCHAR(255) NOT NULL,
    description TEXT,
    long_description TEXT,
    sku VARCHAR(64) UNIQUE NOT NULL,
    is_virtual BOOLEAN DEFAULT FALSE NOT NULL,
    is_variant BOOLEAN DEFAULT FALSE NOT NULL,
    is_selectable BOOLEAN DEFAULT TRUE NOT NULL,
    price_default NUMERIC(18,4) NOT NULL,
    cost_price NUMERIC(18,4),
    currency_uom_id VARCHAR(3) DEFAULT 'USD' NOT NULL,
    created_date TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    tenant_id VARCHAR(36) NOT NULL
);

CREATE TABLE inventory_item (
    inventory_item_id VARCHAR(36) PRIMARY KEY,
    inventory_item_type_id VARCHAR(30) DEFAULT 'NON_SERIAL' NOT NULL,
    product_id VARCHAR(36) NOT NULL REFERENCES product(product_id),
    facility_id VARCHAR(36) NOT NULL,
    quantity_on_hand_total NUMERIC(18,4) DEFAULT 0 NOT NULL,
    available_to_promise_total NUMERIC(18,4) DEFAULT 0 NOT NULL,
    unit_cost NUMERIC(18,4),
    currency_uom_id VARCHAR(3) DEFAULT 'USD',
    tenant_id VARCHAR(36) NOT NULL
);

CREATE INDEX idx_product_sku ON product(sku);
CREATE INDEX idx_inventory_product_facility ON inventory_item(product_id, facility_id);
```

### 3.3. Order Management Schema (`schema_order`)

```sql
CREATE TABLE order_header (
    order_id VARCHAR(36) PRIMARY KEY,
    order_type_id VARCHAR(30) DEFAULT 'SALES_ORDER' NOT NULL,
    order_name VARCHAR(255),
    external_id VARCHAR(64),
    sales_channel_enum_id VARCHAR(30) DEFAULT 'WEB_STORE',
    order_date TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    entry_date TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    status_id VARCHAR(30) DEFAULT 'ORDER_CREATED' NOT NULL,
    currency_uom VARCHAR(3) DEFAULT 'USD' NOT NULL,
    grand_total NUMERIC(18,4) DEFAULT 0.0000 NOT NULL,
    total_tax NUMERIC(18,4) DEFAULT 0.0000 NOT NULL,
    total_shipping NUMERIC(18,4) DEFAULT 0.0000 NOT NULL,
    placed_by_party_id VARCHAR(36) NOT NULL,
    product_store_id VARCHAR(36) NOT NULL,
    tenant_id VARCHAR(36) NOT NULL
);

CREATE TABLE order_item (
    order_id VARCHAR(36) NOT NULL REFERENCES order_header(order_id) ON DELETE CASCADE,
    order_item_seq_id INT NOT NULL,
    product_id VARCHAR(36) NOT NULL,
    quantity NUMERIC(18,4) NOT NULL,
    unit_price NUMERIC(18,4) NOT NULL,
    unit_list_price NUMERIC(18,4),
    item_description VARCHAR(255),
    status_id VARCHAR(30) DEFAULT 'ITEM_CREATED' NOT NULL,
    tenant_id VARCHAR(36) NOT NULL,
    PRIMARY KEY (order_id, order_item_seq_id)
);

CREATE INDEX idx_order_party ON order_header(placed_by_party_id);
CREATE INDEX idx_order_tenant_status ON order_header(tenant_id, status_id);
```

---

## 4. Redis Caching, Session & Distributed Lock Strategy

Redis 7.x cluster acts as an in-memory acceleration layer and concurrency synchronizer across microservices.

### 4.1. Key Naming Standards & Eviction Policies

```
Global Format: {tenant_id}:{bounded_context}:{entity_or_purpose}:{identifier}
Examples:
  - tenant_acme:catalog:product:PROD-10023
  - tenant_acme:auth:session:JWT-SIGN-KEY-2026
  - tenant_globex:inventory:lock:PROD-8891
```

### 4.2. Redis Eviction & Expiration Configuration

```ini
# redis.conf guidelines
maxmemory 16gb
maxmemory-policy volatile-lru
hash-max-ziplist-entries 512
hash-max-ziplist-value 64
```

### 4.3. Distributed Locking Implementation (Inventory ATP Allocation)

To ensure strict consistency during high-throughput flash sales without database row locking bottlenecks, inventory reservation uses **Redlock** with Redis Enterprise:

```java
public boolean reserveInventoryWithLock(String tenantId, String productId, int qty) {
    String lockKey = String.format("%s:inventory:lock:%s", tenantId, productId);
    RLock lock = redissonClient.getLock(lockKey);
    try {
        if (lock.tryLock(500, 3000, TimeUnit.MILLISECONDS)) {
            // Perform fast read from Redis ATP cache
            Integer currentAtp = redisTemplate.opsForValue().get("atp:" + productId);
            if (currentAtp != null && currentAtp >= qty) {
                redisTemplate.opsForValue().decrement("atp:" + productId, qty);
                // Publish asynchronous DB commit event to Kafka
                kafkaTemplate.send("inventory.reservation.committed", new InventoryReservationEvent(tenantId, productId, qty));
                return true;
            }
            return false;
        }
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
    } finally {
        if (lock.isHeldByCurrentThread()) {
            lock.unlock();
        }
    }
    return false;
}
```

---

## 5. Schema Migration & Tenant Provisioning Strategy (Flyway)

### 5.1. Directory Layout & Migration Versioning Strategy

Database changes are managed strictly using **Flyway Engine** integrated into Spring Boot lifecycle startup hooks.

```
src/main/resources/db/migration/
├── common/                         # Applies to platform control plane
│   ├── V1.0.0__init_platform_meta.sql
│   └── V1.0.1__add_tenant_registry.sql
└── tenant/                         # Template applied to each tenant schema
    ├── V1.0.0__init_party_schema.sql
    ├── V1.0.1__init_catalog_schema.sql
    ├── V1.0.2__init_order_schema.sql
    └── V1.1.0__add_promotion_rules.sql
```

### 5.2. Automated Tenant Provisioning Script

When a new merchant registers, the `tenant-management-service` executes automated schema bootstrapping:

```java
@Service
public class TenantProvisioningService {

    @Autowired
    private DataSource dataSource;

    public void provisionNewTenantSchema(String tenantId) {
        String schemaName = "schema_tenant_" + tenantId.toLowerCase();
        
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {
            
            // 1. Create Dedicated Schema
            stmt.execute("CREATE SCHEMA IF NOT EXISTS " + schemaName);
            
            // 2. Run Flyway Migrations against new Schema
            Flyway flyway = Flyway.configure()
                .dataSource(dataSource)
                .schemas(schemaName)
                .locations("classpath:db/migration/tenant")
                .baselineOnMigrate(true)
                .load();
                
            flyway.migrate();
            log.info("Successfully provisioned and migrated schema: {}", schemaName);
            
        } catch (SQLException e) {
            log.error("Failed schema provisioning for tenant: {}", tenantId, e);
            throw new TenantProvisioningException("Schema creation failed", e);
        }
    }
}
```

---

## 6. High Availability, DR & Data Protection

1. **Active-Passive Multi-Region Clustering**: PostgreSQL deployment managed via **Patroni** with Raft consensus protocol. Primary node stream replicates synchronously to local standby and asynchronously to cross-region failover instances.
2. **Backup SLA**: WAL (Write-Ahead Logging) continuously archived to S3/Cloud Storage via `pgBackRest` offering **RPO < 1 minute** and **RTO < 15 minutes**.
3. **Data Encryption**:
   - **At Rest**: Transparent Data Encryption (TDE) at storage volume level (AES-256). Sensitive PII columns (SSN, Tax Id, Credit Cards) encrypted using Java-level AES-GCM envelope encryption with keys stored in HashiCorp Vault.
   - **In Transit**: Mandatory TLS 1.3 for all JDBC database connections and Redis socket connections.
