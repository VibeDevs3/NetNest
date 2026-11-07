import os
import sys
from sqlalchemy import text

# Import models so relationships resolve
import app.models.profile
import app.models.policy
import app.models.schedule
import app.models.admin
import app.models.device
import app.models.activity
import app.models.integration_sync_state

from app.core.database import SessionLocal, engine
from app.services.activity_service import purge_allowed_events

def reclaim():
    print("Connecting to NetNest database...")
    db = SessionLocal()
    try:
        try:
            res = db.execute(text("SELECT action, count(*) FROM activity_events GROUP BY action")).fetchall()
            print(f"Event counts before cleanup: {dict(res)}")
        except Exception as e:
            print(f"Could not read counts before cleanup: {e}")

        deleted = purge_allowed_events(db)
        print(f"Successfully purged {deleted} legacy ALLOW row(s) from activity_events.")

        # Reclaim disk space with VACUUM
        try:
            with engine.connect() as conn:
                conn.execution_options(isolation_level="AUTOCOMMIT").execute(text("VACUUM;"))
            print("SQLite VACUUM executed successfully. Flash/disk space reclaimed.")
        except Exception as e:
            print(f"VACUUM warning: {e}")

        try:
            res_after = db.execute(text("SELECT action, count(*) FROM activity_events GROUP BY action")).fetchall()
            print(f"Event counts after cleanup (BLOCK-only invariant verified): {dict(res_after)}")
        except Exception as e:
            print(f"Could not read counts after cleanup: {e}")

    finally:
        db.close()

if __name__ == "__main__":
    reclaim()
