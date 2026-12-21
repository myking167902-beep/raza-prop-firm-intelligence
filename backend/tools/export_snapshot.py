"""Export the current verified rules into an offline snapshot for the Android app.

The snapshot is written to android/app/src/main/assets/snapshot.json and is
bundled inside the APK, so each firm shows its current official rule text even
when no backend server is reachable from the phone.

Usage:  .venv/bin/python tools/export_snapshot.py
"""
from __future__ import annotations

import json
import sys
from datetime import datetime, timezone
from pathlib import Path

from fastapi.testclient import TestClient

ROOT_DIR = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT_DIR))

from app.main import app  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "android" / "app" / "src" / "main" / "assets" / "snapshot.json"


def main() -> None:
    client = TestClient(app)
    dashboard = client.get("/api/v1/dashboard").json()

    firms: dict[str, dict] = {}
    for card in dashboard.get("firms", []):
        slug = card["slug"]
        detail = client.get(f"/api/v1/firms/{slug}").json()
        firms[slug] = {
            "slug": detail["slug"],
            "name": detail["name"],
            "accent": detail["accent"],
            "website": detail["website"],
            "trustpilot_domain": detail["trustpilot_domain"],
            "account": detail["account"],
            "protection": detail["protection"],
            "rules": detail["rules"],
            "sources": detail["sources"],
            "changes": detail["changes"][:20],
            "trustpilot": {
                "status": detail["trustpilot"]["status"],
                "summary": detail["trustpilot"]["summary"],
                "patterns": detail["trustpilot"]["patterns"],
                "reviews_found": detail["trustpilot"]["reviews_found"],
                "negative": detail["trustpilot"]["negative"],
                "payout_complaints": detail["trustpilot"]["payout_complaints"],
                "risk_complaints": detail["trustpilot"]["risk_complaints"],
                "closure_complaints": detail["trustpilot"]["closure_complaints"],
                "delay_complaints": detail["trustpilot"]["delay_complaints"],
                "trust_score": detail["trustpilot"]["trust_score"],
                "collected_at": detail["trustpilot"]["collected_at"],
                "reviews": detail["trustpilot"]["reviews"][:10],
            },
            "community": detail["community"][:5],
        }

    alerts = client.get("/api/v1/notifications", params={"limit": 60}).json()

    snapshot = {
        "generated_at": datetime.now(timezone.utc).isoformat(),
        "note": (
            "Offline copy of the last verified official rule text. "
            "Every block comes from the source URL shown with it."
        ),
        "dashboard": dashboard,
        "firms": firms,
        "alerts": alerts,
    }

    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(json.dumps(snapshot, indent=1, default=str), encoding="utf-8")
    rules = sum(len(f["rules"]) for f in firms.values())
    print(f"wrote {OUT} ({OUT.stat().st_size} bytes): {len(firms)} firms, {rules} rules, {len(alerts)} alerts")


if __name__ == "__main__":
    main()
