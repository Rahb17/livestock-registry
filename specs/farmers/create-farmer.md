# Farmer Service - Create Farmer

Registers a new farmer in the Livestock Registry system.

---

## 1. Endpoint

| HTTP Method | URL | Idempotent |
|---|---|---|
| `POST` | `/api/v1/farmers` | No |

Base URL: `http://localhost:8080`

---

## 2. Summary

- Creates a new farmer record with `name`, `mobile`, and `village`.
- Automatically assigns `id`, default `status` (`ACTIVE`), and `createdAt` on the server.
- Trims leading and trailing whitespace from `name` and `village`.
- Rejects duplicate mobile numbers across all farmers.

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
  "name": "Rajan Nair",
  "mobile": "9847123456",
  "village": "Kottayam"
}
```

---

## 4. Validation and Business Rules

### 4.1 Field Validation

| Field | Type | Required | Validation Rules |
|---|---|---|---|
| `name` | `String` | Yes | Not blank; 2 to 100 characters |
| `mobile` | `String` | Yes | Not blank; exactly 10 digits starting with `6–9` |
| `village` | `String` | Yes | Not blank |

### 4.2 Business Rules

- **BR-1 (`409 Conflict`):** Farmer `mobile` must be unique across all farmers (`ACTIVE` and `INACTIVE`).

---

## 5. Response

### 5.1 Success Response

**Status Code:** `201 Created`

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
| `400 Bad Request` | Field validation failed | `{"timestamp":"2026-12-22T09:40:15","status":400,"error":"Bad Request","message":"Validation failed","path":"/api/v1/farmers","fieldErrors":[{"field":"mobile","message":"must be a 10-digit number starting with 6-9"}]}` |
| `400 Bad Request` | Malformed JSON body | `{"timestamp":"2026-12-22T09:40:15","status":400,"error":"Bad Request","message":"Malformed JSON request body","path":"/api/v1/farmers"}` |
| `409 Conflict` | Duplicate mobile number (BR-1) | `{"timestamp":"2026-12-22T09:40:15","status":409,"error":"Conflict","message":"Farmer with mobile '9847123456' already exists","path":"/api/v1/farmers"}` |
| `500 Internal Server Error` | Unexpected server error | `{"timestamp":"2026-12-22T09:40:15","status":500,"error":"Internal Server Error","message":"An unexpected internal server error occurred","path":"/api/v1/farmers"}` |
