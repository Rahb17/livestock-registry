# Livestock Registry Mini-Service

REST backend service built with Java 21 and Spring Boot 3 for tracking **farmers**, **animals**, and **vaccinations**.

## Assumptions

- **Pagination defaults and cap:** `GET /api/v1/farmers` defaults to `page=0` and `size=20`, sorted by `id` ascending. Maximum page size is capped at `100` as a performance safeguard.
- **Full-update `PUT` semantics:** `PUT /api/v1/farmers/{id}` is treated as a full update of the three editable fields (`name`, `mobile`, `village`). `id`, `status`, and `createdAt` are preserved unchanged. Status changes are handled separately via `PATCH /api/v1/farmers/{id}/status`.
- **Unrestricted `village` length:** The assessment does not specify a max length for `village`, so only `@NotBlank` is enforced and the column uses H2 `TEXT` to avoid artificial truncation.
- **Pre-validation trimming:** Leading and trailing whitespace is trimmed from `name` and `village` before Jakarta Bean Validation runs.
- **Unique mobile enforcement (BR-1):** `mobile` uniqueness applies globally across both `ACTIVE` and `INACTIVE` farmers. On update, a farmer may retain their own current mobile number.
- **Idempotent status updates:** Setting a farmer to the same status they already hold (`ACTIVE -> ACTIVE` or `INACTIVE -> INACTIVE`) succeeds with `200 OK` (BR-7 is still checked whenever the target status is `INACTIVE`).

*(Full README sections — architecture, API table, commands, Swagger/H2 URLs, completed/pending/future — will be finalized after all Tier 1 and Tier 2 APIs are complete.)*
