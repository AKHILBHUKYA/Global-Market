# Modern Enterprise API Strategy & Service Contracts

## 1. Executive Summary & API Governance

The Global Commerce & Marketing Platform implements an **API-First, Polyglot Integration Paradigm**. All core domain logic exposed by microservices is accessible via standardized **RESTful HTTP/JSON APIs** for external client consumers (Web storefronts, mobile apps, POS terminals, third-party ERPs) and high-performance **gRPC Protobuf contracts** for low-latency, synchronous inter-service communication.

### API Architecture Layers

```
                                  [ External Clients ]
          (React / Vite Web | React Native Mobile | External ERPs / POS)
                                          │
                                          ▼
                         [ Cloudflare WAF & Edge CDN ]
                                          │
                                          ▼
                       [ Spring Cloud Gateway Cluster ]
      (JWT Authentication Filter | Redis Rate Limiting | Tenant Resolver)
                                          │
                  ┌───────────────────────┼───────────────────────┐
                  │ HTTP/REST (JSON)      │ HTTP/REST (JSON)      │ HTTP/REST (JSON)
                  ▼                       ▼                       ▼
          ┌───────────────┐       ┌───────────────┐       ┌───────────────┐
          │ Party Service │       │Catalog Service│       │ Order Service │
          └───────┬───────┘       └───────┬───────┘       └───────┬───────┘
                  │                       │                       │
                  └───────────────────────┼───────────────────────┘
                                          │ gRPC (Protobuf 3)
                                          ▼
                          [ Inter-Service Mesh / gRPC ]
```

---

## 2. API Gateway & Spring Cloud Gateway Configuration

The API Gateway acts as the single point of entry, executing centralized JWT validation, tenant context injection, rate limiting, and circuit breaking via Resilience4j.

### `application.yml` (Spring Cloud Gateway Production Configuration)

```yaml
server:
  port: 8080

spring:
  application:
    name: api-gateway
  cloud:
    gateway:
      discovery:
        locator:
          enabled: true
          lower-case-service-id: true
      default-filters:
        - name: RequestRateLimiter
          args:
            rate-limiter: "#{@redisRateLimiter}"
            key-resolver: "#{@tenantAndUserKeyResolver}"
        - name: CircuitBreaker
          args:
            name: defaultCircuitBreaker
            fallbackUri: forward:/fallback/service-unavailable
        - RemoveRequestHeader: Cookie

      routes:
        # -------------------------------------------------------------------
        # Auth & Identity Management Service Route
        # -------------------------------------------------------------------
        - id: auth-service
          uri: lb://auth-identity-service
          predicates:
            - Path=/api/v1/auth/**, /api/v1/oauth2/**
          filters:
            - name: Retry
              args:
                retries: 3
                statuses: BAD_GATEWAY,SERVICE_UNAVAILABLE

        # -------------------------------------------------------------------
        # Party & Customer Domain Service Route
        # -------------------------------------------------------------------
        - id: party-service
          uri: lb://party-service
          predicates:
            - Path=/api/v1/parties/**, /api/v1/persons/**, /api/v1/party-groups/**
          filters:
            - name: JwtAuthenticationFilter
            - name: TenantHeaderFilter

        # -------------------------------------------------------------------
        # Product Catalog Domain Service Route
        # -------------------------------------------------------------------
        - id: catalog-service
          uri: lb://catalog-service
          predicates:
            - Path=/api/v1/products/**, /api/v1/categories/**, /api/v1/catalog/**
          filters:
            - name: JwtAuthenticationFilter
            - name: TenantHeaderFilter

        # -------------------------------------------------------------------
        # Order Management Domain Service Route
        # -------------------------------------------------------------------
        - id: order-service
          uri: lb://order-service
          predicates:
            - Path=/api/v1/orders/**, /api/v1/cart/**, /api/v1/checkout/**
          filters:
            - name: JwtAuthenticationFilter
            - name: TenantHeaderFilter

        # -------------------------------------------------------------------
        # Marketing & CRM Automation Domain Service Route
        # -------------------------------------------------------------------
        - id: marketing-service
          uri: lb://marketing-service
          predicates:
            - Path=/api/v1/campaigns/**, /api/v1/segments/**, /api/v1/email-templates/**
          filters:
            - name: JwtAuthenticationFilter
            - name: TenantHeaderFilter

resilience4j:
  circuitbreaker:
    instances:
      defaultCircuitBreaker:
        slidingWindowSize: 20
        failureRateThreshold: 50
        waitDurationInOpenState: 10000ms
        permittedNumberOfCallsInHalfOpenState: 5
```

---

## 3. Security Architecture & Spring Security Filter Chain

Security is built on Spring Security 6 using JSON Web Tokens (JWT) signed via RSA-256 / ECDSA keys. Tokens carry claim attributes mapping to tenant ID, user party ID, assigned roles, and store boundaries.

### 3.1. Gateway Security Configuration (`SecurityConfig.java`)

```java
package com.globalcommerce.gateway.config;

import com.globalcommerce.gateway.security.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity http) {
        return http
            .csrf(ServerHttpSecurity.CsrfSpec::disable)
            .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
            .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
            .authorizeExchange(exchanges -> exchanges
                // Public Authentication Endpoints
                .pathMatchers("/api/v1/auth/login", "/api/v1/auth/register", "/api/v1/auth/refresh-token").permitAll()
                // Public Storefront Catalog Browsing
                .pathMatchers(HttpMethod.GET, "/api/v1/products/**", "/api/v1/categories/**").permitAll()
                // Actuator Health Checks
                .pathMatchers("/actuator/health", "/actuator/info").permitAll()
                // Admin & Management Endpoints
                .pathMatchers("/api/v1/admin/**").hasAuthority("ROLE_SUPER_ADMIN")
                .pathMatchers("/api/v1/tenant-admin/**").hasAnyAuthority("ROLE_SUPER_ADMIN", "ROLE_TENANT_ADMIN")
                // All other API requests require valid JWT authentication
                .anyExchange().authenticated()
            )
            .addFilterAt(jwtAuthenticationFilter, SecurityWebFiltersOrder.AUTHENTICATION)
            .build();
    }
}
```

### 3.2. JWT Authentication & Tenant Context Filter (`JwtAuthenticationFilter.java`)

```java
package com.globalcommerce.gateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class JwtAuthenticationFilter implements WebFilter {

    @Value("${jwt.secret:9a2f8c4e1b7d5a0e3f8c1b4d9a2f8c4e1b7d5a0e3f8c1b4d9a2f8c4e1b7d5a0e}")
    private String jwtSecret;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return chain.filter(exchange);
        }

        String token = authHeader.substring(7);
        try {
            Claims claims = validateAndExtractClaims(token);
            String tenantId = claims.get("tenant_id", String.class);
            String partyId = claims.getSubject();
            
            @SuppressWarnings("unchecked")
            List<String> roles = claims.get("roles", List.class);

            List<SimpleGrantedAuthority> authorities = roles.stream()
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toList());

            UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(partyId, null, authorities);

            // Inject dynamic headers for downstream microservices
            ServerHttpRequest mutatedRequest = request.mutate()
                .header("X-Tenant-ID", tenantId)
                .header("X-Party-ID", partyId)
                .build();

            ServerWebExchange mutatedExchange = exchange.mutate().request(mutatedRequest).build();

            return chain.filter(mutatedExchange)
                .contextWrite(ReactiveSecurityContextHolder.withAuthentication(authentication));

        } catch (Exception e) {
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }
    }

    private Claims validateAndExtractClaims(String token) {
        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        return Jwts.parser()
            .verifyWith(key)
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }
}
```

---

## 4. RESTful API Specifications (OpenAPI 3.0 / Swagger)

### 4.1. Order Management REST Contract (`order-service-api.yaml`)

```yaml
openapi: 3.0.3
info:
  title: Global Commerce Platform - Order Management Service API
  version: 1.0.0
  description: API specification for order creation, status tracking, cart management, and checkout orchestration.

servers:
  - url: https://api.commerceplatform.com/api/v1
    description: Production Gateway

paths:
  /orders:
    post:
      summary: Submit New Order
      operationId: createOrder
      tags:
        - Orders
      parameters:
        - name: X-Tenant-ID
          in: header
          required: true
          schema:
            type: string
          description: Target Tenant UUID Context
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: '#/components/schemas/CreateOrderRequest'
      responses:
        '201':
          description: Order Successfully Created & Placed
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/OrderResponse'
        '400':
          $ref: '#/components/responses/400BadRequest'
        '409':
          description: Inventory Allocation Failure / Insufficient Stock
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/ErrorResponse'

  /orders/{orderId}:
    get:
      summary: Retrieve Order Details
      operationId: getOrderById
      tags:
        - Orders
      parameters:
        - name: orderId
          in: path
          required: true
          schema:
            type: string
      responses:
        '200':
          description: Detailed Order Payload
          content:
            application/json:
              schema:
                $ref: '#/components/schemas/OrderResponse'
        '404':
          description: Order Not Found

components:
  schemas:
    CreateOrderRequest:
      type: object
      required:
        - productStoreId
        - placedByPartyId
        - currencyUom
        - items
        - shippingAddressId
        - paymentMethodId
      properties:
        productStoreId:
          type: string
          example: "STORE-1002"
        placedByPartyId:
          type: string
          example: "PARTY-88123"
        currencyUom:
          type: string
          example: "USD"
        shippingAddressId:
          type: string
          example: "ADDR-4412"
        paymentMethodId:
          type: string
          example: "PM-VISA-99"
        items:
          type: array
          items:
            $ref: '#/components/schemas/OrderItemRequest'

    OrderItemRequest:
      type: object
      required:
        - productId
        - quantity
        - unitPrice
      properties:
        productId:
          type: string
          example: "PROD-9001"
        quantity:
          type: number
          format: double
          example: 2.0
        unitPrice:
          type: number
          format: double
          example: 49.99

    OrderResponse:
      type: object
      properties:
        orderId:
          type: string
          example: "ORD-2026-00912"
        statusId:
          type: string
          example: "ORDER_CREATED"
        grandTotal:
          type: number
          format: double
          example: 107.98
        createdDate:
          type: string
          format: date-time
        items:
          type: array
          items:
            $ref: '#/components/schemas/OrderItemResponse'

    OrderItemResponse:
      type: object
      properties:
        orderItemSeqId:
          type: integer
          example: 1
        productId:
          type: string
        quantity:
          type: number
        unitPrice:
          type: number

    ErrorResponse:
      type: object
      properties:
        errorCode:
          type: string
          example: "ERR_INVENTORY_UNAVAILABLE"
        message:
          type: string
          example: "Product PROD-9001 has insufficient ATP stock."
        timestamp:
          type: string
          format: date-time

  responses:
    400BadRequest:
      description: Invalid Payload Request Format
      content:
        application/json:
          schema:
            $ref: '#/components/schemas/ErrorResponse'
```

---

## 5. High-Throughput Inter-Service gRPC Specifications

For low-latency communication between the Order Orchestration Service and Inventory Service during high-concurrency checkout sagas, gRPC over HTTP/2 is enforced.

### 5.1. Inventory gRPC Contract (`inventory_service.proto`)

```protobuf
syntax = "proto3";

package com.globalcommerce.inventory.v1;

option java_multiple_files = true;
option java_package = "com.globalcommerce.inventory.v1";
option java_outer_classname = "InventoryServiceProto";

// Inventory Service definition for inter-service gRPC execution
service InventoryService {
  rpc ReserveInventory (ReserveInventoryRequest) returns (ReserveInventoryResponse);
  rpc ReleaseInventory (ReleaseInventoryRequest) returns (ReleaseInventoryResponse);
  rpc GetAvailableToPromise (GetAtpRequest) returns (GetAtpResponse);
}

message ReserveInventoryRequest {
  string tenant_id = 1;
  string order_id = 2;
  repeated InventoryItemReservation items = 3;
}

message InventoryItemReservation {
  string product_id = 1;
  string facility_id = 2;
  double quantity = 3;
}

message ReserveInventoryResponse {
  bool is_successful = 1;
  string reservation_id = 2;
  string error_message = 3;
  repeated UnreservedItem failed_items = 4;
}

message UnreservedItem {
  string product_id = 1;
  double requested_quantity = 2;
  double available_quantity = 3;
}

message ReleaseInventoryRequest {
  string tenant_id = 1;
  string reservation_id = 2;
  string reason = 3;
}

message ReleaseInventoryResponse {
  bool is_successful = 1;
  string message = 2;
}

message GetAtpRequest {
  string tenant_id = 1;
  string product_id = 2;
  string facility_id = 3;
}

message GetAtpResponse {
  string product_id = 1;
  double quantity_on_hand = 2;
  double available_to_promise = 3;
}
```

---

## 6. Rate-Limiting & Versioning Strategy

1. **API Versioning Standard**: URL Path Versioning (`/api/v1/`, `/api/v2/`). Breaking schema changes require a major version increment.
2. **Rate Limiting Policies**: Managed via Redis Token Bucket algorithm dynamically configured per Tenant Tier:
   - **Tier 1 (SMB)**: 100 requests/sec limit per IP.
   - **Tier 2 (Mid-Market)**: 1,000 requests/sec per tenant domain.
   - **Tier 3 (Enterprise)**: Dedicated Gateway instance with 10,000+ requests/sec custom SLA.
3. **Deprecation Notice Headers**: Deprecated API responses include `Deprecation: true` and `Link: </api/v2/orders>; rel="successor-version"`.
