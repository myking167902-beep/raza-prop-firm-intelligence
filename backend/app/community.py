"""Optional public community research (Reddit public JSON search).

Every stored item is explicitly labelled as an unverified community report and
keeps its original link and date. Failure is recorded, never filled in.
"""
from __future__ import annotations

from datetime import datetime, timedelta, timezone

import httpx
from sqlalchemy import select

from .db import SessionLocal
from .models import CommunityReport, Firm, MonitorRun
from .trustpilot import _tag_review

QUERIES = {
    "fundingpips": ["fundingpips payout", "fundingpips rule change"],
    "fundednext": ["fundednext payout", "fundednext rule"],
    "the5ers": ["the5ers payout", "the5ers rule"],
    "alpha-capital": ["alpha capital group payout", "alpha capital prop firm"],
    "maven": ["maven prop firm payout", "maven trading prop"],
}


async def run_community(trigger: str = "manual") -> dict:
    db = SessionLocal()
    run = MonitorRun(kind="community", trigger=trigger)
    db.add(run)
    db.commit()
    run_id = run.id
    stored = failed = 0
    detail: list[str] = []
    try:
        firms = {f.slug: f for f in db.scalars(select(Firm)).all()}
        headers = {"User-Agent": "RAZA-PropFirm-Intelligence/1.0 (community research)"}
        async with httpx.AsyncClient(timeout=25, headers=headers) as client:
            for slug, queries in QUERIES.items():
                firm = firms.get(slug)
                if not firm:
                    continue
                for query in queries:
                    try:
                        r = await client.get(
                            "https://www.reddit.com/search.json",
                            params={"q": query, "sort": "new", "t": "month", "limit": 25},
                        )
                        if r.status_code != 200:
                            failed += 1
                            detail.append(f"{slug} '{query}': HTTP {r.status_code}")
                            continue
                        children = r.json().get("data", {}).get("children", [])
                    except Exception as exc:  # noqa: BLE001
                        failed += 1
                        detail.append(f"{slug} '{query}': {type(exc).__name__}")
                        continue
                    for child in children:
                        data = child.get("data", {})
                        url = f"https://www.reddit.com{data.get('permalink', '')}"
                        if not url or db.scalar(select(CommunityReport).where(
                                CommunityReport.firm_id == firm.id, CommunityReport.url == url)):
                            continue
                        blob = f"{data.get('title', '')} {data.get('selftext', '')}"
                        tags = _tag_review(blob)
                        if not tags:
                            continue
                        db.add(CommunityReport(
                            firm_id=firm.id,
                            platform="reddit",
                            title=data.get("title", "")[:500],
                            body=(data.get("selftext") or "")[:4000],
                            url=url,
                            published_at=datetime.fromtimestamp(data.get("created_utc", 0), timezone.utc),
                            tags=",".join(tags),
                            classification="unverified_community_report",
                        ))
                        stored += 1
        db.commit()
        run = db.get(MonitorRun, run_id)
        run.status = "ok" if failed == 0 else "partial"
        run.sources_checked = len(firms)
        run.sources_failed = failed
        run.changes_detected = stored
        run.detail = " | ".join(detail)[:2000]
        run.finished_at = datetime.now(timezone.utc)
        db.commit()
        result = {"status": run.status, "stored": stored, "failed": failed}
    except Exception as exc:  # noqa: BLE001
        db.rollback()
        run = db.get(MonitorRun, run_id)
        run.status = "failed"
        run.detail = f"{type(exc).__name__}: {exc}"
        run.finished_at = datetime.now(timezone.utc)
        db.commit()
        result = {"status": "failed", "stored": stored, "failed": failed, "error": str(exc)}
    finally:
        db.close()
    return result
