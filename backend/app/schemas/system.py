from pydantic import BaseModel

class FilteringStatusResponse(BaseModel):
    filtering_enabled: bool

class FilteringUpdateRequest(BaseModel):
    enabled: bool
