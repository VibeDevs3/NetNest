"""add schedule paused_until

Revision ID: 4a1801c8d7e2
Revises: 3f9911e8a912
Create Date: 2026-10-17 17:05:00.000000

"""
from typing import Sequence, Union
from alembic import op
import sqlalchemy as sa

# revision identifiers, used by Alembic.
revision: str = '4a1801c8d7e2'
down_revision: Union[str, Sequence[str], None] = '3f9911e8a912'
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    """Upgrade schema."""
    with op.batch_alter_table('schedules', schema=None) as batch_op:
        batch_op.add_column(sa.Column('paused_until', sa.DateTime(), nullable=True))


def downgrade() -> None:
    """Downgrade schema."""
    with op.batch_alter_table('schedules', schema=None) as batch_op:
        batch_op.drop_column('paused_until')
