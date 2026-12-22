# Livestock Registry Mini-Service — Requirements Specification

> Source of truth: `doc/1-Candidate-Brief-Livestock-Registry.md`

## 1. Goal & Scope

Build a clean, maintainable Spring Boot REST backend service that tracks **farmers**, their **animals**, and the animals' **vaccinations**. The codebase must be easy for a fresher Java Backend Developer to read, explain, and modify live during a technical interview.

- **In scope:** All **Tier 1** (10 endpoints) and **Tier 2** (4 endpoints) APIs, all business rules **BR-1 to BR-9**, validation, global error handling, Swagger UI, H2 in-memory DB, seed data, automated tests, and `README.md`.
- **Out of scope (for now):** Tier 3 stretch features (transfer history table, JPA auditing `updatedAt`, optimistic locking `@Version`, Spring Security/JWT, Docker, soft delete, PostgreSQL, frontend).

## 2. Technology Stack

| Component | Choice |
|---|---|
| Language | Java 21 (Microsoft OpenJDK `21.0.10` LTS) |
| Framework | Spring Boot `3.3.5` (Web, Data JPA, Validation) |
| Build Tool | Maven with Maven Wrapper (`./mvnw`, `mvnw.cmd`) |
| Database | H2 in-memory (`jdbc:h2:mem:livestockdb`, user `sa`, empty password) |
| Boilerplate Reduction | Lombok |
| API Documentation | Springdoc OpenAPI Swagger UI (`2.6.0`) at `/swagger-ui.html` |
| Logging | SLF4J (no `System.out.println`) |
| Testing | JUnit 5, Mockito, MockMvc, Spring Data JPA test support |

## 3. Project Metadata

- **Project name:** `livestock-registry`
- **Group ID:** `com.livestock`
- **Artifact ID:** `livestock-registry`
- **Base package:** `com.livestock.registry`
- **Packaging:** `jar`
- **Server port:** `8080`
- **Base API path:** `/api/v1`

## 4. Data Model Requirements

### Farmer (`farmers`)
| Field | Java Type | Rule / Constraint |
|---|---|---|
| `id` | `Long` | Auto-generated PK (`IDENTITY`) |
| `name` | `String` | Required, 2–100 chars |
| `mobile` | `String` | Required, exactly 10 digits starting with `6–9`, **unique** (`String` preserves leading zeros) |
| `village` | `String` | Required |
| `status` | `FarmerStatus` | `ACTIVE` (default) or `INACTIVE`, stored as `STRING` |
| `createdAt` | `LocalDateTime` | Set automatically on creation (`@PrePersist`), not updatable |

### Animal (`animals`)
| Field | Java Type | Rule / Constraint |
|---|---|---|
| `id` | `Long` | Auto-generated PK (`IDENTITY`) |
| `tagNumber` | `String` | Required, exactly 12 digits, **unique** (`String` preserves leading zeros) |
| `species` | `Species` | Required enum: `COW`, `BUFFALO`, `GOAT`, `SHEEP`, `PIG` (`STRING`) |
| `breed` | `String` | Optional, max 50 chars |
| `gender` | `Gender` | Required enum: `MALE`, `FEMALE` (`STRING`) |
| `dateOfBirth` | `LocalDate` | Required, not in the future |
| `status` | `AnimalStatus` | `ALIVE` (default) or `DECEASED`, stored as `STRING` |
| `farmer` | `Farmer` | Required `@ManyToOne(fetch = FetchType.LAZY)` |
| `createdAt` | `LocalDateTime` | Set automatically on creation (`@PrePersist`), not updatable |

### Vaccination (`vaccinations`)
| Field | Java Type | Rule / Constraint |
|---|---|---|
| `id` | `Long` | Auto-generated PK (`IDENTITY`) |
| `animal` | `Animal` | Required `@ManyToOne(fetch = FetchType.LAZY)` |
| `vaccineName` | `String` | Required, max 100 chars |
| `vaccinationDate` | `LocalDate` | Required, not in the future |
| `nextDueDate` | `LocalDate` | Optional, must be strictly after `vaccinationDate` |
| `administeredBy` | `String` | Required (veterinarian name) |

## 5. Business Rules

| ID | Rule | HTTP Status |
|---|---|---|
| BR-1 | Farmer mobile must be unique | `409 Conflict` |
| BR-2 | Animal tag number must be unique | `409 Conflict` |
| BR-3 | An animal can only be registered to an `ACTIVE` farmer | `422 Unprocessable Entity` |
| BR-4 | Vaccination date cannot be before the animal's `dateOfBirth` | `422 Unprocessable Entity` |
| BR-5 | A `DECEASED` animal cannot be vaccinated | `422 Unprocessable Entity` |
| BR-6 | The same vaccine cannot be administered to the same animal twice within **30 days** (handles backdated records; exact 30-day gap is allowed) | `422 Unprocessable Entity` |
| BR-7 | A farmer cannot be set to `INACTIVE` while owning any `ALIVE` animal | `422 Unprocessable Entity` |
| BR-8 | *(Tier 2)* `DECEASED` is final — an animal cannot return to `ALIVE` | `422 Unprocessable Entity` |
| BR-9 | *(Tier 2)* Transfer target farmer must be `ACTIVE` and different from current owner; a `DECEASED` animal cannot be transferred | `422 Unprocessable Entity` |

## 6. HTTP Status Convention

| Status | Usage |
|---|---|
| `200 OK` | Successful read, update, status change, transfer, summary, due list |
| `201 Created` | Resource created (`POST /farmers`, `POST /animals`, `POST /animals/{id}/vaccinations`) |
| `400 Bad Request` | Bean validation failure, bad enum, malformed JSON, invalid query/path param, invalid pagination, `nextDueDate <= vaccinationDate` |
| `404 Not Found` | Requested farmer or animal does not exist |
| `409 Conflict` | Duplicate mobile (BR-1) or duplicate tagNumber (BR-2), including DB constraint violation |
| `422 Unprocessable Entity` | Business rule violation (BR-3 through BR-9) |
| `500 Internal Server Error` | Unexpected bugs only; never expose stack traces |

## 7. Standard Error Response Format

All error responses use this JSON structure (`fieldErrors` omitted unless validation errors are present):

```json
{
  "timestamp": "2026-12-21T10:15:30",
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

## 8. API Inventory

API specification files are created **incrementally** inside `specs/farmers/`, `specs/animals/`, and `specs/vaccinations/`, immediately before implementing each endpoint.

### Tier 1 (Completed)
1. `POST /api/v1/farmers` — [create-farmer.md](farmers/create-farmer.md) *(completed)*
2. `GET /api/v1/farmers/{id}` — [get-farmer-by-id.md](farmers/get-farmer-by-id.md) *(completed)*
3. `GET /api/v1/farmers` — [list-farmers.md](farmers/list-farmers.md) *(completed)*
4. `PUT /api/v1/farmers/{id}` — [update-farmer.md](farmers/update-farmer.md) *(completed)*
5. `PATCH /api/v1/farmers/{id}/status` — [update-farmer-status.md](farmers/update-farmer-status.md) *(completed)*
6. `POST /api/v1/animals` — [register-animal.md](animals/register-animal.md) *(completed)*
7. `GET /api/v1/animals/{id}` — [get-animal-by-id.md](animals/get-animal-by-id.md) *(completed)*
8. `GET /api/v1/animals` — [list-animals.md](animals/list-animals.md) *(completed)*
9. `POST /api/v1/animals/{id}/vaccinations` — [record-vaccination.md](vaccinations/record-vaccination.md) *(completed)*
10. `GET /api/v1/animals/{id}/vaccinations` — [get-vaccination-history.md](vaccinations/get-vaccination-history.md) *(completed)*

### Tier 2 (Pending)
11. `PATCH /api/v1/animals/{id}/status` — `specs/animals/update-animal-status.md` *(pending)*
12. `POST /api/v1/animals/{id}/transfer` — `specs/animals/transfer-animal.md` *(pending)*
13. `GET /api/v1/vaccinations/due` — `specs/vaccinations/get-due-vaccinations.md` *(pending)*
14. `GET /api/v1/farmers/{id}/summary` — `specs/farmers/get-farmer-summary.md` *(pending)*

## 9. Non-Functional Requirements

1. Layered architecture: `Controller -> Service -> Repository -> Database`.
2. Constructor injection via `@RequiredArgsConstructor`.
3. Separate request/response DTOs; never expose JPA entities.
4. Manual mapper classes (`FarmerMapper`, `AnimalMapper`, `VaccinationMapper`).
5. No unnecessary service interfaces, generic abstractions, or complex inheritance.
6. `@Transactional` on write operations and `@Transactional(readOnly = true)` on read operations.
7. DB-level unique constraints, pagination, filtering, and `GROUP BY` summary aggregation.
8. SLF4J logging throughout; zero `System.out.println`.
9. Swagger/OpenAPI annotations (`@Operation`, `@ApiResponses`, examples, schemas) on all endpoints.
10. Seed data via `CommandLineRunner`: 2 farmers, 4 animals, valid vaccinations (Kerala villages, Indian names).
11. At least 12 meaningful tests (JUnit 5, Mockito, MockMvc, repository/integration test).
12. `./mvnw clean verify` passes cleanly and `./mvnw spring-boot:run` starts with Swagger UI and H2 console accessible.

## 10. Assumptions

1. `village` and `administeredBy` have no maximum length restriction in the brief, so only `@NotBlank` is enforced and both columns use H2 `TEXT` to avoid artificial truncation.
2. `GET /api/v1/farmers/{id}/summary` counts **all** animals owned by the farmer (both `ALIVE` and `DECEASED`).
3. `GET /api/v1/vaccinations/due?withinDays=N` matches `nextDueDate` inclusively between `today` and `today.plusDays(N)` for `ALIVE` animals only, with `withinDays >= 0`.
4. BR-6 compares `vaccineName` case-insensitively after trimming whitespace (e.g., `"FMD"` and `" fmd "` are treated as the same vaccine).
5. String inputs `name`, `village`, `breed`, `vaccineName`, and `administeredBy` are trimmed before persistence/comparison.
6. Default pagination is `page = 0`, `size = 20`, max `size = 100`.
7. Setting a farmer or animal to the **same** status they already have (`ACTIVE -> ACTIVE`, `INACTIVE -> INACTIVE`, `ALIVE -> ALIVE`, `DECEASED -> DECEASED`) is idempotent and returns `200 OK`.
8. `PUT /api/v1/farmers/{id}` keeps `mobile` uniqueness check even if unchanged by ignoring the farmer's own current mobile (or using `existsByMobileAndIdNot`).
9. `GET /api/v1/animals/{id}/vaccinations` returns results ordered by `vaccinationDate DESC, id DESC` so same-day entries have deterministic ordering.
