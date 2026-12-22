# Animal Service - Register Animal

Registers a new animal under an existing `ACTIVE` farmer.

---

## 1. Endpoint

| HTTP Method | URL | Idempotent |
|---|---|---|
| `POST` | `/api/v1/animals` | No |

Base URL: `http://localhost:8080`

---

## 2. Summary

- Registers a new animal associated with an existing farmer specified by `farmerId`.
- Stores `tagNumber` as a `String` so leading zeros are preserved.
- Automatically assigns `id`, default `status` (`ALIVE`), and `createdAt` on the server.
- Trims optional `breed` before validation (if provided).
- Enforces unique `tagNumber` across all animals (BR-2).
- Allows registration only to an `ACTIVE` farmer (BR-3).

---

## 3. Request

### 3.1 Path Parameters

NIL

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
  "tagNumber": "001234567890",
  "species": "COW",
  "breed": "Vechur",
  "gender": "FEMALE",
  "dateOfBirth": "2024-03-15",
  "farmerId": 1
}
```

---

## 4. Validation and Business Rules

### 4.1 Field Validation

| Field | Type | Required | Validation Rules |
|---|---|---|---|
| `tagNumber` | `String` | Yes | Not blank; exactly 12 digits (`^\d{12}$`) |
| `species` | `Species` | Yes | Required; must be `COW`, `BUFFALO`, `GOAT`, `SHEEP`, or `PIG` |
| `breed` | `String` | No | Optional; maximum 50 characters (trimmed if non-null) |
| `gender` | `Gender` | Yes | Required; must be `MALE` or `FEMALE` |
| `dateOfBirth` | `LocalDate` | Yes | Required; ISO format `yyyy-MM-dd`; cannot be in the future (`@PastOrPresent`) |
| `farmerId` | `Long` | Yes | Required (`@NotNull`); must reference an existing farmer |

### 4.2 Business Rules

- **BR-2 (`409 Conflict`):** Animal `tagNumber` must be unique across all animals (`ALIVE` and `DECEASED`).
- **BR-3 (`422 Unprocessable Entity`):** An animal can only be registered to an `ACTIVE` farmer.

---

## 5. Response

### 5.1 Success Response

**Status Code:** `201 Created`

```json
{
  "id": 1,
  "tagNumber": "001234567890",
  "species": "COW",
  "breed": "Vechur",
  "gender": "FEMALE",
  "dateOfBirth": "2024-03-15",
  "status": "ALIVE",
  "farmerId": 1,
  "farmerName": "Rajan Nair",
  "createdAt": "2026-12-22T12:10:00"
}
```

### 5.2 Error Responses

| Status Code | Reason / Condition | Error Response Payload Example |
|---|---|---|
| `400 Bad Request` | Field validation failed | `{"timestamp":"2026-12-22T12:10:00","status":400,"error":"Bad Request","message":"Validation failed","path":"/api/v1/animals","fieldErrors":[{"field":"tagNumber","message":"must be exactly 12 digits"}]}` |
| `400 Bad Request` | Invalid enum, invalid date, or malformed JSON | `{"timestamp":"2026-12-22T12:10:00","status":400,"error":"Bad Request","message":"Invalid value 'DOG' for field 'species'. Allowed values: COW, BUFFALO, GOAT, SHEEP, PIG","path":"/api/v1/animals"}` |
| `404 Not Found` | Farmer with given `farmerId` does not exist | `{"timestamp":"2026-12-22T12:10:00","status":404,"error":"Not Found","message":"Farmer not found with id: 999","path":"/api/v1/animals"}` |
| `409 Conflict` | Duplicate animal tag number (BR-2) | `{"timestamp":"2026-12-22T12:10:00","status":409,"error":"Conflict","message":"Animal with tagNumber '001234567890' already exists","path":"/api/v1/animals"}` |
| `422 Unprocessable Entity` | Farmer is `INACTIVE` (BR-3) | `{"timestamp":"2026-12-22T12:10:00","status":422,"error":"Unprocessable Entity","message":"Cannot register animal to inactive farmer with id: 2","path":"/api/v1/animals"}` |
| `500 Internal Server Error` | Unexpected server error | `{"timestamp":"2026-12-22T12:10:00","status":500,"error":"Internal Server Error","message":"An unexpected internal server error occurred","path":"/api/v1/animals"}` |
