# NetNest Backend

This is the API foundation for NetNest.

## Services

When deployed to the VM via `scripts/deploy_backend.py`, the following systemd units are installed:

- `netnest-backend.service`: Runs the FastAPI application via uvicorn.
- `netnest-activity-sync.timer` / `netnest-activity-sync.service`: Runs the AdGuard query log ingestion worker every 30 seconds.

## Configuration

Required environment variables are managed in `.env` (derived from `.env.example`).
Make sure `ADGUARD_USERNAME` and `ADGUARD_PASSWORD` are set, or Activity Sync will not function and the health endpoint will report degraded.
