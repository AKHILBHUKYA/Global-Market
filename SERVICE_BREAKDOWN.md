# Modern Microservices Architecture & Service Breakdown

This document presents the detailed architectural breakdown of the 22 domain microservices comprising the Global Commerce & Marketing Platform. Each service modernizes and isolates domain boundaries inspired by the **Apache OFBiz** data and entity model.

---

## 1. Auth & Identity Service (`auth-identity-service`)

- **Responsibilities**: User authentication, OAuth2 / OIDC token issuance, MFA, RBAC permissions, password policy enforcement, dynamic JWT signature validation.
- **OFBiz Entity Mapping**: `UserLogin`, `UserLoginSecurityGroup`, `SecurityGroup`, `SecurityPermission`, `UserLoginSession`.
- **Primary REST Endpoints**:
  - `POST /api/v1/auth/register` (Customer & Merchant onboarding)
  - `POST /api/v1/auth/login` (Issue Access JWT & Refresh Cookie)
  - `POST /api/v1/auth/refresh-token` (Token rotation)
  - `POST /api/v1/auth/mfa/verify` (TOTP / SMS validation)
  - `GET /api/v1/auth/me` (Active principal profile & assigned scopes)
- **gRPC Contract**: `AuthService.ValidateToken(TokenRequest) returns (TokenValidationResult)`
- **Kafka Events**:
  - Published: `auth.user.registered`, `auth.user.login.failed`, `auth.password.reset.requested`
  - Consumed: `party.person.created`
- **Data Engine**: PostgreSQL (`auth_schema`), Redis (Token revocation blacklist & session storage).

---

## 2. Party & CRM Service (`party-crm-service`)

- **Responsibilities**: Unified identity for Persons, Corporations, Vendors, and Employees; contact mechanics (addresses, emails, phone numbers); customer profile enrichment.
- **OFBiz Entity Mapping**: `Party`, `Person`, `PartyGroup`, `PartyRole`, `RoleType`, `ContactMech`, `PartyContactMech`, `PartyRelationship`.
- **Primary REST Endpoints**:
  - `POST /api/v1/parties` (Create Party record)
  - `GET /api/v1/parties/{partyId}` (Retrieve party 360-degree view)
  - `PUT /api/v1/parties/{partyId}/contact-mechanisms` (Add/Update address/email)
  - `POST /api/v1/parties/{partyId}/roles` (Assign roles: `CUSTOMER`, `VENDOR`, `EMPLOYEE`)
- **gRPC Contract**: `PartyService.GetPartyDetails(PartyIdRequest) returns (PartyDetailsResponse)`
- **Kafka Events**:
  - Published: `party.created`, `party.updated`, `party.contact.updated`
  - Consumed: `auth.user.registered`
- **Data Engine**: PostgreSQL (`party_schema`), Redis (Party profile cache).

---

## 3. Product Catalog Service (`product-catalog-service`)

- **Responsibilities**: Multi-catalog management, hierarchical categories, product variants (SKUs), features, specifications, and media attachments.
- **OFBiz Entity Mapping**: `Product`, `ProductCategory`, `ProductCategoryMember`, `ProductFeature`, `ProductFeatureAppl`, `ProductAssoc`.
- **Primary REST Endpoints**:
  - `GET /api/v1/catalog/products` (Filtered catalog listing)
  - `GET /api/v1/catalog/products/{productId}` (Product detail page view)
  - `POST /api/v1/catalog/products` (Admin product creation)
  - `POST /api/v1/catalog/categories` (Category tree management)
- **gRPC Contract**: `CatalogService.BatchGetProducts(BatchProductRequest) returns (BatchProductResponse)`
- **Kafka Events**:
  - Published: `catalog.product.created`, `catalog.product.updated`, `catalog.product.deleted`
  - Consumed: None
- **Data Engine**: PostgreSQL (`catalog_schema`), Elasticsearch (`catalog_products` index).

---

## 4. Inventory Management Service (`inventory-service`)

- **Responsibilities**: Multi-facility stock tracking, ATP (Available to Promise), QOH (Quantity on Hand), warehouse location mapping, inventory reservations, low-stock triggers.
- **OFBiz Entity Mapping**: `Facility`, `FacilityLocation`, `InventoryItem`, `InventoryItemDetail`, `InventoryItemVariance`.
- **Primary REST Endpoints**:
  - `GET /api/v1/inventory/availability/{productId}` (Check QOH and ATP)
  - `POST /api/v1/inventory/reserve` (Atomically reserve stock for checkout)
  - `POST /api/v1/inventory/adjustments` (Manual stock count adjustments)
- **gRPC Contract**: `InventoryService.ReserveStock(ReserveStockRequest) returns (ReserveStockResponse)`
- **Kafka Events**:
  - Published: `inventory.reserved`, `inventory.reservation.failed`, `inventory.stock.low`
  - Consumed: `order.created`, `order.cancelled`, `shipment.shipped`
- **Data Engine**: PostgreSQL (`inventory_schema`), Redis Redlock (Distributed lock for atomic reservation).

---

## 5. Pricing & Promotion Engine (`pricing-promo-service`)

- **Responsibilities**: Dynamic rule-based pricing, volume discounts, promotional coupon codes, localized currency conversion rates, customer-group-specific pricing.
- **OFBiz Entity Mapping**: `ProductPrice`, `ProductPriceRule`, `ProductPriceAction`, `ProductPromo`, `ProductPromoCode`, `ProductPromoAction`, `ProductPromoCond`.
- **Primary REST Endpoints**:
  - `POST /api/v1/pricing/calculate` (Calculate total price, taxes, and discounts)
  - `POST /api/v1/promotions/apply-coupon` (Validate & apply promo code)
  - `POST /api/v1/promotions/rules` (Admin pricing rule definition)
- **gRPC Contract**: `PricingService.CalculateCartPrice(PriceCalcRequest) returns (PriceCalcResponse)`
- **Kafka Events**:
  - Published: `promo.code.redeemed`, `promo.rule.created`
  - Consumed: `order.completed`
- **Data Engine**: PostgreSQL (`pricing_schema`), Redis (Currency exchange rates & rule cache).

---

## 6. Shopping Cart Service (`cart-service`)

- **Responsibilities**: Transient & persistent user shopping carts, guest-to-user cart merging, wishlist support, save-for-later management.
- **OFBiz Entity Mapping**: `ShoppingList`, `ShoppingListItem`.
- **Primary REST Endpoints**:
  - `GET /api/v1/cart` (Get current user cart)
  - `POST /api/v1/cart/items` (Add SKU to cart)
  - `PUT /api/v1/cart/items/{itemId}` (Update item quantity)
  - `DELETE /api/v1/cart/items/{itemId}` (Remove SKU from cart)
  - `POST /api/v1/cart/merge` (Merge guest session cart into logged-in user cart)
- **gRPC Contract**: `CartService.GetCartForCheckout(CartIdRequest) returns (CartCheckoutPayload)`
- **Kafka Events**:
  - Published: `cart.item.added`, `cart.abandoned`
  - Consumed: `order.created`
- **Data Engine**: Redis Enterprise (Primary cart store), PostgreSQL (`cart_schema` for persistent wishlists).

---

## 7. Order Processing & Orchestration Service (`order-service`)

- **Responsibilities**: Order lifecycle state machine, distributed Saga checkout execution, order line modifications, status tracking (`ORDER_CREATED`, `ORDER_APPROVED`, `ORDER_PAID`, `ORDER_COMPLETED`).
- **OFBiz Entity Mapping**: `OrderHeader`, `OrderItem`, `OrderAdjustment`, `OrderRole`, `OrderStatus`, `OrderHeaderNote`.
- **Primary REST Endpoints**:
  - `POST /api/v1/orders/checkout` (Initiate order creation Saga)
  - `GET /api/v1/orders/{orderId}` (Order detail payload)
  - `GET /api/v1/orders` (Paginated customer/store order list)
  - `POST /api/v1/orders/{orderId}/cancel` (Order cancellation)
- **gRPC Contract**: `OrderService.GetOrderHeader(OrderIdRequest) returns (OrderHeaderResponse)`
- **Kafka Events**:
  - Published: `order.created`, `order.approved`, `order.cancelled`, `order.completed`
  - Consumed: `payment.authorized`, `payment.failed`, `inventory.reserved`, `inventory.reservation.failed`
- **Data Engine**: PostgreSQL (`order_schema`).

---

## 8. Payment Service (`payment-service`)

- **Responsibilities**: Multi-gateway payment processing (Stripe, PayPal, Adyen, Apple Pay, B2B Credit Terms), tokenized vaulting, authorization capture, refund processing.
- **OFBiz Entity Mapping**: `Payment`, `PaymentMethod`, `PaymentGatewayConfig`, `PaymentApplication`, `CreditCard`, `EftAccount`.
- **Primary REST Endpoints**:
  - `POST /api/v1/payments/authorize` (Authorize card/token transaction)
  - `POST /api/v1/payments/capture` (Capture pre-authorized payment)
  - `POST /api/v1/payments/refund` (Execute partial or full refund)
  - `POST /api/v1/payments/webhooks/{gateway}` (Asynchronous gateway webhook processing)
- **gRPC Contract**: `PaymentService.ProcessPayment(PaymentRequest) returns (PaymentResponse)`
- **Kafka Events**:
  - Published: `payment.authorized`, `payment.captured`, `payment.failed`, `payment.refunded`
  - Consumed: `order.created`
- **Data Engine**: PostgreSQL (`payment_schema`), HashiCorp Vault (PCI-DSS token storage).

---

## 9. Fulfillment & Shipping Service (`fulfillment-service`)

- **Responsibilities**: Multi-carrier shipping integration (FedEx, UPS, DHL), picking/packing list generation, label printing, shipment tracking.
- **OFBiz Entity Mapping**: `Shipment`, `ShipmentItem`, `ShipmentRouteSegment`, `CarrierShipmentMethod`, `PickList`, `PickListItem`.
- **Primary REST Endpoints**:
  - `POST /api/v1/fulfillments/shipments` (Generate shipment request)
  - `POST /api/v1/fulfillments/pick-lists` (Create warehouse picking batch)
  - `GET /api/v1/fulfillments/tracking/{trackingNumber}` (Real-time parcel status update)
- **gRPC Contract**: `FulfillmentService.GetShippingRates(RateRequest) returns (RateResponse)`
- **Kafka Events**:
  - Published: `shipment.created`, `shipment.packed`, `shipment.shipped`, `shipment.delivered`
  - Consumed: `order.approved`
- **Data Engine**: PostgreSQL (`fulfillment_schema`).

---

## 10. Accounting & General Ledger Service (`accounting-service`)

- **Responsibilities**: Double-entry bookkeeping, Chart of Accounts, Invoicing, AP/AR (Accounts Payable / Accounts Receivable), financial transactions, tax compliance calculation.
- **OFBiz Entity Mapping**: `GlAccount`, `AcctgTrans`, `AcctgTransEntry`, `Invoice`, `InvoiceItem`, `FinAccount`, `PartyAcctgPreference`.
- **Primary REST Endpoints**:
  - `POST /api/v1/accounting/invoices` (Generate customer/vendor invoice)
  - `POST /api/v1/accounting/gl-entries` (Post general ledger transaction)
  - `GET /api/v1/accounting/reports/balance-sheet` (Generate balance sheet)
  - `GET /api/v1/accounting/reports/profit-loss` (P&L report extraction)
- **gRPC Contract**: `AccountingService.RecordTransaction(AcctgTransRequest) returns (AcctgTransResponse)`
- **Kafka Events**:
  - Published: `invoice.generated`, `acctg.trans.posted`
  - Consumed: `order.completed`, `payment.captured`, `payment.refunded`
- **Data Engine**: PostgreSQL (`accounting_schema`).

---

## 11. Marketing Automation & Campaign Service (`marketing-campaign-service`)

- **Responsibilities**: Multi-channel marketing campaign creation, drip email workflows, audience segmentation, SMS broadcasts, push notification delivery.
- **OFBiz Entity Mapping**: `MarketingCampaign`, `ContactList`, `ContactListParty`, `SegmentGroup`, `SegmentGroupClassification`.
- **Primary REST Endpoints**:
  - `POST /api/v1/marketing/campaigns` (Create multi-stage campaign)
  - `POST /api/v1/marketing/segments` (Define dynamic customer segment rules)
  - `POST /api/v1/marketing/broadcast` (Execute mass broadcast across segment)
- **gRPC Contract**: None (Event & REST driven)
- **Kafka Events**:
  - Published: `campaign.launched`, `marketing.email.sent`, `marketing.link.clicked`
  - Consumed: `party.created`, `order.completed`, `cart.abandoned`
- **Data Engine**: PostgreSQL (`marketing_schema`), Redis (Audience queue).

---

## 12. Content & Asset Management Service (`cms-asset-service`)

- **Responsibilities**: Headless CMS content management, digital asset storage (S3/Cloudflare R2), blog posts, banner placement, localization translation content.
- **OFBiz Entity Mapping**: `Content`, `DataResource`, `ProductContent`, `PartyContent`, `ElectronicText`.
- **Primary REST Endpoints**:
  - `POST /api/v1/cms/articles` (Publish CMS page or article)
  - `POST /api/v1/cms/assets/upload` (S3 pre-signed URL asset upload)
  - `GET /api/v1/cms/content/{contentId}` (Get localized localized content string)
- **gRPC Contract**: `CmsService.GetRenderedContent(ContentRequest) returns (ContentResponse)`
- **Kafka Events**:
  - Published: `cms.content.published`, `cms.asset.uploaded`
  - Consumed: None
- **Data Engine**: PostgreSQL (`cms_schema`), AWS S3 / Cloudflare R2 (Media Storage).

---

## 13. Subscription & Recurring Billing Service (`subscription-service`)

- **Responsibilities**: Recurring billing cycles, SaaS & physical subscription management, automated dunning routines, plan tier upgrades/downgrades.
- **OFBiz Entity Mapping**: `Subscription`, `SubscriptionResource`, `SubscriptionType`, `SubscriptionFulfillmentAppl`.
- **Primary REST Endpoints**:
  - `POST /api/v1/subscriptions` (Create recurring subscription)
  - `POST /api/v1/subscriptions/{subscriptionId}/pause` (Pause subscription)
  - `POST /api/v1/subscriptions/{subscriptionId}/change-plan` (Modify plan tier)
- **gRPC Contract**: `SubscriptionService.ValidateActiveSubscription(SubRequest) returns (SubResponse)`
- **Kafka Events**:
  - Published: `subscription.renewed`, `subscription.cancelled`, `subscription.dunning.failed`
  - Consumed: `payment.captured`, `payment.failed`
- **Data Engine**: PostgreSQL (`subscription_schema`).

---

## 14. Multi-Tenant Store & Organization Service (`org-tenant-service`)

- **Responsibilities**: Tenant provisioning, Store settings configuration, domain routing, currency and locale defaults, organization hierarchy mapping.
- **OFBiz Entity Mapping**: `ProductStore`, `ProductStoreGroup`, `ProductStorePaymentSetting`, `PartyAcctgPreference`.
- **Primary REST Endpoints**:
  - `POST /api/v1/tenants` (Provision new tenant space)
  - `GET /api/v1/stores/{productStoreId}` (Store configuration metadata)
  - `PUT /api/v1/stores/{productStoreId}/settings` (Update store settings)
- **gRPC Contract**: `TenantService.GetTenantConfig(TenantIdRequest) returns (TenantConfigResponse)`
- **Kafka Events**:
  - Published: `tenant.provisioned`, `store.settings.updated`
  - Consumed: None
- **Data Engine**: PostgreSQL (`tenant_global_schema`), Redis (Tenant config cache).

---

## 15. Notification & Communication Service (`notification-service`)

- **Responsibilities**: Transactional emails (SendGrid/SES), SMS (Twilio), In-App WebSockets, push notifications (Firebase FCM), template engine (Thymeleaf/Handlebars).
- **OFBiz Entity Mapping**: `CommunicationEvent`, `CommunicationEventRole`, `CommunicationEventType`.
- **Primary REST Endpoints**:
  - `POST /api/v1/notifications/send` (Direct notification dispatch)
  - `GET /api/v1/notifications/in-app` (Fetch customer in-app notifications)
  - `POST /api/v1/notifications/ws` (WebSocket connection handler)
- **gRPC Contract**: `NotificationService.SendAsyncNotification(NotifyRequest) returns (NotifyResponse)`
- **Kafka Events**:
  - Published: `notification.delivered`, `notification.failed`
  - Consumed: `order.created`, `shipment.shipped`, `auth.password.reset.requested`
- **Data Engine**: PostgreSQL (`notification_schema`), WebSockets / Redis PubSub.

---

## 16. Analytics & BI Data Pipeline (`analytics-service`)

- **Responsibilities**: Real-time sales telemetry, customer lifetime value (CLV) calculation, conversion funnel tracking, exportable financial dashboards.
- **OFBiz Entity Mapping**: OLAP Data Warehouse aggregate structures.
- **Primary REST Endpoints**:
  - `GET /api/v1/analytics/dashboard/sales` (Aggregate sales metrics)
  - `GET /api/v1/analytics/dashboard/conversion` (Funnel performance view)
  - `POST /api/v1/analytics/events/track` (Client-side telemetry ingest)
- **gRPC Contract**: None
- **Kafka Events**:
  - Published: `analytics.daily.aggregated`
  - Consumed: `*` (Listens to all business domain events)
- **Data Engine**: ClickHouse / PostgreSQL Read-Replica OLAP, Elasticsearch.

---

## 17. Recommendation & AI Personalization Service (`ai-recommendation-service`)

- **Responsibilities**: Next-best-action, personalized product recommendations, visual product search, smart dynamic search auto-complete.
- **OFBiz Entity Mapping**: Extended AI Model Feature Vector entities.
- **Primary REST Endpoints**:
  - `GET /api/v1/recommendations/products/{productId}` (Related/Cross-sell items)
  - `GET /api/v1/recommendations/personalized` (Customer home page recommendations)
- **gRPC Contract**: `RecommendationService.GetVectors(VectorRequest) returns (VectorResponse)`
- **Kafka Events**:
  - Published: `recommendation.model.retrained`
  - Consumed: `catalog.product.created`, `cart.item.added`, `order.completed`
- **Data Engine**: Vector Database (Qdrant / Milvus) + Redis.

---

## 18. Search & Discovery Sync Service (`search-sync-service`)

- **Responsibilities**: Continuous change data capture (CDC) and event-driven re-indexing of PostgreSQL product catalog data into Elasticsearch clusters.
- **OFBiz Entity Mapping**: None (Operational ETL layer).
- **Primary REST Endpoints**:
  - `POST /api/v1/search/reindex` (Trigger manual store re-indexing)
  - `GET /api/v1/search/health` (Index sync status)
- **gRPC Contract**: None
- **Kafka Events**:
  - Published: `search.index.updated`
  - Consumed: `catalog.product.created`, `catalog.product.updated`, `catalog.product.deleted`, `inventory.reserved`
- **Data Engine**: Elasticsearch 8.x.

---

## 19. B2B Portal & Contract Service (`b2b-contract-service`)

- **Responsibilities**: B2B customer custom pricing tier contracts, wholesale quote negotiation, purchase order (PO) approval workflows, net-30 credit management.
- **OFBiz Entity Mapping**: `Agreement`, `AgreementItem`, `AgreementTerm`, `AgreementRole`.
- **Primary REST Endpoints**:
  - `POST /api/v1/b2b/contracts` (Create custom enterprise agreement)
  - `POST /api/v1/b2b/quotes` (Submit request for quote - RFQ)
  - `PUT /api/v1/b2b/quotes/{quoteId}/approve` (Approve wholesale quote)
- **gRPC Contract**: `B2bContractService.GetContractTerms(ContractRequest) returns (ContractResponse)`
- **Kafka Events**:
  - Published: `b2b.quote.submitted`, `b2b.contract.signed`
  - Consumed: `order.created`
- **Data Engine**: PostgreSQL (`b2b_schema`).

---

## 20. Marketplace & Vendor Service (`marketplace-vendor-service`)

- **Responsibilities**: Multi-vendor marketplace support, vendor onboarding, commission splitting, merchant payout calculation, vendor portal feeds.
- **OFBiz Entity Mapping**: `Vendor`, `PartyRelationship` (Vendor relationship), `ProductStoreVendorPayment`.
- **Primary REST Endpoints**:
  - `POST /api/v1/vendors/register` (Vendor registration request)
  - `GET /api/v1/vendors/{vendorId}/payouts` (Calculate pending payouts)
  - `POST /api/v1/vendors/products` (Vendor product feed submit)
- **gRPC Contract**: `VendorService.CalculateCommission(CommissionRequest) returns (CommissionResponse)`
- **Kafka Events**:
  - Published: `vendor.onboarded`, `vendor.payout.calculated`
  - Consumed: `order.completed`
- **Data Engine**: PostgreSQL (`vendor_schema`).

---

## 21. POS & Retail Sync Service (`pos-sync-service`)

- **Responsibilities**: Brick-and-mortar Point of Sale (POS) synchronization, offline-first register transaction queueing, receipt generation.
- **OFBiz Entity Mapping**: `PosTerminal`, `PosTerminalLog`, `PosTerminalState`.
- **Primary REST Endpoints**:
  - `POST /api/v1/pos/terminals/register` (Register POS terminal device)
  - `POST /api/v1/pos/transactions/sync` (Batch offline transaction sync)
- **gRPC Contract**: `PosSyncService.StreamPosEvents(stream PosEvent) returns (stream PosSyncAck)`
- **Kafka Events**:
  - Published: `pos.transaction.completed`, `pos.terminal.opened`
  - Consumed: `inventory.stock.low`
- **Data Engine**: PostgreSQL (`pos_schema`), SQLite (Client POS terminal offline DB).

---

## 22. Workflow & Process Engine (`workflow-engine-service`)

- **Responsibilities**: Complex long-running business BPMN process workflows (e.g. custom enterprise RMA approvals, high-value order fraud review, vendor verification).
- **OFBiz Entity Mapping**: `WorkEffort`, `WorkEffortAssoc`, `WorkEffortStatus`, `WorkEffortPartyAssignment`.
- **Primary REST Endpoints**:
  - `POST /api/v1/workflows/definitions` (Deploy BPMN workflow process definition)
  - `POST /api/v1/workflows/instances` (Start workflow instance)
  - `PUT /api/v1/workflows/tasks/{taskId}/complete` (Complete manual approval task)
- **gRPC Contract**: `WorkflowService.ExecuteStep(StepRequest) returns (StepResponse)`
- **Kafka Events**:
  - Published: `workflow.task.assigned`, `workflow.instance.completed`
  - Consumed: `order.created`, `party.created`
- **Data Engine**: PostgreSQL (`workflow_schema`), Flowable / Camunda BPM engine core.
