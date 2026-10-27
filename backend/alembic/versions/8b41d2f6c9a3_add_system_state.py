"""add system state singleton for temporary filtering pause

Revision ID: 8b41d2f6c9a3
Revises: 4a1801c8d7e2
Create Date: 2026-10-27 10:00:00.000000

"""
from typing import Sequence, Union
from alembic import op
import sqlalchemy as sa

# revision identifiers, used by Alembic.
revision: str = '8b41d2f6c9a3'
down_revision: Union[str, Sequence[str], None] = '4a1801c8d7e2'
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    """Upgrade schema."""
    op.create_table(
        'system_state',
        sa.Column('id', sa.Integer(), nullable=False),
        sa.Column('filtering_paused_until', sa.DateTime(), nullable=True),
        sa.Column('updated_at', sa.DateTime(), nullable=False),
        sa.PrimaryKeyConstraint('id'),
    )


def downgrade() -> None:
    """Downgrade schema."""
    op.drop_table('system_state')
