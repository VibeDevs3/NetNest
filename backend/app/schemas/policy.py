from pydantic import BaseModel, ConfigDict
from typing import Optional, List
from datetime import datetime

class RuleBase(BaseModel):
    type: str
    target: str
    action: str
    enabled: bool = True

class RuleCreate(RuleBase):
    pass

class RuleUpdate(BaseModel):
    type: Optional[str] = None
    target: Optional[str] = None
    action: Optional[str] = None
    enabled: Optional[bool] = None

class RuleResponse(RuleBase):
    id: int
    policy_id: int
    created_at: datetime
    model_config = ConfigDict(from_attributes=True)

class PolicyBase(BaseModel):
    name: str
    safe_search_enabled: bool = False
    safe_browsing_enabled: bool = False
    parental_control_enabled: bool = False
    enabled: bool = True

class PolicyCreate(PolicyBase):
    rules: Optional[List[RuleCreate]] = None

class PolicyUpdate(BaseModel):
    name: Optional[str] = None
    safe_search_enabled: Optional[bool] = None
    safe_browsing_enabled: Optional[bool] = None
    parental_control_enabled: Optional[bool] = None
    enabled: Optional[bool] = None
    # We won't support updating rules directly through the policy update for simplicity.
    # Rules should be managed individually or replaced entirely.

class PolicyResponse(PolicyBase):
    id: int
    created_at: datetime
    updated_at: datetime
    rules: List[RuleResponse] = []
    model_config = ConfigDict(from_attributes=True)
