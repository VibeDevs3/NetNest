"""add hourly activity aggregates

Revision ID: d4e1a2f3b4c5
Revises: c3d9a1f7b2e4
Create Date: 2026-11-08 02:00:00.000000

"""
from typing import Sequence, Union
from alembic import op
import sqlalchemy as sa

# revision identifiers, used by Alembic.
revision: str = 'd4e1a2f3b4c5'
down_revision: Union[str, Sequence[str], None] = 'c3d9a1f7b2e4'
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    op.create_table(
        'hourly_activity_aggregates',
        sa.Column('id', sa.Integer(), nullable=False),
        sa.Column('hour_start', sa.DateTime(), nullable=False),
        sa.Column('total_queries', sa.Integer(), server_default='0', nullable=False),
        sa.Column('blocked_queries', sa.Integer(), server_default='0', nullable=False),
        sa.Column('created_at', sa.DateTime(), nullable=False),
        sa.Column('updated_at', sa.DateTime(), nullable=False),
        sa.PrimaryKeyConstraint('id')
    )
    op.create_index(op.f('ix_hourly_activity_aggregates_hour_start'), 'hourly_activity_aggregates', ['hour_start'], unique=True)
    op.create_index(op.f('ix_hourly_activity_aggregates_id'), 'hourly_activity_aggregates', ['id'], unique=False)


def downgrade() -> None:
    op.drop_index(op.f('ix_hourly_activity_aggregates_id'), table_name='hourly_activity_aggregates')
    op.drop_index(op.f('ix_hourly_activity_aggregates_hour_start'), table_name='hourly_activity_aggregates')
    op.drop_table('hourly_activity_aggregates')
