# Farmers Module

API specifications for managing farmers, their activation status, and animal count summaries.

[← Back to Specs Index](../README.md)

## Endpoints

| HTTP Method | Endpoint | Specification |
|---|---|---|
| `POST` | `/api/v1/farmers` | [create-farmer.md](create-farmer.md) |
| `GET` | `/api/v1/farmers/{id}` | [get-farmer-by-id.md](get-farmer-by-id.md) |
| `GET` | `/api/v1/farmers` | [list-farmers.md](list-farmers.md) |
| `PUT` | `/api/v1/farmers/{id}` | [update-farmer.md](update-farmer.md) |
| `PATCH` | `/api/v1/farmers/{id}/status` | [update-farmer-status.md](update-farmer-status.md) |
| `GET` | `/api/v1/farmers/{id}/summary` | Pending *(Tier 2)* |
