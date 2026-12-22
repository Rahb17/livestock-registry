# Java / Spring Boot Assessment — Livestock Registry Mini-Service

**Audience:** the 3 developers being assessed (1 fresher, 2 with ~2 years' experience)
**Effort:** about 6–8 focused hours
**Start:** Mon 21 Dec 2026 | **Submit by:** Tue 22 Dec 2026, 6:00 PM

---

## 1. Goal

Build a small backend service that tracks **farmers**, their **animals** and the animals' **vaccinations**.
This is a cut-down version of the kind of work we do on our real project. We want to see how you design, code, validate, test and explain a Spring Boot service — not how many features you can cram in.

**Quality beats quantity.** A smaller scope that is correct, clean and tested scores higher than everything half-working.

## 2. Ground rules

1. Work **individually**. Do not share code with the other candidates.
2. You may use the internet, documentation and AI assistants. **But you must be able to explain every line** in a 20–30 minute walkthrough, and we will ask you to make a small change live. Code you cannot explain counts against you.
3. If a requirement is unclear, make a sensible assumption and **write it in the README** (section "Assumptions"). Do not wait for answers.
4. Commit regularly (at least 5 meaningful commits). We read the history.

## 3. Mandatory tech stack

| Item | Requirement |
|---|---|
| Java | 17 or 21 |
| Framework | Spring Boot 3.x (Web, Data JPA, Validation) |
| Build | Maven (or Gradle) with a wrapper so it runs with one command |
| Database | **H2 in-memory**, schema created by JPA (`ddl-auto`) or `schema.sql` |
| API docs | **Swagger UI** via `springdoc-openapi-starter-webmvc-ui` |
| Tests | JUnit 5 + Mockito (+ MockMvc for controller tests) |
| Optional | Lombok / MapStruct allowed |

Must work with: `./mvnw spring-boot:run` → Swagger at `http://localhost:8080/swagger-ui.html`, H2 console at `/h2-console`.

## 4. Data model

### Farmer
| Field | Rule |
|---|---|
| id | auto-generated Long |
| name | required, 2–100 chars |
| mobile | required, exactly 10 digits, starts with 6–9, **unique** |
| village | required |
| status | `ACTIVE` (default) or `INACTIVE` |
| createdAt | set automatically |

### Animal
| Field | Rule |
|---|---|
| id | auto-generated Long |
| tagNumber | required, exactly 12 digits, **unique** |
| species | required enum: `COW, BUFFALO, GOAT, SHEEP, PIG` |
| breed | optional, max 50 chars |
| gender | required enum: `MALE, FEMALE` |
| dateOfBirth | required, not in the future |
| status | `ALIVE` (default) or `DECEASED` |
| farmer | required, many animals → one farmer |
| createdAt | set automatically |

### Vaccination
| Field | Rule |
|---|---|
| id | auto-generated Long |
| animal | required, many vaccinations → one animal |
| vaccineName | required, max 100 chars |
| vaccinationDate | required, not in the future |
| nextDueDate | optional, must be after `vaccinationDate` |
| administeredBy | required (vet name) |

## 5. Business rules

| ID | Rule | HTTP result |
|---|---|---|
| BR-1 | Farmer mobile must be unique | 409 |
| BR-2 | Animal tag number must be unique | 409 |
| BR-3 | An animal can only be registered to an **ACTIVE** farmer | 422 |
| BR-4 | Vaccination date cannot be before the animal's date of birth | 422 |
| BR-5 | A **DECEASED** animal cannot be vaccinated | 422 |
| BR-6 | The same vaccine cannot be given to the same animal twice within **30 days** | 422 |
| BR-7 | A farmer cannot be set to INACTIVE while owning any ALIVE animal | 422 |
| BR-8 | *(Tier 2)* DECEASED is final — an animal cannot go back to ALIVE | 422 |
| BR-9 | *(Tier 2)* Transfer target farmer must be ACTIVE, different from the current owner; a DECEASED animal cannot be transferred | 422 |

### HTTP status convention (use exactly this)
`200` OK · `201` created · `400` invalid input (bean validation, bad enum, malformed JSON, bad param) · `404` not found · `409` uniqueness conflict · `422` business rule violated · `500` only for genuine bugs, never for bad input.

## 6. API specification

Base path: `/api/v1`. JSON only.

### Tier 1 — required for everyone
| Method & path | Purpose | Success |
|---|---|---|
| `POST /farmers` | Create farmer | 201 + body |
| `GET /farmers/{id}` | Get one farmer | 200 |
| `GET /farmers?page=&size=&status=` | List farmers, paginated, optional status filter | 200 (page) |
| `PUT /farmers/{id}` | Update name / village / mobile | 200 |
| `PATCH /farmers/{id}/status` | Body `{"status":"INACTIVE"}` | 200 |
| `POST /animals` | Register animal (body has `farmerId`) | 201 |
| `GET /animals/{id}` | Get one animal | 200 |
| `GET /animals?species=&status=&farmerId=&page=&size=` | List animals, all filters optional, paginated | 200 (page) |
| `POST /animals/{id}/vaccinations` | Record a vaccination | 201 |
| `GET /animals/{id}/vaccinations` | Vaccination history, newest first | 200 |

| Method & path | Purpose |
|---|---|
| `PATCH /animals/{id}/status` | Mark DECEASED (BR-8) |
| `POST /animals/{id}/transfer` | Body `{"newFarmerId":2}` (BR-9) |
| `GET /vaccinations/due?withinDays=7` | Vaccinations whose `nextDueDate` is within the next N days, for ALIVE animals only |
| `GET /farmers/{id}/summary` | `{"farmerId":1,"totalAnimals":5,"bySpecies":{"COW":3,"GOAT":2}}` — must be computed by a **database query**, not by loading everything into memory |

### Tier 3 — stretch (only if Tiers 1–2 are solid)
Pick any: ownership-transfer history table · JPA auditing (`createdAt/updatedAt`) · optimistic locking (`@Version`) · Spring Security with basic auth and two roles · Dockerfile · soft delete.

## 7. Error response format (all errors, no exceptions)

```json
{
  "timestamp": "2026-12-21T10:15:30",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/v1/farmers",
  "fieldErrors": [
    { "field": "mobile", "message": "must be a 10-digit number starting with 6-9" }
  ]
}
```
`fieldErrors` is only present for validation errors. A stack trace must **never** reach the client.

## 8. Non-functional requirements

1. **Layering:** controller → service → repository. No business logic in controllers, no repository calls from controllers.
2. **DTOs:** do not expose JPA entities in API responses or requests.
3. **Validation:** Jakarta Bean Validation on request DTOs; business rules in the service layer.
4. **Global exception handling:** one `@RestControllerAdvice`.
5. **Persistence:** proper relationships, DB-level unique constraints, pagination done in the database.
6. **Transactions:** use `@Transactional` where it matters.
7. **Logging:** SLF4J, meaningful messages at the right level. No `System.out.println`.
8. **Swagger:** every endpoint visible with a summary, example request bodies and the error responses documented.
9. **Seed data:** a small `data.sql` or `CommandLineRunner` with 2 farmers, 4 animals, a few vaccinations so we can click through Swagger immediately.
10. **Tests:**
    - Fresher: at least **6** meaningful tests (service-level unit tests with Mockito, plus at least 2 controller tests).
    - 2-year developers: at least **12** tests, including service rules (BR-3…BR-9), controller tests with MockMvc, and one repository or integration test.



## 10. Deliverables

1. A **Git repository** (GitHub/GitLab link, or a zip including `.git`).
2. `README.md` containing:
   - How to build, run and test (exact commands)
   - Swagger and H2 console URLs and the H2 JDBC URL
   - Short architecture note (packages and why)
   - **Assumptions** you made
   - What is done, what is not done, and what you would do next
3. Passing tests (`./mvnw clean verify` must succeed from a clean checkout).


Good luck — build it like you would build something you have to maintain next month.
