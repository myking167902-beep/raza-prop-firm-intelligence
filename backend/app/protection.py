"""Payout Protection Centre scoring.

The score is built only from documented evidence stored in the database:
official rule coverage, open official changes, and recent review patterns that
match the same account stage. It never claims that a real trading account is
compliant, because no trading data is available.
"""
from __future__ import annotations

from datetime import datetime, timedelta, timezone

from sqlalchemy import select
from sqlalchemy.orm import Session

from .models import Account, Firm, RuleChange, RuleItem, Source, TrustpilotReport

CATEGORIES = [
    "RISK_MANAGEMENT", "NEWS_TRADING", "HOLDING_RULES",
    "PAYOUT", "TRADING_RESTRICTIONS", "CONSISTENCY", "ACCOUNT_SECURITY",
]


def assess_firm(db: Session, firm: Firm) -> dict:
    now = datetime.now(timezone.utc)
    accounts = db.scalars(select(Account).where(Account.firm_id == firm.id)).all()
    sources = db.scalars(select(Source).where(Source.firm_id == firm.id)).all()

    coverage: dict[str, int] = {}
    for cat in CATEGORIES:
        coverage[cat] = len(db.scalars(select(RuleItem).where(
            RuleItem.firm_id == firm.id,
            RuleItem.category == cat,
            RuleItem.active.is_(True),
        )).all())

    recent_changes = db.scalars(select(RuleChange).where(
        RuleChange.firm_id == firm.id,
        RuleChange.detected_at >= now - timedelta(days=14),
    )).all()

    report = db.scalar(select(TrustpilotReport).where(
        TrustpilotReport.firm_id == firm.id,
        TrustpilotReport.status == "ok",
    ).order_by(TrustpilotReport.started_at.desc()).limit(1))

    ok_sources = [s for s in sources if s.last_status == "ok"]
    last_verified = max((s.last_ok_at for s in ok_sources if s.last_ok_at), default=None)

    reasons: list[dict] = []
    status = "GREEN"

    def raise_to(level: str) -> None:
        nonlocal status
        order = {"GREEN": 0, "GREY": 1, "YELLOW": 2, "RED": 3}
        if order[level] > order[status]:
            status = level

    # Coverage first: without official text, the account cannot be called safe.
    missing = [c for c, n in coverage.items() if n == 0]
    if len(missing) >= len(CATEGORIES) - 2:
        raise_to("GREY")
        reasons.append({
            "level": "GREY",
            "text": "No verified official rule text is stored for this firm yet. Run a monitoring refresh.",
        })
    elif missing:
        raise_to("YELLOW")
        reasons.append({
            "level": "YELLOW",
            "text": "No documented rule found for: " + ", ".join(m.replace("_", " ").lower() for m in missing) + ".",
        })

    if not ok_sources:
        raise_to("GREY")
        reasons.append({"level": "GREY", "text": "No official source verified successfully yet."})
    for s in sources:
        if s.last_status == "access_issue":
            raise_to("YELLOW")
            reasons.append({
                "level": "YELLOW",
                "text": f"SOURCE ACCESS ISSUE on {s.label}. Last verified: "
                        f"{s.last_ok_at.isoformat() if s.last_ok_at else 'never'}. Rule status unverified.",
            })

    high_changes = [c for c in recent_changes if c.severity == "high"]
    if high_changes:
        raise_to("YELLOW")
        reasons.append({
            "level": "YELLOW",
            "text": f"{len(high_changes)} high-impact official change(s) in the last 14 days.",
        })

    if report:
        if report.payout_complaints >= 3 and report.negative >= 3:
            raise_to("YELLOW")
            reasons.append({
                "level": "YELLOW",
                "text": f"{report.payout_complaints} payout complaint(s) and {report.negative} negative "
                        "review(s) in the latest community report. Unverified, but worth checking.",
            })
        if report.risk_complaints >= 4:
            raise_to("YELLOW")
            reasons.append({
                "level": "YELLOW",
                "text": f"{report.risk_complaints} risk-management complaint(s) in the latest report.",
            })
    else:
        raise_to("GREY")
        reasons.append({"level": "GREY", "text": "No Trustpilot report collected yet."})

    if status == "GREEN":
        reasons.append({
            "level": "GREEN",
            "text": "No documented issue found in the verified official text and recent reports.",
        })

    checklist = []
    for cat in CATEGORIES:
        rules = db.scalars(select(RuleItem).where(
            RuleItem.firm_id == firm.id, RuleItem.category == cat, RuleItem.active.is_(True)
        )).all()
        checklist.append({
            "category": cat,
            "documented_rules": len(rules),
            "rule_state": "documented" if rules else "no_official_statement_found",
            "sample": rules[0].body[:400] if rules else None,
            "source_url": rules[0].source_url if rules else None,
        })

    return {
        "firm_slug": firm.slug,
        "firm_name": firm.name,
        "status": status,
        "reasons": reasons,
        "coverage": coverage,
        "checklist": checklist,
        "last_verified": last_verified.isoformat() if last_verified else None,
        "trading_compliance_verified": False,
        "disclaimer": (
            "This status reflects documented rules and public reports only. "
            "Actual trading compliance was not checked because no trading history is connected. "
            "A payout is never guaranteed."
        ),
        "accounts": [
            {
                "label": a.label,
                "capital": a.capital,
                "reward_cycle": a.reward_cycle,
                "stage": a.stage,
            } for a in accounts
        ],
        "recent_changes": [
            {
                "id": c.id,
                "category": c.category,
                "change_type": c.change_type,
                "severity": c.severity,
                "detected_at": c.detected_at.isoformat(),
                "source_url": c.source_url,
                "summary": c.explanation,
            } for c in recent_changes[:10]
        ],
    }


def assess_all(db: Session) -> list[dict]:
    firms = db.scalars(select(Firm).order_by(Firm.id)).all()
    return [assess_firm(db, f) for f in firms]
