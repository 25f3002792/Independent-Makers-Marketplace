# Independent Makers Marketplace

## Overview

Independent Makers Marketplace is a Spring Boot backend API designed for independent makers to showcase and sell handmade products. The project is developed incrementally toward a complete marketplace platform. The current implementation establishes the seller and product foundation, request validation, database-level pagination, centralized error handling, and native PostgreSQL persistence with Flyway migrations; commerce workflows such as pricing, carts, checkout, and fulfilment are planned for later milestones.

## Project Status

### Lab 02 — Completed
- `SellerProfile` and `Product` modules with full REST APIs.
- DTO-based request and response contracts (entities are never exposed directly).
- Persistent seller-product (`@ManyToOne` / `@OneToMany`) relationships.
- Case-insensitive exact tag searches for sellers and products.
- Case-insensitive unique contact emails.

### Lab 03 — Implemented
- Request DTO and parameter validation using Jakarta Bean Validation and custom `@TrimmedSize` constraints.
- Strict `PATCH` semantics distinguishing omitted fields from explicit JSON `null`.
- Database-level pagination via Spring Data `Page` / `Pageable` sorted by `id` ascending.
- Domain-specific custom exceptions (`SellerProfileNotFoundException`, `ProductNotFoundException`, `DuplicateSellerProfileEmailException`, `InvalidRequestException`).
- Centralized exception handling via `@RestControllerAdvice` (`GlobalExceptionHandler`).
- Consistent `ErrorResponse` JSON contract across error cases.
- Database-enforced case-insensitive email uniqueness (`normalized_email` + named unique constraint).

### Additional Implemented Improvements
- Migration to native PostgreSQL with versioned Flyway schema migrations (`ddl-auto=validate`).
- Separate development (`imm_db`) and test (`imm_test_db`) databases with dedicated non-superuser roles.
- Transactional integrity with pre-mutation validation and `saveAndFlush` constraint translation.
- Concurrent duplicate-email conflict protection and integration test coverage.
- Startup safety guard (`TestDatabaseSafetyInitializer`) preventing tests from running against non-test databases.

## Technology Stack

| Component | Version / Detail |
| --- | --- |
| Java | 21 |
| Spring Boot | 4.2.1 (Web MVC, Data JPA, Validation, Flyway) |
| Hibernate ORM | 7.4.18.Final |
| Jackson | 3 |
| Flyway | 12.11.0 (`flyway-database-postgresql`) |
| Database | Native PostgreSQL 19 |
| Build Tool | Maven 3.10.2 (Maven Wrapper 3.3.4) |
| Testing | JUnit 5, Spring Boot Test, MockMvc |

## Architecture

The application follows a layered architecture:

- **Controller layer:** Exposes `/api/profiles` and `/api/listings`, binds request DTOs, and enforces `@Valid`, `@Positive`, `@TrimmedSize`, `@Min`, and `@Max` parameter validation.
- **Service layer:** Manages transactional boundaries (`@Transactional`, `readOnly = true` for reads), validates inputs and related owners before entity mutation, executes email conflict translation, and maps entities to response DTOs.
- **Repository layer:** Spring Data JPA interfaces (`SellerProfileRepository`, `ProductRepository`) with JPQL queries for case-insensitive email lookup, distinct tag search, and paginated owner queries.
- **DTO layer:** Java `record`s for create, replace, response, page, and error contracts; field-presence-tracking classes for `PATCH` requests.
- **Entity layer:** JPA entities (`SellerProfile`, `Product`) backed by `seller_profiles`, `products`, `seller_profile_tags`, and `product_category_tags`.
- **Validation layer:** Custom `@TrimmedSize` annotation and `TrimmedSizeValidator` (Unicode whitespace-aware via `String.strip()`).
- **Exception layer:** Four domain exceptions and `GlobalExceptionHandler` returning structured `ErrorResponse` payloads while preserving framework HTTP statuses (`405`, `415`, etc.).

```mermaid
flowchart LR
    Client["HTTP Client / Postman"] --> Controller["Controllers (/api/profiles, /api/listings)"]
    Controller --> Advice["GlobalExceptionHandler (@RestControllerAdvice)"]
    Controller --> Service["Services (@Transactional, @Validated)"]
    Service --> Repo["Spring Data JPA Repositories"]
    Repo --> DB[("PostgreSQL (Flyway-managed)")]
```

```mermaid
erDiagram
    SELLER_PROFILES ||--o{ PRODUCTS : "owns (seller_profile_id)"
    SELLER_PROFILES ||--o{ SELLER_PROFILE_TAGS : "has (seller_profile_id)"
    PRODUCTS ||--o{ PRODUCT_CATEGORY_TAGS : "has (product_id)"

    SELLER_PROFILES {
        bigint id PK
        varchar shop_name
        varchar contact_email
        varchar normalized_email UK
        varchar shop_description
    }
    PRODUCTS {
        bigint id PK
        varchar product_name
        varchar description
        bigint seller_profile_id FK
    }
    SELLER_PROFILE_TAGS {
        bigint seller_profile_id FK
        varchar tag
    }
    PRODUCT_CATEGORY_TAGS {
        bigint product_id FK
        varchar tag
    }
```

## Project Structure

```text
independent-makers-marketplace/
├── .env.example
├── pom.xml
├── mvnw / mvnw.cmd
├── postman/
│   └── Independent-Makers-Marketplace-Lab-03.postman_collection.json
└── src/
    ├── main/
    │   ├── java/edu/sst/independentmakersmarketplace/
    │   │   ├── controller/
    │   │   ├── dto/
    │   │   ├── entity/
    │   │   ├── exception/
    │   │   ├── repository/
    │   │   ├── service/
    │   │   └── validation/
    │   └── resources/
    │       ├── application.properties
    │       └── db/migration/
    └── test/
        ├── java/edu/sst/independentmakersmarketplace/
        └── resources/
            ├── application.properties
            └── META-INF/spring.factories
```

## Getting Started

### Prerequisites
- JDK 21 (`JAVA_HOME` configured)
- Native PostgreSQL (19 installed locally) and pgAdmin 4 (or `psql`)
- Maven Wrapper is included (no global Maven installation required)

### Clone the Repository
```powershell
git clone <repository-url>
cd independent-makers-marketplace
```

### Native PostgreSQL Setup
Connect to `localhost:5432` as an administrator (e.g., `postgres`) using pgAdmin 4 Query Tool or `psql` and create dedicated non-superuser roles and databases:

```sql
CREATE ROLE imm_app WITH LOGIN PASSWORD 'REPLACE_WITH_DEV_PASSWORD' NOSUPERUSER NOCREATEDB NOCREATEROLE;
CREATE DATABASE imm_db OWNER imm_app;

CREATE ROLE imm_test WITH LOGIN PASSWORD 'REPLACE_WITH_TEST_PASSWORD' NOSUPERUSER NOCREATEDB NOCREATEROLE;
CREATE DATABASE imm_test_db OWNER imm_test;
```

Grant schema privileges inside each database:

```sql
-- Connected to imm_db:
ALTER SCHEMA public OWNER TO imm_app;
GRANT ALL PRIVILEGES ON DATABASE imm_db TO imm_app;
GRANT ALL ON SCHEMA public TO imm_app;

-- Connected to imm_test_db:
ALTER SCHEMA public OWNER TO imm_test;
GRANT ALL PRIVILEGES ON DATABASE imm_test_db TO imm_test;
GRANT ALL ON SCHEMA public TO imm_test;
```

### Environment Variables (Windows PowerShell)
Spring Boot does not automatically load `.env` files. Copy variable names from [`.env.example`](.env.example) and set them in your PowerShell session:

```powershell
# Development database
$env:DB_HOST = 'localhost'
$env:DB_PORT = '5432'
$env:DB_NAME = 'imm_db'
$env:DB_USERNAME = 'imm_app'
$env:DB_PASSWORD = 'REPLACE_WITH_DEV_PASSWORD'

# Test database
$env:TEST_DB_HOST = 'localhost'
$env:TEST_DB_PORT = '5432'
$env:TEST_DB_NAME = 'imm_test_db'
$env:TEST_DB_USERNAME = 'imm_test'
$env:TEST_DB_PASSWORD = 'REPLACE_WITH_TEST_PASSWORD'
```

### Flyway Migrations
Schema creation and evolution are managed exclusively by Flyway scripts under `src/main/resources/db/migration/` (`V1__initial_schema.sql`). Both runtime and test profiles use `spring.jpa.hibernate.ddl-auto=validate` and `spring.jpa.open-in-view=false`.

### Run the Application
Default port is `8080`:

```powershell
.\mvnw.cmd spring-boot:run
```

If port `8080` is occupied, override the port for the current session without editing `application.properties`:

```powershell
$env:SERVER_PORT = '8081'
.\mvnw.cmd spring-boot:run
```

## API Reference

| Resource | Method | Endpoint | Success |
| --- | --- | --- | --- |
| Seller profiles | `POST` | `/api/profiles` | `201 Created` |
| Seller profiles | `GET` | `/api/profiles?page=0&size=10` | `200 OK` |
| Seller profiles | `GET` | `/api/profiles/{id}` | `200 OK` |
| Seller profiles | `PUT` | `/api/profiles/{id}` | `200 OK` |
| Seller profiles | `PATCH` | `/api/profiles/{id}` | `200 OK` |
| Seller profiles | `GET` | `/api/profiles/search?tag={tag}&page=0&size=10` | `200 OK` |
| Product listings | `POST` | `/api/listings` | `201 Created` |
| Product listings | `GET` | `/api/listings?page=0&size=10` | `200 OK` |
| Product listings | `GET` | `/api/listings/{id}` | `200 OK` |
| Product listings | `PUT` | `/api/listings/{id}` | `200 OK` |
| Product listings | `PATCH` | `/api/listings/{id}` | `200 OK` |
| Product listings | `GET` | `/api/listings/search?tag={tag}&page=0&size=10` | `200 OK` |
| Product listings | `GET` | `/api/listings/by-owner/{ownerId}?page=0&size=10` | `200 OK` |

### Examples

Create a seller profile:
```http
POST /api/profiles
Content-Type: application/json

{
  "shopName": "Clay Studio",
  "contactEmail": "Clay@Example.test",
  "shopDescription": "Makes ceramic kitchenware",
  "makerCategoryTags": ["ceramics"]
}
```

Create a product listing:
```http
POST /api/listings
Content-Type: application/json

{
  "productName": "Glazed tea mug",
  "description": "Handmade blue stoneware mug",
  "categoryTags": ["drinkware"],
  "ownerId": 1
}
```

Paginated queries and case-insensitive tag searches:
```http
GET /api/profiles/search?tag=CERAMICS&page=0&size=10
GET /api/listings/search?tag=DRINKWARE&page=0&size=10
GET /api/listings/by-owner/1?page=0&size=10
```

## Validation and Update Semantics

| Field | Rule |
| --- | --- |
| `shopName`, `productName` | Required for create/replace, nonblank, trimmed length `2–100` |
| `contactEmail` | Required for create/replace, valid email format, max `254` characters; case-insensitively unique |
| `shopDescription`, `description` | Required for create/replace, nonblank, trimmed length `5–1000` |
| `makerCategoryTags`, `categoryTags` | Array required for create/replace, `0–10` elements checked before deduplication, each element non-null, nonblank, trimmed length `1–40` |
| `ownerId` | Required for product create/replace, positive integer referencing an existing seller |
| `tag` (search param) | Required, nonblank, trimmed length `1–40` |
| `id`, `ownerId` (path param) | Positive integer |

- **`PUT` (full replacement):** Every editable field must be supplied and valid. Resource IDs are preserved.
- **`PATCH` (partial update):**
  - Omitted fields remain unchanged.
  - Explicit JSON `null` values (e.g., `{"shopName": null}`) are rejected with HTTP `400`.
  - Empty JSON object (`{}`) is a valid no-op.
  - Empty tag array (`[]`) clears existing tags.
  - Supplied values follow the same validation rules as create and replace.
  - Failed requests leave stored records unchanged.

Email uniqueness is enforced by both `findByEmailIgnoreCase` and the database constraint `uk_seller_profiles_normalized_email` on `seller_profiles.normalized_email` (lowercased with `Locale.ROOT`), while preserving the original `contactEmail` casing returned to clients.

## Pagination

All list, search, and by-owner endpoints accept:
- `page`: default `0`, minimum `0`
- `size`: default `10`, range `1–100`

Results are paginated at the database level and sorted by `id` ascending. Tag searches use explicit `count(distinct ...)` queries for accurate totals.

Response envelope (`SellerProfilePageResponse` / `ProductPageResponse`):
```json
{
  "content": [],
  "page": 0,
  "size": 10,
  "totalElements": 0,
  "totalPages": 0,
  "first": true,
  "last": true
}
```

- Empty result sets return HTTP `200` with `totalElements: 0`, `totalPages: 0`, `first: true`, and `last: true`.
- Out-of-range pages return HTTP `200` with empty `content` and accurate metadata.
- Invalid `page` or `size` values return HTTP `400`.
- Missing owner on `/api/listings/by-owner/{ownerId}` returns HTTP `404`.

## Error Handling

All handled errors return an `ErrorResponse` JSON object with `path` excluding query parameters and `errors` empty for non-field-specific errors:

```json
{
  "status": 400,
  "message": "Validation failed",
  "path": "/api/profiles/1",
  "errors": {
    "shopName": "shopName must not be null"
  }
}
```

| Status | Cause |
| --- | --- |
| `400 Bad Request` | Body/parameter validation failure, explicit `null` in `PATCH`, invalid `page`/`size`/`tag`/`id`, malformed JSON, type mismatch, missing required param |
| `404 Not Found` | Missing seller profile, product, owner, or unknown route |
| `405 Method Not Allowed` | Unsupported HTTP method |
| `409 Conflict` | Duplicate seller contact email (case-insensitive) |
| `415 Unsupported Media Type` | Unsupported request content type |
| `500 Internal Server Error` | Unexpected error (logged server-side; response `message` is `"Internal server error"` with empty `errors`) |

## Testing

Integration tests run exclusively against the dedicated PostgreSQL database `imm_test_db` using the `imm_test` role. `TestDatabaseSafetyInitializer` (registered in `src/test/resources/META-INF/spring.factories`) runs before `DataSource` and Flyway initialization and aborts startup if the JDBC URL is not PostgreSQL, does not target `imm_test_db`, or uses a different account.

Run the full suite (with `TEST_DB_*` set in PowerShell):

```powershell
.\mvnw.cmd test
```

Run compilation only (no database connection required):

```powershell
.\mvnw.cmd test-compile
```

Test suites cover context loading, Lab 02 API contracts, request validation and `PATCH` semantics, domain exceptions, database-level and concurrent email uniqueness, transaction rollback, pagination metadata and distinct counts, centralized `ErrorResponse` handling, and test-database safety guards.

*(Note: H2 has been removed from project dependencies. Legacy H2 data files, if present locally under `data/`, are ignored by Git and unused by the application.)*

## Postman Collection

Import [`postman/Independent-Makers-Marketplace-Lab-03.postman_collection.json`](postman/Independent-Makers-Marketplace-Lab-03.postman_collection.json) into Postman.

- Configure the `baseUrl` collection variable (`http://localhost:8081` by default; change to `http://localhost:8080` if running on the default port).
- Run the sample create requests first so test scripts store `profileId` and `productId`.
- Includes CRUD operations, paginated list/search/by-owner queries, and representative `400`, `404`, `409`, and `415` error requests.

## Future Roadmap

Planned features (not yet implemented):

- JWT authentication with seller and shopper roles and resource ownership authorization.
- Product pricing, stock quantity, and photo uploads.
- Category and price filtering, plus `Draft`, `Published`, and `Archived` listing states.
- Shopping carts and cart items.
- Single-seller checkout with server-side price calculation and simulated payments.
- Atomic stock-safe checkout preventing overselling.
- Order history preserving purchase quantities and unit prices.
- `Placed`-to-`Shipped` order transitions, seller fulfilment, and in-app shipping notifications.
- Docker packaging and continuous integration.

### Planned Checkout Invariant
Adding items to a cart will **not** reserve stock. A failed checkout must leave the cart and all stock quantities unchanged. A successful checkout must atomically create the order, decrement stock quantities, and clear the purchased cart lines.

## Author

Naman Golchha
