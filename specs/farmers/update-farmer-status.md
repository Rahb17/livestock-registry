# Farmer Service - Update Farmer Status

Changes a farmer's status between `ACTIVE` and `INACTIVE`.

---

## 1. Endpoint

| HTTP Method | URL | Idempotent |
|---|---|---|
| `PATCH` | `/api/v1/farmers/{id}/status` | Yes |

Base URL: `http://localhost:8080`

---

## 2. Summary

- Updates only the farmer's `status` field (`ACTIVE` or `INACTIVE`).
- Preserves `id`, `name`, `mobile`, `village`, and `createdAt` unchanged.
- Prevents setting a farmer to `INACTIVE` while they own any `ALIVE` animal (BR-7).
- Allows deactivation when the farmer has no animals or owns only `DECEASED` animals.
- Allows reactivating an `INACTIVE` farmer to `ACTIVE`.
- Setting a farmer to their current status is idempotent and returns `200 OK` (BR-7 still prevents `INACTIVE` if any `ALIVE` animal exists).

---

## 3. Request

### 3.1 Path Parameters

| Name | Type | Required | Description | Example |
|---|---|---|---|---|
| `id` | `Long` | Yes | Unique farmer identifier | `1` |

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
  "status": "INACTIVE"
}
```

---

## 4. Validation and Business Rules

### 4.1 Field Validation

| Field | Type | Required | Validation Rules |
|---|---|---|---|
| `id` | `Long` | Yes | Must be a valid numeric `Long` value |
| `status` | `FarmerStatus` | Yes | Required (`@NotNull`); must be `ACTIVE` or `INACTIVE` |

### 4.2 Business Rules

- **BR-7 (`422 Unprocessable Entity`):** A farmer cannot be set to `INACTIVE` while owning any `ALIVE` animal.

---

## 5. Response

### 5.1 Success Response

**Status Code:** `200 OK`

```json
{
  "id": 1,
  "name": "Rajan Nair",
  "mobile": "9847123456",
  "village": "Kottayam",
  "status": "INACTIVE",
  "createdAt": "2026-12-22T09:40:15"
}
```

### 5.2 Error Responses

| Status Code | Reason / Condition | Error Response Payload Example |
|---|---|---|
| `400 Bad Request` | Missing/null `status` | `{"timestamp":"2026-12-22T11:00:00","status":400,"error":"Bad Request","message":"Validation failed","path":"/api/v1/farmers/1/status","fieldErrors":[{"field":"status","message":"must not be null"}]}` |
| `400 Bad Request` | Invalid `status` enum, invalid ID, or malformed JSON | `{"timestamp":"2026-12-22T11:00:00","status":400,"error":"Bad Request","message":"Invalid value 'BLOCKED' for field 'status'. Allowed values: ACTIVE, INACTIVE","path":"/api/v1/farmers/1/status"}` |
| `404 Not Found` | Farmer with given `id` does not exist | `{"timestamp":"2026-12-22T11:00:00","status":404,"error":"Not Found","message":"Farmer not found with id: 999","path":"/api/v1/farmers/999/status"}` |
| `422 Unprocessable Entity` | Farmer owns one or more `ALIVE` animals (BR-7) | `{"timestamp":"2026-12-22T11:00:00","status":422,"error":"Unprocessable Entity","message":"Cannot deactivate farmer with id 1 because they own alive animals","path":"/api/v1/farmers/1/status"}` |
| `500 Internal Server Error` | Unexpected server error | `{"timestamp":"2026-12-22T11:00:00","status":500,"error":"Internal Server Error","message":"An unexpected internal server error occurred","path":"/api/v1/farmers/1/status"}` |
