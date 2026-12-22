# Livestock Registry Mini-Service

REST backend service built with Java 21 and Spring Boot 3 for tracking **farmers**, **animals**, and **vaccinations**.

## Assumptions

- **Pagination defaults and cap:** `GET /api/v1/farmers` and `GET /api/v1/animals` default to `page=0` and `size=20`, sorted by `id` ascending. Maximum page size is capped at `100` as a performance safeguard.
- **Animal `farmerId` filter with no matches:** `GET /api/v1/animals?farmerId=999` returns `200 OK` with an empty `content` page (no extra existence query error).
- **Full-update `PUT` semantics:** `PUT /api/v1/farmers/{id}` is treated as a full update of the three editable fields (`name`, `mobile`, `village`). `id`, `status`, and `createdAt` are preserved unchanged. Status changes are handled separately via `PATCH /api/v1/farmers/{id}/status`.
- **Unrestricted `village` length:** The assessment does not specify a max length for `village`, so only `@NotBlank` is enforced and the column uses H2 `TEXT` to avoid artificial truncation.
- **Unrestricted `administeredBy` length:** The assessment specifies `administeredBy` as required without a max length, so only `@NotBlank` is enforced and the column uses H2 `TEXT`.
- **Pre-validation trimming:** Leading and trailing whitespace is trimmed from `name` and `village` before Jakarta Bean Validation runs.
- **Unique mobile enforcement (BR-1):** `mobile` uniqueness applies globally across both `ACTIVE` and `INACTIVE` farmers. On update, a farmer may retain their own current mobile number.
- **Idempotent status updates:** Setting a farmer to the same status they already hold (`ACTIVE -> ACTIVE` or `INACTIVE -> INACTIVE`) succeeds with `200 OK` (BR-7 is still checked whenever the target status is `INACTIVE`).
- **BR-6 30-day duplicate vaccine window:** Enforced per animal using case-insensitive trimmed `vaccineName` matching. Records 0–29 days apart (before or after the new `vaccinationDate`, handling backdated entries) are rejected with `422`. Records **exactly 30 days** apart and different vaccines on the same date are allowed.
- **Vaccination history ordering:** `GET /api/v1/animals/{id}/vaccinations` returns a non-paginated array sorted by `vaccinationDate DESC, id DESC` so same-day vaccinations have deterministic newest-first ordering.

*(Full README sections — architecture, API table, commands, Swagger/H2 URLs, completed/pending/future — will be finalized after all Tier 1 and Tier 2 APIs are complete.)*
