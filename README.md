# Independent Makers Marketplace — Lab 02

This Spring Boot API manages independent seller profiles and their product listings. Lab 02 is intentionally limited to `SellerProfile` and `Product`: it does not include prices, inventory, carts, checkout, orders, authentication, pagination, notifications, uploads, or global error handling.

## Requirements

- Java 21
- Spring Boot 4.2.1
- Maven Wrapper (included; Maven 3.10.2 is downloaded automatically when needed)

The project is configured with `java.version=21`. Ensure that `java -version` reports Java 21 before running Maven.

## Setup and database

The runtime application uses a relational, file-backed H2 database. It is configured in `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:h2:file:./data/independent-makers-marketplace
spring.datasource.username=sa
spring.datasource.password=
spring.jpa.hibernate.ddl-auto=update
```

When the application first starts, H2 creates its database files under `data/`. Data survives application restarts. The H2 dependency is included at runtime; the existing PostgreSQL dependency remains in the Maven configuration but is not selected by the current datasource URL.

Tests use an isolated in-memory H2 database from `src/test/resources/application.properties`, with `create-drop` schema management. They never use the file-backed development database.

## Run the application

From the project directory in PowerShell:

```powershell
$env:JAVA_HOME = 'C:\path\to\jdk-21'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
.\mvnw.cmd spring-boot:run
```

The API listens on `http://localhost:8080` unless `server.port` is overridden.

## Run tests

```powershell
$env:JAVA_HOME = 'C:\path\to\jdk-21'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
.\mvnw.cmd test
```

## API summary

| Resource | Method | Endpoint | Success |
| --- | --- | --- | --- |
| Seller profiles | POST | `/api/profiles` | 201 Created |
| Seller profiles | GET | `/api/profiles` | 200 OK |
| Seller profiles | GET | `/api/profiles/{id}` | 200 OK |
| Seller profiles | PUT | `/api/profiles/{id}` | 200 OK |
| Seller profiles | PATCH | `/api/profiles/{id}` | 200 OK |
| Seller profiles | GET | `/api/profiles/search?tag={tag}` | 200 OK |
| Product listings | POST | `/api/listings` | 201 Created |
| Product listings | GET | `/api/listings` | 200 OK |
| Product listings | GET | `/api/listings/{id}` | 200 OK |
| Product listings | PUT | `/api/listings/{id}` | 200 OK |
| Product listings | PATCH | `/api/listings/{id}` | 200 OK |
| Product listings | GET | `/api/listings/search?tag={tag}` | 200 OK |
| Product listings | GET | `/api/listings/by-owner/{ownerId}` | 200 OK |

List and search routes return `[]` when no matching records exist. Searching listings by an owner that does not exist returns 404.

## SellerProfile examples

Create the required sample seller:

```http
POST /api/profiles
Content-Type: application/json

{
  "shopName": "Clay Studio",
  "contactEmail": "clay@example.test",
  "shopDescription": "Makes ceramic kitchenware",
  "makerCategoryTags": ["ceramics"]
}
```

Example response:

```json
{
  "id": 1,
  "shopName": "Clay Studio",
  "contactEmail": "clay@example.test",
  "shopDescription": "Makes ceramic kitchenware",
  "makerCategoryTags": ["ceramics"]
}
```

Find a seller by tag, case-insensitively and by whole tag:

```http
GET /api/profiles/search?tag=CERAMICS
```

## Product examples

Create the required sample product with the seller ID returned above:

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

Example response:

```json
{
  "id": 1,
  "productName": "Glazed tea mug",
  "description": "Handmade blue stoneware mug",
  "categoryTags": ["drinkware"],
  "ownerId": 1
}
```

Useful reads:

```http
GET /api/listings/search?tag=DRINKWARE
GET /api/listings/by-owner/1
```

## DTO design

Controllers accept request DTOs and return response DTOs; they never return JPA entities.

- Create and replace DTOs contain editable fields only. Generated IDs are not accepted from clients.
- `Product*Request` DTOs use `ownerId` instead of nesting a `SellerProfile` entity.
- Response DTOs contain scalar fields, tag sets, and `ownerId`; they do not expose entity relationship collections or objects.
- Bean-validation annotations require nonblank names and descriptions, a valid contact email, non-null tag collections for create/PUT, nonblank tag values, and positive owner IDs.

## PUT and PATCH behavior

`PUT` represents the full editable state. Every required editable field must be included and valid; omitted fields are rejected with 400 rather than retaining the previous value. IDs are preserved.

`PATCH` updates only supplied non-null fields and preserves all other fields. The Lab 02 explicit-null policy is: **JSON `null` is treated as not supplied**. For example, a PATCH body with a null `description` does not clear the current description. Send an empty tag array (`[]`) to intentionally clear a seller's or product's tags.

## HTTP behavior

| Situation | Status |
| --- | --- |
| Successful create | 201 Created |
| Successful read, list, search, PUT, or PATCH | 200 OK |
| Invalid request body, tag, or path value | 400 Bad Request |
| Missing seller, product, or product owner | 404 Not Found |
| Duplicate seller contact email, ignoring case | 409 Conflict |

Seller contact emails are checked case-insensitively during both create and replace. Product creation, replacement, and owner-changing patch operations require an existing seller.

## Verification results

The following command was run with JDK 21:

```powershell
.\mvnw.cmd test
```

Observed result: **12 tests run, 0 failures, 0 errors, 0 skipped; `BUILD SUCCESS`.**

The suite includes the required Clay Studio and Glazed tea mug scenario, API DTO-shape checks, CRUD-style operations, exact/case-insensitive tag search, validation and error statuses, PUT/PATCH semantics, ID preservation, and owner lookup checks. See [`Lab02ApiIntegrationTests`](src/test/java/edu/sst/independentmakersmarketplace/Lab02ApiIntegrationTests.java).

## Postman collection

Import [`postman/Independent-Makers-Marketplace-Lab-02.postman_collection.json`](postman/Independent-Makers-Marketplace-Lab-02.postman_collection.json) into Postman. It uses a `baseUrl` variable (`http://localhost:8080` by default), saves IDs returned by the sample create requests, and includes all Lab 02 routes plus important 400, 404, and 409 cases.
