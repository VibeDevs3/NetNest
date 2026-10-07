from pydantic import BaseModel, Field

class AdGuardStatus(BaseModel):
    running: bool
    protection_enabled: bool
    version: str
    dns_port: int

class Question(BaseModel):
    class_str: str = Field(alias="class")
    name: str
    type: str

class QueryLogItem(BaseModel):
    time: str  # RFC 3339 string
    client: str
    client_id: str = ""
    question: Question
    reason: str
    rules: list[dict] = Field(default_factory=list)
    service_name: str | None = None
    status: str = ""
    cached: bool = False
    upstream: str = ""

class QueryLogPage(BaseModel):
    oldest: str | None = None
    data: list[QueryLogItem] = Field(default_factory=list)
