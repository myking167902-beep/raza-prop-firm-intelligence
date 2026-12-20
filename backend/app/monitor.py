"""Daily official monitoring, document versioning and change detection."""
from __future__ import annotations

import asyncio
from datetime import datetime, timezone

from sqlalchemy import select
from sqlalchemy.orm import Session

from . import analysis, fetcher
from .db import SessionLocal
from .firms import ACCOUNT_APPLICABILITY
from .models import (
    DocumentVersion, Firm, MonitorRun, Notification, RuleChange, RuleItem, Source,
)


def _similar(a: str, b: str) -> float:
    import difflib
    return difflib.SequenceMatcher(None, a, b).ratio()


def _notify(db: Session, firm_id: int, kind: str, title: str, body: str,
            severity: str, dedupe_key: str) -> None:
    exists = db.scalar(select(Notification).where(Notification.dedupe_key == dedupe_key))
    if exists:
        return
    db.add(Notification(firm_id=firm_id, kind=kind, title=title, body=body,
                        severity=severity, dedupe_key=dedupe_key))


def _store_change(db: Session, firm: Firm, source: Source, change_type: str,
                  category: str, previous: str | None, new: str | None) -> RuleChange:
    change = RuleChange(
        firm_id=firm.id,
        source_id=source.id,
        category=category,
        change_type=change_type,
        previous_text=previous,
        new_text=new,
        changed_wording=analysis.changed_wording(previous, new),
        change_date=datetime.now(timezone.utc),
        detected_at=datetime.now(timezone.utc),
        source_url=source.url,
        account_applicability=ACCOUNT_APPLICABILITY.get(firm.slug, ""),
        explanation=analysis.explanation_for(change_type, category, previous, new),
        impact=analysis.impact_for(category),
        recommended_action=analysis.action_for(category),
        severity=analysis.severity_for(change_type, category),
        verification="official_source",
    )
    db.add(change)
    db.flush()
    return change


async def check_source(db: Session, firm: Firm, source: Source) -> dict:
    result = await fetcher.fetch(source.url)
    source.last_attempt_at = datetime.now(timezone.utc)
    if not result.ok:
        source.last_status = "access_issue"
        source.last_error = result.error
        db.commit()
        return {"ok": False, "changes": 0, "error": result.error}

    text_hash = fetcher.hash_text(result.text)
    previous_doc = db.scalar(
        select(DocumentVersion)
        .where(DocumentVersion.source_id == source.id)
        .order_by(DocumentVersion.fetched_at.desc())
        .limit(1)
    )
    unchanged = previous_doc is not None and previous_doc.content_hash == text_hash

    doc = DocumentVersion(
        source_id=source.id,
        http_status=result.status,
        content_hash=text_hash,
        text=result.text,
        is_change=not unchanged,
    )
    db.add(doc)
    source.last_status = "ok"
    source.last_ok_at = datetime.now(timezone.utc)
    source.last_error = None if result.method == "direct" else f"retrieved via {result.method}"
    source.content_hash = text_hash
    db.commit()

    if unchanged:
        return {"ok": True, "changes": 0, "method": result.method}

    blocks = fetcher.split_rule_blocks(result.text)
    active = db.scalars(
        select(RuleItem).where(RuleItem.source_id == source.id, RuleItem.active.is_(True))
    ).all()

    by_hash = {item.body_hash: item for item in active}
    matched_ids: set[int] = set()
    change_count = 0
    now = datetime.now(timezone.utc)

    for block in blocks:
        h = fetcher.hash_text(block)[:32]
        if h in by_hash:
            item = by_hash[h]
            item.last_seen = now
            matched_ids.add(item.id)
            continue

        # Look for a modified version of an existing rule.
        candidate, score = None, 0.0
        for item in active:
            if item.id in matched_ids:
                continue
            ratio = _similar(item.body, block)
            if ratio > score:
                candidate, score = item, ratio

        if candidate is not None and score >= 0.82:
            old_body = candidate.body
            candidate.body = block
            candidate.body_hash = h
            candidate.last_seen = now
            candidate.category = fetcher.block_category(block)
            matched_ids.add(candidate.id)
            _store_change(db, firm, source, "modified", candidate.category, old_body, block)
            change_count += 1
        else:
            item = RuleItem(
                firm_id=firm.id,
                source_id=source.id,
                category=fetcher.block_category(block),
                body=block,
                body_hash=h,
                active=True,
                first_seen=now,
                last_seen=now,
                source_url=source.url,
            )
            db.add(item)
            db.flush()
            # The very first crawl is a baseline, not a change event.
            if previous_doc is not None:
                _store_change(db, firm, source, "added", item.category, None, block)
                change_count += 1

    if previous_doc is not None:
        for item in active:
            if item.id in matched_ids or not item.active:
                continue
            item.active = False
            _store_change(db, firm, source, "removed", item.category, item.body, None)
            change_count += 1

    db.commit()

    if change_count:
        _notify(
            db, firm.id, "official_change",
            f"{firm.name}: {change_count} official rule update(s)",
            "New official wording was detected on "
            f"{source.label}. Open the intelligence centre to review the exact change.",
            "high",
            f"official:{firm.slug}:{source.id}:{text_hash[:16]}",
        )
        db.commit()

    return {"ok": True, "changes": change_count, "method": result.method}


async def run_official_monitoring(trigger: str = "schedule") -> dict:
    db = SessionLocal()
    run = MonitorRun(kind="official", trigger=trigger)
    db.add(run)
    db.commit()
    run_id = run.id
    checked = failed = changes = 0
    details: list[str] = []
    try:
        firms = db.scalars(select(Firm).order_by(Firm.id)).all()
        for firm in firms:
            sources = db.scalars(
                select(Source).where(Source.firm_id == firm.id, Source.active.is_(True))
            ).all()
            for source in sources:
                try:
                    outcome = await check_source(db, firm, source)
                except Exception as exc:  # noqa: BLE001
                    db.rollback()
                    outcome = {"ok": False, "error": f"{type(exc).__name__}: {exc}"}
                checked += 1
                if outcome.get("ok"):
                    changes += int(outcome.get("changes", 0))
                else:
                    failed += 1
                    details.append(f"{firm.name} {source.label}: {outcome.get('error')}")
                await asyncio.sleep(1.2)  # be polite to the official servers

        run = db.get(MonitorRun, run_id)
        run.status = "ok" if not failed else ("partial" if checked > failed else "failed")
        run.sources_checked = checked
        run.sources_failed = failed
        run.changes_detected = changes
        run.detail = "\n".join(details)[:4000]
        run.finished_at = datetime.now(timezone.utc)
        _notify(
            db, None, "monitoring_complete",
            "Official monitoring complete",
            f"{checked} official sources checked, {changes} change(s), {failed} access issue(s).",
            "info", f"official-run:{run_id}",
        )
        if failed:
            _notify(
                db, None, "source_access",
                "Source access issue",
                f"{failed} official page(s) could not be verified. The last known version is kept and marked unverified.",
                "medium", f"official-run-failed:{run_id}",
            )
        db.commit()
        result = {"status": run.status, "checked": checked, "failed": failed, "changes": changes}
    except Exception as exc:  # noqa: BLE001
        db.rollback()
        run = db.get(MonitorRun, run_id)
        run.status = "failed"
        run.detail = f"{type(exc).__name__}: {exc}"
        run.finished_at = datetime.now(timezone.utc)
        db.commit()
        result = {"status": "failed", "checked": checked, "failed": failed,
                  "changes": changes, "error": str(exc)}
    finally:
        db.close()
    return result
