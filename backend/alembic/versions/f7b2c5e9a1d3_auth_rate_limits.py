"""auth rate limits table

Revision ID: f7b2c5e9a1d3
Revises: e6a1c4d8b2f0
Create Date: 2026-11-13 12:30:00.000000

"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "f7b2c5e9a1d3"
down_revision: Union[str, Sequence[str], None] = "e6a1c4d8b2f0"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.create_table(
        "auth_rate_limits",
        sa.Column("key", sa.String(), primary_key=True),
        sa.Column("attempts", sa.Integer(), nullable=False, server_default="0"),
        sa.Column("last_attempt_at", sa.Float(), nullable=False, server_default="0.0"),
        sa.Column("blocked_until", sa.Float(), nullable=False, server_default="0.0"),
    )
    op.create_index(op.f("ix_auth_rate_limits_key"), "auth_rate_limits", ["key"], unique=False)


def downgrade() -> None:
    op.drop_index(op.f("ix_auth_rate_limits_key"), table_name="auth_rate_limits")
    op.drop_table("auth_rate_limits")
