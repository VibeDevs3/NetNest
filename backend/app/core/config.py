from pydantic import SecretStr
from pydantic_settings import BaseSettings, SettingsConfigDict

class Settings(BaseSettings):
    PROJECT_NAME: str = "NetNest"
    API_V1_STR: str = "/api/v1"
    
    SECRET_KEY: str
    ACCESS_TOKEN_EXPIRE_MINUTES: int = 11520  # 8 days
    
    DATABASE_URL: str
    
    # AdGuard Integration
    ADGUARD_BASE_URL: str = "http://127.0.0.1:80"
    ADGUARD_USERNAME: str = ""
    ADGUARD_PASSWORD: SecretStr | None = None
    ADGUARD_TIMEOUT_SECONDS: int = 5
    ACTIVITY_SYNC_PAGE_SIZE: int = 500
    ACTIVITY_SYNC_MAX_PAGES: int = 20
    ACTIVITY_SYNC_INITIAL_LOOKBACK_HOURS: int = 24
    ACTIVITY_RETENTION_DAYS: int = 30
    
    model_config = SettingsConfigDict(env_file=".env", env_ignore_empty=True, extra="ignore")

settings = Settings()
