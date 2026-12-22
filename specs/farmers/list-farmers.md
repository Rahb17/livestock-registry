# Farmer Service - List Farmers

Retrieves a paginated list of farmers with an optional status filter.

---

## 1. Endpoint

| HTTP Method | URL | Idempotent |
|---|---|---|
| `GET` | `/api/v1/farmers` | Yes |

Base URL: `http://localhost:8080`

---

## 2. Summary

- Returns a paginated list of farmers ordered consistently by farmer `id` ascending.
- Returns both `ACTIVE` and `INACTIVE` farmers when `status` is omitted.
- Filters by `ACTIVE` or `INACTIVE` when `status` is provided.
- Performs pagination and filtering at the database level.
- Includes pagination metadata (`totalElements`, `totalPages`, `size`, `number`, `first`, `last`, `empty`).
- Returns `200 OK` with an empty `content` array when no matching records exist.

---

## 3. Request

### 3.1 Path Parameters

NIL

### 3.2 Query Parameters

| Name | Type | Required | Description | Example |
|---|---|---|---|---|
| `page` | `int` | No | Zero-based page index (default: `0`) | `0` |
| `size` | `int` | No | Number of records per page (default: `20`) | `10` |
| `status` | `FarmerStatus` | No | Optional filter: `ACTIVE` or `INACTIVE` | `ACTIVE` |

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
| `page` | `int` | No | Must be a valid integer between `0` and `2147483646` (default: `0`); `(long) page * size` must not exceed `2147483647` |
| `size` | `int` | No | Must be a valid integer between `1` and `100` (default: `20`) |
| `status` | `FarmerStatus` | No | Must be `ACTIVE` or `INACTIVE` if provided |

### 4.2 Business Rules

- Pagination, sorting (`id` ascending), and optional status filtering are performed in the database (not in memory).

---

## 5. Response

### 5.1 Success Response

**Status Code:** `200 OK`

```json
{
  "content": [
    {
      "id": 1,
      "name": "Rajan Nair",
      "mobile": "9847123456",
      "village": "Kottayam",
      "status": "ACTIVE",
      "createdAt": "2026-12-22T09:40:15"
    },
    {
      "id": 2,
      "name": "Meera Menon",
      "mobile": "9895234567",
      "village": "Thrissur",
      "status": "ACTIVE",
      "createdAt": "2026-12-22T09:41:00"
    }
  ],
  "totalElements": 2,
  "totalPages": 1,
  "size": 20,
  "number": 0,
  "numberOfElements": 2,
  "first": true,
  "last": true,
  "empty": false
}
```

### 5.2 Error Responses

| Status Code | Reason / Condition | Error Response Payload Example |
|---|---|---|
| `400 Bad Request` | Invalid `page` or `size` value (e.g., `page=-1`, `size=0`, `size=101`) | `{"timestamp":"2026-12-22T10:15:00","status":400,"error":"Bad Request","message":"Validation failed","path":"/api/v1/farmers","fieldErrors":[{"field":"size","message":"must be greater than or equal to 1"}]}` |
| `400 Bad Request` | Invalid `status` enum, non-numeric `page`/`size`, `page > 2147483646`, or `page * size > 2147483647` | `{"timestamp":"2026-12-22T10:15:00","status":400,"error":"Bad Request","message":"Page offset (2147483660) exceeds maximum supported value (2147483647)","path":"/api/v1/farmers"}` |
| `500 Internal Server Error` | Unexpected server error | `{"timestamp":"2026-12-22T10:15:00","status":500,"error":"Internal Server Error","message":"An unexpected internal server error occurred","path":"/api/v1/farmers"}` |
