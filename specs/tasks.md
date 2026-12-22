# Livestock Registry Mini-Service — Development Tasks

## Incremental Spec-Driven Workflow (Per API)

1. Create the individual API specification file in `specs/<module>/`.
2. Explain the specification and implementation approach.
3. Wait for approval.
4. Implement the API according to the specification.
5. Write relevant tests.
6. Verify the implementation.
7. Update the API specification and `tasks.md`.
8. Suggest a meaningful Git commit message.
9. Wait for approval before starting the next API.

## Project Foundation Checklist

- [x] **Stage 1** — Locate JDK 21, initialize Git repo, configure `pom.xml`, create Maven Wrapper, base package structure, `specs/` folder structure, `requirements.md`, `design.md`, and `tasks.md`.
- [x] **Stage 2** — Configure H2/JPA/Swagger in `application.properties`, add `OpenApiConfig`, create enums (`FarmerStatus`, `AnimalStatus`, `Species`, `Gender`), entities (`Farmer`, `Animal`, `Vaccination`), error DTOs (`ApiErrorResponse`, `FieldErrorDetail`), custom exceptions (`ResourceNotFoundException`, `DuplicateResourceException`, `BusinessRuleException`), and `GlobalExceptionHandler`.
- [ ] **Data Seeding** — Add `DataSeeder` (`CommandLineRunner`).
- [ ] **Final Documentation & Verification** — Write `README.md`, run `./mvnw clean verify`, and verify `./mvnw spring-boot:run`, Swagger UI, H2 console, and all 14 endpoints.

## API Implementation Checklist

### Farmers (Tier 1 & Tier 2)
- [x] `POST /api/v1/farmers` ([create-farmer.md](farmers/create-farmer.md))
- [ ] `GET /api/v1/farmers/{id}` (`specs/farmers/get-farmer-by-id.md` — spec not created yet)
- [ ] `GET /api/v1/farmers` (`specs/farmers/list-farmers.md` — spec not created yet)
- [ ] `PUT /api/v1/farmers/{id}` (`specs/farmers/update-farmer.md` — spec not created yet)
- [ ] `PATCH /api/v1/farmers/{id}/status` (`specs/farmers/update-farmer-status.md` — spec not created yet)
- [ ] `GET /api/v1/farmers/{id}/summary` (`specs/farmers/get-farmer-summary.md` — Tier 2, spec not created yet)

### Animals (Tier 1 & Tier 2)
- [ ] `POST /api/v1/animals` (`specs/animals/register-animal.md` — spec not created yet)
- [ ] `GET /api/v1/animals/{id}` (`specs/animals/get-animal-by-id.md` — spec not created yet)
- [ ] `GET /api/v1/animals` (`specs/animals/list-animals.md` — spec not created yet)
- [ ] `PATCH /api/v1/animals/{id}/status` (`specs/animals/update-animal-status.md` — Tier 2, spec not created yet)
- [ ] `POST /api/v1/animals/{id}/transfer` (`specs/animals/transfer-animal.md` — Tier 2, spec not created yet)

### Vaccinations (Tier 1 & Tier 2)
- [ ] `POST /api/v1/animals/{id}/vaccinations` (`specs/vaccinations/record-vaccination.md` — spec not created yet)
- [ ] `GET /api/v1/animals/{id}/vaccinations` (`specs/vaccinations/get-vaccination-history.md` — spec not created yet)
- [ ] `GET /api/v1/vaccinations/due` (`specs/vaccinations/get-due-vaccinations.md` — Tier 2, spec not created yet)

## Business Rules Checklist

- [x] BR-1: Farmer mobile must be unique (`409`) *(implemented for `POST /api/v1/farmers`; update check pending for `PUT /api/v1/farmers/{id}`)*
- [ ] BR-2: Animal tag number must be unique (`409`)
- [ ] BR-3: Animal can only be registered to an `ACTIVE` farmer (`422`)
- [ ] BR-4: Vaccination date cannot be before animal's `dateOfBirth` (`422`)
- [ ] BR-5: `DECEASED` animal cannot be vaccinated (`422`)
- [ ] BR-6: Same vaccine cannot be given to same animal twice within 30 days (`422`, backdates + 30-day boundary tested)
- [ ] BR-7: Farmer owning `ALIVE` animals cannot become `INACTIVE` (`422`)
- [ ] BR-8: `DECEASED` animal cannot return to `ALIVE` (`422`)
- [ ] BR-9: Animal transfer requires different `ACTIVE` target farmer and `ALIVE` animal (`422`)
