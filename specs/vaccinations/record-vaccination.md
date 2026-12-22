# Vaccination Service - Record Vaccination

Records a vaccination administered to an existing `ALIVE` animal.

---

## 1. Endpoint

| HTTP Method | URL | Idempotent |
|---|---|---|
| `POST` | `/api/v1/animals/{id}/vaccinations` | No |

Base URL: `http://localhost:8080`

---

## 2. Summary

- Records a new vaccination linked to the animal specified by path parameter `id`.
- Trims leading and trailing whitespace from `vaccineName` and `administeredBy` before validation.
- Validates that optional `nextDueDate` is strictly after `vaccinationDate` when provided.
- Rejects vaccinations for `DECEASED` animals (BR-5) and dates before the animal's `dateOfBirth` (BR-4).
- Prevents administering the same vaccine to the same animal twice within 30 days (BR-6), including backdated records, while allowing records exactly 30 days apart.

---

## 3. Request

### 3.1 Path Parameters

| Name | Type | Required | Description | Example |
|---|---|---|---|---|
| `id` | `Long` | Yes | Unique animal identifier | `1` |

### 3.2 Query Parameters

NIL

### 3.3 Headers

| Name | Required | Description | Example |
|---|---|---|---|
| `Content-Type` | Yes | Request body format | `application/json` |
| `Accept` | No | Expected response format | `application/json` |

### 3.4 Body

```json
{
  "vaccineName": "FMD",
  "vaccinationDate": "2026-11-15",
  "nextDueDate": "2027-05-15",
  "administeredBy": "Dr. Suresh Menon"
}
```

---

## 4. Validation and Business Rules

### 4.1 Field Validation

| Field | Type | Required | Validation Rules |
|---|---|---|---|
| `id` | `Long` | Yes | Must be a valid numeric `Long` value |
| `vaccineName` | `String` | Yes | Trimmed before validation; not blank; maximum 100 characters |
| `vaccinationDate` | `LocalDate` | Yes | Required; ISO format `yyyy-MM-dd`; cannot be in the future (`@PastOrPresent`) |
| `nextDueDate` | `LocalDate` | No | Optional; ISO format `yyyy-MM-dd`; if provided, must be strictly after `vaccinationDate` |
| `administeredBy` | `String` | Yes | Trimmed before validation; not blank |

### 4.2 Business Rules

- **BR-4 (`422 Unprocessable Entity`):** `vaccinationDate` cannot be before the animal's `dateOfBirth`.
- **BR-5 (`422 Unprocessable Entity`):** A `DECEASED` animal cannot be vaccinated.
- **BR-6 (`422 Unprocessable Entity`):** The same vaccine cannot be administered to the same animal twice within **30 days**:
  - Same date (0 days apart) or 1–29 days apart (before **or** after, including backdated records) → rejected (`422`).
  - Exactly **30 days** apart (before or after) → allowed (`201`).
  - Vaccine names are compared case-insensitively after trimming whitespace (e.g., `"FMD"` and `" fmd "` match).
  - Different vaccines on the same date are allowed.
  - Enforced independently per animal.

---

## 5. Response

### 5.1 Success Response

**Status Code:** `201 Created`

```json
{
  "id": 1,
  "animalId": 1,
  "animalTagNumber": "001234567890",
  "vaccineName": "FMD",
  "vaccinationDate": "2026-11-15",
  "nextDueDate": "2027-05-15",
  "administeredBy": "Dr. Suresh Menon"
}
```

### 5.2 Error Responses

| Status Code | Reason / Condition | Error Response Payload Example |
|---|---|---|
| `400 Bad Request` | Field or cross-field date validation failed | `{"timestamp":"2026-12-22T12:45:00","status":400,"error":"Bad Request","message":"Validation failed","path":"/api/v1/animals/1/vaccinations","fieldErrors":[{"field":"nextDueDate","message":"must be after vaccinationDate"}]}` |
| `400 Bad Request` | Invalid animal ID, invalid date, or malformed JSON | `{"timestamp":"2026-12-22T12:45:00","status":400,"error":"Bad Request","message":"Invalid value 'abc' for parameter 'id'","path":"/api/v1/animals/abc/vaccinations"}` |
| `404 Not Found` | Animal with given `id` does not exist | `{"timestamp":"2026-12-22T12:45:00","status":404,"error":"Not Found","message":"Animal not found with id: 999","path":"/api/v1/animals/999/vaccinations"}` |
| `422 Unprocessable Entity` | `vaccinationDate` before animal's `dateOfBirth` (BR-4) | `{"timestamp":"2026-12-22T12:45:00","status":422,"error":"Unprocessable Entity","message":"Vaccination date cannot be before animal date of birth (2024-03-15)","path":"/api/v1/animals/1/vaccinations"}` |
| `422 Unprocessable Entity` | Animal is `DECEASED` (BR-5) | `{"timestamp":"2026-12-22T12:45:00","status":422,"error":"Unprocessable Entity","message":"Cannot vaccinate deceased animal with id: 2","path":"/api/v1/animals/2/vaccinations"}` |
| `422 Unprocessable Entity` | Duplicate vaccine within 30 days (BR-6) | `{"timestamp":"2026-12-22T12:45:00","status":422,"error":"Unprocessable Entity","message":"Vaccine 'FMD' was already administered to animal 1 within 30 days","path":"/api/v1/animals/1/vaccinations"}` |
| `500 Internal Server Error` | Unexpected server error | `{"timestamp":"2026-12-22T12:45:00","status":500,"error":"Internal Server Error","message":"An unexpected internal server error occurred","path":"/api/v1/animals/1/vaccinations"}` |
