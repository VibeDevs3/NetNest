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

## 8. Dual-Trust Boundary & Cloud Security

NetNest implements a Hybrid Local-First model, establishing two distinct trust domains:
- Cloud provides Parent Account identity and approved cloud services.
- NetNest Box remains the authoritative local control plane.

Security requirements for this boundary:
- Secure pairing between the Android app and NetNest Box is a future design item.
- The detailed role of the Cloud in the pairing flow is TBD.
- Cloud and Local Box authentication must remain clearly separated; the exact credential/token relationship is future design/TBD.
- The NetNest Box must continue enforcing locally stored DNS, policy, and schedule rules when the Cloud is unreachable.

## 9. Privacy

NetNest is Hybrid Local-First.

Do not introduce:

- mandatory cloud telemetry that exposes raw DNS query logs;
- unnecessary personal data collection;
- contacts/SMS/location/photo permissions;
- third-party analytics that are not explicitly approved.

Activity retention must be bounded on the local Box. Data minimization must be strictly applied to any approved cloud telemetry.

## 10. Threat Model

Consider at least:

- unauthorized LAN user;
- compromised parent phone;
- stolen/accessible NetNest box;
- malicious API requests;
- database tampering;
- configuration corruption;
- DNS bypass;
- service compromise.

## 11. Security Limitation

The prototype cannot guarantee prevention of every network bypass technique. This must be stated clearly in project documentation and demonstrations.

## 12. Security Verification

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
