from pydantic import BaseModel, Field, field_validator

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

class AdGuardAutoClient(BaseModel):
    ip: str
    name: str = ""
    source: str = ""

class AdGuardClientItem(BaseModel):
    name: str
    ids: list[str] = Field(default_factory=list)
    use_global_settings: bool = False
    filtering_enabled: bool = True
    parental_enabled: bool = False
    safebrowsing_enabled: bool = False
    safesearch_enabled: bool = False
    use_global_blocked_services: bool = False
    blocked_services: list[str] = Field(default_factory=list)
    tags: list[str] = Field(default_factory=list)

    model_config = {"extra": "ignore"}

class AdGuardClientsResponse(BaseModel):
    clients: list[AdGuardClientItem] = Field(default_factory=list)
    auto_clients: list[AdGuardAutoClient] = Field(default_factory=list)

    @field_validator("clients", "auto_clients", mode="before")
    @classmethod
    def set_null_to_empty(cls, v):
        return v if v is not None else []

class AdGuardStatsResponse(BaseModel):
    time_units: str = "hours"
    dns_queries: list[int] = Field(default_factory=list)
    blocked_filtering: list[int] = Field(default_factory=list)
    num_dns_queries: int = 0
    num_blocked_filtering: int = 0
    top_queried_domains: list[dict] = Field(default_factory=list)
    top_blocked_domains: list[dict] = Field(default_factory=list)
    top_clients: list[dict] = Field(default_factory=list)


class AdGuardDhcpV4(BaseModel):
    gateway_ip: str = ""
    subnet_mask: str = "255.255.255.0"
    range_start: str = ""
    range_end: str = ""
    lease_duration: int = 86400

    model_config = {"extra": "ignore"}


class AdGuardDhcpStatus(BaseModel):
    enabled: bool = False
    interface_name: str = ""
    v4: AdGuardDhcpV4 = Field(default_factory=AdGuardDhcpV4)

    model_config = {"extra": "ignore"}
