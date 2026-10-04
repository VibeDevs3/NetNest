# NetNest — Database Architecture

## 1. Database

SQLite is the baseline persistent database.

All schema changes must be migration-controlled.

## 2. Core Entities

The baseline model includes:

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

## 3. Design Principles

- normalized relational model where practical;
- explicit primary keys;
- foreign-key integrity;
- indexes based on actual query paths;
- UTC timestamps for persisted event times unless a documented local-time representation is required;
- deterministic status fields;
- migrations for every schema change.

## 4. Security

- Parameterized queries only.
- No string-concatenated SQL from user input.
- Database file permissions must restrict unauthorized access.
- Secrets must not be stored in plaintext.
- Logs must not expose sensitive database contents.

## 5. Transaction Rules

Operations that modify multiple related records must use appropriate transactions.

A failed transaction must leave the database in a valid state.

## 6. Retention

Activity/event retention must be bounded and configurable according to the product privacy requirements.

## 7. Backup/Recovery

The implementation must document what configuration is recoverable and provide safe behavior after database or filesystem failure.

## 8. Testing

Test:

- migrations;
- foreign-key constraints;
- CRUD behavior;
- concurrent access patterns relevant to the application;
- rollback behavior;
- persistence after restart;
- retention cleanup.
