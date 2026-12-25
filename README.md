# Ecommerce Microservices Backend

A Java 21 & Spring Boot 3.5.x microservices backend for an e-commerce platform, built with a root Maven aggregator for one-click IntelliJ IDEA import while keeping every microservice standalone with its own `pom.xml`, configuration, security rules, and OpenAPI documentation.

> **Current Progress:** **Part 1 & Part 2 Complete** (`user-service`, `product-service` with Elasticsearch sync, and `cart-service` with MongoDB + Redis). Part 3 will be added on request.

## Implementation Roadmap

| Phase | Services & Tech | Status |
|-------|-----------------|--------|
| **Part 1** | `user-service` (Auth, JWT, RBAC, Profile, Password Reset), `product-service` (Categories, Products, Browse, Search), MySQL, Swagger/OpenAPI, Docker Compose, Postman | Completed |
| **Part 2** | `cart-service` (MongoDB + Redis caching + per-user JWT isolation), Elasticsearch fuzzy/partial/relevance search & real-time sync in `product-service` | Completed |
| **Part 3** | `order-service`, `payment-service`, Apache Kafka event workflows, `notification-service`, `api-gateway` (Spring Cloud Gateway) | Planned |

See [docs/architecture.md](docs/architecture.md) for the architecture diagram, ports, and security design.

## Project Structure

```text
Ecommerce-Microservices-Backend/
├── pom.xml                               # Root aggregator (auto-imports all services in IntelliJ)
├── docker-compose.yml                    # MySQL 8.0 + Part 1 services
├── .env.example                          # Environment variables template (no secrets)
├── .gitignore
├── README.md
├── database/
│   └── init-part1.sql                    # Creates ecommerce_user_db & ecommerce_product_db
├── docs/
│   └── architecture.md
├── postman/
│   └── Ecommerce-Part1.postman_collection.json
├── user-service/                         # Port 8081 — Auth, JWT, Profile, Password Reset
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/ecommerce/user/{config,controller,dto,entity,exception,repository,security,service}
│       ├── main/resources/{application.properties,application-local.properties}
│       └── test/
└── product-service/                      # Port 8082 — Categories, Products, Search
    ├── Dockerfile
    ├── pom.xml
    └── src/
        ├── main/java/com/ecommerce/product/{config,controller,dto,entity,exception,repository,security,service}
        ├── main/resources/{application.properties,application-local.properties}
        └── test/
```

## Quick Start in IntelliJ IDEA

1. Open **IntelliJ IDEA** → **File → Open** → select **`D:\Ecommerce-Microservices-Backend\pom.xml`** (or the folder itself).
2. Click **Open as Project** — IntelliJ automatically imports both `user-service` and `product-service`.
3. Verify **File → Project Structure → Project → SDK** is **JDK 21+** (JDK 25 also works; both services compile to Java 21 bytecode).
4. Generate one shared `JWT_SECRET` in PowerShell:
   ```powershell
   [Convert]::ToBase64String((1..48 | ForEach-Object { Get-Random -Minimum 0 -Maximum 256 }))
   ```
5. Create Run Configurations for `UserServiceApplication` and `ProductServiceApplication`:
   - **Option A (MySQL — Default Profile):**
     Run `database/init-part1.sql` in MySQL, then set environment variables on both services:
     - `DB_USERNAME=root`
     - `DB_PASSWORD=<your-mysql-password>`
     - `JWT_SECRET=<same-secret-for-both>`
     - *(Optional admin seed on `user-service` only)*: `APP_ADMIN_SEED_ENABLED=true`, `APP_ADMIN_EMAIL=admin@example.com`, `APP_ADMIN_PASSWORD=<strong-password>`
   - **Option B (Quick H2 Local Demo — No MySQL Password Needed):**
     Add **VM options**: `-Dspring.profiles.active=local` and set only `JWT_SECRET=<same-secret-for-both>`.
     *(Auto-seeds 3 categories & 4 products in `product-service`, and exposes password reset tokens in responses for testing.)*
6. Run both services and open Swagger UI:
   - User Service: http://localhost:8081/swagger-ui.html (`http://localhost:8081/actuator/health`)
   - Product Service: http://localhost:8082/swagger-ui.html (`http://localhost:8082/actuator/health`)

## Maven CLI Commands

```powershell
# Compile & test both services from root
mvn clean test

# Run individually with MySQL
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your-mysql-password"
$env:JWT_SECRET="your-strong-random-secret-at-least-32-chars"
mvn -f user-service/pom.xml spring-boot:run
mvn -f product-service/pom.xml spring-boot:run

# Or run quickly with H2 local profile
$env:JWT_SECRET="your-strong-random-secret-at-least-32-chars"
mvn -f user-service/pom.xml spring-boot:run "-Dspring-boot.run.profiles=local"
mvn -f product-service/pom.xml spring-boot:run "-Dspring-boot.run.profiles=local"
```

## Docker Compose

```bash
cp .env.example .env   # Fill in MYSQL_ROOT_PASSWORD and JWT_SECRET
docker compose up --build -d
docker compose down
```

## API Endpoints (Part 1)

### User Service (`http://localhost:8081`)

| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| `POST` | `/api/v1/auth/register` | Public | Register a new user (`ROLE_USER`) and return JWT |
| `POST` | `/api/v1/auth/login` | Public | Authenticate with email/password and return JWT |
| `POST` | `/api/v1/auth/forgot-password` | Public | Generate a time-limited single-use reset token (stored as SHA-256 hash) |
| `POST` | `/api/v1/auth/reset-password` | Public | Reset password using a valid token |
| `GET` | `/api/v1/users/me` | Authenticated | View current user profile |
| `PUT` | `/api/v1/users/me` | Authenticated | Update current user profile |
| `GET` | `/api/v1/users/{id}` | Owner or `ROLE_ADMIN` | View user profile by ID |
| `PUT` | `/api/v1/users/{id}` | Owner or `ROLE_ADMIN` | Update user profile by ID |
| `GET` | `/api/v1/users` | `ROLE_ADMIN` | List all users |
| `PATCH` | `/api/v1/users/{id}/role` | `ROLE_ADMIN` | Update a user's role |

### Product Service (`http://localhost:8082`)

| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| `GET` | `/api/v1/categories` | Public | List all categories |
| `GET` | `/api/v1/categories/{id}` | Public | Get category by ID |
| `GET` | `/api/v1/categories/slug/{slug}` | Public | Get category by slug |
| `POST` | `/api/v1/categories` | `ROLE_ADMIN` | Create a category |
| `PUT` | `/api/v1/categories/{id}` | `ROLE_ADMIN` | Update a category |
| `DELETE` | `/api/v1/categories/{id}` | `ROLE_ADMIN` | Delete an empty category |
| `GET` | `/api/v1/products` | Public | Paginated & sorted product list |
| `GET` | `/api/v1/products/{id}` | Public | Get product by ID |
| `GET` | `/api/v1/products/category/{categoryId}` | Public | Browse products by category |
| `GET` | `/api/v1/products/search` | Public | Search by `keyword`, `categoryId`, `minPrice`, `maxPrice` |
| `POST` | `/api/v1/products` | `ROLE_ADMIN` | Add a product |
| `PUT` | `/api/v1/products/{id}` | `ROLE_ADMIN` | Update a product (syncs Elasticsearch) |
| `DELETE` | `/api/v1/products/{id}` | `ROLE_ADMIN` | Delete a product (removes from Elasticsearch) |
| `GET` | `/api/v1/products/search/es` | Public | Fuzzy, partial & relevance-ranked Elasticsearch search |
| `POST` | `/api/v1/products/search/reindex` | `ROLE_ADMIN` | Rebuild Elasticsearch index from MySQL |

### Cart Service (`http://localhost:8083`)

| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| `GET` | `/api/v1/cart` | Authenticated | View current user's cart (Redis cache-aside + MongoDB) |
| `GET` | `/api/v1/cart/user/{userId}` | Owner or `ROLE_ADMIN` | View a user's cart (enforces isolation) |
| `POST` | `/api/v1/cart/items` | Authenticated | Add product to cart, recalculate subtotal/total, refresh cache |
| `PUT` | `/api/v1/cart/items/{productId}` | Authenticated | Update quantity, recalculate totals, refresh cache |
| `DELETE` | `/api/v1/cart/items/{productId}` | Authenticated | Remove product, recalculate totals, refresh cache |
| `DELETE` | `/api/v1/cart` | Authenticated | Clear cart and evict Redis cache |

Import `postman/Ecommerce-Part1.postman_collection.json` and `postman/Ecommerce-Part2.postman_collection.json` into Postman to test every endpoint.

## Uploading to GitHub

```powershell
cd "D:\Ecommerce-Microservices-Backend"
git init
git add .
git status   # Confirm .env, target/, and .idea/ are NOT staged
git commit -m "Implement Part 1: User Management and Product Catalog services"
git branch -M main
git remote add origin https://github.com/<your-username>/Ecommerce-Microservices-Backend.git
git push -u origin main
```

Never commit `.env`, database passwords, `JWT_SECRET`, or SMTP credentials.
