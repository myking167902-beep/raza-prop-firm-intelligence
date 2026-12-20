from __future__ import annotations

from datetime import datetime

from pydantic import BaseModel, ConfigDict


class AccountOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)
    label: str
    program: str
    stage: str
    capital: float
    currency: str = "USD"
    daily_drawdown_pct: float | None = None
    max_drawdown_pct: float | None = None
    plan: str | None = None
    reward_cycle: str


class FirmOut(BaseModel):
    slug: str
    name: str
    accent: str
    website: str
    trustpilot_domain: str
    accounts: list[AccountOut] = []


class SourceOut(BaseModel):
    firm_slug: str
    url: str
    label: str
    kind: str
    last_status: str
    last_ok_at: datetime | None = None
    last_attempt_at: datetime | None = None
    last_error: str | None = None


class RuleOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)
    category: str
    body: str
    source_url: str
    first_seen: datetime
    last_seen: datetime
    active: bool


class RuleChangeOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)
    id: int
    category: str
    change_type: str
    previous_text: str | None = None
    new_text: str | None = None
    changed_wording: str | None = None
    detected_at: datetime
    source_url: str
    explanation: str
    impact: str
    recommended_action: str
    severity: str
    verification: str
    account_applicability: str = ""


class TrustpilotReportOut(BaseModel):
    firm_slug: str
    firm_name: str
    status: str
    summary: str | None = None
    patterns: str | None = None
    reviews_found: int = 0
    negative: int = 0
    payout_complaints: int = 0
    risk_complaints: int = 0
    closure_complaints: int = 0
    delay_complaints: int = 0
    trust_score: float | None = None
    collected_at: datetime | None = None


class CommunityOut(BaseModel):
    firm_slug: str
    platform: str
    title: str
    body: str
    url: str
    published_at: datetime | None = None
    tags: str
    classification: str


class NotificationOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)
    id: int
    firm_id: int | None = None
    kind: str
    title: str
    body: str
    severity: str
    created_at: datetime
    read: bool


class ProtectionOut(BaseModel):
    firm_slug: str
    firm_name: str
    status: str
    reasons: list[dict]
    coverage: dict
    checklist: list[dict]
    last_verified: str | None = None
    trading_compliance_verified: bool
    disclaimer: str
    accounts: list[dict]
    recent_changes: list[dict]


class DashboardOut(BaseModel):
    brand: str
    tagline: str
    total_funded_capital: float
    active_funded_accounts: int
    official_monitoring: dict
    trustpilot_monitoring: dict
    new_official_updates: int
    new_community_warnings: int
    last_successful_check: datetime | None = None
    firms: list[dict]
    disclaimer: str = ""
