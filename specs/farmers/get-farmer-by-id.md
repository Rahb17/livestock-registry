# Farmer Service - Get Farmer by ID

Retrieves details of a single farmer by their unique identifier.

---

## 1. Endpoint

| HTTP Method | URL | Idempotent |
|---|---|---|
| `GET` | `/api/v1/farmers/{id}` | Yes |

Base URL: `http://localhost:8080`

---

## 2. Summary

- Fetches and returns a farmer record matching the given `id`.
- Returns farmers regardless of status (`ACTIVE` or `INACTIVE`).
- Returns `404 Not Found` if no farmer exists with the specified `id`.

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

- No additional business rules apply.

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
  "status": "ACTIVE",
  "createdAt": "2026-12-22T09:40:15"
}
```

### 5.2 Error Responses

| Status Code | Reason / Condition | Error Response Payload Example |
|---|---|---|
| `400 Bad Request` | Invalid (non-numeric) path parameter `id` | `{"timestamp":"2026-12-22T09:45:00","status":400,"error":"Bad Request","message":"Invalid value 'abc' for parameter 'id'","path":"/api/v1/farmers/abc"}` |
| `404 Not Found` | Farmer with given `id` does not exist | `{"timestamp":"2026-12-22T09:45:00","status":404,"error":"Not Found","message":"Farmer not found with id: 999","path":"/api/v1/farmers/999"}` |
| `500 Internal Server Error` | Unexpected server error | `{"timestamp":"2026-12-22T09:45:00","status":500,"error":"Internal Server Error","message":"An unexpected internal server error occurred","path":"/api/v1/farmers/1"}` |
