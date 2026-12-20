from functools import lru_cache
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", extra="ignore")

    database_url: str = "sqlite:///./data/raza.db"

    daily_rule_hour: int = 9
    daily_rule_minute: int = 0
    weekly_trustpilot_day: str = "mon"
    weekly_trustpilot_hour: int = 10
    weekly_trustpilot_minute: int = 0
    timezone: str = "Asia/Karachi"

    monitor_api_key: str = ""

    openai_api_key: str = ""
    openai_base_url: str = "https://api.openai.com/v1"
    openai_model: str = "gpt-4o-mini"

    fcm_service_account_json: str = ""
    fcm_project_id: str = ""

    http_proxy: str = ""
    user_agent: str = "RAZA-PropFirm-Intelligence/1.0 (+compliance-monitor)"
    request_timeout_seconds: int = 25

    @property
    def ai_enabled(self) -> bool:
        return bool(self.openai_api_key)


@lru_cache
def get_settings() -> Settings:
    return Settings()
