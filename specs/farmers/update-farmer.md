# Farmer Service - Update Farmer

Updates an existing farmer's `name`, `mobile`, and `village`.

---

## 1. Endpoint

| HTTP Method | URL | Idempotent |
|---|---|---|
| `PUT` | `/api/v1/farmers/{id}` | Yes |

Base URL: `http://localhost:8080`

---

## 2. Summary

- Performs a full update of the three editable fields: `name`, `mobile`, and `village`.
- Preserves `id`, `status`, and `createdAt` unchanged (status is managed via `PATCH /api/v1/farmers/{id}/status`).
- Trims leading and trailing whitespace from `name` and `village` before validation.
- Allows the farmer to keep their existing `mobile` number.
- Rejects a `mobile` number already assigned to a different farmer.
- Works for both `ACTIVE` and `INACTIVE` farmers (no extra restriction on updating inactive farmers).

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
  "name": "Rajan K. Nair",
  "mobile": "9847123456",
  "village": "Pala"
}
```

---

## 4. Validation and Business Rules

### 4.1 Field Validation

| Field | Type | Required | Validation Rules |
|---|---|---|---|
| `id` | `Long` | Yes | Must be a valid numeric `Long` value |
| `name` | `String` | Yes | Trimmed before validation; not blank; 2 to 100 characters |
| `mobile` | `String` | Yes | Not blank; exactly 10 digits starting with `6–9` |
| `village` | `String` | Yes | Trimmed before validation; not blank |

### 4.2 Business Rules

- **BR-1 (`409 Conflict`):** Updated `mobile` must be unique across all **other** farmers (`ACTIVE` and `INACTIVE`). Keeping the farmer's own current `mobile` is allowed.

---

## 5. Response

### 5.1 Success Response

**Status Code:** `200 OK`

```json
{
  "id": 1,
  "name": "Rajan K. Nair",
  "mobile": "9847123456",
  "village": "Pala",
  "status": "ACTIVE",
  "createdAt": "2026-12-22T09:40:15"
}
```

### 5.2 Error Responses

| Status Code | Reason / Condition | Error Response Payload Example |
|---|---|---|
| `400 Bad Request` | Field validation failed | `{"timestamp":"2026-12-22T10:35:00","status":400,"error":"Bad Request","message":"Validation failed","path":"/api/v1/farmers/1","fieldErrors":[{"field":"mobile","message":"must be a 10-digit number starting with 6-9"}]}` |
| `400 Bad Request` | Invalid path ID or malformed JSON | `{"timestamp":"2026-12-22T10:35:00","status":400,"error":"Bad Request","message":"Invalid value 'abc' for parameter 'id'","path":"/api/v1/farmers/abc"}` |
| `404 Not Found` | Farmer with given `id` does not exist | `{"timestamp":"2026-12-22T10:35:00","status":404,"error":"Not Found","message":"Farmer not found with id: 999","path":"/api/v1/farmers/999"}` |
| `409 Conflict` | Mobile already belongs to another farmer (BR-1) | `{"timestamp":"2026-12-22T10:35:00","status":409,"error":"Conflict","message":"Farmer with mobile '9895234567' already exists","path":"/api/v1/farmers/1"}` |
| `500 Internal Server Error` | Unexpected server error | `{"timestamp":"2026-12-22T10:35:00","status":500,"error":"Internal Server Error","message":"An unexpected internal server error occurred","path":"/api/v1/farmers/1"}` |
