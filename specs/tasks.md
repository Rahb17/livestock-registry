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
- [x] **Data Seeding** — Add `DataSeeder` (`CommandLineRunner`, `@Profile("!test")`) with 2 `ACTIVE` farmers, 4 animals (3 `ALIVE`, 1 `DECEASED`), and 4 valid vaccinations with relative due dates within 7 days.
- [x] **Audit Fixes** — Handle `HttpRequestMethodNotSupportedException` (`405` + `Allow` header) and `HttpMediaTypeNotSupportedException` (`415` + `Accept` header) in `GlobalExceptionHandler` with MockMvc tests; sync `specs/design.md`, `specs/requirements.md`, and `README.md`.
- [x] **Pagination Overflow Fix** — Add reusable `PaginationValidator` + `InvalidPaginationException` (`400`) preventing JPA `Integer.MAX_VALUE` offset overflow and `PageImpl.hasNext()` wrap-around (`page=Integer.MAX_VALUE`) on both `GET /api/v1/farmers` and `GET /api/v1/animals`, with regression tests and updated docs.
- [ ] **Final Documentation & Verification** — Write `README.md`, run `./mvnw clean verify`, and verify `./mvnw spring-boot:run`, Swagger UI, H2 console, and all 14 endpoints.

## API Implementation Checklist

### Farmers (Tier 1 & Tier 2)
- [x] `POST /api/v1/farmers` ([create-farmer.md](farmers/create-farmer.md))
- [x] `GET /api/v1/farmers/{id}` ([get-farmer-by-id.md](farmers/get-farmer-by-id.md))
- [x] `GET /api/v1/farmers` ([list-farmers.md](farmers/list-farmers.md))
- [x] `PUT /api/v1/farmers/{id}` ([update-farmer.md](farmers/update-farmer.md))
- [x] `PATCH /api/v1/farmers/{id}/status` ([update-farmer-status.md](farmers/update-farmer-status.md))
- [ ] `GET /api/v1/farmers/{id}/summary` (`specs/farmers/get-farmer-summary.md` — Tier 2, spec not created yet)

### Animals (Tier 1 & Tier 2)
- [x] `POST /api/v1/animals` ([register-animal.md](animals/register-animal.md))
- [x] `GET /api/v1/animals/{id}` ([get-animal-by-id.md](animals/get-animal-by-id.md))
- [x] `GET /api/v1/animals` ([list-animals.md](animals/list-animals.md))
- [ ] `PATCH /api/v1/animals/{id}/status` (`specs/animals/update-animal-status.md` — Tier 2, spec not created yet)
- [ ] `POST /api/v1/animals/{id}/transfer` (`specs/animals/transfer-animal.md` — Tier 2, spec not created yet)

### Vaccinations (Tier 1 & Tier 2)
- [x] `POST /api/v1/animals/{id}/vaccinations` ([record-vaccination.md](vaccinations/record-vaccination.md))
- [x] `GET /api/v1/animals/{id}/vaccinations` ([get-vaccination-history.md](vaccinations/get-vaccination-history.md))
- [ ] `GET /api/v1/vaccinations/due` (`specs/vaccinations/get-due-vaccinations.md` — Tier 2, spec not created yet)

## Business Rules Checklist

- [x] BR-1: Farmer mobile must be unique (`409`)
- [x] BR-2: Animal tag number must be unique (`409`)
- [x] BR-3: Animal can only be registered to an `ACTIVE` farmer (`422`)
- [x] BR-4: Vaccination date cannot be before animal's `dateOfBirth` (`422`)
- [x] BR-5: `DECEASED` animal cannot be vaccinated (`422`)
- [x] BR-6: Same vaccine cannot be given to same animal twice within 30 days (`422`, backdates + 30-day boundary tested)
- [x] BR-7: Farmer owning `ALIVE` animals cannot become `INACTIVE` (`422`)
- [ ] BR-8: `DECEASED` animal cannot return to `ALIVE` (`422`)
- [ ] BR-9: Animal transfer requires different `ACTIVE` target farmer and `ALIVE` animal (`422`)
