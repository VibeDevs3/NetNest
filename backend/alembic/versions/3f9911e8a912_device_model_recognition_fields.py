"""device model recognition fields

Revision ID: 3f9911e8a912
Revises: 1e0899d83cf7
Create Date: 2026-10-17 09:57:00.000000

"""
from typing import Sequence, Union
from alembic import op
import sqlalchemy as sa

# revision identifiers, used by Alembic.
revision: str = '3f9911e8a912'
down_revision: Union[str, Sequence[str], None] = '1e0899d83cf7'
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    """Upgrade schema."""
    with op.batch_alter_table('devices', schema=None) as batch_op:
        batch_op.add_column(sa.Column('custom_name', sa.String(length=255), nullable=True))
        batch_op.add_column(sa.Column('brand', sa.String(length=100), nullable=True))
        batch_op.add_column(sa.Column('model', sa.String(length=100), nullable=True))
        batch_op.add_column(sa.Column('device_category', sa.String(length=50), server_default='generic', nullable=True))
        batch_op.add_column(sa.Column('confidence_score', sa.Float(), server_default='0.0', nullable=True))


def downgrade() -> None:
    """Downgrade schema."""
    with op.batch_alter_table('devices', schema=None) as batch_op:
        batch_op.drop_column('confidence_score')
        batch_op.drop_column('device_category')
        batch_op.drop_column('model')
        batch_op.drop_column('brand')
        batch_op.drop_column('custom_name')
