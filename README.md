# NetNest
NetNest is a Hybrid Local-First parental network-control system that helps families manage children's internet access through local DNS filtering, device-specific policies, schedules, content controls, and a parent-friendly management interface. Core enforcement is handled locally by the NetNest Box, while NetNest Cloud provides account identity, pairing, and telemetry.

## Global Room Cache & State Policy

NetNest utilizes a local-first caching strategy on Android:

1. **Authoritative Source:** The NetNest Box API is the Single Source of Truth (SSOT).
2. **API-First Writes:** All mutations (POST/PUT/DELETE) must execute against the Box API first.
3. **Cache Updates:** The local Room database is updated *only* upon receiving a successful HTTP 2xx response.
4. **Stale Data:** If an API call fails (e.g., offline), the UI falls back to the Room-cached data and displays a visual `Offline / Stale Data` indicator. Pending mutations are not silently discarded.
5. **No Connection:** If no cached data exists and the API is unavailable, a full-screen "No connection" error is shown.
6. **Logout / Wiping:** On Admin logout, `RoomDatabase.clearAllTables()` must be called to immediately purge all sensitive Room cache (devices, profiles, policies, schedules). Non-secret Box connection configuration is kept explicitly separated in DataStore and retained.
7. **Activity History:** Activity History logs are kept strictly in-memory and are not persisted in Room. Offline limitation: Activity history cannot be guaranteed to remain available when the API is unavailable or the process is restarted.
