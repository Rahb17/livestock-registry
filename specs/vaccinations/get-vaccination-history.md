# Vaccination Service - Get Vaccination History

Retrieves the full vaccination history for an animal, ordered from newest to oldest.

---

## 1. Endpoint

| HTTP Method | URL | Idempotent |
|---|---|---|
| `GET` | `/api/v1/animals/{id}/vaccinations` | Yes |

Base URL: `http://localhost:8080`

---

## 2. Summary

- Verifies that the animal with the given `id` exists (`404` if missing).
- Returns vaccination history for both `ALIVE` and `DECEASED` animals.
- Sorts records at the database level by `vaccinationDate` descending, then `id` descending for deterministic ordering of same-day vaccinations.
- Reuses `VaccinationResponse` (including `animalId` and `animalTagNumber`) without pagination.
- Returns `200 OK` with an empty JSON array `[]` when an existing animal has no vaccinations.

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
| `Accept` | No | Expected response format | `application/json` |

### 3.4 Body

NIL

---

## 4. Validation and Business Rules

### 4.1 Field Validation

| Field | Type | Required | Validation Rules |
|---|---|---|---|
| `id` | `Long` | Yes | Must be a valid numeric `Long` value |

### 4.2 Business Rules

- Results must be returned newest first (`vaccinationDate DESC`, secondary `id DESC`) using database-level sorting.
- No pagination is applied (returns a JSON array).

---

## 5. Response

### 5.1 Success Response

**Status Code:** `200 OK`

```json
[
  {
    "id": 2,
    "animalId": 1,
    "animalTagNumber": "001234567890",
    "vaccineName": "HS",
    "vaccinationDate": "2026-11-15",
    "nextDueDate": "2027-05-15",
    "administeredBy": "Dr. Anita Nair"
  },
  {
    "id": 1,
    "animalId": 1,
    "animalTagNumber": "001234567890",
    "vaccineName": "FMD",
    "vaccinationDate": "2026-10-01",
    "nextDueDate": "2027-04-01",
    "administeredBy": "Dr. Suresh Menon"
  }
]
```

### 5.2 Error Responses

| Status Code | Reason / Condition | Error Response Payload Example |
|---|---|---|
| `400 Bad Request` | Invalid (non-numeric) path parameter `id` | `{"timestamp":"2026-12-22T12:55:00","status":400,"error":"Bad Request","message":"Invalid value 'abc' for parameter 'id'","path":"/api/v1/animals/abc/vaccinations"}` |
| `404 Not Found` | Animal with given `id` does not exist | `{"timestamp":"2026-12-22T12:55:00","status":404,"error":"Not Found","message":"Animal not found with id: 999","path":"/api/v1/animals/999/vaccinations"}` |
| `500 Internal Server Error` | Unexpected server error | `{"timestamp":"2026-12-22T12:55:00","status":500,"error":"Internal Server Error","message":"An unexpected internal server error occurred","path":"/api/v1/animals/1/vaccinations"}` |
