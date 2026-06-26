# LankaCart — Backend Services Implementation Guide

> **Project:** LankaCart E-Commerce Platform  
> **Architecture:** Java Spring Boot Microservices  
> **Java Version:** 17  
> **Spring Boot:** 3.2.12 | **Spring Cloud:** 2023.0.3  
> **Build Tool:** Gradle (multi-module)  
> **Last Updated:** 2026-06-26

---

## Table of Contents

1. [Architecture Overview](#1-architecture-overview)
2. [Technology Stack](#2-technology-stack)
3. [Project Structure](#3-project-structure)
4. [API Gateway](#4-api-gateway-port-8086)
5. [User Service](#5-user-service-port-8081)
6. [Product Service](#6-product-service-port-8082)
7. [Order Service](#7-order-service-port-8083)
8. [Inventory Service](#8-inventory-service-port-8084)
9. [Cross-Cutting Concerns](#9-cross-cutting-concerns)
10. [Inter-Service Communication](#10-inter-service-communication)
11. [Authentication & Security Flow](#11-authentication--security-flow)
12. [Database Configuration](#12-database-configuration)
13. [API Reference Summary](#13-api-reference-summary)
14. [Known Issues & Gaps](#14-known-issues--gaps)

---

## 1. Architecture Overview

LankaCart follows a **microservices architecture** with 5 backend modules (1 gateway + 4 domain services) and 1 React frontend:

```
┌─────────────────────────────────────────────────────────┐
│                    React Frontend                        │
│              (Port 5173 — Vite + TypeScript)            │
└──────────────────────┬──────────────────────────────────┘
                       │ HTTP
                       ▼
┌─────────────────────────────────────────────────────────┐
│                   API Gateway                            │
│                   Port 8086                              │
│   • JWT validation (global filter)                       │
│   • Request routing                                      │
│   • CORS handling                                        │
│   • Correlation ID generation                            │
│   • Swagger aggregation                                  │
└────┬──────────┬──────────────┬────────────────┬─────────┘
     │          │              │                │
     ▼          ▼              ▼                ▼
┌────────┐ ┌─────────┐ ┌──────────┐ ┌──────────────────┐
│  User  │ │ Product │ │  Order   │ │    Inventory     │
│ :8081  │ │  :8082  │ │  :8083   │ │      :8084       │
└────┬───┘ └────┬────┘ └────┬─────┘ └────────┬─────────┘
     │          │           │  RestTemplate   │
     │          │           └────────────────►│
     │          │           └────────────────►│ (user-service)
     │          │           └────────────────►│ (product-service)
     ▼          ▼           ▼                ▼
┌──────────────────────────────────────────────────┐
│                  PostgreSQL                       │
│  user_service_db | product_service_db |           │
│  order_service_db | inventory_service_db          │
└──────────────────────────────────────────────────┘
```

**Key Principles:**
- Each service owns its own isolated PostgreSQL database (no shared schema)
- All external traffic enters through the API Gateway only
- JWT tokens are validated at the gateway and propagated downstream
- Services communicate with each other via synchronous HTTP (RestTemplate)

---

## 2. Technology Stack

| Layer | Technology | Version |
|-------|-----------|---------|
| Language | Java | 17 |
| Framework | Spring Boot | 3.2.12 |
| Gateway | Spring Cloud Gateway | 2023.0.3 (reactive) |
| Security | Spring Security + JJWT | 0.12.6 |
| Persistence | Spring Data JPA + Hibernate | (Boot-managed) |
| Database | PostgreSQL | latest |
| API Docs | SpringDoc OpenAPI | 2.5.0 |
| Boilerplate | Lombok | (Boot-managed) |
| Build | Gradle | multi-module |
| Frontend | React 18 + TypeScript + Vite | — |

---

## 3. Project Structure

```
LankaCart/
├── settings.gradle              ← Module declarations
├── build.gradle                 ← Root: shared dependencies for all subprojects
├── gradle.properties            ← Gradle properties
├── api-gateway/                 ← Spring Cloud Gateway (reactive/WebFlux)
├── user-service/                ← User management + JWT issuance
├── product-service/             ← Product catalog
├── order-service/               ← Order management + inter-service orchestration
├── inventory-service/           ← Stock/warehouse tracking
├── lankacart-frontend/          ← React frontend (not covered here)
├── start-all-services.bat       ← Windows batch start script
├── start-all-services.ps1       ← PowerShell start script
└── running_guidline.md          ← Developer setup guide
```

### Root `build.gradle` — Shared Dependencies

All subprojects inherit these common dependencies:

```gradle
subprojects {
    apply plugin: 'org.springframework.boot'
    apply plugin: 'java'
    apply plugin: 'io.spring.dependency-management'

    java { sourceCompatibility = JavaVersion.VERSION_17 }

    dependencies {
        implementation 'org.springframework.boot:spring-boot-starter-web'
        implementation 'org.springdoc:springdoc-openapi-starter-webmvc-ui:2.5.0'
        compileOnly 'org.projectlombok:lombok'
        annotationProcessor 'org.projectlombok:lombok'
        testImplementation 'org.springframework.boot:spring-boot-starter-test'
    }
}
```

> **Note:** `api-gateway` overrides this by excluding `spring-boot-starter-web` (uses WebFlux instead).

---

## 4. API Gateway (Port 8086)

**Module path:** `api-gateway/`  
**Stack:** Spring Cloud Gateway (reactive/WebFlux) — NOT a traditional servlet app  
**Role:** Single entry point for all clients; handles JWT validation, routing, CORS, logging, and Swagger aggregation.

### 4.1 Package Structure

```
com.lankacart.apigateway/
├── ApiGatewayApplication.java
├── config/
│   ├── CorsConfig.java              ← Reactive CORS filter
│   └── OpenApiConfig.java           ← Gateway OpenAPI metadata
├── controller/
│   ├── AggregatedOpenApiController.java  ← Merges all service Swagger specs
│   └── GatewayController.java           ← Health/routes/info endpoints
├── exception/
│   └── ApiErrorResponse.java        ← Error response record
└── filter/
    ├── JwtAuthFilter.java           ← Global JWT validation filter (order=-1)
    └── RequestLoggingFilter.java    ← Global request logger (order=-2)
```

### 4.2 Dependencies (build.gradle)

```gradle
configurations {
    implementation.exclude module: 'spring-boot-starter-web'  // Must use reactive stack
}
dependencies {
    implementation 'org.springframework.cloud:spring-cloud-starter-gateway'
    implementation 'org.springdoc:springdoc-openapi-starter-webflux-ui:2.5.0'
    implementation 'io.jsonwebtoken:jjwt-api:0.12.6'
    runtimeOnly  'io.jsonwebtoken:jjwt-impl:0.12.6'
    runtimeOnly  'io.jsonwebtoken:jjwt-jackson:0.12.6'
}
```

### 4.3 Route Configuration (application.properties)

```properties
server.port=8086
spring.application.name=api-gateway
jwt.secret=lankacart-jwt-secret-key-for-hs256-algorithm-minimum-256bits

# Route definitions
spring.cloud.gateway.routes[0].id=auth-service
spring.cloud.gateway.routes[0].uri=http://localhost:8081
spring.cloud.gateway.routes[0].predicates[0]=Path=/auth/**

spring.cloud.gateway.routes[1].id=user-service
spring.cloud.gateway.routes[1].uri=http://localhost:8081
spring.cloud.gateway.routes[1].predicates[0]=Path=/users/**

spring.cloud.gateway.routes[2].id=product-service
spring.cloud.gateway.routes[2].uri=http://localhost:8082
spring.cloud.gateway.routes[2].predicates[0]=Path=/products/**

spring.cloud.gateway.routes[3].id=order-service
spring.cloud.gateway.routes[3].uri=http://localhost:8083
spring.cloud.gateway.routes[3].predicates[0]=Path=/orders/**

spring.cloud.gateway.routes[4].id=inventory-service
spring.cloud.gateway.routes[4].uri=http://localhost:8084
spring.cloud.gateway.routes[4].predicates[0]=Path=/inventory/**

# Downstream service base URLs (used by AggregatedOpenApiController)
services.user.base-url=http://localhost:8081
services.product.base-url=http://localhost:8082
services.order.base-url=http://localhost:8083
services.inventory.base-url=http://localhost:8084
services.gateway.base-url=http://localhost:8086
```

### 4.4 Filters

#### JwtAuthFilter (Global, Order = -1)

This is the most critical security component. It runs before every request.

```
Request arrives at Gateway
        │
        ▼
Is path public? ──Yes──► Forward to downstream service
        │
       No
        │
        ▼
Extract Authorization header
        │
Is Bearer token present? ──No──► 401 Unauthorized
        │
       Yes
        │
        ▼
Validate JWT signature + expiry
        │
Invalid? ──Yes──► 401 Unauthorized
        │
       No
        │
        ▼
Inject X-User-Id and X-User-Role headers into request
        │
        ▼
Forward to downstream service
```

**Public paths (no token required):**

| Path | HTTP Method | Reason |
|------|------------|--------|
| `/auth/login` | Any | Login endpoint |
| `/auth/register` | Any | Registration endpoint |
| `/api-docs/**` | Any | OpenAPI documentation |
| `/swagger-ui/**` | Any | Swagger UI |
| `/webjars/**` | Any | Static Swagger assets |
| `/gateway/**` | Any | Gateway health/info |
| `/products/**` | GET only | Public product browsing |

**Implementation class:** `filter/JwtAuthFilter.java`
- Implements `GlobalFilter`, `Ordered` (order = -1)
- Uses JJWT 0.12.6 to parse and verify HS256 tokens
- Injects `X-User-Id` and `X-User-Role` as mutated request headers

#### RequestLoggingFilter (Global, Order = -2)

Runs before JwtAuthFilter. Generates a correlation ID and logs every request.

- Generates `X-Correlation-Id` (UUID) if not present in request
- Logs format: `cid=<id> method=<GET/POST> path=</...> status=<200> durationMs=<N>`

### 4.5 Controllers

#### GatewayController

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/gateway/health` | GET | Returns `{ status: "UP" }` |
| `/gateway/routes` | GET | Lists all configured routes with predicates |
| `/gateway/info` | GET | Returns gateway version and registered services |

#### AggregatedOpenApiController

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/api-docs/aggregated` | GET | Merges OpenAPI JSON from all 4 services into one spec |

Uses WebClient to fetch `/api-docs` from each downstream service and merges `paths` and `components.schemas` into a single OpenAPI document.

### 4.6 CORS Configuration

**File:** `config/CorsConfig.java`

```java
@Bean
public CorsWebFilter corsWebFilter() {
    // Allows all origins, all headers, all methods
    // Credentials enabled
}
```

Uses reactive `CorsWebFilter` (not servlet `CorsConfiguration`) because the gateway is WebFlux-based.

### 4.7 Error Response

```java
record ApiErrorResponse(
    String timestamp,   // ISO-8601
    int status,         // HTTP status code
    String error,       // HTTP status text
    String message,     // Human-readable description
    String path         // Request path
)
```

---

## 5. User Service (Port 8081)

**Module path:** `user-service/`  
**Role:** User registration, login, JWT token issuance, and user CRUD operations.

### 5.1 Package Structure

```
com.lankacart.userservice/
├── UserServiceApplication.java
├── config/
│   ├── CorsConfig.java
│   ├── JwtAuthenticationFilter.java   ← Local JWT filter (OncePerRequestFilter)
│   ├── OpenApiConfig.java
│   ├── RequestLoggingFilter.java
│   └── SecurityConfig.java            ← Spring Security configuration
├── controller/
│   ├── AuthController.java            ← /auth/login, /auth/register
│   └── UserController.java            ← /users CRUD
├── dto/
│   ├── AuthRequest.java
│   ├── AuthResponse.java
│   ├── ErrorResponse.java
│   └── RegisterRequest.java
├── entity/
│   └── User.java
├── exception/
│   ├── ApiErrorResponse.java
│   └── GlobalExceptionHandler.java
├── repository/
│   └── UserRepository.java
├── service/
│   └── AuthService.java
└── util/
    └── JwtUtil.java
```

### 5.2 Dependencies (build.gradle)

```gradle
dependencies {
    implementation 'org.springframework.boot:spring-boot-starter-data-jpa'
    implementation 'org.springframework.boot:spring-boot-starter-security'
    implementation 'org.postgresql:postgresql'
    implementation 'io.jsonwebtoken:jjwt-api:0.12.6'
    runtimeOnly  'io.jsonwebtoken:jjwt-impl:0.12.6'
    runtimeOnly  'io.jsonwebtoken:jjwt-jackson:0.12.6'
}
```

### 5.3 Configuration (application.properties)

```properties
server.port=8081
spring.application.name=user-service

spring.datasource.url=jdbc:postgresql://localhost:5432/user_service_db
spring.datasource.username=postgres
spring.datasource.password=postgres
spring.datasource.driver-class-name=org.postgresql.Driver

spring.jpa.hibernate.ddl-auto=create-drop      # WARNING: data lost on restart
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect
spring.jpa.properties.hibernate.format_sql=true

jwt.secret=lankacart-jwt-secret-key-for-hs256-algorithm-minimum-256bits
jwt.expiration=86400000    # 24 hours in milliseconds

springdoc.api-docs.path=/api-docs
springdoc.swagger-ui.path=/swagger-ui.html
```

### 5.4 Entity — User

**File:** `entity/User.java`  
**Table:** `users`

| Field | Type | Constraints | Notes |
|-------|------|-------------|-------|
| `id` | Long | PK, auto-increment | — |
| `username` | String | NOT NULL, UNIQUE | Login identifier |
| `email` | String | NOT NULL | — |
| `firstName` | String | NOT NULL | — |
| `lastName` | String | NOT NULL | — |
| `password` | String | NOT NULL | BCrypt-encoded |
| `phoneNumber` | String | nullable | E.g. `+94771234567` |
| `role` | String | NOT NULL, default `"CUSTOMER"` | Values: `CUSTOMER`, `ADMIN` |

### 5.5 Repository — UserRepository

```java
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
}
```

### 5.6 Service — AuthService

**File:** `service/AuthService.java`

#### `login(AuthRequest request) → AuthResponse`
1. Calls `userRepository.findByUsername(request.username)` — throws 401 if not found
2. Validates password using `BCryptPasswordEncoder.matches()` — throws 401 if mismatch
3. Generates JWT token via `JwtUtil.generateToken(username, role)`
4. Returns `AuthResponse` with token + user fields

#### `register(RegisterRequest request) → AuthResponse`
1. Checks if username already exists — throws 409 CONFLICT if so
2. Creates new `User` with default role `"CUSTOMER"`
3. Encodes password with `BCryptPasswordEncoder`
4. Saves user to database
5. Generates JWT token and returns `AuthResponse`

### 5.7 JWT Utility — JwtUtil

**File:** `util/JwtUtil.java`

| Method | Signature | Description |
|--------|-----------|-------------|
| `generateToken` | `(String username, String role) → String` | Creates HS256 JWT, 24h expiry, claims: `sub=username`, `role=role` |
| `extractClaims` | `(String token) → Claims` | Parses and validates token; throws on invalid/expired |
| `isValid` | `(String token) → boolean` | Returns `true` if token is parseable and not expired |

**Algorithm:** HMAC-SHA256 (HS256)  
**Library:** JJWT 0.12.6

### 5.8 Security Configuration — SecurityConfig

**File:** `config/SecurityConfig.java`

```
Security chain:
  ┌─ CSRF: disabled
  ├─ Sessions: STATELESS
  ├─ Form login: disabled
  ├─ HTTP Basic: disabled
  ├─ Public:  /auth/login, /auth/register, /api-docs/**, /swagger-ui/**, /webjars/**, OPTIONS
  └─ Protected: all other paths → require JWT
```

- **Password encoder:** `BCryptPasswordEncoder` (bean)
- **Unauthorized (401):** JSON response `"Unauthorized"`
- **Forbidden (403):** JSON response `"Forbidden"`

#### JwtAuthenticationFilter

**File:** `config/JwtAuthenticationFilter.java`  
Extends `OncePerRequestFilter`.

1. Skips filter for public paths and OPTIONS requests
2. Reads `Authorization: Bearer <token>` header
3. Validates token via `JwtUtil`
4. Extracts `username` and `role` from claims
5. Sets `UsernamePasswordAuthenticationToken` in `SecurityContextHolder` with granted authority `ROLE_<role>`

### 5.9 DTOs

#### AuthRequest
```json
{
  "username": "john_doe",
  "password": "secret123"
}
```

#### RegisterRequest
```json
{
  "username": "john_doe",
  "email": "john@example.com",
  "firstName": "John",
  "lastName": "Doe",
  "password": "secret123",
  "phoneNumber": "+94771234567"
}
```

#### AuthResponse
```json
{
  "token": "<JWT string>",
  "id": 1,
  "username": "john_doe",
  "email": "john@example.com",
  "firstName": "John",
  "lastName": "Doe",
  "role": "CUSTOMER"
}
```

### 5.10 Controllers

#### AuthController (`/auth`)

| Method | Path | Request Body | Response | Auth |
|--------|------|-------------|----------|------|
| POST | `/auth/login` | `AuthRequest` | `200 AuthResponse` \| `401 ApiErrorResponse` | Public |
| POST | `/auth/register` | `RegisterRequest` | `200 AuthResponse` \| `400/409 ApiErrorResponse` | Public |

#### UserController (`/users`)

| Method | Path | Request Body | Response | Auth |
|--------|------|-------------|----------|------|
| GET | `/users` | — | `List<User>` | Required |
| GET | `/users/{id}` | — | `200 User` \| `404` | Required |
| POST | `/users` | `User` | `User` (password auto-encoded) | Required |
| PUT | `/users/{id}` | `User` | `200 User` \| `404` | Required |
| DELETE | `/users/{id}` | — | `200 OK` \| `404` | Required |

### 5.11 Exception Handling — GlobalExceptionHandler

| Exception | HTTP Status | Notes |
|-----------|------------|-------|
| `MethodArgumentNotValidException` | 400 | Returns per-field validation errors |
| `HttpMessageNotReadableException` | 400 | "Malformed request body" |
| `MethodArgumentTypeMismatchException` | 400 | "Invalid value for parameter" |
| `ResponseStatusException` | (from exception) | Pass-through |
| `IllegalArgumentException` | 400 | — |
| `IllegalStateException` | 409 CONFLICT | — |
| `AccessDeniedException` | 403 | — |
| `Exception` (fallback) | 500 | Generic server error |

### 5.12 CORS Configuration

Allowed origins: `http://localhost:5173`, `http://localhost:8086`, `http://localhost:8080`, `http://localhost:8085`  
Allowed methods: GET, POST, PUT, DELETE, OPTIONS  
Credentials: enabled

---

## 6. Product Service (Port 8082)

**Module path:** `product-service/`  
**Role:** Product catalog — create, read, update, delete products. GET endpoints are public (no auth required).

### 6.1 Package Structure

```
com.lankacart.productservice/
├── ProductServiceApplication.java
├── config/
│   ├── CorsConfig.java
│   ├── OpenApiConfig.java
│   └── RequestLoggingFilter.java
├── controller/
│   └── ProductController.java
├── domain/
│   └── Product.java                 ← Entity class (in "domain" not "entity" package)
├── exception/
│   ├── ApiErrorResponse.java
│   └── GlobalExceptionHandler.java
└── repository/
    └── ProductRepository.java
```

> Product service has **no security layer** — JWT is validated at the API Gateway for protected routes. GET requests are public; POST/PUT/DELETE are protected at the gateway level.

### 6.2 Dependencies (build.gradle)

```gradle
dependencies {
    implementation 'org.springframework.boot:spring-boot-starter-data-jpa'
    implementation 'org.springframework.boot:spring-boot-starter-validation'
    runtimeOnly 'org.postgresql:postgresql'
}
```

### 6.3 Configuration (application.properties)

```properties
server.port=8082
spring.application.name=product-service

spring.datasource.url=jdbc:postgresql://localhost:5432/product_service_db
spring.datasource.username=postgres
spring.datasource.password=postgres
spring.datasource.driver-class-name=org.postgresql.Driver

spring.jpa.hibernate.ddl-auto=update    # Preserves data across restarts (different from other services)
spring.jpa.show-sql=false
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect
spring.jpa.properties.hibernate.format_sql=true

springdoc.api-docs.path=/api-docs
springdoc.swagger-ui.path=/swagger-ui.html
```

### 6.4 Entity — Product

**File:** `domain/Product.java`  
**Table:** `products`

| Field | Type | Constraints | Notes |
|-------|------|-------------|-------|
| `id` | Long | PK, auto-increment | — |
| `name` | String | NOT NULL, `@NotBlank` | — |
| `price` | BigDecimal | NOT NULL, `@NotNull @PositiveOrZero`, precision=12 scale=2 | — |
| `description` | String | nullable, max 2000 chars | — |

### 6.5 Repository — ProductRepository

```java
public interface ProductRepository extends JpaRepository<Product, Long> {
    // No custom queries — uses standard JPA methods only
}
```

### 6.6 Controller — ProductController

| Method | Path | Request Body | Response | Auth (at Gateway) |
|--------|------|-------------|----------|-------------------|
| GET | `/products` | — | `List<Product>` | Public |
| GET | `/products/{id}` | — | `200 Product` \| `404` | Public |
| POST | `/products` | `Product` (validated) | `201 Created` + Location header | Required |
| PUT | `/products/{id}` | `Product` (validated) | `200 Product` \| `404` | Required |
| DELETE | `/products/{id}` | — | `204 No Content` \| `404` | Required |

**POST** returns a `Location` header pointing to `/products/{id}` of the created resource.

### 6.7 OpenAPI Config

- Title: `"Product Service API"`
- Description: `"Product management endpoints"`

---

## 7. Order Service (Port 8083)

**Module path:** `order-service/`  
**Role:** Order lifecycle management. Contains inter-service orchestration logic (partially implemented).

### 7.1 Package Structure

```
com.lankacart.orderservice/
├── OrderServiceApplication.java
├── config/
│   ├── CorsConfig.java
│   ├── OpenApiConfig.java
│   ├── RequestLoggingFilter.java
│   └── RestTemplateConfig.java        ← Defines RestTemplate bean
├── controller/
│   └── OrderController.java
├── entity/
│   └── Order.java
├── exception/
│   ├── ApiErrorResponse.java
│   └── GlobalExceptionHandler.java
├── repository/
│   └── OrderRepository.java
└── service/
    └── OrderBusinessService.java      ← Orchestration logic (not wired to controller)
```

### 7.2 Dependencies (build.gradle)

```gradle
dependencies {
    implementation 'org.springframework.boot:spring-boot-starter-data-jpa'
    implementation 'org.postgresql:postgresql'
}
```

### 7.3 Configuration (application.properties)

```properties
server.port=8083
spring.application.name=order-service

spring.datasource.url=jdbc:postgresql://localhost:5432/order_service_db
spring.datasource.username=postgres
spring.datasource.password=postgres
spring.datasource.driver-class-name=org.postgresql.Driver

spring.jpa.hibernate.ddl-auto=create-drop   # WARNING: data lost on restart
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect
spring.jpa.properties.hibernate.format_sql=true

springdoc.api-docs.path=/api-docs
springdoc.swagger-ui.path=/swagger-ui.html
```

### 7.4 Entity — Order

**File:** `entity/Order.java`  
**Table:** `orders`

| Field | Type | Constraints | Notes |
|-------|------|-------------|-------|
| `id` | Long | PK, auto-increment | — |
| `userId` | Long | NOT NULL | References user (no FK constraint) |
| `productId` | Long | NOT NULL | References product (no FK constraint) |
| `quantity` | Integer | NOT NULL | — |
| `totalPrice` | BigDecimal | NOT NULL, precision=10 scale=2 | — |
| `status` | String | NOT NULL | E.g. `"PENDING"`, `"SHIPPED"`, `"DELIVERED"` |
| `orderDate` | LocalDateTime | NOT NULL | Set on creation |
| `shippingDate` | LocalDateTime | nullable | — |
| `shippingAddress` | String | nullable | — |

### 7.5 Repository — OrderRepository

```java
public interface OrderRepository extends JpaRepository<Order, Long> {
    // No custom queries
}
```

### 7.6 Service — OrderBusinessService

**File:** `service/OrderBusinessService.java`

> **Warning:** This service is defined but **not used** by `OrderController`. The controller injects `OrderRepository` directly. All the logic described below is dead code in the current state.

#### `createOrder(Order orderRequest, String authorizationHeader) → Order`

Intended orchestration flow:

```
1. Validate Authorization header present → 401 if missing
        │
        ▼
2. GET http://user-service:8081/users/{userId}
   → 400 "User not found" if 404
   → 403 "Unauthorized to access user" if 403
   → 502 "User service communication failure" on other errors
        │
        ▼
3. GET http://product-service:8082/products/{productId}
   → 400 "Product not found" if 404
   → 502 "Product service communication failure" on other errors
        │
        ▼
4. POST http://inventory-service:8084/inventory/product/{productId}/decrement?quantity={quantity}
   → 400 "Insufficient inventory" if fails
   → 502 "Inventory service communication failure" on other errors
        │
        ▼
5. Save Order with orderDate=now()
        │
        ▼
6. Return saved Order
   (On failure at step 5: POST /inventory/product/{productId}/increment to rollback)
```

**Inter-service URLs injected via `@Value`:**
- `services.user.base-url` → `http://localhost:8081`
- `services.product.base-url` → `http://localhost:8082`
- `services.inventory.base-url` → `http://localhost:8084`

**HTTP client:** `RestTemplate` (configured in `RestTemplateConfig.java`)  
All calls propagate the `Authorization: Bearer <token>` header.

### 7.7 Controller — OrderController

**Current implementation:** injects `OrderRepository` directly, bypassing `OrderBusinessService`.

| Method | Path | Request Body | Response | Auth (at Gateway) |
|--------|------|-------------|----------|-------------------|
| GET | `/orders` | — | `List<Order>` | Required |
| GET | `/orders/{id}` | — | `200 Order` \| `404` | Required |
| POST | `/orders` | `Order` | `Order` (orderDate=now set) | Required |
| PUT | `/orders/{id}` | `Order` | `200 Order` \| `404` | Required |
| DELETE | `/orders/{id}` | — | `200 OK` \| `404` | Required |

> **POST /orders** currently saves directly to DB without validating userId, productId, or inventory. The intended behavior (via `OrderBusinessService`) would validate all three.

### 7.8 RestTemplate Configuration

```java
@Configuration
public class RestTemplateConfig {
    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();   // Default, no timeouts configured
    }
}
```

---

## 8. Inventory Service (Port 8084)

**Module path:** `inventory-service/`  
**Role:** Warehouse/stock tracking for products.

### 8.1 Package Structure

```
com.lankacart.inventoryservice/
├── InventoryServiceApplication.java
├── config/
│   ├── CorsConfig.java
│   ├── OpenApiConfig.java
│   └── RequestLoggingFilter.java
├── controller/
│   └── InventoryController.java
├── entity/
│   └── Inventory.java
├── exception/
│   ├── ApiErrorResponse.java
│   └── GlobalExceptionHandler.java
└── repository/
    └── InventoryRepository.java
```

### 8.2 Dependencies (build.gradle)

```gradle
dependencies {
    implementation 'org.springframework.boot:spring-boot-starter-data-jpa'
    implementation 'org.postgresql:postgresql'
}
```

### 8.3 Configuration (application.properties)

```properties
server.port=8084
spring.application.name=inventory-service

spring.datasource.url=jdbc:postgresql://localhost:5432/inventory_service_db
spring.datasource.username=postgres
spring.datasource.password=postgres
spring.datasource.driver-class-name=org.postgresql.Driver

spring.jpa.hibernate.ddl-auto=create-drop   # WARNING: data lost on restart
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect
spring.jpa.properties.hibernate.format_sql=true

springdoc.api-docs.path=/api-docs
springdoc.swagger-ui.path=/swagger-ui.html
```

### 8.4 Entity — Inventory

**File:** `entity/Inventory.java`  
**Table:** `inventory`

| Field | Type | Constraints | Notes |
|-------|------|-------------|-------|
| `id` | Long | PK, auto-increment | — |
| `productId` | Long | NOT NULL | References product (no FK constraint) |
| `quantity` | Integer | NOT NULL | Stock count |
| `location` | String | NOT NULL | Physical location description |
| `status` | String | NOT NULL | E.g. `"AVAILABLE"`, `"OUT_OF_STOCK"` |
| `lastUpdated` | LocalDateTime | NOT NULL | Set on create/update |
| `supplier` | String | nullable | Supplier name |
| `warehouseCode` | String | nullable | Warehouse identifier |

### 8.5 Repository — InventoryRepository

```java
public interface InventoryRepository extends JpaRepository<Inventory, Long> {
    // No custom queries — missing findByProductId which would be needed for decrement/increment
}
```

### 8.6 Controller — InventoryController

| Method | Path | Request Body | Response | Auth (at Gateway) |
|--------|------|-------------|----------|-------------------|
| GET | `/inventory` | — | `List<Inventory>` | Required |
| GET | `/inventory/{id}` | — | `200 Inventory` \| `404` | Required |
| POST | `/inventory` | `Inventory` | `Inventory` (lastUpdated=now set) | Required |
| PUT | `/inventory/{id}` | `Inventory` | `200 Inventory` \| `404` | Required |
| DELETE | `/inventory/{id}` | — | `200 OK` \| `404` | Required |

**Missing endpoints** (expected by `OrderBusinessService` but not implemented):

| Method | Expected Path | Description |
|--------|-------------|-------------|
| POST | `/inventory/product/{productId}/decrement?quantity={qty}` | Reduce stock by qty |
| POST | `/inventory/product/{productId}/increment?quantity={qty}` | Restore stock by qty (rollback) |

---

## 9. Cross-Cutting Concerns

### 9.1 Request Logging Filter

Every service (including gateway) has a `RequestLoggingFilter` that:
1. Generates a `X-Correlation-Id` (UUID v4) if not already present in request
2. Logs every request on completion: `cid=<uuid> method=GET path=/products/1 status=200 durationMs=12`

The gateway's filter also propagates the correlation ID downstream. This enables tracing a single request across multiple services by searching for the same correlation ID in all service logs.

### 9.2 Exception Handling

All services share the same `GlobalExceptionHandler` pattern using `@RestControllerAdvice`:

```
Exception Type                         → HTTP Status
────────────────────────────────────────────────────
MethodArgumentNotValidException        → 400 (with field-level messages)
HttpMessageNotReadableException        → 400 "Malformed request body"
MethodArgumentTypeMismatchException    → 400 "Invalid value for parameter"
ResponseStatusException                → (whatever status it carries)
IllegalArgumentException               → 400
IllegalStateException                  → 409 CONFLICT
AccessDeniedException                  → 403
Exception (catch-all)                  → 500
```

All errors return an `ApiErrorResponse` record:

```json
{
  "timestamp": "2026-06-26T10:00:00.000Z",
  "status": 404,
  "error": "Not Found",
  "message": "Order not found with id: 99",
  "path": "/orders/99"
}
```

### 9.3 OpenAPI / Swagger

Each service exposes its own API documentation:

| Service | OpenAPI JSON | Swagger UI |
|---------|-------------|------------|
| user-service | `http://localhost:8081/api-docs` | `http://localhost:8081/swagger-ui.html` |
| product-service | `http://localhost:8082/api-docs` | `http://localhost:8082/swagger-ui.html` |
| order-service | `http://localhost:8083/api-docs` | `http://localhost:8083/swagger-ui.html` |
| inventory-service | `http://localhost:8084/api-docs` | `http://localhost:8084/swagger-ui.html` |
| gateway (aggregated) | `http://localhost:8086/api-docs/aggregated` | `http://localhost:8086/swagger-ui.html` |

The gateway's `AggregatedOpenApiController` fetches and merges all four service specs into a single document, visible through the gateway Swagger UI.

### 9.4 CORS Policy

All services allow cross-origin requests from:

| Origin | Purpose |
|--------|---------|
| `http://localhost:5173` | React frontend (Vite dev server) |
| `http://localhost:5174` | Alternative Vite port |
| `http://localhost:8086` | Gateway (same-server inter-service) |
| `http://localhost:8080` | Alternative dev port |
| `http://localhost:8085` | Alternative dev port |

All methods (GET, POST, PUT, DELETE, OPTIONS) and headers are allowed. Credentials (cookies/auth headers) are enabled.

---

## 10. Inter-Service Communication

Only **Order Service** makes calls to other services. All other services are independent.

```
Order Service ──RestTemplate──► User Service    (validate userId exists)
Order Service ──RestTemplate──► Product Service (validate productId exists)
Order Service ──RestTemplate──► Inventory Svc   (decrement/increment stock)
```

**Implementation details:**
- Uses Spring's `RestTemplate` (synchronous, blocking HTTP client)
- Authorization header is propagated: each downstream call includes `Authorization: Bearer <token>` from the original request
- No circuit breakers, no retries, no timeouts configured
- If a downstream service is unreachable, the call throws an exception which is caught and converted to `502 Bad Gateway`

**Note:** As documented in §7.6, `OrderBusinessService` is complete but not invoked. `OrderController` bypasses it entirely.

---

## 11. Authentication & Security Flow

### 11.1 Login Flow

```
Client ─POST /auth/login──► API Gateway
                                │ (public path — no JWT check)
                                ▼
                          User Service /auth/login
                                │
                          Verify username + bcrypt(password)
                                │
                          JwtUtil.generateToken(username, role)
                                │
                          ◄── AuthResponse { token, id, username, ... }
```

### 11.2 Authenticated Request Flow

```
Client ─GET /orders──► API Gateway
Authorization: Bearer <token>
        │
        ▼
JwtAuthFilter validates token:
  - Verifies HS256 signature
  - Checks expiry (24h)
        │
        ▼
Injects X-User-Id and X-User-Role headers
        │
        ▼
Routes to Order Service :8083
        │
        ▼
Order Service JwtAuthenticationFilter (local re-validation)
  - Extracts token from Authorization header
  - Validates again
  - Sets SecurityContext
        │
        ▼
OrderController.getOrders()
        │
        ▼
◄── List<Order>
```

### 11.3 JWT Token Structure

| Claim | Value | Notes |
|-------|-------|-------|
| `sub` | `username` | Subject — the authenticated user's username |
| `role` | `"CUSTOMER"` or `"ADMIN"` | Custom claim for RBAC |
| `iat` | (issued at) | Auto-set by JJWT |
| `exp` | `iat + 86400s` | 24 hours from issuance |

**Algorithm:** HS256  
**Secret:** `lankacart-jwt-secret-key-for-hs256-algorithm-minimum-256bits`  
**Library:** JJWT 0.12.6

### 11.4 Token Validation at Each Layer

| Layer | Validates JWT? | How |
|-------|---------------|-----|
| API Gateway | Yes | `JwtAuthFilter` (global filter, order=-1) — JJWT parser |
| User Service | Yes | `JwtAuthenticationFilter` (OncePerRequestFilter) |
| Product Service | No | Relies on gateway; no Spring Security dependency |
| Order Service | No | Relies on gateway; no Spring Security dependency |
| Inventory Service | No | Relies on gateway; no Spring Security dependency |

---

## 12. Database Configuration

### 12.1 Database Summary

| Service | Database Name | DDL Auto | Data Loss on Restart? |
|---------|--------------|----------|----------------------|
| user-service | `user_service_db` | `create-drop` | Yes |
| product-service | `product_service_db` | `update` | No |
| order-service | `order_service_db` | `create-drop` | Yes |
| inventory-service | `inventory_service_db` | `create-drop` | Yes |

> **Warning:** Three of four services use `create-drop` which drops and recreates the schema on every application restart. All data is lost. Only `product-service` uses `update` which preserves data.

### 12.2 Common DB Settings (all services)

```properties
spring.datasource.username=postgres
spring.datasource.password=postgres
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect
```

### 12.3 Database Setup (before starting services)

Create databases in PostgreSQL:

```sql
CREATE DATABASE user_service_db;
CREATE DATABASE product_service_db;
CREATE DATABASE order_service_db;
CREATE DATABASE inventory_service_db;
```

Hibernate creates tables automatically via `ddl-auto` on service startup.

---

## 13. API Reference Summary

### Authentication

| Method | Path (via Gateway) | Body | Auth | Description |
|--------|--------------------|------|------|-------------|
| POST | `/auth/login` | `{ username, password }` | No | Login, returns JWT |
| POST | `/auth/register` | `{ username, email, firstName, lastName, password, phoneNumber }` | No | Register new user |

### Users

| Method | Path (via Gateway) | Auth | Description |
|--------|--------------------|------|-------------|
| GET | `/users` | Required | List all users |
| GET | `/users/{id}` | Required | Get user by ID |
| POST | `/users` | Required | Create user |
| PUT | `/users/{id}` | Required | Update user |
| DELETE | `/users/{id}` | Required | Delete user |

### Products

| Method | Path (via Gateway) | Auth | Description |
|--------|--------------------|------|-------------|
| GET | `/products` | No | List all products |
| GET | `/products/{id}` | No | Get product by ID |
| POST | `/products` | Required | Create product |
| PUT | `/products/{id}` | Required | Update product |
| DELETE | `/products/{id}` | Required | Delete product |

### Orders

| Method | Path (via Gateway) | Auth | Description |
|--------|--------------------|------|-------------|
| GET | `/orders` | Required | List all orders |
| GET | `/orders/{id}` | Required | Get order by ID |
| POST | `/orders` | Required | Create order (no validation) |
| PUT | `/orders/{id}` | Required | Update order |
| DELETE | `/orders/{id}` | Required | Delete order |

### Inventory

| Method | Path (via Gateway) | Auth | Description |
|--------|--------------------|------|-------------|
| GET | `/inventory` | Required | List all inventory records |
| GET | `/inventory/{id}` | Required | Get inventory by ID |
| POST | `/inventory` | Required | Create inventory record |
| PUT | `/inventory/{id}` | Required | Update inventory record |
| DELETE | `/inventory/{id}` | Required | Delete inventory record |

### Gateway Management

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| GET | `/gateway/health` | No | Gateway health check |
| GET | `/gateway/routes` | No | List registered routes |
| GET | `/gateway/info` | No | Gateway info and services |
| GET | `/api-docs/aggregated` | No | Merged OpenAPI spec from all services |

---

## 14. Known Issues & Gaps

### Critical Bugs

| # | Issue | Impact |
|---|-------|--------|
| 1 | `OrderBusinessService` is never called by `OrderController` | Order creation saves directly to DB with no user/product/inventory validation |
| 2 | Inventory endpoints `/product/{id}/decrement` and `/product/{id}/increment` are not implemented | `OrderBusinessService` (if wired) would always get 404 from inventory service |

### Security Issues

| Issue | Risk |
|-------|------|
| JWT secret hardcoded in `application.properties` | Anyone with source access can forge tokens |
| Database credentials hardcoded (`postgres/postgres`) | Credential exposure if repo is public |
| No role-based access control enforced at endpoint level | Any authenticated user can call any protected endpoint |
| `create-drop` DDL on 3 services | Accidental data loss during development restarts |

### Missing Features

| Feature | Current State |
|---------|--------------|
| Service discovery (Eureka/Consul) | Not implemented — hardcoded `localhost` URLs |
| Circuit breakers (Resilience4j) | Not implemented — failure cascades |
| Message queuing (Kafka/RabbitMQ) | Not implemented — all calls are synchronous |
| Pagination on list endpoints | Not implemented — returns all records |
| Distributed tracing (Zipkin/Sleuth) | Partial — correlation IDs generated but not sent to tracing server |
| Rate limiting at gateway | Not implemented |
| Environment-specific config profiles | Not implemented — single `application.properties` |
| Docker / containerization | Not implemented |
| Input validation on Order/Inventory | Not implemented — raw entity accepted in request body |
| `findByProductId` in InventoryRepository | Not implemented — needed for stock decrement/increment |

---

*This document was generated from source code analysis of the LankaCart repository on 2026-06-26.*
