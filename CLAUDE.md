# NetNest — Agent Engineering Instructions

## Mission

Build NetNest as a capstone-grade, working home-network parental-control prototype (Layer 1) while preserving clean interfaces for a commercial Layer 2 roadmap.

## Non-negotiable architecture rules

1. **Guard is the enforcement core.** The UI is not the enforcement layer.
2. **The API mediates UI-to-system operations.** UI must not access the DB directly.
3. **Policy semantics are platform-neutral.** Hardware adapters must not redefine policy behavior.
4. **Layer 1 is the active implementation scope.** Layer 2 features are design/proof-of-concept unless explicitly promoted.
5. **No mobile-data/outside-home requirement in Layer 1.**
6. **Do not claim 100% bypass resistance.** Document limitations.
7. **No hard-coded secrets.**
8. **Tests are required for policy and DNS behavior.**
9. **Do not introduce a dependency without documenting why it is needed.**
10. **Prefer boring, maintainable engineering over cleverness.**

## Repository workflow

Before changing code:

1. Read `PROJECT.md`, `PHASE.md`, and `SPEC.md`.
2. Identify the current phase.
3. Inspect existing interfaces/tests before creating new abstractions.
4. Make the smallest coherent change.
5. Add/update tests.
6. Run formatting, lint, type checks, unit tests, and relevant integration tests.
7. Update docs if behavior or interfaces changed.

## Coding rules

- Strong typing where the language supports it.
- Small modules with explicit interfaces.
- No business logic in UI components.
- No SQL scattered through HTTP handlers.
- No shell commands built from user input.
- Validate all API input.
- Normalize domains before matching.
- Make rule precedence deterministic.
- Keep DNS processing bounded and observable.
- Use structured logs.

## DNS rules

- Never block a domain merely because a substring appears in another domain.
- Handle trailing dots and case normalization.
- Test exact domains and subdomains.
- Handle malformed queries safely.
- Upstream failures must be visible.
- Block behavior must be deterministic.

## Security rules

- Passwords are hashed, never stored plaintext.
- Authentication and authorization are separate concerns.
- Secrets belong in environment/device secret storage, never source control.
- Do not expose debug endpoints in production configuration.
- Use parameterized DB queries.
- Apply request size/rate limits where appropriate.

## Hardware rules

- Keep a hardware abstraction layer.
- Do not assume Linux facilities exist on ESP32.
- Benchmark ESP32 resource use before porting major services.
- Record board revision and firmware version in test reports.
- Power-cycle and recovery tests are mandatory for appliance work.

## UI rules

Parent UX should prioritize:
- setup
- devices
- profiles
- policies
- schedules
- status

Every network operation needs loading, success, empty, and error states.

## Layer 2 discipline

When asked to implement a Layer 2 feature during Layer 1 development:
- first check whether it threatens the Layer 1 milestone;
- if it is architecture-only, document it;
- if it is a proof-of-concept, isolate it behind an experimental module/flag;
- do not destabilize the capstone baseline.

## Definition of done

A change is done only when:
- implementation works;
- tests cover the behavior;
- failure cases are considered;
- docs are updated when needed;
- no secrets/debug shortcuts are introduced.
