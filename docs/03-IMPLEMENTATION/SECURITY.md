# NetNest — Security Baseline

## 1. Security Objective

Protect parental-control configuration, administrative access, local device metadata and activity information while keeping the system usable on a home LAN.

## 2. Authentication

- Strong salted password hashing.
- Session/token expiry.
- Secure credential handling.
- Rate limiting on authentication attempts.
- No plaintext passwords.
- No hardcoded secrets.

## 3. Authorization

Every privileged endpoint must verify the authenticated user's permission before mutation or sensitive read operations.

## 4. Input Security

Validate all external input.

Use parameterized database queries.

Avoid shell execution. If system commands are unavoidable, use fixed argument lists and strict allowlists; never construct commands from raw user input.

## 5. API Security

- consistent authentication middleware;
- authorization checks;
- bounded request sizes;
- safe error responses;
- no stack traces in production responses;
- no sensitive values in logs.

## 6. Android Security

- Android Keystore-backed secure storage;
- minimal permissions;
- no token/password logging;
- secure network configuration;
- session expiry handling;
- appropriate certificate/TLS validation;
- review against OWASP MASVS.

## 7. Filesystem and Services

- restrictive permissions on configuration and database files;
- system services run with least privilege where practical;
- avoid running unnecessary services;
- no debug credentials in production builds.

## 8. Privacy

NetNest is local-first.

Do not introduce:

- mandatory cloud telemetry;
- unnecessary personal data collection;
- contacts/SMS/location/photo permissions;
- third-party analytics that are not required.

Activity retention must be bounded.

## 9. Threat Model

Consider at least:

- unauthorized LAN user;
- compromised parent phone;
- stolen/accessible NetNest box;
- malicious API requests;
- database tampering;
- configuration corruption;
- DNS bypass;
- service compromise.

## 10. Security Limitation

The prototype cannot guarantee prevention of every network bypass technique. This must be stated clearly in project documentation and demonstrations.

## 11. Security Verification

Before release:

- dependency audit;
- secret scan;
- authentication tests;
- authorization tests;
- injection tests;
- input fuzzing for critical parsers;
- filesystem permission review;
- Android security review;
- production logging review.
