# Animals Module

API specifications for registering, viewing, filtering, updating status, and transferring animals between farmers.

[← Back to Specs Index](../README.md)

## Endpoints

| HTTP Method | Endpoint | Specification |
|---|---|---|
| `POST` | `/api/v1/animals` | [register-animal.md](register-animal.md) |
| `GET` | `/api/v1/animals/{id}` | [get-animal-by-id.md](get-animal-by-id.md) |
| `GET` | `/api/v1/animals` | [list-animals.md](list-animals.md) |
| `PATCH` | `/api/v1/animals/{id}/status` | Pending *(Tier 2)* |
| `POST` | `/api/v1/animals/{id}/transfer` | Pending *(Tier 2)* |
