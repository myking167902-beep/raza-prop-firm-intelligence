from __future__ import annotations

from datetime import datetime, timezone

from fastapi import APIRouter, Depends, HTTPException, Query
from sqlalchemy import func, select
from sqlalchemy.orm import Session

from . import notify, protection
from .config import get_settings
from .db import get_db
from .models import (
    Account, CommunityReport, Firm, MonitorRun, Notification, RuleChange, RuleItem,
    Source, TrustpilotReport, TrustpilotReview,
)
from .schemas import (
    CommunityOut, DashboardOut, FirmOut, NotificationOut, ProtectionOut,
    RuleChangeOut, RuleOut, SourceOut, TrustpilotReportOut,
)

router = APIRouter(prefix="/api/v1")
settings = get_settings()


def _aware(value: datetime | None) -> datetime | None:
    """SQLite returns naive datetimes. Treat them as UTC."""
    if value is not None and value.tzinfo is None:
        return value.replace(tzinfo=timezone.utc)
    return value


@router.get("/dashboard", response_model=DashboardOut)
def dashboard(db: Session = Depends(get_db)):
    firms = db.scalars(select(Firm).order_by(Firm.id)).all()
    accounts = db.scalars(select(Account)).all()
    total = sum(a.capital for a in accounts)

    last_run = db.scalar(select(MonitorRun).order_by(MonitorRun.started_at.desc()).limit(1))
    official_run = db.scalar(select(MonitorRun).where(
        MonitorRun.kind == "official", MonitorRun.status.in_(["ok", "partial"])
    ).order_by(MonitorRun.finished_at.desc()).limit(1))
    tp_run = db.scalar(select(MonitorRun).where(
        MonitorRun.kind == "trustpilot", MonitorRun.status.in_(["ok", "partial"])
    ).order_by(MonitorRun.finished_at.desc()).limit(1))

    new_changes = db.scalar(select(func.count(RuleChange.id)).where(
        RuleChange.detected_at >= (datetime.now(timezone.utc).replace(hour=0, minute=0, second=0, microsecond=0))
    )) or 0
    new_warnings = db.scalar(select(func.count(Notification.id)).where(
        Notification.read.is_(False),
        Notification.kind.in_(["trustpilot_pattern", "source_access"]),
    )) or 0

    last_ok = db.scalar(select(func.max(Source.last_ok_at)))
    assessments = {a["firm_slug"]: a for a in protection.assess_all(db)}

    firm_payloads = []
    for firm in firms:
        acc = next((a for a in accounts if a.firm_id == firm.id), None)
        sources = db.scalars(select(Source).where(Source.firm_id == firm.id)).all()
        latest_change = db.scalar(select(RuleChange).where(
            RuleChange.firm_id == firm.id).order_by(RuleChange.detected_at.desc()).limit(1))
        firm_payloads.append({
            "slug": firm.slug,
            "name": firm.name,
            "accent": firm.accent,
            "website": firm.website,
            "trustpilot_domain": firm.trustpilot_domain,
            "account": {
                "label": acc.label if acc else "",
                "program": acc.program if acc else "",
                "capital": acc.capital if acc else 0,
                "stage": acc.stage if acc else "funded",
                "reward_cycle": acc.reward_cycle if acc else "biweekly",
                "plan": acc.plan if acc else None,
                "daily_drawdown_pct": acc.daily_drawdown_pct if acc else None,
            } if acc else None,
            "protection_status": assessments.get(firm.slug, {}).get("status", "GREY"),
            "last_verified": max((s.last_ok_at for s in sources if s.last_ok_at), default=None),
            "latest_update": {
                "category": latest_change.category,
                "change_type": latest_change.change_type,
                "detected_at": latest_change.detected_at,
                "summary": latest_change.explanation,
                "severity": latest_change.severity,
            } if latest_change else None,
            "sources_total": len(sources),
            "sources_ok": sum(1 for s in sources if s.last_status == "ok"),
            "rules_documented": db.scalar(select(func.count(RuleItem.id)).where(
                RuleItem.firm_id == firm.id, RuleItem.active.is_(True))) or 0,
        })

    official_finished = _aware(official_run.finished_at) if official_run else None

    return {
        "brand": "RAZA PROP FIRM INTELLIGENCE",
        "tagline": "YOUR FUNDED ACCOUNTS. YOUR RULES. YOUR PROTECTION.",
        "total_funded_capital": total,
        "active_funded_accounts": len(accounts),
        "official_monitoring": {
            "state": "live" if official_finished and
                     (datetime.now(timezone.utc) - official_finished).days < 2 else "scheduled",
            "schedule": f"{settings.daily_rule_hour:02d}:{settings.daily_rule_minute:02d} PKT daily",
            "last_success": official_finished,
        },
        "trustpilot_monitoring": {
            "state": "weekly",
            "schedule": f"Monday {settings.weekly_trustpilot_hour:02d}:{settings.weekly_trustpilot_minute:02d} PKT",
            "last_success": _aware(tp_run.finished_at) if tp_run else None,
        },
        "new_official_updates": new_changes,
        "new_community_warnings": new_warnings,
        "last_successful_check": _aware(last_run.finished_at) if last_run else _aware(last_ok),
        "firms": firm_payloads,
        "disclaimer": assessments.get(firms[0].slug, {}).get("disclaimer", "") if firms else "",
    }


@router.get("/accounts", response_model=list[FirmOut])
def accounts(db: Session = Depends(get_db)):
    firms = db.scalars(select(Firm).order_by(Firm.id)).all()
    out = []
    for firm in firms:
        acc = db.scalar(select(Account).where(Account.firm_id == firm.id))
        out.append({
            "slug": firm.slug, "name": firm.name, "accent": firm.accent,
            "website": firm.website, "trustpilot_domain": firm.trustpilot_domain,
            "accounts": [{
                "label": acc.label, "program": acc.program, "stage": acc.stage,
                "capital": acc.capital, "currency": acc.currency,
                "daily_drawdown_pct": acc.daily_drawdown_pct,
                "max_drawdown_pct": acc.max_drawdown_pct,
                "plan": acc.plan, "reward_cycle": acc.reward_cycle,
            }] if acc else [],
        })
    return out


@router.get("/firms/{slug}")
def firm_detail(slug: str, db: Session = Depends(get_db)):
    firm = db.scalar(select(Firm).where(Firm.slug == slug))
    if not firm:
        raise HTTPException(404, "firm not found")
    protection_payload = protection.assess_firm(db, firm)
    sources = db.scalars(select(Source).where(Source.firm_id == firm.id)).all()
    changes = db.scalars(select(RuleChange).where(
        RuleChange.firm_id == firm.id).order_by(RuleChange.detected_at.desc()).limit(50)).all()
    report = db.scalar(select(TrustpilotReport).where(
        TrustpilotReport.firm_id == firm.id).order_by(TrustpilotReport.started_at.desc()).limit(1))
    reviews = db.scalars(select(TrustpilotReview).where(
        TrustpilotReview.firm_id == firm.id).order_by(
        TrustpilotReview.published_at.desc()).limit(25)).all()
    community = db.scalars(select(CommunityReport).where(
        CommunityReport.firm_id == firm.id).order_by(
        CommunityReport.published_at.desc()).limit(25)).all()
    acc = db.scalar(select(Account).where(Account.firm_id == firm.id))

    return {
        "slug": firm.slug,
        "name": firm.name,
        "accent": firm.accent,
        "website": firm.website,
        "trustpilot_domain": firm.trustpilot_domain,
        "account": {
            "label": acc.label, "program": acc.program, "stage": acc.stage,
            "capital": acc.capital, "currency": acc.currency,
            "daily_drawdown_pct": acc.daily_drawdown_pct,
            "max_drawdown_pct": acc.max_drawdown_pct,
            "plan": acc.plan, "reward_cycle": acc.reward_cycle,
        } if acc else None,
        "protection": protection_payload,
        "rules": [
            {"category": r.category, "body": r.body, "source_url": r.source_url,
             "first_seen": r.first_seen, "last_seen": r.last_seen, "active": r.active}
            for r in db.scalars(select(RuleItem).where(
                RuleItem.firm_id == firm.id, RuleItem.active.is_(True)).limit(600)).all()
        ],
        "sources": [
            {"url": s.url, "label": s.label, "kind": s.kind, "last_status": s.last_status,
             "last_ok_at": s.last_ok_at, "last_error": s.last_error}
            for s in sources
        ],
        "changes": [
            {"id": c.id, "category": c.category, "change_type": c.change_type,
             "previous_text": c.previous_text, "new_text": c.new_text,
             "changed_wording": c.changed_wording, "detected_at": c.detected_at,
             "source_url": c.source_url, "explanation": c.explanation, "impact": c.impact,
             "recommended_action": c.recommended_action, "severity": c.severity,
             "verification": c.verification, "account_applicability": c.account_applicability}
            for c in changes
        ],
        "trustpilot": {
            "status": report.status if report else "not_collected",
            "summary": report.summary if report else None,
            "patterns": report.patterns if report else None,
            "reviews_found": report.reviews_found if report else 0,
            "negative": report.negative if report else 0,
            "payout_complaints": report.payout_complaints if report else 0,
            "risk_complaints": report.risk_complaints if report else 0,
            "closure_complaints": report.closure_complaints if report else 0,
            "delay_complaints": report.delay_complaints if report else 0,
            "trust_score": report.trust_score if report else None,
            "collected_at": report.started_at if report else None,
            "reviews": [
                {"rating": r.rating, "title": r.title, "body": r.body[:1500],
                 "published_at": r.published_at, "url": r.url, "stage": r.stage,
                 "tags": r.tags, "company_replied": r.company_replied}
                for r in reviews
            ],
        },
        "community": [
            {"platform": c.platform, "title": c.title, "body": c.body[:1500],
             "url": c.url, "published_at": c.published_at, "tags": c.tags,
             "classification": c.classification}
            for c in community
        ],
    }


@router.get("/changes", response_model=list[RuleChangeOut])
def changes(limit: int = Query(100, le=500), firm: str | None = None,
            db: Session = Depends(get_db)):
    stmt = select(RuleChange).order_by(RuleChange.detected_at.desc()).limit(limit)
    if firm:
        f = db.scalar(select(Firm).where(Firm.slug == firm))
        if not f:
            raise HTTPException(404, "firm not found")
        stmt = select(RuleChange).where(RuleChange.firm_id == f.id).order_by(
            RuleChange.detected_at.desc()).limit(limit)
    return db.scalars(stmt).all()


@router.get("/payout-protection", response_model=list[ProtectionOut])
def payout_protection(db: Session = Depends(get_db)):
    return protection.assess_all(db)


@router.get("/trustpilot", response_model=list[TrustpilotReportOut])
def trustpilot(db: Session = Depends(get_db)):
    rows = db.execute(
        select(TrustpilotReport, Firm).join(Firm, Firm.id == TrustpilotReport.firm_id)
        .order_by(TrustpilotReport.started_at.desc())
    ).all()
    latest: dict[int, TrustpilotReport] = {}
    for report, _firm in rows:
        latest.setdefault(report.firm_id, report)
    firms = {f.id: f for f in db.scalars(select(Firm)).all()}
    return [{
        "firm_slug": firms[r.firm_id].slug, "firm_name": firms[r.firm_id].name,
        "status": r.status, "summary": r.summary, "patterns": r.patterns,
        "reviews_found": r.reviews_found, "negative": r.negative,
        "payout_complaints": r.payout_complaints, "risk_complaints": r.risk_complaints,
        "closure_complaints": r.closure_complaints, "delay_complaints": r.delay_complaints,
        "trust_score": r.trust_score, "collected_at": r.started_at,
    } for r in latest.values()]


@router.get("/community", response_model=list[CommunityOut])
def community(limit: int = Query(100, le=500), db: Session = Depends(get_db)):
    rows = db.execute(
        select(CommunityReport, Firm).join(Firm, Firm.id == CommunityReport.firm_id)
        .order_by(CommunityReport.published_at.desc()).limit(limit)
    ).all()
    return [{
        "firm_slug": f.slug, "platform": c.platform, "title": c.title,
        "body": c.body[:1500], "url": c.url, "published_at": c.published_at,
        "tags": c.tags, "classification": c.classification,
    } for c, f in rows]


@router.get("/notifications", response_model=list[NotificationOut])
def notifications(limit: int = Query(100, le=500), db: Session = Depends(get_db)):
    return db.scalars(select(Notification).order_by(
        Notification.created_at.desc()).limit(limit)).all()


@router.post("/notifications/{notification_id}/read")
def mark_read(notification_id: int, db: Session = Depends(get_db)):
    n = db.get(Notification, notification_id)
    if not n:
        raise HTTPException(404, "not found")
    n.read = True
    db.commit()
    return {"ok": True}


@router.post("/notifications/read-all")
def mark_all_read(db: Session = Depends(get_db)):
    for n in db.scalars(select(Notification).where(Notification.read.is_(False))).all():
        n.read = True
    db.commit()
    return {"ok": True}


@router.get("/sources/health", response_model=list[SourceOut])
def source_health(db: Session = Depends(get_db)):
    rows = db.execute(select(Source, Firm).join(Firm, Firm.id == Source.firm_id)).all()
    return [{
        "firm_slug": f.slug, "url": s.url, "label": s.label, "kind": s.kind,
        "last_status": s.last_status, "last_ok_at": s.last_ok_at,
        "last_attempt_at": s.last_attempt_at, "last_error": s.last_error,
    } for s, f in rows]


@router.get("/monitor/status")
def monitor_status(db: Session = Depends(get_db)):
    runs = db.scalars(select(MonitorRun).order_by(MonitorRun.started_at.desc()).limit(30)).all()
    return {
        "schedules": {
            "official": f"daily {settings.daily_rule_hour:02d}:{settings.daily_rule_minute:02d} {settings.timezone}",
            "trustpilot": f"weekly {settings.weekly_trustpilot_day} "
                          f"{settings.weekly_trustpilot_hour:02d}:{settings.weekly_trustpilot_minute:02d} {settings.timezone}",
            "timezone": settings.timezone,
        },
        "runs": [{
            "id": r.id, "kind": r.kind, "trigger": r.trigger, "status": r.status,
            "started_at": r.started_at, "finished_at": r.finished_at,
            "sources_checked": r.sources_checked, "sources_failed": r.sources_failed,
            "changes_detected": r.changes_detected, "detail": r.detail,
        } for r in runs],
        "integrations": notify.describe(),
    }
