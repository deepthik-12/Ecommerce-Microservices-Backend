# Architecture Documentation

## Overview

`Ecommerce-Microservices-Backend` is a modular Java 21 & Spring Boot 3.5.x microservices backend. A root aggregator `pom.xml` lets IntelliJ IDEA auto-import every service immediately, while each microservice retains its own standalone `pom.xml` inheriting from `spring-boot-starter-parent`.

## System Architecture

```mermaid
flowchart LR
    Client["Client / Postman / Frontend"] --> GW["api-gateway :8080 (Part 3)"]
    GW --> US["user-service :8081 (Part 1)"]
    GW --> PS["product-service :8082 (Part 1)"]
    GW --> CS["cart-service :8083 (Part 2)"]
    GW --> OS["order-service :8084 (Part 3)"]
    GW --> PAY["payment-service :8085 (Part 3)"]
    GW --> NS["notification-service :8086 (Part 3)"]

    US --> MySQLU[("MySQL: ecommerce_user_db")]
    PS --> MySQLP[("MySQL: ecommerce_product_db")]
    PS -.-> ES[("Elasticsearch (Part 2)")]
    CS -.-> Mongo[("MongoDB (Part 2)")]
    CS -.-> Redis[("Redis Cache (Part 2)")]
    OS -.-> MySQLO[("MySQL: ecommerce_order_db")]
    PAY -.-> MySQLPAY[("MySQL: ecommerce_payment_db")]
    OS -.-> Kafka[["Apache Kafka (Part 3)"]]
    PAY -.-> Kafka
    US -.-> Kafka
    Kafka -.-> NS
```

Solid lines indicate **Part 1** components; dashed lines indicate **Parts 2 & 3**.

## Service Catalog & Ports

| Service | Port | Data Store | Status | Responsibility |
|---------|------|------------|--------|----------------|
| `user-service` | `8081` | MySQL (`ecommerce_user_db`) | Part 1 Complete | Registration, login, JWT issuance, RBAC, profile management, time-limited password reset |
| `product-service` | `8082` | MySQL (`ecommerce_product_db`) | Part 1 Complete | Categories CRUD, products CRUD, browse by category, paginated keyword/price search |
| `cart-service` | `8083` | MongoDB + Redis | Part 2 Complete | Persistent shopping cart with Redis caching (TTL expiration) and strict per-user isolation |
| `product-service` | `8082` | MySQL + Elasticsearch | Part 1 & 2 Complete | Categories CRUD, products CRUD, browse, JPA & fuzzy/typo-tolerant Elasticsearch search |
| `order-service` | `8084` | MySQL (`ecommerce_order_db`) | Part 3 Planned | Order lifecycle management, status tracking, cancellation |
| `payment-service` | `8085` | MySQL (`ecommerce_payment_db`) | Part 3 Planned | Sandbox payment processing, verification, receipts, refunds |
| `notification-service` | `8086` | Kafka consumer + SMTP | Part 3 Planned | Asynchronous email notifications |
| `api-gateway` | `8080` | Stateless | Part 3 Planned | Unified Spring Cloud Gateway routing & JWT edge verification |

## Security Model (Part 1)

- **Password Hashing:** `BCryptPasswordEncoder` (default strength 10).
- **Stateless Auth:** HMAC-SHA256 JWT tokens signed with shared `JWT_SECRET` (minimum 32 bytes).
- **Claims:** `sub` (email), `userId`, `name`, `role` (`ROLE_USER` / `ROLE_ADMIN`), `iat`, `exp`.
- **Cross-Service Verification:** `product-service` validates tokens issued by `user-service` using the same `JWT_SECRET`.
- **RBAC:**
  - `user-service`: `/api/v1/auth/**` public; `/api/v1/users/me` authenticated; `/api/v1/users/{id}` owner or `ROLE_ADMIN`; `GET /api/v1/users` & `PATCH /api/v1/users/{id}/role` `ROLE_ADMIN` only.
  - `product-service`: `GET /api/v1/products/**` and `GET /api/v1/categories/**` public; all write operations (`POST`, `PUT`, `DELETE`) require `ROLE_ADMIN`.
- **Password Reset Tokens:** Generated via `SecureRandom`, stored as SHA-256 hash only, time-limited (default 15 minutes), single-use, previous unused tokens invalidated on re-request.

## Package Layout

```text
src/main/java/com/ecommerce/<service>/
├── config/       # OpenAPI, optional seeders, configuration beans
├── controller/   # REST controllers & request validation
├── dto/          # Request/response payloads
├── entity/       # JPA entities & enums
├── exception/    # Custom exceptions & global @RestControllerAdvice
├── repository/   # Spring Data JPA repositories
├── security/     # JWT, Spring Security filter chain, JSON 401/403 handlers
└── service/      # Business logic & transaction boundaries
```
