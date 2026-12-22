# Animal Service - List Animals

Retrieves a paginated list of animals with optional `species`, `status`, and `farmerId` filters.

---

## 1. Endpoint

| HTTP Method | URL | Idempotent |
|---|---|---|
| `GET` | `/api/v1/animals` | Yes |

Base URL: `http://localhost:8080`

---

## 2. Summary

- Returns a paginated list of animals ordered consistently by animal `id` ascending.
- Supports individual or combined optional filters: `species`, `status`, and `farmerId`.
- Performs filtering, sorting, and pagination at the database level.
- Includes `farmerId` and `farmerName` in each `AnimalResponse` without triggering N+1 queries.
- Reuses `PageResponse<AnimalResponse>` with pagination metadata.
- Returns `200 OK` with an empty `content` array when no matching records exist (including when `farmerId` matches no animals).

---

## 3. Request

### 3.1 Path Parameters

NIL

### 3.2 Query Parameters

| Name | Type | Required | Description | Example |
|---|---|---|---|---|
| `species` | `Species` | No | Optional filter: `COW`, `BUFFALO`, `GOAT`, `SHEEP`, `PIG` | `COW` |
| `status` | `AnimalStatus` | No | Optional filter: `ALIVE`, `DECEASED` | `ALIVE` |
| `farmerId` | `Long` | No | Optional filter by owning farmer ID | `1` |
| `page` | `int` | No | Zero-based page index (default: `0`) | `0` |
| `size` | `int` | No | Records per page, `1–100` (default: `20`) | `10` |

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
| `species` | `Species` | No | Must be `COW`, `BUFFALO`, `GOAT`, `SHEEP`, or `PIG` if provided |
| `status` | `AnimalStatus` | No | Must be `ALIVE` or `DECEASED` if provided |
| `farmerId` | `Long` | No | Must be a valid numeric `Long` if provided |
| `page` | `int` | No | Must be a valid integer between `0` and `2147483646` (default: `0`); `(long) page * size` must not exceed `2147483647` |
| `size` | `int` | No | Must be a valid integer between `1` and `100` (default: `20`) |

### 4.2 Business Rules

- Filtering, sorting (`id` ascending), and pagination execute in the database (not in memory).
- Associated farmer details are fetched efficiently in the same data query to prevent the N+1 query problem.

---

## 5. Response

### 5.1 Success Response

**Status Code:** `200 OK`

```json
{
  "content": [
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
  ],
  "totalElements": 1,
  "totalPages": 1,
  "size": 20,
  "number": 0,
  "numberOfElements": 1,
  "first": true,
  "last": true,
  "empty": false
}
```

### 5.2 Error Responses

| Status Code | Reason / Condition | Error Response Payload Example |
|---|---|---|
| `400 Bad Request` | Invalid `page` or `size` (e.g., `page=-1`, `size=0`, `size=101`) | `{"timestamp":"2026-12-22T12:30:00","status":400,"error":"Bad Request","message":"Validation failed","path":"/api/v1/animals","fieldErrors":[{"field":"size","message":"must be less than or equal to 100"}]}` |
| `400 Bad Request` | Invalid enum (`species`/`status`), non-numeric param, `page > 2147483646`, or `page * size > 2147483647` | `{"timestamp":"2026-12-22T12:30:00","status":400,"error":"Bad Request","message":"Page offset (2147483660) exceeds maximum supported value (2147483647)","path":"/api/v1/animals"}` |
| `500 Internal Server Error` | Unexpected server error | `{"timestamp":"2026-12-22T12:30:00","status":500,"error":"Internal Server Error","message":"An unexpected internal server error occurred","path":"/api/v1/animals"}` |
