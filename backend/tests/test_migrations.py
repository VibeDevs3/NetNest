import os
import pytest
from alembic import command
from alembic.config import Config
from sqlalchemy import create_engine
import tempfile

def test_migrations():
    # Use a fresh temporary sqlite file for migration testing
    db_fd, db_path = tempfile.mkstemp(suffix=".sqlite3")
    os.close(db_fd)
    
    try:
        url = f"sqlite:///{db_path}"
        
        # Get path to alembic.ini
        base_dir = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
        alembic_ini_path = os.path.join(base_dir, "alembic.ini")
        
        alembic_cfg = Config(alembic_ini_path)
        alembic_cfg.set_main_option("sqlalchemy.url", url)
        
        # upgrade to head
        command.upgrade(alembic_cfg, "head")
        
        # downgrade one step
        command.downgrade(alembic_cfg, "-1")
        
        # upgrade to head again
        command.upgrade(alembic_cfg, "head")
        
    finally:
        if os.path.exists(db_path):
            os.remove(db_path)
