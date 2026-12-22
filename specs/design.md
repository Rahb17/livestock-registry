# Livestock Registry Mini-Service — Design Document

## 1. Architecture Overview

The application uses a straightforward layered architecture designed for clarity and maintainability:

```mermaid
flowchart LR
    Client["REST Client / Swagger UI"] --> Controller["Controller Layer\n(HTTP, Validation, Swagger)"]
    Controller --> Service["Service Layer\n(Business Rules BR-1..BR-9,\n@Transactional)"]
    Service --> Mapper["Mapper Layer\n(Entity <-> DTO)"]
    Service --> Repository["Repository Layer\n(Spring Data JPA / JPQL)"]
    Repository --> Database[("H2 In-Memory DB\nlivestockdb")]
    Controller -.throws.-> Advice["GlobalExceptionHandler\n(@RestControllerAdvice)"]
    Service -.throws.-> Advice
```

### Package Responsibilities (`com.livestock.registry`)

| Package | Responsibility |
|---|---|
| `config` | OpenAPI metadata (`OpenApiConfig`) and startup sample data (`DataSeeder`). |
| `controller` | REST endpoints, `@Valid` / parameter validation, Swagger annotations, HTTP status codes. No business logic or repository access. |
| `service` | Business rules (BR-1 to BR-9), transaction boundaries, SLF4J logging, entity-to-DTO orchestration. Concrete classes (no unnecessary interfaces). |
| `repository` | Spring Data JPA repositories, custom JPQL filtering, 30-day vaccination conflict query, due-vaccination query, and `GROUP BY` summary projection. |
| `entity` | JPA entities (`Farmer`, `Animal`, `Vaccination`) with DB constraints, lazy `@ManyToOne` associations, and `@PrePersist` timestamps. |
| `dto.request` | Request payload records/classes with Jakarta Bean Validation and OpenAPI `@Schema` examples. |
| `dto.response` | Response DTOs and standard error response (`ApiErrorResponse`, `FieldErrorDetail`). Entities are never exposed. |
| `enums` | Domain enums stored as strings: `FarmerStatus`, `AnimalStatus`, `Species`, `Gender`. |
| `exception` | Custom runtime exceptions (`ResourceNotFoundException`, `DuplicateResourceException`, `BusinessRuleException`) and single `GlobalExceptionHandler`. |
| `mapper` | Simple manual `@Component` mappers converting entities to response DTOs. |
| `validation` | Custom Jakarta Bean Validation annotation (`ValidVaccinationDates`), validator (`VaccinationDatesValidator`), and reusable `PaginationValidator` preventing JPA offset overflow and `Integer.MAX_VALUE` `last`-flag wrap-around. |

## 2. Database Entity-Relationship Diagram

```mermaid
erDiagram
    FARMERS ||--o{ ANIMALS : owns
    ANIMALS ||--o{ VACCINATIONS : receives

    FARMERS {
        bigint id PK "AUTO_INCREMENT"
        varchar(100) name "NOT NULL"
        varchar(10) mobile UK "NOT NULL, uk_farmers_mobile"
        text village "NOT NULL"
        varchar(20) status "NOT NULL, ENUM STRING, default ACTIVE"
        timestamp created_at "NOT NULL, updatable=false"
    }

    ANIMALS {
        bigint id PK "AUTO_INCREMENT"
        varchar(12) tag_number UK "NOT NULL, uk_animals_tag_number"
        varchar(20) species "NOT NULL, ENUM STRING"
        varchar(50) breed "NULLABLE"
        varchar(10) gender "NOT NULL, ENUM STRING"
        date date_of_birth "NOT NULL"
        varchar(20) status "NOT NULL, ENUM STRING, default ALIVE"
        bigint farmer_id FK "NOT NULL -> farmers.id (LAZY)"
        timestamp created_at "NOT NULL, updatable=false"
    }

    VACCINATIONS {
        bigint id PK "AUTO_INCREMENT"
        bigint animal_id FK "NOT NULL -> animals.id (LAZY)"
        varchar(100) vaccine_name "NOT NULL"
        date vaccination_date "NOT NULL"
        date next_due_date "NULLABLE"
        text administered_by "NOT NULL"
    }
```

### Relationship Decisions
- **Unidirectional `@ManyToOne(fetch = FetchType.LAZY, optional = false)`** on `Animal.farmer` (`fk_animals_farmer`) and `Vaccination.animal` (`fk_vaccinations_animal`).
- Entities use Lombok `@Getter`, `@Setter`, and `@NoArgsConstructor` (never `@Data`) to avoid Hibernate equality/lazy-loading bugs.
- Keeps entities small and prevents accidental bidirectional recursion or unnecessary collection loading.
- Database-level unique constraints (`uk_farmers_mobile`, `uk_animals_tag_number`) enforce BR-1 and BR-2 even under concurrent requests.
- `mobile` and `tagNumber` are `String` columns so leading zeros are never lost.
- `createdAt` is automatically set via `@PrePersist` and marked `updatable = false`.
- `open-in-view=false` in `application.properties` avoids holding DB connections open during JSON serialization.

## 3. Key Technical Designs

### BR-6: 30-Day Duplicate Vaccine Check (Including Backdated Records)
Given `animalId`, normalized `vaccineName` (`LOWER(TRIM(vaccineName))`), and requested `vaccinationDate`:
- Define forbidden window: `[vaccinationDate.minusDays(29), vaccinationDate.plusDays(29)]`.
- Query `VaccinationRepository` for any existing record matching `animal.id`, normalized vaccine name, and `vaccinationDate BETWEEN :windowStart AND :windowEnd`.
- Checking both `-29` and `+29` days guarantees:
  - Backdated records within 29 days before an existing vaccination are rejected.
  - Follow-up records within 29 days after an existing vaccination are rejected.
  - Records **exactly 30 days apart** (before or after) are accepted.

### Farmer Summary Aggregation (DB-Level `GROUP BY`)
```sql
SELECT a.species AS species, COUNT(a) AS count
FROM Animal a
WHERE a.farmer.id = :farmerId
GROUP BY a.species
```
- Uses a Spring Data interface projection (`SpeciesCountProjection` with `getSpecies()` and `getCount()`).
- Returns `Map<Species, Long>` and computes `totalAnimals` by summing only the grouped counts (at most 5 rows, one per species) — never loads all animal records into memory.

### Animal Multi-Filter Pagination (DB-Level)
```sql
SELECT a FROM Animal a
WHERE (:species IS NULL OR a.species = :species)
  AND (:status IS NULL OR a.status = :status)
  AND (:farmerId IS NULL OR a.farmer.id = :farmerId)
```
Paired with Spring Data `Pageable` so filtering and `LIMIT/OFFSET` execute directly in H2. Uses `JOIN FETCH a.farmer` carefully (with separate `countQuery`) so `AnimalResponse` includes `farmerId` and `farmerName` without N+1 queries even with `open-in-view=false`.

### Due Vaccinations Query
```sql
SELECT v FROM Vaccination v
JOIN FETCH v.animal a
JOIN FETCH a.farmer f
WHERE a.status = 'ALIVE'
  AND v.nextDueDate IS NOT NULL
  AND v.nextDueDate BETWEEN :today AND :endDate
ORDER BY v.nextDueDate ASC, v.id ASC
```
Executes in a single query and prevents lazy-loading issues.

### Error Handling Flow
Implemented in `GlobalExceptionHandler` (`@RestControllerAdvice`) returning `ApiErrorResponse` (`timestamp`, `status`, `error`, `message`, `path`, and optional `fieldErrors` via `FieldErrorDetail` with `@JsonInclude(NON_EMPTY)`):

| Exception | HTTP Status | `fieldErrors` |
|---|---|---|
| `MethodArgumentNotValidException` | `400 Bad Request` | Yes |
| `HandlerMethodValidationException` / `ConstraintViolationException` | `400 Bad Request` | Yes |
| `HttpMessageNotReadableException` (bad JSON, invalid enum/date) | `400 Bad Request` | No |
| `MethodArgumentTypeMismatchException` (bad enum/number param) | `400 Bad Request` | No |
| `MissingServletRequestParameterException` | `400 Bad Request` | No |
| `InvalidPaginationException` | `400 Bad Request` | No |
| `ResourceNotFoundException` / `NoResourceFoundException` | `404 Not Found` | No |
| `HttpRequestMethodNotSupportedException` | `405 Method Not Allowed` (`Allow` header) | No |
| `DuplicateResourceException` | `409 Conflict` | No |
| `DataIntegrityViolationException` (unique constraint `uk_*` / SQLState `23505`) | `409 Conflict` | No |
| `DataIntegrityViolationException` (other DB integrity errors) | `500 Internal Server Error` | No |
| `HttpMediaTypeNotSupportedException` | `415 Unsupported Media Type` (`Accept` header) | No |
| `BusinessRuleException` | `422 Unprocessable Entity` | No |
| `Exception` (fallback) | `500 Internal Server Error` | No |

## 4. Configuration

- **Config file:** `src/main/resources/application.properties`
- **H2 JDBC URL:** `jdbc:h2:mem:livestockdb`
- **H2 Username:** `sa` (empty password)
- **H2 Console:** `http://localhost:8080/h2-console` (`spring.h2.console.enabled=true`)
- **JPA DDL:** `spring.jpa.hibernate.ddl-auto=create-drop`, `open-in-view=false`, `show-sql=false` (SQL logged once via SLF4J `org.hibernate.SQL=DEBUG`), `format_sql=true`
- **Swagger UI:** `http://localhost:8080/swagger-ui.html` (configured via `OpenApiConfig`)
- **OpenAPI JSON:** `http://localhost:8080/v3/api-docs`
- **Java Version:** 21 (`<java.version>21</java.version>`)
