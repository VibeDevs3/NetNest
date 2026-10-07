# NetNest — Database Architecture

## 1. Database

SQLite is the baseline persistent database.

All schema changes must be migration-controlled.

## 2. Data Ownership (Hybrid Architecture)

**LOCAL DATA (NetNest Box)**
The local Box database is authoritative for:
- devices and device names;
- child profiles;
- parental policies and rules;
- schedules and temporary overrides;
- DNS filtering configuration and DNS activity/events;
- local system configuration and operational state;
- existing local authentication/session data.

**CLOUD DATA (NetNest Cloud - Future/TBD)**
The cloud service will store:
- parent account identity (e.g., email, Google Sign-In);
- account authentication metadata;
- NetNest ownership/pairing metadata;
- product/service metadata and telemetry as approved.
*Note: Exact cloud database schemas are pending future design phases.*

## 4. Local Core Entities

The baseline local model includes:

- admin/authentication metadata;
- devices;
- profiles;
- policies;
- domain rules;
- category rules;
- schedules;
- temporary overrides;
- activity/events;
- system/configuration metadata.

The exact schema must remain aligned with SRS/SPEC and implementation needs.

## 4. Design Principles

- normalized relational model where practical;
- explicit primary keys;
- foreign-key integrity;
- indexes based on actual query paths;
- UTC timestamps for persisted event times unless a documented local-time representation is required;
- deterministic status fields;
- migrations for every schema change.

## 5. Security

- Parameterized queries only.
- No string-concatenated SQL from user input.
- Database file permissions must restrict unauthorized access.
- Secrets must not be stored in plaintext.
- Logs must not expose sensitive database contents.

## 6. Transaction Rules

Operations that modify multiple related records must use appropriate transactions.

A failed transaction must leave the database in a valid state.

## 7. Retention

Activity/event retention must be bounded and configurable according to the product privacy requirements.

## 8. Backup/Recovery

The implementation must document what configuration is recoverable and provide safe behavior after database or filesystem failure.

## 9. Testing

Test:

- migrations;
- foreign-key constraints;
- CRUD behavior;
- concurrent access patterns relevant to the application;
- rollback behavior;
- persistence after restart;
- retention cleanup.
