import logging
import sys
from datetime import datetime, timezone

from app.core.database import SessionLocal
from app.core.config import settings
from app.integrations.adguard.client import AdGuardClient, AdGuardError
from app.services.activity_sync_service import run_activity_sync
from app.services.policy_reconciliation_service import reconcile_policies
from app.services.system_service import enforce_pause_expiry
import app.models.profile
import app.models.policy
import app.models.schedule
import app.models.admin
import app.models.device
import app.models.activity
import app.models.integration_sync_state

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s - %(name)s - %(levelname)s - %(message)s"
)
logger = logging.getLogger(__name__)

def main():
    if not settings.ADGUARD_USERNAME or not settings.ADGUARD_PASSWORD:
        logger.error("ADGUARD_USERNAME and ADGUARD_PASSWORD must be configured.")
        sys.exit(1)

    client = AdGuardClient(
        base_url=settings.ADGUARD_BASE_URL,
        username=settings.ADGUARD_USERNAME,
        password=settings.ADGUARD_PASSWORD.get_secret_value(),
        timeout_seconds=settings.ADGUARD_TIMEOUT_SECONDS
    )
    
    db = SessionLocal()
    try:
        now = datetime.now(timezone.utc)
        result = run_activity_sync(db, client, now)
        logger.info(
            f"Sync completed. inserted={result.inserted} "
            f"skipped_malformed={result.skipped_malformed} "
            f"pages={result.pages} "
            f"deleted_expired={result.deleted_expired} "
            f"truncated={result.truncated}"
        )
        reconcile_policies(db, client)
        enforce_pause_expiry(db)
    except AdGuardError as e:
        logger.error(f"AdGuard integration error: {e}")
        sys.exit(1)
    except Exception as e:
        logger.error(f"Unexpected error during sync: {e}", exc_info=True)
        sys.exit(1)
    finally:
        db.close()

if __name__ == "__main__":
    main()
