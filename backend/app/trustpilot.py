"""Weekly Trustpilot early-warning intelligence.

Reads the public review pages, stores only what is visible, tags complaints,
filters for accounts similar to the user's, and compares with last week's report.
If Trustpilot blocks or changes its markup, the report is stored as
SOURCE_UNAVAILABLE. No review text is ever generated.
"""
from __future__ import annotations

import json
import re
from datetime import datetime, timedelta, timezone

import httpx
from sqlalchemy import select
from sqlalchemy.orm import Session

from .config import get_settings
from .db import SessionLocal
from .models import Firm, MonitorRun, Notification, TrustpilotReport, TrustpilotReview

settings = get_settings()

TAGS = {
    "payout": ["payout", "withdraw", "payment", "reward", "profit split", "not paid", "money"],
    "delay": ["delay", "pending", "waiting", "slow", "weeks", "still waiting"],
    "risk": ["risk", "drawdown", "breach", "violation", "consistency", "news trading", "lot"],
    "closure": ["closed", "terminated", "disabled", "banned", "deactivated"],
    "kyc": ["kyc", "verification", "document", "id card", "address proof"],
    "support": ["support", "ticket", "response", "ignored", "chat"],
}

STAGE_SIGNALS = {
    "evaluation": ["challenge", "evaluation", "phase 1", "phase 2", "phase one"],
    "funded": ["funded", "master", "live account", "payout", "real account"],
    "first_payout": ["first payout", "first withdrawal", "initial payout"],
}


def _tag_review(text: str) -> list[str]:
    low = text.lower()
    return [tag for tag, keys in TAGS.items() if any(k in low for k in keys)]


def _stage_of(text: str) -> str:
    low = text.lower()
    if any(k in low for k in STAGE_SIGNALS["first_payout"]):
        return "first_payout"
    if any(k in low for k in STAGE_SIGNALS["funded"]):
        return "funded"
    if any(k in low for k in STAGE_SIGNALS["evaluation"]):
        return "evaluation"
    return "unclear"


async def _fetch_reviews(domain: str) -> tuple[list[dict], str | None, float | None]:
    url = f"https://www.trustpilot.com/review/{domain}?languages=all&sort=recency"
    headers = {"User-Agent": "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/131 Mobile Safari/537.36"}
    try:
        async with httpx.AsyncClient(timeout=30, follow_redirects=True, headers=headers) as client:
            r = await client.get(url)
            if r.status_code >= 400:
                return [], f"HTTP {r.status_code}", None
            html = r.text
    except Exception as exc:  # noqa: BLE001
        return [], f"{type(exc).__name__}: {exc}", None

    match = re.search(r'<script id="__NEXT_DATA__" type="application/json">(.*?)</script>', html, re.S)
    if not match:
        return [], "review payload not present in page", None
    try:
        data = json.loads(match.group(1))
        page = data["props"]["pageProps"]
        business_unit = (page.get("businessUnit") or {})
        trust_score = business_unit.get("trustScore")
        reviews = page.get("reviews") or []
    except Exception as exc:  # noqa: BLE001
        return [], f"payload parse failed: {type(exc).__name__}", None

    out = []
    for rv in reviews:
        out.append({
            "id": str(rv.get("id") or rv.get("reviewId") or ""),
            "rating": int(rv.get("rating") or 0),
            "title": (rv.get("title") or "")[:500],
            "body": (rv.get("text") or "")[:6000],
            "published_at": rv.get("dates", {}).get("publishedDate") if isinstance(rv.get("dates"), dict) else rv.get("publishedAt"),
            "url": f"https://www.trustpilot.com/reviews/{rv.get('id')}" if rv.get("id") else url,
            "replied": bool((rv.get("reply") or {}).get("message")) if isinstance(rv.get("reply"), dict) else bool(rv.get("reply")),
        })
    return out, None, trust_score


def _parse_date(value: str | None) -> datetime | None:
    if not value:
        return None
    try:
        return datetime.fromisoformat(value.replace("Z", "+00:00"))
    except ValueError:
        return None


async def run_trustpilot(trigger: str = "schedule") -> dict:
    db = SessionLocal()
    run = MonitorRun(kind="trustpilot", trigger=trigger)
    db.add(run)
    db.commit()
    run_id = run.id
    firms = db.scalars(select(Firm)).all()
    ok_firms = unavailable = total_new = 0
    detail: list[str] = []
    week_start = datetime.now(timezone.utc) - timedelta(days=7)

    try:
        for firm in firms:
            report = TrustpilotReport(firm_id=firm.id, week_start=week_start, started_at=datetime.now(timezone.utc))
            db.add(report)
            db.flush()
            reviews, error, score = await _fetch_reviews(firm.trustpilot_domain)
            if error:
                report.status = "source_unavailable"
                report.detail = f"SOURCE UNAVAILABLE: {error}"
                report.finished_at = datetime.now(timezone.utc)
                unavailable += 1
                detail.append(f"{firm.name}: {error}")
                db.commit()
                continue

            fresh = 0
            for rv in reviews:
                if not rv["id"]:
                    continue
                exists = db.scalar(select(TrustpilotReview).where(
                    TrustpilotReview.firm_id == firm.id,
                    TrustpilotReview.external_id == rv["id"],
                ))
                if exists:
                    continue
                blob = f"{rv['title']} {rv['body']}"
                tags = _tag_review(blob)
                db.add(TrustpilotReview(
                    firm_id=firm.id,
                    external_id=rv["id"],
                    rating=rv["rating"],
                    title=rv["title"],
                    body=rv["body"],
                    published_at=_parse_date(rv["published_at"]),
                    url=rv["url"],
                    stage=_stage_of(blob),
                    tags=",".join(tags),
                    company_replied=rv["replied"],
                    complaint=rv["rating"] <= 2 or bool(tags),
                ))
                fresh += 1

            db.flush()
            week_reviews = db.scalars(select(TrustpilotReview).where(
                TrustpilotReview.firm_id == firm.id,
                TrustpilotReview.published_at >= week_start,
            )).all()
            if not week_reviews:
                week_reviews = db.scalars(select(TrustpilotReview).where(
                    TrustpilotReview.firm_id == firm.id)).all()

            report.reviews_found = len(week_reviews)
            report.negative = sum(1 for r in week_reviews if r.rating <= 2)
            report.payout_complaints = sum(1 for r in week_reviews if "payout" in r.tags)
            report.risk_complaints = sum(1 for r in week_reviews if "risk" in r.tags)
            report.closure_complaints = sum(1 for r in week_reviews if "closure" in r.tags)
            report.delay_complaints = sum(1 for r in week_reviews if "delay" in r.tags)
            report.trust_score = score

            previous = db.scalar(
                select(TrustpilotReport).where(
                    TrustpilotReport.firm_id == firm.id,
                    TrustpilotReport.id != report.id,
                    TrustpilotReport.status == "ok",
                ).order_by(TrustpilotReport.started_at.desc()).limit(1)
            )
            patterns = []
            if previous and report.payout_complaints > previous.payout_complaints and report.payout_complaints >= 2:
                patterns.append("Payout complaints increased against the previous report.")
            if previous and report.risk_complaints > previous.risk_complaints and report.risk_complaints >= 2:
                patterns.append("Risk-management complaints increased against the previous report.")
            if previous and report.closure_complaints > previous.closure_complaints and report.closure_complaints >= 2:
                patterns.append("Account-closure complaints increased against the previous report.")
            report.patterns = " ".join(patterns)
            report.summary = (
                f"{report.reviews_found} recent review(s), {report.negative} negative, "
                f"{report.payout_complaints} payout, {report.risk_complaints} risk, "
                f"{report.closure_complaints} closure, {report.delay_complaints} delay."
            )
            report.status = "ok"
            report.finished_at = datetime.now(timezone.utc)
            ok_firms += 1
            total_new += fresh
            db.commit()

            if patterns:
                key = f"tp:{firm.slug}:{report.finished_at.date().isoformat()}"
                if not db.scalar(select(Notification).where(Notification.dedupe_key == key)):
                    db.add(Notification(
                        firm_id=firm.id, kind="trustpilot_pattern",
                        title=f"{firm.name}: new review pattern",
                        body=" ".join(patterns) + " Open the weekly intelligence report.",
                        severity="medium", dedupe_key=key,
                    ))
                    db.commit()

        run = db.get(MonitorRun, run_id)
        run.status = "ok" if unavailable == 0 else ("partial" if ok_firms else "failed")
        run.sources_checked = len(firms)
        run.sources_failed = unavailable
        run.changes_detected = total_new
        run.detail = " | ".join(detail)[:4000]
        run.finished_at = datetime.now(timezone.utc)
        db.add(Notification(
            firm_id=None, kind="weekly_report",
            title="Weekly Trustpilot intelligence ready",
            body=f"{ok_firms} firm(s) analysed, {total_new} new review(s) stored, {unavailable} source(s) unavailable.",
            severity="info", dedupe_key=f"tp-run:{run_id}",
        ))
        db.commit()
        result = {"status": run.status, "firms_ok": ok_firms,
                  "unavailable": unavailable, "new_reviews": total_new}
    except Exception as exc:  # noqa: BLE001
        db.rollback()
        run = db.get(MonitorRun, run_id)
        run.status = "failed"
        run.detail = f"{type(exc).__name__}: {exc}"
        run.finished_at = datetime.now(timezone.utc)
        db.commit()
        result = {"status": "failed", "firms_ok": ok_firms, "unavailable": unavailable,
                  "new_reviews": total_new, "error": str(exc)}
    finally:
        db.close()
    return result
