# Sprint 01 Plan: Cloud Auth & App Shell

## 1. Goal and User Value
Implement the foundational user journey: Welcome Onboarding, Firebase Cloud Authentication, and the main App Shell (Dashboard) in its unconnected state. Wire compile-time module dependencies before any product code is written.

## 2. Prerequisites and Dependencies
- **Blocking:** Wire the missing `:feature:*` → `:domain:*` / `:data:*` Gradle dependencies and verify architecture boundaries.
- Firebase Project configured (Authentication enabled: Email/Password, Google).
- Supabase Project configured (PostgreSQL).

## 3. Approved Scope and Non-Goals
- **In-Scope:** Onboarding UI, Firebase Sign-Up/Sign-In, Google Sign-In, Supabase RLS verification for Cloud App Data, Dashboard Empty State.
- **Out-of-Scope:** Box Discovery (Sprint 02), Local Box Authentication (Sprint 02), migrating local Box data to Supabase (Non-Goal).

## 4. Feature-Level Backlog
- **Task 1 (Blocking):** Wire missing Gradle dependencies across `:feature`, `:domain`, and `:data` modules. Verify via `.\gradlew build`.
- **Task 2:** Welcome / Onboarding screens.
- **Task 3:** Firebase Auth Integration (Email/Password & Google Sign-In).
- **Task 4:** Supabase Database Setup & Firebase RLS verification (Ensure Supabase accepts Firebase JWTs).
- **Task 5:** Dashboard empty state ("No Box Connected") and Navigation Shell (Bottom Nav).

## 5. API, Domain, Data, and UI Dependencies
- **Firebase SDK:** Authentication state flows and session persistence.
- **Supabase SDK:** Database client for cloud data.
- **UI:** Material 3 Expressive Onboarding components, Auth Forms, Bottom Navigation.

## 6. Security and Privacy Tasks
- Do not commit `google-services.json` or Supabase secrets.
- Verify Firebase JWT validation via Supabase RLS. Client-side bypass is prohibited.

## 7. Testing Requirements
- Unit test Firebase state transitions in ViewModels.
- Run build checks to enforce module dependency constraints.

## 8. Definition of Ready and Done
- **DoR:** Firebase/Supabase credentials available (or placeholder config if deferred).
- **DoD:** App boots, user can create an account, log in, see the Dashboard shell, and module dependencies strictly verified.

## 9. Demo Scenario and Acceptance Criteria
- Fresh install -> Onboarding -> Sign Up with Email -> Enter Dashboard -> See "Connect NetNest Box" prompt.
