# Vaccinations Module

API specifications for recording animal vaccinations, viewing vaccination history, and checking upcoming due dates.

[← Back to Specs Index](../README.md)

## Endpoints

| HTTP Method | Endpoint | Specification |
|---|---|---|
| `POST` | `/api/v1/animals/{id}/vaccinations` | [record-vaccination.md](record-vaccination.md) |
| `GET` | `/api/v1/animals/{id}/vaccinations` | [get-vaccination-history.md](get-vaccination-history.md) |
| `GET` | `/api/v1/vaccinations/due` | Pending *(Tier 2)* |
