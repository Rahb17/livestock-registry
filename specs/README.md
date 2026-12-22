# Livestock Registry — Specifications

This directory holds the API contract specifications and core design documents for the **Livestock Registry Mini-Service**, following an incremental specification-driven workflow.

## Core Documents

| Document | Purpose |
|---|---|
| [Requirements](requirements.md) | Overall functional, non-functional, business rule, and assumption baseline |
| [Design](design.md) | Layered architecture, database ER diagram, query designs, and error handling |
| [Tasks](tasks.md) | Implementation progress checklist across stages, APIs, and business rules |

## Modules

| Module | Description | APIs |
|---|---|---|
| [Farmers](farmers/README.md) | Farmer registration, retrieval, listing, updates, status management, and animal summary | 5 specified / 1 pending |
| [Animals](animals/README.md) | Animal registration, retrieval, listing, status updates, and ownership transfer | 3 specified / 2 pending |
| [Vaccinations](vaccinations/README.md) | Vaccination recording, history retrieval, and upcoming due alerts | 2 specified / 1 pending |

> Source of truth: [Candidate Brief](../doc/1-Candidate-Brief-Livestock-Registry.md)
