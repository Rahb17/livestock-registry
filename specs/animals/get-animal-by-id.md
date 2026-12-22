# Animal Service - Get Animal by ID

Retrieves details of a single animal by its unique identifier, including its owning farmer's ID and name.

---

## 1. Endpoint

| HTTP Method | URL | Idempotent |
|---|---|---|
| `GET` | `/api/v1/animals/{id}` | Yes |

Base URL: `http://localhost:8080`

---

## 2. Summary

- Fetches and returns the animal record matching the given `id`.
- Returns animals regardless of status (`ALIVE` or `DECEASED`).
- Includes `farmerId` and `farmerName` in the response.
- Returns `404 Not Found` if no animal exists with the specified `id`.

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

- No additional business rules apply.

---

## 5. Response

### 5.1 Success Response

**Status Code:** `200 OK`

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
| `400 Bad Request` | Invalid (non-numeric) path parameter `id` | `{"timestamp":"2026-12-22T12:20:00","status":400,"error":"Bad Request","message":"Invalid value 'abc' for parameter 'id'","path":"/api/v1/animals/abc"}` |
| `404 Not Found` | Animal with given `id` does not exist | `{"timestamp":"2026-12-22T12:20:00","status":404,"error":"Not Found","message":"Animal not found with id: 999","path":"/api/v1/animals/999"}` |
| `500 Internal Server Error` | Unexpected server error | `{"timestamp":"2026-12-22T12:20:00","status":500,"error":"Internal Server Error","message":"An unexpected internal server error occurred","path":"/api/v1/animals/1"}` |
