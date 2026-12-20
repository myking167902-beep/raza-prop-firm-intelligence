"""PDF report export (weekly intelligence + payout protection summary)."""
from __future__ import annotations

from datetime import datetime, timezone
from io import BytesIO

from fastapi import APIRouter, Depends
from fastapi.responses import StreamingResponse
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import getSampleStyleSheet, ParagraphStyle
from reportlab.lib.units import mm
from reportlab.platypus import Paragraph, SimpleDocTemplate, Spacer, Table, TableStyle
from reportlab.lib import colors
from sqlalchemy import select
from sqlalchemy.orm import Session

from . import protection
from .db import get_db
from .models import Firm, MonitorRun, RuleChange

router = APIRouter(prefix="/api/v1/reports")
styles = getSampleStyleSheet()
TITLE = ParagraphStyle("t", parent=styles["Title"], fontSize=20, textColor=colors.HexColor("#0B1220"))
H2 = ParagraphStyle("h2", parent=styles["Heading2"], fontSize=13, textColor=colors.HexColor("#1D4ED8"))
BODY = ParagraphStyle("b", parent=styles["BodyText"], fontSize=9, leading=12)


@router.get("/weekly.pdf")
def weekly_pdf(db: Session = Depends(get_db)):
    buf = BytesIO()
    doc = SimpleDocTemplate(buf, pagesize=A4, leftMargin=16 * mm, rightMargin=16 * mm,
                            topMargin=16 * mm, bottomMargin=16 * mm)
    story = [Paragraph("RAZA PROP FIRM INTELLIGENCE", TITLE)]
    story.append(Paragraph(
        f"Weekly intelligence report - generated {datetime.now(timezone.utc):%Y-%m-%d %H:%M} UTC "
        "(Pakistan Standard Time applies to the schedules)", BODY))
    story.append(Spacer(1, 8))

    story.append(Paragraph("Payout Protection Centre", H2))
    for row in protection.assess_all(db):
        story.append(Paragraph(f"<b>{row['firm_name']}</b> - {row['status']}", BODY))
        for reason in row["reasons"][:4]:
            story.append(Paragraph(f"- {reason['text']}", BODY))
        story.append(Paragraph(f"<i>{row['disclaimer']}</i>", BODY))
        story.append(Spacer(1, 4))

    story.append(Paragraph("Official rule changes (latest 40)", H2))
    firm_map = {f.id: f.name for f in db.scalars(select(Firm)).all()}
    changes = db.scalars(select(RuleChange).order_by(
        RuleChange.detected_at.desc()).limit(40)).all()
    data = [["Firm", "Category", "Type", "Detected", "Summary"]]
    for c in changes:
        data.append([
            firm_map.get(c.firm_id, ""), c.category, c.change_type,
            c.detected_at.strftime("%Y-%m-%d"), (c.explanation or "")[:110],
        ])
    table = Table(data, colWidths=[28 * mm, 33 * mm, 18 * mm, 22 * mm, 77 * mm])
    table.setStyle(TableStyle([
        ("BACKGROUND", (0, 0), (-1, 0), colors.HexColor("#0B1220")),
        ("TEXTCOLOR", (0, 0), (-1, 0), colors.white),
        ("FONTSIZE", (0, 0), (-1, -1), 7),
        ("GRID", (0, 0), (-1, -1), 0.25, colors.HexColor("#94A3B8")),
        ("VALIGN", (0, 0), (-1, -1), "TOP"),
    ]))
    story.append(table)
    story.append(Spacer(1, 8))

    story.append(Paragraph("Monitoring runs", H2))
    runs = db.scalars(select(MonitorRun).order_by(MonitorRun.started_at.desc()).limit(15)).all()
    for r in runs:
        story.append(Paragraph(
            f"{r.kind} | {r.status} | {r.started_at:%Y-%m-%d %H:%M} | "
            f"checked {r.sources_checked}, failed {r.sources_failed}, changes {r.changes_detected}", BODY))

    doc.build(story)
    buf.seek(0)
    name = f"raza-intelligence-{datetime.now(timezone.utc):%Y%m%d}.pdf"
    return StreamingResponse(buf, media_type="application/pdf",
                             headers={"Content-Disposition": f'attachment; filename="{name}"'})
