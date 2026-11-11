"""admin session epoch

Revision ID: e6a1c4d8b2f0
Revises: d4e1a2f3b4c5
Create Date: 2026-11-12 01:50:00.000000

"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "e6a1c4d8b2f0"
down_revision: Union[str, Sequence[str], None] = "d4e1a2f3b4c5"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.add_column(
        "admins",
        sa.Column("session_epoch", sa.Integer(), nullable=False, server_default="1"),
    )


def downgrade() -> None:
    op.drop_column("admins", "session_epoch")
