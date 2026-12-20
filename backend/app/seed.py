from __future__ import annotations

from sqlalchemy import select

from .db import SessionLocal, init_db
from .firms import FIRMS
from .models import Account, Firm, Source


def seed() -> None:
    init_db()
    db = SessionLocal()
    try:
        for spec in FIRMS:
            firm = db.scalar(select(Firm).where(Firm.slug == spec["slug"]))
            if not firm:
                firm = Firm(
                    slug=spec["slug"], name=spec["name"], website=spec["website"],
                    trustpilot_domain=spec["trustpilot_domain"], accent=spec["accent"],
                )
                db.add(firm)
                db.flush()
            for acc in spec["accounts"]:
                exists = db.scalar(select(Account).where(
                    Account.firm_id == firm.id, Account.program == acc["program"]))
                if not exists:
                    db.add(Account(
                        firm_id=firm.id, label=acc["label"], program=acc["program"],
                        stage=acc["stage"], capital=acc["capital"],
                        daily_drawdown_pct=acc["daily_drawdown_pct"],
                        max_drawdown_pct=acc["max_drawdown_pct"],
                        plan=acc["plan"], reward_cycle=acc["reward_cycle"],
                    ))
            for url, kind, label in spec["sources"]:
                exists = db.scalar(select(Source).where(
                    Source.firm_id == firm.id, Source.url == url))
                if not exists:
                    db.add(Source(firm_id=firm.id, url=url, kind=kind, label=label))
        db.commit()
    finally:
        db.close()


if __name__ == "__main__":
    seed()
    print("seeded")
