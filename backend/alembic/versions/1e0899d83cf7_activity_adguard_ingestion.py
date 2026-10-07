"""activity adguard ingestion

Revision ID: 1e0899d83cf7
Revises: 611ff86a4a5a
Create Date: 2026-10-07 06:08:12.906692

"""
from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa


# revision identifiers, used by Alembic.
revision: str = '1e0899d83cf7'
down_revision: Union[str, Sequence[str], None] = '611ff86a4a5a'
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    """Upgrade schema."""
    op.create_table('integration_sync_state',
    sa.Column('name', sa.String(length=50), nullable=False),
    sa.Column('last_attempt_at', sa.DateTime(), nullable=True),
    sa.Column('last_success_at', sa.DateTime(), nullable=True),
    sa.Column('last_error_code', sa.String(length=50), nullable=True),
    sa.Column('last_event_time', sa.DateTime(), nullable=True),
    sa.PrimaryKeyConstraint('name')
    )
    op.create_index(op.f('ix_integration_sync_state_name'), 'integration_sync_state', ['name'], unique=False)
    
    with op.batch_alter_table('activity_events', schema=None) as batch_op:
        batch_op.add_column(sa.Column('client_ip', sa.String(length=45), nullable=True))
        batch_op.add_column(sa.Column('matched_rule', sa.String(length=1024), nullable=True))
        batch_op.add_column(sa.Column('source_fingerprint', sa.String(length=64), nullable=True))
        batch_op.create_unique_constraint('uq_activity_source_fingerprint', ['source_fingerprint'])


def downgrade() -> None:
    """Downgrade schema."""
    with op.batch_alter_table('activity_events', schema=None) as batch_op:
        batch_op.drop_constraint('uq_activity_source_fingerprint', type_='unique')
        batch_op.drop_column('source_fingerprint')
        batch_op.drop_column('matched_rule')
        batch_op.drop_column('client_ip')
        
    op.drop_index(op.f('ix_integration_sync_state_name'), table_name='integration_sync_state')
    op.drop_table('integration_sync_state')
