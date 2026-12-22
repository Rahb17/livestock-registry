# Livestock Registry Mini-Service

## 1. Project Overview

REST backend service for registering and tracking **farmers**, their **animals**, and the animals' **vaccinations**. Built as a single Spring Boot application using a layered monolithic architecture with database-level constraints, pagination, filtering, validation, global error handling, Swagger UI documentation, and startup seed data.

All **Tier 1** APIs (10 endpoints) and business rules **BR-1 to BR-7** are implemented and tested. Tier 2 and Tier 3 features are pending.

## 2. Technology Stack

| Component | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot `3.3.5` (Web, Data JPA, Validation) |
| Build Tool | Maven with Maven Wrapper (`mvnw` / `mvnw.cmd`, Maven `3.9.9`) |
| Database | H2 in-memory database |
| Boilerplate Reduction | Lombok |
| API Documentation | Springdoc OpenAPI Swagger UI (`2.6.0`) |
| Logging | SLF4J |
| Testing | JUnit 5, Mockito, MockMvc, `@DataJpaTest`, `@SpringBootTest` |

## 3. Prerequisites

- **JDK 21** installed and available via `JAVA_HOME` / `PATH`
- No separate Maven installation required (uses the bundled Maven Wrapper)

## 4. Installation and Setup

Clone the repository and move into the project root:

```bash
git clone <repository-url>
cd livestock-registry
```

Ensure Java 21 is active in your shell:

```bash
java -version
javac -version
```

## 5. Build and Run Commands

Build and verify the project (compiles, runs all tests, packages the JAR):

```bash
./mvnw clean verify
```

Start the application on port `8080`:

```bash
./mvnw spring-boot:run
```

## 6. Running Automated Tests

All unit, controller, repository, and integration tests run during `verify`:

```bash
./mvnw clean verify
```

Current test suite (**130 tests**, all passing):

- Service unit tests (Mockito): `FarmerServiceTest`, `AnimalServiceTest`, `VaccinationServiceTest`
- Controller tests (`@WebMvcTest` + MockMvc): `FarmerControllerTest`, `AnimalControllerTest`, `VaccinationControllerTest`
- Repository tests (`@DataJpaTest`): `FarmerRepositoryTest`, `AnimalRepositoryTest`, `VaccinationRepositoryTest`
- Integration and context tests (`@SpringBootTest` with `@ActiveProfiles("test")`): `FarmerServiceIntegrationTest`, `LivestockRegistryApplicationTests`

## 7. Swagger UI Access

Once the application is running:

- **Swagger UI:** http://localhost:8080/swagger-ui.html
- **OpenAPI JSON:** http://localhost:8080/v3/api-docs

All implemented endpoints include `@Operation` summaries, `@ApiResponses`, request examples, and error response schemas.

## 8. H2 Database Configuration and Console Access

Configured in `src/main/resources/application.properties`:

| Setting | Value |
|---|---|
| Console URL | http://localhost:8080/h2-console |
| JDBC URL | `jdbc:h2:mem:livestockdb` |
| Driver Class | `org.h2.Driver` |
| Username | `sa` |
| Password | *(empty)* |
| DDL Strategy | `create-drop` |
| Open-in-View | `false` |
| SQL Logging | SLF4J `org.hibernate.SQL=DEBUG` with `format_sql=true` (`show-sql=false`) |

Data lives in memory and resets on every application restart.

## 9. Layered Monolithic Architecture

Requests flow strictly through one direction:

```text
HTTP Client / Swagger UI
        |
        v
   Controller        (routing, @Valid / param validation, Swagger, HTTP codes)
        |
        v
    Service          (business rules BR-1..BR-7, @Transactional, SLF4J logging)
     /    \
    v      v
 Mapper  Repository  (entity <-> DTO mapping / Spring Data JPA & JPQL queries)
            |
            v
     H2 Database
```

Exceptions thrown from controllers or services are handled centrally by `GlobalExceptionHandler` (`@RestControllerAdvice`). JPA entities are never exposed in API requests or responses.

## 10. Project Package Structure and Responsibilities

Base package: `com.livestock.registry`

| Package | Responsibility |
|---|---|
| `config` | `OpenApiConfig` (Swagger metadata) and `DataSeeder` (`CommandLineRunner` startup seed data, `@Profile("!test")`). |
| `controller` | `FarmerController`, `AnimalController`, `VaccinationController` — HTTP endpoints, request/parameter validation, OpenAPI annotations. No business logic or direct repository calls. |
| `service` | `FarmerService`, `AnimalService`, `VaccinationService` — business rules, transaction boundaries (`@Transactional`), logging, orchestration. Concrete classes using `@RequiredArgsConstructor`. |
| `repository` | `FarmerRepository`, `AnimalRepository`, `VaccinationRepository` — Spring Data JPA interfaces with derived queries and JPQL (`JOIN FETCH`, optional filters, date-window check, DB sorting). |
| `entity` | `Farmer`, `Animal`, `Vaccination` — JPA entities with `@Getter`/`@Setter`/`@NoArgsConstructor`, `EnumType.STRING`, lazy `@ManyToOne` associations, unique/foreign key constraints, and `@PrePersist` timestamps. |
| `dto.request` | Request DTOs with Jakarta Bean Validation, pre-validation trimming setters, and `@Schema` examples. |
| `dto.response` | Response DTOs (`FarmerResponse`, `AnimalResponse`, `VaccinationResponse`, `PageResponse<T>`, `ApiErrorResponse`, `FieldErrorDetail`). |
| `enums` | `FarmerStatus`, `AnimalStatus`, `Species`, `Gender`. |
| `exception` | `ResourceNotFoundException`, `DuplicateResourceException`, `BusinessRuleException`, and `GlobalExceptionHandler`. |
| `mapper` | `FarmerMapper`, `AnimalMapper`, `VaccinationMapper` — simple manual entity/DTO mappers. |
| `validation` | `ValidVaccinationDates` and `VaccinationDatesValidator` — class-level validator ensuring `nextDueDate > vaccinationDate`. |

## 11. Database Relationships

```mermaid
erDiagram
    FARMERS ||--o{ ANIMALS : owns
    ANIMALS ||--o{ VACCINATIONS : receives

    FARMERS {
        bigint id PK "IDENTITY"
        varchar(100) name "NOT NULL"
        varchar(10) mobile UK "NOT NULL, uk_farmers_mobile"
        text village "NOT NULL"
        varchar(20) status "NOT NULL, ENUM STRING"
        timestamp created_at "NOT NULL, updatable=false"
    }

    ANIMALS {
        bigint id PK "IDENTITY"
        varchar(12) tag_number UK "NOT NULL, uk_animals_tag_number"
        varchar(20) species "NOT NULL, ENUM STRING"
        varchar(50) breed "NULLABLE"
        varchar(10) gender "NOT NULL, ENUM STRING"
        date date_of_birth "NOT NULL"
        varchar(20) status "NOT NULL, ENUM STRING"
        bigint farmer_id FK "NOT NULL, fk_animals_farmer"
        timestamp created_at "NOT NULL, updatable=false"
    }

    VACCINATIONS {
        bigint id PK "IDENTITY"
        bigint animal_id FK "NOT NULL, fk_vaccinations_animal"
        varchar(100) vaccine_name "NOT NULL"
        date vaccination_date "NOT NULL"
        date next_due_date "NULLABLE"
        text administered_by "NOT NULL"
    }
```

Unidirectional `@ManyToOne(fetch = FetchType.LAZY, optional = false)` mappings are used on `Animal.farmer` and `Vaccination.animal`. `mobile` and `tag_number` are stored as `String` to preserve leading zeros.

## 12. Implemented API Endpoints

Base path: `/api/v1` (JSON only).

### Farmers (Tier 1)

| Method | Endpoint | Purpose | Success | Spec |
|---|---|---|---|---|
| `POST` | `/api/v1/farmers` | Register a farmer (default `ACTIVE`) | `201` | [create-farmer.md](specs/farmers/create-farmer.md) |
| `GET` | `/api/v1/farmers/{id}` | Retrieve one farmer (`ACTIVE` or `INACTIVE`) | `200` | [get-farmer-by-id.md](specs/farmers/get-farmer-by-id.md) |
| `GET` | `/api/v1/farmers?page=&size=&status=` | List farmers, paginated, optional `status` filter | `200` | [list-farmers.md](specs/farmers/list-farmers.md) |
| `PUT` | `/api/v1/farmers/{id}` | Update `name`, `mobile`, and `village` | `200` | [update-farmer.md](specs/farmers/update-farmer.md) |
| `PATCH` | `/api/v1/farmers/{id}/status` | Update farmer status (`ACTIVE` / `INACTIVE`) | `200` | [update-farmer-status.md](specs/farmers/update-farmer-status.md) |

### Animals (Tier 1)

| Method | Endpoint | Purpose | Success | Spec |
|---|---|---|---|---|
| `POST` | `/api/v1/animals` | Register an animal under an `ACTIVE` farmer | `201` | [register-animal.md](specs/animals/register-animal.md) |
| `GET` | `/api/v1/animals/{id}` | Retrieve one animal with farmer details | `200` | [get-animal-by-id.md](specs/animals/get-animal-by-id.md) |
| `GET` | `/api/v1/animals?species=&status=&farmerId=&page=&size=` | List animals, paginated, optional filters | `200` | [list-animals.md](specs/animals/list-animals.md) |

### Vaccinations (Tier 1)

| Method | Endpoint | Purpose | Success | Spec |
|---|---|---|---|---|
| `POST` | `/api/v1/animals/{id}/vaccinations` | Record a vaccination for an `ALIVE` animal | `201` | [record-vaccination.md](specs/vaccinations/record-vaccination.md) |
| `GET` | `/api/v1/animals/{id}/vaccinations` | Vaccination history, newest first | `200` | [get-vaccination-history.md](specs/vaccinations/get-vaccination-history.md) |

## 13. Business Rules (BR-1 to BR-7)

| ID | Rule | HTTP Status |
|---|---|---|
| BR-1 | Farmer `mobile` must be unique across all farmers (`ACTIVE` and `INACTIVE`); on update, retaining the farmer's own mobile is allowed | `409 Conflict` |
| BR-2 | Animal `tagNumber` must be unique across all animals (`ALIVE` and `DECEASED`) | `409 Conflict` |
| BR-3 | An animal can only be registered to an `ACTIVE` farmer | `422 Unprocessable Entity` |
| BR-4 | `vaccinationDate` cannot be before the animal's `dateOfBirth` | `422 Unprocessable Entity` |
| BR-5 | A `DECEASED` animal cannot be vaccinated | `422 Unprocessable Entity` |
| BR-6 | The same vaccine cannot be administered to the same animal twice within 30 days (handles backdated records; exact 30-day gap is allowed) | `422 Unprocessable Entity` |
| BR-7 | A farmer cannot be set to `INACTIVE` while owning any `ALIVE` animal | `422 Unprocessable Entity` |

## 14. Seed Data

On application startup (disabled under the `test` profile via `@Profile("!test")`), `DataSeeder` populates H2 automatically when the database is empty:

- **2 `ACTIVE` farmers:** Rajan Nair (`9847100001`, Kottayam) and Meera Menon (`9895200002`, Thrissur).
- **4 animals (3 `ALIVE`, 1 `DECEASED`):**
  - `001000000001` (`COW`, Vechur, `FEMALE`, `ALIVE`) — Rajan Nair
  - `001000000002` (`GOAT`, Malabari, `FEMALE`, `ALIVE`) — Rajan Nair
  - `001000000003` (`BUFFALO`, Murrah, `FEMALE`, `ALIVE`) — Meera Menon
  - `001000000004` (`COW`, Kasargod Dwarf, `MALE`, `DECEASED`) — Meera Menon
- **4 valid vaccination records** (using `LocalDate.now()` relative dates; the `DECEASED` animal has no vaccinations):
  - `001000000001`: `FMD` (due in 3 days), `HS` (due in 90 days)
  - `001000000002`: `PPR` (due in 5 days)
  - `001000000003`: `FMD` (due in 7 days)

## 15. Global Exception Handling and HTTP Status Codes

All error responses are returned by `GlobalExceptionHandler` (`@RestControllerAdvice`) in a single consistent JSON structure (stack traces are never exposed; `fieldErrors` is included only for validation errors):

```json
{
  "timestamp": "2026-12-22T09:40:15",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/v1/farmers",
  "fieldErrors": [
    {
      "field": "mobile",
      "message": "must be a 10-digit number starting with 6-9"
    }
  ]
}
```

| HTTP Status | Condition |
|---|---|
| `200 OK` | Successful read, update, or status change |
| `201 Created` | Resource created (`POST /farmers`, `POST /animals`, `POST /animals/{id}/vaccinations`) |
| `400 Bad Request` | Bean validation failure, cross-field date violation, invalid enum/date, malformed JSON, invalid path/query parameter, invalid pagination |
| `404 Not Found` | Requested resource or endpoint does not exist |
| `405 Method Not Allowed` | Unsupported HTTP method for an existing endpoint (includes `Allow` header) |
| `409 Conflict` | Duplicate mobile (BR-1), duplicate tag number (BR-2), or DB unique constraint violation (`uk_*` / SQLState `23505`) |
| `415 Unsupported Media Type` | Unsupported request `Content-Type` (includes `Accept` header) |
| `422 Unprocessable Entity` | Business rule violation (BR-3 through BR-7) |
| `500 Internal Server Error` | Unexpected server error or non-uniqueness database integrity violation |

## 16. Specifications Navigation

- [Specifications Index](specs/README.md)
  - [Requirements](specs/requirements.md)
  - [Design](specs/design.md)
  - [Tasks](specs/tasks.md)
- Module Indexes:
  - [Farmers Module Specs](specs/farmers/README.md)
  - [Animals Module Specs](specs/animals/README.md)
  - [Vaccinations Module Specs](specs/vaccinations/README.md)
- Source Brief: [Candidate Brief](doc/1-Candidate-Brief-Livestock-Registry.md)

## 17. Assumptions

- **Pagination defaults and cap:** `GET /api/v1/farmers` and `GET /api/v1/animals` default to `page=0` and `size=20`, sorted by `id` ascending. Maximum page size is capped at `100` as a performance safeguard. Page index must not exceed `2147483646` (`Integer.MAX_VALUE - 1`, avoiding `PageImpl.hasNext()` int overflow on `last`), and `(long) page * size` must not exceed `2147483647` (`Integer.MAX_VALUE`, JPA's `setFirstResult(int)` limit); exceeding either returns `400 Bad Request`.
- **Animal `farmerId` filter with no matches:** `GET /api/v1/animals?farmerId=999` returns `200 OK` with an empty `content` page (no extra existence query error).
- **Full-update `PUT` semantics:** `PUT /api/v1/farmers/{id}` is treated as a full update of the three editable fields (`name`, `mobile`, `village`). `id`, `status`, and `createdAt` are preserved unchanged. Status changes are handled separately via `PATCH /api/v1/farmers/{id}/status`.
- **Unrestricted `village` length:** The assessment does not specify a max length for `village`, so only `@NotBlank` is enforced and the column uses H2 `TEXT` to avoid artificial truncation.
- **Unrestricted `administeredBy` length:** The assessment specifies `administeredBy` as required without a max length, so only `@NotBlank` is enforced and the column uses H2 `TEXT`.
- **Pre-validation trimming:** Leading and trailing whitespace is trimmed from `name`, `village`, `breed` (blank becomes `null`), `vaccineName`, and `administeredBy` before Jakarta Bean Validation runs.
- **Unique mobile enforcement (BR-1):** `mobile` uniqueness applies globally across both `ACTIVE` and `INACTIVE` farmers. On update, a farmer may retain their own current mobile number.
- **Idempotent status updates:** Setting a farmer to the same status they already hold (`ACTIVE -> ACTIVE` or `INACTIVE -> INACTIVE`) succeeds with `200 OK` (BR-7 is still checked whenever the target status is `INACTIVE`).
- **BR-6 30-day duplicate vaccine window:** Enforced per animal using case-insensitive trimmed `vaccineName` matching. Records 0–29 days apart (before or after the new `vaccinationDate`, handling backdated entries) are rejected with `422`. Records **exactly 30 days** apart and different vaccines on the same date are allowed.
- **Vaccination history ordering:** `GET /api/v1/animals/{id}/vaccinations` returns a non-paginated array sorted by `vaccinationDate DESC, id DESC` so same-day vaccinations have deterministic newest-first ordering.

## 18. Completed Features

- Project foundation with Java 21, Spring Boot `3.3.5`, Maven Wrapper, and modular specification structure
- H2 in-memory DB, JPA configuration (`open-in-view=false`), Swagger UI (`OpenApiConfig`), and startup seed data (`DataSeeder`)
- Entities (`Farmer`, `Animal`, `Vaccination`), enums, DB unique/foreign key constraints, and `@PrePersist` timestamps
- Global exception handling (`GlobalExceptionHandler`) with standard error DTOs and unique-constraint detection
- All **10 Tier 1 APIs** (Farmers: 5, Animals: 3, Vaccinations: 2)
- Business rules **BR-1 to BR-7** and custom cross-field validator (`@ValidVaccinationDates`)
- **130 automated tests** across service, controller, repository, validation, and integration layers

## 19. Pending Features

**Tier 2 (not yet implemented):**

- `PATCH /api/v1/animals/{id}/status` — mark animal `DECEASED` (BR-8: `DECEASED` is final)
- `POST /api/v1/animals/{id}/transfer` — transfer ownership to another `ACTIVE` farmer (BR-9)
- `GET /api/v1/vaccinations/due?withinDays=7` — upcoming due vaccinations for `ALIVE` animals
- `GET /api/v1/farmers/{id}/summary` — farmer animal counts by species using a DB `GROUP BY` query

## 20. Future Improvements

Potential **Tier 3** enhancements beyond the current scope:

- Ownership transfer history table for auditability
- JPA auditing (`createdAt` / `updatedAt`)
- Optimistic locking (`@Version`) for concurrent updates
- Authentication and role-based authorization (Spring Security)
- Soft delete support
- Persistent database migration (e.g., PostgreSQL with Flyway)
- Containerization (`Dockerfile`)
